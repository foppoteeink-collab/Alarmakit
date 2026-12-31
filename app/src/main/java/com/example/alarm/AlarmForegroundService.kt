package com.example.alarm

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioManager
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.AlarmPreferences
import com.example.engine.HapticEngine
import com.example.engine.ToneConfig
import com.example.engine.ToneSynthesizer
import com.example.engine.TorchController
import com.example.model.VibrationPattern
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

object AlarmServiceRegistry {
    private val _activeAlarm = MutableStateFlow<ActiveAlarmPayload?>(null)
    val activeAlarm: StateFlow<ActiveAlarmPayload?> = _activeAlarm.asStateFlow()

    private val _isEscalated = MutableStateFlow(false)
    val isEscalated: StateFlow<Boolean> = _isEscalated.asStateFlow()

    internal fun setActive(payload: ActiveAlarmPayload?) {
        _activeAlarm.value = payload
    }

    internal fun setEscalated(escalated: Boolean) {
        _isEscalated.value = escalated
    }
}

class AlarmForegroundService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val toneSynthesizer = ToneSynthesizer()
    private lateinit var hapticEngine: HapticEngine
    private lateinit var torchController: TorchController
    private lateinit var preferences: AlarmPreferences
    private var wakeLock: PowerManager.WakeLock? = null
    private var currentPayload: ActiveAlarmPayload? = null
    private var escalationJob: Job? = null
    private var previousAlarmVolume: Int? = null

    override fun onCreate() {
        super.onCreate()
        hapticEngine = HapticEngine(this)
        torchController = TorchController(this)
        preferences = AlarmPreferences(this)
        ensureNotificationChannel(this)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP_ALARM -> {
                val payload = currentPayload ?: AlarmServiceRegistry.activeAlarm.value
                stopAllSensoryEngines()
                if (payload != null &&
                    payload.wakeUpCheckEnabled &&
                    !payload.isWakeUpCheck &&
                    !payload.isTimer &&
                    !payload.isSimulation
                ) {
                    AlarmScheduler(this).scheduleWakeUpCheck(payload, delayMinutes = 5)
                }
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_SNOOZE_ALARM -> {
                val payload = currentPayload ?: AlarmServiceRegistry.activeAlarm.value
                stopAllSensoryEngines()
                if (payload != null && !payload.isSimulation && !payload.isTimer) {
                    AlarmScheduler(this).scheduleSnooze(payload, payload.snoozeMinutes)
                }
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_START_ALARM, null -> {
                val payload = ActiveAlarmPayload.fromIntent(intent)
                startRinging(payload)
                return START_NOT_STICKY
            }
            else -> return START_NOT_STICKY
        }
    }

    private fun startRinging(payload: ActiveAlarmPayload) {
        stopAllSensoryEngines()
        currentPayload = payload
        AlarmServiceRegistry.setActive(payload)
        AlarmServiceRegistry.setEscalated(false)

        val notification = buildAlarmNotification(payload)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }

        acquireWakeLock()

        // Automatically raise STREAM_ALARM volume if enabled so a silenced phone never misses an alarm
        if (!payload.isSimulation && payload.audioEnabled) {
            serviceScope.launch {
                val defaults = try {
                    preferences.getSnapshot()
                } catch (_: Throwable) {
                    null
                }
                if (defaults?.autoBoostAlarmVolume != false) {
                    ensureAlarmVolumeAudible()
                }
            }
        }

        val initialToneConfig = ToneConfig(
            frequencyHz = payload.frequencyHz,
            secondaryFrequencyHz = payload.secondaryFrequencyHz,
            waveform = payload.waveform,
            cadence = payload.cadence,
            melody = payload.melody,
            tuningMode = payload.tuningMode,
            highPowerBoost = payload.highPowerBoost,
            gradualRamp = if (payload.isWakeUpCheck) true else payload.gradualRamp,
            useAlarmStream = !payload.isSimulation,
            maxGain = if (payload.highPowerBoost) 0.98 else 0.92
        )

        if (payload.audioEnabled) {
            toneSynthesizer.start(initialToneConfig)
        }

        if (payload.vibrationEnabled || payload.isWakeUpCheck) {
            hapticEngine.startPattern(
                pattern = payload.vibrationPattern,
                intervalSeconds = payload.vibrationIntervalSeconds
            )
        }

        if (payload.cameraTorchEnabled) {
            torchController.startFlashing()
        }

        // 30-second safety escalation: if not dismissed or snoozed in 30 s, escalate to SOS haptics + High-Power audio + visual flash
        if (payload.escalateAfter30s || payload.isWakeUpCheck) {
            escalationJob = serviceScope.launch {
                delay(30_000L)
                AlarmServiceRegistry.setEscalated(true)
                hapticEngine.startPattern(
                    pattern = VibrationPattern.SOS_INTENSE,
                    intervalSeconds = 1
                )
                if (payload.audioEnabled) {
                    toneSynthesizer.updateConfig(
                        initialToneConfig.copy(
                            highPowerBoost = true,
                            gradualRamp = false,
                            maxGain = 1.0
                        )
                    )
                }
                torchController.startFlashing()
            }
        }

        val ringIntent = Intent(this, AlarmRingActivity::class.java).apply {
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP
            )
            payload.writeToIntent(this)
        }
        try {
            startActivity(ringIntent)
        } catch (_: Throwable) {
        }
    }

    private fun ensureAlarmVolumeAudible() {
        try {
            val audioManager = getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
            val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_ALARM).coerceAtLeast(1)
            val currentVol = audioManager.getStreamVolume(AudioManager.STREAM_ALARM)
            val targetVol = (maxVol * 0.88f).roundToInt().coerceIn(1, maxVol)
            if (currentVol < targetVol) {
                previousAlarmVolume = currentVol
                audioManager.setStreamVolume(AudioManager.STREAM_ALARM, targetVol, 0)
            }
        } catch (_: Throwable) {
        }
    }

    private fun restorePreviousAlarmVolume() {
        val prev = previousAlarmVolume ?: return
        previousAlarmVolume = null
        try {
            val audioManager = getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
            val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_ALARM).coerceAtLeast(1)
            audioManager.setStreamVolume(AudioManager.STREAM_ALARM, prev.coerceIn(0, maxVol), 0)
        } catch (_: Throwable) {
        }
    }

    private fun buildAlarmNotification(payload: ActiveAlarmPayload): Notification {
        val fullScreenIntent = Intent(this, AlarmRingActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            payload.writeToIntent(this)
        }
        val fullScreenPendingIntent = PendingIntent.getActivity(
            this,
            9001,
            fullScreenIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val snoozeIntent = Intent(this, AlarmForegroundService::class.java).apply {
            action = ACTION_SNOOZE_ALARM
        }
        val snoozePendingIntent = PendingIntent.getService(
            this,
            9002,
            snoozeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val summary = buildString {
            if (payload.isWakeUpCheck) {
                append("Confirma que ya estás despierto")
            } else {
                if (payload.audioEnabled) append("${payload.melody.shortName} · ${payload.frequencyHz} Hz")
                if (payload.audioEnabled && payload.vibrationEnabled) append(" · ")
                if (payload.vibrationEnabled) append(payload.vibrationPattern.shortName)
                if (payload.isSimulation) append(" · Prueba")
                if (payload.isTimer) append(" · Temporizador")
            }
        }

        val builder = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle(payload.label)
            .setContentText(summary.ifBlank { getString(R.string.notification_alarm_ringing) })
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setAutoCancel(false)
            .setContentIntent(fullScreenPendingIntent)
            .setFullScreenIntent(fullScreenPendingIntent, true)

        if (!payload.isTimer && !payload.isWakeUpCheck) {
            builder.addAction(
                android.R.drawable.ic_media_pause,
                "+${payload.snoozeMinutes} min",
                snoozePendingIntent
            )
        }

        return builder.build()
    }

    private fun acquireWakeLock() {
        try {
            val pm = getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return
            wakeLock = pm.newWakeLock(
                PowerManager.PARTIAL_WAKE_LOCK,
                "Alarmakit::ActiveAlarmWakeLock"
            ).apply {
                setReferenceCounted(false)
                acquire(10 * 60 * 1000L)
            }
        } catch (_: Throwable) {
        }
    }

    private fun stopAllSensoryEngines() {
        escalationJob?.cancel()
        escalationJob = null
        toneSynthesizer.stop()
        if (::hapticEngine.isInitialized) hapticEngine.stop()
        if (::torchController.isInitialized) torchController.stop()
        restorePreviousAlarmVolume()
        try {
            if (wakeLock?.isHeld == true) wakeLock?.release()
        } catch (_: Throwable) {
        }
        wakeLock = null
        currentPayload = null
        AlarmServiceRegistry.setActive(null)
        AlarmServiceRegistry.setEscalated(false)
    }

    override fun onDestroy() {
        stopAllSensoryEngines()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val CHANNEL_ID = "alarmakit_alarm_channel_v1"
        const val NOTIFICATION_ID = 4401
        const val ACTION_START_ALARM = "com.example.alarm.ACTION_START_ALARM"
        const val ACTION_STOP_ALARM = "com.example.alarm.ACTION_STOP_ALARM"
        const val ACTION_SNOOZE_ALARM = "com.example.alarm.ACTION_SNOOZE_ALARM"

        fun ensureNotificationChannel(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val manager = context.getSystemService(NotificationManager::class.java) ?: return
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    context.getString(R.string.notification_channel_alarm_name),
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = context.getString(R.string.notification_channel_alarm_desc)
                    lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                    setBypassDnd(true)
                    enableVibration(false)
                    setSound(null, null)
                }
                manager.createNotificationChannel(channel)
            }
        }

        fun startAlarm(context: Context, payload: ActiveAlarmPayload) {
            ensureNotificationChannel(context)
            val intent = Intent(context, AlarmForegroundService::class.java).apply {
                action = ACTION_START_ALARM
                payload.writeToIntent(this)
            }
            ContextCompat.startForegroundService(context, intent)
        }

        fun startSimulation(context: Context, payload: ActiveAlarmPayload) {
            val simPayload = payload.copy(isSimulation = true)
            startAlarm(context, simPayload)
            val ringIntent = Intent(context, AlarmRingActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                if (context !is android.app.Activity) {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                simPayload.writeToIntent(this)
            }
            try {
                context.startActivity(ringIntent)
            } catch (_: Throwable) {
            }
        }

        fun stopAlarm(context: Context) {
            val intent = Intent(context, AlarmForegroundService::class.java).apply {
                action = ACTION_STOP_ALARM
            }
            try {
                context.startService(intent)
            } catch (_: Throwable) {
                context.stopService(Intent(context, AlarmForegroundService::class.java))
            }
        }

        fun snoozeAlarm(context: Context) {
            val intent = Intent(context, AlarmForegroundService::class.java).apply {
                action = ACTION_SNOOZE_ALARM
            }
            try {
                context.startService(intent)
            } catch (_: Throwable) {
            }
        }
    }
}
