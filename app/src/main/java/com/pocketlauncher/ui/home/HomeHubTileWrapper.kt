package com.pocketlauncher.ui.home

import android.view.HapticFeedbackConstants
import android.widget.Toast
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.pocketlauncher.R
import com.pocketlauncher.data.GridConfig
import com.pocketlauncher.data.HomeGridRepository
import com.pocketlauncher.data.HomeItem
import com.pocketlauncher.data.ScreenSettings
import com.pocketlauncher.data.games.GameLibraryRepository
import com.pocketlauncher.data.games.GameSystem
import com.pocketlauncher.data.minResizeSpan
import com.pocketlauncher.input.GamepadDispatcher
import com.pocketlauncher.ui.components.HubTilePopupAction
import com.pocketlauncher.ui.components.HubTilePopupMenu
import com.pocketlauncher.ui.games.HomeGameShortcutTile
import com.pocketlauncher.ui.games.HomeGameSystemFolderTile
import com.pocketlauncher.ui.games.PocketHubHomeWidgetCard
import com.pocketlauncher.ui.games.launchPocketHubGameFromHome
import com.pocketlauncher.ui.theme.LocalAnimationsEnabled
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * Unified desktop wrapper for PocketHub resizable tiles (GameShortcut, GameSystemFolder, HubWidget)
 * giving 100% parity with Android system widgets:
 * - Initial-pass long-press + drag & drop repositioning with live displacement, page edge turning, and cross-screen transfer
 * - Anchored HubTilePopupMenu matching WidgetPopupMenu + real desktop blur via focusedPopupItemId
 * - Root-coordinate 4-corner resize handles with strict non-overlap, axis fallback, and elastic bounce when blocked
 * - Edit UI selection overlay support
 */
