package com.pocketlauncher.ui.home

import android.content.Intent
import androidx.activity.compose.BackHandler
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.view.HapticFeedbackConstants
import android.view.View
import android.widget.Toast
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateFloatAsState
import kotlin.math.abs
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import com.pocketlauncher.ui.components.FadingLazyColumn as LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.TabletAndroid
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import kotlin.math.roundToInt
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.zIndex
import com.pocketlauncher.R
import com.pocketlauncher.data.AppInfo
import com.pocketlauncher.data.DockPosition
import com.pocketlauncher.data.LauncherSettings
import com.pocketlauncher.data.FolderItemRef
import com.pocketlauncher.data.FolderShape
import com.pocketlauncher.data.GridConfig
import com.pocketlauncher.data.HomeGridRepository
import com.pocketlauncher.data.HomeItem
import com.pocketlauncher.data.isResizableTile
import com.pocketlauncher.data.minResizeSpan
import com.pocketlauncher.data.IconPackManager
import com.pocketlauncher.data.ScreenSettings
import com.pocketlauncher.display.DisplayState
import com.pocketlauncher.input.GamepadAction
import com.pocketlauncher.input.GamepadDispatcher
import com.pocketlauncher.ui.components.CompactDialog
import com.pocketlauncher.ui.components.CompactDialogButton
import com.pocketlauncher.ui.components.FolderPopupMenu
import com.pocketlauncher.ui.components.ShortcutPopupMenu
import com.pocketlauncher.ui.components.WidgetPopupMenu
import com.pocketlauncher.widget.WidgetHostManager
import com.pocketlauncher.widget.WidgetOption
import com.pocketlauncher.widget.WidgetTouchContainer
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.hypot

private const val EDGE_PAGE_SWITCH_DELAY_MS = 1000L


