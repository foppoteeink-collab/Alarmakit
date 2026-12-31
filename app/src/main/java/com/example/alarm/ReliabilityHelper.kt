package com.example.alarm

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.core.content.ContextCompat
import kotlin.math.roundToInt

data class ReliabilityStatus(
    val hasNotifications: Boolean = true,
    val canScheduleExactAlarms: Boolean = true,
    val canUseFullScreenIntent: Boolean = true,
    val isIgnoringBatteryOptimizations: Boolean = true,
    val alarmVolumePercent: Int = 85,
    val alarmVolumeCurrent: Int = 6,
    val alarmVolumeMax: Int = 7
) {
    val isAlarmVolumeLow: Boolean
        get() = alarmVolumePercent < 35

    val pendingIssuesCount: Int
        get() {
            var count = 0
            if (!hasNotifications) count++
            if (!canScheduleExactAlarms) count++
            if (!canUseFullScreenIntent) count++
            if (!isIgnoringBatteryOptimizations) count++
            if (isAlarmVolumeLow) count++
            return count
        }

    val isAllReady: Boolean
        get() = pendingIssuesCount == 0
}

object ReliabilityHelper {

    fun inspect(context: Context): ReliabilityStatus {
        val hasNotifications = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
        val canExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager?.canScheduleExactAlarms() ?: false
        } else {
            true
        }

        val notifManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        val canFullScreen = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            notifManager?.canUseFullScreenIntent() ?: true
        } else {
            true
        }

        val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val ignoringBattery = try {
            powerManager?.isIgnoringBatteryOptimizations(context.packageName) ?: true
        } catch (_: Throwable) {
            true
        }

        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        val maxVol = (audioManager?.getStreamMaxVolume(AudioManager.STREAM_ALARM) ?: 7).coerceAtLeast(1)
        val curVol = (audioManager?.getStreamVolume(AudioManager.STREAM_ALARM) ?: maxVol).coerceIn(0, maxVol)
        val pct = ((curVol.toFloat() / maxVol.toFloat()) * 100f).roundToInt().coerceIn(0, 100)

        return ReliabilityStatus(
            hasNotifications = hasNotifications,
            canScheduleExactAlarms = canExact,
            canUseFullScreenIntent = canFullScreen,
            isIgnoringBatteryOptimizations = ignoringBattery,
            alarmVolumePercent = pct,
            alarmVolumeCurrent = curVol,
            alarmVolumeMax = maxVol
        )
    }

    fun boostAlarmVolumeNow(context: Context, targetPercent: Int = 85): Int {
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return 85
        val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_ALARM).coerceAtLeast(1)
        val target = ((maxVol * targetPercent) / 100f).roundToInt().coerceIn(1, maxVol)
        try {
            audioManager.setStreamVolume(
                AudioManager.STREAM_ALARM,
                target,
                AudioManager.FLAG_SHOW_UI
            )
        } catch (_: Throwable) {
        }
        return ((target.toFloat() / maxVol.toFloat()) * 100f).roundToInt()
    }

    fun openExactAlarmSettings(context: Context) {
        val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                data = Uri.parse("package:${context.packageName}")
            }
        } else {
            buildAppDetailsIntent(context)
        }
        safeStart(context, intent)
    }

    fun openFullScreenIntentSettings(context: Context) {
        val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT).apply {
                data = Uri.parse("package:${context.packageName}")
            }
        } else {
            buildAppDetailsIntent(context)
        }
        safeStart(context, intent)
    }

    fun openBatteryOptimizationSettings(context: Context) {
        // Uses Play-policy-compliant general battery optimization list (no REQUEST_IGNORE_BATTERY_OPTIMIZATIONS permission needed)
        val intent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
        if (!safeStart(context, intent)) {
            safeStart(context, buildAppDetailsIntent(context))
        }
    }

    fun openAppDetailsSettings(context: Context) {
        safeStart(context, buildAppDetailsIntent(context))
    }

    private fun buildAppDetailsIntent(context: Context): Intent =
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.parse("package:${context.packageName}")
        }

    private fun safeStart(context: Context, intent: Intent): Boolean {
        return try {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            true
        } catch (_: Throwable) {
            false
        }
    }
}
