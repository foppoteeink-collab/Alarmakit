package com.example.alarm

import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Snooze
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.engine.HapticEngine
import com.example.model.DismissChallengeType
import com.example.ui.components.HoldToDismissButton
import com.example.ui.components.LiveOscilloscopeCanvas
import com.example.ui.components.SensoryBadge
import com.example.ui.theme.AlarmakitTheme
import com.example.ui.theme.LuminousAmber
import com.example.ui.theme.ObsidianBg
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.sqrt

class AlarmRingActivity : ComponentActivity() {

    private lateinit var hapticFeedback: HapticEngine
    private var initialPayload: ActiveAlarmPayload = ActiveAlarmPayload()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        configureLockScreenBehavior()

        hapticFeedback = HapticEngine(this)
        initialPayload = ActiveAlarmPayload.fromIntent(intent)

        if (initialPayload.screenFlashEnabled) {
            setMaxBrightness()
        }

        setContent {
            AlarmakitTheme {
                val activeFromService by AlarmServiceRegistry.activeAlarm.collectAsStateWithLifecycle()
                val isEscalated by AlarmServiceRegistry.isEscalated.collectAsStateWithLifecycle()
                val payload = activeFromService ?: initialPayload
                val effectiveScreenFlash = payload.screenFlashEnabled || isEscalated

                LaunchedEffect(effectiveScreenFlash) {
                    if (effectiveScreenFlash) {
                        setMaxBrightness()
                    }
                }

                // Prevent accidental dismissal via hardware Back button on real alarms
                BackHandler(enabled = !payload.isSimulation) {
                    // Intentionally ignored so user completes the wake-up action or snoozes
                }

                AlarmRingScreen(
                    payload = payload,
                    isEscalated = isEscalated,
                    onTickSecond = { hapticFeedback.pulseTick(55L, 230) },
                    onDismissed = {
                        AlarmForegroundService.stopAlarm(this@AlarmRingActivity)
                        if (payload.wakeUpCheckEnabled && !payload.isWakeUpCheck && !payload.isTimer && !payload.isSimulation) {
                            Toast.makeText(
                                this@AlarmRingActivity,
                                "Verificación de despertar programada en 5 minutos",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                        finish()
                    },
                    onSnooze = {
                        if (payload.isSimulation) {
                            AlarmForegroundService.stopAlarm(this@AlarmRingActivity)
                            Toast.makeText(
                                this@AlarmRingActivity,
                                "Prueba pospuesta (+${payload.snoozeMinutes} min simulados)",
                                Toast.LENGTH_SHORT
                            ).show()
                        } else {
                            AlarmForegroundService.snoozeAlarm(this@AlarmRingActivity)
                            Toast.makeText(
                                this@AlarmRingActivity,
                                "Alarma pospuesta +${payload.snoozeMinutes} minutos",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                        finish()
                    }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        initialPayload = ActiveAlarmPayload.fromIntent(intent)
    }

    private fun configureLockScreenBehavior() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
            val km = getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
            km?.requestDismissKeyguard(this, null)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
                    WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD
            )
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }

    private fun setMaxBrightness() {
        try {
            val lp = window.attributes
            lp.screenBrightness = 1.0f
            window.attributes = lp
        } catch (_: Throwable) {
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AlarmRingScreen(
    payload: ActiveAlarmPayload,
    isEscalated: Boolean,
    onTickSecond: () -> Unit,
    onDismissed: () -> Unit,
    onSnooze: () -> Unit
) {
    val effectiveScreenFlash = payload.screenFlashEnabled || isEscalated
    var currentTimeText by remember { mutableStateOf(formatNowClock()) }
    var showEarlyReleaseHint by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        while (true) {
            currentTimeText = formatNowClock()
            delay(1000L)
        }
    }

    LaunchedEffect(showEarlyReleaseHint) {
        if (showEarlyReleaseHint) {
            delay(2200L)
            showEarlyReleaseHint = false
        }
    }

    // Controlled photosensitive-safe visual pulse (~1.1 Hz) when screen flash or 30s escalation is active
    val infiniteTransition = rememberInfiniteTransition(label = "ring_screen_flash")
    val flashPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 460, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "flash_alpha"
    )

    val dynamicBgColor by animateColorAsState(
        targetValue = if (effectiveScreenFlash && flashPhase > 0.55f) {
            LuminousAmber.copy(alpha = if (isEscalated) 0.40f else 0.28f)
        } else {
            Color.Transparent
        },
        label = "flash_tint"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.primary.copy(alpha = if (effectiveScreenFlash) 0.35f + 0.35f * flashPhase else 0.18f),
                        MaterialTheme.colorScheme.background
                    )
                )
            )
            .background(dynamicBgColor)
            .safeDrawingPadding(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 560.dp)
                .padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top block: Status badges, giant clock, label, active sensory badges
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (isEscalated) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.tertiaryContainer,
                        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.tertiary)
                    ) {
                        Text(
                            text = "RESPALDO 30 s · VIBRACIÓN SOS Y LUZ ACTIVOS",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                }

                val modeBadgeText = when {
                    payload.isWakeUpCheck -> "VERIFICACIÓN DE DESPERTAR (5 MIN)"
                    payload.isTimer -> "TEMPORIZADOR FINALIZADO"
                    payload.isSimulation -> stringResource(R.string.ring_simulation_badge)
                    else -> null
                }
                if (modeBadgeText != null) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary)
                    ) {
                        Text(
                            text = modeBadgeText,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                }

                Text(
                    text = currentTimeText,
                    style = MaterialTheme.typography.displayLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.testTag("ringing_clock_text")
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = payload.label,
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.primary,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(12.dp))

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (payload.audioEnabled) {
                        SensoryBadge(
                            icon = Icons.Rounded.GraphicEq,
                            label = "${payload.melody.shortName} · ${payload.frequencyHz} Hz",
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                    if (payload.vibrationEnabled || isEscalated) {
                        SensoryBadge(
                            icon = Icons.Rounded.Vibration,
                            label = if (isEscalated) "SOS Intenso · c/1s" else "${payload.vibrationPattern.shortName} · c/${payload.vibrationIntervalSeconds}s",
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                    if (effectiveScreenFlash) {
                        SensoryBadge(
                            icon = Icons.Rounded.LightMode,
                            label = "Luz pantalla",
                            containerColor = ObsidianBg.copy(alpha = 0.7f),
                            contentColor = LuminousAmber
                        )
                    }
                    if (payload.cameraTorchEnabled || isEscalated) {
                        SensoryBadge(
                            icon = Icons.Rounded.FlashlightOn,
                            label = "Flash LED"
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                LiveOscilloscopeCanvas(
                    frequencyHz = payload.frequencyHz,
                    waveform = payload.waveform,
                    isActive = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(64.dp)
                )
            }

            // Centerpiece: Dismiss interaction (Wake-Up Check OR chosen challenge)
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                when {
                    payload.isWakeUpCheck -> {
                        Button(
                            onClick = {
                                onTickSecond()
                                onDismissed()
                            },
                            shape = RoundedCornerShape(28.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(84.dp)
                                .testTag("ring_confirm_awake_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                modifier = Modifier.size(30.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = "¡Sí, ya estoy despierto!",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    payload.dismissChallenge == DismissChallengeType.SHAKE -> {
                        ShakeChallengeCard(
                            targetShakes = 6,
                            onShakeTick = onTickSecond,
                            onCompleted = onDismissed
                        )
                    }

                    payload.dismissChallenge == DismissChallengeType.COLOR_SEQUENCE -> {
                        ColorSequenceChallengeCard(
                            onTapTick = onTickSecond,
                            onCompleted = onDismissed
                        )
                    }

                    else -> {
                        HoldToDismissButton(
                            holdSeconds = payload.holdToDismissSeconds,
                            onTickSecond = onTickSecond,
                            onDismissed = onDismissed,
                            onEarlyRelease = { showEarlyReleaseHint = true }
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        AnimatedVisibility(visible = showEarlyReleaseHint) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.tertiaryContainer
                            ) {
                                Text(
                                    text = stringResource(R.string.ring_release_hint),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Bottom: Wide Snooze button (hidden for timers and wake-up checks)
            if (!payload.isTimer && !payload.isWakeUpCheck) {
                FilledTonalButton(
                    onClick = onSnooze,
                    shape = RoundedCornerShape(24.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(64.dp)
                        .testTag("ring_snooze_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Snooze,
                        contentDescription = null
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = stringResource(R.string.ring_snooze_button, payload.snoozeMinutes),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            } else {
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun ShakeChallengeCard(
    targetShakes: Int,
    onShakeTick: () -> Unit,
    onCompleted: () -> Unit
) {
    val context = LocalContext.current
    var shakeCount by remember { mutableIntStateOf(0) }
    var hasAccelerometer by remember { mutableStateOf(true) }

    DisposableEffect(context) {
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val accelerometer = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        if (sensorManager == null || accelerometer == null) {
            hasAccelerometer = false
            onDispose { }
        } else {
            var lastShakeMs = 0L
            val listener = object : SensorEventListener {
                override fun onSensorChanged(event: SensorEvent) {
                    val x = event.values[0]
                    val y = event.values[1]
                    val z = event.values[2]
                    val gForce = sqrt(x * x + y * y + z * z) / SensorManager.GRAVITY_EARTH
                    val now = System.currentTimeMillis()
                    if (gForce > 2.15f && now - lastShakeMs > 320L) {
                        lastShakeMs = now
                        shakeCount += 1
                        onShakeTick()
                        if (shakeCount >= targetShakes) {
                            onCompleted()
                        }
                    }
                }

                override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
            }
            sensorManager.registerListener(listener, accelerometer, SensorManager.SENSOR_DELAY_UI)
            onDispose {
                sensorManager.unregisterListener(listener)
            }
        }
    }

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(2.dp, MaterialTheme.colorScheme.primary),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("shake_challenge_card")
    ) {
        Column(
            modifier = Modifier.padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "AGITA EL CELULAR PARA APAGAR",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = "$shakeCount / $targetShakes sacudidas",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            LinearProgressIndicator(
                progress = { (shakeCount.toFloat() / targetShakes.toFloat()).coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(12.dp)
                    .clip(RoundedCornerShape(6.dp))
            )
            if (!hasAccelerometer) {
                Button(
                    onClick = onCompleted,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                ) {
                    Text("Apagar alarma")
                }
            }
        }
    }
}

private data class VisualColorOption(val label: String, val color: Color)

@Composable
private fun ColorSequenceChallengeCard(
    onTapTick: () -> Unit,
    onCompleted: () -> Unit
) {
    val palette = remember {
        listOf(
            VisualColorOption("Ámbar", Color(0xFFFFB74D)),
            VisualColorOption("Cian", Color(0xFF4DD0E1)),
            VisualColorOption("Verde", Color(0xFF66BB6A)),
            VisualColorOption("Coral", Color(0xFFEF5350))
        )
    }
    val sequence = remember { palette.shuffled().take(3) }
    var currentStep by remember { mutableIntStateOf(0) }
    var wrongTapHint by remember { mutableStateOf(false) }

    val targetColor = sequence[currentStep.coerceIn(0, sequence.lastIndex)]

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(2.dp, targetColor.color),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("color_sequence_challenge_card")
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "RETO VISUAL (${currentStep + 1} / ${sequence.size})",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(targetColor.color)
                )
                Text(
                    text = "Toca el color ${targetColor.label}",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                palette.forEach { option ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = option.color,
                        modifier = Modifier
                            .weight(1f)
                            .height(64.dp)
                            .clickable {
                                if (option.label == targetColor.label) {
                                    wrongTapHint = false
                                    onTapTick()
                                    if (currentStep + 1 >= sequence.size) {
                                        onCompleted()
                                    } else {
                                        currentStep += 1
                                    }
                                } else {
                                    wrongTapHint = true
                                }
                            }
                            .testTag("color_option_${option.label}")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = option.label,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF101318)
                            )
                        }
                    }
                }
            }
            if (wrongTapHint) {
                Text(
                    text = "Intenta con el color ${targetColor.label}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

private fun formatNowClock(): String =
    SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
