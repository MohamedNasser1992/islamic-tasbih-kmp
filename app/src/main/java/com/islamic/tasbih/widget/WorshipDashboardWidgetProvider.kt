package com.islamic.tasbih.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.view.View
import android.widget.RemoteViews
import com.islamic.tasbih.MainActivity
import com.islamic.tasbih.R
import com.islamic.tasbih.data.repository.PrayerLogRepository
import com.islamic.tasbih.data.repository.PrayerTimeRepository
import com.islamic.tasbih.data.repository.QuranRepository
import com.islamic.tasbih.data.repository.SettingsRepository
import com.islamic.tasbih.data.repository.TasbihRepository
import com.islamic.tasbih.domain.model.PrayerName
import com.islamic.tasbih.domain.model.QuranLaunchTarget
import com.islamic.tasbih.domain.usecase.GetPrayerTimesUseCase
import com.islamic.tasbih.domain.util.ArabicFormatter
import com.islamic.tasbih.domain.util.CelestialPhase
import com.islamic.tasbih.domain.util.HijriConverter
import com.islamic.tasbih.domain.util.LocaleHelper
import com.islamic.tasbih.domain.util.PrayerTimeParser
import com.islamic.tasbih.domain.util.QuranWirdCalculator
import com.islamic.tasbih.ui.navigation.TasbihDestination
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Rich Home Screen Dashboard AppWidget inspired by modern clock/prayer cards while
 * preserving the app's emerald-green & warm-gold palette and wiring direct shortcuts
 * for Daily Quran Wird, Mushaf (with Stop Mark resume), Prayer Tracker, and Adhkar.
 */
