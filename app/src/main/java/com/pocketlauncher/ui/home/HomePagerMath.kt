package com.pocketlauncher.ui.home

import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.unit.dp

internal val LocalHomeBottomLegendInset = compositionLocalOf { 0.dp }

/**
 * Pure layout math for the launcher's [androidx.compose.foundation.pager.HorizontalPager].
 *
 * Page order:
 * - Optional Bottom Hub tools page at index 0 (only on secondary screen when enabled).
 * - Regular home grid pages at indices `[toolsPageOffset .. toolsPageOffset + safeGridPageCount - 1]`.
 * - Either the edit-mode Add Page placeholder (when editing) OR the native PocketHub page (when enabled).
 */
internal data class HomePagerLayout(
    val hasToolsPage: Boolean,
    val gridPageCount: Int,
    val hasAddPagePlaceholder: Boolean,
    val hasPocketHubPage: Boolean
) {
    val toolsPageOffset: Int get() = if (hasToolsPage) 1 else 0
    val safeGridPageCount: Int get() = gridPageCount.coerceAtLeast(1)
    val firstGridPageIndex: Int get() = toolsPageOffset
    val lastGridPageIndex: Int get() = toolsPageOffset + safeGridPageCount - 1

    /** Index of the edit-mode "Add page" placeholder, if present. */
    val addPageIndex: Int?
        get() = if (hasAddPagePlaceholder) toolsPageOffset + safeGridPageCount else null

    /** Index of the native PocketHub page (hidden while editing), if present. */
    val pocketHubPageIndex: Int?
        get() = if (hasPocketHubPage && !hasAddPagePlaceholder) toolsPageOffset + safeGridPageCount else null

    val totalPageCount: Int
        get() = toolsPageOffset + safeGridPageCount +
            (if (hasAddPagePlaceholder || hasPocketHubPage) 1 else 0)

    fun isToolsPage(pagerPage: Int): Boolean = hasToolsPage && pagerPage == 0

    fun isPocketHubPage(pagerPage: Int): Boolean = pocketHubPageIndex == pagerPage

    fun isAddPagePlaceholder(pagerPage: Int): Boolean = addPageIndex == pagerPage

    fun toGridPage(pagerPage: Int): Int =
        (pagerPage - toolsPageOffset).coerceIn(0, safeGridPageCount - 1)

    fun clampPagerPage(pagerPage: Int): Int =
        pagerPage.coerceIn(0, (totalPageCount - 1).coerceAtLeast(0))

    /**
     * Continuous 0f..1f progress of scrolling into the PocketHub page.
     */
    fun pocketHubFraction(currentPage: Int, currentPageOffsetFraction: Float): Float {
        val hubIdx = pocketHubPageIndex ?: return 0f
        val pos = currentPage + currentPageOffsetFraction
        return (pos - (hubIdx - 1)).coerceIn(0f, 1f)
    }

    /**
     * Continuous 0f..1f progress of scrolling into the Bottom Hub tools page.
     */
    fun toolsFraction(currentPage: Int, currentPageOffsetFraction: Float): Float {
        if (!hasToolsPage) return 0f
        val pos = currentPage + currentPageOffsetFraction
        return (1f - pos).coerceIn(0f, 1f)
    }
}
