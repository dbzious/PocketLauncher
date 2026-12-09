package com.pocketlauncher.data

import org.junit.Assert.assertEquals
import org.junit.Test

class SmartFolderContentsTest {
    private fun app(name: String, category: AppCategory = AppCategory.GAMES) = AppInfo(name, "pkg.$name", "Main", category, null, false)
    private val alpha = app("Alpha")
    private val beta = app("Beta")
    private val gamma = app("Gamma")

    @Test fun defaultsToAlphabeticalAndFiltersCategory() {
        assertEquals(listOf(alpha, beta), SmartFolderContents.resolve(listOf(beta, app("Tool", AppCategory.TOOLS), alpha), AppCategory.GAMES, null))
    }

    @Test fun customOrderSurvivesMissingAppsAndNewAppsAreAlphabetical() {
        assertEquals(listOf(beta, alpha, gamma), SmartFolderContents.resolve(listOf(gamma, alpha, beta), AppCategory.GAMES, listOf(beta.componentKey, "missing/Main", beta.componentKey)))
    }

    @Test fun emptyCategoryRemainsEmpty() {
        assertEquals(emptyList<AppInfo>(), SmartFolderContents.resolve(listOf(alpha), AppCategory.MEDIA, listOf(alpha.componentKey)))
    }
}
