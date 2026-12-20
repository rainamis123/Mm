package com.example.ui.floating

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.ui.theme.JetBrainsMono
import com.example.util.ColorUtils
import com.example.util.MediaStoreHelper

/**
 * Full-screen magnified color loupe sampling exact HEX, RGB, and HSL values from a captured screenshot.
 */
@Composable
fun ScreenColorLoupeOverlay(
    bitmap: Bitmap,
    showHsl: Boolean = true,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    var viewSize by remember { mutableStateOf(IntSize(1, 1)) }
    var normX by remember { mutableFloatStateOf(0.5f) }
    var normY by remember { mutableFloatStateOf(0.45f) }
    var copiedMsg by remember { mutableStateOf<String?>(null) }

    val pxX = (normX * bitmap.width).toInt().coerceIn(0, bitmap.width - 1)
    val pxY = (normY * bitmap.height).toInt().coerceIn(0, bitmap.height - 1)
    val readout = remember(pxX, pxY, bitmap) {
        ColorUtils.analyze(bitmap.getPixel(pxX, pxY))
    }

    // Small 15x15 magnified patch around sampled pixel
    val patchBitmap = remember(pxX, pxY, bitmap) {
        val radius = 7
        val left = (pxX - radius).coerceIn(0, (bitmap.width - 15).coerceAtLeast(0))
        val top = (pxY - radius).coerceIn(0, (bitmap.height - 15).coerceAtLeast(0))
        val w = minOf(15, bitmap.width - left)
        val h = minOf(15, bitmap.height - top)
        Bitmap.createBitmap(bitmap, left, top, w, h)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .onSizeChanged { viewSize = it }
            .pointerInput(Unit) {
                detectTapGestures { pos ->
                    normX = (pos.x / viewSize.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                    normY = (pos.y / viewSize.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                }
            }
            .pointerInput(Unit) {
                detectDragGestures { change, _ ->
                    change.consume()
                    normX = (change.position.x / viewSize.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                    normY = (change.position.y / viewSize.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                }
            }
    ) {
        Image(
            bitmap = bitmap.asImageBitmap(),
            contentDescription = "Screen capture for color sampling",
            contentScale = ContentScale.FillBounds,
            modifier = Modifier.fillMaxSize()
        )

        // Crosshair ring
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = normX * size.width
            val cy = normY * size.height
            drawCircle(Color.Black.copy(alpha = 0.5f), 22.dp.toPx(), Offset(cx, cy), style = Stroke(3.dp.toPx()))
            drawCircle(Color.White, 22.dp.toPx(), Offset(cx, cy), style = Stroke(2.dp.toPx()))
            drawCircle(Color(readout.argb), 12.dp.toPx(), Offset(cx, cy))
            drawLine(Color.White, Offset(cx - 28.dp.toPx(), cy), Offset(cx - 14.dp.toPx(), cy), 2.dp.toPx())
            drawLine(Color.White, Offset(cx + 14.dp.toPx(), cy), Offset(cx + 28.dp.toPx(), cy), 2.dp.toPx())
            drawLine(Color.White, Offset(cx, cy - 28.dp.toPx()), Offset(cx, cy - 14.dp.toPx()), 2.dp.toPx())
            drawLine(Color.White, Offset(cx, cy + 14.dp.toPx()), Offset(cx, cy + 28.dp.toPx()), 2.dp.toPx())
        }

        // Bottom readout bar with magnified preview
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = Color(0xF2141417),
            shadowElevation = 12.dp,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(16.dp)
                .fillMaxWidth()
                .widthIn(max = 460.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(14.dp)
            ) {
                // Magnified Loupe Circle
                Box(
                    modifier = Modifier
                        .size(60.dp)
                        .clip(CircleShape)
                        .border(2.dp, Color.White, CircleShape)
                ) {
                    Image(
                        bitmap = patchBitmap.asImageBitmap(),
                        contentDescription = "Magnified pixels",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(10.dp)
                            .border(1.5.dp, Color.White, RoundedCornerShape(2.dp))
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = readout.hex,
                        color = Color.White,
                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMono)
                    )
                    Text(
                        text = readout.rgb,
                        color = Color.White.copy(alpha = 0.78f),
                        style = MaterialTheme.typography.labelSmall
                    )
                    if (showHsl) {
                        Text(
                            text = readout.hsl,
                            color = Color.White.copy(alpha = 0.65f),
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                    copiedMsg?.let {
                        Text(it, color = Color(0xFF4ADE80), style = MaterialTheme.typography.labelMedium)
                    }
                }
                IconButton(
                    onClick = {
                        MediaStoreHelper.copyText(context, readout.hex, "HEX Color")
                        copiedMsg = "Copied ${readout.hex}"
                    }
                ) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy HEX", tint = Color.White)
                }
                IconButton(onClick = onClose) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close color picker", tint = Color.White)
                }
            }
        }
    }
}
