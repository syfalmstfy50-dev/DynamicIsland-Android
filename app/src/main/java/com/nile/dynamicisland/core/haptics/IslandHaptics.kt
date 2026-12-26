package com.nile.dynamicisland.core.haptics

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

class IslandHaptics(context: Context) {
    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
        manager?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

    @Volatile
    var enabled: Boolean = true

    fun tap() {
        perform(effectId = VibrationEffect.EFFECT_CLICK, fallbackMs = 14L, amplitude = 110)
    }

    fun longPress() {
        perform(effectId = VibrationEffect.EFFECT_HEAVY_CLICK, fallbackMs = 26L, amplitude = 175)
    }

    fun expand() {
        perform(effectId = VibrationEffect.EFFECT_TICK, fallbackMs = 18L, amplitude = 135)
    }

    fun collapse() {
        perform(effectId = VibrationEffect.EFFECT_TICK, fallbackMs = 12L, amplitude = 95)
    }

    fun switchActivity() {
        perform(effectId = VibrationEffect.EFFECT_DOUBLE_CLICK, fallbackMs = 16L, amplitude = 120)
    }

    fun swipeAction() {
        perform(effectId = VibrationEffect.EFFECT_CLICK, fallbackMs = 20L, amplitude = 140)
    }

    private fun perform(effectId: Int, fallbackMs: Long, amplitude: Int) {
        if (!enabled) return
        val vib = vibrator ?: return
        if (!vib.hasVibrator()) return
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                vib.vibrate(VibrationEffect.createPredefined(effectId))
            } else {
                vib.vibrate(VibrationEffect.createOneShot(fallbackMs, amplitude))
            }
        }
    }
}
