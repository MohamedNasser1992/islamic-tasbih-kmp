package com.islamic.tasbih.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.widget.RemoteViews
import com.islamic.tasbih.MainActivity
import com.islamic.tasbih.R
import com.islamic.tasbih.data.repository.DhikrRepository
import com.islamic.tasbih.data.repository.SettingsRepository
import com.islamic.tasbih.data.repository.TasbihRepository
import com.islamic.tasbih.domain.util.ArabicFormatter
import com.islamic.tasbih.domain.util.LocaleHelper
import com.islamic.tasbih.ui.navigation.TasbihDestination
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.concurrent.Executors

/**
 * Standalone interactive Tasbih Home Screen AppWidget ("المسبحة فقط").
 * Syncs bidirectionally with Room (`tasbih_state` / active `Dhikr`), updates a circular
 * golden progress ring on every tap, and respects the user's haptic preference.
 */
class TasbihWidgetProvider : AppWidgetProvider() {

    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface TasbihWidgetEntryPoint {
        fun tasbihRepository(): TasbihRepository
        fun dhikrRepository(): DhikrRepository
        fun settingsRepository(): SettingsRepository
    }

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + serialDispatcher).launch {
            try {
                updateAll(context)
            } finally {
                pendingResult.finish()
            }
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        val action = intent.action ?: return
        if (action != ACTION_TASBIH_INCREMENT && action != ACTION_TASBIH_RESET) return

        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + serialDispatcher).launch {
            try {
                val appContext = context.applicationContext
                val ep = entryPoint(appContext)
                val settings = ep.settingsRepository().getSnapshot()
                val activeDhikr = if (settings.activeDhikrId > 0L) {
                    ep.dhikrRepository().getById(settings.activeDhikrId)
                } else {
                    null
                }

                when (action) {
                    ACTION_TASBIH_INCREMENT -> {
                        val nextCount: Int
                        val target: Int
                        if (activeDhikr != null) {
                            ep.dhikrRepository().incrementCount(activeDhikr.id)
                            ep.tasbihRepository().recordTodayTotalOnly()
                            nextCount = activeDhikr.currentCount + 1
                            target = activeDhikr.targetCount
                        } else {
                            val current = ep.tasbihRepository().observeState().first()
                            ep.tasbihRepository().incrementMainCounter()
                            nextCount = current.currentCount + 1
                            target = current.dailyGoal
                        }
                        if (settings.hapticEnabled) {
                            triggerWidgetHaptic(
                                context = appContext,
                                isGoalReached = nextCount == target
                            )
                        }
                    }

                    ACTION_TASBIH_RESET -> {
                        if (activeDhikr != null) {
                            ep.dhikrRepository().resetCount(activeDhikr.id)
                        } else {
                            ep.tasbihRepository().resetMainCounter()
                        }
                        if (settings.hapticEnabled) {
                            triggerWidgetHaptic(context = appContext, isGoalReached = false)
                        }
                    }
                }
                updateAll(appContext)
                runCatching { WorshipDashboardWidgetProvider.updateAll(appContext) }
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val ACTION_TASBIH_INCREMENT = "com.islamic.tasbih.widget.ACTION_TASBIH_INCREMENT"
        const val ACTION_TASBIH_RESET = "com.islamic.tasbih.widget.ACTION_TASBIH_RESET"

        private const val REQ_OPEN_TASBIH = 7201
        private const val REQ_INCREMENT = 7202
        private const val REQ_RESET = 7203

        private const val GOLD_TEXT = 0xFFF7DF94.toInt()
        private const val MUTED_MINT = 0xFFBBD9CD.toInt()

        // Serializes rapid home-screen widget taps strictly FIFO so zero counts are dropped
        private val serialDispatcher = Executors.newSingleThreadExecutor().asCoroutineDispatcher()

        private fun entryPoint(context: Context): TasbihWidgetEntryPoint {
            return EntryPointAccessors.fromApplication(
                context.applicationContext,
                TasbihWidgetEntryPoint::class.java
            )
        }

        private fun triggerWidgetHaptic(context: Context, isGoalReached: Boolean) {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                manager?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            } ?: return

            if (!vibrator.hasVibrator()) return

            if (isGoalReached) {
                val pattern = longArrayOf(0L, 45L, 70L, 95L)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator.vibrate(VibrationEffect.createWaveform(pattern, -1))
                } else {
                    @Suppress("DEPRECATION")
                    vibrator.vibrate(pattern, -1)
                }
            } else {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator.vibrate(VibrationEffect.createOneShot(28L, 140))
                } else {
                    @Suppress("DEPRECATION")
                    vibrator.vibrate(28L)
                }
            }
        }

        suspend fun updateAll(context: Context) {
            val appContext = context.applicationContext
            val manager = AppWidgetManager.getInstance(appContext) ?: return
            val ids = manager.getAppWidgetIds(
                ComponentName(appContext, TasbihWidgetProvider::class.java)
            )
            if (ids == null || ids.isEmpty()) return

            val ep = entryPoint(appContext)
            val settings = ep.settingsRepository().getSnapshot()
            val tasbihState = ep.tasbihRepository().observeState().first()
            val activeDhikr = if (settings.activeDhikrId > 0L) {
                ep.dhikrRepository().getById(settings.activeDhikrId)
            } else {
                null
            }

            val (resContext, locale) = LocaleHelper.localizedContextAndLocale(
                appContext,
                settings.appLanguage
            )

            val dhikrTitle = activeDhikr?.text ?: resContext.getString(R.string.tasbih_free_mode)
            val count = activeDhikr?.currentCount ?: tasbihState.currentCount
            val target = (activeDhikr?.targetCount ?: tasbihState.dailyGoal).coerceAtLeast(1)
            val todayTotal = tasbihState.todayTotal
            val goalReached = count >= target

            val countFormatted = ArabicFormatter.formatNumber(count, locale)
            val targetFormatted = ArabicFormatter.formatNumber(target, locale)
            val todayFormatted = ArabicFormatter.formatNumber(todayTotal, locale)

            val layoutRes = if (LocaleHelper.isRtl(locale)) {
                R.layout.widget_tasbih_rtl
            } else {
                R.layout.widget_tasbih_ltr
            }
            val views = RemoteViews(appContext.packageName, layoutRes)
            views.setTextViewText(R.id.widget_tasbih_dhikr_title, dhikrTitle)
            views.setTextViewText(R.id.widget_tasbih_count, countFormatted)
            views.setTextViewText(R.id.widget_tasbih_target, "/ $targetFormatted")

            val subtitleText = if (goalReached) {
                resContext.getString(R.string.widget_tasbih_goal_reached_sub, todayFormatted)
            } else {
                resContext.getString(R.string.widget_tasbih_today_label, todayFormatted)
            }
            views.setTextViewText(R.id.widget_tasbih_today_total, subtitleText)
            views.setTextColor(
                R.id.widget_tasbih_today_total,
                if (goalReached) GOLD_TEXT else MUTED_MINT
            )

            views.setProgressBar(
                R.id.widget_tasbih_progress,
                target,
                count.coerceIn(0, target),
                false
            )
            views.setContentDescription(
                R.id.widget_tasbih_counter_btn,
                resContext.getString(R.string.tasbih_counter_cd, countFormatted, targetFormatted)
            )
            views.setContentDescription(
                R.id.widget_tasbih_reset_btn,
                resContext.getString(R.string.tasbih_reset)
            )

            // Header tap opens main Tasbih screen
            val openIntent = Intent(appContext, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(MainActivity.EXTRA_OPEN_ROUTE, TasbihDestination.Tasbih.route)
            }
            val openPending = PendingIntent.getActivity(
                appContext,
                REQ_OPEN_TASBIH,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_tasbih_header_click, openPending)

            // Center orb increments active counter directly from Home Screen
            val incrementIntent = Intent(appContext, TasbihWidgetProvider::class.java).apply {
                action = ACTION_TASBIH_INCREMENT
            }
            val incrementPending = PendingIntent.getBroadcast(
                appContext,
                REQ_INCREMENT,
                incrementIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_tasbih_counter_btn, incrementPending)

            // Top reset icon button resets active counter
            val resetIntent = Intent(appContext, TasbihWidgetProvider::class.java).apply {
                action = ACTION_TASBIH_RESET
            }
            val resetPending = PendingIntent.getBroadcast(
                appContext,
                REQ_RESET,
                resetIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_tasbih_reset_btn, resetPending)

            manager.updateAppWidget(ids, views)
        }
    }
}
