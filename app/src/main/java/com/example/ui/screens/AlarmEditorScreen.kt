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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AlarmEntity
import com.example.data.HearingProfileEntity
import com.example.data.UserAlarmDefaults
import com.example.engine.MelodyCatalog
import com.example.model.AlarmMelody
import com.example.model.DayMask
import com.example.model.DismissChallengeType
import com.example.model.MelodyTuningMode
import com.example.model.PulseCadence
import com.example.model.VibrationPattern
import com.example.model.WaveformType
import com.example.ui.theme.JetBrainsMonoFontFamily
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AlarmEditorScreen(
    existingAlarm: AlarmEntity?,
    profiles: List<HearingProfileEntity>,
    activeProfile: HearingProfileEntity?,
    defaults: UserAlarmDefaults,
    hasFlashHardware: Boolean,
    onSave: (AlarmEntity) -> Unit,
    onBack: () -> Unit
) {
    val defaultProfile = activeProfile ?: profiles.firstOrNull()

    var hour by remember(existingAlarm) { mutableIntStateOf(existingAlarm?.hour ?: 7) }
    var minute by remember(existingAlarm) { mutableIntStateOf(existingAlarm?.minute ?: 0) }
    var label by remember(existingAlarm) { mutableStateOf(existingAlarm?.label ?: "Despertar") }
    var daysMask by remember(existingAlarm) { mutableIntStateOf(existingAlarm?.daysMask ?: DayMask.WEEKDAYS) }

    var selectedProfileId by remember(existingAlarm, defaultProfile) {
        mutableStateOf(existingAlarm?.profileId ?: defaultProfile?.id)
    }
    var profileName by remember(existingAlarm, defaultProfile) {
        mutableStateOf(existingAlarm?.profileName ?: defaultProfile?.name ?: "Zona 3000–3500 Hz")
    }
    var frequencyHz by remember(existingAlarm, defaultProfile) {
        mutableIntStateOf(existingAlarm?.frequencyHz ?: defaultProfile?.frequencyHz ?: 3250)
    }
    var secondaryFrequencyHz by remember(existingAlarm, defaultProfile) {
        mutableIntStateOf(existingAlarm?.secondaryFrequencyHz ?: defaultProfile?.secondaryFrequencyHz ?: 3500)
    }
    var waveform by remember(existingAlarm, defaultProfile) {
        mutableStateOf(existingAlarm?.waveform ?: defaultProfile?.waveform ?: WaveformType.HARMONIC_PULSE)
    }
    var cadence by remember(existingAlarm, defaultProfile) {
        mutableStateOf(existingAlarm?.cadence ?: defaultProfile?.cadence ?: PulseCadence.RHYTHMIC)
    }
    var melody by remember(existingAlarm, defaultProfile) {
        mutableStateOf(existingAlarm?.melody ?: defaultProfile?.melody ?: AlarmMelody.ODE_TO_JOY)
    }
    var tuningMode by remember(existingAlarm, defaultProfile) {
        mutableStateOf(existingAlarm?.tuningMode ?: defaultProfile?.tuningMode ?: MelodyTuningMode.MUSICAL_CENTERED)
    }
    var highPowerBoost by remember(existingAlarm, defaultProfile) {
        mutableStateOf(existingAlarm?.highPowerBoost ?: defaultProfile?.highPowerBoost ?: true)
    }

    var audioEnabled by remember(existingAlarm) { mutableStateOf(existingAlarm?.audioEnabled ?: true) }
    var gradualRamp by remember(existingAlarm) { mutableStateOf(existingAlarm?.gradualRamp ?: true) }
    var vibrationEnabled by remember(existingAlarm) { mutableStateOf(existingAlarm?.vibrationEnabled ?: true) }
    var vibrationPattern by remember(existingAlarm) {
        mutableStateOf(existingAlarm?.vibrationPattern ?: VibrationPattern.HEARTBEAT)
    }
    var vibrationIntervalSeconds by remember(existingAlarm) {
        mutableIntStateOf(existingAlarm?.vibrationIntervalSeconds ?: 2)
    }
    var screenFlashEnabled by remember(existingAlarm, defaultProfile) {
        mutableStateOf(existingAlarm?.screenFlashEnabled ?: (defaultProfile?.isDeafOptimized == true))
    }
    var cameraTorchEnabled by remember(existingAlarm) {
        mutableStateOf(existingAlarm?.cameraTorchEnabled ?: false)
    }
    var escalateAfter30s by remember(existingAlarm) {
        mutableStateOf(existingAlarm?.escalateAfter30s ?: true)
    }
    var holdSeconds by remember(existingAlarm, defaults) {
        mutableIntStateOf(existingAlarm?.holdToDismissSeconds ?: defaults.holdToDismissSeconds)
    }
    var snoozeMinutes by remember(existingAlarm, defaults) {
        mutableIntStateOf(existingAlarm?.snoozeMinutes ?: defaults.snoozeMinutes)
    }
    var dismissChallenge by remember(existingAlarm) {
        mutableStateOf(existingAlarm?.dismissChallenge ?: DismissChallengeType.HOLD)
    }
    var wakeUpCheckEnabled by remember(existingAlarm, defaults) {
        mutableStateOf(existingAlarm?.wakeUpCheckEnabled ?: defaults.defaultWakeUpCheck)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (existingAlarm == null) {
                            stringResource(R.string.editor_title_new)
                        } else {
                            stringResource(R.string.editor_title_edit)
                        }
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("editor_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Volver"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        bottomBar = {
            Surface(
                tonalElevation = 4.dp,
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 14.dp)
                ) {
                    Button(
                        onClick = {
                            val entity = AlarmEntity(
                                id = existingAlarm?.id ?: 0L,
                                hour = hour,
                                minute = minute,
                                label = label.trim().ifBlank { "Despertar" },
                                daysMask = daysMask,
                                isEnabled = true,
                                profileId = selectedProfileId,
                                profileName = profileName,
                                frequencyHz = frequencyHz,
                                secondaryFrequencyHz = secondaryFrequencyHz,
                                waveformName = waveform.name,
                                cadenceName = cadence.name,
                                melodyName = melody.name,
                                tuningModeName = tuningMode.name,
                                highPowerBoost = highPowerBoost,
                                audioEnabled = audioEnabled,
                                gradualRamp = gradualRamp,
                                vibrationEnabled = vibrationEnabled,
                                vibrationPatternName = vibrationPattern.name,
                                vibrationIntervalSeconds = vibrationIntervalSeconds,
                                screenFlashEnabled = screenFlashEnabled,
                                cameraTorchEnabled = cameraTorchEnabled,
                                escalateAfter30s = escalateAfter30s,
                                holdToDismissSeconds = holdSeconds,
                                snoozeMinutes = snoozeMinutes,
                                dismissChallengeName = dismissChallenge.name,
                                wakeUpCheckEnabled = wakeUpCheckEnabled
                            )
                            onSave(entity)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 600.dp)
                            .height(54.dp)
                            .testTag("save_alarm_button")
                    ) {
                        Icon(imageVector = Icons.Rounded.Check, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.btn_save_alarm),
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 640.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                // Tactile Oversized Time Picker Card
                TactileTimePickerCard(
                    hour = hour,
                    minute = minute,
                    onHourChange = { hour = (it + 24) % 24 },
                    onMinuteChange = { minute = (it + 60) % 60 }
                )

                // Label Input
                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it },
                    label = { Text(stringResource(R.string.editor_label_hint)) },
                    singleLine = true,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("alarm_label_input")
                )

                // Repeat Days Selector
                SectionCard(title = stringResource(R.string.editor_days_title)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        DayMask.orderedDays.forEach { (bit, shortLabel) ->
                            val selected = DayMask.isDayEnabled(daysMask, bit)
                            Surface(
                                shape = CircleShape,
                                color = if (selected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerHighest
                                },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .clickable { daysMask = DayMask.toggleDay(daysMask, bit) }
                                    .testTag("day_chip_$bit")
                                    .semantics { contentDescription = "Día $shortLabel" }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = shortLabel,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (selected) {
                                            MaterialTheme.colorScheme.onPrimary
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        }
                                    )
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = daysMask == 0,
                            onClick = { daysMask = 0 },
                            label = { Text("Una vez") }
                        )
                        FilterChip(
                            selected = daysMask == DayMask.WEEKDAYS,
                            onClick = { daysMask = DayMask.WEEKDAYS },
                            label = { Text("Lun – Vie") }
                        )
                        FilterChip(
                            selected = daysMask == DayMask.EVERY_DAY,
                            onClick = { daysMask = DayMask.EVERY_DAY },
                            label = { Text("Todos los días") }
                        )
                    }
                }

                // Hearing Profile Selector
                if (profiles.isNotEmpty()) {
                    SectionCard(title = stringResource(R.string.editor_profile_title)) {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            contentPadding = PaddingValues(vertical = 2.dp)
                        ) {
                            items(profiles, key = { it.id }) { profile ->
                                val isSelected = selectedProfileId == profile.id
                                Surface(
                                    shape = MaterialTheme.shapes.medium,
                                    color = if (isSelected) {
                                        MaterialTheme.colorScheme.secondaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainerHighest
                                    },
                                    border = if (isSelected) {
                                        BorderStroke(2.dp, MaterialTheme.colorScheme.secondary)
                                    } else {
                                        BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                    },
                                    modifier = Modifier
                                        .clickable {
                                            selectedProfileId = profile.id
                                            profileName = profile.name
                                            frequencyHz = profile.frequencyHz
                                            secondaryFrequencyHz = profile.secondaryFrequencyHz
                                            waveform = profile.waveform
                                            cadence = profile.cadence
                                            melody = profile.melody
                                            tuningMode = profile.tuningMode
                                            highPowerBoost = profile.highPowerBoost
                                            if (profile.isDeafOptimized) {
                                                screenFlashEnabled = true
                                                vibrationEnabled = true
                                            }
                                        }
                                        .testTag("editor_profile_${profile.id}")
                                ) {
                                    Column(modifier = Modifier.padding(14.dp)) {
                                        Text(
                                            text = profile.name,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = if (isSelected) {
                                                MaterialTheme.colorScheme.onSecondaryContainer
                                            } else {
                                                MaterialTheme.colorScheme.onSurface
                                            }
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = "${profile.frequencyHz} Hz · ${profile.melody.shortName}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (isSelected) {
                                                MaterialTheme.colorScheme.onSecondaryContainer
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Melody & Tuning Mode Selector
                if (audioEnabled) {
                    val (rangeMinHz, rangeMaxHz) = remember(melody, frequencyHz, tuningMode) {
                        MelodyCatalog.computeEffectiveRangeHz(melody, frequencyHz, tuningMode)
                    }
                    SectionCard(title = "Melodía o sonido en tu frecuencia") {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AlarmMelody.entries.forEach { option ->
                                FilterChip(
                                    selected = melody == option,
                                    onClick = { melody = option },
                                    label = { Text(option.shortName) },
                                    modifier = Modifier.testTag("editor_melody_${option.name}")
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = melody.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        if (melody != AlarmMelody.CLASSIC_PULSE) {
                            Spacer(modifier = Modifier.height(14.dp))
                            Text(
                                text = "Modo de afinación",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                MelodyTuningMode.entries.forEach { mode ->
                                    FilterChip(
                                        selected = tuningMode == mode,
                                        onClick = { tuningMode = mode },
                                        label = { Text(mode.displayName) },
                                        modifier = Modifier.testTag("editor_tuning_${mode.name}")
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHighest,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Rango de notas generado",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = "$rangeMinHz – $rangeMaxHz Hz",
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }

                // Sensory Toggles (Audio, Ramp, Vibration, Visual, 30s Backup)
                SectionCard(title = stringResource(R.string.editor_sensory_options_title)) {
                    ToggleRow(
                        icon = Icons.Rounded.GraphicEq,
                        title = stringResource(R.string.editor_audio_enabled),
                        subtitle = "$frequencyHz Hz · ${melody.shortName} · ${waveform.shortName}",
                        checked = audioEnabled,
                        onCheckedChange = { audioEnabled = it },
                        testTag = "toggle_audio_enabled"
                    )
                    if (audioEnabled) {
                        ToggleRow(
                            icon = Icons.Rounded.Bolt,
                            title = "Modo Potencia Alta (65+ dB)",
                            subtitle = "Comprime el audio y añade brillo armónico para mayor alcance",
                            checked = highPowerBoost,
                            onCheckedChange = { highPowerBoost = it },
                            testTag = "toggle_high_power"
                        )
                        ToggleRow(
                            icon = Icons.Rounded.TrendingUp,
                            title = stringResource(R.string.editor_gradual_ramp),
                            subtitle = "Comienza suave y sube al 100 % en 15 s",
                            checked = gradualRamp,
                            onCheckedChange = { gradualRamp = it },
                            testTag = "toggle_gradual_ramp"
                        )
                    }
                    ToggleRow(
                        icon = Icons.Rounded.Vibration,
                        title = stringResource(R.string.editor_vibration_enabled),
                        subtitle = "${vibrationPattern.displayName} cada $vibrationIntervalSeconds s",
                        checked = vibrationEnabled,
                        onCheckedChange = { vibrationEnabled = it },
                        testTag = "toggle_vibration_enabled"
                    )
                    ToggleRow(
                        icon = Icons.Rounded.LightMode,
                        title = stringResource(R.string.editor_screen_flash),
                        subtitle = "Pulso visual seguro a brillo máximo (ideal modo sordo)",
                        checked = screenFlashEnabled,
                        onCheckedChange = { screenFlashEnabled = it },
                        testTag = "toggle_screen_flash"
                    )
                    ToggleRow(
                        icon = Icons.Rounded.FlashlightOn,
                        title = stringResource(R.string.editor_camera_torch),
                        subtitle = if (hasFlashHardware) {
                            "Destellos controlados con la linterna trasera"
                        } else {
                            "Flash trasero no detectado en este dispositivo"
                        },
                        checked = cameraTorchEnabled && hasFlashHardware,
                        enabled = hasFlashHardware,
                        onCheckedChange = { cameraTorchEnabled = it },
                        testTag = "toggle_camera_torch"
                    )
                    ToggleRow(
                        icon = Icons.Rounded.NotificationsActive,
                        title = "Respaldo automático tras 30 s",
                        subtitle = "Activa vibración SOS, brillo máximo y flash si no la apagas",
                        checked = escalateAfter30s,
                        onCheckedChange = { escalateAfter30s = it },
                        testTag = "toggle_escalate_30s"
                    )
                }

                // Vibration pattern & interval selector
                if (vibrationEnabled) {
                    SectionCard(title = stringResource(R.string.editor_vibration_title)) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            VibrationPattern.entries.forEach { pattern ->
                                FilterChip(
                                    selected = vibrationPattern == pattern,
                                    onClick = { vibrationPattern = pattern },
                                    label = { Text(pattern.displayName) },
                                    modifier = Modifier.testTag("vib_pattern_${pattern.name}")
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = stringResource(R.string.editor_vibration_interval_title),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(1, 2, 4, 6).forEach { sec ->
                                FilterChip(
                                    selected = vibrationIntervalSeconds == sec,
                                    onClick = { vibrationIntervalSeconds = sec },
                                    label = { Text("Cada $sec s") },
                                    modifier = Modifier.testTag("vib_interval_$sec")
                                )
                            }
                        }
                    }
                }

                // Dismiss challenge, hold duration, 5-min wake-up check & Snooze duration
                SectionCard(title = stringResource(R.string.editor_controls_title)) {
                    Text(
                        text = "Cómo apagar la alarma",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        DismissChallengeType.entries.forEach { challenge ->
                            FilterChip(
                                selected = dismissChallenge == challenge,
                                onClick = { dismissChallenge = challenge },
                                label = { Text(challenge.displayName) },
                                modifier = Modifier.testTag("editor_challenge_${challenge.name}")
                            )
                        }
                    }

                    if (dismissChallenge == DismissChallengeType.HOLD) {
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = stringResource(R.string.editor_hold_seconds),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(2, 3, 4, 5).forEach { sec ->
                                FilterChip(
                                    selected = holdSeconds == sec,
                                    onClick = { holdSeconds = sec },
                                    label = { Text("$sec segundos") },
                                    modifier = Modifier.testTag("hold_seconds_$sec")
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = stringResource(R.string.editor_snooze_minutes),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(3, 5, 10, 15).forEach { mins ->
                            FilterChip(
                                selected = snoozeMinutes == mins,
                                onClick = { snoozeMinutes = mins },
                                label = { Text("+$mins min") },
                                modifier = Modifier.testTag("snooze_minutes_$mins")
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    ToggleRow(
                        icon = Icons.Rounded.VerifiedUser,
                        title = "Verificación a los 5 minutos",
                        subtitle = "Te pregunta \"¿Ya estás despierto?\" y vuelve a sonar si no confirmas",
                        checked = wakeUpCheckEnabled,
                        onCheckedChange = { wakeUpCheckEnabled = it },
                        testTag = "editor_wake_up_check_switch"
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun TactileTimePickerCard(
    hour: Int,
    minute: Int,
    onHourChange: (Int) -> Unit,
    onMinuteChange: (Int) -> Unit
) {
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.fillMaxWidth()
            ) {
                TimeSpinnerColumn(
                    value = String.format(Locale.getDefault(), "%02d", hour),
                    label = "HORA",
                    onIncrement = { onHourChange(hour + 1) },
                    onDecrement = { onHourChange(hour - 1) },
                    tagPrefix = "hour"
                )
                Text(
                    text = ":",
                    style = MaterialTheme.typography.displayLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
                TimeSpinnerColumn(
                    value = String.format(Locale.getDefault(), "%02d", minute),
                    label = "MIN",
                    onIncrement = { onMinuteChange(minute + 1) },
                    onDecrement = { onMinuteChange(minute - 1) },
                    tagPrefix = "minute"
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Quick jump presets for effortless bedside setup
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                listOf(
                    "06:00" to (6 to 0),
                    "06:30" to (6 to 30),
                    "07:00" to (7 to 0),
                    "08:00" to (8 to 0)
                ).forEach { (text, pair) ->
                    val active = hour == pair.first && minute == pair.second
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (active) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        },
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                onHourChange(pair.first)
                                onMinuteChange(pair.second)
                            }
                            .padding(vertical = 10.dp)
                    ) {
                        Text(
                            text = text,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (active) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TimeSpinnerColumn(
    value: String,
    label: String,
    onIncrement: () -> Unit,
    onDecrement: () -> Unit,
    tagPrefix: String
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        IconButton(
            onClick = onIncrement,
            modifier = Modifier
                .background(MaterialTheme.colorScheme.surfaceContainerHighest, CircleShape)
                .testTag("${tagPrefix}_plus_button")
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = "Subir $label",
                tint = MaterialTheme.colorScheme.primary
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.displayLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(6.dp))
        IconButton(
            onClick = onDecrement,
            modifier = Modifier
                .background(MaterialTheme.colorScheme.surfaceContainerHighest, CircleShape)
                .testTag("${tagPrefix}_minus_button")
        ) {
            Icon(
                imageVector = Icons.Rounded.Remove,
                contentDescription = "Bajar $label",
                tint = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
private fun SectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(12.dp))
            content()
        }
    }
}

@Composable
private fun ToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    enabled: Boolean = true,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (checked && enabled) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            modifier = Modifier.size(24.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Switch(
            checked = checked,
            enabled = enabled,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}
