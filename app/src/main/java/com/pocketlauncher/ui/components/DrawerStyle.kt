package com.pocketlauncher.ui.components

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp

internal val drawerShape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)

@Composable
internal fun drawerSurfaceColor(transparency: Float): Color = lerp(
    MaterialTheme.colorScheme.surfaceContainerHigh,
    MaterialTheme.colorScheme.primaryContainer,
    0.38f
).copy(alpha = 1f - transparency.coerceIn(0f, 1f))
