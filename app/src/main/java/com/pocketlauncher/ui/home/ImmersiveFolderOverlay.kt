package com.pocketlauncher.ui.home

import android.content.Context
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.pocketlauncher.R
import com.pocketlauncher.data.AppCategory
import com.pocketlauncher.data.AppInfo
import com.pocketlauncher.data.DeviceType
import com.pocketlauncher.data.FolderItemRef
import com.pocketlauncher.data.FolderStyle
import com.pocketlauncher.data.GridConfig
import com.pocketlauncher.data.HomeGridRepository
import com.pocketlauncher.data.HomeItem
import com.pocketlauncher.data.LauncherSettings
import com.pocketlauncher.data.ScreenSettings
import com.pocketlauncher.input.GamepadAction
import com.pocketlauncher.input.GamepadDispatcher
import com.pocketlauncher.ui.components.ChangeCategoryDialog
import com.pocketlauncher.ui.theme.LocalAnimationsEnabled
import com.pocketlauncher.ui.theme.animSpecOrSnap
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.roundToInt

internal data class ImmersiveFolderGridSpec(
    val columns: Int,
    val rows: Int,
    val iconSizeDp: Int,
    val cellWidthDp: Int,
    val cellHeightDp: Int,
    val horizontalSpacingDp: Int,
    val verticalSpacingDp: Int
) {
    val pageCapacity: Int get() = (columns * rows).coerceAtLeast(1)
    val cellPitchXDp: Int get() = cellWidthDp + horizontalSpacingDp
    val cellPitchYDp: Int get() = cellHeightDp + verticalSpacingDp
}

/**
 * Pure adaptive layout spec for borderless full-screen immersive folders across phone, handheld, and dual displays.
 * Keeps generous airy spacing around crisp icons, respecting whether desktop icon labels are enabled.
 */
internal fun computeImmersiveFolderGridSpec(
    availableWidthDp: Float,
    availableHeightDp: Float,
    deviceType: DeviceType,
    showLabels: Boolean = true,
    baseIconSizeDp: Int = 58
): ImmersiveFolderGridSpec {
    val safeWidth = availableWidthDp.coerceAtLeast(240f)
    val safeHeight = availableHeightDp.coerceAtLeast(240f)
    val isPortraitOrPhone = deviceType == DeviceType.PHONE || safeHeight > safeWidth
    val labelExtra = if (showLabels) 28 else 8
    return if (isPortraitOrPhone) {
        val columns = 3
        val rows = if (safeHeight >= 560f) 4 else 3
        val hSpacing = ((safeWidth * 0.085f).roundToInt()).coerceIn(22, 42)
        val vSpacing = if (showLabels) 18 else 28
        val targetIcon = (baseIconSizeDp * 1.10f).roundToInt().coerceIn(54, 68)
        val maxCellW = (((safeWidth - 76f) - hSpacing * (columns - 1)) / columns).toInt().coerceAtLeast(62)
        val iconSize = targetIcon.coerceAtMost(maxCellW - 6).coerceAtLeast(48)
        val cellWidth = (iconSize + if (showLabels) 16 else 8).coerceIn(62, maxCellW)
        val maxCellH = (((safeHeight - 230f) - vSpacing * (rows - 1)) / rows).toInt().coerceAtLeast(62)
        val cellHeight = (iconSize + labelExtra).coerceIn(60, maxCellH.coerceAtLeast(60))
        ImmersiveFolderGridSpec(
            columns = columns,
            rows = rows,
            iconSizeDp = iconSize,
            cellWidthDp = cellWidth,
            cellHeightDp = cellHeight,
            horizontalSpacingDp = hSpacing,
            verticalSpacingDp = vSpacing
        )
    } else {
        val columns = 4
        val rows = if (safeHeight >= 330f) 3 else 2
        val hSpacing = if (safeWidth >= 740f) 44 else 34
        val vSpacing = if (showLabels) 16 else 24
        val targetIcon = (baseIconSizeDp * 1.10f).roundToInt().coerceIn(56, 68)
        val maxGridW = (safeWidth * 0.72f).coerceAtMost(500f)
        val maxCellW = (((maxGridW) - hSpacing * (columns - 1)) / columns).toInt().coerceAtLeast(64)
        val maxCellH = (((safeHeight - 150f) - vSpacing * (rows - 1)) / rows).toInt().coerceAtLeast(60)
        val iconSize = minOf(targetIcon, maxCellW - 6, maxCellH - labelExtra).coerceIn(48, 68)
        val cellWidth = (iconSize + if (showLabels) 16 else 8).coerceIn(64, maxCellW)
        val cellHeight = (iconSize + labelExtra).coerceIn(58, maxCellH.coerceAtLeast(58))
        ImmersiveFolderGridSpec(
            columns = columns,
            rows = rows,
            iconSizeDp = iconSize,
            cellWidthDp = cellWidth,
            cellHeightDp = cellHeight,
            horizontalSpacingDp = hSpacing,
            verticalSpacingDp = vSpacing
        )
    }
}

/**
 * Shared gamepad handler for any open desktop folder (both Popup and Immersive styles).
 */
