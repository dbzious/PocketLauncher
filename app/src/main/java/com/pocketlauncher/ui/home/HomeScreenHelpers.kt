package com.pocketlauncher.ui.home

import android.content.Context
import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.View
import android.widget.Toast
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.pager.PagerState
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.pocketlauncher.R
import com.pocketlauncher.data.AppInfo
import com.pocketlauncher.data.FolderItemRef
import com.pocketlauncher.data.FolderStyle
import com.pocketlauncher.data.GridConfig
import com.pocketlauncher.data.HomeGridRepository
import com.pocketlauncher.data.HomeItem
import com.pocketlauncher.data.LauncherSettings
import com.pocketlauncher.data.ScreenSettings
import com.pocketlauncher.ui.theme.animSpecOrSnap
import com.pocketlauncher.widget.WidgetOption
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val HELPER_EDGE_PAGE_SWITCH_DELAY_MS = 1000L

/**
 * Computes the desktop content motion modifier (folder blur, immersive folder scale/fade, and Edit UI scale/shift)
 * in its own composable frame to keep HomeScreen's bytecode register footprint compact.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun rememberHomeContentMotionModifier(
    isFolderVisuallyOpen: Boolean,
    folderStyle: FolderStyle,
    hoverOpenedFolderId: String?,
    emptyCellMenuActive: Boolean,
    isEditingUi: Boolean
): Modifier {
    val isImmersiveFolderOpen = isFolderVisuallyOpen && folderStyle == FolderStyle.IMMERSIVE
    val folderBackgroundBlur by animateDpAsState(
        targetValue = if (isFolderVisuallyOpen && !isImmersiveFolderOpen && hoverOpenedFolderId == null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) 6.dp else 0.dp,
        animationSpec = animSpecOrSnap(MaterialTheme.motionScheme.defaultEffectsSpec()),
        label = "folderBackgroundBlur"
    )
    val immersiveHomeScale by animateFloatAsState(
        targetValue = if (isImmersiveFolderOpen) 0.94f else 1f,
        animationSpec = animSpecOrSnap(
            if (isImmersiveFolderOpen) MaterialTheme.motionScheme.defaultSpatialSpec()
            else tween(durationMillis = 220, delayMillis = 30, easing = androidx.compose.animation.core.FastOutSlowInEasing)
        ),
        label = "immersive_home_scale"
    )
    val immersiveHomeAlpha by animateFloatAsState(
        targetValue = if (isImmersiveFolderOpen) 0f else 1f,
        animationSpec = animSpecOrSnap(
            if (isImmersiveFolderOpen) tween(durationMillis = 120)
            else tween(durationMillis = 180, delayMillis = 65)
        ),
        label = "immersive_home_alpha"
    )
    val editModeScale by animateFloatAsState(
        targetValue = if (emptyCellMenuActive) 0.78f else 1f,
        animationSpec = animSpecOrSnap(MaterialTheme.motionScheme.defaultSpatialSpec()),
        label = "home_edit_scale"
    )
    val editReservedWidthDp by animateDpAsState(
        targetValue = if (isEditingUi) 60.dp else 0.dp,
        animationSpec = animSpecOrSnap(MaterialTheme.motionScheme.fastSpatialSpec()),
        label = "home_edit_reserved_width"
    )
    return Modifier
        .fillMaxSize()
        .graphicsLayer {
            val reservedWidth = editReservedWidthDp.toPx()
            val availableScale = if (size.width > 0f) ((size.width - reservedWidth) / size.width).coerceIn(0f, 1f) else 1f
            val effectiveScale = minOf(editModeScale, availableScale) * immersiveHomeScale
            scaleX = effectiveScale
            scaleY = effectiveScale
            alpha = immersiveHomeAlpha
            translationX = -reservedWidth / 2f
            translationY = -(1f - editModeScale) * size.height * 0.35f
        }
        .blur(folderBackgroundBlur)
}

/**
 * Hosts HomeScreen's drag, edge-page-switch, cross-screen transfer, and external drag-tracking effects
 * in a separate composable frame so HomeScreen avoids Android ART register-limit verification issues.
 */
