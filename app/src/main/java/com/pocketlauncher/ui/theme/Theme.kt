package com.pocketlauncher.ui.theme

import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.snap
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp

private val PocketShapes = Shapes(
    extraSmall = RoundedCornerShape(16.dp),
    small = RoundedCornerShape(20.dp),
    medium = RoundedCornerShape(24.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

val LocalAnimationsEnabled = compositionLocalOf { true }

@Composable
fun <T> animSpecOrSnap(spec: AnimationSpec<T>): AnimationSpec<T> =
    if (LocalAnimationsEnabled.current) spec else snap()

@Composable
fun <T> finiteSpecOrSnap(spec: FiniteAnimationSpec<T>): FiniteAnimationSpec<T> =
    if (LocalAnimationsEnabled.current) spec else snap()

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
private object SnapMotionScheme : MotionScheme {
    override fun <T> defaultSpatialSpec(): FiniteAnimationSpec<T> = snap()
    override fun <T> fastSpatialSpec(): FiniteAnimationSpec<T> = snap()
    override fun <T> slowSpatialSpec(): FiniteAnimationSpec<T> = snap()
    override fun <T> defaultEffectsSpec(): FiniteAnimationSpec<T> = snap()
    override fun <T> fastEffectsSpec(): FiniteAnimationSpec<T> = snap()
    override fun <T> slowEffectsSpec(): FiniteAnimationSpec<T> = snap()
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun PocketLauncherTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    themeColor: Int = 0,
    customThemeColor: Int = 0xFF6750A4.toInt(),
    animationsEnabled: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (dynamicColor) {
        val context = LocalContext.current
        if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    } else {
        val colors = themeColorChoices
        val accent = if (themeColor == 12) Color(customThemeColor) else colors[themeColor.coerceIn(colors.indices)]
        val base = if (darkTheme) darkColorScheme() else lightColorScheme()
        base.copy(
            primary = if (darkTheme) lerp(accent, Color.White, 0.55f) else accent,
            onPrimary = if (darkTheme) Color.Black else Color.White,
            primaryContainer = if (darkTheme) lerp(accent, Color.Black, 0.62f) else lerp(accent, Color.White, 0.82f),
            onPrimaryContainer = if (darkTheme) lerp(accent, Color.White, 0.85f) else lerp(accent, Color.Black, 0.75f),
            surface = if (darkTheme) lerp(accent, Color.Black, 0.82f) else lerp(accent, Color.White, 0.96f),
            surfaceContainerLow = if (darkTheme) lerp(accent, Color.Black, 0.77f) else lerp(accent, Color.White, 0.93f),
            surfaceContainer = if (darkTheme) lerp(accent, Color.Black, 0.73f) else lerp(accent, Color.White, 0.90f),
            surfaceContainerHigh = if (darkTheme) lerp(accent, Color.Black, 0.69f) else lerp(accent, Color.White, 0.87f),
            surfaceContainerHighest = if (darkTheme) lerp(accent, Color.Black, 0.64f) else lerp(accent, Color.White, 0.83f),
            secondaryContainer = if (darkTheme) lerp(accent, Color.Black, 0.68f) else lerp(accent, Color.White, 0.82f),
            onSecondaryContainer = if (darkTheme) Color.White else Color.Black
        )
    }

    CompositionLocalProvider(LocalAnimationsEnabled provides animationsEnabled) {
        MaterialExpressiveTheme(
            colorScheme = colorScheme,
            motionScheme = if (animationsEnabled) MotionScheme.expressive() else SnapMotionScheme,
            shapes = PocketShapes,
            content = content
        )
    }
}

val themeColorChoices = listOf(Color(0xFF6750A4), Color(0xFFB3261E), Color(0xFF9A6700), Color(0xFF386A20), Color(0xFF00639B), Color(0xFF8F4A78), Color(0xFFCC5500), Color(0xFF006B60), Color(0xFF405DB0), Color(0xFF795548), Color(0xFF8D4055), Color(0xFF52633A))

// Presentation order follows hue; stored color identifiers remain stable.
val themeColorDisplayOrder = listOf(1, 6, 9, 2, 11, 3, 7, 4, 8, 0, 5, 10, 12)
