package com.pocketlauncher

import android.app.ActivityManager
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.systemBarsIgnoringVisibility
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.lifecycle.lifecycleScope
import com.pocketlauncher.data.AppRepository
import com.pocketlauncher.data.GridConfig
import com.pocketlauncher.data.HomeGridRepository
import com.pocketlauncher.data.HomeItem
import com.pocketlauncher.data.LauncherSettings
import com.pocketlauncher.display.DualDisplayManager
import com.pocketlauncher.input.GamepadDispatcher
import com.pocketlauncher.input.GamepadInputHandler
import com.pocketlauncher.ui.LauncherScreen
import com.pocketlauncher.ui.theme.PocketLauncherTheme
import com.pocketlauncher.widget.WidgetHostManager
import com.pocketlauncher.widget.WidgetOption
import kotlinx.coroutines.launch

class SecondaryActivity : ComponentActivity() {

    override fun attachBaseContext(newBase: android.content.Context) {
        super.attachBaseContext(LauncherSettings.localizedContext(newBase))
    }

    private lateinit var dualDisplayManager: DualDisplayManager
    private lateinit var widgetHostManager: WidgetHostManager

    private var pendingWidgetOption: WidgetOption? = null
    private var pendingWidgetAutoMode: Boolean = false
    private var pendingWidgetPage: Int = 0
    private var pendingWidgetCell: Pair<Int, Int> = 0 to 0
    private var pendingWidgetId: Int = AppWidgetManager.INVALID_APPWIDGET_ID
    private var homePressTick by mutableIntStateOf(0)
    private var externalOpenPanel by mutableStateOf<String?>(null)
    private val gamepadDispatcher = GamepadDispatcher()
    private val gamepadInputHandler = GamepadInputHandler()

    private val bindWidgetLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val widgetId = result.data?.getIntExtra(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            pendingWidgetId
        ) ?: pendingWidgetId

