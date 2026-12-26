package com.islamic.tasbih.shared.platform

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import com.islamic.tasbih.shared.domain.model.SharedDhikrReminder
import com.islamic.tasbih.shared.domain.util.SharedDhikrReminderCalculator
import kotlinx.cinterop.ExperimentalForeignApi
import okio.Path.Companion.toPath
import platform.AVFAudio.AVSpeechBoundary
import platform.AVFAudio.AVSpeechSynthesisVoice
import platform.AVFAudio.AVSpeechSynthesizer
import platform.AVFAudio.AVSpeechUtterance
import platform.Foundation.NSDateComponents
import platform.Foundation.NSDocumentDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSUserDomainMask
import platform.UIKit.UIImpactFeedbackGenerator
import platform.UIKit.UIImpactFeedbackStyle
import platform.UIKit.UINotificationFeedbackGenerator
import platform.UIKit.UINotificationFeedbackType
import platform.UserNotifications.UNAuthorizationOptionAlert
import platform.UserNotifications.UNAuthorizationOptionBadge
import platform.UserNotifications.UNAuthorizationOptionSound
import platform.UserNotifications.UNCalendarNotificationTrigger
import platform.UserNotifications.UNMutableNotificationContent
import platform.UserNotifications.UNNotificationRequest
import platform.UserNotifications.UNNotificationSound
import platform.UserNotifications.UNUserNotificationCenter

private var iosDataStore: DataStore<Preferences>? = null

@OptIn(ExperimentalForeignApi::class)
actual fun createSharedDataStore(): DataStore<Preferences> {
    iosDataStore?.let { return it }
    val dir = NSFileManager.defaultManager.URLForDirectory(
        directory = NSDocumentDirectory,
        inDomain = NSUserDomainMask,
        appropriateForURL = null,
        create = true,
        error = null
    )
    val path = "${requireNotNull(dir?.path)}/shared_tasbih_kmp.preferences_pb"
    return PreferenceDataStoreFactory.createWithPath(
        produceFile = { path.toPath() }
    ).also { iosDataStore = it }
}

actual class PlatformHaptics actual constructor() {
    actual fun tap() {
        val gen = UIImpactFeedbackGenerator(UIImpactFeedbackStyle.UIImpactFeedbackStyleMedium)
        gen.prepare()
        gen.impactOccurred()
    }

    actual fun goalReached() {
        val gen = UINotificationFeedbackGenerator()
        gen.prepare()
        gen.notificationOccurred(UINotificationFeedbackType.UINotificationFeedbackTypeSuccess)
    }
}

actual class PlatformSpeechReader actual constructor() {
    private val synthesizer = AVSpeechSynthesizer()

    actual fun speak(text: String, isArabic: Boolean) {
        if (synthesizer.isSpeaking()) {
            synthesizer.stopSpeakingAtBoundary(AVSpeechBoundary.AVSpeechBoundaryImmediate)
        }
        val utterance = AVSpeechUtterance.speechUtteranceWithString(text)
        utterance.voice = AVSpeechSynthesisVoice.voiceWithLanguage(
            if (isArabic) "ar-SA" else "en-US"
        )
        utterance.rate = 0.46f
        synthesizer.speakUtterance(utterance)
    }

    actual fun stop() {
        if (synthesizer.isSpeaking()) {
            synthesizer.stopSpeakingAtBoundary(AVSpeechBoundary.AVSpeechBoundaryImmediate)
        }
    }
}

actual class PlatformNotificationScheduler actual constructor() {
    actual fun requestPermissionIfNeeded() {
        val center = UNUserNotificationCenter.currentNotificationCenter()
        center.requestAuthorizationWithOptions(
            options = UNAuthorizationOptionAlert or UNAuthorizationOptionSound or UNAuthorizationOptionBadge
        ) { _, _ -> }
    }

    actual fun scheduleDhikrReminder(reminder: SharedDhikrReminder) {
        cancelDhikrReminder(reminder.id)
        if (!SharedDhikrReminderCalculator.isEnabledAndScheduled(reminder)) return

        val center = UNUserNotificationCenter.currentNotificationCenter()
        val times = SharedDhikrReminderCalculator.dailyTriggerTimes(
            startHour = reminder.startHour,
            startMinute = reminder.startMinute,
            repeatCountPerDay = reminder.repeatCountPerDay,
            intervalMinutes = reminder.intervalMinutes
        )

        times.forEachIndexed { index, localTime ->
            val content = UNMutableNotificationContent().apply {
                setTitle(reminder.title.ifBlank { "تذكير بالذكر والتسبيح" })
                setBody(reminder.dhikrText)
                if (reminder.soundMode != SharedDhikrReminder.SOUND_SILENT) {
                    setSound(UNNotificationSound.defaultSound())
                }
            }
            val dateComponents = NSDateComponents().apply {
                hour = localTime.hour.toLong()
                minute = localTime.minute.toLong()
            }
            val trigger = UNCalendarNotificationTrigger.triggerWithDateMatchingComponents(
                dateComponents = dateComponents,
                repeats = true
            )
            val request = UNNotificationRequest.requestWithIdentifier(
                identifier = "dhikr_reminder_${reminder.id}_$index",
                content = content,
                trigger = trigger
            )
            center.addNotificationRequest(request, withCompletionHandler = null)
        }
    }

    actual fun cancelDhikrReminder(id: Long) {
        val ids = (0 until 24).map { "dhikr_reminder_${id}_$it" }
        UNUserNotificationCenter.currentNotificationCenter()
            .removePendingNotificationRequestsWithIdentifiers(ids)
    }
}
