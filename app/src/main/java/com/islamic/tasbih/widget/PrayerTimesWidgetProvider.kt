package com.islamic.tasbih.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews
import com.islamic.tasbih.MainActivity
import com.islamic.tasbih.R
import com.islamic.tasbih.data.repository.PrayerTimeRepository
import com.islamic.tasbih.data.repository.SettingsRepository
import com.islamic.tasbih.domain.model.PrayerName
import com.islamic.tasbih.domain.usecase.GetPrayerTimesUseCase
import com.islamic.tasbih.domain.util.ArabicFormatter
import com.islamic.tasbih.domain.util.HijriConverter
import com.islamic.tasbih.domain.util.LocaleHelper
import com.islamic.tasbih.domain.util.PrayerTimeParser
import com.islamic.tasbih.ui.navigation.TasbihDestination
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime

/**
 * Beautiful Home Screen AppWidget displaying Islamic Prayer Times, highlighted upcoming
 * prayer with remaining time, current Hijri date, and one-tap refresh.
 */
class PrayerTimesWidgetProvider : AppWidgetProvider() {

    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface PrayerWidgetEntryPoint {
        fun prayerTimeRepository(): PrayerTimeRepository
        fun settingsRepository(): SettingsRepository
        fun getPrayerTimesUseCase(): GetPrayerTimesUseCase
    }

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                // Best-effort refresh if cache is empty or from a previous day
                val ep = entryPoint(context)
                val todayKey = LocalDate.now().format(PrayerTimeParser.apiDateFormatter)
                val cached = ep.prayerTimeRepository().getTodayCache()
                if (cached == null || cached.dateKey != todayKey) {
                    runCatching { ep.getPrayerTimesUseCase().refresh(force = false) }
                }
                updateAll(context)
            } finally {
                pendingResult.finish()
            }
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_REFRESH_PRAYERS) {
            val pendingResult = goAsync()
            CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                try {
                    val ep = entryPoint(context)
                    runCatching { ep.getPrayerTimesUseCase().refresh(force = true) }
                    updateAll(context)
                    runCatching { WorshipDashboardWidgetProvider.updateAll(context) }
                } finally {
                    pendingResult.finish()
                }
            }
        }
    }

    companion object {
        const val ACTION_REFRESH_PRAYERS = "com.islamic.tasbih.widget.ACTION_REFRESH_PRAYERS"

        private const val REQ_OPEN_PRAYER = 7101
        private const val REQ_REFRESH_PRAYER = 7102

        private const val GOLD_TEXT = 0xFFF7DF94.toInt()
        private const val MUTED_MINT = 0xFFBBD9CD.toInt()

        private fun entryPoint(context: Context): PrayerWidgetEntryPoint {
            return EntryPointAccessors.fromApplication(
                context.applicationContext,
                PrayerWidgetEntryPoint::class.java
            )
        }

        suspend fun updateAll(context: Context) {
            val appContext = context.applicationContext
            val manager = AppWidgetManager.getInstance(appContext) ?: return
            val ids = manager.getAppWidgetIds(
                ComponentName(appContext, PrayerTimesWidgetProvider::class.java)
            )
            if (ids == null || ids.isEmpty()) return

            val ep = entryPoint(appContext)
            val settings = ep.settingsRepository().getSnapshot()
            val today = ep.prayerTimeRepository().getTodayCache()
            val tomorrow = ep.prayerTimeRepository().getTomorrowCache()

            val (resContext, locale) = LocaleHelper.localizedContextAndLocale(
                appContext,
                settings.appLanguage
            )
            val isArabic = ArabicFormatter.isArabicLocale(locale)
            val hijri = HijriConverter.convert(LocalDate.now(), settings.hijriDayOffset)
            val hijriMonth = if (isArabic) hijri.monthNameAr else hijri.monthNameEn
            val hijriText = "${ArabicFormatter.formatNumber(hijri.day, locale)} $hijriMonth " +
                "${ArabicFormatter.formatNumber(hijri.year, locale)} ${resContext.getString(R.string.hijri_year_suffix)}"

            val layoutRes = if (LocaleHelper.isRtl(locale)) {
                R.layout.widget_prayer_times_rtl
            } else {
                R.layout.widget_prayer_times_ltr
            }
            val views = RemoteViews(appContext.packageName, layoutRes)

            // Tap anywhere on widget card opens Prayer Times tab inside app
            val openIntent = Intent(appContext, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(MainActivity.EXTRA_OPEN_ROUTE, TasbihDestination.Prayer.route)
            }
            val openPending = PendingIntent.getActivity(
                appContext,
                REQ_OPEN_PRAYER,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_prayer_root, openPending)

            // Refresh icon button triggers AlAdhan update in background
            val refreshIntent = Intent(appContext, PrayerTimesWidgetProvider::class.java).apply {
                action = ACTION_REFRESH_PRAYERS
            }
            val refreshPending = PendingIntent.getBroadcast(
                appContext,
                REQ_REFRESH_PRAYER,
                refreshIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_prayer_refresh_btn, refreshPending)
            views.setContentDescription(
                R.id.widget_prayer_refresh_btn,
                resContext.getString(R.string.widget_prayer_refresh_cd)
            )

            if (today == null) {
                views.setTextViewText(
                    R.id.widget_prayer_next_title,
                    resContext.getString(R.string.prayer_title)
                )
                views.setTextViewText(R.id.widget_prayer_subtitle, hijriText)
                views.setTextViewText(
                    R.id.widget_prayer_empty_hint,
                    resContext.getString(R.string.widget_prayer_tap_to_setup)
                )
                views.setViewVisibility(R.id.widget_prayer_empty_hint, View.VISIBLE)
                views.setViewVisibility(R.id.widget_prayer_times_row, View.GONE)
            } else {
                val expectedTodayKey = LocalDate.now().format(PrayerTimeParser.apiDateFormatter)
                val stale = today.dateKey != expectedTodayKey
                val prayerDay = PrayerTimeParser.buildPrayerTimesDay(
                    today = today,
                    tomorrow = tomorrow,
                    now = LocalDateTime.now(),
                    enabledPrayers = settings.enabledPrayers,
                    isFromCacheFallback = stale
                )
                val next = prayerDay.nextPrayer
                if (next != null) {
                    val nextLabel = resContext.getString(next.prayer.labelRes)
                    val remainingText = when {
                        next.remainingHours > 0 -> resContext.getString(
                            R.string.widget_prayer_in_hm,
                            ArabicFormatter.formatNumber(next.remainingHours, locale),
                            ArabicFormatter.formatNumber(next.remainingMinutes, locale)
                        )
                        next.remainingMinutes > 0 -> resContext.getString(
                            R.string.widget_prayer_in_m,
                            ArabicFormatter.formatNumber(next.remainingMinutes, locale)
                        )
                        else -> resContext.getString(R.string.prayer_countdown_less_minute)
                    }
                    views.setTextViewText(
                        R.id.widget_prayer_next_title,
                        resContext.getString(R.string.widget_prayer_next_header, nextLabel, remainingText)
                    )
                } else {
                    views.setTextViewText(
                        R.id.widget_prayer_next_title,
                        resContext.getString(R.string.prayer_title)
                    )
                }
                val resolvedCity = LocaleHelper.resolveLocationLabel(
                    resContext = resContext,
                    cachedLocationLabel = today.locationLabel,
                    fallbackCityId = settings.fallbackCityId,
                    locale = locale
                )
                val subtitle = if (resolvedCity.isNotBlank()) {
                    "$resolvedCity  •  $hijriText"
                } else {
                    hijriText
                }
                views.setTextViewText(R.id.widget_prayer_subtitle, subtitle)
                views.setViewVisibility(R.id.widget_prayer_empty_hint, View.GONE)
                views.setViewVisibility(R.id.widget_prayer_times_row, View.VISIBLE)

                val columnIds = mapOf(
                    PrayerName.FAJR to Triple(R.id.widget_col_fajr, R.id.widget_name_fajr, R.id.widget_time_fajr),
                    PrayerName.DHUHR to Triple(R.id.widget_col_dhuhr, R.id.widget_name_dhuhr, R.id.widget_time_dhuhr),
                    PrayerName.ASR to Triple(R.id.widget_col_asr, R.id.widget_name_asr, R.id.widget_time_asr),
                    PrayerName.MAGHRIB to Triple(R.id.widget_col_maghrib, R.id.widget_name_maghrib, R.id.widget_time_maghrib),
                    PrayerName.ISHA to Triple(R.id.widget_col_isha, R.id.widget_name_isha, R.id.widget_time_isha)
                )

                for (item in prayerDay.items) {
                    val idsTriple = columnIds[item.name] ?: continue
                    val (colId, nameId, timeId) = idsTriple
                    val highlight = item.isNext || (next?.isTomorrow == true && item.name == PrayerName.FAJR)

                    views.setTextViewText(nameId, resContext.getString(item.name.labelRes))
                    views.setTextViewText(
                        timeId,
                        ArabicFormatter.formatTimeDisplay(item.formattedTime, locale)
                    )
                    views.setInt(
                        colId,
                        "setBackgroundResource",
                        if (highlight) R.drawable.widget_next_prayer_pill else 0
                    )
                    views.setTextColor(nameId, if (highlight) GOLD_TEXT else MUTED_MINT)
                }
            }

            manager.updateAppWidget(ids, views)
        }
    }
}
