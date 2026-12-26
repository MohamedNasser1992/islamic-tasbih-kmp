package com.islamic.tasbih.notification

import android.Manifest
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.islamic.tasbih.MainActivity
import com.islamic.tasbih.R
import com.islamic.tasbih.data.repository.DhikrReminderRepository
import com.islamic.tasbih.data.repository.PrayerLogRepository
import com.islamic.tasbih.data.repository.QuranRepository
import com.islamic.tasbih.data.repository.SettingsRepository
import com.islamic.tasbih.domain.model.AdhanSoundOption
import com.islamic.tasbih.domain.model.AppLanguage
import com.islamic.tasbih.domain.model.PrayerName
import com.islamic.tasbih.domain.model.PrayerTrackingStatus
import com.islamic.tasbih.domain.model.QuranLaunchTarget
import com.islamic.tasbih.domain.util.ArabicFormatter
import com.islamic.tasbih.domain.util.DhikrReminderCalculator
import com.islamic.tasbih.domain.util.LocaleHelper
import com.islamic.tasbih.domain.util.QuranWirdCalculator
import com.islamic.tasbih.widget.PrayerTimesWidgetProvider
import com.islamic.tasbih.widget.WorshipDashboardWidgetProvider
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import java.time.LocalDate

class PrayerAlarmReceiver : BroadcastReceiver() {

    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface ReceiverEntryPoint {
        fun alarmScheduler(): PrayerAlarmScheduler
        fun settingsRepository(): SettingsRepository
        fun prayerLogRepository(): PrayerLogRepository
        fun quranRepository(): QuranRepository
        fun dhikrReminderRepository(): DhikrReminderRepository
    }

    override fun onReceive(context: Context, intent: Intent) {
        PrayerNotificationChannel.ensureChannelsCreated(context)

        val prayer = PrayerName.fromKey(
            intent.getStringExtra(PrayerAlarmScheduler.EXTRA_PRAYER_KEY)
        ) ?: PrayerName.DHUHR
        val rawTime = intent.getStringExtra(PrayerAlarmScheduler.EXTRA_PRAYER_TIME).orEmpty()
        val isTest = intent.getBooleanExtra(PrayerAlarmScheduler.EXTRA_IS_TEST, false)
        val isTrackingReminder = intent.getBooleanExtra(
            PrayerAlarmScheduler.EXTRA_IS_TRACKING_REMINDER,
            false
        )
        val isQuranWird = intent.getBooleanExtra(
            PrayerAlarmScheduler.EXTRA_IS_QURAN_WIRD,
            false
        )
        val isDhikrReminder = intent.getBooleanExtra(
            PrayerAlarmScheduler.EXTRA_IS_DHIKR_REMINDER,
            false
        )
        val targetDateIso = intent.getStringExtra(PrayerAlarmScheduler.EXTRA_TARGET_DATE_ISO)
            ?.takeIf { it.isNotBlank() }
            ?: LocalDate.now().toString()

        val entryPoint = EntryPointAccessors.fromApplication(
            context.applicationContext,
            ReceiverEntryPoint::class.java
        )

        if (isDhikrReminder) {
            val reminderId = intent.getLongExtra(PrayerAlarmScheduler.EXTRA_DHIKR_REMINDER_ID, -1L)
            val fallbackTitle = intent.getStringExtra(PrayerAlarmScheduler.EXTRA_DHIKR_REMINDER_TITLE).orEmpty()
            val fallbackText = intent.getStringExtra(PrayerAlarmScheduler.EXTRA_DHIKR_REMINDER_TEXT).orEmpty()
            val fallbackSoundMode = intent.getStringExtra(PrayerAlarmScheduler.EXTRA_DHIKR_REMINDER_SOUND_MODE)
                ?: com.islamic.tasbih.data.local.entity.DhikrReminder.SOUND_SYSTEM_DEFAULT
            val fallbackSoundUri = intent.getStringExtra(PrayerAlarmScheduler.EXTRA_DHIKR_REMINDER_SOUND_URI)
            val fallbackSoundTitle = intent.getStringExtra(PrayerAlarmScheduler.EXTRA_DHIKR_REMINDER_SOUND_TITLE)
            val pendingResult = goAsync()
            CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                try {
                    val settings = entryPoint.settingsRepository().getSnapshot()
                    val reminder = if (reminderId > 0L) {
                        entryPoint.dhikrReminderRepository().getById(reminderId)
                    } else {
                        null
                    }
                    if (isTest || reminder?.isEnabled == true) {
                        postDhikrReminderNotification(
                            context = context,
                            reminderId = reminder?.id ?: reminderId.coerceAtLeast(1L),
                            title = reminder?.title?.ifBlank { fallbackTitle } ?: fallbackTitle,
                            dhikrText = reminder?.dhikrText?.ifBlank { fallbackText } ?: fallbackText,
                            soundMode = reminder?.soundMode ?: fallbackSoundMode,
                            customSoundUri = reminder?.customSoundUri ?: fallbackSoundUri,
                            customSoundTitle = reminder?.customSoundTitle ?: fallbackSoundTitle,
                            appLanguage = settings.appLanguage
                        )
                    }
                    if (!isTest && reminder != null) {
                        entryPoint.alarmScheduler().scheduleDhikrReminder(reminder)
                    }
                } finally {
                    pendingResult.finish()
                }
            }
            return
        }

