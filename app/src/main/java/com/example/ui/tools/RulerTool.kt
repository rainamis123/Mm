package com.example.ui.tools

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ToolboxApp
import com.example.data.model.ToolboxPreferences
import com.example.service.CaptureBridge
import com.example.service.FloatingToolboxService
import com.example.ui.theme.AmberWarm
import com.example.ui.theme.JetBrainsMono
import com.example.util.PermissionsHelper
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * Full-height physical vertical screen-edge ruler overlay anchored flush to either the
 * LEFT or RIGHT side of the display, extending from near the top to near the bottom.
 */
@Composable
fun EdgeRulerOverlay(
    prefs: ToolboxPreferences,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val repo = remember { ToolboxApp.instance.preferences }
    val dm = context.resources.displayMetrics
    val textMeasurer = rememberTextMeasurer()

    var showControls by remember { mutableStateOf(false) }
    var markerY by remember { mutableFloatStateOf(240f) }

    val onRight = prefs.rulerEdgeRight
    val metric = prefs.rulerMetric
    val widthDp = prefs.rulerWidthDp.coerceIn(48f, 120f)
    val opacity = prefs.rulerOpacity.coerceIn(0.35f, 1.0f)
    val calFactor = prefs.rulerCalibrationFactor.coerceIn(0.5f, 1.8f)

    val pxPerMm = ((dm.ydpi / 25.4f) * calFactor).coerceAtLeast(1f)
    val pxPerInch = pxPerMm * 25.4f
    val bgColor = MaterialTheme.colorScheme.surface.copy(alpha = opacity)
    val tickColor = MaterialTheme.colorScheme.onSurface
    val subTickColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f)
    val labelStyle = TextStyle(
        fontFamily = JetBrainsMono,
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        color = tickColor
    )

    val markerReading = if (metric) {
        String.format("%.1f cm", (markerY / pxPerMm) / 10f)
    } else {
        String.format("%.2f in", markerY / pxPerInch)
    }

    Row(
        verticalAlignment = Alignment.Top,
        modifier = modifier.fillMaxHeight()
    ) {
        // Optional compact controls panel placed beside the ruler (when right-docked)
        if (onRight && showControls) {
            RulerQuickSettingsPanel(
                prefs = prefs,
                markerReading = markerReading,
                onDismiss = { showControls = false },
                modifier = Modifier.padding(top = 68.dp, end = 8.dp)
            )
        }

        // Actual Full-Height Vertical Scale Strip
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .width(widthDp.dp)
                .background(bgColor)
                .border(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)
                )
        ) {
            // Vertical Tick Marks + Numbers Canvas
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = 56.dp, bottom = 52.dp)
                    .pointerInput(Unit) {
                        detectDragGestures { change, _ ->
                            change.consume()
                            markerY = change.position.y.coerceIn(0f, size.height.toFloat())
                        }
                    }
            ) {
                val h = size.height
                val w = size.width

                if (metric) {
                    val maxMm = (h / pxPerMm).toInt()
                    for (mm in 0..maxMm) {
                        val y = mm * pxPerMm
                        val isCm = mm % 10 == 0
                        val isHalf = mm % 5 == 0
                        val len = when {
                            isCm -> (w * 0.48f).coerceAtLeast(22.dp.toPx())
                            isHalf -> (w * 0.34f).coerceAtLeast(15.dp.toPx())
                            else -> (w * 0.21f).coerceAtLeast(9.dp.toPx())
                        }
                        val stroke = when {
                            isCm -> 2.dp.toPx()
                            isHalf -> 1.4.dp.toPx()
                            else -> 0.9.dp.toPx()
                        }
                        val startX = if (onRight) w else 0f
                        val endX = if (onRight) w - len else len
                        drawLine(
                            color = if (isCm) tickColor else subTickColor,
                            start = Offset(startX, y),
                            end = Offset(endX, y),
                            strokeWidth = stroke
                        )
                        if (isCm) {
                            val cm = mm / 10
                            val textLayout = textMeasurer.measure("$cm", labelStyle)
                            val tx = if (onRight) (w - len - textLayout.size.width - 4.dp.toPx()).coerceAtLeast(2.dp.toPx())
                            else (len + 4.dp.toPx()).coerceAtMost(w - textLayout.size.width - 2.dp.toPx())
                            val ty = (y - textLayout.size.height / 2f).coerceIn(0f, (h - textLayout.size.height).coerceAtLeast(0f))
                            drawText(textLayout, topLeft = Offset(tx, ty))
                        }
                    }
                } else {
                    val maxSixteenth = ((h / pxPerInch) * 16f).toInt()
                    for (s in 0..maxSixteenth) {
                        val y = (s / 16f) * pxPerInch
                        val isInch = s % 16 == 0
                        val isHalf = s % 8 == 0
                        val isQuarter = s % 4 == 0
                        val len = when {
                            isInch -> (w * 0.50f).coerceAtLeast(24.dp.toPx())
                            isHalf -> (w * 0.38f).coerceAtLeast(18.dp.toPx())
                            isQuarter -> (w * 0.28f).coerceAtLeast(13.dp.toPx())
                            else -> (w * 0.17f).coerceAtLeast(7.dp.toPx())
                        }
                        val startX = if (onRight) w else 0f
                        val endX = if (onRight) w - len else len
                        drawLine(
                            color = if (isInch) tickColor else subTickColor,
                            start = Offset(startX, y),
                            end = Offset(endX, y),
                            strokeWidth = if (isInch) 2.2.dp.toPx() else if (isHalf) 1.5.dp.toPx() else 0.9.dp.toPx()
                        )
                        if (isInch) {
                            val inch = s / 16
                            val textLayout = textMeasurer.measure("$inch", labelStyle)
                            val tx = if (onRight) (w - len - textLayout.size.width - 4.dp.toPx()).coerceAtLeast(2.dp.toPx())
                            else (len + 4.dp.toPx()).coerceAtMost(w - textLayout.size.width - 2.dp.toPx())
                            val ty = (y - textLayout.size.height / 2f).coerceIn(0f, (h - textLayout.size.height).coerceAtLeast(0f))
                            drawText(textLayout, topLeft = Offset(tx, ty))
                        }
                    }
                }

                // Draggable amber measurement reference hairline
                val my = markerY.coerceIn(0f, h)
                drawLine(AmberWarm, Offset(0f, my), Offset(w, my), 2.5.dp.toPx())
                drawCircle(AmberWarm, 4.dp.toPx(), Offset(if (onRight) 6.dp.toPx() else w - 6.dp.toPx(), my))
            }

            // Top Compact Controls: Close (X) + Unit label
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 6.dp)
            ) {
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.background(MaterialTheme.colorScheme.primary, CircleShape)
                ) {
                    Icon(
                        Icons.Rounded.Close,
                        contentDescription = "Close ruler",
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            // Bottom Compact Action Bar: Edge swap + Unit + Settings
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 6.dp)
            ) {
                Text(
                    if (metric) "cm" else "in",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                IconButton(onClick = { showControls = !showControls }) {
                    Icon(
                        Icons.Rounded.Tune,
                        contentDescription = "Ruler settings",
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        // Optional compact controls panel placed beside the ruler (when left-docked)
        if (!onRight && showControls) {
            RulerQuickSettingsPanel(
                prefs = prefs,
                markerReading = markerReading,
                onDismiss = { showControls = false },
                modifier = Modifier.padding(top = 68.dp, start = 8.dp)
            )
        }
    }
}

@Composable
private fun RulerQuickSettingsPanel(
    prefs: ToolboxPreferences,
    markerReading: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    val repo = remember { ToolboxApp.instance.preferences }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
        shadowElevation = 12.dp,
        modifier = modifier
            .width(220.dp)
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp))
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Edge Ruler", style = MaterialTheme.typography.titleMedium)
                Text(markerReading, style = MaterialTheme.typography.labelSmall, color = AmberWarm)
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                FilterChip(
                    selected = prefs.rulerMetric,
                    onClick = { scope.launch { repo.saveToolPrefs { rulerMetric(true) } } },
                    label = { Text("cm") },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                )
                FilterChip(
                    selected = !prefs.rulerMetric,
                    onClick = { scope.launch { repo.saveToolPrefs { rulerMetric(false) } } },
                    label = { Text("in") },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                FilterChip(
                    selected = !prefs.rulerEdgeRight,
                    onClick = { scope.launch { repo.saveToolPrefs { rulerEdgeRight(false) } } },
                    label = { Text("Left") },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                )
                FilterChip(
                    selected = prefs.rulerEdgeRight,
                    onClick = { scope.launch { repo.saveToolPrefs { rulerEdgeRight(true) } } },
                    label = { Text("Right") },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                )
            }

            Text("Width: ${prefs.rulerWidthDp.roundToInt()} dp", style = MaterialTheme.typography.labelSmall)
            Slider(
                value = prefs.rulerWidthDp,
                onValueChange = { v -> scope.launch { repo.saveToolPrefs { rulerWidthDp(v) } } },
                valueRange = 52f..112f
            )

            Text("Opacity: ${(prefs.rulerOpacity * 100).roundToInt()}%", style = MaterialTheme.typography.labelSmall)
            Slider(
                value = prefs.rulerOpacity,
                onValueChange = { v -> scope.launch { repo.saveToolPrefs { rulerOpacity(v) } } },
                valueRange = 0.40f..1.0f
            )

            Text("Calibration: ${String.format("%.2fx", prefs.rulerCalibrationFactor)}", style = MaterialTheme.typography.labelSmall)
            Slider(
                value = prefs.rulerCalibrationFactor,
                onValueChange = { v -> scope.launch { repo.saveToolPrefs { rulerCalibration(v) } } },
                valueRange = 0.70f..1.40f
            )

            TextButton(onClick = onDismiss, modifier = Modifier.align(Alignment.End)) {
                Text("Done")
            }
        }
    }
}

