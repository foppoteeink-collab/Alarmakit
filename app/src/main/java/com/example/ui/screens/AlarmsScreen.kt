package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Hearing
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.alarm.ReliabilityHelper
import com.example.alarm.ReliabilityStatus
import com.example.data.AlarmEntity
import com.example.data.HearingProfileEntity
import com.example.model.AlarmTimeUtils
import com.example.model.DayMask
import com.example.model.DismissChallengeType
import com.example.ui.components.ReliabilitySheet
import com.example.ui.components.SensoryBadge
import com.example.viewmodel.AlarmListUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AlarmsScreen(
    uiState: AlarmListUiState,
    reliabilityStatus: ReliabilityStatus,
    onRefreshReliability: () -> Unit,
    onCreateAlarm: () -> Unit,
    onEditAlarm: (Long) -> Unit,
    onToggleAlarm: (AlarmEntity, Boolean) -> Unit,
    onDeleteAlarm: (AlarmEntity) -> Unit,
    onTestAlarm: (AlarmEntity) -> Unit,
    onQuickDemoAlarm: () -> Unit,
    onActivateProfile: (HearingProfileEntity) -> Unit,
    onAutoBoostVolumeChange: (Boolean) -> Unit,
    onOpenNightstand: () -> Unit,
    onOpenCalibration: () -> Unit,
    onOpenSoundLab: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var alarmPendingDelete by remember { mutableStateOf<AlarmEntity?>(null) }
    var showReliabilitySheet by remember { mutableStateOf(false) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { onRefreshReliability() }
    )

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp),
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = 14.dp,
                bottom = 104.dp
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Compact Brand Header with Nightstand + Quick Test
            item(key = "header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = stringResource(R.string.home_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = onOpenNightstand,
                            modifier = Modifier.testTag("open_nightstand_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Bedtime,
                                contentDescription = "Reloj nocturno",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        FilledTonalButton(
                            onClick = onQuickDemoAlarm,
                            modifier = Modifier.testTag("quick_demo_alarm_button"),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(text = "Probar")
                        }
                    }
                }
            }

            // Compact Always-Clear System Readiness Strip (Replaces messy banner stacks)
            item(key = "reliability_strip") {
                ReliabilityStatusPill(
                    status = reliabilityStatus,
                    onOpenSheet = { showReliabilitySheet = true },
                    onQuickBoostVolume = {
                        ReliabilityHelper.boostAlarmVolumeNow(context, targetPercent = 85)
                        onRefreshReliability()
                    }
                )
            }

            // 1-Tap Profile Switcher (Sin audífonos / Con audífonos / Modo Sordo / Personal)
            if (uiState.profiles.isNotEmpty()) {
                item(key = "profile_switcher") {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Perfil activo ahora",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(uiState.profiles, key = { it.id }) { profile ->
                                FilterChip(
                                    selected = profile.isActive,
                                    onClick = { onActivateProfile(profile) },
                                    label = {
                                        Text(
                                            text = if (profile.isDeafOptimized) {
                                                "${profile.name} · Luz/Vibra"
                                            } else {
                                                "${profile.name} · ${profile.frequencyHz} Hz"
                                            },
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    modifier = Modifier.testTag("home_profile_chip_${profile.id}")
                                )
                            }
                        }
                    }
                }
            }

            // Clean Next Alarm Hero Card
            item(key = "hero_status") {
                NextAlarmHeroCard(
                    uiState = uiState,
                    onOpenCalibration = onOpenCalibration,
                    onOpenSoundLab = onOpenSoundLab
                )
            }

            // Alarms list or clean empty state
            if (uiState.alarms.isEmpty()) {
                item(key = "empty_state") {
                    EmptyAlarmsCard(
                        onCreateAlarm = onCreateAlarm,
                        onOpenCalibration = onOpenCalibration
                    )
                }
            } else {
                item(key = "section_title") {
                    Text(
                        text = "Tus alarmas (${uiState.alarms.size})",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }

                items(uiState.alarms, key = { it.id }) { alarm ->
                    AlarmItemCard(
                        alarm = alarm,
                        onToggle = { enabled -> onToggleAlarm(alarm, enabled) },
                        onEdit = { onEditAlarm(alarm.id) },
                        onTest = { onTestAlarm(alarm) },
                        onDelete = { alarmPendingDelete = alarm }
                    )
                }
            }
        }

        ExtendedFloatingActionButton(
            onClick = onCreateAlarm,
            icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
            text = { Text(stringResource(R.string.btn_new_alarm)) },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(20.dp)
                .testTag("create_alarm_fab")
        )
    }

    if (showReliabilitySheet) {
        ReliabilitySheet(
            status = reliabilityStatus,
            autoBoostAlarmVolume = uiState.defaults.autoBoostAlarmVolume,
            onDismiss = { showReliabilitySheet = false },
            onRequestNotifications = {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                    ReliabilityHelper.openAppDetailsSettings(context)
                }
            },
            onOpenExactAlarmSettings = { ReliabilityHelper.openExactAlarmSettings(context) },
            onOpenFullScreenSettings = { ReliabilityHelper.openFullScreenIntentSettings(context) },
            onOpenBatterySettings = { ReliabilityHelper.openBatteryOptimizationSettings(context) },
            onOpenAppSettings = { ReliabilityHelper.openAppDetailsSettings(context) },
            onBoostVolumeNow = {
                ReliabilityHelper.boostAlarmVolumeNow(context, targetPercent = 85)
                onRefreshReliability()
            },
            onAutoBoostToggle = onAutoBoostVolumeChange
        )
    }

    alarmPendingDelete?.let { alarm ->
        AlertDialog(
            onDismissRequest = { alarmPendingDelete = null },
            title = { Text("¿Eliminar alarma?") },
            text = {
                Text(
                    "Se eliminará la alarma de las ${AlarmTimeUtils.formatClock(alarm.hour, alarm.minute)} (${alarm.label})."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteAlarm(alarm)
                        alarmPendingDelete = null
                    },
                    modifier = Modifier.testTag("confirm_delete_alarm_button")
                ) {
                    Text(stringResource(R.string.btn_delete_alarm))
                }
            },
            dismissButton = {
                TextButton(onClick = { alarmPendingDelete = null }) {
                    Text(stringResource(R.string.btn_cancel))
                }
            }
        )
    }
}