@OptIn(ExperimentalFoundationApi::class, androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun HomePagerSection(
    context: android.content.Context,
    homeScreenKey: String,
    gridConfig: GridConfig,
    apps: List<AppInfo>,
    appsByComponent: Map<String, AppInfo>,
    homeItems: List<HomeItem>,
    dockItems: Map<Int, FolderItemRef>,
    screenSettings: ScreenSettings,
    isSecondaryScreen: Boolean,
    isDualScreenActive: Boolean,
    hasToolsPage: Boolean = false,
    hasPocketHubPage: Boolean = false,
    pocketHubContent: (@Composable () -> Unit)? = null,
    hideDockInBottomHub: Boolean = true,
    screenSwapEnabled: Boolean = true,
    trackpadSensitivity: Float = 1.65f,
    dockInsetPadding: androidx.compose.foundation.layout.PaddingValues = androidx.compose.foundation.layout.PaddingValues(0.dp),
    hapticEnabled: Boolean,
    iconSwipeGesturesEnabled: Boolean,
    dockEnabled: Boolean,
    materialBgColor: Int,
    packVersion: Int,
    pageCount: Int,
    pagerState: PagerState,
    widgetHostManager: com.pocketlauncher.widget.WidgetHostManager,
    gamepadDispatcher: com.pocketlauncher.input.GamepadDispatcher?,
    homeGeometry: HomeGeometryState,
    homeDrag: HomeDragState,
    homeAux: HomeAuxiliaryState,
    editMove: EditUiMoveState,
    editBarFocus: Int,
    isAnyDragging: Boolean,
    mergeTarget: HomeItem?,
    activeDraggedWidgetInfo: Triple<String?, Int, Int>?,
    tempDisplacements: Map<String, Pair<Int, Int>>?,
    preferredScreenByPackage: Map<String, String>,
    incomingTransferOffsetY: Float,
    screenTransferEvent: HomeGridRepository.ScreenTransferEvent?,
    fittedGridIconSize: androidx.compose.ui.unit.Dp,
    cellWidthDp: androidx.compose.ui.unit.Dp,
    cellHeightDp: androidx.compose.ui.unit.Dp,
    contextBlurRadius: Float,
    focusedPopupItemId: String?,
    coroutineScope: kotlinx.coroutines.CoroutineScope,
    view: View,
    density: androidx.compose.ui.unit.Density,
    clearContextPopups: () -> Unit,
    dismissHomeEdit: () -> Unit,
    enterHomeEdit: (Int, Int, Int) -> Unit,
    computeEdgeDirection: (Float) -> Int,
    computeOppositeDropDirection: (Float) -> Int,
    updateHoverFolderDrag: (androidx.compose.ui.geometry.Offset) -> Unit,
    onAddPage: () -> Int,
    onRemoveItem: (HomeItem) -> Unit,
    onMoveItem: (String, Int, Int, Int) -> Unit,
    onMoveWidgetWithDisplacement: (String, Int, Int, Int) -> Boolean,
    onResizeWidget: (String, Int, Int) -> Boolean,
    onResizeWidgetBounds: (String, Int, Int, Int, Int) -> Boolean,
    onCreateFolder: (String, String) -> Unit,
    onAddToFolder: (String, String) -> Unit,
    onDropAppAt: (AppInfo, Int, Int, Int) -> Boolean,
    onSetDockItem: (Int, AppInfo) -> Unit,
    onLaunchApp: (AppInfo) -> Unit,
    onLaunchOppositeScreen: (AppInfo) -> Unit,
    onLaunchAppPair: (AppInfo, AppInfo) -> Unit,
    onLaunchPairApp: (AppInfo, Boolean) -> Unit,
    onLaunchPinnedShortcut: (String, String, Boolean) -> Unit,
    onChangePreferredScreen: (AppInfo) -> Unit,
    onUninstallApp: (AppInfo) -> Unit,
    onOpenPocketHub: () -> Unit = {}
) {
        val toolsPageOffset = if (hasToolsPage) 1 else 0
        val homeBottomInset = LocalHomeBottomLegendInset.current
        val homeGridOuterBottomPad = (if (pagerState.pageCount > 1) 12.dp else 8.dp) + homeBottomInset
        val hubPageIndex = if (hasPocketHubPage) toolsPageOffset + pageCount else -1
        val lastHomePageIndex = toolsPageOffset + pageCount - 1
        HorizontalPager(
            state = pagerState,
            beyondViewportPageCount = HomeGridRepository.MAX_PAGES + toolsPageOffset + if (hasPocketHubPage) 1 else 0,
            userScrollEnabled = !isAnyDragging && homeAux.openFolderId == null && homeAux.resizingWidgetId == null,
            modifier = Modifier
                .fillMaxSize()
                .focusProperties { canFocus = false }
        ) { pagerPage ->
            if (hasToolsPage && pagerPage == 0) {
                BottomScreenToolsPage(
                    isPageActive = pagerState.currentPage == 0,
                    hapticEnabled = hapticEnabled,
                    screenSwapEnabled = screenSwapEnabled,
                    trackpadSensitivity = trackpadSensitivity,
                    modifier = (if (hideDockInBottomHub) Modifier else Modifier.padding(dockInsetPadding))
                        .padding(start = 8.dp, top = 8.dp, end = 8.dp, bottom = homeGridOuterBottomPad)
                        .focusProperties {
                            if (pagerState.currentPage != 0) {
                                canFocus = false
                                onEnter = { cancelFocusChange() }
                            }
                        }
                )
            } else if (hasPocketHubPage && pagerPage == hubPageIndex) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            val pageOffset = (pagerState.currentPage - hubPageIndex) + pagerState.currentPageOffsetFraction
                            alpha = (1f - abs(pageOffset)).coerceIn(0f, 1f)
                        }
                ) {
                    pocketHubContent?.invoke()
                }
            } else {
            val page = pagerPage - toolsPageOffset
            val activeGridPage = pagerState.currentPage - toolsPageOffset
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .focusProperties {
                        if (pagerState.currentPage != pagerPage) {
                            canFocus = false
                            onEnter = { cancelFocusChange() }
                        }
                    }
                    .then(
                        if (hasPocketHubPage && pagerPage == lastHomePageIndex) {
                            Modifier.graphicsLayer {
                                val raw = (pagerState.currentPage + pagerState.currentPageOffsetFraction) - lastHomePageIndex
                                val hubFrac = raw.coerceIn(0f, 1f)
                                alpha = (1f - hubFrac).coerceIn(0f, 1f)
                            }
                        } else {
                            Modifier
                        }
                    )
                    .padding(dockInsetPadding)
                    .padding(start = 8.dp, top = 8.dp, end = 8.dp, bottom = homeGridOuterBottomPad)
            ) {
            if (page >= pageCount) {
                val dockWidth = (homeGeometry.rootWidthPx - homeGeometry.gridWidthPx - with(density) { 16.dp.toPx() }).coerceAtLeast(0f)
                val direction = if (!screenSettings.dockEnabled || screenSettings.dockStyle == com.pocketlauncher.data.DockStyle.PHONE) 0 else when (screenSettings.dockPosition) {
                    DockPosition.LEFT -> -1
                    DockPosition.RIGHT -> 1
                    else -> 0
                }
                AddHomePagePlaceholder(
                    horizontalOffsetPx = (direction * dockWidth / 2f).roundToInt(),
                    focused = activeGridPage == page && gamepadDispatcher?.usingGamepad == true && homeAux.editBarFocus < 0 && !editMove.active,
                    onAddPage = { onAddPage() }
                )
            } else {
            val pageItems = if (editMove.active) (editMove.preview(homeItems, gridConfig) ?: editMove.displayItems(homeItems)).filter { it.page == page }
                else homeItems.filter { it.page == page }

            Box(modifier = Modifier.fillMaxSize()) {
                if (homeAux.resizingWidgetId != null || homeAux.widgetMenuTargetId != null ||
                    homeAux.gameShortcutMenuTargetId != null || homeAux.gameSystemFolderMenuTargetId != null ||
                    homeAux.hubWidgetMenuTargetId != null
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .zIndex(5f)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = {
                                    homeAux.resizingWidgetId = null
                                    clearContextPopups()
                                }
                            )
                    )
                }
                // Grid cells layer
                for (row in 0 until gridConfig.rows) {
                    for (col in 0 until gridConfig.columns) {
                        val isOccupied = HomeGridRepository.isCellOccupied(homeItems, page, col, row)
                        val isHovered = homeAux.hoveredCell == (col to row) && activeGridPage == page
                        val isMergeHere = isHovered && mergeTarget != null
                        val activeId = homeAux.draggingHomeItem?.id ?: ""
                        val isInWidgetFootprint = if (activeDraggedWidgetInfo != null && homeAux.hoveredCell != null && activeGridPage == page) {
                            val (hCol, hRow) = homeAux.hoveredCell!!
                            val (_, wColSpan, wRowSpan) = activeDraggedWidgetInfo
                            col in hCol until (hCol + wColSpan) && row in hRow until (hRow + wRowSpan)
                        } else {
                            false
                        }
                        val isValidDrop = if (activeDraggedWidgetInfo != null) {
                            tempDisplacements != null
                        } else {
                            isAnyDragging && ((isHovered && tempDisplacements != null) || HomeGridRepository.canPlaceItem(
                                homeItems,
                                activeId,
                                page,
                                col,
                                row,
                                gridConfig,
                                1,
                                1
                            ))
                        }

                        val cellFocused = !homeAux.isEditingUi &&
                            homeAux.focusedCell == (col to row) &&
                            homeAux.focusHintVisible &&
                            homeAux.openFolderId == null &&
                            activeGridPage == page &&
                            pageItems.none { w ->
                                w.isResizableTile &&
                                    col in w.col until (w.col + w.colSpan) &&
                                    row in w.row until (w.row + w.rowSpan)
                            }
                        val cellFocusAlpha by animateFloatAsState(
                            targetValue = if (cellFocused) 1f else 0f,
                            animationSpec = com.pocketlauncher.ui.theme.animSpecOrSnap(
                                if (homeAux.isEditingUi || homeAux.focusHintVisible) snap() else tween(180)
                            ),
                            label = "cellFocus_${page}_${col}_$row"
                        )

                        Box(
                            modifier = Modifier
                                .offset(x = cellWidthDp * col, y = cellHeightDp * row)
                                .size(width = cellWidthDp, height = cellHeightDp)
                                .then(
                                    when {
                                        isMergeHere -> {
                                            Modifier
                                                .padding(4.dp)
                                                .background(
                                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                                                    CircleShape
                                                )
                                                .border(
                                                    2.dp,
                                                    MaterialTheme.colorScheme.primary,
                                                    CircleShape
                                                )
                                        }

                                        isAnyDragging -> {
                                            val highlight = if (activeDraggedWidgetInfo != null) isInWidgetFootprint else isHovered
                                            val borderColor = when {
                                                highlight && isValidDrop -> MaterialTheme.colorScheme.primary
                                                highlight && !isValidDrop -> MaterialTheme.colorScheme.error
                                                else -> Color.White.copy(alpha = 0.2f)
                                            }
                                            val fillColor = when {
                                                highlight && isValidDrop -> MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
                                                highlight && !isValidDrop -> MaterialTheme.colorScheme.error.copy(alpha = 0.22f)
                                                else -> Color.Transparent
                                            }
                                            Modifier
                                                .padding(2.dp)
                                                .background(fillColor, RoundedCornerShape(14.dp))
                                                .border(1.dp, borderColor, RoundedCornerShape(14.dp))
                                        }

                                        homeAux.isEditingUi -> {
                                            val insideWidget = pageItems.any { it.isResizableTile && col in it.col until it.col + it.colSpan && row in it.row until it.row + it.rowSpan }
                                            Modifier
                                                .focusProperties { canFocus = false }
                                                .clickable(enabled = !isOccupied && homeAux.emptyCellMenuTarget != null, interactionSource = remember { MutableInteractionSource() }, indication = null) { dismissHomeEdit() }
                                                .padding(2.dp)
                                                .border(
                                                    if (!insideWidget && homeAux.focusedCell == (col to row) && (homeAux.isEditingUi || homeAux.focusHintVisible) && activeGridPage == page) 3.dp else 1.dp,
                                                    MaterialTheme.colorScheme.primary.copy(alpha = if (!insideWidget && homeAux.focusedCell == (col to row) && (homeAux.isEditingUi || homeAux.focusHintVisible) && activeGridPage == page) 1f else 0.45f),
                                                    RoundedCornerShape(14.dp)
                                                )
                                        }

                                        cellFocusAlpha > 0.01f -> {
                                            Modifier
                                                .padding(3.dp)
                                                .background(
                                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.16f * cellFocusAlpha),
                                                    RoundedCornerShape(14.dp)
                                                )
                                                .border(
                                                    2.dp,
                                                    MaterialTheme.colorScheme.primary.copy(alpha = cellFocusAlpha),
                                                    RoundedCornerShape(14.dp)
                                                )
                                        }

                                        !isOccupied -> {
                                            Modifier.combinedClickable(
                                                interactionSource = remember { MutableInteractionSource() },
                                                indication = null,
                                                onClick = {},
                                                onLongClick = {
                                                    if (hapticEnabled) {
                                                        view.performHapticFeedback(
                                                            HapticFeedbackConstants.LONG_PRESS
                                                        )
                                                    }
                                                    enterHomeEdit(page, col, row)
                                                }
                                            )
                                        }

                                        else -> Modifier
                                    }
                                )
                        ) {

                        }
                    }
                }

                // Placed items layer on this page
                pageItems.forEach { item ->
                    key(item.id) {
                    when (item) {
                        is HomeItem.Shortcut -> {
                            val app = appsByComponent["${item.packageName}/${item.activityName}"]
                            val pinnedId = item.pinnedShortcutId
                            if (app != null || pinnedId != null) {
                                val launchNormal = {
                                    if (pinnedId != null) {
                                        onLaunchPinnedShortcut(item.packageName, pinnedId, false)
                                    } else if (app != null) {
                                        onLaunchApp(app)
                                    }
                                }
                                val launchOpposite = {
                                    if (pinnedId != null) {
                                        onLaunchPinnedShortcut(item.packageName, pinnedId, true)
                                    } else if (app != null) {
                                        onLaunchOppositeScreen(app)
                                    }
                                }
                                var customIconBmp by remember(
                                    item.id,
                                    item.customIconPack,
                                    item.customIconDrawable,
                                    pinnedId
                                ) {
                                    mutableStateOf(
                                        if (!item.customIconPack.isNullOrBlank() && !item.customIconDrawable.isNullOrBlank()) {
                                            IconPackManager.getCachedCustomIcon(
                                                item.customIconPack,
                                                item.customIconDrawable
                                            )
                                        } else {
                                            null
                                        }
                                    )
                                }
                                LaunchedEffect(item.customIconPack, item.customIconDrawable, pinnedId, item.packageName) {
                                    customIconBmp = when {
                                        !item.customIconPack.isNullOrBlank() && !item.customIconDrawable.isNullOrBlank() ->
                                            IconPackManager.loadCustomIcon(
                                                context,
                                                item.customIconPack,
                                                item.customIconDrawable
                                            )
                                        pinnedId != null ->
                                            com.pocketlauncher.data.AppShortcutsManager.loadPinnedShortcutIcon(
                                                context,
                                                item.packageName,
                                                pinnedId
                                            )
                                        else -> null
                                    }
                                }
                                val isBeingDragged = homeAux.draggingHomeItem?.id == item.id
                                val pendingDrop = homeAux.pendingDropPosition?.takeIf { it.first == item.id }
                                val awaitingDropCommit = pendingDrop != null && (item.page != pendingDrop.second || (item.col to item.row) != pendingDrop.third)
                                if (pendingDrop != null && !awaitingDropCommit) {
                                    androidx.compose.runtime.SideEffect {
                                        if (homeAux.pendingDropPosition?.first == item.id) homeAux.pendingDropPosition = null
                                    }
                                }
                                val displacedCell = tempDisplacements?.get(item.id)
                                val targetCol = displacedCell?.first ?: item.col
                                val targetRow = displacedCell?.second ?: item.row
                                val snapAfterDrop = item.id == homeAux.lastDroppedItemId && displacedCell == null
                                val animCol by animateFloatAsState(
                                    targetValue = targetCol.toFloat(),
                                    animationSpec = if (snapAfterDrop) snap() else MaterialTheme.motionScheme.defaultSpatialSpec(),
                                    label = "scCol_${item.id}"
                                )
                                val animRow by animateFloatAsState(
                                    targetValue = targetRow.toFloat(),
                                    animationSpec = if (snapAfterDrop) snap() else MaterialTheme.motionScheme.defaultSpatialSpec(),
                                    label = "scRow_${item.id}"
                                )

                                val iconSwipeOffsetY = remember(item.id) { Animatable(0f) }
                                val maxSwipeTravelPx = with(density) { 18.dp.toPx() }
                                val swipeTriggerPx = with(density) { 26.dp.toPx() }

                                Box(
                                    modifier = Modifier
                                        .offset(
                                            x = cellWidthDp * (if (snapAfterDrop) targetCol.toFloat() else animCol),
                                            y = cellHeightDp * (if (snapAfterDrop) targetRow.toFloat() else animRow)
                                        )
                                        .graphicsLayer {
                                            if (homeDrag.incomingTransferItemId == item.id) {
                                                translationY = incomingTransferOffsetY
                                            } else if (screenTransferEvent?.itemId == item.id && screenTransferEvent?.targetScreenKey == homeScreenKey && homeDrag.completedTransferTimestamp != screenTransferEvent?.timestamp) {
                                                translationY = if (isSecondaryScreen) -homeGeometry.rootHeightPx else homeGeometry.rootHeightPx
                                            }
                                        }
                                        .size(width = cellWidthDp, height = cellHeightDp)
                                        .blur(if (item.id != focusedPopupItemId) contextBlurRadius.dp else 0.dp)
                                        .pointerInput(
                                            item.id,
                                            homeItems,
                                            gridConfig,
                                            hapticEnabled,
                                            homeAux.isEditingUi,
                                            isDualScreenActive,
                                            iconSwipeGesturesEnabled,
                                            isSecondaryScreen
                                        ) {
                                            if (homeAux.isEditingUi) return@pointerInput
                                            awaitEachGesture {
                                                val down = awaitFirstDown(requireUnconsumed = false)
                                                val longPressTimeout = viewConfiguration.longPressTimeoutMillis
                                                val touchSlop = viewConfiguration.touchSlop
                                                val downTime = android.os.SystemClock.uptimeMillis()

                                                var longPressTriggered = false
                                                var popupShown = false
                                                var isDragging = false
                                                var cancelledBySwipe = false
                                                var isIconSwipeGesture = false
                                                var swipeHapticFired = false
                                                var swipeEffectiveDist = 0f
                                                var preLongPressDrag = Offset.Zero
                                                var totalDragAfterLongPress = Offset.Zero
                                                var lastSnappedCell: Pair<Int, Int>? = item.col to item.row
                                                homeDrag.dockDropTargetSlot = null
                                                val expectedDirSign = if (isSecondaryScreen) -1f else 1f

                                                while (true) {
                                                    val event = if (!longPressTriggered && !isIconSwipeGesture) {
                                                        val rem = (longPressTimeout - (android.os.SystemClock.uptimeMillis() - downTime))
                                                            .coerceAtLeast(1L)
                                                        val timed = withTimeoutOrNull(rem) {
                                                            awaitPointerEvent(PointerEventPass.Main)
                                                        }
                                                        if (timed == null) {
                                                            longPressTriggered = true
                                                            if (hapticEnabled) {
                                                                view.performHapticFeedback(
                                                                    HapticFeedbackConstants.LONG_PRESS
                                                                )
                                                            }
                                                            popupShown = true
                                                            homeAux.shortcutMenuTargetId = item.id
                                                            continue
                                                        }
                                                        timed
                                                    } else {
                                                        awaitPointerEvent(PointerEventPass.Main)
                                                    }

                                                    val change = event.changes.firstOrNull { it.id == down.id }
                                                    if (change == null || !change.pressed) {
                                                        if (isIconSwipeGesture) {
                                                            val shouldLaunch = swipeEffectiveDist >= swipeTriggerPx
                                                            coroutineScope.launch {
                                                                iconSwipeOffsetY.animateTo(
                                                                    0f,
                                                                    spring(
                                                                        dampingRatio = Spring.DampingRatioMediumBouncy,
                                                                        stiffness = Spring.StiffnessMedium
                                                                    )
                                                                )
                                                            }
                                                            if (shouldLaunch) {
                                                                launchOpposite()
                                                            }
                                                        } else if (!longPressTriggered && !cancelledBySwipe) {
                                                            launchNormal()
                                                        } else if (isDragging && !homeDrag.crossScreenDropCompleted) {
                                                            val dockTarget = homeDrag.dockDropTargetSlot
                                                            val draggedShortcut = item as? HomeItem.Shortcut
                                                            val openedFolder = homeItems.filterIsInstance<HomeItem.Folder>().firstOrNull { it.id == homeDrag.hoverOpenedFolderId }
                                                            if (openedFolder != null && draggedShortcut != null && homeDrag.hoverFolderBounds.contains(homeDrag.hoverFolderFinger)) {
                                                                val insertAt = (homeDrag.hoverFolderInsertIndex ?: openedFolder.items.size).coerceIn(0, openedFolder.items.size)
                                                                homeDrag.hoverOpenedFolderId = null
                                                                homeDrag.hoverFolderInsertIndex = null
                                                                homeAux.draggingHomeItem = null
                                                                HomeGridRepository.addToFolder(context, homeScreenKey, openedFolder.id, item.id, insertAt)
                                                            } else if (dockTarget != null && draggedShortcut != null) {
                                                                val app = appsByComponent["${draggedShortcut.packageName}/${draggedShortcut.activityName}"]
                                                                val replacedApp = dockItems[dockTarget]?.let { appsByComponent[it.componentKey] }
                                                                if (app != null) {
                                                                    onRemoveItem(item)
                                                                    val replacedPlaced = replacedApp == null || onDropAppAt(
                                                                        replacedApp,
                                                                        item.page,
                                                                        item.col,
                                                                        item.row
                                                                    )
                                                                    if (replacedPlaced) {
                                                                        onSetDockItem(dockTarget, app)
                                                                    } else {
                                                                        onDropAppAt(app, item.page, item.col, item.row)
                                                                    }
                                                                }
                                                            } else {
                                                                val target = homeAux.hoveredCell
                                                                val dropPage = activeGridPage
                                                                val merge = target?.let {
                                                                    HomeGridRepository.findMergeTargetAt(
                                                                        homeItems,
                                                                        item.id,
                                                                        dropPage,
                                                                        it.first,
                                                                        it.second
                                                                    )
                                                                }
                                                                when (merge) {
                                                                    is HomeItem.Shortcut -> onCreateFolder(merge.id, item.id)
                                                                    is HomeItem.Folder -> onAddToFolder(merge.id, item.id)
                                                                    else -> {
                                                                        if (target != null && (HomeGridRepository.displacedItemForItem(homeItems, item.id, dropPage, target.first, target.second, gridConfig) != null || HomeGridRepository.canPlaceItem(
                                                                                homeItems,
                                                                                item.id,
                                                                                dropPage,
                                                                                target.first,
                                                                                target.second,
                                                                                gridConfig,
                                                                                1,
                                                                                1
                                                                            ))
                                                                        ) { homeAux.lastDroppedItemId = item.id; homeAux.pendingDropPosition = Triple(item.id, dropPage, target); onMoveItem(item.id, dropPage, target.first, target.second) }
                                                                    }
                                                                }
                                                            }
                                                        } else if (longPressTriggered && !isDragging && !popupShown) {
                                                            homeAux.shortcutMenuTargetId = item.id
                                                        }
                                                        if (isDragging) clearContextPopups()
                                                        if (isDragging && homeDrag.hoverOpenedFolderId != null) {
                                                            homeDrag.hoverOpenedFolderId = null
                                                            homeDrag.hoverFolderInsertIndex = null
                                                            homeAux.openFolderId = null
                                                        }
                                                        if (!homeDrag.crossScreenTransferInProgress) {
                                                            homeAux.draggingHomeItem = null
                                                            homeAux.hoveredCell = null
                                                            homeDrag.edgeDirection = 0
                                                            homeDrag.oppositeDropDirection = 0
                                                            homeDrag.crossScreenDropCompleted = false
                                                        }
                                                        break
                                                    }

                                                    val delta = change.positionChange()
                                                    if (isIconSwipeGesture) {
                                                        change.consume()
                                                        preLongPressDrag += delta
                                                        swipeEffectiveDist = (preLongPressDrag.y * expectedDirSign).coerceAtLeast(0f)
                                                        val damped = expectedDirSign * (maxSwipeTravelPx * (1f - kotlin.math.exp(-swipeEffectiveDist / (maxSwipeTravelPx * 1.8f))))
                                                        coroutineScope.launch { iconSwipeOffsetY.snapTo(damped) }
                                                        if (!swipeHapticFired && swipeEffectiveDist >= swipeTriggerPx) {
                                                            swipeHapticFired = true
                                                            if (hapticEnabled) {
                                                                view.performHapticFeedback(
                                                                    HapticFeedbackConstants.LONG_PRESS,
                                                                    HapticFeedbackConstants.FLAG_IGNORE_VIEW_SETTING
                                                                )
                                                            }
                                                        }
                                                    } else if (!longPressTriggered) {
                                                        preLongPressDrag += delta
                                                        if (hypot(preLongPressDrag.x, preLongPressDrag.y) > touchSlop) {
                                                            val inValidDir = (preLongPressDrag.y * expectedDirSign) > 0f
                                                            val isVerticalDominant = abs(preLongPressDrag.y) > abs(preLongPressDrag.x) * 1.25f
                                                            if (isDualScreenActive && iconSwipeGesturesEnabled && inValidDir && isVerticalDominant) {
                                                                isIconSwipeGesture = true
                                                                change.consume()
                                                                swipeEffectiveDist = (preLongPressDrag.y * expectedDirSign).coerceAtLeast(0f)
                                                                val damped = expectedDirSign * (maxSwipeTravelPx * (1f - kotlin.math.exp(-swipeEffectiveDist / (maxSwipeTravelPx * 1.8f))))
                                                                coroutineScope.launch { iconSwipeOffsetY.snapTo(damped) }
                                                            } else {
                                                                cancelledBySwipe = true
                                                                break
                                                            }
                                                        }
                                                    } else if (delta != Offset.Zero) {
                                                        change.consume()
                                                        totalDragAfterLongPress += delta
                                                        if (!isDragging &&
                                                            hypot(
                                                                totalDragAfterLongPress.x,
                                                                totalDragAfterLongPress.y
                                                        ) > touchSlop && !screenSettings.lockLayout
                                                        ) {
                                                            isDragging = true
                                                            popupShown = false
                                                            homeAux.shortcutMenuTargetId = null
                                                            homeDrag.crossScreenDropCompleted = false
                                                homeDrag.oppositeDropDirection = 0
                                                homeAux.draggingHomeItem = item
                                                            val originX = (item.col + 0.5f) * homeGeometry.cellWidthPx
                                                            val originY = (item.row + 0.5f) * homeGeometry.cellHeightPx
                                                            homeDrag.dragFingerOffsetInGrid = Offset(
                                                                originX + totalDragAfterLongPress.x,
                                                                originY + totalDragAfterLongPress.y
                                                            )
                                                        } else if (isDragging) {
                                                            homeDrag.dragFingerOffsetInGrid += delta
                                                        }

                                                        if (isDragging) {
                                                            val fx = homeDrag.dragFingerOffsetInGrid.x
                                                            val fy = homeDrag.dragFingerOffsetInGrid.y
                                                            if (homeDrag.hoverOpenedFolderId != null) {
                                                                val finger = homeDrag.gridOriginInRoot + Offset(item.col * homeGeometry.cellWidthPx + change.position.x, item.row * homeGeometry.cellHeightPx + change.position.y)
                                                                updateHoverFolderDrag(finger)
                                                            }
                                                            val fingerInRoot = homeDrag.gridOriginInRoot + Offset(
                                                                item.col * homeGeometry.cellWidthPx + change.position.x,
                                                                item.row * homeGeometry.cellHeightPx + change.position.y
                                                            )
                                                            homeDrag.dockDropTargetSlot = homeDrag.dockSlotBounds.entries.firstOrNull {
                                                                it.value.contains(fingerInRoot)
                                                            }?.key

                                                            homeDrag.edgeDirection = computeEdgeDirection(homeDrag.gridOriginInRoot.x + fx)
                                                            homeDrag.oppositeDropDirection = computeOppositeDropDirection(homeDrag.gridOriginInRoot.y + fy)

                                                            val targetCol = (fx / homeGeometry.cellWidthPx)
                                                                .toInt()
                                                                .coerceIn(0, gridConfig.columns - 1)
                                                            val targetRow = (fy / homeGeometry.cellHeightPx)
                                                                .toInt()
                                                                .coerceIn(0, gridConfig.rows - 1)
                                                            val targetCell = targetCol to targetRow
                                                            homeAux.hoveredCell = targetCell

                                                            if (targetCell != lastSnappedCell) {
                                                                lastSnappedCell = targetCell
                                                                val canDropOrMerge =
                                                                    HomeGridRepository.canPlaceItem(
                                                                        homeItems,
                                                                        item.id,
                                                                        pagerState.currentPage,
                                                                        targetCol,
                                                                        targetRow,
                                                                        gridConfig,
                                                                        1,
                                                                        1
                                                                    ) || HomeGridRepository.findMergeTargetAt(
                                                                        homeItems,
                                                                        item.id,
                                                                        pagerState.currentPage,
                                                                        targetCol,
                                                                        targetRow
                                                                    ) != null
                                                                if (hapticEnabled && canDropOrMerge) {
                                                                    view.performHapticFeedback(
                                                                        HapticFeedbackConstants.CLOCK_TICK
                                                                    )
                                                                }
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (!isBeingDragged && !awaitingDropCommit) {
                                        Box(
                                            modifier = Modifier.graphicsLayer {
                                                translationY = iconSwipeOffsetY.value
                                            }
                                        ) {
                                            ShortcutGridIcon(
                                                app = app,
                                                iconPackPackage = screenSettings.iconPackPackage,
                                                materialBgColor = materialBgColor,
                                                packVersion = packVersion,
                                                iconSize = fittedGridIconSize,
                                                showLabel = screenSettings.showIconLabels,
                                                labelOverride = item.displayLabel,
                                                iconOverride = customIconBmp,
                                                fallbackComponentKey = "${item.packageName}/${item.activityName}",
                                                iconShape = screenSettings.iconShape
                                            )
                                        }
                                    }

                                    if (homeAux.isEditingUi) {
                                        UiEditSelectionOverlay(
                                            selected = item.id in homeAux.selectedItemIds,
                                            onClick = {
                                                homeAux.selectedItemIds = if (item.id in homeAux.selectedItemIds) {
                                                    homeAux.selectedItemIds - item.id
                                                } else {
                                                    homeAux.selectedItemIds + item.id
                                                }
                                            }
                                        )
                                    }

                                    if (homeAux.shortcutMenuTargetId == item.id) {
                                        var nativeShortcuts by remember(item.packageName) {
                                            mutableStateOf<List<com.pocketlauncher.data.NativeAppShortcut>?>(null)
                                        }
                                        LaunchedEffect(item.packageName) {
                                            nativeShortcuts = com.pocketlauncher.data.AppShortcutsManager
                                                .loadShortcutsForPackage(context, item.packageName)
                                        }
                                        if (nativeShortcuts != null) ShortcutPopupMenu(
                                            appLabel = item.displayLabel,
                                            isSecondaryScreen = isSecondaryScreen,
                                            hasSecondaryDisplay = isDualScreenActive,
                                            lockLayout = screenSettings.lockLayout,
                                            preferredScreen = preferredScreenByPackage[item.packageName],
                                            nativeShortcuts = nativeShortcuts.orEmpty(),
                                            onLaunchShortcut = { sc ->
                                                onLaunchPinnedShortcut(sc.packageName, sc.id, false)
                                            },
                                            onEditShortcut = {
                                                homeAux.editingShortcutTarget = item
                                            },
                                            onChangePreferredScreen = {
                                                app?.let(onChangePreferredScreen)
                                            },
                                            onOpenAppInfo = {
                                                val intent = Intent(
                                                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS
                                                ).apply {
                                                    data = Uri.fromParts("package", item.packageName, null)
                                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                                }
                                                runCatching { context.startActivity(intent) }
                                            },
                                            onOpenOppositeScreen = {
                                                launchOpposite()
                                            },
                                            onRemoveShortcut = {
                                                onRemoveItem(item)
                                            },
                                            onUninstallApp = { app?.let(onUninstallApp) },
                                            onDismiss = { homeAux.shortcutMenuTargetId = null }
                                        )
                                    }
                                }
                            }
                        }

                        is HomeItem.Folder -> {
                            val isBeingDragged = homeAux.draggingHomeItem?.id == item.id
                            val pendingDrop = homeAux.pendingDropPosition?.takeIf { it.first == item.id }
                            val awaitingDropCommit = pendingDrop != null && (item.page != pendingDrop.second || (item.col to item.row) != pendingDrop.third)
                            if (pendingDrop != null && !awaitingDropCommit) {
                                androidx.compose.runtime.SideEffect {
                                    if (homeAux.pendingDropPosition?.first == item.id) homeAux.pendingDropPosition = null
                                }
                            }
                            val displacedCell = tempDisplacements?.get(item.id)
                            val targetCol = displacedCell?.first ?: item.col
                            val targetRow = displacedCell?.second ?: item.row
                            val snapAfterDrop = item.id == homeAux.lastDroppedItemId && displacedCell == null
                            val animCol by animateFloatAsState(
                                targetValue = targetCol.toFloat(),
                                animationSpec = if (snapAfterDrop) snap() else MaterialTheme.motionScheme.defaultSpatialSpec(),
                                label = "fldCol_${item.id}"
                            )
                            val animRow by animateFloatAsState(
                                targetValue = targetRow.toFloat(),
                                animationSpec = if (snapAfterDrop) snap() else MaterialTheme.motionScheme.defaultSpatialSpec(),
                                label = "fldRow_${item.id}"
                            )

                            Box(
                                modifier = Modifier
                                    .offset(
                                        x = cellWidthDp * (if (snapAfterDrop) targetCol.toFloat() else animCol),
                                        y = cellHeightDp * (if (snapAfterDrop) targetRow.toFloat() else animRow)
                                    )
                                    .graphicsLayer {
                                        if (homeDrag.incomingTransferItemId == item.id) {
                                                translationY = incomingTransferOffsetY
                                            } else if (screenTransferEvent?.itemId == item.id && screenTransferEvent?.targetScreenKey == homeScreenKey && homeDrag.completedTransferTimestamp != screenTransferEvent?.timestamp) {
                                                translationY = if (isSecondaryScreen) -homeGeometry.rootHeightPx else homeGeometry.rootHeightPx
                                            }
                                    }
                                    .size(width = cellWidthDp, height = cellHeightDp)
                                    .blur(if (item.id != focusedPopupItemId) contextBlurRadius.dp else 0.dp)
                                    .pointerInput(item.id, homeItems, gridConfig, hapticEnabled, homeAux.isEditingUi) {
                                        if (homeAux.isEditingUi) return@pointerInput
                                        awaitEachGesture {
                                            val down = awaitFirstDown(requireUnconsumed = false)
                                            val longPressTimeout = viewConfiguration.longPressTimeoutMillis
                                            val touchSlop = viewConfiguration.touchSlop
                                            val downTime = android.os.SystemClock.uptimeMillis()

                                            var longPressTriggered = false
                                            var isDragging = false
                                            var cancelledBySwipe = false
                                            var preLongPressDrag = Offset.Zero
                                            var totalDragAfterLongPress = Offset.Zero
                                            var lastSnappedCell: Pair<Int, Int>? = item.col to item.row

                                            while (true) {
                                                val event = if (!longPressTriggered) {
                                                    val rem = (longPressTimeout - (android.os.SystemClock.uptimeMillis() - downTime))
                                                        .coerceAtLeast(1L)
                                                    val timed = withTimeoutOrNull(rem) {
                                                        awaitPointerEvent(PointerEventPass.Main)
                                                    }
                                                    if (timed == null) {
                                                        longPressTriggered = true
                                                        homeAux.folderMenuTargetId = item.id
                                                        if (hapticEnabled) {
                                                            view.performHapticFeedback(
                                                                HapticFeedbackConstants.LONG_PRESS
                                                            )
                                                        }
                                                        continue
                                                    }
                                                    timed
                                                } else {
                                                    awaitPointerEvent(PointerEventPass.Main)
                                                }

                                                val change = event.changes.firstOrNull { it.id == down.id }
                                                if (change == null || !change.pressed) {
                                                    if (!longPressTriggered && !cancelledBySwipe) {
                                                        homeAux.folderGamepadFocus = false
                                                        homeAux.openFolderId = item.id
                                                    } else if (longPressTriggered && !isDragging) {
                                                        homeAux.folderMenuTargetId = item.id
                                                    } else if (isDragging && !homeDrag.crossScreenDropCompleted) {
                                                        val target = homeAux.hoveredCell
                                                        val dropPage = pagerState.currentPage
                                                        if (target != null &&
                                                            (HomeGridRepository.displacedItemForItem(homeItems, item.id, dropPage, target.first, target.second, gridConfig) != null || HomeGridRepository.canPlaceItem(
                                                                homeItems,
                                                                item.id,
                                                                dropPage,
                                                                target.first,
                                                                target.second,
                                                                gridConfig,
                                                                1,
                                                                1
                                                            ))
                                                        ) {
                                                            homeAux.lastDroppedItemId = item.id
                                                            homeAux.pendingDropPosition = Triple(item.id, dropPage, target)
                                                            onMoveItem(
                                                                item.id,
                                                                dropPage,
                                                                target.first,
                                                                target.second
                                                            )
                                                        }
                                                    }
                                                    if (isDragging) clearContextPopups()
                                                    if (!homeDrag.crossScreenTransferInProgress) {
                                                        homeAux.draggingHomeItem = null
                                                        homeAux.hoveredCell = null
                                                        homeDrag.edgeDirection = 0
                                                        homeDrag.oppositeDropDirection = 0
                                                        homeDrag.crossScreenDropCompleted = false
                                                    }
                                                    break
                                                }

                                                val delta = change.positionChange()
                                                if (!longPressTriggered) {
                                                    preLongPressDrag += delta
                                                    if (hypot(preLongPressDrag.x, preLongPressDrag.y) > touchSlop) {
                                                        cancelledBySwipe = true
                                                        break
                                                    }
                                                } else if (delta != Offset.Zero) {
                                                    change.consume()
                                                    totalDragAfterLongPress += delta
                                                    if (!isDragging &&
                                                        hypot(
                                                            totalDragAfterLongPress.x,
                                                            totalDragAfterLongPress.y
                                                        ) > touchSlop && !screenSettings.lockLayout
                                                    ) {
                                                        isDragging = true
                                                        homeAux.folderMenuTargetId = null
                                                        homeDrag.crossScreenDropCompleted = false
                                                homeDrag.oppositeDropDirection = 0
                                                homeAux.draggingHomeItem = item
                                                        val originX = (item.col + 0.5f) * homeGeometry.cellWidthPx
                                                        val originY = (item.row + 0.5f) * homeGeometry.cellHeightPx
                                                        homeDrag.dragFingerOffsetInGrid = Offset(
                                                            originX + totalDragAfterLongPress.x,
                                                            originY + totalDragAfterLongPress.y
                                                        )
                                                    } else if (isDragging) {
                                                        homeDrag.dragFingerOffsetInGrid += delta
                                                    }

                                                    if (isDragging) {
                                                        val fx = homeDrag.dragFingerOffsetInGrid.x
                                                        val fy = homeDrag.dragFingerOffsetInGrid.y

                                                        homeDrag.edgeDirection = computeEdgeDirection(homeDrag.gridOriginInRoot.x + fx)
                                                        homeDrag.oppositeDropDirection = computeOppositeDropDirection(homeDrag.gridOriginInRoot.y + fy)

                                                        val targetCol = (fx / homeGeometry.cellWidthPx)
                                                            .toInt()
                                                            .coerceIn(0, gridConfig.columns - 1)
                                                        val targetRow = (fy / homeGeometry.cellHeightPx)
                                                            .toInt()
                                                            .coerceIn(0, gridConfig.rows - 1)
                                                        val targetCell = targetCol to targetRow
                                                        homeAux.hoveredCell = targetCell

                                                        if (targetCell != lastSnappedCell) {
                                                            lastSnappedCell = targetCell
                                                            if (hapticEnabled &&
                                                                HomeGridRepository.canPlaceItem(
                                                                    homeItems,
                                                                    item.id,
                                                                    pagerState.currentPage,
                                                                    targetCol,
                                                                    targetRow,
                                                                    gridConfig,
                                                                    1,
                                                                    1
                                                                )
                                                            ) {
                                                                view.performHapticFeedback(
                                                                    HapticFeedbackConstants.CLOCK_TICK
                                                                )
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                if (!isBeingDragged && !awaitingDropCommit) {
                                    FolderGridIcon(
                                        folder = item,
                                        appsByComponent = appsByComponent,
                                        iconPackPackage = screenSettings.iconPackPackage,
                                        materialBgColor = materialBgColor,
                                        packVersion = packVersion,
                                        iconSize = fittedGridIconSize,
                                        folderShape = screenSettings.folderShape,
                                        showLabel = screenSettings.showIconLabels,
                                        iconShape = screenSettings.iconShape
                                    )
                                }

                                if (homeAux.isEditingUi) {
                                    UiEditSelectionOverlay(
                                        selected = item.id in homeAux.selectedItemIds,
                                        onClick = {
                                            homeAux.selectedItemIds = if (item.id in homeAux.selectedItemIds) {
                                                homeAux.selectedItemIds - item.id
                                            } else {
                                                homeAux.selectedItemIds + item.id
                                            }
                                        }
                                    )
                                }

                                if (homeAux.folderMenuTargetId == item.id) {
                                    FolderPopupMenu(
                                        folderTitle = item.title,
                                        lockLayout = screenSettings.lockLayout,
                                        gamepadFocus = gamepadDispatcher?.usingGamepad == true,
                                        onConvertToRegular = if (item.smartCategory != null) ({ HomeGridRepository.convertSmartFolder(context, homeScreenKey, item.id, apps.filterNot { it.packageName in screenSettings.hiddenPackages }) }) else null,
                                        onDeleteFolder = { homeAux.confirmDeleteFolder = item },
                                        onDismiss = { homeAux.folderMenuTargetId = null }
                                    )
                                }
                            }
                        }

                        is HomeItem.Widget -> {
                            val isSelectedInEdit = homeAux.isEditingUi && item.id in homeAux.selectedItemIds
                            val isResizingThis = item.id == homeAux.resizingWidgetId
                            val displacedByShortcut = tempDisplacements?.get(item.id)
                            val widgetCol by animateFloatAsState((displacedByShortcut?.first ?: item.col).toFloat(), animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(), label = "widgetMoveCol")
                            val widgetRow by animateFloatAsState((displacedByShortcut?.second ?: item.row).toFloat(), animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(), label = "widgetMoveRow")
                            val isBeingDragged = homeAux.draggingHomeItem?.id == item.id
                            val isFocusedWidget = homeAux.openFolderId == null &&
                                activeGridPage == page &&
                                homeAux.focusedCell?.let { (fc, fr) ->
                                    fc in item.col until (item.col + item.colSpan) &&
                                        fr in item.row until (item.row + item.rowSpan)
                                } == true
                            val widgetInfo = remember(item.appWidgetId) {
                                widgetHostManager.getWidgetInfo(item.appWidgetId)
                            }
                            val widgetTitle = remember(widgetInfo) {
                                widgetInfo?.loadLabel(context.packageManager) ?: context.getString(R.string.widget_fallback_label)
                            }
                            var widgetRedrawTick by remember(item.id) { mutableIntStateOf(0) }
                            val widgetBlurRadius = if (!isResizingThis && item.id != focusedPopupItemId) contextBlurRadius else 0f

                            Box(
                                modifier = Modifier
                                    .zIndex(if (isResizingThis) 10f else 0f)
                                    .offset(x = cellWidthDp * widgetCol, y = cellHeightDp * widgetRow)
                                    .graphicsLayer {
                                        if (homeDrag.incomingTransferItemId == item.id) {
                                                translationY = incomingTransferOffsetY
                                            } else if (screenTransferEvent?.itemId == item.id && screenTransferEvent?.targetScreenKey == homeScreenKey && homeDrag.completedTransferTimestamp != screenTransferEvent?.timestamp) {
                                                translationY = if (isSecondaryScreen) -homeGeometry.rootHeightPx else homeGeometry.rootHeightPx
                                            }
                                    }
                                    .size(
                                        width = cellWidthDp * item.colSpan,
                                        height = cellHeightDp * item.rowSpan
                                    )
                                    .drawBehind {
                                        // Read tick so Compose re-draws whenever the underlying AppWidget invalidates
                                        if (widgetRedrawTick < 0) drawRect(Color.Transparent)
                                    }
                                    .then(if (widgetBlurRadius > 0f) Modifier.blur(widgetBlurRadius.dp) else Modifier)
                                    .then(if (isBeingDragged) Modifier.alpha(0f) else Modifier)
                                    .then(
                                        if (isResizingThis) {
                                            Modifier.clickable(
                                                interactionSource = remember { MutableInteractionSource() },
                                                indication = null,
                                                onClick = {}
                                            )
                                        } else {
                                            Modifier
                                        }
                                    )
                                    .then(
                                        when {
                                            isResizingThis -> {
                                                Modifier
                                                    .background(
                                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.10f),
                                                        RoundedCornerShape(14.dp)
                                                    )
                                                    .border(
                                                        2.dp,
                                                        MaterialTheme.colorScheme.primary,
                                                        RoundedCornerShape(14.dp)
                                                    )
                                            }
                                            isSelectedInEdit -> {
                                                Modifier.border(
                                                    1.dp,
                                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.45f),
                                                    RoundedCornerShape(14.dp)
                                                )
                                            }
                                            isFocusedWidget -> {
                                                Modifier
                                                    .border(
                                                        2.dp,
                                                        MaterialTheme.colorScheme.primary,
                                                        RoundedCornerShape(14.dp)
                                                    )
                                            }
                                            else -> Modifier
                                        }
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                AndroidView(
                                    factory = { ctx ->
                                        WidgetTouchContainer(ctx).apply {
                                            boundWidgetId = item.appWidgetId
                                            val hostView = widgetHostManager.createHostView(item.appWidgetId, ctx) ?: View(ctx)
                                            addView(
                                                hostView,
                                                android.widget.FrameLayout.LayoutParams(
                                                    android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                                                    android.view.ViewGroup.LayoutParams.MATCH_PARENT
                                                )
                                            )
                                        }
                                    },
                                    update = { container ->
                                        container.onVisualUpdate = { widgetRedrawTick++ }
                                        container.isInteractive = !homeAux.isEditingUi && (homeAux.draggingHomeItem == null || homeAux.draggingHomeItem?.id == item.id)
                                        container.onLongPress = {
                                            if (hapticEnabled) {
                                                view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                                            }
                                            homeAux.widgetMenuTargetId = item.id
                                            if (!screenSettings.lockLayout) {
                                                homeAux.resizingWidgetId = item.id
                                            }
                                        }
                                        container.onDragStart = { rawX, rawY ->
                                            if (!screenSettings.lockLayout) {
                                                homeAux.widgetMenuTargetId = null
                                                homeAux.resizingWidgetId = null
                                                homeDrag.crossScreenDropCompleted = false
                                                homeDrag.oppositeDropDirection = 0
                                                homeAux.draggingHomeItem = item
                                                val widgetCenter = Offset(
                                                    x = (item.col + item.colSpan / 2f) * homeGeometry.cellWidthPx,
                                                    y = (item.row + item.rowSpan / 2f) * homeGeometry.cellHeightPx
                                                )
                                                val composeViewLocation = IntArray(2)
                                                view.getLocationOnScreen(composeViewLocation)
                                                val fingerInGrid = Offset(
                                                    x = rawX - composeViewLocation[0] - homeDrag.gridOriginInRoot.x,
                                                    y = rawY - composeViewLocation[1] - homeDrag.gridOriginInRoot.y
                                                )
                                                homeDrag.widgetDragGrabOffset = widgetCenter - fingerInGrid
                                                homeDrag.dragFingerOffsetInGrid = widgetCenter
                                                homeAux.hoveredCell = item.col to item.row
                                            }
                                        }
                                        container.onDragMove = { dx, dy, rawX, rawY ->
                                            val composeViewLocation = IntArray(2)
                                            view.getLocationOnScreen(composeViewLocation)
                                            val fingerInRootX = rawX - composeViewLocation[0]
                                            val fingerInRootY = rawY - composeViewLocation[1]
                                            val nextOffset = Offset(
                                                x = fingerInRootX - homeDrag.gridOriginInRoot.x + homeDrag.widgetDragGrabOffset.x,
                                                y = fingerInRootY - homeDrag.gridOriginInRoot.y + homeDrag.widgetDragGrabOffset.y
                                            )
                                            homeDrag.dragFingerOffsetInGrid = nextOffset
                                            val nextCell = snapWidgetTargetCell(
                                                items = homeItems,
                                                movingWidgetId = item.id,
                                                page = activeGridPage,
                                                rawColFloat = (nextOffset.x / homeGeometry.cellWidthPx) - item.colSpan / 2f,
                                                rawRowFloat = (nextOffset.y / homeGeometry.cellHeightPx) - item.rowSpan / 2f,
                                                colSpan = item.colSpan.coerceAtMost(gridConfig.columns),
                                                rowSpan = item.rowSpan.coerceAtMost(gridConfig.rows),
                                                config = gridConfig
                                            )
                                            if (homeAux.hoveredCell != nextCell) {
                                                homeAux.hoveredCell = nextCell
                                                if (hapticEnabled) {
                                                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                                }
                                            }
                                            // Use the touch point, not the widget's center, for edge zones.
                                            homeDrag.edgeDirection = computeEdgeDirection(fingerInRootX)
                                            homeDrag.oppositeDropDirection = computeOppositeDropDirection(fingerInRootY)
                                        }
                                        container.onDragEnd = { didDrag ->
                                            if (didDrag) {
                                                    clearContextPopups()
                                                if (!homeDrag.crossScreenDropCompleted) {
                                                    val target = homeAux.hoveredCell
                                                    val targetPage = activeGridPage
                                                    if (target != null) {
                                                        val ok = onMoveWidgetWithDisplacement(item.id, targetPage, target.first, target.second)
                                                        if (!ok) {
                                                            Toast.makeText(context, context.getString(R.string.error_no_space_here), Toast.LENGTH_SHORT).show()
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
                                        }
                                    },
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 4.dp)
                                )
                                if (homeAux.isEditingUi) {
                                    UiEditSelectionOverlay(
                                        selected = item.id in homeAux.selectedItemIds,
                                        onClick = {
                                            homeAux.selectedItemIds = if (item.id in homeAux.selectedItemIds) {
                                                homeAux.selectedItemIds - item.id
                                            } else {
                                                homeAux.selectedItemIds + item.id
                                            }
                                        }
                                    )
                                }
                                if (isResizingThis) {
                                    val latestWidget by rememberUpdatedState(item)
                                    val handleColor = MaterialTheme.colorScheme.primary
                                    listOf(
                                        ResizeCorner.TOP_START,
                                        ResizeCorner.TOP_END,
                                        ResizeCorner.BOTTOM_START,
                                        ResizeCorner.BOTTOM_END
                                    ).forEach { corner ->
                                        val isLeft = corner == ResizeCorner.TOP_START || corner == ResizeCorner.BOTTOM_START
                                        val isTop = corner == ResizeCorner.TOP_START || corner == ResizeCorner.TOP_END
                                        val alignment = when (corner) {
                                            ResizeCorner.TOP_START -> Alignment.TopStart
                                            ResizeCorner.TOP_END -> Alignment.TopEnd
                                            ResizeCorner.BOTTOM_START -> Alignment.BottomStart
                                            ResizeCorner.BOTTOM_END -> Alignment.BottomEnd
                                        }
                                        Box(
                                            modifier = Modifier
                                                .align(alignment)
                                                .offset(x = if (isLeft) (-3).dp else 3.dp, y = if (isTop) (-3).dp else 3.dp)
                                                .size(88.dp)
                                                .pointerInput(item.id, corner, homeGeometry.cellWidthPx, homeGeometry.cellHeightPx, gridConfig) {
                                                    var accDx = 0f
                                                    var accDy = 0f
                                                    detectDragGestures(
                                                        onDragStart = {
                                                            homeAux.resizeHandleDragging = true
                                                            accDx = 0f
                                                            accDy = 0f
                                                            homeAux.widgetMenuTargetId = null
                                                        },
                                                        onDragEnd = { homeAux.resizeHandleDragging = false },
                                                        onDragCancel = { homeAux.resizeHandleDragging = false },
                                                        onDrag = { change, dragAmount ->
                                                            change.consume()
                                                            accDx += dragAmount.x
                                                            accDy += dragAmount.y
                                                            val cw = homeGeometry.cellWidthPx.coerceAtLeast(1f)
                                                            val ch = homeGeometry.cellHeightPx.coerceAtLeast(1f)
                                                            val deltaCols = (accDx / cw).roundToInt()
                                                            val deltaRows = (accDy / ch).roundToInt()
                                                            if (deltaCols != 0 || deltaRows != 0) {
                                                                val cur = latestWidget
                                                                val rightEdge = cur.col + cur.colSpan
                                                                val bottomEdge = cur.row + cur.rowSpan
                                                                val newCol = if (isLeft) (cur.col + deltaCols).coerceIn(0, rightEdge - 1) else cur.col
                                                                val newRow = if (isTop) (cur.row + deltaRows).coerceIn(0, bottomEdge - 1) else cur.row
                                                                val newColSpan = if (isLeft) (rightEdge - newCol).coerceAtLeast(1)
                                                                else (cur.colSpan + deltaCols).coerceIn(1, (gridConfig.columns - cur.col).coerceAtLeast(1))
                                                                val newRowSpan = if (isTop) (bottomEdge - newRow).coerceAtLeast(1)
                                                                else (cur.rowSpan + deltaRows).coerceIn(1, (gridConfig.rows - cur.row).coerceAtLeast(1))
                                                                if (newCol != cur.col || newRow != cur.row || newColSpan != cur.colSpan || newRowSpan != cur.rowSpan) {
                                                                    val ok = onResizeWidgetBounds(cur.id, newCol, newRow, newColSpan, newRowSpan)
                                                                    if (ok) {
                                                                        accDx -= (if (isLeft) newCol - cur.col else newColSpan - cur.colSpan) * cw
                                                                        accDy -= (if (isTop) newRow - cur.row else newRowSpan - cur.rowSpan) * ch
                                                                        if (hapticEnabled) view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                                                    }
                                                                }
                                                            }
                                                        }
                                                    )
                                                },
                                            contentAlignment = alignment
                                        ) {
                                            androidx.compose.foundation.Canvas(modifier = Modifier.size(48.dp)) {
                                                val w = size.width
                                                val h = size.height
                                                val pad = 4.dp.toPx()
                                                val r = 13.dp.toPx()
                                                val arm = 22.dp.toPx()
                                                val path = androidx.compose.ui.graphics.Path().apply {
                                                    when (corner) {
                                                        ResizeCorner.TOP_START -> {
                                                            moveTo(pad, pad + r + arm)
                                                            lineTo(pad, pad + r)
                                                            arcTo(androidx.compose.ui.geometry.Rect(pad, pad, pad + r * 2f, pad + r * 2f), 180f, 90f, false)
                                                            lineTo(pad + r + arm, pad)
                                                        }
                                                        ResizeCorner.TOP_END -> {
                                                            moveTo(w - pad - r - arm, pad)
                                                            lineTo(w - pad - r, pad)
                                                            arcTo(androidx.compose.ui.geometry.Rect(w - pad - r * 2f, pad, w - pad, pad + r * 2f), 270f, 90f, false)
                                                            lineTo(w - pad, pad + r + arm)
                                                        }
                                                        ResizeCorner.BOTTOM_END -> {
                                                            moveTo(w - pad - r - arm, h - pad)
                                                            lineTo(w - pad - r, h - pad)
                                                            arcTo(androidx.compose.ui.geometry.Rect(w - pad - r * 2f, h - pad - r * 2f, w - pad, h - pad), 90f, -90f, false)
                                                            lineTo(w - pad, h - pad - r - arm)
                                                        }
                                                        ResizeCorner.BOTTOM_START -> {
                                                            moveTo(pad + r + arm, h - pad)
                                                            lineTo(pad + r, h - pad)
                                                            arcTo(androidx.compose.ui.geometry.Rect(pad, h - pad - r * 2f, pad + r * 2f, h - pad), 90f, 90f, false)
                                                            lineTo(pad, h - pad - r - arm)
                                                        }
                                                    }
                                                }
                                                drawPath(
                                                    path = path,
                                                    color = handleColor,
                                                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = 6.5.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round)
                                                )
                                            }
                                        }
                                    }
                                }
                                if (homeAux.widgetMenuTargetId == item.id) {
                                    WidgetPopupMenu(
                                        widgetTitle = widgetTitle,
                                        lockLayout = screenSettings.lockLayout,
                                        gamepadFocus = gamepadDispatcher?.usingGamepad == true,
                                        onOpenAppInfo = {
                                            val pkg = widgetInfo?.provider?.packageName
                                            if (pkg != null) {
                                                val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                                    data = Uri.fromParts("package", pkg, null)
                                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                                }
                                                runCatching { context.startActivity(intent) }
                                            }
                                        },
                                        onDeleteWidget = {
                                            homeAux.resizingWidgetId = null
                                            onRemoveItem(item)
                                        },
                                        onDismiss = { homeAux.widgetMenuTargetId = null }
                                    )
                                }
                            }
                        }

                        is HomeItem.AppPair -> {
                            val topApp = appsByComponent[item.topComponentKey]
                            val bottomApp = appsByComponent[item.bottomComponentKey]
                            val isBeingDragged = homeAux.draggingHomeItem?.id == item.id
                            val pendingDrop = homeAux.pendingDropPosition?.takeIf { it.first == item.id }
                            val awaitingDropCommit = pendingDrop != null && (item.page != pendingDrop.second || (item.col to item.row) != pendingDrop.third)
                            if (pendingDrop != null && !awaitingDropCommit) {
                                androidx.compose.runtime.SideEffect {
                                    if (homeAux.pendingDropPosition?.first == item.id) homeAux.pendingDropPosition = null
                                }
                            }
                            val displacedCell = tempDisplacements?.get(item.id)
                            val targetCol = displacedCell?.first ?: item.col
                            val targetRow = displacedCell?.second ?: item.row
                            val snapAfterDrop = item.id == homeAux.lastDroppedItemId && displacedCell == null
                            val animCol by animateFloatAsState(
                                targetValue = targetCol.toFloat(),
                                animationSpec = if (snapAfterDrop) snap() else MaterialTheme.motionScheme.defaultSpatialSpec(),
                                label = "pairCol_${item.id}"
                            )
                            val animRow by animateFloatAsState(
                                targetValue = targetRow.toFloat(),
                                animationSpec = if (snapAfterDrop) snap() else MaterialTheme.motionScheme.defaultSpatialSpec(),
                                label = "pairRow_${item.id}"
                            )

                            val pairSwipeOffsetY = remember(item.id) { Animatable(0f) }
                            val pairMaxSwipePx = with(density) { 18.dp.toPx() }
                            val pairTriggerPx = with(density) { 26.dp.toPx() }

                            Box(
                                modifier = Modifier
                                    .offset(
                                        x = cellWidthDp * (if (snapAfterDrop) targetCol.toFloat() else animCol),
                                        y = cellHeightDp * (if (snapAfterDrop) targetRow.toFloat() else animRow)
                                    )
                                    .graphicsLayer {
                                        if (homeDrag.incomingTransferItemId == item.id) {
                                                translationY = incomingTransferOffsetY
                                            } else if (screenTransferEvent?.itemId == item.id && screenTransferEvent?.targetScreenKey == homeScreenKey && homeDrag.completedTransferTimestamp != screenTransferEvent?.timestamp) {
                                                translationY = if (isSecondaryScreen) -homeGeometry.rootHeightPx else homeGeometry.rootHeightPx
                                            }
                                    }
                                    .size(width = cellWidthDp, height = cellHeightDp)
                                    .blur(if (item.id != focusedPopupItemId) contextBlurRadius.dp else 0.dp)
                                    .pointerInput(
                                        item.id,
                                        homeItems,
                                        gridConfig,
                                        hapticEnabled,
                                        homeAux.isEditingUi,
                                        screenSettings.lockLayout,
                                        topApp,
                                        bottomApp,
                                        isDualScreenActive,
                                        screenSettings.pairSwipeGesturesEnabled
                                    ) {
                                        if (homeAux.isEditingUi) return@pointerInput
                                        awaitEachGesture {
                                            val down = awaitFirstDown(requireUnconsumed = false)
                                            val longPressTimeout = viewConfiguration.longPressTimeoutMillis
                                            val touchSlop = viewConfiguration.touchSlop
                                            val downTime = android.os.SystemClock.uptimeMillis()

                                            var longPressTriggered = false
                                            var isDragging = false
                                            var cancelledBySwipe = false
                                            var pairSwipe = false
                                            var pairSwipeHapticFired = false
                                            var preLongPressDrag = Offset.Zero
                                            var totalDragAfterLongPress = Offset.Zero
                                            var lastSnappedCell: Pair<Int, Int>? = item.col to item.row

                                            while (true) {
                                                val event = if (pairSwipe) {
                                                    awaitPointerEvent(PointerEventPass.Main)
                                                } else if (!longPressTriggered) {
                                                    val rem = (longPressTimeout - (android.os.SystemClock.uptimeMillis() - downTime))
                                                        .coerceAtLeast(1L)
                                                    val timed = withTimeoutOrNull(rem) {
                                                        awaitPointerEvent(PointerEventPass.Main)
                                                    }
                                                    if (timed == null) {
                                                        longPressTriggered = true
                                                        homeAux.appPairMenuTargetId = item.id
                                                        if (hapticEnabled) {
                                                            view.performHapticFeedback(
                                                                HapticFeedbackConstants.LONG_PRESS
                                                            )
                                                        }
                                                        continue
                                                    }
                                                    timed
                                                } else {
                                                    awaitPointerEvent(PointerEventPass.Main)
                                                }

                                                val change = event.changes.firstOrNull { it.id == down.id }
                                                if (change == null || !change.pressed) {
                                                    if (pairSwipe) {
                                                        coroutineScope.launch { pairSwipeOffsetY.animateTo(0f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium)) }
                                                        if (abs(preLongPressDrag.y) >= pairTriggerPx) {
                                                            val top = preLongPressDrag.y < 0f
                                                            (if (top) topApp else bottomApp)?.let { onLaunchPairApp(it, top) }
                                                        }
                                                    } else if (!longPressTriggered && !cancelledBySwipe) {
                                                        if (topApp != null && bottomApp != null) onLaunchAppPair(topApp, bottomApp)
                                                        else {
                                                            topApp?.let { onLaunchPairApp(it, true) }
                                                            bottomApp?.let { onLaunchPairApp(it, false) }
                                                            Toast.makeText(context, context.getString(R.string.app_pair_missing_message), Toast.LENGTH_LONG).show()
                                                        }
                                                    } else if (longPressTriggered && !isDragging) {
                                                        homeAux.appPairMenuTargetId = item.id
                                                    } else if (isDragging && !homeDrag.crossScreenDropCompleted) {
                                                        val target = homeAux.hoveredCell
                                                        val dropPage = pagerState.currentPage
                                                        if (target != null &&
                                                            (HomeGridRepository.displacedItemForItem(homeItems, item.id, dropPage, target.first, target.second, gridConfig) != null || HomeGridRepository.canPlaceItem(
                                                                homeItems,
                                                                item.id,
                                                                dropPage,
                                                                target.first,
                                                                target.second,
                                                                gridConfig,
                                                                1,
                                                                1
                                                            ))
                                                        ) {
                                                            homeAux.lastDroppedItemId = item.id
                                                            homeAux.pendingDropPosition = Triple(item.id, dropPage, target)
                                                            onMoveItem(
                                                                item.id,
                                                                dropPage,
                                                                target.first,
                                                                target.second
                                                            )
                                                        }
                                                    }
                                                    if (isDragging) clearContextPopups()
                                                    if (!homeDrag.crossScreenTransferInProgress) {
                                                        homeAux.draggingHomeItem = null
                                                        homeAux.hoveredCell = null
                                                        homeDrag.edgeDirection = 0
                                                        homeDrag.oppositeDropDirection = 0
                                                        homeDrag.crossScreenDropCompleted = false
                                                    }
                                                    break
                                                }

                                                val delta = change.positionChange()
                                                if (pairSwipe) {
                                                    preLongPressDrag += delta
                                                    val distance = abs(preLongPressDrag.y)
                                                    val sign = if (preLongPressDrag.y < 0f) -1f else 1f
                                                    val damped = sign * pairMaxSwipePx * (1f - kotlin.math.exp(-distance / (pairMaxSwipePx * 1.8f)))
                                                    coroutineScope.launch { pairSwipeOffsetY.snapTo(damped) }
                                                    if (!pairSwipeHapticFired && distance >= pairTriggerPx) {
                                                        pairSwipeHapticFired = true
                                                        if (hapticEnabled) view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS, HapticFeedbackConstants.FLAG_IGNORE_VIEW_SETTING)
                                                    }
                                                    change.consume()
                                                } else if (!longPressTriggered) {
                                                    preLongPressDrag += delta
                                                    if (hypot(preLongPressDrag.x, preLongPressDrag.y) > touchSlop) {
                                                        if (isDualScreenActive && screenSettings.pairSwipeGesturesEnabled && abs(preLongPressDrag.y) > abs(preLongPressDrag.x) * 1.25f) {
                                                            pairSwipe = true
                                                            val distance = abs(preLongPressDrag.y)
                                                            val sign = if (preLongPressDrag.y < 0f) -1f else 1f
                                                            val damped = sign * pairMaxSwipePx * (1f - kotlin.math.exp(-distance / (pairMaxSwipePx * 1.8f)))
                                                            coroutineScope.launch { pairSwipeOffsetY.snapTo(damped) }
                                                            change.consume()
                                                        } else {
                                                            cancelledBySwipe = true
                                                            break
                                                        }
                                                    }
                                                } else if (delta != Offset.Zero) {
                                                    change.consume()
                                                    totalDragAfterLongPress += delta
                                                    if (!isDragging &&
                                                        hypot(
                                                            totalDragAfterLongPress.x,
                                                            totalDragAfterLongPress.y
                                                        ) > touchSlop && !screenSettings.lockLayout
                                                    ) {
                                                        isDragging = true
                                                        homeAux.appPairMenuTargetId = null
                                                        homeDrag.crossScreenDropCompleted = false
                                                homeDrag.oppositeDropDirection = 0
                                                homeAux.draggingHomeItem = item
                                                        val originX = (item.col + 0.5f) * homeGeometry.cellWidthPx
                                                        val originY = (item.row + 0.5f) * homeGeometry.cellHeightPx
                                                        homeDrag.dragFingerOffsetInGrid = Offset(
                                                            originX + totalDragAfterLongPress.x,
                                                            originY + totalDragAfterLongPress.y
                                                        )
                                                    } else if (isDragging) {
                                                        homeDrag.dragFingerOffsetInGrid += delta
                                                    }

                                                    if (isDragging) {
                                                        val fx = homeDrag.dragFingerOffsetInGrid.x
                                                        val fy = homeDrag.dragFingerOffsetInGrid.y

                                                        homeDrag.edgeDirection = computeEdgeDirection(homeDrag.gridOriginInRoot.x + fx)
                                                        homeDrag.oppositeDropDirection = computeOppositeDropDirection(homeDrag.gridOriginInRoot.y + fy)

                                                        val targetCol = (fx / homeGeometry.cellWidthPx)
                                                            .toInt()
                                                            .coerceIn(0, gridConfig.columns - 1)
                                                        val targetRow = (fy / homeGeometry.cellHeightPx)
                                                            .toInt()
                                                            .coerceIn(0, gridConfig.rows - 1)
                                                        val targetCell = targetCol to targetRow
                                                        homeAux.hoveredCell = targetCell

                                                        if (targetCell != lastSnappedCell) {
                                                            lastSnappedCell = targetCell
                                                            if (hapticEnabled &&
                                                                HomeGridRepository.canPlaceItem(
                                                                    homeItems,
                                                                    item.id,
                                                                    pagerState.currentPage,
                                                                    targetCol,
                                                                    targetRow,
                                                                    gridConfig,
                                                                    1,
                                                                    1
                                                                )
                                                            ) {
                                                                view.performHapticFeedback(
                                                                    HapticFeedbackConstants.CLOCK_TICK
                                                                )
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                if (!isBeingDragged && !awaitingDropCommit) {
                                    Box(modifier = Modifier.graphicsLayer { translationY = pairSwipeOffsetY.value }) {
                                    AppPairGridIcon(
                                        folderShape = screenSettings.folderShape,
                                        pair = item,
                                        appsByComponent = appsByComponent,
                                        iconPackPackage = screenSettings.iconPackPackage,
                                        materialBgColor = materialBgColor,
                                        packVersion = packVersion,
                                        iconSize = fittedGridIconSize,
                                        showLabel = screenSettings.showIconLabels,
                                        iconShape = screenSettings.iconShape
                                    )
                                    }
                                }

                                if (homeAux.isEditingUi) {
                                    UiEditSelectionOverlay(
                                        selected = item.id in homeAux.selectedItemIds,
                                        onClick = {
                                            homeAux.selectedItemIds = if (item.id in homeAux.selectedItemIds) {
                                                homeAux.selectedItemIds - item.id
                                            } else {
                                                homeAux.selectedItemIds + item.id
                                            }
                                        }
                                    )
                                }

                                if (homeAux.appPairMenuTargetId == item.id) {
                                    com.pocketlauncher.ui.components.AppPairPopupMenu(
                                        pairLabel = item.label,
                                        lockLayout = screenSettings.lockLayout,
                                        onEditPair = if (isDualScreenActive) ({ AppPairEditState.set(homeScreenKey, item.id) }) else null,
                                        onRemovePair = { onRemoveItem(item) },
                                        onDismiss = { homeAux.appPairMenuTargetId = null }
                                    )
                                }
                            }
                        }

                        is HomeItem.GameShortcut,
                        is HomeItem.GameSystemFolder,
                        is HomeItem.HubWidget -> {
                            HomeHubTileWrapper(
                                item = item,
                                page = page,
                                activeGridPage = activeGridPage,
                                homeScreenKey = homeScreenKey,
                                isSecondaryScreen = isSecondaryScreen,
                                gridConfig = gridConfig,
                                screenSettings = screenSettings,
                                hapticEnabled = hapticEnabled,
                                cellWidthDp = cellWidthDp,
                                cellHeightDp = cellHeightDp,
                                contextBlurRadius = contextBlurRadius,
                                focusedPopupItemId = focusedPopupItemId,
                                homeAux = homeAux,
                                homeDrag = homeDrag,
                                homeGeometry = homeGeometry,
                                homeItems = homeItems,
                                tempDisplacements = tempDisplacements,
                                screenTransferEvent = screenTransferEvent,
                                incomingTransferOffsetY = incomingTransferOffsetY,
                                gamepadDispatcher = gamepadDispatcher,
                                clearContextPopups = clearContextPopups,
                                computeEdgeDirection = computeEdgeDirection,
                                computeOppositeDropDirection = computeOppositeDropDirection,
                                onMoveWidgetWithDisplacement = onMoveWidgetWithDisplacement,
                                onResizeWidgetBounds = onResizeWidgetBounds,
                                onRemoveItem = onRemoveItem,
                                onOpenPocketHub = onOpenPocketHub
                            )
                        }
                    }
                    }
                }
            }
        }
        }

        }

        }

}
