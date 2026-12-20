package com.example.ui.dashboard

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.ToolboxApp
import com.example.data.model.AppThemeMode
import com.example.data.model.ToolboxPreferences
import kotlinx.coroutines.launch

@Composable
fun SettingsHomeScreen(
    prefs: ToolboxPreferences,
    onOpenPermissions: () -> Unit,
    onOpenLanguages: () -> Unit,
    onOpenShortcutCustomizer: () -> Unit,
    onOpenMenuCustomizer: () -> Unit,
    onOpenAboutApp: () -> Unit = {},
    onOpenAboutDeveloper: () -> Unit = {},
    onOpenPrivacyPolicy: () -> Unit = {},
    onShareApp: () -> Unit = {}
) {
    val scope = rememberCoroutineScope()
    val repo = remember { ToolboxApp.instance.preferences }

    val verificationRows = remember {
        listOf(
            "Calculator, Timer, Ruler, Pastebox" to "Fully working offline (local Room/DataStore)",
            "Torch" to "Hardware flash API (brightness on Android 13+)",
            "Night Mode / Eye Comfort" to "Overlay filter (≤78% alpha, root-free) + optional WRITE_SETTINGS dim",
            "Screen Lock" to "Accessibility (keeps biometrics) or Device Admin fallback",
            "Screenshots & Text OCR" to "Accessibility silent capture (Android 11+) or MediaProjection fallback",
            "Text Translate (EN / বাংলা +)" to "ML Kit offline packs + auto-detect + MyMemory online fallback",
            "QR Scanner & Color Detector" to "CameraX + ML Kit / Screen Magnifying Loupe",
            "Speed Meter" to "Foreground GPS (stops immediately when closed)",
            "Compass & Metal Detector" to "Requires device magnetometer (ferrous metals only)",
            "Temperature" to "Ambient sensor if present, else Battery Temp + Open-Meteo weather",
            "Music Search" to "Requires microphone + user-configured AudD API key (no mock results)"
        )
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Text("Settings", style = MaterialTheme.typography.headlineMedium)
        }

        // App Appearance
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(20.dp))
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(16.dp)) {
                    Text("App Appearance", style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        AppThemeMode.entries.forEach { mode ->
                            FilterChip(
                                selected = prefs.themeMode == mode,
                                onClick = { scope.launch { repo.setThemeMode(mode) } },
                                label = { Text(mode.label.substringBefore(" "), maxLines = 1) },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            )
                        }
                    }
                }
            }
        }

        // Quick Links
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(20.dp))
            ) {
                Column {
                    SettingsNavRow(Icons.Rounded.Shield, "Permissions & Setup", "Overlay, Accessibility, Camera, Mic, GPS", onOpenPermissions)
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                    SettingsNavRow(Icons.Rounded.Translate, "Translation Languages", "Download offline EN / বাংলা packs", onOpenLanguages)
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                    SettingsNavRow(Icons.Rounded.AutoAwesome, "Floating Shortcut Icon", "Gallery crop, built-in icons, size & color", onOpenShortcutCustomizer)
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                    SettingsNavRow(Icons.Rounded.Tune, "Menu Layout & Animation", "Circular wheel, vertical stack, spacing", onOpenMenuCustomizer)
                }
            }
        }

        // About & Legal
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(20.dp))
            ) {
                Column {
                    SettingsNavRow(Icons.Rounded.Info, "About App", "About MyKit & feature compatibility", onOpenAboutApp)
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                    SettingsNavRow(Icons.Rounded.Person, "About Developer", "Created by Miju", onOpenAboutDeveloper)
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                    SettingsNavRow(Icons.Rounded.Policy, "Privacy Policy", "Permissions, data handling & contact", onOpenPrivacyPolicy)
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                    SettingsNavRow(Icons.Rounded.Share, "Share App", "Share the MyKit APK file", onShareApp)
                }
            }
        }

        // Privacy Summary
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(20.dp))
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(16.dp)) {
                    Text("Privacy & Security", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "• Pastebox clips, histories, and preferences are stored locally (subject to Android Auto Backup if enabled on your device).\n• No background clipboard, mic, camera, or location monitoring.\n• Optional online features (MyMemory, AudD, Open-Meteo, ML Kit model packs) send data only when you use them.\n• FLAG_SECURE banking and DRM screens are always respected.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Feature Verification Report
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(20.dp))
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(16.dp)) {
                    Text("Feature Verification Report", style = MaterialTheme.typography.titleMedium)
                    verificationRows.forEach { (name, detail) ->
                        Column(modifier = Modifier.padding(vertical = 2.dp)) {
                            Text(name, style = MaterialTheme.typography.labelLarge)
                            Text(detail, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsNavRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Icon(icon, null, tint = MaterialTheme.colorScheme.onSurface)
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Icon(Icons.Rounded.ChevronRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
