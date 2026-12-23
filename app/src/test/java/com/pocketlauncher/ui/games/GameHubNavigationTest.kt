package com.pocketlauncher.ui.games

import com.pocketlauncher.data.games.GameEntry
import com.pocketlauncher.data.games.GameHubViewMode
import org.junit.Assert.assertEquals
import org.junit.Test

class GameHubNavigationTest {

    @Test
    fun nextViewMode_cyclesThroughAllThreeModes() {
        assertEquals(GameHubViewMode.GRID, GameHubNavigation.nextViewMode(GameHubViewMode.CAROUSEL))
        assertEquals(GameHubViewMode.LIST, GameHubNavigation.nextViewMode(GameHubViewMode.GRID))
        assertEquals(GameHubViewMode.CAROUSEL, GameHubNavigation.nextViewMode(GameHubViewMode.LIST))
    }

    @Test
    fun moveGridIndex_navigatesRowsAndColumnsSafely() {
        // 8 items in 3 columns:
        // 0 1 2
        // 3 4 5
        // 6 7
        assertEquals(1, GameHubNavigation.moveGridIndex(0, 8, 3, 0, 1))
        assertEquals(3, GameHubNavigation.moveGridIndex(0, 8, 3, 1, 0))
        assertEquals(7, GameHubNavigation.moveGridIndex(5, 8, 3, 1, 0)) // clamped to last item
        assertEquals(2, GameHubNavigation.moveGridIndex(5, 8, 3, -1, 0))
        assertEquals(0, GameHubNavigation.moveGridIndex(0, 8, 3, -1, 0))
        assertEquals(0, GameHubNavigation.moveGridIndex(0, 0, 3, 1, 0))
    }

    @Test
    fun nextTabIndex_clampsWithinBounds() {
        assertEquals(0, GameHubNavigation.nextTabIndex(0, 4, -1))
        assertEquals(1, GameHubNavigation.nextTabIndex(0, 4, 1))
        assertEquals(3, GameHubNavigation.nextTabIndex(3, 4, 1))
    }

    @Test
    fun nextAlphabeticalJumpIndex_jumpsBetweenInitialLetters() {
        val games = listOf(
            "Aladdin",
            "Axelay",
            "Castlevania",
            "Chrono Trigger",
            "Donkey Kong Country",
            "Super Metroid",
            "Zelda"
        ).mapIndexed { i, title ->
            GameEntry(id = "$i", title = title, cleanTitle = title, systemId = "snes", fileName = "$title.sfc")
        }

        // Forward from A -> C (index 2) -> D (index 4) -> S (index 5) -> Z (index 6)
        assertEquals(2, GameHubNavigation.nextAlphabeticalJumpIndex(games, 0, forward = true))
        assertEquals(4, GameHubNavigation.nextAlphabeticalJumpIndex(games, 2, forward = true))
        assertEquals(5, GameHubNavigation.nextAlphabeticalJumpIndex(games, 4, forward = true))
        assertEquals(6, GameHubNavigation.nextAlphabeticalJumpIndex(games, 5, forward = true))

        // Backward from C2 (index 3) -> C1 (index 2) -> A1 (index 0)
        assertEquals(2, GameHubNavigation.nextAlphabeticalJumpIndex(games, 3, forward = false))
        assertEquals(0, GameHubNavigation.nextAlphabeticalJumpIndex(games, 2, forward = false))
    }
}
