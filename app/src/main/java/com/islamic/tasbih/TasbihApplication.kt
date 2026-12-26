package com.islamic.tasbih

import android.app.Application
import com.islamic.tasbih.data.repository.SettingsRepository
import com.islamic.tasbih.notification.PrayerAlarmScheduler
import com.islamic.tasbih.notification.PrayerNotificationChannel
import com.islamic.tasbih.shared.platform.AndroidPlatformContextHolder
import com.islamic.tasbih.widget.WidgetUpdater
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltAndroidApp
class TasbihApplication : Application() {

    @Inject
    lateinit var settingsRepository: SettingsRepository

    @Inject
    lateinit var alarmScheduler: PrayerAlarmScheduler

    @Inject
    lateinit var widgetUpdater: WidgetUpdater

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        AndroidPlatformContextHolder.appContext = applicationContext
        PrayerNotificationChannel.ensureChannelsCreated(this)
        appScope.launch {
            val lang = runCatching { settingsRepository.getSnapshot().appLanguage }.getOrNull()
            if (lang != null) {
                PrayerNotificationChannel.ensureChannelsCreated(this@TasbihApplication, lang)
            }
            runCatching { alarmScheduler.scheduleAllFromCache() }
            widgetUpdater.updateAll()
        }
    }
}

