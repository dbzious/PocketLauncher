package com.pocketlauncher.data

import org.junit.Assert.*
import org.junit.Test

class HomeGridRepositoryTest {
    @Test fun groupMoveFailsAtomicallyWhenCollisionHasNoSpace() {
        val tiny = GridConfig(2, 1)
        val original = listOf(shortcut("a", 0, 0), shortcut("b", 0, 0, page = 1), shortcut("c", 1, 0, page = 1))
        assertNull(HomeGridRepository.planGroupMove(original, setOf("a"), 1, 1, 0, tiny))
        assertEquals(listOf(0, 0, 1), original.map { it.col })
    }

    @Test fun groupMoveCanDisplaceWidgetWithoutChangingItsSize() {
        val original = listOf(shortcut("a", 0, 0), widget(col = 1, row = 0, width = 2, height = 2))
        val result = HomeGridRepository.planGroupMove(original, setOf("a"), 0, 1, 0, grid)!!
        val relocated = result.first { it.id == "widget" }
        assertEquals(2, relocated.colSpan)
        assertEquals(2, relocated.rowSpan)
        assertTrue(HomeGridRepository.canPlaceItem(result, relocated.id, relocated.page, relocated.col, relocated.row, grid, 2, 2))
    }
    @Test fun groupMovePreservesWidgetSizeAndRelativeGapsAcrossPages() {
        val original = listOf(shortcut("a", 0, 0), widget(col = 2, row = 1))
        val moved = HomeGridRepository.planGroupMove(original, setOf("a", "widget"), 1, 0, 1, GridConfig(4, 5))!!
        assertEquals(listOf(1, 1), moved.map { it.page })
        assertEquals(listOf(0 to 1, 2 to 2), moved.map { it.col to it.row })
        assertEquals(2, moved[1].colSpan)
        assertEquals(2, moved[1].rowSpan)
        assertEquals(0, original[0].page)
    }

    @Test fun groupMoveRejectsCollisionWithoutChangingOriginalItems() {
        val original = listOf(shortcut("a", 0, 0), shortcut("b", 2, 0), shortcut("obstacle", 3, 0))
        val moved = HomeGridRepository.planGroupMove(original, setOf("a", "b"), 0, 1, 0, grid)!!
        assertEquals(1, moved.first { it.id == "a" }.col)
        assertEquals(3, moved.first { it.id == "b" }.col)
        assertNotEquals(3 to 0, moved.first { it.id == "obstacle" }.let { it.col to it.row })
        assertEquals(listOf(0, 2, 3), original.map { it.col })
        assertNull(HomeGridRepository.planGroupMove(original, setOf("missing"), 0, 0, 0, grid))
    }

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

    @Test fun shortcutOverSmartFolderPushesStackedFolderUpAsBlock() {
        val smart = HomeItem.Folder(id = "smart", title = "Games", items = emptyList(), smartCategory = AppCategory.GAMES.name, page = 0, col = 1, row = 3)
        val normal = HomeItem.Folder(id = "normal", title = "Tools", items = emptyList(), page = 0, col = 1, row = 2)
        val left = shortcut("left", col = 0, row = 3)
        val right = shortcut("right", col = 2, row = 3)
        val moving = shortcut("moving", col = 3, row = 3)
        val items = listOf(smart, normal, left, right, moving)

        val result = HomeGridRepository.displacedItemsForItem(items, "moving", 0, 1, 3, grid)
        assertEquals(mapOf("smart" to (1 to 2), "normal" to (1 to 1)), result)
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

    @Test fun destinationColumnsStayNearPreferredColumn() {
        assertEquals(listOf(4, 3, 5, 2, 1, 0), HomeGridRepository.orderedDestinationColumns(5, 4))
        assertEquals(listOf(0, 1, 2), HomeGridRepository.orderedDestinationColumns(2, null))
    }

    @Test fun firstPageCannotBeRemoved() {
        assertFalse(HomeGridRepository.canRemovePage(0, 3))
        assertTrue(HomeGridRepository.canRemovePage(1, 3))
        assertTrue(HomeGridRepository.canRemovePage(2, 3))
        assertFalse(HomeGridRepository.canRemovePage(3, 3))
        assertFalse(HomeGridRepository.canRemovePage(-1, 3))
    }

    @Test fun folderDisplacesShortcutIntoVacatedCell() {
        val folder = HomeItem.Folder(id = "folder", title = "Folder", items = emptyList(), col = 0, row = 0)
        val app = shortcut("app", 1, 0)
        assertEquals("app" to (0 to 0), HomeGridRepository.displacedItemForItem(listOf(folder, app), folder.id, 0, 1, 0, GridConfig(2, 1)))
    }

    @Test fun shortcutMergesWithNormalFolderButDisplacesSmartFolder() {
        val moving = shortcut("moving", 0, 0)
        val folder = HomeItem.Folder(id = "folder", title = "Folder", items = emptyList(), col = 1, row = 0)
        val smartFolder = folder.copy(id = "smart", smartCategory = "GAMES")
        assertNull(HomeGridRepository.displacedItemForItem(listOf(moving, folder), moving.id, 0, 1, 0, GridConfig(2, 1)))
        assertEquals(folder.id, HomeGridRepository.findMergeTargetAt(listOf(moving, folder), moving.id, 0, 1, 0)?.id)
        assertEquals("smart" to (0 to 0), HomeGridRepository.displacedItemForItem(listOf(moving, smartFolder), moving.id, 0, 1, 0, GridConfig(2, 1)))
        assertNull(HomeGridRepository.findMergeTargetAt(listOf(moving, smartFolder), moving.id, 0, 1, 0))
        assertNull(HomeGridRepository.displacedItemForItem(listOf(moving, shortcut("other", 1, 0)), moving.id, 0, 1, 0, GridConfig(2, 1)))
    }

    @Test fun pairCannotDisplaceWidgetWhenNoRectangleFits() {
        val pair = HomeItem.AppPair(id = "pair", topPackageName = "a", topActivityName = "A", bottomPackageName = "b", bottomActivityName = "B", label = "Pair", col = 0, row = 0)
        val target = widget(col = 1, row = 0, width = 2, height = 2)
        assertNull(HomeGridRepository.displacedItemForItem(listOf(pair, target), pair.id, 0, 1, 0, GridConfig(3, 2)))
    }

    @Test fun threeItemGroupMovesAsRigidBlockAndClampsToBounds() {
        val a = shortcut("a", 1, 1)
        val b = shortcut("b", 2, 1)
        val c = shortcut("c", 3, 2)
        val other = shortcut("other", 3, 1)
        val config = GridConfig(columns = 5, rows = 4)
        val move = com.pocketlauncher.ui.home.EditUiMoveState()
        move.begin(listOf(a, b, c, other), setOf("a", "b", "c"), a)

        // Attempting to push right by +3 must clamp to +1 so item c (col 3) stays inside column 4.
        assertEquals(1 to 1, move.clampedDelta(3, 5, config))
        assertEquals(-1 to -1, move.clampedDelta(-4, -3, config))

        val moved = HomeGridRepository.planGroupMove(listOf(a, b, c, other), setOf("a", "b", "c"), 0, 1, 0, config)
        assertNotNull(moved)
        val byId = moved!!.associateBy { it.id }
        assertEquals(2 to 1, byId.getValue("a").let { it.col to it.row })
        assertEquals(3 to 1, byId.getValue("b").let { it.col to it.row })
        assertEquals(4 to 2, byId.getValue("c").let { it.col to it.row })
    }
}
