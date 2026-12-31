package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.BatterySaver
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.alarm.ReliabilityStatus

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReliabilitySheet(
    status: ReliabilityStatus,
    autoBoostAlarmVolume: Boolean,
    onDismiss: () -> Unit,
    onRequestNotifications: () -> Unit,
    onOpenExactAlarmSettings: () -> Unit,
    onOpenFullScreenSettings: () -> Unit,
    onOpenBatterySettings: () -> Unit,
    onOpenAppSettings: () -> Unit,
    onBoostVolumeNow: () -> Unit,
    onAutoBoostToggle: (Boolean) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Asistente de Confiabilidad",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Revisa estos 5 puntos para que tu alarma siempre suene, vibre y encienda la pantalla aunque el celular esté bloqueado.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // 1. Notifications
            ReliabilityCheckRow(
                icon = Icons.Rounded.NotificationsActive,
                title = "Notificaciones de alarma",
                subtitle = if (status.hasNotifications) "Permitidas correctamente" else "Necesarias para mostrar alertas",
                isReady = status.hasNotifications,
                actionLabel = "Activar",
                testTag = "reliability_notif_btn",
                onAction = onRequestNotifications
            )

            // 2. Exact Alarms
            ReliabilityCheckRow(
                icon = Icons.Rounded.Alarm,
                title = "Alarmas exactas",
                subtitle = if (status.canScheduleExactAlarms) "Hora precisa activada" else "Permite despertar al minuto exacto",
                isReady = status.canScheduleExactAlarms,
                actionLabel = "Ajustar",
                testTag = "reliability_exact_btn",
                onAction = onOpenExactAlarmSettings
            )

            // 3. Full Screen on Lockscreen
            ReliabilityCheckRow(
                icon = Icons.Rounded.Fullscreen,
                title = "Mostrar con pantalla bloqueada",
                subtitle = if (status.canUseFullScreenIntent) "Pantalla completa permitida" else "Activa pantalla completa al sonar",
                isReady = status.canUseFullScreenIntent,
                actionLabel = "Ajustar",
                testTag = "reliability_fullscreen_btn",
                onAction = onOpenFullScreenSettings
            )

            // 4. Battery Optimization
            ReliabilityCheckRow(
                icon = Icons.Rounded.BatterySaver,
                title = "Batería sin restricciones",
                subtitle = if (status.isIgnoringBatteryOptimizations) {
                    "Android no cerrará Alarmakit al dormir"
                } else {
                    "En Ajustes selecciona Alarmakit → Sin restricciones"
                },
                isReady = status.isIgnoringBatteryOptimizations,
                actionLabel = "Batería",
                testTag = "reliability_battery_btn",
                onAction = onOpenBatterySettings
            )

            // 5. Alarm Volume
            ReliabilityCheckRow(
                icon = Icons.AutoMirrored.Rounded.VolumeUp,
                title = "Volumen de alarma actual (${status.alarmVolumePercent}%)",
                subtitle = if (status.isAlarmVolumeLow) {
                    "¡Atención! Está muy bajo o silenciado"
                } else {
                    "Nivel audible listo para despertar"
                },
                isReady = !status.isAlarmVolumeLow,
                actionLabel = "Subir a 85%",
                testTag = "reliability_volume_btn",
                onAction = onBoostVolumeNow
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Auto-boost alarm volume toggle
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Subir volumen automáticamente al sonar",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Si el celular quedó en silencio, sube el volumen de alarma al 88% al despertar y lo restaura después.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Switch(
                        checked = autoBoostAlarmVolume,
                        onCheckedChange = onAutoBoostToggle,
                        modifier = Modifier.testTag("reliability_autoboost_switch")
                    )
                }
            }

            // Xiaomi / MIUI / HyperOS helpful note
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Consejo para Xiaomi / Redmi / Poco",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        Text(
                            text = "Abre Info de la app → Otros permisos y activa \"Mostrar en pantalla de bloqueo\" e \"Inicio automático\".",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                    OutlinedButton(
                        onClick = onOpenAppSettings,
                        modifier = Modifier.testTag("reliability_xiaomi_info_btn")
                    ) {
                        Icon(Icons.Rounded.Settings, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Abrir")
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun ReliabilityCheckRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    isReady: Boolean,
    actionLabel: String,
    testTag: String,
    onAction: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (isReady) {
            MaterialTheme.colorScheme.surfaceContainer
        } else {
            MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.45f)
        },
        border = BorderStroke(
            width = 1.dp,
            color = if (isReady) {
                MaterialTheme.colorScheme.outlineVariant
            } else {
                MaterialTheme.colorScheme.tertiary
            }
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = if (isReady) Icons.Rounded.CheckCircle else Icons.Rounded.WarningAmber,
                contentDescription = null,
                tint = if (isReady) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.tertiary,
                modifier = Modifier.size(24.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (!isReady) {
                FilledTonalButton(
                    onClick = onAction,
                    modifier = Modifier.testTag(testTag)
                ) {
                    Text(actionLabel)
                }
            } else {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}
