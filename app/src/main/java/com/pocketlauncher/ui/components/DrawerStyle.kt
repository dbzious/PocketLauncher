package com.pocketlauncher.ui.components

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp

internal val drawerShape = RoundedCornerShape(topStart = 36.dp, topEnd = 36.dp)

@Composable
internal fun drawerSurfaceColor(transparency: Float): Color = lerp(
    MaterialTheme.colorScheme.surfaceContainerHigh,
    MaterialTheme.colorScheme.primaryContainer,
    0.34f
).copy(alpha = (1f - transparency.coerceIn(0f, 1f)).coerceIn(0.08f, 0.98f))
