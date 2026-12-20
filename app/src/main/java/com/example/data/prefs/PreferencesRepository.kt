package com.example.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.*
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException

private val Context.toolboxDataStore: DataStore<Preferences> by preferencesDataStore(name = "toolbox_prefs")

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        // Shortcut
        val SERVICE_ENABLED = booleanPreferencesKey("service_enabled")
        val SHORTCUT_ICON = stringPreferencesKey("shortcut_icon")
        val SHORTCUT_IMAGE_PATH = stringPreferencesKey("shortcut_image_path")
        val SHORTCUT_SIZE = floatPreferencesKey("shortcut_size")
        val SHORTCUT_BG = longPreferencesKey("shortcut_bg")
        val SHORTCUT_ICON_COLOR = longPreferencesKey("shortcut_icon_color")
        val SHORTCUT_OPACITY = floatPreferencesKey("shortcut_opacity")
        val SHORTCUT_BORDER_W = floatPreferencesKey("shortcut_border_w")
        val SHORTCUT_BORDER_C = longPreferencesKey("shortcut_border_c")
        val SHORTCUT_SHADOW = booleanPreferencesKey("shortcut_shadow")
        val SHORTCUT_VIBRATE = booleanPreferencesKey("shortcut_vibrate")
        val SHORTCUT_POS_X = floatPreferencesKey("shortcut_pos_x")
        val SHORTCUT_POS_Y = floatPreferencesKey("shortcut_pos_y")
        val SHORTCUT_SNAP = booleanPreferencesKey("shortcut_snap")
        // Menu
        val MENU_LAYOUT = stringPreferencesKey("menu_layout")
        val MENU_ICON_SIZE = floatPreferencesKey("menu_icon_size")
        val MENU_ICON_SPACING = floatPreferencesKey("menu_icon_spacing")
        val MENU_ANIM_SPEED = intPreferencesKey("menu_anim_speed")
        val MENU_ANIM_STYLE = stringPreferencesKey("menu_anim_style")
        val MENU_BG = longPreferencesKey("menu_bg")
        val MENU_ICON_BG = longPreferencesKey("menu_icon_bg")
        val MENU_ICON_TINT = longPreferencesKey("menu_icon_tint")
        val MENU_TRANSPARENCY = floatPreferencesKey("menu_transparency")
        val MENU_SHADOW = booleanPreferencesKey("menu_shadow")
        val MENU_BORDER_W = floatPreferencesKey("menu_border_w")
        val MENU_BORDER_C = longPreferencesKey("menu_border_c")
        val MENU_SCROLL_DIR = stringPreferencesKey("menu_scroll_dir")
        val MENU_MAX_VISIBLE = intPreferencesKey("menu_max_visible")
        val MENU_EXPANSION_DIR = stringPreferencesKey("menu_expansion_dir")
        // Tools JSON
        val TOOLS_JSON = stringPreferencesKey("tools_json")
        // Tool settings
        val CALC_THEME = stringPreferencesKey("calc_theme")
        val CALC_BTN_SCALE = floatPreferencesKey("calc_btn_scale")
        val CALC_SOUND = booleanPreferencesKey("calc_sound")
        val CALC_HISTORY = booleanPreferencesKey("calc_history")

        val TRANS_SOURCE = stringPreferencesKey("trans_source")
        val TRANS_TARGET = stringPreferencesKey("trans_target")
        val TRANS_AUTO_DETECT = booleanPreferencesKey("trans_auto_detect")
        val TRANS_OFFLINE = booleanPreferencesKey("trans_offline")
        val TRANS_PROVIDER = stringPreferencesKey("trans_provider")
        val TRANS_HISTORY = booleanPreferencesKey("trans_history")

        val TEXT_PREFER_OCR = booleanPreferencesKey("text_prefer_ocr")
        val TEXT_AUTO_COPY = booleanPreferencesKey("text_auto_copy")

        val CAP_HIDE_BUBBLE = booleanPreferencesKey("cap_hide_bubble")
        val CAP_HIDE_NIGHT = booleanPreferencesKey("cap_hide_night")
        val CAP_FORMAT = stringPreferencesKey("cap_format")

        val TORCH_BRIGHTNESS = floatPreferencesKey("torch_brightness")

        val TIMER_DEFAULT_SEC = intPreferencesKey("timer_default_sec")
        val TIMER_SOUND = booleanPreferencesKey("timer_sound")
        val TIMER_VIBRATE = booleanPreferencesKey("timer_vibrate")
        val TIMER_ALARM_VOLUME = floatPreferencesKey("timer_alarm_volume")

        val SCREEN_LOCK_METHOD = stringPreferencesKey("screen_lock_method")

        val NIGHT_ENABLED = booleanPreferencesKey("night_enabled")
        val NIGHT_INTENSITY = floatPreferencesKey("night_intensity")
        val NIGHT_WARMTH = floatPreferencesKey("night_warmth")
        val NIGHT_EXTRA_DIM = booleanPreferencesKey("night_extra_dim")
        val NIGHT_SCHED_ENABLED = booleanPreferencesKey("night_sched_enabled")
        val NIGHT_START_H = intPreferencesKey("night_start_h")
        val NIGHT_START_M = intPreferencesKey("night_start_m")
        val NIGHT_END_H = intPreferencesKey("night_end_h")
        val NIGHT_END_M = intPreferencesKey("night_end_m")

        val COMPASS_STYLE = stringPreferencesKey("compass_style")
        val COMPASS_DEGREES = booleanPreferencesKey("compass_degrees")

        val RULER_METRIC = booleanPreferencesKey("ruler_metric")
        val RULER_VERTICAL = booleanPreferencesKey("ruler_vertical")
        val RULER_EDGE_RIGHT = booleanPreferencesKey("ruler_edge_right")
        val RULER_WIDTH_DP = floatPreferencesKey("ruler_width_dp")
        val RULER_OPACITY = floatPreferencesKey("ruler_opacity")
        val RULER_CAL = floatPreferencesKey("ruler_cal")

        val COLOR_DEF_CAM = booleanPreferencesKey("color_def_cam")
        val COLOR_SHOW_HSL = booleanPreferencesKey("color_show_hsl")

        val QR_AUTO_COPY = booleanPreferencesKey("qr_auto_copy")
        val QR_SAVE_HIST = booleanPreferencesKey("qr_save_hist")
        val QR_BEEP = booleanPreferencesKey("qr_beep")

        val MUSIC_PROVIDER = stringPreferencesKey("music_provider")
        val MUSIC_API_KEY = stringPreferencesKey("music_api_key")
        val MUSIC_HOST = stringPreferencesKey("music_host")

        val PASTE_AUTO_GRAB = booleanPreferencesKey("paste_auto_grab")
        val PASTE_DEF_CAT = stringPreferencesKey("paste_def_cat")

        val SPEED_MPH = booleanPreferencesKey("speed_mph")
        val SPEED_INTERVAL = longPreferencesKey("speed_interval")

        val TEMP_FAHRENHEIT = booleanPreferencesKey("temp_fahrenheit")
        val TEMP_WEATHER = booleanPreferencesKey("temp_weather")

        val METAL_SENS = floatPreferencesKey("metal_sens")
        val METAL_THRESH = floatPreferencesKey("metal_thresh")
        val METAL_VIB = booleanPreferencesKey("metal_vib")
        val METAL_SOUND = booleanPreferencesKey("metal_sound")
    }

    val preferencesFlow: Flow<ToolboxPreferences> = context.toolboxDataStore.data
        .catch { e ->
            if (e is IOException) emit(emptyPreferences()) else throw e
        }
        .map { p ->
            ToolboxPreferences(
                themeMode = enumOrDefault(p[Keys.THEME_MODE], AppThemeMode.SYSTEM),
                shortcut = ShortcutSettings(
                    serviceEnabled = p[Keys.SERVICE_ENABLED] ?: false,
                    iconKey = p[Keys.SHORTCUT_ICON] ?: "sparkle",
                    customImagePath = p[Keys.SHORTCUT_IMAGE_PATH]?.takeIf { it.isNotBlank() },
                    sizeDp = p[Keys.SHORTCUT_SIZE] ?: 56f,
                    bgColorArgb = p[Keys.SHORTCUT_BG] ?: 0xFF0B0B0CL,
                    iconColorArgb = p[Keys.SHORTCUT_ICON_COLOR] ?: 0xFFFFFFFFL,
                    opacity = p[Keys.SHORTCUT_OPACITY] ?: 0.96f,
                    borderWidthDp = p[Keys.SHORTCUT_BORDER_W] ?: 0f,
                    borderColorArgb = p[Keys.SHORTCUT_BORDER_C] ?: 0x44FFFFFFL,
                    shadowEnabled = p[Keys.SHORTCUT_SHADOW] ?: true,
                    vibrationEnabled = p[Keys.SHORTCUT_VIBRATE] ?: true,
                    posXFraction = p[Keys.SHORTCUT_POS_X] ?: 0.90f,
                    posYFraction = p[Keys.SHORTCUT_POS_Y] ?: 0.50f,
                    snapToEdge = p[Keys.SHORTCUT_SNAP] ?: true
                ),
                menu = MenuSettings(
                    layoutMode = enumOrDefault(p[Keys.MENU_LAYOUT], MenuLayoutMode.AUTO),
                    iconSizeDp = p[Keys.MENU_ICON_SIZE] ?: 48f,
                    iconSpacingDp = p[Keys.MENU_ICON_SPACING] ?: 10f,
                    animationSpeedMs = p[Keys.MENU_ANIM_SPEED] ?: 280,
                    animationStyle = enumOrDefault(p[Keys.MENU_ANIM_STYLE], AnimationStyle.SPRING_BOUNCE),
                    menuBgArgb = p[Keys.MENU_BG] ?: 0x00000000L,
                    iconBgArgb = p[Keys.MENU_ICON_BG] ?: 0xF0EDEDEA,
                    iconTintArgb = p[Keys.MENU_ICON_TINT] ?: 0xFF111113L,
                    transparency = p[Keys.MENU_TRANSPARENCY] ?: 0.96f,
                    shadowEnabled = p[Keys.MENU_SHADOW] ?: true,
                    borderWidthDp = p[Keys.MENU_BORDER_W] ?: 0.5f,
                    borderColorArgb = p[Keys.MENU_BORDER_C] ?: 0x22000000L,
                    scrollDirection = enumOrDefault(p[Keys.MENU_SCROLL_DIR], ScrollDirection.VERTICAL),
                    maxVisibleIcons = p[Keys.MENU_MAX_VISIBLE] ?: 7,
                    expansionDirection = enumOrDefault(p[Keys.MENU_EXPANSION_DIR], ExpansionDirection.AUTO)
                ),
                tools = decodeTools(p[Keys.TOOLS_JSON]),
                calcTheme = enumOrDefault(p[Keys.CALC_THEME], CalculatorTheme.LIGHT),
                calcButtonScale = p[Keys.CALC_BTN_SCALE] ?: 1.0f,
                calcSoundEnabled = p[Keys.CALC_SOUND] ?: false,
                calcHistoryEnabled = p[Keys.CALC_HISTORY] ?: true,
                translateSourceLang = p[Keys.TRANS_SOURCE] ?: "auto",
                translateTargetLang = p[Keys.TRANS_TARGET] ?: "bn",
                translateAutoDetect = p[Keys.TRANS_AUTO_DETECT] ?: true,
                translatePreferOffline = p[Keys.TRANS_OFFLINE] ?: true,
                translateProvider = p[Keys.TRANS_PROVIDER] ?: "mlkit",
                translateHistoryEnabled = p[Keys.TRANS_HISTORY] ?: true,
                textSelectPreferOcr = p[Keys.TEXT_PREFER_OCR] ?: true,
                textSelectAutoCopy = p[Keys.TEXT_AUTO_COPY] ?: false,
                captureHideBubble = p[Keys.CAP_HIDE_BUBBLE] ?: true,
                captureHideNightMode = p[Keys.CAP_HIDE_NIGHT] ?: true,
                captureFormat = p[Keys.CAP_FORMAT] ?: "PNG",
                torchBrightness = p[Keys.TORCH_BRIGHTNESS] ?: 1.0f,
                timerDefaultSeconds = p[Keys.TIMER_DEFAULT_SEC] ?: 300,
                timerSoundEnabled = p[Keys.TIMER_SOUND] ?: true,
                timerVibrationEnabled = p[Keys.TIMER_VIBRATE] ?: true,
                timerAlarmVolume = (p[Keys.TIMER_ALARM_VOLUME] ?: 0.9f).coerceIn(0.05f, 1.0f),
                screenLockMethod = enumOrDefault(p[Keys.SCREEN_LOCK_METHOD], ScreenLockMethod.AUTO),
                nightModeEnabled = p[Keys.NIGHT_ENABLED] ?: false,
                nightModeIntensity = (p[Keys.NIGHT_INTENSITY] ?: 0.35f).coerceIn(0.05f, 0.78f),
                nightModeWarmth = p[Keys.NIGHT_WARMTH] ?: 0.75f,
                nightModeExtraDim = p[Keys.NIGHT_EXTRA_DIM] ?: false,
                nightModeScheduleEnabled = p[Keys.NIGHT_SCHED_ENABLED] ?: false,
                nightModeStartHour = p[Keys.NIGHT_START_H] ?: 21,
                nightModeStartMin = p[Keys.NIGHT_START_M] ?: 0,
                nightModeEndHour = p[Keys.NIGHT_END_H] ?: 7,
                nightModeEndMin = p[Keys.NIGHT_END_M] ?: 0,
                compassStyle = enumOrDefault(p[Keys.COMPASS_STYLE], CompassStyle.CLASSIC),
                compassShowDegrees = p[Keys.COMPASS_DEGREES] ?: true,
                rulerMetric = p[Keys.RULER_METRIC] ?: true,
                rulerVertical = p[Keys.RULER_VERTICAL] ?: true,
                rulerEdgeRight = p[Keys.RULER_EDGE_RIGHT] ?: true,
                rulerWidthDp = (p[Keys.RULER_WIDTH_DP] ?: 72f).coerceIn(48f, 120f),
                rulerOpacity = (p[Keys.RULER_OPACITY] ?: 0.92f).coerceIn(0.35f, 1.0f),
                rulerCalibrationFactor = p[Keys.RULER_CAL] ?: 1.0f,
                colorDefaultCamera = p[Keys.COLOR_DEF_CAM] ?: false,
                colorShowHsl = p[Keys.COLOR_SHOW_HSL] ?: true,
                qrAutoCopy = p[Keys.QR_AUTO_COPY] ?: false,
                qrSaveHistory = p[Keys.QR_SAVE_HIST] ?: true,
                qrBeepEnabled = p[Keys.QR_BEEP] ?: true,
                musicProvider = p[Keys.MUSIC_PROVIDER] ?: "audd",
                musicApiKey = p[Keys.MUSIC_API_KEY] ?: "",
                musicHost = p[Keys.MUSIC_HOST] ?: "https://api.audd.io/",
                pasteboxAutoGrabOnOpen = p[Keys.PASTE_AUTO_GRAB] ?: true,
                pasteboxDefaultCategory = p[Keys.PASTE_DEF_CAT] ?: "General",
                speedUseMph = p[Keys.SPEED_MPH] ?: false,
                speedUpdateIntervalMs = p[Keys.SPEED_INTERVAL] ?: 1000L,
                tempUseFahrenheit = p[Keys.TEMP_FAHRENHEIT] ?: false,
                tempEnableWeather = p[Keys.TEMP_WEATHER] ?: true,
                metalSensitivity = p[Keys.METAL_SENS] ?: 1.0f,
                metalAlertThresholdUt = p[Keys.METAL_THRESH] ?: 85f,
                metalVibrationEnabled = p[Keys.METAL_VIB] ?: true,
                metalSoundEnabled = p[Keys.METAL_SOUND] ?: false
            )
        }

    suspend fun update(block: (MutablePreferences) -> Unit) {
        context.toolboxDataStore.edit(block)
    }

    suspend fun setThemeMode(mode: AppThemeMode) = update { it[Keys.THEME_MODE] = mode.name }
    suspend fun setServiceEnabled(enabled: Boolean) = update { it[Keys.SERVICE_ENABLED] = enabled }

    suspend fun updateShortcut(transform: (ShortcutSettings) -> ShortcutSettings, current: ShortcutSettings) {
        val s = transform(current)
        update {
            it[Keys.SERVICE_ENABLED] = s.serviceEnabled
            it[Keys.SHORTCUT_ICON] = s.iconKey
            it[Keys.SHORTCUT_IMAGE_PATH] = s.customImagePath.orEmpty()
            it[Keys.SHORTCUT_SIZE] = s.sizeDp.coerceIn(42f, 84f)
            it[Keys.SHORTCUT_BG] = s.bgColorArgb
            it[Keys.SHORTCUT_ICON_COLOR] = s.iconColorArgb
            it[Keys.SHORTCUT_OPACITY] = s.opacity.coerceIn(0.35f, 1.0f)
            it[Keys.SHORTCUT_BORDER_W] = s.borderWidthDp.coerceIn(0f, 6f)
            it[Keys.SHORTCUT_BORDER_C] = s.borderColorArgb
            it[Keys.SHORTCUT_SHADOW] = s.shadowEnabled
            it[Keys.SHORTCUT_VIBRATE] = s.vibrationEnabled
            it[Keys.SHORTCUT_POS_X] = s.posXFraction.coerceIn(0f, 1f)
            it[Keys.SHORTCUT_POS_Y] = s.posYFraction.coerceIn(0.05f, 0.95f)
            it[Keys.SHORTCUT_SNAP] = s.snapToEdge
        }
    }

    suspend fun updateShortcutPosition(xFrac: Float, yFrac: Float) = update {
        it[Keys.SHORTCUT_POS_X] = xFrac.coerceIn(0f, 1f)
        it[Keys.SHORTCUT_POS_Y] = yFrac.coerceIn(0.05f, 0.95f)
    }

    suspend fun updateMenu(transform: (MenuSettings) -> MenuSettings, current: MenuSettings) {
        val m = transform(current)
        update {
            it[Keys.MENU_LAYOUT] = m.layoutMode.name
            it[Keys.MENU_ICON_SIZE] = m.iconSizeDp.coerceIn(40f, 64f)
            it[Keys.MENU_ICON_SPACING] = m.iconSpacingDp.coerceIn(4f, 22f)
            it[Keys.MENU_ANIM_SPEED] = m.animationSpeedMs.coerceIn(120, 600)
            it[Keys.MENU_ANIM_STYLE] = m.animationStyle.name
            it[Keys.MENU_BG] = m.menuBgArgb
            it[Keys.MENU_ICON_BG] = m.iconBgArgb
            it[Keys.MENU_ICON_TINT] = m.iconTintArgb
            it[Keys.MENU_TRANSPARENCY] = m.transparency.coerceIn(0.45f, 1.0f)
            it[Keys.MENU_SHADOW] = m.shadowEnabled
            it[Keys.MENU_BORDER_W] = m.borderWidthDp.coerceIn(0f, 4f)
            it[Keys.MENU_BORDER_C] = m.borderColorArgb
            it[Keys.MENU_SCROLL_DIR] = m.scrollDirection.name
            it[Keys.MENU_MAX_VISIBLE] = m.maxVisibleIcons.coerceIn(4, 12)
            it[Keys.MENU_EXPANSION_DIR] = m.expansionDirection.name
        }
    }

    suspend fun saveTools(tools: List<ToolItemConfig>) = update {
        it[Keys.TOOLS_JSON] = encodeTools(tools.sortedBy { t -> t.order })
    }

    suspend fun saveNightMode(
        enabled: Boolean? = null,
        intensity: Float? = null,
        warmth: Float? = null,
        extraDim: Boolean? = null,
        scheduleEnabled: Boolean? = null,
        startHour: Int? = null,
        startMin: Int? = null,
        endHour: Int? = null,
        endMin: Int? = null
    ) = update {
        enabled?.let { v -> it[Keys.NIGHT_ENABLED] = v }
        intensity?.let { v -> it[Keys.NIGHT_INTENSITY] = v.coerceIn(0.05f, 0.78f) }
        warmth?.let { v -> it[Keys.NIGHT_WARMTH] = v.coerceIn(0f, 1f) }
        extraDim?.let { v -> it[Keys.NIGHT_EXTRA_DIM] = v }
        scheduleEnabled?.let { v -> it[Keys.NIGHT_SCHED_ENABLED] = v }
        startHour?.let { v -> it[Keys.NIGHT_START_H] = v.coerceIn(0, 23) }
        startMin?.let { v -> it[Keys.NIGHT_START_M] = v.coerceIn(0, 59) }
        endHour?.let { v -> it[Keys.NIGHT_END_H] = v.coerceIn(0, 23) }
        endMin?.let { v -> it[Keys.NIGHT_END_M] = v.coerceIn(0, 59) }
    }

    suspend fun saveToolPrefs(block: ToolPrefsEditor.() -> Unit) {
        val editor = ToolPrefsEditor()
        editor.block()
        update { prefs -> editor.apply(prefs) }
    }

    inner class ToolPrefsEditor {
        private val actions = mutableListOf<(MutablePreferences) -> Unit>()
        fun calcTheme(v: CalculatorTheme) { actions += { it[Keys.CALC_THEME] = v.name } }
        fun calcButtonScale(v: Float) { actions += { it[Keys.CALC_BTN_SCALE] = v.coerceIn(0.8f, 1.25f) } }
        fun calcSound(v: Boolean) { actions += { it[Keys.CALC_SOUND] = v } }
        fun calcHistory(v: Boolean) { actions += { it[Keys.CALC_HISTORY] = v } }

        fun transSource(v: String) { actions += { it[Keys.TRANS_SOURCE] = v } }
        fun transTarget(v: String) { actions += { it[Keys.TRANS_TARGET] = v } }
        fun transAutoDetect(v: Boolean) { actions += { it[Keys.TRANS_AUTO_DETECT] = v } }
        fun transOffline(v: Boolean) { actions += { it[Keys.TRANS_OFFLINE] = v } }
        fun transProvider(v: String) { actions += { it[Keys.TRANS_PROVIDER] = v } }
        fun transHistory(v: Boolean) { actions += { it[Keys.TRANS_HISTORY] = v } }

        fun textPreferOcr(v: Boolean) { actions += { it[Keys.TEXT_PREFER_OCR] = v } }
        fun textAutoCopy(v: Boolean) { actions += { it[Keys.TEXT_AUTO_COPY] = v } }

        fun captureHideBubble(v: Boolean) { actions += { it[Keys.CAP_HIDE_BUBBLE] = v } }
        fun captureHideNight(v: Boolean) { actions += { it[Keys.CAP_HIDE_NIGHT] = v } }
        fun captureFormat(v: String) { actions += { it[Keys.CAP_FORMAT] = v } }

        fun torchBrightness(v: Float) { actions += { it[Keys.TORCH_BRIGHTNESS] = v.coerceIn(0.1f, 1f) } }

        fun timerDefaultSeconds(v: Int) { actions += { it[Keys.TIMER_DEFAULT_SEC] = v.coerceIn(1, 359999) } }
        fun timerSound(v: Boolean) { actions += { it[Keys.TIMER_SOUND] = v } }
        fun timerVibrate(v: Boolean) { actions += { it[Keys.TIMER_VIBRATE] = v } }
        fun timerAlarmVolume(v: Float) { actions += { it[Keys.TIMER_ALARM_VOLUME] = v.coerceIn(0.05f, 1.0f) } }

        fun screenLockMethod(v: ScreenLockMethod) { actions += { it[Keys.SCREEN_LOCK_METHOD] = v.name } }

        fun compassStyle(v: CompassStyle) { actions += { it[Keys.COMPASS_STYLE] = v.name } }
        fun compassDegrees(v: Boolean) { actions += { it[Keys.COMPASS_DEGREES] = v } }

        fun rulerMetric(v: Boolean) { actions += { it[Keys.RULER_METRIC] = v } }
        fun rulerVertical(v: Boolean) { actions += { it[Keys.RULER_VERTICAL] = v } }
        fun rulerEdgeRight(v: Boolean) { actions += { it[Keys.RULER_EDGE_RIGHT] = v } }
        fun rulerWidthDp(v: Float) { actions += { it[Keys.RULER_WIDTH_DP] = v.coerceIn(48f, 120f) } }
        fun rulerOpacity(v: Float) { actions += { it[Keys.RULER_OPACITY] = v.coerceIn(0.35f, 1.0f) } }
        fun rulerCalibration(v: Float) { actions += { it[Keys.RULER_CAL] = v.coerceIn(0.5f, 1.8f) } }

        fun colorDefaultCamera(v: Boolean) { actions += { it[Keys.COLOR_DEF_CAM] = v } }
        fun colorShowHsl(v: Boolean) { actions += { it[Keys.COLOR_SHOW_HSL] = v } }

        fun qrAutoCopy(v: Boolean) { actions += { it[Keys.QR_AUTO_COPY] = v } }
        fun qrSaveHistory(v: Boolean) { actions += { it[Keys.QR_SAVE_HIST] = v } }
        fun qrBeep(v: Boolean) { actions += { it[Keys.QR_BEEP] = v } }

        fun musicProvider(v: String) { actions += { it[Keys.MUSIC_PROVIDER] = v } }
        fun musicApiKey(v: String) { actions += { it[Keys.MUSIC_API_KEY] = v } }
        fun musicHost(v: String) { actions += { it[Keys.MUSIC_HOST] = v } }

        fun pasteboxAutoGrab(v: Boolean) { actions += { it[Keys.PASTE_AUTO_GRAB] = v } }
        fun pasteboxCategory(v: String) { actions += { it[Keys.PASTE_DEF_CAT] = v } }

        fun speedUseMph(v: Boolean) { actions += { it[Keys.SPEED_MPH] = v } }
        fun speedInterval(v: Long) { actions += { it[Keys.SPEED_INTERVAL] = v.coerceIn(500L, 5000L) } }

        fun tempUseFahrenheit(v: Boolean) { actions += { it[Keys.TEMP_FAHRENHEIT] = v } }
        fun tempEnableWeather(v: Boolean) { actions += { it[Keys.TEMP_WEATHER] = v } }

        fun metalSensitivity(v: Float) { actions += { it[Keys.METAL_SENS] = v.coerceIn(0.5f, 2.0f) } }
        fun metalThreshold(v: Float) { actions += { it[Keys.METAL_THRESH] = v.coerceIn(40f, 250f) } }
        fun metalVibrate(v: Boolean) { actions += { it[Keys.METAL_VIB] = v } }
        fun metalSound(v: Boolean) { actions += { it[Keys.METAL_SOUND] = v } }

        fun apply(prefs: MutablePreferences) { actions.forEach { it(prefs) } }
    }

    suspend fun resetToolSettings(toolId: ToolId) = saveToolPrefs {
        when (toolId) {
            ToolId.CALCULATOR -> {
                calcTheme(CalculatorTheme.LIGHT); calcButtonScale(1.0f); calcSound(false); calcHistory(true)
            }
            ToolId.TEXT_SELECT_COPY -> { textPreferOcr(true); textAutoCopy(false) }
            ToolId.TEXT_TRANSLATE -> {
                transSource("auto"); transTarget("bn"); transAutoDetect(true); transOffline(true)
                transProvider("mlkit"); transHistory(true)
            }
            ToolId.SELECTION_SCREENSHOT, ToolId.FULL_SCREENSHOT -> {
                captureHideBubble(true); captureHideNight(true); captureFormat("PNG")
            }
            ToolId.TORCH -> torchBrightness(1.0f)
            ToolId.TIMER -> { timerDefaultSeconds(300); timerSound(true); timerVibrate(true); timerAlarmVolume(0.9f) }
            ToolId.SCREEN_LOCK -> screenLockMethod(ScreenLockMethod.AUTO)
            ToolId.NIGHT_MODE -> Unit // Handled via saveNightMode
            ToolId.COMPASS -> { compassStyle(CompassStyle.CLASSIC); compassDegrees(true) }
            ToolId.RULER -> {
                rulerMetric(true); rulerVertical(true); rulerEdgeRight(true)
                rulerWidthDp(72f); rulerOpacity(0.92f); rulerCalibration(1.0f)
            }
            ToolId.COLOR_DETECTOR -> { colorDefaultCamera(false); colorShowHsl(true) }
            ToolId.QR_SCANNER -> { qrAutoCopy(false); qrSaveHistory(true); qrBeep(true) }
            ToolId.MUSIC_SEARCH -> { musicProvider("audd"); musicApiKey(""); musicHost("https://api.audd.io/") }
            ToolId.PASTEBOX -> { pasteboxAutoGrab(true); pasteboxCategory("General") }
            ToolId.SPEED_METER -> { speedUseMph(false); speedInterval(1000L) }
            ToolId.TEMPERATURE -> { tempUseFahrenheit(false); tempEnableWeather(true) }
            ToolId.METAL_DETECTOR -> { metalSensitivity(1.0f); metalThreshold(85f); metalVibrate(true); metalSound(false) }
        }
        if (toolId == ToolId.NIGHT_MODE) {
            // reset handled by caller
        }
    }

    private fun encodeTools(list: List<ToolItemConfig>): String {
        val arr = JSONArray()
        list.forEach { t ->
            arr.put(JSONObject().apply {
                put("id", t.toolId.name)
                put("enabled", t.enabled)
                put("order", t.order)
                put("favorite", t.isFavorite)
                put("icon", t.customIconKey ?: "")
            })
        }
        return arr.toString()
    }

    private fun decodeTools(json: String?): List<ToolItemConfig> {
        val defaults = ToolId.entries.associateBy { it.name }
        val result = mutableMapOf<ToolId, ToolItemConfig>()
        if (!json.isNullOrBlank()) {
            runCatching {
                val arr = JSONArray(json)
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val id = defaults[obj.optString("id")] ?: continue
                    val customIcon = obj.optString("icon").takeIf { it.isNotBlank() }
                    result[id] = ToolItemConfig(
                        toolId = id,
                        enabled = obj.optBoolean("enabled", true),
                        order = obj.optInt("order", id.defaultOrder),
                        isFavorite = obj.optBoolean("favorite", id.defaultOrder < 6),
                        customIconKey = customIcon
                    )
                }
            }
        }
        // Ensure all 18 tools are always present
        ToolId.entries.forEach { id ->
            if (!result.containsKey(id)) {
                result[id] = ToolItemConfig(id, order = result.size.coerceAtLeast(id.defaultOrder))
            }
        }
        return result.values.sortedBy { it.order }.mapIndexed { idx, item -> item.copy(order = idx) }
    }

    private inline fun <reified T : Enum<T>> enumOrDefault(raw: String?, fallback: T): T =
        raw?.let { name -> runCatching { enumValueOf<T>(name) }.getOrNull() } ?: fallback
}
