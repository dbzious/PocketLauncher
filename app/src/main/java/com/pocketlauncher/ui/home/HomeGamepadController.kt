package com.pocketlauncher.ui.home

import android.content.Context
import android.view.HapticFeedbackConstants
import android.view.View
import android.widget.Toast
import androidx.compose.foundation.pager.PagerState
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.pocketlauncher.R
import com.pocketlauncher.data.AppInfo
import com.pocketlauncher.data.DockPosition
import com.pocketlauncher.data.DockStyle
import com.pocketlauncher.data.FolderItemRef
import com.pocketlauncher.data.GridConfig
import com.pocketlauncher.data.HomeGridRepository
import com.pocketlauncher.data.HomeItem
import com.pocketlauncher.data.isResizableTile
import com.pocketlauncher.data.LauncherSettings
import com.pocketlauncher.data.ScreenSettings
import com.pocketlauncher.input.GamepadAction
import com.pocketlauncher.input.GamepadDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * Installs the HomeScreen gamepad action handler in a separate compilation unit so HomeScreen
 * stays compact and well below Android ART bytecode verification limits.
 */
internal fun installHomeGamepadHandler(
    gamepadDispatcher: GamepadDispatcher?,
    context: Context,
    view: View,
    density: Density,
    coroutineScope: CoroutineScope,
    homeScreenKey: String,
    isSecondaryScreen: Boolean,
    isDualScreenActive: Boolean,
    hapticEnabled: Boolean,
    screenSettings: ScreenSettings,
    gridConfig: GridConfig,
    homeItems: List<HomeItem>,
    dockItems: Map<Int, FolderItemRef>,
    appsByComponent: Map<String, AppInfo>,
    pageCount: Int,
    toolsPageOffset: Int,
    hasPocketHubPage: Boolean,
    isOnToolsPage: Boolean,
    currentGridPage: Int,
    pagerState: PagerState,
    homeAux: HomeAuxiliaryState,
    homeDrag: HomeDragState,
    homeGeometry: HomeGeometryState,
    editMove: EditUiMoveState,
    getFocusedDockSlot: () -> Int?,
    setFocusedDockSlot: (Int?) -> Unit,
    bumpGamepadFocusTick: () -> Unit,
    getAppPairCreateTarget: () -> Triple<Int, Int, Int>?,
    setAppPairCreateTarget: (Triple<Int, Int, Int>?) -> Unit,
    getConfirmUnlockLayoutDialog: () -> Boolean,
    setConfirmUnlockLayoutDialog: (Boolean) -> Unit,
    getLastLockedSelectMs: () -> Long,
    setLastLockedSelectMs: (Long) -> Unit,
    dismissHomeEdit: () -> Unit,
    enterHomeEdit: (Int, Int, Int) -> Unit,
    openSettingsClearingFocus: () -> Unit,
    openDrawerClearingFocus: () -> Unit,
    activateDockSlot: (Int) -> Unit,
    onAddPage: () -> Int,
    onRemovePage: (Int) -> Unit,
    onGroupIntoFolder: (Set<String>) -> Unit,
    onRemoveItem: (HomeItem) -> Unit,
    onRequestAddWidget: (Int, Int, Int) -> Unit,
    onLaunchApp: (AppInfo) -> Unit,
    onLaunchOppositeScreen: (AppInfo) -> Unit,
    onLaunchAppPair: (AppInfo, AppInfo) -> Unit,
    onLaunchPairApp: (AppInfo, Boolean) -> Unit,
    onLaunchPinnedShortcut: (String, String, Boolean) -> Unit,
    onOpenPocketHub: () -> Unit
) {
    if (gamepadDispatcher == null) return
    gamepadDispatcher.handler = { action ->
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
                    action == GamepadAction.FIRST_PAGE || action == GamepadAction.LAST_PAGE
                ) {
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
                                5 -> if (target != null && isDualScreenActive) { dismissHomeEdit(); setAppPairCreateTarget(target) }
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
                            if (HomeGridRepository.moveGroupToOppositeScreen(
                                    context, homeScreenKey,
                                    if (isSecondaryScreen) "primary" else "secondary", editMove.ids,
                                    GridConfig(targetSettings.gridColumns, targetSettings.gridRows)
                                )
                            ) {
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
                        if (action == GamepadAction.DPAD_RIGHT && !editMove.active && (item?.let { it.col + it.colSpan } ?: (cell.first + 1)) >= gridConfig.columns) {
                            homeAux.editBarFocus = enabledBarActions.minByOrNull { kotlin.math.abs(it - cell.second * 3 / gridConfig.rows.coerceAtLeast(1)) } ?: 2
                            return@run true
                        }
                        if (action == GamepadAction.DPAD_DOWN && !editMove.active && homeAux.emptyCellMenuTarget != null && (item?.let { it.row + it.rowSpan } ?: (cell.second + 1)) >= gridConfig.rows) {
                            homeAux.editBarFocus = 3
                            return@run true
                        }
                        val dx = if (action == GamepadAction.DPAD_LEFT) -1 else if (action == GamepadAction.DPAD_RIGHT) 1 else 0
                        val dy = if (action == GamepadAction.DPAD_UP) -1 else if (action == GamepadAction.DPAD_DOWN) 1 else 0
                        if (editMove.active) {
                            val nextDelta = editMove.clampedDelta(editMove.delta.first + dx, editMove.delta.second + dy, gridConfig)
                            val stepX = nextDelta.first - editMove.delta.first
                            val stepY = nextDelta.second - editMove.delta.second
                            editMove.delta = nextDelta
                            homeAux.focusedCell = (cell.first + stepX).coerceIn(0, gridConfig.columns - 1) to
                                (cell.second + stepY).coerceIn(0, gridConfig.rows - 1)
                        } else {
                            val focusedWidget = item?.takeIf { it.isResizableTile }
                            val rawCol = if (focusedWidget != null && dx > 0) focusedWidget.col + focusedWidget.colSpan else cell.first + dx
                            val rawRow = if (focusedWidget != null && dy > 0) focusedWidget.row + focusedWidget.rowSpan else cell.second + dy
                            val rawNext = rawCol.coerceIn(0, gridConfig.columns - 1) to rawRow.coerceIn(0, gridConfig.rows - 1)
                            val nextWidget = if (isOnToolsPage) null else homeItems.firstOrNull { it.isResizableTile && it.page == currentGridPage && rawNext.first in it.col until it.col + it.colSpan && rawNext.second in it.row until it.row + it.rowSpan }
                            homeAux.focusedCell = if (nextWidget != null) nextWidget.col to nextWidget.row else rawNext
                        }
                        bumpGamepadFocusTick()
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
                getAppPairCreateTarget() != null ||
                AppPairEditState.get(homeScreenKey) != null ||
                getConfirmUnlockLayoutDialog() ||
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
                    handleOpenFolderGamepadAction(
                        action = action,
                        activeOpenFolder = activeOpenFolder,
                        folderStyle = screenSettings.folderStyle,
                        homeAux = homeAux,
                        appsByComponent = appsByComponent,
                        isDualScreenActive = isDualScreenActive,
                        hapticEnabled = hapticEnabled,
                        view = view,
                        onLaunchApp = onLaunchApp,
                        onLaunchOppositeScreen = onLaunchOppositeScreen
                    )
                } else {
                    when (action) {
                        GamepadAction.TOGGLE_SETTINGS -> { openSettingsClearingFocus(); true }
                        GamepadAction.TOGGLE_DRAWER -> { openDrawerClearingFocus(); true }
                        GamepadAction.BACK -> {
                            if (homeAux.isEditingUi || homeAux.resizingWidgetId != null) {
                                homeAux.isEditingUi = false
                                homeAux.selectedItemIds = emptySet()
                                homeAux.resizingWidgetId = null
                            } else if (homeAux.focusedCell != null || getFocusedDockSlot() != null) {
                                homeAux.focusedCell = null
                                setFocusedDockSlot(null)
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
                            bumpGamepadFocusTick()
                            com.pocketlauncher.audio.SoundEffectManager.playNavTick()
                            val maxCol = (gridConfig.columns - 1).coerceAtLeast(0)
                            val maxRow = (gridConfig.rows - 1).coerceAtLeast(0)
                            val dockSlotCount = screenSettings.dockIconCount.coerceAtLeast(1)
                            val dockEnabled = screenSettings.dockEnabled
                            val dockPos = if (screenSettings.dockStyle == DockStyle.PHONE) DockPosition.BOTTOM else screenSettings.dockPosition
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
                            bumpGamepadFocusTick()
                            val curDock = getFocusedDockSlot()
                            if (curDock != null) {
                                val isVerticalDock = dockPos == DockPosition.LEFT || dockPos == DockPosition.RIGHT
                                if (isVerticalDock) {
                                    when (action) {
                                        GamepadAction.DPAD_UP -> setFocusedDockSlot((curDock - 1).coerceAtLeast(0))
                                        GamepadAction.DPAD_DOWN -> setFocusedDockSlot((curDock + 1).coerceAtMost(dockSlotCount - 1))
                                        GamepadAction.DPAD_RIGHT -> if (dockPos == DockPosition.LEFT) {
                                            setFocusedDockSlot(null)
                                            homeAux.focusedCell = normalizeCell(0, dockGeometry.rowForSlot(curDock))
                                        }
                                        GamepadAction.DPAD_LEFT -> if (dockPos == DockPosition.RIGHT) {
                                            setFocusedDockSlot(null)
                                            homeAux.focusedCell = normalizeCell(maxCol, dockGeometry.rowForSlot(curDock))
                                        }
                                        else -> {}
                                    }
                                } else {
                                    when (action) {
                                        GamepadAction.DPAD_LEFT -> setFocusedDockSlot((curDock - 1).coerceAtLeast(0))
                                        GamepadAction.DPAD_RIGHT -> setFocusedDockSlot((curDock + 1).coerceAtMost(dockSlotCount - 1))
                                        GamepadAction.DPAD_UP -> if (dockPos == DockPosition.BOTTOM) {
                                            setFocusedDockSlot(null)
                                            homeAux.focusedCell = normalizeCell(dockGeometry.columnForSlot(curDock), maxRow)
                                        }
                                        GamepadAction.DPAD_DOWN -> if (dockPos == DockPosition.TOP) {
                                            setFocusedDockSlot(null)
                                            homeAux.focusedCell = normalizeCell(dockGeometry.columnForSlot(curDock), 0)
                                        }
                                        else -> {}
                                    }
                                }
                            } else {
                                val cur = homeAux.focusedCell
                                if (cur == null) {
                                    val firstAppOnPage = initialHomeIcon(homeItems, curPage)
                                    val rightmostBottomDockItem = if (dockEnabled && dockPos == DockPosition.BOTTOM) {
                                        initialBottomDockSlot(dockItems.keys, dockSlotCount)
                                    } else null
                                    if (rightmostBottomDockItem != null) {
                                        setFocusedDockSlot(rightmostBottomDockItem)
                                    } else if (firstAppOnPage != null) {
                                        homeAux.focusedCell = firstAppOnPage.col to firstAppOnPage.row
                                    } else if (dockEnabled) {
                                        val firstDockApp = (0 until dockSlotCount).firstOrNull { dockItems[it] != null }
                                        setFocusedDockSlot(firstDockApp ?: 0)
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
                                                setFocusedDockSlot(dockGeometry.slotForRow(topEdge, bottomEdge - topEdge + 1))
                                            } else if (leftEdge > 0) {
                                                homeAux.focusedCell = normalizeCell(leftEdge - 1, r)
                                            }
                                        }
                                        GamepadAction.DPAD_RIGHT -> {
                                            if (rightEdge >= maxCol && dockEnabled && dockPos == DockPosition.RIGHT) {
                                                homeAux.focusedCell = null
                                                setFocusedDockSlot(dockGeometry.slotForRow(topEdge, bottomEdge - topEdge + 1))
                                            } else if (rightEdge < maxCol) {
                                                homeAux.focusedCell = normalizeCell(rightEdge + 1, r)
                                            }
                                        }
                                        GamepadAction.DPAD_UP -> {
                                            if (topEdge == 0 && dockEnabled && dockPos == DockPosition.TOP) {
                                                homeAux.focusedCell = null
                                                setFocusedDockSlot(dockGeometry.slotForColumn(leftEdge, rightEdge - leftEdge + 1))
                                            } else if (topEdge > 0) {
                                                homeAux.focusedCell = normalizeCell(c, topEdge - 1)
                                            }
                                        }
                                        GamepadAction.DPAD_DOWN -> {
                                            if (bottomEdge >= maxRow && dockEnabled && dockPos == DockPosition.BOTTOM) {
                                                homeAux.focusedCell = null
                                                setFocusedDockSlot(dockGeometry.slotForColumn(leftEdge, rightEdge - leftEdge + 1))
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
                            val slot = getFocusedDockSlot()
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
                                    is HomeItem.Widget -> {
                                        if (item.isUnboundPlaceholder) {
                                            com.pocketlauncher.widget.WidgetBindDelegate.requestRebind(homeScreenKey, item)
                                        }
                                    }
                                    is HomeItem.GameShortcut -> {
                                        val g = com.pocketlauncher.data.games.GameLibraryRepository.state.value.games.firstOrNull { it.id == item.gameId }
                                        com.pocketlauncher.ui.games.launchPocketHubGameFromHome(context, g, homeScreenKey, coroutineScope)
                                    }
                                    is HomeItem.GameSystemFolder -> homeAux.openGameSystemFolderId = item.id
                                    is HomeItem.HubWidget -> {
                                        val prefs = com.pocketlauncher.data.LauncherSettings.prefs.value
                                        val hostTarget = if (prefs.isPocketHubDualScreen()) prefs.gameHubPreferredHostScreen else homeScreenKey
                                        when (com.pocketlauncher.data.HubWidgetType.fromName(item.widgetType)) {
                                            com.pocketlauncher.data.HubWidgetType.SEARCH_BAR -> {
                                                com.pocketlauncher.data.games.GameLibraryRepository.setSearchOverlayOpen(true, targetScreenKey = homeScreenKey)
                                            }
                                            com.pocketlauncher.data.HubWidgetType.ACTIVITY_LOG -> {
                                                onOpenPocketHub()
                                                com.pocketlauncher.data.games.GameLibraryRepository.requestOpenOverlay(
                                                    hostTarget,
                                                    com.pocketlauncher.data.games.GameLibraryRepository.HubQuickOverlay.ACTIVITY_LOG
                                                )
                                            }
                                            com.pocketlauncher.data.HubWidgetType.SURPRISE_ME -> {
                                                onOpenPocketHub()
                                                com.pocketlauncher.data.games.GameLibraryRepository.requestOpenOverlay(
                                                    hostTarget,
                                                    com.pocketlauncher.data.games.GameLibraryRepository.HubQuickOverlay.SURPRISE_ME
                                                )
                                            }
                                            else -> onOpenPocketHub()
                                        }
                                    }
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
                                val slot = getFocusedDockSlot()
                                if (slot != null) {
                                    val app = dockItems[slot]?.let { appsByComponent[it.componentKey] }
                                    if (app != null) {
                                        if (hapticEnabled) view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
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
                                            if (hapticEnabled) view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                                            onLaunchPinnedShortcut(item.packageName, pId, true)
                                        } else {
                                            appsByComponent["${item.packageName}/${item.activityName}"]?.let { app ->
                                                if (hapticEnabled) view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                                                onLaunchOppositeScreen(app)
                                            }
                                        }
                                    }
                                }
                            }
                            true
                        }
                        GamepadAction.CONTEXT_MENU -> {
                            val slot = getFocusedDockSlot()
                            if (slot != null) {
                                if (dockItems[slot] != null) homeAux.dockMenuSlot = slot
                                else homeAux.dockPickerSlot = slot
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
                                    is HomeItem.Widget -> {
                                        homeAux.widgetMenuTargetId = item.id
                                        if (!screenSettings.lockLayout) homeAux.resizingWidgetId = item.id
                                    }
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
                                if (now - getLastLockedSelectMs() < 2500L) {
                                    setLastLockedSelectMs(0L)
                                    setConfirmUnlockLayoutDialog(true)
                                } else {
                                    setLastLockedSelectMs(now)
                                    Toast.makeText(context, context.getString(R.string.layout_locked_toast), Toast.LENGTH_SHORT).show()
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
            homeItems, currentGridPage, homeAux.focusedCell, getFocusedDockSlot(), dockItems, homeAux.openFolderId,
            homeAux.resizingWidgetId != null, isDualScreenActive,
            homeAux.shortcutMenuTargetId != null || homeAux.folderMenuTargetId != null || homeAux.widgetMenuTargetId != null ||
                homeAux.appPairMenuTargetId != null || getAppPairCreateTarget() != null || AppPairEditState.get(homeScreenKey) != null ||
                getConfirmUnlockLayoutDialog() || homeAux.dockMenuSlot != null || homeAux.emptyCellMenuTarget != null || homeAux.dockPickerSlot != null ||
                homeAux.confirmDeleteFolder != null || homeAux.confirmDeletePage != null
        )
        handled
    }
}