@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun HomeHubTileWrapper(
    item: HomeItem,
    page: Int,
    activeGridPage: Int,
    homeScreenKey: String,
    isSecondaryScreen: Boolean,
    gridConfig: GridConfig,
    screenSettings: ScreenSettings,
    hapticEnabled: Boolean,
    cellWidthDp: Dp,
    cellHeightDp: Dp,
    contextBlurRadius: Float,
    focusedPopupItemId: String?,
    homeAux: HomeAuxiliaryState,
    homeDrag: HomeDragState,
    homeGeometry: HomeGeometryState,
    homeItems: List<HomeItem>,
    tempDisplacements: Map<String, Pair<Int, Int>>?,
    screenTransferEvent: HomeGridRepository.ScreenTransferEvent?,
    incomingTransferOffsetY: Float,
    gamepadDispatcher: GamepadDispatcher?,
    clearContextPopups: () -> Unit,
    computeEdgeDirection: (Float) -> Int,
    computeOppositeDropDirection: (Float) -> Int,
    onMoveWidgetWithDisplacement: (String, Int, Int, Int) -> Boolean,
    onResizeWidgetBounds: (String, Int, Int, Int, Int) -> Boolean,
    onRemoveItem: (HomeItem) -> Unit,
    onOpenPocketHub: () -> Unit
) {
    val context = LocalContext.current
    val view = LocalView.current
    val hubScope = rememberCoroutineScope()
    val animEnabled = LocalAnimationsEnabled.current

    val isSelectedInEdit = homeAux.isEditingUi && item.id in homeAux.selectedItemIds
    val isResizingThis = item.id == homeAux.resizingWidgetId
    val isBeingDragged = homeAux.draggingHomeItem?.id == item.id
    val displaced = tempDisplacements?.get(item.id)
    val tileCol by animateFloatAsState(
        (displaced?.first ?: item.col).toFloat(),
        animationSpec = if (animEnabled) MaterialTheme.motionScheme.defaultSpatialSpec() else snap(),
        label = "hubTileCol"
    )
    val tileRow by animateFloatAsState(
        (displaced?.second ?: item.row).toFloat(),
        animationSpec = if (animEnabled) MaterialTheme.motionScheme.defaultSpatialSpec() else snap(),
        label = "hubTileRow"
    )
    val animW by animateDpAsState(
        targetValue = cellWidthDp * item.colSpan,
        animationSpec = if (animEnabled) MaterialTheme.motionScheme.fastSpatialSpec() else snap(),
        label = "hubTileW"
    )
    val animH by animateDpAsState(
        targetValue = cellHeightDp * item.rowSpan,
        animationSpec = if (animEnabled) MaterialTheme.motionScheme.fastSpatialSpec() else snap(),
        label = "hubTileH"
    )
    val isFocusedTile = homeAux.openFolderId == null &&
        activeGridPage == page &&
        homeAux.focusedCell?.let { (fc, fr) ->
            fc in item.col until (item.col + item.colSpan) &&
                fr in item.row until (item.row + item.rowSpan)
        } == true
    val tileBlur = if (!isResizingThis && item.id != focusedPopupItemId) contextBlurRadius else 0f

    val bounceX = remember(item.id) { Animatable(0f) }
    val bounceY = remember(item.id) { Animatable(0f) }
    fun triggerBlockedBounce(dx: Int, dy: Int) {
        if (hapticEnabled) view.performHapticFeedback(HapticFeedbackConstants.REJECT)
        if (!animEnabled) return
        val nudge = 18f
        hubScope.launch {
            if (dx != 0) {
                bounceX.snapTo(if (dx > 0) nudge else -nudge)
                bounceX.animateTo(0f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium))
            }
            if (dy != 0) {
                bounceY.snapTo(if (dy > 0) nudge else -nudge)
                bounceY.animateTo(0f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium))
            }
        }
    }

    val latestItem by rememberUpdatedState(item)
    val latestHomeItems by rememberUpdatedState(homeItems)
    val latestActivePage by rememberUpdatedState(activeGridPage)
    val latestGridConfig by rememberUpdatedState(gridConfig)
    val latestLockLayout by rememberUpdatedState(screenSettings.lockLayout)
    val latestIsEditingUi by rememberUpdatedState(homeAux.isEditingUi)
    val latestIsResizingThis by rememberUpdatedState(isResizingThis)
    var contentOriginInRoot by remember(item.id) { mutableStateOf(Offset.Zero) }
    val latestContentOrigin by rememberUpdatedState(contentOriginInRoot)

    val openLongPressMenu: () -> Unit = {
        if (hapticEnabled) view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
        when (latestItem) {
            is HomeItem.GameShortcut -> homeAux.gameShortcutMenuTargetId = latestItem.id
            is HomeItem.GameSystemFolder -> homeAux.gameSystemFolderMenuTargetId = latestItem.id
            is HomeItem.HubWidget -> homeAux.hubWidgetMenuTargetId = latestItem.id
            else -> Unit
        }
        if (!latestLockLayout) {
            homeAux.resizingWidgetId = latestItem.id
        }
    }

    val is1x1IconOnly = item is HomeItem.GameShortcut && item.colSpan == 1 && item.rowSpan == 1
    val cardInsetDp = if (is1x1IconOnly) 0.dp else 4.dp
    val cardCornerDp = when {
        is1x1IconOnly -> 18.dp
        item is HomeItem.HubWidget -> 24.dp
        else -> 22.dp
    }

    Box(
        modifier = Modifier
            .zIndex(if (isResizingThis || item.id == focusedPopupItemId) 10f else 0f)
            .offset(x = cellWidthDp * tileCol, y = cellHeightDp * tileRow)
            .graphicsLayer {
                translationX = bounceX.value
                translationY = bounceY.value + when {
                    homeDrag.incomingTransferItemId == item.id -> incomingTransferOffsetY
                    screenTransferEvent?.itemId == item.id &&
                        screenTransferEvent.targetScreenKey == homeScreenKey &&
                        homeDrag.completedTransferTimestamp != screenTransferEvent.timestamp ->
                        if (isSecondaryScreen) -homeGeometry.rootHeightPx else homeGeometry.rootHeightPx
                    else -> 0f
                }
            }
            .size(width = animW, height = animH)
            .then(if (tileBlur > 0f) Modifier.blur(tileBlur.dp) else Modifier)
            .then(if (isBeingDragged) Modifier.alpha(0f) else Modifier)
    ) {
        // Content container: intercepts long-press + drag on Initial pass (never keyed on isResizingThis!)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .onGloballyPositioned { contentOriginInRoot = it.positionInRoot() }
                .pointerInput(item.id) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                        if (latestIsEditingUi || homeAux.resizeHandleDragging) {
                            return@awaitEachGesture
                        }
                        val longPressTimeout = viewConfiguration.longPressTimeoutMillis
                        val touchSlop = viewConfiguration.touchSlop
                        val downTime = android.os.SystemClock.uptimeMillis()
                        val downRoot = latestContentOrigin + down.position

                        var longPressTriggered = false
                        var isDragging = false
                        var grabOffset = Offset.Zero

                        while (true) {
                            val event = if (!longPressTriggered) {
                                val rem = (longPressTimeout - (android.os.SystemClock.uptimeMillis() - downTime))
                                    .coerceAtLeast(1L)
                                val timed = withTimeoutOrNull(rem) {
                                    awaitPointerEvent(PointerEventPass.Initial)
                                }
                                if (timed == null) {
                                    longPressTriggered = true
                                    openLongPressMenu()
                                    continue
                                }
                                timed
                            } else {
                                awaitPointerEvent(PointerEventPass.Initial)
                            }

                            val change = event.changes.firstOrNull { it.id == down.id }
                            if (change == null || !change.pressed) {
                                if (longPressTriggered) {
                                    // Prevent child clickable from firing on lift after long-press
                                    change?.consume()
                                }
                                if (isDragging) {
                                    clearContextPopups()
                                    if (!homeDrag.crossScreenDropCompleted) {
                                        val target = homeAux.hoveredCell
                                        if (target != null) {
                                            val ok = onMoveWidgetWithDisplacement(
                                                latestItem.id,
                                                latestActivePage,
                                                target.first,
                                                target.second
                                            )
                                            if (!ok) {
                                                Toast.makeText(
                                                    context,
                                                    context.getString(R.string.error_no_space_here),
                                                    Toast.LENGTH_SHORT
                                                ).show()
                                            }
                                        }
                                    }
                                    if (!homeDrag.crossScreenTransferInProgress) {
                                        homeAux.draggingHomeItem = null
                                        homeAux.hoveredCell = null
                                        homeDrag.edgeDirection = 0
                                        homeDrag.oppositeDropDirection = 0
                                        homeDrag.crossScreenDropCompleted = false
                                    }
                                }
                                break
                            }

                            val curRoot = latestContentOrigin + change.position
                            val totalFromDown = curRoot - downRoot

                            if (!longPressTriggered) {
                                if (totalFromDown.getDistance() > touchSlop) {
                                    // If already in resize mode, dragging the tile body moves it immediately
                                    if (latestIsResizingThis && !latestLockLayout) {
                                        longPressTriggered = true
                                    } else {
                                        // Yield to LazyRow / HorizontalPager scroll
                                        break
                                    }
                                }
                            }

                            if (longPressTriggered) {
                                change.consume()
                                if (!isDragging && !latestLockLayout && totalFromDown.getDistance() > touchSlop) {
                                    val cur = latestItem
                                    isDragging = true
                                    clearContextPopups()
                                    homeAux.resizingWidgetId = null
                                    homeDrag.crossScreenDropCompleted = false
                                    homeDrag.oppositeDropDirection = 0
                                    homeAux.draggingHomeItem = cur
                                    val tileCenter = Offset(
                                        x = (cur.col + cur.colSpan / 2f) * homeGeometry.cellWidthPx,
                                        y = (cur.row + cur.rowSpan / 2f) * homeGeometry.cellHeightPx
                                    )
                                    val fingerInGrid = curRoot - homeDrag.gridOriginInRoot
                                    grabOffset = tileCenter - fingerInGrid
                                    homeDrag.dragFingerOffsetInGrid = tileCenter
                                    homeAux.hoveredCell = cur.col to cur.row
                                }
                                if (isDragging) {
                                    val cur = latestItem
                                    val nextOffset = (curRoot - homeDrag.gridOriginInRoot) + grabOffset
                                    homeDrag.dragFingerOffsetInGrid = nextOffset
                                    val cfg = latestGridConfig
                                    val nextCell = snapWidgetTargetCell(
                                        items = latestHomeItems,
                                        movingWidgetId = cur.id,
                                        page = latestActivePage,
                                        rawColFloat = (nextOffset.x / homeGeometry.cellWidthPx.coerceAtLeast(1f)) - cur.colSpan / 2f,
                                        rawRowFloat = (nextOffset.y / homeGeometry.cellHeightPx.coerceAtLeast(1f)) - cur.rowSpan / 2f,
                                        colSpan = cur.colSpan.coerceAtMost(cfg.columns),
                                        rowSpan = cur.rowSpan.coerceAtMost(cfg.rows),
                                        config = cfg
                                    )
                                    if (homeAux.hoveredCell != nextCell) {
                                        homeAux.hoveredCell = nextCell
                                        if (hapticEnabled) view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                    }
                                    homeDrag.edgeDirection = computeEdgeDirection(curRoot.x)
                                    homeDrag.oppositeDropDirection = computeOppositeDropDirection(curRoot.y)
                                }
                            }
                        }
                    }
                }
                .then(
                    if (item !is HomeItem.HubWidget && !homeAux.isEditingUi) {
                        Modifier.clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {
                                if (isResizingThis) {
                                    homeAux.resizingWidgetId = null
                                    clearContextPopups()
                                } else when (item) {
                                    is HomeItem.GameShortcut -> {
                                        val g = GameLibraryRepository.state.value.games.firstOrNull { it.id == item.gameId }
                                        launchPocketHubGameFromHome(context, g, homeScreenKey, hubScope)
                                    }
                                    is HomeItem.GameSystemFolder -> homeAux.openGameSystemFolderId = item.id
                                    else -> Unit
                                }
                            }
                        )
                    } else Modifier
                )
        ) {
            when (item) {
                is HomeItem.GameShortcut -> HomeGameShortcutTile(
                    item = item,
                    showLabel = screenSettings.showIconLabels,
                    isFocused = isFocusedTile
                )
                is HomeItem.GameSystemFolder -> HomeGameSystemFolderTile(
                    item = item,
                    showLabel = screenSettings.showIconLabels,
                    isFocused = isFocusedTile
                )
                is HomeItem.HubWidget -> PocketHubHomeWidgetCard(
                    item = item,
                    screenKey = homeScreenKey,
                    isFocused = isFocusedTile,
                    onOpenPocketHub = onOpenPocketHub,
                    onLongClick = {}
                )
                else -> Unit
            }
        }

        if (homeAux.isEditingUi) {
            UiEditSelectionOverlay(
                selected = isSelectedInEdit,
                onClick = {
                    homeAux.selectedItemIds = if (item.id in homeAux.selectedItemIds) {
                        homeAux.selectedItemIds - item.id
                    } else {
                        homeAux.selectedItemIds + item.id
                    }
                }
            )
        }

        // Aligned resize / edit highlight frame hugging the card's exact border
        if (isResizingThis || isSelectedInEdit) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(cardInsetDp)
                    .then(
                        if (isResizingThis) {
                            Modifier
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.09f), RoundedCornerShape(cardCornerDp))
                                .border(2.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(cardCornerDp))
                        } else {
                            Modifier.border(
                                1.5.dp,
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.55f),
                                RoundedCornerShape(cardCornerDp)
                            )
                        }
                    )
            )
        }

        // 4-corner resize handles: aligned directly to the card border, tracked in root coordinates
        if (isResizingThis) {
            val handleColor = MaterialTheme.colorScheme.primary
            val latestTile = rememberUpdatedState(item)
            val latestCellW = rememberUpdatedState(homeGeometry.cellWidthPx)
            val latestCellH = rememberUpdatedState(homeGeometry.cellHeightPx)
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
                var handleOriginInRoot by remember(item.id, corner) { mutableStateOf(Offset.Zero) }
                val latestHandleOrigin by rememberUpdatedState(handleOriginInRoot)

                Box(
                    modifier = Modifier
                        .align(alignment)
                        .padding(cardInsetDp)
                        .offset(
                            x = if (isLeft) -handleOffset else handleOffset,
                            y = if (isTop) -handleOffset else handleOffset
                        )
                        .size(width = handleHitW, height = handleHitH)
                        .onGloballyPositioned { handleOriginInRoot = it.positionInRoot() }
                        .pointerInput(item.id, corner) {
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                down.consume()
                                homeAux.resizeHandleDragging = true
                                clearContextPopups()

                                val startTile = latestTile.value
                                val startCol = startTile.col
                                val startRow = startTile.row
                                val startColSpan = startTile.colSpan
                                val startRowSpan = startTile.rowSpan
                                val startRightEdge = startCol + startColSpan
                                val startBottomEdge = startRow + startRowSpan
                                val startRoot = latestHandleOrigin + down.position
                                var snappedDeltaCols = 0
                                var snappedDeltaRows = 0
                                var lastBlockedDelta: Pair<Int, Int>? = null

                                try {
                                    while (true) {
                                        val event = awaitPointerEvent()
                                        val change = event.changes.firstOrNull { it.id == down.id }
                                        if (change == null || !change.pressed) break
                                        change.consume()

                                        val curRoot = latestHandleOrigin + change.position
                                        val cw = latestCellW.value.coerceAtLeast(1f)
                                        val ch = latestCellH.value.coerceAtLeast(1f)
                                        val rawCols = (curRoot.x - startRoot.x) / cw
                                        val rawRows = (curRoot.y - startRoot.y) / ch
                                        // Hysteresis deadband (0.62) prevents midpoint oscillation & haptic chatter
                                        while (rawCols >= snappedDeltaCols + 0.62f) snappedDeltaCols++
                                        while (rawCols <= snappedDeltaCols - 0.62f) snappedDeltaCols--
                                        while (rawRows >= snappedDeltaRows + 0.62f) snappedDeltaRows++
                                        while (rawRows <= snappedDeltaRows - 0.62f) snappedDeltaRows--
                                        val deltaCols = snappedDeltaCols
                                        val deltaRows = snappedDeltaRows

                                        val cur = latestTile.value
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
                                                lastBlockedDelta = null
                                                if (hapticEnabled) view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                            } else if (lastBlockedDelta != (deltaCols to deltaRows)) {
                                                lastBlockedDelta = deltaCols to deltaRows
                                                triggerBlockedBounce(
                                                    dx = (newCol - cur.col) + (newColSpan - cur.colSpan),
                                                    dy = (newRow - cur.row) + (newRowSpan - cur.rowSpan)
                                                )
                                            }
                                        } else {
                                            val hitBoundary = rawCol != newCol || rawRow != newRow ||
                                                rawColSpan != newColSpan || rawRowSpan != newRowSpan
                                            if (hitBoundary && (deltaCols != 0 || deltaRows != 0) &&
                                                lastBlockedDelta != (deltaCols to deltaRows)
                                            ) {
                                                lastBlockedDelta = deltaCols to deltaRows
                                                triggerBlockedBounce(
                                                    dx = if (rawCol != newCol || rawColSpan != newColSpan) deltaCols else 0,
                                                    dy = if (rawRow != newRow || rawRowSpan != newRowSpan) deltaRows else 0
                                                )
                                            }
                                        }
                                    }
                                } finally {
                                    homeAux.resizeHandleDragging = false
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

        // Anchored popup menus identical to WidgetPopupMenu (blurring all other desktop elements!)
        val usingGamepad = gamepadDispatcher?.usingGamepad == true
        when (item) {
            is HomeItem.GameShortcut -> if (homeAux.gameShortcutMenuTargetId == item.id) {
                val prefs by com.pocketlauncher.data.LauncherSettings.prefs.collectAsState()
                val isDual = prefs.isDualScreenActive()
                val libraryState by GameLibraryRepository.state.collectAsState()
                val liveGame = remember(libraryState.games, item.gameId) {
                    libraryState.games.firstOrNull { it.id == item.gameId }
                }
                val system = remember(liveGame?.systemId, item.systemId) {
                    GameSystem.fromId(liveGame?.systemId ?: item.systemId)
                }
                val curPreferred = liveGame?.let { prefs.gameHubGamePreferredScreens[it.id] }
                val prefScreenLabel = when (curPreferred) {
                    "primary" -> stringResource(R.string.settings_top_screen)
                    "secondary" -> stringResource(R.string.settings_bottom_screen)
                    else -> stringResource(R.string.preferred_screen_auto)
                }
                val actions = buildList {
                    if (liveGame != null) {
                        if (isDual) {
                            add(
                                HubTilePopupAction(
                                    icon = if (isSecondaryScreen) Icons.Rounded.ArrowUpward else Icons.Rounded.ArrowDownward,
                                    label = stringResource(if (isSecondaryScreen) R.string.menu_open_top_screen else R.string.menu_open_bottom_screen),
                                    accent = true,
                                    onClick = {
                                        homeAux.resizingWidgetId = null
                                        launchPocketHubGameFromHome(
                                            context,
                                            liveGame,
                                            homeScreenKey,
                                            hubScope,
                                            overrideScreenKey = if (isSecondaryScreen) "primary" else "secondary"
                                        )
                                    }
                                )
                            )
                            add(
                                HubTilePopupAction(
                                    icon = Icons.Rounded.SwapVert,
                                    label = stringResource(R.string.menu_preferred_screen_format, prefScreenLabel),
                                    onClick = {
                                        homeAux.resizingWidgetId = null
                                        homeAux.gamePreferredScreenDialogEntry = liveGame
                                    }
                                )
                            )
                        }
                        add(
                            HubTilePopupAction(
                                icon = Icons.Rounded.Info,
                                label = stringResource(R.string.pocket_hub_game_info_title),
                                onClick = {
                                    homeAux.resizingWidgetId = null
                                    homeAux.gameInfoDialogEntry = liveGame
                                }
                            )
                        )
                        if (liveGame.androidComponentName == null && system != null) {
                            add(
                                HubTilePopupAction(
                                    icon = Icons.Rounded.Tune,
                                    label = stringResource(R.string.game_hub_detail_emulator_picker_title),
                                    onClick = {
                                        homeAux.resizingWidgetId = null
                                        homeAux.gameEmulatorDialogEntry = liveGame
                                    }
                                )
                            )
                        }
                        add(
                            HubTilePopupAction(
                                icon = Icons.Rounded.EmojiEvents,
                                label = stringResource(R.string.pocket_hub_show_achievements),
                                onClick = {
                                    homeAux.resizingWidgetId = null
                                    homeAux.gameAchievementsDialogEntry = liveGame
                                }
                            )
                        )
                    }
                    if (!screenSettings.lockLayout) {
                        add(
                            HubTilePopupAction(
                                icon = Icons.Rounded.DeleteOutline,
                                label = stringResource(R.string.action_remove),
                                destructive = true,
                                onClick = {
                                    homeAux.resizingWidgetId = null
                                    onRemoveItem(item)
                                }
                            )
                        )
                    }
                }
                HubTilePopupMenu(
                    title = liveGame?.cleanTitle ?: item.fallbackTitle,
                    actions = actions,
                    gamepadFocus = usingGamepad,
                    onDismiss = { homeAux.gameShortcutMenuTargetId = null }
                )
            }

            is HomeItem.GameSystemFolder -> if (homeAux.gameSystemFolderMenuTargetId == item.id) {
                val actions = buildList {
                    add(
                        HubTilePopupAction(
                            icon = Icons.Rounded.SportsEsports,
                            label = stringResource(R.string.pocket_hub_open_in_hub),
                            onClick = {
                                homeAux.resizingWidgetId = null
                                onOpenPocketHub()
                            }
                        )
                    )
                    if (!screenSettings.lockLayout) {
                        add(
                            HubTilePopupAction(
                                icon = Icons.Rounded.DeleteOutline,
                                label = stringResource(R.string.action_remove),
                                destructive = true,
                                onClick = {
                                    homeAux.resizingWidgetId = null
                                    onRemoveItem(item)
                                }
                            )
                        )
                    }
                }
                HubTilePopupMenu(
                    title = item.fallbackLabel,
                    actions = actions,
                    gamepadFocus = usingGamepad,
                    onDismiss = { homeAux.gameSystemFolderMenuTargetId = null }
                )
            }

            is HomeItem.HubWidget -> if (homeAux.hubWidgetMenuTargetId == item.id) {
                val actions = buildList {
                    if (!screenSettings.lockLayout) {
                        add(
                            HubTilePopupAction(
                                icon = Icons.Rounded.DeleteOutline,
                                label = stringResource(R.string.menu_remove_widget),
                                destructive = true,
                                onClick = {
                                    homeAux.resizingWidgetId = null
                                    onRemoveItem(item)
                                }
                            )
                        )
                    }
                }
                HubTilePopupMenu(
                    title = "PocketHub",
                    actions = actions,
                    gamepadFocus = usingGamepad,
                    onDismiss = { homeAux.hubWidgetMenuTargetId = null }
                )
            }

            else -> Unit
        }
    }
}
