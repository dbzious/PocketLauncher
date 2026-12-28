package com.pocketlauncher.ui.home

import android.content.Intent
import androidx.activity.compose.BackHandler
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.view.HapticFeedbackConstants
import android.view.View
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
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
import com.pocketlauncher.data.IconPackManager
import com.pocketlauncher.data.ScreenSettings
import com.pocketlauncher.display.DisplayState
import com.pocketlauncher.input.GamepadAction
import com.pocketlauncher.input.GamepadDispatcher
import com.pocketlauncher.ui.components.CompactDialog
import com.pocketlauncher.ui.components.CompactDialogButton
import com.pocketlauncher.ui.components.horizontalFade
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

internal data class FolderDragOutState(
    val folderId: String,
    val itemIndex: Int,
    val app: AppInfo
)

internal class HomeDragState {
    var dockDragSourceSlot by mutableStateOf<Int?>(null)
    var dockDraggedApp by mutableStateOf<AppInfo?>(null)
    var dockDraggedRootPosition by mutableStateOf(Offset.Zero)
    var dockDragGrabOffset by mutableStateOf(Offset.Zero)
    var dockDragEscaped by mutableStateOf(false)
    var dockBounds by mutableStateOf(androidx.compose.ui.geometry.Rect.Zero)
    var dockSlotBounds by mutableStateOf<Map<Int, androidx.compose.ui.geometry.Rect>>(emptyMap())
    var dockDropTargetSlot by mutableStateOf<Int?>(null)
    var hoverOpenedFolderId by mutableStateOf<String?>(null)
    var hoverFolderInsertIndex by mutableStateOf<Int?>(null)
    var hoverFolderFinger by mutableStateOf(Offset.Zero)
    var hoverFolderGridOrigin by mutableStateOf(Offset.Zero)
    var hoverFolderBounds by mutableStateOf(androidx.compose.ui.geometry.Rect.Zero)
    var hoverFolderEntered by mutableStateOf(false)
    var gridOriginInRoot by mutableStateOf(Offset.Zero)
    var dragFingerOffsetInGrid by mutableStateOf(Offset.Zero)
    var widgetDragGrabOffset by mutableStateOf(Offset.Zero)
    var edgeDirection by mutableIntStateOf(0)
    var oppositeDropDirection by mutableIntStateOf(0)
    var crossScreenDropCompleted by mutableStateOf(false)
    var crossScreenTransferInProgress by mutableStateOf(false)
    var hasTriggeredEdgeForHold by mutableStateOf(false)
    var incomingTransferItemId by mutableStateOf<String?>(null)
    var completedTransferTimestamp by mutableStateOf<Long?>(null)
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun HomeScreen(
    apps: List<AppInfo>,
    homeItems: List<HomeItem>,
    dockItems: Map<Int, FolderItemRef>,
    pageCount: Int,
    onEditPageVisibilityChange: (Boolean) -> Unit = {},
    pagerState: PagerState,
    screenSettings: ScreenSettings,
    hapticEnabled: Boolean,
    preferredScreenByPackage: Map<String, String> = emptyMap(),
    displayState: DisplayState,
    isDualScreenActive: Boolean = displayState.hasSecondaryDisplay,
    iconSwipeGesturesEnabled: Boolean = true,
    swipeDownOneFinger: com.pocketlauncher.data.SwipeDownAction = com.pocketlauncher.data.SwipeDownAction.NONE,
    swipeDownTwoFingers: com.pocketlauncher.data.SwipeDownAction = com.pocketlauncher.data.SwipeDownAction.NONE,
    widgetHostManager: WidgetHostManager,
    isSecondaryScreen: Boolean,
    hasToolsPage: Boolean = false,
    hasPocketHubPage: Boolean = false,
    pocketHubLiveOnOtherScreen: Boolean = false,
    pocketHubContent: (@Composable () -> Unit)? = null,
    hideDockInBottomHub: Boolean = true,
    screenSwapEnabled: Boolean = true,
    trackpadSensitivity: Float = 1.65f,
    isPreviewMode: Boolean = false,
    homePressTick: Int = 0,
    preferredDialogApp: AppInfo? = null,
    externalDraggedWidget: WidgetOption? = null,
    externalDragFingerRootPos: Offset? = null,
    onExternalWidgetTargetChange: (Triple<Int, Int, Int>?) -> Unit = {},
    externalDraggedApp: AppInfo? = null,
    externalAppDragFingerRootPos: Offset? = null,
    onExternalAppTargetChange: (Triple<Int, Int, Int>?) -> Unit = {},
    onGroupIntoFolder: (Set<String>) -> Unit = {},
    onLaunchApp: (AppInfo) -> Unit,
    onLaunchOppositeScreen: (AppInfo) -> Unit,
    onLaunchPinnedShortcut: (packageName: String, shortcutId: String, oppositeScreen: Boolean) -> Unit = { _, _, _ -> },
    onAddAppPair: (topApp: AppInfo, bottomApp: AppInfo, label: String, page: Int, col: Int, row: Int) -> Unit = { _, _, _, _, _, _ -> },
    onLaunchAppPair: (topApp: AppInfo, bottomApp: AppInfo) -> Unit = { _, _ -> },
    onLaunchPairApp: (AppInfo, Boolean) -> Unit = { _, _ -> },
    onChangePreferredScreen: (AppInfo) -> Unit = {},
    onUninstallApp: (AppInfo) -> Unit = {},
    onUnlockLayout: () -> Unit = {},
    onRequestAddWidget: (page: Int, col: Int, row: Int) -> Unit,
    onAddPage: () -> Int,
    onRemovePage: (pageIndex: Int) -> Unit,
    onMoveItem: (itemId: String, newPage: Int, newCol: Int, newRow: Int) -> Unit,
    onMoveItemToOppositeScreen: (itemId: String) -> Boolean = { false },
    onMoveFolderItemToOppositeScreen: (folderId: String, itemIndex: Int) -> Boolean = { _, _ -> false },
    onDropAppAt: (AppInfo, Int, Int, Int) -> Boolean = { _, _, _, _ -> false },
    onMoveWidgetWithDisplacement: (widgetId: String, newPage: Int, newCol: Int, newRow: Int) -> Boolean = { _, _, _, _ -> false },
    onResizeWidget: (widgetId: String, newColSpan: Int, newRowSpan: Int) -> Boolean = { _, _, _ -> false },
    onResizeWidgetBounds: (widgetId: String, newCol: Int, newRow: Int, newColSpan: Int, newRowSpan: Int) -> Boolean = { _, _, _, _, _ -> false },
    onCreateFolder: (targetShortcutId: String, draggedShortcutId: String) -> Unit,
    onAddToFolder: (folderId: String, draggedShortcutId: String) -> Unit,
    onExtractFromFolder: (folderId: String, itemIndex: Int, newPage: Int, newCol: Int, newRow: Int) -> Unit,
    onReorderFolderItem: (folderId: String, fromIndex: Int, toIndex: Int) -> Unit = { _, _, _ -> },
    onRenameFolder: (folderId: String, newTitle: String) -> Unit,
    onUpdateShortcutCustomization: (itemId: String, customLabel: String?, customIconPack: String?, customIconDrawable: String?) -> Unit = { _, _, _, _ -> },
    onRemoveItem: (HomeItem) -> Unit,
    onSetDockItem: (slot: Int, app: AppInfo) -> Unit,
    onRemoveDockItem: (slot: Int) -> Unit,
    onReorderDockItems: (fromSlot: Int, toSlot: Int, slotCount: Int) -> Unit = { _, _, _ -> },
    onOpenSettings: () -> Unit,
    onOpenDrawer: () -> Unit,
    onOpenPocketHub: () -> Unit = {},
    onFolderOpenChange: (Boolean) -> Unit = {},
    onContextMenuOpenChange: (Boolean) -> Unit = {},
    onSecondaryActionClick: (() -> Unit)? = null,
    gamepadDispatcher: GamepadDispatcher? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val bottomLegendInset = LocalHomeBottomLegendInset.current
    val view = LocalView.current
    val density = LocalDensity.current
    val coroutineScope = rememberCoroutineScope()
    val packVersion by IconPackManager.packVersion.collectAsState()
    val materialBgColor = MaterialTheme.colorScheme.primaryContainer.toArgb()

    val gridConfig = remember(screenSettings.gridColumns, screenSettings.gridRows) {
        GridConfig(columns = screenSettings.gridColumns, rows = screenSettings.gridRows)
    }

    val homeDrag = remember { HomeDragState() }
    val homeAux = remember { HomeAuxiliaryState() }
    val homeGeometry = remember { HomeGeometryState() }
    var dockWidthPx by remember { mutableIntStateOf(0) }
    var dockHeightPx by remember { mutableIntStateOf(0) }
    val dockPosEffective = if (screenSettings.dockStyle == com.pocketlauncher.data.DockStyle.PHONE) DockPosition.BOTTOM else screenSettings.dockPosition
    val dockInsetPadding = if (!screenSettings.dockEnabled) {
        androidx.compose.foundation.layout.PaddingValues(0.dp)
    } else {
        with(density) {
            when (dockPosEffective) {
                DockPosition.BOTTOM -> androidx.compose.foundation.layout.PaddingValues(bottom = dockHeightPx.toDp())
                DockPosition.TOP -> androidx.compose.foundation.layout.PaddingValues(top = dockHeightPx.toDp())
                DockPosition.LEFT -> androidx.compose.foundation.layout.PaddingValues(start = dockWidthPx.toDp())
                DockPosition.RIGHT -> androidx.compose.foundation.layout.PaddingValues(end = dockWidthPx.toDp())
            }
        }
    }

    val dockOriginOffsetX = if (screenSettings.dockEnabled && dockPosEffective == DockPosition.LEFT) dockWidthPx.toFloat() else 0f
    val dockOriginOffsetY = if (screenSettings.dockEnabled && dockPosEffective == DockPosition.TOP) dockHeightPx.toFloat() else 0f
    var rawGridOriginInRoot by remember { mutableStateOf(Offset.Zero) }
    LaunchedEffect(rawGridOriginInRoot, dockOriginOffsetX, dockOriginOffsetY) {
        homeDrag.gridOriginInRoot = rawGridOriginInRoot + Offset(dockOriginOffsetX, dockOriginOffsetY)
    }

    val homeScreenKey = if (isSecondaryScreen) "secondary" else "primary"
    val toolsPageOffset = if (hasToolsPage) 1 else 0
    val isOnToolsPage = hasToolsPage && pagerState.currentPage == 0
    val pocketHubPageIndex = if (hasPocketHubPage) toolsPageOffset + pageCount else -1
    val isOnPocketHubPage = hasPocketHubPage && pagerState.currentPage == pocketHubPageIndex
    val isOnSpecialPage = isOnToolsPage || isOnPocketHubPage
    val latestIsOnSpecialPage by rememberUpdatedState(isOnSpecialPage)
    // Pure helpers read inside graphicsLayer/offset lambdas so horizontal swipes never recompose HomeScreen
    fun liveToolsFraction(): Float = if (!hasToolsPage || !hideDockInBottomHub) 0f else {
        (1f - (pagerState.currentPage + pagerState.currentPageOffsetFraction)).coerceIn(0f, 1f)
    }
    fun livePocketHubFraction(): Float = if (!hasPocketHubPage) 0f else {
        ((pagerState.currentPage + pagerState.currentPageOffsetFraction) - (pocketHubPageIndex - 1)).coerceIn(0f, 1f)
    }
    val currentGridPage = (pagerState.currentPage - toolsPageOffset).coerceAtLeast(0)
    var appPairCreateTarget by remember { mutableStateOf<Triple<Int, Int, Int>?>(null) }
    val resizingWidget = homeItems.firstOrNull { it.isResizableTile && it.id == homeAux.resizingWidgetId }
    LaunchedEffect(homeAux.resizingWidgetId, homeAux.resizeHandleDragging, resizingWidget?.col, resizingWidget?.row, resizingWidget?.colSpan, resizingWidget?.rowSpan) {
        if (homeAux.resizingWidgetId != null && !homeAux.resizeHandleDragging) {
            delay(3000)
            homeAux.resizingWidgetId = null
        }
    }
    var editActionFocus by remember { mutableIntStateOf(-1) }

    val focusedPopupItemId: String? = homeAux.shortcutMenuTargetId
        ?: homeAux.folderMenuTargetId
        ?: homeAux.widgetMenuTargetId
        ?: homeAux.appPairMenuTargetId
        ?: homeAux.gameShortcutMenuTargetId
        ?: homeAux.gameSystemFolderMenuTargetId
        ?: homeAux.hubWidgetMenuTargetId
        ?: homeAux.confirmDeleteFolder?.id
        ?: homeAux.editingShortcutTarget?.id
        ?: AppPairEditState.get(homeScreenKey)
        ?: preferredDialogApp?.takeIf { homeAux.preferredDockSlot == null }?.let { app -> homeItems.filterIsInstance<HomeItem.Shortcut>().firstOrNull { it.packageName == app.packageName }?.id }
    val isContextBlurActive = focusedPopupItemId != null || homeAux.dockMenuSlot != null || preferredDialogApp != null

    fun clearContextPopups() {
        homeAux.shortcutMenuTargetId = null
        homeAux.folderMenuTargetId = null
        homeAux.widgetMenuTargetId = null
        homeAux.appPairMenuTargetId = null
        homeAux.gameShortcutMenuTargetId = null
        homeAux.gameSystemFolderMenuTargetId = null
        homeAux.hubWidgetMenuTargetId = null
        homeAux.dockMenuSlot = null
    }

    LaunchedEffect(isContextBlurActive) {
        onContextMenuOpenChange(isContextBlurActive)
    }
    LaunchedEffect(preferredDialogApp) { if (preferredDialogApp == null) homeAux.preferredDockSlot = null }
    var confirmUnlockLayoutDialog by remember { mutableStateOf(false) }
    var lastLockedSelectMs by remember { mutableStateOf(0L) }

    // Open folder overlay state
    LaunchedEffect(homeAux.openFolderId) {
        if (homeAux.openFolderId == null) homeAux.folderItemMenuKey = null
    }

    // Drag-to-move state (for Home shortcuts/folders OR items extracted from folder)
    val crossScreenExitOffsetY = remember { Animatable(0f) }
    val latestPageCount by rememberUpdatedState(pageCount)
    val screenTransferEvent by HomeGridRepository.screenTransferEvent.collectAsState()
    val incomingTransferOffsetY = remember { Animatable(0f) }
    val dockItemsForDisplay = remember(
        dockItems,
        homeDrag.dockDragSourceSlot,
        homeDrag.dockDropTargetSlot,
        homeDrag.dockDragEscaped,
        screenSettings.dockIconCount
    ) {
        var preview = dockItems
        val sourceSlot = homeDrag.dockDragSourceSlot
        val targetSlot = homeDrag.dockDropTargetSlot
        if (sourceSlot != null && targetSlot != null && sourceSlot != targetSlot && !homeDrag.dockDragEscaped &&
            sourceSlot in 0 until screenSettings.dockIconCount && targetSlot in 0 until screenSettings.dockIconCount
        ) {
            val slots = MutableList<FolderItemRef?>(screenSettings.dockIconCount) { dockItems[it] }
            val moving = slots.removeAt(sourceSlot)
            slots.add(targetSlot, null)
            if (moving != null) {
                preview = slots.mapIndexedNotNull { index, ref -> ref?.let { index to it } }.toMap()
            }
        }
        preview
    }

    // UI Edit Mode (multi-select for grouping into folder or deleting)
    val editMove = remember { EditUiMoveState() }
    fun dismissHomeEdit() {
        editMove.cancel()
        homeAux.editBarFocus = -1
        homeAux.emptyCellMenuTarget = null
        homeAux.isEditingUi = false
        homeAux.selectedItemIds = emptySet()
    }
    fun enterHomeEdit(page: Int, col: Int, row: Int) {
        homeAux.emptyCellMenuTarget = Triple(page, col, row)
        homeAux.isEditingUi = !screenSettings.lockLayout
        homeAux.selectedItemIds = emptySet()
    }
    BackHandler(enabled = homeAux.emptyCellMenuTarget != null) {
        if (editMove.active) editMove.cancel() else dismissHomeEdit()
    }
    val latestEditSelection by rememberUpdatedState(homeAux.selectedItemIds)

    // Gamepad navigation focus state
    var focusedDockSlot by remember { mutableStateOf<Int?>(null) }
    var lastGamepadFocusTick by remember { mutableIntStateOf(0) }
    val openDrawerClearingFocus = {
        homeAux.focusedCell = null
        focusedDockSlot = null
        homeAux.focusHintVisible = false
        onOpenDrawer()
    }
    val openSettingsClearingFocus = {
        homeAux.focusedCell = null
        focusedDockSlot = null
        homeAux.focusHintVisible = false
        onOpenSettings()
    }
    val openPocketHubClearingFocus = {
        if (com.pocketlauncher.data.LauncherSettings.prefs.value.gameHubEnabled) {
            homeAux.focusedCell = null
            focusedDockSlot = null
            homeAux.focusHintVisible = false
            onOpenPocketHub()
        }
    }
    var dockSmartFolderCategory by remember { mutableStateOf<com.pocketlauncher.data.AppCategory?>(null) }

    fun activateDockSlot(slot: Int) {
        val ref = dockItems[slot]
        when {
            com.pocketlauncher.data.DockSpecialRef.isPocketHub(ref) -> openPocketHubClearingFocus()
            ref != null && com.pocketlauncher.data.DockSpecialRef.isSmartFolder(ref) -> {
                dockSmartFolderCategory = com.pocketlauncher.data.DockSpecialRef.parseSmartCategory(ref)
            }
            ref != null && com.pocketlauncher.data.DockSpecialRef.isPocketPair(ref) -> {
                val keys = com.pocketlauncher.data.DockSpecialRef.parsePairKeys(ref)
                val tApp = keys?.first?.let { key -> apps.firstOrNull { it.componentKey == key } }
                val bApp = keys?.second?.let { key -> apps.firstOrNull { it.componentKey == key } }
                if (tApp != null && bApp != null) onLaunchAppPair(tApp, bApp)
                else {
                    tApp?.let { onLaunchPairApp(it, true) }
                    bApp?.let { onLaunchPairApp(it, false) }
                }
            }
            else -> {
                val app = ref?.let { r -> apps.firstOrNull { it.componentKey == r.componentKey } }
                if (app != null) onLaunchApp(app)
                else if (!screenSettings.lockLayout) homeAux.dockPickerSlot = slot
            }
        }
    }

    LaunchedEffect(gamepadDispatcher?.usingGamepad) {
        if (gamepadDispatcher?.usingGamepad == false) {
            homeAux.focusedCell = null
            focusedDockSlot = null
            homeAux.focusHintVisible = false
        }
    }

    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    androidx.compose.runtime.DisposableEffect(lifecycleOwner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_PAUSE) {
                homeAux.focusedCell = null
                focusedDockSlot = null
                homeAux.focusHintVisible = false
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(homeAux.focusedCell, focusedDockSlot, homeAux.focusHintVisible, lastGamepadFocusTick, homeAux.isEditingUi) {
        if (!homeAux.isEditingUi && homeAux.focusHintVisible && (homeAux.focusedCell != null || focusedDockSlot != null)) {
            delay(3000L)
            homeAux.focusHintVisible = false
        }
    }

    LaunchedEffect(homePressTick) {
        if (homePressTick > 0) {
            homeAux.openFolderId = null
            homeAux.shortcutMenuTargetId = null
            homeAux.folderMenuTargetId = null
            homeAux.widgetMenuTargetId = null
            homeAux.appPairMenuTargetId = null
            appPairCreateTarget = null
            AppPairEditState.clear(homeScreenKey)
            homeAux.dockMenuSlot = null
            homeAux.dockPickerSlot = null
            homeAux.confirmDeleteFolder = null
            homeAux.confirmDeletePage = null
            confirmUnlockLayoutDialog = false
            homeAux.emptyCellMenuTarget = null
            homeAux.resizingWidgetId = null
            homeAux.isEditingUi = false
            homeAux.selectedItemIds = emptySet()
            homeAux.focusedCell = null
            focusedDockSlot = null
        }
    }

    val appsByComponent = remember(apps) {
        apps.associateBy { it.componentKey }
    }
    val latestHomeItems by rememberUpdatedState(homeItems)
    val latestReorderFolderItem by rememberUpdatedState(onReorderFolderItem)

    gamepadDispatcher?.handler = { action ->
        val handled = run {
        if (homeAux.confirmDeletePage != null) {
            when (action) {
                GamepadAction.BACK -> { homeAux.confirmDeletePage = null; return@run true }
                GamepadAction.DPAD_LEFT, GamepadAction.DPAD_UP -> { homeAux.confirmDeleteFocused = 0; return@run true }
                GamepadAction.DPAD_RIGHT, GamepadAction.DPAD_DOWN -> { homeAux.confirmDeleteFocused = 1; return@run true }
                GamepadAction.ACTIVATE_PRIMARY -> {
                    if (homeAux.confirmDeleteFocused < 0) return@run true
                    val page = homeAux.confirmDeletePage
                    homeAux.confirmDeletePage = null
                    if (homeAux.confirmDeleteFocused == 1 && page != null) onRemovePage(page)
                    return@run true
                }
                else -> return@run true
            }
        }
        if (homeAux.isEditingUi) {
            val cell = homeAux.focusedCell ?: (0 to 0)
            val item = if (isOnToolsPage) null else homeItems.firstOrNull { it.page == currentGridPage && cell.first in it.col until it.col + it.colSpan && cell.second in it.row until it.row + it.rowSpan }
            val selectedForBar = homeItems.filter { it.id in homeAux.selectedItemIds }
            val canGroupForBar = selectedForBar.size >= 2 && selectedForBar.all { it is HomeItem.Shortcut || (it is HomeItem.Folder && it.smartCategory == null) }
            val enabledBarActions = listOfNotNull(0.takeIf { canGroupForBar }, 1.takeIf { selectedForBar.isNotEmpty() }, 2)
            if (action == GamepadAction.PREV_PAGE || action == GamepadAction.NEXT_PAGE ||
                action == GamepadAction.FIRST_PAGE || action == GamepadAction.LAST_PAGE) {
                val target = when (action) {
                    GamepadAction.PREV_PAGE -> (pagerState.currentPage - 1).coerceAtLeast(0)
                    GamepadAction.NEXT_PAGE -> (pagerState.currentPage + 1).coerceAtMost(pagerState.pageCount - 1)
                    GamepadAction.FIRST_PAGE -> 0
                    else -> pagerState.pageCount - 1
                }
                if (editMove.active) editMove.page = target
                if (target != pagerState.currentPage) homeAux.editBarFocus = -1
                coroutineScope.launch { pagerState.animateScrollToPage(target) }
                return@run true
            }
            if (homeAux.editBarFocus >= 3) {
                when (action) {
                    GamepadAction.DPAD_LEFT, GamepadAction.DPAD_RIGHT, GamepadAction.DPAD_UP, GamepadAction.BACK -> {
                        homeAux.editBarFocus = nextEditFooterFocus(homeAux.editBarFocus, action, editFooterActions(isDualScreenActive, pageCount > 1 && currentGridPage in 1 until pageCount))
                        return@run true
                    }
                    GamepadAction.ACTIVATE_PRIMARY -> {
                        val target = homeAux.emptyCellMenuTarget
                        when (homeAux.editBarFocus) {
                            3 -> if (target != null) { dismissHomeEdit(); onRequestAddWidget(target.first, target.second, target.third) }
                            4 -> if (target != null) { SmartFolderUi.open(homeScreenKey, target); dismissHomeEdit() }
                            5 -> if (target != null && isDualScreenActive) { dismissHomeEdit(); appPairCreateTarget = target }
                            6 -> if (pageCount > 1 && currentGridPage in 1 until pageCount) {
                                if (homeItems.none { it.page == currentGridPage }) {
                                    onRemovePage(currentGridPage)
                                } else {
                                    homeAux.editBarFocus = -1; homeAux.confirmDeleteFocused = -1; homeAux.confirmDeletePage = currentGridPage
                                }
                            }
                            7 -> { dismissHomeEdit(); openSettingsClearingFocus() }
                        }
                        return@run true
                    }
                    else -> return@run true
                }
            }
            if (homeAux.editBarFocus >= 0) {
                when (action) {
                    GamepadAction.DPAD_UP -> { homeAux.editBarFocus = enabledBarActions.lastOrNull { it < homeAux.editBarFocus } ?: enabledBarActions.first(); return@run true }
                    GamepadAction.DPAD_DOWN -> { homeAux.editBarFocus = enabledBarActions.firstOrNull { it > homeAux.editBarFocus } ?: enabledBarActions.last(); return@run true }
                    GamepadAction.DPAD_LEFT -> { homeAux.editBarFocus = -1; return@run true }
                    GamepadAction.DPAD_RIGHT -> return@run true
                    GamepadAction.ACTIVATE_PRIMARY -> {
                        when (homeAux.editBarFocus) {
                            0 -> if (canGroupForBar) { onGroupIntoFolder(homeAux.selectedItemIds); homeAux.selectedItemIds = emptySet(); homeAux.editBarFocus = 2 }
                            1 -> { selectedForBar.forEach { onRemoveItem(it) }; homeAux.selectedItemIds = emptySet(); homeAux.editBarFocus = 2 }
                            2 -> dismissHomeEdit()
                        }
                        return@run true
                    }
                    GamepadAction.BACK -> { homeAux.editBarFocus = -1; return@run true }
                    else -> Unit
                }
            }
            when (action) {
                GamepadAction.BACK -> { if (editMove.active) editMove.cancel() else dismissHomeEdit(); return@run true }
                GamepadAction.ACTIVATE_PRIMARY -> {
                    if (currentGridPage >= pageCount && !editMove.active) { onAddPage(); return@run true }
                    if (editMove.active) {
                        if (editMove.preview(homeItems, gridConfig) != null && HomeGridRepository.moveItemsTogether(context, homeScreenKey, editMove.ids, editMove.page, editMove.delta.first, editMove.delta.second, gridConfig)) editMove.cancel()
                    } else if (item != null) homeAux.selectedItemIds = if (item.id in homeAux.selectedItemIds) homeAux.selectedItemIds - item.id else homeAux.selectedItemIds + item.id
                    return@run true
                }
                GamepadAction.CONTEXT_MENU -> {
                    if (!editMove.active && item != null) { editMove.begin(homeItems, homeAux.selectedItemIds, item); homeAux.selectedItemIds = editMove.ids }
                    return@run true
                }
                GamepadAction.ACTIVATE_OPPOSITE -> {
                    if (isDualScreenActive && editMove.active) {
                        val targetSettings = LauncherSettings.prefs.value.forScreen(!isSecondaryScreen)
                        if (HomeGridRepository.moveGroupToOppositeScreen(context, homeScreenKey,
                            if (isSecondaryScreen) "primary" else "secondary", editMove.ids,
                            GridConfig(targetSettings.gridColumns, targetSettings.gridRows))) {
                            editMove.cancel()
                            homeAux.selectedItemIds = emptySet()
                        } else Toast.makeText(context, R.string.screens_full_message, Toast.LENGTH_SHORT).show()
                    }
                    return@run true
                }
                GamepadAction.DPAD_LEFT, GamepadAction.DPAD_RIGHT, GamepadAction.DPAD_UP, GamepadAction.DPAD_DOWN -> {
                    if (currentGridPage >= pageCount && !editMove.active) {
                        when (action) {
                            GamepadAction.DPAD_LEFT -> coroutineScope.launch { pagerState.animateScrollToPage((toolsPageOffset + pageCount - 1).coerceAtLeast(0)) }
                            GamepadAction.DPAD_RIGHT -> homeAux.editBarFocus = enabledBarActions.first()
                            GamepadAction.DPAD_UP -> Unit
                            GamepadAction.DPAD_DOWN -> if (homeAux.emptyCellMenuTarget != null) homeAux.editBarFocus = 3
                            else -> Unit
                        }
                        return@run true
                    }
                    if (action == GamepadAction.DPAD_RIGHT && !editMove.active && (item?.let { it.col + it.colSpan } ?: (cell.first + 1)) >= gridConfig.columns) { homeAux.editBarFocus = enabledBarActions.minByOrNull { kotlin.math.abs(it - cell.second * 3 / gridConfig.rows.coerceAtLeast(1)) } ?: 2; return@run true }
                    if (action == GamepadAction.DPAD_DOWN && !editMove.active && homeAux.emptyCellMenuTarget != null && (item?.let { it.row + it.rowSpan } ?: (cell.second + 1)) >= gridConfig.rows) { homeAux.editBarFocus = 3; return@run true }
                    val dx = if (action == GamepadAction.DPAD_LEFT) -1 else if (action == GamepadAction.DPAD_RIGHT) 1 else 0
                    val dy = if (action == GamepadAction.DPAD_UP) -1 else if (action == GamepadAction.DPAD_DOWN) 1 else 0
                    val focusedWidget = item?.takeIf { it.isResizableTile }
                    val rawCol = if (!editMove.active && focusedWidget != null && dx > 0) focusedWidget.col + focusedWidget.colSpan else cell.first + dx
                    val rawRow = if (!editMove.active && focusedWidget != null && dy > 0) focusedWidget.row + focusedWidget.rowSpan else cell.second + dy
                    val rawNext = rawCol.coerceIn(0, gridConfig.columns - 1) to rawRow.coerceIn(0, gridConfig.rows - 1)
                    val nextWidget = if (editMove.active || isOnToolsPage) null else homeItems.firstOrNull { it.isResizableTile && it.page == currentGridPage && rawNext.first in it.col until it.col + it.colSpan && rawNext.second in it.row until it.row + it.rowSpan }
                    val next = if (nextWidget != null) nextWidget.col to nextWidget.row else rawNext
                    homeAux.focusedCell = next
                    if (editMove.active) editMove.delta = editMove.delta.first + next.first - cell.first to editMove.delta.second + next.second - cell.second
                    lastGamepadFocusTick++
                    return@run true
                }
                else -> Unit
            }
        }
        val hasOpenMenuOrDialog = homeAux.folderItemMenuKey != null || homeAux.shortcutMenuTargetId != null ||
            homeAux.folderMenuTargetId != null ||
            homeAux.widgetMenuTargetId != null ||
            homeAux.gameShortcutMenuTargetId != null ||
            homeAux.gameSystemFolderMenuTargetId != null ||
            homeAux.hubWidgetMenuTargetId != null ||
            homeAux.openGameSystemFolderId != null ||
            homeAux.folderGameMenuEntry != null ||
            homeAux.gameInfoDialogEntry != null ||
            homeAux.gameEmulatorDialogEntry != null ||
            homeAux.gameAchievementsDialogEntry != null ||
            homeAux.gamePreferredScreenDialogEntry != null ||
            homeAux.appPairMenuTargetId != null ||
            appPairCreateTarget != null ||
            AppPairEditState.get(homeScreenKey) != null ||
            confirmUnlockLayoutDialog ||
            homeAux.dockMenuSlot != null ||
            homeAux.emptyCellMenuTarget != null ||
            homeAux.dockPickerSlot != null ||
            homeAux.confirmDeleteFolder != null ||
            homeAux.confirmDeletePage != null

        if (hasOpenMenuOrDialog) {
            when (action) {
                GamepadAction.BACK -> {
                    homeAux.folderItemMenuKey = null
                    homeAux.shortcutMenuTargetId = null
                    homeAux.folderMenuTargetId = null
                    homeAux.widgetMenuTargetId = null
                    homeAux.gameShortcutMenuTargetId = null
                    homeAux.gameSystemFolderMenuTargetId = null
                    homeAux.hubWidgetMenuTargetId = null
                    if (homeAux.folderGameMenuEntry != null) {
                        homeAux.folderGameMenuEntry = null
                    } else if (homeAux.gameInfoDialogEntry != null) {
                        homeAux.gameInfoDialogEntry = null
                    } else if (homeAux.gameEmulatorDialogEntry != null) {
                        homeAux.gameEmulatorDialogEntry = null
                    } else if (homeAux.gameAchievementsDialogEntry != null) {
                        homeAux.gameAchievementsDialogEntry = null
                    } else if (homeAux.gamePreferredScreenDialogEntry != null) {
                        homeAux.gamePreferredScreenDialogEntry = null
                    } else if (homeAux.openGameSystemFolderId != null) {
                        homeAux.openGameSystemFolderId = null
                    }
                    homeAux.dockMenuSlot = null
                    dismissHomeEdit()
                    homeAux.dockPickerSlot = null
                    homeAux.confirmDeleteFolder = null
                    homeAux.confirmDeletePage = null
                    true
                }
                GamepadAction.TOGGLE_EDIT_MODE -> {
                    if (homeAux.emptyCellMenuTarget != null) dismissHomeEdit()
                    true
                }
                GamepadAction.DPAD_UP,
                GamepadAction.DPAD_DOWN,
                GamepadAction.DPAD_LEFT,
                GamepadAction.DPAD_RIGHT,
                GamepadAction.ACTIVATE_PRIMARY -> false
                else -> true
            }
        } else {
            val activeOpenFolder = homeItems.firstOrNull { it.id == homeAux.openFolderId } as? HomeItem.Folder
            if (activeOpenFolder != null) {
                when (action) {
                    GamepadAction.BACK -> {
                        homeAux.openFolderId = null
                        true
                    }
                    GamepadAction.DPAD_LEFT,
                    GamepadAction.DPAD_RIGHT,
                    GamepadAction.DPAD_UP,
                    GamepadAction.DPAD_DOWN -> {
                        homeAux.folderGamepadFocus = true
                        val size = activeOpenFolder.items.size
                        if (size > 0) {
                            val next = when (action) {
                                GamepadAction.DPAD_LEFT -> (homeAux.focusedFolderIndex - 1).coerceAtLeast(0)
                                GamepadAction.DPAD_RIGHT -> (homeAux.focusedFolderIndex + 1).coerceAtMost(size - 1)
                                GamepadAction.DPAD_UP -> (homeAux.focusedFolderIndex - if (LauncherSettings.prefs.value.deviceType == com.pocketlauncher.data.DeviceType.PHONE) 3 else 4).coerceAtLeast(0)
                                GamepadAction.DPAD_DOWN -> (homeAux.focusedFolderIndex + if (LauncherSettings.prefs.value.deviceType == com.pocketlauncher.data.DeviceType.PHONE) 3 else 4).coerceAtMost(size - 1)
                                else -> homeAux.focusedFolderIndex
                            }
                            homeAux.focusedFolderIndex = next
                            FolderPageUi.set(activeOpenFolder.id, next / 12)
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
                                if (hapticEnabled) {
                                    view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                                }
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
            } else {
                when (action) {
                    GamepadAction.TOGGLE_SETTINGS -> {
                        openSettingsClearingFocus()
                        true
                    }
                    GamepadAction.TOGGLE_DRAWER -> {
                        openDrawerClearingFocus()
                        true
                    }
                    GamepadAction.BACK -> {
                        if (homeAux.isEditingUi || homeAux.resizingWidgetId != null) {
                            homeAux.isEditingUi = false
                            homeAux.selectedItemIds = emptySet()
                            homeAux.resizingWidgetId = null
                        } else if (homeAux.focusedCell != null || focusedDockSlot != null) {
                            homeAux.focusedCell = null
                            focusedDockSlot = null
                        }
                        true
                    }
                    GamepadAction.PREV_PAGE -> {
                        val targetPage = (pagerState.targetPage - 1).coerceAtLeast(0)
                        coroutineScope.launch {
                            pagerState.animateScrollToPage(
                                targetPage,
                                animationSpec = androidx.compose.animation.core.tween(
                                    durationMillis = 220,
                                    easing = androidx.compose.animation.core.FastOutSlowInEasing
                                )
                            )
                        }
                        true
                    }
                    GamepadAction.NEXT_PAGE -> {
                        val maxPage = (toolsPageOffset + pageCount - 1 + if (hasPocketHubPage) 1 else 0).coerceAtLeast(0)
                        val targetPage = (pagerState.targetPage + 1).coerceAtMost(maxPage)
                        if (hasPocketHubPage && targetPage == maxPage) {
                            onOpenPocketHub()
                        } else {
                            coroutineScope.launch {
                                pagerState.animateScrollToPage(
                                    targetPage,
                                    animationSpec = androidx.compose.animation.core.tween(
                                        durationMillis = 220,
                                        easing = androidx.compose.animation.core.FastOutSlowInEasing
                                    )
                                )
                            }
                        }
                        true
                    }
                    GamepadAction.FIRST_PAGE -> {
                        coroutineScope.launch { pagerState.animateScrollToPage(0) }
                        true
                    }
                    GamepadAction.LAST_PAGE -> {
                        val lastPage = (toolsPageOffset + pageCount - 1 + if (hasPocketHubPage) 1 else 0).coerceAtLeast(0)
                        coroutineScope.launch { pagerState.animateScrollToPage(lastPage) }
                        true
                    }
                    GamepadAction.DPAD_UP,
                    GamepadAction.DPAD_DOWN,
                    GamepadAction.DPAD_LEFT,
                    GamepadAction.DPAD_RIGHT -> {
                        lastGamepadFocusTick++
                        com.pocketlauncher.audio.SoundEffectManager.playNavTick()
                        val maxCol = (gridConfig.columns - 1).coerceAtLeast(0)
                        val maxRow = (gridConfig.rows - 1).coerceAtLeast(0)
                        val dockSlotCount = screenSettings.dockIconCount.coerceAtLeast(1)
                        val dockEnabled = screenSettings.dockEnabled
                        val dockPos = (if (screenSettings.dockStyle == com.pocketlauncher.data.DockStyle.PHONE) DockPosition.BOTTOM else screenSettings.dockPosition)
                        val curPage = currentGridPage
                        val dockGeometry = DockFocusGeometry(
                            homeDrag.dockSlotBounds, homeDrag.gridOriginInRoot,
                            homeGeometry.cellWidthPx, homeGeometry.cellHeightPx,
                            with(density) { 8.dp.toPx() }, gridConfig.columns, gridConfig.rows, dockSlotCount
                        )

                        fun widgetAt(col: Int, row: Int): HomeItem? =
                            homeItems.firstOrNull { item ->
                                item.isResizableTile &&
                                    item.page == curPage &&
                                    col in item.col until (item.col + item.colSpan) &&
                                    row in item.row until (item.row + item.rowSpan)
                            }

                        fun normalizeCell(col: Int, row: Int): Pair<Int, Int> {
                            val w = widgetAt(col, row)
                            return if (w != null) w.col to w.row else col to row
                        }

                        homeAux.focusHintVisible = true
                        lastGamepadFocusTick++
                        if (focusedDockSlot != null) {
                            val slot = focusedDockSlot!!
                            val isVerticalDock = dockPos == DockPosition.LEFT || dockPos == DockPosition.RIGHT
                            if (isVerticalDock) {
                                when (action) {
                                    GamepadAction.DPAD_UP -> focusedDockSlot = (slot - 1).coerceAtLeast(0)
                                    GamepadAction.DPAD_DOWN -> focusedDockSlot = (slot + 1).coerceAtMost(dockSlotCount - 1)
                                    GamepadAction.DPAD_RIGHT -> if (dockPos == DockPosition.LEFT) {
                                        focusedDockSlot = null
                                        homeAux.focusedCell = normalizeCell(0, dockGeometry.rowForSlot(slot))
                                    }
                                    GamepadAction.DPAD_LEFT -> if (dockPos == DockPosition.RIGHT) {
                                        focusedDockSlot = null
                                        homeAux.focusedCell = normalizeCell(maxCol, dockGeometry.rowForSlot(slot))
                                    }
                                    else -> {}
                                }
                            } else {
                                when (action) {
                                    GamepadAction.DPAD_LEFT -> focusedDockSlot = (slot - 1).coerceAtLeast(0)
                                    GamepadAction.DPAD_RIGHT -> focusedDockSlot = (slot + 1).coerceAtMost(dockSlotCount - 1)
                                    GamepadAction.DPAD_UP -> if (dockPos == DockPosition.BOTTOM) {
                                        focusedDockSlot = null
                                        homeAux.focusedCell = normalizeCell(dockGeometry.columnForSlot(slot), maxRow)
                                    }
                                    GamepadAction.DPAD_DOWN -> if (dockPos == DockPosition.TOP) {
                                        focusedDockSlot = null
                                        homeAux.focusedCell = normalizeCell(dockGeometry.columnForSlot(slot), 0)
                                    }
                                    else -> {}
                                }
                            }
                        } else {
                            val cur = homeAux.focusedCell
                            if (cur == null) {
                                val firstAppOnPage = initialHomeIcon(homeItems, curPage)
                                val rightmostBottomDockItem = if (dockEnabled && dockPos == DockPosition.BOTTOM)
                                    initialBottomDockSlot(dockItems.keys, dockSlotCount) else null
                                if (rightmostBottomDockItem != null) {
                                    focusedDockSlot = rightmostBottomDockItem
                                } else if (firstAppOnPage != null) {
                                    homeAux.focusedCell = firstAppOnPage.col to firstAppOnPage.row
                                } else if (dockEnabled) {
                                    val firstDockApp = (0 until dockSlotCount).firstOrNull { dockItems[it] != null }
                                    focusedDockSlot = firstDockApp ?: 0
                                } else {
                                    homeAux.focusedCell = normalizeCell(maxCol, maxRow)
                                }
                            } else {
                                val (c, r) = cur
                                val curWidget = widgetAt(c, r)
                                val leftEdge = curWidget?.col ?: c
                                val rightEdge = if (curWidget != null) curWidget.col + curWidget.colSpan - 1 else c
                                val topEdge = curWidget?.row ?: r
                                val bottomEdge = if (curWidget != null) curWidget.row + curWidget.rowSpan - 1 else r
                                when (action) {
                                    GamepadAction.DPAD_LEFT -> {
                                        if (leftEdge == 0 && dockEnabled && dockPos == DockPosition.LEFT) {
                                            homeAux.focusedCell = null
                                            focusedDockSlot = dockGeometry.slotForRow(topEdge, bottomEdge - topEdge + 1)
                                        } else if (leftEdge > 0) {
                                            homeAux.focusedCell = normalizeCell(leftEdge - 1, r)
                                        }
                                    }
                                    GamepadAction.DPAD_RIGHT -> {
                                        if (rightEdge >= maxCol && dockEnabled && dockPos == DockPosition.RIGHT) {
                                            homeAux.focusedCell = null
                                            focusedDockSlot = dockGeometry.slotForRow(topEdge, bottomEdge - topEdge + 1)
                                        } else if (rightEdge < maxCol) {
                                            homeAux.focusedCell = normalizeCell(rightEdge + 1, r)
                                        }
                                    }
                                    GamepadAction.DPAD_UP -> {
                                        if (topEdge == 0 && dockEnabled && dockPos == DockPosition.TOP) {
                                            homeAux.focusedCell = null
                                            focusedDockSlot = dockGeometry.slotForColumn(leftEdge, rightEdge - leftEdge + 1)
                                        } else if (topEdge > 0) {
                                            homeAux.focusedCell = normalizeCell(c, topEdge - 1)
                                        }
                                    }
                                    GamepadAction.DPAD_DOWN -> {
                                        if (bottomEdge >= maxRow && dockEnabled && dockPos == DockPosition.BOTTOM) {
                                            homeAux.focusedCell = null
                                            focusedDockSlot = dockGeometry.slotForColumn(leftEdge, rightEdge - leftEdge + 1)
                                        } else if (bottomEdge < maxRow) {
                                            homeAux.focusedCell = normalizeCell(c, bottomEdge + 1)
                                        }
                                    }
                                    else -> {}
                                }
                            }
                        }
                        true
                    }
                    GamepadAction.ACTIVATE_PRIMARY -> {
                        val slot = focusedDockSlot
                        if (slot != null) {
                            activateDockSlot(slot)
                        } else if (!isOnToolsPage) {
                            val cell = homeAux.focusedCell ?: (0 to 0)
                            val page = currentGridPage
                            val item = homeItems.firstOrNull { item ->
                                item.page == page &&
                                    cell.first in item.col until (item.col + item.colSpan) &&
                                    cell.second in item.row until (item.row + item.rowSpan)
                            }
                            when (item) {
                                is HomeItem.Shortcut -> {
                                    val pId = item.pinnedShortcutId
                                    if (pId != null) {
                                        onLaunchPinnedShortcut(item.packageName, pId, false)
                                    } else {
                                        appsByComponent["${item.packageName}/${item.activityName}"]?.let { onLaunchApp(it) }
                                    }
                                }
                                is HomeItem.Folder -> {
                                    homeAux.focusedFolderIndex = 0
                                    homeAux.openFolderId = item.id
                                    com.pocketlauncher.audio.SoundEffectManager.playMenuOpen()
                                }
                                is HomeItem.AppPair -> {
                                    val tApp = appsByComponent[item.topComponentKey]
                                    val bApp = appsByComponent[item.bottomComponentKey]
                                    if (tApp != null && bApp != null) onLaunchAppPair(tApp, bApp)
                                    else {
                                        tApp?.let { onLaunchPairApp(it, true) }
                                        bApp?.let { onLaunchPairApp(it, false) }
                                        Toast.makeText(context, context.getString(R.string.app_pair_missing_message), Toast.LENGTH_LONG).show()
                                    }
                                }
                                is HomeItem.Widget -> Unit
                                is HomeItem.GameShortcut -> {
                                    val g = com.pocketlauncher.data.games.GameLibraryRepository.state.value.games.firstOrNull { it.id == item.gameId }
                                    com.pocketlauncher.ui.games.launchPocketHubGameFromHome(context, g, homeScreenKey, coroutineScope)
                                }
                                is HomeItem.GameSystemFolder -> homeAux.openGameSystemFolderId = item.id
                                is HomeItem.HubWidget -> onOpenPocketHub()
                                null -> {
                                    enterHomeEdit(page, cell.first, cell.second)
                                    com.pocketlauncher.audio.SoundEffectManager.playMenuOpen()
                                }
                            }
                        }
                        true
                    }
                    GamepadAction.ACTIVATE_OPPOSITE -> {
                        if (isDualScreenActive) {
                            val slot = focusedDockSlot
                            if (slot != null) {
                                val app = dockItems[slot]?.let { appsByComponent[it.componentKey] }
                                if (app != null) {
                                    if (hapticEnabled) {
                                        view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                                    }
                                    onLaunchOppositeScreen(app)
                                }
                            } else if (!isOnToolsPage) {
                                val cell = homeAux.focusedCell ?: (0 to 0)
                                val page = currentGridPage
                                val item = homeItems.firstOrNull { item ->
                                    item.page == page &&
                                        cell.first in item.col until (item.col + item.colSpan) &&
                                        cell.second in item.row until (item.row + item.rowSpan)
                                }
                                if (item is HomeItem.Shortcut) {
                                    val pId = item.pinnedShortcutId
                                    if (pId != null) {
                                        if (hapticEnabled) {
                                            view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                                        }
                                        onLaunchPinnedShortcut(item.packageName, pId, true)
                                    } else {
                                        appsByComponent["${item.packageName}/${item.activityName}"]?.let { app ->
                                            if (hapticEnabled) {
                                                view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                                            }
                                            onLaunchOppositeScreen(app)
                                        }
                                    }
                                }
                            }
                        }
                        true
                    }
                    GamepadAction.CONTEXT_MENU -> {
                        val slot = focusedDockSlot
                        if (slot != null) {
                            if (dockItems[slot] != null) {
                                homeAux.dockMenuSlot = slot
                            } else {
                                homeAux.dockPickerSlot = slot
                            }
                        } else if (!isOnToolsPage) {
                            val cell = homeAux.focusedCell ?: return@run true
                            val page = currentGridPage
                            val item = homeItems.firstOrNull { item ->
                                item.page == page &&
                                    cell.first in item.col until (item.col + item.colSpan) &&
                                    cell.second in item.row until (item.row + item.rowSpan)
                            }
                            when (item) {
                                is HomeItem.Shortcut -> homeAux.shortcutMenuTargetId = item.id
                                is HomeItem.Folder -> homeAux.folderMenuTargetId = item.id
                                is HomeItem.Widget -> homeAux.widgetMenuTargetId = item.id
                                is HomeItem.AppPair -> homeAux.appPairMenuTargetId = item.id
                                is HomeItem.GameShortcut -> {
                                    homeAux.gameShortcutMenuTargetId = item.id
                                    if (!screenSettings.lockLayout) homeAux.resizingWidgetId = item.id
                                }
                                is HomeItem.GameSystemFolder -> {
                                    homeAux.gameSystemFolderMenuTargetId = item.id
                                    if (!screenSettings.lockLayout) homeAux.resizingWidgetId = item.id
                                }
                                is HomeItem.HubWidget -> {
                                    homeAux.hubWidgetMenuTargetId = item.id
                                    if (!screenSettings.lockLayout) homeAux.resizingWidgetId = item.id
                                }
                                null -> enterHomeEdit(page, cell.first, cell.second)
                            }
                            com.pocketlauncher.audio.SoundEffectManager.playMenuOpen()
                        }
                        true
                    }
                    GamepadAction.TOGGLE_EDIT_MODE -> {
                        if (screenSettings.lockLayout) {
                            val now = android.os.SystemClock.uptimeMillis()
                            if (now - lastLockedSelectMs < 2500L) {
                                lastLockedSelectMs = 0L
                                confirmUnlockLayoutDialog = true
                            } else {
                                lastLockedSelectMs = now
                                Toast.makeText(
                                    context,
                                    context.getString(R.string.layout_locked_toast),
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        } else {
                            if (homeAux.isEditingUi) {
                                dismissHomeEdit()
                            } else if (!isOnToolsPage) {
                                val cell = homeAux.focusedCell ?: (0 to 0)
                                enterHomeEdit(currentGridPage, cell.first, cell.second)
                            }
                        }
                        true
                    }
                    else -> false
                }
            }
        }
        }
        if (!homeAux.isEditingUi) gamepadDispatcher.hints = homeGamepadHints(
            homeItems, currentGridPage, homeAux.focusedCell, focusedDockSlot, dockItems, homeAux.openFolderId,
            homeAux.resizingWidgetId != null, isDualScreenActive,
            homeAux.shortcutMenuTargetId != null || homeAux.folderMenuTargetId != null || homeAux.widgetMenuTargetId != null ||
                homeAux.appPairMenuTargetId != null || appPairCreateTarget != null || AppPairEditState.get(homeScreenKey) != null ||
                confirmUnlockLayoutDialog || homeAux.dockMenuSlot != null || homeAux.emptyCellMenuTarget != null || homeAux.dockPickerSlot != null ||
                homeAux.confirmDeleteFolder != null || homeAux.confirmDeletePage != null
        )
        handled
    }

    androidx.compose.runtime.SideEffect {
        onEditPageVisibilityChange(homeAux.isEditingUi)
        gamepadDispatcher?.rightStickReservedForHome = homeAux.isEditingUi && homeAux.emptyCellMenuTarget != null && homeAux.confirmDeletePage == null
        if (homeAux.isEditingUi) gamepadDispatcher?.hints = buildList {
            add(com.pocketlauncher.input.GamepadHint(GamepadAction.ACTIVATE_PRIMARY, if (editMove.active) R.string.edit_move_confirm else R.string.gamepad_hint_select))
            add(com.pocketlauncher.input.GamepadHint(GamepadAction.BACK, if (editMove.active) R.string.edit_move_cancel else R.string.gamepad_hint_back))
            if (!editMove.active) add(com.pocketlauncher.input.GamepadHint(GamepadAction.CONTEXT_MENU, R.string.edit_move_begin))
            if (isDualScreenActive && editMove.active) add(com.pocketlauncher.input.GamepadHint(GamepadAction.ACTIVATE_OPPOSITE, R.string.edit_move_opposite))
            if (pagerState.currentPage > 0) add(com.pocketlauncher.input.GamepadHint(GamepadAction.PREV_PAGE, R.string.gamepad_hint_previous_page))
            if (currentGridPage < pageCount - 1) add(com.pocketlauncher.input.GamepadHint(GamepadAction.NEXT_PAGE, R.string.gamepad_hint_next_page))
        }
    }

    val isAnyDragging = homeAux.draggingHomeItem != null ||
        editMove.active ||
        homeAux.folderDragOut != null ||
        homeDrag.dockDraggedApp != null ||
        externalDraggedWidget != null ||
        externalDraggedApp != null

    val contextBlurRadius by animateFloatAsState(
        targetValue = if (isContextBlurActive && !isAnyDragging) 10f else 0f,
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "homeContextBlur"
    )
    val oppositeZoneAlpha by animateFloatAsState(
        targetValue = if (homeDrag.oppositeDropDirection != 0) 0.62f else 0.32f,
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "oppositeDropZoneAlpha"
    )

    LaunchedEffect(homeDrag.oppositeDropDirection, editMove.active) {
        if (!editMove.active || !isDualScreenActive || homeDrag.oppositeDropDirection == 0) return@LaunchedEffect
        delay(EDGE_PAGE_SWITCH_DELAY_MS)
        val target = LauncherSettings.prefs.value.forScreen(!isSecondaryScreen)
        if (HomeGridRepository.moveGroupToOppositeScreen(context, homeScreenKey,
            if (isSecondaryScreen) "primary" else "secondary", editMove.ids,
            GridConfig(target.gridColumns, target.gridRows))) {
            editMove.cancel()
            homeAux.selectedItemIds = emptySet()
            homeDrag.edgeDirection = 0
        } else Toast.makeText(context, R.string.screens_full_message, Toast.LENGTH_SHORT).show()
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
        delay(EDGE_PAGE_SWITCH_DELAY_MS)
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
            kotlinx.coroutines.withContext(kotlinx.coroutines.NonCancellable) {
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

    // Edge-drag page creation & auto-scroll (triggers once per edge hold)
    LaunchedEffect(homeDrag.edgeDirection, isAnyDragging) {
        if (!isAnyDragging || homeDrag.edgeDirection == 0) {
            homeDrag.hasTriggeredEdgeForHold = false
            return@LaunchedEffect
        }
        if (homeDrag.hasTriggeredEdgeForHold) return@LaunchedEffect

        delay(EDGE_PAGE_SWITCH_DELAY_MS)
        if (!isAnyDragging || homeDrag.edgeDirection == 0) return@LaunchedEffect

        val current = currentGridPage
        if (homeDrag.edgeDirection > 0 && current < HomeGridRepository.MAX_PAGES - 1) {
            homeDrag.hasTriggeredEdgeForHold = true
            val nextPage = current + 1
            if (nextPage >= latestPageCount) {
                onAddPage()
                snapshotFlow { latestPageCount }.first { it > nextPage }
            }
            if (hapticEnabled) {
                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
            }
            coroutineScope.launch {
                pagerState.animateScrollToPage(nextPage + toolsPageOffset)
            }
        } else if (homeDrag.edgeDirection < 0 && current > 0) {
            homeDrag.hasTriggeredEdgeForHold = true
            if (hapticEnabled) {
                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
            }
            coroutineScope.launch {
                pagerState.animateScrollToPage(current - 1 + toolsPageOffset)
            }
        }
    }

    val swipeUpThresholdPx = with(density) { 48.dp.toPx() }
    val isFolderVisuallyOpen = homeAux.openFolderId != null && homeAux.folderDragOut == null

    LaunchedEffect(isFolderVisuallyOpen) {
        onFolderOpenChange(isFolderVisuallyOpen)
    }

    val edgeThresholdPx = maxOf(with(density) { 32.dp.toPx() }, homeGeometry.rootWidthPx * 0.045f)

    fun computeEdgeDirection(fingerInRootX: Float, thresholdPx: Float = edgeThresholdPx): Int {
        if (homeGeometry.rootWidthPx <= 1f) return 0
        val relX = fingerInRootX - homeGeometry.rootOriginX
        return when {
            relX < thresholdPx -> -1
            relX > homeGeometry.rootWidthPx - thresholdPx -> 1
            else -> 0
        }
    }

    fun computeOppositeDropDirection(fingerInRootY: Float): Int {
        if (homeGeometry.rootHeightPx <= 1f || !isDualScreenActive || isPreviewMode || homeDrag.crossScreenDropCompleted) return 0
        val relY = fingerInRootY - homeGeometry.rootOriginY
        val zoneHeightPx = (homeGeometry.cellHeightPx / 2f).coerceAtLeast(edgeThresholdPx)
        return if (isSecondaryScreen) {
            if (relY <= zoneHeightPx) -1 else 0
        } else {
            if (relY >= homeGeometry.rootHeightPx - zoneHeightPx) 1 else 0
        }
    }

    fun updateHoverFolderDrag(finger: Offset) {
        val folderId = homeDrag.hoverOpenedFolderId ?: return
        homeDrag.hoverFolderFinger = finger
        val bounds = homeDrag.hoverFolderBounds
        if (bounds == androidx.compose.ui.geometry.Rect.Zero) return
        val margin = with(density) { 12.dp.toPx() }
        if (bounds.contains(finger)) homeDrag.hoverFolderEntered = true
        val folder = homeItems.filterIsInstance<HomeItem.Folder>().firstOrNull { it.id == folderId } ?: return
        val source = androidx.compose.ui.geometry.Rect(
            left = homeDrag.gridOriginInRoot.x + folder.col * homeGeometry.cellWidthPx,
            top = homeDrag.gridOriginInRoot.y + folder.row * homeGeometry.cellHeightPx,
            right = homeDrag.gridOriginInRoot.x + (folder.col + 1) * homeGeometry.cellWidthPx,
            bottom = homeDrag.gridOriginInRoot.y + (folder.row + 1) * homeGeometry.cellHeightPx
        )
        val allowed = if (homeDrag.hoverFolderEntered) bounds.inflate(margin) else androidx.compose.ui.geometry.Rect(
            minOf(bounds.left, source.left), minOf(bounds.top, source.top),
            maxOf(bounds.right, source.right), maxOf(bounds.bottom, source.bottom)
        ).inflate(margin)
        if (!allowed.contains(finger)) {
            homeDrag.hoverOpenedFolderId = null
            homeDrag.hoverFolderInsertIndex = null
            homeDrag.hoverFolderBounds = androidx.compose.ui.geometry.Rect.Zero
            homeAux.openFolderId = homeAux.folderDragOut?.folderId
            return
        }
        val columns = if (LauncherSettings.prefs.value.deviceType == com.pocketlauncher.data.DeviceType.PHONE) 3 else 4
        val local = finger - homeDrag.hoverFolderGridOrigin
        val col = (local.x / with(density) { 78.dp.toPx() }).toInt().coerceIn(0, columns - 1)
        val row = (local.y / with(density) { 86.dp.toPx() }).toInt().coerceAtLeast(0)
        val folderPage = FolderPageUi.get(folderId)
        homeDrag.hoverFolderInsertIndex = (folderPage * 12 + row * columns + col).coerceIn(0, folder.items.size)
    }


    // Track external widget drag from WidgetPickerSheet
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
                if (hapticEnabled) {
                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                }
            }
            onExternalWidgetTargetChange(Triple(currentGridPage, nextCell.first, nextCell.second))
            homeDrag.edgeDirection = computeEdgeDirection(rootPos.x)
        } else if (ext == null && externalDraggedApp == null && homeAux.draggingHomeItem == null && homeAux.folderDragOut == null) {
            homeAux.hoveredCell = null
            homeDrag.edgeDirection = 0
            onExternalWidgetTargetChange(null)
        }
    }

    // Track external app drag from AppDrawerScreen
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
                if (hapticEnabled) {
                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                }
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

    Box(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent(androidx.compose.ui.input.pointer.PointerEventPass.Initial)
                        if (event.changes.any { it.pressed }) {
                            homeAux.focusedCell = null
                            focusedDockSlot = null
                            homeAux.focusHintVisible = false
                        }
                    }
                }
            }
            .pointerInput(screenSettings.dockEnabled, homeDrag.dockBounds, homeDrag.dockSlotBounds, isAnyDragging, homeAux.openFolderId, homeAux.resizingWidgetId) {
                if (!screenSettings.dockEnabled || isAnyDragging || homeAux.openFolderId != null || homeAux.resizingWidgetId != null) return@pointerInput
                awaitEachGesture {
                    if (latestIsOnSpecialPage) { awaitFirstDown(requireUnconsumed = false); return@awaitEachGesture }
                    val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    val rootPoint = down.position + Offset(homeGeometry.rootOriginX, homeGeometry.rootOriginY)
                    val inDockBand = when ((if (screenSettings.dockStyle == com.pocketlauncher.data.DockStyle.PHONE) DockPosition.BOTTOM else screenSettings.dockPosition)) {
                        DockPosition.BOTTOM -> rootPoint.y >= homeDrag.gridOriginInRoot.y + homeGeometry.gridHeightPx
                        DockPosition.TOP -> rootPoint.y < homeDrag.gridOriginInRoot.y
                        DockPosition.LEFT -> rootPoint.x < homeDrag.gridOriginInRoot.x
                        DockPosition.RIGHT -> rootPoint.x >= homeDrag.gridOriginInRoot.x + homeGeometry.gridWidthPx
                    }
                    val onSlot = homeDrag.dockSlotBounds.values.any { it.contains(rootPoint) }
                    if (!inDockBand || onSlot) return@awaitEachGesture
                    var displacement = Offset.Zero
                    var recognized = false
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) {
                            if (recognized && -displacement.y > swipeUpThresholdPx) {
                                change.consume()
                                openDrawerClearingFocus()
                            }
                            break
                        }
                        displacement += change.positionChange()
                        if (!recognized && -displacement.y > viewConfiguration.touchSlop && -displacement.y > abs(displacement.x) * 1.25f) recognized = true
                        if (recognized) change.consume()
                    }
                }
            }
            .onGloballyPositioned { coords ->
                homeGeometry.rootOriginX = coords.positionInRoot().x
                homeGeometry.rootOriginY = coords.positionInRoot().y
                homeGeometry.rootWidthPx = coords.size.width.toFloat()
                homeGeometry.rootHeightPx = coords.size.height.toFloat()
            }
    ) {
        val folderBackgroundBlur by animateDpAsState(
            targetValue = if (isFolderVisuallyOpen && homeDrag.hoverOpenedFolderId == null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) 6.dp else 0.dp,
            animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
            label = "folderBackgroundBlur"
        )
        val editModeScale by animateFloatAsState(
            targetValue = if (homeAux.emptyCellMenuTarget != null) 0.78f else 1f,
            animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
            label = "home_edit_scale"
        )
        val editReservedWidthDp by animateDpAsState(
            targetValue = if (homeAux.isEditingUi) 60.dp else 0.dp,
            animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
            label = "home_edit_reserved_width"
        )
        val contentModifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                val reservedWidth = editReservedWidthDp.toPx()
                val availableScale = if (size.width > 0f) ((size.width - reservedWidth) / size.width).coerceIn(0f, 1f) else 1f
                val effectiveScale = minOf(editModeScale, availableScale)
                scaleX = effectiveScale
                scaleY = effectiveScale
                translationX = -reservedWidth / 2f
                translationY = -(1f - editModeScale) * size.height * 0.35f
            }
            .blur(folderBackgroundBlur)

        val dockBlock: @Composable (isVertical: Boolean) -> Unit = { isVertical ->
            Box(
                modifier = Modifier.blur(if (homeAux.dockMenuSlot == null && homeAux.preferredDockSlot == null) contextBlurRadius.dp else 0.dp)
            ) {
                PixelDock(
                dockItems = dockItemsForDisplay,
                baseDockItems = dockItems,
                appsByComponent = appsByComponent,
                slotCount = screenSettings.dockIconCount,
                dockIconSizeDp = if (screenSettings.dockStyle == com.pocketlauncher.data.DockStyle.PHONE && screenSettings.dockIconSizeMatchesHome) screenSettings.iconSizeDp else screenSettings.dockIconSizeDp,
                dockBackgroundAlpha = screenSettings.dockBackgroundAlpha,
                isVertical = isVertical,
                phoneStyle = screenSettings.dockStyle == com.pocketlauncher.data.DockStyle.PHONE,
                iconPackPackage = screenSettings.iconPackPackage,
                iconShape = screenSettings.iconShape,
                materialBgColor = materialBgColor,
                packVersion = packVersion,
                isSecondaryScreen = isSecondaryScreen,
                hasSecondaryDisplay = isDualScreenActive,
                iconSwipeGesturesEnabled = iconSwipeGesturesEnabled,
                hapticEnabled = hapticEnabled,
                dockMenuSlot = homeAux.dockMenuSlot,
                blurExemptSlot = homeAux.dockMenuSlot ?: homeAux.preferredDockSlot,
                dockDragSourceSlot = homeDrag.dockDragSourceSlot,
                dockDragEscaped = homeDrag.dockDragEscaped,
                dockDropTargetSlot = homeDrag.dockDropTargetSlot,
                homeShortcutDragActive = homeAux.draggingHomeItem is HomeItem.Shortcut,
                dockDraggedApp = homeDrag.dockDraggedApp,
                dockDraggedRootPosition = homeDrag.dockDraggedRootPosition,
                focusedDockSlot = if (homeAux.focusHintVisible) focusedDockSlot else null,
                lockLayout = screenSettings.lockLayout,
                preferredScreenByPackage = preferredScreenByPackage,
                onChangePreferredScreen = { app, slot -> homeAux.preferredDockSlot = slot; onChangePreferredScreen(app) },
                onSlotTap = { slot, _ ->
                    activateDockSlot(slot)
                },
                onSlotLongPress = { slot, app ->
                    if (hapticEnabled) {
                        view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                    }
                    val special = com.pocketlauncher.data.DockSpecialRef.isSpecial(dockItems[slot])
                    if (app != null || special) {
                        homeAux.dockMenuSlot = slot
                    } else if (!screenSettings.lockLayout) {
                        homeAux.dockPickerSlot = slot
                    }
                },
                onDockSlotBounds = { slot, bounds -> homeDrag.dockSlotBounds = homeDrag.dockSlotBounds + (slot to bounds) },
                onDockBounds = { homeDrag.dockBounds = it },
                onDockDragStart = { slot, app, rootPosition ->
                    if (app != null && !screenSettings.lockLayout) {
                        homeAux.dockMenuSlot = null
                        homeDrag.dockDragSourceSlot = slot
                        homeDrag.dockDraggedApp = app
                        homeDrag.dockDraggedRootPosition = rootPosition
                        val bounds = homeDrag.dockSlotBounds[slot]
                        val touchWithinSlot = bounds?.let { rootPosition - it.topLeft } ?: Offset.Zero
                        homeDrag.dockDragGrabOffset = Offset(
                            x = homeGeometry.cellWidthPx / 2f - touchWithinSlot.x,
                            y = homeGeometry.cellHeightPx / 2f - touchWithinSlot.y
                        )
                        homeDrag.dragFingerOffsetInGrid = rootPosition - homeDrag.gridOriginInRoot + homeDrag.dockDragGrabOffset
                        homeDrag.dockDragEscaped = false
                        homeDrag.dockDropTargetSlot = slot
                        homeAux.hoveredCell = null
                    }
                },
                onDockDragMove = { rootPosition ->
                    homeDrag.dockDraggedRootPosition = rootPosition
                    val resistancePx = with(density) { 18.dp.toPx() }
                    if (!homeDrag.dockDragEscaped && (
                        rootPosition.x < homeDrag.dockBounds.left - resistancePx ||
                            rootPosition.x > homeDrag.dockBounds.right + resistancePx ||
                            rootPosition.y < homeDrag.dockBounds.top - resistancePx ||
                            rootPosition.y > homeDrag.dockBounds.bottom + resistancePx
                        )
                    ) homeDrag.dockDragEscaped = true
                    val inGrid = rootPosition - homeDrag.gridOriginInRoot
                    homeDrag.dragFingerOffsetInGrid = inGrid + homeDrag.dockDragGrabOffset
                    val insideGrid = inGrid.x >= 0f && inGrid.x < homeGeometry.gridWidthPx && inGrid.y >= 0f && inGrid.y < homeGeometry.gridHeightPx
                    homeAux.hoveredCell = if (homeDrag.dockDragEscaped && insideGrid) {
                        (inGrid.x / homeGeometry.cellWidthPx).toInt().coerceIn(0, gridConfig.columns - 1) to
                            (inGrid.y / homeGeometry.cellHeightPx).toInt().coerceIn(0, gridConfig.rows - 1)
                    } else null
                    homeDrag.dockDropTargetSlot = homeDrag.dockSlotBounds.entries.firstOrNull { it.value.contains(rootPosition) }?.key
                },
                onDockDragEnd = {
                    val app = homeDrag.dockDraggedApp
                    val sourceSlot = homeDrag.dockDragSourceSlot
                    val targetDockSlot = homeDrag.dockDropTargetSlot
                    if (app != null && sourceSlot != null) {
                        clearContextPopups()
                        if (!homeDrag.dockDragEscaped && targetDockSlot != null) {
                            if (targetDockSlot != sourceSlot) {
                                onReorderDockItems(sourceSlot, targetDockSlot, screenSettings.dockIconCount)
                            }
                        } else if (homeDrag.dockDragEscaped) {
                            val target = homeAux.hoveredCell
                            if (target != null) {
                                if (onDropAppAt(app, currentGridPage, target.first, target.second)) {
                                    onRemoveDockItem(sourceSlot)
                                }
                            }
                        }
                    }
                    homeDrag.dockDragSourceSlot = null
                    homeDrag.dockDraggedApp = null
                    homeDrag.dockDragEscaped = false
                    homeDrag.dockDropTargetSlot = null
                },
                onDismissDockMenu = { homeAux.dockMenuSlot = null },
                onOpenOpposite = { app -> onLaunchOppositeScreen(app) },
                onLaunchNativeShortcut = { pkg, shortcutId ->
                    onLaunchPinnedShortcut(pkg, shortcutId, false)
                },
                onUninstallApp = onUninstallApp,
                onRemoveDockSlot = { slot -> onRemoveDockItem(slot) }
                )
            }
        }

        val gridContent: @Composable (Modifier) -> Unit = { gridMod ->
            Box(modifier = gridMod) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Transparent)
                    .pointerInput(homeAux.isEditingUi) {
                        if (!homeAux.isEditingUi) return@pointerInput
                        var travel = Offset.Zero
                        detectDragGestures(
                            onDragStart = { position ->
                                val col = ((position.x - 8.dp.toPx()) / homeGeometry.cellWidthPx).toInt()
                                val row = ((position.y - 8.dp.toPx()) / homeGeometry.cellHeightPx).toInt()
                                val anchor = latestHomeItems.firstOrNull { it.page == currentGridPage && col in it.col until it.col + it.colSpan && row in it.row until it.row + it.rowSpan }
                                if (anchor != null) { editMove.begin(latestHomeItems, latestEditSelection, anchor); homeAux.selectedItemIds = editMove.ids }
                                travel = Offset.Zero
                            },
                            onDrag = { change, amount ->
                                if (editMove.active) {
                                    change.consume()
                                    travel += amount
                                    editMove.delta = (travel.x / homeGeometry.cellWidthPx).roundToInt() to (travel.y / homeGeometry.cellHeightPx).roundToInt()
                                    val finger = homeDrag.gridOriginInRoot + change.position
                                    homeDrag.edgeDirection = computeEdgeDirection(finger.x)
                                    homeDrag.oppositeDropDirection = computeOppositeDropDirection(finger.y)
                                }
                            },
                            onDragEnd = {
                                if (editMove.active) HomeGridRepository.moveItemsTogether(context, homeScreenKey, editMove.ids, editMove.page, editMove.delta.first, editMove.delta.second, gridConfig)
                                editMove.cancel()
                                homeDrag.edgeDirection = 0
                                homeDrag.oppositeDropDirection = 0
                            },
                            onDragCancel = { editMove.cancel(); homeDrag.edgeDirection = 0; homeDrag.oppositeDropDirection = 0 }
                        )
                    }
                    .onGloballyPositioned { coords ->
                        rawGridOriginInRoot = coords.positionInRoot()
                    }
                    .pointerInput(swipeDownOneFinger, swipeDownTwoFingers, isAnyDragging, homeAux.openFolderId, homeItems, currentGridPage, homeAux.resizingWidgetId) {
                        if (isAnyDragging || homeAux.openFolderId != null || homeAux.resizingWidgetId != null ||
                            (swipeDownOneFinger == com.pocketlauncher.data.SwipeDownAction.NONE && swipeDownTwoFingers == com.pocketlauncher.data.SwipeDownAction.NONE)
                        ) return@pointerInput
                        awaitEachGesture {
                            if (latestIsOnSpecialPage) { awaitFirstDown(requireUnconsumed = false); return@awaitEachGesture }
                            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                            val col = (down.position.x / homeGeometry.cellWidthPx.coerceAtLeast(1f)).toInt()
                            val row = (down.position.y / homeGeometry.cellHeightPx.coerceAtLeast(1f)).toInt()
                            val occupied = homeItems.any { it.page == currentGridPage && col in it.col until it.col + it.colSpan && row in it.row until it.row + it.rowSpan }
                            var maxPointers = 1
                            var deltaY = 0f
                            var deltaX = 0f
                            var recognized = false
                            while (true) {
                                val event = awaitPointerEvent(PointerEventPass.Initial)
                                maxPointers = maxOf(maxPointers, event.changes.count { it.pressed })
                                val change = event.changes.firstOrNull { it.id == down.id }
                                if (change != null && change.pressed) {
                                    val movement = change.positionChange()
                                    deltaX += movement.x
                                    deltaY += movement.y
                                    val configuredAction = if (maxPointers == 2) swipeDownTwoFingers else swipeDownOneFinger
                                    if (!occupied && configuredAction != com.pocketlauncher.data.SwipeDownAction.NONE && deltaY > swipeUpThresholdPx && deltaY > abs(deltaX) * 1.25f) recognized = true
                                    if (recognized) event.changes.forEach { it.consume() }
                                }
                                if (event.changes.none { it.pressed }) {
                                    if (recognized) event.changes.forEach { it.consume() }
                                    if (recognized && maxPointers <= 2) {
                                        when (if (maxPointers == 2) swipeDownTwoFingers else swipeDownOneFinger) {
                                            com.pocketlauncher.data.SwipeDownAction.NOTIFICATIONS,
                                            com.pocketlauncher.data.SwipeDownAction.QUICK_SETTINGS -> {
                                                val quick = (if (maxPointers == 2) swipeDownTwoFingers else swipeDownOneFinger) == com.pocketlauncher.data.SwipeDownAction.QUICK_SETTINGS
                                                if (!com.pocketlauncher.service.SecondaryHomeAccessibilityService.openSystemPanel(quick)) {
                                                    Toast.makeText(context, context.getString(R.string.gesture_accessibility_required), Toast.LENGTH_SHORT).show()
                                                }
                                            }
                                            com.pocketlauncher.data.SwipeDownAction.APP_DRAWER -> openDrawerClearingFocus()
                                            com.pocketlauncher.data.SwipeDownAction.LAUNCHER_SETTINGS -> openSettingsClearingFocus()
                                            com.pocketlauncher.data.SwipeDownAction.POCKET_HUB -> openPocketHubClearingFocus()
                                            com.pocketlauncher.data.SwipeDownAction.NONE -> Unit
                                        }
                                    }
                                    break
                                }
                            }
                        }
                    }
                    .pointerInput(!isAnyDragging && homeAux.openFolderId == null, homeAux.resizingWidgetId) {
                        if (isAnyDragging || homeAux.openFolderId != null || homeAux.resizingWidgetId != null) return@pointerInput
                        var totalUp = 0f
                        var triggered = false
                        detectVerticalDragGestures(
                            onDragStart = {
                                totalUp = 0f
                                triggered = false
                            },
                            onVerticalDrag = { _, dragAmount ->
                                if (latestIsOnSpecialPage) return@detectVerticalDragGestures
                                totalUp = (totalUp - dragAmount).coerceAtLeast(0f)
                                triggered = totalUp > swipeUpThresholdPx
                            },
                            onDragEnd = {
                                if (triggered) openDrawerClearingFocus()
                            },
                            onDragCancel = {
                                triggered = false
                            }
                        )
                    }
            ) {
                val gridPadBottom = if (pagerState.pageCount > 1) 12.dp else 8.dp
                val dockHorizontalDp = if (screenSettings.dockEnabled && (dockPosEffective == DockPosition.LEFT || dockPosEffective == DockPosition.RIGHT)) with(density) { dockWidthPx.toDp() } else 0.dp
                val dockVerticalDp = if (screenSettings.dockEnabled && (dockPosEffective == DockPosition.TOP || dockPosEffective == DockPosition.BOTTOM)) with(density) { dockHeightPx.toDp() } else 0.dp
                val gridWidthDp = (maxWidth - 16.dp - dockHorizontalDp).coerceAtLeast(1.dp)
                val gridHeightDp = (maxHeight - 8.dp - gridPadBottom - dockVerticalDp).coerceAtLeast(1.dp)
                val cellWidthDp = gridWidthDp / gridConfig.columns
                val cellHeightDp = gridHeightDp / gridConfig.rows
                // Reserve the label's scaled line height before sizing the icon. A dense grid
                // must not measure the icon so large that the label is clipped vertically.
                val labelHeight = with(density) { androidx.compose.ui.unit.TextUnit(16f, androidx.compose.ui.unit.TextUnitType.Sp).toDp() }
                val labelSpace = if (screenSettings.showIconLabels) labelHeight + 4.dp else 0.dp
                val fittedGridIconSize = minOf(
                    screenSettings.iconSizeDp.dp,
                    (cellHeightDp - labelSpace - 12.dp).coerceAtLeast(1.dp),
                    (cellWidthDp - 12.dp).coerceAtLeast(1.dp)
                )
                homeGeometry.gridWidthDpState = gridWidthDp
                homeGeometry.gridHeightDpState = gridHeightDp
                homeGeometry.cellWidthDpState = cellWidthDp
                homeGeometry.cellHeightDpState = cellHeightDp
                homeGeometry.gridWidthPx = with(density) { gridWidthDp.toPx() }
                homeGeometry.gridHeightPx = with(density) { gridHeightDp.toPx() }
                homeGeometry.cellWidthPx = with(density) { cellWidthDp.toPx() }
                homeGeometry.cellHeightPx = with(density) { cellHeightDp.toPx() }

        // Determine merge target when dragging a shortcut (or app from drawer) over another shortcut/folder
        val mergeTarget: HomeItem? = remember(
            homeAux.draggingHomeItem,
            homeAux.folderDragOut,
            externalDraggedApp,
            homeAux.hoveredCell,
            currentGridPage,
            homeItems
        ) {
            val activeId = when {
                homeAux.draggingHomeItem is HomeItem.Shortcut -> (homeAux.draggingHomeItem as HomeItem.Shortcut).id
                homeAux.folderDragOut != null -> ""
                externalDraggedApp != null -> ""
                else -> return@remember null
            }
            val cell = homeAux.hoveredCell ?: return@remember null
            HomeGridRepository.findMergeTargetAt(
                items = homeItems,
                movingItemId = activeId,
                page = currentGridPage,
                col = cell.first,
                row = cell.second
            )
        }
        LaunchedEffect(mergeTarget?.id, homeAux.draggingHomeItem?.id, homeAux.folderDragOut?.folderId, homeDrag.hoverOpenedFolderId) {
            val folder = mergeTarget as? HomeItem.Folder ?: return@LaunchedEffect
            if ((homeAux.draggingHomeItem !is HomeItem.Shortcut && homeAux.folderDragOut == null) || homeDrag.hoverOpenedFolderId != null) return@LaunchedEffect
            delay(1000)
            homeDrag.hoverFolderBounds = androidx.compose.ui.geometry.Rect.Zero
            homeDrag.hoverFolderEntered = false
            homeDrag.hoverOpenedFolderId = folder.id
            homeDrag.hoverFolderInsertIndex = folder.items.size
            homeDrag.hoverFolderFinger = homeDrag.gridOriginInRoot + homeDrag.dragFingerOffsetInGrid
            homeAux.openFolderId = folder.id
        }


        // Active dragged widget info (internal move OR external drag-out from WidgetPickerSheet)
        val activeDraggedWidgetInfo: Triple<String?, Int, Int>? = when {
            externalDraggedWidget != null -> Triple(
                null,
                externalDraggedWidget.colSpan.coerceAtMost(gridConfig.columns),
                externalDraggedWidget.rowSpan.coerceAtMost(gridConfig.rows)
            )
            homeAux.draggingHomeItem?.isResizableTile == true -> {
                val w = homeAux.draggingHomeItem!!
                Triple(
                    w.id,
                    w.colSpan.coerceAtMost(gridConfig.columns),
                    w.rowSpan.coerceAtMost(gridConfig.rows)
                )
            }
            else -> null
        }

        // Preview the same placements that will be committed when the item is dropped.
        val tempDisplacements: Map<String, Pair<Int, Int>>? = remember(
            activeDraggedWidgetInfo, homeAux.draggingHomeItem, homeAux.hoveredCell, currentGridPage, homeItems, gridConfig
        ) {
            val cell = homeAux.hoveredCell ?: return@remember null
            val widget = activeDraggedWidgetInfo
            if (widget != null) {
                HomeGridRepository.computeTemporaryDisplacement(homeItems, widget.first ?: "", currentGridPage, cell.first, cell.second, widget.second, widget.third, gridConfig)
            } else {
                val moving = homeAux.draggingHomeItem ?: return@remember null
                HomeGridRepository.displacedItemsForItem(homeItems, moving.id, currentGridPage, cell.first, cell.second, gridConfig)
            }
        }

        HomePagerSection(
            context = context,
            homeScreenKey = homeScreenKey,
            gridConfig = gridConfig,
            apps = apps,
            appsByComponent = appsByComponent,
            homeItems = homeItems,
            dockItems = dockItems,
            screenSettings = screenSettings,
            isSecondaryScreen = isSecondaryScreen,
            isDualScreenActive = isDualScreenActive,
            hasToolsPage = hasToolsPage,
            hasPocketHubPage = hasPocketHubPage,
            pocketHubContent = pocketHubContent,
            hideDockInBottomHub = hideDockInBottomHub,
            screenSwapEnabled = screenSwapEnabled,
            trackpadSensitivity = trackpadSensitivity,
            dockInsetPadding = dockInsetPadding,
            hapticEnabled = hapticEnabled,
            iconSwipeGesturesEnabled = iconSwipeGesturesEnabled,
            dockEnabled = screenSettings.dockEnabled,
            materialBgColor = materialBgColor,
            packVersion = packVersion,
            pageCount = pageCount,
            pagerState = pagerState,
            widgetHostManager = widgetHostManager,
            gamepadDispatcher = gamepadDispatcher,
            homeGeometry = homeGeometry,
            homeDrag = homeDrag,
            homeAux = homeAux,
            editMove = editMove,
            editBarFocus = homeAux.editBarFocus,
            isAnyDragging = isAnyDragging,
            mergeTarget = mergeTarget,
            activeDraggedWidgetInfo = activeDraggedWidgetInfo,
            tempDisplacements = tempDisplacements,
            preferredScreenByPackage = preferredScreenByPackage,
            incomingTransferOffsetY = incomingTransferOffsetY.value,
            screenTransferEvent = screenTransferEvent,
            fittedGridIconSize = fittedGridIconSize,
            cellWidthDp = cellWidthDp,
            cellHeightDp = cellHeightDp,
            contextBlurRadius = contextBlurRadius,
            focusedPopupItemId = focusedPopupItemId,
            coroutineScope = coroutineScope,
            view = view,
            density = density,
            clearContextPopups = { clearContextPopups() },
            dismissHomeEdit = { dismissHomeEdit() },
            enterHomeEdit = { p, c, r -> enterHomeEdit(p, c, r) },
            computeEdgeDirection = { x -> computeEdgeDirection(x) },
            computeOppositeDropDirection = { y -> computeOppositeDropDirection(y) },
            updateHoverFolderDrag = { f -> updateHoverFolderDrag(f) },
            onAddPage = onAddPage,
            onRemoveItem = onRemoveItem,
            onMoveItem = onMoveItem,
            onMoveWidgetWithDisplacement = onMoveWidgetWithDisplacement,
            onResizeWidget = onResizeWidget,
            onResizeWidgetBounds = onResizeWidgetBounds,
            onOpenPocketHub = onOpenPocketHub,
            onCreateFolder = onCreateFolder,
            onAddToFolder = onAddToFolder,
            onDropAppAt = onDropAppAt,
            onSetDockItem = onSetDockItem,
            onLaunchApp = onLaunchApp,
            onLaunchOppositeScreen = onLaunchOppositeScreen,
            onLaunchAppPair = onLaunchAppPair,
            onLaunchPairApp = onLaunchPairApp,
            onLaunchPinnedShortcut = onLaunchPinnedShortcut,
            onChangePreferredScreen = onChangePreferredScreen,
            onUninstallApp = onUninstallApp
        )

        HomeDragOverlays(
            context = context,
            appsByComponent = appsByComponent,
            screenSettings = screenSettings,
            materialBgColor = materialBgColor,
            packVersion = packVersion,
            widgetHostManager = widgetHostManager,
            homeGeometry = homeGeometry,
            homeDrag = homeDrag,
            draggingHomeItem = homeAux.draggingHomeItem,
            externalDraggedApp = externalDraggedApp,
            externalDraggedWidget = externalDraggedWidget,
            folderDragOut = homeAux.folderDragOut,
            mergeTarget = mergeTarget,
            hoveredCell = homeAux.hoveredCell,
            activeDraggedWidgetInfo = activeDraggedWidgetInfo,
            tempDisplacements = tempDisplacements,
            crossScreenExitOffsetY = crossScreenExitOffsetY.value,
            gridWidthDp = gridWidthDp,
            gridHeightDp = gridHeightDp,
            cellWidthDp = cellWidthDp,
            cellHeightDp = cellHeightDp
        )

            } // end BoxWithConstraints

