package com.islamic.tasbih.notification

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.ContentResolver
import android.content.Context
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import com.islamic.tasbih.R
import com.islamic.tasbih.domain.model.AdhanSoundOption
import com.islamic.tasbih.domain.model.AppLanguage
import com.islamic.tasbih.domain.model.PrayerName
import com.islamic.tasbih.domain.util.LocaleHelper

/**
 * Manages Android 8.0+ NotificationChannels for Adhan alerts and post-prayer reminders.
 *
 * Design choice: ONE channel per obligatory prayer (Fajr, Dhuhr, Asr, Maghrib, Isha)
 * rather than a single shared channel. This allows users to mute or customize Fajr
 * individually in Android System Settings while keeping Dhuhr/Asr/Maghrib/Isha audible.
 *
 * Audio reliability architecture (including Xiaomi MIUI / OPPO / aggressive OEMs):
 * Starting in v2, Adhan audio is played explicitly by [AdhanPlaybackService] on the
 * Alarm stream (`AudioAttributes.USAGE_ALARM`) via `MediaPlayer`, with a "Stop Adhan"
 * notification action. Consequently, the `prayer_*_v2` channels use `setSound(null, null)`
 * while preserving `IMPORTANCE_HIGH` heads-up display and vibration so the OS never
 * double-plays or drops custom `android.resource://` notification chimes.
 *
 * IMPORTANT — Channel Immutability:
 * On Android 8.0+ (API 26+), channel sound, vibration, and importance are IMMUTABLE after
 * creation. Whenever channel behavior changes, we increment the suffix (`_v1` -> `_v2`) and
 * delete deprecated channel IDs on startup.
 *
 * Bundled audio sources (`app/src/main/res/raw/`):
 * - `adhan_voice.mp3`: Muezzin Adhan recitation by Nasser al-Qatami from Archive.org
 *   `adhan.notifications` (CC0 / Public Domain Mark 1.0, trimmed of embedded album art).
 * - `adhan_short.wav`: CC0 synthesized Hijaz-maqam chime (peak-normalized to ~92%).
 */
object PrayerNotificationChannel {

    const val TRACKING_REMINDER_CHANNEL_ID = "prayer_tracking_reminder_v1"
    const val QURAN_WIRD_CHANNEL_ID = "quran_wird_v1"
    const val DHIKR_REMINDER_CHANNEL_ID = "dhikr_custom_reminder_v1"
    const val DHIKR_REMINDER_CHIME_CHANNEL_ID = "dhikr_custom_reminder_chime_v1"
    const val DHIKR_REMINDER_SILENT_CHANNEL_ID = "dhikr_custom_reminder_silent_v1"
    const val FALLBACK_ADHAN_CHANNEL_ID = "prayer_adhan_fallback_v2"

    val VIBRATION_PATTERN: LongArray = longArrayOf(0L, 500L, 300L, 500L)
    val TRACKING_VIBRATION_PATTERN: LongArray = longArrayOf(0L, 250L, 200L, 250L)

    // v1 channels used system notification sound URIs directly; deleted cleanly when upgrading to v2
    private val DEPRECATED_CHANNEL_IDS: List<String> = listOf(
        "prayer_fajr_v1",
        "prayer_dhuhr_v1",
        "prayer_asr_v1",
        "prayer_maghrib_v1",
        "prayer_isha_v1"
    )

    fun soundRawResId(option: AdhanSoundOption): Int = when (option) {
        AdhanSoundOption.ADHAN_VOICE -> R.raw.adhan_voice
        AdhanSoundOption.SHORT_CHIME -> R.raw.adhan_short
    }

    fun soundUri(context: Context, option: AdhanSoundOption = AdhanSoundOption.ADHAN_VOICE): Uri {
        val rawRes = soundRawResId(option)
        return Uri.parse(
            "${ContentResolver.SCHEME_ANDROID_RESOURCE}://${context.packageName}/$rawRes"
        )
    }

    fun ensureChannelsCreated(
        context: Context,
        appLanguage: AppLanguage? = null
    ) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return

