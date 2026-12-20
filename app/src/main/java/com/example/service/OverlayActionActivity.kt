package com.example.service

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.media.projection.MediaProjectionManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.example.ToolboxApp
import com.example.data.db.ScreenshotHistoryItem
import com.example.data.model.ToolId
import com.example.ui.floating.FloatingToolPopupShell
import com.example.ui.floating.RegionCropOverlay
import com.example.ui.floating.ScreenColorLoupeOverlay
import com.example.ui.theme.FloatingToolboxTheme
import com.example.ui.tools.ColorDetectorTool
import com.example.ui.tools.MusicSearchTool
import com.example.ui.tools.QrScannerTool
import com.example.ui.tools.ScreenshotPreviewTool
import com.example.ui.tools.SpeedMeterTool
import com.example.ui.tools.TextSelectionTranslateTool
import com.example.util.MediaStoreHelper
import com.example.util.PermissionsHelper
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Translucent bridge Activity launched strictly from the floating menu when Android 14+ requires
 * an Activity foreground context for MediaProjection consent, runtime permissions, CameraX,
 * Microphone, Location, or full-screen region cropping/loupe overlays.
 */
class OverlayActionActivity : ComponentActivity() {

    private var activeMode by mutableStateOf<String?>(null)
    private var capturedBitmap by mutableStateOf<Bitmap?>(null)
    private var extractedOcrText by mutableStateOf<String?>(null)
    private var statusMessage by mutableStateOf<String?>(null)
    private var savedUri by mutableStateOf<String?>(null)

