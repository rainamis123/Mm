package com.example.ui.tools

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CompassStyle
import com.example.data.model.ToolboxPreferences
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.EmeraldActive
import com.example.ui.theme.JetBrainsMono
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

@Composable
fun CompassTool(prefs: ToolboxPreferences) {
    val context = LocalContext.current
    val sensorManager = remember { context.getSystemService(SensorManager::class.java) }
    val rotationSensor = remember { sensorManager?.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR) }
    val accelSensor = remember { sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) }
    val magSensor = remember { sensorManager?.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD) }

    val supported = rotationSensor != null || (accelSensor != null && magSensor != null)
    var azimuthDeg by remember { mutableFloatStateOf(0f) }
    var accuracy by remember { mutableIntStateOf(SensorManager.SENSOR_STATUS_ACCURACY_HIGH) }

    DisposableEffect(supported) {
        if (!supported || sensorManager == null) return@DisposableEffect onDispose {}
        val accelVals = FloatArray(3)
        val magVals = FloatArray(3)
        val rMat = FloatArray(9)
        val orientation = FloatArray(3)

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                when (event.sensor.type) {
                    Sensor.TYPE_ROTATION_VECTOR -> {
                        SensorManager.getRotationMatrixFromVector(rMat, event.values)
                        SensorManager.getOrientation(rMat, orientation)
                        azimuthDeg = ((Math.toDegrees(orientation[0].toDouble()) + 360.0) % 360.0).toFloat()
                    }
                    Sensor.TYPE_ACCELEROMETER -> System.arraycopy(event.values, 0, accelVals, 0, 3)
                    Sensor.TYPE_MAGNETIC_FIELD -> {
                        System.arraycopy(event.values, 0, magVals, 0, 3)
                        if (rotationSensor == null && SensorManager.getRotationMatrix(rMat, null, accelVals, magVals)) {
                            SensorManager.getOrientation(rMat, orientation)
                            azimuthDeg = ((Math.toDegrees(orientation[0].toDouble()) + 360.0) % 360.0).toFloat()
                        }
                    }
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, acc: Int) {
                accuracy = acc
            }
        }

        if (rotationSensor != null) {
            sensorManager.registerListener(listener, rotationSensor, SensorManager.SENSOR_DELAY_UI)
        } else {
            sensorManager.registerListener(listener, accelSensor, SensorManager.SENSOR_DELAY_UI)
            sensorManager.registerListener(listener, magSensor, SensorManager.SENSOR_DELAY_UI)
        }
        onDispose { sensorManager.unregisterListener(listener) }
    }

    val smoothHeading by animateFloatAsState(
        targetValue = azimuthDeg,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = 200f),
        label = "compass_heading"
    )

    val cardinal = remember(azimuthDeg) {
        val dirs = listOf("N", "NE", "E", "SE", "S", "SW", "W", "NW")
        dirs[((azimuthDeg + 22.5f) / 45f).toInt() % 8]
    }

    val primaryColor = MaterialTheme.colorScheme.onSurface
    val mutedColor = MaterialTheme.colorScheme.onSurfaceVariant

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        if (!supported) {
            Text(
                "Magnetometer / compass sensor is not available on this device.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error
            )
            return@Column
        }

        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(196.dp)) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val r = size.minDimension / 2f - 10.dp.toPx()
                val c = center
                drawCircle(color = mutedColor.copy(alpha = 0.25f), radius = r, center = c, style = Stroke(2.dp.toPx()))

                // Ticks
                if (prefs.compassStyle != CompassStyle.MINIMAL) {
                    val step = if (prefs.compassStyle == CompassStyle.TACTICAL) 5 else 15
                    for (deg in 0 until 360 step step) {
                        val major = deg % 90 == 0
                        val mid = deg % 30 == 0
                        val len = when {
                            major -> 14.dp.toPx()
                            mid -> 8.dp.toPx()
                            else -> 4.dp.toPx()
                        }
                        val rad = (deg - 90f) * PI / 180.0
                        val start = Offset(c.x + (r - len) * cos(rad).toFloat(), c.y + (r - len) * sin(rad).toFloat())
                        val end = Offset(c.x + r * cos(rad).toFloat(), c.y + r * sin(rad).toFloat())
                        drawLine(
                            color = if (deg == 0) CrimsonAlert else primaryColor.copy(alpha = if (major) 0.9f else 0.4f),
                            start = start,
                            end = end,
                            strokeWidth = if (major) 2.5.dp.toPx() else 1.2.dp.toPx()
                        )
                    }
                }

                // Rotating Needle
                rotate(-smoothHeading, pivot = c) {
                    val north = Path().apply {
                        moveTo(c.x, c.y - r * 0.72f)
                        lineTo(c.x - 8.dp.toPx(), c.y)
                        lineTo(c.x + 8.dp.toPx(), c.y)
                        close()
                    }
                    val south = Path().apply {
                        moveTo(c.x, c.y + r * 0.65f)
                        lineTo(c.x - 8.dp.toPx(), c.y)
                        lineTo(c.x + 8.dp.toPx(), c.y)
                        close()
                    }
                    drawPath(north, color = CrimsonAlert)
                    drawPath(south, color = mutedColor.copy(alpha = 0.65f))
                }
                drawCircle(color = primaryColor, radius = 6.dp.toPx(), center = c)
            }

            // Cardinal markers
            Text("N", color = CrimsonAlert, style = MaterialTheme.typography.labelLarge, modifier = Modifier.align(Alignment.TopCenter).padding(top = 18.dp))
            Text("S", color = mutedColor, style = MaterialTheme.typography.labelMedium, modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 18.dp))
            Text("W", color = mutedColor, style = MaterialTheme.typography.labelMedium, modifier = Modifier.align(Alignment.CenterStart).padding(start = 20.dp))
            Text("E", color = mutedColor, style = MaterialTheme.typography.labelMedium, modifier = Modifier.align(Alignment.CenterEnd).padding(end = 20.dp))
        }

        if (prefs.compassShowDegrees) {
            Text(
                "${azimuthDeg.roundToInt()}° $cardinal",
                style = MaterialTheme.typography.headlineMedium.copy(fontFamily = JetBrainsMono)
            )
        } else {
            Text(cardinal, style = MaterialTheme.typography.headlineMedium)
        }

        if (accuracy <= SensorManager.SENSOR_STATUS_ACCURACY_LOW) {
            Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                Text(
                    "Low accuracy — move phone in a slow figure-8 pattern to calibrate.",
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }
        }
    }
}

