package com.pocketlauncher.ui.settings

import android.content.Context
import android.hardware.display.DisplayManager
import android.util.DisplayMetrics
import com.pocketlauncher.data.DockPosition
import com.pocketlauncher.data.DockStyle
import com.pocketlauncher.data.ScreenSettings

/** Limits new grid dimensions using the display that will render those settings. */
internal fun gridSizeLimits(widthDp: Int, heightDp: Int, settings: ScreenSettings): Pair<Int, Int> {
    val cellWidth = settings.iconSizeDp + 12
    val cellHeight = settings.iconSizeDp + if (settings.showIconLabels) 24 else 12
    val sideDock = if (settings.dockEnabled && settings.dockStyle != DockStyle.PHONE &&
        (settings.dockPosition == DockPosition.LEFT || settings.dockPosition == DockPosition.RIGHT)) settings.dockIconSizeDp + 40 else 32
    return ((widthDp - sideDock) / cellWidth).coerceIn(3, 10) to
        ((heightDp - 48) / cellHeight).coerceIn(3, 8)
}

internal fun displaySizeDp(context: Context, displayId: Int, fallbackWidth: Int, fallbackHeight: Int): Pair<Int, Int> {
    val manager = context.getSystemService(Context.DISPLAY_SERVICE) as DisplayManager
    val display = manager.getDisplay(displayId) ?: return fallbackWidth to fallbackHeight
    val metrics = DisplayMetrics()
    @Suppress("DEPRECATION")
    display.getRealMetrics(metrics)
    if (metrics.density <= 0f || metrics.widthPixels <= 0 || metrics.heightPixels <= 0) return fallbackWidth to fallbackHeight
    return (metrics.widthPixels / metrics.density).toInt() to (metrics.heightPixels / metrics.density).toInt()
}
