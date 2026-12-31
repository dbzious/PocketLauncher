package com.pocketlauncher

import android.app.ActivityManager
import android.app.role.RoleManager
import android.appwidget.AppWidgetManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.systemBarsIgnoringVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.res.stringResource
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.lifecycle.lifecycleScope
import com.pocketlauncher.data.AppRepository
import com.pocketlauncher.data.GridConfig
import com.pocketlauncher.data.HomeGridRepository
import com.pocketlauncher.data.HomeItem
import com.pocketlauncher.data.isResizableTile
import com.pocketlauncher.data.IconPackManager
import com.pocketlauncher.data.LauncherSettings
import com.pocketlauncher.display.DualDisplayManager
import com.pocketlauncher.input.GamepadDispatcher
import com.pocketlauncher.input.GamepadInputHandler
import com.pocketlauncher.ui.LauncherScreen
import com.pocketlauncher.ui.theme.PocketLauncherTheme
import com.pocketlauncher.widget.WidgetHostManager
import com.pocketlauncher.widget.WidgetOption
import kotlinx.coroutines.launch

open class MainActivity : ComponentActivity() {

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(LauncherSettings.localizedContext(newBase))
    }

    private lateinit var dualDisplayManager: DualDisplayManager
    private lateinit var widgetHostManager: WidgetHostManager

    private val widgetBindDelegate = com.pocketlauncher.widget.WidgetBindDelegate(
        activity = this,
        widgetHostManagerProvider = { widgetHostManager },
        requestConfigureCode = REQUEST_CONFIGURE_WIDGET
    )
    private var homePressTick by mutableIntStateOf(0)
    private var homePressFromBackground by mutableStateOf(false)
    private var isActivityStarted = false
    private var returningFromStop = false
    private var tourRequested by mutableStateOf(false)
    private var showPocketHubUpdatePopup by mutableStateOf(false)
    private var externalOpenPanel by mutableStateOf<String?>(null)
    private val gamepadDispatcher = GamepadDispatcher()
    private val gamepadInputHandler = GamepadInputHandler()
    private var isPackageReceiverRegistered = false

    private val packageReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            val action = intent?.action
            if (action == Intent.ACTION_PACKAGE_RESTARTED) {
                WidgetHostManager.scheduleRefreshAllHosts(recreateViews = true, delayMs = 600L)
                return
            }
            val changedPkg = intent?.data?.schemeSpecificPart
            val isReplacing = intent?.getBooleanExtra(Intent.EXTRA_REPLACING, false) == true
            if (action == Intent.ACTION_PACKAGE_REMOVED && !isReplacing) {
                if (!changedPkg.isNullOrBlank()) {
                    HomeGridRepository.removeItemsForPackage(applicationContext, changedPkg)
                }
                HomeGridRepository.pruneInvalidWidgets(
                    context = applicationContext,
                    screenKey = SCREEN_KEY,
                    isValidWidgetId = { id -> widgetHostManager.getWidgetInfo(id) != null },
                    onPruned = { id -> widgetHostManager.deleteWidgetId(id) }
                )
            }
            lifecycleScope.launch {
                if (!changedPkg.isNullOrBlank()) {
                    IconPackManager.invalidatePackage(applicationContext, changedPkg)
                }
                AppRepository.loadAppsIfNeeded(
                    applicationContext,
                    forceRefresh = true,
                    changedPackage = changedPkg
                )
                IconPackManager.discoverIconPacks(applicationContext)
            }
        }
    }

    private val defaultHomeRoleLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        com.pocketlauncher.display.LauncherPresence.endChoosingHome(this)
        ensureSecondaryWhenDefault()
        SecondaryActivity.closeIfHomeNotSelected(applicationContext)
    }

    private fun chooseDefaultHomeFromTour() {
        val manager = getSystemService(RoleManager::class.java)
        val request = if (manager != null && manager.isRoleAvailable(RoleManager.ROLE_HOME)) {
            manager.createRequestRoleIntent(RoleManager.ROLE_HOME)
        } else Intent(Settings.ACTION_HOME_SETTINGS)
        request.addFlags(Intent.FLAG_ACTIVITY_NO_ANIMATION)
        com.pocketlauncher.display.LauncherPresence.beginChoosingHome(this)
        runCatching {
            val options = androidx.core.app.ActivityOptionsCompat.makeCustomAnimation(this, 0, 0)
            defaultHomeRoleLauncher.launch(request, options)
        }.onFailure {
            com.pocketlauncher.display.LauncherPresence.endChoosingHome(this)
        }
    }

    private fun ensureSecondaryWhenDefault() {
        if (!::dualDisplayManager.isInitialized || !com.pocketlauncher.display.DefaultHome.canShowSecondary(this) ||
            !LauncherSettings.prefs.value.isDualScreenActive() || SecondaryActivity.isRunning()) return
        dualDisplayManager.refresh()
        val restorePrimaryFocus = hasWindowFocus() || tourRequested
        val launched = dualDisplayManager.launchSecondaryActivity()
        if (launched && restorePrimaryFocus) {
            val focusIntent = Intent(this, javaClass).apply {
                addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT or Intent.FLAG_ACTIVITY_NO_ANIMATION)
                putExtra(EXTRA_RESTORE_FOCUS, true)
            }
            val options = android.app.ActivityOptions.makeBasic().setLaunchDisplayId(android.view.Display.DEFAULT_DISPLAY)
            runCatching { startActivity(focusIntent, options.toBundle()) }
        }
    }

    private fun isDefaultHomeLauncher(): Boolean =
        com.pocketlauncher.display.DefaultHome.isPocketLauncher(this)

    @OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (isDefaultHomeLauncher() && intent?.hasCategory(Intent.CATEGORY_HOME) != true) {
            finishAndRemoveTask()
            val homeIntent = Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_HOME)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION)
                this@MainActivity.intent?.extras?.let { putExtras(it) }
            }
            startActivity(homeIntent)
            return
        }
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.isStatusBarContrastEnforced = false
        window.isNavigationBarContrastEnforced = false
        excludeTaskFromRecents()

        dualDisplayManager = DualDisplayManager(applicationContext)
        widgetHostManager = WidgetHostManager.getOrCreate(applicationContext, WIDGET_HOST_ID).also {
            it.startListening()
        }
        val packageFilter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_CHANGED)
            addAction(Intent.ACTION_PACKAGE_REPLACED)
            addAction(Intent.ACTION_PACKAGE_RESTARTED)
            addDataScheme("package")
        }
        ContextCompat.registerReceiver(
            this,
            packageReceiver,
            packageFilter,
            ContextCompat.RECEIVER_EXPORTED
        )
        isPackageReceiverRegistered = true
        IconPackManager.initDiskCache(applicationContext)
        val tourPreferences = getSharedPreferences("pocket_launcher_settings", MODE_PRIVATE)
        if (tourPreferences.all.isEmpty()) {
            tourPreferences.edit().putBoolean("new_install_defaults", true).putBoolean("default_home_pending", true).apply()
        }
        val isFreshTourInstall = !tourPreferences.contains("welcome_tour_initialized")
        if (isFreshTourInstall) {
            // Installations from releases before the tour have no marker either.
            // Persist the pending state until the tour is first displayed.
            tourPreferences.edit().putBoolean("welcome_tour_initialized", true)
                .putBoolean("welcome_tour_pending", true).apply()
        }
        LauncherSettings.load(applicationContext)
        com.pocketlauncher.audio.SoundEffectManager.init(applicationContext)
        val currentVersionName = runCatching {
            packageManager.getPackageInfo(packageName, 0).versionName
        }.getOrNull() ?: ""
        val previousVersionName = tourPreferences.getString("last_seen_app_version", null)
        val popupAlreadyShown = tourPreferences.getBoolean(com.pocketlauncher.ui.onboarding.KEY_V10_POCKET_HUB_POPUP_SHOWN, false)
        val welcomeTourPending = tourPreferences.getBoolean("welcome_tour_pending", false)
        val pocketHubAlreadyEnabled = LauncherSettings.prefs.value.gameHubEnabled
        val shouldShowUpdatePopup = com.pocketlauncher.ui.onboarding.shouldShowV10PocketHubPopup(
            isFreshInstall = isFreshTourInstall,
            welcomeTourPending = welcomeTourPending,
            currentVersionName = currentVersionName,
            previousVersionName = previousVersionName,
            alreadyShown = popupAlreadyShown,
            pocketHubAlreadyEnabled = pocketHubAlreadyEnabled
        )
        if ((isFreshTourInstall || pocketHubAlreadyEnabled) && currentVersionName.startsWith("1.") && !popupAlreadyShown) {
            tourPreferences.edit().putBoolean(com.pocketlauncher.ui.onboarding.KEY_V10_POCKET_HUB_POPUP_SHOWN, true).apply()
        }
        if (currentVersionName.isNotBlank() && previousVersionName != currentVersionName) {
            tourPreferences.edit().putString("last_seen_app_version", currentVersionName).apply()
        }
        showPocketHubUpdatePopup = shouldShowUpdatePopup
        tourRequested = savedInstanceState?.getBoolean("welcome_tour_open") == true ||
            intent?.getBooleanExtra("open_welcome_tour", false) == true ||
            (LauncherSettings.prefs.value.deviceType != com.pocketlauncher.data.DeviceType.PHONE &&
                (tourPreferences.getBoolean("welcome_tour_pending", false) || tourPreferences.getBoolean("welcome_tour_in_progress", false)))
        intent?.removeExtra("open_welcome_tour")
        externalOpenPanel = intent?.getStringExtra(EXTRA_OPEN_PANEL)
        HomeGridRepository.loadItems(applicationContext, SCREEN_KEY)
        if (dualDisplayManager.displayState.value.hasSecondaryDisplay) {
            HomeGridRepository.loadItems(applicationContext, "secondary")
        }

        setContent {
            val prefs by LauncherSettings.prefs.collectAsState()
            val defaultHomeGeneration by HomeGridRepository.defaultHomeGeneration.collectAsState()
            LaunchedEffect(tourRequested, prefs, defaultHomeGeneration) {
                if (!tourRequested && tourPreferences.getBoolean("default_home_pending", false)) {
                    AppRepository.loadAppsIfNeeded(applicationContext)
                    initializeDefaultHome()
                }
            }
            val activityLanguage = remember { LauncherSettings.readAppLanguage(this@MainActivity) }
            LaunchedEffect(prefs.appLanguage) {
                if (prefs.appLanguage != activityLanguage) recreate()
            }
            LaunchedEffect(prefs.deviceType) {
                val orientation = if (prefs.deviceType == com.pocketlauncher.data.DeviceType.PHONE)
                    android.content.pm.ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                else android.content.pm.ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
                if (requestedOrientation != orientation) requestedOrientation = orientation
            }

            PocketLauncherTheme(dynamicColor = prefs.primary.useDynamicColors, themeColor = prefs.primary.themeColor, customThemeColor = prefs.primary.customThemeColor, animationsEnabled = prefs.animationsEnabled) {
                val apps by AppRepository.apps.collectAsState()
                val itemsByScreen by HomeGridRepository.itemsByScreen.collectAsState()
                val dockByScreen by HomeGridRepository.dockByScreen.collectAsState()
                val pageCountByScreen by HomeGridRepository.pageCountByScreen.collectAsState()
                val displayState by dualDisplayManager.displayState.collectAsState()
                val isDualScreenActive = prefs.isDualScreenActive(displayState.hasSecondaryDisplay)
                LaunchedEffect(tourRequested, isDualScreenActive) {
                    val visible = tourRequested && isDualScreenActive
                    com.pocketlauncher.ui.onboarding.TourDisplayState.setDualTourVisible(visible, this@MainActivity)
                    if (visible) {
                        val focusIntent = Intent(this@MainActivity, this@MainActivity.javaClass).apply {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT or Intent.FLAG_ACTIVITY_NO_ANIMATION)
                            putExtra(EXTRA_RESTORE_FOCUS, true)
                        }
                        val options = android.app.ActivityOptions.makeBasic().setLaunchDisplayId(android.view.Display.DEFAULT_DISPLAY)
                        runCatching { startActivity(focusIntent, options.toBundle()) }
                    }
                }

                var showDefaultHomePrompt by remember(prefs.hasPromptedDefaultHome) {
                    mutableStateOf(!prefs.hasPromptedDefaultHome && !isDefaultHomeLauncher())
                }
                var showAccessibilityPrompt by remember(prefs.hasPromptedAccessibility) {
                    mutableStateOf(
                        !prefs.hasPromptedAccessibility &&
                            !com.pocketlauncher.service.SecondaryHomeAccessibilityService.isEnabled(applicationContext)
                    )
                }

                LaunchedEffect(displayState.secondaryDisplayId, prefs.deviceType) {
                    val secId = displayState.secondaryDisplayId
                    if (secId != null && prefs.deviceType == com.pocketlauncher.data.DeviceType.DUAL_SCREEN_CONSOLE) {
                        val restorePrimaryFocus = hasWindowFocus() || tourRequested
                        HomeGridRepository.loadItems(applicationContext, "secondary")
                        val launched = dualDisplayManager.launchSecondaryActivity(secId)
                        if (restorePrimaryFocus && launched) {
                            val intent = Intent(this@MainActivity, this@MainActivity.javaClass).apply {
                                addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT or Intent.FLAG_ACTIVITY_NO_ANIMATION)
                                putExtra(EXTRA_RESTORE_FOCUS, true)
                            }
                            val options = android.app.ActivityOptions.makeBasic().setLaunchDisplayId(android.view.Display.DEFAULT_DISPLAY)
                            startActivity(intent, options.toBundle())
                        }
                    }
                }

                val isSecondaryActive = false
                val activeScreenKey = SCREEN_KEY
                val activeScreenSettings = prefs.forScreen(false)
                val currentGridConfig = GridConfig(
                    activeScreenSettings.gridColumns,
                    activeScreenSettings.gridRows
                )

                LaunchedEffect(activeScreenSettings.immersiveMode, tourRequested) {
                    val controller = WindowCompat.getInsetsController(window, window.decorView)
                    controller.systemBarsBehavior =
                        WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                    if (activeScreenSettings.immersiveMode && !tourRequested) {
                        controller.hide(WindowInsetsCompat.Type.systemBars())
                    } else {
                        controller.show(WindowInsetsCompat.Type.systemBars())
                    }
                }

                val inlineModalScrimCount = remember { mutableIntStateOf(0) }
                androidx.compose.runtime.CompositionLocalProvider(
                    com.pocketlauncher.ui.components.LocalInlineModalScrimCounter provides inlineModalScrimCount
                ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    if (activeScreenSettings.wallpaperDim > 0.005f) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    androidx.compose.ui.graphics.Color.Black.copy(
                                        alpha = activeScreenSettings.wallpaperDim.coerceIn(0f, 0.7f)
                                    )
                                )
                        )
                    }
                    if (prefs.isPocketHubVisibleOnScreen(isSecondaryScreen = false, hasHardwareDualScreen = displayState.hasSecondaryDisplay)) {
                        com.pocketlauncher.ui.games.GameHubWindowBackdrop(
                            prefs = prefs,
                            screenKey = SCREEN_KEY,
                            drawerTransparency = activeScreenSettings.drawerTransparency
                        )
                    }
                    com.pocketlauncher.ui.components.InlineModalInsetScrim(
                        activeCount = inlineModalScrimCount.intValue,
                        immersiveMode = activeScreenSettings.immersiveMode && !tourRequested
                    )
                Box(
                    modifier = if (activeScreenSettings.immersiveMode && !tourRequested) {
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
                        homeItems = itemsByScreen[activeScreenKey] ?: emptyList(),
                        dockItems = dockByScreen[activeScreenKey] ?: emptyMap(),
                        pageCount = pageCountByScreen[activeScreenKey] ?: 1,
                        prefs = prefs,
                        displayState = displayState,
                        widgetHostManager = widgetHostManager,
                        isSecondaryScreen = isSecondaryActive,
                        isPreviewMode = isSecondaryActive,
                        suppressGamepadHints = tourRequested,
                        modifier = Modifier.graphicsLayer { alpha = if (tourRequested) 0f else 1f },
                        homePressTick = homePressTick,
                        homePressFromBackground = homePressFromBackground,
                        externalOpenPanel = externalOpenPanel,
                        onExternalOpenPanelConsumed = { externalOpenPanel = null },
                        onOpenOppositePanel = { panel ->
                            val secId = displayState.secondaryDisplayId
                            if (secId != null && isDualScreenActive) {
                                val panelIntent = Intent(this@MainActivity, SecondaryActivity::class.java).apply {
                                    action = Intent.ACTION_MAIN
                                    addCategory(Intent.CATEGORY_SECONDARY_HOME)
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                                    putExtra(EXTRA_OPEN_PANEL, panel)
                                }
                                val opts = android.app.ActivityOptions.makeBasic().setLaunchDisplayId(secId).toBundle()
                                runCatching { startActivity(panelIntent, opts) }
                            }
                        },
                        gamepadDispatcher = gamepadDispatcher,
                        onLaunchOnDisplay = { app, displayId ->
                            val effectiveDisplayId = displayId ?: when (prefs.preferredScreenByPackage[app.packageName]) {
                                "primary" -> android.view.Display.DEFAULT_DISPLAY
                                "secondary" -> displayState.secondaryDisplayId
                                else -> null
                            }
                            AppRepository.launchApp(this@MainActivity, app, effectiveDisplayId)
                        },
                        onAddAppPair = { topApp, bottomApp, pairLabel, page, col, row ->
                            val added = HomeGridRepository.addAppPairAt(
                                context = applicationContext,
                                screenKey = activeScreenKey,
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
                                    this@MainActivity,
                                    getString(R.string.error_no_space_here),
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        },
                        onLaunchAppPair = { topApp, bottomApp ->
                            val secId = displayState.secondaryDisplayId
                            AppRepository.launchApp(this@MainActivity, topApp, android.view.Display.DEFAULT_DISPLAY)
                            if (secId != null && isDualScreenActive) {
                                AppRepository.launchApp(this@MainActivity, bottomApp, secId)
                            } else {
                                AppRepository.launchApp(this@MainActivity, bottomApp, null)
                            }
                        },
                        onCreateShortcut = { app, preferredPage ->
                            val added = HomeGridRepository.addShortcut(
                                applicationContext,
                                activeScreenKey,
                                app,
                                preferredPage,
                                currentGridConfig
                            )
                            if (!added) {
                                Toast.makeText(
                                    this@MainActivity,
                                    getString(R.string.error_no_more_space),
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        },
                        onDropAppAt = { app, page, col, row ->
                            val added = HomeGridRepository.addShortcutAt(
                                applicationContext,
                                activeScreenKey,
                                app,
                                page,
                                col,
                                row,
                                currentGridConfig
                            )
                            if (!added) {
                                Toast.makeText(
                                    this@MainActivity,
                                    getString(R.string.error_no_space_here),
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                            added
                        },
                        onGroupIntoFolder = { itemIds ->
                            HomeGridRepository.groupItemsIntoFolder(
                                applicationContext,
                                activeScreenKey,
                                itemIds
                            )
                        },
                        onSelectWidgetAuto = { option, preferredPage ->
                            startAddWidgetFlow(
                                option = option,
                                screenKey = activeScreenKey,
                                autoMode = true,
                                page = preferredPage,
                                col = 0,
                                row = 0
                            )
                        },
                        onDropWidgetAt = { option, page, col, row ->
                            startAddWidgetFlow(
                                option = option,
                                screenKey = activeScreenKey,
                                autoMode = false,
                                page = page,
                                col = col,
                                row = row
                            )
                        },
                        onMoveWidgetWithDisplacement = { widgetId, newPage, newCol, newRow ->
                            val existing = (HomeGridRepository.itemsByScreen.value[activeScreenKey] ?: emptyList())
                                .firstOrNull { it.id == widgetId && it.isResizableTile }
                            if (existing != null) {
                                HomeGridRepository.placeOrMoveWidgetWithDisplacement(
                                    context = applicationContext,
                                    screenKey = activeScreenKey,
                                    widgetId = existing.id,
                                    appWidgetId = (existing as? HomeItem.Widget)?.appWidgetId ?: -1,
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
                                screenKey = activeScreenKey,
                                widgetId = widgetId,
                                newColSpan = newColSpan,
                                newRowSpan = newRowSpan,
                                config = currentGridConfig
                            )
                        },
                        onResizeWidgetBounds = { widgetId, newCol, newRow, newColSpan, newRowSpan ->
                            HomeGridRepository.resizeWidget(
                                context = applicationContext,
                                screenKey = activeScreenKey,
                                widgetId = widgetId,
                                newColSpan = newColSpan,
                                newRowSpan = newRowSpan,
                                config = currentGridConfig,
                                newCol = newCol,
                                newRow = newRow
                            )
                        },
                        onAddPage = {
                            HomeGridRepository.addPage(applicationContext, activeScreenKey)
                        },
                        onRemovePage = { pageIndex ->
                            HomeGridRepository.removePage(
                                applicationContext,
                                activeScreenKey,
                                pageIndex
                            ) { widgetId -> widgetHostManager.deleteWidgetId(widgetId) }
                        },
                        onMoveItem = { itemId, newPage, newCol, newRow ->
                            HomeGridRepository.moveItem(
                                applicationContext,
                                activeScreenKey,
                                itemId,
                                newPage,
                                newCol,
                                newRow,
                                currentGridConfig
                            )
                        },
                        onMoveItemToOppositeScreen = { itemId ->
                            val targetSettings = prefs.forScreen(true)
                            HomeGridRepository.moveItemToOppositeScreen(
                                context = applicationContext,
                                fromScreenKey = activeScreenKey,
                                toScreenKey = "secondary",
                                itemId = itemId,
                                toConfig = GridConfig(targetSettings.gridColumns, targetSettings.gridRows)
                            )
                        },
                        onMoveFolderItemToOppositeScreen = { folderId, itemIndex ->
                            val targetSettings = prefs.forScreen(true)
                            HomeGridRepository.moveExtractedFolderItemToOppositeScreen(
                                context = applicationContext,
                                fromScreenKey = activeScreenKey,
                                folderId = folderId,
                                itemIndex = itemIndex,
                                toScreenKey = "secondary",
                                toConfig = GridConfig(targetSettings.gridColumns, targetSettings.gridRows)
                            )
                        },
                        onCreateFolder = { targetId, draggedId ->
                            HomeGridRepository.createFolder(
                                applicationContext,
                                activeScreenKey,
                                targetId,
                                draggedId
                            )
                        },
                        onAddToFolder = { folderId, draggedId ->
                            HomeGridRepository.addToFolder(
                                applicationContext,
                                activeScreenKey,
                                folderId,
                                draggedId
                            )
                        },
                        onExtractFromFolder = { folderId, itemIndex, newPage, newCol, newRow ->
                            HomeGridRepository.extractFromFolder(
                                applicationContext,
                                activeScreenKey,
                                folderId,
                                itemIndex,
                                newPage,
                                newCol,
                                newRow,
                                currentGridConfig
                            )
                        },
                        onReorderFolderItem = { folderId, fromIndex, toIndex ->
                            HomeGridRepository.reorderFolderItem(
                                applicationContext,
                                activeScreenKey,
                                folderId,
                                fromIndex,
                                toIndex
                            )
                        },
                        onRenameFolder = { folderId, newTitle ->
                            HomeGridRepository.renameFolder(
                                applicationContext,
                                activeScreenKey,
                                folderId,
                                newTitle
                            )
                        },
                        onUpdateShortcutCustomization = { itemId, customLabel, customPack, customDrawable ->
                            HomeGridRepository.updateShortcutCustomization(
                                applicationContext,
                                activeScreenKey,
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
                            HomeGridRepository.removeItem(
                                applicationContext,
                                activeScreenKey,
                                item.id
                            )
                        },
                        onSetDockItem = { slot, app ->
                            HomeGridRepository.setDockItem(
                                applicationContext,
                                activeScreenKey,
                                slot,
                                app
                            )
                        },
                        onRemoveDockItem = { slot ->
                            HomeGridRepository.removeDockItem(
                                applicationContext,
                                activeScreenKey,
                                slot
                            )
                        },
                        onReorderDockItems = { fromSlot, toSlot, slotCount ->
                            HomeGridRepository.reorderDockItems(
                                applicationContext,
                                activeScreenKey,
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
                                    screenKey = SCREEN_KEY,
                                    newConfig = GridConfig(after.primary.gridColumns, after.primary.gridRows)
                                ) { widgetId -> widgetHostManager.deleteWidgetId(widgetId) }
                            }
                            if (before.secondary.gridColumns != after.secondary.gridColumns ||
                                before.secondary.gridRows != after.secondary.gridRows
                            ) {
                                val secondaryWidgetHost = WidgetHostManager.getOrCreate(applicationContext, 1025)
                                HomeGridRepository.reflowForGridConfig(
                                    context = applicationContext,
                                    screenKey = "secondary",
                                    newConfig = GridConfig(after.secondary.gridColumns, after.secondary.gridRows)
                                ) { widgetId -> secondaryWidgetHost.deleteWidgetId(widgetId) }
                            }
                        },
                        onHapticToggle = { enabled ->
                            LauncherSettings.setHapticEnabled(applicationContext, enabled)
                        },
                        onDynamicColorsToggle = { enabled ->
                            LauncherSettings.setDynamicColors(applicationContext, enabled)
                        },
                        onSecondaryActionClick = if (isDualScreenActive) {
                            { dualDisplayManager.launchSecondaryActivity() }
                        } else {
                            null
                        }
                    )

                    if (tourRequested && prefs.deviceType != com.pocketlauncher.data.DeviceType.PHONE) {
                        LaunchedEffect(Unit) {
                            tourPreferences.edit().putBoolean("welcome_tour_pending", false)
                                .putBoolean("welcome_tour_in_progress", true).apply()
                        }
                        com.pocketlauncher.ui.onboarding.WelcomeTour(
                            initialPage = tourPreferences.getInt("welcome_tour_page", 0),
                            onPageChanged = { tourPreferences.edit().putInt("welcome_tour_page", it).apply() },
                            prefs = prefs,
                            isDualScreen = isDualScreenActive,
                            isDefaultHome = ::isDefaultHomeLauncher,
                            onDefaultHome = ::chooseDefaultHomeFromTour,
                            onAccessibility = { runCatching { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) } },
                            onFinish = {
                                tourRequested = false
                                com.pocketlauncher.ui.onboarding.TourDisplayState.setDualTourVisible(false, this@MainActivity)
                                tourPreferences.edit().putBoolean("welcome_tour_pending", false)
                                    .putBoolean("welcome_tour_in_progress", false).remove("welcome_tour_page").apply()
                                com.pocketlauncher.SecondaryActivity.closeIfHomeNotSelected(applicationContext)
                                LauncherSettings.setHasPromptedDefaultHome(applicationContext, true)
                                LauncherSettings.setHasPromptedAccessibility(applicationContext, true)
                                showDefaultHomePrompt = false
                                showAccessibilityPrompt = false
                            }
                        )
                    } else if (showPocketHubUpdatePopup) {
                        com.pocketlauncher.ui.onboarding.PocketHubUpdateDialog(
                            pocketHubEnabled = prefs.gameHubEnabled,
                            showGamepadBadges = prefs.deviceType != com.pocketlauncher.data.DeviceType.PHONE,
                            onTogglePocketHub = { enabled ->
                                LauncherSettings.setGameHubEnabled(applicationContext, enabled)
                            },
                            onDismiss = {
                                showPocketHubUpdatePopup = false
                                tourPreferences.edit()
                                    .putBoolean(com.pocketlauncher.ui.onboarding.KEY_V10_POCKET_HUB_POPUP_SHOWN, true)
                                    .apply()
                            }
                        )
                    } else if (showDefaultHomePrompt) {
                        com.pocketlauncher.ui.components.CompactDialog(
                            onDismissRequest = {
                                showDefaultHomePrompt = false
                                LauncherSettings.setHasPromptedDefaultHome(applicationContext, true)
                            },
                            title = {
                                Text(
                                    text = stringResource(R.string.default_home_dialog_title),
                                    style = androidx.compose.material3.MaterialTheme.typography.titleLarge,
                                    color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface
                                )
                            },
                            content = {
                                Text(
                                    text = stringResource(
                                        if (isDualScreenActive) {
                                            R.string.default_home_dialog_message
                                        } else {
                                            R.string.default_home_dialog_message_single
                                        }
                                    ),
                                    style = androidx.compose.material3.MaterialTheme.typography.bodyMedium,
                                    color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            },
                            footer = {
                                com.pocketlauncher.ui.components.CompactDialogButton(
                                    onClick = {
                                        showDefaultHomePrompt = false
                                        LauncherSettings.setHasPromptedDefaultHome(applicationContext, true)
                                    }
                                ) {
                                    Text(stringResource(R.string.default_home_dialog_dismiss))
                                }
                                com.pocketlauncher.ui.components.CompactDialogButton(
                                    onClick = {
                                        showDefaultHomePrompt = false
                                        LauncherSettings.setHasPromptedDefaultHome(applicationContext, true)
                                        val roleManager = getSystemService(RoleManager::class.java)
                                        if (roleManager != null && roleManager.isRoleAvailable(RoleManager.ROLE_HOME)) {
                                            defaultHomeRoleLauncher.launch(
                                                roleManager.createRequestRoleIntent(RoleManager.ROLE_HOME)
                                            )
                                        } else {
                                            runCatching {
                                                startActivity(
                                                    Intent(Settings.ACTION_HOME_SETTINGS).apply {
                                                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                                    }
                                                )
                                            }
                                        }
                                    }
                                ) {
                                    Text(stringResource(R.string.default_home_dialog_confirm))
                                }
                            }
                        )
                    } else if (showAccessibilityPrompt) {
                        com.pocketlauncher.ui.components.CompactDialog(
                            onDismissRequest = {
                                showAccessibilityPrompt = false
                                LauncherSettings.setHasPromptedAccessibility(applicationContext, true)
                            },
                            title = {
                                Text(
                                    text = stringResource(R.string.accessibility_dialog_title),
                                    style = androidx.compose.material3.MaterialTheme.typography.titleLarge,
                                    color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface
                                )
                            },
                            content = {
                                Text(
                                    text = stringResource(if (isDualScreenActive) R.string.accessibility_dialog_message else R.string.accessibility_dialog_message_single),
                                    style = androidx.compose.material3.MaterialTheme.typography.bodyMedium,
                                    color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            },
                            footer = {
                                com.pocketlauncher.ui.components.CompactDialogButton(
                                    onClick = {
                                        showAccessibilityPrompt = false
                                        LauncherSettings.setHasPromptedAccessibility(applicationContext, true)
                                    }
                                ) {
                                    Text(stringResource(R.string.action_not_now))
                                }
                                com.pocketlauncher.ui.components.CompactDialogButton(
                                    onClick = {
                                        showAccessibilityPrompt = false
                                        LauncherSettings.setHasPromptedAccessibility(applicationContext, true)
                                        runCatching {
                                            startActivity(
                                                Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
                                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                                }
                                            )
                                        }
                                    }
                                ) {
                                    Text(stringResource(R.string.accessibility_dialog_confirm))
                                }
                            }
                        )
                    }
                }
                }
                }
            }
        }
        ensureFullBleedDecorContentRoot(window)
    }

    private fun initializeDefaultHome() {
        val settings = getSharedPreferences("pocket_launcher_settings", MODE_PRIVATE)
        if (!settings.getBoolean("default_home_pending", false)) return
        // The marker is consumed before launching any system permission UI.
        settings.edit().putBoolean("default_home_pending", false).apply()
        val current = HomeGridRepository.itemsByScreen.value[SCREEN_KEY].orEmpty()
        if (current.isNotEmpty()) return
        val screen = LauncherSettings.prefs.value.primary
        val config = GridConfig(screen.gridColumns, screen.gridRows)
        val apps = AppRepository.apps.value
        var column = config.columns - 1
        listOf(com.pocketlauncher.data.AppCategory.GAMES, com.pocketlauncher.data.AppCategory.EMULATORS).forEach { category ->
            if (apps.any { it.category == category } && column >= 0) {
                HomeGridRepository.addSmartFolder(applicationContext, SCREEN_KEY, category, 0, column--, config.rows - 1, config)
            }
        }
        // Prefer the device's default clock app; never bind an unrelated widget.
        val clockIntent = Intent(android.provider.AlarmClock.ACTION_SHOW_ALARMS)
        val clockPackage = packageManager.resolveActivity(clockIntent, 0)?.activityInfo?.packageName
        val providers = widgetHostManager.appWidgetManager.installedProviders
        val clock = providers.filter { provider ->
            provider.provider.packageName == clockPackage || provider.provider.packageName.contains("clock", ignoreCase = true)
        }.sortedWith(compareBy<android.appwidget.AppWidgetProviderInfo> { it.provider.packageName != clockPackage }
            .thenBy { !it.provider.className.contains("digital", ignoreCase = true) }
            .thenBy { it.configure != null }).firstOrNull()
        if (clock != null) {
            startAddWidgetFlow(WidgetOption(clock, clock.loadLabel(packageManager), 2, 2, null), SCREEN_KEY, false, 0, 0, 0)
        }
    }

    private fun startAddWidgetFlow(
        option: WidgetOption,
        screenKey: String,
        autoMode: Boolean,
        page: Int,
        col: Int,
        row: Int
    ) = widgetBindDelegate.startAddWidget(option, screenKey, autoMode, page, col, row)

    @Deprecated("Required for AppWidgetHost configuration flow")
    @Suppress("DEPRECATION")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        widgetBindDelegate.handleConfigureResult(requestCode, resultCode, data)
    }

    override fun dispatchKeyEvent(event: android.view.KeyEvent): Boolean {
        if (tourRequested && com.pocketlauncher.ui.onboarding.TourDisplayState.onControllerKey?.invoke(event) == true) return true
        if (gamepadDispatcher.rawKeyHandler?.invoke(event) == true) {
            if (event.action == android.view.KeyEvent.ACTION_UP) {
                gamepadInputHandler.releaseIfStuck(event.keyCode)
            }
            gamepadDispatcher.usingGamepad = true
            return true
        }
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

    private fun excludeTaskFromRecents() {
        runCatching {
            val am = getSystemService(ActivityManager::class.java)
            am?.appTasks?.firstOrNull { it.taskInfo.taskId == taskId }
                ?.setExcludeFromRecents(isDefaultHomeLauncher())
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        AppRepository.cancelPendingLaunchRetry(display?.displayId)
        setIntent(intent)
        excludeTaskFromRecents()
        if (intent.getBooleanExtra("open_welcome_tour", false)) {
            getSharedPreferences("pocket_launcher_settings", MODE_PRIVATE).edit().remove("welcome_tour_page").apply()
            tourRequested = true
            intent.removeExtra("open_welcome_tour")
        }
        val panel = intent.getStringExtra(EXTRA_OPEN_PANEL)
        if (panel != null) {
            externalOpenPanel = panel
        } else if (intent.getBooleanExtra("pocket_hub_focus_only", false)) {
            // Focus transfer from Pocket Hub Y-swap; do not trigger homePressTick
        } else if (!intent.getBooleanExtra(EXTRA_RESTORE_FOCUS, false)) {
            homePressFromBackground = !isActivityStarted || returningFromStop
            returningFromStop = false
            homePressTick++
        }
        dualDisplayManager.refresh()
        if (!intent.getBooleanExtra(EXTRA_RESTORE_FOCUS, false)) ensureSecondaryWhenDefault()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putBoolean("welcome_tour_open", tourRequested)
        super.onSaveInstanceState(outState)
    }

    override fun onRestart() {
        super.onRestart()
        returningFromStop = true
    }

    override fun onStart() {
        super.onStart()
        isActivityStarted = true
        com.pocketlauncher.data.games.GameLibraryRepository.setScreenResumed(SCREEN_KEY, true)
        com.pocketlauncher.display.LauncherPresence.onPrimaryStarted(this)
        display?.displayId?.let { AppRepository.registerDisplayActivity(it, this) }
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
        isPrimaryInForeground = true
        returningFromStop = false
        ensureSecondaryWhenDefault()
        excludeTaskFromRecents()
        if (::widgetHostManager.isInitialized) {
            widgetHostManager.onActivityResumed()
        }
        com.pocketlauncher.data.games.GameLibraryRepository.onLauncherResumed(applicationContext)
        lifecycleScope.launch {
            AppRepository.loadAppsIfNeeded(applicationContext, forceRefresh = false)
        }
    }

    override fun onPause() {
        isPrimaryInForeground = false
        super.onPause()
        AppRepository.cancelPendingLaunchRetry(display?.displayId)
    }

    override fun onStop() {
        isPrimaryInForeground = false
        isActivityStarted = false
        returningFromStop = false
        com.pocketlauncher.data.games.GameLibraryRepository.setScreenResumed(SCREEN_KEY, false)
        super.onStop()
        com.pocketlauncher.display.LauncherPresence.onPrimaryStopped(this)
        SecondaryActivity.closeIfHomeNotSelected(applicationContext)
        gamepadInputHandler.cancelPending()
        dualDisplayManager.stopListening()
        widgetHostManager.onActivityStopped(this)
        if (this is ManualLauncherActivity && isDefaultHomeLauncher() && !isChangingConfigurations) finishAndRemoveTask()
    }

    override fun onDestroy() {
        if (!isChangingConfigurations) com.pocketlauncher.display.LauncherPresence.endChoosingHome(this)
        // The Home role transition may replace the manual activity with a Home
        // activity. Keep the shared tour visible until it is explicitly finished
        // or the new activity updates it, rather than clearing it mid-handoff.
        if (!tourRequested && !com.pocketlauncher.display.LauncherPresence.choosingHomeForTour) {
            com.pocketlauncher.ui.onboarding.TourDisplayState.setDualTourVisible(false, this@MainActivity)
        }
        AppRepository.unregisterDisplayActivity(this)
        if (isPackageReceiverRegistered) {
            runCatching { unregisterReceiver(packageReceiver) }
            isPackageReceiverRegistered = false
        }
        super.onDestroy()
    }

    companion object {
        @Volatile
        var isPrimaryInForeground: Boolean = false
            private set

        fun resolveSpotlightTargetScreen(isDualScreen: Boolean, currentScreenKey: String): String =
            if (isDualScreen && isPrimaryInForeground) "primary" else currentScreenKey

        private const val SCREEN_KEY = "primary"
        private const val WIDGET_HOST_ID = 1024
        private const val REQUEST_CONFIGURE_WIDGET = 9001
        const val EXTRA_OPEN_PANEL = "pocket_open_panel"
        private const val EXTRA_RESTORE_FOCUS = "pocket_restore_focus"
    }
}

/**
 * Ensures the activity's `android:id/content` container spans the entire window edge-to-edge.
 * Android's `screen_simple.xml` inflates a root `LinearLayout` with `android:fitsSystemWindows="true"`,
 * which on Android 15+ devices with translucent wallpaper Home themes (e.g. Odin 3) can still apply
 * top/bottom system bar padding to `mContentRoot`, clipping full-bleed Compose backdrops (wallpaper dim,
 * PocketHub hero) and leaving dead strips at the top and bottom of the screen.
 */
internal fun ensureFullBleedDecorContentRoot(window: android.view.Window) {
    WindowCompat.setDecorFitsSystemWindows(window, false)
    val decor = window.decorView as? android.view.ViewGroup ?: return
    val contentView = decor.findViewById<android.view.View>(android.R.id.content)
    val contentRoot = (contentView?.parent as? android.view.View) ?: decor.getChildAt(0)
    listOfNotNull(contentRoot, contentView).distinct().forEach { view ->
        view.fitsSystemWindows = false
        if (view.paddingLeft != 0 || view.paddingTop != 0 || view.paddingRight != 0 || view.paddingBottom != 0) {
            view.setPadding(0, 0, 0, 0)
        }
    }
    if (contentRoot != null) {
        androidx.core.view.ViewCompat.setOnApplyWindowInsetsListener(contentRoot) { v, insets ->
            if (v.paddingLeft != 0 || v.paddingTop != 0 || v.paddingRight != 0 || v.paddingBottom != 0) {
                v.setPadding(0, 0, 0, 0)
            }
            insets
        }
    }
    androidx.core.view.ViewCompat.requestApplyInsets(decor)
}
