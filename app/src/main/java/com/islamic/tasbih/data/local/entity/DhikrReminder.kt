package com.islamic.tasbih.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "dhikr_reminders")
data class DhikrReminder(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String = "",
    val dhikrText: String,
    val startHour: Int = 8,
    val startMinute: Int = 0,
    val repeatCountPerDay: Int = 1,
    val intervalMinutes: Int = 120,
    val daysOfWeekMask: Int = ALL_DAYS_MASK,
    val isEnabled: Boolean = true,
    val createdAt: Long = System.currentTimeMillis(),
    val soundMode: String = SOUND_SYSTEM_DEFAULT,
    val customSoundUri: String? = null,
    val customSoundTitle: String? = null
) {
    companion object {
        const val ALL_DAYS_MASK: Int = 0b1111111 // All 7 days (Mon=bit0 .. Sun=bit6)
        const val SOUND_SYSTEM_DEFAULT = "system_default"
        const val SOUND_APP_CHIME = "app_chime"
        const val SOUND_CUSTOM_URI = "custom_uri"
        const val SOUND_SILENT = "silent"
    }
}
