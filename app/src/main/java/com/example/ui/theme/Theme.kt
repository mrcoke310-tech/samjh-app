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
    primary = AuroraJade,
    onPrimary = Color.White,
    primaryContainer = AuroraJadeSoft,
    onPrimaryContainer = Color(0xFF04322B),
    secondary = CelestialAzure,
    onSecondary = Color.White,
    secondaryContainer = CelestialAzureSoft,
    onSecondaryContainer = Color(0xFF092F4A),
    tertiary = DiamondGold,
    onTertiary = Color.White,
    tertiaryContainer = DiamondGoldSoft,
    onTertiaryContainer = Color(0xFF451A03),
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
    primary = AuroraJadeBright,
    onPrimary = Color(0xFF022620),
    primaryContainer = AuroraJadeDarkContainer,
    onPrimaryContainer = Color(0xFFD6F7F0),
    secondary = CelestialAzureBright,
    onSecondary = Color(0xFF05243A),
    secondaryContainer = CelestialAzureDarkContainer,
    onSecondaryContainer = Color(0xFFDDF3FE),
    tertiary = DiamondGoldBright,
    onTertiary = Color(0xFF311B00),
    tertiaryContainer = DiamondGoldDarkContainer,
    onTertiaryContainer = Color(0xFFFEF3C7),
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