internal fun handleOpenFolderGamepadAction(
    action: GamepadAction,
    activeOpenFolder: HomeItem.Folder,
    folderStyle: FolderStyle = FolderStyle.POPUP,
    homeAux: HomeAuxiliaryState,
    appsByComponent: Map<String, AppInfo>,
    isDualScreenActive: Boolean,
    hapticEnabled: Boolean,
    view: View,
    onLaunchApp: (AppInfo) -> Unit,
    onLaunchOppositeScreen: (AppInfo) -> Unit
): Boolean {
    val defaultCols = if (LauncherSettings.prefs.value.deviceType == DeviceType.PHONE) 3 else 4
    val metrics = FolderPageUi.metrics(activeOpenFolder.id, defaultCols)
    val size = activeOpenFolder.items.size
    return when (action) {
        GamepadAction.BACK -> {
            if (folderStyle == FolderStyle.IMMERSIVE) {
                homeAux.folderClosingId = activeOpenFolder.id
            } else {
                homeAux.openFolderId = null
            }
            true
        }
        GamepadAction.DPAD_LEFT,
        GamepadAction.DPAD_RIGHT,
        GamepadAction.DPAD_UP,
        GamepadAction.DPAD_DOWN -> {
            homeAux.folderGamepadFocus = true
            if (size > 0) {
                val next = when (action) {
                    GamepadAction.DPAD_LEFT -> (homeAux.focusedFolderIndex - 1).coerceAtLeast(0)
                    GamepadAction.DPAD_RIGHT -> (homeAux.focusedFolderIndex + 1).coerceAtMost(size - 1)
                    GamepadAction.DPAD_UP -> (homeAux.focusedFolderIndex - metrics.columns).coerceAtLeast(0)
                    GamepadAction.DPAD_DOWN -> (homeAux.focusedFolderIndex + metrics.columns).coerceAtMost(size - 1)
                    else -> homeAux.focusedFolderIndex
                }
                homeAux.focusedFolderIndex = next
                FolderPageUi.set(activeOpenFolder.id, next / metrics.pageCapacity)
            }
            true
        }
        GamepadAction.PREV_PAGE,
        GamepadAction.NEXT_PAGE -> {
            if (size > 0) {
                val pageCount = ((size + metrics.pageCapacity - 1) / metrics.pageCapacity).coerceAtLeast(1)
                val curPage = FolderPageUi.get(activeOpenFolder.id).coerceIn(0, pageCount - 1)
                val targetPage = if (action == GamepadAction.PREV_PAGE) {
                    (curPage - 1).coerceAtLeast(0)
                } else {
                    (curPage + 1).coerceAtMost(pageCount - 1)
                }
                FolderPageUi.set(activeOpenFolder.id, targetPage)
                homeAux.folderGamepadFocus = true
                homeAux.focusedFolderIndex = (targetPage * metrics.pageCapacity).coerceIn(0, size - 1)
            }
            true
        }
        GamepadAction.ACTIVATE_PRIMARY -> {
            val ref = activeOpenFolder.items.getOrNull(homeAux.focusedFolderIndex)
            val app = ref?.let { appsByComponent[it.componentKey] }
            if (app != null) {
                homeAux.openFolderId = null
                onLaunchApp(app)
            }
            true
        }
        GamepadAction.ACTIVATE_OPPOSITE -> {
            if (isDualScreenActive) {
                val ref = activeOpenFolder.items.getOrNull(homeAux.focusedFolderIndex)
                val app = ref?.let { appsByComponent[it.componentKey] }
                if (app != null) {
                    if (hapticEnabled) view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                    homeAux.openFolderId = null
                    onLaunchOppositeScreen(app)
                }
            }
            true
        }
        GamepadAction.CONTEXT_MENU -> {
            homeAux.folderItemMenuKey = activeOpenFolder.items.getOrNull(homeAux.focusedFolderIndex)?.componentKey
            true
        }
        else -> true
    }
}

/** Shared animated pill page indicator for Popup and Immersive folders. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun FolderPageIndicatorDots(
    pageCount: Int,
    currentPage: Int,
    onSelectPage: (Int) -> Unit,
    activeColor: Color = MaterialTheme.colorScheme.primary,
    inactiveColor: Color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
    modifier: Modifier = Modifier
) {
    if (pageCount <= 1) return
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        repeat(pageCount) { page ->
            val selected = page == currentPage
            val dotWidth by animateDpAsState(
                targetValue = if (selected) 18.dp else 6.dp,
                animationSpec = animSpecOrSnap(MaterialTheme.motionScheme.fastSpatialSpec()),
                label = "fldDotW_$page"
            )
            val dotColor by animateColorAsState(
                targetValue = if (selected) activeColor else inactiveColor,
                animationSpec = animSpecOrSnap(MaterialTheme.motionScheme.fastEffectsSpec()),
                label = "fldDotC_$page"
            )
            Box(
                Modifier
                    .size(width = dotWidth, height = 6.dp)
                    .clip(CircleShape)
                    .background(dotColor)
                    .clickable { onSelectPage(page) }
            )
        }
    }
}

/**
 * Shared pointer interaction for an app inside an open folder:
 * tap to launch, long-press for context menu, drag inside to reorder, drag outside to extract onto home.
 */
