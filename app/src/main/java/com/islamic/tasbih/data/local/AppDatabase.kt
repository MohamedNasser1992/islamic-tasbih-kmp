package com.islamic.tasbih.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import com.islamic.tasbih.data.local.entity.CachedPrayerTime
import com.islamic.tasbih.data.local.entity.Dhikr
import com.islamic.tasbih.data.local.entity.DhikrReminder
import com.islamic.tasbih.data.local.entity.PrayerLogEntity
import com.islamic.tasbih.data.local.entity.QuranBookmarkEntity
import com.islamic.tasbih.data.local.entity.TasbihStateEntity

@Database(
    entities = [
        Dhikr::class,
        CachedPrayerTime::class,
        TasbihStateEntity::class,
        PrayerLogEntity::class,
        QuranBookmarkEntity::class,
        DhikrReminder::class
    ],
    version = 4,
    exportSchema = true
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun dhikrDao(): DhikrDao
    abstract fun prayerTimeDao(): PrayerTimeDao
    abstract fun tasbihDao(): TasbihDao
    abstract fun prayerLogDao(): PrayerLogDao
    abstract fun quranBookmarkDao(): QuranBookmarkDao
    abstract fun dhikrReminderDao(): DhikrReminderDao
}

