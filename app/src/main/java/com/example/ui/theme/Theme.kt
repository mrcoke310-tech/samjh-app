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

enum class ThemePreference {
    SYSTEM, LIGHT, DARK
}

private val LightColors = lightColorScheme(
    primary = DeepPurple,
    onPrimary = Color.White,
    primaryContainer = DeepPurpleSoft,
    onPrimaryContainer = Color(0xFF2E1065),
    secondary = ElectricBlue,
    onSecondary = Color.White,
    secondaryContainer = ElectricBlueSoft,
    onSecondaryContainer = Color(0xFF1E3A8A),
    tertiary = NeonTeal,
    onTertiary = Color.White,
    background = LightBackground,
    onBackground = LightOnSurface,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceMuted,
    surfaceContainerLow = LightSurfaceElevated,
    surfaceContainer = LightSurfaceVariant,
    outline = LightOutline,
    outlineVariant = LightOutline,
    error = RoseError,
    onError = Color.White
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFA78BFA),
    onPrimary = Color(0xFF19073F),
    primaryContainer = DeepPurpleDarkContainer,
    onPrimaryContainer = Color(0xFFEDE9FE),
    secondary = Color(0xFF60A5FA),
    onSecondary = Color(0xFF082052),
    secondaryContainer = ElectricBlueDarkContainer,
    onSecondaryContainer = Color(0xFFDBEAFE),
    tertiary = CyanAccent,
    onTertiary = Color(0xFF042638),
    background = DarkBackground,
    onBackground = DarkOnSurface,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceMuted,
    surfaceContainerLow = DarkSurface,
    surfaceContainer = DarkSurfaceVariant,
    surfaceContainerHigh = DarkSurfaceElevated,
    outline = DarkOutline,
    outlineVariant = DarkOutline,
    error = Color(0xFFFCA5A5),
    onError = Color(0xFF5C0A0A)
)

val SamajhShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun SamajhAITheme(
    themePreference: ThemePreference = ThemePreference.SYSTEM,
    isUrdu: Boolean = false,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themePreference) {
        ThemePreference.SYSTEM -> isSystemInDarkTheme()
        ThemePreference.LIGHT -> false
        ThemePreference.DARK -> true
    }

    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = samajhTypography(isUrdu = isUrdu),
        shapes = SamajhShapes,
        content = content
    )
}
