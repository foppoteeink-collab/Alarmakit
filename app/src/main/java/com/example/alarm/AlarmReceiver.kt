package com.example.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.AlarmakitDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class AlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_TRIGGER_ALARM) return

        val payload = ActiveAlarmPayload.fromIntent(intent)
        AlarmForegroundService.startAlarm(context, payload)

        if (!payload.isSnooze && !payload.isSimulation && !payload.isWakeUpCheck && !payload.isTimer && payload.alarmId > 0L) {
            val pendingResult = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val dao = AlarmakitDatabase.getInstance(context).alarmDao()
                    val alarm = dao.getById(payload.alarmId)
                    if (alarm != null) {
                        if (alarm.daysMask == 0) {
                            // One-shot alarm: disable after firing
                            dao.setEnabled(alarm.id, false)
                        } else if (alarm.isEnabled) {
                            // Repeating alarm: schedule next occurrence
                            AlarmScheduler(context).scheduleAlarm(alarm)
                        }
                    }
                } finally {
                    pendingResult.finish()
                }
            }
        }
    }

    companion object {
        const val ACTION_TRIGGER_ALARM = "com.example.alarm.ACTION_TRIGGER_ALARM"
    }
}
