package com.pocketlauncher.ui.home

import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.pocketlauncher.data.GridConfig
import com.pocketlauncher.data.HomeItem
import com.pocketlauncher.data.minResizeSpan

/**
 * Pure hysteresis stepper preventing midpoint oscillation/haptic chatter when a finger rests
 * near the 0.5 boundary between two grid cells.
 */
internal fun computeHysteresisStep(
    rawDelta: Float,
    currentStep: Int,
    threshold: Float = 0.62f
): Int {
    var step = currentStep
    while (rawDelta >= step + threshold) step++
    while (rawDelta <= step - threshold) step--
    return step
}

/**
 * Shared 4-corner resize handles used identically by both Android system widgets (`HomeItem.Widget`)
 * and PocketHub resizable tiles (`GameShortcut`, `GameSystemFolder`, `HubWidget`).
 * Tracks pointer movement in root screen coordinates with hysteresis deadband, diagonal single-axis
 * fallback, strict non-overlap via [onResizeWidgetBounds], and elastic blocked bounce feedback.
 */
@Composable
internal fun BoxScope.ResizableTileResizeHandles(
    item: HomeItem,
    gridConfig: GridConfig,
    cellWidthDp: Dp,
    cellHeightDp: Dp,
    cellWidthPx: Float,
    cellHeightPx: Float,
    cardInsetDp: Dp,
    cardCornerDp: Dp,
    is1x1IconOnly: Boolean,
    hapticEnabled: Boolean,
    view: View,
    onDragStart: () -> Unit,
    onDragEnd: () -> Unit,
    onResizeWidgetBounds: (String, Int, Int, Int, Int) -> Boolean,
    onBlockedBounce: (dx: Int, dy: Int) -> Unit
) {
    val handleColor = MaterialTheme.colorScheme.primary
    val latestTile by rememberUpdatedState(item)
    val latestGridConfig by rememberUpdatedState(gridConfig)
    val latestCellW by rememberUpdatedState(cellWidthPx)
    val latestCellH by rememberUpdatedState(cellHeightPx)

    val handleHitW = (cellWidthDp * item.colSpan * 0.44f).coerceIn(34.dp, 84.dp)
    val handleHitH = (cellHeightDp * item.rowSpan * 0.44f).coerceIn(34.dp, 84.dp)
    val drawSize = if (item.colSpan == 1 || item.rowSpan == 1) 36.dp else 50.dp
    val handleOffset = if (is1x1IconOnly) 2.dp else 1.dp

    listOf(
        ResizeCorner.TOP_START to Alignment.TopStart,
        ResizeCorner.TOP_END to Alignment.TopEnd,
        ResizeCorner.BOTTOM_START to Alignment.BottomStart,
        ResizeCorner.BOTTOM_END to Alignment.BottomEnd
    ).forEach { (corner, alignment) ->
        val isLeft = corner == ResizeCorner.TOP_START || corner == ResizeCorner.BOTTOM_START
        val isTop = corner == ResizeCorner.TOP_START || corner == ResizeCorner.TOP_END
        val handleOriginRef = remember(item.id, corner) { arrayOf(Offset.Zero) }

        Box(
            modifier = Modifier
                .align(alignment)
                .padding(cardInsetDp)
                .offset(
                    x = if (isLeft) -handleOffset else handleOffset,
                    y = if (isTop) -handleOffset else handleOffset
                )
                .size(width = handleHitW, height = handleHitH)
                .onPlaced { handleOriginRef[0] = it.positionInRoot() }
                .pointerInput(item.id, corner) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        down.consume()
                        onDragStart()

                        val startTile = latestTile
                        val startCol = startTile.col
                        val startRow = startTile.row
                        val startColSpan = startTile.colSpan
                        val startRowSpan = startTile.rowSpan
                        val startRightEdge = startCol + startColSpan
                        val startBottomEdge = startRow + startRowSpan
                        val startRoot = handleOriginRef[0] + down.position
                        var snappedDeltaCols = 0
                        var snappedDeltaRows = 0
                        var lastStepUptimeMs = 0L
                        var lastBlockedDelta: Pair<Int, Int>? = null

                        try {
                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == down.id }
                                if (change == null || !change.pressed) break
                                change.consume()

                                val curRoot = handleOriginRef[0] + change.position
                                val cw = latestCellW.coerceAtLeast(1f)
                                val ch = latestCellH.coerceAtLeast(1f)
                                val nextCols = computeHysteresisStep((curRoot.x - startRoot.x) / cw, snappedDeltaCols)
                                val nextRows = computeHysteresisStep((curRoot.y - startRoot.y) / ch, snappedDeltaRows)
                                val nowMs = android.os.SystemClock.uptimeMillis()
                                if ((nextCols != snappedDeltaCols || nextRows != snappedDeltaRows) &&
                                    nowMs - lastStepUptimeMs < 90L
                                ) {
                                    continue
                                }
                                snappedDeltaCols = nextCols
                                snappedDeltaRows = nextRows
                                val deltaCols = snappedDeltaCols
                                val deltaRows = snappedDeltaRows

                                val cur = latestTile
                                val cfg = latestGridConfig
                                val (minC, minR) = cur.minResizeSpan()

                                val rawCol = if (isLeft) startCol + deltaCols else startCol
                                val rawRow = if (isTop) startRow + deltaRows else startRow
                                val newCol = if (isLeft) rawCol.coerceIn(0, (startRightEdge - minC).coerceAtLeast(0)) else startCol
                                val newRow = if (isTop) rawRow.coerceIn(0, (startBottomEdge - minR).coerceAtLeast(0)) else startRow
                                val rawColSpan = if (isLeft) startRightEdge - rawCol else startColSpan + deltaCols
                                val rawRowSpan = if (isTop) startBottomEdge - rawRow else startRowSpan + deltaRows
                                val newColSpan = if (isLeft) (startRightEdge - newCol).coerceAtLeast(minC)
                                else rawColSpan.coerceIn(minC, (cfg.columns - startCol).coerceAtLeast(minC))
                                val newRowSpan = if (isTop) (startBottomEdge - newRow).coerceAtLeast(minR)
                                else rawRowSpan.coerceIn(minR, (cfg.rows - startRow).coerceAtLeast(minR))

                                val wantsChange = newCol != cur.col || newRow != cur.row ||
                                    newColSpan != cur.colSpan || newRowSpan != cur.rowSpan
                                if (wantsChange) {
                                    var applied = onResizeWidgetBounds(cur.id, newCol, newRow, newColSpan, newRowSpan)
                                    // If diagonal resize hit an obstacle on one axis, allow the free axis to resize
                                    if (!applied && (newCol != cur.col || newColSpan != cur.colSpan) &&
                                        (newRow != cur.row || newRowSpan != cur.rowSpan)
                                    ) {
                                        applied = onResizeWidgetBounds(cur.id, newCol, cur.row, newColSpan, cur.rowSpan) ||
                                            onResizeWidgetBounds(cur.id, cur.col, newRow, cur.colSpan, newRowSpan)
                                    }
                                    if (applied) {
                                        lastStepUptimeMs = nowMs
                                        lastBlockedDelta = null
                                        if (hapticEnabled) view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                    } else if (lastBlockedDelta != (deltaCols to deltaRows)) {
                                        lastBlockedDelta = deltaCols to deltaRows
                                        onBlockedBounce(
                                            (newCol - cur.col) + (newColSpan - cur.colSpan),
                                            (newRow - cur.row) + (newRowSpan - cur.rowSpan)
                                        )
                                    }
                                } else {
                                    val hitBoundary = rawCol != newCol || rawRow != newRow ||
                                        rawColSpan != newColSpan || rawRowSpan != newRowSpan
                                    if (hitBoundary && (deltaCols != 0 || deltaRows != 0) &&
                                        lastBlockedDelta != (deltaCols to deltaRows)
                                    ) {
                                        lastBlockedDelta = deltaCols to deltaRows
                                        onBlockedBounce(
                                            if (rawCol != newCol || rawColSpan != newColSpan) deltaCols else 0,
                                            if (rawRow != newRow || rawRowSpan != newRowSpan) deltaRows else 0
                                        )
                                    }
                                }
                            }
                        } finally {
                            onDragEnd()
                        }
                    }
                },
            contentAlignment = alignment
        ) {
            Canvas(modifier = Modifier.size(drawSize)) {
                val w = size.width
                val h = size.height
                val pad = 2.dp.toPx()
                val r = (if (is1x1IconOnly) 12.dp else (cardCornerDp - 4.dp)).toPx()
                val arm = (if (drawSize < 40.dp) 12.dp else 18.dp).toPx()
                val path = Path().apply {
                    when (corner) {
                        ResizeCorner.TOP_START -> {
                            moveTo(pad, pad + r + arm); lineTo(pad, pad + r)
                            arcTo(Rect(pad, pad, pad + r * 2f, pad + r * 2f), 180f, 90f, false)
                            lineTo(pad + r + arm, pad)
                        }
                        ResizeCorner.TOP_END -> {
                            moveTo(w - pad - r - arm, pad); lineTo(w - pad - r, pad)
                            arcTo(Rect(w - pad - r * 2f, pad, w - pad, pad + r * 2f), 270f, 90f, false)
                            lineTo(w - pad, pad + r + arm)
                        }
                        ResizeCorner.BOTTOM_END -> {
                            moveTo(w - pad - r - arm, h - pad); lineTo(w - pad - r, h - pad)
                            arcTo(Rect(w - pad - r * 2f, h - pad - r * 2f, w - pad, h - pad), 90f, -90f, false)
                            lineTo(w - pad, h - pad - r - arm)
                        }
                        ResizeCorner.BOTTOM_START -> {
                            moveTo(pad + r + arm, h - pad); lineTo(pad + r, h - pad)
                            arcTo(Rect(pad, h - pad - r * 2f, pad + r * 2f, h - pad), 90f, 90f, false)
                            lineTo(pad, h - pad - r - arm)
                        }
                    }
                }
                drawPath(
                    path = path,
                    color = handleColor,
                    style = Stroke(width = 6.5.dp.toPx(), cap = StrokeCap.Round)
                )
            }
        }
    }
}
