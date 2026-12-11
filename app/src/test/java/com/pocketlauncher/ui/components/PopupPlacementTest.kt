package com.pocketlauncher.ui.components

import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import org.junit.Assert.assertTrue
import org.junit.Test

class PopupPlacementTest {
    @Test fun staysInsideWindowAndAvoidsAnchorWhenThereIsSpace() {
        val window = IntSize(900, 600)
        val popup = IntSize(260, 360)
        listOf(IntRect(10, 10, 80, 80), IntRect(820, 500, 890, 570), IntRect(430, 250, 500, 320)).forEach { anchor ->
            val p = anchoredPopupPosition(anchor, window, popup, 12, 4)
            assertTrue(p.x >= 12 && p.y >= 12)
            assertTrue(p.x + popup.width <= window.width - 12)
            assertTrue(p.y + popup.height <= window.height - 12)
            assertTrue(p.x >= anchor.right || p.x + popup.width <= anchor.left || p.y >= anchor.bottom || p.y + popup.height <= anchor.top)
        }
    }
}
