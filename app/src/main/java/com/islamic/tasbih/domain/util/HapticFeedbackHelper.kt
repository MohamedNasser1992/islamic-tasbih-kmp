package com.islamic.tasbih.domain.util

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType

/**
 * Centralizes haptic feedback so that when haptics are disabled, ZERO haptic or
 * Vibrator hardware calls are ever executed.
 */
object HapticFeedbackHelper {

    fun performTasbihTap(
        context: Context,
        haptic: HapticFeedback,
        hapticsEnabled: Boolean,
        enhancedAccessibilityMode: Boolean
    ) {
        if (!hapticsEnabled) return

        if (enhancedAccessibilityMode) {
            val vibrator = resolveVibrator(context)
            if (vibrator != null && vibrator.hasVibrator()) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator.vibrate(VibrationEffect.createOneShot(45L, 220))
                } else {
                    @Suppress("DEPRECATION")
                    vibrator.vibrate(45L)
                }
                return
            }
        }

        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
    }

    fun performActionFeedback(
        haptic: HapticFeedback,
        hapticsEnabled: Boolean
    ) {
        if (!hapticsEnabled) return
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
    }

    fun performGoalCelebration(
        context: Context,
        hapticsEnabled: Boolean
    ) {
        if (!hapticsEnabled) return
        val vibrator = resolveVibrator(context) ?: return
        if (!vibrator.hasVibrator()) return

        val pattern = longArrayOf(0L, 65L, 80L, 110L)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrator.vibrate(VibrationEffect.createWaveform(pattern, -1))
        } else {
            @Suppress("DEPRECATION")
            vibrator.vibrate(pattern, -1)
        }
    }

    private fun resolveVibrator(context: Context): Vibrator? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            manager?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }
}
