package com.example.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.MainActivity
import com.example.data.AlarmEntity
import com.example.data.HearingProfileEntity
import com.example.model.AlarmMelody
import com.example.model.AlarmTimeUtils
import com.example.model.DismissChallengeType
import com.example.model.MelodyTuningMode
import com.example.model.PulseCadence
import com.example.model.VibrationPattern
import com.example.model.WaveformType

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
        val payload = ActiveAlarmPayload.fromAlarm(alarm, isSimulation = false)
        scheduleInternal(
            requestCode = alarm.id.toInt(),
            triggerAtMillis = triggerAtMillis,
            intent = buildReceiverIntent(payload)
        )
        return triggerAtMillis
    }

    fun scheduleSnooze(payload: ActiveAlarmPayload, snoozeMinutes: Int): Long {
        val minutes = snoozeMinutes.coerceIn(1, 30)
        val triggerAtMillis = System.currentTimeMillis() + minutes * 60_000L
        val snoozePayload = payload.copy(
            label = if (payload.label.endsWith("(Pospuesta)")) payload.label else "${payload.label} (Pospuesta)",
            isSnooze = true,
            isSimulation = false,
            isWakeUpCheck = false
        )
        val snoozeRequestCode = (payload.alarmId.toInt() + 100_000)
        scheduleInternal(
            requestCode = snoozeRequestCode,
            triggerAtMillis = triggerAtMillis,
            intent = buildReceiverIntent(snoozePayload)
        )
        return triggerAtMillis
    }

    fun scheduleWakeUpCheck(payload: ActiveAlarmPayload, delayMinutes: Int = 5): Long {
        val triggerAtMillis = System.currentTimeMillis() + delayMinutes.coerceIn(1, 15) * 60_000L
        val checkPayload = payload.copy(
            label = "¿Ya estás despierto?",
            isWakeUpCheck = true,
            wakeUpCheckEnabled = false,
            isSnooze = false,
            isSimulation = false,
            isTimer = false,
            escalateAfter30s = true,
            dismissChallengeName = DismissChallengeType.HOLD.name
        )
        val checkRequestCode = (payload.alarmId.toInt() + 200_000)
        scheduleInternal(
            requestCode = checkRequestCode,
            triggerAtMillis = triggerAtMillis,
            intent = buildReceiverIntent(checkPayload)
        )
        return triggerAtMillis
    }

    fun scheduleTimer(
        durationMillis: Long,
        label: String,
        profile: HearingProfileEntity?,
        audioEnabled: Boolean,
        vibrationEnabled: Boolean,
        screenFlashEnabled: Boolean,
        cameraTorchEnabled: Boolean
    ): Long {
        val triggerAtMillis = System.currentTimeMillis() + durationMillis.coerceAtLeast(1_000L)
        val timerPayload = ActiveAlarmPayload(
            alarmId = TIMER_REQUEST_CODE.toLong(),
            label = label.ifBlank { "Temporizador terminado" },
            frequencyHz = profile?.frequencyHz ?: 3250,
            secondaryFrequencyHz = profile?.secondaryFrequencyHz ?: 6000,
            waveformName = profile?.waveformName ?: WaveformType.HARMONIC_PULSE.name,
            cadenceName = profile?.cadenceName ?: PulseCadence.RHYTHMIC.name,
            melodyName = profile?.melodyName ?: AlarmMelody.MORNING_BIRDS.name,
            tuningModeName = profile?.tuningModeName ?: MelodyTuningMode.STRICT_BAND.name,
            highPowerBoost = profile?.highPowerBoost ?: true,
            audioEnabled = audioEnabled && (profile?.isDeafOptimized != true),
            gradualRamp = false,
            vibrationEnabled = vibrationEnabled,
            vibrationPatternName = VibrationPattern.HEARTBEAT.name,
            vibrationIntervalSeconds = 1,
            screenFlashEnabled = screenFlashEnabled,
            cameraTorchEnabled = cameraTorchEnabled,
            escalateAfter30s = true,
            holdToDismissSeconds = 2,
            snoozeMinutes = 5,
            dismissChallengeName = DismissChallengeType.HOLD.name,
            wakeUpCheckEnabled = false,
            isWakeUpCheck = false,
            isTimer = true,
            isSnooze = false,
            isSimulation = false
        )
        scheduleInternal(
            requestCode = TIMER_REQUEST_CODE,
            triggerAtMillis = triggerAtMillis,
            intent = buildReceiverIntent(timerPayload)
        )
        return triggerAtMillis
    }

    fun cancelTimer() {
        cancelRequestCode(TIMER_REQUEST_CODE)
    }

    fun cancelAlarm(alarmId: Long) {
        cancelRequestCode(alarmId.toInt())
        cancelRequestCode(alarmId.toInt() + 100_000)
        cancelRequestCode(alarmId.toInt() + 200_000)
    }

    private fun cancelRequestCode(requestCode: Int) {
        val manager = alarmManager ?: return
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = AlarmReceiver.ACTION_TRIGGER_ALARM
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        manager.cancel(pendingIntent)
        pendingIntent.cancel()
    }

    private fun buildReceiverIntent(payload: ActiveAlarmPayload): Intent {
        return Intent(context, AlarmReceiver::class.java).apply {
            action = AlarmReceiver.ACTION_TRIGGER_ALARM
            payload.writeToIntent(this)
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

    companion object {
        const val TIMER_REQUEST_CODE = 300_001
    }
}
