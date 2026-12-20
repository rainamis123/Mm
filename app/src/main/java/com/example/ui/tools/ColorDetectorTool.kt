package com.example.ui.tools

import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.ImageFormat
import android.graphics.Rect
import android.graphics.YuvImage
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Screenshot
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.model.ToolboxPreferences
import com.example.ui.theme.JetBrainsMono
import com.example.util.ColorUtils
import com.example.util.MediaStoreHelper
import com.example.util.PermissionsHelper
import java.io.ByteArrayOutputStream
import java.util.concurrent.Executors

@Composable
fun ColorDetectorTool(
    prefs: ToolboxPreferences,
    startInCameraMode: Boolean = prefs.colorDefaultCamera,
    onRequestScreenPick: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var cameraMode by remember(startInCameraMode) { mutableStateOf(startInCameraMode) }
    var sampledArgb by remember { mutableIntStateOf(Color.DKGRAY) }
    var status by remember { mutableStateOf<String?>(null) }
    val hasCam = PermissionsHelper.hasCamera(context)
    val readout = remember(sampledArgb) { ColorUtils.analyze(sampledArgb) }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            FilterChip(
                selected = !cameraMode,
                onClick = { cameraMode = false },
                leadingIcon = { Icon(Icons.Rounded.Screenshot, null, modifier = Modifier.size(16.dp)) },
                label = { Text("Screen Mode") },
                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
            )
            FilterChip(
                selected = cameraMode,
                onClick = { cameraMode = true },
                leadingIcon = { Icon(Icons.Rounded.PhotoCamera, null, modifier = Modifier.size(16.dp)) },
                label = { Text("Camera Mode") },
                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
            )
        }

        if (!cameraMode) {
            Text(
                "Captures the current screen and opens a magnifying crosshair loupe to read exact HEX, RGB, and HSL values.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Button(
                onClick = onRequestScreenPick,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            ) {
                Icon(Icons.Rounded.Screenshot, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Open Screen Color Loupe")
            }
        } else {
            if (!hasCam) {
                Text(
                    "Camera permission is required for live real-world color detection.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Button(
                    onClick = { PermissionsHelper.openAppDetailsSettings(context) },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) { Text("Grant Camera Permission") }
            } else {
                val previewView = remember { PreviewView(context) }
                val analyzerExec = remember { Executors.newSingleThreadExecutor() }

                DisposableEffect(lifecycleOwner, cameraMode) {
                    val providerFuture = ProcessCameraProvider.getInstance(context)
                    var cameraProvider: ProcessCameraProvider? = null
                    providerFuture.addListener({
                        runCatching {
                            cameraProvider = providerFuture.get()
                            val preview = Preview.Builder().build().also {
                                it.surfaceProvider = previewView.surfaceProvider
                            }
                            val analysis = ImageAnalysis.Builder()
                                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                                .build()
                                .also { ia ->
                                    ia.setAnalyzer(analyzerExec) { proxy ->
                                        runCatching {
                                            val bmp = proxy.toBitmapCenterColor()
                                            if (bmp != null) sampledArgb = bmp
                                        }
                                        proxy.close()
                                    }
                                }
                            cameraProvider?.unbindAll()
                            cameraProvider?.bindToLifecycle(
                                lifecycleOwner,
                                CameraSelector.DEFAULT_BACK_CAMERA,
                                preview,
                                analysis
                            )
                        }
                    }, ContextCompat.getMainExecutor(context))
                    onDispose {
                        runCatching { cameraProvider?.unbindAll() }
                        analyzerExec.shutdown()
                    }
                }

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(190.dp)
                        .clip(RoundedCornerShape(16.dp))
                ) {
                    AndroidView(factory = { previewView }, modifier = Modifier.fillMaxSize())
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .border(2.dp, androidx.compose.ui.graphics.Color.White, CircleShape)
                    )
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(androidx.compose.ui.graphics.Color.White)
                    )
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(10.dp)) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(androidx.compose.ui.graphics.Color(readout.argb))
                                .border(1.5.dp, MaterialTheme.colorScheme.outline, CircleShape)
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(readout.hex, style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMono))
                            Text(readout.rgb, style = MaterialTheme.typography.labelSmall)
                            if (prefs.colorShowHsl) Text(readout.hsl, style = MaterialTheme.typography.labelSmall)
                        }
                        IconButton(onClick = {
                            MediaStoreHelper.copyText(context, readout.hex, "HEX Color")
                            status = "Copied ${readout.hex}"
                        }) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy HEX")
                        }
                    }
                }
            }
        }
        status?.let { Text(it, style = MaterialTheme.typography.labelSmall) }
    }
}

private fun androidx.camera.core.ImageProxy.toBitmapCenterColor(): Int? {
    val bmp: Bitmap = runCatching { toBitmap() }.getOrNull() ?: return null
    val cx = bmp.width / 2
    val cy = bmp.height / 2
    var rSum = 0; var gSum = 0; var bSum = 0; var cnt = 0
    for (dx in -2..2) {
        for (dy in -2..2) {
            val x = (cx + dx).coerceIn(0, bmp.width - 1)
            val y = (cy + dy).coerceIn(0, bmp.height - 1)
            val p = bmp.getPixel(x, y)
            rSum += Color.red(p); gSum += Color.green(p); bSum += Color.blue(p); cnt++
        }
    }
    bmp.recycle()
    return if (cnt > 0) Color.rgb(rSum / cnt, gSum / cnt, bSum / cnt) else null
}
