package com.pocketlauncher.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val GlassSurface = Color(0x99121620)
val GlassSurfaceElevated = Color(0xCC1B2232)
val GlassBorder = Color(0x33FFFFFF)
val AccentCyan = Color(0xFF4FD8EB)
val AccentViolet = Color(0xFF9E86FF)

private val PocketColorScheme = darkColorScheme(
    primary = AccentCyan,
    secondary = AccentViolet,
    background = Color.Transparent,
    surface = GlassSurface,
    surfaceVariant = GlassSurfaceElevated,
    onPrimary = Color(0xFF061318),
    onSecondary = Color.White,
    onBackground = Color.White,
    onSurface = Color.White,
    onSurfaceVariant = Color(0xFFB8C2D6)
)

@Composable
fun PocketLauncherTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = PocketColorScheme,
        content = content
    )
}