class WorshipDashboardWidgetProvider : AppWidgetProvider() {

    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface DashboardWidgetEntryPoint {
        fun prayerTimeRepository(): PrayerTimeRepository
        fun prayerLogRepository(): PrayerLogRepository
        fun settingsRepository(): SettingsRepository
        fun tasbihRepository(): TasbihRepository
        fun quranRepository(): QuranRepository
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
        if (intent.action == ACTION_REFRESH_DASHBOARD) {
            val pendingResult = goAsync()
            CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                try {
                    val ep = entryPoint(context)
                    runCatching { ep.getPrayerTimesUseCase().refresh(force = true) }
                    updateAll(context)
                } finally {
                    pendingResult.finish()
                }
            }
        }
    }

    companion object {
        const val ACTION_REFRESH_DASHBOARD = "com.islamic.tasbih.widget.ACTION_REFRESH_DASHBOARD"

        private const val REQ_DASH_OPEN_PRAYER_HEADER = 7301
        private const val REQ_DASH_OPEN_PRAYER_NEXT = 7302
        private const val REQ_DASH_OPEN_PRAYER_ROW = 7303
        private const val REQ_DASH_OPEN_TASBIH = 7304
        private const val REQ_DASH_REFRESH = 7305

        private const val REQ_SHORTCUT_WIRD = 7311
        private const val REQ_SHORTCUT_QURAN = 7312
        private const val REQ_SHORTCUT_PRAYER = 7313
        private const val REQ_SHORTCUT_ADHKAR = 7314

        private const val GOLD_TEXT = 0xFFF7DF94.toInt()
        private const val GOLD_ACCENT = 0xFFE8BE54.toInt()
        private const val WHITE_TEXT = 0xFFFFFFFF.toInt()
        private const val MUTED_MINT = 0xFFBBD9CD.toInt()

        private fun entryPoint(context: Context): DashboardWidgetEntryPoint {
            return EntryPointAccessors.fromApplication(
                context.applicationContext,
                DashboardWidgetEntryPoint::class.java
            )
        }

        private fun launchAppPendingIntent(
            context: Context,
            requestCode: Int,
            actionKey: String,
            route: String,
            prayerSubTab: Int? = null,
            quranTarget: QuranLaunchTarget? = null
        ): PendingIntent {
            val intent = Intent(context, MainActivity::class.java).apply {
                action = "com.islamic.tasbih.widget.$actionKey"
                data = Uri.parse("islamic-tasbih://widget/$actionKey")
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP
                putExtra(MainActivity.EXTRA_OPEN_ROUTE, route)
                if (prayerSubTab != null) {
                    putExtra(MainActivity.EXTRA_PRAYER_SUBTAB, prayerSubTab)
                }
                if (quranTarget != null) {
                    putExtra(MainActivity.EXTRA_QURAN_TARGET, quranTarget.name)
                }
            }
            return PendingIntent.getActivity(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }

        suspend fun updateAll(context: Context) {
            val appContext = context.applicationContext
            val manager = AppWidgetManager.getInstance(appContext) ?: return
            val ids = manager.getAppWidgetIds(
                ComponentName(appContext, WorshipDashboardWidgetProvider::class.java)
            )
            if (ids == null || ids.isEmpty()) return

            val ep = entryPoint(appContext)
            val settings = ep.settingsRepository().getSnapshot()
            val today = ep.prayerTimeRepository().getTodayCache()
            val tomorrow = ep.prayerTimeRepository().getTomorrowCache()
            val todayDate = LocalDate.now()
            val nowDateTime = LocalDateTime.now()
            val todayStatuses = ep.prayerLogRepository().observeDayStatuses(todayDate).first()
            val tasbihState = ep.tasbihRepository().observeState().first()

            val (resContext, locale) = LocaleHelper.localizedContextAndLocale(
                appContext,
                settings.appLanguage
            )
            val isArabic = ArabicFormatter.isArabicLocale(locale)
            val isRtl = LocaleHelper.isRtl(locale)

            // City + Gregorian + Hijri dates
            val cityLabel = if (today != null) {
                LocaleHelper.resolveLocationLabel(
                    resContext = resContext,
                    cachedLocationLabel = today.locationLabel,
                    fallbackCityId = settings.fallbackCityId,
                    locale = locale
                )
            } else {
                LocaleHelper.resolveLocationLabel(
                    resContext = resContext,
                    cachedLocationLabel = null,
                    fallbackCityId = settings.fallbackCityId,
                    locale = locale
                )
            }
            val gregPattern = if (isArabic) "EEEE، d MMMM" else "EEE, MMM d"
            val gregFormatted = runCatching {
                todayDate.format(DateTimeFormatter.ofPattern(gregPattern, locale))
            }.getOrElse { todayDate.toString() }

            val hijri = HijriConverter.convert(todayDate, settings.hijriDayOffset)
            val hijriMonth = if (isArabic) hijri.monthNameAr else hijri.monthNameEn
            val hijriText = "${ArabicFormatter.formatNumber(hijri.day, locale)} $hijriMonth " +
                "${ArabicFormatter.formatNumber(hijri.year, locale)} ${resContext.getString(R.string.hijri_year_suffix)}"

            // Prayer Tracker + Tasbih + Daily Wird live summary
            val completedPrayers = PrayerName.obligatoryPrayers.count { p ->
                todayStatuses[p]?.isCompleted == true
            }
            val trackerBadge = resContext.getString(
                R.string.widget_dash_tracker_ratio,
                ArabicFormatter.formatNumber(completedPrayers, locale),
                ArabicFormatter.formatNumber(5, locale)
            )
            val tasbihLabel = resContext.getString(
                R.string.widget_dash_tasbih_today,
                ArabicFormatter.formatNumber(tasbihState.todayTotal, locale)
            )

            val todayWirdDone = settings.quranWirdLastCompletedDateIso == todayDate.toString()
            val wirdLabel = if (todayWirdDone) {
                resContext.getString(R.string.widget_dash_wird_done)
            } else {
                val slice = runCatching {
                    val catalog = ep.quranRepository().getCatalog()
                    QuranWirdCalculator.buildDailyWirdSlice(
                        catalog = catalog,
                        cursorAyahId = settings.quranWirdCursorAyahId,
                        ayahCount = settings.quranWirdAyahCount
                    )
                }.getOrNull()
                if (slice != null) {
                    val range = QuranWirdCalculator.formatWirdRangeSummary(slice, locale, isArabic)
                    resContext.getString(R.string.widget_dash_wird_pending, range)
                } else {
                    resContext.getString(R.string.widget_dash_shortcut_wird)
                }
            }

            val layoutRes = if (isRtl) {
                R.layout.widget_worship_dashboard_rtl
            } else {
                R.layout.widget_worship_dashboard_ltr
            }
            val views = RemoteViews(appContext.packageName, layoutRes)
            views.setTextViewText(R.id.widget_dash_city, cityLabel)
            views.setTextViewText(R.id.widget_dash_gregorian, gregFormatted)
            views.setTextViewText(R.id.widget_dash_hijri, hijriText)
            views.setTextViewText(R.id.widget_dash_tracker_badge, trackerBadge)
            views.setTextViewText(R.id.widget_dash_tasbih_label, tasbihLabel)
            views.setTextViewText(R.id.widget_dash_wird_label, wirdLabel)

            // Refresh button
            val refreshIntent = Intent(appContext, WorshipDashboardWidgetProvider::class.java).apply {
                action = ACTION_REFRESH_DASHBOARD
            }
            val refreshPending = PendingIntent.getBroadcast(
                appContext,
                REQ_DASH_REFRESH,
                refreshIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_dash_refresh_btn, refreshPending)
            views.setContentDescription(
                R.id.widget_dash_refresh_btn,
                resContext.getString(R.string.widget_prayer_refresh_cd)
            )

            // Upper section click targets (kept strictly off shortcuts bar to prevent click interception)
            val openPrayerHeaderPending = launchAppPendingIntent(
                context = appContext,
                requestCode = REQ_DASH_OPEN_PRAYER_HEADER,
                actionKey = "dash_prayer_header",
                route = TasbihDestination.Prayer.route
            )
            views.setOnClickPendingIntent(R.id.widget_dash_clock_area, openPrayerHeaderPending)
            views.setOnClickPendingIntent(
                R.id.widget_dash_next_section,
                launchAppPendingIntent(
                    context = appContext,
                    requestCode = REQ_DASH_OPEN_PRAYER_NEXT,
                    actionKey = "dash_prayer_next",
                    route = TasbihDestination.Prayer.route
                )
            )
            views.setOnClickPendingIntent(
                R.id.widget_dash_prayers_row,
                launchAppPendingIntent(
                    context = appContext,
                    requestCode = REQ_DASH_OPEN_PRAYER_ROW,
                    actionKey = "dash_prayer_row",
                    route = TasbihDestination.Prayer.route
                )
            )
            views.setOnClickPendingIntent(
                R.id.widget_dash_tasbih_label,
                launchAppPendingIntent(
                    context = appContext,
                    requestCode = REQ_DASH_OPEN_TASBIH,
                    actionKey = "dash_tasbih",
                    route = TasbihDestination.Tasbih.route
                )
            )

            // Bottom 4 Shortcuts Bar + Tracker Badge: all guaranteed distinct PendingIntents
            val trackerPending = launchAppPendingIntent(
                context = appContext,
                requestCode = REQ_SHORTCUT_PRAYER,
                actionKey = "shortcut_prayer_tracker",
                route = TasbihDestination.Prayer.route,
                prayerSubTab = 0
            )
            views.setTextViewText(
                R.id.widget_dash_shortcut_prayer,
                resContext.getString(R.string.widget_dash_shortcut_prayer)
            )
            views.setOnClickPendingIntent(R.id.widget_dash_tracker_badge, trackerPending)
            views.setOnClickPendingIntent(R.id.widget_dash_shortcut_prayer, trackerPending)
            views.setContentDescription(
                R.id.widget_dash_shortcut_prayer,
                resContext.getString(R.string.widget_dash_shortcut_prayer)
            )

            views.setTextViewText(
                R.id.widget_dash_shortcut_wird,
                resContext.getString(R.string.widget_dash_shortcut_wird)
            )
            views.setOnClickPendingIntent(
                R.id.widget_dash_shortcut_wird,
                launchAppPendingIntent(
                    context = appContext,
                    requestCode = REQ_SHORTCUT_WIRD,
                    actionKey = "shortcut_quran_wird",
                    route = TasbihDestination.Quran.route,
                    quranTarget = QuranLaunchTarget.OPEN_DAILY_WIRD
                )
            )
            views.setContentDescription(
                R.id.widget_dash_shortcut_wird,
                resContext.getString(R.string.widget_dash_shortcut_wird)
            )

            views.setTextViewText(
                R.id.widget_dash_shortcut_quran,
                resContext.getString(R.string.widget_dash_shortcut_quran)
            )
            views.setOnClickPendingIntent(
                R.id.widget_dash_shortcut_quran,
                launchAppPendingIntent(
                    context = appContext,
                    requestCode = REQ_SHORTCUT_QURAN,
                    actionKey = "shortcut_quran_mushaf",
                    route = TasbihDestination.Quran.route,
                    quranTarget = QuranLaunchTarget.RESUME_STOP_MARK
                )
            )
            views.setContentDescription(
                R.id.widget_dash_shortcut_quran,
                resContext.getString(R.string.widget_dash_shortcut_quran)
            )

            views.setTextViewText(
                R.id.widget_dash_shortcut_adhkar,
                resContext.getString(R.string.widget_dash_shortcut_adhkar)
            )
            views.setOnClickPendingIntent(
                R.id.widget_dash_shortcut_adhkar,
                launchAppPendingIntent(
                    context = appContext,
                    requestCode = REQ_SHORTCUT_ADHKAR,
                    actionKey = "shortcut_adhkar",
                    route = TasbihDestination.Adhkar.route
                )
            )
            views.setContentDescription(
                R.id.widget_dash_shortcut_adhkar,
                resContext.getString(R.string.widget_dash_shortcut_adhkar)
            )

            if (today == null) {
                views.setImageViewResource(
                    R.id.widget_dash_celestial_icon,
                    R.drawable.ic_widget_celestial_day
                )
                views.setViewVisibility(R.id.widget_dash_next_section, View.GONE)
                views.setViewVisibility(R.id.widget_dash_prayers_row, View.GONE)
                views.setViewVisibility(R.id.widget_dash_empty_hint, View.VISIBLE)
                views.setTextViewText(
                    R.id.widget_dash_empty_hint,
                    resContext.getString(R.string.widget_prayer_tap_to_setup)
                )
            } else {
                val expectedTodayKey = todayDate.format(PrayerTimeParser.apiDateFormatter)
                val stale = today.dateKey != expectedTodayKey
                val prayerDay = PrayerTimeParser.buildPrayerTimesDay(
                    today = today,
                    tomorrow = tomorrow,
                    now = nowDateTime,
                    enabledPrayers = settings.enabledPrayers,
                    isFromCacheFallback = stale
                )
                val next = prayerDay.nextPrayer

                val phase = QuranWirdCalculator.resolveCelestialPhase(
                    items = prayerDay.items,
                    now = nowDateTime.toLocalTime()
                )
                val celestialRes = when (phase) {
                    CelestialPhase.MORNING, CelestialPhase.AFTERNOON -> R.drawable.ic_widget_celestial_day
                    CelestialPhase.DAWN, CelestialPhase.SUNSET -> R.drawable.ic_widget_celestial_horizon
                    CelestialPhase.NIGHT -> R.drawable.ic_widget_celestial_night
                }
                views.setImageViewResource(R.id.widget_dash_celestial_icon, celestialRes)

                views.setViewVisibility(R.id.widget_dash_empty_hint, View.GONE)
                views.setViewVisibility(R.id.widget_dash_next_section, View.VISIBLE)
                views.setViewVisibility(R.id.widget_dash_prayers_row, View.VISIBLE)

                if (next != null) {
                    views.setTextViewText(
                        R.id.widget_dash_next_prayer,
                        resContext.getString(next.prayer.labelRes)
                    )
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
                    views.setTextViewText(R.id.widget_dash_countdown, remainingText)
                    val progress = QuranWirdCalculator.computePrayerIntervalProgress(
                        items = prayerDay.items,
                        next = next,
                        now = nowDateTime
                    )
                    views.setProgressBar(R.id.widget_dash_progress_bar, 100, progress, false)
                }

                val colIds = mapOf(
                    PrayerName.FAJR to Triple(
                        R.id.widget_dash_col_fajr,
                        R.id.widget_dash_name_fajr,
                        R.id.widget_dash_time_fajr
                    ),
                    PrayerName.DHUHR to Triple(
                        R.id.widget_dash_col_dhuhr,
                        R.id.widget_dash_name_dhuhr,
                        R.id.widget_dash_time_dhuhr
                    ),
                    PrayerName.ASR to Triple(
                        R.id.widget_dash_col_asr,
                        R.id.widget_dash_name_asr,
                        R.id.widget_dash_time_asr
                    ),
                    PrayerName.MAGHRIB to Triple(
                        R.id.widget_dash_col_maghrib,
                        R.id.widget_dash_name_maghrib,
                        R.id.widget_dash_time_maghrib
                    ),
                    PrayerName.ISHA to Triple(
                        R.id.widget_dash_col_isha,
                        R.id.widget_dash_name_isha,
                        R.id.widget_dash_time_isha
                    )
                )

                for (item in prayerDay.items) {
                    val triple = colIds[item.name] ?: continue
                    val (colId, nameId, timeId) = triple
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
                    views.setTextColor(nameId, if (highlight) GOLD_ACCENT else MUTED_MINT)
                    views.setTextColor(timeId, if (highlight) GOLD_TEXT else WHITE_TEXT)
                }
            }

            manager.updateAppWidget(ids, views)
        }
    }
}
