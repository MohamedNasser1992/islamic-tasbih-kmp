package com.islamic.tasbih.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.islamic.tasbih.notification.PrayerAlarmScheduler
import com.islamic.tasbih.widget.PrayerTimesWidgetProvider
import com.islamic.tasbih.widget.TasbihWidgetProvider
import com.islamic.tasbih.widget.WorshipDashboardWidgetProvider
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Reschedules prayer alarms after device reboot, package update, or time/timezone changes.
 */
class BootReceiver : BroadcastReceiver() {

    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface BootEntryPoint {
        fun alarmScheduler(): PrayerAlarmScheduler
    }

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        val supported = action == Intent.ACTION_BOOT_COMPLETED ||
            action == Intent.ACTION_MY_PACKAGE_REPLACED ||
            action == Intent.ACTION_TIME_CHANGED ||
            action == Intent.ACTION_TIMEZONE_CHANGED

        if (!supported) return

        val pendingResult = goAsync()
        val entryPoint = EntryPointAccessors.fromApplication(
            context.applicationContext,
            BootEntryPoint::class.java
        )
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                entryPoint.alarmScheduler().scheduleAllFromCache()
                runCatching { PrayerTimesWidgetProvider.updateAll(context) }
                runCatching { TasbihWidgetProvider.updateAll(context) }
                runCatching { WorshipDashboardWidgetProvider.updateAll(context) }
            } finally {
                pendingResult.finish()
            }
        }
    }
}