@Composable
internal fun HomeDragAndTransferEffects(
    context: Context,
    view: View,
    homeScreenKey: String,
    isSecondaryScreen: Boolean,
    isDualScreenActive: Boolean,
    hapticEnabled: Boolean,
    gridConfig: GridConfig,
    screenSettings: ScreenSettings,
    homeItems: List<HomeItem>,
    dockItems: Map<Int, FolderItemRef>,
    currentGridPage: Int,
    toolsPageOffset: Int,
    latestPageCount: Int,
    pagerState: PagerState,
    coroutineScope: CoroutineScope,
    homeGeometry: HomeGeometryState,
    homeDrag: HomeDragState,
    homeAux: HomeAuxiliaryState,
    editMove: EditUiMoveState,
    isAnyDragging: Boolean,
    screenTransferEvent: HomeGridRepository.ScreenTransferEvent?,
    incomingTransferOffsetY: Animatable<Float, AnimationVector1D>,
    crossScreenExitOffsetY: Animatable<Float, AnimationVector1D>,
    externalDraggedWidget: WidgetOption?,
    externalDragFingerRootPos: Offset?,
    onExternalWidgetTargetChange: (Triple<Int, Int, Int>?) -> Unit,
    externalDraggedApp: AppInfo?,
    externalAppDragFingerRootPos: Offset?,
    onExternalAppTargetChange: (Triple<Int, Int, Int>?) -> Unit,
    computeEdgeDirection: (Float) -> Int,
    onAddPage: () -> Int,
    onMoveItemToOppositeScreen: (String) -> Boolean,
    onMoveFolderItemToOppositeScreen: (String, Int) -> Boolean
) {
    LaunchedEffect(homeDrag.oppositeDropDirection, editMove.active) {
        if (!editMove.active || !isDualScreenActive || homeDrag.oppositeDropDirection == 0) return@LaunchedEffect
        delay(HELPER_EDGE_PAGE_SWITCH_DELAY_MS)
        val target = LauncherSettings.prefs.value.forScreen(!isSecondaryScreen)
        if (HomeGridRepository.moveGroupToOppositeScreen(
                context, homeScreenKey,
                if (isSecondaryScreen) "primary" else "secondary", editMove.ids,
                GridConfig(target.gridColumns, target.gridRows)
            )
        ) {
            editMove.cancel()
            homeAux.selectedItemIds = emptySet()
            homeDrag.edgeDirection = 0
        } else {
            Toast.makeText(context, R.string.screens_full_message, Toast.LENGTH_SHORT).show()
        }
        homeDrag.oppositeDropDirection = 0
    }

    LaunchedEffect(currentGridPage) {
        if (editMove.active) editMove.page = currentGridPage
    }

    LaunchedEffect(screenTransferEvent?.timestamp, homeScreenKey) {
        val event = screenTransferEvent ?: return@LaunchedEffect
        if (event.targetScreenKey != homeScreenKey) return@LaunchedEffect
        val travelDistance = (homeGeometry.rootHeightPx.takeIf { it > 1f } ?: homeGeometry.gridHeightPx) * .25f
        incomingTransferOffsetY.snapTo(if (isSecondaryScreen) -travelDistance else travelDistance)
        homeDrag.incomingTransferItemId = event.itemId
        snapshotFlow { pagerState.currentPage }.first { it == event.page + toolsPageOffset }
        incomingTransferOffsetY.animateTo(
            targetValue = 0f,
            animationSpec = tween(420, easing = LinearEasing)
        )
        homeDrag.completedTransferTimestamp = event.timestamp
        homeDrag.incomingTransferItemId = null
    }

    LaunchedEffect(homeDrag.oppositeDropDirection, homeAux.draggingHomeItem?.id, homeAux.folderDragOut?.folderId, homeAux.folderDragOut?.itemIndex) {
        val direction = homeDrag.oppositeDropDirection
        if (direction == 0 || (homeAux.draggingHomeItem == null && homeAux.folderDragOut == null)) return@LaunchedEffect
        delay(HELPER_EDGE_PAGE_SWITCH_DELAY_MS)
        if (homeDrag.oppositeDropDirection != direction) return@LaunchedEffect

        crossScreenExitOffsetY.snapTo(0f)
        homeDrag.crossScreenTransferInProgress = true
        homeDrag.crossScreenDropCompleted = true
        var moved = false
        try {
            moved = homeAux.draggingHomeItem?.let { onMoveItemToOppositeScreen(it.id) }
                ?: homeAux.folderDragOut?.let { onMoveFolderItemToOppositeScreen(it.folderId, it.itemIndex) }
                ?: false
            if (moved) {
                homeAux.shortcutMenuTargetId = null
                homeAux.folderMenuTargetId = null
                homeAux.widgetMenuTargetId = null
                homeAux.appPairMenuTargetId = null
                homeAux.resizingWidgetId = null
                homeAux.dockMenuSlot = null
                withContext(NonCancellable) {
                    crossScreenExitOffsetY.animateTo(
                        targetValue = if (direction > 0) homeGeometry.rootHeightPx * .25f else -homeGeometry.rootHeightPx * .25f,
                        animationSpec = tween(420, easing = LinearEasing)
                    )
                }
                homeAux.draggingHomeItem = null
                homeAux.folderDragOut = null
                homeAux.openFolderId = null
                homeAux.hoveredCell = null
                homeDrag.edgeDirection = 0
            } else {
                Toast.makeText(context, context.getString(R.string.screens_full_message), Toast.LENGTH_SHORT).show()
            }
        } finally {
            if (moved) {
                homeAux.draggingHomeItem = null
                homeAux.folderDragOut = null
                homeAux.openFolderId = null
                homeAux.hoveredCell = null
                homeDrag.edgeDirection = 0
            } else {
                homeDrag.crossScreenDropCompleted = false
            }
            homeDrag.crossScreenTransferInProgress = false
            homeDrag.oppositeDropDirection = 0
        }
    }

    LaunchedEffect(homeDrag.edgeDirection, isAnyDragging) {
        if (!isAnyDragging || homeDrag.edgeDirection == 0) {
            homeDrag.hasTriggeredEdgeForHold = false
            return@LaunchedEffect
        }
        if (homeDrag.hasTriggeredEdgeForHold) return@LaunchedEffect

        delay(HELPER_EDGE_PAGE_SWITCH_DELAY_MS)
        if (!isAnyDragging || homeDrag.edgeDirection == 0) return@LaunchedEffect

        val current = currentGridPage
        if (homeDrag.edgeDirection > 0 && current < HomeGridRepository.MAX_PAGES - 1) {
            homeDrag.hasTriggeredEdgeForHold = true
            val nextPage = current + 1
            if (nextPage >= latestPageCount) {
                onAddPage()
                snapshotFlow { latestPageCount }.first { it > nextPage }
            }
            if (hapticEnabled) view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
            coroutineScope.launch { pagerState.animateScrollToPage(nextPage + toolsPageOffset) }
        } else if (homeDrag.edgeDirection < 0 && current > 0) {
            homeDrag.hasTriggeredEdgeForHold = true
            if (hapticEnabled) view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
            coroutineScope.launch { pagerState.animateScrollToPage(current - 1 + toolsPageOffset) }
        }
    }

    LaunchedEffect(externalDraggedWidget, externalDragFingerRootPos, homeDrag.gridOriginInRoot, homeGeometry.cellWidthPx, homeGeometry.cellHeightPx, homeGeometry.gridWidthPx, currentGridPage) {
        val ext = externalDraggedWidget
        val rootPos = externalDragFingerRootPos
        if (ext != null && rootPos != null && homeGeometry.cellWidthPx > 0f && homeGeometry.cellHeightPx > 0f) {
            val inGrid = rootPos - homeDrag.gridOriginInRoot
            homeDrag.dragFingerOffsetInGrid = inGrid
            val wColSpan = ext.colSpan.coerceAtMost(gridConfig.columns)
            val wRowSpan = ext.rowSpan.coerceAtMost(gridConfig.rows)
            val nextCell = snapWidgetTargetCell(
                items = homeItems,
                movingWidgetId = "",
                page = currentGridPage,
                rawColFloat = (inGrid.x / homeGeometry.cellWidthPx) - wColSpan / 2f,
                rawRowFloat = (inGrid.y / homeGeometry.cellHeightPx) - wRowSpan / 2f,
                colSpan = wColSpan,
                rowSpan = wRowSpan,
                config = gridConfig
            )
            if (homeAux.hoveredCell != nextCell) {
                homeAux.hoveredCell = nextCell
                if (hapticEnabled) view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
            }
            onExternalWidgetTargetChange(Triple(currentGridPage, nextCell.first, nextCell.second))
            homeDrag.edgeDirection = computeEdgeDirection(rootPos.x)
        } else if (ext == null && externalDraggedApp == null && homeAux.draggingHomeItem == null && homeAux.folderDragOut == null) {
            homeAux.hoveredCell = null
            homeDrag.edgeDirection = 0
            onExternalWidgetTargetChange(null)
        }
    }

    LaunchedEffect(externalDraggedApp, externalAppDragFingerRootPos, homeDrag.gridOriginInRoot, homeGeometry.cellWidthPx, homeGeometry.cellHeightPx, homeGeometry.gridWidthPx, homeGeometry.gridHeightPx, currentGridPage, homeDrag.dockSlotBounds, dockItems, screenSettings.dockEnabled) {
        val extApp = externalDraggedApp
        val rootPos = externalAppDragFingerRootPos
        if (extApp != null && rootPos != null && homeGeometry.cellWidthPx > 0f && homeGeometry.cellHeightPx > 0f) {
            val dockSlot = if (screenSettings.dockEnabled) homeDrag.dockSlotBounds.entries.firstOrNull { it.value.contains(rootPos) && dockItems[it.key] == null }?.key else null
            homeDrag.dockDropTargetSlot = dockSlot
            val inGrid = rootPos - homeDrag.gridOriginInRoot
            val insideGrid = inGrid.x >= 0f && inGrid.x < homeGeometry.gridWidthPx && inGrid.y >= 0f && inGrid.y < homeGeometry.gridHeightPx
            homeDrag.dragFingerOffsetInGrid = inGrid
            val c = (inGrid.x / homeGeometry.cellWidthPx).toInt().coerceIn(0, (gridConfig.columns - 1).coerceAtLeast(0))
            val r = (inGrid.y / homeGeometry.cellHeightPx).toInt().coerceIn(0, (gridConfig.rows - 1).coerceAtLeast(0))
            val nextCell = if (dockSlot == null && insideGrid) c to r else null
            if (homeAux.hoveredCell != nextCell) {
                homeAux.hoveredCell = nextCell
                if (hapticEnabled) view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
            }
            onExternalAppTargetChange(if (dockSlot != null) Triple(-1, dockSlot, -1) else if (insideGrid) Triple(currentGridPage, c, r) else null)
            homeDrag.edgeDirection = computeEdgeDirection(rootPos.x)
        } else if (extApp == null && externalDraggedWidget == null && homeAux.draggingHomeItem == null && homeAux.folderDragOut == null) {
            homeAux.hoveredCell = null
            homeDrag.edgeDirection = 0
            onExternalAppTargetChange(null)
            homeDrag.dockDropTargetSlot = null
        }
    }
}
