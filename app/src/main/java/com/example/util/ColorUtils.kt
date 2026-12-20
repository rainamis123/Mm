package com.example.util

import android.graphics.Color
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

data class ColorReadout(
    val argb: Int,
    val hex: String,
    val rgb: String,
    val hsl: String
)

object ColorUtils {
    fun analyze(argb: Int): ColorReadout {
        val r = Color.red(argb)
        val g = Color.green(argb)
        val b = Color.blue(argb)
        val hex = String.format("#%02X%02X%02X", r, g, b)
        val rgb = "rgb($r, $g, $b)"

        val rf = r / 255f
        val gf = g / 255f
        val bf = b / 255f
        val cMax = max(rf, max(gf, bf))
        val cMin = min(rf, min(gf, bf))
        val delta = cMax - cMin
        val l = (cMax + cMin) / 2f
        val h = when {
            delta == 0f -> 0f
            cMax == rf -> 60f * (((gf - bf) / delta) % 6f)
            cMax == gf -> 60f * (((bf - rf) / delta) + 2f)
            else -> 60f * (((rf - gf) / delta) + 4f)
        }.let { if (it < 0f) it + 360f else it }
        val s = if (delta == 0f) 0f else delta / (1f - kotlin.math.abs(2f * l - 1f))
        val hsl = "hsl(${h.roundToInt()}°, ${(s * 100).roundToInt()}%, ${(l * 100).roundToInt()}%)"
        return ColorReadout(argb, hex, rgb, hsl)
    }

    /**
     * Generates a warm yellow/amber overlay ARGB for Night Mode / Eye Comfort.
     * Alpha is strictly clamped <= 0.78f so Android 12+ allows touches to pass through.
     */
    fun nightModeScrimColor(intensity: Float, warmth: Float): Int {
        val safeAlpha = (intensity.coerceIn(0.05f, 0.78f) * 255f).roundToInt()
        val w = warmth.coerceIn(0f, 1f)
        val r = 255
        val g = (210 - (70 * w)).roundToInt().coerceIn(130, 225)
        val b = (110 - (95 * w)).roundToInt().coerceIn(10, 120)
        return Color.argb(safeAlpha, r, g, b)
    }
}
