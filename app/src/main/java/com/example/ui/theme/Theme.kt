package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import com.example.data.model.AppThemeMode

private val LightColors = lightColorScheme(
    primary = ObsidianBlack,
    onPrimary = PureWhite,
    primaryContainer = FrostedPillLight,
    onPrimaryContainer = InkPrimaryLight,
    secondary = ColorTokens.secondaryLight,
    onSecondary = PureWhite,
    secondaryContainer = ColorTokens.secondaryContainerLight,
    onSecondaryContainer = InkPrimaryLight,
    tertiary = AmberWarm,
    onTertiary = PureWhite,
    background = AlabasterBg,
    onBackground = InkPrimaryLight,
    surface = PureWhite,
    onSurface = InkPrimaryLight,
    surfaceVariant = FrostedPillLight,
    onSurfaceVariant = InkSecondaryLight,
    outline = HairlineLight,
    outlineVariant = HairlineLight,
    error = CrimsonAlert,
    onError = PureWhite
)

private val DarkColors = darkColorScheme(
    primary = InkPrimaryDark,
    onPrimary = ObsidianBlack,
    primaryContainer = CharcoalElevated,
    onPrimaryContainer = InkPrimaryDark,
    secondary = ColorTokens.secondaryDark,
    onSecondary = ObsidianBlack,
    secondaryContainer = CharcoalElevated,
    onSecondaryContainer = InkPrimaryDark,
    tertiary = AmberWarm,
    onTertiary = ObsidianBlack,
    background = ObsidianBlack,
    onBackground = InkPrimaryDark,
    surface = CharcoalSurface,
    onSurface = InkPrimaryDark,
    surfaceVariant = CharcoalElevated,
    onSurfaceVariant = InkSecondaryDark,
    outline = CharcoalBorder,
    outlineVariant = CharcoalBorder,
    error = CrimsonAlert,
    onError = PureWhite
)

private object ColorTokens {
    val secondaryLight = androidx.compose.ui.graphics.Color(0xFF3A3A40)
    val secondaryContainerLight = androidx.compose.ui.graphics.Color(0xFFE8E8E4)
    val secondaryDark = androidx.compose.ui.graphics.Color(0xFFC8C8CE)
}

val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun FloatingToolboxTheme(
    themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        AppThemeMode.LIGHT -> false
        AppThemeMode.DARK -> true
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}
