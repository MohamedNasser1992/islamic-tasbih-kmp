package com.islamic.tasbih.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.islamic.tasbih.data.local.entity.PrayerLogEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface PrayerLogDao {
    @Query("SELECT * FROM prayer_logs WHERE dateIso = :dateIso")
    fun observeForDate(dateIso: String): Flow<List<PrayerLogEntity>>

    @Query("SELECT * FROM prayer_logs WHERE dateIso BETWEEN :startIso AND :endIso ORDER BY dateIso ASC")
    fun observeRange(startIso: String, endIso: String): Flow<List<PrayerLogEntity>>

    @Query("SELECT * FROM prayer_logs WHERE dateIso <= :endIso ORDER BY dateIso ASC")
    fun observeUpTo(endIso: String): Flow<List<PrayerLogEntity>>

    @Query("SELECT * FROM prayer_logs WHERE dateIso = :dateIso AND prayerKey = :prayerKey LIMIT 1")
    suspend fun getForDateAndPrayer(dateIso: String, prayerKey: String): PrayerLogEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(log: PrayerLogEntity)

    @Query("DELETE FROM prayer_logs WHERE dateIso = :dateIso AND prayerKey = :prayerKey")
    suspend fun delete(dateIso: String, prayerKey: String)
}
