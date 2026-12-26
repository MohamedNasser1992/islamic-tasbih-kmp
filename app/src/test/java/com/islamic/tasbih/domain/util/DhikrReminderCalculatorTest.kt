package com.islamic.tasbih.domain.util

import com.islamic.tasbih.data.local.entity.DhikrReminder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDateTime
import java.time.LocalTime

class DhikrReminderCalculatorTest {

    @Test
    fun `dailyTriggerTimes spaces repeats correctly and stops before midnight`() {
        val times = DhikrReminderCalculator.dailyTriggerTimes(
            startHour = 8,
            startMinute = 0,
            repeatCountPerDay = 3,
            intervalMinutes = 120
        )
        assertEquals(
            listOf(LocalTime.of(8, 0), LocalTime.of(10, 0), LocalTime.of(12, 0)),
            times
        )

        val lateTimes = DhikrReminderCalculator.dailyTriggerTimes(
            startHour = 21,
            startMinute = 30,
            repeatCountPerDay = 4,
            intervalMinutes = 120
        )
        assertEquals(
            listOf(LocalTime.of(21, 30), LocalTime.of(23, 30)),
            lateTimes
        )
    }

    @Test
    fun `nextTriggerDateTime picks next repeat today or skips unselected days`() {
        // Saturday 2026-12-26 at 09:00
        val saturdayMorning = LocalDateTime.of(2026, 12, 26, 9, 0)
        val reminder = DhikrReminder(
            id = 1,
            dhikrText = "سبحان الله وبحمده",
            startHour = 8,
            startMinute = 0,
            repeatCountPerDay = 3,
            intervalMinutes = 120,
            daysOfWeekMask = DhikrReminderCalculator.maskForDays(
                listOf(DayOfWeek.SATURDAY, DayOfWeek.MONDAY)
            ),
            isEnabled = true
        )

        // 08:00 passed, next repeat today is 10:00
        assertEquals(
            LocalDateTime.of(2026, 12, 26, 10, 0),
            DhikrReminderCalculator.nextTriggerDateTime(reminder, saturdayMorning)
        )

        // After all Saturday repeats (13:00), skips Sunday -> lands on Monday 08:00
        val saturdayAfternoon = LocalDateTime.of(2026, 12, 26, 13, 0)
        assertEquals(
            LocalDateTime.of(2026, 12, 28, 8, 0),
            DhikrReminderCalculator.nextTriggerDateTime(reminder, saturdayAfternoon)
        )
    }

    @Test
    fun `disabled reminder or empty day mask returns null`() {
        val now = LocalDateTime.of(2026, 12, 26, 9, 0)
        val disabled = DhikrReminder(id = 2, dhikrText = "أستغفر الله", isEnabled = false)
        val noDays = DhikrReminder(id = 3, dhikrText = "أستغفر الله", daysOfWeekMask = 0)

        assertNull(DhikrReminderCalculator.nextTriggerDateTime(disabled, now))
        assertNull(DhikrReminderCalculator.nextTriggerDateTime(noDays, now))

        val toggled = DhikrReminderCalculator.toggleDay(DhikrReminder.ALL_DAYS_MASK, DayOfWeek.FRIDAY)
        assertFalse(DhikrReminderCalculator.isDaySelected(toggled, DayOfWeek.FRIDAY))
        assertTrue(DhikrReminderCalculator.isDaySelected(toggled, DayOfWeek.SATURDAY))
    }

    @Test
    fun `resolveDhikrReminderChannelId maps each sound mode and custom URI deterministically`() {
        assertEquals(
            com.islamic.tasbih.notification.PrayerNotificationChannel.DHIKR_REMINDER_CHANNEL_ID,
            com.islamic.tasbih.notification.PrayerNotificationChannel.resolveDhikrReminderChannelId(
                DhikrReminder.SOUND_SYSTEM_DEFAULT,
                null
            )
        )
        assertEquals(
            com.islamic.tasbih.notification.PrayerNotificationChannel.DHIKR_REMINDER_CHIME_CHANNEL_ID,
            com.islamic.tasbih.notification.PrayerNotificationChannel.resolveDhikrReminderChannelId(
                DhikrReminder.SOUND_APP_CHIME,
                null
            )
        )
        assertEquals(
            com.islamic.tasbih.notification.PrayerNotificationChannel.DHIKR_REMINDER_SILENT_CHANNEL_ID,
            com.islamic.tasbih.notification.PrayerNotificationChannel.resolveDhikrReminderChannelId(
                DhikrReminder.SOUND_SILENT,
                null
            )
        )
        val uriChannel = com.islamic.tasbih.notification.PrayerNotificationChannel.resolveDhikrReminderChannelId(
            DhikrReminder.SOUND_CUSTOM_URI,
            "content://media/internal/audio/media/42"
        )
        assertTrue(uriChannel.startsWith("dhikr_custom_uri_"))
        assertEquals(
            com.islamic.tasbih.notification.PrayerNotificationChannel.DHIKR_REMINDER_CHANNEL_ID,
            com.islamic.tasbih.notification.PrayerNotificationChannel.resolveDhikrReminderChannelId(
                DhikrReminder.SOUND_CUSTOM_URI,
                ""
            )
        )
    }
}
