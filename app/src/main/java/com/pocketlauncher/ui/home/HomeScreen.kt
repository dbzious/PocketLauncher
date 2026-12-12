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

private data class FolderDragOutState(
    val folderId: String,
    val itemIndex: Int,
    val app: AppInfo
)

private class HomeDragState {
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
    onFolderOpenChange: (Boolean) -> Unit = {},
    onContextMenuOpenChange: (Boolean) -> Unit = {},
    onSecondaryActionClick: (() -> Unit)? = null,
    gamepadDispatcher: GamepadDispatcher? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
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
    val homeScreenKey = if (isSecondaryScreen) "secondary" else "primary"
    var appPairCreateTarget by remember { mutableStateOf<Triple<Int, Int, Int>?>(null) }
    var confirmDeleteFolder by remember { mutableStateOf<HomeItem.Folder?>(null) }
    var editingShortcutTarget by remember { mutableStateOf<HomeItem.Shortcut?>(null) }
    var editingFolderShortcut by remember { mutableStateOf<Pair<String, FolderItemRef>?>(null) }
    var resizingWidgetId by remember { mutableStateOf<String?>(null) }
    var resizeHandleDragging by remember { mutableStateOf(false) }
    val resizingWidget = homeItems.filterIsInstance<HomeItem.Widget>().firstOrNull { it.id == resizingWidgetId }
    LaunchedEffect(resizingWidgetId, resizeHandleDragging, resizingWidget?.col, resizingWidget?.row, resizingWidget?.colSpan, resizingWidget?.rowSpan) {
        if (resizingWidgetId != null && !resizeHandleDragging) {
            delay(3000)
            resizingWidgetId = null
        }
    }
    var editActionFocus by remember { mutableIntStateOf(-1) }

    val focusedPopupItemId: String? = homeAux.shortcutMenuTargetId
        ?: homeAux.folderMenuTargetId
        ?: homeAux.widgetMenuTargetId
        ?: homeAux.appPairMenuTargetId
        ?: confirmDeleteFolder?.id
        ?: editingShortcutTarget?.id
        ?: AppPairEditState.get(homeScreenKey)
        ?: preferredDialogApp?.takeIf { homeAux.preferredDockSlot == null }?.let { app -> homeItems.filterIsInstance<HomeItem.Shortcut>().firstOrNull { it.packageName == app.packageName }?.id }
    val isContextBlurActive = focusedPopupItemId != null || homeAux.dockMenuSlot != null || preferredDialogApp != null

    fun clearContextPopups() {
        homeAux.shortcutMenuTargetId = null
        homeAux.folderMenuTargetId = null
        homeAux.widgetMenuTargetId = null
        homeAux.appPairMenuTargetId = null
        homeAux.dockMenuSlot = null
    }

    LaunchedEffect(isContextBlurActive) {
        onContextMenuOpenChange(isContextBlurActive)
    }
    LaunchedEffect(preferredDialogApp) { if (preferredDialogApp == null) homeAux.preferredDockSlot = null }
    var confirmUnlockLayoutDialog by remember { mutableStateOf(false) }
    var lastLockedSelectMs by remember { mutableStateOf(0L) }

    // Open folder overlay state
    var openFolderId by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(openFolderId) {
        if (openFolderId == null) homeAux.folderItemMenuKey = null
    }
    var folderDragOut by remember { mutableStateOf<FolderDragOutState?>(null) }
    var folderInternalDragApp by remember { mutableStateOf<AppInfo?>(null) }
    var folderDragFingerRoot by remember { mutableStateOf<Offset?>(null) }
    var folderDragCurrentIndex by remember { mutableIntStateOf(-1) }

    // Drag-to-move state (for Home shortcuts/folders OR items extracted from folder)
    var draggingHomeItem by remember { mutableStateOf<HomeItem?>(null) }
    var hoveredCell by remember { mutableStateOf<Pair<Int, Int>?>(null) }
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
    var isEditingUi by remember { mutableStateOf(false) }
    var selectedItemIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var editBarFocus by remember { mutableIntStateOf(-1) }
    val editMove = remember { EditUiMoveState() }
    var lastDroppedItemId by remember { mutableStateOf<String?>(null) }
    fun dismissHomeEdit() {
        editMove.cancel()
        editBarFocus = -1
        homeAux.emptyCellMenuTarget = null
        isEditingUi = false
        selectedItemIds = emptySet()
    }
    fun enterHomeEdit(page: Int, col: Int, row: Int) {
        homeAux.emptyCellMenuTarget = Triple(page, col, row)
        isEditingUi = !screenSettings.lockLayout
        selectedItemIds = emptySet()
    }
    BackHandler(enabled = homeAux.emptyCellMenuTarget != null) {
        if (editMove.active) editMove.cancel() else dismissHomeEdit()
    }
    val latestEditSelection by rememberUpdatedState(selectedItemIds)

    // Gamepad navigation focus state
    var focusedCell by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    var focusedDockSlot by remember { mutableStateOf<Int?>(null) }
    var focusedFolderIndex by remember { mutableIntStateOf(0) }
    var folderGamepadFocus by remember { mutableStateOf(false) }
    var lastGamepadFocusTick by remember { mutableIntStateOf(0) }

    LaunchedEffect(gamepadDispatcher?.usingGamepad) {
        if (gamepadDispatcher?.usingGamepad == false) {
            focusedCell = null
            focusedDockSlot = null
        }
    }

    LaunchedEffect(focusedCell, focusedDockSlot, lastGamepadFocusTick, isEditingUi) {
        if (!isEditingUi && (focusedCell != null || focusedDockSlot != null)) {
            delay(3000L)
            focusedCell = null
            focusedDockSlot = null
        }
    }

