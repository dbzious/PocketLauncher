package com.pocketlauncher.ui.home

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import org.junit.Assert.assertEquals
import org.junit.Test

class DockFocusGeometryTest {
    @Test fun verticalDockUsesActualRowsRatherThanSlotNumbers() {
        val slots = mapOf(0 to Rect(400f, 20f, 440f, 60f), 1 to Rect(400f, 80f, 440f, 120f), 2 to Rect(400f, 140f, 440f, 180f))
        val geometry = DockFocusGeometry(slots, Offset.Zero, 100f, 100f, 0f, 4, 2, 3)
        assertEquals(2, geometry.slotForRow(1, 1))
        assertEquals(1, geometry.rowForSlot(2))
        assertEquals(0, geometry.rowForSlot(0))
    }

    @Test fun horizontalDockTracksVisualColumnsInBothDirections() {
        val slots = mapOf(0 to Rect(80f, 300f, 120f, 340f), 1 to Rect(200f, 300f, 240f, 340f), 2 to Rect(320f, 300f, 360f, 340f))
        val geometry = DockFocusGeometry(slots, Offset.Zero, 100f, 100f, 0f, 5, 3, 3)
        assertEquals(3, geometry.columnForSlot(2))
        assertEquals(2, geometry.slotForColumn(3, 1))
        assertEquals(1, geometry.slotForColumn(1, 2))
    }

    @Test fun clampsOutsideGridAndIgnoresStaleSlots() {
        val slots = mapOf(0 to Rect(-80f, 0f, -40f, 40f), 1 to Rect(600f, 0f, 640f, 40f), 9 to Rect(240f, 0f, 260f, 40f))
        val geometry = DockFocusGeometry(slots, Offset.Zero, 100f, 100f, 0f, 5, 2, 2)
        assertEquals(0, geometry.columnForSlot(0))
        assertEquals(4, geometry.columnForSlot(1))
        assertEquals(0, geometry.slotForColumn(2, 1))
    }
}
