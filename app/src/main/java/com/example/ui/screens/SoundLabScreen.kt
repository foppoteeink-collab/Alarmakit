package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AlarmOn
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CompareArrows
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.HearingProfileEntity
import com.example.model.AlarmMelody
import com.example.model.DismissChallengeType
import com.example.model.MelodyTuningMode
import com.example.model.PulseCadence
import com.example.model.VibrationPattern
import com.example.model.WaveformType
import com.example.ui.components.LiveOscilloscopeCanvas
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.viewmodel.SoundLabUiState
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.roundToInt

private const val MIN_HZ = 80.0
private const val MAX_HZ = 8000.0

private fun hzToLogSlider(hz: Int): Float {
    val clamped = hz.coerceIn(MIN_HZ.toInt(), MAX_HZ.toInt()).toDouble()
    return ((ln(clamped) - ln(MIN_HZ)) / (ln(MAX_HZ) - ln(MIN_HZ))).toFloat().coerceIn(0f, 1f)
}

private fun logSliderToHz(fraction: Float): Int {
    val value = exp(ln(MIN_HZ) + fraction.coerceIn(0f, 1f) * (ln(MAX_HZ) - ln(MIN_HZ)))
    return ((value / 5.0).roundToInt() * 5).coerceIn(MIN_HZ.toInt(), MAX_HZ.toInt())
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SoundLabScreen(
    uiState: SoundLabUiState,
    hasFlashHardware: Boolean,
    onFrequencyChange: (Int) -> Unit,
    onAdjustFrequency: (Int) -> Unit,
    onSecondaryFrequencyChange: (Int) -> Unit,
    onWaveformChange: (WaveformType) -> Unit,
    onCadenceChange: (PulseCadence) -> Unit,
    onMelodyChange: (AlarmMelody) -> Unit,
    onTuningModeChange: (MelodyTuningMode) -> Unit,
    onHighPowerBoostChange: (Boolean) -> Unit,
    onGradualRampChange: (Boolean) -> Unit,
    onUseAlarmStreamChange: (Boolean) -> Unit,
    onToggleABComparison: () -> Unit,
    onToggleSound: () -> Unit,
    onVibrationPatternChange: (VibrationPattern) -> Unit,
    onVibrationIntervalChange: (Int) -> Unit,
    onToggleVibration: () -> Unit,
    onScreenFlashChange: (Boolean) -> Unit,
    onCameraTorchChange: (Boolean) -> Unit,
    onEscalateAfter30sChange: (Boolean) -> Unit,
    onDismissChallengeChange: (DismissChallengeType) -> Unit,
    onLoadProfile: (HearingProfileEntity) -> Unit,
    onActivateProfile: (HearingProfileEntity) -> Unit,
    onDeleteProfile: (HearingProfileEntity) -> Unit,
    onCustomProfileNameChange: (String) -> Unit,
    onSaveCustomProfile: (Boolean) -> Unit,
    onSimulateFullAlarm: () -> Unit,
    onStopAll: () -> Unit,
    modifier: Modifier = Modifier
) {
    DisposableEffect(Unit) {
        onDispose { onStopAll() }
    }

    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Sonido", "Vibra y Luz", "Perfiles")

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp)
        ) {
            // 1. ALWAYS-VISIBLE LIVE MONITOR HEADER (never scrolls off screen!)
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(
                    width = if (uiState.isPlayingSound || uiState.isTestingVibration) 1.5.dp else 1.dp,
                    color = if (uiState.isPlayingSound || uiState.isTestingVibration) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.outlineVariant
                    }
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                shape = RoundedCornerShape(18.dp)
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .clip(CircleShape)
                                    .background(
                                        when {
                                            uiState.isPlayingSound || uiState.isTestingVibration -> MaterialTheme.colorScheme.primary
                                            else -> MaterialTheme.colorScheme.outlineVariant
                                        }
                                    )
                            )
                            Text(
                                text = if (uiState.isComparingStandardAudio) "1000 Hz (Normal)" else "${uiState.frequencyHz} Hz",
                                style = MaterialTheme.typography.headlineSmall.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = if (uiState.isComparingStandardAudio) {
                                    MaterialTheme.colorScheme.tertiary
                                } else {
                                    MaterialTheme.colorScheme.primary
                                }
                            )
                        }
                        Text(
                            text = if (uiState.isComparingStandardAudio) {
                                "Modo Antes (Estándar)"
                            } else {
                                "${uiState.melody.shortName} · ${uiState.effectiveMinHz}–${uiState.effectiveMaxHz} Hz"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    LiveOscilloscopeCanvas(
                        frequencyHz = if (uiState.isComparingStandardAudio) 1000 else uiState.frequencyHz,
                        waveform = if (uiState.isComparingStandardAudio) WaveformType.PURE_SINE else uiState.waveform,
                        isActive = uiState.isPlayingSound || uiState.isTestingVibration,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(42.dp)
                    )
                }
            }

            // 2. CLEAN 3-SEGMENT SUB-NAVIGATION (zero endless wall of cards!)
            SingleChoiceSegmentedButtonRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 8.dp)
            ) {
                tabs.forEachIndexed { index, title ->
                    SegmentedButton(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        shape = SegmentedButtonDefaults.itemShape(index = index, count = tabs.size),
                        modifier = Modifier.testTag("lab_subtab_$index")
                    ) {
                        Text(title, maxLines = 1)
                    }
                }
            }

            // 3. FOCUSED SCROLLABLE TAB CONTENT
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                when (selectedTab) {
                    0 -> SoundSectionContent(
                        uiState = uiState,
                        onFrequencyChange = onFrequencyChange,
                        onAdjustFrequency = onAdjustFrequency,
                        onSecondaryFrequencyChange = onSecondaryFrequencyChange,
                        onWaveformChange = onWaveformChange,
                        onCadenceChange = onCadenceChange,
                        onMelodyChange = onMelodyChange,
                        onTuningModeChange = onTuningModeChange,
                        onHighPowerBoostChange = onHighPowerBoostChange,
                        onGradualRampChange = onGradualRampChange,
                        onUseAlarmStreamChange = onUseAlarmStreamChange,
                        onToggleABComparison = onToggleABComparison
                    )

                    1 -> HapticsAndVisualSectionContent(
                        uiState = uiState,
                        hasFlashHardware = hasFlashHardware,
                        onVibrationPatternChange = onVibrationPatternChange,
                        onVibrationIntervalChange = onVibrationIntervalChange,
                        onScreenFlashChange = onScreenFlashChange,
                        onCameraTorchChange = onCameraTorchChange,
                        onEscalateAfter30sChange = onEscalateAfter30sChange,
                        onDismissChallengeChange = onDismissChallengeChange
                    )

                    2 -> ProfilesSectionContent(
                        uiState = uiState,
                        onLoadProfile = onLoadProfile,
                        onActivateProfile = onActivateProfile,
                        onDeleteProfile = onDeleteProfile,
                        onCustomProfileNameChange = onCustomProfileNameChange,
                        onSaveCustomProfile = onSaveCustomProfile
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
            }

            // 4. ALWAYS-VISIBLE DOCKED CONTROL BAR (Play Sound + Play Vibra + Simulate!)
            Surface(
                tonalElevation = 6.dp,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = onToggleSound,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (uiState.isPlayingSound) {
                                MaterialTheme.colorScheme.tertiary
                            } else {
                                MaterialTheme.colorScheme.primary
                            }
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                        modifier = Modifier
                            .weight(1.1f)
                            .height(50.dp)
                            .testTag("lab_toggle_sound_button")
                    ) {
                        Icon(
                            imageVector = if (uiState.isPlayingSound) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (uiState.isPlayingSound) "Detener" else "Sonido",
                            maxLines = 1
                        )
                    }

                    FilledTonalButton(
                        onClick = onToggleVibration,
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = if (uiState.isTestingVibration) {
                                MaterialTheme.colorScheme.secondary
                            } else {
                                MaterialTheme.colorScheme.secondaryContainer
                            },
                            contentColor = if (uiState.isTestingVibration) {
                                MaterialTheme.colorScheme.onSecondary
                            } else {
                                MaterialTheme.colorScheme.onSecondaryContainer
                            }
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("lab_toggle_vibration_button")
                    ) {
                        Icon(
                            imageVector = if (uiState.isTestingVibration) Icons.Rounded.Stop else Icons.Rounded.Vibration,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (uiState.isTestingVibration) "Parar" else "Vibra",
                            maxLines = 1
                        )
                    }

                    OutlinedButton(
                        onClick = onSimulateFullAlarm,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                        modifier = Modifier
                            .height(50.dp)
                            .testTag("lab_simulate_full_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AlarmOn,
                            contentDescription = "Simular alarma",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Simular", maxLines = 1)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SoundSectionContent(
    uiState: SoundLabUiState,
    onFrequencyChange: (Int) -> Unit,
    onAdjustFrequency: (Int) -> Unit,
    onSecondaryFrequencyChange: (Int) -> Unit,
    onWaveformChange: (WaveformType) -> Unit,
    onCadenceChange: (PulseCadence) -> Unit,
    onMelodyChange: (AlarmMelody) -> Unit,
    onTuningModeChange: (MelodyTuningMode) -> Unit,
    onHighPowerBoostChange: (Boolean) -> Unit,
    onGradualRampChange: (Boolean) -> Unit,
    onUseAlarmStreamChange: (Boolean) -> Unit,
    onToggleABComparison: () -> Unit
) {
    // Frequency Slider + Steppers + A/B Compare
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Frecuencia principal",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                FilledTonalButton(
                    onClick = onToggleABComparison,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("lab_ab_compare_button")
                ) {
                    Icon(Icons.Rounded.CompareArrows, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (uiState.isComparingStandardAudio) "Volver a mis Hz" else "Comparar A/B",
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }

            Slider(
                value = hzToLogSlider(uiState.frequencyHz),
                onValueChange = { onFrequencyChange(logSliderToHz(it)) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("lab_frequency_slider")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(-100 to "-100", -25 to "-25", 25 to "+25", 100 to "+100").forEach { (delta, label) ->
                    OutlinedButton(
                        onClick = { onAdjustFrequency(delta) },
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("lab_freq_step_$delta")
                    ) {
                        Text(label, maxLines = 1)
                    }
                }
            }
        }
    }

    // Melodies & Tuning Mode
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                Text(
                    text = "Melodía transpuesta a tus Hz",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AlarmMelody.entries.forEach { melody ->
                    FilterChip(
                        selected = uiState.melody == melody,
                        onClick = { onMelodyChange(melody) },
                        label = { Text(melody.shortName) },
                        modifier = Modifier.testTag("lab_melody_${melody.name}")
                    )
                }
            }

            Text(
                text = "Ajuste de rango",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MelodyTuningMode.entries.forEach { mode ->
                    FilterChip(
                        selected = uiState.tuningMode == mode,
                        onClick = { onTuningModeChange(mode) },
                        label = { Text(mode.displayName) },
                        modifier = Modifier.testTag("lab_tuning_${mode.name}")
                    )
                }
            }
        }
    }

    // High-Power Boost + Waveform + Audio Channel
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            LabToggleRow(
                title = "Modo Potencia Alta (65–80 dB)",
                subtitle = "Compresión + refuerzo agudo para máxima claridad",
                checked = uiState.highPowerBoost,
                onCheckedChange = onHighPowerBoostChange,
                testTag = "lab_high_power_switch"
            )
            LabToggleRow(
                title = "Subida gradual de volumen",
                subtitle = "Inicia suave y sube en 15 segundos",
                checked = uiState.gradualRamp,
                onCheckedChange = onGradualRampChange,
                testTag = "lab_gradual_ramp_switch"
            )
            LabToggleRow(
                title = "Usar canal de Alarma en prueba",
                subtitle = "Reproduce por el volumen de alarma en vez de multimedia",
                checked = uiState.useAlarmStream,
                onCheckedChange = onUseAlarmStreamChange,
                testTag = "lab_alarm_stream_switch"
            )

            Text(
                text = "Tipo de onda y ritmo",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                WaveformType.entries.forEach { wf ->
                    FilterChip(
                        selected = uiState.waveform == wf,
                        onClick = { onWaveformChange(wf) },
                        label = { Text(wf.shortName) },
                        modifier = Modifier.testTag("lab_wave_${wf.name}")
                    )
                }
            }
            if (uiState.waveform == WaveformType.MODULATED_SWEEP) {
                Column {
                    Text(
                        text = "Frecuencia secundaria: ${uiState.secondaryFrequencyHz} Hz",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    Slider(
                        value = hzToLogSlider(uiState.secondaryFrequencyHz),
                        onValueChange = { onSecondaryFrequencyChange(logSliderToHz(it)) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                PulseCadence.entries.forEach { cadence ->
                    FilterChip(
                        selected = uiState.cadence == cadence,
                        onClick = { onCadenceChange(cadence) },
                        label = { Text(cadence.displayName) },
                        modifier = Modifier.testTag("lab_cadence_${cadence.name}")
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HapticsAndVisualSectionContent(
    uiState: SoundLabUiState,
    hasFlashHardware: Boolean,
    onVibrationPatternChange: (VibrationPattern) -> Unit,
    onVibrationIntervalChange: (Int) -> Unit,
    onScreenFlashChange: (Boolean) -> Unit,
    onCameraTorchChange: (Boolean) -> Unit,
    onEscalateAfter30sChange: (Boolean) -> Unit,
    onDismissChallengeChange: (DismissChallengeType) -> Unit
) {
    // Tactile Vibration Patterns
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Rounded.Vibration, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                Text(
                    text = "Patrón de vibración rítmica",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                VibrationPattern.entries.forEach { pattern ->
                    FilterChip(
                        selected = uiState.vibrationPattern == pattern,
                        onClick = { onVibrationPatternChange(pattern) },
                        label = { Text(pattern.displayName) },
                        modifier = Modifier.testTag("lab_vib_${pattern.name}")
                    )
                }
            }
            Text(
                text = "Pausa entre pulsos: ${uiState.vibrationIntervalSeconds} s",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Slider(
                value = uiState.vibrationIntervalSeconds.toFloat(),
                onValueChange = { onVibrationIntervalChange(it.roundToInt()) },
                valueRange = 1f..6f,
                steps = 4,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }

    // Visual Alerts & 30s Backup
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Rounded.LightMode, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                Text(
                    text = "Alertas visuales y respaldo",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            LabToggleRow(
                title = "Parpadeo de pantalla (brillo máximo)",
                subtitle = "Destellos suaves seguros para despertar sin sonido",
                checked = uiState.screenFlashInSim,
                onCheckedChange = onScreenFlashChange,
                testTag = "lab_screen_flash_switch"
            )
            if (hasFlashHardware) {
                LabToggleRow(
                    title = "Destellos de flash LED trasero",
                    subtitle = "Ilumina la habitación con la linterna del celular",
                    checked = uiState.cameraTorchInSim,
                    onCheckedChange = onCameraTorchChange,
                    testTag = "lab_camera_torch_switch"
                )
            }
            LabToggleRow(
                title = "Escalar a SOS y luz tras 30 s",
                subtitle = "Si no apagas en 30 s sube vibración a SOS y enciende luz",
                checked = uiState.escalateAfter30sInSim,
                onCheckedChange = onEscalateAfter30sChange,
                testTag = "lab_escalate_switch"
            )
        }
    }

    // Dismiss Challenge Preview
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
                text = "Reto para apagar (en simulación)",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DismissChallengeType.entries.forEach { challenge ->
                    FilterChip(
                        selected = uiState.dismissChallengeInSim == challenge,
                        onClick = { onDismissChallengeChange(challenge) },
                        label = { Text(challenge.displayName) },
                        modifier = Modifier.testTag("lab_challenge_${challenge.name}")
                    )
                }
            }
        }
    }
}

@Composable
private fun ProfilesSectionContent(
    uiState: SoundLabUiState,
    onLoadProfile: (HearingProfileEntity) -> Unit,
    onActivateProfile: (HearingProfileEntity) -> Unit,
    onDeleteProfile: (HearingProfileEntity) -> Unit,
    onCustomProfileNameChange: (String) -> Unit,
    onSaveCustomProfile: (Boolean) -> Unit
) {
    var saveAsDeafMode by remember { mutableStateOf(false) }

    // Save current setup as a new profile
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
                text = "Guardar ajuste actual como perfil",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            OutlinedTextField(
                value = uiState.customProfileName,
                onValueChange = onCustomProfileNameChange,
                label = { Text("Ej. Sin audífonos, Con audífonos, Mamá") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("lab_profile_name_input")
            )
            LabToggleRow(
                title = "Perfil enfocado en vibración + luz (Modo Sordo)",
                subtitle = "Prioriza alertas visuales y táctiles por defecto",
                checked = saveAsDeafMode,
                onCheckedChange = { saveAsDeafMode = it },
                testTag = "lab_save_deaf_mode_switch"
            )
            Button(
                onClick = { onSaveCustomProfile(saveAsDeafMode) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("lab_save_profile_button")
            ) {
                Icon(Icons.Rounded.BookmarkAdd, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Guardar y activar perfil")
            }
        }
    }

    // List of saved profiles
    Text(
        text = "Perfiles guardados (${uiState.profiles.size})",
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )

    uiState.profiles.forEach { profile ->
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = if (profile.isActive) {
                MaterialTheme.colorScheme.secondaryContainer
            } else {
                MaterialTheme.colorScheme.surfaceContainer
            },
            border = BorderStroke(
                width = if (profile.isActive) 1.5.dp else 1.dp,
                color = if (profile.isActive) {
                    MaterialTheme.colorScheme.secondary
                } else {
                    MaterialTheme.colorScheme.outlineVariant
                }
            ),
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onLoadProfile(profile) }
                .testTag("lab_profile_chip_${profile.id}")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (profile.isActive) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = "Activo",
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Text(
                            text = profile.name,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Text(
                        text = if (profile.isDeafOptimized) {
                            "Modo Sordo · Vibración + Luz prioritarias"
                        } else {
                            "${profile.frequencyHz} Hz · ${profile.melody.shortName}" +
                                if (profile.highPowerBoost) " · Potencia Alta" else ""
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (!profile.isActive) {
                    FilledTonalButton(
                        onClick = { onActivateProfile(profile) },
                        modifier = Modifier.testTag("lab_activate_profile_${profile.id}")
                    ) {
                        Text("Activar")
                    }
                }
                if (uiState.profiles.size > 1) {
                    IconButton(
                        onClick = { onDeleteProfile(profile) },
                        modifier = Modifier.testTag("lab_delete_profile_${profile.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Eliminar perfil",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LabToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}
