package com.islamic.tasbih.notification

import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.islamic.tasbih.MainActivity
import com.islamic.tasbih.R
import com.islamic.tasbih.data.repository.SettingsRepository
import com.islamic.tasbih.domain.model.AdhanSoundOption
import com.islamic.tasbih.domain.model.AppLanguage
import com.islamic.tasbih.domain.model.PrayerName
import com.islamic.tasbih.domain.util.ArabicFormatter
import com.islamic.tasbih.domain.util.LocaleHelper
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.runBlocking
import java.util.Locale

/**
 * Foreground Audio Service for playing Adhan voice or short chime over the
 * Android Alarm stream (`AudioAttributes.USAGE_ALARM`).
 *
 * Why a dedicated service instead of NotificationChannel default audio alone:
 * 1. Works reliably across custom ROMs (Xiaomi MIUI, OPPO ColorOS, Samsung OneUI) that
 *    otherwise truncate, mute, or ignore `android.resource://` notification channel chimes.
 * 2. Routes audio through `USAGE_ALARM` so prayer alerts remain audible even when ringtone
 *    or media volume is lowered.
 * 3. Provides an immediate notification action button ("إيقاف الأذان" / "Stop Adhan")
 *    so the user can stop a full Muezzin Adhan at any time.
 */
class AdhanPlaybackService : Service() {

    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface AdhanServiceEntryPoint {
        fun settingsRepository(): SettingsRepository
    }

    private var mediaPlayer: MediaPlayer? = null
    private var audioManager: AudioManager? = null
    private var audioFocusRequest: AudioFocusRequest? = null
    private var legacyFocusListener: AudioManager.OnAudioFocusChangeListener? = null
    private var wakeLock: PowerManager.WakeLock? = null

    private var currentNotifId: Int = PrayerName.DHUHR.requestCode
    private var currentPrayer: PrayerName = PrayerName.DHUHR
    private var currentRawTime: String = ""
    private var currentIsTest: Boolean = false
    private var currentLanguage: AppLanguage = AppLanguage.ARABIC

    override fun onBind(intent: Intent?): IBinder? = null

    private fun resolveAppLanguage(intent: Intent?): AppLanguage {
        val fromExtra = intent?.getStringExtra(EXTRA_APP_LANGUAGE)
        if (!fromExtra.isNullOrBlank()) {
            return AppLanguage.fromTag(fromExtra)
        }
        return runCatching {
            val ep = EntryPointAccessors.fromApplication(
                applicationContext,
                AdhanServiceEntryPoint::class.java
            )
            runBlocking(Dispatchers.IO) { ep.settingsRepository().getSnapshot().appLanguage }
        }.getOrElse { AppLanguage.ARABIC }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP_ADHAN) {
            stopPlaybackAndRemoveNotification()
            return START_NOT_STICKY
        }

        val appLanguage = resolveAppLanguage(intent)
        currentLanguage = appLanguage
        PrayerNotificationChannel.ensureChannelsCreated(this, appLanguage)

        val prayer = PrayerName.fromKey(
            intent?.getStringExtra(PrayerAlarmScheduler.EXTRA_PRAYER_KEY)
        ) ?: PrayerName.DHUHR
        val rawTime = intent?.getStringExtra(PrayerAlarmScheduler.EXTRA_PRAYER_TIME).orEmpty()
        val isTest = intent?.getBooleanExtra(PrayerAlarmScheduler.EXTRA_IS_TEST, false) ?: false
        val soundOption = AdhanSoundOption.fromKey(
            intent?.getStringExtra(EXTRA_SOUND_OPTION)
        )

        val notifId = if (isTest) TEST_ADHAN_NOTIF_ID else prayer.requestCode
        currentNotifId = notifId
        currentPrayer = prayer
        currentRawTime = rawTime
        currentIsTest = isTest

