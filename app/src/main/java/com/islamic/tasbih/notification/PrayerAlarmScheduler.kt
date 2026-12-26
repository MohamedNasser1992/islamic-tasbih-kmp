package com.islamic.tasbih.notification

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.islamic.tasbih.data.local.entity.CachedPrayerTime
import com.islamic.tasbih.data.local.entity.DhikrReminder
import com.islamic.tasbih.data.repository.DhikrReminderRepository
import com.islamic.tasbih.data.repository.PrayerTimeRepository
import com.islamic.tasbih.data.repository.SettingsRepository
import com.islamic.tasbih.domain.model.PrayerName
import com.islamic.tasbih.domain.util.DhikrReminderCalculator
import com.islamic.tasbih.domain.util.PrayerTimeParser
import com.islamic.tasbih.domain.util.QuranWirdCalculator
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PrayerAlarmScheduler @Inject constructor(
    @ApplicationContext private val context: Context,
    private val prayerTimeRepository: PrayerTimeRepository,
    private val settingsRepository: SettingsRepository,
    private val dhikrReminderRepository: DhikrReminderRepository
) {
    companion object {
        const val EXTRA_PRAYER_KEY = "extra_prayer_key"
        const val EXTRA_PRAYER_TIME = "extra_prayer_time"
        const val EXTRA_IS_TEST = "extra_is_test"
        const val EXTRA_IS_TRACKING_REMINDER = "extra_is_tracking_reminder"
        const val EXTRA_IS_QURAN_WIRD = "extra_is_quran_wird"
        const val EXTRA_IS_DHIKR_REMINDER = "extra_is_dhikr_reminder"
        const val EXTRA_DHIKR_REMINDER_ID = "extra_dhikr_reminder_id"
        const val EXTRA_DHIKR_REMINDER_TITLE = "extra_dhikr_reminder_title"
        const val EXTRA_DHIKR_REMINDER_TEXT = "extra_dhikr_reminder_text"
        const val EXTRA_DHIKR_REMINDER_SOUND_MODE = "extra_dhikr_reminder_sound_mode"
        const val EXTRA_DHIKR_REMINDER_SOUND_URI = "extra_dhikr_reminder_sound_uri"
        const val EXTRA_DHIKR_REMINDER_SOUND_TITLE = "extra_dhikr_reminder_sound_title"
        const val EXTRA_TARGET_DATE_ISO = "extra_target_date_iso"
        const val TRACKING_REMINDER_DELAY_MINUTES = 30L
        const val QURAN_WIRD_REQUEST_CODE = 3001
        private const val TEST_ALARM_REQUEST_CODE = 9901
        private const val TEST_TRACKING_REMINDER_REQUEST_CODE = 9902
        private const val TEST_QURAN_WIRD_REQUEST_CODE = 9903

        fun resolveNextTrackingReminderDateTime(
            prayer: PrayerName,
            todayCache: CachedPrayerTime,
            tomorrowCache: CachedPrayerTime?,
            now: LocalDateTime
        ): Pair<LocalDate, LocalDateTime>? {
            val todayDate = runCatching {
                LocalDate.parse(todayCache.dateKey, PrayerTimeParser.apiDateFormatter)
            }.getOrElse { now.toLocalDate() }

            val todayTime = timeForPrayer(todayCache, prayer) ?: return null
            val todayReminder = LocalDateTime.of(todayDate, todayTime)
                .plusMinutes(TRACKING_REMINDER_DELAY_MINUTES)
            if (todayReminder.isAfter(now.plusSeconds(5))) {
                return todayDate to todayReminder
            }

            val tomorrowTime = tomorrowCache?.let { timeForPrayer(it, prayer) } ?: todayTime
            val tomorrowDate = todayDate.plusDays(1)
            val tomorrowReminder = LocalDateTime.of(tomorrowDate, tomorrowTime)
                .plusMinutes(TRACKING_REMINDER_DELAY_MINUTES)
            return if (tomorrowReminder.isAfter(now)) tomorrowDate to tomorrowReminder else null
        }

        fun timeForPrayer(cache: CachedPrayerTime, prayer: PrayerName): LocalTime? {
            val raw = when (prayer) {
                PrayerName.FAJR -> cache.fajr
                PrayerName.DHUHR -> cache.dhuhr
                PrayerName.ASR -> cache.asr
                PrayerName.MAGHRIB -> cache.maghrib
                PrayerName.ISHA -> cache.isha
                PrayerName.SUNRISE -> return null
            }
            return PrayerTimeParser.parseLocalTime(raw)
        }
    }

    private val alarmManager: AlarmManager?
        get() = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager

    fun canScheduleExactAlarms(): Boolean {
        val manager = alarmManager ?: return false
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            manager.canScheduleExactAlarms()
        } else {
            true
        }
    }

    suspend fun scheduleAllFromCache() {
        val settings = settingsRepository.getSnapshot()
        PrayerNotificationChannel.ensureChannelsCreated(context, settings.appLanguage)
        val todayCache = prayerTimeRepository.getTodayCache()
        val tomorrowCache = prayerTimeRepository.getTomorrowCache()
        val now = LocalDateTime.now()

        if (!settings.adhanNotificationsEnabled || todayCache == null) {
            if (!settings.adhanNotificationsEnabled) cancelAllPrayerAlarms()
        } else {
            for (prayer in PrayerName.obligatoryPrayers) {
                val isEnabled = settings.enabledPrayers[prayer] ?: true
                if (!isEnabled) {
                    cancelPrayerAlarm(prayer)
                    continue
                }

                val triggerDateTime = resolveNextTriggerDateTime(
                    prayer = prayer,
                    todayCache = todayCache,
                    tomorrowCache = tomorrowCache,
                    now = now
                ) ?: continue

                val triggerMillis = triggerDateTime
                    .atZone(ZoneId.systemDefault())
                    .toInstant()
                    .toEpochMilli()

                val timeString = triggerDateTime.toLocalTime().toString().take(5)
                scheduleAlarm(
                    requestCode = prayer.requestCode,
                    prayer = prayer,
                    formattedTime = timeString,
                    triggerAtMillis = triggerMillis,
                    isTest = false,
                    isTrackingReminder = false,
                    targetDateIso = triggerDateTime.toLocalDate().toString()
                )
            }
        }

        // Schedule +30 min post-prayer tracking reminders independently of Adhan sound toggles
        if (!settings.prayerTrackingReminderEnabled || todayCache == null) {
            if (!settings.prayerTrackingReminderEnabled) cancelAllTrackingReminderAlarms()
        } else {
            for (prayer in PrayerName.obligatoryPrayers) {
                val resolved = resolveNextTrackingReminderDateTime(
                    prayer = prayer,
                    todayCache = todayCache,
                    tomorrowCache = tomorrowCache,
                    now = now
                ) ?: continue

                val (targetPrayerDate, reminderDateTime) = resolved
                val triggerMillis = reminderDateTime
                    .atZone(ZoneId.systemDefault())
                    .toInstant()
                    .toEpochMilli()
                val prayerTimeStr = reminderDateTime
                    .minusMinutes(TRACKING_REMINDER_DELAY_MINUTES)
                    .toLocalTime()
                    .toString()
                    .take(5)

                scheduleAlarm(
                    requestCode = prayer.trackingReminderRequestCode,
                    prayer = prayer,
                    formattedTime = prayerTimeStr,
                    triggerAtMillis = triggerMillis,
                    isTest = false,
                    isTrackingReminder = true,
                    targetDateIso = targetPrayerDate.toString()
                )
            }
        }

        // Schedule Daily Quran Wird reminder independently of location/prayer cache
        if (settings.quranWirdEnabled) {
            val nextWirdDateTime = QuranWirdCalculator.computeNextWirdTriggerDateTime(
                hour = settings.quranWirdHour,
                minute = settings.quranWirdMinute,
                now = now
            )
            val triggerMillis = nextWirdDateTime
                .atZone(ZoneId.systemDefault())
                .toInstant()
                .toEpochMilli()
            scheduleAlarm(
                requestCode = QURAN_WIRD_REQUEST_CODE,
                prayer = PrayerName.FAJR,
                formattedTime = "",
                triggerAtMillis = triggerMillis,
                isTest = false,
                isTrackingReminder = false,
                targetDateIso = nextWirdDateTime.toLocalDate().toString(),
                isQuranWird = true
            )
        } else {
            cancelQuranWirdAlarm()
        }

        // Schedule all enabled custom Adhkar & Tasbih multi-alarms
        scheduleAllDhikrReminders(now)
    }

    suspend fun scheduleAllDhikrReminders(now: LocalDateTime = LocalDateTime.now()) {
        val allReminders = dhikrReminderRepository.getAllOnce()
        for (reminder in allReminders) {
            if (reminder.isEnabled) {
                scheduleDhikrReminder(reminder, now)
            } else {
                cancelDhikrReminder(reminder.id)
            }
        }
    }

    fun scheduleDhikrReminder(
        reminder: DhikrReminder,
        now: LocalDateTime = LocalDateTime.now()
    ) {
        val nextTrigger = DhikrReminderCalculator.nextTriggerDateTime(reminder, now)
        if (nextTrigger == null) {
            cancelDhikrReminder(reminder.id)
            return
        }
        val manager = alarmManager ?: return
        val requestCode = DhikrReminderCalculator.alarmRequestCode(reminder.id)
        val intent = Intent(context, PrayerAlarmReceiver::class.java).apply {
            putExtra(EXTRA_IS_DHIKR_REMINDER, true)
            putExtra(EXTRA_DHIKR_REMINDER_ID, reminder.id)
            putExtra(EXTRA_DHIKR_REMINDER_TITLE, reminder.title)
            putExtra(EXTRA_DHIKR_REMINDER_TEXT, reminder.dhikrText)
            putExtra(EXTRA_DHIKR_REMINDER_SOUND_MODE, reminder.soundMode)
            putExtra(EXTRA_DHIKR_REMINDER_SOUND_URI, reminder.customSoundUri)
            putExtra(EXTRA_DHIKR_REMINDER_SOUND_TITLE, reminder.customSoundTitle)
            putExtra(EXTRA_IS_TEST, false)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        ) ?: return

        val triggerAtMillis = nextTrigger
            .atZone(ZoneId.systemDefault())
            .toInstant()
            .toEpochMilli()

        try {
            if (canScheduleExactAlarms()) {
                manager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
            } else {
                manager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
            }
        } catch (_: SecurityException) {
            manager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                pendingIntent
            )
        }
    }

    fun cancelDhikrReminder(reminderId: Long) {
        val manager = alarmManager ?: return
        val requestCode = DhikrReminderCalculator.alarmRequestCode(reminderId)
        val intent = Intent(context, PrayerAlarmReceiver::class.java).apply {
            putExtra(EXTRA_IS_DHIKR_REMINDER, true)
            putExtra(EXTRA_DHIKR_REMINDER_ID, reminderId)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        ) ?: return
        manager.cancel(pendingIntent)
        pendingIntent.cancel()
    }

    fun scheduleTestNotification(delaySeconds: Int = 120) {
        PrayerNotificationChannel.ensureChannelsCreated(context)
        val triggerMillis = System.currentTimeMillis() + delaySeconds * 1000L
        scheduleAlarm(
            requestCode = TEST_ALARM_REQUEST_CODE,
            prayer = PrayerName.DHUHR,
            formattedTime = "",
            triggerAtMillis = triggerMillis,
            isTest = true,
            isTrackingReminder = false,
            targetDateIso = LocalDate.now().toString()
        )
    }

    fun scheduleTestTrackingReminder(delaySeconds: Int = 5) {
        PrayerNotificationChannel.ensureChannelsCreated(context)
        val triggerMillis = System.currentTimeMillis() + delaySeconds * 1000L
        scheduleAlarm(
            requestCode = TEST_TRACKING_REMINDER_REQUEST_CODE,
            prayer = PrayerName.DHUHR,
            formattedTime = LocalTime.now().toString().take(5),
            triggerAtMillis = triggerMillis,
            isTest = true,
            isTrackingReminder = true,
            targetDateIso = LocalDate.now().toString()
        )
    }

    fun cancelAllPrayerAlarms() {
        for (prayer in PrayerName.obligatoryPrayers) {
            cancelPrayerAlarm(prayer)
        }
    }

    fun cancelAllTrackingReminderAlarms() {
        for (prayer in PrayerName.obligatoryPrayers) {
            cancelTrackingReminderAlarm(prayer)
        }
    }

    fun cancelPrayerAlarm(prayer: PrayerName) {
        cancelByRequestCode(prayer.requestCode, prayer, isTrackingReminder = false)
    }

    fun cancelTrackingReminderAlarm(prayer: PrayerName) {
        cancelByRequestCode(prayer.trackingReminderRequestCode, prayer, isTrackingReminder = true)
    }

    fun cancelQuranWirdAlarm() {
        cancelByRequestCode(QURAN_WIRD_REQUEST_CODE, PrayerName.FAJR, isTrackingReminder = false, isQuranWird = true)
    }

    private fun cancelByRequestCode(
        requestCode: Int,
        prayer: PrayerName,
        isTrackingReminder: Boolean,
        isQuranWird: Boolean = false
    ) {
        val manager = alarmManager ?: return
        val pendingIntent = buildPendingIntent(
            requestCode = requestCode,
            prayer = prayer,
            formattedTime = "",
            isTest = false,
            isTrackingReminder = isTrackingReminder,
            targetDateIso = "",
            flags = PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
            isQuranWird = isQuranWird
        ) ?: return
        manager.cancel(pendingIntent)
        pendingIntent.cancel()
    }

    private fun scheduleAlarm(
        requestCode: Int,
        prayer: PrayerName,
        formattedTime: String,
        triggerAtMillis: Long,
        isTest: Boolean,
        isTrackingReminder: Boolean,
        targetDateIso: String,
        isQuranWird: Boolean = false
    ) {
        val manager = alarmManager ?: return
        val pendingIntent = buildPendingIntent(
            requestCode = requestCode,
            prayer = prayer,
            formattedTime = formattedTime,
            isTest = isTest,
            isTrackingReminder = isTrackingReminder,
            targetDateIso = targetDateIso,
            flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            isQuranWird = isQuranWird
        ) ?: return

        val allowExact = canScheduleExactAlarms()
        try {
            if (allowExact) {
                manager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
            } else {
                // Graceful fallback when SCHEDULE_EXACT_ALARM is denied on Android 12+
                manager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
            }
        } catch (_: SecurityException) {
            manager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                pendingIntent
            )
        }
    }

    private fun buildPendingIntent(
        requestCode: Int,
        prayer: PrayerName,
        formattedTime: String,
        isTest: Boolean,
        isTrackingReminder: Boolean,
        targetDateIso: String,
        flags: Int,
        isQuranWird: Boolean = false
    ): PendingIntent? {
        val intent = Intent(context, PrayerAlarmReceiver::class.java).apply {
            putExtra(EXTRA_PRAYER_KEY, prayer.key)
            putExtra(EXTRA_PRAYER_TIME, formattedTime)
            putExtra(EXTRA_IS_TEST, isTest)
            putExtra(EXTRA_IS_TRACKING_REMINDER, isTrackingReminder)
            putExtra(EXTRA_IS_QURAN_WIRD, isQuranWird)
            putExtra(EXTRA_TARGET_DATE_ISO, targetDateIso)
        }
        return PendingIntent.getBroadcast(context, requestCode, intent, flags)
    }

    private fun resolveNextTriggerDateTime(
        prayer: PrayerName,
        todayCache: CachedPrayerTime,
        tomorrowCache: CachedPrayerTime?,
        now: LocalDateTime
    ): LocalDateTime? {
        val todayDate = runCatching {
            LocalDate.parse(todayCache.dateKey, PrayerTimeParser.apiDateFormatter)
        }.getOrElse { now.toLocalDate() }

        val todayTime = timeForPrayer(todayCache, prayer) ?: return null
        val todayCandidate = LocalDateTime.of(todayDate, todayTime)
        if (todayCandidate.isAfter(now.plusSeconds(5))) {
            return todayCandidate
        }

        val tomorrowTime = tomorrowCache?.let { timeForPrayer(it, prayer) } ?: todayTime
        val tomorrowDate = todayDate.plusDays(1)
        val tomorrowCandidate = LocalDateTime.of(tomorrowDate, tomorrowTime)
        return if (tomorrowCandidate.isAfter(now)) tomorrowCandidate else null
    }
}