    LaunchedEffect(homePressTick) {
        if (homePressTick > 0) {
            openFolderId = null
            homeAux.shortcutMenuTargetId = null
            homeAux.folderMenuTargetId = null
            homeAux.widgetMenuTargetId = null
            homeAux.appPairMenuTargetId = null
            appPairCreateTarget = null
            AppPairEditState.clear(homeScreenKey)
            homeAux.dockMenuSlot = null
            homeAux.dockPickerSlot = null
            confirmDeleteFolder = null
            homeAux.confirmDeletePage = null
            confirmUnlockLayoutDialog = false
            homeAux.emptyCellMenuTarget = null
            resizingWidgetId = null
            isEditingUi = false
            selectedItemIds = emptySet()
            focusedCell = null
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
        if (isEditingUi) {
            val cell = focusedCell ?: (0 to 0)
            val item = homeItems.firstOrNull { it.page == pagerState.currentPage && cell.first in it.col until it.col + it.colSpan && cell.second in it.row until it.row + it.rowSpan }
            val selectedForBar = homeItems.filter { it.id in selectedItemIds }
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
                if (target != pagerState.currentPage) editBarFocus = -1
                coroutineScope.launch { pagerState.animateScrollToPage(target) }
                return@run true
            }
            if (editBarFocus >= 3) {
                when (action) {
                    GamepadAction.DPAD_LEFT, GamepadAction.DPAD_RIGHT, GamepadAction.DPAD_UP, GamepadAction.BACK -> {
                        editBarFocus = nextEditFooterFocus(editBarFocus, action, editFooterActions(isDualScreenActive, pageCount > 1 && pagerState.currentPage in 1 until pageCount))
                        return@run true
                    }
                    GamepadAction.ACTIVATE_PRIMARY -> {
                        val target = homeAux.emptyCellMenuTarget
                        when (editBarFocus) {
                            3 -> if (target != null) { dismissHomeEdit(); onRequestAddWidget(target.first, target.second, target.third) }
                            4 -> if (target != null) { SmartFolderUi.open(homeScreenKey, target); dismissHomeEdit() }
                            5 -> if (target != null && isDualScreenActive) { dismissHomeEdit(); appPairCreateTarget = target }
                            6 -> if (pageCount > 1 && pagerState.currentPage in 1 until pageCount) { editBarFocus = -1; homeAux.confirmDeleteFocused = -1; homeAux.confirmDeletePage = pagerState.currentPage }
                            7 -> { dismissHomeEdit(); onOpenSettings() }
                        }
                        return@run true
                    }
                    else -> return@run true
                }
            }
            if (editBarFocus >= 0) {
                when (action) {
                    GamepadAction.DPAD_UP -> { editBarFocus = enabledBarActions.lastOrNull { it < editBarFocus } ?: enabledBarActions.first(); return@run true }
                    GamepadAction.DPAD_DOWN -> { editBarFocus = enabledBarActions.firstOrNull { it > editBarFocus } ?: enabledBarActions.last(); return@run true }
                    GamepadAction.DPAD_LEFT -> { editBarFocus = -1; return@run true }
                    GamepadAction.DPAD_RIGHT -> return@run true
                    GamepadAction.ACTIVATE_PRIMARY -> {
                        when (editBarFocus) {
                            0 -> if (canGroupForBar) { onGroupIntoFolder(selectedItemIds); selectedItemIds = emptySet(); editBarFocus = 2 }
                            1 -> { selectedForBar.forEach { onRemoveItem(it) }; selectedItemIds = emptySet(); editBarFocus = 2 }
                            2 -> dismissHomeEdit()
                        }
                        return@run true
                    }
                    GamepadAction.BACK -> { editBarFocus = -1; return@run true }
                    else -> Unit
                }
            }
            when (action) {
                GamepadAction.BACK -> { if (editMove.active) editMove.cancel() else dismissHomeEdit(); return@run true }
                GamepadAction.ACTIVATE_PRIMARY -> {
                    if (pagerState.currentPage >= pageCount && !editMove.active) { onAddPage(); return@run true }
                    if (editMove.active) {
                        if (editMove.preview(homeItems, gridConfig) != null && HomeGridRepository.moveItemsTogether(context, homeScreenKey, editMove.ids, editMove.page, editMove.delta.first, editMove.delta.second, gridConfig)) editMove.cancel()
                    } else if (item != null) selectedItemIds = if (item.id in selectedItemIds) selectedItemIds - item.id else selectedItemIds + item.id
                    return@run true
                }
                GamepadAction.CONTEXT_MENU -> {
                    if (!editMove.active && item != null) { editMove.begin(homeItems, selectedItemIds, item); selectedItemIds = editMove.ids }
                    return@run true
                }
                GamepadAction.ACTIVATE_OPPOSITE -> {
                    if (isDualScreenActive && editMove.active) {
                        val targetSettings = LauncherSettings.prefs.value.forScreen(!isSecondaryScreen)
                        if (HomeGridRepository.moveGroupToOppositeScreen(context, homeScreenKey,
                            if (isSecondaryScreen) "primary" else "secondary", editMove.ids,
                            GridConfig(targetSettings.gridColumns, targetSettings.gridRows))) {
                            editMove.cancel()
                            selectedItemIds = emptySet()
                        } else Toast.makeText(context, R.string.screens_full_message, Toast.LENGTH_SHORT).show()
                    }
                    return@run true
                }
                GamepadAction.DPAD_LEFT, GamepadAction.DPAD_RIGHT, GamepadAction.DPAD_UP, GamepadAction.DPAD_DOWN -> {
                    if (pagerState.currentPage >= pageCount && !editMove.active) {
                        when (action) {
                            GamepadAction.DPAD_LEFT -> coroutineScope.launch { pagerState.animateScrollToPage((pageCount - 1).coerceAtLeast(0)) }
                            GamepadAction.DPAD_RIGHT -> editBarFocus = enabledBarActions.first()
                            GamepadAction.DPAD_UP -> Unit
                            GamepadAction.DPAD_DOWN -> if (homeAux.emptyCellMenuTarget != null) editBarFocus = 3
                            else -> Unit
                        }
                        return@run true
                    }
                    if (action == GamepadAction.DPAD_RIGHT && !editMove.active && (item?.let { it.col + it.colSpan } ?: (cell.first + 1)) >= gridConfig.columns) { editBarFocus = enabledBarActions.minByOrNull { kotlin.math.abs(it - cell.second * 3 / gridConfig.rows.coerceAtLeast(1)) } ?: 2; return@run true }
                    if (action == GamepadAction.DPAD_DOWN && !editMove.active && homeAux.emptyCellMenuTarget != null && (item?.let { it.row + it.rowSpan } ?: (cell.second + 1)) >= gridConfig.rows) { editBarFocus = 3; return@run true }
                    val dx = if (action == GamepadAction.DPAD_LEFT) -1 else if (action == GamepadAction.DPAD_RIGHT) 1 else 0
                    val dy = if (action == GamepadAction.DPAD_UP) -1 else if (action == GamepadAction.DPAD_DOWN) 1 else 0
                    val focusedWidget = item as? HomeItem.Widget
                    val rawCol = if (!editMove.active && focusedWidget != null && dx > 0) focusedWidget.col + focusedWidget.colSpan else cell.first + dx
                    val rawRow = if (!editMove.active && focusedWidget != null && dy > 0) focusedWidget.row + focusedWidget.rowSpan else cell.second + dy
                    val rawNext = rawCol.coerceIn(0, gridConfig.columns - 1) to rawRow.coerceIn(0, gridConfig.rows - 1)
                    val nextWidget = if (editMove.active) null else homeItems.firstOrNull { it is HomeItem.Widget && it.page == pagerState.currentPage && rawNext.first in it.col until it.col + it.colSpan && rawNext.second in it.row until it.row + it.rowSpan } as? HomeItem.Widget
                    val next = if (nextWidget != null) nextWidget.col to nextWidget.row else rawNext
                    focusedCell = next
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
            homeAux.appPairMenuTargetId != null ||
            appPairCreateTarget != null ||
            AppPairEditState.get(homeScreenKey) != null ||
            confirmUnlockLayoutDialog ||
            homeAux.dockMenuSlot != null ||
            homeAux.emptyCellMenuTarget != null ||
            homeAux.dockPickerSlot != null ||
            confirmDeleteFolder != null ||
            homeAux.confirmDeletePage != null

        if (hasOpenMenuOrDialog) {
            when (action) {
                GamepadAction.BACK -> {
                    homeAux.folderItemMenuKey = null
                    homeAux.shortcutMenuTargetId = null
                    homeAux.folderMenuTargetId = null
                    homeAux.widgetMenuTargetId = null
                    homeAux.dockMenuSlot = null
                    dismissHomeEdit()
                    homeAux.dockPickerSlot = null
                    confirmDeleteFolder = null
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
            val activeOpenFolder = homeItems.firstOrNull { it.id == openFolderId } as? HomeItem.Folder
            if (activeOpenFolder != null) {
                when (action) {
                    GamepadAction.BACK -> {
                        openFolderId = null
                        true
                    }
                    GamepadAction.DPAD_LEFT,
                    GamepadAction.DPAD_RIGHT,
                    GamepadAction.DPAD_UP,
                    GamepadAction.DPAD_DOWN -> {
                        folderGamepadFocus = true
                        val size = activeOpenFolder.items.size
                        if (size > 0) {
                            val next = when (action) {
                                GamepadAction.DPAD_LEFT -> (focusedFolderIndex - 1).coerceAtLeast(0)
                                GamepadAction.DPAD_RIGHT -> (focusedFolderIndex + 1).coerceAtMost(size - 1)
                                GamepadAction.DPAD_UP -> (focusedFolderIndex - if (LauncherSettings.prefs.value.deviceType == com.pocketlauncher.data.DeviceType.PHONE) 3 else 4).coerceAtLeast(0)
                                GamepadAction.DPAD_DOWN -> (focusedFolderIndex + if (LauncherSettings.prefs.value.deviceType == com.pocketlauncher.data.DeviceType.PHONE) 3 else 4).coerceAtMost(size - 1)
                                else -> focusedFolderIndex
                            }
                            focusedFolderIndex = next
                            FolderPageUi.set(activeOpenFolder.id, next / 12)
                        }
                        true
                    }
                    GamepadAction.ACTIVATE_PRIMARY -> {
                        val ref = activeOpenFolder.items.getOrNull(focusedFolderIndex)
                        val app = ref?.let { appsByComponent[it.componentKey] }
                        if (app != null) {
                            openFolderId = null
                            onLaunchApp(app)
                        }
                        true
                    }
                    GamepadAction.ACTIVATE_OPPOSITE -> {
                        if (isDualScreenActive) {
                            val ref = activeOpenFolder.items.getOrNull(focusedFolderIndex)
                            val app = ref?.let { appsByComponent[it.componentKey] }
                            if (app != null) {
                                if (hapticEnabled) {
                                    view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                                }
                                openFolderId = null
                                onLaunchOppositeScreen(app)
                            }
                        }
                        true
                    }
                    GamepadAction.CONTEXT_MENU -> {
                        homeAux.folderItemMenuKey = activeOpenFolder.items.getOrNull(focusedFolderIndex)?.componentKey
                        true
                    }
                    else -> true
                }
            } else {
                when (action) {
                    GamepadAction.TOGGLE_SETTINGS -> {
                        onOpenSettings()
                        true
                    }
                    GamepadAction.TOGGLE_DRAWER -> {
                        onOpenDrawer()
                        true
                    }
                    GamepadAction.BACK -> {
                        if (isEditingUi || resizingWidgetId != null) {
                            isEditingUi = false
                            selectedItemIds = emptySet()
                            resizingWidgetId = null
                        } else if (focusedCell != null || focusedDockSlot != null) {
                            focusedCell = null
                            focusedDockSlot = null
                        }
                        true
                    }
                    GamepadAction.PREV_PAGE -> {
                        val targetPage = (pagerState.currentPage - 1).coerceAtLeast(0)
                        coroutineScope.launch { pagerState.animateScrollToPage(targetPage) }
                        true
                    }
                    GamepadAction.NEXT_PAGE -> {
                        val targetPage = (pagerState.currentPage + 1).coerceAtMost((pageCount - 1).coerceAtLeast(0))
                        coroutineScope.launch { pagerState.animateScrollToPage(targetPage) }
                        true
                    }
                    GamepadAction.FIRST_PAGE -> {
                        coroutineScope.launch { pagerState.animateScrollToPage(0) }
                        true
                    }
                    GamepadAction.LAST_PAGE -> {
                        val lastPage = (pageCount - 1).coerceAtLeast(0)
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
                        val curPage = pagerState.currentPage
                        val dockGeometry = DockFocusGeometry(
                            homeDrag.dockSlotBounds, homeDrag.gridOriginInRoot,
                            homeGeometry.cellWidthPx, homeGeometry.cellHeightPx,
                            with(density) { 8.dp.toPx() }, gridConfig.columns, gridConfig.rows, dockSlotCount
                        )

                        fun widgetAt(col: Int, row: Int): HomeItem.Widget? =
                            homeItems.firstOrNull { item ->
                                item is HomeItem.Widget &&
                                    item.page == curPage &&
                                    col in item.col until (item.col + item.colSpan) &&
                                    row in item.row until (item.row + item.rowSpan)
                            } as? HomeItem.Widget

                        fun normalizeCell(col: Int, row: Int): Pair<Int, Int> {
                            val w = widgetAt(col, row)
                            return if (w != null) w.col to w.row else col to row
                        }

                        if (focusedDockSlot != null) {
                            val slot = focusedDockSlot!!
                            val isVerticalDock = dockPos == DockPosition.LEFT || dockPos == DockPosition.RIGHT
                            if (isVerticalDock) {
                                when (action) {
                                    GamepadAction.DPAD_UP -> focusedDockSlot = (slot - 1).coerceAtLeast(0)
                                    GamepadAction.DPAD_DOWN -> focusedDockSlot = (slot + 1).coerceAtMost(dockSlotCount - 1)
                                    GamepadAction.DPAD_RIGHT -> if (dockPos == DockPosition.LEFT) {
                                        focusedDockSlot = null
                                        focusedCell = normalizeCell(0, dockGeometry.rowForSlot(slot))
                                    }
                                    GamepadAction.DPAD_LEFT -> if (dockPos == DockPosition.RIGHT) {
                                        focusedDockSlot = null
                                        focusedCell = normalizeCell(maxCol, dockGeometry.rowForSlot(slot))
                                    }
                                    else -> {}
                                }
                            } else {
                                when (action) {
                                    GamepadAction.DPAD_LEFT -> focusedDockSlot = (slot - 1).coerceAtLeast(0)
                                    GamepadAction.DPAD_RIGHT -> focusedDockSlot = (slot + 1).coerceAtMost(dockSlotCount - 1)
                                    GamepadAction.DPAD_UP -> if (dockPos == DockPosition.BOTTOM) {
                                        focusedDockSlot = null
                                        focusedCell = normalizeCell(dockGeometry.columnForSlot(slot), maxRow)
                                    }
                                    GamepadAction.DPAD_DOWN -> if (dockPos == DockPosition.TOP) {
                                        focusedDockSlot = null
                                        focusedCell = normalizeCell(dockGeometry.columnForSlot(slot), 0)
                                    }
                                    else -> {}
                                }
                            }
                        } else {
                            val cur = focusedCell
                            if (cur == null) {
                                val firstAppOnPage = initialHomeIcon(homeItems, curPage)
                                val rightmostBottomDockItem = if (dockEnabled && dockPos == DockPosition.BOTTOM)
                                    initialBottomDockSlot(dockItems.keys, dockSlotCount) else null
                                if (rightmostBottomDockItem != null) {
                                    focusedDockSlot = rightmostBottomDockItem
                                } else if (firstAppOnPage != null) {
                                    focusedCell = firstAppOnPage.col to firstAppOnPage.row
                                } else if (dockEnabled) {
                                    val firstDockApp = (0 until dockSlotCount).firstOrNull { dockItems[it] != null }
                                    focusedDockSlot = firstDockApp ?: 0
                                } else {
                                    focusedCell = normalizeCell(maxCol, maxRow)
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
                                            focusedCell = null
                                            focusedDockSlot = dockGeometry.slotForRow(topEdge, bottomEdge - topEdge + 1)
                                        } else if (leftEdge > 0) {
                                            focusedCell = normalizeCell(leftEdge - 1, r)
                                        }
                                    }
                                    GamepadAction.DPAD_RIGHT -> {
                                        if (rightEdge >= maxCol && dockEnabled && dockPos == DockPosition.RIGHT) {
                                            focusedCell = null
                                            focusedDockSlot = dockGeometry.slotForRow(topEdge, bottomEdge - topEdge + 1)
                                        } else if (rightEdge < maxCol) {
                                            focusedCell = normalizeCell(rightEdge + 1, r)
                                        }
                                    }
                                    GamepadAction.DPAD_UP -> {
                                        if (topEdge == 0 && dockEnabled && dockPos == DockPosition.TOP) {
                                            focusedCell = null
                                            focusedDockSlot = dockGeometry.slotForColumn(leftEdge, rightEdge - leftEdge + 1)
                                        } else if (topEdge > 0) {
                                            focusedCell = normalizeCell(c, topEdge - 1)
                                        }
                                    }
                                    GamepadAction.DPAD_DOWN -> {
                                        if (bottomEdge >= maxRow && dockEnabled && dockPos == DockPosition.BOTTOM) {
                                            focusedCell = null
                                            focusedDockSlot = dockGeometry.slotForColumn(leftEdge, rightEdge - leftEdge + 1)
                                        } else if (bottomEdge < maxRow) {
                                            focusedCell = normalizeCell(c, bottomEdge + 1)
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
                            val app = dockItems[slot]?.let { appsByComponent[it.componentKey] }
                            if (app != null) onLaunchApp(app) else homeAux.dockPickerSlot = slot
                        } else {
                            val cell = focusedCell ?: (0 to 0)
                            val page = pagerState.currentPage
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
                                    focusedFolderIndex = 0
                                    openFolderId = item.id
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
                            } else {
                                val cell = focusedCell ?: (0 to 0)
                                val page = pagerState.currentPage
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
                        } else {
                            val cell = focusedCell ?: return@run true
                            val page = pagerState.currentPage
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
                            if (isEditingUi) {
                                dismissHomeEdit()
                            } else {
                                val cell = focusedCell ?: (0 to 0)
                                enterHomeEdit(pagerState.currentPage, cell.first, cell.second)
                            }
                        }
                        true
                    }
                    else -> false
                }
            }
        }
        }
        if (!isEditingUi) gamepadDispatcher.hints = homeGamepadHints(
            homeItems, pagerState.currentPage, focusedCell, focusedDockSlot, dockItems, openFolderId,
            resizingWidgetId != null, isDualScreenActive,
            homeAux.shortcutMenuTargetId != null || homeAux.folderMenuTargetId != null || homeAux.widgetMenuTargetId != null ||
                homeAux.appPairMenuTargetId != null || appPairCreateTarget != null || AppPairEditState.get(homeScreenKey) != null ||
                confirmUnlockLayoutDialog || homeAux.dockMenuSlot != null || homeAux.emptyCellMenuTarget != null || homeAux.dockPickerSlot != null ||
                confirmDeleteFolder != null || homeAux.confirmDeletePage != null
        )
        handled
    }

    androidx.compose.runtime.SideEffect {
        onEditPageVisibilityChange(isEditingUi)
        gamepadDispatcher?.rightStickReservedForHome = isEditingUi && homeAux.emptyCellMenuTarget != null && homeAux.confirmDeletePage == null
        if (isEditingUi) gamepadDispatcher?.hints = buildList {
            add(com.pocketlauncher.input.GamepadHint(GamepadAction.ACTIVATE_PRIMARY, if (editMove.active) R.string.edit_move_confirm else R.string.gamepad_hint_select))
            add(com.pocketlauncher.input.GamepadHint(GamepadAction.BACK, if (editMove.active) R.string.edit_move_cancel else R.string.gamepad_hint_back))
            if (!editMove.active) add(com.pocketlauncher.input.GamepadHint(GamepadAction.CONTEXT_MENU, R.string.edit_move_begin))
            if (isDualScreenActive && editMove.active) add(com.pocketlauncher.input.GamepadHint(GamepadAction.ACTIVATE_OPPOSITE, R.string.edit_move_opposite))
            if (pagerState.currentPage > 0) add(com.pocketlauncher.input.GamepadHint(GamepadAction.PREV_PAGE, R.string.gamepad_hint_previous_page))
            if (pagerState.currentPage < pageCount - 1) add(com.pocketlauncher.input.GamepadHint(GamepadAction.NEXT_PAGE, R.string.gamepad_hint_next_page))
        }
    }

    val isAnyDragging = draggingHomeItem != null ||
        editMove.active ||
        folderDragOut != null ||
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
            selectedItemIds = emptySet()
            homeDrag.edgeDirection = 0
        } else Toast.makeText(context, R.string.screens_full_message, Toast.LENGTH_SHORT).show()
        homeDrag.oppositeDropDirection = 0
    }

    LaunchedEffect(pagerState.currentPage) {
        if (editMove.active) editMove.page = pagerState.currentPage
    }

    LaunchedEffect(screenTransferEvent?.timestamp, homeScreenKey) {
        val event = screenTransferEvent ?: return@LaunchedEffect
        if (event.targetScreenKey != homeScreenKey) return@LaunchedEffect
        val travelDistance = (homeGeometry.rootHeightPx.takeIf { it > 1f } ?: homeGeometry.gridHeightPx) * .25f
        incomingTransferOffsetY.snapTo(if (isSecondaryScreen) -travelDistance else travelDistance)
        homeDrag.incomingTransferItemId = event.itemId
        snapshotFlow { pagerState.currentPage }.first { it == event.page }
        incomingTransferOffsetY.animateTo(
            targetValue = 0f,
            animationSpec = tween(420, easing = LinearEasing)
        )
        homeDrag.completedTransferTimestamp = event.timestamp
        homeDrag.incomingTransferItemId = null
    }

    LaunchedEffect(homeDrag.oppositeDropDirection, draggingHomeItem?.id, folderDragOut?.folderId, folderDragOut?.itemIndex) {
        val direction = homeDrag.oppositeDropDirection
        if (direction == 0 || (draggingHomeItem == null && folderDragOut == null)) return@LaunchedEffect
        delay(EDGE_PAGE_SWITCH_DELAY_MS)
        if (homeDrag.oppositeDropDirection != direction) return@LaunchedEffect

        crossScreenExitOffsetY.snapTo(0f)
        homeDrag.crossScreenTransferInProgress = true
        homeDrag.crossScreenDropCompleted = true
        var moved = false
        try {
        moved = draggingHomeItem?.let { onMoveItemToOppositeScreen(it.id) }
            ?: folderDragOut?.let { onMoveFolderItemToOppositeScreen(it.folderId, it.itemIndex) }
            ?: false
        if (moved) {
            homeAux.shortcutMenuTargetId = null
            homeAux.folderMenuTargetId = null
            homeAux.widgetMenuTargetId = null
            homeAux.appPairMenuTargetId = null
            resizingWidgetId = null
            homeAux.dockMenuSlot = null
            kotlinx.coroutines.withContext(kotlinx.coroutines.NonCancellable) {
                crossScreenExitOffsetY.animateTo(
                    targetValue = if (direction > 0) homeGeometry.rootHeightPx * .25f else -homeGeometry.rootHeightPx * .25f,
                    animationSpec = tween(420, easing = LinearEasing)
                )
            }
            draggingHomeItem = null
            folderDragOut = null
            openFolderId = null
            hoveredCell = null
            homeDrag.edgeDirection = 0
        } else {
            Toast.makeText(context, context.getString(R.string.screens_full_message), Toast.LENGTH_SHORT).show()
        }
        } finally {
            if (moved) {
                draggingHomeItem = null
                folderDragOut = null
                openFolderId = null
                hoveredCell = null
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

        val current = pagerState.currentPage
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
                pagerState.animateScrollToPage(nextPage)
            }
        } else if (homeDrag.edgeDirection < 0 && current > 0) {
            homeDrag.hasTriggeredEdgeForHold = true
            if (hapticEnabled) {
                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
            }
            coroutineScope.launch {
                pagerState.animateScrollToPage(current - 1)
            }
        }
    }

    val swipeUpThresholdPx = with(density) { 48.dp.toPx() }
    val isFolderVisuallyOpen = openFolderId != null && folderDragOut == null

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
            openFolderId = folderDragOut?.folderId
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
    LaunchedEffect(externalDraggedWidget, externalDragFingerRootPos, homeDrag.gridOriginInRoot, homeGeometry.cellWidthPx, homeGeometry.cellHeightPx, homeGeometry.gridWidthPx, pagerState.currentPage) {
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
                page = pagerState.currentPage,
                rawColFloat = (inGrid.x / homeGeometry.cellWidthPx) - wColSpan / 2f,
                rawRowFloat = (inGrid.y / homeGeometry.cellHeightPx) - wRowSpan / 2f,
                colSpan = wColSpan,
                rowSpan = wRowSpan,
                config = gridConfig
            )
            if (hoveredCell != nextCell) {
                hoveredCell = nextCell
                if (hapticEnabled) {
                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                }
            }
            onExternalWidgetTargetChange(Triple(pagerState.currentPage, nextCell.first, nextCell.second))
            homeDrag.edgeDirection = computeEdgeDirection(rootPos.x)
        } else if (ext == null && externalDraggedApp == null && draggingHomeItem == null && folderDragOut == null) {
            hoveredCell = null
            homeDrag.edgeDirection = 0
            onExternalWidgetTargetChange(null)
        }
    }

    // Track external app drag from AppDrawerScreen
    LaunchedEffect(externalDraggedApp, externalAppDragFingerRootPos, homeDrag.gridOriginInRoot, homeGeometry.cellWidthPx, homeGeometry.cellHeightPx, homeGeometry.gridWidthPx, homeGeometry.gridHeightPx, pagerState.currentPage, homeDrag.dockSlotBounds, dockItems, screenSettings.dockEnabled) {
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
            if (hoveredCell != nextCell) {
                hoveredCell = nextCell
                if (hapticEnabled) {
                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                }
            }
            onExternalAppTargetChange(if (dockSlot != null) Triple(-1, dockSlot, -1) else if (insideGrid) Triple(pagerState.currentPage, c, r) else null)
            homeDrag.edgeDirection = computeEdgeDirection(rootPos.x)
        } else if (extApp == null && externalDraggedWidget == null && draggingHomeItem == null && folderDragOut == null) {
            hoveredCell = null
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
                            focusedCell = null
                            focusedDockSlot = null
                        }
                    }
                }
            }
            .pointerInput(screenSettings.dockEnabled, homeDrag.dockBounds, homeDrag.dockSlotBounds, isAnyDragging, openFolderId, resizingWidgetId) {
                if (!screenSettings.dockEnabled || isAnyDragging || openFolderId != null || resizingWidgetId != null) return@pointerInput
                awaitEachGesture {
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
                                onOpenDrawer()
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
        val contentModifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                val reservedWidth = if (isEditingUi) 60.dp.toPx() else 0f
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
                homeShortcutDragActive = draggingHomeItem is HomeItem.Shortcut,
                dockDraggedApp = homeDrag.dockDraggedApp,
                dockDraggedRootPosition = homeDrag.dockDraggedRootPosition,
                focusedDockSlot = focusedDockSlot,
                lockLayout = screenSettings.lockLayout,
                preferredScreenByPackage = preferredScreenByPackage,
                onChangePreferredScreen = { app, slot -> homeAux.preferredDockSlot = slot; onChangePreferredScreen(app) },
                onSlotTap = { slot, app ->
                    if (app != null) {
                        onLaunchApp(app)
                    } else if (!screenSettings.lockLayout) {
                        homeAux.dockPickerSlot = slot
                    }
                },
                onSlotLongPress = { slot, app ->
                    if (hapticEnabled) {
                        view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                    }
                    if (app != null) {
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
                        hoveredCell = null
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
                    hoveredCell = if (homeDrag.dockDragEscaped && insideGrid) {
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
                            val target = hoveredCell
                            if (target != null) {
                                if (onDropAppAt(app, pagerState.currentPage, target.first, target.second)) {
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
            BoxWithConstraints(
                modifier = gridMod
                    .background(Color.Transparent)
                    .pointerInput(isEditingUi) {
                        if (!isEditingUi) return@pointerInput
                        var travel = Offset.Zero
                        detectDragGestures(
                            onDragStart = { position ->
                                val col = ((position.x - 8.dp.toPx()) / homeGeometry.cellWidthPx).toInt()
                                val row = ((position.y - 8.dp.toPx()) / homeGeometry.cellHeightPx).toInt()
                                val anchor = latestHomeItems.firstOrNull { it.page == pagerState.currentPage && col in it.col until it.col + it.colSpan && row in it.row until it.row + it.rowSpan }
                                if (anchor != null) { editMove.begin(latestHomeItems, latestEditSelection, anchor); selectedItemIds = editMove.ids }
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
                        homeDrag.gridOriginInRoot = coords.positionInRoot()
                    }
                    .pointerInput(swipeDownOneFinger, swipeDownTwoFingers, isAnyDragging, openFolderId, homeItems, pagerState.currentPage, resizingWidgetId) {
                        if (isAnyDragging || openFolderId != null || resizingWidgetId != null ||
                            (swipeDownOneFinger == com.pocketlauncher.data.SwipeDownAction.NONE && swipeDownTwoFingers == com.pocketlauncher.data.SwipeDownAction.NONE)
                        ) return@pointerInput
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                            val col = (down.position.x / homeGeometry.cellWidthPx.coerceAtLeast(1f)).toInt()
                            val row = (down.position.y / homeGeometry.cellHeightPx.coerceAtLeast(1f)).toInt()
                            val occupied = homeItems.any { it.page == pagerState.currentPage && col in it.col until it.col + it.colSpan && row in it.row until it.row + it.rowSpan }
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
                                            com.pocketlauncher.data.SwipeDownAction.APP_DRAWER -> onOpenDrawer()
                                            com.pocketlauncher.data.SwipeDownAction.LAUNCHER_SETTINGS -> onOpenSettings()
                                            com.pocketlauncher.data.SwipeDownAction.NONE -> Unit
                                        }
                                    }
                                    break
                                }
                            }
                        }
                    }
                    .pointerInput(!isAnyDragging && openFolderId == null, resizingWidgetId) {
                        if (isAnyDragging || openFolderId != null || resizingWidgetId != null) return@pointerInput
                        var totalUp = 0f
                        var triggered = false
                        detectVerticalDragGestures(
                            onDragStart = {
                                totalUp = 0f
                                triggered = false
                            },
                            onVerticalDrag = { _, dragAmount ->
                                totalUp = (totalUp - dragAmount).coerceAtLeast(0f)
                                triggered = totalUp > swipeUpThresholdPx
                            },
                            onDragEnd = {
                                if (triggered) onOpenDrawer()
                            },
                            onDragCancel = {
                                triggered = false
                            }
                        )
                    }
                    .padding(8.dp)
            ) {
                val gridWidthDp = maxWidth
                val gridHeightDp = maxHeight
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
            draggingHomeItem,
            folderDragOut,
            externalDraggedApp,
            hoveredCell,
            pagerState.currentPage,
            homeItems
        ) {
            val activeId = when {
                draggingHomeItem is HomeItem.Shortcut -> (draggingHomeItem as HomeItem.Shortcut).id
                folderDragOut != null -> ""
                externalDraggedApp != null -> ""
                else -> return@remember null
            }
            val cell = hoveredCell ?: return@remember null
            HomeGridRepository.findMergeTargetAt(
                items = homeItems,
                movingItemId = activeId,
                page = pagerState.currentPage,
                col = cell.first,
                row = cell.second
            )
        }
        LaunchedEffect(mergeTarget?.id, draggingHomeItem?.id, folderDragOut?.folderId, homeDrag.hoverOpenedFolderId) {
            val folder = mergeTarget as? HomeItem.Folder ?: return@LaunchedEffect
            if ((draggingHomeItem !is HomeItem.Shortcut && folderDragOut == null) || homeDrag.hoverOpenedFolderId != null) return@LaunchedEffect
            delay(1000)
            homeDrag.hoverFolderBounds = androidx.compose.ui.geometry.Rect.Zero
            homeDrag.hoverFolderEntered = false
            homeDrag.hoverOpenedFolderId = folder.id
            homeDrag.hoverFolderInsertIndex = folder.items.size
            homeDrag.hoverFolderFinger = homeDrag.gridOriginInRoot + homeDrag.dragFingerOffsetInGrid
            openFolderId = folder.id
        }


        // Active dragged widget info (internal move OR external drag-out from WidgetPickerSheet)
        val activeDraggedWidgetInfo: Triple<String?, Int, Int>? = when {
            externalDraggedWidget != null -> Triple(
                null,
                externalDraggedWidget.colSpan.coerceAtMost(gridConfig.columns),
                externalDraggedWidget.rowSpan.coerceAtMost(gridConfig.rows)
            )
            draggingHomeItem is HomeItem.Widget -> {
                val w = draggingHomeItem as HomeItem.Widget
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
            activeDraggedWidgetInfo, draggingHomeItem, hoveredCell, pagerState.currentPage, homeItems, gridConfig
        ) {
            val cell = hoveredCell ?: return@remember null
            val widget = activeDraggedWidgetInfo
            if (widget != null) {
                HomeGridRepository.computeTemporaryDisplacement(homeItems, widget.first ?: "", pagerState.currentPage, cell.first, cell.second, widget.second, widget.third, gridConfig)
            } else {
                val moving = draggingHomeItem ?: return@remember null
                HomeGridRepository.displacedItemForItem(homeItems, moving.id, pagerState.currentPage, cell.first, cell.second, gridConfig)?.let { mapOf(it) }
            }
        }

        HorizontalPager(
            state = pagerState,
            beyondViewportPageCount = HomeGridRepository.MAX_PAGES,
            userScrollEnabled = !isAnyDragging && openFolderId == null && resizingWidgetId == null,
            modifier = Modifier.fillMaxSize()
        ) { page ->
            if (page >= pageCount) {
                val dockWidth = (homeGeometry.rootWidthPx - homeGeometry.gridWidthPx - with(density) { 16.dp.toPx() }).coerceAtLeast(0f)
                val direction = if (!screenSettings.dockEnabled || screenSettings.dockStyle == com.pocketlauncher.data.DockStyle.PHONE) 0 else when (screenSettings.dockPosition) {
                    DockPosition.LEFT -> -1
                    DockPosition.RIGHT -> 1
                    else -> 0
                }
                AddHomePagePlaceholder(
                    horizontalOffsetPx = (direction * dockWidth / 2f).roundToInt(),
                    focused = pagerState.currentPage == page && gamepadDispatcher?.usingGamepad == true && editBarFocus < 0 && !editMove.active,
                    onAddPage = { onAddPage() }
                )
            } else {
            val pageItems = if (editMove.active) (editMove.preview(homeItems, gridConfig) ?: editMove.displayItems(homeItems)).filter { it.page == page }
                else homeItems.filter { it.page == page }

            Box(modifier = Modifier.fillMaxSize()) {
                if (resizingWidgetId != null || homeAux.widgetMenuTargetId != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .zIndex(5f)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = {
                                    resizingWidgetId = null
                                    homeAux.widgetMenuTargetId = null
                                }
                            )
                    )
                }
                // Grid cells layer
                for (row in 0 until gridConfig.rows) {
                    for (col in 0 until gridConfig.columns) {
                        val isOccupied = HomeGridRepository.isCellOccupied(homeItems, page, col, row)
                        val isHovered = hoveredCell == (col to row) && pagerState.currentPage == page
                        val isMergeHere = isHovered && mergeTarget != null
                        val activeId = draggingHomeItem?.id ?: ""
                        val isInWidgetFootprint = if (activeDraggedWidgetInfo != null && hoveredCell != null && pagerState.currentPage == page) {
                            val (hCol, hRow) = hoveredCell!!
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

                                        isEditingUi -> {
                                            val insideWidget = pageItems.any { it is HomeItem.Widget && col in it.col until it.col + it.colSpan && row in it.row until it.row + it.rowSpan }
                                            Modifier
                                                .focusProperties { canFocus = false }
                                                .clickable(enabled = !isOccupied && homeAux.emptyCellMenuTarget != null, interactionSource = remember { MutableInteractionSource() }, indication = null) { dismissHomeEdit() }
                                                .padding(2.dp)
                                                .border(
                                                    if (!insideWidget && focusedCell == (col to row) && pagerState.currentPage == page) 3.dp else 1.dp,
                                                    MaterialTheme.colorScheme.primary.copy(alpha = if (!insideWidget && focusedCell == (col to row) && pagerState.currentPage == page) 1f else 0.45f),
                                                    RoundedCornerShape(14.dp)
                                                )
                                        }

                                        focusedCell == (col to row) &&
                                            openFolderId == null &&
                                            pagerState.currentPage == page &&
                                            pageItems.none { w ->
                                                w is HomeItem.Widget &&
                                                    col in w.col until (w.col + w.colSpan) &&
                                                    row in w.row until (w.row + w.rowSpan)
                                            } -> {
                                            Modifier
                                                .padding(3.dp)
                                                .background(
                                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                                                    RoundedCornerShape(14.dp)
                                                )
                                                .border(
                                                    2.dp,
                                                    MaterialTheme.colorScheme.primary,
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
                                val isBeingDragged = draggingHomeItem?.id == item.id
                                val displacedCell = tempDisplacements?.get(item.id)
                                val targetCol = displacedCell?.first ?: item.col
                                val targetRow = displacedCell?.second ?: item.row
                                val animOffsetX by animateDpAsState(
                                    targetValue = cellWidthDp * targetCol,
                                    animationSpec = if (item.id == lastDroppedItemId && displacedCell == null) snap() else MaterialTheme.motionScheme.defaultSpatialSpec(),
                                    label = "scX_${item.id}"
                                )
                                val animOffsetY by animateDpAsState(
                                    targetValue = cellHeightDp * targetRow,
                                    animationSpec = if (item.id == lastDroppedItemId && displacedCell == null) snap() else MaterialTheme.motionScheme.defaultSpatialSpec(),
                                    label = "scY_${item.id}"
                                )

                                val iconSwipeOffsetY = remember(item.id) { Animatable(0f) }
                                val maxSwipeTravelPx = with(density) { 18.dp.toPx() }
                                val swipeTriggerPx = with(density) { 26.dp.toPx() }

                                Box(
                                    modifier = Modifier
                                        .offset(x = animOffsetX, y = animOffsetY)
                                        .graphicsLayer {
                                            if (homeDrag.incomingTransferItemId == item.id) {
                                                translationY = incomingTransferOffsetY.value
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
                                            isEditingUi,
                                            isDualScreenActive,
                                            iconSwipeGesturesEnabled,
                                            isSecondaryScreen
                                        ) {
                                            if (isEditingUi) return@pointerInput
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
                                                                draggingHomeItem = null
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
                                                                val target = hoveredCell
                                                                val dropPage = pagerState.currentPage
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
                                                                        ) { lastDroppedItemId = item.id; onMoveItem(item.id, dropPage, target.first, target.second) }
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
                                                            openFolderId = null
                                                        }
                                                        if (!homeDrag.crossScreenTransferInProgress) {
                                                            draggingHomeItem = null
                                                            hoveredCell = null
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
                                                draggingHomeItem = item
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
                                                            hoveredCell = targetCell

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
                                    if (!isBeingDragged) {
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
                                                iconOverride = customIconBmp
                                            )
                                        }
                                    }

                                    if (isEditingUi) {
                                        UiEditSelectionOverlay(
                                            selected = item.id in selectedItemIds,
                                            onClick = {
                                                selectedItemIds = if (item.id in selectedItemIds) {
                                                    selectedItemIds - item.id
                                                } else {
                                                    selectedItemIds + item.id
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
                                                editingShortcutTarget = item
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
                            val isBeingDragged = draggingHomeItem?.id == item.id
                            val displacedCell = tempDisplacements?.get(item.id)
                            val targetCol = displacedCell?.first ?: item.col
                            val targetRow = displacedCell?.second ?: item.row
                            val animOffsetX by animateDpAsState(
                                targetValue = cellWidthDp * targetCol,
                                animationSpec = if (item.id == lastDroppedItemId && displacedCell == null) snap() else MaterialTheme.motionScheme.defaultSpatialSpec(),
                                label = "fldX_${item.id}"
                            )
                            val animOffsetY by animateDpAsState(
                                targetValue = cellHeightDp * targetRow,
                                animationSpec = if (item.id == lastDroppedItemId && displacedCell == null) snap() else MaterialTheme.motionScheme.defaultSpatialSpec(),
                                label = "fldY_${item.id}"
                            )

                            Box(
                                modifier = Modifier
                                    .offset(x = animOffsetX, y = animOffsetY)
                                    .graphicsLayer {
                                        if (homeDrag.incomingTransferItemId == item.id) {
                                                translationY = incomingTransferOffsetY.value
                                            } else if (screenTransferEvent?.itemId == item.id && screenTransferEvent?.targetScreenKey == homeScreenKey && homeDrag.completedTransferTimestamp != screenTransferEvent?.timestamp) {
                                                translationY = if (isSecondaryScreen) -homeGeometry.rootHeightPx else homeGeometry.rootHeightPx
                                            }
                                    }
                                    .size(width = cellWidthDp, height = cellHeightDp)
                                    .blur(if (item.id != focusedPopupItemId) contextBlurRadius.dp else 0.dp)
                                    .pointerInput(item.id, homeItems, gridConfig, hapticEnabled, isEditingUi) {
                                        if (isEditingUi) return@pointerInput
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
                                                        folderGamepadFocus = false
                                                        openFolderId = item.id
                                                    } else if (longPressTriggered && !isDragging) {
                                                        homeAux.folderMenuTargetId = item.id
                                                    } else if (isDragging && !homeDrag.crossScreenDropCompleted) {
                                                        val target = hoveredCell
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
                                                            lastDroppedItemId = item.id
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
                                                        draggingHomeItem = null
                                                        hoveredCell = null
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
                                                draggingHomeItem = item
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
                                                        hoveredCell = targetCell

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
                                if (!isBeingDragged) {
                                    FolderGridIcon(
                                        folder = item,
                                        appsByComponent = appsByComponent,
                                        iconPackPackage = screenSettings.iconPackPackage,
                                        materialBgColor = materialBgColor,
                                        packVersion = packVersion,
                                        iconSize = fittedGridIconSize,
                                        folderShape = screenSettings.folderShape,
                                        showLabel = screenSettings.showIconLabels
                                    )
                                }

                                if (isEditingUi) {
                                    UiEditSelectionOverlay(
                                        selected = item.id in selectedItemIds,
                                        onClick = {
                                            selectedItemIds = if (item.id in selectedItemIds) {
                                                selectedItemIds - item.id
                                            } else {
                                                selectedItemIds + item.id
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
                                        onDeleteFolder = { confirmDeleteFolder = item },
                                        onDismiss = { homeAux.folderMenuTargetId = null }
                                    )
                                }
                            }
                        }

                        is HomeItem.Widget -> {
                            val isSelectedInEdit = isEditingUi && item.id in selectedItemIds
                            val isResizingThis = item.id == resizingWidgetId
                            val displacedByShortcut = tempDisplacements?.get(item.id)
                            val widgetOffsetX by animateDpAsState(cellWidthDp * (displacedByShortcut?.first ?: item.col), animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(), label = "widgetMoveX")
                            val widgetOffsetY by animateDpAsState(cellHeightDp * (displacedByShortcut?.second ?: item.row), animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(), label = "widgetMoveY")
                            val isBeingDragged = draggingHomeItem?.id == item.id
                            val isFocusedWidget = openFolderId == null &&
                                pagerState.currentPage == page &&
                                focusedCell?.let { (fc, fr) ->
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
                                    .offset(x = widgetOffsetX, y = widgetOffsetY)
                                    .graphicsLayer {
                                        if (homeDrag.incomingTransferItemId == item.id) {
                                                translationY = incomingTransferOffsetY.value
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
                                        container.isInteractive = !isEditingUi && (draggingHomeItem == null || draggingHomeItem?.id == item.id)
                                        container.onLongPress = {
                                            if (hapticEnabled) {
                                                view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                                            }
                                            homeAux.widgetMenuTargetId = item.id
                                            if (!screenSettings.lockLayout) {
                                                resizingWidgetId = item.id
                                            }
                                        }
                                        container.onDragStart = { rawX, rawY ->
                                            if (!screenSettings.lockLayout) {
                                                homeAux.widgetMenuTargetId = null
                                                resizingWidgetId = null
                                                homeDrag.crossScreenDropCompleted = false
                                                homeDrag.oppositeDropDirection = 0
                                                draggingHomeItem = item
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
                                                hoveredCell = item.col to item.row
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
                                                page = pagerState.currentPage,
                                                rawColFloat = (nextOffset.x / homeGeometry.cellWidthPx) - item.colSpan / 2f,
                                                rawRowFloat = (nextOffset.y / homeGeometry.cellHeightPx) - item.rowSpan / 2f,
                                                colSpan = item.colSpan.coerceAtMost(gridConfig.columns),
                                                rowSpan = item.rowSpan.coerceAtMost(gridConfig.rows),
                                                config = gridConfig
                                            )
                                            if (hoveredCell != nextCell) {
                                                hoveredCell = nextCell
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
                                                    val target = hoveredCell
                                                    val targetPage = pagerState.currentPage
                                                    if (target != null) {
                                                        val ok = onMoveWidgetWithDisplacement(item.id, targetPage, target.first, target.second)
                                                        if (!ok) {
                                                            Toast.makeText(context, context.getString(R.string.error_no_space_here), Toast.LENGTH_SHORT).show()
                                                        }
                                                    }
                                                }
                                                if (!homeDrag.crossScreenTransferInProgress) {
                                                    draggingHomeItem = null
                                                    hoveredCell = null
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
                                if (isEditingUi) {
                                    UiEditSelectionOverlay(
                                        selected = item.id in selectedItemIds,
                                        onClick = {
                                            selectedItemIds = if (item.id in selectedItemIds) {
                                                selectedItemIds - item.id
                                            } else {
                                                selectedItemIds + item.id
                                            }
                                        }
                                    )
                                }
                                if (isResizingThis) {
                                    val latestWidget by rememberUpdatedState(item)
                                    val handleColor = MaterialTheme.colorScheme.primary

                                    // Top-left ColorOS-style corner resize handle (superimposed on 2.dp border)
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopStart)
                                            .offset(x = (-3).dp, y = (-3).dp)
                                            .size(88.dp)
                                            .pointerInput(item.id, homeGeometry.cellWidthPx, homeGeometry.cellHeightPx, gridConfig) {
                                                var accDx = 0f
                                                var accDy = 0f
                                                detectDragGestures(
                                                    onDragStart = {
                                                        resizeHandleDragging = true
                                                        accDx = 0f
                                                        accDy = 0f
                                                        homeAux.widgetMenuTargetId = null
                                                    },
                                                    onDragEnd = { resizeHandleDragging = false },
                                                    onDragCancel = { resizeHandleDragging = false },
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
                                                            val newCol = (cur.col + deltaCols).coerceIn(0, rightEdge - 1)
                                                            val newRow = (cur.row + deltaRows).coerceIn(0, bottomEdge - 1)
                                                            val newColSpan = (rightEdge - newCol).coerceAtLeast(1)
                                                            val newRowSpan = (bottomEdge - newRow).coerceAtLeast(1)
                                                            if (newCol != cur.col || newRow != cur.row) {
                                                                val ok = onResizeWidgetBounds(
                                                                    cur.id,
                                                                    newCol,
                                                                    newRow,
                                                                    newColSpan,
                                                                    newRowSpan
                                                                )
                                                                if (ok) {
                                                                    accDx -= (newCol - cur.col) * cw
                                                                    accDy -= (newRow - cur.row) * ch
                                                                    if (hapticEnabled) {
                                                                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                                                    }
                                                                }
                                                            }
                                                        }
                                                    }
                                                )
                                            },
                                        contentAlignment = Alignment.TopStart
                                    ) {
                                        androidx.compose.foundation.Canvas(modifier = Modifier.size(48.dp)) {
                                            val pad = 4.dp.toPx()
                                            val r = 13.dp.toPx()
                                            val arm = 22.dp.toPx()
                                            val path = androidx.compose.ui.graphics.Path().apply {
                                                moveTo(pad, pad + r + arm)
                                                lineTo(pad, pad + r)
                                                arcTo(
                                                    rect = androidx.compose.ui.geometry.Rect(pad, pad, pad + r * 2f, pad + r * 2f),
                                                    startAngleDegrees = 180f,
                                                    sweepAngleDegrees = 90f,
                                                    forceMoveTo = false
                                                )
                                                lineTo(pad + r + arm, pad)
                                            }
                                            drawPath(
                                                path = path,
                                                color = handleColor,
                                                style = androidx.compose.ui.graphics.drawscope.Stroke(
                                                    width = 6.5.dp.toPx(),
                                                    cap = androidx.compose.ui.graphics.StrokeCap.Round
                                                )
                                            )
                                        }
                                    }

                                    // Bottom-right ColorOS-style corner resize handle (superimposed on 2.dp border)
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .offset(x = 3.dp, y = 3.dp)
                                            .size(88.dp)
                                            .pointerInput(item.id, homeGeometry.cellWidthPx, homeGeometry.cellHeightPx, gridConfig) {
                                                var accDx = 0f
                                                var accDy = 0f
                                                detectDragGestures(
                                                    onDragStart = {
                                                        resizeHandleDragging = true
                                                        accDx = 0f
                                                        accDy = 0f
                                                        homeAux.widgetMenuTargetId = null
                                                    },
                                                    onDragEnd = { resizeHandleDragging = false },
                                                    onDragCancel = { resizeHandleDragging = false },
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
                                                            val newColSpan = (cur.colSpan + deltaCols)
                                                                .coerceIn(1, (gridConfig.columns - cur.col).coerceAtLeast(1))
                                                            val newRowSpan = (cur.rowSpan + deltaRows)
                                                                .coerceIn(1, (gridConfig.rows - cur.row).coerceAtLeast(1))
                                                            if (newColSpan != cur.colSpan || newRowSpan != cur.rowSpan) {
                                                                val ok = onResizeWidget(cur.id, newColSpan, newRowSpan)
                                                                if (ok) {
                                                                    accDx -= (newColSpan - cur.colSpan) * cw
                                                                    accDy -= (newRowSpan - cur.rowSpan) * ch
                                                                    if (hapticEnabled) {
                                                                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                                                    }
                                                                }
                                                            }
                                                        }
                                                    }
                                                )
                                            },
                                        contentAlignment = Alignment.BottomEnd
                                    ) {
                                        androidx.compose.foundation.Canvas(modifier = Modifier.size(48.dp)) {
                                            val w = size.width
                                            val h = size.height
                                            val pad = 4.dp.toPx()
                                            val r = 13.dp.toPx()
                                            val arm = 22.dp.toPx()
                                            val path = androidx.compose.ui.graphics.Path().apply {
                                                moveTo(w - pad - r - arm, h - pad)
                                                lineTo(w - pad - r, h - pad)
                                                arcTo(
                                                    rect = androidx.compose.ui.geometry.Rect(
                                                        w - pad - r * 2f,
                                                        h - pad - r * 2f,
                                                        w - pad,
                                                        h - pad
                                                    ),
                                                    startAngleDegrees = 90f,
                                                    sweepAngleDegrees = -90f,
                                                    forceMoveTo = false
                                                )
                                                lineTo(w - pad, h - pad - r - arm)
                                            }
                                            drawPath(
                                                path = path,
                                                color = handleColor,
                                                style = androidx.compose.ui.graphics.drawscope.Stroke(
                                                    width = 6.5.dp.toPx(),
                                                    cap = androidx.compose.ui.graphics.StrokeCap.Round
                                                )
                                            )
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
                                            resizingWidgetId = null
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
                            val isBeingDragged = draggingHomeItem?.id == item.id
                            val displacedCell = tempDisplacements?.get(item.id)
                            val targetCol = displacedCell?.first ?: item.col
                            val targetRow = displacedCell?.second ?: item.row
                            val animOffsetX by animateDpAsState(
                                targetValue = cellWidthDp * targetCol,
                                animationSpec = if (item.id == lastDroppedItemId && displacedCell == null) snap() else MaterialTheme.motionScheme.defaultSpatialSpec(),
                                label = "pairX_${item.id}"
                            )
                            val animOffsetY by animateDpAsState(
                                targetValue = cellHeightDp * targetRow,
                                animationSpec = if (item.id == lastDroppedItemId && displacedCell == null) snap() else MaterialTheme.motionScheme.defaultSpatialSpec(),
                                label = "pairY_${item.id}"
                            )

                            val pairSwipeOffsetY = remember(item.id) { Animatable(0f) }
                            val pairMaxSwipePx = with(density) { 18.dp.toPx() }
                            val pairTriggerPx = with(density) { 26.dp.toPx() }

                            Box(
                                modifier = Modifier
                                    .offset(x = animOffsetX, y = animOffsetY)
                                    .graphicsLayer {
                                        if (homeDrag.incomingTransferItemId == item.id) {
                                                translationY = incomingTransferOffsetY.value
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
                                        isEditingUi,
                                        screenSettings.lockLayout,
                                        topApp,
                                        bottomApp,
                                        isDualScreenActive,
                                        screenSettings.pairSwipeGesturesEnabled
                                    ) {
                                        if (isEditingUi) return@pointerInput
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
                                                        val target = hoveredCell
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
                                                            lastDroppedItemId = item.id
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
                                                        draggingHomeItem = null
                                                        hoveredCell = null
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
                                                draggingHomeItem = item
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
                                                        hoveredCell = targetCell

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
                                if (!isBeingDragged) {
                                    Box(modifier = Modifier.graphicsLayer { translationY = pairSwipeOffsetY.value }) {
                                    AppPairGridIcon(
                                        folderShape = screenSettings.folderShape,
                                        pair = item,
                                        appsByComponent = appsByComponent,
                                        iconPackPackage = screenSettings.iconPackPackage,
                                        materialBgColor = materialBgColor,
                                        packVersion = packVersion,
                                        iconSize = fittedGridIconSize,
                                        showLabel = screenSettings.showIconLabels
                                    )
                                    }
                                }

                                if (isEditingUi) {
                                    UiEditSelectionOverlay(
                                        selected = item.id in selectedItemIds,
                                        onClick = {
                                            selectedItemIds = if (item.id in selectedItemIds) {
                                                selectedItemIds - item.id
                                            } else {
                                                selectedItemIds + item.id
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
                    }
                    }
                }
            }
        }

        }

        // Floating Folder Preview Bubble when dragging a shortcut (or app from drawer) over another shortcut/folder
        val draggedShortcutApp: AppInfo? = when {
            externalDraggedApp != null -> externalDraggedApp
            draggingHomeItem is HomeItem.Shortcut -> {
                val s = draggingHomeItem as HomeItem.Shortcut
                appsByComponent["${s.packageName}/${s.activityName}"]
            }
            else -> null
        }
        if (draggedShortcutApp != null && mergeTarget != null && hoveredCell != null) {
            val (tCol, tRow) = hoveredCell!!
            val previewApps = buildList {
                when (mergeTarget) {
                    is HomeItem.Shortcut -> {
                        appsByComponent["${mergeTarget.packageName}/${mergeTarget.activityName}"]?.let { add(it) }
                    }
                    is HomeItem.Folder -> {
                        mergeTarget.items.take(3).forEach { ref ->
                            appsByComponent[ref.componentKey]?.let { add(it) }
                        }
                    }
                    else -> {}
                }
                add(draggedShortcutApp)
            }

            var previewSize by remember { mutableStateOf(IntSize.Zero) }
            val previewWidth = with(density) { previewSize.width.toDp() }
            val previewHeight = with(density) { previewSize.height.toDp() }
            val gap = 4.dp
            val previewY = if (cellHeightDp * tRow >= previewHeight + gap) {
                cellHeightDp * tRow - previewHeight - gap
            } else {
                cellHeightDp * (tRow + 1) + gap
            }

            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                tonalElevation = 8.dp,
                shadowElevation = 10.dp,
                modifier = Modifier
                    .zIndex(25f)
                    .widthIn(max = gridWidthDp)
                    .onSizeChanged { previewSize = it }
                    .offset(
                        x = (cellWidthDp * tCol).coerceIn(0.dp, (gridWidthDp - previewWidth).coerceAtLeast(0.dp)),
                        y = previewY.coerceIn(0.dp, (gridHeightDp - previewHeight).coerceAtLeast(0.dp))
                    )
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    previewApps.forEach { pApp ->
                        val bmp = remember(pApp.componentKey, screenSettings.iconPackPackage, packVersion, materialBgColor) {
                            IconPackManager.resolveIcon(pApp, screenSettings.iconPackPackage, materialBgColor)
                        }
                        if (bmp != null) {
                            Image(
                                bitmap = bmp,
                                contentDescription = pApp.label,
                                modifier = Modifier.size(34.dp)
                            )
                        }
                    }
                }
            }
        }

        // Floating dragged item overlay (Shortcut, Folder, extracted from Folder, or dragged from App Drawer)
        val floatingApp: AppInfo? = when {
            externalDraggedApp != null -> externalDraggedApp
            homeDrag.dockDragEscaped -> homeDrag.dockDraggedApp
            folderDragOut != null -> folderDragOut!!.app
            draggingHomeItem is HomeItem.Shortcut -> {
                val s = draggingHomeItem as HomeItem.Shortcut
                appsByComponent["${s.packageName}/${s.activityName}"]
            }
            else -> null
        }

        if (floatingApp != null && (mergeTarget == null || homeDrag.hoverOpenedFolderId != null)) {
            Box(
                modifier = Modifier
                    .zIndex(20f)
                    .size(width = cellWidthDp, height = cellHeightDp)
                    .graphicsLayer {
                        translationX = homeDrag.dragFingerOffsetInGrid.x - homeGeometry.cellWidthPx / 2f
                        translationY = homeDrag.dragFingerOffsetInGrid.y - homeGeometry.cellHeightPx / 2f + (if (homeDrag.crossScreenTransferInProgress) crossScreenExitOffsetY.value else 0f)
                        scaleX = 1.14f
                        scaleY = 1.14f
                    },
                contentAlignment = Alignment.Center
            ) {
                ShortcutGridIcon(
                    app = floatingApp,
                    iconPackPackage = screenSettings.iconPackPackage,
                    materialBgColor = materialBgColor,
                    packVersion = packVersion,
                    iconSize = screenSettings.iconSizeDp.dp,
                    showLabel = screenSettings.showIconLabels
                )
            }
        } else if (draggingHomeItem is HomeItem.Folder) {
            val f = draggingHomeItem as HomeItem.Folder
            Box(
                modifier = Modifier
                    .zIndex(20f)
                    .size(width = cellWidthDp, height = cellHeightDp)
                    .graphicsLayer {
                        translationX = homeDrag.dragFingerOffsetInGrid.x - homeGeometry.cellWidthPx / 2f
                        translationY = homeDrag.dragFingerOffsetInGrid.y - homeGeometry.cellHeightPx / 2f + (if (homeDrag.crossScreenTransferInProgress) crossScreenExitOffsetY.value else 0f)
                        scaleX = 1.14f
                        scaleY = 1.14f
                    },
                contentAlignment = Alignment.Center
            ) {
                FolderGridIcon(
                    folder = f,
                    appsByComponent = appsByComponent,
                    iconPackPackage = screenSettings.iconPackPackage,
                    materialBgColor = materialBgColor,
                    packVersion = packVersion,
                    iconSize = screenSettings.iconSizeDp.dp,
                    folderShape = screenSettings.folderShape,
                    showLabel = screenSettings.showIconLabels
                )
            }
        } else if (draggingHomeItem is HomeItem.AppPair) {
            val p = draggingHomeItem as HomeItem.AppPair
            Box(
                modifier = Modifier
                    .zIndex(20f)
                    .size(width = cellWidthDp, height = cellHeightDp)
                    .graphicsLayer {
                        translationX = homeDrag.dragFingerOffsetInGrid.x - homeGeometry.cellWidthPx / 2f
                        translationY = homeDrag.dragFingerOffsetInGrid.y - homeGeometry.cellHeightPx / 2f + (if (homeDrag.crossScreenTransferInProgress) crossScreenExitOffsetY.value else 0f)
                        scaleX = 1.14f
                        scaleY = 1.14f
                    },
                contentAlignment = Alignment.Center
            ) {
                AppPairGridIcon(
                    folderShape = screenSettings.folderShape,
                    pair = p,
                    appsByComponent = appsByComponent,
                    iconPackPackage = screenSettings.iconPackPackage,
                    materialBgColor = materialBgColor,
                    packVersion = packVersion,
                    iconSize = screenSettings.iconSizeDp.dp,
                    showLabel = screenSettings.showIconLabels
                )
            }
        } else if (activeDraggedWidgetInfo != null) {
            val (_, wColSpan, wRowSpan) = activeDraggedWidgetInfo
            val valid = tempDisplacements != null
            val widgetLabel = when {
                externalDraggedWidget != null -> externalDraggedWidget.label
                draggingHomeItem is HomeItem.Widget -> {
                    val w = draggingHomeItem as HomeItem.Widget
                    remember(w.appWidgetId, context) {
                        widgetHostManager.getWidgetInfo(w.appWidgetId)?.loadLabel(context.packageManager)
                            ?: context.getString(R.string.widget_fallback_label)
                    }
                }
                else -> stringResource(R.string.widget_fallback_label)
            }
            val boxW = cellWidthDp * wColSpan
            val boxH = cellHeightDp * wRowSpan
            val boxWPx = homeGeometry.cellWidthPx * wColSpan
            val boxHPx = homeGeometry.cellHeightPx * wRowSpan

            val isLiveWidget = draggingHomeItem is HomeItem.Widget
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = when {
                    isLiveWidget && valid -> Color.Transparent
                    isLiveWidget && !valid -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.28f)
                    valid -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f)
                    else -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.85f)
                },
                border = androidx.compose.foundation.BorderStroke(
                    2.dp,
                    if (valid) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                ),
                shadowElevation = if (isLiveWidget) 0.dp else 12.dp,
                modifier = Modifier
                    .zIndex(22f)
                    .size(width = boxW, height = boxH)
                    .graphicsLayer {
                        translationX = homeDrag.dragFingerOffsetInGrid.x - boxWPx / 2f
                        translationY = homeDrag.dragFingerOffsetInGrid.y - boxHPx / 2f + (if (homeDrag.crossScreenTransferInProgress) crossScreenExitOffsetY.value else 0f)
                        scaleX = 1.03f
                        scaleY = 1.03f
                    }
            ) {
                when {
                    draggingHomeItem is HomeItem.Widget -> {
                        val w = draggingHomeItem as HomeItem.Widget
                        AndroidView(
                            factory = { ctx ->
                                // This is a second view of the same widget ID. Reporting its
                                // temporary drag size changes the provider options globally and
                                // can make the original switch to a smaller RemoteViews layout.
                                widgetHostManager.createHostView(w.appWidgetId, ctx) ?: View(ctx)
                            },
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 4.dp)
                        )
                    }
                    externalDraggedWidget?.preview != null -> {
                        Image(
                            bitmap = externalDraggedWidget.preview,
                            contentDescription = widgetLabel,
                            contentScale = androidx.compose.ui.layout.ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(8.dp)
                        )
                    }
                    else -> {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = widgetLabel,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (valid) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onErrorContainer,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${wColSpan}×${wRowSpan}",
                                style = MaterialTheme.typography.labelSmall,
                                color = (if (valid) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onErrorContainer).copy(alpha = 0.78f)
                            )
                        }
                    }
                }
            }
        }

        // Page indicator dots (only shown when > 1 page exists)
        if (pagerState.pageCount > 1) {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .offset {
                        val dockWidth = (homeGeometry.rootWidthPx - homeGeometry.gridWidthPx - 16.dp.toPx()).coerceAtLeast(0f)
                        val direction = if (!screenSettings.dockEnabled || screenSettings.dockStyle == com.pocketlauncher.data.DockStyle.PHONE) 0 else when (screenSettings.dockPosition) {
                            DockPosition.LEFT -> -1
                            DockPosition.RIGHT -> 1
                            else -> 0
                        }
                        IntOffset((direction * dockWidth / 2f).roundToInt(), 0)
                    }
                    .padding(bottom = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(pagerState.pageCount) { index ->
                    val selected = pagerState.currentPage == index
                    Box(
                        modifier = Modifier
                            .size(if (selected) 8.dp else 6.dp)
                            .clip(CircleShape)
                            .background(
                                if (selected) MaterialTheme.colorScheme.primary
                                else Color.White.copy(alpha = 0.4f)
                            )
                            .clickable {
                                coroutineScope.launch { pagerState.animateScrollToPage(index) }
                            }
                    )
                }
            }
        }
            } // end BoxWithConstraints
        } // end gridContent

        Column(modifier = contentModifier) {
            if (screenSettings.consoleStatusBar) {
            com.pocketlauncher.ui.components.ConsoleStatusBar(
                modifier = Modifier.blur(contextBlurRadius.dp)
            )
            }
            val bodyModifier = Modifier.weight(1f).fillMaxWidth()
            if (!screenSettings.dockEnabled) {
                gridContent(bodyModifier)
            } else {
                when ((if (screenSettings.dockStyle == com.pocketlauncher.data.DockStyle.PHONE) DockPosition.BOTTOM else screenSettings.dockPosition)) {
                    DockPosition.BOTTOM -> Column(modifier = bodyModifier) {
                        gridContent(Modifier.weight(1f).fillMaxWidth())
                        dockBlock(false)
                    }
                    DockPosition.TOP -> Column(modifier = bodyModifier) {
                        dockBlock(false)
                        gridContent(Modifier.weight(1f).fillMaxWidth())
                    }
                    DockPosition.LEFT -> Row(modifier = bodyModifier) {
                        dockBlock(true)
                        gridContent(Modifier.weight(1f).fillMaxHeight())
                    }
                    DockPosition.RIGHT -> Row(modifier = bodyModifier) {
                        gridContent(Modifier.weight(1f).fillMaxHeight())
                        dockBlock(true)
                    }
                }
            }
        }

        androidx.compose.animation.AnimatedVisibility(
            visible = homeAux.emptyCellMenuTarget != null,
            modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth(),
            enter = androidx.compose.animation.fadeIn() + androidx.compose.animation.slideInVertically { it / 2 },
            exit = androidx.compose.animation.fadeOut() + androidx.compose.animation.slideOutVertically { it / 2 }
        ) {
            val target = homeAux.emptyCellMenuTarget
            val footerScroll = rememberEditFooterScroll(gamepadDispatcher?.rightStickX ?: 0f, homeAux.confirmDeletePage != null)
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 14.dp)
                    .horizontalScroll(footerScroll),
                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (!screenSettings.lockLayout && target != null) {
                    EditFooterButton(focused = editBarFocus == 3, onClick = { dismissHomeEdit(); onRequestAddWidget(target.first, target.second, target.third) }) {
                        Icon(Icons.Rounded.Widgets, contentDescription = null); Spacer(Modifier.width(8.dp)); Text(stringResource(R.string.menu_add_widget))
                    }
                    EditFooterButton(focused = editBarFocus == 4, onClick = { SmartFolderUi.open(homeScreenKey, target); dismissHomeEdit() }) {
                        Icon(Icons.Rounded.Folder, contentDescription = null); Spacer(Modifier.width(8.dp)); Text(stringResource(R.string.smart_folder_add))
                    }
                    if (isDualScreenActive) EditFooterButton(focused = editBarFocus == 5, onClick = { dismissHomeEdit(); appPairCreateTarget = target }) {
                        Icon(Icons.Rounded.Apps, contentDescription = null); Spacer(Modifier.width(8.dp)); Text(stringResource(R.string.menu_add_app_pair))
                    }
                    val deleteScreenVisible = pageCount > 1 && pagerState.currentPage in 1 until pageCount
                    androidx.compose.animation.AnimatedVisibility(
                        visible = deleteScreenVisible,
                        enter = androidx.compose.animation.expandHorizontally(animationSpec = tween(260), expandFrom = Alignment.Start) + androidx.compose.animation.fadeIn(animationSpec = tween(160)),
                        exit = androidx.compose.animation.shrinkHorizontally(animationSpec = tween(260), shrinkTowards = Alignment.Start) + androidx.compose.animation.fadeOut(animationSpec = tween(120))
                    ) {
                        EditFooterButton(focused = editBarFocus == 6, onClick = { editBarFocus = -1; homeAux.confirmDeleteFocused = -1; homeAux.confirmDeletePage = pagerState.currentPage }) {
                            Icon(Icons.Rounded.DeleteSweep, contentDescription = null); Spacer(Modifier.width(8.dp)); Text(stringResource(R.string.menu_delete_screen))
                        }
                    }
                }
                EditFooterButton(focused = editBarFocus == 7, onClick = { dismissHomeEdit(); onOpenSettings() }) {
                    Icon(Icons.Rounded.Settings, contentDescription = null); Spacer(Modifier.width(8.dp)); Text(stringResource(R.string.menu_app_settings))
                }
            }
        }

        // Open Folder Overlay (anchored near folder icon with exact measured size; smooth fade/scale in place)
        val openFolder = homeItems.firstOrNull { it.id == openFolderId } as? HomeItem.Folder
        if (openFolder != null) {
            val isDraggingOut = folderDragOut != null && homeDrag.hoverOpenedFolderId != openFolder.id
            var folderSize by remember(openFolder.id) { mutableStateOf(IntSize.Zero) }
            var folderPanelBounds by remember(openFolder.id) { mutableStateOf(androidx.compose.ui.geometry.Rect.Zero) }
            var folderGridOrigin by remember(openFolder.id) { mutableStateOf(Offset.Zero) }
            var folderReorderTargetIndex by remember(openFolder.id) { mutableStateOf<Int?>(null) }
            val folderMenuBlur by animateDpAsState(
                targetValue = if (homeAux.folderItemMenuKey != null && !isAnyDragging) 10.dp else 0.dp,
                animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
                label = "folderMenuBlur"
            )
            val folderMenuDim by animateFloatAsState(
                targetValue = if (homeAux.folderItemMenuKey != null && !isAnyDragging) 0.26f else 0f,
                animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
                label = "folderMenuDim"
            )
            val isMeasured = folderSize != IntSize.Zero
            val openScale by animateFloatAsState(
                targetValue = if (isMeasured) 1f else 0.88f,
                animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
                label = "folder_open_scale"
            )
            val openAlpha by animateFloatAsState(
                targetValue = if (isMeasured && !isDraggingOut) 1f else 0f,
                animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
                label = "folder_open_alpha"
            )

            val padPx = with(density) { 8.dp.roundToPx() }
            val maxW = homeGeometry.gridWidthPx.toInt().coerceAtLeast(1)
            val maxH = homeGeometry.gridHeightPx.toInt().coerceAtLeast(1)

            val iconLeftPx = (homeGeometry.cellWidthPx * openFolder.col).toInt()
            val iconRightPx = (homeGeometry.cellWidthPx * (openFolder.col + 1)).toInt()
            val iconTopPx = (homeGeometry.cellHeightPx * openFolder.row).toInt()
            val iconBottomPx = (homeGeometry.cellHeightPx * (openFolder.row + 1)).toInt()

            val anchorXPx = if (!isMeasured) {
                iconLeftPx
            } else if (iconLeftPx + folderSize.width <= maxW - padPx) {
                iconLeftPx.coerceAtLeast(padPx)
            } else {
                (iconRightPx - folderSize.width).coerceIn(padPx, (maxW - folderSize.width - padPx).coerceAtLeast(padPx))
            }

            val spaceBelowPx = maxH - iconBottomPx
            val anchorYPx = if (!isMeasured) {
                iconBottomPx
            } else if (spaceBelowPx >= folderSize.height + padPx || spaceBelowPx >= iconTopPx) {
                iconBottomPx.coerceIn(padPx, (maxH - folderSize.height - padPx).coerceAtLeast(padPx))
            } else {
                (iconTopPx - folderSize.height).coerceIn(padPx, (maxH - folderSize.height - padPx).coerceAtLeast(padPx))
            }

            Box(
                modifier = Modifier
                    .zIndex(30f)
                    .fillMaxSize()
                    .alpha(if (isDraggingOut) 0f else 1f)
                    .clickable(
                        enabled = !isDraggingOut,
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { openFolderId = null }
                    )
            ) {
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = androidx.compose.ui.graphics.lerp(MaterialTheme.colorScheme.surfaceContainerHigh, Color.Black, folderMenuDim).copy(alpha = 0.92f),
                    tonalElevation = 8.dp,
                    shadowElevation = 16.dp,
                    modifier = Modifier
                        .offset { IntOffset(anchorXPx + (homeDrag.gridOriginInRoot.x - homeGeometry.rootOriginX).toInt(), anchorYPx + (homeDrag.gridOriginInRoot.y - homeGeometry.rootOriginY).toInt()) }
                        .onSizeChanged { folderSize = it }
                        .onGloballyPositioned { coords ->
                            folderPanelBounds = androidx.compose.ui.geometry.Rect(
                                coords.positionInRoot(),
                                androidx.compose.ui.geometry.Size(coords.size.width.toFloat(), coords.size.height.toFloat())
                            )
                            if (homeDrag.hoverOpenedFolderId == openFolder.id) homeDrag.hoverFolderBounds = folderPanelBounds
                        }
                        .graphicsLayer {
                            scaleX = openScale
                            scaleY = openScale
                            alpha = openAlpha
                        }
                        .widthIn(min = 190.dp, max = 340.dp)
                        .clickable(
                            enabled = !isDraggingOut,
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {}
                        )
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        var titleText by remember(openFolder.id, openFolder.title) {
                            mutableStateOf(openFolder.title)
                        }
                        Box(Modifier.fillMaxWidth()
                            .blur(folderMenuBlur, edgeTreatment = androidx.compose.ui.draw.BlurredEdgeTreatment.Unbounded)) {
                        BasicTextField(
                            value = titleText,
                            onValueChange = {
                                titleText = it
                                onRenameFolder(openFolder.id, it)
                            },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.titleMedium.copy(
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center,
                                fontWeight = FontWeight.Medium
                            ),
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 12.dp)
                        )

                        if (openFolder.smartCategory != null) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = stringResource(R.string.smart_folder_add), tint = MaterialTheme.colorScheme.primary, modifier = Modifier.align(Alignment.TopEnd).size(16.dp))
                            com.pocketlauncher.data.AppCategory.entries.firstOrNull { it.name == openFolder.smartCategory }?.let { category ->
                                Icon(category.icon, contentDescription = stringResource(category.labelRes), tint = MaterialTheme.colorScheme.primary, modifier = Modifier.align(Alignment.TopStart).size(16.dp))
                            }
                        }
                        }

                        val previewInsert = if (homeDrag.hoverOpenedFolderId == openFolder.id) homeDrag.hoverFolderInsertIndex else null
                        val previewCount = openFolder.items.size + if (previewInsert != null) 1 else 0
                        val folderCols = if (LauncherSettings.prefs.value.deviceType == com.pocketlauncher.data.DeviceType.PHONE) 3 else 4
                        val pageCountInFolder = ((previewCount + 11) / 12).coerceAtLeast(1)
                        val folderPage = FolderPageUi.get(openFolder.id).coerceIn(0, pageCountInFolder - 1)
                        val pageItemsCount = (previewCount - folderPage * 12).coerceIn(0, 12)
                        val rowCount = ((pageItemsCount + folderCols - 1) / folderCols).coerceAtLeast(1)
                        val columnCount = pageItemsCount.coerceAtMost(folderCols).coerceAtLeast(1)
                        val cellPitchX = 78.dp
                        val cellPitchY = 86.dp
                        val folderGridWidth = 68.dp * columnCount + 10.dp * (columnCount - 1)
                        val folderGridHeight = 76.dp * rowCount + 10.dp * (rowCount - 1)
                        Box(Modifier.width(folderGridWidth).height(folderGridHeight).pointerInput(openFolder.id, folderPage, pageCountInFolder) {
                            var horizontal = 0f
                            detectHorizontalDragGestures(
                                onHorizontalDrag = { change, amount -> horizontal += amount; change.consume() },
                                onDragEnd = {
                                    val next = when { horizontal < -with(density) { 40.dp.toPx() } -> folderPage + 1; horizontal > with(density) { 40.dp.toPx() } -> folderPage - 1; else -> folderPage }
                                    FolderPageUi.set(openFolder.id, next.coerceIn(0, pageCountInFolder - 1)); horizontal = 0f
                                }, onDragCancel = { horizontal = 0f }
                            )
                        }.onGloballyPositioned {
                            folderGridOrigin = it.positionInRoot()
                            if (homeDrag.hoverOpenedFolderId == openFolder.id) homeDrag.hoverFolderGridOrigin = it.positionInRoot()
                        }) {
                            openFolder.items.forEachIndexed { itemIndex, ref ->
                                key(ref.componentKey) {
                                val displayIndex = if (previewInsert != null && itemIndex >= previewInsert) itemIndex + 1 else itemIndex
                                if (displayIndex / 12 == folderPage) {
                                        val localIndex = displayIndex % 12
                                        val colIdx = localIndex % folderCols
                                        val rowIdx = localIndex / folderCols
                                        val targetX = cellPitchX * colIdx
                                        val targetY = cellPitchY * rowIdx
                                        val animatedX by animateDpAsState(
                                            targetValue = targetX,
                                            animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
                                            label = "folderItemX_${ref.componentKey}"
                                        )
                                        val animatedY by animateDpAsState(
                                            targetValue = targetY,
                                            animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
                                            label = "folderItemY_${ref.componentKey}"
                                        )
                                        val app = appsByComponent[ref.componentKey]
                                        if (app != null) {
                                            var itemOriginInRoot by remember { mutableStateOf(Offset.Zero) }
                                            val isFolderItemFocused = folderGamepadFocus && focusedFolderIndex == itemIndex
                                            Box(
                                                modifier = Modifier
                                                    .offset(x = animatedX, y = animatedY)
                                                    .size(width = 68.dp, height = 76.dp)
                                                    .graphicsLayer { alpha = if (folderDragCurrentIndex == itemIndex) 0f else 1f }
                                                    .then(
                                                        if (isFolderItemFocused) {
                                                            Modifier
                                                                .background(
                                                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                                                                    RoundedCornerShape(14.dp)
                                                                )
                                                                .border(
                                                                    2.dp,
                                                                    MaterialTheme.colorScheme.primary,
                                                                    RoundedCornerShape(14.dp)
                                                                )
                                                        } else {
                                                            Modifier
                                                        }
                                                    )
                                                    .onGloballyPositioned { coords ->
                                                        itemOriginInRoot = coords.positionInRoot()
                                                    }
                                                    .then(
                                                        if ((folderReorderTargetIndex == itemIndex && itemIndex != folderDragOut?.itemIndex) ||
                                                            (homeDrag.hoverOpenedFolderId == openFolder.id && homeDrag.hoverFolderInsertIndex == itemIndex)) {
                                                            Modifier.border(2.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(14.dp))
                                                        } else Modifier
                                                    )
                                                    .pointerInput(openFolder.id, gridConfig) {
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
                                                                    val rem = (longPressTimeout - (android.os.SystemClock.uptimeMillis() - downTime))
                                                                        .coerceAtLeast(1L)
                                                                    val timed = withTimeoutOrNull(rem) {
                                                                        awaitPointerEvent(PointerEventPass.Main)
                                                                    }
                                                                    if (timed == null) {
                                                                        longPressTriggered = true
                                                                        homeAux.folderItemMenuKey = ref.componentKey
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
                                                                    if (!longPressTriggered) {
                                                                        openFolderId = null
                                                                        onLaunchApp(app)
                                                                    } else if (draggingOut && !homeDrag.crossScreenDropCompleted) {
                                                                        val target = hoveredCell
                                                                        val dropPage = pagerState.currentPage
                                                                        if (homeDrag.hoverOpenedFolderId == openFolder.id && homeDrag.hoverFolderBounds.contains(homeDrag.hoverFolderFinger)) {
                                                                            val insertAt = (homeDrag.hoverFolderInsertIndex ?: currentFolderIndex).coerceIn(0, openFolder.items.lastIndex)
                                                                            homeDrag.hoverOpenedFolderId = null
                                                                            homeDrag.hoverFolderInsertIndex = null
                                                                            folderDragOut = null
                                                                            latestReorderFolderItem(openFolder.id, currentFolderIndex, insertAt)
                                                                        } else if (target != null &&
                                                                            HomeGridRepository.canPlaceItem(
                                                                                latestHomeItems,
                                                                                "",
                                                                                dropPage,
                                                                                target.first,
                                                                                target.second,
                                                                                gridConfig,
                                                                                1,
                                                                                1
                                                                            )
                                                                        ) {
                                                                            onExtractFromFolder(
                                                                                openFolder.id,
                                                                            currentFolderIndex,
                                                                                dropPage,
                                                                                target.first,
                                                                                target.second
                                                                            )
                                                                        }
                                                                        if (homeDrag.hoverOpenedFolderId != null || folderDragOut != null) openFolderId = null
                                                                    }
                                                                    if (draggingOut) clearContextPopups()
                                                                    if (!homeDrag.crossScreenTransferInProgress) {
                                                                        folderDragOut = null
                                                                        hoveredCell = null
                                                                        homeDrag.edgeDirection = 0
                                                                        homeDrag.oppositeDropDirection = 0
                                                                        homeDrag.crossScreenDropCompleted = false
                                                                    }
                                                                    break
                                                                }

                                                                val delta = change.positionChange()
                                                                if (!longPressTriggered) {
                                                                    preDrag += delta
                                                                    if (hypot(preDrag.x, preDrag.y) > touchSlop) {
                                                                        break
                                                                    }
                                                                } else if (delta != Offset.Zero) {
                                                                    change.consume()
                                                                    postDrag += delta
                                                                    if (hypot(postDrag.x, postDrag.y) > touchSlop) homeAux.folderItemMenuKey = null
                                                                    val fingerInRoot = itemOriginInRoot + change.position
                                                                    val insideFolder = folderPanelBounds.contains(fingerInRoot)
                                                                    folderDragFingerRoot = fingerInRoot
                                                                    val targetIndex = if (insideFolder) {
                                                                        val local = fingerInRoot - folderGridOrigin
                                                                        val pitchX = with(density) { cellPitchX.toPx() }
                                                                        val pitchY = with(density) { cellPitchY.toPx() }
                                                                        val col = (local.x / pitchX).toInt()
                                                                        val row = (local.y / pitchY).toInt()
                                                                        val index = folderPage * 12 + row * folderCols + col
                                                                        index.takeIf { local.x >= 0f && local.y >= 0f && col in 0 until folderCols && row in 0..2 && it in openFolder.items.indices && it != currentFolderIndex }
                                                                    } else null
                                                                    folderReorderTargetIndex = targetIndex
                                                                    if (insideFolder && targetIndex != null && targetIndex != currentFolderIndex) {
                                                                        latestReorderFolderItem(openFolder.id, currentFolderIndex, targetIndex)
                                                                        currentFolderIndex = targetIndex
                                                                        folderDragCurrentIndex = targetIndex
                                                                        if (hapticEnabled) view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                                                    }
                                                                    if (!draggingOut && insideFolder && hypot(postDrag.x, postDrag.y) > touchSlop) {
                                                                        folderInternalDragApp = app
                                                                        folderDragCurrentIndex = currentFolderIndex
                                                                    }
                                                                    if (!draggingOut && !insideFolder && hypot(postDrag.x, postDrag.y) > touchSlop) {
                                                                        draggingOut = true
                                                                        folderReorderTargetIndex = null
                                                                        folderInternalDragApp = null
                                                                        folderDragFingerRoot = null
                                                                        folderDragCurrentIndex = -1
                                                                        homeDrag.crossScreenDropCompleted = false
                                                                        homeDrag.oppositeDropDirection = 0
                                                                        folderDragOut = FolderDragOutState(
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
                                                                            val finger = homeDrag.gridOriginInRoot + homeDrag.dragFingerOffsetInGrid
                                                                            updateHoverFolderDrag(finger)
                                                                        }

                                                                        homeDrag.edgeDirection = computeEdgeDirection(homeDrag.gridOriginInRoot.x + fx)
                                                                        homeDrag.oppositeDropDirection = computeOppositeDropDirection(homeDrag.gridOriginInRoot.y + fy)

                                                                        val targetCol = (fx / homeGeometry.cellWidthPx)
                                                                            .toInt()
                                                                            .coerceIn(0, gridConfig.columns - 1)
                                                                        val targetRow = (fy / homeGeometry.cellHeightPx)
                                                                            .toInt()
                                                                            .coerceIn(0, gridConfig.rows - 1)
                                                                        val targetCell = targetCol to targetRow
                                                                        hoveredCell = targetCell

                                                                        if (targetCell != lastSnappedCell) {
                                                                            lastSnappedCell = targetCell
                                                                            if (hapticEnabled &&
                                                                                HomeGridRepository.canPlaceItem(
                                                                                    homeItems,
                                                                                    "",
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
                                                            } finally {
                                                                folderDragOut = null
                                                                homeDrag.hoverOpenedFolderId = null
                                                                homeDrag.hoverFolderInsertIndex = null
                                                                folderReorderTargetIndex = null
                                                                folderInternalDragApp = null
                                                                folderDragFingerRoot = null
                                                                folderDragCurrentIndex = -1
                                                                hoveredCell = null
                                                                homeDrag.edgeDirection = 0
                                                            }
                                                        }
                                                    },
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Box(Modifier
                                                    .blur(if (homeAux.folderItemMenuKey != ref.componentKey) folderMenuBlur else 0.dp, edgeTreatment = androidx.compose.ui.draw.BlurredEdgeTreatment.Unbounded)) {
                                                ShortcutGridIcon(
                                                    app = app,
                                                    iconPackPackage = screenSettings.iconPackPackage,
                                                    materialBgColor = materialBgColor,
                                                    packVersion = packVersion,
                                                    iconSize = 44.dp,
                                                    showLabel = true,
                                                    labelColor = MaterialTheme.colorScheme.onSurface,
                                                    labelOverride = ref.customLabel,
                                                    iconOverride = rememberFolderCustomIcon(ref)
                                                )
                                                }
                                                if (homeAux.folderItemMenuKey == ref.componentKey) {
                                                    FolderItemPopup(
                                                        app = app, label = ref.customLabel ?: app.label,
                                                        isSecondaryScreen = isSecondaryScreen,
                                                        hasSecondaryDisplay = isDualScreenActive,
                                                        gamepadFocus = gamepadDispatcher?.usingGamepad == true,
                                                        lockLayout = screenSettings.lockLayout,
                                                        preferredScreen = preferredScreenByPackage[app.packageName],
                                                        onLaunchShortcut = { pkg, id -> onLaunchPinnedShortcut(pkg, id, false) },
                                                        onEdit = { editingFolderShortcut = openFolder.id to ref },
                                                        onRemove = if (openFolder.smartCategory == null) ({ HomeGridRepository.removeFolderShortcut(context, homeScreenKey, openFolder.id, ref.componentKey) }) else null,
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
                        if (pageCountInFolder > 1) {
                            Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                repeat(pageCountInFolder) { page ->
                                    Box(Modifier.size(if (page == folderPage) 8.dp else 6.dp).clip(CircleShape).background(if (page == folderPage) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = .4f)).clickable { FolderPageUi.set(openFolder.id, page) })
                                }
                            }
                        }
                    }
                }
            }
        }

        if (folderInternalDragApp != null && folderDragFingerRoot != null && folderDragOut == null) {
            val fingerInGrid = folderDragFingerRoot!! - Offset(homeGeometry.rootOriginX, homeGeometry.rootOriginY)
            Box(
                modifier = Modifier
                    .zIndex(45f)
                    .size(width = 68.dp, height = 76.dp)
                    .graphicsLayer {
                        translationX = fingerInGrid.x - with(density) { 34.dp.toPx() }
                        translationY = fingerInGrid.y - with(density) { 38.dp.toPx() }
                    },
                contentAlignment = Alignment.Center
            ) {
                ShortcutGridIcon(
                    app = folderInternalDragApp,
                    iconPackPackage = screenSettings.iconPackPackage,
                    materialBgColor = materialBgColor,
                    packVersion = packVersion,
                    iconSize = screenSettings.iconSizeDp.dp,
                    showLabel = true
                )
            }
        }
        val shortcutOverFolder = draggingHomeItem as? HomeItem.Shortcut
        if (homeDrag.hoverOpenedFolderId != null && (shortcutOverFolder != null || folderDragOut != null)) {
            val draggedApp = shortcutOverFolder?.let { appsByComponent["${it.packageName}/${it.activityName}"] } ?: folderDragOut?.app
            Box(
                modifier = Modifier.zIndex(46f)
                    .size(68.dp, 76.dp)
                    .graphicsLayer {
                        translationX = homeDrag.gridOriginInRoot.x - homeGeometry.rootOriginX + homeDrag.dragFingerOffsetInGrid.x - with(density) { 34.dp.toPx() }
                        translationY = homeDrag.gridOriginInRoot.y - homeGeometry.rootOriginY + homeDrag.dragFingerOffsetInGrid.y - with(density) { 38.dp.toPx() }
                    },
                contentAlignment = Alignment.Center
            ) {
                ShortcutGridIcon(draggedApp, screenSettings.iconPackPackage, materialBgColor, packVersion, 44.dp, true)
            }
        }

        // UI Edit Mode bar (Group in folder / Delete / Done)
        if (isEditingUi) {
            val selectedItems = homeItems.filter { it.id in selectedItemIds }
            val hasUnsupportedFolderItem = selectedItems.any { (it !is HomeItem.Shortcut && it !is HomeItem.Folder) || (it is HomeItem.Folder && it.smartCategory != null) }
            val canGroupInFolder = selectedItems.size >= 2 && !hasUnsupportedFolderItem
            val canDelete = selectedItems.isNotEmpty()

            EditSelectionBar(
                focused = editBarFocus,
                canGroup = canGroupInFolder,
                canDelete = canDelete,
                onGroup = { onGroupIntoFolder(selectedItemIds); selectedItemIds = emptySet(); if (homeAux.emptyCellMenuTarget == null) isEditingUi = false },
                onDelete = { selectedItems.forEach { onRemoveItem(it) }; selectedItemIds = emptySet(); if (homeAux.emptyCellMenuTarget == null) isEditingUi = false },
                onDone = { dismissHomeEdit() },
                modifier = Modifier.align(Alignment.CenterEnd).padding(end = 4.dp)
            )
        }

        editingFolderShortcut?.let { (folderId, ref) ->
            com.pocketlauncher.ui.components.EditShortcutDialog(
                shortcut = HomeItem.Shortcut(packageName = ref.packageName, activityName = ref.activityName, label = ref.label, col = 0, row = 0, customLabel = ref.customLabel, customIconPack = ref.customIconPack, customIconDrawable = ref.customIconDrawable),
                onSave = { label, pack, drawable -> HomeGridRepository.updateFolderShortcut(context, homeScreenKey, folderId, ref.copy(customLabel = label, customIconPack = pack, customIconDrawable = drawable)) },
                onDismiss = { editingFolderShortcut = null }
            )
        }

        // Edit individual shortcut label & custom icon dialog
        editingShortcutTarget?.let { target ->
            com.pocketlauncher.ui.components.EditShortcutDialog(
                shortcut = target,
                onSave = { customLabel, customPack, customDrawable ->
                    onUpdateShortcutCustomization(
                        target.id,
                        customLabel,
                        customPack,
                        customDrawable
                    )
                },
                onDismiss = { editingShortcutTarget = null }
            )
        }

        // Confirmation dialog for deleting a folder
        confirmDeleteFolder?.let { folderToDelete ->
            CompactDialog(
                onDismissRequest = { confirmDeleteFolder = null },
                dimBehind = false,
                title = {
                    Text(
                        text = stringResource(R.string.delete_folder_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                },
                content = {
                    Text(
                        text = stringResource(R.string.delete_folder_message),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                footer = {
                    CompactDialogButton(onClick = { confirmDeleteFolder = null }) {
                        Text(stringResource(R.string.action_cancel))
                    }
                    CompactDialogButton(
                        onClick = {
                            confirmDeleteFolder = null
                            onRemoveItem(folderToDelete)
                        },
                        colors = ButtonDefaults.textButtonColors(
                            contentColor = MaterialTheme.colorScheme.error
                        )
                    ) {
                        Text(stringResource(R.string.action_delete))
                    }
                }
            )
        }

        // Confirmation dialog for deleting a page
        homeAux.confirmDeletePage?.let { pageToDelete ->
            CompactDialog(
                onDismissRequest = { homeAux.confirmDeletePage = null },
                title = {
                    Text(
                        text = stringResource(R.string.delete_screen_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                },
                content = {
                    Text(
                        text = stringResource(R.string.delete_screen_message),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                footer = {
                    CompactDialogButton(onClick = { homeAux.confirmDeletePage = null }, modifier = if (gamepadDispatcher?.usingGamepad == true && homeAux.confirmDeleteFocused == 0) Modifier.border(2.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(12.dp)) else Modifier) {
                        Text(stringResource(R.string.action_cancel))
                    }
                    CompactDialogButton(
                        modifier = if (gamepadDispatcher?.usingGamepad == true && homeAux.confirmDeleteFocused == 1) Modifier.border(2.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(12.dp)) else Modifier,
                        onClick = {
                            homeAux.confirmDeletePage = null
                            onRemovePage(pageToDelete)
                        },
                        colors = ButtonDefaults.textButtonColors(
                            contentColor = MaterialTheme.colorScheme.error
                        )
                    ) {
                        Text(stringResource(R.string.action_delete))
                    }
                }
            )
        }

        // Confirm unlock layout dialog on double-press Select
        if (confirmUnlockLayoutDialog) {
            CompactDialog(
                onDismissRequest = { confirmUnlockLayoutDialog = false },
                title = {
                    Text(
                        text = stringResource(R.string.unlock_layout_dialog_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                },
                content = {
                    Text(
                        text = stringResource(R.string.unlock_layout_dialog_message),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                footer = {
                    CompactDialogButton(onClick = { confirmUnlockLayoutDialog = false }) {
                        Text(stringResource(R.string.action_cancel))
                    }
                    CompactDialogButton(
                        onClick = {
                            confirmUnlockLayoutDialog = false
                            onUnlockLayout()
                            isEditingUi = true
                            selectedItemIds = emptySet()
                        }
                    ) {
                        Text(stringResource(R.string.action_enable))
                    }
                }
            )
        }

        SmartFolderPickerHost(homeScreenKey, gridConfig)

        // Create App Pair dialog
        appPairCreateTarget?.let { (page, col, row) ->
            com.pocketlauncher.ui.components.CreateAppPairDialog(
                apps = apps,
                iconPackPackage = screenSettings.iconPackPackage,
                materialBgColor = materialBgColor,
                packVersion = packVersion,
                onConfirm = { topApp, bottomApp, label ->
                    onAddAppPair(topApp, bottomApp, label, page, col, row)
                },
                onDismiss = { appPairCreateTarget = null }
            )
        }

        AppPairEditDialogHost(
            pairId = AppPairEditState.get(homeScreenKey), homeItems = homeItems, isDualScreenActive = isDualScreenActive,
            apps = apps, iconPackPackage = screenSettings.iconPackPackage, materialBgColor = materialBgColor,
            packVersion = packVersion, screenKey = homeScreenKey, onDismiss = { AppPairEditState.clear(homeScreenKey) }
        )

        // Dock app picker dialog when tapping an empty dock slot
        homeAux.dockPickerSlot?.let { slot ->
            DockAppPickerDialog(
                apps = apps,
                iconPackPackage = screenSettings.iconPackPackage,
                materialBgColor = materialBgColor,
                packVersion = packVersion,
                onSelectApp = { app ->
                    onSetDockItem(slot, app)
                    homeAux.dockPickerSlot = null
                },
                onDismiss = { homeAux.dockPickerSlot = null }
            )
        }

        if (isDualScreenActive && !isPreviewMode &&
            (draggingHomeItem != null || folderDragOut != null)
        ) {
            val dropZoneShape = if (isSecondaryScreen) {
                RoundedCornerShape(topStart = 0.dp, topEnd = 0.dp, bottomEnd = 16.dp, bottomStart = 16.dp)
            } else {
                RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp, bottomEnd = 0.dp, bottomStart = 0.dp)
            }
            val borderColor = MaterialTheme.colorScheme.primary.copy(alpha = oppositeZoneAlpha)
            val labelRes = if (isSecondaryScreen) {
                R.string.drop_zone_move_to_top
            } else {
                R.string.drop_zone_move_to_bottom
            }
            Box(
                modifier = Modifier
                    .align(if (isSecondaryScreen) Alignment.TopCenter else Alignment.BottomCenter)
                    .zIndex(40f)
                    .width(homeGeometry.gridWidthDpState)
                    .height(homeGeometry.cellHeightDpState / 2f)
                    .drawWithContent {
                        drawContent()
                        val strokeWidth = 1.dp.toPx()
                        val radius = 16.dp.toPx().coerceAtMost(size.height / 2f).coerceAtMost(size.width / 2f)
                        val control = radius * 0.55228475f
                        val borderPath = androidx.compose.ui.graphics.Path().apply {
                            if (isSecondaryScreen) {
                                moveTo(0f, 0f)
                                lineTo(0f, size.height - radius)
                                cubicTo(0f, size.height - radius + control, radius - control, size.height, radius, size.height)
                                lineTo(size.width - radius, size.height)
                                cubicTo(size.width - radius + control, size.height, size.width, size.height - radius + control, size.width, size.height - radius)
                                lineTo(size.width, 0f)
                            } else {
                                moveTo(0f, size.height)
                                lineTo(0f, radius)
                                cubicTo(0f, radius - control, radius - control, 0f, radius, 0f)
                                lineTo(size.width - radius, 0f)
                                cubicTo(size.width - radius + control, 0f, size.width, radius - control, size.width, radius)
                                lineTo(size.width, size.height)
                            }
                        }
                        drawPath(borderPath, borderColor, style = androidx.compose.ui.graphics.drawscope.Stroke(width = strokeWidth))
                    }
                    .clip(dropZoneShape)
                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = oppositeZoneAlpha)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(labelRes),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun PixelDock(
    dockItems: Map<Int, FolderItemRef>,
    baseDockItems: Map<Int, FolderItemRef>,
    appsByComponent: Map<String, AppInfo>,
    slotCount: Int,
    dockIconSizeDp: Int = 42,
    dockBackgroundAlpha: Float,
    isVertical: Boolean,
    phoneStyle: Boolean,
    iconPackPackage: String?,
    materialBgColor: Int,
    packVersion: Int,
    isSecondaryScreen: Boolean,
    hasSecondaryDisplay: Boolean,
    iconSwipeGesturesEnabled: Boolean = true,
    hapticEnabled: Boolean = true,
    dockMenuSlot: Int?,
    dockDragSourceSlot: Int?,
    dockDragEscaped: Boolean,
    dockDropTargetSlot: Int?,
    homeShortcutDragActive: Boolean,
    dockDraggedApp: AppInfo?,
    dockDraggedRootPosition: Offset,
    focusedDockSlot: Int?,
    lockLayout: Boolean = false,
    preferredScreenByPackage: Map<String, String> = emptyMap(),
    onChangePreferredScreen: (AppInfo, Int) -> Unit = { _, _ -> },
    blurExemptSlot: Int? = null,
    onSlotTap: (slot: Int, app: AppInfo?) -> Unit,
    onSlotLongPress: (slot: Int, app: AppInfo?) -> Unit,
    onDockSlotBounds: (Int, androidx.compose.ui.geometry.Rect) -> Unit,
    onDockBounds: (androidx.compose.ui.geometry.Rect) -> Unit,
    onDockDragStart: (Int, AppInfo?, Offset) -> Unit,
    onDockDragMove: (Offset) -> Unit,
    onDockDragEnd: () -> Unit,
    onDismissDockMenu: () -> Unit,
    onOpenOpposite: (AppInfo) -> Unit,
    onLaunchNativeShortcut: (packageName: String, shortcutId: String) -> Unit = { _, _ -> },
    onUninstallApp: (AppInfo) -> Unit,
    onRemoveDockSlot: (Int) -> Unit
) {
    val context = LocalContext.current
    val view = LocalView.current
    val density = LocalDensity.current
    val dockScope = rememberCoroutineScope()
    val maxSwipeTravelPx = with(density) { 16.dp.toPx() }
    val swipeTriggerPx = with(density) { 24.dp.toPx() }
    val dockReorderMotionSpec = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()
    var dockRootOrigin by remember { mutableStateOf(Offset.Zero) }

    BoxWithConstraints(
        modifier = (if (isVertical) {
            Modifier
                .fillMaxHeight()
                .padding(horizontal = 8.dp, vertical = 12.dp)
        } else {
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        }).onGloballyPositioned { coords ->
            dockRootOrigin = coords.positionInRoot()
            onDockBounds(androidx.compose.ui.geometry.Rect(coords.positionInRoot(), androidx.compose.ui.geometry.Size(coords.size.width.toFloat(), coords.size.height.toFloat())))
        },
        contentAlignment = Alignment.Center
    ) {
        val availableLength = if (isVertical) maxHeight else maxWidth
        val resolvedDockIconSizeDp = fitDockIconSize(dockIconSizeDp, availableLength.value, slotCount, isVertical, phoneStyle)
        Surface(
            shape = RoundedCornerShape(if (phoneStyle) 32.dp else 26.dp),
            modifier = if (phoneStyle) Modifier.fillMaxWidth() else Modifier,
            color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = dockBackgroundAlpha),
            tonalElevation = 0.dp,
            shadowElevation = 0.dp
        ) {
            val slotsContent: @Composable () -> Unit = {
                for (slot in 0 until slotCount) {
                    val ref = dockItems[slot]
                    val app = ref?.let { appsByComponent[it.componentKey] }
                    val baseApp = baseDockItems[slot]?.let { appsByComponent[it.componentKey] }
                    val visualSourceSlot = app?.let { displayed ->
                        baseDockItems.entries.firstOrNull { it.value.componentKey == displayed.componentKey }?.key
                    }
                    val slotMovement = remember(slot) { Animatable(0f) }
                    val slotPitchPx = with(density) {
                        (resolvedDockIconSizeDp + if (isVertical) 14 else 16).dp.toPx()
                    }
                    val slotStartOffset = visualSourceSlot?.let { source ->
                        (source - slot) * slotPitchPx
                    } ?: 0f
                    LaunchedEffect(app?.componentKey, visualSourceSlot, dockDragSourceSlot, dockDropTargetSlot) {
                        if (visualSourceSlot != null && visualSourceSlot != slot && dockDragSourceSlot != null) {
                            slotMovement.snapTo(slotStartOffset)
                            slotMovement.animateTo(
                                0f,
                                animationSpec = dockReorderMotionSpec
                            )
                        } else {
                            slotMovement.snapTo(0f)
                        }
                    }
                    val bmp = if (app != null) {
                        remember(app.componentKey, iconPackPackage, packVersion, materialBgColor) {
                            IconPackManager.resolveIcon(app, iconPackPackage, materialBgColor)
                        }
                    } else {
                        null
                    }

                    val dockSwipeOffsetY = remember(slot) { Animatable(0f) }
                    var slotOriginInRoot by remember(slot) { mutableStateOf(Offset.Zero) }

                    Box(
                        modifier = Modifier
                            .size((resolvedDockIconSizeDp + 6).dp)
                            .blur(if (blurExemptSlot != null && blurExemptSlot != slot) 10.dp else 0.dp)
                            .graphicsLayer {
                                translationY = dockSwipeOffsetY.value
                                if (dockDragSourceSlot == slot && app?.componentKey == dockDraggedApp?.componentKey) alpha = 0f
                            }
                            .clip(RoundedCornerShape(14.dp))
                            .onGloballyPositioned { coords ->
                                slotOriginInRoot = coords.positionInRoot()
                                onDockSlotBounds(slot, androidx.compose.ui.geometry.Rect(coords.positionInRoot(), androidx.compose.ui.geometry.Size(coords.size.width.toFloat(), coords.size.height.toFloat())))
                            }
                            .then(
                                if (focusedDockSlot == slot) {
                                    Modifier
                                        .background(
                                            MaterialTheme.colorScheme.primary.copy(alpha = 0.18f),
                                            RoundedCornerShape(14.dp)
                                        )
                                        .border(
                                            2.dp,
                                            MaterialTheme.colorScheme.primary,
                                            RoundedCornerShape(14.dp)
                                        )
                                } else {
                                    Modifier
                                }
                            )
                            .then(
                                if (dockDropTargetSlot == slot && ((dockDragSourceSlot != null && dockDragSourceSlot != slot) || homeShortcutDragActive)) {
                                    Modifier.border(2.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(14.dp))
                                } else Modifier
                            )
                            .then(
                                if (baseApp != null && hasSecondaryDisplay && iconSwipeGesturesEnabled) {
                                    Modifier.pointerInput(
                                        slot,
                                        baseApp.componentKey,
                                        isSecondaryScreen,
                                        hapticEnabled
                                    ) {
                                        val expectedDirSign = if (isSecondaryScreen) -1f else 1f
                                        awaitEachGesture {
                                            val down = awaitFirstDown(requireUnconsumed = false)
                                            val touchSlop = viewConfiguration.touchSlop
                                            var dragTotal = Offset.Zero
                                            var activeSwipe = false
                                            var hapticFired = false
                                            var effectiveDist = 0f

                                            while (true) {
                                                val event = awaitPointerEvent(PointerEventPass.Main)
                                                val change = event.changes.firstOrNull { it.id == down.id }
                                                if (change == null || !change.pressed) {
                                                    if (activeSwipe) {
                                                        val launch = effectiveDist >= swipeTriggerPx
                                                        dockScope.launch {
                                                            dockSwipeOffsetY.animateTo(
                                                                0f,
                                                                spring(
                                                                    dampingRatio = Spring.DampingRatioMediumBouncy,
                                                                    stiffness = Spring.StiffnessMedium
                                                                )
                                                            )
                                                        }
                                                        if (launch) onOpenOpposite(baseApp)
                                                    }
                                                    break
                                                }
                                                val delta = change.positionChange()
                                                dragTotal += delta
                                                if (!activeSwipe && hypot(dragTotal.x, dragTotal.y) > touchSlop) {
                                                    val inValidDir = (dragTotal.y * expectedDirSign) > 0f
                                                    val isVert = abs(dragTotal.y) > abs(dragTotal.x) * 1.25f
                                                    if (inValidDir && isVert) {
                                                        activeSwipe = true
                                                    } else {
                                                        break
                                                    }
                                                }
                                                if (activeSwipe) {
                                                    change.consume()
                                                    effectiveDist = (dragTotal.y * expectedDirSign).coerceAtLeast(0f)
                                                    val damped = expectedDirSign * (maxSwipeTravelPx * (1f - kotlin.math.exp(-effectiveDist / (maxSwipeTravelPx * 1.8f))))
                                                    dockScope.launch { dockSwipeOffsetY.snapTo(damped) }
                                                    if (!hapticFired && effectiveDist >= swipeTriggerPx) {
                                                        hapticFired = true
                                                        if (hapticEnabled) {
                                                            view.performHapticFeedback(
                                                                HapticFeedbackConstants.LONG_PRESS,
                                                                HapticFeedbackConstants.FLAG_IGNORE_VIEW_SETTING
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                } else {
                                    Modifier
                                }
                            )
                            .pointerInput(slot, baseApp?.componentKey, lockLayout) {
                                awaitEachGesture {
                                    val down = awaitFirstDown(requireUnconsumed = false)
                                    if (phoneStyle && baseApp == null) return@awaitEachGesture
                                    val longPressTimeout = viewConfiguration.longPressTimeoutMillis
                                    val touchSlop = viewConfiguration.touchSlop
                                    val downTime = android.os.SystemClock.uptimeMillis()
                                    var longPressed = false
                                    var dragged = false
                                    var movedBeforeLongPress = false
                                    var totalAfterLongPress = Offset.Zero

                                    while (true) {
                                        val waitingForLongPress = !longPressed && !movedBeforeLongPress
                                        val timed = if (waitingForLongPress) {
                                            val remaining = (longPressTimeout - (android.os.SystemClock.uptimeMillis() - downTime)).coerceAtLeast(1L)
                                            withTimeoutOrNull(remaining) {
                                                awaitPointerEvent(PointerEventPass.Main)
                                            }
                                        } else {
                                            null
                                        }
                                        if (waitingForLongPress && timed == null) {
                                            longPressed = true
                                            onSlotLongPress(slot, baseApp)
                                            continue
                                        }
                                        val event = timed ?: awaitPointerEvent(PointerEventPass.Main)
                                        val change = event.changes.firstOrNull { it.id == down.id }
                                        if (change == null || !change.pressed) {
                                            if (!longPressed && !movedBeforeLongPress) onSlotTap(slot, baseApp)
                                            if (dragged) onDockDragEnd()
                                            break
                                        }
                                        val delta = change.positionChange()
                                        if (!longPressed) {
                                            if (hypot(change.position.x - down.position.x, change.position.y - down.position.y) > touchSlop) {
                                                movedBeforeLongPress = true
                                                break
                                            }
                                        } else if (delta != Offset.Zero && !lockLayout && baseApp != null) {
                                            totalAfterLongPress += delta
                                            if (!dragged && hypot(totalAfterLongPress.x, totalAfterLongPress.y) > touchSlop) {
                                                dragged = true
                                                onDockDragStart(slot, baseApp, slotOriginInRoot + change.position)
                                            }
                                            if (dragged) {
                                                change.consume()
                                                onDockDragMove(slotOriginInRoot + change.position)
                                            }
                                        }
                                    }
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        if (bmp != null) {
                            Image(
                                bitmap = bmp,
                                contentDescription = app?.label,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .size(resolvedDockIconSizeDp.dp)
                                    .graphicsLayer {
                                        if (dockDragSourceSlot != null && visualSourceSlot != null && visualSourceSlot != slot) {
                                            if (isVertical) translationY = slotMovement.value else translationX = slotMovement.value
                                        }
                                    }
                            )
                        } else if (!phoneStyle) {
                            Box(
                                modifier = Modifier
                                    .size((resolvedDockIconSizeDp - 8).coerceAtLeast(1).dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.12f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = stringResource(R.string.cd_add_to_dock),
                                    tint = Color.White.copy(alpha = 0.32f),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }

                        if (app != null && hasSecondaryDisplay) {
                            com.pocketlauncher.ui.components.PreferredScreenBadge(preferredScreenByPackage[app.packageName], Modifier.align(Alignment.BottomEnd))
                        }
                        if (dockMenuSlot == slot && app != null) {
                            var nativeShortcuts by remember(app.packageName) {
                                mutableStateOf<List<com.pocketlauncher.data.NativeAppShortcut>?>(null)
                            }
                            LaunchedEffect(app.packageName) {
                                nativeShortcuts = com.pocketlauncher.data.AppShortcutsManager
                                    .loadShortcutsForPackage(context, app.packageName)
                            }
                            if (nativeShortcuts != null) ShortcutPopupMenu(
                                appLabel = app.label,
                                isSecondaryScreen = isSecondaryScreen,
                                hasSecondaryDisplay = hasSecondaryDisplay,
                                lockLayout = lockLayout,
                                preferredScreen = preferredScreenByPackage[app.packageName],
                                nativeShortcuts = nativeShortcuts.orEmpty(),
                                onLaunchShortcut = { sc ->
                                    onLaunchNativeShortcut(sc.packageName, sc.id)
                                },
                                onChangePreferredScreen = {
                                    onChangePreferredScreen(app, slot)
                                },
                                onOpenAppInfo = {
                                    val intent = Intent(
                                        Settings.ACTION_APPLICATION_DETAILS_SETTINGS
                                    ).apply {
                                        data = Uri.fromParts("package", app.packageName, null)
                                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    }
                                    runCatching { context.startActivity(intent) }
                                },
                                onOpenOppositeScreen = { onOpenOpposite(app) },
                                onRemoveShortcut = { onRemoveDockSlot(slot) },
                                onUninstallApp = { onUninstallApp(app) },
                                onDismiss = onDismissDockMenu
                            )
                        }
                    }
                }
            }

            if (isVertical) {
                Column(
                    modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    slotsContent()
                }
            } else {
                Row(
                    modifier = (if (phoneStyle) Modifier.fillMaxWidth() else Modifier).padding(horizontal = 12.dp, vertical = if (phoneStyle) 16.dp else 8.dp),
                    horizontalArrangement = if (phoneStyle) Arrangement.SpaceEvenly else Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    slotsContent()
                }
            }
        }
        if (dockDragSourceSlot != null && !dockDragEscaped) {
            val localFinger = dockDraggedRootPosition - dockRootOrigin
            val iconSizePx = with(density) { resolvedDockIconSizeDp.dp.toPx() }
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .zIndex(50f)
                    .offset(
                        x = with(density) { (localFinger.x - iconSizePx / 2f).toDp() },
                        y = with(density) { (localFinger.y - iconSizePx / 2f).toDp() }
                    )
                    .size(resolvedDockIconSizeDp.dp),
                contentAlignment = Alignment.Center
            ) {
                dockDraggedApp?.let { dragged ->
                    ShortcutGridIcon(
                        app = dragged,
                        iconPackPackage = iconPackPackage,
                        materialBgColor = materialBgColor,
                        packVersion = packVersion,
                        iconSize = resolvedDockIconSizeDp.dp,
                        showLabel = false
                    )
                }
            }
        }
    }
}

@Composable
private fun DockAppPickerDialog(
    apps: List<AppInfo>,
    iconPackPackage: String?,
    materialBgColor: Int,
    packVersion: Int,
    onSelectApp: (AppInfo) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 6.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = stringResource(R.string.dock_add_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 10.dp)
                )
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(320.dp)
                        .padding(horizontal = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    items(apps, key = { it.componentKey }) { app ->
                        val bmp = remember(app.componentKey, iconPackPackage, packVersion, materialBgColor) {
                            IconPackManager.resolveIcon(app, iconPackPackage, materialBgColor)
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onSelectApp(app) }
                                .padding(horizontal = 8.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (bmp != null) {
                                Image(
                                    bitmap = bmp,
                                    contentDescription = app.label,
                                    modifier = Modifier.size(32.dp)
                                )
                                Spacer(Modifier.width(12.dp))
                            }
                            Text(
                                text = app.label,
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(
                        onClick = onDismiss,
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(
                            horizontal = 12.dp,
                            vertical = 4.dp
                        )
                    ) {
                        Text(stringResource(R.string.action_close))
                    }
                }
            }
        }
    }
}

@Composable
private fun rememberFolderCustomIcon(ref: FolderItemRef): androidx.compose.ui.graphics.ImageBitmap? {
    val context = androidx.compose.ui.platform.LocalContext.current
    var icon by remember(ref.customIconPack, ref.customIconDrawable) {
        mutableStateOf(if (ref.customIconPack != null && ref.customIconDrawable != null)
            IconPackManager.getCachedCustomIcon(ref.customIconPack, ref.customIconDrawable) else null)
    }
    LaunchedEffect(ref.customIconPack, ref.customIconDrawable) {
        icon = if (ref.customIconPack != null && ref.customIconDrawable != null)
            IconPackManager.loadCustomIcon(context, ref.customIconPack, ref.customIconDrawable) else null
    }
    return icon
}

@Composable
private fun ShortcutGridIcon(
    app: AppInfo?,
    iconPackPackage: String?,
    materialBgColor: Int,
    packVersion: Int,
    iconSize: Dp,
    showLabel: Boolean,
    labelColor: Color = Color.White,
    labelOverride: String? = null,
    iconOverride: androidx.compose.ui.graphics.ImageBitmap? = null
) {
    val resolvedLabel = labelOverride ?: app?.label.orEmpty()
    val iconBitmap = iconOverride ?: remember(app?.componentKey, iconPackPackage, packVersion, materialBgColor) {
        app?.let { IconPackManager.resolveIcon(it, iconPackPackage, materialBgColor) }
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier.padding(4.dp)
    ) {
        Box {
        if (iconBitmap != null) {
            Image(
                bitmap = iconBitmap,
                contentDescription = resolvedLabel,
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(iconSize)
            )
        } else {
            Box(
                modifier = Modifier
                    .size(iconSize)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Android,
                    contentDescription = resolvedLabel,
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
        val badgePrefs by LauncherSettings.prefs.collectAsState()
        if (app != null && badgePrefs.deviceType == com.pocketlauncher.data.DeviceType.DUAL_SCREEN_CONSOLE) {
            com.pocketlauncher.ui.components.PreferredScreenBadge(badgePrefs.preferredScreenByPackage[app.packageName], Modifier.align(Alignment.BottomEnd))
        }
        }
        if (showLabel) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = resolvedLabel,
                style = MaterialTheme.typography.labelSmall,
                color = labelColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}

private object FolderPageUi {
    private val pages = androidx.compose.runtime.mutableStateMapOf<String, Int>()
    fun get(id: String): Int = pages[id] ?: 0
    fun set(id: String, page: Int) { pages[id] = page }
}

private object SmartFolderUi {
    private val targets = androidx.compose.runtime.mutableStateMapOf<String, Triple<Int, Int, Int>>()
    fun get(key: String) = targets[key]
    fun open(key: String, target: Triple<Int, Int, Int>) { targets[key] = target }
    fun close(key: String) { targets.remove(key) }
}

@Composable
private fun SmartFolderPickerHost(screenKey: String, config: GridConfig) {
    val target = SmartFolderUi.get(screenKey) ?: return
    val context = LocalContext.current
    com.pocketlauncher.ui.components.CompactDialog(
        onDismissRequest = { SmartFolderUi.close(screenKey) },
        title = { Text(stringResource(R.string.smart_folder_choose_category), style = MaterialTheme.typography.titleLarge) },
        content = {
            Column {
                com.pocketlauncher.data.AppCategory.entries.filter { it != com.pocketlauncher.data.AppCategory.ALL && it != com.pocketlauncher.data.AppCategory.FAVORITES }.forEach { category ->
                    Row(Modifier.fillMaxWidth().clickable {
                        val added = HomeGridRepository.addSmartFolder(context, screenKey, category, target.first, target.second, target.third, config)
                        if (!added) Toast.makeText(context, context.getString(R.string.error_no_space_here), Toast.LENGTH_SHORT).show()
                        SmartFolderUi.close(screenKey)
                    }.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(category.icon, null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(12.dp)); Text(stringResource(category.labelRes))
                    }
                }
            }
        },
        footer = { com.pocketlauncher.ui.components.CompactDialogButton(onClick = { SmartFolderUi.close(screenKey) }) { Text(stringResource(R.string.action_cancel)) } }
    )
}

private object AppPairEditState {
    private val byScreen = androidx.compose.runtime.mutableStateMapOf<String, String>()
    fun get(screenKey: String): String? = byScreen[screenKey]
    fun set(screenKey: String, id: String) { byScreen[screenKey] = id }
    fun clear(screenKey: String) { byScreen.remove(screenKey) }
}

@Composable
private fun AppPairEditDialogHost(
    pairId: String?, homeItems: List<HomeItem>, isDualScreenActive: Boolean,
    apps: List<AppInfo>, iconPackPackage: String?, materialBgColor: Int, packVersion: Int,
    screenKey: String, onDismiss: () -> Unit
) {
    if (!isDualScreenActive || pairId == null) return
    val pair = homeItems.filterIsInstance<HomeItem.AppPair>().firstOrNull { it.id == pairId } ?: return
    val context = LocalContext.current
    com.pocketlauncher.ui.components.CreateAppPairDialog(
        apps = apps, iconPackPackage = iconPackPackage, materialBgColor = materialBgColor,
        packVersion = packVersion, initialPair = pair,
        onConfirm = { top, bottom, label -> HomeGridRepository.updateAppPair(context, screenKey, pair.id, top, bottom, label) },
        onDismiss = onDismiss
    )
}

@Composable
private fun AppPairGridIcon(
    folderShape: FolderShape,
    pair: HomeItem.AppPair,
    appsByComponent: Map<String, AppInfo>,
    iconPackPackage: String?,
    materialBgColor: Int,
    packVersion: Int,
    iconSize: Dp,
    showLabel: Boolean
) {
    val topApp = appsByComponent[pair.topComponentKey]
    val bottomApp = appsByComponent[pair.bottomComponentKey]
    val topBmp = remember(topApp?.componentKey, iconPackPackage, packVersion, materialBgColor) {
        topApp?.let { IconPackManager.resolveIcon(it, iconPackPackage, materialBgColor) }
    }
    val bottomBmp = remember(bottomApp?.componentKey, iconPackPackage, packVersion, materialBgColor) {
        bottomApp?.let { IconPackManager.resolveIcon(it, iconPackPackage, materialBgColor) }
    }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier.padding(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(iconSize)
                .clip(when (folderShape) {
                    FolderShape.CIRCLE -> CircleShape
                    FolderShape.SQUIRCLE -> RoundedCornerShape(36)
                    FolderShape.PIXEL -> RoundedCornerShape(26)
                    FolderShape.ROUNDED -> RoundedCornerShape(16)
                })
                .background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.72f))
                .padding(4.dp)
        ) {
            topBmp?.let { img ->
                Image(
                    bitmap = img,
                    contentDescription = topApp?.label,
                    modifier = Modifier
                        .size(iconSize * 0.54f)
                        .align(Alignment.TopStart)
                )
            }
            bottomBmp?.let { img ->
                Image(
                    bitmap = img,
                    contentDescription = bottomApp?.label,
                    modifier = Modifier
                        .size(iconSize * 0.54f)
                        .align(Alignment.BottomEnd)
                )
            }
            if (topApp == null || bottomApp == null) {
                Icon(Icons.Rounded.Warning, contentDescription = stringResource(R.string.app_pair_missing_app), tint = MaterialTheme.colorScheme.error, modifier = Modifier.align(Alignment.TopEnd).size(18.dp))
            }
            // Big screen (5:3) at top-right next to top app, nudged toward center
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = (-4).dp, y = 7.dp)
                    .size(width = 15.dp, height = 9.dp)
                    .border(
                        width = 1.5.dp,
                        color = Color.White,
                        shape = RoundedCornerShape(2.5.dp)
                    )
            )
            // Small screen (4:3) at bottom-left next to bottom app, nudged toward center
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .offset(x = 4.dp, y = (-7).dp)
                    .size(width = 12.dp, height = 9.dp)
                    .border(
                        width = 1.5.dp,
                        color = Color.White,
                        shape = RoundedCornerShape(2.5.dp)
                    )
            )
        }
        if (showLabel) {
            Spacer(Modifier.height(3.dp))
            Text(
                text = pair.label,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun FolderGridIcon(
    folder: HomeItem.Folder,
    appsByComponent: Map<String, AppInfo>,
    iconPackPackage: String?,
    materialBgColor: Int,
    packVersion: Int,
    iconSize: Dp,
    folderShape: FolderShape,
    showLabel: Boolean
) {
    val previewRefs = folder.items.take(4)
    val miniSize = (iconSize - 12.dp).coerceAtLeast(0.dp) / 2f
    val containerShape = when (folderShape) {
        FolderShape.CIRCLE -> CircleShape
        FolderShape.SQUIRCLE -> RoundedCornerShape(36)
        FolderShape.PIXEL -> RoundedCornerShape(26)
        FolderShape.ROUNDED -> RoundedCornerShape(16)
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier.padding(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(iconSize + 4.dp)
                .clip(containerShape)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.85f))
                .padding(6.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(2.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                for (r in 0..1) {
                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        for (c in 0..1) {
                            val idx = r * 2 + c
                            val ref: FolderItemRef? = previewRefs.getOrNull(idx)
                            val app = ref?.let { appsByComponent[it.componentKey] }
                            val customIcon = ref?.let { rememberFolderCustomIcon(it) }
                            val bmp = customIcon ?: if (app != null) {
                                remember(app.componentKey, iconPackPackage, packVersion, materialBgColor) {
                                    IconPackManager.resolveIcon(app, iconPackPackage, materialBgColor)
                                }
                            } else null
                            if (bmp != null) {
                                Image(
                                    bitmap = bmp,
                                    contentDescription = null,
                                    modifier = Modifier.size(miniSize)
                                )
                            } else {
                                Spacer(modifier = Modifier.size(miniSize))
                            }
                        }
                    }
                }
            }
            if (folder.smartCategory != null) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = stringResource(R.string.smart_folder_add), tint = MaterialTheme.colorScheme.primary, modifier = Modifier.align(Alignment.BottomEnd).size(14.dp))
            }
        }
        if (showLabel) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = folder.title,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}

private fun snapWidgetTargetCell(
    items: List<HomeItem>,
    movingWidgetId: String,
    page: Int,
    rawColFloat: Float,
    rawRowFloat: Float,
    colSpan: Int,
    rowSpan: Int,
    config: GridConfig
): Pair<Int, Int> {
    val maxCol = (config.columns - colSpan).coerceAtLeast(0)
    val maxRow = (config.rows - rowSpan).coerceAtLeast(0)
    val idealCol = rawColFloat.roundToInt().coerceIn(0, maxCol)
    val idealRow = rawRowFloat.roundToInt().coerceIn(0, maxRow)

    if (HomeGridRepository.computeTemporaryDisplacement(
            items = items,
            movingWidgetId = movingWidgetId,
            page = page,
            targetCol = idealCol,
            targetRow = idealRow,
            colSpan = colSpan,
            rowSpan = rowSpan,
            config = config
        ) != null
    ) {
        return idealCol to idealRow
    }

    var best: Pair<Int, Int>? = null
    var bestDist = Float.MAX_VALUE
    for (dr in -1..1) {
        for (dc in -1..1) {
            if (dc == 0 && dr == 0) continue
            val tc = idealCol + dc
            val tr = idealRow + dr
            if (tc in 0..maxCol && tr in 0..maxRow) {
                if (HomeGridRepository.computeTemporaryDisplacement(
                        items = items,
                        movingWidgetId = movingWidgetId,
                        page = page,
                        targetCol = tc,
                        targetRow = tr,
                        colSpan = colSpan,
                        rowSpan = rowSpan,
                        config = config
                    ) != null
                ) {
                    val d = (tc - rawColFloat) * (tc - rawColFloat) + (tr - rawRowFloat) * (tr - rawRowFloat)
                    if (d < bestDist) {
                        bestDist = d
                        best = tc to tr
                    }
                }
            }
        }
    }
    return best ?: (idealCol to idealRow)
}

@Composable
private fun androidx.compose.foundation.layout.BoxScope.UiEditSelectionOverlay(
    selected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(2.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(
                if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.24f)
                else Color.Transparent
            )
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.25f),
                shape = RoundedCornerShape(14.dp)
            )
            .clickable(onClick = onClick)
    ) {
        if (selected) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(4.dp)
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(12.dp)
                )
            }
        }
    }
}
