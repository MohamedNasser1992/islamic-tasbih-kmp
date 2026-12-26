package com.islamic.tasbih.di

import android.content.Context
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.islamic.tasbih.BuildConfig
import com.islamic.tasbih.data.local.AppDatabase
import com.islamic.tasbih.data.local.BuiltInAdhkar
import com.islamic.tasbih.data.local.DhikrDao
import com.islamic.tasbih.data.local.DhikrReminderDao
import com.islamic.tasbih.data.local.PrayerLogDao
import com.islamic.tasbih.data.local.PrayerTimeDao
import com.islamic.tasbih.data.local.QuranBookmarkDao
import com.islamic.tasbih.data.local.TasbihDao
import com.islamic.tasbih.data.remote.AlAdhanApi
import com.islamic.tasbih.data.remote.QuranFoundationApi
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit
import javax.inject.Named
import javax.inject.Provider
import javax.inject.Singleton

/**
 * Dependency Injection via Hilt.
 * Chosen over manual DI to cleanly scope Room DAOs, DataStore, Retrofit, AlarmScheduler,
 * and ViewModels across Application, BroadcastReceiver EntryPoints, and Compose NavGraph.
 */
@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    private const val AL_ADHAN_BASE_URL = "https://api.aladhan.com/"
    private const val QURAN_FOUNDATION_BASE_URL = "https://api.quran.com/"

    private val MIGRATION_1_2 = object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `prayer_logs` (
                    `dateIso` TEXT NOT NULL,
                    `prayerKey` TEXT NOT NULL,
                    `status` TEXT NOT NULL,
                    `updatedAtMillis` INTEGER NOT NULL,
                    PRIMARY KEY(`dateIso`, `prayerKey`)
                )
                """.trimIndent()
            )
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `quran_bookmarks` (
                    `surahNumber` INTEGER NOT NULL,
                    `ayahNumber` INTEGER NOT NULL,
                    `pageNumber` INTEGER NOT NULL,
                    `surahNameAr` TEXT NOT NULL,
                    `createdAtMillis` INTEGER NOT NULL,
                    PRIMARY KEY(`surahNumber`, `ayahNumber`)
                )
                """.trimIndent()
            )
        }
    }

    private val MIGRATION_2_3 = object : Migration(2, 3) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `dhikr_reminders` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `title` TEXT NOT NULL,
                    `dhikrText` TEXT NOT NULL,
                    `startHour` INTEGER NOT NULL,
                    `startMinute` INTEGER NOT NULL,
                    `repeatCountPerDay` INTEGER NOT NULL,
                    `intervalMinutes` INTEGER NOT NULL,
                    `daysOfWeekMask` INTEGER NOT NULL,
                    `isEnabled` INTEGER NOT NULL,
                    `createdAt` INTEGER NOT NULL
                )
                """.trimIndent()
            )
        }
    }

    private val MIGRATION_3_4 = object : Migration(3, 4) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                "ALTER TABLE `dhikr_reminders` ADD COLUMN `soundMode` TEXT NOT NULL DEFAULT 'system_default'"
            )
            db.execSQL(
                "ALTER TABLE `dhikr_reminders` ADD COLUMN `customSoundUri` TEXT"
            )
            db.execSQL(
                "ALTER TABLE `dhikr_reminders` ADD COLUMN `customSoundTitle` TEXT"
            )
        }
    }

    @Provides
    @Singleton
    fun provideDatabase(
        @ApplicationContext context: Context,
        dhikrDaoProvider: Provider<DhikrDao>
    ): AppDatabase {
        return Room.databaseBuilder(
            context,
            AppDatabase::class.java,
            "islamic_tasbih.db"
        ).addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
            .addCallback(object : RoomDatabase.Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) {
                super.onCreate(db)
                CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                    val dao = dhikrDaoProvider.get()
                    if (dao.count() == 0) {
                        dao.insertAll(BuiltInAdhkar.defaults())
                    }
                }
            }
        }).build()
    }

    @Provides
    fun provideDhikrDao(db: AppDatabase): DhikrDao = db.dhikrDao()

    @Provides
    fun providePrayerTimeDao(db: AppDatabase): PrayerTimeDao = db.prayerTimeDao()

    @Provides
    fun provideTasbihDao(db: AppDatabase): TasbihDao = db.tasbihDao()

    @Provides
    fun providePrayerLogDao(db: AppDatabase): PrayerLogDao = db.prayerLogDao()

    @Provides
    fun provideQuranBookmarkDao(db: AppDatabase): QuranBookmarkDao = db.quranBookmarkDao()

    @Provides
    fun provideDhikrReminderDao(db: AppDatabase): DhikrReminderDao = db.dhikrReminderDao()

    @Provides
    @Singleton
    fun provideOkHttpClient(): OkHttpClient {
        val builder = OkHttpClient.Builder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
        if (BuildConfig.DEBUG) {
            val logging = HttpLoggingInterceptor().apply {
                level = HttpLoggingInterceptor.Level.BASIC
            }
            builder.addInterceptor(logging)
        }
        return builder.build()
    }

    @Provides
    @Singleton
    @Named("alAdhan")
    fun provideRetrofit(client: OkHttpClient): Retrofit {
        return Retrofit.Builder()
            .baseUrl(AL_ADHAN_BASE_URL)
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
    }

    @Provides
    @Singleton
    fun provideAlAdhanApi(@Named("alAdhan") retrofit: Retrofit): AlAdhanApi {
        return retrofit.create(AlAdhanApi::class.java)
    }

    @Provides
    @Singleton
    fun provideQuranFoundationApi(client: OkHttpClient): QuranFoundationApi {
        return Retrofit.Builder()
            .baseUrl(QURAN_FOUNDATION_BASE_URL)
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(QuranFoundationApi::class.java)
    }
}