@Composable
fun MetalDetectorTool(prefs: ToolboxPreferences) {
    val context = LocalContext.current
    val sensorManager = remember { context.getSystemService(SensorManager::class.java) }
    val magSensor = remember { sensorManager?.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD) }

    var rawUt by remember { mutableFloatStateOf(0f) }
    var baselineUt by remember { mutableFloatStateOf(0f) }
    val history = remember { mutableStateListOf<Float>() }
    var lastAlertMs by remember { mutableLongStateOf(0L) }

    DisposableEffect(magSensor) {
        if (magSensor == null || sensorManager == null) return@DisposableEffect onDispose {}
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val x = event.values[0]
                val y = event.values[1]
                val z = event.values[2]
                val mag = sqrt(x * x + y * y + z * z)
                rawUt = mag
                history.add(mag)
                if (history.size > 48) history.removeAt(0)

                val adjusted = (mag - baselineUt) * prefs.metalSensitivity
                val now = System.currentTimeMillis()
                if (adjusted >= prefs.metalAlertThresholdUt && now - lastAlertMs > 600L) {
                    lastAlertMs = now
                    if (prefs.metalVibrationEnabled) vibratePulse(context)
                    if (prefs.metalSoundEnabled) beepAlert()
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }
        sensorManager.registerListener(listener, magSensor, SensorManager.SENSOR_DELAY_UI)
        onDispose { sensorManager.unregisterListener(listener) }
    }

    val displayedUt = ((rawUt - baselineUt) * prefs.metalSensitivity).coerceAtLeast(0f)
    val isAlert = displayedUt >= prefs.metalAlertThresholdUt
    val waveColor = if (isAlert) CrimsonAlert else EmeraldActive

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        if (magSensor == null) {
            Text(
                "No magnetometer found on this device. Metal detection requires a magnetic field sensor.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error
            )
            return@Column
        }

        Text(
            "${String.format("%.1f", displayedUt)} µT",
            color = if (isAlert) CrimsonAlert else MaterialTheme.colorScheme.onSurface,
            style = MaterialTheme.typography.displaySmall.copy(fontFamily = JetBrainsMono, fontSize = 38.sp)
        )
        Text(
            if (isAlert) "Magnetic spike detected!" else "Raw field: ${String.format("%.1f", rawUt)} µT  •  Threshold: ${prefs.metalAlertThresholdUt.roundToInt()} µT",
            style = MaterialTheme.typography.labelMedium,
            color = if (isAlert) CrimsonAlert else MaterialTheme.colorScheme.onSurfaceVariant
        )

        // Real-time µT waveform canvas
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
            modifier = Modifier.fillMaxWidth().height(92.dp)
        ) {
            Canvas(modifier = Modifier.fillMaxSize().padding(10.dp)) {
                if (history.size > 1) {
                    val maxVal = (history.maxOrNull() ?: 120f).coerceAtLeast(100f)
                    val path = Path()
                    val stepX = size.width / (history.size - 1).coerceAtLeast(1)
                    history.forEachIndexed { idx, v ->
                        val px = idx * stepX
                        val py = size.height - ((v / maxVal).coerceIn(0f, 1f) * size.height)
                        if (idx == 0) path.moveTo(px, py) else path.lineTo(px, py)
                    }
                    drawPath(path, color = waveColor, style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round))
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            Button(
                onClick = { baselineUt = rawUt },
                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
            ) {
                Text("Zero Baseline")
            }
            OutlinedButton(
                onClick = { baselineUt = 0f },
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("Reset")
            }
        }

        Text(
            "Detects ferromagnetic materials (iron, steel, magnets) at close range. Cannot reliably detect gold, aluminum, or copper.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

private fun vibratePulse(context: Context) {
    runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            context.getSystemService(VibratorManager::class.java).defaultVibrator
                .vibrate(VibrationEffect.createOneShot(60, VibrationEffect.DEFAULT_AMPLITUDE))
        } else {
            @Suppress("DEPRECATION")
            val v = context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                v.vibrate(VibrationEffect.createOneShot(60, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                v.vibrate(60)
            }
        }
    }
}

private fun beepAlert() {
    runCatching {
        val tg = ToneGenerator(AudioManager.STREAM_SYSTEM, 50)
        tg.startTone(ToneGenerator.TONE_PROP_BEEP2, 80)
        tg.release()
    }
}
