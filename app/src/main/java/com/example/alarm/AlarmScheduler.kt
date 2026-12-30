package com.example.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.MainActivity
import com.example.data.AlarmEntity
import com.example.model.AlarmTimeUtils

class AlarmScheduler(private val context: Context) {

    private val alarmManager: AlarmManager?
        get() = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager

    fun canScheduleExactAlarms(): Boolean {
        val manager = alarmManager ?: return false
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            manager.canScheduleExactAlarms()
        } else {
            true
        }
    }

    fun scheduleAlarm(alarm: AlarmEntity): Long? {
        if (!alarm.isEnabled) {
            cancelAlarm(alarm.id)
            return null
        }
        val triggerAtMillis = AlarmTimeUtils.calculateNextTriggerMillis(
            hour = alarm.hour,
            minute = alarm.minute,
            daysMask = alarm.daysMask
        )
        scheduleInternal(
            requestCode = alarm.id.toInt(),
            triggerAtMillis = triggerAtMillis,
            intent = buildReceiverIntent(alarm, isSnooze = false)
        )
        return triggerAtMillis
    }

    fun scheduleSnooze(payload: ActiveAlarmPayload, snoozeMinutes: Int): Long {
        val minutes = snoozeMinutes.coerceIn(1, 30)
        val triggerAtMillis = System.currentTimeMillis() + minutes * 60_000L
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = AlarmReceiver.ACTION_TRIGGER_ALARM
            putExtra(AlarmExtras.ALARM_ID, payload.alarmId)
            putExtra(AlarmExtras.LABEL, "${payload.label} (Pospuesta)")
            putExtra(AlarmExtras.FREQUENCY_HZ, payload.frequencyHz)
            putExtra(AlarmExtras.SECONDARY_FREQUENCY_HZ, payload.secondaryFrequencyHz)
            putExtra(AlarmExtras.WAVEFORM_NAME, payload.waveformName)
            putExtra(AlarmExtras.CADENCE_NAME, payload.cadenceName)
            putExtra(AlarmExtras.MELODY_NAME, payload.melodyName)
            putExtra(AlarmExtras.TUNING_MODE_NAME, payload.tuningModeName)
            putExtra(AlarmExtras.HIGH_POWER_BOOST, payload.highPowerBoost)
            putExtra(AlarmExtras.AUDIO_ENABLED, payload.audioEnabled)
            putExtra(AlarmExtras.GRADUAL_RAMP, payload.gradualRamp)
            putExtra(AlarmExtras.VIBRATION_ENABLED, payload.vibrationEnabled)
            putExtra(AlarmExtras.VIBRATION_PATTERN, payload.vibrationPatternName)
            putExtra(AlarmExtras.VIBRATION_INTERVAL_SEC, payload.vibrationIntervalSeconds)
            putExtra(AlarmExtras.SCREEN_FLASH, payload.screenFlashEnabled)
            putExtra(AlarmExtras.CAMERA_TORCH, payload.cameraTorchEnabled)
            putExtra(AlarmExtras.ESCALATE_AFTER_30S, payload.escalateAfter30s)
            putExtra(AlarmExtras.HOLD_SECONDS, payload.holdToDismissSeconds)
            putExtra(AlarmExtras.SNOOZE_MINUTES, payload.snoozeMinutes)
            putExtra(AlarmExtras.IS_SNOOZE, true)
            putExtra(AlarmExtras.IS_SIMULATION, false)
        }
        val snoozeRequestCode = (payload.alarmId.toInt() + 100_000)
        scheduleInternal(
            requestCode = snoozeRequestCode,
            triggerAtMillis = triggerAtMillis,
            intent = intent
        )
        return triggerAtMillis
    }

    fun cancelAlarm(alarmId: Long) {
        val manager = alarmManager ?: return
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = AlarmReceiver.ACTION_TRIGGER_ALARM
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            alarmId.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        manager.cancel(pendingIntent)
        pendingIntent.cancel()
    }

    private fun buildReceiverIntent(alarm: AlarmEntity, isSnooze: Boolean): Intent {
        return Intent(context, AlarmReceiver::class.java).apply {
            action = AlarmReceiver.ACTION_TRIGGER_ALARM
            putExtra(AlarmExtras.ALARM_ID, alarm.id)
            putExtra(AlarmExtras.LABEL, alarm.label)
            putExtra(AlarmExtras.FREQUENCY_HZ, alarm.frequencyHz)
            putExtra(AlarmExtras.SECONDARY_FREQUENCY_HZ, alarm.secondaryFrequencyHz)
            putExtra(AlarmExtras.WAVEFORM_NAME, alarm.waveformName)
            putExtra(AlarmExtras.CADENCE_NAME, alarm.cadenceName)
            putExtra(AlarmExtras.MELODY_NAME, alarm.melodyName)
            putExtra(AlarmExtras.TUNING_MODE_NAME, alarm.tuningModeName)
            putExtra(AlarmExtras.HIGH_POWER_BOOST, alarm.highPowerBoost)
            putExtra(AlarmExtras.AUDIO_ENABLED, alarm.audioEnabled)
            putExtra(AlarmExtras.GRADUAL_RAMP, alarm.gradualRamp)
            putExtra(AlarmExtras.VIBRATION_ENABLED, alarm.vibrationEnabled)
            putExtra(AlarmExtras.VIBRATION_PATTERN, alarm.vibrationPatternName)
            putExtra(AlarmExtras.VIBRATION_INTERVAL_SEC, alarm.vibrationIntervalSeconds)
            putExtra(AlarmExtras.SCREEN_FLASH, alarm.screenFlashEnabled)
            putExtra(AlarmExtras.CAMERA_TORCH, alarm.cameraTorchEnabled)
            putExtra(AlarmExtras.ESCALATE_AFTER_30S, alarm.escalateAfter30s)
            putExtra(AlarmExtras.HOLD_SECONDS, alarm.holdToDismissSeconds)
            putExtra(AlarmExtras.SNOOZE_MINUTES, alarm.snoozeMinutes)
            putExtra(AlarmExtras.IS_SNOOZE, isSnooze)
            putExtra(AlarmExtras.IS_SIMULATION, false)
        }
    }

    private fun scheduleInternal(requestCode: Int, triggerAtMillis: Long, intent: Intent) {
        val manager = alarmManager ?: return
        val operation = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val showIntent = PendingIntent.getActivity(
            context,
            requestCode + 50_000,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        try {
            if (canScheduleExactAlarms()) {
                val alarmClockInfo = AlarmManager.AlarmClockInfo(triggerAtMillis, showIntent)
                manager.setAlarmClock(alarmClockInfo, operation)
            } else {
                manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, operation)
            }
        } catch (_: SecurityException) {
            manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, operation)
        }
    }
}
