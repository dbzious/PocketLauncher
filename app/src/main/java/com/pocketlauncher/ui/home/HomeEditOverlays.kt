package com.pocketlauncher.ui.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.pocketlauncher.R
import com.pocketlauncher.data.AppCategory
import com.pocketlauncher.data.AppInfo
import com.pocketlauncher.data.HomeItem
import com.pocketlauncher.data.ScreenSettings
import com.pocketlauncher.input.GamepadDispatcher
import com.pocketlauncher.ui.components.horizontalFade
import com.pocketlauncher.ui.theme.LocalAnimationsEnabled

/**
 * Extracted Edit UI footer, selection bar, opposite-screen drop zone, dock smart-folder picker,
 * and PocketHub desktop overlays from [HomeScreen] to keep [HomeScreen] compact and under 2,000 lines.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun BoxScope.HomeEditAndAuxOverlays(
    homeScreenKey: String,
    homeItems: List<HomeItem>,
    apps: List<AppInfo>,
    screenSettings: ScreenSettings,
    isDualScreenActive: Boolean,
    isSecondaryScreen: Boolean,
    isPreviewMode: Boolean,
    pageCount: Int,
    currentGridPage: Int,
    materialBgColor: Int,
    packVersion: Int,
    oppositeZoneAlpha: Float,
    gamepadDispatcher: GamepadDispatcher?,
    homeGeometry: HomeGeometryState,
    homeAux: HomeAuxiliaryState,
    dockSmartFolderCategory: AppCategory?,
    onDismissDockSmartFolder: () -> Unit,
    onDismissHomeEdit: () -> Unit,
    onRequestAddWidget: (Int, Int, Int) -> Unit,
    onRequestAppPairCreate: (Triple<Int, Int, Int>) -> Unit,
    onRemovePage: (Int) -> Unit,
    onOpenSettings: () -> Unit,
    onGroupIntoFolder: (Set<String>) -> Unit,
    onRemoveItem: (HomeItem) -> Unit,
    onLaunchApp: (AppInfo) -> Unit
) {
    val animEnabled = LocalAnimationsEnabled.current

    AnimatedVisibility(
        visible = homeAux.emptyCellMenuTarget != null,
        modifier = Modifier
            .align(Alignment.BottomCenter)
            .fillMaxWidth(),
        enter = if (animEnabled) fadeIn() + slideInVertically { it / 2 } else EnterTransition.None,
        exit = if (animEnabled) fadeOut() + slideOutVertically { it / 2 } else ExitTransition.None
    ) {
        val target = homeAux.emptyCellMenuTarget
        val footerScroll = rememberEditFooterScroll(gamepadDispatcher?.rightStickX ?: 0f, homeAux.confirmDeletePage != null)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 14.dp)
                .horizontalFade(
                    footerScroll,
                    glowColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)
                )
                .horizontalScroll(footerScroll),
            horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (!screenSettings.lockLayout && target != null) {
                EditFooterButton(
                    focused = homeAux.editBarFocus == 3,
                    onClick = { onDismissHomeEdit(); onRequestAddWidget(target.first, target.second, target.third) }
                ) {
                    Icon(Icons.Rounded.Widgets, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.menu_add_widget))
                }
                EditFooterButton(
                    focused = homeAux.editBarFocus == 4,
                    onClick = { SmartFolderUi.open(homeScreenKey, target); onDismissHomeEdit() }
                ) {
                    Icon(Icons.Rounded.Folder, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.smart_folder_add))
                }
                if (isDualScreenActive) {
                    EditFooterButton(
                        focused = homeAux.editBarFocus == 5,
                        onClick = { onDismissHomeEdit(); onRequestAppPairCreate(target) }
                    ) {
                        Icon(Icons.Rounded.Apps, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.menu_add_app_pair))
                    }
                }
                val deleteScreenVisible = pageCount > 1 && currentGridPage in 1 until pageCount
                AnimatedVisibility(
                    visible = deleteScreenVisible,
                    enter = if (animEnabled) expandHorizontally(animationSpec = tween(260), expandFrom = Alignment.Start) + fadeIn(animationSpec = tween(160)) else EnterTransition.None,
                    exit = if (animEnabled) shrinkHorizontally(animationSpec = tween(260), shrinkTowards = Alignment.Start) + fadeOut(animationSpec = tween(120)) else ExitTransition.None
                ) {
                    EditFooterButton(
                        focused = homeAux.editBarFocus == 6,
                        onClick = {
                            if (homeItems.none { it.page == currentGridPage }) {
                                onRemovePage(currentGridPage)
                            } else {
                                homeAux.editBarFocus = -1
                                homeAux.confirmDeleteFocused = -1
                                homeAux.confirmDeletePage = currentGridPage
                            }
                        }
                    ) {
                        Icon(Icons.Rounded.DeleteSweep, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.menu_delete_screen))
                    }
                }
            }
            EditFooterButton(
                focused = homeAux.editBarFocus == 7,
                onClick = { onDismissHomeEdit(); onOpenSettings() }
            ) {
                Icon(Icons.Rounded.Settings, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.menu_app_settings))
            }
        }
    }

    // UI Edit Mode selection bar (Group in folder / Delete / Done)
    AnimatedVisibility(
        visible = homeAux.isEditingUi,
        enter = if (animEnabled) slideInHorizontally(
            animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
            initialOffsetX = { it }
        ) + fadeIn(animationSpec = MaterialTheme.motionScheme.fastEffectsSpec()) else EnterTransition.None,
        exit = if (animEnabled) slideOutHorizontally(
            animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
            targetOffsetX = { it }
        ) + fadeOut(animationSpec = MaterialTheme.motionScheme.fastEffectsSpec()) else ExitTransition.None,
        modifier = Modifier
            .align(Alignment.CenterEnd)
            .padding(end = 4.dp)
    ) {
        val selectedItems = homeItems.filter { it.id in homeAux.selectedItemIds }
        val hasUnsupportedFolderItem = selectedItems.any {
            (it !is HomeItem.Shortcut && it !is HomeItem.Folder) || (it is HomeItem.Folder && it.smartCategory != null)
        }
        val canGroupInFolder = selectedItems.size >= 2 && !hasUnsupportedFolderItem
        val canDelete = selectedItems.isNotEmpty()

        EditSelectionBar(
            focused = homeAux.editBarFocus,
            canGroup = canGroupInFolder,
            canDelete = canDelete,
            onGroup = {
                onGroupIntoFolder(homeAux.selectedItemIds)
                homeAux.selectedItemIds = emptySet()
                if (homeAux.emptyCellMenuTarget == null) homeAux.isEditingUi = false
            },
            onDelete = {
                selectedItems.forEach { onRemoveItem(it) }
                homeAux.selectedItemIds = emptySet()
                if (homeAux.emptyCellMenuTarget == null) homeAux.isEditingUi = false
            },
            onDone = onDismissHomeEdit
        )
    }

    AnimatedVisibility(
        visible = isDualScreenActive && !isPreviewMode &&
            (homeAux.draggingHomeItem != null || homeAux.folderDragOut != null),
        enter = if (animEnabled) fadeIn(animationSpec = MaterialTheme.motionScheme.fastEffectsSpec()) +
            scaleIn(animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(), initialScale = 0.94f) else EnterTransition.None,
        exit = if (animEnabled) fadeOut(animationSpec = MaterialTheme.motionScheme.fastEffectsSpec()) +
            scaleOut(animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(), targetScale = 0.94f) else ExitTransition.None,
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
                onDismissDockSmartFolder()
                onLaunchApp(app)
            },
            onSelectSpecialRef = { onDismissDockSmartFolder() },
            onDismiss = onDismissDockSmartFolder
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

@Composable
internal fun HomeDockOverlayBlock(
    isVertical: Boolean,
    dockItems: Map<Int, com.pocketlauncher.data.FolderItemRef>,
    dockItemsForDisplay: Map<Int, com.pocketlauncher.data.FolderItemRef>,
    appsByComponent: Map<String, AppInfo>,
    screenSettings: ScreenSettings,
    materialBgColor: Int,
    packVersion: Int,
    isSecondaryScreen: Boolean,
    isDualScreenActive: Boolean,
    iconSwipeGesturesEnabled: Boolean,
    hapticEnabled: Boolean,
    contextBlurRadius: Float,
    gridConfig: com.pocketlauncher.data.GridConfig,
    currentGridPage: Int,
    focusedDockSlot: Int?,
    preferredScreenByPackage: Map<String, String>,
    homeAux: HomeAuxiliaryState,
    homeDrag: HomeDragState,
    homeGeometry: HomeGeometryState,
    view: android.view.View,
    density: androidx.compose.ui.unit.Density,
    clearContextPopups: () -> Unit,
    activateDockSlot: (Int) -> Unit,
    onChangePreferredScreen: (AppInfo) -> Unit,
    onReorderDockItems: (Int, Int, Int) -> Unit,
    onDropAppAt: (AppInfo, Int, Int, Int) -> Boolean,
    onRemoveDockItem: (Int) -> Unit,
    onLaunchOppositeScreen: (AppInfo) -> Unit,
    onLaunchPinnedShortcut: (String, String, Boolean) -> Unit,
    onUninstallApp: (AppInfo) -> Unit
) {
    androidx.compose.foundation.layout.Box(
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
            onSlotTap = { slot, _ -> activateDockSlot(slot) },
            onSlotLongPress = { slot, app ->
                if (hapticEnabled) view.performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS)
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
                    val touchWithinSlot = bounds?.let { rootPosition - it.topLeft } ?: androidx.compose.ui.geometry.Offset.Zero
                    homeDrag.dockDragGrabOffset = androidx.compose.ui.geometry.Offset(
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
                        if (target != null && onDropAppAt(app, currentGridPage, target.first, target.second)) {
                            onRemoveDockItem(sourceSlot)
                        }
                    }
                }
                homeDrag.dockDragSourceSlot = null
                homeDrag.dockDraggedApp = null
                homeDrag.dockDragEscaped = false
                homeDrag.dockDropTargetSlot = null
            },
            onDismissDockMenu = { homeAux.dockMenuSlot = null },
            onOpenOpposite = onLaunchOppositeScreen,
            onLaunchNativeShortcut = { pkg, shortcutId -> onLaunchPinnedShortcut(pkg, shortcutId, false) },
            onUninstallApp = onUninstallApp,
            onRemoveDockSlot = onRemoveDockItem
        )
    }
}
