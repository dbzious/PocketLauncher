package com.pocketlauncher.ui.home

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.pocketlauncher.data.GridConfig
import com.pocketlauncher.data.HomeGridRepository
import com.pocketlauncher.data.HomeItem
import com.pocketlauncher.data.withGridPosition

/** A move is a preview until the whole placement can be committed. */
internal class EditUiMoveState {
    var originals by mutableStateOf<List<HomeItem>>(emptyList())
        private set
    var page by mutableStateOf(0)
    var delta by mutableStateOf(0 to 0)
    val active: Boolean get() = originals.isNotEmpty()
    val ids: Set<String> get() = originals.mapTo(mutableSetOf()) { it.id }

    fun begin(items: List<HomeItem>, selected: Set<String>, anchor: HomeItem) {
        originals = if (anchor.id in selected) items.filter { it.id in selected && it.page == anchor.page } else listOf(anchor)
        page = anchor.page
        delta = 0 to 0
    }

    /** Clamps a group translation delta so every selected item stays inside the grid as one rigid block. */
    fun clampedDelta(rawDeltaCol: Int, rawDeltaRow: Int, config: GridConfig): Pair<Int, Int> {
        if (originals.isEmpty()) return 0 to 0
        val minCol = originals.minOf { it.col }
        val maxColEnd = originals.maxOf { it.col + it.colSpan }
        val minRow = originals.minOf { it.row }
        val maxRowEnd = originals.maxOf { it.row + it.rowSpan }
        val minDeltaCol = -minCol
        val maxDeltaCol = (config.columns - maxColEnd).coerceAtLeast(minDeltaCol)
        val minDeltaRow = -minRow
        val maxDeltaRow = (config.rows - maxRowEnd).coerceAtLeast(minDeltaRow)
        return rawDeltaCol.coerceIn(minDeltaCol, maxDeltaCol) to rawDeltaRow.coerceIn(minDeltaRow, maxDeltaRow)
    }

    fun preview(items: List<HomeItem>, config: GridConfig): List<HomeItem>? {
        if (!active || originals.any { original -> items.firstOrNull { it.id == original.id } != original }) return null
        return HomeGridRepository.planGroupMove(items, ids, page, delta.first, delta.second, config)
    }

    fun displayItems(items: List<HomeItem>): List<HomeItem> = items.map { item ->
        if (item.id !in ids) item else item.withGridPosition(
            page = page,
            col = item.col + delta.first,
            row = item.row + delta.second
        )
    }

    fun cancel() {
        originals = emptyList()
        delta = 0 to 0
    }
}
