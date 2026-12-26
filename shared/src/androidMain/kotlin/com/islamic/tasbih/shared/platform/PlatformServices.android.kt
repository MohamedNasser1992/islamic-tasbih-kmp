package com.islamic.tasbih.shared.platform

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.speech.tts.TextToSpeech
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import com.islamic.tasbih.shared.domain.model.SharedDhikrReminder
import okio.Path.Companion.toPath
import java.util.Locale

object AndroidPlatformContextHolder {
    @Volatile
    var appContext: Context? = null
}

private var cachedDataStore: DataStore<Preferences>? = null

actual fun createSharedDataStore(): DataStore<Preferences> {
    cachedDataStore?.let { return it }
    val ctx = AndroidPlatformContextHolder.appContext
        ?: error("AndroidPlatformContextHolder.appContext must be initialized before creating DataStore")
    val file = ctx.filesDir.resolve("shared_tasbih_kmp.preferences_pb")
    return PreferenceDataStoreFactory.createWithPath(
        produceFile = { file.absolutePath.toPath() }
    ).also { cachedDataStore = it }
}

actual class PlatformHaptics actual constructor() {
    actual fun tap() {
        vibrate(20L)
    }

    actual fun goalReached() {
        vibrate(80L)
    }

    private fun vibrate(durationMs: Long) {
        val ctx = AndroidPlatformContextHolder.appContext ?: return
        runCatching {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                (ctx.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                ctx.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            } ?: return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createOneShot(durationMs, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(durationMs)
            }
        }
    }
}

actual class PlatformSpeechReader actual constructor() {
    private var tts: TextToSpeech? = null
    private var ready = false

    actual fun speak(text: String, isArabic: Boolean) {
        val ctx = AndroidPlatformContextHolder.appContext ?: return
        if (tts == null) {
            tts = TextToSpeech(ctx) { status ->
                ready = status == TextToSpeech.SUCCESS
                if (ready) {
                    tts?.language = if (isArabic) Locale("ar") else Locale.ENGLISH
                    tts?.setSpeechRate(0.92f)
                    tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "shared_dhikr")
                }
            }
        } else if (ready) {
            tts?.language = if (isArabic) Locale("ar") else Locale.ENGLISH
            tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "shared_dhikr")
        }
    }

    actual fun stop() {
        runCatching { tts?.stop() }
    }
}

actual class PlatformNotificationScheduler actual constructor() {
    actual fun requestPermissionIfNeeded() {
        // Handled by Android MainActivity runtime POST_NOTIFICATIONS launcher
    }

    actual fun scheduleDhikrReminder(reminder: SharedDhikrReminder) {
        // Android scheduling is handled by PrayerAlarmScheduler in :app (with AlarmManager + BootReceiver)
    }

    actual fun cancelDhikrReminder(id: Long) {
        // Handled by PrayerAlarmScheduler in :app
    }
}
