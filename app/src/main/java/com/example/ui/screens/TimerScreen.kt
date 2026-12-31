package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.viewmodel.TimerUiState
import com.example.viewmodel.formatTimerReadout

private data class TimerQuickPreset(val minutes: Int, val label: String)

private val QUICK_TIMER_PRESETS = listOf(
    TimerQuickPreset(3, "Té / Café"),
    TimerQuickPreset(5, "Cocina rápida"),
    TimerQuickPreset(10, "Cocina"),
    TimerQuickPreset(15, "Medicina"),
    TimerQuickPreset(25, "Enfoque"),
    TimerQuickPreset(45, "Siesta")
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TimerScreen(
    uiState: TimerUiState,
    hasFlashHardware: Boolean,
    onSelectPreset: (Int, String) -> Unit,
    onAdjustSeconds: (Int) -> Unit,
    onAudioToggle: (Boolean) -> Unit,
    onVibrationToggle: (Boolean) -> Unit,
    onScreenFlashToggle: (Boolean) -> Unit,
    onCameraTorchToggle: (Boolean) -> Unit,
    onStartOrPause: () -> Unit,
    onReset: () -> Unit,
    onTestAlert: () -> Unit,
    modifier: Modifier = Modifier
) {
    val animatedProgress by animateFloatAsState(
        targetValue = uiState.progress,
        animationSpec = tween(durationMillis = 350),
        label = "timer_ring_progress"
    )

    val trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
    val activeRingColor = if (uiState.isRunning) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.secondary
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp)
        ) {
            // Scrollable middle content
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Temporizador",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Cocina, medicinas y siestas con luz y vibración",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    OutlinedButton(
                        onClick = onTestAlert,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        modifier = Modifier.testTag("timer_test_alert_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.NotificationsActive,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Probar")
                    }
                }

                // Visual Circular Countdown Ring
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(220.dp)
                        .padding(8.dp)
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val strokeWidth = 14.dp.toPx()
                        drawArc(
                            color = trackColor,
                            startAngle = -90f,
                            sweepAngle = 360f,
                            useCenter = false,
                            style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                        )
                        drawArc(
                            color = activeRingColor,
                            startAngle = -90f,
                            sweepAngle = 360f * animatedProgress,
                            useCenter = false,
                            style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                        )
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (uiState.isRunning) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHigh
                            }
                        ) {
                            Text(
                                text = if (uiState.isRunning) "ACTIVO · ${uiState.label}" else uiState.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (uiState.isRunning) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = formatTimerReadout(uiState.remainingSeconds),
                            style = MaterialTheme.typography.displayMedium.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.testTag("timer_readout_text")
                        )
                        if (uiState.activeProfile != null) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "${uiState.activeProfile.frequencyHz} Hz",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                }

                // Quick +/- Steppers (when not running)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally)
                ) {
                    FilledTonalButton(
                        onClick = { onAdjustSeconds(-60) },
                        enabled = !uiState.isRunning && uiState.totalSeconds > 60,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("timer_minus_1m")
                    ) {
                        Icon(Icons.Rounded.Remove, contentDescription = "Restar 1 minuto", modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("1 min")
                    }
                    FilledTonalButton(
                        onClick = { onAdjustSeconds(60) },
                        enabled = !uiState.isRunning,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("timer_plus_1m")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "Sumar 1 minuto", modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("1 min")
                    }
                    FilledTonalButton(
                        onClick = { onAdjustSeconds(300) },
                        enabled = !uiState.isRunning,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("timer_plus_5m")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "Sumar 5 minutos", modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("5 min")
                    }
                }

                // Quick Presets Card
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Accesos rápidos",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            QUICK_TIMER_PRESETS.forEach { preset ->
                                val selected = uiState.totalSeconds == preset.minutes * 60 && uiState.label == preset.label
                                FilterChip(
                                    selected = selected,
                                    onClick = { onSelectPreset(preset.minutes, preset.label) },
                                    label = { Text("${preset.minutes} min · ${preset.label}") },
                                    modifier = Modifier.testTag("timer_preset_${preset.minutes}")
                                )
                            }
                        }
                    }
                }

                // Sensory Outputs Card (Clear Deaf-Friendly Toggles)
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Cómo avisarte al terminar",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(
                                selected = uiState.audioEnabled,
                                onClick = { onAudioToggle(!uiState.audioEnabled) },
                                label = { Text("Sonido (${uiState.activeProfile?.frequencyHz ?: 3250} Hz)") },
                                leadingIcon = {
                                    Icon(Icons.Rounded.GraphicEq, contentDescription = null, modifier = Modifier.size(18.dp))
                                },
                                modifier = Modifier.testTag("timer_toggle_audio")
                            )
                            FilterChip(
                                selected = uiState.vibrationEnabled,
                                onClick = { onVibrationToggle(!uiState.vibrationEnabled) },
                                label = { Text("Vibración fuerte") },
                                leadingIcon = {
                                    Icon(Icons.Rounded.Vibration, contentDescription = null, modifier = Modifier.size(18.dp))
                                },
                                modifier = Modifier.testTag("timer_toggle_vibration")
                            )
                            FilterChip(
                                selected = uiState.screenFlashEnabled,
                                onClick = { onScreenFlashToggle(!uiState.screenFlashEnabled) },
                                label = { Text("Luz pantalla") },
                                leadingIcon = {
                                    Icon(Icons.Rounded.LightMode, contentDescription = null, modifier = Modifier.size(18.dp))
                                },
                                modifier = Modifier.testTag("timer_toggle_flash")
                            )
                            if (hasFlashHardware) {
                                FilterChip(
                                    selected = uiState.cameraTorchEnabled,
                                    onClick = { onCameraTorchToggle(!uiState.cameraTorchEnabled) },
                                    label = { Text("Flash LED") },
                                    leadingIcon = {
                                        Icon(Icons.Rounded.FlashlightOn, contentDescription = null, modifier = Modifier.size(18.dp))
                                    },
                                    modifier = Modifier.testTag("timer_toggle_torch")
                                )
                            }
                        }
                    }
                }
            }

            // Always-Visible Docked Action Bar
            Surface(
                tonalElevation = 4.dp,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = onReset,
                        modifier = Modifier
                            .height(52.dp)
                            .testTag("timer_reset_button")
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Reiniciar")
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Reiniciar")
                    }
                    Button(
                        onClick = onStartOrPause,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (uiState.isRunning) {
                                MaterialTheme.colorScheme.tertiary
                            } else {
                                MaterialTheme.colorScheme.primary
                            }
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .testTag("timer_start_pause_button")
                    ) {
                        Icon(
                            imageVector = if (uiState.isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = null
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (uiState.isRunning) "Pausar" else "Iniciar temporizador",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}
