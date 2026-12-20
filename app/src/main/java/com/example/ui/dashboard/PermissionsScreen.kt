package com.example.ui.dashboard

import android.Manifest
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.example.ui.theme.AmberWarm
import com.example.ui.theme.EmeraldActive
import com.example.util.PermissionsHelper

@Composable
fun PermissionsScreen(onBack: () -> Unit) {
    BackHandler { onBack() }
    val context = LocalContext.current
    var refreshKey by remember { mutableIntStateOf(0) }

    // Re-check permissions whenever returning from Android Settings
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { refreshKey++ }

    val runtimeLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { refreshKey++ }

    val overlay = remember(refreshKey) { PermissionsHelper.hasOverlay(context) }
    val a11y = remember(refreshKey) { PermissionsHelper.hasAccessibility(context) }
    val admin = remember(refreshKey) { PermissionsHelper.hasDeviceAdmin(context) }
    val writeSettings = remember(refreshKey) { PermissionsHelper.hasWriteSettings(context) }
    val camera = remember(refreshKey) { PermissionsHelper.hasCamera(context) }
    val mic = remember(refreshKey) { PermissionsHelper.hasMicrophone(context) }
    val location = remember(refreshKey) { PermissionsHelper.hasLocation(context) }
    val notif = remember(refreshKey) { PermissionsHelper.hasNotifications(context) }
    val batteryOk = remember(refreshKey) { PermissionsHelper.isIgnoringBatteryOptimizations(context) }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
                Text("Permissions", style = MaterialTheme.typography.headlineMedium)
            }
            Text(
                "No permission is forced at startup. Grant only what you need for the tools you use.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 6.dp)
            )
        }

        item {
            PermissionRowCard(
                icon = Icons.Rounded.Layers,
                title = "Display Over Other Apps",
                description = "Required for the persistent floating shortcut, radial/vertical menu, floating tool popups, and Night Mode filter.",
                granted = overlay,
                badge = "Core",
                actionLabel = if (overlay) "Manage" else "Grant"
            ) { PermissionsHelper.openOverlaySettings(context) }
        }

        item {
            PermissionRowCard(
                icon = Icons.Rounded.AccessibilityNew,
                title = "Accessibility Service",
                description = "Strictly user-triggered: enables one-tap Screen Lock (keeping fingerprint/face unlock), instant screenshots without system popups, and visible text extraction. Never monitors typing or passwords.",
                granted = a11y,
                badge = "Optional",
                actionLabel = if (a11y) "Enabled" else "Open"
            ) { PermissionsHelper.openAccessibilitySettings(context) }
        }

        item {
            PermissionRowCard(
                icon = Icons.Rounded.AdminPanelSettings,
                title = "Device Admin (Fallback Lock)",
                description = "Only needed if you choose legacy Screen Lock without Accessibility. Disables biometrics on the next wake.",
                granted = admin,
                badge = "Optional",
                actionLabel = if (admin) "Active" else "Enable"
            ) { PermissionsHelper.openDeviceAdminPrompt(context) }
        }

        item {
            PermissionRowCard(
                icon = Icons.Rounded.BrightnessLow,
                title = "Modify System Settings",
                description = "Allows Night Mode's optional Extra Dim brightness slider below normal system minimums.",
                granted = writeSettings,
                badge = "Optional",
                actionLabel = if (writeSettings) "Granted" else "Grant"
            ) { PermissionsHelper.openWriteSettings(context) }
        }

        item {
            PermissionRowCard(
                icon = Icons.Rounded.PhotoCamera,
                title = "Camera",
                description = "Used only when QR Scanner or Color Detector (Camera Mode) is open. Torch needs no camera permission.",
                granted = camera,
                badge = "Tool",
                actionLabel = if (camera) "Granted" else "Allow"
            ) { runtimeLauncher.launch(arrayOf(Manifest.permission.CAMERA)) }
        }

        item {
            PermissionRowCard(
                icon = Icons.Rounded.Mic,
                title = "Microphone",
                description = "Used only during the 5-second sample when you tap Identify Music. Never listens in background.",
                granted = mic,
                badge = "Tool",
                actionLabel = if (mic) "Granted" else "Allow"
            ) { runtimeLauncher.launch(arrayOf(Manifest.permission.RECORD_AUDIO)) }
        }

        item {
            PermissionRowCard(
                icon = Icons.Rounded.LocationOn,
                title = "Precise Location",
                description = "Used strictly in the foreground while Speed Meter or Outdoor Weather check is open. Never tracks in background.",
                granted = location,
                badge = "Tool",
                actionLabel = if (location) "Granted" else "Allow"
            ) {
                runtimeLauncher.launch(
                    arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
                )
            }
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            item {
                PermissionRowCard(
                    icon = Icons.Rounded.Notifications,
                    title = "Notifications",
                    description = "Required on Android 13+ for timer completion alerts and foreground shortcut service controls.",
                    granted = notif,
                    badge = "Recommended",
                    actionLabel = if (notif) "Granted" else "Allow"
                ) { runtimeLauncher.launch(arrayOf(Manifest.permission.POST_NOTIFICATIONS)) }
            }
        }

        item {
            PermissionRowCard(
                icon = Icons.Rounded.BatteryChargingFull,
                title = "Battery Optimization",
                description = "Helps prevent Xiaomi, Oppo, Vivo, and Samsung task killers from stopping the floating bubble when idle.",
                granted = batteryOk,
                badge = "Reliability",
                actionLabel = if (batteryOk) "Unrestricted" else "Configure"
            ) { PermissionsHelper.openBatterySettings(context) }
        }
    }
}

@Composable
private fun PermissionRowCard(
    icon: ImageVector,
    title: String,
    description: String,
    granted: Boolean,
    badge: String,
    actionLabel: String,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp))
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(if (granted) EmeraldActive.copy(alpha = 0.14f) else AmberWarm.copy(alpha = 0.14f))
                ) {
                    Icon(
                        icon,
                        contentDescription = null,
                        tint = if (granted) EmeraldActive else AmberWarm,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(title, style = MaterialTheme.typography.titleMedium)
                    Text(
                        "${if (granted) "Granted" else "Not granted"} • $badge",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (granted) EmeraldActive else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                FilledTonalButton(
                    onClick = onClick,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(actionLabel)
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