        val localizedContext = if (appLanguage != null) {
            LocaleHelper.localizedContextAndLocale(context, appLanguage).first
        } else {
            context
        }

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return

        for (oldId in DEPRECATED_CHANNEL_IDS) {
            manager.deleteNotificationChannel(oldId)
        }

        val notifAudioAttributes = AudioAttributes.Builder()
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .setUsage(AudioAttributes.USAGE_NOTIFICATION)
            .build()

        // Silent channel sound so AdhanPlaybackService handles Alarm-stream playback exclusively without echo
        for (prayer in PrayerName.obligatoryPrayers) {
            val prayerLabel = localizedContext.getString(prayer.labelRes)
            val channelName = localizedContext.getString(R.string.notif_channel_name, prayerLabel)
            val channelDesc = localizedContext.getString(R.string.notif_channel_desc, prayerLabel)

            val channel = NotificationChannel(
                prayer.channelId,
                channelName,
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = channelDesc
                setSound(null, null)
                enableVibration(true)
                vibrationPattern = VIBRATION_PATTERN
                enableLights(true)
            }
            manager.createNotificationChannel(channel)
        }

        // Fallback channel in case OS background restrictions prevent starting ForegroundService
        val alarmAudioAttributes = AudioAttributes.Builder()
            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
            .setUsage(AudioAttributes.USAGE_ALARM)
            .build()
        val fallbackChannel = NotificationChannel(
            FALLBACK_ADHAN_CHANNEL_ID,
            localizedContext.getString(R.string.notif_fallback_channel_name),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = localizedContext.getString(R.string.notif_fallback_channel_desc)
            setSound(soundUri(context, AdhanSoundOption.SHORT_CHIME), alarmAudioAttributes)
            enableVibration(true)
            vibrationPattern = VIBRATION_PATTERN
            enableLights(true)
        }
        manager.createNotificationChannel(fallbackChannel)

        // Dedicated channel for +30 min post-prayer tracking reminders (uses standard notification chime)
        val reminderUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        val reminderChannel = NotificationChannel(
            TRACKING_REMINDER_CHANNEL_ID,
            localizedContext.getString(R.string.notif_tracking_channel_name),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = localizedContext.getString(R.string.notif_tracking_channel_desc)
            setSound(reminderUri, notifAudioAttributes)
            enableVibration(true)
            vibrationPattern = TRACKING_VIBRATION_PATTERN
            enableLights(true)
        }
        manager.createNotificationChannel(reminderChannel)

        // Dedicated channel for Daily Quran Wird notifications
        val quranWirdChannel = NotificationChannel(
            QURAN_WIRD_CHANNEL_ID,
            localizedContext.getString(R.string.notif_quran_wird_channel_name),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = localizedContext.getString(R.string.notif_quran_wird_channel_desc)
            setSound(reminderUri, notifAudioAttributes)
            enableVibration(true)
            vibrationPattern = TRACKING_VIBRATION_PATTERN
            enableLights(true)
        }
        manager.createNotificationChannel(quranWirdChannel)

        // Dedicated channel for custom multi-alarm Adhkar & Tasbih reminders (system default tone)
        val dhikrReminderChannel = NotificationChannel(
            DHIKR_REMINDER_CHANNEL_ID,
            localizedContext.getString(R.string.notif_dhikr_reminder_channel_name),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = localizedContext.getString(R.string.notif_dhikr_reminder_channel_desc)
            setSound(reminderUri, notifAudioAttributes)
            enableVibration(true)
            vibrationPattern = TRACKING_VIBRATION_PATTERN
            enableLights(true)
        }
        manager.createNotificationChannel(dhikrReminderChannel)

