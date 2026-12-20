package com.example.ui.tools

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.ToolboxApp
import com.example.data.model.ToolboxPreferences
import com.example.util.ColorUtils
import com.example.util.PermissionsHelper
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun NightModeTool(prefs: ToolboxPreferences) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val repo = remember { ToolboxApp.instance.preferences }
    val hasOverlay = PermissionsHelper.hasOverlay(context)
    val hasWrite = PermissionsHelper.hasWriteSettings(context)

    val previewColor = remember(prefs.nightModeIntensity, prefs.nightModeWarmth) {
        Color(ColorUtils.nightModeScrimColor(prefs.nightModeIntensity, prefs.nightModeWarmth))
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        // Live warmth swatch bar
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .height(38.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Color.White)
                .background(previewColor)
        ) {
            Text(
                if (prefs.nightModeEnabled) "Filter Active • ${(prefs.nightModeIntensity * 100).roundToInt()}%"
                else "Preview • ${(prefs.nightModeIntensity * 100).roundToInt()}%",
                color = Color(0xFF1A140B),
                style = MaterialTheme.typography.labelMedium
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Bedtime, null)
                Spacer(Modifier.width(8.dp))
                Text("Eye Comfort Filter", style = MaterialTheme.typography.titleMedium)
            }
            Switch(
                checked = prefs.nightModeEnabled,
                onCheckedChange = { checked ->
                    if (checked && !hasOverlay) {
                        PermissionsHelper.openOverlaySettings(context)
                    } else {
                        scope.launch { repo.saveNightMode(enabled = checked) }
                    }
                }
            )
        }

        Column {
            Text(
                "Intensity: ${(prefs.nightModeIntensity * 100).roundToInt()}% (capped at 78% for Android touch safety)",
                style = MaterialTheme.typography.labelMedium
            )
            Slider(
                value = prefs.nightModeIntensity,
                onValueChange = { v -> scope.launch { repo.saveNightMode(intensity = v) } },
                valueRange = 0.05f..0.78f
            )
        }

        Column {
            Text(
                "Warmth: ${(prefs.nightModeWarmth * 100).roundToInt()}%",
                style = MaterialTheme.typography.labelMedium
            )
            Slider(
                value = prefs.nightModeWarmth,
                onValueChange = { v -> scope.launch { repo.saveNightMode(warmth = v) } },
                valueRange = 0.0f..1.0f
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Extra Dim (WRITE_SETTINGS)", style = MaterialTheme.typography.bodyMedium)
                Text(
                    if (hasWrite) "Lowers screen brightness below normal level"
                    else "Tap to grant Modify System Settings",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(
                checked = prefs.nightModeExtraDim && hasWrite,
                onCheckedChange = { checked ->
                    if (checked && !hasWrite) PermissionsHelper.openWriteSettings(context)
                    else scope.launch { repo.saveNightMode(extraDim = checked) }
                }
            )
        }

        if (prefs.nightModeEnabled) {
            OutlinedButton(
                onClick = { scope.launch { repo.saveNightMode(enabled = false, extraDim = false) } },
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            ) {
                Text("Quick Disable")
            }
        }

        Text(
            "Works without root via non-touchable overlay. Some banking apps and system dialogs hide overlays for tapjacking safety.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
