package com.pocketlauncher.ui.home

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HomePagerMathTest {

    @Test
    fun primaryScreen_withPocketHubEnabled_placesHubAfterLastGridPage() {
        val layout = HomePagerLayout(
            hasToolsPage = false,
            gridPageCount = 2,
            hasAddPagePlaceholder = false,
            hasPocketHubPage = true
        )
        assertEquals(0, layout.toolsPageOffset)
        assertEquals(0, layout.firstGridPageIndex)
        assertEquals(1, layout.lastGridPageIndex)
        assertEquals(2, layout.pocketHubPageIndex)
        assertNull(layout.addPageIndex)
        assertEquals(3, layout.totalPageCount)
        assertTrue(layout.isPocketHubPage(2))
        assertFalse(layout.isToolsPage(0))
        assertEquals(1, layout.toGridPage(2))
    }

    @Test
    fun secondaryScreen_withToolsAndPocketHub_preservesBothSpecialPages() {
        val layout = HomePagerLayout(
            hasToolsPage = true,
            gridPageCount = 3,
            hasAddPagePlaceholder = false,
            hasPocketHubPage = true
        )
        assertEquals(1, layout.toolsPageOffset)
        assertEquals(1, layout.firstGridPageIndex)
        assertEquals(3, layout.lastGridPageIndex)
        assertEquals(4, layout.pocketHubPageIndex)
        assertEquals(5, layout.totalPageCount)
        assertTrue(layout.isToolsPage(0))
        assertTrue(layout.isPocketHubPage(4))
        assertEquals(0, layout.toGridPage(0))
        assertEquals(0, layout.toGridPage(1))
        assertEquals(2, layout.toGridPage(3))
        assertEquals(2, layout.toGridPage(4))
    }

    @Test
    fun editMode_replacesPocketHubWithAddPagePlaceholder() {
        val layout = HomePagerLayout(
            hasToolsPage = true,
            gridPageCount = 2,
            hasAddPagePlaceholder = true,
            hasPocketHubPage = false
        )
        assertNull(layout.pocketHubPageIndex)
        assertEquals(3, layout.addPageIndex)
        assertEquals(4, layout.totalPageCount)
        assertTrue(layout.isAddPagePlaceholder(3))
        assertFalse(layout.isPocketHubPage(3))
    }

    @Test
    fun disablingPocketHub_clampsCurrentPageSafely() {
        val layoutDisabled = HomePagerLayout(
            hasToolsPage = false,
            gridPageCount = 2,
            hasAddPagePlaceholder = false,
            hasPocketHubPage = false
        )
        assertNull(layoutDisabled.pocketHubPageIndex)
        assertEquals(2, layoutDisabled.totalPageCount)
        // Previously on PocketHub page (index 2) -> safely clamps to last grid page (index 1)
        assertEquals(1, layoutDisabled.clampPagerPage(2))
    }

    @Test
    fun pocketHubFraction_tracksSwipeProgressContinuously() {
        val layout = HomePagerLayout(
            hasToolsPage = true,
            gridPageCount = 2,
            hasAddPagePlaceholder = false,
            hasPocketHubPage = true
        )
        // Hub is at index 3, last grid page is index 2
        assertEquals(0f, layout.pocketHubFraction(1, 0f), 0.001f)
        assertEquals(0f, layout.pocketHubFraction(2, 0f), 0.001f)
        assertEquals(0.4f, layout.pocketHubFraction(2, 0.4f), 0.001f)
        assertEquals(0.75f, layout.pocketHubFraction(3, -0.25f), 0.001f)
        assertEquals(1f, layout.pocketHubFraction(3, 0f), 0.001f)
    }
}
