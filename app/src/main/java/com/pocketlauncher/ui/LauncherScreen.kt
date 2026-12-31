package com.pocketlauncher.ui

import android.app.Activity
import android.content.Intent
import android.graphics.Color as AndroidColor
import android.graphics.drawable.ColorDrawable
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.tappableElement
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import kotlin.math.roundToInt
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.dp
import com.pocketlauncher.R
import com.pocketlauncher.data.AppCategory
import com.pocketlauncher.data.AppInfo
import com.pocketlauncher.data.FolderItemRef
import com.pocketlauncher.data.GridConfig
import com.pocketlauncher.data.HomeGridRepository
import com.pocketlauncher.data.HomeItem
import com.pocketlauncher.data.IconPackManager
import com.pocketlauncher.data.LauncherPrefs
import com.pocketlauncher.data.LauncherSettings
import com.pocketlauncher.data.ScreenSettings
import com.pocketlauncher.display.DisplayState
import com.pocketlauncher.input.GamepadAction
import com.pocketlauncher.input.GamepadDispatcher
import com.pocketlauncher.ui.components.CompactDialog
import com.pocketlauncher.ui.components.CompactDialogButton
import com.pocketlauncher.ui.components.DrawerAppPopupMenu
import com.pocketlauncher.ui.drawer.AppDrawerScreen
import com.pocketlauncher.ui.home.HomeScreen
import com.pocketlauncher.ui.settings.SettingsScreen
import com.pocketlauncher.ui.widgets.WidgetPickerSheet
import com.pocketlauncher.widget.WidgetHostManager
import com.pocketlauncher.widget.WidgetOption
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun LauncherScreen(
    apps: List<AppInfo>,
    homeItems: List<HomeItem>,
    dockItems: Map<Int, FolderItemRef>,
    pageCount: Int,
    prefs: LauncherPrefs,
    displayState: DisplayState,
    widgetHostManager: WidgetHostManager,
    isSecondaryScreen: Boolean,
    isPreviewMode: Boolean = false,
    suppressGamepadHints: Boolean = false,
    forceWallpaperBlur: Boolean = false,
    homePressTick: Int = 0,
    homePressFromBackground: Boolean = false,
    externalOpenPanel: String? = null,
    onExternalOpenPanelConsumed: () -> Unit = {},
    onOpenOppositePanel: (String) -> Unit = {},
    gamepadDispatcher: GamepadDispatcher? = null,
    onLaunchOnDisplay: (AppInfo, Int?) -> Unit,
    onAddAppPair: (topApp: AppInfo, bottomApp: AppInfo, label: String, page: Int, col: Int, row: Int) -> Unit = { _, _, _, _, _, _ -> },
    onLaunchAppPair: (topApp: AppInfo, bottomApp: AppInfo) -> Unit = { _, _ -> },
    onCreateShortcut: (AppInfo, preferredPage: Int) -> Unit,
    onDropAppAt: (AppInfo, page: Int, col: Int, row: Int) -> Boolean = { _, _, _, _ -> false },
    onGroupIntoFolder: (Set<String>) -> Unit = {},
    onSelectWidgetAuto: (WidgetOption, preferredPage: Int) -> Unit,
    onDropWidgetAt: (WidgetOption, page: Int, col: Int, row: Int) -> Unit,
    onMoveWidgetWithDisplacement: (widgetId: String, newPage: Int, newCol: Int, newRow: Int) -> Boolean,
    onResizeWidget: (widgetId: String, newColSpan: Int, newRowSpan: Int) -> Boolean,
    onResizeWidgetBounds: (widgetId: String, newCol: Int, newRow: Int, newColSpan: Int, newRowSpan: Int) -> Boolean = { _, _, _, _, _ -> false },
    onAddPage: () -> Int,
    onRemovePage: (pageIndex: Int) -> Unit,
    onMoveItem: (itemId: String, newPage: Int, newCol: Int, newRow: Int) -> Unit,
    onMoveItemToOppositeScreen: (itemId: String) -> Boolean = { false },
    onMoveFolderItemToOppositeScreen: (folderId: String, itemIndex: Int) -> Boolean = { _, _ -> false },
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
    onSyncScreensChange: (Boolean) -> Unit,
    onUpdateScreenSettings: (isSecondary: Boolean, (ScreenSettings) -> ScreenSettings) -> Unit,
    onHapticToggle: (Boolean) -> Unit,
    onDynamicColorsToggle: (Boolean) -> Unit,
    onSecondaryActionClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val hasToolsPage = isSecondaryScreen && prefs.isDualScreenActive() && displayState.hasSecondaryDisplay && prefs.bottomScreenToolsEnabled
    val toolsPageOffset = if (hasToolsPage) 1 else 0
    var homeEditPageEnabled by remember { mutableStateOf(false) }
    val isHardwareDualScreen = prefs.isDualScreenActive(displayState.hasSecondaryDisplay)
    val isHubDualScreen = prefs.isPocketHubDualScreen(displayState.hasSecondaryDisplay)
    val hasPocketHubOnThisScreen = prefs.isPocketHubVisibleOnScreen(isSecondaryScreen, displayState.hasSecondaryDisplay)
    val hasPocketHubPage = hasPocketHubOnThisScreen && !homeEditPageEnabled
    val pagerLayout = com.pocketlauncher.ui.home.HomePagerLayout(
        hasToolsPage = hasToolsPage,
        gridPageCount = pageCount,
        hasAddPagePlaceholder = homeEditPageEnabled && pageCount < HomeGridRepository.MAX_PAGES,
        hasPocketHubPage = hasPocketHubPage
    )
    val horizontalPagerState = rememberPagerState(
        initialPage = toolsPageOffset,
        pageCount = { pagerLayout.totalPageCount }
    )
    var prevToolsPageOffset by remember { mutableStateOf(toolsPageOffset) }
    LaunchedEffect(toolsPageOffset, pageCount, pagerLayout.totalPageCount) {
        if (prevToolsPageOffset != toolsPageOffset) {
            val delta = toolsPageOffset - prevToolsPageOffset
            prevToolsPageOffset = toolsPageOffset
            horizontalPagerState.scrollToPage(pagerLayout.clampPagerPage(horizontalPagerState.currentPage + delta))
        } else {
            val clamped = pagerLayout.clampPagerPage(horizontalPagerState.currentPage)
            if (horizontalPagerState.currentPage != clamped) {
                horizontalPagerState.scrollToPage(clamped)
            }
        }
    }
    val coroutineScope = rememberCoroutineScope()
    val homeScreenKey = if (isSecondaryScreen) "secondary" else "primary"
    val scrollRequests by HomeGridRepository.scrollRequestByScreen.collectAsState()
    var lastHandledHomeScrollRequest by remember(homeScreenKey) { mutableStateOf<Long?>(null) }
    var drawerMenuTarget by remember { mutableStateOf<Pair<AppInfo, IntRect>?>(null) }
    var showDrawer by remember { mutableStateOf(false) }
    var drawerClosedByDrag by remember { mutableStateOf(false) }
    var externalDraggedApp by remember { mutableStateOf<AppInfo?>(null) }
    var externalAppDragRootPos by remember { mutableStateOf<Offset?>(null) }
    var externalAppDropTarget by remember { mutableStateOf<Triple<Int, Int, Int>?>(null) }
    var showSettings by remember { mutableStateOf(false) }
    var categoriesPromptFocusIdx by remember { mutableStateOf(1) }
    var openDrawerSettingsFromDrawer by remember { mutableStateOf(false) }
    val showGameHub = pagerLayout.isPocketHubPage(horizontalPagerState.currentPage)
    val dualForHubSwap = isHubDualScreen
    val isHostScreenForHub = !dualForHubSwap || prefs.gameHubPreferredHostScreen == homeScreenKey
    val oppositeScreenKey = if (homeScreenKey == "secondary") "primary" else "secondary"
    var openGameHubSettingsFromHub by remember { mutableStateOf(false) }
    var preHubGridPage by remember(homeScreenKey) { mutableStateOf(toolsPageOffset) }
    LaunchedEffect(horizontalPagerState.settledPage, pagerLayout) {
        val settled = horizontalPagerState.settledPage
        if (!pagerLayout.isPocketHubPage(settled) && settled in toolsPageOffset..pagerLayout.lastGridPageIndex) {
            preHubGridPage = settled
        }
    }
    val pagerScrollJob = remember { arrayOf<kotlinx.coroutines.Job?>(null) }
    fun scrollPagerCleanly(targetIdx: Int, animate: Boolean) {
        pagerScrollJob[0]?.cancel()
        pagerScrollJob[0] = coroutineScope.launch {
            if (animate) {
                horizontalPagerState.animateScrollToPage(
                    targetIdx,
                    animationSpec = androidx.compose.animation.core.tween(
                        durationMillis = 200,
                        easing = androidx.compose.animation.core.FastOutSlowInEasing
                    )
                )
            } else {
                horizontalPagerState.scrollToPage(targetIdx)
            }
        }
    }
    fun openPocketHubPage(animate: Boolean = true, syncOpposite: Boolean = true) {
        val currentPrefs = com.pocketlauncher.data.LauncherSettings.prefs.value
        if (!currentPrefs.isPocketHubVisibleOnScreen(isSecondaryScreen, displayState.hasSecondaryDisplay)) return
        val targetIdx = pagerLayout.pocketHubPageIndex ?: return
        val settled = horizontalPagerState.settledPage
        if (!pagerLayout.isPocketHubPage(settled) && settled in toolsPageOffset..pagerLayout.lastGridPageIndex) {
            preHubGridPage = settled
        }
        showDrawer = false
        showSettings = false
        if (syncOpposite && dualForHubSwap && com.pocketlauncher.data.LauncherSettings.prefs.value.gameHubAutoSyncCompanion) {
            com.pocketlauncher.data.games.GameLibraryRepository.requestCompanionSync(oppositeScreenKey, open = true)
        }
        scrollPagerCleanly(targetIdx, animate)
    }
    fun closePocketHubPage(animate: Boolean = true, syncOpposite: Boolean = true) {
        val targetIdx = preHubGridPage.coerceIn(toolsPageOffset, pagerLayout.lastGridPageIndex)
        if (syncOpposite && dualForHubSwap && !com.pocketlauncher.data.games.GameLibraryRepository.isRecentSwap()) {
            com.pocketlauncher.data.games.GameLibraryRepository.requestCompanionSync(oppositeScreenKey, open = false)
        }
        scrollPagerCleanly(targetIdx, animate)
    }
    PocketHubDualScreenSyncEffects(
        homeScreenKey = homeScreenKey,
        oppositeScreenKey = oppositeScreenKey,
        isSecondaryScreen = isSecondaryScreen,
        dualForHubSwap = dualForHubSwap,
        isHostScreenForHub = isHostScreenForHub,
        showGameHub = showGameHub,
        showDrawer = showDrawer,
        showSettings = showSettings,
        prefs = prefs,
        pagerLayout = pagerLayout,
        horizontalPagerState = horizontalPagerState,
        onClearOverlays = {
            showDrawer = false
            showSettings = false
            com.pocketlauncher.data.games.GameLibraryRepository.setSearchOverlayOpen(false)
        },
        onOpenPocketHubLocal = { openPocketHubPage(animate = true, syncOpposite = false) },
        onClosePocketHubLocal = { closePocketHubPage(animate = true, syncOpposite = false) },
        onGoFirstHomePageLocal = { scrollPagerCleanly(toolsPageOffset, animate = true) }
    )
    val activeGameHubHost by com.pocketlauncher.data.games.GameLibraryRepository.activeHostScreen.collectAsState()
    val isGameRunningOnTop by com.pocketlauncher.data.games.GameLibraryRepository.isGameRunningOnTop.collectAsState()
    val selectedGameHubEntry by com.pocketlauncher.data.games.GameLibraryRepository.selectedGame.collectAsState()
    var showWidgetPicker by remember { mutableStateOf(false) }
    var widgetPickerClosedByDrag by remember { mutableStateOf(false) }
    var externalDraggedWidget by remember { mutableStateOf<WidgetOption?>(null) }
    var externalDragRootPos by remember { mutableStateOf<Offset?>(null) }
    var externalDropTarget by remember { mutableStateOf<Triple<Int, Int, Int>?>(null) }
    var isFolderOpen by remember { mutableStateOf(false) }
    var isHomeContextMenuOpen by remember { mutableStateOf(false) }
    var preferredScreenEditTarget by remember { mutableStateOf<AppInfo?>(null) }
    var overlayPullFraction by remember { mutableStateOf(0f) }
    LaunchedEffect(homeScreenKey, horizontalPagerState.currentPage, pageCount, toolsPageOffset) {
        HomeGridRepository.setCurrentPage(homeScreenKey, (horizontalPagerState.currentPage - toolsPageOffset).coerceIn(0, (pageCount - 1).coerceAtLeast(0)))
    }

    LaunchedEffect(homeScreenKey, scrollRequests[homeScreenKey], pageCount, toolsPageOffset) {
        val request = scrollRequests[homeScreenKey] ?: return@LaunchedEffect
        if (lastHandledHomeScrollRequest == request.second) return@LaunchedEffect
        val requestedPage = request.first
        val targetPage = requestedPage.coerceIn(0, (pageCount - 1).coerceAtLeast(0)) + toolsPageOffset
        if (horizontalPagerState.currentPage != targetPage) {
            if (showGameHub && dualForHubSwap) {
                com.pocketlauncher.data.games.GameLibraryRepository.requestCompanionSync(oppositeScreenKey, open = false)
            }
            scrollPagerCleanly(targetPage, animate = com.pocketlauncher.data.LauncherSettings.prefs.value.animationsEnabled)
        }
        lastHandledHomeScrollRequest = request.second
    }

    LaunchedEffect(showDrawer) {
        if (showDrawer) {
            com.pocketlauncher.data.AppRepository.loadAppsIfNeeded(context, forceRefresh = true)
        }
    }

    LauncherHomeButtonEffect(
        homePressTick = homePressTick,
        homePressFromBackground = homePressFromBackground,
        showGameHub = showGameHub,
        hasOpenOverlays = showDrawer || showSettings || showWidgetPicker || isFolderOpen || isHomeContextMenuOpen,
        pocketHubEnabled = hasPocketHubOnThisScreen,
        dualForHubSwap = dualForHubSwap,
        oppositeScreenKey = oppositeScreenKey,
        onClearOverlays = {
            showSettings = false
            showDrawer = false
            showWidgetPicker = false
            drawerMenuTarget = null
            com.pocketlauncher.data.games.GameLibraryRepository.setSearchOverlayOpen(false)
        },
        onGoFirstHomePage = { scrollPagerCleanly(toolsPageOffset, animate = true) },
        onOpenPocketHub = { openPocketHubPage(animate = true, syncOpposite = dualForHubSwap) }
    )

    LaunchedEffect(externalOpenPanel) {
        when (externalOpenPanel) {
            "settings" -> {
                openDrawerSettingsFromDrawer = false
                openGameHubSettingsFromHub = false
                showSettings = true
                onExternalOpenPanelConsumed()
            }
            "drawer" -> {
                drawerClosedByDrag = false
                showSettings = false
                if (showGameHub) closePocketHubPage(animate = false)
                showDrawer = true
                onExternalOpenPanelConsumed()
            }
        }
    }

    val hideApp: (AppInfo) -> Unit = { app ->
        onUpdateScreenSettings(false) { it.copy(hiddenPackages = it.hiddenPackages + app.packageName) }
        onUpdateScreenSettings(true) { it.copy(hiddenPackages = it.hiddenPackages + app.packageName) }
        HomeGridRepository.removeItemsForPackage(context, app.packageName)
    }
    val requestUninstall = com.pocketlauncher.ui.components.rememberUninstallAppHandler(hideApp)
    val storedScreenSettings = prefs.forScreen(isSecondaryScreen)
    val screenSettings = if (storedScreenSettings.tintAdaptiveIcons && !storedScreenSettings.iconPackPackage.isNullOrBlank()) {
        storedScreenSettings.copy(iconPackPackage = IconPackManager.tintKey(storedScreenSettings.iconPackPackage))
    } else storedScreenSettings
    val materialBgColor = MaterialTheme.colorScheme.primaryContainer.toArgb()
    val materialTintColor = MaterialTheme.colorScheme.onPrimaryContainer.toArgb()
    val systemPaletteSig = IconPackManager.systemPaletteSignature(context)

    LaunchedEffect(screenSettings.iconPackPackage, apps, materialBgColor, materialTintColor, systemPaletteSig) {
        IconPackManager.ensurePackLoaded(
            context = context,
            iconPackPackage = screenSettings.iconPackPackage,
            apps = apps,
            materialBgColor = materialBgColor,
            materialTintColor = materialTintColor
        )
    }

    val resolvedHomeItems = remember(homeItems, apps, screenSettings.hiddenPackages) {
        homeItems.map { item ->
            if (item is HomeItem.Folder && item.smartCategory != null) {
                val category = com.pocketlauncher.data.AppCategory.entries.firstOrNull { it.name == item.smartCategory }
                val members = if (category == null) emptyList() else com.pocketlauncher.data.SmartFolderContents.resolve(apps.filterNot { it.packageName in screenSettings.hiddenPackages }, category, item.smartOrder)
                item.copy(items = members.map { app -> item.items.firstOrNull { it.componentKey == app.componentKey } ?: com.pocketlauncher.data.FolderItemRef(app.packageName, app.activityName, app.label) })
            } else item
        }
    }

    val drawerApps = remember(apps, screenSettings.showSystemApps) {
        if (screenSettings.showSystemApps) apps
        else apps.filter { it.category != AppCategory.SYSTEM }
    }

    val isDualScreenActive = prefs.isDualScreenActive(displayState.hasSecondaryDisplay)

    val defaultTargetDisplayId = if (isSecondaryScreen) {
        displayState.secondaryDisplayId ?: displayState.primaryDisplayId
    } else {
        displayState.primaryDisplayId
    }

    val oppositeDisplayId = if (isDualScreenActive) {
        if (isSecondaryScreen) {
            displayState.primaryDisplayId
        } else {
            displayState.secondaryDisplayId
        }
    } else {
        null
    }

    BackHandler(enabled = true) {
        when {
            com.pocketlauncher.data.games.GameLibraryRepository.searchOverlayOpen.value ->
                com.pocketlauncher.data.games.GameLibraryRepository.setSearchOverlayOpen(false)
            showSettings -> showSettings = false
            showWidgetPicker -> showWidgetPicker = false
            showDrawer -> showDrawer = false
            showGameHub -> closePocketHubPage()
        }
    }

    val searchOverlayOpen by com.pocketlauncher.data.games.GameLibraryRepository.searchOverlayOpen.collectAsState()
    val searchOverlayScreenKey by com.pocketlauncher.data.games.GameLibraryRepository.searchOverlayScreenKey.collectAsState()
    val hostSearchDefaultHere = !isSecondaryScreen
    val isSearchOpenOnThisScreen = searchOverlayOpen &&
        (searchOverlayScreenKey == homeScreenKey || (searchOverlayScreenKey == null && hostSearchDefaultHere))
    val isHubCompanionHere = showGameHub && isHubDualScreen && !isHostScreenForHub
    val singleScreenHeroHere by remember(homeScreenKey) {
        com.pocketlauncher.data.games.GameLibraryRepository.singleScreenHeroState(homeScreenKey)
    }.collectAsState()
    val hasActiveSingleHeroArtHere = showGameHub && !isHubCompanionHere &&
        singleScreenHeroHere.active && !singleScreenHeroHere.artUri.isNullOrBlank()
    val hubUsesOwnBackdropHere = showGameHub &&
        (isHubCompanionHere || !prefs.gameHubUseLauncherWallpaper || hasActiveSingleHeroArtHere)

    val searchBackdropBlurAnim by animateFloatAsState(
        targetValue = if (isSearchOpenOnThisScreen && showGameHub) 1f else 0f,
        animationSpec = com.pocketlauncher.ui.theme.animSpecOrSnap(MaterialTheme.motionScheme.defaultEffectsSpec()),
        label = "search_backdrop_blur"
    )
    val effectiveSearchBackdropBlurFrac = if (showGameHub) {
        (searchBackdropBlurAnim * (1f - overlayPullFraction.coerceIn(0f, 1f))).coerceIn(0f, 1f)
    } else 0f
    androidx.compose.runtime.SideEffect {
        com.pocketlauncher.data.games.GameLibraryRepository.setSearchBackdropBlurFraction(
            homeScreenKey,
            effectiveSearchBackdropBlurFrac
        )
    }
    androidx.compose.runtime.DisposableEffect(homeScreenKey) {
        onDispose {
            com.pocketlauncher.data.games.GameLibraryRepository.setSearchBackdropBlurFraction(homeScreenKey, 0f)
        }
    }

    LauncherWindowBlurEffect(
        homeScreenKey = homeScreenKey,
        pocketHubPageIndex = pagerLayout.pocketHubPageIndex,
        horizontalPagerState = horizontalPagerState,
        showGameHub = showGameHub,
        isHostScreenForHub = isHostScreenForHub,
        showSettings = showSettings,
        showDrawer = showDrawer,
        externalDraggedApp = externalDraggedApp,
        showWidgetPicker = showWidgetPicker,
        externalDraggedWidget = externalDraggedWidget,
        forceWallpaperBlur = forceWallpaperBlur || (isSearchOpenOnThisScreen && !hubUsesOwnBackdropHere),
        homeEditPageEnabled = homeEditPageEnabled,
        isFolderOpen = isFolderOpen,
        isHomeContextMenuOpen = isHomeContextMenuOpen,
        hasPreferredScreenEditTarget = preferredScreenEditTarget != null,
        overlayPullFraction = overlayPullFraction,
        onResetOverlayPullFraction = { overlayPullFraction = 0f },
        prefs = prefs,
        screenSettings = screenSettings
    )

    LaunchedEffect(Unit) {
        if (!isSecondaryScreen) {
            com.pocketlauncher.update.UpdateManager.checkForUpdatesIfNeeded(context)
        }
    }

    val pendingUpdate by com.pocketlauncher.update.UpdateManager.pendingUpdate.collectAsState()
    var isDownloadingUpdate by remember { mutableStateOf(false) }
    var downloadProgress by remember { mutableStateOf<Float?>(null) }

    var categoryEditTarget by remember { mutableStateOf<AppInfo?>(null) }

    val homeGamepadDispatcher = remember { GamepadDispatcher() }
    val drawerGamepadDispatcher = remember { GamepadDispatcher() }
    val gameHubGamepadDispatcher = remember { GamepadDispatcher() }
    val settingsGamepadDispatcher = remember { GamepadDispatcher() }
    val searchGamepadDispatcher = remember { GamepadDispatcher() }
    val homeRightStickX = gamepadDispatcher?.rightStickX ?: 0f
    val homeRightStickY = gamepadDispatcher?.rightStickY ?: 0f
    val reserveRightStickForHome = homeGamepadDispatcher.rightStickReservedForHome
    val homeUsingGamepad = gamepadDispatcher?.usingGamepad == true
    androidx.compose.runtime.SideEffect {
        homeGamepadDispatcher.usingGamepad = homeUsingGamepad
        drawerGamepadDispatcher.usingGamepad = homeUsingGamepad
        gameHubGamepadDispatcher.usingGamepad = homeUsingGamepad
        settingsGamepadDispatcher.usingGamepad = homeUsingGamepad
        searchGamepadDispatcher.usingGamepad = homeUsingGamepad
        homeGamepadDispatcher.rightStickX = homeRightStickX
        gameHubGamepadDispatcher.rightStickY = homeRightStickY
        gamepadDispatcher?.rightStickReservedForHome = !showSettings && !showDrawer && !showGameHub && !showWidgetPicker && !searchOverlayOpen && reserveRightStickForHome
    }
    val backDispatcher = LocalOnBackPressedDispatcherOwner.current?.onBackPressedDispatcher
    var lastStickShortcutMs by remember { mutableStateOf(0L) }

    androidx.compose.runtime.DisposableEffect(homeScreenKey, showGameHub, isHostScreenForHub, gamepadDispatcher) {
        if (showGameHub && isHostScreenForHub && gamepadDispatcher != null) {
            com.pocketlauncher.data.games.GameLibraryRepository.activeHostScreenKey = homeScreenKey
            com.pocketlauncher.data.games.GameLibraryRepository.activeHostGamepadDispatcher = gamepadDispatcher
        }
        onDispose {
            if (com.pocketlauncher.data.games.GameLibraryRepository.activeHostScreenKey == homeScreenKey) {
                com.pocketlauncher.data.games.GameLibraryRepository.activeHostScreenKey = null
                com.pocketlauncher.data.games.GameLibraryRepository.activeHostGamepadDispatcher = null
            }
        }
    }

    gamepadDispatcher?.rawKeyHandler = when {
        com.pocketlauncher.data.games.GameLibraryRepository.searchOverlayOpen.value -> { event ->
            val searchDisp = com.pocketlauncher.data.games.GameLibraryRepository.activeSearchGamepadDispatcher
            if (searchDisp != null) {
                searchDisp.usingGamepad = true
                searchDisp.rawKeyHandler?.invoke(event) == true
            } else false
        }
        showSettings -> { event -> settingsGamepadDispatcher.rawKeyHandler?.invoke(event) == true }
        showGameHub -> { event ->
            if (isHostScreenForHub) {
                gameHubGamepadDispatcher.rawKeyHandler?.invoke(event) == true
            } else if (!showDrawer) {
                val host = com.pocketlauncher.data.games.GameLibraryRepository.activeHostGamepadDispatcher
                if (host != null) {
                    host.usingGamepad = true
                    host.rawKeyHandler?.invoke(event) == true
                } else {
                    com.pocketlauncher.input.GamepadButton.fromKeyCode(event.keyCode) != null
                }
            } else false
        }
        else -> null
    }
    gamepadDispatcher?.handler = { action ->
        when {
            action == GamepadAction.QUICK_LAUNCH_R3 -> {
                val now = android.os.SystemClock.uptimeMillis()
                if (now - lastStickShortcutMs < 1400L) {
                    true
                } else {
                    val targetKey = prefs.r3ShortcutComponent
                    val app = targetKey?.let { key -> apps.firstOrNull { it.componentKey == key } }
                    if (app != null) {
                        lastStickShortcutMs = now
                        val targetDisplayId = if (isDualScreenActive && prefs.r3ShortcutSecondary) {
                            displayState.secondaryDisplayId ?: displayState.primaryDisplayId
                        } else {
                            displayState.primaryDisplayId
                        }
                        onLaunchOnDisplay(app, targetDisplayId)
                        true
                    } else {
                        false
                    }
                }
            }
            action == GamepadAction.QUICK_LAUNCH_L3 -> {
                val now = android.os.SystemClock.uptimeMillis()
                if (now - lastStickShortcutMs < 1400L) {
                    true
                } else {
                    val targetKey = prefs.l3ShortcutComponent
                    val app = targetKey?.let { key -> apps.firstOrNull { it.componentKey == key } }
                    if (app != null) {
                        lastStickShortcutMs = now
                        val targetDisplayId = if (isDualScreenActive && prefs.l3ShortcutSecondary) {
                            displayState.secondaryDisplayId ?: displayState.primaryDisplayId
                        } else {
                            displayState.primaryDisplayId
                        }
                        onLaunchOnDisplay(app, targetDisplayId)
                        true
                    } else {
                        false
                    }
                }
            }
            action == GamepadAction.OPPOSITE_SETTINGS -> {
                if (showGameHub && !showSettings && !showDrawer) {
                    true
                } else {
                    if (isDualScreenActive) {
                        com.pocketlauncher.audio.SoundEffectManager.playMenuOpen()
                        onOpenOppositePanel("settings")
                    }
                    true
                }
            }
            action == GamepadAction.OPPOSITE_DRAWER -> {
                if (showGameHub && !showSettings && !showDrawer) {
                    true
                } else {
                    if (isDualScreenActive) {
                        com.pocketlauncher.audio.SoundEffectManager.playMenuOpen()
                        onOpenOppositePanel("drawer")
                    }
                    true
                }
            }
            action == GamepadAction.OPEN_POCKET_HUB -> {
                if (com.pocketlauncher.data.LauncherSettings.prefs.value.gameHubEnabled) {
                    showWidgetPicker = false
                    openPocketHubPage()
                }
                true
            }
            action == GamepadAction.UNIVERSAL_SEARCH -> {
                val currentlyOpen = com.pocketlauncher.data.games.GameLibraryRepository.searchOverlayOpen.value
                val targetScreen = com.pocketlauncher.MainActivity.resolveSpotlightTargetScreen(isDualScreenActive, homeScreenKey)
                com.pocketlauncher.data.games.GameLibraryRepository.setSearchOverlayOpen(
                    open = !currentlyOpen,
                    targetScreenKey = if (!currentlyOpen) targetScreen else null
                )
                true
            }
            action == GamepadAction.SURPRISE_ME -> {
                if (com.pocketlauncher.data.LauncherSettings.prefs.value.gameHubEnabled) {
                    showWidgetPicker = false
                    showSettings = false
                    showDrawer = false
                    if (!showGameHub) openPocketHubPage()
                    val hostTarget = if (dualForHubSwap) prefs.gameHubPreferredHostScreen else homeScreenKey
                    com.pocketlauncher.data.games.GameLibraryRepository.requestOpenOverlay(
                        hostTarget,
                        com.pocketlauncher.data.games.GameLibraryRepository.HubQuickOverlay.SURPRISE_ME
                    )
                }
                true
            }
            action == GamepadAction.OPEN_ACTIVITY_LOG -> {
                if (com.pocketlauncher.data.LauncherSettings.prefs.value.gameHubEnabled) {
                    showWidgetPicker = false
                    showSettings = false
                    showDrawer = false
                    if (!showGameHub) openPocketHubPage()
                    val hostTarget = if (dualForHubSwap) prefs.gameHubPreferredHostScreen else homeScreenKey
                    com.pocketlauncher.data.games.GameLibraryRepository.requestOpenOverlay(
                        hostTarget,
                        com.pocketlauncher.data.games.GameLibraryRepository.HubQuickOverlay.ACTIVITY_LOG
                    )
                }
                true
            }
            action == GamepadAction.SWAP_SCREENS -> {
                if (isDualScreenActive) {
                    com.pocketlauncher.service.SecondaryHomeAccessibilityService.swapFromService()
                }
                true
            }
            !isSecondaryScreen && pendingUpdate != null -> {
                when (action) {
                    GamepadAction.BACK -> {
                        if (!isDownloadingUpdate) {
                            com.pocketlauncher.update.UpdateManager.dismissPendingUpdate()
                        }
                        true
                    }
                    GamepadAction.DPAD_UP,
                    GamepadAction.DPAD_DOWN,
                    GamepadAction.DPAD_LEFT,
                    GamepadAction.DPAD_RIGHT,
                    GamepadAction.ACTIVATE_PRIMARY -> false
                    else -> true
                }
            }
            com.pocketlauncher.data.games.GameLibraryRepository.searchOverlayOpen.value -> {
                val searchDisp = com.pocketlauncher.data.games.GameLibraryRepository.activeSearchGamepadDispatcher
                if (searchDisp != null) {
                    searchDisp.usingGamepad = true
                    searchDisp.handler?.invoke(action)
                }
                true
            }
            showSettings -> {
                when (action) {
                    GamepadAction.TOGGLE_SETTINGS -> {
                        showSettings = false
                        true
                    }
                    else -> settingsGamepadDispatcher.handler?.invoke(action) ?: false
                }
            }
            showWidgetPicker -> {
                when (action) {
                    GamepadAction.BACK -> {
                        showWidgetPicker = false
                        true
                    }
                    GamepadAction.DPAD_UP,
                    GamepadAction.DPAD_DOWN,
                    GamepadAction.DPAD_LEFT,
                    GamepadAction.DPAD_RIGHT,
                    GamepadAction.ACTIVATE_PRIMARY -> false
                    else -> true
                }
            }
            showGameHub && isHostScreenForHub -> {
                gameHubGamepadDispatcher.handler?.invoke(action) ?: true
            }
            showGameHub && !isHostScreenForHub && !showDrawer -> {
                val host = com.pocketlauncher.data.games.GameLibraryRepository.activeHostGamepadDispatcher
                if (host != null) {
                    host.usingGamepad = true
                    host.handler?.invoke(action)
                }
                true
            }
            showDrawer -> {
                if (!prefs.hasPromptedCategories) {
                    when (action) {
                        GamepadAction.DPAD_LEFT, GamepadAction.DPAD_UP -> {
                            categoriesPromptFocusIdx = 0
                            true
                        }
                        GamepadAction.DPAD_RIGHT, GamepadAction.DPAD_DOWN -> {
                            categoriesPromptFocusIdx = 1
                            true
                        }
                        GamepadAction.ACTIVATE_PRIMARY -> {
                            if (categoriesPromptFocusIdx == 1) {
                                onUpdateScreenSettings(isSecondaryScreen) { it.copy(showCategories = true) }
                            }
                            LauncherSettings.setHasPromptedCategories(context, true)
                            true
                        }
                        GamepadAction.BACK -> {
                            LauncherSettings.setHasPromptedCategories(context, true)
                            true
                        }
                        else -> true
                    }
                } else if (drawerMenuTarget != null) {
                    when (action) {
                        GamepadAction.BACK -> {
                            drawerMenuTarget = null
                            true
                        }
                        GamepadAction.DPAD_UP,
                        GamepadAction.DPAD_DOWN,
                        GamepadAction.DPAD_LEFT,
                        GamepadAction.DPAD_RIGHT,
                        GamepadAction.ACTIVATE_PRIMARY -> false
                        else -> true
                    }
                } else if (action == GamepadAction.TOGGLE_SETTINGS) {
                    openDrawerSettingsFromDrawer = false
                    showSettings = true
                    true
                } else {
                    drawerGamepadDispatcher.handler?.invoke(action) ?: false
                }
            }
            else -> homeGamepadDispatcher.handler?.invoke(action) ?: false
        }
    }

    val isFullOverlayOpen = showSettings ||
        isSearchOpenOnThisScreen ||
        (showDrawer && externalDraggedApp == null) ||
        (showWidgetPicker && externalDraggedWidget == null)

    val homeAlpha by animateFloatAsState(
        targetValue = if (isFullOverlayOpen) 0f else 1f,
        animationSpec = com.pocketlauncher.ui.theme.animSpecOrSnap(MaterialTheme.motionScheme.defaultEffectsSpec()),
        label = "home_alpha"
    )

    val homeScale by animateFloatAsState(
        targetValue = if (isFullOverlayOpen) 0.95f else 1f,
        animationSpec = com.pocketlauncher.ui.theme.animSpecOrSnap(MaterialTheme.motionScheme.defaultSpatialSpec()),
        label = "home_scale"
    )

    val homeBlurDp by animateDpAsState(
        targetValue = if (isFullOverlayOpen && !(isSearchOpenOnThisScreen && hubUsesOwnBackdropHere)) 6.dp else 0.dp,
        animationSpec = com.pocketlauncher.ui.theme.animSpecOrSnap(MaterialTheme.motionScheme.defaultEffectsSpec()),
        label = "home_blur"
    )
    val showGamepadHints = !suppressGamepadHints &&
        !(showGameHub && !isHostScreenForHub && !showDrawer && !showSettings) &&
        prefs.deviceType != com.pocketlauncher.data.DeviceType.PHONE &&
        prefs.gamepadNavigationEnabled && screenSettings.contextualGamepadHintsEnabled && gamepadDispatcher?.usingGamepad == true && !isPreviewMode
    val reserveGamepadHints = prefs.deviceType != com.pocketlauncher.data.DeviceType.PHONE &&
        screenSettings.contextualGamepadHintsEnabled && !isPreviewMode
    val tappableBottomInset = WindowInsets.tappableElement.asPaddingValues().calculateBottomPadding()
    val baseBottomInset = if (prefs.deviceType == com.pocketlauncher.data.DeviceType.PHONE) {
        WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    } else {
        tappableBottomInset
    }
    val legendBottomInset = if (reserveGamepadHints) 40.dp + tappableBottomInset else baseBottomInset
    val hubBottomInset = if (showGamepadHints) 40.dp + tappableBottomInset else baseBottomInset
    val homeLegendBottomInset = if (reserveGamepadHints) 32.dp + tappableBottomInset else baseBottomInset
    val dialogHints = listOf(
        com.pocketlauncher.input.GamepadHint(GamepadAction.DPAD_UP, R.string.gamepad_hint_navigate),
        com.pocketlauncher.input.GamepadHint(GamepadAction.ACTIVATE_PRIMARY, R.string.gamepad_hint_select),
        com.pocketlauncher.input.GamepadHint(GamepadAction.BACK, R.string.gamepad_hint_back)
    )
    val contextualHints = when {
        isSearchOpenOnThisScreen -> searchGamepadDispatcher.hints
        (!isSecondaryScreen && pendingUpdate != null) || showWidgetPicker || drawerMenuTarget != null -> dialogHints
        showSettings -> settingsGamepadDispatcher.hints
        showGameHub -> gameHubGamepadDispatcher.hints
        showDrawer -> drawerGamepadDispatcher.hints
        else -> homeGamepadDispatcher.hints
    }
    val activeHints = buildList {
        addAll(contextualHints)
        if (!showSettings && !showGameHub && !showDrawer && !showWidgetPicker && contextualHints.any { it.action == GamepadAction.TOGGLE_DRAWER }) {
            if (horizontalPagerState.currentPage > 0) {
                add(com.pocketlauncher.input.GamepadHint(GamepadAction.PREV_PAGE, R.string.gamepad_hint_previous_page))
                if (horizontalPagerState.currentPage > 1) add(com.pocketlauncher.input.GamepadHint(GamepadAction.FIRST_PAGE, R.string.gamepad_hint_first_page))
            }
            if (horizontalPagerState.currentPage < pagerLayout.totalPageCount - 1) {
                add(com.pocketlauncher.input.GamepadHint(GamepadAction.NEXT_PAGE, R.string.gamepad_hint_next_page))
                if (horizontalPagerState.currentPage < pagerLayout.totalPageCount - 2) add(com.pocketlauncher.input.GamepadHint(GamepadAction.LAST_PAGE, R.string.gamepad_hint_last_page))
            }
        }
        if (isDualScreenActive && !showGameHub) {
            add(com.pocketlauncher.input.GamepadHint(GamepadAction.OPPOSITE_SETTINGS, R.string.gamepad_hint_opposite_settings))
            add(com.pocketlauncher.input.GamepadHint(GamepadAction.OPPOSITE_DRAWER, R.string.gamepad_hint_opposite_apps))
        }
    }
    Box(modifier = modifier.fillMaxSize()) {
    Box(modifier = Modifier.fillMaxSize()) {

        androidx.compose.runtime.CompositionLocalProvider(
            com.pocketlauncher.ui.home.LocalHomeBottomLegendInset provides homeLegendBottomInset
        ) {
        HomeScreen(
            modifier = Modifier
                .then(
                    if (homeAlpha < 1f || homeScale < 0.999f) {
                        Modifier.graphicsLayer {
                            alpha = homeAlpha
                            scaleX = homeScale
                            scaleY = homeScale
                        }
                    } else {
                        Modifier
                    }
                )
                .then(
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && homeBlurDp > 0.dp) {
                        Modifier.blur(homeBlurDp)
                    } else {
                        Modifier
                    }
                ),
            apps = apps,
            homeItems = resolvedHomeItems,
            dockItems = dockItems,
            pageCount = pageCount,
            onEditPageVisibilityChange = { homeEditPageEnabled = it },
            pagerState = horizontalPagerState,
            screenSettings = screenSettings,
            hapticEnabled = prefs.hapticEnabled,
            preferredScreenByPackage = prefs.preferredScreenByPackage,
            displayState = displayState,
            isDualScreenActive = isDualScreenActive,
            iconSwipeGesturesEnabled = screenSettings.iconSwipeGesturesEnabled,
            swipeDownOneFinger = screenSettings.swipeDownOneFinger,
            swipeDownTwoFingers = screenSettings.swipeDownTwoFingers,
            widgetHostManager = widgetHostManager,
            isSecondaryScreen = isSecondaryScreen,
            hasToolsPage = hasToolsPage,
            hasPocketHubPage = hasPocketHubPage,
            pocketHubLiveOnOtherScreen = com.pocketlauncher.data.games.PocketHubDualScreenPolicy.shouldShowLiveCompanionIndicator(
                isDualScreenActive = isHubDualScreen,
                activeHostScreen = activeGameHubHost,
                currentScreenKey = homeScreenKey,
                isGameRunningOnTop = isGameRunningOnTop,
                isCurrentScreenOnPocketHubPage = showGameHub
            ),
            pocketHubContent = if (hasPocketHubPage) {
                {
                    PocketHubPagerPage(
                        prefs = prefs,
                        drawerTransparency = screenSettings.drawerTransparency,
                        homeScreenKey = homeScreenKey,
                        isSecondaryScreen = isSecondaryScreen,
                        isDualScreenActive = isHubDualScreen,
                        isHardwareDualScreen = isHardwareDualScreen,
                        isHostScreenForHub = isHostScreenForHub,
                        isGameHubHostPage = showGameHub,
                        showDrawer = showDrawer,
                        showSettings = showSettings,
                        selectedGameHubEntry = selectedGameHubEntry,
                        primaryDisplayId = displayState.primaryDisplayId,
                        secondaryDisplayId = displayState.secondaryDisplayId,
                        oppositeDisplayId = oppositeDisplayId,
                        legendBottomInset = hubBottomInset,
                        gameHubGamepadDispatcher = gameHubGamepadDispatcher,
                        onOpenAppDrawer = {},
                        onClosePocketHub = { closePocketHubPage() }
                    )
                }
            } else null,
            hideDockInBottomHub = prefs.hideDockInBottomHub,
            screenSwapEnabled = prefs.screenSwapEnabled,
            trackpadSensitivity = prefs.trackpadSensitivity,
            isPreviewMode = isPreviewMode,
            homePressTick = homePressTick,
            preferredDialogApp = preferredScreenEditTarget,
            externalDraggedWidget = externalDraggedWidget,
            externalDragFingerRootPos = externalDragRootPos,
            onExternalWidgetTargetChange = { externalDropTarget = it },
            externalDraggedApp = externalDraggedApp,
            externalAppDragFingerRootPos = externalAppDragRootPos,
            onExternalAppTargetChange = { externalAppDropTarget = it },
            onGroupIntoFolder = onGroupIntoFolder,
            onLaunchApp = { app ->
                com.pocketlauncher.audio.SoundEffectManager.playConfirm()
                onLaunchOnDisplay(app, null)
            },
            onLaunchOppositeScreen = { app ->
                if (isDualScreenActive && oppositeDisplayId != null) {
                    com.pocketlauncher.audio.SoundEffectManager.playConfirm()
                    onLaunchOnDisplay(app, oppositeDisplayId)
                }
            },
            onAddAppPair = onAddAppPair,
            onLaunchPairApp = { app, top ->
                if (isDualScreenActive) {
                    val target = if (top) displayState.primaryDisplayId else displayState.secondaryDisplayId
                    if (target != null) onLaunchOnDisplay(app, target)
                }
            },
            onLaunchAppPair = { topApp, bottomApp ->
                com.pocketlauncher.audio.SoundEffectManager.playConfirm()
                onLaunchAppPair(topApp, bottomApp)
            },
            onChangePreferredScreen = { app -> preferredScreenEditTarget = app },
            onUnlockLayout = {
                onUpdateScreenSettings(isSecondaryScreen) { it.copy(lockLayout = false) }
            },
            onLaunchPinnedShortcut = { pkg, scId, opposite ->
                val targetId = if (opposite && isDualScreenActive && oppositeDisplayId != null) {
                    oppositeDisplayId
                } else {
                    defaultTargetDisplayId
                }
                com.pocketlauncher.data.AppShortcutsManager.startShortcut(context, pkg, scId, targetId)
            },
            onRequestAddWidget = { _, _, _ ->
                widgetPickerClosedByDrag = false
                showWidgetPicker = true
            },
            onAddPage = onAddPage,
            onRemovePage = { pageToRemove ->
                onRemovePage(pageToRemove)
                val targetAfterDelete = (pageToRemove - 1).coerceAtLeast(0) + toolsPageOffset
                coroutineScope.launch {
                    horizontalPagerState.animateScrollToPage(targetAfterDelete)
                }
            },
            onMoveItem = onMoveItem,
            onMoveItemToOppositeScreen = onMoveItemToOppositeScreen,
            onMoveFolderItemToOppositeScreen = onMoveFolderItemToOppositeScreen,
            onDropAppAt = onDropAppAt,
            onMoveWidgetWithDisplacement = onMoveWidgetWithDisplacement,
            onResizeWidget = onResizeWidget,
            onResizeWidgetBounds = onResizeWidgetBounds,
            onCreateFolder = onCreateFolder,
            onAddToFolder = onAddToFolder,
            onExtractFromFolder = { folderId, index, page, col, row ->
                val folder = resolvedHomeItems.filterIsInstance<HomeItem.Folder>().firstOrNull { it.id == folderId }
                if (folder?.smartCategory != null) {
                    folder.items.getOrNull(index)?.let { ref -> apps.firstOrNull { it.componentKey == ref.componentKey }?.let { onDropAppAt(it, page, col, row) } }
                } else onExtractFromFolder(folderId, index, page, col, row)
            },
            onReorderFolderItem = { folderId, from, to ->
                val folder = HomeGridRepository.itemsByScreen.value[homeScreenKey]
                    ?.filterIsInstance<HomeItem.Folder>()?.firstOrNull { it.id == folderId }
                val category = folder?.smartCategory?.let { name -> AppCategory.entries.firstOrNull { it.name == name } }
                val members = if (category != null) com.pocketlauncher.data.SmartFolderContents.resolve(apps.filterNot { it.packageName in screenSettings.hiddenPackages }, category, folder?.smartOrder) else emptyList()
                if (folder?.smartCategory != null && from in members.indices && to in members.indices && from != to) {
                    val order = members.map { it.componentKey }.toMutableList()
                    order.add(to, order.removeAt(from))
                    HomeGridRepository.setSmartFolderOrder(context, homeScreenKey, folderId, order)
                } else if (folder?.smartCategory == null) onReorderFolderItem(folderId, from, to)
            },
            onUninstallApp = requestUninstall,
            onRenameFolder = onRenameFolder,
            onUpdateShortcutCustomization = onUpdateShortcutCustomization,
            onRemoveItem = onRemoveItem,
            onSetDockItem = onSetDockItem,
            onRemoveDockItem = onRemoveDockItem,
            onReorderDockItems = onReorderDockItems,
            onOpenSettings = {
                openDrawerSettingsFromDrawer = false
                openGameHubSettingsFromHub = false
                showSettings = true
            },
            onOpenDrawer = {
                if (!showGameHub) {
                    drawerClosedByDrag = false
                    showDrawer = true
                }
            },
            onOpenPocketHub = { openPocketHubPage() },
            onFolderOpenChange = { isFolderOpen = it },
            onContextMenuOpenChange = { isHomeContextMenuOpen = it },
            onSecondaryActionClick = onSecondaryActionClick,
            gamepadDispatcher = homeGamepadDispatcher
        )
        }

        AnimatedVisibility(
            visible = showDrawer && !showSettings,
            enter = if (com.pocketlauncher.ui.theme.LocalAnimationsEnabled.current) {
                slideInVertically(
                    animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
                    initialOffsetY = { it }
                ) + fadeIn(animationSpec = MaterialTheme.motionScheme.fastEffectsSpec())
            } else androidx.compose.animation.EnterTransition.None,
            exit = if (drawerClosedByDrag || !com.pocketlauncher.ui.theme.LocalAnimationsEnabled.current) {
                ExitTransition.None
            } else {
                slideOutVertically(
                    animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
                    targetOffsetY = { it }
                ) + fadeOut(animationSpec = MaterialTheme.motionScheme.fastEffectsSpec())
            }
        ) {
            AppDrawerScreen(
                gamepadHintBottomInset = legendBottomInset,
                apps = drawerApps,
                isPhone = prefs.deviceType == com.pocketlauncher.data.DeviceType.PHONE,
                drawerTransparency = screenSettings.drawerTransparency,
                screenSettings = screenSettings,
                favoriteComponents = prefs.favoriteComponents,
                recentComponents = prefs.recentComponents,
                isDualScreenActive = isDualScreenActive,
                isDraggingAppOut = externalDraggedApp != null || drawerClosedByDrag,
                menuAppComponent = drawerMenuTarget?.first?.componentKey,
                isClosing = !showDrawer || showSettings,
                openedWithGamepad = gamepadDispatcher?.usingGamepad == true,
                onLaunchApp = { app ->
                    com.pocketlauncher.audio.SoundEffectManager.playConfirm()
                    onLaunchOnDisplay(app, null)
                },
                onLaunchOppositeScreen = { app ->
                    if (isDualScreenActive && oppositeDisplayId != null) {
                        onLaunchOnDisplay(app, oppositeDisplayId)
                    }
                },
                onAppLongClick = { app, rect -> drawerMenuTarget = app to rect },
                onDragAppOutStart = { app, rootPos ->
                    drawerMenuTarget = null
                    externalDraggedApp = app
                    externalAppDragRootPos = rootPos
                },
                onDragAppOutMove = { rootPos ->
                    externalAppDragRootPos = rootPos
                },
                onDragAppOutEnd = {
                    val droppedApp = externalDraggedApp
                    val target = externalAppDropTarget
                    val dockTarget = target?.takeIf { it.first == -1 }?.second
                    drawerClosedByDrag = true
                    externalDraggedApp = null
                    externalAppDragRootPos = null
                    showDrawer = false
                    if (droppedApp != null && dockTarget != null) {
                        onSetDockItem(dockTarget, droppedApp)
                    } else if (droppedApp != null && target != null) {
                        onDropAppAt(droppedApp, target.first, target.second, target.third)
                    }
                },
                onHideCategory = { category ->
                    onUpdateScreenSettings(isSecondaryScreen) { current ->
                        current.copy(hiddenCategories = current.hiddenCategories + category)
                    }
                },
                onReorderCategories = { newOrder ->
                    onUpdateScreenSettings(isSecondaryScreen) { current ->
                        current.copy(categoryOrder = newOrder)
                    }
                },
                onOpenDrawerSettings = {
                    openDrawerSettingsFromDrawer = true
                    openGameHubSettingsFromHub = false
                    showSettings = true
                },
                onOpenGameHub = { openPocketHubPage() },
                gamepadDispatcher = drawerGamepadDispatcher,
                onPullFractionChange = { fraction ->
                    if (showDrawer && externalDraggedApp == null) {
                        overlayPullFraction = fraction
                    }
                },
                onBackToHome = { showDrawer = false }
            )
        }

        AnimatedVisibility(
            visible = showWidgetPicker && !showSettings && !showDrawer,
            enter = if (com.pocketlauncher.ui.theme.LocalAnimationsEnabled.current) {
                slideInVertically(
                    animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
                    initialOffsetY = { it }
                ) + fadeIn(animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec())
            } else androidx.compose.animation.EnterTransition.None,
            exit = if (widgetPickerClosedByDrag || !com.pocketlauncher.ui.theme.LocalAnimationsEnabled.current) {
                ExitTransition.None
            } else {
                slideOutVertically(
                    animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
                    targetOffsetY = { it }
                ) + fadeOut(animationSpec = MaterialTheme.motionScheme.fastEffectsSpec())
            }
        ) {
            WidgetPickerSheet(
                widgetHostManager = widgetHostManager,
                isPhone = prefs.deviceType == com.pocketlauncher.data.DeviceType.PHONE,
                drawerTransparency = screenSettings.drawerTransparency,
                gridConfig = GridConfig(screenSettings.gridColumns, screenSettings.gridRows),
                hapticEnabled = prefs.hapticEnabled,
                isDraggingWidgetOut = externalDraggedWidget != null || widgetPickerClosedByDrag,
                gameHubEnabled = prefs.gameHubEnabled,
                onSelectHubWidget = { hubType ->
                    showWidgetPicker = false
                    HomeGridRepository.addHubWidget(
                        context = context,
                        screenKey = homeScreenKey,
                        type = hubType,
                        config = GridConfig(screenSettings.gridColumns, screenSettings.gridRows)
                    )
                },
                onSelectWidgetAuto = { option ->
                    showWidgetPicker = false
                    onSelectWidgetAuto(option, (horizontalPagerState.currentPage - toolsPageOffset).coerceAtLeast(0))
                },
                onDragWidgetOutStart = { option, rootPos ->
                    externalDraggedWidget = option
                    externalDragRootPos = rootPos
                },
                onDragWidgetOutMove = { delta ->
                    externalDragRootPos = (externalDragRootPos ?: Offset.Zero) + delta
                },
                onDragWidgetOutEnd = {
                    val dropped = externalDraggedWidget
                    val target = externalDropTarget
                    widgetPickerClosedByDrag = true
                    externalDraggedWidget = null
                    externalDragRootPos = null
                    showWidgetPicker = false
                    if (dropped != null && target != null) {
                        onDropWidgetAt(dropped, target.first, target.second, target.third)
                    }
                },
                onPullFractionChange = { fraction ->
                    if (showWidgetPicker && externalDraggedWidget == null) {
                        overlayPullFraction = fraction
                    }
                },
                onDismiss = { showWidgetPicker = false }
            )
        }

        // (GameHubScreen is rendered inside the unified GameHubCircularRevealContainer above)

        AnimatedVisibility(
            visible = showSettings,
            enter = if (com.pocketlauncher.ui.theme.LocalAnimationsEnabled.current) {
                slideInVertically(
                    animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
                    initialOffsetY = { it }
                ) + fadeIn(animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec())
            } else androidx.compose.animation.EnterTransition.None,
            exit = if (com.pocketlauncher.ui.theme.LocalAnimationsEnabled.current) {
                slideOutVertically(
                    animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
                    targetOffsetY = { it }
                ) + fadeOut(animationSpec = MaterialTheme.motionScheme.fastEffectsSpec())
            } else ExitTransition.None
        ) {
            SettingsScreen(
                gamepadHintBottomInset = legendBottomInset,
                apps = apps,
                prefs = prefs,
                displayState = displayState,
                initialEditingSecondary = isSecondaryScreen,
                initialOpenDrawerSettings = openDrawerSettingsFromDrawer,
                initialOpenGameHubSettings = openGameHubSettingsFromHub,
                onSyncScreensChange = onSyncScreensChange,
                onUpdateScreenSettings = onUpdateScreenSettings,
                onHapticToggle = onHapticToggle,
                onDynamicColorsToggle = onDynamicColorsToggle,
                onSecondaryActionClick = onSecondaryActionClick,
                gamepadDispatcher = settingsGamepadDispatcher,
                onPullFractionChange = { fraction ->
                    if (showSettings) {
                        overlayPullFraction = fraction
                    }
                },
                onBack = {
                    showSettings = false
                    openDrawerSettingsFromDrawer = false
                    openGameHubSettingsFromHub = false
                }
            )
        }

        if (showDrawer && !showSettings && !prefs.hasPromptedCategories) {
            val dialogColors = MaterialTheme.colorScheme
            CompactDialog(
                onDismissRequest = {
                    LauncherSettings.setHasPromptedCategories(context, true)
                },
                title = {
                    Text(
                        text = stringResource(R.string.categories_dialog_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = dialogColors.onSurface
                    )
                },
                content = {
                    Text(
                        text = stringResource(R.string.categories_dialog_message),
                        style = MaterialTheme.typography.bodyMedium,
                        color = dialogColors.onSurfaceVariant
                    )
                },
                footer = {
                    val dismissFocused = categoriesPromptFocusIdx == 0
                    val confirmFocused = categoriesPromptFocusIdx == 1
                    CompactDialogButton(
                        onClick = {
                            LauncherSettings.setHasPromptedCategories(context, true)
                        },
                        modifier = if (dismissFocused) {
                            Modifier
                                .clip(CircleShape)
                                .background(dialogColors.secondaryContainer)
                                .border(1.5.dp, dialogColors.primary, CircleShape)
                        } else Modifier
                    ) {
                        Text(
                            text = stringResource(R.string.categories_dialog_dismiss),
                            fontWeight = if (dismissFocused) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                    CompactDialogButton(
                        onClick = {
                            onUpdateScreenSettings(isSecondaryScreen) {
                                it.copy(showCategories = true)
                            }
                            LauncherSettings.setHasPromptedCategories(context, true)
                        },
                        modifier = if (confirmFocused) {
                            Modifier
                                .clip(CircleShape)
                                .background(dialogColors.secondaryContainer)
                                .border(1.5.dp, dialogColors.primary, CircleShape)
                        } else Modifier
                    ) {
                        Text(
                            text = stringResource(R.string.categories_dialog_confirm),
                            fontWeight = if (confirmFocused) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                }
            )
        }

        drawerMenuTarget?.let { (app, rect) ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable(
                        interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                        indication = null,
                        onClick = { drawerMenuTarget = null }
                    )
            )
            var nativeShortcuts by remember(app.packageName) {
                mutableStateOf<List<com.pocketlauncher.data.NativeAppShortcut>?>(null)
            }
            LaunchedEffect(app.packageName) {
                nativeShortcuts = com.pocketlauncher.data.AppShortcutsManager.loadShortcutsForPackage(
                    context,
                    app.packageName
                )
            }
            nativeShortcuts?.let { loadedShortcuts -> DrawerAppPopupMenu(
                anchorRect = rect,
                appLabel = app.label,
                isSystemApp = app.isSystemApp,
                isSecondaryScreen = isSecondaryScreen,
                hasSecondaryDisplay = isDualScreenActive,
                lockLayout = screenSettings.lockLayout,
                isFavorite = app.componentKey in prefs.favoriteComponents,
                preferredScreen = prefs.preferredScreenByPackage[app.packageName],
                nativeShortcuts = loadedShortcuts,
                onLaunchShortcut = { sc ->
                    com.pocketlauncher.data.AppShortcutsManager.startShortcut(
                        context,
                        sc.packageName,
                        sc.id,
                        defaultTargetDisplayId
                    )
                    showDrawer = false
                },
                onToggleFavorite = {
                    LauncherSettings.toggleFavorite(context, app.componentKey)
                },
                onChangeCategory = {
                    categoryEditTarget = app
                },
                onChangePreferredScreen = {
                    preferredScreenEditTarget = app
                },
                onOpenAppInfo = {
                    val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                        data = Uri.fromParts("package", app.packageName, null)
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    runCatching { context.startActivity(intent) }
                },
                onCreateShortcut = {
                    onCreateShortcut(app, (horizontalPagerState.currentPage - toolsPageOffset).coerceAtLeast(0))
                    showDrawer = false
                },
                onOpenOppositeScreen = {
                    onLaunchOnDisplay(app, oppositeDisplayId)
                },
                onUninstallApp = { requestUninstall(app) },
                onHideApp = { hideApp(app) },
                onDismiss = { drawerMenuTarget = null }
            ) }
        }

        categoryEditTarget?.let { targetApp ->
            com.pocketlauncher.ui.components.ChangeCategoryDialog(
                appLabel = targetApp.label,
                currentCategory = targetApp.category,
                hasCustomCategory = targetApp.packageName in prefs.customCategories,
                onSelectCategory = { newCat ->
                    com.pocketlauncher.data.AppRepository.setAppCustomCategory(
                        context,
                        targetApp.packageName,
                        newCat
                    )
                },
                onDismiss = { categoryEditTarget = null }
            )
        }

        preferredScreenEditTarget?.let { targetApp ->
            com.pocketlauncher.ui.components.PreferredScreenDialog(
                appLabel = targetApp.label,
                currentScreenKey = prefs.preferredScreenByPackage[targetApp.packageName],
                onSelectScreen = { screenKey ->
                    LauncherSettings.setPreferredScreen(context, targetApp.packageName, screenKey)
                },
                onDismiss = { preferredScreenEditTarget = null }
            )
        }

        if (!isSecondaryScreen && pendingUpdate != null) {
            val update = pendingUpdate!!
            com.pocketlauncher.ui.components.UpdateAvailableDialog(
                version = update.versionName,
                downloading = isDownloadingUpdate,
                progress = downloadProgress,
                onDismiss = { com.pocketlauncher.update.UpdateManager.dismissPendingUpdate() },
                onDownload = {
                    isDownloadingUpdate = true
                    downloadProgress = null
                    coroutineScope.launch {
                        val ok = com.pocketlauncher.update.UpdateManager.downloadAndInstall(context, update) { downloadProgress = it }
                        isDownloadingUpdate = false
                        if (ok) com.pocketlauncher.update.UpdateManager.dismissPendingUpdate()
                        else Toast.makeText(context, context.getString(R.string.update_download_failed), Toast.LENGTH_SHORT).show()
                    }
                }
            )
        }
    }
        UniversalSearchHost(
            visible = isSearchOpenOnThisScreen,
            prefs = prefs,
            screenSettings = screenSettings,
            apps = drawerApps,
            isDualScreenActive = isDualScreenActive,
            defaultAppDisplayId = defaultTargetDisplayId,
            oppositeAppDisplayId = oppositeDisplayId,
            primaryGameDisplayId = if (isHardwareDualScreen && prefs.gameHubDisplayMode == "BOTTOM" && displayState.secondaryDisplayId != null) {
                displayState.secondaryDisplayId
            } else {
                displayState.primaryDisplayId
            },
            secondaryGameDisplayId = displayState.secondaryDisplayId,
            syncInfoScreenOnFocus = !isHubCompanionHere,
            usingGamepad = gamepadDispatcher?.usingGamepad == true,
            legendBottomInset = legendBottomInset,
            searchGamepadDispatcher = searchGamepadDispatcher,
            onPullFractionChange = { fraction ->
                if (isSearchOpenOnThisScreen) {
                    overlayPullFraction = fraction
                }
            },
            onLaunchAppOnDisplay = onLaunchOnDisplay
        )
        AnimatedVisibility(visible = showGamepadHints, modifier = Modifier.align(Alignment.BottomCenter).windowInsetsPadding(WindowInsets.tappableElement.only(WindowInsetsSides.Bottom)),
            enter = if (com.pocketlauncher.ui.theme.LocalAnimationsEnabled.current) fadeIn() else androidx.compose.animation.EnterTransition.None,
            exit = if (com.pocketlauncher.ui.theme.LocalAnimationsEnabled.current) fadeOut() else ExitTransition.None) {
            com.pocketlauncher.ui.components.GamepadHints(activeHints, prefs, gamepadDispatcher, screenSettings.drawerTransparency)
        }
    }
}

@Composable
private fun PocketHubDualScreenSyncEffects(
    homeScreenKey: String,
    oppositeScreenKey: String,
    isSecondaryScreen: Boolean,
    dualForHubSwap: Boolean,
    isHostScreenForHub: Boolean,
    showGameHub: Boolean,
    showDrawer: Boolean,
    showSettings: Boolean,
    prefs: LauncherPrefs,
    pagerLayout: com.pocketlauncher.ui.home.HomePagerLayout,
    horizontalPagerState: androidx.compose.foundation.pager.PagerState,
    onClearOverlays: () -> Unit,
    onOpenPocketHubLocal: () -> Unit,
    onClosePocketHubLocal: () -> Unit,
    onGoFirstHomePageLocal: () -> Unit
) {
    val context = LocalContext.current
    LaunchedEffect(homeScreenKey, showGameHub) {
        com.pocketlauncher.data.games.GameLibraryRepository.setScreenOnPocketHub(homeScreenKey, showGameHub)
    }
    androidx.compose.runtime.DisposableEffect(homeScreenKey) {
        onDispose {
            com.pocketlauncher.data.games.GameLibraryRepository.setScreenOnPocketHub(homeScreenKey, false)
        }
    }
    LaunchedEffect(showGameHub, isSecondaryScreen) {
        if (isSecondaryScreen && !showGameHub) {
            com.pocketlauncher.data.games.GameLibraryRepository.setSecondaryOnPocketHubPage(false)
        }
    }
    var wasSettledOnHub by remember(homeScreenKey) { mutableStateOf(false) }
    var wasSettledAsHost by remember(homeScreenKey) { mutableStateOf(false) }
    LaunchedEffect(showGameHub, horizontalPagerState.isScrollInProgress, homeScreenKey, dualForHubSwap, isHostScreenForHub, prefs.gameHubAutoSyncCompanion) {
        if (horizontalPagerState.isScrollInProgress) return@LaunchedEffect
        if (isSecondaryScreen) {
            com.pocketlauncher.data.games.GameLibraryRepository.setSecondaryOnPocketHubPage(showGameHub)
        }
        if (showGameHub) {
            if (isHostScreenForHub) {
                com.pocketlauncher.data.games.GameLibraryRepository.setHostScreen(homeScreenKey, true)
                if (!wasSettledOnHub && com.pocketlauncher.data.games.PocketHubDualScreenPolicy.shouldAutoSyncCompanionOnHostEnter(
                        isDualScreenActive = dualForHubSwap,
                        autoSyncEnabled = prefs.gameHubAutoSyncCompanion,
                        isHostScreen = true
                    )
                ) {
                    com.pocketlauncher.data.games.GameLibraryRepository.requestCompanionSync(oppositeScreenKey, open = true)
                }
                wasSettledAsHost = true
            } else {
                wasSettledAsHost = false
                if (!wasSettledOnHub && dualForHubSwap && prefs.gameHubAutoSyncCompanion) {
                    com.pocketlauncher.data.games.GameLibraryRepository.requestCompanionSync(oppositeScreenKey, open = true)
                }
            }
            wasSettledOnHub = true
        } else {
            if (isHostScreenForHub) {
                com.pocketlauncher.data.games.GameLibraryRepository.setHostScreen(homeScreenKey, false)
                if (wasSettledAsHost && dualForHubSwap && !com.pocketlauncher.data.games.GameLibraryRepository.isRecentSwap()) {
                    com.pocketlauncher.data.games.GameLibraryRepository.requestCompanionSync(oppositeScreenKey, open = false)
                }
            }
            wasSettledOnHub = false
            wasSettledAsHost = false
        }
    }
    val companionSyncEvents by com.pocketlauncher.data.games.GameLibraryRepository.companionSyncEvents.collectAsState()
    val myCompanionEvent = companionSyncEvents[homeScreenKey]
    var lastHandledCompanionSeq by remember(homeScreenKey) { mutableStateOf(0L) }
    LaunchedEffect(myCompanionEvent) {
        val ev = myCompanionEvent ?: return@LaunchedEffect
        if (!dualForHubSwap || ev.seq == lastHandledCompanionSeq) return@LaunchedEffect
        lastHandledCompanionSeq = ev.seq
        val hubIdx = pagerLayout.pocketHubPageIndex
        when (ev.action) {
            com.pocketlauncher.data.games.GameLibraryRepository.CompanionSyncAction.OPEN_HUB -> {
                wasSettledOnHub = true
                wasSettledAsHost = isHostScreenForHub
                if (hubIdx != null && (horizontalPagerState.targetPage != hubIdx || !showGameHub) && !showSettings && !showDrawer) {
                    onOpenPocketHubLocal()
                }
            }
            com.pocketlauncher.data.games.GameLibraryRepository.CompanionSyncAction.CLOSE_HUB_TO_LAST_HOME -> {
                if (!com.pocketlauncher.data.games.GameLibraryRepository.isRecentSwap()) {
                    wasSettledOnHub = false
                    wasSettledAsHost = false
                    if (showGameHub || (hubIdx != null && horizontalPagerState.targetPage == hubIdx)) {
                        onClosePocketHubLocal()
                    }
                }
            }
            com.pocketlauncher.data.games.GameLibraryRepository.CompanionSyncAction.GO_FIRST_HOME_PAGE -> {
                wasSettledOnHub = false
                wasSettledAsHost = false
                onClearOverlays()
                onGoFirstHomePageLocal()
            }
        }
    }
    val pocketHubSwapRequest by com.pocketlauncher.data.games.GameLibraryRepository.swapTargetScreen.collectAsState()
    var lastHandledPocketHubSwap by remember { mutableStateOf(0L) }
    LaunchedEffect(pocketHubSwapRequest) {
        val req = pocketHubSwapRequest ?: return@LaunchedEffect
        if (!dualForHubSwap || req.second == lastHandledPocketHubSwap) return@LaunchedEffect
        lastHandledPocketHubSwap = req.second
        com.pocketlauncher.data.LauncherSettings.setGameHubPreferredHostScreen(context, req.first)
        if (req.first == homeScreenKey) {
            onClearOverlays()
            if (!showGameHub) {
                onOpenPocketHubLocal()
            }
        }
    }
}

@Composable
private fun LauncherHomeButtonEffect(
    homePressTick: Int,
    homePressFromBackground: Boolean,
    showGameHub: Boolean,
    hasOpenOverlays: Boolean,
    pocketHubEnabled: Boolean,
    dualForHubSwap: Boolean,
    oppositeScreenKey: String,
    onClearOverlays: () -> Unit,
    onGoFirstHomePage: () -> Unit,
    onOpenPocketHub: () -> Unit
) {
    LaunchedEffect(homePressTick) {
        if (homePressTick <= 0) return@LaunchedEffect
        val repo = com.pocketlauncher.data.games.GameLibraryRepository
        val fromExternal = homePressFromBackground || repo.consumeExternalReturnFlag()
        val action = com.pocketlauncher.data.games.PocketHubHomeButtonPolicy.resolve(
            fromExternal = fromExternal,
            isCurrentScreenOnPocketHub = showGameHub,
            hasOpenOverlays = hasOpenOverlays,
            pocketHubEnabled = pocketHubEnabled,
            isDualScreenActive = dualForHubSwap,
            isOppositeScreenResumedInLauncher = repo.isScreenResumed(oppositeScreenKey),
            isOppositeScreenOnPocketHub = repo.isScreenOnPocketHub(oppositeScreenKey)
        )
        when (action) {
            com.pocketlauncher.data.games.PocketHubHomeAction.STAY_CURRENT_PAGE -> Unit
            com.pocketlauncher.data.games.PocketHubHomeAction.RETURN_BOTH_TO_FIRST_HOME_PAGE -> {
                onClearOverlays()
                onGoFirstHomePage()
                if (dualForHubSwap) {
                    repo.requestGoFirstHomePage(oppositeScreenKey)
                }
            }
            com.pocketlauncher.data.games.PocketHubHomeAction.CLOSE_OVERLAYS_AND_GO_FIRST_HOME_PAGE,
            com.pocketlauncher.data.games.PocketHubHomeAction.GO_FIRST_HOME_PAGE_ONLY -> {
                onClearOverlays()
                onGoFirstHomePage()
            }
            com.pocketlauncher.data.games.PocketHubHomeAction.OPEN_POCKET_HUB -> {
                onClearOverlays()
                onOpenPocketHub()
                if (dualForHubSwap) {
                    repo.requestCompanionSync(oppositeScreenKey, open = true)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun UniversalSearchHost(
    visible: Boolean,
    prefs: LauncherPrefs,
    screenSettings: ScreenSettings,
    apps: List<AppInfo>,
    isDualScreenActive: Boolean,
    defaultAppDisplayId: Int,
    oppositeAppDisplayId: Int?,
    primaryGameDisplayId: Int,
    secondaryGameDisplayId: Int?,
    syncInfoScreenOnFocus: Boolean = true,
    usingGamepad: Boolean,
    legendBottomInset: androidx.compose.ui.unit.Dp,
    searchGamepadDispatcher: GamepadDispatcher,
    onPullFractionChange: (Float) -> Unit,
    onLaunchAppOnDisplay: (AppInfo, Int?) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var searchOptionsGame by remember { mutableStateOf<com.pocketlauncher.data.games.GameEntry?>(null) }
    val hubLibraryState by com.pocketlauncher.data.games.GameLibraryRepository.state.collectAsState()
    val hubHiddenIds by com.pocketlauncher.data.games.GameLibraryRepository.hiddenGameIds.collectAsState()

    LaunchedEffect(visible) {
        if (!visible) onPullFractionChange(0f)
        if (visible && prefs.gameHubEnabled) {
            com.pocketlauncher.data.games.GameLibraryRepository.loadCacheIfNeeded(context)
        }
    }

    val searchVisibleGames = remember(hubLibraryState.games, hubHiddenIds, prefs.gameHubShowAndroidGames) {
        hubLibraryState.games.filter { g ->
            g.id !in hubHiddenIds && (prefs.gameHubShowAndroidGames || g.systemId != com.pocketlauncher.data.games.GameSystem.ANDROID.id)
        }
    }

    val launchFromSearch: (com.pocketlauncher.data.games.GameEntry, Boolean) -> Unit = { game, onBottom ->
        val targetDisplayId = if (isDualScreenActive && secondaryGameDisplayId != null && onBottom) {
            secondaryGameDisplayId
        } else {
            primaryGameDisplayId
        }
        val preferredPkg = prefs.gameHubSystemEmulators[game.systemId]
        val raCore = prefs.gameHubRetroArchCores[game.systemId]
        scope.launch {
            val result = com.pocketlauncher.data.games.EmulatorCatalog.launchGame(
                context = context,
                game = game,
                preferredSystemEmulatorPkg = preferredPkg,
                retroArchCoreFileName = raCore,
                targetDisplayId = targetDisplayId
            )
            if (result.isFailure) {
                val isNoEmulator = result.exceptionOrNull()?.message == "NO_EMULATOR"
                Toast.makeText(
                    context,
                    context.getString(
                        if (isNoEmulator) R.string.game_hub_no_emulator_toast
                        else R.string.game_hub_launch_failed
                    ),
                    Toast.LENGTH_SHORT
                ).show()
            } else if (isDualScreenActive && targetDisplayId == primaryGameDisplayId) {
                com.pocketlauncher.data.games.GameLibraryRepository.onGameLaunchedOnTop(game, prefs.gameHubAutoDimBottomOnLaunch)
            }
        }
    }

    val animationsEnabled = com.pocketlauncher.ui.theme.LocalAnimationsEnabled.current
    AnimatedVisibility(
        visible = visible,
        enter = if (animationsEnabled) {
            androidx.compose.animation.scaleIn(
                initialScale = 0.94f,
                animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec()
            ) + fadeIn(animationSpec = MaterialTheme.motionScheme.fastEffectsSpec())
        } else androidx.compose.animation.EnterTransition.None,
        exit = if (animationsEnabled) {
            androidx.compose.animation.scaleOut(
                targetScale = 0.95f,
                animationSpec = MaterialTheme.motionScheme.fastSpatialSpec()
            ) + fadeOut(animationSpec = MaterialTheme.motionScheme.fastEffectsSpec())
        } else ExitTransition.None
    ) {
        com.pocketlauncher.ui.search.UniversalSearchOverlay(
            visibleGames = searchVisibleGames,
            includeGames = prefs.gameHubEnabled && searchVisibleGames.isNotEmpty(),
            apps = apps,
            favoriteAppComponents = prefs.favoriteComponents,
            recentAppComponents = prefs.recentComponents,
            iconPackPackage = screenSettings.iconPackPackage,
            iconShape = screenSettings.iconShape,
            drawerTransparency = screenSettings.drawerTransparency,
            isDualScreenActive = isDualScreenActive,
            usingGamepad = usingGamepad,
            bottomInset = legendBottomInset,
            standaloneGamepadDispatcher = searchGamepadDispatcher,
            onPullFractionChange = onPullFractionChange,
            onFocusedGameChange = { focusedGame ->
                if (syncInfoScreenOnFocus && focusedGame != null) {
                    com.pocketlauncher.data.games.GameLibraryRepository.setSelectedGame(focusedGame)
                }
            },
            onLaunchGame = launchFromSearch,
            onOpenGameOptions = { game ->
                com.pocketlauncher.data.games.GameLibraryRepository.setSearchOverlayOpen(false)
                searchOptionsGame = game
            },
            onLaunchApp = { app, opposite ->
                com.pocketlauncher.audio.SoundEffectManager.playConfirm()
                val targetId = if (opposite && isDualScreenActive && oppositeAppDisplayId != null) {
                    oppositeAppDisplayId
                } else {
                    defaultAppDisplayId
                }
                onLaunchAppOnDisplay(app, targetId)
            },
            onDismiss = { com.pocketlauncher.data.games.GameLibraryRepository.setSearchOverlayOpen(false) }
        )
    }
    searchOptionsGame?.let { optGame ->
        com.pocketlauncher.ui.games.GameOptionsDialog(
            game = optGame,
            isDualScreenActive = isDualScreenActive,
            onPlay = { launchFromSearch(optGame, false) },
            onPlayOpposite = { launchFromSearch(optGame, true) },
            onDismiss = { searchOptionsGame = null }
        )
    }
}

@Composable
private fun PocketHubPagerPage(
    prefs: LauncherPrefs,
    drawerTransparency: Float,
    homeScreenKey: String,
    isSecondaryScreen: Boolean,
    isDualScreenActive: Boolean,
    isHardwareDualScreen: Boolean,
    isHostScreenForHub: Boolean,
    isGameHubHostPage: Boolean,
    showDrawer: Boolean,
    showSettings: Boolean,
    selectedGameHubEntry: com.pocketlauncher.data.games.GameEntry?,
    primaryDisplayId: Int,
    secondaryDisplayId: Int?,
    oppositeDisplayId: Int?,
    legendBottomInset: androidx.compose.ui.unit.Dp,
    gameHubGamepadDispatcher: GamepadDispatcher,
    onOpenAppDrawer: () -> Unit,
    onClosePocketHub: () -> Unit
) {
    val context = LocalContext.current
    androidx.compose.material3.MaterialTheme(
        colorScheme = com.pocketlauncher.ui.theme.pocketHubColorScheme(prefs)
    ) {
        val animationsEnabled = com.pocketlauncher.ui.theme.LocalAnimationsEnabled.current
        androidx.compose.animation.AnimatedContent(
            targetState = isHostScreenForHub,
            transitionSpec = {
                val transform = if (animationsEnabled) {
                    val dir = if (isSecondaryScreen) -1 else 1
                    val slideSpec = androidx.compose.animation.core.tween<androidx.compose.ui.unit.IntOffset>(
                        durationMillis = 160,
                        easing = androidx.compose.animation.core.FastOutSlowInEasing
                    )
                    val fadeInSpec = androidx.compose.animation.core.tween<Float>(durationMillis = 130)
                    val fadeOutSpec = androidx.compose.animation.core.tween<Float>(durationMillis = 100)
                    (androidx.compose.animation.slideInVertically(slideSpec) { (it * 0.12f * dir).toInt() } +
                        fadeIn(fadeInSpec)) togetherWith
                        (androidx.compose.animation.slideOutVertically(slideSpec) { (it * 0.12f * dir).toInt() } +
                            fadeOut(fadeOutSpec))
                } else {
                    androidx.compose.animation.EnterTransition.None togetherWith ExitTransition.None
                }
                transform.using(null)
            },
            label = "pocketHubScreenSwap",
            modifier = Modifier.fillMaxSize()
        ) { hostScreen ->
            Box(modifier = Modifier.fillMaxSize()) {
                if (hostScreen) {
                    com.pocketlauncher.ui.games.GameHubScreen(
                        prefs = prefs,
                        screenKey = homeScreenKey,
                        isDualScreenActive = isDualScreenActive,
                        isHardwareDualScreen = isHardwareDualScreen,
                        primaryDisplayId = primaryDisplayId,
                        secondaryDisplayId = secondaryDisplayId,
                        gamepadHintBottomInset = legendBottomInset,
                        gamepadDispatcher = gameHubGamepadDispatcher,
                        isActivePage = isHostScreenForHub && isGameHubHostPage && !showSettings,
                        onRequestFocusOppositeDisplay = {
                            if (isDualScreenActive && oppositeDisplayId != null) {
                                val targetCls = if (isSecondaryScreen) {
                                    com.pocketlauncher.display.LauncherPresence.primaryActivityClass()
                                        ?: com.pocketlauncher.MainActivity::class.java
                                } else {
                                    com.pocketlauncher.SecondaryActivity::class.java
                                }
                                val focusIntent = Intent(context, targetCls).apply {
                                    addFlags(
                                        Intent.FLAG_ACTIVITY_NEW_TASK or
                                            Intent.FLAG_ACTIVITY_SINGLE_TOP or
                                            Intent.FLAG_ACTIVITY_REORDER_TO_FRONT or
                                            Intent.FLAG_ACTIVITY_NO_ANIMATION
                                    )
                                    putExtra("pocket_hub_focus_only", true)
                                }
                                val opts = android.app.ActivityOptions.makeBasic()
                                    .setLaunchDisplayId(oppositeDisplayId).toBundle()
                                runCatching { context.startActivity(focusIntent, opts) }
                            }
                        },
                        onClose = onClosePocketHub
                    )
                } else {
                    com.pocketlauncher.ui.games.GameHubSecondaryPreview(
                        game = selectedGameHubEntry,
                        prefs = prefs,
                        primaryDisplayId = primaryDisplayId,
                        enableSwipeUpDrawer = false,
                        onOpenAppDrawer = onOpenAppDrawer
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun LauncherWindowBlurEffect(
    homeScreenKey: String,
    pocketHubPageIndex: Int?,
    horizontalPagerState: androidx.compose.foundation.pager.PagerState,
    showGameHub: Boolean,
    isHostScreenForHub: Boolean,
    showSettings: Boolean,
    showDrawer: Boolean,
    externalDraggedApp: AppInfo?,
    showWidgetPicker: Boolean,
    externalDraggedWidget: WidgetOption?,
    forceWallpaperBlur: Boolean,
    homeEditPageEnabled: Boolean,
    isFolderOpen: Boolean,
    isHomeContextMenuOpen: Boolean,
    hasPreferredScreenEditTarget: Boolean,
    overlayPullFraction: Float,
    onResetOverlayPullFraction: () -> Unit,
    prefs: LauncherPrefs,
    screenSettings: ScreenSettings
) {
    val context = LocalContext.current
    val blurAnim = remember { Animatable(0f) }
    val blurMotionSpec = com.pocketlauncher.ui.theme.animSpecOrSnap(MaterialTheme.motionScheme.fastEffectsSpec<Float>())
    val hubSettingsOpenScreens by com.pocketlauncher.data.games.GameLibraryRepository.hubSettingsOpenScreens.collectAsState()
    val hubSettingsOpen = showGameHub && (homeScreenKey in hubSettingsOpenScreens)
    val hubSettingsBlurFrac = if (showGameHub) {
        remember(homeScreenKey) {
            com.pocketlauncher.data.games.GameLibraryRepository.hubSettingsBlurFractionState(homeScreenKey)
        }.floatValue
    } else 0f
    val hubLiveFracState = remember(homeScreenKey) {
        com.pocketlauncher.data.games.GameLibraryRepository.liveBackdropAlphaState(homeScreenKey)
    }
    val drawerOverlayOpen = showSettings ||
        (showDrawer && externalDraggedApp == null) ||
        (showWidgetPicker && externalDraggedWidget == null)
    val hubLiveFrac = hubLiveFracState.floatValue.coerceIn(0f, 1f)
    val hubWallpaperBlurTarget = if (isHostScreenForHub && prefs.gameHubUseLauncherWallpaper) {
        LauncherSettings.blurFractionToWindowRadius(prefs.gameHubBackdropBlur)
    } else 0f
    val snapBlurImmediately = drawerOverlayOpen || forceWallpaperBlur || hubSettingsOpen || hubSettingsBlurFrac > 0.01f ||
        (horizontalPagerState.isScrollInProgress && hubLiveFrac > 0.005f)
    val prevHostRef = remember { booleanArrayOf(isHostScreenForHub) }

    LaunchedEffect(homeScreenKey, pocketHubPageIndex, showSettings, showDrawer) {
        val hubIdx = pocketHubPageIndex
        if (hubIdx == null || showSettings || showDrawer) {
            com.pocketlauncher.data.games.GameLibraryRepository.setLiveBackdropAlpha(homeScreenKey, 0f)
            return@LaunchedEffect
        }
        snapshotFlow {
            val pos = horizontalPagerState.currentPage + horizontalPagerState.currentPageOffsetFraction
            (1f - kotlin.math.abs(pos - hubIdx)).coerceIn(0f, 1f)
        }.collect { frac ->
            com.pocketlauncher.data.games.GameLibraryRepository.setLiveBackdropAlpha(homeScreenKey, frac)
        }
    }

    val targetBlurRadius = when {
        drawerOverlayOpen || forceWallpaperBlur -> screenSettings.maxBlurRadius * (1f - overlayPullFraction.coerceIn(0f, 1f))
        hubSettingsOpen || hubSettingsBlurFrac > 0.01f -> maxOf(
            hubWallpaperBlurTarget * hubLiveFrac,
            maxOf(screenSettings.maxBlurRadius, 60f) * hubSettingsBlurFrac
        )
        showGameHub || hubLiveFrac > 0.005f -> hubWallpaperBlurTarget * hubLiveFrac
        homeEditPageEnabled -> screenSettings.maxBlurRadius.toFloat()
        isFolderOpen && screenSettings.folderStyle == com.pocketlauncher.data.FolderStyle.IMMERSIVE -> screenSettings.maxBlurRadius.toFloat()
        isFolderOpen || isHomeContextMenuOpen || hasPreferredScreenEditTarget -> screenSettings.maxBlurRadius / 2f
        else -> 0f
    }

    LaunchedEffect(showSettings, showDrawer, showWidgetPicker) {
        onResetOverlayPullFraction()
    }
    LaunchedEffect(targetBlurRadius, overlayPullFraction, snapBlurImmediately, isHostScreenForHub, showGameHub) {
        val wasHost = prevHostRef[0]
        prevHostRef[0] = isHostScreenForHub
        val swappedToHost = showGameHub && isHostScreenForHub && !wasHost
        val swappedFromHost = showGameHub && !isHostScreenForHub && wasHost
        when {
            snapBlurImmediately || swappedToHost -> blurAnim.snapTo(targetBlurRadius)
            swappedFromHost && targetBlurRadius == 0f && blurAnim.value > 0f -> {
                kotlinx.coroutines.delay(210L)
                blurAnim.snapTo(0f)
            }
            else -> blurAnim.animateTo(targetBlurRadius, animationSpec = blurMotionSpec)
        }
    }

    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    val applyWindowBlur: (Int) -> Unit = { radius ->
        val activity = context as? Activity
        if (activity != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val win = activity.window
            if (radius > 0) {
                win.addFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
                win.attributes = win.attributes.apply { blurBehindRadius = radius }
                win.setBackgroundBlurRadius(radius)
            } else {
                win.clearFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
                win.attributes = win.attributes.apply { blurBehindRadius = 0 }
                win.setBackgroundBlurRadius(0)
            }
        }
    }

    LaunchedEffect(Unit) {
        val activity = context as? Activity ?: return@LaunchedEffect
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            activity.window.setBackgroundDrawable(ColorDrawable(AndroidColor.argb(6, 0, 0, 0)))
            snapshotFlow { blurAnim.value.roundToInt().coerceAtLeast(0) }.collect { radius ->
                applyWindowBlur(radius)
            }
        }
    }

    // Re-sync window blur whenever target settles to 0 or the activity resumes from a system
    // picker (e.g. backup import) or welcome tour dialog so WindowManager never leaves stale blur.
    LaunchedEffect(targetBlurRadius, forceWallpaperBlur, drawerOverlayOpen) {
        if (targetBlurRadius <= 0.01f && blurAnim.value <= 0.5f) {
            applyWindowBlur(0)
        }
    }
    androidx.compose.runtime.DisposableEffect(lifecycleOwner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                applyWindowBlur(blurAnim.value.roundToInt().coerceAtLeast(0))
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
}