/**
 * Compact control launcher shown if Ruler is opened inside the MainActivity dashboard.
 * Lets the user toggle the real full-height vertical screen-edge overlay over other apps,
 * or configure edge side, units, width, opacity, and manual calibration directly.
 */
@Composable
fun RulerTool(prefs: ToolboxPreferences) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val repo = remember { ToolboxApp.instance.preferences }
    val overlayShowing by CaptureBridge.edgeRulerVisible.collectAsStateWithLifecycle()
    val hasOverlay = PermissionsHelper.hasOverlay(context)

    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        Text(
            "Opens a full-height vertical measuring scale along the left or right edge of your phone screen over any app.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Button(
            onClick = {
                if (!hasOverlay) {
                    PermissionsHelper.openOverlaySettings(context)
                } else if (overlayShowing) {
                    FloatingToolboxService.hideEdgeRuler(context)
                } else {
                    FloatingToolboxService.showEdgeRuler(context)
                }
            },
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
        ) {
            Icon(Icons.Rounded.Straighten, null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(
                when {
                    !hasOverlay -> "Grant Overlay Permission"
                    overlayShowing -> "Hide Edge Ruler"
                    else -> "Show Full-Height Edge Ruler"
                }
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            FilterChip(
                selected = prefs.rulerMetric,
                onClick = { scope.launch { repo.saveToolPrefs { rulerMetric(true) } } },
                label = { Text("cm / mm") },
                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
            )
            FilterChip(
                selected = !prefs.rulerMetric,
                onClick = { scope.launch { repo.saveToolPrefs { rulerMetric(false) } } },
                label = { Text("Inches") },
                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            FilterChip(
                selected = !prefs.rulerEdgeRight,
                onClick = { scope.launch { repo.saveToolPrefs { rulerEdgeRight(false) } } },
                label = { Text("Left Edge") },
                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
            )
            FilterChip(
                selected = prefs.rulerEdgeRight,
                onClick = { scope.launch { repo.saveToolPrefs { rulerEdgeRight(true) } } },
                label = { Text("Right Edge") },
                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
            )
        }

        Text("Width: ${prefs.rulerWidthDp.roundToInt()} dp", style = MaterialTheme.typography.labelSmall)
        Slider(
            value = prefs.rulerWidthDp,
            onValueChange = { v -> scope.launch { repo.saveToolPrefs { rulerWidthDp(v) } } },
            valueRange = 52f..112f
        )

        Text("Transparency / Opacity: ${(prefs.rulerOpacity * 100).roundToInt()}%", style = MaterialTheme.typography.labelSmall)
        Slider(
            value = prefs.rulerOpacity,
            onValueChange = { v -> scope.launch { repo.saveToolPrefs { rulerOpacity(v) } } },
            valueRange = 0.40f..1.0f
        )

        Text("Manual Calibration: ${String.format("%.2fx", prefs.rulerCalibrationFactor)}", style = MaterialTheme.typography.labelSmall)
        Slider(
            value = prefs.rulerCalibrationFactor,
            onValueChange = { v -> scope.launch { repo.saveToolPrefs { rulerCalibration(v) } } },
            valueRange = 0.70f..1.40f
        )
    }
}