        if (result.resultCode == RESULT_OK && widgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
            configureOrPlacePendingWidget(widgetId)
        } else if (widgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
            widgetHostManager.deleteWidgetId(widgetId)
            pendingWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID
            pendingWidgetOption = null
        }
    }

    @OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!com.pocketlauncher.display.DefaultHome.canShowSecondary(this)) {
            finish()
            return
        }
        latestInstance?.get()?.let { prev ->
            if (prev !== this && !prev.isFinishing) {
                runCatching { prev.finish() }
            }
        }
        latestInstance = java.lang.ref.WeakReference(this)
        enableEdgeToEdge()
        window.isStatusBarContrastEnforced = false
        window.isNavigationBarContrastEnforced = false
        excludeTaskFromRecents()

        dualDisplayManager = DualDisplayManager(applicationContext)
        widgetHostManager = WidgetHostManager.getOrCreate(applicationContext, WIDGET_HOST_ID).also {
            it.startListening()
        }
        com.pocketlauncher.data.IconPackManager.initDiskCache(applicationContext)
        LauncherSettings.load(applicationContext)
        externalOpenPanel = intent?.getStringExtra(MainActivity.EXTRA_OPEN_PANEL)
        if (LauncherSettings.prefs.value.deviceType != com.pocketlauncher.data.DeviceType.DUAL_SCREEN_CONSOLE) {
            returnToSystemSecondaryHome()
            return
        }
        HomeGridRepository.loadItems(applicationContext, SCREEN_KEY)
        requestedOrientation = android.content.pm.ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE

        setContent {
            val prefs by LauncherSettings.prefs.collectAsState()
            val activityLanguage = remember { LauncherSettings.readAppLanguage(this@SecondaryActivity) }
            LaunchedEffect(prefs.appLanguage) {
                if (prefs.appLanguage != activityLanguage) recreate()
            }

            LaunchedEffect(prefs.deviceType) {
                if (prefs.deviceType != com.pocketlauncher.data.DeviceType.DUAL_SCREEN_CONSOLE) {
                    returnToSystemSecondaryHome()
                }
            }

            PocketLauncherTheme(dynamicColor = prefs.secondary.useDynamicColors, themeColor = prefs.secondary.themeColor, customThemeColor = prefs.secondary.customThemeColor, animationsEnabled = prefs.animationsEnabled) {
                val apps by AppRepository.apps.collectAsState()
                val itemsByScreen by HomeGridRepository.itemsByScreen.collectAsState()
                val dockByScreen by HomeGridRepository.dockByScreen.collectAsState()
                val pageCountByScreen by HomeGridRepository.pageCountByScreen.collectAsState()
                val displayState by dualDisplayManager.displayState.collectAsState()
                val tourOnBothScreens by com.pocketlauncher.ui.onboarding.TourDisplayState.dualTourVisible.collectAsState()

                val screenSettings = prefs.forScreen(true)
                val currentGridConfig = GridConfig(
                    screenSettings.gridColumns,
                    screenSettings.gridRows
                )
                val isDualScreenActive = prefs.isDualScreenActive(displayState.hasSecondaryDisplay)

                LaunchedEffect(screenSettings.immersiveMode) {
                    val controller = WindowCompat.getInsetsController(window, window.decorView)
                    controller.systemBarsBehavior =
                        WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                    if (screenSettings.immersiveMode) {
                        controller.hide(WindowInsetsCompat.Type.systemBars())
                    } else {
                        controller.show(WindowInsetsCompat.Type.systemBars())
                    }
                }

                val bottomBrightness = com.pocketlauncher.ui.home.BottomHubSessionState.bottomWindowBrightness
                LaunchedEffect(bottomBrightness) {
                    val lp = window.attributes
                    lp.screenBrightness = bottomBrightness
                        ?: android.view.WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
                    window.attributes = lp
                }

                Box(modifier = Modifier.fillMaxSize()) {
                    if (screenSettings.wallpaperDim > 0.005f) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    androidx.compose.ui.graphics.Color.Black.copy(
                                        alpha = screenSettings.wallpaperDim.coerceIn(0f, 0.7f)
                                    )
                                )
                        )
                    }
                    if (prefs.gameHubEnabled) {
                        com.pocketlauncher.ui.games.GameHubWindowBackdrop(
                            prefs = prefs,
                            screenKey = SCREEN_KEY,
                            drawerTransparency = screenSettings.drawerTransparency
                        )
                    }
                Box(
                    modifier = if (screenSettings.immersiveMode) {
                        Modifier.fillMaxSize()
                    } else {
                        Modifier.fillMaxSize().windowInsetsPadding(
                            // Keep the layout stable when another activity temporarily hides system bars.
                            WindowInsets.systemBarsIgnoringVisibility.union(WindowInsets.displayCutout)
                                .only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
                        )
                    }
                ) {
                    LauncherScreen(
                        apps = apps,
                        homeItems = itemsByScreen[SCREEN_KEY] ?: emptyList(),
                        dockItems = dockByScreen[SCREEN_KEY] ?: emptyMap(),
                        pageCount = pageCountByScreen[SCREEN_KEY] ?: 1,
                        prefs = prefs,
                        displayState = displayState,
                        widgetHostManager = widgetHostManager,
                        isSecondaryScreen = true,
                        suppressGamepadHints = tourOnBothScreens,
                        forceWallpaperBlur = tourOnBothScreens,
                        modifier = Modifier.graphicsLayer { alpha = if (tourOnBothScreens) 0f else 1f },
                        homePressTick = homePressTick,
                        externalOpenPanel = externalOpenPanel,
                        onExternalOpenPanelConsumed = { externalOpenPanel = null },
                        onOpenOppositePanel = { panel ->
                            val panelIntent = Intent(this@SecondaryActivity, com.pocketlauncher.display.LauncherPresence.primaryActivityClass() ?: MainActivity::class.java).apply {
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                                putExtra(MainActivity.EXTRA_OPEN_PANEL, panel)
                            }
                            val opts = android.app.ActivityOptions.makeBasic()
                                .setLaunchDisplayId(android.view.Display.DEFAULT_DISPLAY)
                                .toBundle()
                            runCatching { startActivity(panelIntent, opts) }
                        },
                        gamepadDispatcher = gamepadDispatcher,
                        onLaunchOnDisplay = { app, displayId ->
                            val effectiveDisplayId = displayId ?: when (prefs.preferredScreenByPackage[app.packageName]) {
                                "primary" -> android.view.Display.DEFAULT_DISPLAY
                                "secondary" -> displayState.secondaryDisplayId
                                else -> null
                            }
                            AppRepository.launchApp(this@SecondaryActivity, app, effectiveDisplayId)
                        },
                        onAddAppPair = { topApp, bottomApp, pairLabel, page, col, row ->
                            val added = HomeGridRepository.addAppPairAt(
                                context = applicationContext,
                                screenKey = SCREEN_KEY,
                                topApp = topApp,
                                bottomApp = bottomApp,
                                label = pairLabel,
                                page = page,
                                col = col,
                                row = row,
                                config = currentGridConfig
                            )
                            if (!added) {
                                Toast.makeText(
                                    this@SecondaryActivity,
                                    getString(R.string.error_no_space_here),
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                            added
                        },
                        onLaunchAppPair = { topApp, bottomApp ->
                            val secId = displayState.secondaryDisplayId
                            AppRepository.launchApp(this@SecondaryActivity, topApp, android.view.Display.DEFAULT_DISPLAY)
                            if (secId != null && isDualScreenActive) {
                                AppRepository.launchApp(this@SecondaryActivity, bottomApp, secId)
                            } else {
                                AppRepository.launchApp(this@SecondaryActivity, bottomApp, null)
                            }
                        },
                        onCreateShortcut = { app, preferredPage ->
                            val added = HomeGridRepository.addShortcut(
                                applicationContext,
                                SCREEN_KEY,
                                app,
                                preferredPage,
                                currentGridConfig
                            )
                            if (!added) {
                                Toast.makeText(
                                    this@SecondaryActivity,
                                    getString(R.string.error_no_more_space),
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        },
                        onDropAppAt = { app, page, col, row ->
                            val added = HomeGridRepository.addShortcutAt(
                                applicationContext,
                                SCREEN_KEY,
                                app,
                                page,
                                col,
                                row,
                                currentGridConfig
                            )
                            if (!added) {
                                Toast.makeText(
                                    this@SecondaryActivity,
                                    getString(R.string.error_no_space_here),
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                            added
                        },
                        onGroupIntoFolder = { itemIds ->
                            HomeGridRepository.groupItemsIntoFolder(
                                applicationContext,
                                SCREEN_KEY,
                                itemIds
                            )
                        },
                        onSelectWidgetAuto = { option, preferredPage ->
                            startAddWidgetFlow(
                                option = option,
                                autoMode = true,
                                page = preferredPage,
                                col = 0,
                                row = 0
                            )
                        },
                        onDropWidgetAt = { option, page, col, row ->
                            startAddWidgetFlow(
                                option = option,
                                autoMode = false,
                                page = page,
                                col = col,
                                row = row
                            )
                        },
                        onMoveWidgetWithDisplacement = { widgetId, newPage, newCol, newRow ->
                            val existing = (HomeGridRepository.itemsByScreen.value[SCREEN_KEY] ?: emptyList())
                                .firstOrNull { it.id == widgetId } as? HomeItem.Widget
                            if (existing != null) {
                                HomeGridRepository.placeOrMoveWidgetWithDisplacement(
                                    context = applicationContext,
                                    screenKey = SCREEN_KEY,
                                    widgetId = existing.id,
                                    appWidgetId = existing.appWidgetId,
                                    page = newPage,
                                    col = newCol,
                                    row = newRow,
                                    colSpan = existing.colSpan,
                                    rowSpan = existing.rowSpan,
                                    config = currentGridConfig
                                )
                            } else {
                                false
                            }
                        },
                        onResizeWidget = { widgetId, newColSpan, newRowSpan ->
                            HomeGridRepository.resizeWidget(
                                context = applicationContext,
                                screenKey = SCREEN_KEY,
                                widgetId = widgetId,
                                newColSpan = newColSpan,
                                newRowSpan = newRowSpan,
                                config = currentGridConfig
                            )
                        },
                        onResizeWidgetBounds = { widgetId, newCol, newRow, newColSpan, newRowSpan ->
                            HomeGridRepository.resizeWidget(
                                context = applicationContext,
                                screenKey = SCREEN_KEY,
                                widgetId = widgetId,
                                newColSpan = newColSpan,
                                newRowSpan = newRowSpan,
                                config = currentGridConfig,
                                newCol = newCol,
                                newRow = newRow
                            )
                        },
                        onAddPage = {
                            HomeGridRepository.addPage(applicationContext, SCREEN_KEY)
                        },
                        onRemovePage = { pageIndex ->
                            HomeGridRepository.removePage(
                                applicationContext,
                                SCREEN_KEY,
                                pageIndex
                            ) { widgetId -> widgetHostManager.deleteWidgetId(widgetId) }
                        },
                        onMoveItem = { itemId, newPage, newCol, newRow ->
                            HomeGridRepository.moveItem(
                                applicationContext,
                                SCREEN_KEY,
                                itemId,
                                newPage,
                                newCol,
                                newRow,
                                currentGridConfig
                            )
                        },
                        onMoveItemToOppositeScreen = { itemId ->
                            val targetSettings = prefs.forScreen(false)
                            HomeGridRepository.moveItemToOppositeScreen(
                                context = applicationContext,
                                fromScreenKey = SCREEN_KEY,
                                toScreenKey = "primary",
                                itemId = itemId,
                                toConfig = GridConfig(targetSettings.gridColumns, targetSettings.gridRows)
                            )
                        },
                        onMoveFolderItemToOppositeScreen = { folderId, itemIndex ->
                            val targetSettings = prefs.forScreen(false)
                            HomeGridRepository.moveExtractedFolderItemToOppositeScreen(
                                context = applicationContext,
                                fromScreenKey = SCREEN_KEY,
                                folderId = folderId,
                                itemIndex = itemIndex,
                                toScreenKey = "primary",
                                toConfig = GridConfig(targetSettings.gridColumns, targetSettings.gridRows)
                            )
                        },
                        onCreateFolder = { targetId, draggedId ->
                            HomeGridRepository.createFolder(
                                applicationContext,
                                SCREEN_KEY,
                                targetId,
                                draggedId
                            )
                        },
                        onAddToFolder = { folderId, draggedId ->
                            HomeGridRepository.addToFolder(
                                applicationContext,
                                SCREEN_KEY,
                                folderId,
                                draggedId
                            )
                        },
                        onExtractFromFolder = { folderId, itemIndex, newPage, newCol, newRow ->
                            HomeGridRepository.extractFromFolder(
                                applicationContext,
                                SCREEN_KEY,
                                folderId,
                                itemIndex,
                                newPage,
                                newCol,
                                newRow,
                                currentGridConfig
                            )
                        },
                        onReorderFolderItem = { folderId, fromIndex, toIndex ->
                            HomeGridRepository.reorderFolderItem(applicationContext, SCREEN_KEY, folderId, fromIndex, toIndex)
                        },
                        onRenameFolder = { folderId, newTitle ->
                            HomeGridRepository.renameFolder(
                                applicationContext,
                                SCREEN_KEY,
                                folderId,
                                newTitle
                            )
                        },
                        onUpdateShortcutCustomization = { itemId, customLabel, customPack, customDrawable ->
                            HomeGridRepository.updateShortcutCustomization(
                                applicationContext,
                                SCREEN_KEY,
                                itemId,
                                customLabel,
                                customPack,
                                customDrawable
                            )
                        },
                        onRemoveItem = { item ->
                            if (item is HomeItem.Widget) {
                                widgetHostManager.deleteWidgetId(item.appWidgetId)
                            }
                            HomeGridRepository.removeItem(applicationContext, SCREEN_KEY, item.id)
                        },
                        onSetDockItem = { slot, app ->
                            HomeGridRepository.setDockItem(applicationContext, SCREEN_KEY, slot, app)
                        },
                        onRemoveDockItem = { slot ->
                            HomeGridRepository.removeDockItem(applicationContext, SCREEN_KEY, slot)
                        },
                        onReorderDockItems = { fromSlot, toSlot, slotCount ->
                            HomeGridRepository.reorderDockItems(
                                applicationContext,
                                SCREEN_KEY,
                                fromSlot,
                                toSlot,
                                slotCount
                            )
                        },
                        onSyncScreensChange = { sync ->
                            LauncherSettings.setSyncScreens(applicationContext, sync)
                        },
                        onUpdateScreenSettings = { isSec, transform ->
                            val before = LauncherSettings.prefs.value
                            LauncherSettings.updateScreenSettings(
                                applicationContext,
                                isSec,
                                transform
                            )
                            val after = LauncherSettings.prefs.value
                            if (before.primary.gridColumns != after.primary.gridColumns ||
                                before.primary.gridRows != after.primary.gridRows
                            ) {
                                HomeGridRepository.reflowForGridConfig(
                                    context = applicationContext,
                                    screenKey = "primary",
                                    newConfig = GridConfig(after.primary.gridColumns, after.primary.gridRows)
                                ) { widgetId -> widgetHostManager.deleteWidgetId(widgetId) }
                            }
                            if (before.secondary.gridColumns != after.secondary.gridColumns ||
                                before.secondary.gridRows != after.secondary.gridRows
                            ) {
                                HomeGridRepository.reflowForGridConfig(
                                    context = applicationContext,
                                    screenKey = SCREEN_KEY,
                                    newConfig = GridConfig(after.secondary.gridColumns, after.secondary.gridRows)
                                ) { widgetId -> widgetHostManager.deleteWidgetId(widgetId) }
                            }
                        },
                        onHapticToggle = { enabled ->
                            LauncherSettings.setHapticEnabled(applicationContext, enabled)
                        },
                        onDynamicColorsToggle = { enabled ->
                            LauncherSettings.setDynamicColors(applicationContext, enabled)
                        }
                    )
                    if (tourOnBothScreens && isDualScreenActive) {
                        com.pocketlauncher.ui.onboarding.SecondaryTourScreen(screenSettings.drawerTransparency)
                    }
                }
                    val bottomAutoDimmed by com.pocketlauncher.data.games.GameLibraryRepository.isBottomScreenAutoDimmed.collectAsState()
                    val isGameRunningOnTop by com.pocketlauncher.data.games.GameLibraryRepository.isGameRunningOnTop.collectAsState()
                    val isSecondaryOnHubPage by com.pocketlauncher.data.games.GameLibraryRepository.isSecondaryOnPocketHubPage.collectAsState()
                    var lastBottomTouchMs by remember { mutableStateOf(0L) }
                    LaunchedEffect(isGameRunningOnTop, bottomAutoDimmed, lastBottomTouchMs, prefs.gameHubAutoDimBottomOnLaunch, isSecondaryOnHubPage) {
                        val canAutoDim = com.pocketlauncher.data.games.PocketHubDualScreenPolicy.shouldApplyAutoDim(
                            isGameRunningOnTop = isGameRunningOnTop,
                            autoDimEnabled = prefs.gameHubAutoDimBottomOnLaunch,
                            isSecondaryOnPocketHubPage = isSecondaryOnHubPage
                        )
                        if (canAutoDim && !bottomAutoDimmed) {
                            kotlinx.coroutines.delay(5_000L)
                            if (com.pocketlauncher.data.games.PocketHubDualScreenPolicy.shouldApplyAutoDim(
                                    isGameRunningOnTop = com.pocketlauncher.data.games.GameLibraryRepository.isGameRunningOnTop.value,
                                    autoDimEnabled = com.pocketlauncher.data.LauncherSettings.prefs.value.gameHubAutoDimBottomOnLaunch,
                                    isSecondaryOnPocketHubPage = com.pocketlauncher.data.games.GameLibraryRepository.isSecondaryOnPocketHubPage.value
                                )
                            ) {
                                com.pocketlauncher.data.games.GameLibraryRepository.setBottomScreenAutoDimmed(true)
                            }
                        }
                    }
                    if (isGameRunningOnTop && isSecondaryOnHubPage && !bottomAutoDimmed) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .pointerInput(Unit) {
                                    awaitPointerEventScope {
                                        while (true) {
                                            val ev = awaitPointerEvent(androidx.compose.ui.input.pointer.PointerEventPass.Initial)
                                            if (ev.changes.any { it.pressed }) {
                                                lastBottomTouchMs = android.os.SystemClock.uptimeMillis()
                                            }
                                        }
                                    }
                                }
                        )
                    }
                    androidx.compose.animation.AnimatedVisibility(
                        visible = bottomAutoDimmed && isSecondaryOnHubPage,
                        enter = androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(320)),
                        exit = androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(200))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.94f))
                                .pointerInput(Unit) {
                                    awaitPointerEventScope {
                                        while (true) {
                                            val ev = awaitPointerEvent(androidx.compose.ui.input.pointer.PointerEventPass.Initial)
                                            if (ev.changes.any { it.pressed }) {
                                                lastBottomTouchMs = android.os.SystemClock.uptimeMillis()
                                                com.pocketlauncher.data.games.GameLibraryRepository.setBottomScreenAutoDimmed(false)
                                            }
                                        }
                                    }
                                }
                        )
                    }
                }
            }
        }
    }

    private fun startAddWidgetFlow(
        option: WidgetOption,
        autoMode: Boolean,
        page: Int,
        col: Int,
        row: Int
    ) {
        val widgetId = widgetHostManager.allocateWidgetId()
        pendingWidgetOption = option
        pendingWidgetAutoMode = autoMode
        pendingWidgetPage = page
        pendingWidgetCell = col to row
        pendingWidgetId = widgetId

        val bound = widgetHostManager.bindAppWidgetIdIfAllowed(widgetId, option.providerInfo)
        if (bound) {
            configureOrPlacePendingWidget(widgetId)
        } else {
            bindWidgetLauncher.launch(widgetHostManager.createBindIntent(widgetId, option.providerInfo))
        }
    }

    private fun configureOrPlacePendingWidget(widgetId: Int) {
        val needsConfig = runCatching {
            widgetHostManager.startConfigureIfNeeded(
                this,
                widgetId,
                REQUEST_CONFIGURE_WIDGET
            )
        }.getOrDefault(false)

        if (!needsConfig) {
            addPendingWidgetToGrid(widgetId)
        } else {
            pendingWidgetId = widgetId
        }
    }

    private fun addPendingWidgetToGrid(widgetId: Int) {
        val screenSettings = LauncherSettings.prefs.value.forScreen(true)
        val config = GridConfig(screenSettings.gridColumns, screenSettings.gridRows)
        val option = pendingWidgetOption
        val colSpan = option?.colSpan ?: 2
        val rowSpan = option?.rowSpan ?: 2

        if (pendingWidgetAutoMode) {
            val addedPage = HomeGridRepository.addWidgetAuto(
                context = applicationContext,
                screenKey = SCREEN_KEY,
                appWidgetId = widgetId,
                preferredPage = pendingWidgetPage,
                colSpan = colSpan,
                rowSpan = rowSpan,
                config = config
            )
            if (addedPage == null) {
                widgetHostManager.deleteWidgetId(widgetId)
                Toast.makeText(
                    this,
                    getString(R.string.error_no_more_space),
                    Toast.LENGTH_SHORT
                ).show()
            }
        } else {
            val ok = HomeGridRepository.placeOrMoveWidgetWithDisplacement(
                context = applicationContext,
                screenKey = SCREEN_KEY,
                widgetId = null,
                appWidgetId = widgetId,
                page = pendingWidgetPage,
                col = pendingWidgetCell.first,
                row = pendingWidgetCell.second,
                colSpan = colSpan,
                rowSpan = rowSpan,
                config = config
            )
            if (!ok) {
                widgetHostManager.deleteWidgetId(widgetId)
                Toast.makeText(this, getString(R.string.error_no_space_here), Toast.LENGTH_SHORT).show()
            }
        }
        pendingWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID
        pendingWidgetOption = null
    }

    @Deprecated("Required for AppWidgetHost configuration flow")
    @Suppress("DEPRECATION")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQUEST_CONFIGURE_WIDGET) {
            val widgetId = data?.getIntExtra(
                AppWidgetManager.EXTRA_APPWIDGET_ID,
                pendingWidgetId
            ) ?: pendingWidgetId
            if (resultCode == RESULT_OK && widgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
                addPendingWidgetToGrid(widgetId)
            } else if (widgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
                widgetHostManager.deleteWidgetId(widgetId)
                pendingWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID
            }
        }
    }

    override fun dispatchKeyEvent(event: android.view.KeyEvent): Boolean {
        if (com.pocketlauncher.ui.onboarding.TourDisplayState.dualTourVisible.value) {
            if (com.pocketlauncher.ui.onboarding.TourDisplayState.onControllerKey?.invoke(event) == true) return true
            if (com.pocketlauncher.input.GamepadButton.fromKeyCode(event.keyCode) != null) return true
        }
        if (gamepadDispatcher.rawKeyHandler?.invoke(event) == true) { gamepadDispatcher.usingGamepad = true; return true }
        val handled = gamepadInputHandler.handleKeyEvent(event) { action ->
            gamepadDispatcher.usingGamepad = true
            dispatchMappedGamepadAction(action)
        }
        if (handled) return true
        if (LauncherSettings.prefs.value.gamepadNavigationEnabled &&
            event.keyCode == android.view.KeyEvent.KEYCODE_BUTTON_A
        ) {
            val mapped = android.view.KeyEvent(
                event.downTime,
                event.eventTime,
                event.action,
                android.view.KeyEvent.KEYCODE_DPAD_CENTER,
                event.repeatCount,
                event.metaState,
                event.deviceId,
                event.scanCode
            )
            return super.dispatchKeyEvent(mapped)
        }
        return super.dispatchKeyEvent(event)
    }

    override fun dispatchGenericMotionEvent(ev: android.view.MotionEvent): Boolean {
        if (com.pocketlauncher.ui.onboarding.TourDisplayState.dualTourVisible.value &&
            ev.source and android.view.InputDevice.SOURCE_JOYSTICK == android.view.InputDevice.SOURCE_JOYSTICK) return true
        val hintHandled = gamepadDispatcher.handleHintStick(ev)
        val handled = gamepadInputHandler.handleGenericMotionEvent(
            event = ev,
            injectDpadKey = { keyCode ->
                super.dispatchKeyEvent(android.view.KeyEvent(android.view.KeyEvent.ACTION_DOWN, keyCode))
                super.dispatchKeyEvent(android.view.KeyEvent(android.view.KeyEvent.ACTION_UP, keyCode))
            },
            onAction = { action ->
                gamepadDispatcher.usingGamepad = true
                dispatchMappedGamepadAction(action)
            }
        )
        if (handled || hintHandled) return true
        return super.dispatchGenericMotionEvent(ev)
    }

    override fun dispatchTouchEvent(event: android.view.MotionEvent): Boolean {
        if (event.actionMasked == android.view.MotionEvent.ACTION_DOWN && !gamepadDispatcher.hintBounds.contains(androidx.compose.ui.geometry.Offset(event.x, event.y))) gamepadDispatcher.usingGamepad = false
        return super.dispatchTouchEvent(event)
    }

    private fun dispatchMappedGamepadAction(action: com.pocketlauncher.input.GamepadAction): Boolean {
        if (gamepadDispatcher.handler?.invoke(action) == true) return true
        if (action != com.pocketlauncher.input.GamepadAction.ACTIVATE_PRIMARY) return false
        super.dispatchKeyEvent(android.view.KeyEvent(android.view.KeyEvent.ACTION_DOWN, android.view.KeyEvent.KEYCODE_DPAD_CENTER))
        super.dispatchKeyEvent(android.view.KeyEvent(android.view.KeyEvent.ACTION_UP, android.view.KeyEvent.KEYCODE_DPAD_CENTER))
        return true
    }

    private fun returnToSystemSecondaryHome() {
        val targetDisplay = display?.displayId ?: android.view.Display.INVALID_DISPLAY
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_SECONDARY_HOME)
        val fallback = packageManager.queryIntentActivities(intent, android.content.pm.PackageManager.MATCH_DEFAULT_ONLY)
            .firstOrNull { it.activityInfo.packageName != packageName && it.activityInfo.exported }
        if (fallback != null && targetDisplay != android.view.Display.INVALID_DISPLAY) {
            intent.setClassName(fallback.activityInfo.packageName, fallback.activityInfo.name)
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION)
            val options = android.app.ActivityOptions.makeBasic().setLaunchDisplayId(targetDisplay)
            runCatching { startActivity(intent, options.toBundle()) }
        }
        finish()
    }

    private fun excludeTaskFromRecents() {
        runCatching {
            val am = getSystemService(ActivityManager::class.java)
            am?.appTasks?.firstOrNull { it.taskInfo.taskId == taskId }?.setExcludeFromRecents(true)
        }
    }

    override fun onPause() {
        super.onPause()
        AppRepository.cancelPendingLaunchRetry(display?.displayId)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        AppRepository.cancelPendingLaunchRetry(display?.displayId)
        setIntent(intent)
        excludeTaskFromRecents()
        val panel = intent.getStringExtra(MainActivity.EXTRA_OPEN_PANEL)
        if (panel != null) {
            externalOpenPanel = panel
        } else if (intent.getBooleanExtra("pocket_hub_focus_only", false)) {
            // Focus transfer from Pocket Hub Y-swap; do not trigger homePressTick
        } else {
            homePressTick++
        }
        disableTransitionAnimations()
    }

    private fun disableTransitionAnimations() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            overrideActivityTransition(OVERRIDE_TRANSITION_OPEN, 0, 0)
            overrideActivityTransition(OVERRIDE_TRANSITION_CLOSE, 0, 0)
        } else {
            @Suppress("DEPRECATION")
            overridePendingTransition(0, 0)
        }
    }

    override fun onStart() {
        super.onStart()
        if (isFinishing || !::dualDisplayManager.isInitialized || !::widgetHostManager.isInitialized) return
        display?.displayId?.let { AppRepository.registerDisplayActivity(it, this) }
        disableTransitionAnimations()
        dualDisplayManager.startListening()
        HomeGridRepository.pruneUninstalledPackages(applicationContext)
        HomeGridRepository.pruneInvalidWidgets(
            context = applicationContext,
            screenKey = SCREEN_KEY,
            isValidWidgetId = { id -> widgetHostManager.getWidgetInfo(id) != null },
            onPruned = { id -> widgetHostManager.deleteWidgetId(id) }
        )
        widgetHostManager.onActivityStarted(this)
        widgetHostManager.refreshActiveWidgets(recreateViews = false)
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            widgetHostManager.refreshActiveWidgets(recreateViews = false)
        }
    }

    override fun onResume() {
        super.onResume()
        if (!com.pocketlauncher.display.DefaultHome.canShowSecondary(this)) {
            finish()
            return
        }
        excludeTaskFromRecents()
        com.pocketlauncher.data.games.GameLibraryRepository.onLauncherResumed(applicationContext)
        lifecycleScope.launch {
            AppRepository.loadAppsIfNeeded(applicationContext, forceRefresh = true)
        }
    }

    override fun onStop() {
        super.onStop()
        gamepadInputHandler.cancelPending()
        if (::dualDisplayManager.isInitialized) dualDisplayManager.stopListening()
        if (::widgetHostManager.isInitialized) widgetHostManager.onActivityStopped(this)
    }

    override fun onDestroy() {
        if (latestInstance?.get() === this) {
            latestInstance = null
        }
        AppRepository.unregisterDisplayActivity(this)
        super.onDestroy()
    }

    companion object {
        fun isRunning(): Boolean = latestInstance?.get()?.let { !it.isFinishing && !it.isDestroyed } == true

        fun closeIfHomeNotSelected(context: android.content.Context) {
            if (!com.pocketlauncher.display.DefaultHome.isPocketLauncher(context) &&
                (!com.pocketlauncher.display.LauncherPresence.primaryVisible &&
                    !com.pocketlauncher.display.LauncherPresence.choosingHomeForTour)) {
                latestInstance?.get()?.runOnUiThread {
                    if (!com.pocketlauncher.display.DefaultHome.isPocketLauncher(context) &&
                        (!com.pocketlauncher.display.LauncherPresence.primaryVisible &&
                    !com.pocketlauncher.display.LauncherPresence.choosingHomeForTour)) {
                        latestInstance?.get()?.finish()
                    }
                }
            }
        }

        private var latestInstance: java.lang.ref.WeakReference<SecondaryActivity>? = null
        private const val SCREEN_KEY = "secondary"
        private const val WIDGET_HOST_ID = 1025
        private const val REQUEST_CONFIGURE_WIDGET = 9002
    }
}
