package com.pocketlauncher.ui.home

import androidx.activity.compose.BackHandler
import android.widget.Toast
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.PagerState
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.pocketlauncher.R
import com.pocketlauncher.data.AppInfo
import com.pocketlauncher.data.DockPosition
import com.pocketlauncher.data.FolderItemRef
import com.pocketlauncher.data.GridConfig
import com.pocketlauncher.data.HomeGridRepository
import com.pocketlauncher.data.HomeItem
import com.pocketlauncher.data.IconPackManager
import com.pocketlauncher.data.LauncherSettings
import com.pocketlauncher.data.ScreenSettings
import com.pocketlauncher.data.SwipeDownAction
import com.pocketlauncher.data.isResizableTile
import com.pocketlauncher.display.DisplayState
import com.pocketlauncher.input.GamepadAction
import com.pocketlauncher.input.GamepadDispatcher
import com.pocketlauncher.widget.WidgetHostManager
import com.pocketlauncher.widget.WidgetOption
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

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

internal class HomeScreenParams(
    val apps: List<AppInfo>,
    val homeItems: List<HomeItem>,
    val dockItems: Map<Int, FolderItemRef>,
    val pageCount: Int,
    val onEditPageVisibilityChange: (Boolean) -> Unit,
    val pagerState: PagerState,
    val screenSettings: ScreenSettings,
    val hapticEnabled: Boolean,
    val preferredScreenByPackage: Map<String, String>,
    val displayState: DisplayState,
    val isDualScreenActive: Boolean,
    val iconSwipeGesturesEnabled: Boolean,
    val swipeDownOneFinger: SwipeDownAction,
    val swipeDownTwoFingers: SwipeDownAction,
    val widgetHostManager: WidgetHostManager,
    val isSecondaryScreen: Boolean,
    val hasToolsPage: Boolean,
    val hasPocketHubPage: Boolean,
    val pocketHubLiveOnOtherScreen: Boolean,
    val pocketHubContent: (@Composable () -> Unit)?,
    val hideDockInBottomHub: Boolean,
    val screenSwapEnabled: Boolean,
    val trackpadSensitivity: Float,
    val isPreviewMode: Boolean,
    val homePressTick: Int,
    val preferredDialogApp: AppInfo?,
    val externalDraggedWidget: WidgetOption?,
    val externalDragFingerRootPos: Offset?,
    val onExternalWidgetTargetChange: (Triple<Int, Int, Int>?) -> Unit,
    val externalDraggedApp: AppInfo?,
    val externalAppDragFingerRootPos: Offset?,
    val onExternalAppTargetChange: (Triple<Int, Int, Int>?) -> Unit,
    val onGroupIntoFolder: (Set<String>) -> Unit,
    val onLaunchApp: (AppInfo) -> Unit,
    val onLaunchOppositeScreen: (AppInfo) -> Unit,
    val onLaunchPinnedShortcut: (packageName: String, shortcutId: String, oppositeScreen: Boolean) -> Unit,
    val onAddAppPair: (topApp: AppInfo, bottomApp: AppInfo, label: String, page: Int, col: Int, row: Int) -> Unit,
    val onLaunchAppPair: (topApp: AppInfo, bottomApp: AppInfo) -> Unit,
    val onLaunchPairApp: (AppInfo, Boolean) -> Unit,
    val onChangePreferredScreen: (AppInfo) -> Unit,
    val onUninstallApp: (AppInfo) -> Unit,
    val onUnlockLayout: () -> Unit,
    val onRequestAddWidget: (page: Int, col: Int, row: Int) -> Unit,
    val onAddPage: () -> Int,
    val onRemovePage: (pageIndex: Int) -> Unit,
    val onMoveItem: (itemId: String, newPage: Int, newCol: Int, newRow: Int) -> Unit,
    val onMoveItemToOppositeScreen: (itemId: String) -> Boolean,
    val onMoveFolderItemToOppositeScreen: (folderId: String, itemIndex: Int) -> Boolean,
    val onDropAppAt: (AppInfo, Int, Int, Int) -> Boolean,
    val onMoveWidgetWithDisplacement: (widgetId: String, newPage: Int, newCol: Int, newRow: Int) -> Boolean,
    val onResizeWidget: (widgetId: String, newColSpan: Int, newRowSpan: Int) -> Boolean,
    val onResizeWidgetBounds: (widgetId: String, newCol: Int, newRow: Int, newColSpan: Int, newRowSpan: Int) -> Boolean,
    val onCreateFolder: (targetShortcutId: String, draggedShortcutId: String) -> Unit,
    val onAddToFolder: (folderId: String, draggedShortcutId: String) -> Unit,
    val onExtractFromFolder: (folderId: String, itemIndex: Int, newPage: Int, newCol: Int, newRow: Int) -> Unit,
    val onReorderFolderItem: (folderId: String, fromIndex: Int, toIndex: Int) -> Unit,
    val onRenameFolder: (folderId: String, newTitle: String) -> Unit,
    val onUpdateShortcutCustomization: (itemId: String, customLabel: String?, customIconPack: String?, customIconDrawable: String?) -> Unit,
    val onRemoveItem: (HomeItem) -> Unit,
    val onSetDockItem: (slot: Int, app: AppInfo) -> Unit,
    val onRemoveDockItem: (slot: Int) -> Unit,
    val onReorderDockItems: (fromSlot: Int, toSlot: Int, slotCount: Int) -> Unit,
    val onOpenSettings: () -> Unit,
    val onOpenDrawer: () -> Unit,
    val onOpenPocketHub: () -> Unit,
    val onFolderOpenChange: (Boolean) -> Unit,
    val onContextMenuOpenChange: (Boolean) -> Unit,
    val onSecondaryActionClick: (() -> Unit)?,
    val gamepadDispatcher: GamepadDispatcher?
)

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
    swipeDownOneFinger: SwipeDownAction = SwipeDownAction.NONE,
    swipeDownTwoFingers: SwipeDownAction = SwipeDownAction.NONE,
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
    val params = HomeScreenParams(
        apps = apps,
        homeItems = homeItems,
        dockItems = dockItems,
        pageCount = pageCount,
        onEditPageVisibilityChange = onEditPageVisibilityChange,
        pagerState = pagerState,
        screenSettings = screenSettings,
        hapticEnabled = hapticEnabled,
        preferredScreenByPackage = preferredScreenByPackage,
        displayState = displayState,
        isDualScreenActive = isDualScreenActive,
        iconSwipeGesturesEnabled = iconSwipeGesturesEnabled,
        swipeDownOneFinger = swipeDownOneFinger,
        swipeDownTwoFingers = swipeDownTwoFingers,
        widgetHostManager = widgetHostManager,
        isSecondaryScreen = isSecondaryScreen,
        hasToolsPage = hasToolsPage,
        hasPocketHubPage = hasPocketHubPage,
        pocketHubLiveOnOtherScreen = pocketHubLiveOnOtherScreen,
        pocketHubContent = pocketHubContent,
        hideDockInBottomHub = hideDockInBottomHub,
        screenSwapEnabled = screenSwapEnabled,
        trackpadSensitivity = trackpadSensitivity,
        isPreviewMode = isPreviewMode,
        homePressTick = homePressTick,
        preferredDialogApp = preferredDialogApp,
        externalDraggedWidget = externalDraggedWidget,
        externalDragFingerRootPos = externalDragFingerRootPos,
        onExternalWidgetTargetChange = onExternalWidgetTargetChange,
        externalDraggedApp = externalDraggedApp,
        externalAppDragFingerRootPos = externalAppDragFingerRootPos,
        onExternalAppTargetChange = onExternalAppTargetChange,
        onGroupIntoFolder = onGroupIntoFolder,
        onLaunchApp = onLaunchApp,
        onLaunchOppositeScreen = onLaunchOppositeScreen,
        onLaunchPinnedShortcut = onLaunchPinnedShortcut,
        onAddAppPair = onAddAppPair,
        onLaunchAppPair = onLaunchAppPair,
        onLaunchPairApp = onLaunchPairApp,
        onChangePreferredScreen = onChangePreferredScreen,
        onUninstallApp = onUninstallApp,
        onUnlockLayout = onUnlockLayout,
        onRequestAddWidget = onRequestAddWidget,
        onAddPage = onAddPage,
        onRemovePage = onRemovePage,
        onMoveItem = onMoveItem,
        onMoveItemToOppositeScreen = onMoveItemToOppositeScreen,
        onMoveFolderItemToOppositeScreen = onMoveFolderItemToOppositeScreen,
        onDropAppAt = onDropAppAt,
        onMoveWidgetWithDisplacement = onMoveWidgetWithDisplacement,
        onResizeWidget = onResizeWidget,
        onResizeWidgetBounds = onResizeWidgetBounds,
        onCreateFolder = onCreateFolder,
        onAddToFolder = onAddToFolder,
        onExtractFromFolder = onExtractFromFolder,
        onReorderFolderItem = onReorderFolderItem,
        onRenameFolder = onRenameFolder,
        onUpdateShortcutCustomization = onUpdateShortcutCustomization,
        onRemoveItem = onRemoveItem,
        onSetDockItem = onSetDockItem,
        onRemoveDockItem = onRemoveDockItem,
        onReorderDockItems = onReorderDockItems,
        onOpenSettings = onOpenSettings,
        onOpenDrawer = onOpenDrawer,
        onOpenPocketHub = onOpenPocketHub,
        onFolderOpenChange = onFolderOpenChange,
        onContextMenuOpenChange = onContextMenuOpenChange,
        onSecondaryActionClick = onSecondaryActionClick,
        gamepadDispatcher = gamepadDispatcher
    )
    HomeScreenBody(params = params, modifier = modifier)
}

