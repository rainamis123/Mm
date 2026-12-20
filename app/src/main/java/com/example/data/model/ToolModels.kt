package com.example.data.model

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.ui.graphics.vector.ImageVector

enum class ToolId(
    val title: String,
    val shortDescription: String,
    val defaultIconKey: String,
    val defaultOrder: Int,
    val requiresOverlayPopup: Boolean = true,
    val category: String
) {
    CALCULATOR("Calculator", "Arithmetic, %, brackets & history", "calculate", 0, true, "Everyday"),
    TEXT_SELECT_COPY("Text Select & Copy", "OCR / node text capture & copy", "text_select", 1, true, "Text & AI"),
    TEXT_TRANSLATE("Text Translate", "Select, detect & translate offline/online", "translate", 2, true, "Text & AI"),
    SELECTION_SCREENSHOT("Selection Capture", "Crop and save any screen region", "crop", 3, false, "Capture"),
    FULL_SCREENSHOT("Full Screenshot", "Capture & save the full screen", "screenshot", 4, false, "Capture"),
    TORCH("Torch", "Flashlight toggle & brightness", "flashlight", 5, false, "Quick"),
    TIMER("Timer", "Countdown with alerts & alarm", "timer", 6, true, "Everyday"),
    SCREEN_LOCK("Screen Lock", "One-tap lock (keeps biometrics)", "lock", 7, false, "Quick"),
    NIGHT_MODE("Night Mode", "Warm amber blue-light filter", "bedtime", 8, true, "Quick"),
    COMPASS("Compass", "Live heading & calibration", "explore", 9, true, "Measure"),
    RULER("Ruler", "Calibrated cm / inch guides", "straighten", 10, true, "Measure"),
    COLOR_DETECTOR("Color Detector", "Screen loupe & camera HEX/RGB", "colorize", 11, true, "Capture"),
    QR_SCANNER("QR Scanner", "Live QR/barcode scan & history", "qr_code", 12, true, "Capture"),
    MUSIC_SEARCH("Music Search", "Audio fingerprinting via API", "music_note", 13, true, "Audio"),
    PASTEBOX("Pastebox", "Saved clipboard clips & categories", "content_paste", 14, true, "Text & AI"),
    SPEED_METER("Speed Meter", "Live GPS speed in KM/H or MPH", "speed", 15, true, "Measure"),
    TEMPERATURE("Temperature", "Ambient or battery device temp", "thermostat", 16, true, "Measure"),
    METAL_DETECTOR("Metal Detector", "Magnetometer µT field detector", "radar", 17, true, "Measure")
}

enum class MenuLayoutMode(val label: String) {
    AUTO("Automatic"),
    CIRCULAR("Circular Wheel"),
    VERTICAL("Vertical Scrollable")
}

enum class AnimationStyle(val label: String) {
    SPRING_BOUNCE("Spring Bounce"),
    SMOOTH_EASE("Smooth Ease"),
    SNAPPY("Snappy")
}

enum class ScrollDirection(val label: String) {
    VERTICAL("Vertical"),
    REVERSE("Reverse")
}

enum class ExpansionDirection(val label: String) {
    AUTO("Auto (Screen Aware)"),
    UP("Upward"),
    DOWN("Downward"),
    INWARD("Toward Center")
}

enum class AppThemeMode(val label: String) {
    SYSTEM("System Default"),
    LIGHT("Light"),
    DARK("Dark")
}

enum class CalculatorTheme(val label: String) {
    LIGHT("Minimal Light"),
    DARK("Obsidian Dark"),
    FROSTED("Frosted Neutral"),
    HIGH_CONTRAST("High Contrast")
}

enum class CompassStyle(val label: String) {
    CLASSIC("Classic Needle"),
    MINIMAL("Minimal Ring"),
    TACTICAL("Ticks & Degrees")
}

enum class ScreenLockMethod(val label: String) {
    AUTO("Accessibility (Recommended)"),
    ACCESSIBILITY("Accessibility Only"),
    DEVICE_ADMIN("Device Admin (Fallback)")
}

data class ToolItemConfig(
    val toolId: ToolId,
    val enabled: Boolean = true,
    val order: Int = toolId.defaultOrder,
    val isFavorite: Boolean = toolId.defaultOrder < 6,
    val customIconKey: String? = null
) {
    val activeIconKey: String get() = customIconKey ?: toolId.defaultIconKey
}