        val activeNotification = buildNotification(
            prayer = prayer,
            rawTime = rawTime,
            isTest = isTest,
            notifId = notifId,
            includeStopAction = true,
            appLanguage = appLanguage
        )

        val fgType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
        } else {
            0
        }
        ServiceCompat.startForeground(this, notifId, activeNotification, fgType)

        startAudioPlayback(soundOption)
        return START_NOT_STICKY
    }

    private fun startAudioPlayback(option: AdhanSoundOption) {
        releasePlayerAndFocus()
        acquireBoundedWakeLock()
        requestAlarmAudioFocus()

        val rawResId = PrayerNotificationChannel.soundRawResId(option)
        val player = MediaPlayer()
        mediaPlayer = player

        try {
            val attrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ALARM)
                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                .build()
            player.setAudioAttributes(attrs)
            player.isLooping = false

            val afd = resources.openRawResourceFd(rawResId)
            if (afd == null) {
                finishNaturallyWithSilentNotification()
                return
            }
            afd.use {
                player.setDataSource(it.fileDescriptor, it.startOffset, it.length)
            }

            player.setOnPreparedListener { prepared ->
                _isPlaying.value = true
                runCatching { prepared.start() }
                    .onFailure { finishNaturallyWithSilentNotification() }
            }
            player.setOnCompletionListener {
                finishNaturallyWithSilentNotification()
            }
            player.setOnErrorListener { _, _, _ ->
                finishNaturallyWithSilentNotification()
                true
            }
            player.prepareAsync()
        } catch (_: Exception) {
            finishNaturallyWithSilentNotification()
        }
    }

    private fun buildNotification(
        prayer: PrayerName,
        rawTime: String,
        isTest: Boolean,
        notifId: Int,
        includeStopAction: Boolean,
        appLanguage: AppLanguage = currentLanguage
    ): Notification {
        val (resContext, locale) = LocaleHelper.localizedContextAndLocale(this, appLanguage)

        val launchIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(MainActivity.EXTRA_OPEN_ROUTE, "prayer")
        }
        val contentPendingIntent = PendingIntent.getActivity(
            this,
            notifId,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = stopIntent(this)
        val stopPendingIntent = PendingIntent.getService(
            this,
            notifId + STOP_REQUEST_CODE_OFFSET,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title: String
        val body: String
        if (isTest) {
            title = resContext.getString(R.string.notif_test_title)
            body = resContext.getString(R.string.notif_test_body)
        } else {
            val prayerLabel = resContext.getString(prayer.labelRes)
            val formattedTime = ArabicFormatter.formatTimeDisplay(rawTime, locale)
            title = resContext.getString(R.string.notif_prayer_title, prayerLabel)
            body = resContext.getString(R.string.notif_prayer_body, formattedTime)
        }

        val builder = NotificationCompat.Builder(this, prayer.channelId)
            .setSmallIcon(R.drawable.ic_notif_crescent)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVibrate(PrayerNotificationChannel.VIBRATION_PATTERN)
            .setContentIntent(contentPendingIntent)
            .setDeleteIntent(stopPendingIntent)
            .setOngoing(includeStopAction)
            .setAutoCancel(!includeStopAction)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)

        if (includeStopAction) {
            builder.addAction(
                0,
                resContext.getString(R.string.notif_action_stop_adhan),
                stopPendingIntent
            )
        }

        return builder.build()
    }

    private fun acquireBoundedWakeLock() {
        val pm = getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return
        val wl = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "IslamicTasbih::AdhanPlayback")
        wl.setReferenceCounted(false)
        wl.acquire(MAX_PLAYBACK_WAKELOCK_MS)
        wakeLock = wl
    }

    private fun requestAlarmAudioFocus() {
        val manager = getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
        audioManager = manager
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
            .build()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val request = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
                .setAudioAttributes(attrs)
                .setOnAudioFocusChangeListener { change ->
                    if (change == AudioManager.AUDIOFOCUS_LOSS) {
                        stopPlaybackAndRemoveNotification()
                    }
                }
                .build()
            audioFocusRequest = request
            manager.requestAudioFocus(request)
        } else {
            val listener = AudioManager.OnAudioFocusChangeListener { change ->
                if (change == AudioManager.AUDIOFOCUS_LOSS) {
                    stopPlaybackAndRemoveNotification()
                }
            }
            legacyFocusListener = listener
            @Suppress("DEPRECATION")
            manager.requestAudioFocus(
                listener,
                AudioManager.STREAM_ALARM,
                AudioManager.AUDIOFOCUS_GAIN_TRANSIENT
            )
        }
    }

    private fun finishNaturallyWithSilentNotification() {
        releasePlayerAndFocus()
        _isPlaying.value = false

        val settledNotif = buildNotification(
            prayer = currentPrayer,
            rawTime = currentRawTime,
            isTest = currentIsTest,
            notifId = currentNotifId,
            includeStopAction = false,
            appLanguage = currentLanguage
        )
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_DETACH)
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        manager?.notify(currentNotifId, settledNotif)
        stopSelf()
    }

    private fun stopPlaybackAndRemoveNotification() {
        releasePlayerAndFocus()
        _isPlaying.value = false
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        manager?.cancel(currentNotifId)
        stopSelf()
    }

    private fun releasePlayerAndFocus() {
        runCatching {
            mediaPlayer?.let { player ->
                if (player.isPlaying) {
                    player.stop()
                }
                player.reset()
                player.release()
            }
        }
        mediaPlayer = null

        val manager = audioManager
        if (manager != null) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                audioFocusRequest?.let { req -> runCatching { manager.abandonAudioFocusRequest(req) } }
                audioFocusRequest = null
            } else {
                legacyFocusListener?.let { listener ->
                    @Suppress("DEPRECATION")
                    runCatching { manager.abandonAudioFocus(listener) }
                }
                legacyFocusListener = null
            }
        }

        runCatching {
            if (wakeLock?.isHeld == true) {
                wakeLock?.release()
            }
        }
        wakeLock = null
    }

    override fun onDestroy() {
        releasePlayerAndFocus()
        _isPlaying.value = false
        super.onDestroy()
    }

    companion object {
        const val ACTION_PLAY_ADHAN = "com.islamic.tasbih.ACTION_PLAY_ADHAN"
        const val ACTION_STOP_ADHAN = "com.islamic.tasbih.ACTION_STOP_ADHAN"
        const val EXTRA_SOUND_OPTION = "extra_sound_option"
        const val EXTRA_APP_LANGUAGE = "extra_app_language"

        private const val TEST_ADHAN_NOTIF_ID = 9901
        private const val STOP_REQUEST_CODE_OFFSET = 4000
        private const val MAX_PLAYBACK_WAKELOCK_MS = 3L * 60L * 1000L

        private val _isPlaying = MutableStateFlow(false)
        val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

        fun startIntent(
            context: Context,
            prayer: PrayerName,
            rawTime: String,
            isTest: Boolean,
            soundOption: AdhanSoundOption,
            appLanguage: AppLanguage? = null
        ): Intent = Intent(context, AdhanPlaybackService::class.java).apply {
            action = ACTION_PLAY_ADHAN
            putExtra(PrayerAlarmScheduler.EXTRA_PRAYER_KEY, prayer.key)
            putExtra(PrayerAlarmScheduler.EXTRA_PRAYER_TIME, rawTime)
            putExtra(PrayerAlarmScheduler.EXTRA_IS_TEST, isTest)
            putExtra(EXTRA_SOUND_OPTION, soundOption.key)
            if (appLanguage != null) {
                putExtra(EXTRA_APP_LANGUAGE, appLanguage.tag)
            }
        }

        fun stopIntent(context: Context): Intent =
            Intent(context, AdhanPlaybackService::class.java).apply {
                action = ACTION_STOP_ADHAN
            }
    }
}
