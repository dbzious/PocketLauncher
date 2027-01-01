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

import androidx.compose.foundation.pager.PagerState
import kotlinx.coroutines.CoroutineScope

@Composable
internal fun PocketHubDualScreenSyncEffects(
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
internal fun LauncherHomeButtonEffect(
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
internal fun UniversalSearchHost(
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
        val preferredScreen = com.pocketlauncher.data.LauncherSettings.resolveGamePreferredScreen(
            prefs = prefs,
            gameId = game.id,
            systemId = game.systemId,
            isDualScreen = isDualScreenActive
        )
        val defaultDisplay = if (isDualScreenActive && secondaryGameDisplayId != null && preferredScreen == "secondary") {
            secondaryGameDisplayId
        } else {
            primaryGameDisplayId
        }
        val targetDisplayId = if (isDualScreenActive && secondaryGameDisplayId != null && onBottom) {
            if (defaultDisplay == primaryGameDisplayId) secondaryGameDisplayId else primaryGameDisplayId
        } else {
            defaultDisplay
        }
        val preferredPkg = prefs.gameHubSystemEmulators[game.systemId]
        val raCore = prefs.gameHubRetroArchCores[game.systemId]
        val launchEntry = com.pocketlauncher.data.LauncherSettings.resolveDefaultDisc(game, prefs.gameHubDefaultDiscs)
            ?.let { d -> game.copy(romUri = d.romUri, fileName = d.fileName) }
            ?: game
        scope.launch {
            val result = com.pocketlauncher.data.games.EmulatorCatalog.launchGame(
                context = context,
                game = launchEntry,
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
internal fun PocketHubPagerPage(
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
                    GameHubSecondaryPreviewSlot(
                        prefs = prefs,
                        primaryDisplayId = primaryDisplayId,
                        onOpenAppDrawer = onOpenAppDrawer
                    )
                }
            }
        }
    }
}

@Composable
internal fun GameHubSecondaryPreviewSlot(
    prefs: LauncherPrefs,
    primaryDisplayId: Int,
    onOpenAppDrawer: () -> Unit
) {
    val selectedGameHubEntry by com.pocketlauncher.data.games.GameLibraryRepository.selectedGame.collectAsState()
    com.pocketlauncher.ui.games.GameHubSecondaryPreview(
        game = selectedGameHubEntry,
        prefs = prefs,
        primaryDisplayId = primaryDisplayId,
        enableSwipeUpDrawer = false,
        onOpenAppDrawer = onOpenAppDrawer
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun LauncherWindowBlurEffect(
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