internal fun Modifier.folderItemGesture(
    openFolder: HomeItem.Folder,
    itemIndex: Int,
    ref: FolderItemRef,
    app: AppInfo,
    folderCols: Int,
    folderRows: Int,
    pageCapacity: Int,
    folderPage: Int,
    cellPitchX: Dp,
    cellPitchY: Dp,
    gridConfig: GridConfig,
    homeItems: List<HomeItem>,
    latestHomeItems: List<HomeItem>,
    pagerState: PagerState,
    homeGeometry: HomeGeometryState,
    homeDrag: HomeDragState,
    homeAux: HomeAuxiliaryState,
    hapticEnabled: Boolean,
    view: View,
    density: Density,
    getItemOriginInRoot: () -> Offset,
    getFolderPanelBounds: () -> Rect,
    getFolderGridOrigin: () -> Offset,
    onReorderTargetChange: (Int?) -> Unit,
    clearContextPopups: () -> Unit,
    computeEdgeDirection: (Float) -> Int,
    computeOppositeDropDirection: (Float) -> Int,
    updateHoverFolderDrag: (Offset) -> Unit,
    onExtractFromFolder: (String, Int, Int, Int, Int) -> Unit,
    onLaunchApp: (AppInfo) -> Unit,
    latestReorderFolderItem: (String, Int, Int) -> Unit
): Modifier = this.pointerInput(openFolder.id, gridConfig, folderCols, folderRows, pageCapacity, folderPage) {
    awaitEachGesture {
        try {
            val down = awaitFirstDown(requireUnconsumed = false)
            val longPressTimeout = viewConfiguration.longPressTimeoutMillis
            val touchSlop = viewConfiguration.touchSlop
            val downTime = android.os.SystemClock.uptimeMillis()

            var longPressTriggered = false
            var draggingOut = false
            var preDrag = Offset.Zero
            var postDrag = Offset.Zero
            var lastSnappedCell: Pair<Int, Int>? = null
            var currentFolderIndex = itemIndex

            while (true) {
                val event = if (!longPressTriggered) {
                    val rem = (longPressTimeout - (android.os.SystemClock.uptimeMillis() - downTime)).coerceAtLeast(1L)
                    val timed = withTimeoutOrNull(rem) { awaitPointerEvent(PointerEventPass.Main) }
                    if (timed == null) {
                        longPressTriggered = true
                        homeAux.folderItemMenuKey = ref.componentKey
                        if (hapticEnabled) view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                        continue
                    }
                    timed
                } else {
                    awaitPointerEvent(PointerEventPass.Main)
                }

                val change = event.changes.firstOrNull { it.id == down.id }
                if (change == null || !change.pressed) {
                    change?.consume()
                    if (!longPressTriggered) {
                        homeAux.openFolderId = null
                        onLaunchApp(app)
                    } else if (draggingOut && !homeDrag.crossScreenDropCompleted) {
                        val target = homeAux.hoveredCell
                        val dropPage = pagerState.currentPage
                        if (homeDrag.hoverOpenedFolderId == openFolder.id && homeDrag.hoverFolderBounds.contains(homeDrag.hoverFolderFinger)) {
                            val insertAt = (homeDrag.hoverFolderInsertIndex ?: currentFolderIndex).coerceIn(0, openFolder.items.lastIndex)
                            homeDrag.hoverOpenedFolderId = null
                            homeDrag.hoverFolderInsertIndex = null
                            homeAux.folderDragOut = null
                            latestReorderFolderItem(openFolder.id, currentFolderIndex, insertAt)
                        } else if (target != null &&
                            HomeGridRepository.canPlaceItem(latestHomeItems, "", dropPage, target.first, target.second, gridConfig, 1, 1)
                        ) {
                            onExtractFromFolder(openFolder.id, currentFolderIndex, dropPage, target.first, target.second)
                        }
                        if (homeDrag.hoverOpenedFolderId != null || homeAux.folderDragOut != null) {
                            homeAux.openFolderId = null
                        }
                    }
                    if (draggingOut) clearContextPopups()
                    if (!homeDrag.crossScreenTransferInProgress) {
                        homeAux.folderDragOut = null
                        homeAux.hoveredCell = null
                        homeDrag.edgeDirection = 0
                        homeDrag.oppositeDropDirection = 0
                        homeDrag.crossScreenDropCompleted = false
                    }
                    break
                }

                val delta = change.positionChange()
                if (!longPressTriggered) {
                    preDrag += delta
                    if (hypot(preDrag.x, preDrag.y) > touchSlop) break
                } else if (delta != Offset.Zero) {
                    change.consume()
                    postDrag += delta
                    if (hypot(postDrag.x, postDrag.y) > touchSlop) homeAux.folderItemMenuKey = null
                    val fingerInRoot = getItemOriginInRoot() + change.position
                    val panelBounds = getFolderPanelBounds()
                    val insideFolder = panelBounds.contains(fingerInRoot)
                    homeAux.folderDragFingerRoot = fingerInRoot
                    val targetIndex = if (insideFolder) {
                        val local = fingerInRoot - getFolderGridOrigin()
                        val pitchX = with(density) { cellPitchX.toPx() }
                        val pitchY = with(density) { cellPitchY.toPx() }
                        val col = (local.x / pitchX).toInt()
                        val row = (local.y / pitchY).toInt()
                        val index = folderPage * pageCapacity + row * folderCols + col
                        index.takeIf {
                            local.x >= 0f && local.y >= 0f &&
                                col in 0 until folderCols && row in 0 until folderRows &&
                                it in openFolder.items.indices && it != currentFolderIndex
                        }
                    } else null
                    onReorderTargetChange(targetIndex)
                    if (insideFolder && targetIndex != null && targetIndex != currentFolderIndex) {
                        latestReorderFolderItem(openFolder.id, currentFolderIndex, targetIndex)
                        currentFolderIndex = targetIndex
                        homeAux.folderDragCurrentIndex = targetIndex
                        if (hapticEnabled) view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    }
                    if (!draggingOut && insideFolder && hypot(postDrag.x, postDrag.y) > touchSlop) {
                        homeAux.folderInternalDragApp = app
                        homeAux.folderDragCurrentIndex = currentFolderIndex
                    }
                    if (!draggingOut && !insideFolder && hypot(postDrag.x, postDrag.y) > touchSlop) {
                        draggingOut = true
                        onReorderTargetChange(null)
                        homeAux.folderInternalDragApp = null
                        homeAux.folderDragFingerRoot = null
                        homeAux.folderDragCurrentIndex = -1
                        homeDrag.crossScreenDropCompleted = false
                        homeDrag.oppositeDropDirection = 0
                        homeAux.folderDragOut = FolderDragOutState(
                            folderId = openFolder.id,
                            itemIndex = currentFolderIndex,
                            app = app
                        )
                        homeDrag.dragFingerOffsetInGrid = fingerInRoot - homeDrag.gridOriginInRoot
                    } else if (draggingOut) {
                        homeDrag.dragFingerOffsetInGrid += delta
                    }

                    if (draggingOut) {
                        val fx = homeDrag.dragFingerOffsetInGrid.x
                        val fy = homeDrag.dragFingerOffsetInGrid.y
                        if (homeDrag.hoverOpenedFolderId != null) {
                            updateHoverFolderDrag(homeDrag.gridOriginInRoot + homeDrag.dragFingerOffsetInGrid)
                        }
                        homeDrag.edgeDirection = computeEdgeDirection(homeDrag.gridOriginInRoot.x + fx)
                        homeDrag.oppositeDropDirection = computeOppositeDropDirection(homeDrag.gridOriginInRoot.y + fy)

                        val targetCol = (fx / homeGeometry.cellWidthPx).toInt().coerceIn(0, gridConfig.columns - 1)
                        val targetRow = (fy / homeGeometry.cellHeightPx).toInt().coerceIn(0, gridConfig.rows - 1)
                        val targetCell = targetCol to targetRow
                        homeAux.hoveredCell = targetCell

                        if (targetCell != lastSnappedCell) {
                            lastSnappedCell = targetCell
                            if (hapticEnabled &&
                                HomeGridRepository.canPlaceItem(homeItems, "", pagerState.currentPage, targetCol, targetRow, gridConfig, 1, 1)
                            ) {
                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            }
                        }
                    }
                }
            }
        } finally {
            homeAux.folderDragOut = null
            homeDrag.hoverOpenedFolderId = null
            homeDrag.hoverFolderInsertIndex = null
            onReorderTargetChange(null)
            homeAux.folderInternalDragApp = null
            homeAux.folderDragFingerRoot = null
            homeAux.folderDragCurrentIndex = -1
            homeAux.hoveredCell = null
            homeDrag.edgeDirection = 0
        }
    }
}

