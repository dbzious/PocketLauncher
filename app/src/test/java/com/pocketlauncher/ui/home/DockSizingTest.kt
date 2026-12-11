package com.pocketlauncher.ui.home

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DockSizingTest {
    @Test fun verticalDockFitsEverySlotAtXL() {
        val icon = fitDockIconSize(76, 360f, 5, vertical = true, phoneStyle = false)
        assertTrue(icon < 76)
        assertTrue(5 * (icon + 6) + 4 * 8 + 20 <= 360)
    }

    @Test fun preservesRequestedSizeWhenThereIsRoom() {
        assertEquals(60, fitDockIconSize(60, 800f, 5, vertical = true, phoneStyle = false))
        assertEquals(48, fitDockIconSize(48, 400f, 5, vertical = false, phoneStyle = true))
    }

    @Test fun handlesSmallDimensionsAndSlotCounts() {
        assertEquals(1, fitDockIconSize(76, 1f, 7, vertical = true, phoneStyle = false))
        assertEquals(48, fitDockIconSize(48, 400f, 0, vertical = false, phoneStyle = false))
    }
}
