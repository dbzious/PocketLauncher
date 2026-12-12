package com.pocketlauncher.ui.home

import com.pocketlauncher.data.HomeItem

/** Finds the first item on the visible page, scanning rows bottom-up and columns right-to-left. */
internal fun initialHomeIcon(items: List<HomeItem>, page: Int): HomeItem? = items.asSequence()
    .filter { it.page == page }
    .minWithOrNull(compareByDescending<HomeItem> { it.row + it.rowSpan - 1 }.thenByDescending { it.col + it.colSpan - 1 })

internal fun initialBottomDockSlot(occupiedSlots: Set<Int>, slotCount: Int): Int? =
    (slotCount - 1 downTo 0).firstOrNull { it in occupiedSlots }
