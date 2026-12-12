package com.pocketlauncher.ui.home

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import kotlin.math.abs
import kotlin.math.floor

/** Maps focus between dock slots and grid cells using their measured positions in the same root. */
internal class DockFocusGeometry(
    private val slots: Map<Int, Rect>,
    private val gridOrigin: Offset,
    private val cellWidth: Float,
    private val cellHeight: Float,
    private val padding: Float,
    private val columns: Int,
    private val rows: Int,
    private val slotCount: Int
) {
    private fun closestSlot(position: Float, vertical: Boolean, fallback: Int): Int =
        slots.asSequence().filter { (index, rect) -> index in 0 until slotCount && rect.width > 0f && rect.height > 0f }
            .minWithOrNull(compareBy<Map.Entry<Int, Rect>> { (_, rect) ->
                abs((if (vertical) rect.center.y else rect.center.x) - position)
            }.thenBy { it.key })?.key ?: fallback.coerceIn(0, (slotCount - 1).coerceAtLeast(0))

    fun slotForRow(row: Int, span: Int): Int = closestSlot(gridOrigin.y + padding + (row + span / 2f) * cellHeight, true, row)
    fun slotForColumn(col: Int, span: Int): Int = closestSlot(gridOrigin.x + padding + (col + span / 2f) * cellWidth, false, col)

    fun rowForSlot(slot: Int): Int = cellForSlot(slot, true, gridOrigin.y + padding, cellHeight, rows)
    fun columnForSlot(slot: Int): Int = cellForSlot(slot, false, gridOrigin.x + padding, cellWidth, columns)

    private fun cellForSlot(slot: Int, vertical: Boolean, origin: Float, extent: Float, count: Int): Int {
        val rect = slots[slot]
        if (rect == null || rect.width <= 0f || rect.height <= 0f || extent <= 0f) return slot.coerceIn(0, (count - 1).coerceAtLeast(0))
        val center = if (vertical) rect.center.y else rect.center.x
        return floor((center - origin) / extent).toInt().coerceIn(0, (count - 1).coerceAtLeast(0))
    }
}