/**
 * Borderless full-screen immersive folder overlay:
 * - Pure full-screen blurred wallpaper backdrop with no card or frame around the icons.
 * - Icons morph directly from the folder icon's exact position and mini-grid scale on open,
 *   and smoothly glide back into the folder icon on close in sync with desktop fade & blur lift.
 * - Clean centered editable title above the grid, airy icon spacing respecting showIconLabels,
 *   and smooth full-screen horizontal pagination.
 */
@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun ImmersiveFolderOverlay(
    openFolder: HomeItem.Folder,
    context: Context,
    homeScreenKey: String,
    gridConfig: GridConfig,
    appsByComponent: Map<String, AppInfo>,
    homeItems: List<HomeItem>,
    latestHomeItems: List<HomeItem>,
    screenSettings: ScreenSettings,
    isSecondaryScreen: Boolean,
    isDualScreenActive: Boolean,
    hapticEnabled: Boolean,
    materialBgColor: Int,
    packVersion: Int,
    pagerState: PagerState,
    gamepadDispatcher: GamepadDispatcher?,
    homeGeometry: HomeGeometryState,
    homeDrag: HomeDragState,
    homeAux: HomeAuxiliaryState,
    isAnyDragging: Boolean,
    preferredScreenByPackage: Map<String, String>,
    view: View,
    density: Density,
    clearContextPopups: () -> Unit,
    computeEdgeDirection: (Float) -> Int,
    computeOppositeDropDirection: (Float) -> Int,
    updateHoverFolderDrag: (Offset) -> Unit,
    onRenameFolder: (String, String) -> Unit,
    onExtractFromFolder: (String, Int, Int, Int, Int) -> Unit,
    onLaunchApp: (AppInfo) -> Unit,
    onLaunchOppositeScreen: (AppInfo) -> Unit,
    onLaunchPinnedShortcut: (String, String, Boolean) -> Unit,
    onChangePreferredScreen: (AppInfo) -> Unit,
    onUninstallApp: (AppInfo) -> Unit,
    latestReorderFolderItem: (String, Int, Int) -> Unit
) {
    val animationsEnabled = LocalAnimationsEnabled.current
    val scope = rememberCoroutineScope()
    val deviceType = LauncherSettings.prefs.value.deviceType
    val isDraggingOut = homeAux.folderDragOut != null && homeDrag.hoverOpenedFolderId != openFolder.id
    val isClosing = homeAux.folderClosingId == openFolder.id

    val openProgress = remember(openFolder.id) { Animatable(if (animationsEnabled) 0f else 1f) }
    val pullOffset = remember(openFolder.id) { Animatable(0f) }
    val pageSwipeOffset = remember(openFolder.id) { Animatable(0f) }
    val pullDismissThresholdPx = with(density) { 88.dp.toPx() }
    val fastSpatialFloat = MaterialTheme.motionScheme.fastSpatialSpec<Float>()

    val requestClose: () -> Unit = {
        if (homeAux.folderClosingId != openFolder.id) {
            if (!animationsEnabled) {
                homeAux.folderClosingId = null
                homeAux.openFolderId = null
            } else {
                homeAux.folderClosingId = openFolder.id
            }
        }
    }

    LaunchedEffect(openFolder.id, isClosing, animationsEnabled) {
        if (isClosing) {
            if (animationsEnabled) {
                openProgress.animateTo(0f, tween(durationMillis = 210, easing = FastOutSlowInEasing))
            } else {
                openProgress.snapTo(0f)
            }
            homeAux.folderClosingId = null
            homeAux.openFolderId = null
        } else {
            if (animationsEnabled) {
                openProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(
                        dampingRatio = 0.88f,
                        stiffness = Spring.StiffnessMedium
                    )
                )
            } else {
                openProgress.snapTo(1f)
            }
        }
    }

    BackHandler(enabled = !isDraggingOut && !isClosing) {
        if (homeAux.folderItemMenuKey != null) {
            homeAux.folderItemMenuKey = null
        } else {
            requestClose()
        }
    }

    val folderMenuBlur by animateDpAsState(
        targetValue = if (homeAux.folderItemMenuKey != null && !isAnyDragging) 10.dp else 0.dp,
        animationSpec = animSpecOrSnap(MaterialTheme.motionScheme.defaultEffectsSpec()),
        label = "immersiveFolderMenuBlur"
    )

    var folderPanelBounds by remember(openFolder.id) { mutableStateOf(Rect.Zero) }
    var folderGridOrigin by remember(openFolder.id) { mutableStateOf(Offset.Zero) }
    var gridCenterInRoot by remember(openFolder.id) { mutableStateOf(Offset.Zero) }
    var gridMeasuredWidthPx by remember(openFolder.id) { mutableStateOf(0f) }
    var folderReorderTargetIndex by remember(openFolder.id) { mutableStateOf<Int?>(null) }
    var categoryPickerApp by remember(openFolder.id) { mutableStateOf<AppInfo?>(null) }

    // Exact center of the closed folder icon on the desktop grid in root coordinates (accounting for 8.dp grid padding).
    val gridPadPx = with(density) { 8.dp.toPx() }
    val folderCenterInRoot = remember(
        openFolder.id,
        openFolder.col,
        openFolder.row,
        homeDrag.gridOriginInRoot,
        homeGeometry.cellWidthPx,
        homeGeometry.cellHeightPx,
        gridPadPx
    ) {
        Offset(
            x = homeDrag.gridOriginInRoot.x + gridPadPx + (openFolder.col + 0.5f) * homeGeometry.cellWidthPx,
            y = homeDrag.gridOriginInRoot.y + gridPadPx + (openFolder.row + 0.5f) * homeGeometry.cellHeightPx
        )
    }
    val closedMiniGridPx = with(density) { (screenSettings.iconSizeDp.dp * 0.68f).toPx() }
    val startMorphScale = if (gridMeasuredWidthPx > 1f) {
        (closedMiniGridPx / gridMeasuredWidthPx).coerceIn(0.16f, 0.36f)
    } else 0.22f

    val previewInsert = if (homeDrag.hoverOpenedFolderId == openFolder.id) homeDrag.hoverFolderInsertIndex else null
    val previewCount = openFolder.items.size + if (previewInsert != null) 1 else 0

    val insetPadding = if (screenSettings.immersiveMode) {
        WindowInsets.safeDrawing
    } else {
        WindowInsets.navigationBars.only(WindowInsetsSides.Bottom)
    }

    BoxWithConstraints(
        modifier = Modifier
            .zIndex(30f)
            .fillMaxSize()
            .alpha(if (isDraggingOut) 0f else 1f)
            .clickable(
                enabled = !isDraggingOut && !isClosing,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = requestClose
            )
            .windowInsetsPadding(insetPadding)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        val spec = remember(maxWidth, maxHeight, deviceType, screenSettings.showIconLabels, screenSettings.iconSizeDp) {
            computeImmersiveFolderGridSpec(
                availableWidthDp = maxWidth.value,
                availableHeightDp = maxHeight.value,
                deviceType = deviceType,
                showLabels = screenSettings.showIconLabels,
                baseIconSizeDp = screenSettings.iconSizeDp
            )
        }
        LaunchedEffect(openFolder.id, spec) {
            FolderPageUi.setMetrics(
                openFolder.id,
                FolderGridMetrics(
                    columns = spec.columns,
                    rows = spec.rows,
                    cellPitchXDp = spec.cellPitchXDp.toFloat(),
                    cellPitchYDp = spec.cellPitchYDp.toFloat()
                )
            )
        }

        val pageCountInFolder = ((previewCount + spec.pageCapacity - 1) / spec.pageCapacity).coerceAtLeast(1)
        val folderPage = FolderPageUi.get(openFolder.id).coerceIn(0, pageCountInFolder - 1)

        var lastAnimatedPage by remember(openFolder.id) { mutableIntStateOf(folderPage) }
        val gridWidthDp = spec.cellWidthDp.dp * spec.columns + spec.horizontalSpacingDp.dp * (spec.columns - 1)
        val gridHeightDp = spec.cellHeightDp.dp * spec.rows + spec.verticalSpacingDp.dp * (spec.rows - 1)
        val pageWidthPx = with(density) { gridWidthDp.toPx() }
        val pageStepPx = pageWidthPx + with(density) { 48.dp.toPx() }

        LaunchedEffect(folderPage) {
            if (folderPage != lastAnimatedPage) {
                val direction = if (folderPage > lastAnimatedPage) 1f else -1f
                lastAnimatedPage = folderPage
                if (animationsEnabled) {
                    val startOffset = if (abs(pageSwipeOffset.value) > 1f) {
                        direction * pageStepPx + pageSwipeOffset.value
                    } else {
                        direction * pageWidthPx * 0.25f
                    }
                    pageSwipeOffset.snapTo(startOffset)
                    pageSwipeOffset.animateTo(0f, fastSpatialFloat)
                } else {
                    pageSwipeOffset.snapTo(0f)
                }
            }
        }

        val pageItemsCount = (previewCount - folderPage * spec.pageCapacity).coerceIn(1, spec.pageCapacity)
        val occupiedRows = ((pageItemsCount + spec.columns - 1) / spec.columns).coerceIn(1, spec.rows)
        val occupiedCols = pageItemsCount.coerceAtMost(spec.columns).coerceAtLeast(1)
        val occupiedWidthPx = with(density) { (spec.cellWidthDp.dp * occupiedCols + spec.horizontalSpacingDp.dp * (occupiedCols - 1)).toPx() }
        val occupiedHeightPx = with(density) { (spec.cellHeightDp.dp * occupiedRows + spec.verticalSpacingDp.dp * (occupiedRows - 1)).toPx() }
        val fullGridHeightPx = with(density) { gridHeightDp.toPx() }.coerceAtLeast(1f)
        val pivotFractionX = (occupiedWidthPx / 2f / pageWidthPx.coerceAtLeast(1f)).coerceIn(0.1f, 0.9f)
        val pivotFractionY = (occupiedHeightPx / 2f / fullGridHeightPx).coerceIn(0.1f, 0.9f)

        val isPortrait = maxHeight > maxWidth
        val titleToGridGap = if (isPortrait) 38.dp else 26.dp
        val dragOutPadPx = with(density) { 28.dp.toPx() }

        // Full-screen swipe area so horizontal paging works smoothly anywhere on screen.
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(openFolder.id, folderPage, pageCountInFolder, pageWidthPx) {
                    if (pageCountInFolder <= 1) return@pointerInput
                    var totalDrag = 0f
                    detectHorizontalDragGestures(
                        onDragStart = { totalDrag = 0f },
                        onHorizontalDrag = { change, amount ->
                            change.consume()
                            val atFirst = folderPage == 0 && totalDrag + amount > 0f
                            val atLast = folderPage == pageCountInFolder - 1 && totalDrag + amount < 0f
                            val damped = if (atFirst || atLast) amount * 0.28f else amount
                            totalDrag += damped
                            scope.launch { pageSwipeOffset.snapTo(totalDrag) }
                        },
                        onDragEnd = {
                            val threshold = (pageWidthPx * 0.16f).coerceAtLeast(with(density) { 40.dp.toPx() })
                            val next = when {
                                totalDrag < -threshold -> (folderPage + 1).coerceAtMost(pageCountInFolder - 1)
                                totalDrag > threshold -> (folderPage - 1).coerceAtLeast(0)
                                else -> folderPage
                            }
                            if (next != folderPage) {
                                FolderPageUi.set(openFolder.id, next)
                            } else {
                                scope.launch {
                                    if (animationsEnabled) pageSwipeOffset.animateTo(0f, fastSpatialFloat)
                                    else pageSwipeOffset.snapTo(0f)
                                }
                            }
                        },
                        onDragCancel = {
                            scope.launch {
                                if (animationsEnabled) pageSwipeOffset.animateTo(0f, fastSpatialFloat)
                                else pageSwipeOffset.snapTo(0f)
                            }
                        }
                    )
                }
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.fillMaxWidth()
            ) {
                // Clean centered title floating directly over the blurred wallpaper.
                var titleText by remember(openFolder.id, openFolder.title) { mutableStateOf(openFolder.title) }
                val titleShadow = Shadow(
                    color = Color.Black.copy(alpha = 0.35f),
                    offset = Offset(0f, 1.5f),
                    blurRadius = 6f
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .fillMaxWidth(0.75f)
                        .graphicsLayer {
                            val p = openProgress.value
                            val titleAlpha = ((p - 0.32f) / 0.68f).coerceIn(0f, 1f)
                            alpha = titleAlpha
                            translationY = (1f - titleAlpha) * with(density) { 14.dp.toPx() } + pullOffset.value * 0.65f
                        }
                        .blur(folderMenuBlur, edgeTreatment = BlurredEdgeTreatment.Unbounded)
                        .pointerInput(openFolder.id) {
                            detectVerticalDragGestures(
                                onDragEnd = {
                                    if (pullOffset.value > pullDismissThresholdPx) {
                                        requestClose()
                                    } else {
                                        scope.launch {
                                            if (animationsEnabled) pullOffset.animateTo(0f, fastSpatialFloat)
                                            else pullOffset.snapTo(0f)
                                        }
                                    }
                                },
                                onDragCancel = {
                                    scope.launch {
                                        if (animationsEnabled) pullOffset.animateTo(0f, fastSpatialFloat)
                                        else pullOffset.snapTo(0f)
                                    }
                                },
                                onVerticalDrag = { change, amount ->
                                    change.consume()
                                    scope.launch {
                                        pullOffset.snapTo((pullOffset.value + amount).coerceAtLeast(0f))
                                    }
                                }
                            )
                        }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    if (openFolder.smartCategory != null) {
                        val category = AppCategory.entries.firstOrNull { it.name == openFolder.smartCategory }
                        if (category != null) {
                            Icon(
                                imageVector = category.icon,
                                contentDescription = stringResource(category.labelRes),
                                tint = Color.White.copy(alpha = 0.92f),
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                        }
                        Text(
                            text = titleText,
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontSize = 26.sp,
                                color = Color.White,
                                fontWeight = FontWeight.Normal,
                                textAlign = TextAlign.Center,
                                shadow = titleShadow
                            ),
                            maxLines = 1
                        )
                        Spacer(Modifier.width(8.dp))
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = stringResource(R.string.smart_folder_add),
                            tint = Color.White.copy(alpha = 0.80f),
                            modifier = Modifier.size(16.dp)
                        )
                    } else {
                        BasicTextField(
                            value = titleText,
                            onValueChange = {
                                titleText = it
                                onRenameFolder(openFolder.id, it)
                            },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.headlineMedium.copy(
                                fontSize = 26.sp,
                                color = Color.White,
                                textAlign = TextAlign.Center,
                                fontWeight = FontWeight.Normal,
                                shadow = titleShadow
                            ),
                            cursorBrush = SolidColor(Color.White),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                Spacer(Modifier.height(titleToGridGap))

                // Untransformed anchor captures resting grid bounds/center without animation feedback.
                Box(
                    modifier = Modifier
                        .width(gridWidthDp)
                        .height(gridHeightDp)
                        .onGloballyPositioned { coords ->
                            val origin = coords.positionInRoot()
                            val sz = Size(coords.size.width.toFloat(), coords.size.height.toFloat())
                            folderGridOrigin = origin
                            gridCenterInRoot = Offset(
                                origin.x + sz.width * pivotFractionX,
                                origin.y + sz.height * pivotFractionY
                            )
                            gridMeasuredWidthPx = sz.width
                            folderPanelBounds = Rect(
                                left = origin.x - dragOutPadPx,
                                top = origin.y - dragOutPadPx,
                                right = origin.x + sz.width + dragOutPadPx,
                                bottom = origin.y + sz.height + dragOutPadPx
                            )
                            if (homeDrag.hoverOpenedFolderId == openFolder.id) {
                                homeDrag.hoverFolderBounds = folderPanelBounds
                                homeDrag.hoverFolderGridOrigin = origin
                            }
                        }
                ) {
                    // Morphing borderless icon canvas (scales & flies directly from/to the closed folder icon).
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                val p = openProgress.value
                                val scale = startMorphScale + (1f - startMorphScale) * p
                                val dx = if (gridCenterInRoot != Offset.Zero) (folderCenterInRoot.x - gridCenterInRoot.x) * (1f - p) else 0f
                                val dy = if (gridCenterInRoot != Offset.Zero) (folderCenterInRoot.y - gridCenterInRoot.y) * (1f - p) else 0f
                                transformOrigin = TransformOrigin(pivotFractionX, pivotFractionY)
                                scaleX = scale
                                scaleY = scale
                                translationX = dx
                                translationY = dy + pullOffset.value
                                alpha = if (isClosing) (p * 2.4f).coerceIn(0f, 1f) else (p * 3.5f).coerceIn(0f, 1f)
                            }
                    ) {
                        val visiblePages = buildList {
                            add(folderPage)
                            if (pageSwipeOffset.value > 1f && folderPage > 0) add(folderPage - 1)
                            if (pageSwipeOffset.value < -1f && folderPage < pageCountInFolder - 1) add(folderPage + 1)
                        }

                        openFolder.items.forEachIndexed { itemIndex, ref ->
                            key(ref.componentKey) {
                                val displayIndex = if (previewInsert != null && itemIndex >= previewInsert) itemIndex + 1 else itemIndex
                                val itemPage = displayIndex / spec.pageCapacity
                                if (itemPage in visiblePages) {
                                    val localIndex = displayIndex % spec.pageCapacity
                                    val colIdx = localIndex % spec.columns
                                    val rowIdx = localIndex / spec.columns
                                    val targetX = spec.cellPitchXDp.dp * colIdx
                                    val targetY = spec.cellPitchYDp.dp * rowIdx
                                    val animatedX by animateDpAsState(
                                        targetValue = targetX,
                                        animationSpec = animSpecOrSnap(MaterialTheme.motionScheme.defaultSpatialSpec()),
                                        label = "immFolderItemX_${ref.componentKey}"
                                    )
                                    val animatedY by animateDpAsState(
                                        targetValue = targetY,
                                        animationSpec = animSpecOrSnap(MaterialTheme.motionScheme.defaultSpatialSpec()),
                                        label = "immFolderItemY_${ref.componentKey}"
                                    )
                                    val pageOffsetPx = (itemPage - folderPage) * pageStepPx
                                    val app = appsByComponent[ref.componentKey]
                                    if (app != null) {
                                        var itemOriginInRoot by remember { mutableStateOf(Offset.Zero) }
                                        val showGamepadFocus = deviceType != DeviceType.PHONE &&
                                            homeAux.folderGamepadFocus &&
                                            homeAux.focusedFolderIndex == itemIndex
                                        val latestBounds by rememberUpdatedState(folderPanelBounds)
                                        val latestGridOrigin by rememberUpdatedState(folderGridOrigin)
                                        val latestItemOrigin by rememberUpdatedState(itemOriginInRoot)

                                        Box(
                                            modifier = Modifier
                                                .offset(x = animatedX, y = animatedY)
                                                .graphicsLayer {
                                                    translationX = pageOffsetPx + pageSwipeOffset.value
                                                    alpha = if (homeAux.folderDragCurrentIndex == itemIndex) 0f else 1f
                                                }
                                                .size(width = spec.cellWidthDp.dp, height = spec.cellHeightDp.dp)
                                                .then(
                                                    if (showGamepadFocus) {
                                                        Modifier
                                                            .background(
                                                                MaterialTheme.colorScheme.primary.copy(alpha = 0.22f),
                                                                RoundedCornerShape(18.dp)
                                                            )
                                                            .border(
                                                                2.dp,
                                                                MaterialTheme.colorScheme.primary,
                                                                RoundedCornerShape(18.dp)
                                                            )
                                                    } else Modifier
                                                )
                                                .onGloballyPositioned { coords ->
                                                    itemOriginInRoot = coords.positionInRoot()
                                                }
                                                .then(
                                                    if ((folderReorderTargetIndex == itemIndex && itemIndex != homeAux.folderDragOut?.itemIndex) ||
                                                        (homeDrag.hoverOpenedFolderId == openFolder.id && homeDrag.hoverFolderInsertIndex == itemIndex)
                                                    ) {
                                                        Modifier.border(2.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(18.dp))
                                                    } else Modifier
                                                )
                                                .then(
                                                    if (itemPage == folderPage && !isClosing) {
                                                        Modifier.folderItemGesture(
                                                            openFolder = openFolder,
                                                            itemIndex = itemIndex,
                                                            ref = ref,
                                                            app = app,
                                                            folderCols = spec.columns,
                                                            folderRows = spec.rows,
                                                            pageCapacity = spec.pageCapacity,
                                                            folderPage = folderPage,
                                                            cellPitchX = spec.cellPitchXDp.dp,
                                                            cellPitchY = spec.cellPitchYDp.dp,
                                                            gridConfig = gridConfig,
                                                            homeItems = homeItems,
                                                            latestHomeItems = latestHomeItems,
                                                            pagerState = pagerState,
                                                            homeGeometry = homeGeometry,
                                                            homeDrag = homeDrag,
                                                            homeAux = homeAux,
                                                            hapticEnabled = hapticEnabled,
                                                            view = view,
                                                            density = density,
                                                            getItemOriginInRoot = { latestItemOrigin },
                                                            getFolderPanelBounds = { latestBounds },
                                                            getFolderGridOrigin = { latestGridOrigin },
                                                            onReorderTargetChange = { folderReorderTargetIndex = it },
                                                            clearContextPopups = clearContextPopups,
                                                            computeEdgeDirection = computeEdgeDirection,
                                                            computeOppositeDropDirection = computeOppositeDropDirection,
                                                            updateHoverFolderDrag = updateHoverFolderDrag,
                                                            onExtractFromFolder = onExtractFromFolder,
                                                            onLaunchApp = onLaunchApp,
                                                            latestReorderFolderItem = latestReorderFolderItem
                                                        )
                                                    } else Modifier
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Box(
                                                Modifier.blur(
                                                    if (homeAux.folderItemMenuKey != ref.componentKey) folderMenuBlur else 0.dp,
                                                    edgeTreatment = BlurredEdgeTreatment.Unbounded
                                                )
                                            ) {
                                                ShortcutGridIcon(
                                                    app = app,
                                                    iconPackPackage = screenSettings.iconPackPackage,
                                                    materialBgColor = materialBgColor,
                                                    packVersion = packVersion,
                                                    iconSize = spec.iconSizeDp.dp,
                                                    showLabel = screenSettings.showIconLabels,
                                                    labelColor = Color.White,
                                                    labelOverride = ref.customLabel,
                                                    iconOverride = rememberFolderCustomIcon(ref),
                                                    iconShape = screenSettings.iconShape
                                                )
                                            }
                                            if (homeAux.folderItemMenuKey == ref.componentKey) {
                                                FolderItemPopup(
                                                    app = app,
                                                    label = ref.customLabel ?: app.label,
                                                    isSecondaryScreen = isSecondaryScreen,
                                                    hasSecondaryDisplay = isDualScreenActive,
                                                    gamepadFocus = deviceType != DeviceType.PHONE && gamepadDispatcher?.usingGamepad == true,
                                                    lockLayout = screenSettings.lockLayout,
                                                    preferredScreen = preferredScreenByPackage[app.packageName],
                                                    onLaunchShortcut = { pkg, id -> onLaunchPinnedShortcut(pkg, id, false) },
                                                    onEdit = { homeAux.editingFolderShortcut = openFolder.id to ref },
                                                    onRemove = if (openFolder.smartCategory == null) {
                                                        { HomeGridRepository.removeFolderShortcut(context, homeScreenKey, openFolder.id, ref.componentKey) }
                                                    } else null,
                                                    onChangeCategory = if (openFolder.smartCategory != null) {
                                                        { categoryPickerApp = app }
                                                    } else null,
                                                    onChangePreferredScreen = { onChangePreferredScreen(app) },
                                                    onUninstall = onUninstallApp,
                                                    onOpenOppositeScreen = { onLaunchOppositeScreen(app) },
                                                    onDismiss = { homeAux.folderItemMenuKey = null }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (pageCountInFolder > 1) {
                    FolderPageIndicatorDots(
                        pageCount = pageCountInFolder,
                        currentPage = folderPage,
                        onSelectPage = { FolderPageUi.set(openFolder.id, it) },
                        activeColor = Color.White,
                        inactiveColor = Color.White.copy(alpha = 0.36f),
                        modifier = Modifier
                            .padding(top = 18.dp)
                            .graphicsLayer {
                                alpha = ((openProgress.value - 0.35f) / 0.65f).coerceIn(0f, 1f)
                            }
                            .blur(folderMenuBlur, edgeTreatment = BlurredEdgeTreatment.Unbounded)
                    )
                }
            }
        }
    }

    categoryPickerApp?.let { targetApp ->
        val customCategories = LauncherSettings.prefs.value.customCategories
        ChangeCategoryDialog(
            appLabel = targetApp.label,
            currentCategory = targetApp.category,
            hasCustomCategory = targetApp.packageName in customCategories,
            onSelectCategory = { chosen ->
                com.pocketlauncher.data.AppRepository.setAppCustomCategory(context, targetApp.packageName, chosen)
            },
            onDismiss = { categoryPickerApp = null }
        )
    }
}
