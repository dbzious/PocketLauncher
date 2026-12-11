package com.pocketlauncher.ui.home

/** Keep every slot the same size within the measured dock axis. */
internal fun fitDockIconSize(requestedDp: Int, availableDp: Float, slots: Int, vertical: Boolean, phoneStyle: Boolean): Int {
    val count = slots.coerceAtLeast(1)
    val padding = if (vertical) 20f else 24f
    val spacing = if (vertical) 8f else if (phoneStyle) 0f else 10f
    val maximum = ((availableDp - padding - spacing * (count - 1)) / count - 6f).toInt().coerceAtLeast(1)
    return requestedDp.coerceAtLeast(1).coerceAtMost(maximum)
}
