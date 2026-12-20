package com.example.ui.floating

import android.graphics.Bitmap
import android.graphics.RectF
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.ui.theme.JetBrainsMono
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Transparent live overlay drawn directly OVER the user's current running application.
 * Lets the user drag to select, resize via corner handles, reposition the crop rectangle,
 * and tap Capture, Cancel, or Close (X) — without redirecting to another screen.
 */
@Composable
fun DirectSelectionCropOverlay(
    onCapture: (normalizedRect: RectF) -> Unit,
    onCancel: () -> Unit
) {
    var viewSize by remember { mutableStateOf(IntSize(1, 1)) }
    var left by remember { mutableFloatStateOf(0.14f) }
    var top by remember { mutableFloatStateOf(0.28f) }
    var right by remember { mutableFloatStateOf(0.86f) }
    var bottom by remember { mutableFloatStateOf(0.58f) }
    var activeHandle by remember { mutableStateOf<String?>(null) }

    val widthPx = ((right - left) * viewSize.width).roundToInt().coerceAtLeast(1)
    val heightPx = ((bottom - top) * viewSize.height).roundToInt().coerceAtLeast(1)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onSizeChanged { viewSize = it }
    ) {
        // Transparent overlay dimming ONLY outside the live crop rectangle
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                .pointerInput(viewSize) {
                    detectDragGestures(
                        onDragStart = { pos ->
                            val w = viewSize.width.toFloat().coerceAtLeast(1f)
                            val h = viewSize.height.toFloat().coerceAtLeast(1f)
                            val lx = left * w
                            val rx = right * w
                            val ty = top * h
                            val by = bottom * h
                            val hitR = 40.dp.toPx()

                            activeHandle = when {
                                abs(pos.x - lx) < hitR && abs(pos.y - ty) < hitR -> "TL"
                                abs(pos.x - rx) < hitR && abs(pos.y - ty) < hitR -> "TR"
                                abs(pos.x - lx) < hitR && abs(pos.y - by) < hitR -> "BL"
                                abs(pos.x - rx) < hitR && abs(pos.y - by) < hitR -> "BR"
                                pos.x in lx..rx && pos.y in ty..by -> "MOVE"
                                else -> "NEW"
                            }
                            if (activeHandle == "NEW") {
                                val nx = (pos.x / w).coerceIn(0f, 1f)
                                val ny = (pos.y / h).coerceIn(0f, 1f)
                                left = nx
                                right = (nx + 0.05f).coerceAtMost(1f)
                                top = ny
                                bottom = (ny + 0.05f).coerceAtMost(1f)
                                activeHandle = "BR"
                            }
                        },
                        onDragEnd = { activeHandle = null },
                        onDragCancel = { activeHandle = null },
                        onDrag = { change, drag ->
                            change.consume()
                            val w = viewSize.width.toFloat().coerceAtLeast(1f)
                            val h = viewSize.height.toFloat().coerceAtLeast(1f)
                            val dx = drag.x / w
                            val dy = drag.y / h
                            val minSize = 0.06f

                            when (activeHandle) {
                                "TL" -> {
                                    left = (left + dx).coerceIn(0f, right - minSize)
                                    top = (top + dy).coerceIn(0f, bottom - minSize)
                                }
                                "TR" -> {
                                    right = (right + dx).coerceIn(left + minSize, 1f)
                                    top = (top + dy).coerceIn(0f, bottom - minSize)
                                }
                                "BL" -> {
                                    left = (left + dx).coerceIn(0f, right - minSize)
                                    bottom = (bottom + dy).coerceIn(top + minSize, 1f)
                                }
                                "BR" -> {
                                    right = (right + dx).coerceIn(left + minSize, 1f)
                                    bottom = (bottom + dy).coerceIn(top + minSize, 1f)
                                }
                                "MOVE" -> {
                                    val boxW = right - left
                                    val boxH = bottom - top
                                    val nl = (left + dx).coerceIn(0f, 1f - boxW)
                                    val nt = (top + dy).coerceIn(0f, 1f - boxH)
                                    left = nl; right = nl + boxW
                                    top = nt; bottom = nt + boxH
                                }
                            }
                        }
                    )
                }
        ) {
            drawRect(color = Color.Black.copy(alpha = 0.42f))
            val rect = Rect(
                left = left * size.width,
                top = top * size.height,
                right = right * size.width,
                bottom = bottom * size.height
            )
            // Crystal-clear cutout revealing the EXACT live screen beneath
            drawRect(
                color = Color.Transparent,
                topLeft = rect.topLeft,
                size = Size(rect.width, rect.height),
                blendMode = BlendMode.Clear
            )
            // Crisp white frame
            drawRect(
                color = Color.White,
                topLeft = rect.topLeft,
                size = Size(rect.width, rect.height),
                style = Stroke(width = 2.dp.toPx())
            )
            // Subtle rule-of-thirds grid
            val tw = rect.width / 3f
            val th = rect.height / 3f
            for (i in 1..2) {
                drawLine(Color.White.copy(alpha = 0.28f), Offset(rect.left + tw * i, rect.top), Offset(rect.left + tw * i, rect.bottom), 1.dp.toPx())
                drawLine(Color.White.copy(alpha = 0.28f), Offset(rect.left, rect.top + th * i), Offset(rect.right, rect.top + th * i), 1.dp.toPx())
            }
            // Corner drag handles
            val r = 9.dp.toPx()
            listOf(
                Offset(rect.left, rect.top),
                Offset(rect.right, rect.top),
                Offset(rect.left, rect.bottom),
                Offset(rect.right, rect.bottom)
            ).forEach { corner ->
                drawCircle(color = Color.White, radius = r, center = corner)
                drawCircle(color = Color(0xFF111113), radius = r * 0.45f, center = corner)
            }
        }

        // Top Bar: Size readout + Close (X)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 14.dp)
        ) {
            Surface(shape = RoundedCornerShape(20.dp), color = Color(0xD9111113)) {
                Text(
                    text = "Drag to crop • ${widthPx}×${heightPx} px",
                    color = Color.White,
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono),
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                )
            }
            IconButton(
                onClick = onCancel,
                modifier = Modifier
                    .background(Color(0xD9111113), CircleShape)
            ) {
                Icon(Icons.Rounded.Close, contentDescription = "Close selection overlay", tint = Color.White)
            }
        }

        // Bottom Controls: Cancel + Capture
        Surface(
            shape = RoundedCornerShape(30.dp),
            color = Color(0xEE111113),
            shadowElevation = 12.dp,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 26.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                TextButton(
                    onClick = onCancel,
                    colors = ButtonDefaults.textButtonColors(contentColor = Color.White),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Cancel")
                }
                Button(
                    onClick = {
                        onCapture(
                            RectF(
                                min(left, right).coerceIn(0f, 1f),
                                min(top, bottom).coerceIn(0f, 1f),
                                max(left, right).coerceIn(0f, 1f),
                                max(top, bottom).coerceIn(0f, 1f)
                            )
                        )
                    },
                    shape = RoundedCornerShape(24.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.White,
                        contentColor = Color(0xFF111113)
                    ),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Rounded.Crop, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Capture")
                }
            }
        }
    }
}

