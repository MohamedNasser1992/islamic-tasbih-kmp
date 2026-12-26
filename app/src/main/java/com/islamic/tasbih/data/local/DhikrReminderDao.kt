package com.islamic.tasbih.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.islamic.tasbih.data.local.entity.DhikrReminder
import kotlinx.coroutines.flow.Flow

@Dao
interface DhikrReminderDao {
    @Query("SELECT * FROM dhikr_reminders ORDER BY startHour ASC, startMinute ASC, createdAt DESC")
    fun observeAll(): Flow<List<DhikrReminder>>

    @Query("SELECT * FROM dhikr_reminders")
    suspend fun getAllOnce(): List<DhikrReminder>

    @Query("SELECT * FROM dhikr_reminders WHERE isEnabled = 1")
    suspend fun getEnabledOnce(): List<DhikrReminder>

    @Query("SELECT * FROM dhikr_reminders WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): DhikrReminder?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(reminder: DhikrReminder): Long

    @Update
    suspend fun update(reminder: DhikrReminder)

    @Query("UPDATE dhikr_reminders SET isEnabled = :enabled WHERE id = :id")
    suspend fun setEnabled(id: Long, enabled: Boolean)

    @Query("DELETE FROM dhikr_reminders WHERE id = :id")
    suspend fun deleteById(id: Long)
}
