package com.pocketlauncher.ui.components

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

internal val drawerShape = RoundedCornerShape(topStart = 36.dp, topEnd = 36.dp)

@Composable
internal fun drawerSurfaceColor(transparency: Float): Color = lerp(
    MaterialTheme.colorScheme.surfaceContainerHigh,
    MaterialTheme.colorScheme.primaryContainer,
    0.34f
).copy(alpha = (1f - transparency.coerceIn(0f, 1f)).coerceIn(0.08f, 0.98f))

/**
 * Draws an unclipped extension below the bottom edge of a bottom-anchored drawer/sheet
 * in the exact same surface color so vertical spring overshoot during entry or upward
 * overdrag never reveals a gap or cut below the drawer.
 */
internal fun Modifier.drawerBottomBleed(
    color: Color,
    bleedHeight: Dp = 96.dp
): Modifier = drawBehind {
    if (color.alpha > 0f && bleedHeight > 0.dp) {
        drawRect(
            color = color,
            topLeft = Offset(0f, size.height),
            size = Size(size.width, bleedHeight.toPx())
        )
    }
}

/**
 * Strokes only the left, rounded top corners, top, and right edges of a bottom-anchored
 * drawer (omitting the bottom edge) so spring overshoot never exposes a floating border line.
 */
internal fun Modifier.drawerOpenBottomBorder(
    color: Color,
    cornerRadius: Dp = 36.dp,
    strokeWidth: Dp = 1.dp,
    bleedHeight: Dp = 96.dp
): Modifier = drawWithContent {
    drawContent()
    if (color.alpha <= 0f || strokeWidth <= 0.dp) return@drawWithContent
    val strokePx = strokeWidth.toPx()
    val half = strokePx / 2f
    val r = cornerRadius.toPx().coerceIn(0f, minOf(size.width, size.height) / 2f)
    val bottomY = size.height + bleedHeight.toPx().coerceAtLeast(0f)
    val path = Path().apply {
        moveTo(half, bottomY)
        lineTo(half, half + r)
        if (r > 0f) {
            arcTo(
                rect = Rect(half, half, half + 2f * r, half + 2f * r),
                startAngleDegrees = 180f,
                sweepAngleDegrees = 90f,
                forceMoveTo = false
            )
        }
        lineTo(size.width - half - r, half)
        if (r > 0f) {
            arcTo(
                rect = Rect(size.width - half - 2f * r, half, size.width - half, half + 2f * r),
                startAngleDegrees = 270f,
                sweepAngleDegrees = 90f,
                forceMoveTo = false
            )
        }
        lineTo(size.width - half, bottomY)
    }
    drawPath(path = path, color = color, style = Stroke(width = strokePx))
}