data class ShortcutSettings(
    val serviceEnabled: Boolean = false,
    val iconKey: String = "sparkle",
    val customImagePath: String? = null,
    val sizeDp: Float = 56f,
    val bgColorArgb: Long = 0xFF0B0B0CL,
    val iconColorArgb: Long = 0xFFFFFFFFL,
    val opacity: Float = 0.96f,
    val borderWidthDp: Float = 0f,
    val borderColorArgb: Long = 0x44FFFFFFL,
    val shadowEnabled: Boolean = true,
    val vibrationEnabled: Boolean = true,
    val posXFraction: Float = 0.92f,
    val posYFraction: Float = 0.50f,
    val snapToEdge: Boolean = true
)

data class MenuSettings(
    val layoutMode: MenuLayoutMode = MenuLayoutMode.AUTO,
    val iconSizeDp: Float = 48f,
    val iconSpacingDp: Float = 10f,
    val animationSpeedMs: Int = 280,
    val animationStyle: AnimationStyle = AnimationStyle.SPRING_BOUNCE,
    val menuBgArgb: Long = 0x00000000L,
    val iconBgArgb: Long = 0xF0EDEDEA,
    val iconTintArgb: Long = 0xFF111113L,
    val transparency: Float = 0.96f,
    val shadowEnabled: Boolean = true,
    val borderWidthDp: Float = 0.5f,
    val borderColorArgb: Long = 0x22000000L,
    val scrollDirection: ScrollDirection = ScrollDirection.VERTICAL,
    val maxVisibleIcons: Int = 7,
    val expansionDirection: ExpansionDirection = ExpansionDirection.AUTO
)

data class ToolboxPreferences(
    val themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    val shortcut: ShortcutSettings = ShortcutSettings(),
    val menu: MenuSettings = MenuSettings(),
    val tools: List<ToolItemConfig> = ToolId.entries.map { ToolItemConfig(it) },
    // Calculator
    val calcTheme: CalculatorTheme = CalculatorTheme.LIGHT,
    val calcButtonScale: Float = 1.0f,
    val calcSoundEnabled: Boolean = false,
    val calcHistoryEnabled: Boolean = true,
    // Translation
    val translateSourceLang: String = "auto",
    val translateTargetLang: String = "bn",
    val translateAutoDetect: Boolean = true,
    val translatePreferOffline: Boolean = true,
    val translateProvider: String = "mlkit", // "mlkit" or "mymemory"
    val translateHistoryEnabled: Boolean = true,
    // Text Select
    val textSelectPreferOcr: Boolean = true,
    val textSelectAutoCopy: Boolean = false,
    // Screenshots
    val captureHideBubble: Boolean = true,
    val captureHideNightMode: Boolean = true,
    val captureFormat: String = "PNG",
    // Torch
    val torchBrightness: Float = 1.0f,
    // Timer
    val timerDefaultSeconds: Int = 300,
    val timerSoundEnabled: Boolean = true,
    val timerVibrationEnabled: Boolean = true,
    val timerAlarmVolume: Float = 0.9f,
    // Screen Lock
    val screenLockMethod: ScreenLockMethod = ScreenLockMethod.AUTO,
    // Night Mode
    val nightModeEnabled: Boolean = false,
    val nightModeIntensity: Float = 0.35f, // capped <= 0.78f for Android 12+ touch pass-through
    val nightModeWarmth: Float = 0.75f,
    val nightModeExtraDim: Boolean = false,
    val nightModeScheduleEnabled: Boolean = false,
    val nightModeStartHour: Int = 21,
    val nightModeStartMin: Int = 0,
    val nightModeEndHour: Int = 7,
    val nightModeEndMin: Int = 0,
    // Compass
    val compassStyle: CompassStyle = CompassStyle.CLASSIC,
    val compassShowDegrees: Boolean = true,
    // Ruler
    val rulerMetric: Boolean = true,
    val rulerVertical: Boolean = true,
    val rulerEdgeRight: Boolean = true,
    val rulerWidthDp: Float = 72f,
    val rulerOpacity: Float = 0.92f,
    val rulerCalibrationFactor: Float = 1.0f,
    // Color Detector
    val colorDefaultCamera: Boolean = false,
    val colorShowHsl: Boolean = true,
    // QR Scanner
    val qrAutoCopy: Boolean = false,
    val qrSaveHistory: Boolean = true,
    val qrBeepEnabled: Boolean = true,
    // Music Search
    val musicProvider: String = "audd", // "audd" or "acrcloud"
    val musicApiKey: String = "",
    val musicHost: String = "https://api.audd.io/",
    // Pastebox
    val pasteboxAutoGrabOnOpen: Boolean = true,
    val pasteboxDefaultCategory: String = "General",
    // Speed Meter
    val speedUseMph: Boolean = false,
    val speedUpdateIntervalMs: Long = 1000L,
    // Temperature
    val tempUseFahrenheit: Boolean = false,
    val tempEnableWeather: Boolean = true,
    // Metal Detector
    val metalSensitivity: Float = 1.0f,
    val metalAlertThresholdUt: Float = 85f,
    val metalVibrationEnabled: Boolean = true,
    val metalSoundEnabled: Boolean = false
)

