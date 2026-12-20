package com.example.ui.tools

import android.annotation.SuppressLint
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.BatteryManager
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.Thermostat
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
import com.google.android.gms.location.LocationServices
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject

@Composable
fun TemperatureTool(prefs: ToolboxPreferences) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sensorManager = remember { context.getSystemService(SensorManager::class.java) }
    val ambientSensor = remember { sensorManager?.getDefaultSensor(Sensor.TYPE_AMBIENT_TEMPERATURE) }

    var ambientTempC by remember { mutableStateOf<Float?>(null) }
    var batteryTempC by remember { mutableStateOf<Float?>(null) }
    var outdoorTempC by remember { mutableStateOf<Double?>(null) }
    var weatherLoading by remember { mutableStateOf(false) }
    var weatherError by remember { mutableStateOf<String?>(null) }

    // Ambient temperature sensor (if device genuinely has one)
    DisposableEffect(ambientSensor) {
        if (ambientSensor == null || sensorManager == null) return@DisposableEffect onDispose {}
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                ambientTempC = event.values[0]
            }
            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }
        sensorManager.registerListener(listener, ambientSensor, SensorManager.SENSOR_DELAY_NORMAL)
        onDispose { sensorManager.unregisterListener(listener) }
    }

    // Battery temperature (internal device sensor, clearly labeled)
    DisposableEffect(Unit) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                val tenths = intent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, Int.MIN_VALUE) ?: Int.MIN_VALUE
                if (tenths != Int.MIN_VALUE) batteryTempC = tenths / 10f
            }
        }
        val sticky = context.registerReceiver(receiver, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        sticky?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, Int.MIN_VALUE)?.let {
            if (it != Int.MIN_VALUE) batteryTempC = it / 10f
        }
        onDispose { runCatching { context.unregisterReceiver(receiver) } }
    }

    fun formatTemp(c: Double?): String {
        if (c == null) return "—"
        return if (prefs.tempUseFahrenheit) String.format("%.1f °F", c * 9.0 / 5.0 + 32.0)
        else String.format("%.1f °C", c)
    }

    @SuppressLint("MissingPermission")
    fun fetchOutdoorWeather() {
        if (!PermissionsHelper.hasLocation(context)) {
            weatherError = "Grant Location permission to fetch outdoor weather."
            return
        }
        weatherLoading = true
        weatherError = null
        val fused = LocationServices.getFusedLocationProviderClient(context)
        fused.lastLocation.addOnSuccessListener { loc ->
            if (loc == null) {
                weatherLoading = false
                weatherError = "Location fix unavailable. Enable GPS and retry."
                return@addOnSuccessListener
            }
            scope.launch {
                val res = withContext(Dispatchers.IO) {
                    runCatching {
                        val url = "https://api.open-meteo.com/v1/forecast?latitude=${loc.latitude}&longitude=${loc.longitude}&current=temperature_2m"
                        val req = Request.Builder().url(url).get().build()
                        OkHttpClient().newCall(req).execute().use { resp ->
                            val body = resp.body?.string() ?: error("Empty response")
                            JSONObject(body).getJSONObject("current").getDouble("temperature_2m")
                        }
                    }
                }
                weatherLoading = false
                res.onSuccess { outdoorTempC = it }
                    .onFailure { weatherError = "Weather error: ${it.message}" }
            }
        }.addOnFailureListener {
            weatherLoading = false
            weatherError = "Could not read location."
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        // Primary card: Honest ambient sensor check
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(14.dp)) {
                Icon(Icons.Rounded.Thermostat, null, modifier = Modifier.size(28.dp))
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        if (ambientSensor != null) "Ambient Air Sensor" else "Ambient Sensor Unavailable",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        if (ambientSensor != null) formatTemp(ambientTempC?.toDouble())
                        else "This phone lacks a room air thermometer.",
                        style = MaterialTheme.typography.bodyMedium.copy(fontFamily = if (ambientSensor != null) JetBrainsMono else MaterialTheme.typography.bodyMedium.fontFamily),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Secondary card: Battery / Internal device temperature (clearly labeled)
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(14.dp)) {
                Icon(Icons.Rounded.BatteryChargingFull, null, modifier = Modifier.size(28.dp))
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("Battery / Device Temp", style = MaterialTheme.typography.labelLarge)
                    Text(
                        "Internal hardware heat — NOT room air temp",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    formatTemp(batteryTempC?.toDouble()),
                    style = MaterialTheme.typography.headlineMedium.copy(fontFamily = JetBrainsMono, fontSize = 22.sp)
                )
            }
        }

        // Optional Outdoor Weather (Open-Meteo, free, zero key)
        if (prefs.tempEnableWeather) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(14.dp)) {
                    Icon(Icons.Rounded.Cloud, null, modifier = Modifier.size(26.dp))
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Outdoor Weather", style = MaterialTheme.typography.labelLarge)
                        Text(
                            weatherError ?: if (outdoorTempC != null) formatTemp(outdoorTempC) else "Via Open-Meteo API",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    OutlinedButton(
                        onClick = { fetchOutdoorWeather() },
                        enabled = !weatherLoading,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text(if (weatherLoading) "…" else "Check")
                    }
                }
            }
        }
    }
}
