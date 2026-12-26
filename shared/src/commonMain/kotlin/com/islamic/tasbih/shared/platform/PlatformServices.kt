package com.islamic.tasbih.shared.platform

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import com.islamic.tasbih.shared.domain.model.SharedDhikrReminder

expect fun createSharedDataStore(): DataStore<Preferences>

expect class PlatformHaptics() {
    fun tap()
    fun goalReached()
}

expect class PlatformSpeechReader() {
    fun speak(text: String, isArabic: Boolean)
    fun stop()
}

expect class PlatformNotificationScheduler() {
    fun requestPermissionIfNeeded()
    fun scheduleDhikrReminder(reminder: SharedDhikrReminder)
    fun cancelDhikrReminder(id: Long)
}
