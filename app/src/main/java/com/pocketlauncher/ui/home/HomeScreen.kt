package com.pocketlauncher.ui.home

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.view.HapticFeedbackConstants
import android.view.View
import android.widget.Toast
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import kotlin.math.abs
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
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
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.material.icons.rounded.Widgets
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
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
import com.pocketlauncher.ui.components.EmptyCellPopupMenu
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

private const val POPUP_DELAY_AFTER_LONG_PRESS_MS = 300L
private const val EDGE_PAGE_SWITCH_DELAY_MS = 1000L

private data class FolderDragOutState(
    val folderId: String,
    val itemIndex: Int,
    val app: AppInfo
)

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun HomeScreen(
    apps: List<AppInfo>,
    homeItems: List<HomeItem>,
    dockItems: Map<Int, FolderItemRef>,
    pageCount: Int,
    pagerState: PagerState,
    screenSettings: ScreenSettings,
    hapticEnabled: Boolean,
    displayState: DisplayState,
    isDualScreenActive: Boolean = displayState.hasSecondaryDisplay,
    iconSwipeGesturesEnabled: Boolean = true,
    widgetHostManager: WidgetHostManager,
    isSecondaryScreen: Boolean,
    isPreviewMode: Boolean = false,
    homePressTick: Int = 0,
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
    onRequestAddWidget: (page: Int, col: Int, row: Int) -> Unit,
    onAddPage: () -> Int,
    onRemovePage: (pageIndex: Int) -> Unit,
    onMoveItem: (itemId: String, newPage: Int, newCol: Int, newRow: Int) -> Unit,
    onMoveWidgetWithDisplacement: (widgetId: String, newPage: Int, newCol: Int, newRow: Int) -> Boolean = { _, _, _, _ -> false },
    onResizeWidget: (widgetId: String, newColSpan: Int, newRowSpan: Int) -> Boolean = { _, _, _ -> false },
    onResizeWidgetBounds: (widgetId: String, newCol: Int, newRow: Int, newColSpan: Int, newRowSpan: Int) -> Boolean = { _, _, _, _, _ -> false },
    onCreateFolder: (targetShortcutId: String, draggedShortcutId: String) -> Unit,
    onAddToFolder: (folderId: String, draggedShortcutId: String) -> Unit,
    onExtractFromFolder: (folderId: String, itemIndex: Int, newPage: Int, newCol: Int, newRow: Int) -> Unit,
    onRenameFolder: (folderId: String, newTitle: String) -> Unit,
    onUpdateShortcutCustomization: (itemId: String, customLabel: String?, customIconPack: String?, customIconDrawable: String?) -> Unit = { _, _, _, _ -> },
    onRemoveItem: (HomeItem) -> Unit,
    onSetDockItem: (slot: Int, app: AppInfo) -> Unit,
    onRemoveDockItem: (slot: Int) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenDrawer: () -> Unit,
    onFolderOpenChange: (Boolean) -> Unit = {},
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

    var shortcutMenuTargetId by remember { mutableStateOf<String?>(null) }
    var folderMenuTargetId by remember { mutableStateOf<String?>(null) }
    var widgetMenuTargetId by remember { mutableStateOf<String?>(null) }
    var confirmDeleteFolder by remember { mutableStateOf<HomeItem.Folder?>(null) }
    var resizingWidgetId by remember { mutableStateOf<String?>(null) }
    var dockPickerSlot by remember { mutableStateOf<Int?>(null) }
    var dockMenuSlot by remember { mutableStateOf<Int?>(null) }
    var emptyCellMenuTarget by remember { mutableStateOf<Triple<Int, Int, Int>?>(null) }
    var confirmDeletePage by remember { mutableStateOf<Int?>(null) }
    var editingShortcutTarget by remember { mutableStateOf<HomeItem.Shortcut?>(null) }

    // Open folder overlay state
    var openFolderId by remember { mutableStateOf<String?>(null) }
    var folderDragOut by remember { mutableStateOf<FolderDragOutState?>(null) }
    var gridOriginInRoot by remember { mutableStateOf(Offset.Zero) }

    // Drag-to-move state (for Home shortcuts/folders OR items extracted from folder)
    var draggingHomeItem by remember { mutableStateOf<HomeItem?>(null) }
    var dragFingerOffsetInGrid by remember { mutableStateOf(Offset.Zero) }
    var hoveredCell by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    var edgeDirection by remember { mutableIntStateOf(0) }
    var hasTriggeredEdgeForHold by remember { mutableStateOf(false) }
    val latestPageCount by rememberUpdatedState(pageCount)

    // UI Edit Mode (multi-select for grouping into folder or deleting)
    var isEditingUi by remember { mutableStateOf(false) }
    var selectedItemIds by remember { mutableStateOf<Set<String>>(emptySet()) }

    // Gamepad navigation focus state
    var focusedCell by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    var focusedDockSlot by remember { mutableStateOf<Int?>(null) }
    var focusedFolderIndex by remember { mutableIntStateOf(0) }
    var lastGamepadFocusTick by remember { mutableIntStateOf(0) }

    LaunchedEffect(focusedCell, focusedDockSlot, lastGamepadFocusTick) {
        if (focusedCell != null || focusedDockSlot != null) {
            delay(3000L)
            focusedCell = null
            focusedDockSlot = null
        }
    }

    LaunchedEffect(homePressTick) {
        if (homePressTick > 0) {
            openFolderId = null
            shortcutMenuTargetId = null
            folderMenuTargetId = null
            widgetMenuTargetId = null
            emptyCellMenuTarget = null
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

    gamepadDispatcher?.handler = { action ->
        val hasOpenMenuOrDialog = shortcutMenuTargetId != null ||
            folderMenuTargetId != null ||
            widgetMenuTargetId != null ||
            dockMenuSlot != null ||
            emptyCellMenuTarget != null ||
            dockPickerSlot != null ||
            confirmDeleteFolder != null ||
            confirmDeletePage != null

        if (hasOpenMenuOrDialog) {
            when (action) {
                GamepadAction.BUTTON_B -> {
                    shortcutMenuTargetId = null
                    folderMenuTargetId = null
                    widgetMenuTargetId = null
                    dockMenuSlot = null
                    emptyCellMenuTarget = null
                    dockPickerSlot = null
                    confirmDeleteFolder = null
                    confirmDeletePage = null
                    true
                }
                GamepadAction.DPAD_UP,
                GamepadAction.DPAD_DOWN,
                GamepadAction.DPAD_LEFT,
                GamepadAction.DPAD_RIGHT,
                GamepadAction.BUTTON_A -> false
                else -> true
            }
        } else {
            val activeOpenFolder = homeItems.firstOrNull { it.id == openFolderId } as? HomeItem.Folder
            if (activeOpenFolder != null) {
                when (action) {
                    GamepadAction.BUTTON_B -> {
                        openFolderId = null
                        true
                    }
                    GamepadAction.DPAD_LEFT,
                    GamepadAction.DPAD_RIGHT,
                    GamepadAction.DPAD_UP,
                    GamepadAction.DPAD_DOWN -> {
                        val size = activeOpenFolder.items.size
                        if (size > 0) {
                            val next = when (action) {
                                GamepadAction.DPAD_LEFT -> (focusedFolderIndex - 1).coerceAtLeast(0)
                                GamepadAction.DPAD_RIGHT -> (focusedFolderIndex + 1).coerceAtMost(size - 1)
                                GamepadAction.DPAD_UP -> (focusedFolderIndex - 4).coerceAtLeast(0)
                                GamepadAction.DPAD_DOWN -> (focusedFolderIndex + 4).coerceAtMost(size - 1)
                                else -> focusedFolderIndex
                            }
                            focusedFolderIndex = next
                        }
                        true
                    }
                    GamepadAction.BUTTON_A -> {
                        val ref = activeOpenFolder.items.getOrNull(focusedFolderIndex)
                        val app = ref?.let { appsByComponent[it.componentKey] }
                        if (app != null) {
                            openFolderId = null
                            onLaunchApp(app)
                        }
                        true
                    }
                    GamepadAction.BUTTON_A_LONG -> {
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
                    else -> true
                }
            } else {
                when (action) {
                    GamepadAction.BUTTON_X -> {
                        onOpenSettings()
                        true
                    }
                    GamepadAction.BUTTON_Y -> {
                        onOpenDrawer()
                        true
                    }
                    GamepadAction.BUTTON_B -> {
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
                    GamepadAction.BUTTON_L1 -> {
                        val targetPage = (pagerState.currentPage - 1).coerceAtLeast(0)
                        coroutineScope.launch { pagerState.animateScrollToPage(targetPage) }
                        true
                    }
                    GamepadAction.BUTTON_R1 -> {
                        val targetPage = (pagerState.currentPage + 1).coerceAtMost((pageCount - 1).coerceAtLeast(0))
                        coroutineScope.launch { pagerState.animateScrollToPage(targetPage) }
                        true
                    }
                    GamepadAction.BUTTON_L2 -> {
                        coroutineScope.launch { pagerState.animateScrollToPage(0) }
                        true
                    }
                    GamepadAction.BUTTON_R2 -> {
                        val lastPage = (pageCount - 1).coerceAtLeast(0)
                        coroutineScope.launch { pagerState.animateScrollToPage(lastPage) }
                        true
                    }
                    GamepadAction.DPAD_UP,
                    GamepadAction.DPAD_DOWN,
                    GamepadAction.DPAD_LEFT,
                    GamepadAction.DPAD_RIGHT -> {
                        lastGamepadFocusTick++
                        val maxCol = (gridConfig.columns - 1).coerceAtLeast(0)
                        val maxRow = (gridConfig.rows - 1).coerceAtLeast(0)
                        val dockSlotCount = screenSettings.dockIconCount.coerceAtLeast(1)
                        val dockEnabled = screenSettings.dockEnabled
                        val dockPos = screenSettings.dockPosition
                        val curPage = pagerState.currentPage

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
                                        focusedCell = normalizeCell(0, slot.coerceIn(0, maxRow))
                                    }
                                    GamepadAction.DPAD_LEFT -> if (dockPos == DockPosition.RIGHT) {
                                        focusedDockSlot = null
                                        focusedCell = normalizeCell(maxCol, slot.coerceIn(0, maxRow))
                                    }
                                    else -> {}
                                }
                            } else {
                                when (action) {
                                    GamepadAction.DPAD_LEFT -> focusedDockSlot = (slot - 1).coerceAtLeast(0)
                                    GamepadAction.DPAD_RIGHT -> focusedDockSlot = (slot + 1).coerceAtMost(dockSlotCount - 1)
                                    GamepadAction.DPAD_UP -> if (dockPos == DockPosition.BOTTOM) {
                                        focusedDockSlot = null
                                        focusedCell = normalizeCell(slot.coerceIn(0, maxCol), maxRow)
                                    }
                                    GamepadAction.DPAD_DOWN -> if (dockPos == DockPosition.TOP) {
                                        focusedDockSlot = null
                                        focusedCell = normalizeCell(slot.coerceIn(0, maxCol), 0)
                                    }
                                    else -> {}
                                }
                            }
                        } else {
                            val cur = focusedCell
                            if (cur == null) {
                                val firstAppOnPage = homeItems
                                    .filter {
                                        it.page == curPage &&
                                            (it is HomeItem.Shortcut || it is HomeItem.Folder)
                                    }
                                    .minWithOrNull(compareByDescending<HomeItem> { it.row }.thenBy { it.col })
                                if (firstAppOnPage != null) {
                                    focusedCell = firstAppOnPage.col to firstAppOnPage.row
                                } else if (dockEnabled) {
                                    val firstDockApp = (0 until dockSlotCount).firstOrNull { dockItems[it] != null }
                                    focusedDockSlot = firstDockApp ?: 0
                                } else {
                                    focusedCell = normalizeCell(0, maxRow)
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
                                            focusedDockSlot = r.coerceIn(0, dockSlotCount - 1)
                                        } else if (leftEdge > 0) {
                                            focusedCell = normalizeCell(leftEdge - 1, r)
                                        }
                                    }
                                    GamepadAction.DPAD_RIGHT -> {
                                        if (rightEdge >= maxCol && dockEnabled && dockPos == DockPosition.RIGHT) {
                                            focusedCell = null
                                            focusedDockSlot = r.coerceIn(0, dockSlotCount - 1)
                                        } else if (rightEdge < maxCol) {
                                            focusedCell = normalizeCell(rightEdge + 1, r)
                                        }
                                    }
                                    GamepadAction.DPAD_UP -> {
                                        if (topEdge == 0 && dockEnabled && dockPos == DockPosition.TOP) {
                                            focusedCell = null
                                            focusedDockSlot = c.coerceIn(0, dockSlotCount - 1)
                                        } else if (topEdge > 0) {
                                            focusedCell = normalizeCell(c, topEdge - 1)
                                        }
                                    }
                                    GamepadAction.DPAD_DOWN -> {
                                        if (bottomEdge >= maxRow && dockEnabled && dockPos == DockPosition.BOTTOM) {
                                            focusedCell = null
                                            focusedDockSlot = c.coerceIn(0, dockSlotCount - 1)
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
                    GamepadAction.BUTTON_A -> {
                        val slot = focusedDockSlot
                        if (slot != null) {
                            val app = dockItems[slot]?.let { appsByComponent[it.componentKey] }
                            if (app != null) onLaunchApp(app) else dockPickerSlot = slot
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
                                }
                                is HomeItem.Widget -> Unit
                                null -> {
                                    emptyCellMenuTarget = Triple(page, cell.first, cell.second)
                                }
                            }
                        }
                        true
                    }
                    GamepadAction.BUTTON_A_LONG -> {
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
                    GamepadAction.BUTTON_START -> {
                        val slot = focusedDockSlot
                        if (slot != null) {
                            if (dockItems[slot] != null) {
                                dockMenuSlot = slot
                            } else {
                                dockPickerSlot = slot
                            }
                        } else {
                            val cell = focusedCell ?: (0 to 0)
                            val page = pagerState.currentPage
                            val item = homeItems.firstOrNull { item ->
                                item.page == page &&
                                    cell.first in item.col until (item.col + item.colSpan) &&
                                    cell.second in item.row until (item.row + item.rowSpan)
                            }
                            when (item) {
                                is HomeItem.Shortcut -> shortcutMenuTargetId = item.id
                                is HomeItem.Folder -> folderMenuTargetId = item.id
                                is HomeItem.Widget -> widgetMenuTargetId = item.id
                                null -> emptyCellMenuTarget = Triple(page, cell.first, cell.second)
                            }
                        }
                        true
                    }
                    GamepadAction.BUTTON_SELECT -> {
                        isEditingUi = !isEditingUi
                        selectedItemIds = emptySet()
                        true
                    }
                    else -> false
                }
            }
        }
    }

    val isAnyDragging = draggingHomeItem != null ||
        folderDragOut != null ||
        externalDraggedWidget != null ||
        externalDraggedApp != null

    // Edge-drag page creation & auto-scroll (triggers once per edge hold)
    LaunchedEffect(edgeDirection, isAnyDragging) {
        if (!isAnyDragging || edgeDirection == 0) {
            hasTriggeredEdgeForHold = false
            return@LaunchedEffect
        }
        if (hasTriggeredEdgeForHold) return@LaunchedEffect

        delay(EDGE_PAGE_SWITCH_DELAY_MS)
        if (!isAnyDragging || edgeDirection == 0) return@LaunchedEffect

        val current = pagerState.currentPage
        if (edgeDirection > 0 && current < HomeGridRepository.MAX_PAGES - 1) {
            hasTriggeredEdgeForHold = true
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
        } else if (edgeDirection < 0 && current > 0) {
            hasTriggeredEdgeForHold = true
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

    var gridWidthDpState by remember { mutableStateOf(360.dp) }
    var gridHeightDpState by remember { mutableStateOf(360.dp) }
    var cellWidthDpState by remember { mutableStateOf(60.dp) }
    var cellHeightDpState by remember { mutableStateOf(60.dp) }
    var gridWidthPx by remember { mutableStateOf(1f) }
    var gridHeightPx by remember { mutableStateOf(1f) }
    var cellWidthPx by remember { mutableStateOf(1f) }
    var cellHeightPx by remember { mutableStateOf(1f) }
    var rootOriginX by remember { mutableStateOf(0f) }
    var rootWidthPx by remember { mutableStateOf(1f) }
    val edgeThresholdPx = with(density) { 10.dp.toPx() }

    fun computeEdgeDirection(fingerInRootX: Float): Int {
        if (rootWidthPx <= 1f) return 0
        val relX = fingerInRootX - rootOriginX
        return when {
            relX < edgeThresholdPx -> -1
            relX > rootWidthPx - edgeThresholdPx -> 1
            else -> 0
        }
    }

    // Track external widget drag from WidgetPickerSheet
    LaunchedEffect(externalDraggedWidget, externalDragFingerRootPos, gridOriginInRoot, cellWidthPx, cellHeightPx, gridWidthPx, pagerState.currentPage) {
        val ext = externalDraggedWidget
        val rootPos = externalDragFingerRootPos
        if (ext != null && rootPos != null && cellWidthPx > 0f && cellHeightPx > 0f) {
            val inGrid = rootPos - gridOriginInRoot
            dragFingerOffsetInGrid = inGrid
            val wColSpan = ext.colSpan.coerceAtMost(gridConfig.columns)
            val wRowSpan = ext.rowSpan.coerceAtMost(gridConfig.rows)
            val nextCell = snapWidgetTargetCell(
                items = homeItems,
                movingWidgetId = "",
                page = pagerState.currentPage,
                rawColFloat = (inGrid.x / cellWidthPx) - wColSpan / 2f,
                rawRowFloat = (inGrid.y / cellHeightPx) - wRowSpan / 2f,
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
            edgeDirection = computeEdgeDirection(rootPos.x)
        } else if (ext == null && externalDraggedApp == null && draggingHomeItem == null && folderDragOut == null) {
            hoveredCell = null
            edgeDirection = 0
            onExternalWidgetTargetChange(null)
        }
    }

    // Track external app drag from AppDrawerScreen
    LaunchedEffect(externalDraggedApp, externalAppDragFingerRootPos, gridOriginInRoot, cellWidthPx, cellHeightPx, gridWidthPx, pagerState.currentPage) {
        val extApp = externalDraggedApp
        val rootPos = externalAppDragFingerRootPos
        if (extApp != null && rootPos != null && cellWidthPx > 0f && cellHeightPx > 0f) {
            val inGrid = rootPos - gridOriginInRoot
            dragFingerOffsetInGrid = inGrid
            val c = (inGrid.x / cellWidthPx).toInt().coerceIn(0, (gridConfig.columns - 1).coerceAtLeast(0))
            val r = (inGrid.y / cellHeightPx).toInt().coerceIn(0, (gridConfig.rows - 1).coerceAtLeast(0))
            val nextCell = c to r
            if (hoveredCell != nextCell) {
                hoveredCell = nextCell
                if (hapticEnabled) {
                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                }
            }
            onExternalAppTargetChange(Triple(pagerState.currentPage, c, r))
            edgeDirection = computeEdgeDirection(rootPos.x)
        } else if (extApp == null && externalDraggedWidget == null && draggingHomeItem == null && folderDragOut == null) {
            hoveredCell = null
            edgeDirection = 0
            onExternalAppTargetChange(null)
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
            .onGloballyPositioned { coords ->
                rootOriginX = coords.positionInRoot().x
                rootWidthPx = coords.size.width.toFloat()
            }
    ) {
        val contentModifier = Modifier
            .fillMaxSize()
            .then(
                if (isFolderVisuallyOpen && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    Modifier.blur(6.dp)
                } else {
                    Modifier
                }
            )

        val dockBlock: @Composable (isVertical: Boolean) -> Unit = { isVertical ->
            PixelDock(
                dockItems = dockItems,
                appsByComponent = appsByComponent,
                slotCount = screenSettings.dockIconCount,
                dockBackgroundAlpha = screenSettings.dockBackgroundAlpha,
                isVertical = isVertical,
                iconPackPackage = screenSettings.iconPackPackage,
                materialBgColor = materialBgColor,
                packVersion = packVersion,
                isSecondaryScreen = isSecondaryScreen,
                hasSecondaryDisplay = isDualScreenActive,
                iconSwipeGesturesEnabled = iconSwipeGesturesEnabled,
                hapticEnabled = hapticEnabled,
                dockMenuSlot = dockMenuSlot,
                focusedDockSlot = focusedDockSlot,
                onSlotTap = { slot, app ->
                    if (app != null) onLaunchApp(app) else dockPickerSlot = slot
                },
                onSlotLongPress = { slot, app ->
                    if (hapticEnabled) {
                        view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                    }
                    if (app != null) dockMenuSlot = slot else dockPickerSlot = slot
                },
                onDismissDockMenu = { dockMenuSlot = null },
                onOpenOpposite = { app -> onLaunchOppositeScreen(app) },
                onLaunchNativeShortcut = { pkg, shortcutId ->
                    onLaunchPinnedShortcut(pkg, shortcutId, false)
                },
                onRemoveDockSlot = { slot -> onRemoveDockItem(slot) }
            )
        }

        val gridContent: @Composable (Modifier) -> Unit = { gridMod ->
            BoxWithConstraints(
                modifier = gridMod
                    .background(Color.Transparent)
                    .onGloballyPositioned { coords ->
                        gridOriginInRoot = coords.positionInRoot()
                    }
                    .pointerInput(!isAnyDragging && openFolderId == null) {
                        if (isAnyDragging || openFolderId != null) return@pointerInput
                        var totalUp = 0f
                        var triggered = false
                        detectVerticalDragGestures(
                            onDragStart = {
                                totalUp = 0f
                                triggered = false
                            },
                            onVerticalDrag = { _, dragAmount ->
                                if (!triggered && dragAmount < 0f) {
                                    totalUp += -dragAmount
                                    if (totalUp > swipeUpThresholdPx) {
                                        triggered = true
                                        onOpenDrawer()
                                    }
                                }
                            }
                        )
                    }
                    .padding(8.dp)
            ) {
                val gridWidthDp = maxWidth
                val gridHeightDp = maxHeight
                val cellWidthDp = gridWidthDp / gridConfig.columns
                val cellHeightDp = gridHeightDp / gridConfig.rows
                gridWidthDpState = gridWidthDp
                gridHeightDpState = gridHeightDp
                cellWidthDpState = cellWidthDp
                cellHeightDpState = cellHeightDp
                gridWidthPx = with(density) { gridWidthDp.toPx() }
                gridHeightPx = with(density) { gridHeightDp.toPx() }
                cellWidthPx = with(density) { cellWidthDp.toPx() }
                cellHeightPx = with(density) { cellHeightDp.toPx() }

        // Determine merge target when dragging a shortcut (or app from drawer) over another shortcut/folder
        val mergeTarget: HomeItem? = remember(
            draggingHomeItem,
            externalDraggedApp,
            hoveredCell,
            pagerState.currentPage,
            homeItems
        ) {
            val activeId = when {
                draggingHomeItem is HomeItem.Shortcut -> (draggingHomeItem as HomeItem.Shortcut).id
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

        // Compute temporary shortcut/folder displacements when dragging a widget
        val tempDisplacements: Map<String, Pair<Int, Int>>? = remember(
            activeDraggedWidgetInfo,
            hoveredCell,
            pagerState.currentPage,
            homeItems,
            gridConfig
        ) {
            val (wId, wColSpan, wRowSpan) = activeDraggedWidgetInfo ?: return@remember null
            val cell = hoveredCell ?: return@remember null
            HomeGridRepository.computeTemporaryDisplacement(
                items = homeItems,
                movingWidgetId = wId ?: "",
                page = pagerState.currentPage,
                targetCol = cell.first,
                targetRow = cell.second,
                colSpan = wColSpan,
                rowSpan = wRowSpan,
                config = gridConfig
            )
        }

        HorizontalPager(
            state = pagerState,
            beyondViewportPageCount = HomeGridRepository.MAX_PAGES,
            userScrollEnabled = !isAnyDragging && openFolderId == null,
            modifier = Modifier.fillMaxSize()
        ) { page ->
            val pageItems = remember(homeItems, page) {
                homeItems.filter { it.page == page }
            }

            Box(modifier = Modifier.fillMaxSize()) {
                if (resizingWidgetId != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .zIndex(5f)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = { resizingWidgetId = null }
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
                            isAnyDragging && HomeGridRepository.canPlaceItem(
                                homeItems,
                                activeId,
                                page,
                                col,
                                row,
                                gridConfig,
                                1,
                                1
                            )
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
                                            Modifier
                                                .padding(2.dp)
                                                .border(
                                                    1.dp,
                                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.45f),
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
                                                    emptyCellMenuTarget = Triple(page, col, row)
                                                }
                                            )
                                        }

                                        else -> Modifier
                                    }
                                )
                        ) {
                            if (emptyCellMenuTarget == Triple(page, col, row)) {
                                EmptyCellPopupMenu(
                                    screenTitle = stringResource(
                                        if (!isDualScreenActive) R.string.app_name
                                        else if (isSecondaryScreen) R.string.screen_2
                                        else R.string.screen_1
                                    ),
                                    canDeletePage = pageCount > 1,
                                    showSecondaryPreviewOption = false,
                                    isPreviewMode = isPreviewMode,
                                    onAddWidget = { onRequestAddWidget(page, col, row) },
                                    onOpenSettings = onOpenSettings,
                                    onEditUi = {
                                        isEditingUi = true
                                        selectedItemIds = emptySet()
                                    },
                                    onDeletePage = { confirmDeletePage = page },
                                    onTogglePreview = { onSecondaryActionClick?.invoke() },
                                    onDismiss = { emptyCellMenuTarget = null }
                                )
                            }
                        }
                    }
                }

                // Placed items layer on this page
                pageItems.forEach { item ->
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
                                    label = "scX_${item.id}"
                                )
                                val animOffsetY by animateDpAsState(
                                    targetValue = cellHeightDp * targetRow,
                                    label = "scY_${item.id}"
                                )

                                val iconSwipeOffsetY = remember(item.id) { Animatable(0f) }
                                val maxSwipeTravelPx = with(density) { 18.dp.toPx() }
                                val swipeTriggerPx = with(density) { 26.dp.toPx() }

                                Box(
                                    modifier = Modifier
                                        .offset(x = animOffsetX, y = animOffsetY)
                                        .size(width = cellWidthDp, height = cellHeightDp)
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
                                                val downTime = System.currentTimeMillis()

                                                var longPressAt = 0L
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
                                                val expectedDirSign = if (isSecondaryScreen) -1f else 1f

                                                while (true) {
                                                    val event = if (!longPressTriggered && !isIconSwipeGesture) {
                                                        val rem = (longPressTimeout - (System.currentTimeMillis() - downTime))
                                                            .coerceAtLeast(1L)
                                                        val timed = withTimeoutOrNull(rem) {
                                                            awaitPointerEvent(PointerEventPass.Main)
                                                        }
                                                        if (timed == null) {
                                                            longPressTriggered = true
                                                            longPressAt = System.currentTimeMillis()
                                                            if (hapticEnabled) {
                                                                view.performHapticFeedback(
                                                                    HapticFeedbackConstants.LONG_PRESS
                                                                )
                                                            }
                                                            continue
                                                        }
                                                        timed
                                                    } else if (longPressTriggered && !isDragging && !popupShown) {
                                                        val rem = (POPUP_DELAY_AFTER_LONG_PRESS_MS - (System.currentTimeMillis() - longPressAt))
                                                            .coerceAtLeast(1L)
                                                        val timed = withTimeoutOrNull(rem) {
                                                            awaitPointerEvent(PointerEventPass.Main)
                                                        }
                                                        if (timed == null) {
                                                            popupShown = true
                                                            shortcutMenuTargetId = item.id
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
                                                        } else if (isDragging) {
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
                                                                is HomeItem.Shortcut -> {
                                                                    onCreateFolder(merge.id, item.id)
                                                                }
                                                                is HomeItem.Folder -> {
                                                                    onAddToFolder(merge.id, item.id)
                                                                }
                                                                else -> {
                                                                    if (target != null &&
                                                                        HomeGridRepository.canPlaceItem(
                                                                            homeItems,
                                                                            item.id,
                                                                            dropPage,
                                                                            target.first,
                                                                            target.second,
                                                                            gridConfig,
                                                                            1,
                                                                            1
                                                                        )
                                                                    ) {
                                                                        onMoveItem(
                                                                            item.id,
                                                                            dropPage,
                                                                            target.first,
                                                                            target.second
                                                                        )
                                                                    }
                                                                }
                                                            }
                                                        } else if (longPressTriggered && !popupShown) {
                                                            shortcutMenuTargetId = item.id
                                                        }
                                                        draggingHomeItem = null
                                                        hoveredCell = null
                                                        edgeDirection = 0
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
                                                            ) > touchSlop
                                                        ) {
                                                            isDragging = true
                                                            popupShown = false
                                                            shortcutMenuTargetId = null
                                                            draggingHomeItem = item
                                                            val originX = (item.col + 0.5f) * cellWidthPx
                                                            val originY = (item.row + 0.5f) * cellHeightPx
                                                            dragFingerOffsetInGrid = Offset(
                                                                originX + totalDragAfterLongPress.x,
                                                                originY + totalDragAfterLongPress.y
                                                            )
                                                        } else if (isDragging) {
                                                            dragFingerOffsetInGrid += delta
                                                        }

                                                        if (isDragging) {
                                                            val fx = dragFingerOffsetInGrid.x
                                                            val fy = dragFingerOffsetInGrid.y

                                                            edgeDirection = computeEdgeDirection(gridOriginInRoot.x + fx)

                                                            val targetCol = (fx / cellWidthPx)
                                                                .toInt()
                                                                .coerceIn(0, gridConfig.columns - 1)
                                                            val targetRow = (fy / cellHeightPx)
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
                                                iconSize = screenSettings.iconSizeDp.dp,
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

                                    if (shortcutMenuTargetId == item.id) {
                                        var nativeShortcuts by remember(item.packageName) {
                                            mutableStateOf<List<com.pocketlauncher.data.NativeAppShortcut>>(emptyList())
                                        }
                                        LaunchedEffect(item.packageName) {
                                            nativeShortcuts = com.pocketlauncher.data.AppShortcutsManager
                                                .loadShortcutsForPackage(context, item.packageName)
                                        }
                                        ShortcutPopupMenu(
                                            appLabel = item.displayLabel,
                                            isSecondaryScreen = isSecondaryScreen,
                                            hasSecondaryDisplay = isDualScreenActive,
                                            nativeShortcuts = nativeShortcuts,
                                            onLaunchShortcut = { sc ->
                                                onLaunchPinnedShortcut(sc.packageName, sc.id, false)
                                            },
                                            onEditShortcut = {
                                                editingShortcutTarget = item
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
                                            onUninstallApp = {
                                                val intent = Intent(Intent.ACTION_DELETE).apply {
                                                    data = Uri.fromParts("package", item.packageName, null)
                                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                                }
                                                runCatching { context.startActivity(intent) }
                                            },
                                            onDismiss = { shortcutMenuTargetId = null }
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
                                label = "fldX_${item.id}"
                            )
                            val animOffsetY by animateDpAsState(
                                targetValue = cellHeightDp * targetRow,
                                label = "fldY_${item.id}"
                            )

                            Box(
                                modifier = Modifier
                                    .offset(x = animOffsetX, y = animOffsetY)
                                    .size(width = cellWidthDp, height = cellHeightDp)
                                    .pointerInput(item.id, homeItems, gridConfig, hapticEnabled, isEditingUi) {
                                        if (isEditingUi) return@pointerInput
                                        awaitEachGesture {
                                            val down = awaitFirstDown(requireUnconsumed = false)
                                            val longPressTimeout = viewConfiguration.longPressTimeoutMillis
                                            val touchSlop = viewConfiguration.touchSlop
                                            val downTime = System.currentTimeMillis()

                                            var longPressTriggered = false
                                            var isDragging = false
                                            var cancelledBySwipe = false
                                            var preLongPressDrag = Offset.Zero
                                            var totalDragAfterLongPress = Offset.Zero
                                            var lastSnappedCell: Pair<Int, Int>? = item.col to item.row

                                            while (true) {
                                                val event = if (!longPressTriggered) {
                                                    val rem = (longPressTimeout - (System.currentTimeMillis() - downTime))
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
                                                        continue
                                                    }
                                                    timed
                                                } else {
                                                    awaitPointerEvent(PointerEventPass.Main)
                                                }

                                                val change = event.changes.firstOrNull { it.id == down.id }
                                                if (change == null || !change.pressed) {
                                                    if (!longPressTriggered && !cancelledBySwipe) {
                                                        openFolderId = item.id
                                                    } else if (longPressTriggered && !isDragging) {
                                                        folderMenuTargetId = item.id
                                                    } else if (isDragging) {
                                                        val target = hoveredCell
                                                        val dropPage = pagerState.currentPage
                                                        if (target != null &&
                                                            HomeGridRepository.canPlaceItem(
                                                                homeItems,
                                                                item.id,
                                                                dropPage,
                                                                target.first,
                                                                target.second,
                                                                gridConfig,
                                                                1,
                                                                1
                                                            )
                                                        ) {
                                                            onMoveItem(
                                                                item.id,
                                                                dropPage,
                                                                target.first,
                                                                target.second
                                                            )
                                                        }
                                                    }
                                                    draggingHomeItem = null
                                                    hoveredCell = null
                                                    edgeDirection = 0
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
                                                        ) > touchSlop
                                                    ) {
                                                        isDragging = true
                                                        draggingHomeItem = item
                                                        val originX = (item.col + 0.5f) * cellWidthPx
                                                        val originY = (item.row + 0.5f) * cellHeightPx
                                                        dragFingerOffsetInGrid = Offset(
                                                            originX + totalDragAfterLongPress.x,
                                                            originY + totalDragAfterLongPress.y
                                                        )
                                                    } else if (isDragging) {
                                                        dragFingerOffsetInGrid += delta
                                                    }

                                                    if (isDragging) {
                                                        val fx = dragFingerOffsetInGrid.x
                                                        val fy = dragFingerOffsetInGrid.y

                                                        edgeDirection = computeEdgeDirection(gridOriginInRoot.x + fx)

                                                        val targetCol = (fx / cellWidthPx)
                                                            .toInt()
                                                            .coerceIn(0, gridConfig.columns - 1)
                                                        val targetRow = (fy / cellHeightPx)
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
                                        iconSize = screenSettings.iconSizeDp.dp,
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

                                if (folderMenuTargetId == item.id) {
                                    FolderPopupMenu(
                                        folderTitle = item.title,
                                        onDeleteFolder = { confirmDeleteFolder = item },
                                        onDismiss = { folderMenuTargetId = null }
                                    )
                                }
                            }
                        }

                        is HomeItem.Widget -> {
                            val isSelectedInEdit = isEditingUi && item.id in selectedItemIds
                            val isResizingThis = item.id == resizingWidgetId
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
                                widgetInfo?.loadLabel(context.packageManager) ?: "Widget"
                            }

                            Box(
                                modifier = Modifier
                                    .zIndex(if (isResizingThis) 10f else 0f)
                                    .offset(x = cellWidthDp * item.col, y = cellHeightDp * item.row)
                                    .size(
                                        width = cellWidthDp * item.colSpan,
                                        height = cellHeightDp * item.rowSpan
                                    )
                                    .alpha(if (isBeingDragged) 0f else 1f)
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
                                            isSelectedInEdit || isResizingThis -> {
                                                Modifier.border(
                                                    2.dp,
                                                    MaterialTheme.colorScheme.primary,
                                                    RoundedCornerShape(14.dp)
                                                )
                                            }
                                            isFocusedWidget -> {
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
                                            val hostView = widgetHostManager.createHostView(item.appWidgetId) ?: View(ctx)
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
                                        val wDp = ((cellWidthDp * item.colSpan) - 8.dp).value.roundToInt().coerceAtLeast(1)
                                        val hDp = ((cellHeightDp * item.rowSpan) - 8.dp).value.roundToInt().coerceAtLeast(1)
                                        container.updateWidgetSizeIfNeeded(wDp, hDp)
                                        container.isInteractive = (!isEditingUi && resizingWidgetId == null && draggingHomeItem == null)
                                        container.onLongPress = {
                                            if (hapticEnabled) {
                                                view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                                            }
                                            widgetMenuTargetId = item.id
                                        }
                                        container.onDragStart = {
                                            widgetMenuTargetId = null
                                            draggingHomeItem = item
                                            dragFingerOffsetInGrid = Offset(
                                                x = (item.col + item.colSpan / 2f) * cellWidthPx,
                                                y = (item.row + item.rowSpan / 2f) * cellHeightPx
                                            )
                                            hoveredCell = item.col to item.row
                                        }
                                        container.onDragMove = { dx, dy ->
                                            val nextOffset = dragFingerOffsetInGrid + Offset(dx, dy)
                                            dragFingerOffsetInGrid = nextOffset
                                            val nextCell = snapWidgetTargetCell(
                                                items = homeItems,
                                                movingWidgetId = item.id,
                                                page = pagerState.currentPage,
                                                rawColFloat = (nextOffset.x / cellWidthPx) - item.colSpan / 2f,
                                                rawRowFloat = (nextOffset.y / cellHeightPx) - item.rowSpan / 2f,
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
                                            edgeDirection = computeEdgeDirection(gridOriginInRoot.x + nextOffset.x)
                                        }
                                        container.onDragEnd = { didDrag ->
                                            if (didDrag) {
                                                val target = hoveredCell
                                                val targetPage = pagerState.currentPage
                                                if (target != null) {
                                                    val ok = onMoveWidgetWithDisplacement(item.id, targetPage, target.first, target.second)
                                                    if (!ok) {
                                                        Toast.makeText(context, context.getString(R.string.error_no_space_here), Toast.LENGTH_SHORT).show()
                                                    }
                                                }
                                                draggingHomeItem = null
                                                hoveredCell = null
                                                edgeDirection = 0
                                            }
                                        }
                                    },
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(4.dp)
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

                                    // Right edge drag handle
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.CenterEnd)
                                            .width(24.dp)
                                            .fillMaxHeight()
                                            .pointerInput(item.id, cellWidthPx, gridConfig) {
                                                var accDx = 0f
                                                detectDragGestures(
                                                    onDragStart = { accDx = 0f },
                                                    onDrag = { change, dragAmount ->
                                                        change.consume()
                                                        accDx += dragAmount.x
                                                        val cw = cellWidthPx.coerceAtLeast(1f)
                                                        val deltaCols = (accDx / cw).roundToInt()
                                                        if (deltaCols != 0) {
                                                            val cur = latestWidget
                                                            val newSpan = (cur.colSpan + deltaCols)
                                                                .coerceIn(1, (gridConfig.columns - cur.col).coerceAtLeast(1))
                                                            if (newSpan != cur.colSpan) {
                                                                val ok = onResizeWidget(cur.id, newSpan, cur.rowSpan)
                                                                if (ok) {
                                                                    accDx -= (newSpan - cur.colSpan) * cw
                                                                    if (hapticEnabled) {
                                                                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                                                    }
                                                                }
                                                            }
                                                        }
                                                    }
                                                )
                                            },
                                        contentAlignment = Alignment.CenterEnd
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .padding(end = 2.dp)
                                                .size(width = 4.dp, height = 32.dp)
                                                .background(MaterialTheme.colorScheme.primary, CircleShape)
                                        )
                                    }

                                    // Left edge drag handle
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.CenterStart)
                                            .width(24.dp)
                                            .fillMaxHeight()
                                            .pointerInput(item.id, cellWidthPx, gridConfig) {
                                                var accDx = 0f
                                                detectDragGestures(
                                                    onDragStart = { accDx = 0f },
                                                    onDrag = { change, dragAmount ->
                                                        change.consume()
                                                        accDx += dragAmount.x
                                                        val cw = cellWidthPx.coerceAtLeast(1f)
                                                        val deltaCols = (accDx / cw).roundToInt()
                                                        if (deltaCols != 0) {
                                                            val cur = latestWidget
                                                            val rightEdge = cur.col + cur.colSpan
                                                            val newCol = (cur.col + deltaCols).coerceIn(0, rightEdge - 1)
                                                            val newSpan = (rightEdge - newCol).coerceAtLeast(1)
                                                            if (newCol != cur.col) {
                                                                val ok = onResizeWidgetBounds(cur.id, newCol, cur.row, newSpan, cur.rowSpan)
                                                                if (ok) {
                                                                    accDx -= (newCol - cur.col) * cw
                                                                    if (hapticEnabled) {
                                                                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                                                    }
                                                                }
                                                            }
                                                        }
                                                    }
                                                )
                                            },
                                        contentAlignment = Alignment.CenterStart
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .padding(start = 2.dp)
                                                .size(width = 4.dp, height = 32.dp)
                                                .background(MaterialTheme.colorScheme.primary, CircleShape)
                                        )
                                    }

                                    // Bottom edge drag handle
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.BottomCenter)
                                            .height(24.dp)
                                            .fillMaxWidth()
                                            .pointerInput(item.id, cellHeightPx, gridConfig) {
                                                var accDy = 0f
                                                detectDragGestures(
                                                    onDragStart = { accDy = 0f },
                                                    onDrag = { change, dragAmount ->
                                                        change.consume()
                                                        accDy += dragAmount.y
                                                        val ch = cellHeightPx.coerceAtLeast(1f)
                                                        val deltaRows = (accDy / ch).roundToInt()
                                                        if (deltaRows != 0) {
                                                            val cur = latestWidget
                                                            val newSpan = (cur.rowSpan + deltaRows)
                                                                .coerceIn(1, (gridConfig.rows - cur.row).coerceAtLeast(1))
                                                            if (newSpan != cur.rowSpan) {
                                                                val ok = onResizeWidget(cur.id, cur.colSpan, newSpan)
                                                                if (ok) {
                                                                    accDy -= (newSpan - cur.rowSpan) * ch
                                                                    if (hapticEnabled) {
                                                                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                                                    }
                                                                }
                                                            }
                                                        }
                                                    }
                                                )
                                            },
                                        contentAlignment = Alignment.BottomCenter
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .padding(bottom = 2.dp)
                                                .size(width = 32.dp, height = 4.dp)
                                                .background(MaterialTheme.colorScheme.primary, CircleShape)
                                        )
                                    }

                                    // Top edge drag handle
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopCenter)
                                            .height(24.dp)
                                            .fillMaxWidth()
                                            .pointerInput(item.id, cellHeightPx, gridConfig) {
                                                var accDy = 0f
                                                detectDragGestures(
                                                    onDragStart = { accDy = 0f },
                                                    onDrag = { change, dragAmount ->
                                                        change.consume()
                                                        accDy += dragAmount.y
                                                        val ch = cellHeightPx.coerceAtLeast(1f)
                                                        val deltaRows = (accDy / ch).roundToInt()
                                                        if (deltaRows != 0) {
                                                            val cur = latestWidget
                                                            val bottomEdge = cur.row + cur.rowSpan
                                                            val newRow = (cur.row + deltaRows).coerceIn(0, bottomEdge - 1)
                                                            val newSpan = (bottomEdge - newRow).coerceAtLeast(1)
                                                            if (newRow != cur.row) {
                                                                val ok = onResizeWidgetBounds(cur.id, cur.col, newRow, cur.colSpan, newSpan)
                                                                if (ok) {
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
                                        contentAlignment = Alignment.TopCenter
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .padding(top = 2.dp)
                                                .size(width = 32.dp, height = 4.dp)
                                                .background(MaterialTheme.colorScheme.primary, CircleShape)
                                        )
                                    }
                                }
                                if (widgetMenuTargetId == item.id) {
                                    WidgetPopupMenu(
                                        widgetTitle = widgetTitle,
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
                                        onResizeWidget = {
                                            resizingWidgetId = item.id
                                        },
                                        onDeleteWidget = {
                                            onRemoveItem(item)
                                        },
                                        onDismiss = { widgetMenuTargetId = null }
                                    )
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

            val previewY = if (tRow > 0) {
                cellHeightDp * tRow - 58.dp
            } else {
                cellHeightDp * (tRow + 1) + 4.dp
            }

            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                tonalElevation = 8.dp,
                shadowElevation = 10.dp,
                modifier = Modifier
                    .zIndex(25f)
                    .offset(
                        x = (cellWidthDp * tCol).coerceAtMost(gridWidthDp - 120.dp),
                        y = previewY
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
            folderDragOut != null -> folderDragOut!!.app
            draggingHomeItem is HomeItem.Shortcut -> {
                val s = draggingHomeItem as HomeItem.Shortcut
                appsByComponent["${s.packageName}/${s.activityName}"]
            }
            else -> null
        }

        if (floatingApp != null && mergeTarget == null) {
            Box(
                modifier = Modifier
                    .zIndex(20f)
                    .size(width = cellWidthDp, height = cellHeightDp)
                    .graphicsLayer {
                        translationX = dragFingerOffsetInGrid.x - cellWidthPx / 2f
                        translationY = dragFingerOffsetInGrid.y - cellHeightPx / 2f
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
                        translationX = dragFingerOffsetInGrid.x - cellWidthPx / 2f
                        translationY = dragFingerOffsetInGrid.y - cellHeightPx / 2f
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
        } else if (activeDraggedWidgetInfo != null) {
            val (_, wColSpan, wRowSpan) = activeDraggedWidgetInfo
            val valid = tempDisplacements != null
            val widgetLabel = when {
                externalDraggedWidget != null -> externalDraggedWidget.label
                draggingHomeItem is HomeItem.Widget -> {
                    val w = draggingHomeItem as HomeItem.Widget
                    widgetHostManager.getWidgetInfo(w.appWidgetId)?.loadLabel(context.packageManager) ?: "Widget"
                }
                else -> "Widget"
            }
            val boxW = cellWidthDp * wColSpan
            val boxH = cellHeightDp * wRowSpan
            val boxWPx = cellWidthPx * wColSpan
            val boxHPx = cellHeightPx * wRowSpan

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
                        translationX = dragFingerOffsetInGrid.x - boxWPx / 2f
                        translationY = dragFingerOffsetInGrid.y - boxHPx / 2f
                        scaleX = 1.03f
                        scaleY = 1.03f
                    }
            ) {
                when {
                    draggingHomeItem is HomeItem.Widget -> {
                        val w = draggingHomeItem as HomeItem.Widget
                        AndroidView(
                            factory = { ctx ->
                                (widgetHostManager.createHostView(w.appWidgetId)?.also { hv ->
                                    val wDp = ((cellWidthDp * w.colSpan) - 8.dp).value.roundToInt().coerceAtLeast(1)
                                    val hDp = ((cellHeightDp * w.rowSpan) - 8.dp).value.roundToInt().coerceAtLeast(1)
                                    hv.updateAppWidgetSize(
                                        android.os.Bundle(),
                                        listOf(android.util.SizeF(wDp.toFloat(), hDp.toFloat()))
                                    )
                                }) ?: View(ctx)
                            },
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(4.dp)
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
        if (pageCount > 1) {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(pageCount) { index ->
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

        if (!screenSettings.dockEnabled) {
            gridContent(contentModifier)
        } else {
            when (screenSettings.dockPosition) {
                DockPosition.BOTTOM -> Column(modifier = contentModifier) {
                    gridContent(Modifier.weight(1f).fillMaxWidth())
                    dockBlock(false)
                }
                DockPosition.TOP -> Column(modifier = contentModifier) {
                    dockBlock(false)
                    gridContent(Modifier.weight(1f).fillMaxWidth())
                }
                DockPosition.LEFT -> Row(modifier = contentModifier) {
                    dockBlock(true)
                    gridContent(Modifier.weight(1f).fillMaxHeight())
                }
                DockPosition.RIGHT -> Row(modifier = contentModifier) {
                    gridContent(Modifier.weight(1f).fillMaxHeight())
                    dockBlock(true)
                }
            }
        }

        // Open Folder Overlay (anchored near folder icon with exact measured size; smooth fade/scale in place)
        val openFolder = homeItems.firstOrNull { it.id == openFolderId } as? HomeItem.Folder
        if (openFolder != null) {
            val isDraggingOut = folderDragOut != null
            var folderSize by remember(openFolder.id) { mutableStateOf(IntSize.Zero) }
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
            val maxW = gridWidthPx.toInt().coerceAtLeast(1)
            val maxH = gridHeightPx.toInt().coerceAtLeast(1)

            val iconLeftPx = (cellWidthPx * openFolder.col).toInt()
            val iconRightPx = (cellWidthPx * (openFolder.col + 1)).toInt()
            val iconTopPx = (cellHeightPx * openFolder.row).toInt()
            val iconBottomPx = (cellHeightPx * (openFolder.row + 1)).toInt()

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
                    color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.92f),
                    tonalElevation = 8.dp,
                    shadowElevation = 16.dp,
                    modifier = Modifier
                        .offset { IntOffset(anchorXPx, anchorYPx) }
                        .onSizeChanged { folderSize = it }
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

                        val rows = openFolder.items.chunked(4)
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            rows.forEachIndexed { rowIdx, rowItems ->
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    rowItems.forEachIndexed { colIdx, ref ->
                                        val itemIndex = rowIdx * 4 + colIdx
                                        val app = appsByComponent[ref.componentKey]
                                        if (app != null) {
                                            var itemOriginInRoot by remember { mutableStateOf(Offset.Zero) }
                                            val isFolderItemFocused = focusedFolderIndex == itemIndex
                                            Box(
                                                modifier = Modifier
                                                    .size(width = 68.dp, height = 76.dp)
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
                                                    .pointerInput(openFolder.id, itemIndex, homeItems, gridConfig) {
                                                        awaitEachGesture {
                                                            try {
                                                                val down = awaitFirstDown(requireUnconsumed = false)
                                                            val longPressTimeout = viewConfiguration.longPressTimeoutMillis
                                                            val touchSlop = viewConfiguration.touchSlop
                                                            val downTime = System.currentTimeMillis()

                                                            var longPressTriggered = false
                                                            var draggingOut = false
                                                            var preDrag = Offset.Zero
                                                            var postDrag = Offset.Zero
                                                            var lastSnappedCell: Pair<Int, Int>? = null

                                                            while (true) {
                                                                val event = if (!longPressTriggered) {
                                                                    val rem = (longPressTimeout - (System.currentTimeMillis() - downTime))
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
                                                                    } else if (draggingOut) {
                                                                        val target = hoveredCell
                                                                        val dropPage = pagerState.currentPage
                                                                        if (target != null &&
                                                                            HomeGridRepository.canPlaceItem(
                                                                                homeItems,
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
                                                                                itemIndex,
                                                                                dropPage,
                                                                                target.first,
                                                                                target.second
                                                                            )
                                                                        }
                                                                        openFolderId = null
                                                                    }
                                                                    folderDragOut = null
                                                                    hoveredCell = null
                                                                    edgeDirection = 0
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
                                                                    if (!draggingOut && hypot(postDrag.x, postDrag.y) > touchSlop) {
                                                                        draggingOut = true
                                                                        folderDragOut = FolderDragOutState(
                                                                            folderId = openFolder.id,
                                                                            itemIndex = itemIndex,
                                                                            app = app
                                                                        )
                                                                        val fingerInRoot = itemOriginInRoot + change.position
                                                                        dragFingerOffsetInGrid = fingerInRoot - gridOriginInRoot
                                                                    } else if (draggingOut) {
                                                                        dragFingerOffsetInGrid += delta
                                                                    }

                                                                    if (draggingOut) {
                                                                        val fx = dragFingerOffsetInGrid.x
                                                                        val fy = dragFingerOffsetInGrid.y

                                                                        edgeDirection = computeEdgeDirection(gridOriginInRoot.x + fx)

                                                                        val targetCol = (fx / cellWidthPx)
                                                                            .toInt()
                                                                            .coerceIn(0, gridConfig.columns - 1)
                                                                        val targetRow = (fy / cellHeightPx)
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
                                                                hoveredCell = null
                                                                edgeDirection = 0
                                                            }
                                                        }
                                                    },
                                                contentAlignment = Alignment.Center
                                            ) {
                                                ShortcutGridIcon(
                                                    app = app,
                                                    iconPackPackage = screenSettings.iconPackPackage,
                                                    materialBgColor = materialBgColor,
                                                    packVersion = packVersion,
                                                    iconSize = 44.dp,
                                                    showLabel = true,
                                                    labelColor = MaterialTheme.colorScheme.onSurface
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

        // UI Edit Mode bar (Group in folder / Delete / Done)
        if (isEditingUi) {
            val selectedItems = homeItems.filter { it.id in selectedItemIds }
            val hasSelectedWidget = selectedItems.any { it is HomeItem.Widget }
            val canGroupInFolder = selectedItems.size >= 2 && !hasSelectedWidget
            val canDelete = selectedItems.isNotEmpty()

            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                tonalElevation = 6.dp,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 12.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    TextButton(
                        onClick = {
                            onGroupIntoFolder(selectedItemIds)
                            selectedItemIds = emptySet()
                            isEditingUi = false
                        },
                        enabled = canGroupInFolder
                    ) {
                        Text(stringResource(R.string.action_group_folder))
                    }
                    TextButton(
                        onClick = {
                            selectedItems.forEach { onRemoveItem(it) }
                            selectedItemIds = emptySet()
                            isEditingUi = false
                        },
                        enabled = canDelete,
                        colors = ButtonDefaults.textButtonColors(
                            contentColor = MaterialTheme.colorScheme.error
                        )
                    ) {
                        Icon(
                            Icons.Rounded.Delete,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(stringResource(R.string.action_delete))
                    }
                    TextButton(
                        onClick = {
                            selectedItemIds = emptySet()
                            isEditingUi = false
                        }
                    ) {
                        Icon(
                            Icons.Rounded.Check,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(stringResource(R.string.action_done))
                    }
                }
            }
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
        confirmDeletePage?.let { pageToDelete ->
            CompactDialog(
                onDismissRequest = { confirmDeletePage = null },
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
                    CompactDialogButton(onClick = { confirmDeletePage = null }) {
                        Text(stringResource(R.string.action_cancel))
                    }
                    CompactDialogButton(
                        onClick = {
                            confirmDeletePage = null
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

        // Dock app picker dialog when tapping an empty dock slot
        dockPickerSlot?.let { slot ->
            DockAppPickerDialog(
                apps = apps,
                iconPackPackage = screenSettings.iconPackPackage,
                materialBgColor = materialBgColor,
                packVersion = packVersion,
                onSelectApp = { app ->
                    onSetDockItem(slot, app)
                    dockPickerSlot = null
                },
                onDismiss = { dockPickerSlot = null }
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PixelDock(
    dockItems: Map<Int, FolderItemRef>,
    appsByComponent: Map<String, AppInfo>,
    slotCount: Int,
    dockBackgroundAlpha: Float,
    isVertical: Boolean,
    iconPackPackage: String?,
    materialBgColor: Int,
    packVersion: Int,
    isSecondaryScreen: Boolean,
    hasSecondaryDisplay: Boolean,
    iconSwipeGesturesEnabled: Boolean = true,
    hapticEnabled: Boolean = true,
    dockMenuSlot: Int?,
    focusedDockSlot: Int?,
    onSlotTap: (slot: Int, app: AppInfo?) -> Unit,
    onSlotLongPress: (slot: Int, app: AppInfo?) -> Unit,
    onDismissDockMenu: () -> Unit,
    onOpenOpposite: (AppInfo) -> Unit,
    onLaunchNativeShortcut: (packageName: String, shortcutId: String) -> Unit = { _, _ -> },
    onRemoveDockSlot: (Int) -> Unit
) {
    val context = LocalContext.current
    val view = LocalView.current
    val density = LocalDensity.current
    val dockScope = rememberCoroutineScope()
    val maxSwipeTravelPx = with(density) { 16.dp.toPx() }
    val swipeTriggerPx = with(density) { 24.dp.toPx() }

    Box(
        modifier = if (isVertical) {
            Modifier
                .fillMaxHeight()
                .padding(horizontal = 8.dp, vertical = 12.dp)
        } else {
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        },
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = dockBackgroundAlpha),
            tonalElevation = if (dockBackgroundAlpha > 0.05f) 8.dp else 0.dp,
            shadowElevation = if (dockBackgroundAlpha > 0.05f) 14.dp else 0.dp
        ) {
            val slotsContent: @Composable () -> Unit = {
                for (slot in 0 until slotCount) {
                    val ref = dockItems[slot]
                    val app = ref?.let { appsByComponent[it.componentKey] }
                    val bmp = if (app != null) {
                        remember(app.componentKey, iconPackPackage, packVersion, materialBgColor) {
                            IconPackManager.resolveIcon(app, iconPackPackage, materialBgColor)
                        }
                    } else {
                        null
                    }

                    val dockSwipeOffsetY = remember(slot) { Animatable(0f) }

                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .graphicsLayer { translationY = dockSwipeOffsetY.value }
                            .clip(RoundedCornerShape(14.dp))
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
                                if (app != null && hasSecondaryDisplay && iconSwipeGesturesEnabled) {
                                    Modifier.pointerInput(
                                        slot,
                                        app.componentKey,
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
                                                        if (launch) onOpenOpposite(app)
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
                            .combinedClickable(
                                onClick = { onSlotTap(slot, app) },
                                onLongClick = { onSlotLongPress(slot, app) }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (bmp != null) {
                            Image(
                                bitmap = bmp,
                                contentDescription = app?.label,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.size(42.dp)
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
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

                        if (dockMenuSlot == slot && app != null) {
                            var nativeShortcuts by remember(app.packageName) {
                                mutableStateOf<List<com.pocketlauncher.data.NativeAppShortcut>>(emptyList())
                            }
                            LaunchedEffect(app.packageName) {
                                nativeShortcuts = com.pocketlauncher.data.AppShortcutsManager
                                    .loadShortcutsForPackage(context, app.packageName)
                            }
                            ShortcutPopupMenu(
                                appLabel = app.label,
                                isSecondaryScreen = isSecondaryScreen,
                                hasSecondaryDisplay = hasSecondaryDisplay,
                                nativeShortcuts = nativeShortcuts,
                                onLaunchShortcut = { sc ->
                                    onLaunchNativeShortcut(sc.packageName, sc.id)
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
                                onUninstallApp = {
                                    val intent = Intent(Intent.ACTION_DELETE).apply {
                                        data = Uri.fromParts("package", app.packageName, null)
                                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    }
                                    runCatching { context.startActivity(intent) }
                                },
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
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    slotsContent()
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
    val miniSize = (iconSize - 12.dp) / 2f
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
                            val bmp = if (app != null) {
                                remember(app.componentKey, iconPackPackage, packVersion, materialBgColor) {
                                    IconPackManager.resolveIcon(app, iconPackPackage, materialBgColor)
                                }
                            } else {
                                null
                            }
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