/**
 * Small floating preview card appearing over the user's current screen immediately
 * after Selection Screenshot capture with Save, Share, Retake, and Close (X).
 */
@Composable
fun FloatingScreenshotPreviewCard(
    bitmap: Bitmap,
    savedAlready: Boolean,
    statusText: String?,
    onSave: () -> Unit,
    onShare: () -> Unit,
    onRetake: () -> Unit,
    onClose: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.98f),
        contentColor = MaterialTheme.colorScheme.onSurface,
        shadowElevation = 18.dp,
        modifier = Modifier
            .widthIn(min = 280.dp, max = 330.dp)
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(24.dp))
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Selection Preview", style = MaterialTheme.typography.titleMedium)
                IconButton(onClick = onClose) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close preview")
                }
            }

            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = "Cropped screenshot preview",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 100.dp, max = 210.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color.Black.copy(alpha = 0.08f))
            )

            statusText?.let {
                Text(it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = onSave,
                    enabled = !savedAlready,
                    contentPadding = PaddingValues(horizontal = 8.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                ) {
                    Icon(if (savedAlready) Icons.Rounded.Check else Icons.Rounded.SaveAlt, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (savedAlready) "Saved" else "Save", maxLines = 1)
                }
                OutlinedButton(
                    onClick = onShare,
                    contentPadding = PaddingValues(horizontal = 8.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Rounded.Share, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Share", maxLines = 1)
                }
                OutlinedButton(
                    onClick = onRetake,
                    contentPadding = PaddingValues(horizontal = 8.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Rounded.Refresh, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Retake", maxLines = 1)
                }
            }
        }
    }
}
