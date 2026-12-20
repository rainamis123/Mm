package com.example.ui.dashboard

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.ToolboxApp
import com.example.data.model.IconCatalog
import com.example.data.model.ToolboxPreferences
import com.example.ui.floating.MainShortcutCircle
import com.example.util.ImageCropHelper
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun ShortcutCustomizerScreen(
    prefs: ToolboxPreferences,
    onBack: (() -> Unit)? = null
) {
    if (onBack != null) BackHandler { onBack() }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val repo = remember { ToolboxApp.instance.preferences }
    val s = prefs.shortcut

    var cropSourceBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var cropZoom by remember { mutableFloatStateOf(1.0f) }
    var cropOffsetX by remember { mutableFloatStateOf(0f) }
    var cropOffsetY by remember { mutableFloatStateOf(0f) }

    // Zero-permission Android Photo Picker (supports PNG, JPG, WebP!)
    val pickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val bmp = ImageCropHelper.decodeOrientedBitmap(context, uri)
            if (bmp != null) {
                cropSourceBitmap = bmp
                cropZoom = 1.0f
                cropOffsetX = 0f
                cropOffsetY = 0f
            }
        }
    }

    val bgPalette = listOf(
        0xFF0B0B0CL, 0xFFFFFFFFL, 0xFF2563EBL, 0xFF189861L,
        0xFFE08B1AL, 0xFFD63B3BL, 0xFF334155L, 0xFF5B4BDBL
    )
    val fgPalette = listOf(0xFFFFFFFFL, 0xFF0B0B0CL, 0xFFFDE68AL, 0xFFBFDBFEL)

    // Interactive Circular Crop Dialog when user picks a gallery photo
    cropSourceBitmap?.let { src ->
        AlertDialog(
            onDismissRequest = { cropSourceBitmap = null },
            title = { Text("Circular Crop & Position") },
            text = {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(196.dp)
                            .clip(CircleShape)
                            .background(Color.Black)
                            .border(2.dp, MaterialTheme.colorScheme.primary, CircleShape)
                            .pointerInput(Unit) {
                                detectDragGestures { change, drag ->
                                    change.consume()
                                    cropOffsetX = (cropOffsetX + drag.x / 180f).coerceIn(-1f, 1f)
                                    cropOffsetY = (cropOffsetY + drag.y / 180f).coerceIn(-1f, 1f)
                                }
                            }
                    ) {
                        Image(
                            bitmap = src.asImageBitmap(),
                            contentDescription = "Crop preview",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    scaleX = cropZoom
                                    scaleY = cropZoom
                                    translationX = cropOffsetX * 140f
                                    translationY = cropOffsetY * 140f
                                }
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    Text("Drag image to reposition • Zoom: ${String.format("%.1fx", cropZoom)}", style = MaterialTheme.typography.labelSmall)
                    Slider(value = cropZoom, onValueChange = { cropZoom = it }, valueRange = 1f..3.5f)
                }
            },
            confirmButton = {
                Button(onClick = {
                    val savedPath = ImageCropHelper.saveCircularCrop(context, src, cropZoom, cropOffsetX, cropOffsetY)
                    cropSourceBitmap = null
                    if (savedPath != null) {
                        scope.launch { repo.updateShortcut({ it.copy(customImagePath = savedPath) }, s) }
                    }
                }) {
                    Icon(Icons.Rounded.Check, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Use Icon")
                }
            },
            dismissButton = {
                TextButton(onClick = { cropSourceBitmap = null }) { Text("Cancel") }
            }
        )
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (onBack != null) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                }
                Text("Floating Shortcut", style = MaterialTheme.typography.headlineMedium)
            }
        }

        // Live Preview Stage
        item {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(150.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(Color(0xFFCED2D6))
            ) {
                MainShortcutCircle(settings = s)
            }
        }

        // Gallery Upload & Reset
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = {
                        pickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Rounded.AddPhotoAlternate, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Gallery Image")
                }
                if (s.customImagePath != null) {
                    OutlinedButton(
                        onClick = { scope.launch { repo.updateShortcut({ it.copy(customImagePath = null) }, s) } },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Clear custom image")
                    }
                }
            }
            Text(
                "Supports PNG, JPG & WebP with circular crop, zoom, and drag positioning.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 6.dp)
            )
        }

        // Built-in Icon Collection
        item {
            Text("Built-in Icons", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(IconCatalog.builtinShortcutIcons, key = { it.first }) { (key, icon) ->
                    val selected = s.customImagePath == null && s.iconKey == key
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(50.dp)
                            .clip(CircleShape)
                            .background(if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant)
                            .clickable {
                                scope.launch {
                                    repo.updateShortcut({ it.copy(iconKey = key, customImagePath = null) }, s)
                                }
                            }
                    ) {
                        Icon(
                            icon,
                            contentDescription = key,
                            tint = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        // Colors & Styling Card
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(20.dp))
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(16.dp)) {
                    Text("Background Color", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        bgPalette.forEach { argb ->
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(Color(argb.toInt()))
                                    .border(
                                        width = if (s.bgColorArgb == argb) 2.5.dp else 1.dp,
                                        color = if (s.bgColorArgb == argb) MaterialTheme.colorScheme.primary else Color.Gray.copy(alpha = 0.4f),
                                        shape = CircleShape
                                    )
                                    .clickable { scope.launch { repo.updateShortcut({ it.copy(bgColorArgb = argb) }, s) } }
                            )
                        }
                    }

                    Text("Icon Color", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        fgPalette.forEach { argb ->
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(Color(argb.toInt()))
                                    .border(
                                        width = if (s.iconColorArgb == argb) 2.5.dp else 1.dp,
                                        color = if (s.iconColorArgb == argb) MaterialTheme.colorScheme.primary else Color.Gray.copy(alpha = 0.4f),
                                        shape = CircleShape
                                    )
                                    .clickable { scope.launch { repo.updateShortcut({ it.copy(iconColorArgb = argb) }, s) } }
                            )
                        }
                    }

                    LabeledSlider("Shortcut Size", "${s.sizeDp.roundToInt()} dp", s.sizeDp, 44f..80f) { v ->
                        scope.launch { repo.updateShortcut({ it.copy(sizeDp = v) }, s) }
                    }
                    LabeledSlider("Opacity", "${(s.opacity * 100).roundToInt()}%", s.opacity, 0.4f..1.0f) { v ->
                        scope.launch { repo.updateShortcut({ it.copy(opacity = v) }, s) }
                    }
                    LabeledSlider("Border Width", "${String.format("%.1f", s.borderWidthDp)} dp", s.borderWidthDp, 0f..4f) { v ->
                        scope.launch { repo.updateShortcut({ it.copy(borderWidthDp = v) }, s) }
                    }

                    ToggleRow("Drop Shadow", s.shadowEnabled) { v ->
                        scope.launch { repo.updateShortcut({ it.copy(shadowEnabled = v) }, s) }
                    }
                    ToggleRow("Vibration Feedback", s.vibrationEnabled) { v ->
                        scope.launch { repo.updateShortcut({ it.copy(vibrationEnabled = v) }, s) }
                    }
                    ToggleRow("Snap to Screen Edge", s.snapToEdge) { v ->
                        scope.launch { repo.updateShortcut({ it.copy(snapToEdge = v) }, s) }
                    }
                }
            }
        }
    }
}

@Composable
fun LabeledSlider(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit
) {
    Column {
        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            Text(label, style = MaterialTheme.typography.bodyMedium)
            Text(valueText, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Slider(value = value, onValueChange = onChange, valueRange = range)
    }
}

@Composable
fun ToggleRow(
    title: String,
    checked: Boolean,
    subtitle: String? = null,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.bodyMedium)
            if (subtitle != null) {
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
