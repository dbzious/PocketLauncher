package com.pocketlauncher.ui.settings

import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.roundToInt

internal fun snapPercentage(value: Float): Float = (value.coerceIn(0f, 1f) * 20f).roundToInt() / 20f

internal fun nextPercentage(value: Float, increase: Boolean): Float {
    val position = value.coerceIn(0f, 1f) * 20f
    val step = if (increase) floor(position + 0.0001f).toInt() + 1 else ceil(position - 0.0001f).toInt() - 1
    return step.coerceIn(0, 20) / 20f
}