object IconCatalog {
    val builtinShortcutIcons: List<Pair<String, ImageVector>> = listOf(
        "sparkle" to Icons.Rounded.AutoAwesome,
        "toolbox" to Icons.Rounded.Widgets,
        "bolt" to Icons.Rounded.Bolt,
        "compass" to Icons.Rounded.Explore,
        "circle_dot" to Icons.Rounded.RadioButtonChecked,
        "grid" to Icons.Rounded.GridView,
        "layers" to Icons.Rounded.Layers,
        "apps" to Icons.Rounded.Apps,
        "star" to Icons.Rounded.Star,
        "diamond" to Icons.Rounded.Diamond,
        "tune" to Icons.Rounded.Tune,
        "hexagon" to Icons.Rounded.Hexagon
    )

    val toolIcons: Map<String, ImageVector> = mapOf(
        "sparkle" to Icons.Rounded.AutoAwesome,
        "toolbox" to Icons.Rounded.Widgets,
        "bolt" to Icons.Rounded.Bolt,
        "compass" to Icons.Rounded.Explore,
        "circle_dot" to Icons.Rounded.RadioButtonChecked,
        "grid" to Icons.Rounded.GridView,
        "layers" to Icons.Rounded.Layers,
        "apps" to Icons.Rounded.Apps,
        "star" to Icons.Rounded.Star,
        "diamond" to Icons.Rounded.Diamond,
        "tune" to Icons.Rounded.Tune,
        "hexagon" to Icons.Rounded.Hexagon,
        "calculate" to Icons.Rounded.Calculate,
        "text_select" to Icons.Rounded.TextFields,
        "translate" to Icons.Rounded.Translate,
        "crop" to Icons.Rounded.Crop,
        "screenshot" to Icons.Rounded.Screenshot,
        "flashlight" to Icons.Rounded.FlashlightOn,
        "timer" to Icons.Rounded.Timer,
        "lock" to Icons.Rounded.Lock,
        "bedtime" to Icons.Rounded.Bedtime,
        "explore" to Icons.Rounded.Explore,
        "straighten" to Icons.Rounded.Straighten,
        "colorize" to Icons.Rounded.Colorize,
        "qr_code" to Icons.Rounded.QrCodeScanner,
        "music_note" to Icons.Rounded.MusicNote,
        "content_paste" to Icons.Rounded.ContentPaste,
        "speed" to Icons.Rounded.Speed,
        "thermostat" to Icons.Rounded.Thermostat,
        "radar" to Icons.Rounded.Radar,
        "camera" to Icons.Rounded.PhotoCamera,
        "brush" to Icons.Rounded.Brush,
        "edit" to Icons.Rounded.Edit,
        "bookmark" to Icons.Rounded.Bookmark,
        "search" to Icons.Rounded.Search,
        "lightbulb" to Icons.Rounded.Lightbulb,
        "back" to Icons.AutoMirrored.Rounded.ArrowBack
    )

    fun resolve(key: String?): ImageVector =
        toolIcons[key] ?: Icons.Rounded.AutoAwesome
}
