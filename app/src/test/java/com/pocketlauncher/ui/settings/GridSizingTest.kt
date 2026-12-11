package com.pocketlauncher.ui.settings

import com.pocketlauncher.data.ScreenSettings
import org.junit.Assert.assertTrue
import org.junit.Test

class GridSizingTest {
    @Test fun landscapeUsesFewerRowsThanPortrait() {
        val settings = ScreenSettings()
        assertTrue(gridSizeLimits(833, 468, settings).second < gridSizeLimits(468, 833, settings).second)
        assertTrue(gridSizeLimits(833, 468, settings).second < 12)
    }

    @Test fun largerIconsDoNotIncreaseTheMaximumGrid() {
        val small = gridSizeLimits(833, 468, ScreenSettings(iconSizeStep = 0))
        val large = gridSizeLimits(833, 468, ScreenSettings(iconSizeStep = 4))
        assertTrue(large.first <= small.first)
        assertTrue(large.second <= small.second)
    }
}
