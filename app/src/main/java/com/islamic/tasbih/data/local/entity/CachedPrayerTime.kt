package com.islamic.tasbih.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Caches prayer times for a single slot ("today" or "tomorrow") so the app works offline
 * without storing any historical location trail.
 */
@Entity(tableName = "cached_prayer_times")
data class CachedPrayerTime(
    @PrimaryKey val slotKey: String,
    val dateKey: String,
    val fajr: String,
    val sunrise: String,
    val dhuhr: String,
    val asr: String,
    val maghrib: String,
    val isha: String,
    val methodId: Int,
    val methodName: String,
    val locationLabel: String,
    val hijriDay: Int,
    val hijriMonthNumber: Int,
    val hijriMonthAr: String,
    val hijriMonthEn: String,
    val hijriYear: Int,
    val fetchedAtMillis: Long
)

