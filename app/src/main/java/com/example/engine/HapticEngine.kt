package com.example.engine

import android.content.Context
import android.media.AudioAttributes
import android.os.Build
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.example.model.VibrationPattern

/**
 * Native haptic engine producing intense, distinct rhythmic vibration waveforms
 * with configurable pause intervals ("vibraciones cada cierto tiempo").
 */
class HapticEngine(private val context: Context) {

    private fun getVibrator(): Vibrator? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            manager?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }

    fun hasVibrator(): Boolean {
        return try {
            getVibrator()?.hasVibrator() == true
        } catch (_: Throwable) {
            false
        }
    }

    fun startPattern(pattern: VibrationPattern, intervalSeconds: Int = 2) {
        val vibrator = getVibrator() ?: return
        if (!vibrator.hasVibrator()) return

        val pauseMs = (intervalSeconds.coerceIn(1, 10) * 1000L)

        val (timings, amplitudes) = when (pattern) {
            VibrationPattern.HEARTBEAT -> Pair(
                longArrayOf(0, 320, 140, 480, pauseMs),
                intArrayOf(0, 230, 0, 255, 0)
            )
            VibrationPattern.SOS_INTENSE -> Pair(
                longArrayOf(
                    0,
                    180, 110, 180, 110, 180, 260,
                    480, 140, 480, 140, 480, 260,
                    180, 110, 180, 110, 180, pauseMs
                ),
                intArrayOf(
                    0,
                    255, 0, 255, 0, 255, 0,
                    255, 0, 255, 0, 255, 0,
                    255, 0, 255, 0, 255, 0
                )
            )
            VibrationPattern.CRESCENDO_WAVES -> Pair(
                longArrayOf(0, 260, 120, 360, 120, 560, 120, 750, pauseMs),
                intArrayOf(0, 110, 0, 175, 0, 225, 0, 255, 0)
            )
            VibrationPattern.INTERVAL_BURSTS -> Pair(
                longArrayOf(0, 700, 180, 700, pauseMs),
                intArrayOf(0, 255, 0, 255, 0)
            )
        }

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val effect = if (vibrator.hasAmplitudeControl()) {
                    VibrationEffect.createWaveform(timings, amplitudes, 0)
                } else {
                    VibrationEffect.createWaveform(timings, 0)
                }
                val vibAttrs = VibrationAttributes.Builder()
                    .setUsage(VibrationAttributes.USAGE_ALARM)
                    .build()
                vibrator.vibrate(effect, vibAttrs)
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val effect = if (vibrator.hasAmplitudeControl()) {
                    VibrationEffect.createWaveform(timings, amplitudes, 0)
                } else {
                    VibrationEffect.createWaveform(timings, 0)
                }
                val attrs = AudioAttributes.Builder()
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .build()
                @Suppress("DEPRECATION")
                vibrator.vibrate(effect, attrs)
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(timings, 0)
            }
        } catch (_: Throwable) {
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator.vibrate(VibrationEffect.createWaveform(timings, 0))
                }
            } catch (_: Throwable) {
            }
        }
    }

    fun pulseTick(durationMs: Long = 45L, amplitude: Int = 200) {
        val vibrator = getVibrator() ?: return
        if (!vibrator.hasVibrator()) return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val amp = if (vibrator.hasAmplitudeControl()) amplitude.coerceIn(1, 255) else VibrationEffect.DEFAULT_AMPLITUDE
                vibrator.vibrate(VibrationEffect.createOneShot(durationMs, amp))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(durationMs)
            }
        } catch (_: Throwable) {
        }
    }

    fun stop() {
        try {
            getVibrator()?.cancel()
        } catch (_: Throwable) {
        }
    }
}
