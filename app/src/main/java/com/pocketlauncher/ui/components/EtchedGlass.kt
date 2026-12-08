package com.pocketlauncher.ui.components

import androidx.compose.foundation.background
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

/** A subtle light scattering layer over the translucent panel. */
fun etchedGlass(): Modifier = Modifier.background(
    Brush.linearGradient(
        0f to Color.White.copy(alpha = 0.10f),
        0.45f to Color.White.copy(alpha = 0.025f),
        1f to Color.White.copy(alpha = 0.06f)
    )
)
