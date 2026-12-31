package com.example.ui.screens

import android.app.Activity
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.BrightnessLow
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AlarmTimeUtils
import com.example.ui.components.SensoryBadge
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LuminousAmber
import com.example.viewmodel.NextAlarmSummary
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NightstandScreen(
    nextAlarm: NextAlarmSummary?,
    onExit: () -> Unit
) {
    val context = LocalContext.current
    var clockText by remember { mutableStateOf(formatNightTime()) }
    var dateText by remember { mutableStateOf(formatNightDate()) }
    var dimLevel by remember { mutableFloatStateOf(0.85f) }
    var batteryPct by remember { mutableIntStateOf(100) }
    var isCharging by remember { mutableStateOf(false) }

    BackHandler(onBack = onExit)

    // Keep screen awake while nightstand clock is open
    DisposableEffect(context) {
        val activity = context as? Activity
        activity?.window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose {
            activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    LaunchedEffect(Unit) {
        while (true) {
            clockText = formatNightTime()
            dateText = formatNightDate()
            try {
                val batteryStatus = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
                val level = batteryStatus?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
                val scale = batteryStatus?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
                if (level >= 0 && scale > 0) {
                    batteryPct = (level * 100) / scale
                }
                val status = batteryStatus?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
                isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL
            } catch (_: Throwable) {
            }
            delay(1000L)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF06080C))
            .safeDrawingPadding(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .padding(horizontal = 24.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top bar: battery + exit
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFF141923),
                    modifier = Modifier.alpha(dimLevel.coerceAtLeast(0.4f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = if (isCharging) Icons.Rounded.BatteryChargingFull else Icons.Rounded.BatteryStd,
                            contentDescription = "Batería",
                            tint = if (isCharging) Color(0xFF66BB6A) else LuminousAmber,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = if (isCharging) "$batteryPct% · Cargando" else "$batteryPct%",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color(0xFFE6ECF5)
                        )
                    }
                }

                FilledTonalButton(
                    onClick = onExit,
                    modifier = Modifier.testTag("nightstand_exit_button")
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Salir")
                }
            }

            // Centerpiece: Ultra-readable bedside clock + active alarm badges
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.alpha(dimLevel)
            ) {
                Text(
                    text = dateText,
                    style = MaterialTheme.typography.titleMedium,
                    color = Color(0xFF9AA8BC)
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = clockText,
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 84.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = LuminousAmber,
                    modifier = Modifier.testTag("nightstand_clock_text")
                )
                Spacer(modifier = Modifier.height(20.dp))

                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = Color(0xFF121822),
                    border = BorderStroke(1.dp, LuminousAmber.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (nextAlarm != null) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Alarm,
                                    contentDescription = null,
                                    tint = LuminousAmber,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = "Próxima alarma · ${AlarmTimeUtils.formatClock(nextAlarm.alarm.hour, nextAlarm.alarm.minute)} (${nextAlarm.countdownText})",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = Color(0xFFF2F5FA)
                                )
                            }
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (nextAlarm.alarm.audioEnabled) {
                                    SensoryBadge(
                                        icon = Icons.Rounded.GraphicEq,
                                        label = "${nextAlarm.alarm.frequencyHz} Hz"
                                    )
                                }
                                if (nextAlarm.alarm.vibrationEnabled) {
                                    SensoryBadge(
                                        icon = Icons.Rounded.Vibration,
                                        label = nextAlarm.alarm.vibrationPattern.shortName
                                    )
                                }
                                if (nextAlarm.alarm.screenFlashEnabled) {
                                    SensoryBadge(
                                        icon = Icons.Rounded.LightMode,
                                        label = "Luz"
                                    )
                                }
                            }
                        } else {
                            Text(
                                text = "Sin alarmas activas para esta noche",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color(0xFF9AA8BC)
                            )
                        }
                    }
                }
            }

            // Bottom dimmer control (always visible)
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = Color(0xFF141923),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.BrightnessLow,
                        contentDescription = "Brillo nocturno",
                        tint = LuminousAmber
                    )
                    Text(
                        text = "Brillo",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color(0xFFDCE3EE)
                    )
                    Slider(
                        value = dimLevel,
                        onValueChange = { dimLevel = it },
                        valueRange = 0.2f..1.0f,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("nightstand_dim_slider")
                    )
                }
            }
        }
    }
}

private fun formatNightTime(): String =
    SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())

private fun formatNightDate(): String =
    SimpleDateFormat("EEEE, d 'de' MMMM", Locale("es", "ES")).format(Date())
        .replaceFirstChar { it.uppercase() }
