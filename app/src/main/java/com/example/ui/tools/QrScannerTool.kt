package com.example.ui.tools

import android.content.Intent
import android.media.AudioManager
import android.media.ToneGenerator
import android.net.Uri
import androidx.annotation.OptIn
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ToolboxApp
import com.example.data.db.QrHistoryItem
import com.example.data.model.ToolboxPreferences
import com.example.util.MediaStoreHelper
import com.example.util.PermissionsHelper
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import kotlinx.coroutines.launch
import java.util.concurrent.Executors

@OptIn(ExperimentalGetImage::class)
@Composable
fun QrScannerTool(prefs: ToolboxPreferences) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val dao = remember { ToolboxApp.instance.database.qrHistoryDao() }
    val history by dao.observeAll().collectAsStateWithLifecycle(initialValue = emptyList())

    val hasCam = PermissionsHelper.hasCamera(context)
    var cameraRef by remember { mutableStateOf<Camera?>(null) }
    var torchEnabled by remember { mutableStateOf(false) }
    var scannedValue by remember { mutableStateOf<String?>(null) }
    var pendingUrl by remember { mutableStateOf<String?>(null) }
    var showHistory by remember { mutableStateOf(false) }

    if (pendingUrl != null) {
        AlertDialog(
            onDismissRequest = { pendingUrl = null },
            title = { Text("Open URL?") },
            text = { Text("Do you want to open this link in your browser?\n\n$pendingUrl") },
            confirmButton = {
                TextButton(onClick = {
                    val u = pendingUrl!!
                    pendingUrl = null
                    runCatching {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(u)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    }
                }) { Text("Open") }
            },
            dismissButton = {
                TextButton(onClick = { pendingUrl = null }) { Text("Cancel") }
            }
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            FilterChip(
                selected = !showHistory,
                onClick = { showHistory = false },
                label = { Text("Scanner") },
                modifier = Modifier.heightIn(min = 48.dp)
            )
            FilterChip(
                selected = showHistory,
                onClick = { showHistory = true },
                label = { Text("History (${history.size})") },
                modifier = Modifier.heightIn(min = 48.dp)
            )
            if (hasCam && !showHistory) {
                IconButton(onClick = {
                    val next = !torchEnabled
                    torchEnabled = next
                    cameraRef?.cameraControl?.enableTorch(next)
                }) {
                    Icon(if (torchEnabled) Icons.Rounded.FlashlightOn else Icons.Rounded.FlashlightOff, contentDescription = "Toggle flash")
                }
            }
        }

        if (showHistory) {
            if (history.isEmpty()) {
                Text("No scans saved yet.", color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(16.dp))
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth().heightIn(max = 240.dp)) {
                    items(history, key = { it.id }) { item ->
                        Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(10.dp)) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.format, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(item.rawValue, style = MaterialTheme.typography.bodyMedium, maxLines = 2)
                                }
                                IconButton(onClick = { MediaStoreHelper.copyText(context, item.rawValue, "QR Scan") }) {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy scan")
                                }
                            }
                        }
                    }
                }
            }
            return@Column
        }

        if (!hasCam) {
            Text("Camera permission is required to scan QR codes and barcodes.", style = MaterialTheme.typography.bodyMedium)
            Button(
                onClick = { PermissionsHelper.openAppDetailsSettings(context) },
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            ) { Text("Grant Camera Permission") }
            return@Column
        }

        val previewView = remember { PreviewView(context) }
        val analyzerExec = remember { Executors.newSingleThreadExecutor() }

        DisposableEffect(lifecycleOwner) {
            val scanner = BarcodeScanning.getClient()
            val providerFuture = ProcessCameraProvider.getInstance(context)
            var provider: ProcessCameraProvider? = null
            var lastValue = ""
            var lastTime = 0L

            providerFuture.addListener({
                runCatching {
                    provider = providerFuture.get()
                    val preview = Preview.Builder().build().also { it.surfaceProvider = previewView.surfaceProvider }
                    val analysis = ImageAnalysis.Builder()
                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                        .build()
                        .also { ia ->
                            ia.setAnalyzer(analyzerExec) { proxy ->
                                val media = proxy.image
                                if (media != null) {
                                    val img = InputImage.fromMediaImage(media, proxy.imageInfo.rotationDegrees)
                                    scanner.process(img)
                                        .addOnSuccessListener { barcodes ->
                                            val first = barcodes.firstOrNull { !it.rawValue.isNullOrBlank() }
                                            if (first != null) {
                                                val raw = first.rawValue!!
                                                val now = System.currentTimeMillis()
                                                if (raw != lastValue || now - lastTime > 2500L) {
                                                    lastValue = raw
                                                    lastTime = now
                                                    scannedValue = raw
                                                    if (prefs.qrBeepEnabled) {
                                                        runCatching {
                                                            val tg = ToneGenerator(AudioManager.STREAM_SYSTEM, 50)
                                                            tg.startTone(ToneGenerator.TONE_PROP_ACK, 80)
                                                            tg.release()
                                                        }
                                                    }
                                                    if (prefs.qrAutoCopy) {
                                                        MediaStoreHelper.copyText(context, raw, "QR Code")
                                                    }
                                                    if (prefs.qrSaveHistory) {
                                                        val fmt = if (first.format == Barcode.FORMAT_QR_CODE) "QR Code" else "Barcode"
                                                        scope.launch { dao.insert(QrHistoryItem(rawValue = raw, format = fmt)) }
                                                    }
                                                }
                                            }
                                        }
                                        .addOnCompleteListener { proxy.close() }
                                } else proxy.close()
                            }
                        }
                    provider?.unbindAll()
                    cameraRef = provider?.bindToLifecycle(
                        lifecycleOwner,
                        CameraSelector.DEFAULT_BACK_CAMERA,
                        preview,
                        analysis
                    )
                }
            }, ContextCompat.getMainExecutor(context))

            onDispose {
                runCatching { provider?.unbindAll() }
                scanner.close()
                analyzerExec.shutdown()
            }
        }

        AndroidView(
            factory = { previewView },
            modifier = Modifier
                .fillMaxWidth()
                .height(210.dp)
                .clip(RoundedCornerShape(16.dp))
        )

        scannedValue?.let { value ->
            val isUrl = value.startsWith("http://") || value.startsWith("https://")
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text("Scanned Result", style = MaterialTheme.typography.labelSmall)
                    Text(value, style = MaterialTheme.typography.bodyMedium, maxLines = 3)
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { MediaStoreHelper.copyText(context, value, "QR Code") },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Rounded.ContentCopy, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Copy")
                        }
                        if (isUrl) {
                            OutlinedButton(
                                onClick = { pendingUrl = value },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Rounded.OpenInBrowser, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Open URL")
                            }
                        }
                    }
                }
            }
        }
    }
}
