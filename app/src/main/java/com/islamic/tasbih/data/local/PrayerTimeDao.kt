package com.islamic.tasbih.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.islamic.tasbih.data.local.entity.CachedPrayerTime
import kotlinx.coroutines.flow.Flow

@Dao
interface PrayerTimeDao {
    @Query("SELECT * FROM cached_prayer_times WHERE slotKey = :slotKey LIMIT 1")
    fun observeBySlot(slotKey: String): Flow<CachedPrayerTime?>

    @Query("SELECT * FROM cached_prayer_times WHERE slotKey = :slotKey LIMIT 1")
    suspend fun getBySlot(slotKey: String): CachedPrayerTime?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: CachedPrayerTime)

    @Query("DELETE FROM cached_prayer_times")
    suspend fun clearAll()
}