        if (intent.action == ACTION_MARK_WIRD_COMPLETE) {
            val notifId = intent.getIntExtra(
                EXTRA_NOTIFICATION_ID,
                PrayerAlarmScheduler.QURAN_WIRD_REQUEST_CODE
            )
            val nextCursorId = intent.getIntExtra(EXTRA_NEXT_WIRD_CURSOR_ID, -1)
            dismissNotification(context, notifId)
            val pendingResult = goAsync()
            CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                try {
                    val settings = entryPoint.settingsRepository().getSnapshot()
                    val resolvedNext = if (nextCursorId > 0) {
                        nextCursorId
                    } else {
                        val catalog = entryPoint.quranRepository().getCatalog()
                        QuranWirdCalculator.buildDailyWirdSlice(
                            catalog = catalog,
                            cursorAyahId = settings.quranWirdCursorAyahId,
                            ayahCount = settings.quranWirdAyahCount
                        )?.nextCursorAyahId ?: 1
                    }
                    entryPoint.settingsRepository().completeDailyWird(
                        nextCursorAyahId = resolvedNext,
                        completedDateIso = LocalDate.now().toString()
                    )
                    WorshipDashboardWidgetProvider.updateAll(context)
                } finally {
                    pendingResult.finish()
                }
            }
            return
        }

        if (isQuranWird) {
            val pendingResult = goAsync()
            CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                try {
                    val settings = entryPoint.settingsRepository().getSnapshot()
                    if (isTest || settings.quranWirdEnabled) {
                        postQuranWirdNotification(
                            context = context,
                            isTest = isTest
                        )
                    }
                    if (!isTest) {
                        entryPoint.alarmScheduler().scheduleAllFromCache()
                    }
                } finally {
                    pendingResult.finish()
                }
            }
            return
        }

        if (intent.action == ACTION_MARK_PRAYER_LOGGED) {
            val notifId = intent.getIntExtra(EXTRA_NOTIFICATION_ID, prayer.trackingReminderRequestCode)
            dismissNotification(context, notifId)
            val pendingResult = goAsync()
            CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                try {
                    entryPoint.prayerLogRepository().setPrayerStatus(
                        dateIso = targetDateIso,
                        prayer = prayer,
                        status = PrayerTrackingStatus.PRAYED_ON_TIME
                    )
                    WorshipDashboardWidgetProvider.updateAll(context)
                } finally {
                    pendingResult.finish()
                }
            }
            return
        }

        if (isTrackingReminder) {
            val pendingResult = goAsync()
            CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                try {
                    val settings = entryPoint.settingsRepository().getSnapshot()
                    val alreadyLogged = if (isTest) {
                        false
                    } else {
                        entryPoint.prayerLogRepository().isPrayerLogged(targetDateIso, prayer)
                    }
                    if ((isTest || settings.prayerTrackingReminderEnabled) && !alreadyLogged) {
                        postTrackingReminderNotification(
                            context = context,
                            prayer = prayer,
                            rawTime = rawTime,
                            targetDateIso = targetDateIso,
                            isTest = isTest,
                            appLanguage = settings.appLanguage
                        )
                    }
                    if (!isTest) {
                        entryPoint.alarmScheduler().scheduleAllFromCache()
                    }
                } finally {
                    pendingResult.finish()
                }
            }
            return
        }

        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val settings = entryPoint.settingsRepository().getSnapshot()
                val isPrayerAlertEnabled = settings.adhanNotificationsEnabled &&
                    (settings.enabledPrayers[prayer] ?: true)
                if (isTest || isPrayerAlertEnabled) {
                    triggerAdhanNotification(
                        context = context,
                        prayer = prayer,
                        rawTime = rawTime,
                        isTest = isTest,
                        soundOption = settings.adhanSoundOption,
                        appLanguage = settings.appLanguage
                    )
                }
                if (!isTest) {
                    entryPoint.alarmScheduler().scheduleAllFromCache()
                    PrayerTimesWidgetProvider.updateAll(context)
                    WorshipDashboardWidgetProvider.updateAll(context)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val ACTION_MARK_PRAYER_LOGGED = "com.islamic.tasbih.ACTION_MARK_PRAYER_LOGGED"
        const val ACTION_MARK_WIRD_COMPLETE = "com.islamic.tasbih.ACTION_MARK_WIRD_COMPLETE"
        const val EXTRA_NOTIFICATION_ID = "extra_notification_id"
        const val EXTRA_NEXT_WIRD_CURSOR_ID = "extra_next_wird_cursor_id"
        private const val TEST_ADHAN_NOTIF_ID = 9901
        private const val TEST_TRACKING_NOTIF_ID = 9902
        private const val TEST_QURAN_WIRD_NOTIF_ID = 9903
        private const val ROUTE_QURAN = "quran"

        private fun hasNotificationPermission(context: Context): Boolean {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
            return ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        }

        fun dismissNotification(context: Context, notifId: Int) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            manager?.cancel(notifId)
        }

        fun dismissTrackingReminder(context: Context, prayer: PrayerName) {
            if (prayer.trackingReminderRequestCode > 0) {
                dismissNotification(context, prayer.trackingReminderRequestCode)
            }
        }

        private fun resolveLanguage(
            context: Context,
            explicit: AppLanguage?
        ): AppLanguage {
            if (explicit != null) return explicit
            return runCatching {
                val ep = EntryPointAccessors.fromApplication(
                    context.applicationContext,
                    ReceiverEntryPoint::class.java
                )
                runBlocking(Dispatchers.IO) { ep.settingsRepository().getSnapshot().appLanguage }
            }.getOrElse { AppLanguage.ARABIC }
        }

        fun triggerAdhanNotification(
            context: Context,
            prayer: PrayerName,
            rawTime: String,
            isTest: Boolean,
            soundOption: AdhanSoundOption,
            appLanguage: AppLanguage? = null
        ) {
            val resolvedLanguage = resolveLanguage(context, appLanguage)
            PrayerNotificationChannel.ensureChannelsCreated(context, resolvedLanguage)
            val serviceIntent = AdhanPlaybackService.startIntent(
                context = context,
                prayer = prayer,
                rawTime = rawTime,
                isTest = isTest,
                soundOption = soundOption,
                appLanguage = resolvedLanguage
            )
            val started = runCatching {
                ContextCompat.startForegroundService(context, serviceIntent)
            }.isSuccess

            if (!started) {
                postFallbackNotification(
                    context = context,
                    prayer = prayer,
                    rawTime = rawTime,
                    isTest = isTest,
                    soundOption = soundOption,
                    appLanguage = resolvedLanguage
                )
            }
        }

        fun postNotification(
            context: Context,
            prayer: PrayerName,
            rawTime: String,
            isTest: Boolean,
            soundOption: AdhanSoundOption = AdhanSoundOption.ADHAN_VOICE,
            appLanguage: AppLanguage? = null
        ) {
            triggerAdhanNotification(
                context = context,
                prayer = prayer,
                rawTime = rawTime,
                isTest = isTest,
                soundOption = soundOption,
                appLanguage = appLanguage
            )
        }

        private fun postFallbackNotification(
            context: Context,
            prayer: PrayerName,
            rawTime: String,
            isTest: Boolean,
            soundOption: AdhanSoundOption,
            appLanguage: AppLanguage
        ) {
            if (!hasNotificationPermission(context)) return

            PrayerNotificationChannel.ensureChannelsCreated(context, appLanguage)
            val (resContext, locale) = LocaleHelper.localizedContextAndLocale(context, appLanguage)

            val launchIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(MainActivity.EXTRA_OPEN_ROUTE, ROUTE_PRAYER)
            }
            val contentPendingIntent = PendingIntent.getActivity(
                context,
                prayer.requestCode,
                launchIntent,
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

            val notification = NotificationCompat.Builder(
                context,
                PrayerNotificationChannel.FALLBACK_ADHAN_CHANNEL_ID
            )
                .setSmallIcon(R.drawable.ic_notif_crescent)
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setCategory(NotificationCompat.CATEGORY_ALARM)
                .setSound(PrayerNotificationChannel.soundUri(context, soundOption))
                .setVibrate(PrayerNotificationChannel.VIBRATION_PATTERN)
                .setAutoCancel(true)
                .setContentIntent(contentPendingIntent)
                .build()

            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            val notifId = if (isTest) TEST_ADHAN_NOTIF_ID else prayer.requestCode
            manager?.notify(notifId, notification)
        }

        fun postTrackingReminderNotification(
            context: Context,
            prayer: PrayerName,
            rawTime: String,
            targetDateIso: String = LocalDate.now().toString(),
            isTest: Boolean = false,
            appLanguage: AppLanguage? = null
        ) {
            if (!hasNotificationPermission(context)) return

            val resolvedLanguage = resolveLanguage(context, appLanguage)
            PrayerNotificationChannel.ensureChannelsCreated(context, resolvedLanguage)
            val (resContext, locale) = LocaleHelper.localizedContextAndLocale(
                context,
                resolvedLanguage
            )

            val notifId = if (isTest) TEST_TRACKING_NOTIF_ID else prayer.trackingReminderRequestCode
            val launchIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(MainActivity.EXTRA_OPEN_ROUTE, ROUTE_PRAYER)
            }
            val contentPendingIntent = PendingIntent.getActivity(
                context,
                notifId,
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val markIntent = Intent(context, PrayerAlarmReceiver::class.java).apply {
                action = ACTION_MARK_PRAYER_LOGGED
                putExtra(PrayerAlarmScheduler.EXTRA_PRAYER_KEY, prayer.key)
                putExtra(PrayerAlarmScheduler.EXTRA_TARGET_DATE_ISO, targetDateIso)
                putExtra(EXTRA_NOTIFICATION_ID, notifId)
            }
            val markPendingIntent = PendingIntent.getBroadcast(
                context,
                notifId + 500,
                markIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val prayerLabel = resContext.getString(prayer.labelRes)
            val title = resContext.getString(R.string.notif_tracking_title, prayerLabel)
            val formattedTime = ArabicFormatter.formatTimeDisplay(rawTime, locale)
            val body = if (rawTime.isNotBlank()) {
                resContext.getString(R.string.notif_tracking_body, prayerLabel, formattedTime)
            } else {
                resContext.getString(R.string.notif_tracking_body_generic, prayerLabel)
            }

            val notification = NotificationCompat.Builder(
                context,
                PrayerNotificationChannel.TRACKING_REMINDER_CHANNEL_ID
            )
                .setSmallIcon(R.drawable.ic_notif_crescent)
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setCategory(NotificationCompat.CATEGORY_REMINDER)
                .setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION))
                .setVibrate(PrayerNotificationChannel.TRACKING_VIBRATION_PATTERN)
                .setAutoCancel(true)
                .setContentIntent(contentPendingIntent)
                .addAction(
                    0,
                    resContext.getString(R.string.notif_tracking_action_prayed),
                    markPendingIntent
                )
                .build()

            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            manager?.notify(notifId, notification)
        }

        suspend fun postQuranWirdNotification(
            context: Context,
            isTest: Boolean = false
        ) {
            if (!hasNotificationPermission(context)) return

            val appContext = context.applicationContext
            val entryPoint = EntryPointAccessors.fromApplication(
                appContext,
                ReceiverEntryPoint::class.java
            )
            val settings = entryPoint.settingsRepository().getSnapshot()
            PrayerNotificationChannel.ensureChannelsCreated(appContext, settings.appLanguage)
            val (resContext, locale) = LocaleHelper.localizedContextAndLocale(
                appContext,
                settings.appLanguage
            )

            val catalog = entryPoint.quranRepository().getCatalog()
            val slice = QuranWirdCalculator.buildDailyWirdSlice(
                catalog = catalog,
                cursorAyahId = settings.quranWirdCursorAyahId,
                ayahCount = settings.quranWirdAyahCount
            ) ?: return

            val isArabic = ArabicFormatter.isArabicLocale(locale)
            val rangeLabel = QuranWirdCalculator.formatWirdRangeSummary(slice, locale, isArabic)
            val snippet = QuranWirdCalculator.buildVersePreviewText(slice)
            val pageStr = ArabicFormatter.formatNumber(slice.startAyah.page, locale)
            val pctStr = ArabicFormatter.formatNumber(slice.completionPercent, locale)

            val title = resContext.getString(R.string.notif_quran_wird_title, rangeLabel)
            val body = resContext.getString(
                R.string.notif_quran_wird_body,
                snippet,
                rangeLabel,
                pageStr,
                pctStr
            )

            val notifId = if (isTest) {
                TEST_QURAN_WIRD_NOTIF_ID
            } else {
                PrayerAlarmScheduler.QURAN_WIRD_REQUEST_CODE
            }

            val openIntent = Intent(appContext, MainActivity::class.java).apply {
                action = "com.islamic.tasbih.notif.OPEN_QURAN_WIRD"
                data = Uri.parse("islamic-tasbih://notif/quran_wird")
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP
                putExtra(MainActivity.EXTRA_OPEN_ROUTE, ROUTE_QURAN)
                putExtra(MainActivity.EXTRA_QURAN_TARGET, QuranLaunchTarget.OPEN_DAILY_WIRD.name)
            }
            val openPendingIntent = PendingIntent.getActivity(
                appContext,
                notifId,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val markDoneIntent = Intent(appContext, PrayerAlarmReceiver::class.java).apply {
                action = ACTION_MARK_WIRD_COMPLETE
                putExtra(EXTRA_NOTIFICATION_ID, notifId)
                putExtra(EXTRA_NEXT_WIRD_CURSOR_ID, slice.nextCursorAyahId)
            }
            val markDonePendingIntent = PendingIntent.getBroadcast(
                appContext,
                notifId + 500,
                markDoneIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val notification = NotificationCompat.Builder(
                appContext,
                PrayerNotificationChannel.QURAN_WIRD_CHANNEL_ID
            )
                .setSmallIcon(R.drawable.ic_notif_crescent)
                .setContentTitle(title)
                .setContentText(snippet)
                .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setCategory(NotificationCompat.CATEGORY_REMINDER)
                .setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION))
                .setVibrate(PrayerNotificationChannel.TRACKING_VIBRATION_PATTERN)
                .setAutoCancel(true)
                .setContentIntent(openPendingIntent)
                .addAction(
                    0,
                    resContext.getString(R.string.notif_quran_wird_action_read),
                    openPendingIntent
                )
                .addAction(
                    0,
                    resContext.getString(R.string.notif_quran_wird_action_done),
                    markDonePendingIntent
                )
                .build()

            val manager = appContext.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            manager?.notify(notifId, notification)
        }

        fun postDhikrReminderNotification(
            context: Context,
            reminderId: Long,
            title: String,
            dhikrText: String,
            soundMode: String = com.islamic.tasbih.data.local.entity.DhikrReminder.SOUND_SYSTEM_DEFAULT,
            customSoundUri: String? = null,
            customSoundTitle: String? = null,
            appLanguage: AppLanguage? = null
        ) {
            if (!hasNotificationPermission(context)) return
            val cleanText = dhikrText.trim()
            if (cleanText.isEmpty()) return

            val resolvedLanguage = resolveLanguage(context, appLanguage)
            val channelId = PrayerNotificationChannel.ensureDhikrReminderChannel(
                context = context,
                soundMode = soundMode,
                customSoundUri = customSoundUri,
                customSoundTitle = customSoundTitle,
                appLanguage = resolvedLanguage
            )
            val (resContext, _) = LocaleHelper.localizedContextAndLocale(context, resolvedLanguage)

            val notifId = DhikrReminderCalculator.notificationId(reminderId)
            val notifTitle = title.trim().ifBlank {
                resContext.getString(R.string.notif_dhikr_reminder_default_title)
            }

            val openTasbihIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP
                putExtra(MainActivity.EXTRA_OPEN_ROUTE, ROUTE_TASBIH)
            }
            val openTasbihPending = PendingIntent.getActivity(
                context,
                notifId,
                openTasbihIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val openAdhkarIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP
                putExtra(MainActivity.EXTRA_OPEN_ROUTE, ROUTE_ADHKAR)
            }
            val openAdhkarPending = PendingIntent.getActivity(
                context,
                notifId + 1,
                openAdhkarIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val legacySoundUri: Uri? = when (soundMode) {
                com.islamic.tasbih.data.local.entity.DhikrReminder.SOUND_SILENT -> null
                com.islamic.tasbih.data.local.entity.DhikrReminder.SOUND_APP_CHIME ->
                    PrayerNotificationChannel.soundUri(context, AdhanSoundOption.SHORT_CHIME)
                com.islamic.tasbih.data.local.entity.DhikrReminder.SOUND_CUSTOM_URI ->
                    customSoundUri?.takeIf { it.isNotBlank() }?.let { runCatching { Uri.parse(it) }.getOrNull() }
                        ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                else -> RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            }

            val builder = NotificationCompat.Builder(context, channelId)
                .setSmallIcon(R.drawable.ic_notif_crescent)
                .setContentTitle(notifTitle)
                .setContentText(cleanText)
                .setStyle(NotificationCompat.BigTextStyle().bigText(cleanText))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setCategory(NotificationCompat.CATEGORY_REMINDER)
                .setVibrate(PrayerNotificationChannel.TRACKING_VIBRATION_PATTERN)
                .setAutoCancel(true)
                .setContentIntent(openAdhkarPending)
                .addAction(
                    0,
                    resContext.getString(R.string.notif_dhikr_reminder_action_tasbih),
                    openTasbihPending
                )

            if (legacySoundUri != null) {
                builder.setSound(legacySoundUri)
            } else {
                builder.setSilent(true)
            }

            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            manager?.notify(notifId, builder.build())
        }

        private const val ROUTE_PRAYER = "prayer"
        private const val ROUTE_TASBIH = "tasbih"
        private const val ROUTE_ADHKAR = "adhkar"
    }
}
