package com.example.ui.floating

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import android.graphics.Bitmap
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * Full-screen interactive rectangular region selector with corner drag handles
 * used for both Selection Screenshot and Screen Text OCR / Translate capture.
 */
@Composable
fun RegionCropOverlay(
    bitmap: Bitmap,
    confirmLabel: String = "Capture",
    onConfirm: (Bitmap) -> Unit,
    onCancel: () -> Unit
) {
    var viewSize by remember { mutableStateOf(IntSize(1, 1)) }
    // Normalized crop box [0f..1f]
    var left by remember { mutableFloatStateOf(0.12f) }
    var top by remember { mutableFloatStateOf(0.28f) }
    var right by remember { mutableFloatStateOf(0.88f) }
    var bottom by remember { mutableFloatStateOf(0.58f) }
    var activeHandle by remember { mutableStateOf<String?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .onSizeChanged { viewSize = it }
    ) {
        Image(
            bitmap = bitmap.asImageBitmap(),
            contentDescription = "Captured screen preview for cropping",
            contentScale = ContentScale.FillBounds,
            modifier = Modifier.fillMaxSize()
        )

        // Dim outside selection + draggable handles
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
                            val hitRadius = 42.dp.toPx()

                            activeHandle = when {
                                abs(pos.x - lx) < hitRadius && abs(pos.y - ty) < hitRadius -> "TL"
                                abs(pos.x - rx) < hitRadius && abs(pos.y - ty) < hitRadius -> "TR"
                                abs(pos.x - lx) < hitRadius && abs(pos.y - by) < hitRadius -> "BL"
                                abs(pos.x - rx) < hitRadius && abs(pos.y - by) < hitRadius -> "BR"
                                pos.x in lx..rx && pos.y in ty..by -> "MOVE"
                                else -> "NEW"
                            }
                            if (activeHandle == "NEW") {
                                val nx = (pos.x / w).coerceIn(0f, 1f)
                                val ny = (pos.y / h).coerceIn(0f, 1f)
                                left = nx; right = (nx + 0.04f).coerceAtMost(1f)
                                top = ny; bottom = (ny + 0.04f).coerceAtMost(1f)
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
                                    val newL = (left + dx).coerceIn(0f, 1f - boxW)
                                    val newT = (top + dy).coerceIn(0f, 1f - boxH)
                                    left = newL; right = newL + boxW
                                    top = newT; bottom = newT + boxH
                                }
                            }
                        }
                    )
                }
        ) {
            drawRect(color = Color.Black.copy(alpha = 0.56f))
            val rect = Rect(
                left = left * size.width,
                top = top * size.height,
                right = right * size.width,
                bottom = bottom * size.height
            )
            // Clear cutout
            drawRect(
                color = Color.Transparent,
                topLeft = rect.topLeft,
                size = Size(rect.width, rect.height),
                blendMode = BlendMode.Clear
            )
            // Crisp white border
            drawRect(
                color = Color.White,
                topLeft = rect.topLeft,
                size = Size(rect.width, rect.height),
                style = Stroke(width = 2.dp.toPx())
            )
            // Rule of thirds subtle lines
            val thirdW = rect.width / 3f
            val thirdH = rect.height / 3f
            for (i in 1..2) {
                drawLine(
                    Color.White.copy(alpha = 0.25f),
                    Offset(rect.left + thirdW * i, rect.top),
                    Offset(rect.left + thirdW * i, rect.bottom),
                    1.dp.toPx()
                )
                drawLine(
                    Color.White.copy(alpha = 0.25f),
                    Offset(rect.left, rect.top + thirdH * i),
                    Offset(rect.right, rect.top + thirdH * i),
                    1.dp.toPx()
                )
            }
            // Corner handles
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

        // Action Pill at Bottom
        Surface(
            shape = RoundedCornerShape(32.dp),
            color = Color(0xF0111113),
            shadowElevation = 10.dp,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 24.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                IconButton(
                    onClick = onCancel,
                    modifier = Modifier.background(Color.White.copy(alpha = 0.12f), CircleShape)
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Cancel crop", tint = Color.White)
                }
                Button(
                    onClick = {
                        val pxL = (min(left, right) * bitmap.width).toInt().coerceIn(0, bitmap.width - 1)
                        val pxT = (min(top, bottom) * bitmap.height).toInt().coerceIn(0, bitmap.height - 1)
                        val pxR = (max(left, right) * bitmap.width).toInt().coerceIn(pxL + 1, bitmap.width)
                        val pxB = (max(top, bottom) * bitmap.height).toInt().coerceIn(pxT + 1, bitmap.height)
                        val cropped = Bitmap.createBitmap(bitmap, pxL, pxT, pxR - pxL, pxB - pxT)
                        onConfirm(cropped)
                    },
                    shape = RoundedCornerShape(24.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.White,
                        contentColor = Color(0xFF111113)
                    ),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(confirmLabel)
                }
            }
        }

        // Top hint chip
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = Color(0xCC111113),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 16.dp)
        ) {
            Text(
                text = "Drag handles to select region",
                color = Color.White,
                style = MaterialTheme.typography.labelMedium,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )
        }
    }
}
