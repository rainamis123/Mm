package com.example.ui.tools

import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.os.Build
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FlashlightOff
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.ScreenLockMethod
import com.example.data.model.ToolboxPreferences
import com.example.service.CaptureBridge
import com.example.service.ToolboxAccessibilityService
import com.example.service.ToolboxDeviceAdminReceiver
import com.example.util.PermissionsHelper
import kotlin.math.roundToInt

object TorchController {
    private fun findFlashCameraId(context: Context): Pair<String, Int>? {
        val cm = context.getSystemService(CameraManager::class.java) ?: return null
        for (id in cm.cameraIdList) {
            val chars = cm.getCameraCharacteristics(id)
            val hasFlash = chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            val lens = chars.get(CameraCharacteristics.LENS_FACING)
            if (hasFlash && lens == CameraCharacteristics.LENS_FACING_BACK) {
                val maxStrength = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    chars.get(CameraCharacteristics.FLASH_INFO_STRENGTH_MAXIMUM_LEVEL) ?: 1
                } else 1
                return id to maxStrength
            }
        }
        return null
    }

    fun toggle(context: Context, brightnessFraction: Float = 1f): Result<Boolean> {
        val next = !CaptureBridge.torchOn.value
        return setTorch(context, next, brightnessFraction).map { next }
    }

    fun setTorch(context: Context, on: Boolean, brightnessFraction: Float = 1f): Result<Unit> = runCatching {
        val cm = context.getSystemService(CameraManager::class.java) ?: error("CameraManager unavailable")
        val (id, maxLevel) = findFlashCameraId(context) ?: error("No flashlight hardware found")
        if (!on) {
            cm.setTorchMode(id, false)
            CaptureBridge.setTorchOn(false)
        } else {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && maxLevel > 1) {
                val level = (brightnessFraction.coerceIn(0.1f, 1f) * maxLevel).roundToInt().coerceIn(1, maxLevel)
                cm.turnOnTorchWithStrengthLevel(id, level)
            } else {
                cm.setTorchMode(id, true)
            }
            CaptureBridge.setTorchOn(true)
        }
    }

    fun maxStrengthLevel(context: Context): Int = findFlashCameraId(context)?.second ?: 1
}

object ScreenLockController {
    fun lockNow(context: Context, preferred: ScreenLockMethod): Result<String> {
        val a11y = ToolboxAccessibilityService.instance
        val hasAdmin = PermissionsHelper.hasDeviceAdmin(context)

        fun tryAccessibility(): Boolean = a11y?.lockScreenNow() == true
        fun tryDeviceAdmin(): Boolean {
            if (!hasAdmin) return false
            return runCatching {
                val dpm = context.getSystemService(DevicePolicyManager::class.java)
                dpm.lockNow()
                true
            }.getOrDefault(false)
        }

        return when (preferred) {
            ScreenLockMethod.ACCESSIBILITY ->
                if (tryAccessibility()) Result.success("Locked via Accessibility (biometrics kept)")
                else Result.failure(IllegalStateException("Enable Accessibility Service in Permissions to lock."))
            ScreenLockMethod.DEVICE_ADMIN ->
                if (tryDeviceAdmin()) Result.success("Locked via Device Admin")
                else Result.failure(IllegalStateException("Activate Device Admin in Permissions to lock."))
            ScreenLockMethod.AUTO -> {
                if (tryAccessibility()) Result.success("Locked via Accessibility")
                else if (tryDeviceAdmin()) Result.success("Locked via Device Admin")
                else Result.failure(IllegalStateException("Enable Accessibility (recommended) or Device Admin in Permissions."))
            }
        }
    }
}

@Composable
fun TorchTool(prefs: ToolboxPreferences) {
    val context = LocalContext.current
    val torchOn by CaptureBridge.torchOn.collectAsStateWithLifecycle()
    var brightness by remember(prefs.torchBrightness) { mutableFloatStateOf(prefs.torchBrightness) }
    var message by remember { mutableStateOf<String?>(null) }
    val maxLevel = remember { TorchController.maxStrengthLevel(context) }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        FilledTonalButton(
            onClick = {
                TorchController.setTorch(context, !torchOn, brightness)
                    .onSuccess { message = if (!torchOn) "Flashlight ON" else "Flashlight OFF" }
                    .onFailure { message = it.message ?: "Flashlight unavailable" }
            },
            modifier = Modifier.fillMaxWidth().height(56.dp)
        ) {
            Icon(if (torchOn) Icons.Rounded.FlashlightOn else Icons.Rounded.FlashlightOff, null)
            Spacer(Modifier.width(8.dp))
            Text(if (torchOn) "Turn OFF" else "Turn ON")
        }

        if (maxLevel > 1) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text("Brightness: ${(brightness * 100).roundToInt()}%", style = MaterialTheme.typography.labelMedium)
                Slider(
                    value = brightness,
                    onValueChange = {
                        brightness = it
                        if (torchOn) TorchController.setTorch(context, true, it)
                    },
                    valueRange = 0.1f..1.0f
                )
            }
        } else {
            Text(
                "Variable brightness requires Android 13+ hardware support. Standard ON/OFF active.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        message?.let { Text(it, style = MaterialTheme.typography.labelMedium) }
    }
}

@Composable
fun ScreenLockTool(prefs: ToolboxPreferences) {
    val context = LocalContext.current
    var status by remember { mutableStateOf<String?>(null) }
    val a11yReady = remember { PermissionsHelper.hasAccessibility(context) }
    val adminReady = remember { PermissionsHelper.hasDeviceAdmin(context) }

    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            "Accessibility Lock (Android 9+) keeps fingerprint/face unlock active. Device Admin works as a fallback (forces PIN on wake).",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Button(
            onClick = {
                ScreenLockController.lockNow(context, prefs.screenLockMethod)
                    .onSuccess { status = it }
                    .onFailure { status = it.message }
            },
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
        ) {
            Icon(Icons.Rounded.Lock, null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Lock Screen Now")
        }
        if (!a11yReady) {
            OutlinedButton(
                onClick = { PermissionsHelper.openAccessibilitySettings(context) },
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            ) {
                Text("Enable Accessibility Lock (Recommended)")
            }
        }
        if (!adminReady && !a11yReady) {
            OutlinedButton(
                onClick = { PermissionsHelper.openDeviceAdminPrompt(context) },
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            ) {
                Text("Enable Device Admin Fallback")
            }
        }
        status?.let { Text(it, style = MaterialTheme.typography.labelMedium) }
    }
}
