package com.example.service

import android.graphics.Bitmap
import com.example.data.model.ToolId
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * In-memory coordination bus between floating overlay service, accessibility/capture
 * services, OverlayActionActivity, and tool popups.
 */
object CaptureBridge {

    enum class CapturePurpose {
        FULL_SCREENSHOT,
        SELECTION_SCREENSHOT,
        TEXT_OCR,
        TEXT_TRANSLATE_OCR,
        COLOR_PICKER
    }

    private val _lastCapturedBitmap = MutableStateFlow<Bitmap?>(null)
    val lastCapturedBitmap: StateFlow<Bitmap?> = _lastCapturedBitmap.asStateFlow()

    private val _pendingPurpose = MutableStateFlow<CapturePurpose?>(null)
    val pendingPurpose: StateFlow<CapturePurpose?> = _pendingPurpose.asStateFlow()

    private val _sharedTextForTool = MutableStateFlow<String?>(null)
    val sharedTextForTool: StateFlow<String?> = _sharedTextForTool.asStateFlow()

    private val _pendingToolRequest = MutableStateFlow<ToolId?>(null)
    val pendingToolRequest: StateFlow<ToolId?> = _pendingToolRequest.asStateFlow()

    private val _lastSavedScreenshotUri = MutableStateFlow<String?>(null)
    val lastSavedScreenshotUri: StateFlow<String?> = _lastSavedScreenshotUri.asStateFlow()

    private val _captureError = MutableStateFlow<String?>(null)
    val captureError: StateFlow<String?> = _captureError.asStateFlow()

    fun setPendingCapture(purpose: CapturePurpose) {
        _captureError.value = null
        _pendingPurpose.value = purpose
    }

    fun deliverCapturedBitmap(bitmap: Bitmap) {
        _lastCapturedBitmap.value = bitmap
    }

    fun clearCapturedBitmap() {
        _lastCapturedBitmap.value = null
    }

    fun consumePurpose(): CapturePurpose? {
        val p = _pendingPurpose.value
        _pendingPurpose.value = null
        return p
    }

    fun setSharedText(text: String?) {
        _sharedTextForTool.value = text
    }

    fun requestOpenTool(toolId: ToolId?) {
        _pendingToolRequest.value = toolId
    }

    fun setLastSavedScreenshotUri(uri: String?) {
        _lastSavedScreenshotUri.value = uri
    }

    fun setCaptureError(msg: String?) {
        _captureError.value = msg
    }

    // Timer state shared across floating popup and notification
    private val _timerRunning = MutableStateFlow(false)
    val timerRunning: StateFlow<Boolean> = _timerRunning.asStateFlow()

    private val _timerPaused = MutableStateFlow(false)
    val timerPaused: StateFlow<Boolean> = _timerPaused.asStateFlow()

    private val _timerAlarmRinging = MutableStateFlow(false)
    val timerAlarmRinging: StateFlow<Boolean> = _timerAlarmRinging.asStateFlow()

    private val _timerEndElapsedMs = MutableStateFlow(0L)
    val timerEndElapsedMs: StateFlow<Long> = _timerEndElapsedMs.asStateFlow()

    private val _timerRemainingMs = MutableStateFlow(300_000L)
    val timerRemainingMs: StateFlow<Long> = _timerRemainingMs.asStateFlow()

    private val _edgeRulerVisible = MutableStateFlow(false)
    val edgeRulerVisible: StateFlow<Boolean> = _edgeRulerVisible.asStateFlow()

    fun updateTimerState(
        running: Boolean,
        endElapsedMs: Long,
        remainingMs: Long,
        paused: Boolean = false
    ) {
        _timerRunning.value = running
        _timerPaused.value = paused
        _timerEndElapsedMs.value = endElapsedMs
        _timerRemainingMs.value = remainingMs
    }

    fun setTimerAlarmRinging(ringing: Boolean) {
        _timerAlarmRinging.value = ringing
    }

    fun setEdgeRulerVisible(visible: Boolean) {
        _edgeRulerVisible.value = visible
    }

    // Torch live state
    private val _torchOn = MutableStateFlow(false)
    val torchOn: StateFlow<Boolean> = _torchOn.asStateFlow()

    fun setTorchOn(on: Boolean) {
        _torchOn.value = on
    }

    // Service running state
    private val _serviceRunning = MutableStateFlow(false)
    val serviceRunning: StateFlow<Boolean> = _serviceRunning.asStateFlow()

    fun setServiceRunning(running: Boolean) {
        _serviceRunning.value = running
    }

    // Toast/status banner for overlay feedback
    private val _overlayToast = MutableStateFlow<String?>(null)
    val overlayToast: StateFlow<String?> = _overlayToast.asStateFlow()

    fun postToast(msg: String) {
        _overlayToast.value = msg
    }

    fun clearToast() {
        _overlayToast.value = null
    }
}