private class HomeScreenLocalState(
    val homeDrag: HomeDragState,
    val homeAux: HomeAuxiliaryState,
    val homeGeometry: HomeGeometryState,
    val editMove: EditUiMoveState,
    val incomingTransferOffsetY: Animatable<Float, *>,
    val crossScreenExitOffsetY: Animatable<Float, *>
) {
    var dockWidthPx by mutableIntStateOf(0)
    var dockHeightPx by mutableIntStateOf(0)
    var rawGridOriginInRoot by mutableStateOf(Offset.Zero)
    var appPairCreateTarget by mutableStateOf<Triple<Int, Int, Int>?>(null)
    var confirmUnlockLayoutDialog by mutableStateOf(false)
    var lastLockedSelectMs by mutableStateOf(0L)
    var focusedDockSlot by mutableStateOf<Int?>(null)
    var lastGamepadFocusTick by mutableIntStateOf(0)
    var dockSmartFolderCategory by mutableStateOf<com.pocketlauncher.data.AppCategory?>(null)
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun HomeScreenBody(
    params: HomeScreenParams,
    modifier: Modifier
) {
    val context = LocalContext.current
    val view = LocalView.current
    val density = LocalDensity.current
    val coroutineScope = rememberCoroutineScope()
    val packVersion by IconPackManager.packVersion.collectAsState()
    val materialBgColor = MaterialTheme.colorScheme.primaryContainer.toArgb()

    val gridConfig = remember(params.screenSettings.gridColumns, params.screenSettings.gridRows) {
        GridConfig(columns = params.screenSettings.gridColumns, rows = params.screenSettings.gridRows)
    }

    val incomingTransferOffsetY = remember { Animatable(0f) }
    val crossScreenExitOffsetY = remember { Animatable(0f) }
    val local = remember {
        HomeScreenLocalState(
            homeDrag = HomeDragState(),
            homeAux = HomeAuxiliaryState(),
            homeGeometry = HomeGeometryState(),
            editMove = EditUiMoveState(),
            incomingTransferOffsetY = incomingTransferOffsetY,
            crossScreenExitOffsetY = crossScreenExitOffsetY
        )
    }
    val homeDrag = local.homeDrag
    val homeAux = local.homeAux
    val homeGeometry = local.homeGeometry
    val editMove = local.editMove

    val dockPosEffective = if (params.screenSettings.dockStyle == com.pocketlauncher.data.DockStyle.PHONE) {
        DockPosition.BOTTOM
    } else {
        params.screenSettings.dockPosition
    }
    val dockOriginOffsetX = if (params.screenSettings.dockEnabled && dockPosEffective == DockPosition.LEFT) local.dockWidthPx.toFloat() else 0f
    val dockOriginOffsetY = if (params.screenSettings.dockEnabled && dockPosEffective == DockPosition.TOP) local.dockHeightPx.toFloat() else 0f
    LaunchedEffect(local.rawGridOriginInRoot, dockOriginOffsetX, dockOriginOffsetY) {
        homeDrag.gridOriginInRoot = local.rawGridOriginInRoot + Offset(dockOriginOffsetX, dockOriginOffsetY)
    }

    val homeScreenKey = if (params.isSecondaryScreen) "secondary" else "primary"
    val toolsPageOffset = if (params.hasToolsPage) 1 else 0
    val isOnToolsPage = params.hasToolsPage && params.pagerState.currentPage == 0
    val pocketHubPageIndex = if (params.hasPocketHubPage) toolsPageOffset + params.pageCount else -1
    val isOnPocketHubPage = params.hasPocketHubPage && params.pagerState.currentPage == pocketHubPageIndex
    val isOnSpecialPage = isOnToolsPage || isOnPocketHubPage
    val latestIsOnSpecialPage by rememberUpdatedState(isOnSpecialPage)
    val currentGridPage = (params.pagerState.currentPage - toolsPageOffset).coerceAtLeast(0)

    val resizingWidget = params.homeItems.firstOrNull { it.isResizableTile && it.id == homeAux.resizingWidgetId }
    LaunchedEffect(homeAux.resizingWidgetId, homeAux.resizeHandleDragging, resizingWidget?.col, resizingWidget?.row, resizingWidget?.colSpan, resizingWidget?.rowSpan) {
        if (homeAux.resizingWidgetId != null && !homeAux.resizeHandleDragging) {
            delay(3000)
            homeAux.resizingWidgetId = null
        }
    }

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
        ?: params.preferredDialogApp?.takeIf { homeAux.preferredDockSlot == null }?.let { app ->
            params.homeItems.filterIsInstance<HomeItem.Shortcut>().firstOrNull { it.packageName == app.packageName }?.id
        }
    val isContextBlurActive = focusedPopupItemId != null ||
        homeAux.dockMenuSlot != null ||
        params.preferredDialogApp != null ||
        homeAux.gamePreferredScreenDialogEntry != null ||
        homeAux.gameInfoDialogEntry != null ||
        homeAux.gameEmulatorDialogEntry != null ||
        homeAux.gameAchievementsDialogEntry != null ||
        homeAux.openGameSystemFolderId != null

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

    LaunchedEffect(isContextBlurActive) { params.onContextMenuOpenChange(isContextBlurActive) }
    LaunchedEffect(params.preferredDialogApp) { if (params.preferredDialogApp == null) homeAux.preferredDockSlot = null }
    LaunchedEffect(homeAux.openFolderId) {
        if (homeAux.openFolderId == null) {
            homeAux.folderItemMenuKey = null
            homeAux.folderClosingId = null
        }
    }

    val latestPageCount by rememberUpdatedState(params.pageCount)
    val screenTransferEvent by HomeGridRepository.screenTransferEvent.collectAsState()

    fun dismissHomeEdit() {
        editMove.cancel()
        homeAux.editBarFocus = -1
        homeAux.emptyCellMenuTarget = null
        homeAux.isEditingUi = false
        homeAux.selectedItemIds = emptySet()
    }
    fun enterHomeEdit(page: Int, col: Int, row: Int) {
        homeAux.emptyCellMenuTarget = Triple(page, col, row)
        homeAux.isEditingUi = !params.screenSettings.lockLayout
        homeAux.selectedItemIds = emptySet()
    }
    BackHandler(enabled = homeAux.emptyCellMenuTarget != null) {
        if (editMove.active) editMove.cancel() else dismissHomeEdit()
    }

    val openDrawerClearingFocus = {
        homeAux.focusedCell = null
        local.focusedDockSlot = null
        homeAux.focusHintVisible = false
        params.onOpenDrawer()
    }
    val openSettingsClearingFocus = {
        homeAux.focusedCell = null
        local.focusedDockSlot = null
        homeAux.focusHintVisible = false
        params.onOpenSettings()
    }
    val openPocketHubClearingFocus = {
        if (LauncherSettings.prefs.value.gameHubEnabled) {
            homeAux.focusedCell = null
            local.focusedDockSlot = null
            homeAux.focusHintVisible = false
            params.onOpenPocketHub()
        }
    }

    fun activateDockSlot(slot: Int) {
        val ref = params.dockItems[slot]
        when {
            com.pocketlauncher.data.DockSpecialRef.isPocketHub(ref) -> openPocketHubClearingFocus()
            ref != null && com.pocketlauncher.data.DockSpecialRef.isSmartFolder(ref) -> {
                local.dockSmartFolderCategory = com.pocketlauncher.data.DockSpecialRef.parseSmartCategory(ref)
            }
            ref != null && com.pocketlauncher.data.DockSpecialRef.isPocketPair(ref) -> {
                val keys = com.pocketlauncher.data.DockSpecialRef.parsePairKeys(ref)
                val tApp = keys?.first?.let { key -> params.apps.firstOrNull { it.componentKey == key } }
                val bApp = keys?.second?.let { key -> params.apps.firstOrNull { it.componentKey == key } }
                if (tApp != null && bApp != null) params.onLaunchAppPair(tApp, bApp)
                else {
                    tApp?.let { params.onLaunchPairApp(it, true) }
                    bApp?.let { params.onLaunchPairApp(it, false) }
                }
            }
            else -> {
                val app = ref?.let { r -> params.apps.firstOrNull { it.componentKey == r.componentKey } }
                if (app != null) params.onLaunchApp(app)
                else if (!params.screenSettings.lockLayout) homeAux.dockPickerSlot = slot
            }
        }
    }

    LaunchedEffect(params.gamepadDispatcher?.usingGamepad) {
        if (params.gamepadDispatcher?.usingGamepad == false) {
            homeAux.focusedCell = null
            local.focusedDockSlot = null
            homeAux.focusHintVisible = false
        }
    }

    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    androidx.compose.runtime.DisposableEffect(lifecycleOwner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_PAUSE) {
                homeAux.focusedCell = null
                local.focusedDockSlot = null
                homeAux.focusHintVisible = false
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(homeAux.focusedCell, local.focusedDockSlot, homeAux.focusHintVisible, local.lastGamepadFocusTick, homeAux.isEditingUi) {
        if (!homeAux.isEditingUi && homeAux.focusHintVisible && (homeAux.focusedCell != null || local.focusedDockSlot != null)) {
            delay(3000L)
            homeAux.focusHintVisible = false
        }
    }

    LaunchedEffect(params.homePressTick) {
        if (params.homePressTick > 0) {
            homeAux.openFolderId = null
            homeAux.shortcutMenuTargetId = null
            homeAux.folderMenuTargetId = null
            homeAux.widgetMenuTargetId = null
            homeAux.appPairMenuTargetId = null
            local.appPairCreateTarget = null
            AppPairEditState.clear(homeScreenKey)
            homeAux.dockMenuSlot = null
            homeAux.dockPickerSlot = null
            homeAux.confirmDeleteFolder = null
            homeAux.confirmDeletePage = null
            local.confirmUnlockLayoutDialog = false
            homeAux.emptyCellMenuTarget = null
            homeAux.resizingWidgetId = null
            homeAux.isEditingUi = false
            homeAux.selectedItemIds = emptySet()
            homeAux.focusedCell = null
            local.focusedDockSlot = null
        }
    }

    val appsByComponent = remember(params.apps) { params.apps.associateBy { it.componentKey } }
    val latestHomeItems by rememberUpdatedState(params.homeItems)
    val latestReorderFolderItem by rememberUpdatedState(params.onReorderFolderItem)

    installHomeGamepadHandler(
        gamepadDispatcher = params.gamepadDispatcher,
        context = context,
        view = view,
        density = density,
        coroutineScope = coroutineScope,
        homeScreenKey = homeScreenKey,
        isSecondaryScreen = params.isSecondaryScreen,
        isDualScreenActive = params.isDualScreenActive,
        hapticEnabled = params.hapticEnabled,
        screenSettings = params.screenSettings,
        gridConfig = gridConfig,
        homeItems = params.homeItems,
        dockItems = params.dockItems,
        appsByComponent = appsByComponent,
        pageCount = params.pageCount,
        toolsPageOffset = toolsPageOffset,
        hasPocketHubPage = params.hasPocketHubPage,
        isOnToolsPage = isOnToolsPage,
        currentGridPage = currentGridPage,
        pagerState = params.pagerState,
        homeAux = homeAux,
        homeDrag = homeDrag,
        homeGeometry = homeGeometry,
        editMove = editMove,
        getFocusedDockSlot = { local.focusedDockSlot },
        setFocusedDockSlot = { local.focusedDockSlot = it },
        bumpGamepadFocusTick = { local.lastGamepadFocusTick++ },
        getAppPairCreateTarget = { local.appPairCreateTarget },
        setAppPairCreateTarget = { local.appPairCreateTarget = it },
        getConfirmUnlockLayoutDialog = { local.confirmUnlockLayoutDialog },
        setConfirmUnlockLayoutDialog = { local.confirmUnlockLayoutDialog = it },
        getLastLockedSelectMs = { local.lastLockedSelectMs },
        setLastLockedSelectMs = { local.lastLockedSelectMs = it },
        dismissHomeEdit = { dismissHomeEdit() },
        enterHomeEdit = { p, c, r -> enterHomeEdit(p, c, r) },
        openSettingsClearingFocus = openSettingsClearingFocus,
        openDrawerClearingFocus = openDrawerClearingFocus,
        activateDockSlot = { activateDockSlot(it) },
        onAddPage = params.onAddPage,
        onRemovePage = params.onRemovePage,
        onGroupIntoFolder = params.onGroupIntoFolder,
        onRemoveItem = params.onRemoveItem,
        onRequestAddWidget = params.onRequestAddWidget,
        onLaunchApp = params.onLaunchApp,
        onLaunchOppositeScreen = params.onLaunchOppositeScreen,
        onLaunchAppPair = params.onLaunchAppPair,
        onLaunchPairApp = params.onLaunchPairApp,
        onLaunchPinnedShortcut = params.onLaunchPinnedShortcut,
        onOpenPocketHub = params.onOpenPocketHub
    )

    androidx.compose.runtime.SideEffect {
        params.onEditPageVisibilityChange(homeAux.isEditingUi)
        params.gamepadDispatcher?.rightStickReservedForHome = homeAux.isEditingUi && homeAux.emptyCellMenuTarget != null && homeAux.confirmDeletePage == null
        if (homeAux.isEditingUi) params.gamepadDispatcher?.hints = buildList {
            add(com.pocketlauncher.input.GamepadHint(GamepadAction.ACTIVATE_PRIMARY, if (editMove.active) R.string.edit_move_confirm else R.string.gamepad_hint_select))
            add(com.pocketlauncher.input.GamepadHint(GamepadAction.BACK, if (editMove.active) R.string.edit_move_cancel else R.string.gamepad_hint_back))
            if (!editMove.active) add(com.pocketlauncher.input.GamepadHint(GamepadAction.CONTEXT_MENU, R.string.edit_move_begin))
            if (params.isDualScreenActive && editMove.active) add(com.pocketlauncher.input.GamepadHint(GamepadAction.ACTIVATE_OPPOSITE, R.string.edit_move_opposite))
            if (params.pagerState.currentPage > 0) add(com.pocketlauncher.input.GamepadHint(GamepadAction.PREV_PAGE, R.string.gamepad_hint_previous_page))
            if (currentGridPage < params.pageCount - 1) add(com.pocketlauncher.input.GamepadHint(GamepadAction.NEXT_PAGE, R.string.gamepad_hint_next_page))
        }
    }

    val isAnyDragging = homeAux.draggingHomeItem != null ||
        editMove.active ||
        homeAux.folderDragOut != null ||
        homeDrag.dockDraggedApp != null ||
        params.externalDraggedWidget != null ||
        params.externalDraggedApp != null

    val contextBlurRadius by animateFloatAsState(
        targetValue = if (isContextBlurActive && !isAnyDragging) 10f else 0f,
        animationSpec = com.pocketlauncher.ui.theme.animSpecOrSnap(MaterialTheme.motionScheme.defaultEffectsSpec()),
        label = "homeContextBlur"
    )
    val oppositeZoneAlpha by animateFloatAsState(
        targetValue = if (homeDrag.oppositeDropDirection != 0) 0.62f else 0.32f,
        animationSpec = com.pocketlauncher.ui.theme.animSpecOrSnap(MaterialTheme.motionScheme.defaultEffectsSpec()),
        label = "oppositeDropZoneAlpha"
    )

    val swipeUpThresholdPx = with(density) { 48.dp.toPx() }
    val isFolderVisuallyOpen = (homeAux.openFolderId != null && homeAux.openFolderId != homeAux.folderClosingId && homeAux.folderDragOut == null) ||
        homeAux.openGameSystemFolderId != null

    LaunchedEffect(isFolderVisuallyOpen) { params.onFolderOpenChange(isFolderVisuallyOpen) }

    val edgeThresholdPx = maxOf(with(density) { 32.dp.toPx() }, homeGeometry.rootWidthPx * 0.045f)
    fun computeEdgeDirection(fingerInRootX: Float): Int {
        if (homeGeometry.rootWidthPx <= 1f) return 0
        val relX = fingerInRootX - homeGeometry.rootOriginX
        return when {
            relX < edgeThresholdPx -> -1
            relX > homeGeometry.rootWidthPx - edgeThresholdPx -> 1
            else -> 0
        }
    }
    fun computeOppositeDropDirection(fingerInRootY: Float): Int {
        if (homeGeometry.rootHeightPx <= 1f || !params.isDualScreenActive || params.isPreviewMode || homeDrag.crossScreenDropCompleted) return 0
        val relY = fingerInRootY - homeGeometry.rootOriginY
        val zoneHeightPx = (homeGeometry.cellHeightPx / 2f).coerceAtLeast(edgeThresholdPx)
        return if (params.isSecondaryScreen) {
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
        val folder = params.homeItems.filterIsInstance<HomeItem.Folder>().firstOrNull { it.id == folderId } ?: return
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
        val defaultCols = if (LauncherSettings.prefs.value.deviceType == com.pocketlauncher.data.DeviceType.PHONE) 3 else 4
        val metrics = FolderPageUi.metrics(folderId, defaultCols)
        val localPos = finger - homeDrag.hoverFolderGridOrigin
        val col = (localPos.x / with(density) { metrics.cellPitchXDp.dp.toPx() }).toInt().coerceIn(0, metrics.columns - 1)
        val row = (localPos.y / with(density) { metrics.cellPitchYDp.dp.toPx() }).toInt().coerceIn(0, (metrics.rows - 1).coerceAtLeast(0))
        val folderPage = FolderPageUi.get(folderId)
        homeDrag.hoverFolderInsertIndex = (folderPage * metrics.pageCapacity + row * metrics.columns + col).coerceIn(0, folder.items.size)
    }

    HomeDragAndTransferEffects(
        context = context,
        view = view,
        homeScreenKey = homeScreenKey,
        isSecondaryScreen = params.isSecondaryScreen,
        isDualScreenActive = params.isDualScreenActive,
        hapticEnabled = params.hapticEnabled,
        gridConfig = gridConfig,
        screenSettings = params.screenSettings,
        homeItems = params.homeItems,
        dockItems = params.dockItems,
        currentGridPage = currentGridPage,
        toolsPageOffset = toolsPageOffset,
        latestPageCount = latestPageCount,
        pagerState = params.pagerState,
        coroutineScope = coroutineScope,
        homeGeometry = homeGeometry,
        homeDrag = homeDrag,
        homeAux = homeAux,
        editMove = editMove,
        isAnyDragging = isAnyDragging,
        screenTransferEvent = screenTransferEvent,
        incomingTransferOffsetY = incomingTransferOffsetY,
        crossScreenExitOffsetY = crossScreenExitOffsetY,
        externalDraggedWidget = params.externalDraggedWidget,
        externalDragFingerRootPos = params.externalDragFingerRootPos,
        onExternalWidgetTargetChange = params.onExternalWidgetTargetChange,
        externalDraggedApp = params.externalDraggedApp,
        externalAppDragFingerRootPos = params.externalAppDragFingerRootPos,
        onExternalAppTargetChange = params.onExternalAppTargetChange,
        computeEdgeDirection = { x -> computeEdgeDirection(x) },
        onAddPage = params.onAddPage,
        onMoveItemToOppositeScreen = params.onMoveItemToOppositeScreen,
        onMoveFolderItemToOppositeScreen = params.onMoveFolderItemToOppositeScreen
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        if (event.changes.any { it.pressed }) {
                            homeAux.focusedCell = null
                            local.focusedDockSlot = null
                            homeAux.focusHintVisible = false
                        }
                    }
                }
            }
            .pointerInput(params.screenSettings.dockEnabled, homeDrag.dockBounds, homeDrag.dockSlotBounds, isAnyDragging, homeAux.openFolderId, homeAux.resizingWidgetId, isOnSpecialPage, homeAux.isEditingUi) {
                if (!params.screenSettings.dockEnabled || isAnyDragging || homeAux.openFolderId != null || homeAux.resizingWidgetId != null || isOnSpecialPage || homeAux.isEditingUi) return@pointerInput
                awaitEachGesture {
                    if (latestIsOnSpecialPage) { awaitFirstDown(requireUnconsumed = false); return@awaitEachGesture }
                    val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    val rootPoint = down.position + Offset(homeGeometry.rootOriginX, homeGeometry.rootOriginY)
                    val inDockBand = when (dockPosEffective) {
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
        HomeDesktopStage(
            params = params,
            local = local,
            homeScreenKey = homeScreenKey,
            gridConfig = gridConfig,
            dockPosEffective = dockPosEffective,
            pocketHubPageIndex = pocketHubPageIndex,
            currentGridPage = currentGridPage,
            latestIsOnSpecialPage = latestIsOnSpecialPage,
            latestHomeItems = latestHomeItems,
            appsByComponent = appsByComponent,
            materialBgColor = materialBgColor,
            packVersion = packVersion,
            isAnyDragging = isAnyDragging,
            isFolderVisuallyOpen = isFolderVisuallyOpen,
            contextBlurRadius = contextBlurRadius,
            focusedPopupItemId = focusedPopupItemId,
            swipeUpThresholdPx = swipeUpThresholdPx,
            screenTransferEvent = screenTransferEvent,
            incomingTransferOffsetY = incomingTransferOffsetY.value,
            crossScreenExitOffsetY = crossScreenExitOffsetY.value,
            clearContextPopups = { clearContextPopups() },
            dismissHomeEdit = { dismissHomeEdit() },
            enterHomeEdit = { p, c, r -> enterHomeEdit(p, c, r) },
            openDrawerClearingFocus = openDrawerClearingFocus,
            openSettingsClearingFocus = openSettingsClearingFocus,
            openPocketHubClearingFocus = openPocketHubClearingFocus,
            activateDockSlot = { activateDockSlot(it) },
            computeEdgeDirection = { x -> computeEdgeDirection(x) },
            computeOppositeDropDirection = { y -> computeOppositeDropDirection(y) },
            updateHoverFolderDrag = { f -> updateHoverFolderDrag(f) }
        )

        HomeOverlaysStage(
            params = params,
            local = local,
            homeScreenKey = homeScreenKey,
            gridConfig = gridConfig,
            currentGridPage = currentGridPage,
            latestHomeItems = latestHomeItems,
            appsByComponent = appsByComponent,
            materialBgColor = materialBgColor,
            packVersion = packVersion,
            isAnyDragging = isAnyDragging,
            oppositeZoneAlpha = oppositeZoneAlpha,
            clearContextPopups = { clearContextPopups() },
            dismissHomeEdit = { dismissHomeEdit() },
            openSettingsClearingFocus = openSettingsClearingFocus,
            computeEdgeDirection = { x -> computeEdgeDirection(x) },
            computeOppositeDropDirection = { y -> computeOppositeDropDirection(y) },
            updateHoverFolderDrag = { f -> updateHoverFolderDrag(f) },
            latestReorderFolderItem = { fId, from, to -> latestReorderFolderItem(fId, from, to) }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun HomeDesktopStage(
    params: HomeScreenParams,
    local: HomeScreenLocalState,
    homeScreenKey: String,
    gridConfig: GridConfig,
    dockPosEffective: DockPosition,
    pocketHubPageIndex: Int,
    currentGridPage: Int,
    latestIsOnSpecialPage: Boolean,
    latestHomeItems: List<HomeItem>,
    appsByComponent: Map<String, AppInfo>,
    materialBgColor: Int,
    packVersion: Int,
    isAnyDragging: Boolean,
    isFolderVisuallyOpen: Boolean,
    contextBlurRadius: Float,
    focusedPopupItemId: String?,
    swipeUpThresholdPx: Float,
    screenTransferEvent: HomeGridRepository.ScreenTransferEvent?,
    incomingTransferOffsetY: Float,
    crossScreenExitOffsetY: Float,
    clearContextPopups: () -> Unit,
    dismissHomeEdit: () -> Unit,
    enterHomeEdit: (Int, Int, Int) -> Unit,
    openDrawerClearingFocus: () -> Unit,
    openSettingsClearingFocus: () -> Unit,
    openPocketHubClearingFocus: () -> Unit,
    activateDockSlot: (Int) -> Unit,
    computeEdgeDirection: (Float) -> Int,
    computeOppositeDropDirection: (Float) -> Int,
    updateHoverFolderDrag: (Offset) -> Unit
) {
    val context = LocalContext.current
    val view = LocalView.current
    val density = LocalDensity.current
    val coroutineScope = rememberCoroutineScope()
    val bottomLegendInset = LocalHomeBottomLegendInset.current
    val homeDrag = local.homeDrag
    val homeAux = local.homeAux
    val homeGeometry = local.homeGeometry
    val editMove = local.editMove
    val latestEditSelection by rememberUpdatedState(homeAux.selectedItemIds)
    val latestCurrentGridPage by rememberUpdatedState(currentGridPage)
    val latestGridConfig by rememberUpdatedState(gridConfig)
    val latestDockLeftPx by rememberUpdatedState(
        if (params.screenSettings.dockEnabled && dockPosEffective == DockPosition.LEFT) local.dockWidthPx.toFloat() else 0f
    )
    val latestDockTopPx by rememberUpdatedState(
        if (params.screenSettings.dockEnabled && dockPosEffective == DockPosition.TOP) local.dockHeightPx.toFloat() else 0f
    )

    fun liveToolsFraction(): Float = if (!params.hasToolsPage || !params.hideDockInBottomHub) 0f else {
        (1f - (params.pagerState.currentPage + params.pagerState.currentPageOffsetFraction)).coerceIn(0f, 1f)
    }
    fun livePocketHubFraction(): Float = if (!params.hasPocketHubPage) 0f else {
        ((params.pagerState.currentPage + params.pagerState.currentPageOffsetFraction) - (pocketHubPageIndex - 1)).coerceIn(0f, 1f)
    }

    val dockInsetPadding = if (!params.screenSettings.dockEnabled) {
        PaddingValues(0.dp)
    } else {
        with(density) {
            when (dockPosEffective) {
                DockPosition.BOTTOM -> PaddingValues(bottom = local.dockHeightPx.toDp())
                DockPosition.TOP -> PaddingValues(top = local.dockHeightPx.toDp())
                DockPosition.LEFT -> PaddingValues(start = local.dockWidthPx.toDp())
                DockPosition.RIGHT -> PaddingValues(end = local.dockWidthPx.toDp())
            }
        }
    }

    val dockItemsForDisplay = remember(
        params.dockItems,
        homeDrag.dockDragSourceSlot,
        homeDrag.dockDropTargetSlot,
        homeDrag.dockDragEscaped,
        params.screenSettings.dockIconCount
    ) {
        var preview = params.dockItems
        val sourceSlot = homeDrag.dockDragSourceSlot
        val targetSlot = homeDrag.dockDropTargetSlot
        if (sourceSlot != null && targetSlot != null && sourceSlot != targetSlot && !homeDrag.dockDragEscaped &&
            sourceSlot in 0 until params.screenSettings.dockIconCount && targetSlot in 0 until params.screenSettings.dockIconCount
        ) {
            val slots = MutableList<FolderItemRef?>(params.screenSettings.dockIconCount) { params.dockItems[it] }
            val moving = slots.removeAt(sourceSlot)
            slots.add(targetSlot, null)
            if (moving != null) {
                preview = slots.mapIndexedNotNull { index, ref -> ref?.let { index to it } }.toMap()
            }
        }
        preview
    }

    val contentModifier = rememberHomeContentMotionModifier(
        isFolderVisuallyOpen = isFolderVisuallyOpen,
        folderStyle = params.screenSettings.folderStyle,
        hoverOpenedFolderId = homeDrag.hoverOpenedFolderId,
        emptyCellMenuActive = homeAux.emptyCellMenuTarget != null,
        isEditingUi = homeAux.isEditingUi
    )

    Column(modifier = contentModifier) {
        if (params.screenSettings.consoleStatusBar) {
            com.pocketlauncher.ui.components.ConsoleStatusBar(
                modifier = Modifier.blur(contextBlurRadius.dp)
            )
        }
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            Box(modifier = Modifier.fillMaxSize()) {
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Transparent)
                        .pointerInput(homeAux.isEditingUi) {
                            if (!homeAux.isEditingUi) return@pointerInput
                            val touchSlop = viewConfiguration.touchSlop
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                                val cellW = homeGeometry.cellWidthPx.coerceAtLeast(1f)
                                val cellH = homeGeometry.cellHeightPx.coerceAtLeast(1f)
                                val col = ((down.position.x - latestDockLeftPx - 8.dp.toPx()) / cellW).toInt()
                                val row = ((down.position.y - latestDockTopPx - 8.dp.toPx()) / cellH).toInt()
                                val anchor = latestHomeItems.firstOrNull {
                                    it.page == latestCurrentGridPage &&
                                        col in it.col until it.col + it.colSpan &&
                                        row in it.row until it.row + it.rowSpan
                                } ?: return@awaitEachGesture
                                var travel = Offset.Zero
                                var dragging = false
                                while (true) {
                                    val event = awaitPointerEvent(PointerEventPass.Initial)
                                    val change = event.changes.firstOrNull { it.id == down.id }
                                    if (change == null || !change.pressed) {
                                        if (dragging && editMove.active) {
                                            HomeGridRepository.moveItemsTogether(
                                                context,
                                                homeScreenKey,
                                                editMove.ids,
                                                editMove.page,
                                                editMove.delta.first,
                                                editMove.delta.second,
                                                latestGridConfig
                                            )
                                            editMove.cancel()
                                            homeDrag.edgeDirection = 0
                                            homeDrag.oppositeDropDirection = 0
                                        }
                                        break
                                    }
                                    val step = change.positionChange()
                                    travel += step
                                    if (!dragging && travel.getDistance() > touchSlop) {
                                        dragging = true
                                        editMove.begin(latestHomeItems, latestEditSelection, anchor)
                                        homeAux.selectedItemIds = editMove.ids
                                    }
                                    if (dragging && editMove.active) {
                                        change.consume()
                                        val rawDx = (travel.x / homeGeometry.cellWidthPx.coerceAtLeast(1f)).roundToInt()
                                        val rawDy = (travel.y / homeGeometry.cellHeightPx.coerceAtLeast(1f)).roundToInt()
                                        editMove.delta = editMove.clampedDelta(rawDx, rawDy, latestGridConfig)
                                        val finger = homeDrag.gridOriginInRoot + change.position
                                        homeDrag.edgeDirection = computeEdgeDirection(finger.x)
                                        homeDrag.oppositeDropDirection = computeOppositeDropDirection(finger.y)
                                    }
                                }
                            }
                        }
                        .onGloballyPositioned { coords ->
                            local.rawGridOriginInRoot = coords.positionInRoot()
                        }
                        .pointerInput(params.swipeDownOneFinger, params.swipeDownTwoFingers, isAnyDragging, homeAux.openFolderId, params.homeItems, currentGridPage, homeAux.resizingWidgetId, homeAux.isEditingUi) {
                            if (isAnyDragging || homeAux.openFolderId != null || homeAux.resizingWidgetId != null || homeAux.isEditingUi ||
                                (params.swipeDownOneFinger == SwipeDownAction.NONE && params.swipeDownTwoFingers == SwipeDownAction.NONE)
                            ) return@pointerInput
                            awaitEachGesture {
                                if (latestIsOnSpecialPage) { awaitFirstDown(requireUnconsumed = false); return@awaitEachGesture }
                                val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                                val col = (down.position.x / homeGeometry.cellWidthPx.coerceAtLeast(1f)).toInt()
                                val row = (down.position.y / homeGeometry.cellHeightPx.coerceAtLeast(1f)).toInt()
                                val occupied = params.homeItems.any { it.page == currentGridPage && col in it.col until it.col + it.colSpan && row in it.row until it.row + it.rowSpan }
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
                                        val configuredAction = if (maxPointers == 2) params.swipeDownTwoFingers else params.swipeDownOneFinger
                                        if (!occupied && configuredAction != SwipeDownAction.NONE && deltaY > swipeUpThresholdPx && deltaY > abs(deltaX) * 1.25f) recognized = true
                                        if (recognized) event.changes.forEach { it.consume() }
                                    }
                                    if (event.changes.none { it.pressed }) {
                                        if (recognized) event.changes.forEach { it.consume() }
                                        if (recognized && maxPointers <= 2) {
                                            when (if (maxPointers == 2) params.swipeDownTwoFingers else params.swipeDownOneFinger) {
                                                SwipeDownAction.NOTIFICATIONS,
                                                SwipeDownAction.QUICK_SETTINGS -> {
                                                    val quick = (if (maxPointers == 2) params.swipeDownTwoFingers else params.swipeDownOneFinger) == SwipeDownAction.QUICK_SETTINGS
                                                    if (!com.pocketlauncher.service.SecondaryHomeAccessibilityService.openSystemPanel(quick)) {
                                                        Toast.makeText(context, context.getString(R.string.gesture_accessibility_required), Toast.LENGTH_SHORT).show()
                                                    }
                                                }
                                                SwipeDownAction.APP_DRAWER -> openDrawerClearingFocus()
                                                SwipeDownAction.LAUNCHER_SETTINGS -> openSettingsClearingFocus()
                                                SwipeDownAction.POCKET_HUB -> openPocketHubClearingFocus()
                                                SwipeDownAction.UNIVERSAL_SEARCH -> {
                                                    homeAux.focusedCell = null
                                                    local.focusedDockSlot = null
                                                    homeAux.focusHintVisible = false
                                                    val searchTarget = com.pocketlauncher.MainActivity.resolveSpotlightTargetScreen(params.isDualScreenActive, homeScreenKey)
                                                    com.pocketlauncher.data.games.GameLibraryRepository.setSearchOverlayOpen(true, targetScreenKey = searchTarget)
                                                }
                                                SwipeDownAction.NONE -> Unit
                                            }
                                        }
                                        break
                                    }
                                }
                            }
                        }
                        .pointerInput(!isAnyDragging && homeAux.openFolderId == null && !homeAux.isEditingUi, homeAux.resizingWidgetId, latestIsOnSpecialPage) {
                            if (isAnyDragging || homeAux.openFolderId != null || homeAux.resizingWidgetId != null || latestIsOnSpecialPage || homeAux.isEditingUi) return@pointerInput
                            var totalUp = 0f
                            var triggered = false
                            detectVerticalDragGestures(
                                onDragStart = { totalUp = 0f; triggered = false },
                                onVerticalDrag = { _, dragAmount ->
                                    if (latestIsOnSpecialPage) return@detectVerticalDragGestures
                                    totalUp = (totalUp - dragAmount).coerceAtLeast(0f)
                                    triggered = totalUp > swipeUpThresholdPx
                                },
                                onDragEnd = { if (triggered) openDrawerClearingFocus() },
                                onDragCancel = { triggered = false }
                            )
                        }
                ) {
                    val gridPadBottom = if (params.pagerState.pageCount > 1) 12.dp else 8.dp
                    val dockHorizontalDp = if (params.screenSettings.dockEnabled && (dockPosEffective == DockPosition.LEFT || dockPosEffective == DockPosition.RIGHT)) with(density) { local.dockWidthPx.toDp() } else 0.dp
                    val dockVerticalDp = if (params.screenSettings.dockEnabled && (dockPosEffective == DockPosition.TOP || dockPosEffective == DockPosition.BOTTOM)) with(density) { local.dockHeightPx.toDp() } else 0.dp
                    val gridWidthDp = (maxWidth - 16.dp - dockHorizontalDp).coerceAtLeast(1.dp)
                    val gridHeightDp = (maxHeight - 8.dp - gridPadBottom - dockVerticalDp).coerceAtLeast(1.dp)
                    val cellWidthDp = gridWidthDp / gridConfig.columns
                    val cellHeightDp = gridHeightDp / gridConfig.rows
                    val labelHeight = with(density) { androidx.compose.ui.unit.TextUnit(16f, androidx.compose.ui.unit.TextUnitType.Sp).toDp() }
                    val labelSpace = if (params.screenSettings.showIconLabels) labelHeight + 4.dp else 0.dp
                    val fittedGridIconSize = minOf(
                        params.screenSettings.iconSizeDp.dp,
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

                    val mergeTarget: HomeItem? = remember(
                        homeAux.draggingHomeItem,
                        homeAux.folderDragOut,
                        params.externalDraggedApp,
                        homeAux.hoveredCell,
                        currentGridPage,
                        params.homeItems
                    ) {
                        val activeId = when {
                            homeAux.draggingHomeItem is HomeItem.Shortcut -> (homeAux.draggingHomeItem as HomeItem.Shortcut).id
                            homeAux.folderDragOut != null -> ""
                            params.externalDraggedApp != null -> ""
                            else -> return@remember null
                        }
                        val cell = homeAux.hoveredCell ?: return@remember null
                        HomeGridRepository.findMergeTargetAt(
                            items = params.homeItems,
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

                    val activeDraggedWidgetInfo: Triple<String?, Int, Int>? = when {
                        params.externalDraggedWidget != null -> Triple(
                            null,
                            params.externalDraggedWidget.colSpan.coerceAtMost(gridConfig.columns),
                            params.externalDraggedWidget.rowSpan.coerceAtMost(gridConfig.rows)
                        )
                        homeAux.draggingHomeItem?.isResizableTile == true -> {
                            val w = homeAux.draggingHomeItem!!
                            Triple(w.id, w.colSpan.coerceAtMost(gridConfig.columns), w.rowSpan.coerceAtMost(gridConfig.rows))
                        }
                        else -> null
                    }

                    val tempDisplacements: Map<String, Pair<Int, Int>>? = remember(
                        activeDraggedWidgetInfo, homeAux.draggingHomeItem, homeAux.hoveredCell, currentGridPage, params.homeItems, gridConfig
                    ) {
                        val cell = homeAux.hoveredCell ?: return@remember null
                        val widget = activeDraggedWidgetInfo
                        if (widget != null) {
                            HomeGridRepository.computeTemporaryDisplacement(params.homeItems, widget.first ?: "", currentGridPage, cell.first, cell.second, widget.second, widget.third, gridConfig)
                        } else {
                            val moving = homeAux.draggingHomeItem ?: return@remember null
                            HomeGridRepository.displacedItemsForItem(params.homeItems, moving.id, currentGridPage, cell.first, cell.second, gridConfig)
                        }
                    }

                    HomePagerSection(
                        context = context,
                        homeScreenKey = homeScreenKey,
                        gridConfig = gridConfig,
                        apps = params.apps,
                        appsByComponent = appsByComponent,
                        homeItems = params.homeItems,
                        dockItems = params.dockItems,
                        screenSettings = params.screenSettings,
                        isSecondaryScreen = params.isSecondaryScreen,
                        isDualScreenActive = params.isDualScreenActive,
                        hasToolsPage = params.hasToolsPage,
                        hasPocketHubPage = params.hasPocketHubPage,
                        pocketHubContent = params.pocketHubContent,
                        hideDockInBottomHub = params.hideDockInBottomHub,
                        screenSwapEnabled = params.screenSwapEnabled,
                        trackpadSensitivity = params.trackpadSensitivity,
                        dockInsetPadding = dockInsetPadding,
                        hapticEnabled = params.hapticEnabled,
                        iconSwipeGesturesEnabled = params.iconSwipeGesturesEnabled,
                        dockEnabled = params.screenSettings.dockEnabled,
                        materialBgColor = materialBgColor,
                        packVersion = packVersion,
                        pageCount = params.pageCount,
                        pagerState = params.pagerState,
                        widgetHostManager = params.widgetHostManager,
                        gamepadDispatcher = params.gamepadDispatcher,
                        homeGeometry = homeGeometry,
                        homeDrag = homeDrag,
                        homeAux = homeAux,
                        editMove = editMove,
                        editBarFocus = homeAux.editBarFocus,
                        isAnyDragging = isAnyDragging,
                        mergeTarget = mergeTarget,
                        activeDraggedWidgetInfo = activeDraggedWidgetInfo,
                        tempDisplacements = tempDisplacements,
                        preferredScreenByPackage = params.preferredScreenByPackage,
                        incomingTransferOffsetY = incomingTransferOffsetY,
                        screenTransferEvent = screenTransferEvent,
                        fittedGridIconSize = fittedGridIconSize,
                        cellWidthDp = cellWidthDp,
                        cellHeightDp = cellHeightDp,
                        contextBlurRadius = contextBlurRadius,
                        focusedPopupItemId = focusedPopupItemId,
                        coroutineScope = coroutineScope,
                        view = view,
                        density = density,
                        clearContextPopups = clearContextPopups,
                        dismissHomeEdit = dismissHomeEdit,
                        enterHomeEdit = enterHomeEdit,
                        computeEdgeDirection = computeEdgeDirection,
                        computeOppositeDropDirection = computeOppositeDropDirection,
                        updateHoverFolderDrag = updateHoverFolderDrag,
                        onAddPage = params.onAddPage,
                        onRemoveItem = params.onRemoveItem,
                        onMoveItem = params.onMoveItem,
                        onMoveWidgetWithDisplacement = params.onMoveWidgetWithDisplacement,
                        onResizeWidget = params.onResizeWidget,
                        onResizeWidgetBounds = params.onResizeWidgetBounds,
                        onOpenPocketHub = params.onOpenPocketHub,
                        onCreateFolder = params.onCreateFolder,
                        onAddToFolder = params.onAddToFolder,
                        onDropAppAt = params.onDropAppAt,
                        onSetDockItem = params.onSetDockItem,
                        onLaunchApp = params.onLaunchApp,
                        onLaunchOppositeScreen = params.onLaunchOppositeScreen,
                        onLaunchAppPair = params.onLaunchAppPair,
                        onLaunchPairApp = params.onLaunchPairApp,
                        onLaunchPinnedShortcut = params.onLaunchPinnedShortcut,
                        onChangePreferredScreen = params.onChangePreferredScreen,
                        onUninstallApp = params.onUninstallApp
                    )

                    HomeDragOverlays(
                        context = context,
                        appsByComponent = appsByComponent,
                        screenSettings = params.screenSettings,
                        materialBgColor = materialBgColor,
                        packVersion = packVersion,
                        widgetHostManager = params.widgetHostManager,
                        homeGeometry = homeGeometry,
                        homeDrag = homeDrag,
                        draggingHomeItem = homeAux.draggingHomeItem,
                        externalDraggedApp = params.externalDraggedApp,
                        externalDraggedWidget = params.externalDraggedWidget,
                        folderDragOut = homeAux.folderDragOut,
                        mergeTarget = mergeTarget,
                        hoveredCell = homeAux.hoveredCell,
                        activeDraggedWidgetInfo = activeDraggedWidgetInfo,
                        tempDisplacements = tempDisplacements,
                        crossScreenExitOffsetY = crossScreenExitOffsetY,
                        gridWidthDp = gridWidthDp,
                        gridHeightDp = gridHeightDp,
                        cellWidthDp = cellWidthDp,
                        cellHeightDp = cellHeightDp
                    )
                }

                if (params.pagerState.pageCount > 1) {
                    HomePageIndicator(
                        pageCount = params.pagerState.pageCount,
                        currentPage = params.pagerState.currentPage,
                        hasToolsPage = params.hasToolsPage,
                        hasPocketHubPage = params.hasPocketHubPage,
                        pocketHubLiveOnOtherScreen = params.pocketHubLiveOnOtherScreen,
                        onSelectPage = { index -> coroutineScope.launch { params.pagerState.animateScrollToPage(index) } },
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .offset {
                                val dockOffsetFactor = 1f - liveToolsFraction()
                                val bottomDockShiftY = if (params.screenSettings.dockEnabled && dockPosEffective == DockPosition.BOTTOM) {
                                    -(local.dockHeightPx * dockOffsetFactor).roundToInt()
                                } else 0
                                IntOffset(0, bottomDockShiftY)
                            }
                            .graphicsLayer { alpha = (1f - livePocketHubFraction() * 1.4f).coerceIn(0f, 1f) }
                            .padding(bottom = 2.dp + bottomLegendInset)
                    )
                }
            }
            if (params.screenSettings.dockEnabled) {
                val dockAlign = when (dockPosEffective) {
                    DockPosition.BOTTOM -> Alignment.BottomCenter
                    DockPosition.TOP -> Alignment.TopCenter
                    DockPosition.LEFT -> Alignment.CenterStart
                    DockPosition.RIGHT -> Alignment.CenterEnd
                }
                Box(
                    modifier = Modifier
                        .align(dockAlign)
                        .then(if (dockPosEffective == DockPosition.BOTTOM) Modifier.padding(bottom = bottomLegendInset) else Modifier)
                        .onSizeChanged { sz ->
                            local.dockWidthPx = sz.width
                            local.dockHeightPx = sz.height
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
                    HomeDockOverlayBlock(
                        isVertical = dockPosEffective == DockPosition.LEFT || dockPosEffective == DockPosition.RIGHT,
                        dockItems = params.dockItems,
                        dockItemsForDisplay = dockItemsForDisplay,
                        appsByComponent = appsByComponent,
                        screenSettings = params.screenSettings,
                        materialBgColor = materialBgColor,
                        packVersion = packVersion,
                        isSecondaryScreen = params.isSecondaryScreen,
                        isDualScreenActive = params.isDualScreenActive,
                        iconSwipeGesturesEnabled = params.iconSwipeGesturesEnabled,
                        hapticEnabled = params.hapticEnabled,
                        contextBlurRadius = contextBlurRadius,
                        gridConfig = gridConfig,
                        currentGridPage = currentGridPage,
                        focusedDockSlot = local.focusedDockSlot,
                        preferredScreenByPackage = params.preferredScreenByPackage,
                        homeAux = homeAux,
                        homeDrag = homeDrag,
                        homeGeometry = homeGeometry,
                        view = view,
                        density = density,
                        clearContextPopups = clearContextPopups,
                        activateDockSlot = activateDockSlot,
                        onChangePreferredScreen = params.onChangePreferredScreen,
                        onReorderDockItems = params.onReorderDockItems,
                        onDropAppAt = params.onDropAppAt,
                        onRemoveDockItem = params.onRemoveDockItem,
                        onLaunchOppositeScreen = params.onLaunchOppositeScreen,
                        onLaunchPinnedShortcut = params.onLaunchPinnedShortcut,
                        onUninstallApp = params.onUninstallApp
                    )
                }
            }
        }
    }
}

@Composable
private fun BoxScope.HomeOverlaysStage(
    params: HomeScreenParams,
    local: HomeScreenLocalState,
    homeScreenKey: String,
    gridConfig: GridConfig,
    currentGridPage: Int,
    latestHomeItems: List<HomeItem>,
    appsByComponent: Map<String, AppInfo>,
    materialBgColor: Int,
    packVersion: Int,
    isAnyDragging: Boolean,
    oppositeZoneAlpha: Float,
    clearContextPopups: () -> Unit,
    dismissHomeEdit: () -> Unit,
    openSettingsClearingFocus: () -> Unit,
    computeEdgeDirection: (Float) -> Int,
    computeOppositeDropDirection: (Float) -> Int,
    updateHoverFolderDrag: (Offset) -> Unit,
    latestReorderFolderItem: (String, Int, Int) -> Unit
) {
    val context = LocalContext.current
    val view = LocalView.current
    val density = LocalDensity.current
    val homeAux = local.homeAux

    HomeOpenFolderOverlay(
        context = context,
        homeScreenKey = homeScreenKey,
        gridConfig = gridConfig,
        appsByComponent = appsByComponent,
        homeItems = params.homeItems,
        latestHomeItems = latestHomeItems,
        screenSettings = params.screenSettings,
        isSecondaryScreen = params.isSecondaryScreen,
        isDualScreenActive = params.isDualScreenActive,
        hapticEnabled = params.hapticEnabled,
        materialBgColor = materialBgColor,
        packVersion = packVersion,
        pagerState = params.pagerState,
        gamepadDispatcher = params.gamepadDispatcher,
        homeGeometry = local.homeGeometry,
        homeDrag = local.homeDrag,
        homeAux = homeAux,
        isAnyDragging = isAnyDragging,
        preferredScreenByPackage = params.preferredScreenByPackage,
        view = view,
        density = density,
        clearContextPopups = clearContextPopups,
        computeEdgeDirection = computeEdgeDirection,
        computeOppositeDropDirection = computeOppositeDropDirection,
        updateHoverFolderDrag = updateHoverFolderDrag,
        onRenameFolder = params.onRenameFolder,
        onExtractFromFolder = params.onExtractFromFolder,
        onLaunchApp = params.onLaunchApp,
        onLaunchOppositeScreen = params.onLaunchOppositeScreen,
        onLaunchPinnedShortcut = params.onLaunchPinnedShortcut,
        onChangePreferredScreen = params.onChangePreferredScreen,
        onUninstallApp = params.onUninstallApp,
        latestReorderFolderItem = latestReorderFolderItem
    )

    HomeDialogsHost(
        context = context,
        homeScreenKey = homeScreenKey,
        gridConfig = gridConfig,
        apps = params.apps,
        homeItems = params.homeItems,
        screenSettings = params.screenSettings,
        isDualScreenActive = params.isDualScreenActive,
        materialBgColor = materialBgColor,
        packVersion = packVersion,
        gamepadDispatcher = params.gamepadDispatcher,
        homeAux = homeAux,
        editingFolderShortcut = homeAux.editingFolderShortcut,
        onDismissEditingFolderShortcut = { homeAux.editingFolderShortcut = null },
        editingShortcutTarget = homeAux.editingShortcutTarget,
        onDismissEditingShortcut = { homeAux.editingShortcutTarget = null },
        onUpdateShortcutCustomization = params.onUpdateShortcutCustomization,
        confirmDeleteFolder = homeAux.confirmDeleteFolder,
        onDismissDeleteFolder = { homeAux.confirmDeleteFolder = null },
        onRemoveItem = params.onRemoveItem,
        onRemovePage = params.onRemovePage,
        confirmUnlockLayoutDialog = local.confirmUnlockLayoutDialog,
        onDismissUnlockLayout = { local.confirmUnlockLayoutDialog = false },
        onUnlockLayout = params.onUnlockLayout,
        onEnterEditModeAfterUnlock = {
            homeAux.isEditingUi = true
            homeAux.selectedItemIds = emptySet()
        },
        appPairCreateTarget = local.appPairCreateTarget,
        onDismissAppPairCreate = { local.appPairCreateTarget = null },
        onAddAppPair = params.onAddAppPair,
        onSetDockItem = params.onSetDockItem
    )

    HomeEditAndAuxOverlays(
        homeScreenKey = homeScreenKey,
        homeItems = params.homeItems,
        apps = params.apps,
        screenSettings = params.screenSettings,
        isDualScreenActive = params.isDualScreenActive,
        isSecondaryScreen = params.isSecondaryScreen,
        isPreviewMode = params.isPreviewMode,
        pageCount = params.pageCount,
        currentGridPage = currentGridPage,
        materialBgColor = materialBgColor,
        packVersion = packVersion,
        oppositeZoneAlpha = oppositeZoneAlpha,
        gamepadDispatcher = params.gamepadDispatcher,
        homeGeometry = local.homeGeometry,
        homeAux = homeAux,
        dockSmartFolderCategory = local.dockSmartFolderCategory,
        onDismissDockSmartFolder = { local.dockSmartFolderCategory = null },
        onDismissHomeEdit = dismissHomeEdit,
        onRequestAddWidget = params.onRequestAddWidget,
        onRequestAppPairCreate = { local.appPairCreateTarget = it },
        onRemovePage = params.onRemovePage,
        onOpenSettings = openSettingsClearingFocus,
        onGroupIntoFolder = params.onGroupIntoFolder,
        onRemoveItem = params.onRemoveItem,
        onLaunchApp = params.onLaunchApp
    )
}
