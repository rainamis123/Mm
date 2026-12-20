package com.example.service

import android.app.admin.DeviceAdminReceiver

/**
 * Optional fallback Device Admin receiver used strictly for lockNow()
 * when Accessibility Screen Lock is not enabled.
 */
class ToolboxDeviceAdminReceiver : DeviceAdminReceiver()