        // Dedicated channel for Adhkar reminders using the bundled gentle Hijazi chime
        val dhikrChimeChannel = NotificationChannel(
            DHIKR_REMINDER_CHIME_CHANNEL_ID,
            localizedContext.getString(R.string.notif_dhikr_reminder_chime_channel_name),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = localizedContext.getString(R.string.notif_dhikr_reminder_channel_desc)
            setSound(soundUri(context, AdhanSoundOption.SHORT_CHIME), notifAudioAttributes)
            enableVibration(true)
            vibrationPattern = TRACKING_VIBRATION_PATTERN
            enableLights(true)
        }
        manager.createNotificationChannel(dhikrChimeChannel)

        // Dedicated channel for silent (vibration-only) Adhkar reminders
        val dhikrSilentChannel = NotificationChannel(
            DHIKR_REMINDER_SILENT_CHANNEL_ID,
            localizedContext.getString(R.string.notif_dhikr_reminder_silent_channel_name),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = localizedContext.getString(R.string.notif_dhikr_reminder_channel_desc)
            setSound(null, null)
            enableVibration(true)
            vibrationPattern = TRACKING_VIBRATION_PATTERN
            enableLights(true)
        }
        manager.createNotificationChannel(dhikrSilentChannel)
    }

    /**
     * Resolves and ensures an Android 8.0+ NotificationChannel matching the reminder's chosen tone.
     * Because Android NotificationChannel sounds are immutable once created, custom phone ringtone
     * URIs receive a deterministic per-URI channel ID so changing tones always takes effect.
     */
    fun ensureDhikrReminderChannel(
        context: Context,
        soundMode: String,
        customSoundUri: String?,
        customSoundTitle: String?,
        appLanguage: AppLanguage? = null
    ): String {
        val channelId = resolveDhikrReminderChannelId(soundMode, customSoundUri)
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return channelId

        ensureChannelsCreated(context, appLanguage)
        if (soundMode != com.islamic.tasbih.data.local.entity.DhikrReminder.SOUND_CUSTOM_URI ||
            customSoundUri.isNullOrBlank()
        ) {
            return channelId
        }

        val localizedContext = if (appLanguage != null) {
            LocaleHelper.localizedContextAndLocale(context, appLanguage).first
        } else {
            context
        }
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return DHIKR_REMINDER_CHANNEL_ID

        val parsedUri = runCatching { Uri.parse(customSoundUri) }.getOrNull()
            ?: return DHIKR_REMINDER_CHANNEL_ID

        val notifAudioAttributes = AudioAttributes.Builder()
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .setUsage(AudioAttributes.USAGE_NOTIFICATION)
            .build()

        val labelSuffix = customSoundTitle?.takeIf { it.isNotBlank() }
            ?: localizedContext.getString(R.string.dhikr_reminder_sound_custom)
        val channelName = localizedContext.getString(
            R.string.notif_dhikr_reminder_custom_channel_name,
            labelSuffix
        )

        val channel = NotificationChannel(
            channelId,
            channelName,
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = localizedContext.getString(R.string.notif_dhikr_reminder_channel_desc)
            setSound(parsedUri, notifAudioAttributes)
            enableVibration(true)
            vibrationPattern = TRACKING_VIBRATION_PATTERN
            enableLights(true)
        }
        manager.createNotificationChannel(channel)
        return channelId
    }

    fun resolveDhikrReminderChannelId(soundMode: String, customSoundUri: String?): String {
        return when (soundMode) {
            com.islamic.tasbih.data.local.entity.DhikrReminder.SOUND_APP_CHIME ->
                DHIKR_REMINDER_CHIME_CHANNEL_ID
            com.islamic.tasbih.data.local.entity.DhikrReminder.SOUND_SILENT ->
                DHIKR_REMINDER_SILENT_CHANNEL_ID
            com.islamic.tasbih.data.local.entity.DhikrReminder.SOUND_CUSTOM_URI -> {
                val uri = customSoundUri?.trim().orEmpty()
                if (uri.isEmpty()) {
                    DHIKR_REMINDER_CHANNEL_ID
                } else {
                    val hash = uri.hashCode().toUInt().toString(16)
                    "dhikr_custom_uri_${hash}_v1"
                }
            }
            else -> DHIKR_REMINDER_CHANNEL_ID
        }
    }
}

