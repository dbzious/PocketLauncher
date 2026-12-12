package com.pocketlauncher.ui.home

import com.pocketlauncher.data.HomeItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class InitialHomeFocusTest {
    private fun app(id: String, page: Int, col: Int, row: Int) =
        HomeItem.Shortcut(id = id, packageName = "pkg", activityName = id, label = id, page = page, col = col, row = row)

    @Test fun scansVisiblePageFromBottomRight() {
        val first = app("first", 1, 4, 3)
        val items = listOf(app("above", 1, 0, 2), app("left", 1, 1, 3), first, app("otherPage", 0, 0, 9))
        assertEquals(first, initialHomeIcon(items, 1))
    }

    @Test fun includesWidgetsAndFolders() {
        val folder = HomeItem.Folder(id = "folder", items = emptyList(), page = 0, col = 2, row = 1)
        val widget = HomeItem.Widget(id = "widget", appWidgetId = 1, page = 0, col = 0, row = 3)
        assertEquals(widget, initialHomeIcon(listOf(widget, folder), 0))
        assertNull(initialHomeIcon(listOf(widget), 1))
    }

    @Test fun bottomDockStartsAtRightmostOccupiedSlot() {
        assertEquals(4, initialBottomDockSlot(setOf(0, 2, 4), 6))
        assertEquals(2, initialBottomDockSlot(setOf(2, 8), 6))
        assertNull(initialBottomDockSlot(emptySet(), 6))
    }
}
