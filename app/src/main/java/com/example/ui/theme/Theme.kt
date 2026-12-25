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

private val LightColors = lightColorScheme(
    primary = GlassBlue,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD8EBFF),
    onPrimaryContainer = Color(0xFF003266),
    secondary = GlassIndigo,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE3E2FF),
    onSecondaryContainer = Color(0xFF1F1C63),
    tertiary = GlassViolet,
    onTertiary = Color.White,
    background = LightBgTop,
    onBackground = LightInk,
    surface = LightSurface,
    onSurface = LightInk,
    surfaceVariant = Color(0xB8E4ECF7),
    onSurfaceVariant = LightInkMuted,
    outline = Color(0x3D1F3557),
    outlineVariant = LightBorder,
    error = GlassCoral,
    onError = Color.White
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF4CA3FF),
    onPrimary = Color(0xFF001A38),
    primaryContainer = Color(0xFF003C78),
    onPrimaryContainer = Color(0xFFD8EBFF),
    secondary = Color(0xFF8C8AFF),
    onSecondary = Color(0xFF131144),
    secondaryContainer = Color(0xFF282468),
    onSecondaryContainer = Color(0xFFE2E1FF),
    tertiary = GlassViolet,
    onTertiary = Color.White,
    background = DarkBgTop,
    onBackground = DarkInk,
    surface = DarkSurface,
    onSurface = DarkInk,
    surfaceVariant = DarkSurfaceElevated,
    onSurfaceVariant = DarkInkMuted,
    outline = Color(0x4D8AA5D4),
    outlineVariant = DarkBorder,
    error = GlassCoral,
    onError = Color.White
)

private val TyporaShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun TyporaTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = Typography,
        shapes = TyporaShapes,
        content = content
    )
}
