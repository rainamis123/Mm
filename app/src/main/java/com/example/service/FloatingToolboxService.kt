package com.example.service

import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Bitmap
import android.graphics.PixelFormat
import android.graphics.RectF
import android.os.Build
import android.os.IBinder
import android.view.View
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.Gravity
import android.view.MotionEvent
import android.view.ViewConfiguration
import android.view.WindowManager
import android.widget.Toast
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.example.MainActivity
import com.example.R
import com.example.ToolboxApp
import com.example.data.db.ScreenshotHistoryItem
import com.example.data.model.ToolId
import com.example.data.model.ToolboxPreferences
import com.example.ui.floating.DirectSelectionCropOverlay
import com.example.ui.floating.ExpandedFloatingMenu
import com.example.ui.floating.FloatingScreenshotPreviewCard
import com.example.ui.floating.FloatingToolPopupShell
import com.example.ui.floating.MainShortcutCircle
import com.example.ui.theme.FloatingToolboxTheme
import com.example.ui.tools.*
import com.example.util.MediaStoreHelper
import com.example.util.PermissionsHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Persistent lightweight Foreground Service hosting:
 * 1. Draggable main circular floating shortcut (tap to expand, drag without accidental click).
 * 2. Expanded hybrid floating menu (Mode A: Radial Wheel / Mode B: Vertical Scrollable).
 * 3. Single active floating tool popup with close (X) button.
 */