    private val projectionLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK && result.data != null) {
            ScreenCaptureService.start(this, result.resultCode, result.data!!)
            if (activeMode == MODE_CONSENT_ONLY) {
                finish()
            } else {
                statusMessage = "Capturing screen…"
                observeCaptureResult()
            }
        } else {
            ToolboxApp.instance.nightModeManager.setTemporarilyHidden(false)
            if (activeMode == MODE_CONSENT_ONLY) {
                CaptureBridge.setCaptureError("Screen capture cancelled")
            } else {
                CaptureBridge.postToast("Screen capture cancelled")
            }
            finish()
        }
    }

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { granted ->
        val allGranted = granted.values.all { it }
        if (!allGranted) {
            statusMessage = "Permission required for this tool. You can grant it in App Settings."
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        activeMode = intent.getStringExtra(EXTRA_MODE)

        handleInitialMode(activeMode)

        setContent {
            val prefs by ToolboxApp.instance.preferences.preferencesFlow.collectAsStateWithLifecycle(
                initialValue = com.example.data.model.ToolboxPreferences()
            )
            FloatingToolboxTheme(themeMode = prefs.themeMode) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            when {
                                activeMode == MODE_CONSENT_ONLY -> Color.Transparent
                                activeMode in listOf(MODE_REGION_CROP, MODE_COLOR_LOUPE) -> Color.Black
                                else -> Color.Black.copy(alpha = 0.42f)
                            }
                        )
                ) {
                    val bmp = capturedBitmap
                    when {
                        activeMode == MODE_REGION_CROP && bmp != null -> {
                            val purpose = CaptureBridge.pendingPurpose.collectAsStateWithLifecycle().value
                            val isOcr = purpose == CaptureBridge.CapturePurpose.TEXT_OCR ||
                                purpose == CaptureBridge.CapturePurpose.TEXT_TRANSLATE_OCR
                            RegionCropOverlay(
                                bitmap = bmp,
                                confirmLabel = if (isOcr) "Extract Text" else "Save Crop",
                                onConfirm = { cropped ->
                                    if (isOcr) {
                                        runOcrOnBitmap(cropped, translateAfter = purpose == CaptureBridge.CapturePurpose.TEXT_TRANSLATE_OCR)
                                    } else {
                                        saveCapturedBitmap(cropped, isSelection = true, format = prefs.captureFormat)
                                    }
                                },
                                onCancel = { finishWithCleanup() }
                            )
                        }
                        activeMode == MODE_COLOR_LOUPE && bmp != null -> {
                            ScreenColorLoupeOverlay(
                                bitmap = bmp,
                                showHsl = prefs.colorShowHsl,
                                onClose = { finishWithCleanup() }
                            )
                        }
                        activeMode == MODE_SCREENSHOT_PREVIEW && savedUri != null -> {
                            FloatingToolPopupShell(
                                toolId = ToolId.FULL_SCREENSHOT,
                                onClose = { finishWithCleanup() }
                            ) {
                                ScreenshotPreviewTool(
                                    uriString = savedUri!!,
                                    onDeleted = { finishWithCleanup() }
                                )
                            }
                        }
                        activeMode == MODE_OCR_RESULT -> {
                            val isTranslate = intent.getBooleanExtra(EXTRA_TRANSLATE_MODE, false)
                            FloatingToolPopupShell(
                                toolId = if (isTranslate) ToolId.TEXT_TRANSLATE else ToolId.TEXT_SELECT_COPY,
                                onClose = { finishWithCleanup() }
                            ) {
                                TextSelectionTranslateTool(
                                    prefs = prefs,
                                    initialText = extractedOcrText.orEmpty(),
                                    startInTranslateMode = isTranslate,
                                    onRequestScreenOcr = {
                                        startScreenCapture(
                                            if (isTranslate) CaptureBridge.CapturePurpose.TEXT_TRANSLATE_OCR
                                            else CaptureBridge.CapturePurpose.TEXT_OCR
                                        )
                                    }
                                )
                            }
                        }
                        activeMode == MODE_QR -> {
                            FloatingToolPopupShell(
                                toolId = ToolId.QR_SCANNER,
                                onClose = { finishWithCleanup() }
                            ) {
                                QrScannerTool(prefs = prefs)
                            }
                        }
                        activeMode == MODE_CAMERA_COLOR -> {
                            FloatingToolPopupShell(
                                toolId = ToolId.COLOR_DETECTOR,
                                onClose = { finishWithCleanup() }
                            ) {
                                ColorDetectorTool(
                                    prefs = prefs,
                                    startInCameraMode = true,
                                    onRequestScreenPick = {
                                        startScreenCapture(CaptureBridge.CapturePurpose.COLOR_PICKER)
                                    }
                                )
                            }
                        }
                        activeMode == MODE_MUSIC -> {
                            FloatingToolPopupShell(
                                toolId = ToolId.MUSIC_SEARCH,
                                onClose = { finishWithCleanup() }
                            ) {
                                MusicSearchTool(prefs = prefs)
                            }
                        }
                        activeMode == MODE_SPEED -> {
                            FloatingToolPopupShell(
                                toolId = ToolId.SPEED_METER,
                                onClose = { finishWithCleanup() }
                            ) {
                                SpeedMeterTool(prefs = prefs)
                            }
                        }
                        statusMessage != null -> {
                            Surface(
                                shape = MaterialTheme.shapes.large,
                                color = MaterialTheme.colorScheme.surface,
                                shadowElevation = 12.dp,
                                modifier = Modifier.padding(24.dp)
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.padding(24.dp)
                                ) {
                                    CircularProgressIndicator(modifier = Modifier.size(32.dp))
                                    Spacer(Modifier.height(14.dp))
                                    Text(statusMessage!!, style = MaterialTheme.typography.bodyMedium)
                                    Spacer(Modifier.height(12.dp))
                                    TextButton(onClick = { finishWithCleanup() }) { Text("Cancel") }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    private fun handleInitialMode(mode: String?) {
        when (mode) {
            MODE_CONSENT_ONLY -> {
                statusMessage = null
                launchMediaProjectionPrompt()
            }
            MODE_CAPTURE_FULL -> startScreenCapture(CaptureBridge.CapturePurpose.FULL_SCREENSHOT)
            MODE_CAPTURE_SELECT -> startScreenCapture(CaptureBridge.CapturePurpose.SELECTION_SCREENSHOT)
            MODE_CAPTURE_OCR -> startScreenCapture(CaptureBridge.CapturePurpose.TEXT_OCR)
            MODE_CAPTURE_TRANSLATE -> startScreenCapture(CaptureBridge.CapturePurpose.TEXT_TRANSLATE_OCR)
            MODE_CAPTURE_COLOR -> startScreenCapture(CaptureBridge.CapturePurpose.COLOR_PICKER)
            MODE_QR, MODE_CAMERA_COLOR -> {
                if (!PermissionsHelper.hasCamera(this)) {
                    permissionLauncher.launch(arrayOf(android.Manifest.permission.CAMERA))
                }
            }
            MODE_MUSIC -> {
                if (!PermissionsHelper.hasMicrophone(this)) {
                    permissionLauncher.launch(arrayOf(android.Manifest.permission.RECORD_AUDIO))
                }
            }
            MODE_SPEED -> {
                if (!PermissionsHelper.hasLocation(this)) {
                    permissionLauncher.launch(
                        arrayOf(
                            android.Manifest.permission.ACCESS_FINE_LOCATION,
                            android.Manifest.permission.ACCESS_COARSE_LOCATION
                        )
                    )
                }
            }
        }
    }

    private fun startScreenCapture(purpose: CaptureBridge.CapturePurpose) {
        CaptureBridge.setPendingCapture(purpose)
        CaptureBridge.clearCapturedBitmap()
        statusMessage = "Preparing screen capture…"

        lifecycleScope.launch {
            val prefs = ToolboxApp.instance.preferences.preferencesFlow.first()
            if (prefs.captureHideNightMode) {
                ToolboxApp.instance.nightModeManager.setTemporarilyHidden(true)
            }
            val a11y = ToolboxAccessibilityService.instance
            if (a11y != null && android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) {
                a11y.captureScreenBitmap { bmp ->
                    runOnUiThread {
                        ToolboxApp.instance.nightModeManager.setTemporarilyHidden(false)
                        if (bmp != null) {
                            routeCapturedBitmap(bmp, prefs.captureFormat)
                        } else {
                            // Fallback to MediaProjection if Accessibility capture fails (e.g. rate limit)
                            launchMediaProjectionPrompt()
                        }
                    }
                }
            } else {
                launchMediaProjectionPrompt()
            }
        }
    }

    private fun launchMediaProjectionPrompt() {
        val mpm = getSystemService(MediaProjectionManager::class.java)
        projectionLauncher.launch(mpm.createScreenCaptureIntent())
    }

    private fun observeCaptureResult() {
        lifecycleScope.launch {
            CaptureBridge.lastCapturedBitmap.collect { bmp ->
                if (bmp != null) {
                    val prefs = ToolboxApp.instance.preferences.preferencesFlow.first()
                    CaptureBridge.clearCapturedBitmap()
                    routeCapturedBitmap(bmp, prefs.captureFormat)
                }
            }
        }
        lifecycleScope.launch {
            CaptureBridge.captureError.collect { err ->
                if (err != null) {
                    CaptureBridge.setCaptureError(null)
                    CaptureBridge.postToast(err)
                    finishWithCleanup()
                }
            }
        }
    }

    private fun routeCapturedBitmap(bitmap: Bitmap, format: String) {
        statusMessage = null
        val purpose = CaptureBridge.pendingPurpose.value
        when (purpose) {
            CaptureBridge.CapturePurpose.FULL_SCREENSHOT -> saveCapturedBitmap(bitmap, false, format)
            CaptureBridge.CapturePurpose.SELECTION_SCREENSHOT,
            CaptureBridge.CapturePurpose.TEXT_OCR,
            CaptureBridge.CapturePurpose.TEXT_TRANSLATE_OCR -> {
                capturedBitmap = bitmap
                activeMode = MODE_REGION_CROP
            }
            CaptureBridge.CapturePurpose.COLOR_PICKER -> {
                capturedBitmap = bitmap
                activeMode = MODE_COLOR_LOUPE
            }
            null -> finishWithCleanup()
        }
    }

    private fun saveCapturedBitmap(bitmap: Bitmap, isSelection: Boolean, format: String) {
        val uri = MediaStoreHelper.saveScreenshot(this, bitmap, format)
        if (uri != null) {
            val uriStr = uri.toString()
            savedUri = uriStr
            CaptureBridge.setLastSavedScreenshotUri(uriStr)
            lifecycleScope.launch {
                ToolboxApp.instance.database.screenshotHistoryDao().insert(
                    ScreenshotHistoryItem(
                        uri = uriStr,
                        isSelection = isSelection,
                        width = bitmap.width,
                        height = bitmap.height
                    )
                )
            }
            CaptureBridge.postToast(if (isSelection) "Selection saved to Pictures" else "Screenshot saved to Pictures")
            activeMode = MODE_SCREENSHOT_PREVIEW
        } else {
            CaptureBridge.postToast("Could not save screenshot")
            finishWithCleanup()
        }
    }

    private fun runOcrOnBitmap(bitmap: Bitmap, translateAfter: Boolean) {
        statusMessage = "Recognizing text…"
        activeMode = null
        val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        val input = InputImage.fromBitmap(bitmap, 0)
        recognizer.process(input)
            .addOnSuccessListener { result ->
                recognizer.close()
                extractedOcrText = result.text.ifBlank { "" }
                intent.putExtra(EXTRA_TRANSLATE_MODE, translateAfter)
                statusMessage = null
                activeMode = MODE_OCR_RESULT
            }
            .addOnFailureListener { e ->
                recognizer.close()
                CaptureBridge.postToast("OCR failed: ${e.message}")
                finishWithCleanup()
            }
    }

    private fun finishWithCleanup() {
        ToolboxApp.instance.nightModeManager.setTemporarilyHidden(false)
        CaptureBridge.consumePurpose()
        capturedBitmap = null
        finish()
    }

    override fun onDestroy() {
        ToolboxApp.instance.nightModeManager.setTemporarilyHidden(false)
        super.onDestroy()
    }

    companion object {
        const val EXTRA_MODE = "extra_mode"
        const val EXTRA_TRANSLATE_MODE = "extra_translate_mode"

        const val MODE_CONSENT_ONLY = "consent_only"
        const val MODE_CAPTURE_FULL = "capture_full"
        const val MODE_CAPTURE_SELECT = "capture_select"
        const val MODE_CAPTURE_OCR = "capture_ocr"
        const val MODE_CAPTURE_TRANSLATE = "capture_translate"
        const val MODE_CAPTURE_COLOR = "capture_color"
        const val MODE_REGION_CROP = "region_crop"
        const val MODE_COLOR_LOUPE = "color_loupe"
        const val MODE_SCREENSHOT_PREVIEW = "screenshot_preview"
        const val MODE_OCR_RESULT = "ocr_result"
        const val MODE_QR = "qr_scanner"
        const val MODE_CAMERA_COLOR = "camera_color"
        const val MODE_MUSIC = "music_search"
        const val MODE_SPEED = "speed_meter"

        fun launch(context: Context, mode: String) {
            val intent = Intent(context, OverlayActionActivity::class.java).apply {
                putExtra(EXTRA_MODE, mode)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            }
            context.startActivity(intent)
        }
    }
}