@Composable
private fun ReliabilityStatusPill(
    status: ReliabilityStatus,
    onOpenSheet: () -> Unit,
    onQuickBoostVolume: () -> Unit
) {
    val isReady = status.isAllReady
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = when {
            status.isAlarmVolumeLow -> MaterialTheme.colorScheme.errorContainer
            isReady -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
            else -> MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.75f)
        },
        border = BorderStroke(
            width = 1.dp,
            color = when {
                status.isAlarmVolumeLow -> MaterialTheme.colorScheme.error
                isReady -> MaterialTheme.colorScheme.secondary.copy(alpha = 0.5f)
                else -> MaterialTheme.colorScheme.tertiary
            }
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenSheet)
            .testTag("reliability_status_pill")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = when {
                    status.isAlarmVolumeLow -> Icons.AutoMirrored.Rounded.VolumeOff
                    isReady -> Icons.Rounded.CheckCircle
                    else -> Icons.Rounded.WarningAmber
                },
                contentDescription = null,
                tint = when {
                    status.isAlarmVolumeLow -> MaterialTheme.colorScheme.error
                    isReady -> MaterialTheme.colorScheme.secondary
                    else -> MaterialTheme.colorScheme.tertiary
                },
                modifier = Modifier.size(22.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = when {
                        status.isAlarmVolumeLow -> "Volumen de alarma bajo (${status.alarmVolumePercent}%)"
                        isReady -> "Sistema listo para despertar · Vol ${status.alarmVolumePercent}%"
                        else -> "${status.pendingIssuesCount} ajustes recomendados para bloqueo/batería"
                    },
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Toca para revisar bloqueo, batería y volumen",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (status.isAlarmVolumeLow) {
                FilledTonalButton(
                    onClick = onQuickBoostVolume,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("quick_boost_volume_button")
                ) {
                    Text("Subir")
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NextAlarmHeroCard(
    uiState: AlarmListUiState,
    onOpenCalibration: () -> Unit,
    onOpenSoundLab: () -> Unit
) {
    val next = uiState.nextAlarm
    val activeProfile = uiState.activeProfile

    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (next != null) {
                            "${stringResource(R.string.next_alarm_label)} · ${next.countdownText}"
                        } else {
                            stringResource(R.string.no_active_alarms)
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = if (next != null) {
                            AlarmTimeUtils.formatClock(next.alarm.hour, next.alarm.minute)
                        } else {
                            "--:--"
                        },
                        style = MaterialTheme.typography.displayMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (next != null) {
                        Text(
                            text = "${next.alarm.label} · ${DayMask.formatDaysSummary(next.alarm.daysMask)}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (activeProfile != null) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = if (activeProfile.isDeafOptimized) "Táctil+Luz" else "${activeProfile.frequencyHz} Hz",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            Text(
                                text = activeProfile.melody.shortName,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onOpenCalibration,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("hero_open_calibration_button")
                ) {
                    Icon(Icons.Rounded.Hearing, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Oído / IA", maxLines = 1)
                }
                OutlinedButton(
                    onClick = onOpenSoundLab,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("hero_open_lab_button")
                ) {
                    Icon(Icons.Rounded.Tune, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Estudio Hz", maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun EmptyAlarmsCard(
    onCreateAlarm: () -> Unit,
    onOpenCalibration: () -> Unit
) {
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Alarm,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(44.dp)
            )
            Text(
                text = stringResource(R.string.empty_alarms_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = stringResource(R.string.empty_alarms_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(4.dp))
            Button(
                onClick = onCreateAlarm,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("empty_create_alarm_button")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.btn_new_alarm))
            }
            TextButton(
                onClick = onOpenCalibration,
                modifier = Modifier.testTag("empty_calibrate_button")
            ) {
                Text("Calibrar mi audición primero")
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AlarmItemCard(
    alarm: AlarmEntity,
    onToggle: (Boolean) -> Unit,
    onEdit: () -> Unit,
    onTest: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = if (alarm.isEnabled) {
                MaterialTheme.colorScheme.surfaceContainerHigh
            } else {
                MaterialTheme.colorScheme.surfaceContainer
            }
        ),
        border = BorderStroke(
            width = if (alarm.isEnabled) 1.5.dp else 1.dp,
            color = if (alarm.isEnabled) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
            } else {
                MaterialTheme.colorScheme.outlineVariant
            }
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onEdit)
            .testTag("alarm_card_${alarm.id}")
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
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = AlarmTimeUtils.formatClock(alarm.hour, alarm.minute),
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.Bold,
                        color = if (alarm.isEnabled) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                    Text(
                        text = "${alarm.label} · ${DayMask.formatDaysSummary(alarm.daysMask)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Switch(
                    checked = alarm.isEnabled,
                    onCheckedChange = onToggle,
                    modifier = Modifier.testTag("alarm_switch_${alarm.id}")
                )
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (alarm.audioEnabled) {
                    SensoryBadge(
                        icon = Icons.Rounded.GraphicEq,
                        label = "${alarm.melody.shortName} · ${alarm.frequencyHz} Hz"
                    )
                }
                if (alarm.vibrationEnabled) {
                    SensoryBadge(
                        icon = Icons.Rounded.Vibration,
                        label = alarm.vibrationPattern.shortName
                    )
                }
                if (alarm.screenFlashEnabled) {
                    SensoryBadge(icon = Icons.Rounded.LightMode, label = "Luz")
                }
                if (alarm.cameraTorchEnabled) {
                    SensoryBadge(icon = Icons.Rounded.FlashlightOn, label = "Flash")
                }
                if (alarm.dismissChallenge != DismissChallengeType.HOLD) {
                    SensoryBadge(
                        icon = Icons.Rounded.NotificationsActive,
                        label = "Reto: ${alarm.dismissChallenge.shortName}"
                    )
                }
                if (alarm.wakeUpCheckEnabled) {
                    SensoryBadge(
                        icon = Icons.Rounded.VerifiedUser,
                        label = "Check 5m"
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = onTest,
                    modifier = Modifier.testTag("alarm_test_${alarm.id}")
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Probar")
                }
                IconButton(
                    onClick = onEdit,
                    modifier = Modifier.testTag("alarm_edit_${alarm.id}")
                ) {
                    Icon(Icons.Rounded.Edit, contentDescription = "Editar alarma")
                }
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.testTag("alarm_delete_${alarm.id}")
                ) {
                    Icon(
                        Icons.Rounded.DeleteOutline,
                        contentDescription = "Eliminar alarma",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}
