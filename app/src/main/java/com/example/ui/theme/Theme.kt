package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import com.example.data.ThemeMode

private val LightColorScheme = lightColorScheme(
    primary = Navy900,
    onPrimary = PureWhite,
    primaryContainer = SkyTint100,
    onPrimaryContainer = Navy900,
    secondary = SteelBlue600,
    onSecondary = PureWhite,
    secondaryContainer = SkyTint50,
    onSecondaryContainer = Navy800,
    tertiary = SkyAccent400,
    onTertiary = Navy950,
    background = Slate50,
    onBackground = Slate950,
    surface = PureWhite,
    onSurface = Slate950,
    surfaceVariant = Slate100,
    onSurfaceVariant = Slate600,
    surfaceContainerLowest = PureWhite,
    surfaceContainerLow = Slate50,
    surfaceContainer = Slate100,
    surfaceContainerHigh = Slate200,
    surfaceContainerHighest = Slate300,
    outline = Slate300,
    outlineVariant = Slate200,
    error = ErrorRed,
    onError = PureWhite,
    errorContainer = ErrorRedBg,
    onErrorContainer = ErrorRed
)

private val DarkColorScheme = darkColorScheme(
    primary = SkyAccent400,
    onPrimary = Navy950,
    primaryContainer = Navy800,
    onPrimaryContainer = SkyTint100,
    secondary = SteelBlue500,
    onSecondary = PureWhite,
    secondaryContainer = Navy700,
    onSecondaryContainer = SkyTint100,
    tertiary = SkyAccent400,
    onTertiary = Navy950,
    background = Navy950,
    onBackground = Slate100,
    surface = ColorTokens.DarkCard,
    onSurface = Slate100,
    surfaceVariant = ColorTokens.DarkCardElevated,
    onSurfaceVariant = Slate300,
    surfaceContainerLowest = Navy950,
    surfaceContainerLow = Navy900,
    surfaceContainer = ColorTokens.DarkCard,
    surfaceContainerHigh = ColorTokens.DarkCardElevated,
    surfaceContainerHighest = Navy700,
    outline = Slate600,
    outlineVariant = Navy700,
    error = ErrorRedDark,
    onError = Navy950,
    errorContainer = ErrorRedDarkBg,
    onErrorContainer = ErrorRedDark
)

private object ColorTokens {
    val DarkCard = androidx.compose.ui.graphics.Color(0xFF0E2038)
    val DarkCardElevated = androidx.compose.ui.graphics.Color(0xFF162C4A)
}

val IndustrialShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(22.dp)
)

@Composable
fun ShaieInspectTheme(
    themeMode: ThemeMode = ThemeMode.LIGHT,
    content: @Composable () -> Unit
) {
    val useDark = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    MaterialTheme(
        colorScheme = if (useDark) DarkColorScheme else LightColorScheme,
        typography = Typography,
        shapes = IndustrialShapes,
        content = content
    )
}
