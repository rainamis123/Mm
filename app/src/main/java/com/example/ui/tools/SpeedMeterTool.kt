package com.example.ui.tools

import android.annotation.SuppressLint
import android.os.Looper
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ToolboxPreferences
import com.example.ui.theme.JetBrainsMono
import com.example.util.PermissionsHelper
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority

@SuppressLint("MissingPermission")
@Composable
fun SpeedMeterTool(prefs: ToolboxPreferences) {
    val context = LocalContext.current
    val hasLoc = PermissionsHelper.hasLocation(context)
    var running by remember { mutableStateOf(hasLoc) }
    var currentMps by remember { mutableFloatStateOf(0f) }
    var maxMps by remember { mutableFloatStateOf(0f) }
    var sumMps by remember { mutableDoubleStateOf(0.0) }
    var count by remember { mutableIntStateOf(0) }
    var accuracyM by remember { mutableStateOf<Float?>(null) }

    val factor = if (prefs.speedUseMph) 2.23694f else 3.6f
    val unitLabel = if (prefs.speedUseMph) "MPH" else "KM/H"

    DisposableEffect(running, hasLoc, prefs.speedUpdateIntervalMs) {
        if (!running || !hasLoc) return@DisposableEffect onDispose {}
        val client = LocationServices.getFusedLocationProviderClient(context)
        val req = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, prefs.speedUpdateIntervalMs)
            .setMinUpdateIntervalMillis((prefs.speedUpdateIntervalMs / 2).coerceAtLeast(500L))
            .build()
        val cb = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                val loc = result.lastLocation ?: return
                accuracyM = if (loc.hasAccuracy()) loc.accuracy else null
                val spd = if (loc.hasSpeed()) loc.speed.coerceAtLeast(0f) else 0f
                currentMps = spd
                if (spd > maxMps) maxMps = spd
                if (spd > 0.3f) {
                    sumMps += spd
                    count++
                }
            }
        }
        client.requestLocationUpdates(req, cb, Looper.getMainLooper())
        onDispose { client.removeLocationUpdates(cb) }
    }

    val avgMps = if (count > 0) (sumMps / count).toFloat() else 0f

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        if (!hasLoc) {
            Text(
                "GPS speed requires Precise Location permission while this popup is open.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Button(
                onClick = { PermissionsHelper.openAppDetailsSettings(context) },
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            ) { Text("Grant Location Permission") }
            return@Column
        }

        Text(
            String.format("%.1f", currentMps * factor),
            style = MaterialTheme.typography.displaySmall.copy(fontFamily = JetBrainsMono, fontSize = 52.sp)
        )
        Text(unitLabel, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            SpeedStatCard("Average", String.format("%.1f %s", avgMps * factor, unitLabel), Modifier.weight(1f))
            SpeedStatCard("Max", String.format("%.1f %s", maxMps * factor, unitLabel), Modifier.weight(1f))
        }

        Text(
            accuracyM?.let { "GPS Accuracy: ±${String.format("%.1f", it)} m" } ?: "Waiting for GPS lock (move outdoors for best accuracy)",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            Button(
                onClick = { running = !running },
                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
            ) {
                Icon(if (running) Icons.Rounded.Stop else Icons.Rounded.PlayArrow, null)
                Spacer(Modifier.width(6.dp))
                Text(if (running) "Stop" else "Start")
            }
            OutlinedButton(
                onClick = { currentMps = 0f; maxMps = 0f; sumMps = 0.0; count = 0 },
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("Reset")
            }
        }
    }
}

@Composable
private fun SpeedStatCard(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
        modifier = modifier
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(10.dp)
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMono))
        }
    }
}
