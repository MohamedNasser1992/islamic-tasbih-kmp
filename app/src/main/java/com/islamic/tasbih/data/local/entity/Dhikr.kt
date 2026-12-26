package com.islamic.tasbih.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Room entity representing a Dhikr entry (built-in or user-defined).
 * Schema matches the specification so progress persists per dhikr independently.
 */
@Entity(tableName = "adhkar")
data class Dhikr(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val text: String,
    val targetCount: Int = 33,
    val currentCount: Int = 0,
    val category: String = "general",
    val isBuiltIn: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

