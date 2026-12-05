package com.example.audio

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

class HapticsManager(context: Context) {

    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
        manager?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

    @Volatile
    var isVibrationEnabled: Boolean = true

    fun vibrateDiceRoll() = pulseIfEnabled(durationMs = 24L, amplitude = 110)

    fun vibrateCapture() = pulseIfEnabled(durationMs = 65L, amplitude = 200)

    fun vibrateHome() = pulseIfEnabled(durationMs = 45L, amplitude = 160)

    fun vibrateWin() = pulseIfEnabled(durationMs = 110L, amplitude = 220)

    fun vibrateRemotePress() = pulseAlways(durationMs = 40L, amplitude = 220)

    fun vibrateRemoteAck() = pulseAlways(durationMs = 28L, amplitude = 180)

    private fun pulseIfEnabled(durationMs: Long, amplitude: Int) {
        if (!isVibrationEnabled) return
        pulseAlways(durationMs, amplitude)
    }

    private fun pulseAlways(durationMs: Long, amplitude: Int) {
        val vib = vibrator ?: return
        if (!vib.hasVibrator()) return
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vib.vibrate(VibrationEffect.createOneShot(durationMs, amplitude))
            } else {
                @Suppress("DEPRECATION")
                vib.vibrate(durationMs)
            }
        }
    }
}
