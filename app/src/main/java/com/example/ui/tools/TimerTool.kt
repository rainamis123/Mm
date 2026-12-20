package com.example.ui.tools

import android.os.SystemClock
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ToolboxApp
import com.example.data.model.ToolboxPreferences
import com.example.service.CaptureBridge
import com.example.service.TimerAlarmReceiver
import com.example.service.TimerBeepAlarmPlayer
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.JetBrainsMono
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun TimerTool(prefs: ToolboxPreferences) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val repo = remember { ToolboxApp.instance.preferences }

    val running by CaptureBridge.timerRunning.collectAsStateWithLifecycle()
    val paused by CaptureBridge.timerPaused.collectAsStateWithLifecycle()
    val alarmRinging by CaptureBridge.timerAlarmRinging.collectAsStateWithLifecycle()
    val endElapsed by CaptureBridge.timerEndElapsedMs.collectAsStateWithLifecycle()
    val savedRemaining by CaptureBridge.timerRemainingMs.collectAsStateWithLifecycle()

    // Editable custom Hours / Minutes / Seconds inputs when timer is idle
    val initialTotalSec = (prefs.timerDefaultSeconds).coerceAtLeast(1)
    var hrsText by remember { mutableStateOf(String.format("%02d", initialTotalSec / 3600)) }
    var minsText by remember { mutableStateOf(String.format("%02d", (initialTotalSec % 3600) / 60)) }
    var secsText by remember { mutableStateOf(String.format("%02d", initialTotalSec % 60)) }

    var displayMs by remember {
        mutableLongStateOf(
            if (running) (endElapsed - SystemClock.elapsedRealtime()).coerceAtLeast(0L)
            else if (savedRemaining > 0L) savedRemaining
            else prefs.timerDefaultSeconds * 1000L
        )
    }

    LaunchedEffect(running, endElapsed) {
        if (running) {
            while (true) {
                val left = (endElapsed - SystemClock.elapsedRealtime()).coerceAtLeast(0L)
                displayMs = left
                if (left <= 0L) break
                delay(150L)
            }
        }
    }

    fun applyInputFieldsToDuration(): Long {
        val h = hrsText.toLongOrNull()?.coerceIn(0L, 99L) ?: 0L
        val m = minsText.toLongOrNull()?.coerceIn(0L, 59L) ?: 0L
        val s = secsText.toLongOrNull()?.coerceIn(0L, 59L) ?: 0L
        return ((h * 3600L) + (m * 60L) + s) * 1000L
    }

    fun setDurationSeconds(sec: Int) {
        val clamped = sec.coerceIn(1, 359999)
        hrsText = String.format("%02d", clamped / 3600)
        minsText = String.format("%02d", (clamped % 3600) / 60)
        secsText = String.format("%02d", clamped % 60)
        val ms = clamped * 1000L
        displayMs = ms
        CaptureBridge.updateTimerState(running = false, endElapsedMs = 0L, remainingMs = ms, paused = false)
    }

    val totalSec = (displayMs / 1000L).coerceAtLeast(0L)
    val hrs = totalSec / 3600
    val mins = (totalSec % 3600) / 60
    val secs = totalSec % 60
    val formatted = String.format("%02d:%02d:%02d", hrs, mins, secs)

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        // Prominent STOP / DISMISS Alarm banner when countdown finishes
        if (alarmRinging) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = CrimsonAlert.copy(alpha = 0.14f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(14.dp)
                ) {
                    Text(
                        "Time's Up! • Beep Beep Beep",
                        color = CrimsonAlert,
                        style = MaterialTheme.typography.titleMedium
                    )
                    Button(
                        onClick = {
                            TimerBeepAlarmPlayer.stop(context)
                            val resetMs = applyInputFieldsToDuration().takeIf { it > 0L }
                                ?: (prefs.timerDefaultSeconds * 1000L)
                            displayMs = resetMs
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = CrimsonAlert),
                        modifier = Modifier.fillMaxWidth().height(50.dp)
                    ) {
                        Icon(Icons.Rounded.AlarmOff, null)
                        Spacer(Modifier.width(8.dp))
                        Text("STOP / DISMISS ALARM")
                    }
                }
            }
        }

        // Countdown Readout
        Text(
            text = formatted,
            color = if (alarmRinging) CrimsonAlert else MaterialTheme.colorScheme.onSurface,
            style = MaterialTheme.typography.displaySmall.copy(
                fontFamily = JetBrainsMono,
                fontSize = 38.sp
            )
        )

        // Editable Hours / Minutes / Seconds when idle (not running and not paused)
        if (!running && !paused && !alarmRinging) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                TimeNumberField(
                    label = "HRS",
                    value = hrsText,
                    onChange = { raw ->
                        val filtered = raw.filter { it.isDigit() }.take(2)
                        hrsText = filtered
                        displayMs = applyInputFieldsToDuration()
                    },
                    modifier = Modifier.weight(1f)
                )
                Text(":", style = MaterialTheme.typography.titleLarge)
                TimeNumberField(
                    label = "MIN",
                    value = minsText,
                    onChange = { raw ->
                        val filtered = raw.filter { it.isDigit() }.take(2)
                        minsText = filtered
                        displayMs = applyInputFieldsToDuration()
                    },
                    modifier = Modifier.weight(1f)
                )
                Text(":", style = MaterialTheme.typography.titleLarge)
                TimeNumberField(
                    label = "SEC",
                    value = secsText,
                    onChange = { raw ->
                        val filtered = raw.filter { it.isDigit() }.take(2)
                        secsText = filtered
                        displayMs = applyInputFieldsToDuration()
                    },
                    modifier = Modifier.weight(1f)
                )
            }

            // Optional Quick Preset Shortcuts
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth()) {
                listOf(30 to "30s", 60 to "1m", 300 to "5m", 600 to "10m", 1800 to "30m").forEach { (sec, label) ->
                    AssistChip(
                        onClick = { setDurationSeconds(sec) },
                        label = { Text(label, maxLines = 1) },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    )
                }
            }
        }

        // Start / Pause / Resume / Reset buttons
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Button(
                onClick = {
                    if (alarmRinging) {
                        TimerBeepAlarmPlayer.stop(context)
                        return@Button
                    }
                    if (running) {
                        val left = (endElapsed - SystemClock.elapsedRealtime()).coerceAtLeast(0L)
                        TimerAlarmReceiver.cancel(context)
                        CaptureBridge.updateTimerState(running = false, endElapsedMs = 0L, remainingMs = left, paused = true)
                        displayMs = left
                    } else {
                        val duration = if (paused && displayMs > 0L) {
                            displayMs
                        } else {
                            applyInputFieldsToDuration().takeIf { it > 0L } ?: (prefs.timerDefaultSeconds * 1000L)
                        }
                        if (duration > 0L) {
                            displayMs = duration
                            TimerAlarmReceiver.schedule(
                                context = context,
                                durationMs = duration,
                                sound = prefs.timerSoundEnabled,
                                vibrate = prefs.timerVibrationEnabled,
                                volume = prefs.timerAlarmVolume
                            )
                        }
                    }
                },
                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
            ) {
                Icon(
                    when {
                        running -> Icons.Rounded.Pause
                        else -> Icons.Rounded.PlayArrow
                    },
                    null
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    when {
                        running -> "Pause"
                        paused -> "Resume"
                        else -> "Start"
                    }
                )
            }
            OutlinedButton(
                onClick = {
                    TimerAlarmReceiver.cancel(context)
                    TimerBeepAlarmPlayer.stop(context)
                    val resetMs = applyInputFieldsToDuration().takeIf { it > 0L }
                        ?: (prefs.timerDefaultSeconds * 1000L)
                    displayMs = resetMs
                    CaptureBridge.updateTimerState(running = false, endElapsedMs = 0L, remainingMs = resetMs, paused = false)
                },
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Icon(Icons.Rounded.Refresh, contentDescription = "Reset timer")
            }
        }

        // Alarm Volume Slider & Vibration Toggle
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        "Beep Alarm Volume: ${(prefs.timerAlarmVolume * 100).roundToInt()}%",
                        style = MaterialTheme.typography.labelMedium
                    )
                    IconButton(onClick = {
                        scope.launch { repo.saveToolPrefs { timerVibrate(!prefs.timerVibrationEnabled) } }
                    }) {
                        Icon(
                            if (prefs.timerVibrationEnabled) Icons.Rounded.Vibration else Icons.Rounded.NotificationsOff,
                            contentDescription = "Toggle vibration",
                            tint = if (prefs.timerVibrationEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Slider(
                    value = prefs.timerAlarmVolume,
                    onValueChange = { v -> scope.launch { repo.saveToolPrefs { timerAlarmVolume(v) } } },
                    valueRange = 0.05f..1.0f
                )
                Text(
                    "Repeats electronic 'Beep Beep Beep' until stopped (even if popup closes or screen turns off). Note: hardware alarm volume also applies.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun TimeNumberField(
    label: String,
    value: String,
    onChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label, maxLines = 1) },
        singleLine = true,
        textStyle = LocalTextStyle.current.copy(
            fontFamily = JetBrainsMono,
            textAlign = TextAlign.Center,
            fontSize = 18.sp
        ),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = modifier
    )
}
