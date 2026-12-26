package com.islamic.tasbih.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import com.islamic.tasbih.domain.model.AppLanguage
import com.islamic.tasbih.domain.util.LocaleHelper
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Coordinates refreshing both Home Screen AppWidgets whenever app data changes
 * (tasbih counts, active dhikr, goal, prayer times cache, Hijri offset, or app language).
 */
@Singleton
class WidgetUpdater @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun updateTasbih() {
        scope.launch {
            runCatching { TasbihWidgetProvider.updateAll(context) }
            runCatching { WorshipDashboardWidgetProvider.updateAll(context) }
        }
    }

    fun updatePrayer() {
        scope.launch {
            runCatching { PrayerTimesWidgetProvider.updateAll(context) }
            runCatching { WorshipDashboardWidgetProvider.updateAll(context) }
        }
    }

    fun updateAll() {
        scope.launch {
            runCatching { TasbihWidgetProvider.updateAll(context) }
            runCatching { PrayerTimesWidgetProvider.updateAll(context) }
            runCatching { WorshipDashboardWidgetProvider.updateAll(context) }
        }
    }

    companion object {
        fun localizedContextAndLocale(
            context: Context,
            language: AppLanguage
        ): Pair<Context, Locale> = LocaleHelper.localizedContextAndLocale(context, language)

        fun hasActiveWidgets(context: Context, providerClass: Class<*>): Boolean {
            val manager = AppWidgetManager.getInstance(context) ?: return false
            val ids = manager.getAppWidgetIds(ComponentName(context, providerClass))
            return ids != null && ids.isNotEmpty()
        }
    }
}
