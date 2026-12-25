package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.data.model.AppThemeMode

private val DarkColors = darkColorScheme(
    primary = CyberCyan,
    onPrimary = Color(0xFF001D29),
    primaryContainer = Color(0xFF003B4D),
    onPrimaryContainer = CyberCyanSoft,
    secondary = SignalEmerald,
    onSecondary = Color(0xFF002112),
    secondaryContainer = Color(0xFF073A24),
    onSecondaryContainer = Color(0xFF9DF7CA),
    tertiary = WarningAmber,
    onTertiary = Color(0xFF2B1900),
    tertiaryContainer = Color(0xFF472B00),
    onTertiaryContainer = Color(0xFFFFDDA6),
    error = CriticalCoral,
    onError = Color(0xFF330009),
    background = DarkBackground,
    onBackground = DarkOnSurface,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceMuted,
    outline = DarkOutline,
    outlineVariant = DarkOutlineSubtle,
    surfaceContainerLowest = DarkBackground,
    surfaceContainerLow = DarkSurface,
    surfaceContainer = DarkSurfaceVariant,
    surfaceContainerHigh = DarkSurfaceHigh,
    surfaceContainerHighest = Color(0xFF223152)
)

private val LightColors = lightColorScheme(
    primary = CyberCyanDark,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFCDEFFF),
    onPrimaryContainer = Color(0xFF002633),
    secondary = SignalEmeraldDark,
    secondaryContainer = Color(0xFFC9FBE2),
    onSecondaryContainer = Color(0xFF002B16),
    tertiary = WarningAmberDark,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFFE5BE),
    onTertiaryContainer = Color(0xFF331D00),
    error = Color(0xFFD62839),
    onError = Color.White,
    background = LightBackground,
    onBackground = LightOnSurface,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceMuted,
    outline = LightOutline,
    outlineVariant = Color(0xFFD5E1F0),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF7FAFE),
    surfaceContainer = LightSurfaceVariant,
    surfaceContainerHigh = LightSurfaceHigh,
    surfaceContainerHighest = Color(0xFFCFDDF2)
)

val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun NetToolsTheme(
    themeMode: AppThemeMode = AppThemeMode.DARK,
    content: @Composable () -> Unit
) {
    val useDark = when (themeMode) {
        AppThemeMode.DARK -> true
        AppThemeMode.LIGHT -> false
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    MaterialTheme(
        colorScheme = if (useDark) DarkColors else LightColors,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}
