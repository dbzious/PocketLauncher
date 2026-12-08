package com.pocketlauncher.data

import org.junit.Assert.*
import org.junit.Test

class HomeGridRepositoryTest {
    private val grid = GridConfig(columns = 4, rows = 4)
    private fun shortcut(id: String, col: Int, row: Int, page: Int = 0) =
        HomeItem.Shortcut(id = id, packageName = "test.$id", activityName = "Main", label = id, page = page, col = col, row = row)
    private fun widget(id: String = "widget", col: Int = 1, row: Int = 1, width: Int = 2, height: Int = 2, page: Int = 0) =
        HomeItem.Widget(id = id, appWidgetId = 1, page = page, col = col, row = row, colSpan = width, rowSpan = height)

    @Test fun widgetOccupiesItsEntireFootprintOnlyOnItsPage() {
        val items = listOf(widget(page = 1))
        assertTrue(HomeGridRepository.isCellOccupied(items, 1, 1, 1))
        assertTrue(HomeGridRepository.isCellOccupied(items, 1, 2, 2))
        assertFalse(HomeGridRepository.isCellOccupied(items, 1, 3, 2))
        assertFalse(HomeGridRepository.isCellOccupied(items, 0, 1, 1))
    }

    @Test fun placementRejectsOutOfBoundsAndAcceptsLastCell() {
        assertFalse(HomeGridRepository.canPlaceItem(emptyList(), "", 0, -1, 0, grid))
        assertFalse(HomeGridRepository.canPlaceItem(emptyList(), "", 0, 0, -1, grid))
        assertFalse(HomeGridRepository.canPlaceItem(emptyList(), "", 0, 3, 3, grid, 2, 1))
        assertFalse(HomeGridRepository.canPlaceItem(emptyList(), "", 0, 3, 3, grid, 1, 2))
        assertTrue(HomeGridRepository.canPlaceItem(emptyList(), "", 0, 3, 3, grid))
    }

    @Test fun placementIgnoresMovingItemAndOtherPagesButNotCollisions() {
        val items = listOf(shortcut("moving", 0, 0), widget(page = 1), shortcut("other", 2, 0))
        assertTrue(HomeGridRepository.canPlaceItem(items, "moving", 0, 0, 0, grid))
        assertTrue(HomeGridRepository.canPlaceItem(items, "moving", 0, 1, 1, grid))
        assertFalse(HomeGridRepository.canPlaceItem(items, "moving", 0, 2, 0, grid))
    }

    @Test fun placementDetectsAnyOverlapWithWidget() {
        val items = listOf(widget())
        assertFalse(HomeGridRepository.canPlaceItem(items, "app", 0, 2, 2, grid))
        assertFalse(HomeGridRepository.canPlaceItem(items, "app", 0, 0, 0, grid, 2, 2))
        assertTrue(HomeGridRepository.canPlaceItem(items, "app", 0, 3, 3, grid))
    }

    @Test fun movingWidgetWithoutOverlapNeedsNoDisplacement() {
        val result = HomeGridRepository.computeTemporaryDisplacement(emptyList(), "w", 0, 0, 0, 2, 2, grid)
        assertEquals(emptyMap<String, Pair<Int, Int>>(), result)
    }

    @Test fun movingWidgetDisplacesShortcutIntoNearestAvailableCell() {
        val items = listOf(shortcut("a", 0, 0))
        val result = HomeGridRepository.computeTemporaryDisplacement(items, "w", 0, 0, 0, 2, 2, grid)
        assertEquals(mapOf("a" to (2 to 0)), result)
    }

    @Test fun movingWidgetRejectsOverlappingAnotherWidgetOrGridBoundary() {
        val items = listOf(widget())
        assertNull(HomeGridRepository.computeTemporaryDisplacement(items, "new", 0, 0, 0, 2, 2, grid))
        assertNull(HomeGridRepository.computeTemporaryDisplacement(items, "new", 0, 3, 3, 2, 2, grid))
    }

    @Test fun movingWidgetFailsWhenNoRoomToDisplaceAnApp() {
        val tiny = GridConfig(2, 2)
        val result = HomeGridRepository.computeTemporaryDisplacement(listOf(shortcut("a", 0, 0)), "w", 0, 0, 0, 2, 2, tiny)
        assertNull(result)
    }

    @Test fun draggingAppCanMoveWidgetWithinSamePage() {
        val items = listOf(shortcut("app", 0, 0), widget(col = 1, row = 1))
        val result = HomeGridRepository.displacedWidgetForItem(items, "app", 0, 1, 1, grid)
        assertNotNull(result)
        assertEquals("widget", result!!.first)
        val (col, row) = result.second
        assertFalse(1 in col until col + 2 && 1 in row until row + 2)
        assertTrue(HomeGridRepository.canPlaceItem(items.filterNot { it.id == "app" || it.id == "widget" }, "widget", 0, col, row, grid, 2, 2))
    }

    @Test fun draggingAppDoesNotMoveWidgetWhenNoSpaceExists() {
        val tiny = GridConfig(2, 2)
        val items = listOf(widget(col = 0, row = 0), shortcut("app", 0, 0, page = 1))
        assertNull(HomeGridRepository.displacedWidgetForItem(items, "app", 0, 0, 0, tiny))
    }

    @Test fun mergeTargetsOnlyAppsAndFoldersOnSamePage() {
        val items = listOf(widget(col = 0, row = 0), shortcut("app", 1, 1, page = 1), HomeItem.Folder(id = "folder", col = 2, row = 2, items = emptyList()))
        assertNull(HomeGridRepository.findMergeTargetAt(items, "moving", 0, 0, 0))
        assertNull(HomeGridRepository.findMergeTargetAt(items, "moving", 0, 1, 1))
        assertEquals("folder", HomeGridRepository.findMergeTargetAt(items, "moving", 0, 2, 2)?.id)
        assertNull(HomeGridRepository.findMergeTargetAt(items, "folder", 0, 2, 2))
    }
}
