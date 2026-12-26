package com.islamic.tasbih.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Persists the main (free) Tasbih counter state, user-configurable daily goal,
 * and cumulative daily count across app restarts.
 */
@Entity(tableName = "tasbih_state")
data class TasbihStateEntity(
    @PrimaryKey val id: Int = 1,
    val currentCount: Int = 0,
    val dailyGoal: Int = 33,
    val todayTotal: Int = 0,
    val todayDateKey: String = "",
    val updatedAtMillis: Long = System.currentTimeMillis()
)

