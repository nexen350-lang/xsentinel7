// ui/util/HapticUtil.kt
package com.quantum_prof.vtscansuite.ui.util

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.HapticFeedbackConstants
import android.view.View

/**
 * Differentiated haptic feedback helper.
 * Tap/click feedback (HapticType.CLICK) is intentionally a no-op across the entire app,
 * while scan-completion feedback (SUCCESS / WARNING and triggerScanComplete) remains active.
 */
fun triggerHaptic(view: View, type: HapticType) {
    if (type == HapticType.CLICK) return

    val constant = when (type) {
        HapticType.SUCCESS -> HapticFeedbackConstants.CONFIRM
        HapticType.WARNING -> HapticFeedbackConstants.REJECT
        HapticType.CLICK -> return
    }

    val performed = view.performHapticFeedback(
        constant,
        HapticFeedbackConstants.FLAG_IGNORE_VIEW_SETTING
    )

    if (!performed) {
        vibratePredefined(view.context, type)
    }
}

private fun vibratePredefined(context: Context, type: HapticType) {
    if (type == HapticType.CLICK) return
    val vibrator = resolveVibrator(context) ?: return
    if (!vibrator.hasVibrator()) return

    val effectId = when (type) {
        HapticType.SUCCESS -> VibrationEffect.EFFECT_DOUBLE_CLICK
        HapticType.WARNING -> VibrationEffect.EFFECT_HEAVY_CLICK
        HapticType.CLICK -> return
    }
    runCatching { vibrator.vibrate(VibrationEffect.createPredefined(effectId)) }
}

/**
 * Distinct completion feedback once a scan finishes.
 */
fun triggerScanComplete(context: Context, success: Boolean) {
    val vibrator = resolveVibrator(context) ?: return
    if (!vibrator.hasVibrator()) return

    val timings = if (success) longArrayOf(0, 28, 55, 28) else longArrayOf(0, 55, 45, 55, 45, 95)
    runCatching { vibrator.vibrate(VibrationEffect.createWaveform(timings, -1)) }
}

private fun resolveVibrator(context: Context): Vibrator? =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

enum class HapticType {
    SUCCESS, WARNING, CLICK
}
