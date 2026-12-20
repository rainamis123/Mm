package com.example.ui.dashboard

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.ToolboxApp
import com.example.data.model.*
import com.example.data.prefs.TranslationEngine
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun ToolSettingsScreen(
    toolId: ToolId,
    prefs: ToolboxPreferences,
    onBack: () -> Unit,
    onOpenLanguages: () -> Unit
) {
    BackHandler { onBack() }
    val scope = rememberCoroutineScope()
    val repo = remember { ToolboxApp.instance.preferences }
    val db = remember { ToolboxApp.instance.database }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(toolId.title, style = MaterialTheme.typography.headlineMedium)
                    Text(toolId.shortDescription, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                IconButton(onClick = {
                    scope.launch {
                        if (toolId == ToolId.NIGHT_MODE) {
                            repo.saveNightMode(
                                enabled = false, intensity = 0.35f, warmth = 0.75f,
                                extraDim = false, scheduleEnabled = false,
                                startHour = 21, startMin = 0, endHour = 7, endMin = 0
                            )
                        } else repo.resetToolSettings(toolId)
                    }
                }) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Reset tool settings")
                }
            }
        }

        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(20.dp))
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(16.dp)) {
                    when (toolId) {
                        ToolId.CALCULATOR -> {
                            Text("Theme", style = MaterialTheme.typography.labelLarge)
                            CalculatorTheme.entries.chunked(2).forEach { pair ->
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    pair.forEach { theme ->
                                        FilterChip(
                                            selected = prefs.calcTheme == theme,
                                            onClick = { scope.launch { repo.saveToolPrefs { calcTheme(theme) } } },
                                            label = { Text(theme.label) },
                                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                        )
                                    }
                                }
                            }
                            LabeledSlider("Button Size", "${(prefs.calcButtonScale * 100).roundToInt()}%", prefs.calcButtonScale, 0.85f..1.25f) { v ->
                                scope.launch { repo.saveToolPrefs { calcButtonScale(v) } }
                            }
                            ToggleRow("Button Sound Feedback", prefs.calcSoundEnabled) { v ->
                                scope.launch { repo.saveToolPrefs { calcSound(v) } }
                            }
                            ToggleRow("Save Calculation History", prefs.calcHistoryEnabled) { v ->
                                scope.launch { repo.saveToolPrefs { calcHistory(v) } }
                            }
                            OutlinedButton(
                                onClick = { scope.launch { db.calcHistoryDao().clearAll() } },
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                            ) { Text("Clear Calculation History") }
                        }

                        ToolId.TEXT_SELECT_COPY -> {
                            ToggleRow("Prefer Region OCR", prefs.textSelectPreferOcr, "Works on images, PDFs, and non-selectable apps") { v ->
                                scope.launch { repo.saveToolPrefs { textPreferOcr(v) } }
                            }
                            ToggleRow("Auto-Copy Extracted Text", prefs.textSelectAutoCopy) { v ->
                                scope.launch { repo.saveToolPrefs { textAutoCopy(v) } }
                            }
                            Text(
                                "Tip: You can also highlight text in any Android app and tap 'MyKit' in the system floating toolbar.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        ToolId.TEXT_TRANSLATE -> {
                            Text("Default Pair: ${TranslationEngine.displayName(prefs.translateSourceLang)} → ${TranslationEngine.displayName(prefs.translateTargetLang)}", style = MaterialTheme.typography.titleMedium)
                            Button(
                                onClick = onOpenLanguages,
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                            ) { Text("Manage Languages & Offline Packs") }
                            ToggleRow("Auto-Detect Source Language", prefs.translateAutoDetect) { v ->
                                scope.launch { repo.saveToolPrefs { transAutoDetect(v) } }
                            }
                            ToggleRow("Prefer Offline ML Kit Translation", prefs.translatePreferOffline) { v ->
                                scope.launch { repo.saveToolPrefs { transOffline(v) } }
                            }
                            Text("Translation Provider", style = MaterialTheme.typography.labelLarge)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                FilterChip(
                                    selected = prefs.translateProvider == "mlkit",
                                    onClick = { scope.launch { repo.saveToolPrefs { transProvider("mlkit") } } },
                                    label = { Text("ML Kit Offline") },
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                )
                                FilterChip(
                                    selected = prefs.translateProvider == "mymemory",
                                    onClick = { scope.launch { repo.saveToolPrefs { transProvider("mymemory") } } },
                                    label = { Text("Online MyMemory") },
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                )
                            }
                            ToggleRow("Save Translation History", prefs.translateHistoryEnabled) { v ->
                                scope.launch { repo.saveToolPrefs { transHistory(v) } }
                            }
                            OutlinedButton(
                                onClick = { scope.launch { db.translationHistoryDao().clearAll() } },
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                            ) { Text("Clear Translation History") }
                        }

                        ToolId.SELECTION_SCREENSHOT, ToolId.FULL_SCREENSHOT -> {
                            ToggleRow("Hide Floating Bubble During Capture", prefs.captureHideBubble) { v ->
                                scope.launch { repo.saveToolPrefs { captureHideBubble(v) } }
                            }
                            ToggleRow("Hide Night Mode Filter During Capture", prefs.captureHideNightMode) { v ->
                                scope.launch { repo.saveToolPrefs { captureHideNight(v) } }
                            }
                            Text("Image Format", style = MaterialTheme.typography.labelLarge)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                listOf("PNG", "JPG").forEach { fmt ->
                                    FilterChip(
                                        selected = prefs.captureFormat == fmt,
                                        onClick = { scope.launch { repo.saveToolPrefs { captureFormat(fmt) } } },
                                        label = { Text(fmt) },
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                    )
                                }
                            }
                        }

                        ToolId.TORCH -> {
                            LabeledSlider("Default Brightness", "${(prefs.torchBrightness * 100).roundToInt()}%", prefs.torchBrightness, 0.1f..1.0f) { v ->
                                scope.launch { repo.saveToolPrefs { torchBrightness(v) } }
                            }
                            Text(
                                "Variable intensity requires Android 13+ camera flash strength support.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        ToolId.TIMER -> {
                            LabeledSlider(
                                "Default Duration",
                                "${prefs.timerDefaultSeconds / 60} min",
                                prefs.timerDefaultSeconds.toFloat(),
                                30f..3600f
                            ) { v -> scope.launch { repo.saveToolPrefs { timerDefaultSeconds((v / 30).roundToInt() * 30) } } }
                            ToggleRow("Repeating Beep Alarm Sound", prefs.timerSoundEnabled) { v ->
                                scope.launch { repo.saveToolPrefs { timerSound(v) } }
                            }
                            LabeledSlider(
                                "Alarm Volume",
                                "${(prefs.timerAlarmVolume * 100).roundToInt()}%",
                                prefs.timerAlarmVolume,
                                0.05f..1.0f
                            ) { v -> scope.launch { repo.saveToolPrefs { timerAlarmVolume(v) } } }
                            ToggleRow("Completion Vibration", prefs.timerVibrationEnabled) { v ->
                                scope.launch { repo.saveToolPrefs { timerVibrate(v) } }
                            }
                            Text(
                                "Plays a repeating electronic \"Beep Beep Beep\" alarm until you tap Stop / Dismiss.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        ToolId.SCREEN_LOCK -> {
                            Text("Locking Method", style = MaterialTheme.typography.labelLarge)
                            ScreenLockMethod.entries.forEach { method ->
                                FilterChip(
                                    selected = prefs.screenLockMethod == method,
                                    onClick = { scope.launch { repo.saveToolPrefs { screenLockMethod(method) } } },
                                    label = { Text(method.label) },
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                )
                            }
                        }

                        ToolId.NIGHT_MODE -> {
                            ToggleRow("Default ON / Active", prefs.nightModeEnabled) { v ->
                                scope.launch { repo.saveNightMode(enabled = v) }
                            }
                            LabeledSlider("Yellow / Amber Intensity", "${(prefs.nightModeIntensity * 100).roundToInt()}%", prefs.nightModeIntensity, 0.05f..0.78f) { v ->
                                scope.launch { repo.saveNightMode(intensity = v) }
                            }
                            LabeledSlider("Warmth Tone", "${(prefs.nightModeWarmth * 100).roundToInt()}%", prefs.nightModeWarmth, 0f..1f) { v ->
                                scope.launch { repo.saveNightMode(warmth = v) }
                            }
                            ToggleRow("Extra Dim Brightness (WRITE_SETTINGS)", prefs.nightModeExtraDim) { v ->
                                scope.launch { repo.saveNightMode(extraDim = v) }
                            }
                            ToggleRow("Automatic Schedule", prefs.nightModeScheduleEnabled,
                                "Active ${String.format("%02d:%02d", prefs.nightModeStartHour, prefs.nightModeStartMin)} → ${String.format("%02d:%02d", prefs.nightModeEndHour, prefs.nightModeEndMin)}") { v ->
                                scope.launch { repo.saveNightMode(scheduleEnabled = v) }
                            }
                            if (prefs.nightModeScheduleEnabled) {
                                LabeledSlider("Start Hour", "${prefs.nightModeStartHour}:00", prefs.nightModeStartHour.toFloat(), 0f..23f) { v ->
                                    scope.launch { repo.saveNightMode(startHour = v.roundToInt()) }
                                }
                                LabeledSlider("End Hour", "${prefs.nightModeEndHour}:00", prefs.nightModeEndHour.toFloat(), 0f..23f) { v ->
                                    scope.launch { repo.saveNightMode(endHour = v.roundToInt()) }
                                }
                            }
                        }

                        ToolId.COMPASS -> {
                            Text("Dial Style", style = MaterialTheme.typography.labelLarge)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                                CompassStyle.entries.forEach { st ->
                                    FilterChip(
                                        selected = prefs.compassStyle == st,
                                        onClick = { scope.launch { repo.saveToolPrefs { compassStyle(st) } } },
                                        label = { Text(st.label.substringBefore(" "), maxLines = 1) },
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                    )
                                }
                            }
                            ToggleRow("Show Exact Degrees", prefs.compassShowDegrees) { v ->
                                scope.launch { repo.saveToolPrefs { compassDegrees(v) } }
                            }
                        }

                        ToolId.RULER -> {
                            ToggleRow("Use Metric (cm / mm)", prefs.rulerMetric) { v ->
                                scope.launch { repo.saveToolPrefs { rulerMetric(v) } }
                            }
                            ToggleRow("Dock on Right Edge", prefs.rulerEdgeRight, "Off docks along the left screen edge") { v ->
                                scope.launch { repo.saveToolPrefs { rulerEdgeRight(v) } }
                            }
                            LabeledSlider("Ruler Width", "${prefs.rulerWidthDp.roundToInt()} dp", prefs.rulerWidthDp, 48f..120f) { v ->
                                scope.launch { repo.saveToolPrefs { rulerWidthDp(v) } }
                            }
                            LabeledSlider("Opacity", "${(prefs.rulerOpacity * 100).roundToInt()}%", prefs.rulerOpacity, 0.35f..1.0f) { v ->
                                scope.launch { repo.saveToolPrefs { rulerOpacity(v) } }
                            }
                            LabeledSlider("Scale Calibration", String.format("%.2fx", prefs.rulerCalibrationFactor), prefs.rulerCalibrationFactor, 0.7f..1.4f) { v ->
                                scope.launch { repo.saveToolPrefs { rulerCalibration(v) } }
                            }
                        }

                        ToolId.COLOR_DETECTOR -> {
                            ToggleRow("Open in Camera Mode by Default", prefs.colorDefaultCamera) { v ->
                                scope.launch { repo.saveToolPrefs { colorDefaultCamera(v) } }
                            }
                            ToggleRow("Display HSL Values", prefs.colorShowHsl) { v ->
                                scope.launch { repo.saveToolPrefs { colorShowHsl(v) } }
                            }
                        }

                        ToolId.QR_SCANNER -> {
                            ToggleRow("Auto-Copy Scanned Value", prefs.qrAutoCopy) { v ->
                                scope.launch { repo.saveToolPrefs { qrAutoCopy(v) } }
                            }
                            ToggleRow("Save Scan History", prefs.qrSaveHistory) { v ->
                                scope.launch { repo.saveToolPrefs { qrSaveHistory(v) } }
                            }
                            ToggleRow("Beep on Scan", prefs.qrBeepEnabled) { v ->
                                scope.launch { repo.saveToolPrefs { qrBeep(v) } }
                            }
                            OutlinedButton(
                                onClick = { scope.launch { db.qrHistoryDao().clearAll() } },
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                            ) { Text("Clear Scan History") }
                        }

                        ToolId.MUSIC_SEARCH -> {
                            var apiKey by remember(prefs.musicApiKey) { mutableStateOf(prefs.musicApiKey) }
                            var host by remember(prefs.musicHost) { mutableStateOf(prefs.musicHost) }
                            Text(
                                "Configure your AudD audio fingerprinting API token. No fake song matches are ever returned.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            OutlinedTextField(
                                value = apiKey,
                                onValueChange = { apiKey = it },
                                label = { Text("AudD API Token") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = host,
                                onValueChange = { host = it },
                                label = { Text("API Endpoint URL") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Button(
                                onClick = {
                                    scope.launch {
                                        repo.saveToolPrefs {
                                            musicApiKey(apiKey.trim())
                                            musicHost(host.trim().ifBlank { "https://api.audd.io/" })
                                        }
                                    }
                                },
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                            ) { Text("Save API Configuration") }
                        }

                        ToolId.PASTEBOX -> {
                            ToggleRow("Grab Clipboard When Opened", prefs.pasteboxAutoGrabOnOpen) { v ->
                                scope.launch { repo.saveToolPrefs { pasteboxAutoGrab(v) } }
                            }
                            Text("Default Category", style = MaterialTheme.typography.labelLarge)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf("General", "Work", "Links", "Notes").forEach { cat ->
                                    FilterChip(
                                        selected = prefs.pasteboxDefaultCategory == cat,
                                        onClick = { scope.launch { repo.saveToolPrefs { pasteboxCategory(cat) } } },
                                        label = { Text(cat) },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    )
                                }
                            }
                            OutlinedButton(
                                onClick = { scope.launch { db.pasteboxDao().clearUnpinned() } },
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                            ) { Text("Clear Unpinned Clips") }
                        }

                        ToolId.SPEED_METER -> {
                            ToggleRow("Use MPH instead of KM/H", prefs.speedUseMph) { v ->
                                scope.launch { repo.saveToolPrefs { speedUseMph(v) } }
                            }
                            LabeledSlider("GPS Update Interval", "${prefs.speedUpdateIntervalMs} ms", prefs.speedUpdateIntervalMs.toFloat(), 500f..3000f) { v ->
                                scope.launch { repo.saveToolPrefs { speedInterval(v.roundToInt().toLong()) } }
                            }
                        }

                        ToolId.TEMPERATURE -> {
                            ToggleRow("Use Fahrenheit (°F)", prefs.tempUseFahrenheit) { v ->
                                scope.launch { repo.saveToolPrefs { tempUseFahrenheit(v) } }
                            }
                            ToggleRow("Enable Outdoor Weather (Open-Meteo)", prefs.tempEnableWeather) { v ->
                                scope.launch { repo.saveToolPrefs { tempEnableWeather(v) } }
                            }
                        }

                        ToolId.METAL_DETECTOR -> {
                            LabeledSlider("Sensitivity", String.format("%.2fx", prefs.metalSensitivity), prefs.metalSensitivity, 0.5f..2.0f) { v ->
                                scope.launch { repo.saveToolPrefs { metalSensitivity(v) } }
                            }
                            LabeledSlider("Alert Threshold", "${prefs.metalAlertThresholdUt.roundToInt()} µT", prefs.metalAlertThresholdUt, 45f..200f) { v ->
                                scope.launch { repo.saveToolPrefs { metalThreshold(v) } }
                            }
                            ToggleRow("Vibration Alert", prefs.metalVibrationEnabled) { v ->
                                scope.launch { repo.saveToolPrefs { metalVibrate(v) } }
                            }
                            ToggleRow("Sound Alert", prefs.metalSoundEnabled) { v ->
                                scope.launch { repo.saveToolPrefs { metalSound(v) } }
                            }
                        }
                    }
                }
            }
        }
    }
}