        // Page indicator dots (always centered horizontally on screen, regardless of dock)
        if (pagerState.pageCount > 1) {
            HomePageIndicator(
                pageCount = pagerState.pageCount,
                currentPage = pagerState.currentPage,
                hasToolsPage = hasToolsPage,
                hasPocketHubPage = hasPocketHubPage,
                pocketHubLiveOnOtherScreen = pocketHubLiveOnOtherScreen,
                onSelectPage = { index -> coroutineScope.launch { pagerState.animateScrollToPage(index) } },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .offset {
                        val dockOffsetFactor = 1f - liveToolsFraction()
                        val bottomDockShiftY = if (screenSettings.dockEnabled && dockPosEffective == DockPosition.BOTTOM) {
                            -(dockHeightPx * dockOffsetFactor).roundToInt()
                        } else {
                            0
                        }
                        IntOffset(0, bottomDockShiftY)
                    }
                    .graphicsLayer {
                        alpha = (1f - livePocketHubFraction() * 1.4f).coerceIn(0f, 1f)
                    }
                    .padding(bottom = 2.dp + bottomLegendInset)
            )
        }
            } // end Box
        } // end gridContent

        Column(modifier = contentModifier) {
            if (screenSettings.consoleStatusBar) {
                com.pocketlauncher.ui.components.ConsoleStatusBar(
                    modifier = Modifier.blur(contextBlurRadius.dp)
                )
            }
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                gridContent(Modifier.fillMaxSize())
                if (screenSettings.dockEnabled) {
                    val dockAlign = when (dockPosEffective) {
                        DockPosition.BOTTOM -> Alignment.BottomCenter
                        DockPosition.TOP -> Alignment.TopCenter
                        DockPosition.LEFT -> Alignment.CenterStart
                        DockPosition.RIGHT -> Alignment.CenterEnd
                    }
                    Box(
                        modifier = Modifier
                            .align(dockAlign)
                            .then(
                                if (dockPosEffective == DockPosition.BOTTOM) {
                                    Modifier.padding(bottom = bottomLegendInset)
                                } else Modifier
                            )
                            .onSizeChanged { sz ->
                                dockWidthPx = sz.width
                                dockHeightPx = sz.height
                            }
                            .graphicsLayer {
                                val hideFrac = maxOf(liveToolsFraction(), livePocketHubFraction())
                                alpha = (1f - hideFrac).coerceIn(0f, 1f)
                                if (hideFrac > 0f) {
                                    when (dockPosEffective) {
                                        DockPosition.BOTTOM -> translationY = size.height * hideFrac
                                        DockPosition.TOP -> translationY = -size.height * hideFrac
                                        DockPosition.LEFT -> translationX = -size.width * hideFrac
                                        DockPosition.RIGHT -> translationX = size.width * hideFrac
                                    }
                                }
                            }
                    ) {
                        dockBlock(dockPosEffective == DockPosition.LEFT || dockPosEffective == DockPosition.RIGHT)
                    }
                }
            }
        }

        androidx.compose.animation.AnimatedVisibility(
            visible = homeAux.emptyCellMenuTarget != null,
            modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth(),
            enter = if (com.pocketlauncher.ui.theme.LocalAnimationsEnabled.current) androidx.compose.animation.fadeIn() + androidx.compose.animation.slideInVertically { it / 2 } else androidx.compose.animation.EnterTransition.None,
            exit = if (com.pocketlauncher.ui.theme.LocalAnimationsEnabled.current) androidx.compose.animation.fadeOut() + androidx.compose.animation.slideOutVertically { it / 2 } else androidx.compose.animation.ExitTransition.None
        ) {
            val target = homeAux.emptyCellMenuTarget
            val footerScroll = rememberEditFooterScroll(gamepadDispatcher?.rightStickX ?: 0f, homeAux.confirmDeletePage != null)
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 14.dp)
                    .horizontalFade(
                        footerScroll,
                        glowColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)
                    )
                    .horizontalScroll(footerScroll),
                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (!screenSettings.lockLayout && target != null) {
                    EditFooterButton(focused = homeAux.editBarFocus == 3, onClick = { dismissHomeEdit(); onRequestAddWidget(target.first, target.second, target.third) }) {
                        Icon(Icons.Rounded.Widgets, contentDescription = null); Spacer(Modifier.width(8.dp)); Text(stringResource(R.string.menu_add_widget))
                    }
                    EditFooterButton(focused = homeAux.editBarFocus == 4, onClick = { SmartFolderUi.open(homeScreenKey, target); dismissHomeEdit() }) {
                        Icon(Icons.Rounded.Folder, contentDescription = null); Spacer(Modifier.width(8.dp)); Text(stringResource(R.string.smart_folder_add))
                    }
                    if (isDualScreenActive) EditFooterButton(focused = homeAux.editBarFocus == 5, onClick = { dismissHomeEdit(); appPairCreateTarget = target }) {
                        Icon(Icons.Rounded.Apps, contentDescription = null); Spacer(Modifier.width(8.dp)); Text(stringResource(R.string.menu_add_app_pair))
                    }
                    val deleteScreenVisible = pageCount > 1 && currentGridPage in 1 until pageCount
                    androidx.compose.animation.AnimatedVisibility(
                        visible = deleteScreenVisible,
                        enter = if (com.pocketlauncher.ui.theme.LocalAnimationsEnabled.current) androidx.compose.animation.expandHorizontally(animationSpec = tween(260), expandFrom = Alignment.Start) + androidx.compose.animation.fadeIn(animationSpec = tween(160)) else androidx.compose.animation.EnterTransition.None,
                        exit = if (com.pocketlauncher.ui.theme.LocalAnimationsEnabled.current) androidx.compose.animation.shrinkHorizontally(animationSpec = tween(260), shrinkTowards = Alignment.Start) + androidx.compose.animation.fadeOut(animationSpec = tween(120)) else androidx.compose.animation.ExitTransition.None
                    ) {
                        EditFooterButton(focused = homeAux.editBarFocus == 6, onClick = {
                            if (homeItems.none { it.page == currentGridPage }) {
                                onRemovePage(currentGridPage)
                            } else {
                                homeAux.editBarFocus = -1; homeAux.confirmDeleteFocused = -1; homeAux.confirmDeletePage = currentGridPage
                            }
                        }) {
                            Icon(Icons.Rounded.DeleteSweep, contentDescription = null); Spacer(Modifier.width(8.dp)); Text(stringResource(R.string.menu_delete_screen))
                        }
                    }
                }
                EditFooterButton(focused = homeAux.editBarFocus == 7, onClick = { dismissHomeEdit(); openSettingsClearingFocus() }) {
                    Icon(Icons.Rounded.Settings, contentDescription = null); Spacer(Modifier.width(8.dp)); Text(stringResource(R.string.menu_app_settings))
                }
            }
        }

        HomeOpenFolderOverlay(
            context = context,
            homeScreenKey = homeScreenKey,
            gridConfig = gridConfig,
            appsByComponent = appsByComponent,
            homeItems = homeItems,
            latestHomeItems = latestHomeItems,
            screenSettings = screenSettings,
            isSecondaryScreen = isSecondaryScreen,
            isDualScreenActive = isDualScreenActive,
            hapticEnabled = hapticEnabled,
            materialBgColor = materialBgColor,
            packVersion = packVersion,
            pagerState = pagerState,
            gamepadDispatcher = gamepadDispatcher,
            homeGeometry = homeGeometry,
            homeDrag = homeDrag,
            homeAux = homeAux,
            isAnyDragging = isAnyDragging,
            preferredScreenByPackage = preferredScreenByPackage,
            view = view,
            density = density,
            clearContextPopups = { clearContextPopups() },
            computeEdgeDirection = { x -> computeEdgeDirection(x) },
            computeOppositeDropDirection = { y -> computeOppositeDropDirection(y) },
            updateHoverFolderDrag = { f -> updateHoverFolderDrag(f) },
            onRenameFolder = onRenameFolder,
            onExtractFromFolder = onExtractFromFolder,
            onLaunchApp = onLaunchApp,
            onLaunchOppositeScreen = onLaunchOppositeScreen,
            onLaunchPinnedShortcut = onLaunchPinnedShortcut,
            onChangePreferredScreen = onChangePreferredScreen,
            onUninstallApp = onUninstallApp,
            latestReorderFolderItem = { fId, from, to -> latestReorderFolderItem(fId, from, to) }
        )
        // UI Edit Mode bar (Group in folder / Delete / Done)
        AnimatedVisibility(
            visible = homeAux.isEditingUi,
            enter = slideInHorizontally(
                animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
                initialOffsetX = { it }
            ) + fadeIn(animationSpec = MaterialTheme.motionScheme.fastEffectsSpec()),
            exit = slideOutHorizontally(
                animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
                targetOffsetX = { it }
            ) + fadeOut(animationSpec = MaterialTheme.motionScheme.fastEffectsSpec()),
            modifier = Modifier.align(Alignment.CenterEnd).padding(end = 4.dp)
        ) {
            val selectedItems = homeItems.filter { it.id in homeAux.selectedItemIds }
            val hasUnsupportedFolderItem = selectedItems.any { (it !is HomeItem.Shortcut && it !is HomeItem.Folder) || (it is HomeItem.Folder && it.smartCategory != null) }
            val canGroupInFolder = selectedItems.size >= 2 && !hasUnsupportedFolderItem
            val canDelete = selectedItems.isNotEmpty()

            EditSelectionBar(
                focused = homeAux.editBarFocus,
                canGroup = canGroupInFolder,
                canDelete = canDelete,
                onGroup = { onGroupIntoFolder(homeAux.selectedItemIds); homeAux.selectedItemIds = emptySet(); if (homeAux.emptyCellMenuTarget == null) homeAux.isEditingUi = false },
                onDelete = { selectedItems.forEach { onRemoveItem(it) }; homeAux.selectedItemIds = emptySet(); if (homeAux.emptyCellMenuTarget == null) homeAux.isEditingUi = false },
                onDone = { dismissHomeEdit() }
            )
        }

        HomeDialogsHost(
            context = context,
            homeScreenKey = homeScreenKey,
            gridConfig = gridConfig,
            apps = apps,
            homeItems = homeItems,
            screenSettings = screenSettings,
            isDualScreenActive = isDualScreenActive,
            materialBgColor = materialBgColor,
            packVersion = packVersion,
            gamepadDispatcher = gamepadDispatcher,
            homeAux = homeAux,
            editingFolderShortcut = homeAux.editingFolderShortcut,
            onDismissEditingFolderShortcut = { homeAux.editingFolderShortcut = null },
            editingShortcutTarget = homeAux.editingShortcutTarget,
            onDismissEditingShortcut = { homeAux.editingShortcutTarget = null },
            onUpdateShortcutCustomization = onUpdateShortcutCustomization,
            confirmDeleteFolder = homeAux.confirmDeleteFolder,
            onDismissDeleteFolder = { homeAux.confirmDeleteFolder = null },
            onRemoveItem = onRemoveItem,
            onRemovePage = onRemovePage,
            confirmUnlockLayoutDialog = confirmUnlockLayoutDialog,
            onDismissUnlockLayout = { confirmUnlockLayoutDialog = false },
            onUnlockLayout = onUnlockLayout,
            onEnterEditModeAfterUnlock = {
                homeAux.isEditingUi = true
                homeAux.selectedItemIds = emptySet()
            },
            appPairCreateTarget = appPairCreateTarget,
            onDismissAppPairCreate = { appPairCreateTarget = null },
            onAddAppPair = onAddAppPair,
            onSetDockItem = onSetDockItem
        )

        AnimatedVisibility(
            visible = isDualScreenActive && !isPreviewMode &&
                (homeAux.draggingHomeItem != null || homeAux.folderDragOut != null),
            enter = fadeIn(animationSpec = MaterialTheme.motionScheme.fastEffectsSpec()) +
                scaleIn(animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(), initialScale = 0.94f),
            exit = fadeOut(animationSpec = MaterialTheme.motionScheme.fastEffectsSpec()) +
                scaleOut(animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(), targetScale = 0.94f),
            modifier = Modifier
                .align(if (isSecondaryScreen) Alignment.TopCenter else Alignment.BottomCenter)
                .zIndex(40f)
        ) {
            OppositeScreenDropZone(
                isSecondaryScreen = isSecondaryScreen,
                oppositeZoneAlpha = oppositeZoneAlpha,
                homeGeometry = homeGeometry
            )
        }
        dockSmartFolderCategory?.let { cat ->
            val catApps = remember(cat, apps, screenSettings.hiddenPackages) {
                com.pocketlauncher.data.SmartFolderContents.resolve(
                    apps.filterNot { it.packageName in screenSettings.hiddenPackages },
                    cat,
                    null
                )
            }
            DockAppPickerDialog(
                apps = catApps,
                existingPairs = emptyList(),
                iconPackPackage = screenSettings.iconPackPackage,
                materialBgColor = materialBgColor,
                packVersion = packVersion,
                onSelectApp = { app ->
                    dockSmartFolderCategory = null
                    onLaunchApp(app)
                },
                onSelectSpecialRef = { dockSmartFolderCategory = null },
                onDismiss = { dockSmartFolderCategory = null }
            )
        }
        com.pocketlauncher.ui.games.PocketHubHomeOverlays(
            screenKey = homeScreenKey,
            homeItems = homeItems,
            openGameSystemFolderId = homeAux.openGameSystemFolderId,
            folderGameMenuEntry = homeAux.folderGameMenuEntry,
            gameInfoDialogEntry = homeAux.gameInfoDialogEntry,
            gameEmulatorDialogEntry = homeAux.gameEmulatorDialogEntry,
            gameAchievementsDialogEntry = homeAux.gameAchievementsDialogEntry,
            gamePreferredScreenDialogEntry = homeAux.gamePreferredScreenDialogEntry,
            onDismissSystemFolder = { homeAux.openGameSystemFolderId = null },
            onOpenFolderGameMenu = { homeAux.folderGameMenuEntry = it },
            onDismissFolderGameMenu = { homeAux.folderGameMenuEntry = null },
            onDismissGameInfo = { homeAux.gameInfoDialogEntry = null },
            onDismissGameEmulator = { homeAux.gameEmulatorDialogEntry = null },
            onDismissGameAchievements = { homeAux.gameAchievementsDialogEntry = null },
            onDismissGamePreferredScreen = { homeAux.gamePreferredScreenDialogEntry = null }
        )
    }
}
