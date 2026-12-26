package com.islamic.tasbih.data.local.entity

import androidx.room.Entity

/**
 * Tracks a single obligatory prayer completion status for a specific ISO calendar date ("yyyy-MM-dd").
 */
@Entity(
    tableName = "prayer_logs",
    primaryKeys = ["dateIso", "prayerKey"]
)
data class PrayerLogEntity(
    val dateIso: String,
    val prayerKey: String,
    val status: String,
    val updatedAtMillis: Long
)