class FloatingToolboxService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var windowManager: WindowManager
    private lateinit var lifecycleOwner: OverlayLifecycleOwner

    private var bubbleView: ComposeView? = null
    private var bubbleParams: WindowManager.LayoutParams? = null
    private var menuView: ComposeView? = null
    private var popupView: ComposeView? = null
    private var popupParams: WindowManager.LayoutParams? = null
    private var selectionOverlayView: ComposeView? = null
    private var previewOverlayView: ComposeView? = null
    private var edgeRulerView: ComposeView? = null
    private var edgeRulerParams: WindowManager.LayoutParams? = null

    private var isExpanded = false
    private var activePopupTool: ToolId? = null
    private var currentPrefs = ToolboxPreferences()
    private var pendingSelectionCrop: RectF? = null
    private var captureWaitJob: Job? = null

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(WindowManager::class.java)
        lifecycleOwner = OverlayLifecycleOwner().apply { onCreate() }
        CaptureBridge.setServiceRunning(true)

        startForegroundSafely()

        scope.launch {
            ToolboxApp.instance.preferences.preferencesFlow.collect { prefs ->
                val edgeChanged = prefs.rulerEdgeRight != currentPrefs.rulerEdgeRight
                currentPrefs = prefs
                if (PermissionsHelper.hasOverlay(this@FloatingToolboxService)) {
                    ensureBubbleAttached()
                }
                if (edgeChanged) {
                    updateEdgeRulerGravity(prefs.rulerEdgeRight)
                }
            }
        }
        scope.launch {
            CaptureBridge.overlayToast.collect { msg ->
                if (msg != null) {
                    Toast.makeText(this@FloatingToolboxService, msg, Toast.LENGTH_SHORT).show()
                    CaptureBridge.clearToast()
                }
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (!PermissionsHelper.hasOverlay(this)) {
            if (intent?.action == ACTION_STOP) {
                scope.launch { ToolboxApp.instance.preferences.setServiceEnabled(false) }
                stopSelf()
                return START_NOT_STICKY
            }
            Toast.makeText(this, "Grant 'Display over other apps' first", Toast.LENGTH_SHORT).show()
            stopSelf()
            return START_NOT_STICKY
        }

        ensureBubbleAttached()
        when (intent?.action) {
            ACTION_STOP -> {
                scope.launch { ToolboxApp.instance.preferences.setServiceEnabled(false) }
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_COLLAPSE -> collapseMenu()
            ACTION_SHOW_RULER -> showEdgeRulerOverlay()
            ACTION_HIDE_RULER -> closeEdgeRulerOverlay()
            ACTION_SELECTION_SCREENSHOT -> {
                collapseMenu()
                showSelectionScreenshotOverlay()
            }
        }
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun startForegroundSafely() {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPi = PendingIntent.getActivity(
            this, 1001, openIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val stopIntent = Intent(this, FloatingToolboxService::class.java).apply { action = ACTION_STOP }
        val stopPi = PendingIntent.getService(
            this, 1002, stopIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notif: Notification = NotificationCompat.Builder(this, ToolboxApp.CHANNEL_SERVICE)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("MyKit Ready")
            .setContentText("Tap to open dashboard & customize tools")
            .setOngoing(true)
            .setContentIntent(openPi)
            .addAction(0, "Stop", stopPi)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(NOTIF_ID, notif, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(NOTIF_ID, notif)
        }
    }

    private fun overlayWindowType(): Int =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        else @Suppress("DEPRECATION") WindowManager.LayoutParams.TYPE_PHONE

    private fun ensureBubbleAttached() {
        if (bubbleView != null) return
        val dm = resources.displayMetrics
        val touchSlop = ViewConfiguration.get(this).scaledTouchSlop
        val startX = (currentPrefs.shortcut.posXFraction * (dm.widthPixels - 180)).roundToInt().coerceAtLeast(0)
        val startY = (currentPrefs.shortcut.posYFraction * (dm.heightPixels - 240)).roundToInt().coerceAtLeast(100)

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            overlayWindowType(),
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = startX
            y = startY
        }
        bubbleParams = params

        val view = ComposeView(this).apply {
            attachLifecycle()
            setContent {
                val prefs by ToolboxApp.instance.preferences.preferencesFlow.collectAsStateWithLifecycle(initialValue = currentPrefs)
                FloatingToolboxTheme(themeMode = prefs.themeMode) {
                    MainShortcutCircle(settings = prefs.shortcut)
                }
            }
        }

        // Native MotionEvent drag-vs-tap listener to guarantee dragging NEVER triggers accidental clicks
        var downRawX = 0f; var downRawY = 0f
        var startWinX = 0; var startWinY = 0
        var dragging = false

        view.setOnTouchListener { _, event ->
            val p = bubbleParams ?: return@setOnTouchListener false
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    downRawX = event.rawX; downRawY = event.rawY
                    startWinX = p.x; startWinY = p.y
                    dragging = false
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = event.rawX - downRawX
                    val dy = event.rawY - downRawY
                    if (!dragging && (abs(dx) > touchSlop || abs(dy) > touchSlop)) {
                        dragging = true
                    }
                    if (dragging) {
                        val metrics = resources.displayMetrics
                        p.x = (startWinX + dx.roundToInt()).coerceIn(0, (metrics.widthPixels - view.width).coerceAtLeast(0))
                        p.y = (startWinY + dy.roundToInt()).coerceIn(48, (metrics.heightPixels - view.height).coerceAtLeast(48))
                        runCatching { windowManager.updateViewLayout(view, p) }
                    }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    val metrics = resources.displayMetrics
                    if (dragging) {
                        if (currentPrefs.shortcut.snapToEdge) {
                            val mid = metrics.widthPixels / 2
                            p.x = if (p.x + view.width / 2 >= mid) {
                                (metrics.widthPixels - view.width - 12).coerceAtLeast(0)
                            } else 12
                            runCatching { windowManager.updateViewLayout(view, p) }
                        }
                        val xf = p.x.toFloat() / metrics.widthPixels.coerceAtLeast(1)
                        val yf = p.y.toFloat() / metrics.heightPixels.coerceAtLeast(1)
                        scope.launch { ToolboxApp.instance.preferences.updateShortcutPosition(xf, yf) }
                    } else {
                        hapticTick()
                        if (isExpanded) collapseMenu() else expandMenu()
                    }
                    true
                }
                else -> false
            }
        }

        runCatching {
            windowManager.addView(view, params)
            bubbleView = view
        }
    }

    private fun expandMenu() {
        if (isExpanded) return
        isExpanded = true
        bubbleView?.visibility = android.view.View.GONE

        val dm = resources.displayMetrics
        val bp = bubbleParams
        val anchorOnRight = (bp?.x ?: dm.widthPixels) >= dm.widthPixels / 2

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            overlayWindowType(),
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply { gravity = Gravity.TOP or Gravity.START }

        val view = ComposeView(this).apply {
            attachLifecycle()
            setContent {
                val prefs by ToolboxApp.instance.preferences.preferencesFlow.collectAsStateWithLifecycle(initialValue = currentPrefs)
                val enabledTools = remember(prefs.tools) {
                    prefs.tools.filter { it.enabled }.sortedBy { it.order }
                }
                FloatingToolboxTheme(themeMode = prefs.themeMode) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(Unit) {
                                detectTapGestures(onTap = { collapseMenu() })
                            }
                    ) {
                        ExpandedFloatingMenu(
                            enabledTools = enabledTools,
                            shortcut = prefs.shortcut,
                            menu = prefs.menu,
                            anchorOnRight = anchorOnRight,
                            isExpanded = true,
                            onCollapse = { collapseMenu() },
                            onToolTap = { toolId ->
                                hapticTick()
                                collapseMenu()
                                launchTool(toolId)
                            },
                            modifier = Modifier
                                .align(if (anchorOnRight) Alignment.CenterEnd else Alignment.CenterStart)
                                .padding(horizontal = 16.dp, vertical = 48.dp)
                        )
                    }
                }
            }
        }
        runCatching {
            windowManager.addView(view, params)
            menuView = view
        }
    }

    private fun collapseMenu() {
        isExpanded = false
        menuView?.let { v -> runCatching { windowManager.removeView(v) } }
        menuView = null
        bubbleView?.visibility = android.view.View.VISIBLE
    }

    private fun launchTool(toolId: ToolId) {
        when (toolId) {
            ToolId.TORCH -> {
                TorchController.toggle(this, currentPrefs.torchBrightness)
                    .onSuccess { on -> CaptureBridge.postToast(if (on) "Torch ON" else "Torch OFF") }
                    .onFailure { CaptureBridge.postToast(it.message ?: "Flashlight unavailable") }
            }
            ToolId.SCREEN_LOCK -> {
                ScreenLockController.lockNow(this, currentPrefs.screenLockMethod)
                    .onFailure {
                        CaptureBridge.postToast(it.message ?: "Setup required")
                        showToolPopup(ToolId.SCREEN_LOCK)
                    }
            }
            ToolId.FULL_SCREENSHOT -> OverlayActionActivity.launch(this, OverlayActionActivity.MODE_CAPTURE_FULL)
            ToolId.SELECTION_SCREENSHOT -> showSelectionScreenshotOverlay()
            ToolId.RULER -> showEdgeRulerOverlay()
            ToolId.QR_SCANNER -> OverlayActionActivity.launch(this, OverlayActionActivity.MODE_QR)
            ToolId.MUSIC_SEARCH -> OverlayActionActivity.launch(this, OverlayActionActivity.MODE_MUSIC)
            ToolId.SPEED_METER -> OverlayActionActivity.launch(this, OverlayActionActivity.MODE_SPEED)
            ToolId.COLOR_DETECTOR -> {
                if (currentPrefs.colorDefaultCamera) {
                    OverlayActionActivity.launch(this, OverlayActionActivity.MODE_CAMERA_COLOR)
                } else {
                    showToolPopup(ToolId.COLOR_DETECTOR)
                }
            }
            else -> showToolPopup(toolId)
        }
    }

    private fun showToolPopup(toolId: ToolId) {
        closeToolPopup()
        activePopupTool = toolId

        // Pastebox, Text, and Timer tools need focusability for typing Hours/Minutes/Seconds/text
        val needsInputFocus = toolId in listOf(
            ToolId.PASTEBOX,
            ToolId.TEXT_SELECT_COPY,
            ToolId.TEXT_TRANSLATE,
            ToolId.TIMER
        )
        val flags = if (needsInputFocus) {
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
        } else {
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
        }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            overlayWindowType(),
            flags,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.CENTER
            softInputMode = WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
        }
        popupParams = params

        val view = ComposeView(this).apply {
            attachLifecycle()
            setContent {
                val prefs by ToolboxApp.instance.preferences.preferencesFlow.collectAsStateWithLifecycle(initialValue = currentPrefs)
                FloatingToolboxTheme(themeMode = prefs.themeMode) {
                    FloatingToolPopupShell(
                        toolId = toolId,
                        onClose = { closeToolPopup() },
                        onDrag = { dx, dy ->
                            popupParams?.let { p ->
                                p.x += dx.roundToInt()
                                p.y += dy.roundToInt()
                                popupView?.let { pv -> runCatching { windowManager.updateViewLayout(pv, p) } }
                            }
                        }
                    ) {
                        when (toolId) {
                            ToolId.CALCULATOR -> CalculatorTool(prefs)
                            ToolId.TEXT_SELECT_COPY -> TextSelectionTranslateTool(
                                prefs = prefs,
                                startInTranslateMode = false,
                                onRequestScreenOcr = {
                                    closeToolPopup()
                                    OverlayActionActivity.launch(this@FloatingToolboxService, OverlayActionActivity.MODE_CAPTURE_OCR)
                                }
                            )
                            ToolId.TEXT_TRANSLATE -> TextSelectionTranslateTool(
                                prefs = prefs,
                                startInTranslateMode = true,
                                onRequestScreenOcr = {
                                    closeToolPopup()
                                    OverlayActionActivity.launch(this@FloatingToolboxService, OverlayActionActivity.MODE_CAPTURE_TRANSLATE)
                                }
                            )
                            ToolId.TORCH -> TorchTool(prefs)
                            ToolId.TIMER -> TimerTool(prefs)
                            ToolId.SCREEN_LOCK -> ScreenLockTool(prefs)
                            ToolId.NIGHT_MODE -> NightModeTool(prefs)
                            ToolId.COMPASS -> CompassTool(prefs)
                            ToolId.RULER -> RulerTool(prefs)
                            ToolId.COLOR_DETECTOR -> ColorDetectorTool(
                                prefs = prefs,
                                startInCameraMode = false,
                                onRequestScreenPick = {
                                    closeToolPopup()
                                    OverlayActionActivity.launch(this@FloatingToolboxService, OverlayActionActivity.MODE_CAPTURE_COLOR)
                                }
                            )
                            ToolId.PASTEBOX -> PasteboxTool(prefs)
                            ToolId.TEMPERATURE -> TemperatureTool(prefs)
                            ToolId.METAL_DETECTOR -> MetalDetectorTool(prefs)
                            else -> Unit
                        }
                    }
                }
            }
        }
        runCatching {
            windowManager.addView(view, params)
            popupView = view
        }
    }

    private fun closeToolPopup() {
        activePopupTool = null
        popupView?.let { v -> runCatching { windowManager.removeView(v) } }
        popupView = null
        popupParams = null
    }

    // -------------------------------------------------------------------------
    // 1. Direct Selection Screenshot Overlay (stays over the exact live screen)
    // -------------------------------------------------------------------------

    private fun showSelectionScreenshotOverlay() {
        closeToolPopup()
        closeFloatingPreviewOverlay()
        closeSelectionScreenshotOverlay()
        bubbleView?.visibility = View.GONE

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            overlayWindowType(),
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }

        val view = ComposeView(this).apply {
            attachLifecycle()
            setContent {
                val prefs by ToolboxApp.instance.preferences.preferencesFlow
                    .collectAsStateWithLifecycle(initialValue = currentPrefs)
                FloatingToolboxTheme(themeMode = prefs.themeMode) {
                    DirectSelectionCropOverlay(
                        onCapture = { rect -> triggerDirectSelectionCapture(rect) },
                        onCancel = {
                            closeSelectionScreenshotOverlay()
                            restoreOverlaysAfterCapture()
                        }
                    )
                }
            }
        }

        runCatching {
            windowManager.addView(view, params)
            selectionOverlayView = view
        }
    }

    private fun closeSelectionScreenshotOverlay() {
        selectionOverlayView?.let { v -> runCatching { windowManager.removeView(v) } }
        selectionOverlayView = null
    }

    private fun triggerDirectSelectionCapture(normalizedRect: RectF) {
        pendingSelectionCrop = normalizedRect
        closeSelectionScreenshotOverlay()

        // Hide floating overlays & optional night mode tint so they never appear in the capture
        if (currentPrefs.captureHideBubble) {
            bubbleView?.visibility = View.GONE
        }
        edgeRulerView?.visibility = View.GONE
        if (currentPrefs.captureHideNightMode) {
            ToolboxApp.instance.nightModeManager.setTemporarilyHidden(true)
        }

        captureWaitJob?.cancel()
        captureWaitJob = scope.launch {
            delay(240L) // Let window compositor clear the crop overlay cleanly
            val a11y = ToolboxAccessibilityService.instance
            if (a11y != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                a11y.captureScreenBitmap { bmp ->
                    scope.launch(Dispatchers.Main.immediate) {
                        if (bmp != null) {
                            restoreOverlaysAfterCapture()
                            val cropped = cropNormalized(bmp, normalizedRect)
                            if (cropped !== bmp) bmp.recycle()
                            showFloatingPreviewOverlay(cropped)
                        } else {
                            // Fallback to one-shot MediaProjection consent if Accessibility capture failed
                            launchMediaProjectionForSelection()
                        }
                    }
                }
            } else {
                launchMediaProjectionForSelection()
            }
        }
    }

    private fun launchMediaProjectionForSelection() {
        CaptureBridge.clearCapturedBitmap()
        CaptureBridge.setCaptureError(null)
        CaptureBridge.setPendingCapture(CaptureBridge.CapturePurpose.SELECTION_SCREENSHOT)
        OverlayActionActivity.launch(this, OverlayActionActivity.MODE_CONSENT_ONLY)

        captureWaitJob = scope.launch {
            val errorJob = launch {
                val err = CaptureBridge.captureError.first { it != null }
                if (err != null) {
                    CaptureBridge.setCaptureError(null)
                    CaptureBridge.consumePurpose()
                    restoreOverlaysAfterCapture()
                    CaptureBridge.postToast(err)
                    captureWaitJob?.cancel()
                }
            }
            val captured = withTimeoutOrNull(25_000L) {
                CaptureBridge.lastCapturedBitmap.first { it != null }
            }
            errorJob.cancel()
            restoreOverlaysAfterCapture()
            if (captured != null) {
                CaptureBridge.clearCapturedBitmap()
                CaptureBridge.consumePurpose()
                val rect = pendingSelectionCrop ?: RectF(0f, 0f, 1f, 1f)
                val cropped = cropNormalized(captured, rect)
                if (cropped !== captured) captured.recycle()
                showFloatingPreviewOverlay(cropped)
            }
        }
    }

    private fun restoreOverlaysAfterCapture() {
        if (!isExpanded && selectionOverlayView == null) {
            bubbleView?.visibility = View.VISIBLE
        }
        edgeRulerView?.visibility = View.VISIBLE
        ToolboxApp.instance.nightModeManager.setTemporarilyHidden(false)
    }

    private fun cropNormalized(src: Bitmap, r: RectF): Bitmap {
        val left = (r.left * src.width).roundToInt().coerceIn(0, (src.width - 1).coerceAtLeast(0))
        val top = (r.top * src.height).roundToInt().coerceIn(0, (src.height - 1).coerceAtLeast(0))
        val right = (r.right * src.width).roundToInt().coerceIn(left + 1, src.width)
        val bottom = (r.bottom * src.height).roundToInt().coerceIn(top + 1, src.height)
        val w = (right - left).coerceAtLeast(1)
        val h = (bottom - top).coerceAtLeast(1)
        return Bitmap.createBitmap(src, left, top, w, h)
    }

    private fun showFloatingPreviewOverlay(bitmap: Bitmap) {
        closeFloatingPreviewOverlay()

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            overlayWindowType(),
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply { gravity = Gravity.CENTER }

        val view = ComposeView(this).apply {
            attachLifecycle()
            setContent {
                val prefs by ToolboxApp.instance.preferences.preferencesFlow
                    .collectAsStateWithLifecycle(initialValue = currentPrefs)
                var savedUri by remember { mutableStateOf<String?>(null) }
                var statusText by remember { mutableStateOf<String?>(null) }

                FloatingToolboxTheme(themeMode = prefs.themeMode) {
                    FloatingScreenshotPreviewCard(
                        bitmap = bitmap,
                        savedAlready = savedUri != null,
                        statusText = statusText,
                        onSave = {
                            val uri = MediaStoreHelper.saveScreenshot(
                                this@FloatingToolboxService,
                                bitmap,
                                prefs.captureFormat
                            )
                            if (uri != null) {
                                val uriStr = uri.toString()
                                savedUri = uriStr
                                CaptureBridge.setLastSavedScreenshotUri(uriStr)
                                statusText = "Saved to Pictures/FloatingToolbox"
                                scope.launch {
                                    ToolboxApp.instance.database.screenshotHistoryDao().insert(
                                        ScreenshotHistoryItem(
                                            uri = uriStr,
                                            isSelection = true,
                                            width = bitmap.width,
                                            height = bitmap.height
                                        )
                                    )
                                }
                            } else {
                                statusText = "Could not save screenshot"
                            }
                        },
                        onShare = {
                            val uriStr = savedUri
                                ?: MediaStoreHelper.saveTempShareBitmap(this@FloatingToolboxService, bitmap)?.toString()
                            if (uriStr != null) {
                                closeFloatingPreviewOverlay()
                                MediaStoreHelper.shareImageUri(this@FloatingToolboxService, uriStr)
                            } else {
                                statusText = "Could not prepare share image"
                            }
                        },
                        onRetake = {
                            closeFloatingPreviewOverlay()
                            showSelectionScreenshotOverlay()
                        },
                        onClose = {
                            closeFloatingPreviewOverlay()
                        }
                    )
                }
            }
        }

        runCatching {
            windowManager.addView(view, params)
            previewOverlayView = view
        }
    }

    private fun closeFloatingPreviewOverlay() {
        previewOverlayView?.let { v -> runCatching { windowManager.removeView(v) } }
        previewOverlayView = null
    }

    // -------------------------------------------------------------------------
    // 2. Full-Height Vertical Screen Edge Ruler Overlay
    // -------------------------------------------------------------------------

    private fun showEdgeRulerOverlay() {
        if (edgeRulerView != null) {
            edgeRulerView?.visibility = View.VISIBLE
            updateEdgeRulerGravity(currentPrefs.rulerEdgeRight)
            return
        }
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            overlayWindowType(),
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or if (currentPrefs.rulerEdgeRight) Gravity.END else Gravity.START
            x = 0
            y = 0
        }
        edgeRulerParams = params

        val view = ComposeView(this).apply {
            attachLifecycle()
            setContent {
                val prefs by ToolboxApp.instance.preferences.preferencesFlow
                    .collectAsStateWithLifecycle(initialValue = currentPrefs)
                FloatingToolboxTheme(themeMode = prefs.themeMode) {
                    EdgeRulerOverlay(
                        prefs = prefs,
                        onClose = { closeEdgeRulerOverlay() }
                    )
                }
            }
        }

        runCatching {
            windowManager.addView(view, params)
            edgeRulerView = view
            CaptureBridge.setEdgeRulerVisible(true)
        }
    }

    private fun updateEdgeRulerGravity(dockRight: Boolean) {
        val v = edgeRulerView ?: return
        val p = edgeRulerParams ?: return
        val desired = Gravity.TOP or if (dockRight) Gravity.END else Gravity.START
        if (p.gravity != desired) {
            p.gravity = desired
            runCatching { windowManager.updateViewLayout(v, p) }
        }
    }

    private fun closeEdgeRulerOverlay() {
        edgeRulerView?.let { v -> runCatching { windowManager.removeView(v) } }
        edgeRulerView = null
        edgeRulerParams = null
        CaptureBridge.setEdgeRulerVisible(false)
    }

    private fun hapticTick() {
        if (!currentPrefs.shortcut.vibrationEnabled) return
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                getSystemService(VibratorManager::class.java).defaultVibrator
                    .vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_CLICK))
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                @Suppress("DEPRECATION")
                (getSystemService(Context.VIBRATOR_SERVICE) as Vibrator)
                    .vibrate(VibrationEffect.createOneShot(18, VibrationEffect.DEFAULT_AMPLITUDE))
            }
        }
    }

    private fun ComposeView.attachLifecycle() {
        setViewTreeLifecycleOwner(lifecycleOwner)
        setViewTreeSavedStateRegistryOwner(lifecycleOwner)
        setViewTreeViewModelStoreOwner(lifecycleOwner)
    }

    override fun onDestroy() {
        captureWaitJob?.cancel()
        closeSelectionScreenshotOverlay()
        closeFloatingPreviewOverlay()
        closeEdgeRulerOverlay()
        closeToolPopup()
        collapseMenu()
        restoreOverlaysAfterCapture()
        bubbleView?.let { v -> runCatching { windowManager.removeView(v) } }
        bubbleView = null
        lifecycleOwner.onDestroy()
        CaptureBridge.setServiceRunning(false)
        scope.cancel()
        super.onDestroy()
    }

    companion object {
        const val ACTION_START = "com.example.action.START_FLOATING"
        const val ACTION_STOP = "com.example.action.STOP_FLOATING"
        const val ACTION_COLLAPSE = "com.example.action.COLLAPSE_FLOATING"
        const val ACTION_SHOW_RULER = "com.example.action.SHOW_RULER"
        const val ACTION_HIDE_RULER = "com.example.action.HIDE_RULER"
        const val ACTION_SELECTION_SCREENSHOT = "com.example.action.SELECTION_SCREENSHOT"
        private const val NOTIF_ID = 3001

        fun start(context: Context) {
            val intent = Intent(context, FloatingToolboxService::class.java).apply { action = ACTION_START }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) context.startForegroundService(intent)
            else context.startService(intent)
        }

        fun showEdgeRuler(context: Context) {
            val intent = Intent(context, FloatingToolboxService::class.java).apply { action = ACTION_SHOW_RULER }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) context.startForegroundService(intent)
            else context.startService(intent)
        }

        fun hideEdgeRuler(context: Context) {
            val intent = Intent(context, FloatingToolboxService::class.java).apply { action = ACTION_HIDE_RULER }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) context.startForegroundService(intent)
            else context.startService(intent)
        }

        fun startSelectionScreenshot(context: Context) {
            val intent = Intent(context, FloatingToolboxService::class.java).apply {
                action = ACTION_SELECTION_SCREENSHOT
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) context.startForegroundService(intent)
            else context.startService(intent)
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, FloatingToolboxService::class.java))
        }
    }
}
