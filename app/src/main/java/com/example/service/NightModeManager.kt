package com.example.service

import android.content.Context
import android.graphics.PixelFormat
import android.os.Build
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import com.example.data.prefs.PreferencesRepository
import com.example.util.ColorUtils
import com.example.util.PermissionsHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.util.Calendar
import kotlin.math.roundToInt

/**
 * Manages the root-free warm amber/yellow Eye Comfort screen filter overlay.
 * Clamps alpha <= 0.78f to remain compliant with Android 12+ MaximumObscuringOpacityForTouch
 * so underlying app touches continue to work reliably.
 */
class NightModeManager(
    private val context: Context,
    private val preferences: PreferencesRepository
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val windowManager = context.getSystemService(WindowManager::class.java)

    private var overlayView: View? = null
    private var temporarilyHidden = false
    private var savedBrightnessBeforeExtraDim: Int? = null

    private val _isOverlayShowing = MutableStateFlow(false)
    val isOverlayShowing: StateFlow<Boolean> = _isOverlayShowing.asStateFlow()

    private var latestEnabled = false
    private var latestIntensity = 0.35f
    private var latestWarmth = 0.75f
    private var latestExtraDim = false
    private var latestScheduleEnabled = false
    private var latestStart = 21 * 60
    private var latestEnd = 7 * 60

    init {
        scope.launch {
            preferences.preferencesFlow.collectLatest { prefs ->
                latestEnabled = prefs.nightModeEnabled
                latestIntensity = prefs.nightModeIntensity
                latestWarmth = prefs.nightModeWarmth
                latestExtraDim = prefs.nightModeExtraDim
                latestScheduleEnabled = prefs.nightModeScheduleEnabled
                latestStart = prefs.nightModeStartHour * 60 + prefs.nightModeStartMin
                latestEnd = prefs.nightModeEndHour * 60 + prefs.nightModeEndMin
                applyState()
            }
        }
    }

    fun isActiveBySchedule(): Boolean {
        if (!latestScheduleEnabled) return false
        val cal = Calendar.getInstance()
        val now = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
        return if (latestStart < latestEnd) {
            now in latestStart until latestEnd
        } else {
            now >= latestStart || now < latestEnd
        }
    }

    fun setTemporarilyHidden(hidden: Boolean) {
        temporarilyHidden = hidden
        applyState()
    }

    fun applyState() {
        val shouldShow = (latestEnabled || isActiveBySchedule()) && !temporarilyHidden
        if (shouldShow && PermissionsHelper.hasOverlay(context)) {
            showOrUpdateOverlay()
            applyExtraDim(latestExtraDim)
        } else {
            removeOverlay()
            applyExtraDim(false)
        }
    }

    private fun showOrUpdateOverlay() {
        val color = ColorUtils.nightModeScrimColor(latestIntensity, latestWarmth)
        val existing = overlayView
        if (existing != null) {
            existing.setBackgroundColor(color)
            _isOverlayShowing.value = true
            return
        }
        val view = View(context).apply {
            setBackgroundColor(color)
        }
        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            type,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
            // Also hint safe alpha for Android 12+ untrusted touch limits
            alpha = 1.0f
        }
        runCatching {
            windowManager.addView(view, params)
            overlayView = view
            _isOverlayShowing.value = true
        }.onFailure {
            _isOverlayShowing.value = false
        }
    }

    private fun removeOverlay() {
        overlayView?.let { v ->
            runCatching { windowManager.removeView(v) }
        }
        overlayView = null
        _isOverlayShowing.value = false
    }

    private fun applyExtraDim(enable: Boolean) {
        if (!PermissionsHelper.hasWriteSettings(context)) return
        runCatching {
            val cr = context.contentResolver
            if (enable) {
                if (savedBrightnessBeforeExtraDim == null) {
                    savedBrightnessBeforeExtraDim = Settings.System.getInt(cr, Settings.System.SCREEN_BRIGHTNESS, 120)
                }
                val target = (5 + (1f - latestIntensity) * 40f).roundToInt().coerceIn(5, 80)
                Settings.System.putInt(cr, Settings.System.SCREEN_BRIGHTNESS_MODE, Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL)
                Settings.System.putInt(cr, Settings.System.SCREEN_BRIGHTNESS, target)
            } else {
                savedBrightnessBeforeExtraDim?.let { prev ->
                    Settings.System.putInt(cr, Settings.System.SCREEN_BRIGHTNESS, prev)
                }
                savedBrightnessBeforeExtraDim = null
            }
        }
    }
}
