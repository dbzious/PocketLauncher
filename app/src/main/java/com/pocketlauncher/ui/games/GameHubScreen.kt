package com.pocketlauncher.ui.games

import android.view.HapticFeedbackConstants
import android.view.KeyEvent
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.pocketlauncher.R
import com.pocketlauncher.data.LauncherPrefs
import com.pocketlauncher.data.LauncherSettings
import com.pocketlauncher.data.games.EmulatorCatalog
import com.pocketlauncher.data.games.GameEntry
import com.pocketlauncher.data.games.GameHubViewMode
import com.pocketlauncher.data.games.GameLibraryRepository
import com.pocketlauncher.data.games.GameLibraryUtils
import com.pocketlauncher.data.games.GameScraper
import com.pocketlauncher.data.games.GameSystem
import com.pocketlauncher.input.GamepadAction
import com.pocketlauncher.input.GamepadButton
import com.pocketlauncher.input.GamepadDispatcher
import com.pocketlauncher.input.GamepadHint
import com.pocketlauncher.service.SecondaryHomeAccessibilityService
import com.pocketlauncher.ui.theme.LocalAnimationsEnabled
import kotlinx.coroutines.launch
import java.util.Locale

private enum class GameHubStep {
    SYSTEMS,
    GAMES
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun GameHubScreen(
    prefs: LauncherPrefs,
    screenKey: String,
    isDualScreenActive: Boolean,
    isHardwareDualScreen: Boolean = isDualScreenActive,
    primaryDisplayId: Int,
    secondaryDisplayId: Int?,
    gamepadHintBottomInset: Dp = 0.dp,
    gamepadDispatcher: GamepadDispatcher? = null,
    isActivePage: Boolean = true,
    onRequestFocusOppositeDisplay: () -> Unit = {},
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val hardwareDual = isHardwareDualScreen ||
        (secondaryDisplayId != null && prefs.deviceType == com.pocketlauncher.data.DeviceType.DUAL_SCREEN_CONSOLE)
    val isDualScreenActive = hardwareDual && prefs.gameHubDisplayMode == "BOTH"
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val libraryState by GameLibraryRepository.state.collectAsState()
    val customCollections by GameLibraryRepository.customCollections.collectAsState()
    val smartCollections by GameLibraryRepository.smartCollections.collectAsState()
    val backlogMap by com.pocketlauncher.data.games.ActivityLogRepository.backlogStatusByGameId.collectAsState()
    val firstSeenMap by com.pocketlauncher.data.games.ActivityLogRepository.firstSeenMsByGameId.collectAsState()
    val hubOverlayRequest by GameLibraryRepository.hubOverlayRequest.collectAsState()
    val hiddenGameIds by GameLibraryRepository.hiddenGameIds.collectAsState()
    val scrapeProgress by GameScraper.progress.collectAsState()
    val pendingScrapeReview by GameScraper.pendingReview.collectAsState()
    val raScanProgress by com.pocketlauncher.data.games.RetroAchievementsService.scanProgress.collectAsState()

    LaunchedEffect(Unit) {
        GameLibraryRepository.loadCacheIfNeeded(context)
        // Ensure virtual trackpad cursor is hidden inside Pocket Hub when trackpad is not visible
        SecondaryHomeAccessibilityService.setCursorVisible(false)
    }

    LaunchedEffect(prefs.gameHubMediaTreeUri, prefs.gameHubEsDeThemeName) {
        com.pocketlauncher.data.games.EsDeThemeLoader.refreshThemes(
            context,
            prefs.gameHubMediaTreeUri,
            prefs.gameHubEsDeThemeName
        )
    }

    DisposableEffect(screenKey, isActivePage) {
        onDispose {
            if (isActivePage) {
                GameLibraryRepository.setFocusedCollectionKey(null)
            }
        }
    }

    var currentStep by remember {
        val restored = GameLibraryRepository.preservedStepName?.let { name ->
            runCatching { GameHubStep.valueOf(name) }.getOrNull()
        }
        GameLibraryRepository.preservedStepName = null
        mutableStateOf(restored ?: GameHubStep.SYSTEMS)
    }
    var systemGridColumns by remember { mutableIntStateOf(3) }
    var gameGridColumns by remember { mutableIntStateOf(3) }
    var focusedSystemHeaderAction by remember { mutableStateOf<SystemHeaderAction?>(null) }
    var focusedGamesHeaderAction by remember { mutableStateOf<GamesHeaderAction?>(null) }
    var reorderingSystemKey by remember { mutableStateOf<String?>(null) }
    var gameFilter by remember { mutableStateOf(GameHubFilterState()) }
    var showFilterDialog by remember { mutableStateOf(false) }
    var alphaJumpLetter by remember { mutableStateOf<Char?>(null) }
    var alphaJumpTick by remember { mutableIntStateOf(0) }
    val searchOverlayOpen by GameLibraryRepository.searchOverlayOpen.collectAsState()
    var optionsGameId by remember { mutableStateOf<String?>(null) }
    var singleScreenInfoGame by remember { mutableStateOf<GameEntry?>(null) }
    var manualViewerGame by remember { mutableStateOf<GameEntry?>(null) }
    var achievementsDialogGame by remember { mutableStateOf<GameEntry?>(null) }
    var contextMenuTarget by remember { mutableStateOf<Pair<GameHubCollection, androidx.compose.ui.unit.IntRect?>?>(null) }
    var editingSmartCollection by remember { mutableStateOf<com.pocketlauncher.data.games.SmartGameCollection?>(null) }
    val collectionBoundsMap = remember { mutableMapOf<String, androidx.compose.ui.unit.IntRect>() }
    var showHubSettings by remember { mutableStateOf(false) }
    var showActivityLog by remember { mutableStateOf(false) }
    var showSurpriseMe by remember { mutableStateOf(false) }
    var initialSettingsSection by remember { mutableStateOf<PocketHubSettingsSection?>(null) }

    LaunchedEffect(hubOverlayRequest, screenKey) {
        val req = hubOverlayRequest ?: return@LaunchedEffect
        if (req.screenKey != screenKey) return@LaunchedEffect
        when (req.overlay) {
            GameLibraryRepository.HubQuickOverlay.ACTIVITY_LOG -> {
                showHubSettings = false
                showSurpriseMe = false
                showActivityLog = true
            }
            GameLibraryRepository.HubQuickOverlay.SURPRISE_ME -> {
                showHubSettings = false
                showActivityLog = false
                showSurpriseMe = true
            }
            GameLibraryRepository.HubQuickOverlay.UNIVERSAL_SEARCH -> {
                GameLibraryRepository.setSearchOverlayOpen(true, targetScreenKey = screenKey)
            }
        }
        GameLibraryRepository.consumeOverlayRequest(req.seq)
    }
    var settingsActionHandler by remember { mutableStateOf<((GamepadAction) -> Boolean)?>(null) }
    var showTour by remember { mutableStateOf(false) }
    LaunchedEffect(isActivePage, prefs.gameHubTourCompleted) {
        if (isActivePage && !prefs.gameHubTourCompleted) {
            showTour = true
        }
    }

    val systemViewMode = GameHubViewMode.fromName(prefs.gameHubSystemViewMode)
    val gamesViewMode = GameHubViewMode.fromName(prefs.gameHubGamesViewMode)

    val visibleGames = remember(libraryState.games, hiddenGameIds, prefs.gameHubShowAndroidGames) {
        libraryState.games.filter { g ->
            g.id !in hiddenGameIds && (prefs.gameHubShowAndroidGames || g.systemId != GameSystem.ANDROID.id)
        }
    }
    val recentGameIds = remember(visibleGames) {
        GameHubNavigation.recentGameIds(visibleGames)
    }

    val collections = remember(
        visibleGames,
        customCollections,
        smartCollections,
        prefs.gameHubShowEmptySystems,
        prefs.gameHubShowAndroidGames,
        prefs.gameHubShowAllGames,
        prefs.gameHubShowFavorites,
        prefs.gameHubShowRecents,
        prefs.gameHubHiddenSystems,
        prefs.gameHubCustomSystemOrder
    ) {
        val counts = visibleGames.groupingBy { it.systemId }.eachCount()
        val defaultOrdered = buildList {
            if (prefs.gameHubShowAllGames) add(GameHubCollection.All)
            if (prefs.gameHubShowFavorites) add(GameHubCollection.Favorites)
            if (prefs.gameHubShowRecents) add(GameHubCollection.Recents)
            customCollections.forEach { add(GameHubCollection.Custom(it)) }
            smartCollections.forEach { add(GameHubCollection.Smart(it)) }
            GameSystem.entries
                .sortedWith(GameSystem.FAMILY_ALPHA_COMPARATOR)
                .forEach { sys ->
                    if (sys == GameSystem.ANDROID && !prefs.gameHubShowAndroidGames) return@forEach
                    if (prefs.gameHubShowEmptySystems || (counts[sys.id] ?: 0) > 0) {
                        add(GameHubCollection.System(sys))
                    }
                }
        }.filter { it is GameHubCollection.All || it.key !in prefs.gameHubHiddenSystems }

        val customOrder = prefs.gameHubCustomSystemOrder
        if (customOrder.isEmpty()) {
            defaultOrdered
        } else {
            val rank = customOrder.withIndex().associate { (i, key) -> key to i }
            defaultOrdered.sortedWith(
                compareBy<GameHubCollection> { rank[it.key] ?: Int.MAX_VALUE }
            )
        }
    }

    var activeCollectionIndex by remember {
        val savedKey = GameLibraryRepository.preservedCollectionKey
        val idx = if (savedKey != null) collections.indexOfFirst { it.key == savedKey } else -1
        if (idx >= 0) GameLibraryRepository.preservedCollectionKey = null
        mutableIntStateOf(idx.coerceAtLeast(0))
    }
    val safeCollectionIndex = activeCollectionIndex.coerceIn(0, (collections.lastIndex).coerceAtLeast(0))
    LaunchedEffect(safeCollectionIndex) {
        if (safeCollectionIndex != activeCollectionIndex) {
            activeCollectionIndex = safeCollectionIndex
        }
    }
    LaunchedEffect(collections) {
        val savedKey = GameLibraryRepository.preservedCollectionKey
        if (savedKey != null) {
            val idx = collections.indexOfFirst { it.key == savedKey }
            if (idx >= 0) {
                activeCollectionIndex = idx
                GameLibraryRepository.preservedCollectionKey = null
            }
        }
    }
    val activeCollection = collections.getOrElse(safeCollectionIndex) { GameHubCollection.All }

    val raSummaries by com.pocketlauncher.data.games.RetroAchievementsService.summariesByGameId.collectAsState()
    LaunchedEffect(Unit) {
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            com.pocketlauncher.data.games.RetroAchievementsService.loadCachesIfNeeded(context)
        }
    }
    val completedGameIds = remember(raSummaries, visibleGames) {
        visibleGames.asSequence()
            .filter { it.isBeaten(raSummaries[it.id]) }
            .map { it.id }
            .toSet()
    }
    val collectionGames = remember(visibleGames, activeCollection, raSummaries, backlogMap, firstSeenMap) {
        gamesForCollection(activeCollection, visibleGames)
    }
    val availableGenres = remember(collectionGames) {
        GameHubNavigation.availableGenres(collectionGames)
    }
    val filteredGames = remember(collectionGames, activeCollection, prefs.gameHubFavoritesFirst, gameFilter, recentGameIds, completedGameIds) {
        val matched = GameHubNavigation.filterGames(
            games = collectionGames,
            filter = gameFilter,
            recentGameIds = recentGameIds,
            completedGameIds = completedGameIds
        )
        if (activeCollection is GameHubCollection.Recents) {
            matched
        } else {
            GameLibraryUtils.sortGamesAlphabetically(matched, favoritesFirst = prefs.gameHubFavoritesFirst)
        }
    }

    val savedGameIndexByCollection = remember { mutableMapOf<String, Int>() }
    val savedListScrollByCollection = remember { mutableMapOf<String, Pair<Int, Int>>() }

    var focusedGameIndex by remember {
        val savedId = GameLibraryRepository.preservedGameId
        val idx = if (savedId != null && GameLibraryRepository.preservedCollectionKey == null) {
            filteredGames.indexOfFirst { it.id == savedId }
        } else -1
        if (idx >= 0) GameLibraryRepository.preservedGameId = null
        mutableIntStateOf(idx.coerceAtLeast(0))
    }

    LaunchedEffect(filteredGames, activeCollection.key) {
        val savedId = GameLibraryRepository.preservedGameId
        if (savedId != null && GameLibraryRepository.preservedCollectionKey == null) {
            val idx = filteredGames.indexOfFirst { it.id == savedId }
            if (idx >= 0) {
                focusedGameIndex = idx
                GameLibraryRepository.preservedGameId = null
            }
        }
    }

    val safeGameIndex = if (filteredGames.isEmpty()) 0 else focusedGameIndex.coerceIn(0, filteredGames.lastIndex)
    if (safeGameIndex != focusedGameIndex) {
        focusedGameIndex = safeGameIndex
    }
    LaunchedEffect(currentStep, activeCollection.key, safeGameIndex, filteredGames.size) {
        if (currentStep == GameHubStep.GAMES && filteredGames.isNotEmpty()) {
            savedGameIndexByCollection[activeCollection.key] = safeGameIndex
        }
    }

    // Keep secondary screen synced with focused system/collection (Step 1) and selected game (Step 2)
    LaunchedEffect(isActivePage, activeCollection.key) {
        if (isActivePage) {
            GameLibraryRepository.setFocusedCollectionKey(activeCollection.key)
        }
    }
    LaunchedEffect(isActivePage, currentStep, activeCollection.key, filteredGames, safeGameIndex) {
        if (isActivePage) {
            val currentGame = if (currentStep == GameHubStep.GAMES) filteredGames.getOrNull(safeGameIndex) else null
            GameLibraryRepository.setSelectedGame(currentGame)
            GameLibraryRepository.syncActiveHubState(
                stepName = currentStep.name,
                collectionKey = activeCollection.key,
                gameId = currentGame?.id
            )
        }
    }

    fun switchCollectionDelta(delta: Int) {
        if (collections.isEmpty()) return
        val next = (activeCollectionIndex + delta).coerceIn(0, collections.lastIndex)
        if (next != activeCollectionIndex) {
            if (currentStep == GameHubStep.GAMES && filteredGames.isNotEmpty()) {
                savedGameIndexByCollection[activeCollection.key] = safeGameIndex
            }
            activeCollectionIndex = next
            focusedGameIndex = savedGameIndexByCollection[collections[next].key] ?: 0
        }
    }

    val lastOppositeLaunchMsHolder = remember { longArrayOf(0L) }
    var discPickerTarget by remember { mutableStateOf<Pair<GameEntry, Boolean>?>(null) }
    val launchEntryDirect: (GameEntry, Boolean) -> Unit = { game, onOpposite ->
        val nowMs = android.os.SystemClock.uptimeMillis()
        if (!onOpposite && nowMs - lastOppositeLaunchMsHolder[0] < 1500L) {
            // Ignore stray ACTION_UP / fallback primary launch right after Hold-A opposite-screen launch
        } else {
            if (onOpposite) {
                lastOppositeLaunchMsHolder[0] = nowMs
            }
            // On dual-screen handhelds, games ALWAYS default to the top (primary) display,
            // even if PocketHub itself is configured to show only on the bottom screen.
            val defaultDisplayForMode = if (hardwareDual) {
                primaryDisplayId
            } else if (screenKey == "secondary" && secondaryDisplayId != null) {
                secondaryDisplayId
            } else {
                primaryDisplayId
            }
            val targetDisplayId = if (hardwareDual && secondaryDisplayId != null && onOpposite) {
                secondaryDisplayId
            } else {
                defaultDisplayForMode
            }
            val preferredPkg = prefs.gameHubSystemEmulators[game.systemId]
            val raCore = prefs.gameHubRetroArchCores[game.systemId]
            scope.launch {
                kotlinx.coroutines.yield()
                val result = EmulatorCatalog.launchGame(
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
                } else {
                    if (hardwareDual && targetDisplayId == primaryDisplayId) {
                        GameLibraryRepository.onGameLaunchedOnTop(game, prefs.gameHubAutoDimBottomOnLaunch)
                    }
                    if (prefs.hapticEnabled) {
                        view.performHapticFeedback(HapticFeedbackConstants.CONFIRM)
                    }
                }
            }
        }
    }
    val launchGame: (GameEntry, Boolean) -> Unit = { game, onOpposite ->
        if (game.isMultiDisc) discPickerTarget = game to onOpposite
        else launchEntryDirect(game, onOpposite)
    }

    val modalGamepadStack = remember { HubModalGamepadStack() }

    DisposableEffect(screenKey, showHubSettings) {
        GameLibraryRepository.setHubSettingsOpen(screenKey, showHubSettings)
        onDispose {
            GameLibraryRepository.setHubSettingsOpen(screenKey, false)
        }
    }

    BackHandler(
        enabled = isActivePage && (
            modalGamepadStack.hasActiveModal ||
                showTour ||
                showHubSettings ||
                optionsGameId != null ||
                reorderingSystemKey != null ||
                currentStep == GameHubStep.GAMES
            )
    ) {
        when {
            modalGamepadStack.hasActiveModal -> modalGamepadStack.dispatch(GamepadAction.BACK)
            showTour -> {
                showTour = false
                LauncherSettings.setGameHubTourCompleted(context, true)
            }
            showHubSettings -> showHubSettings = false
            optionsGameId != null -> optionsGameId = null
            reorderingSystemKey != null -> reorderingSystemKey = null
            currentStep == GameHubStep.SYSTEMS && focusedSystemHeaderAction != null -> focusedSystemHeaderAction = null
            currentStep == GameHubStep.GAMES && focusedGamesHeaderAction != null -> focusedGamesHeaderAction = null
            currentStep == GameHubStep.GAMES && gameFilter.isActive -> {
                gameFilter = GameHubFilterState()
                focusedGameIndex = 0
            }
            currentStep == GameHubStep.GAMES -> currentStep = GameHubStep.SYSTEMS
        }
    }

    fun adjustGridDensity(delta: Int) {
        val levels = listOf("COMPACT", "COMFORTABLE", "LARGE")
        val isGames = currentStep == GameHubStep.GAMES
        val curValue = if (isGames) prefs.gameHubGamesDensity else prefs.gameHubDensity
        val cur = levels.indexOf(curValue).let { if (it >= 0) it else 1 }
        val next = (cur + delta).coerceIn(0, levels.lastIndex)
        if (next != cur) {
            if (isGames) LauncherSettings.setGameHubGamesDensity(context, levels[next])
            else LauncherSettings.setGameHubDensity(context, levels[next])
            if (prefs.hapticEnabled) {
                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
            }
        }
    }

    fun jumpToListEdge(toEnd: Boolean) {
        if (currentStep == GameHubStep.SYSTEMS) {
            if (collections.isNotEmpty()) {
                val target = GameHubNavigation.jumpToEdgeIndex(collections.size, toEnd)
                if (target != activeCollectionIndex) {
                    activeCollectionIndex = target
                    focusedGameIndex = 0
                    if (prefs.hapticEnabled) {
                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    }
                }
            }
        } else {
            if (filteredGames.isNotEmpty()) {
                val target = GameHubNavigation.jumpToEdgeIndex(filteredGames.size, toEnd)
                if (target != focusedGameIndex) {
                    focusedGameIndex = target
                    if (prefs.hapticEnabled) {
                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    }
                }
            }
        }
    }

    val startHoldJobHolder = remember { arrayOf<kotlinx.coroutines.Job?>(null) }
    val startHoldTriggeredHolder = remember { booleanArrayOf(false) }
    val aHoldJobHolder = remember { arrayOf<kotlinx.coroutines.Job?>(null) }
    val aHoldTriggeredHolder = remember { booleanArrayOf(false) }
    val xDownInHubHolder = remember { booleanArrayOf(false) }
    val yDownInHubHolder = remember { booleanArrayOf(false) }
    val aDownInHubHolder = remember { booleanArrayOf(false) }
    val selectDownInHubHolder = remember { booleanArrayOf(false) }

    fun reorderFocusedSystem(targetIdx: Int) {
        if (collections.size < 2) return
        val fromIdx = safeCollectionIndex
        val clampedTarget = targetIdx.coerceIn(0, collections.lastIndex)
        if (fromIdx == clampedTarget) return
        val reordered = GameHubNavigation.reorderByInsertion(collections, fromIdx, clampedTarget)
        LauncherSettings.setGameHubCustomSystemOrder(context, reordered.map { it.key })
        activeCollectionIndex = clampedTarget
        focusedGameIndex = 0
        if (prefs.hapticEnabled) {
            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            startHoldJobHolder[0]?.cancel()
            startHoldJobHolder[0] = null
            aHoldJobHolder[0]?.cancel()
            aHoldJobHolder[0] = null
        }
    }

    fun triggerDualSwap() {
        val target = if (screenKey == "secondary") "primary" else "secondary"
        if (GameLibraryRepository.requestSwapToOpposite(
                currentScreenKey = screenKey,
                stepName = currentStep.name,
                collectionKey = activeCollection.key,
                gameId = filteredGames.getOrNull(safeGameIndex)?.id
            )
        ) {
            LauncherSettings.setGameHubPreferredHostScreen(context, target)
            if (prefs.hapticEnabled) {
                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
            }
        }
    }

    SideEffect {
        if (isActivePage && gamepadDispatcher != null) {
            gamepadDispatcher.rawKeyHandler = { event ->
                if (showTour) {
                    com.pocketlauncher.ui.onboarding.TourDisplayState.onControllerKey?.invoke(event) ?: false
                } else {
                val modalOpen = modalGamepadStack.hasActiveModal || showTour || showHubSettings || optionsGameId != null || contextMenuTarget != null || searchOverlayOpen
                val canHandleStart = !showTour && !showHubSettings && optionsGameId == null && contextMenuTarget == null && !searchOverlayOpen && !modalGamepadStack.hasActiveModal
                val canHandleGameHoldA = hardwareDual && !showTour && !showHubSettings && optionsGameId == null && contextMenuTarget == null && !searchOverlayOpen &&
                    !modalGamepadStack.hasActiveModal && currentStep == GameHubStep.GAMES && focusedGamesHeaderAction == null && filteredGames.isNotEmpty()
                when {
                    (isDualScreenActive || !modalOpen) && event.keyCode == KeyEvent.KEYCODE_BUTTON_Y -> {
                        when (event.action) {
                            KeyEvent.ACTION_DOWN -> {
                                if (event.repeatCount == 0) {
                                    yDownInHubHolder[0] = true
                                    if (isDualScreenActive) {
                                        triggerDualSwap()
                                    } else {
                                        LauncherSettings.setGameHubShowSingleScreenHero(context, !prefs.gameHubShowSingleScreenHero)
                                        if (prefs.hapticEnabled) {
                                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                        }
                                    }
                                }
                                true
                            }
                            KeyEvent.ACTION_UP -> {
                                if (!yDownInHubHolder[0]) {
                                    false
                                } else {
                                    yDownInHubHolder[0] = false
                                    true
                                }
                            }
                            else -> true
                        }
                    }
                    !modalOpen && event.keyCode == KeyEvent.KEYCODE_BUTTON_SELECT -> {
                        when (event.action) {
                            KeyEvent.ACTION_DOWN -> {
                                if (event.repeatCount == 0) selectDownInHubHolder[0] = true
                                true
                            }
                            KeyEvent.ACTION_UP -> {
                                if (!selectDownInHubHolder[0]) {
                                    false
                                } else {
                                    selectDownInHubHolder[0] = false
                                    if (currentStep == GameHubStep.SYSTEMS) {
                                        if (collections.size > 1) {
                                            focusedSystemHeaderAction = null
                                            reorderingSystemKey = if (reorderingSystemKey != null) null else activeCollection.key
                                            if (prefs.hapticEnabled) {
                                                view.performHapticFeedback(
                                                    if (reorderingSystemKey != null) HapticFeedbackConstants.LONG_PRESS
                                                    else HapticFeedbackConstants.CONFIRM
                                                )
                                            }
                                        }
                                    } else {
                                        filteredGames.getOrNull(safeGameIndex)?.let {
                                            GameLibraryRepository.toggleFavorite(context, it.id)
                                            if (prefs.hapticEnabled) {
                                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                            }
                                        }
                                    }
                                    true
                                }
                            }
                            else -> true
                        }
                    }
                    showHubSettings && !modalGamepadStack.hasActiveModal && event.keyCode == KeyEvent.KEYCODE_BUTTON_L2 -> {
                        if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) {
                            settingsActionHandler?.invoke(GamepadAction.FIRST_PAGE)
                        }
                        true
                    }
                    showHubSettings && !modalGamepadStack.hasActiveModal && event.keyCode == KeyEvent.KEYCODE_BUTTON_R2 -> {
                        if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) {
                            settingsActionHandler?.invoke(GamepadAction.LAST_PAGE)
                        }
                        true
                    }
                    !modalOpen && event.keyCode == KeyEvent.KEYCODE_BUTTON_L2 -> {
                        if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) {
                            jumpToListEdge(toEnd = false)
                        }
                        true
                    }
                    !modalOpen && event.keyCode == KeyEvent.KEYCODE_BUTTON_R2 -> {
                        if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) {
                            jumpToListEdge(toEnd = true)
                        }
                        true
                    }
                    !showTour && !showHubSettings && event.keyCode == KeyEvent.KEYCODE_BUTTON_X -> {
                        when (event.action) {
                            KeyEvent.ACTION_DOWN -> {
                                if (event.repeatCount == 0) xDownInHubHolder[0] = true
                                true
                            }
                            KeyEvent.ACTION_UP -> {
                                if (!xDownInHubHolder[0]) {
                                    // Button X was pressed before entering PocketHub (e.g., mapped to Open PocketHub):
                                    // let GamepadInputHandler process its matching ACTION_UP cleanly and do NOT open Search.
                                    false
                                } else {
                                    xDownInHubHolder[0] = false
                                    optionsGameId = null
                                    contextMenuTarget = null
                                    val searchTarget = com.pocketlauncher.MainActivity.resolveSpotlightTargetScreen(hardwareDual, screenKey)
                                    GameLibraryRepository.setSearchOverlayOpen(true, targetScreenKey = searchTarget)
                                    if (searchTarget == "primary" && screenKey == "secondary") {
                                        onRequestFocusOppositeDisplay()
                                    }
                                    true
                                }
                            }
                            else -> true
                        }
                    }
                    event.keyCode == KeyEvent.KEYCODE_BUTTON_START && (optionsGameId != null || contextMenuTarget != null) -> {
                        if (event.action == KeyEvent.ACTION_UP) {
                            optionsGameId = null
                            contextMenuTarget = null
                        }
                        true
                    }
                    (canHandleStart || startHoldTriggeredHolder[0] || startHoldJobHolder[0] != null) && event.keyCode == KeyEvent.KEYCODE_BUTTON_START -> {
                        when (event.action) {
                            KeyEvent.ACTION_DOWN -> {
                                if (event.repeatCount == 0) {
                                    startHoldTriggeredHolder[0] = false
                                    startHoldJobHolder[0]?.cancel()
                                    startHoldJobHolder[0] = scope.launch {
                                        kotlinx.coroutines.delay(380L)
                                        startHoldTriggeredHolder[0] = true
                                        if (prefs.hapticEnabled) {
                                            view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                                        }
                                        GameLibraryRepository.setSearchOverlayOpen(false)
                                        showHubSettings = true
                                    }
                                }
                            }
                            KeyEvent.ACTION_UP -> {
                                startHoldJobHolder[0]?.cancel()
                                startHoldJobHolder[0] = null
                                if (!startHoldTriggeredHolder[0]) {
                                    when {
                                        currentStep == GameHubStep.GAMES -> filteredGames.getOrNull(safeGameIndex)?.let { optionsGameId = it.id }
                                        collections.isNotEmpty() -> contextMenuTarget = activeCollection to collectionBoundsMap[activeCollection.key]
                                    }
                                }
                                startHoldTriggeredHolder[0] = false
                            }
                        }
                        true
                    }
                    (canHandleGameHoldA || aHoldTriggeredHolder[0] || aHoldJobHolder[0] != null) && GamepadButton.A.matchesKeyCode(event.keyCode) -> {
                        when (event.action) {
                            KeyEvent.ACTION_DOWN -> {
                                if (event.repeatCount == 0) {
                                    aHoldTriggeredHolder[0] = false
                                    aHoldJobHolder[0]?.cancel()
                                    aHoldJobHolder[0] = scope.launch {
                                        kotlinx.coroutines.delay(380L)
                                        aHoldTriggeredHolder[0] = true
                                        if (prefs.hapticEnabled) {
                                            view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                                        }
                                        val targetGame = filteredGames.getOrNull(safeGameIndex)
                                        if (targetGame != null) {
                                            launchGame(targetGame, true)
                                        }
                                    }
                                }
                            }
                            KeyEvent.ACTION_UP -> {
                                aHoldJobHolder[0]?.cancel()
                                aHoldJobHolder[0] = null
                                if (!aHoldTriggeredHolder[0]) {
                                    val targetGame = filteredGames.getOrNull(safeGameIndex)
                                    if (targetGame != null) {
                                        launchGame(targetGame, false)
                                    }
                                }
                                aHoldTriggeredHolder[0] = false
                            }
                        }
                        true
                    }
                    !showTour && GamepadButton.A.matchesKeyCode(event.keyCode) -> {
                        when (event.action) {
                            KeyEvent.ACTION_DOWN -> {
                                if (event.repeatCount == 0) aDownInHubHolder[0] = true
                                true
                            }
                            KeyEvent.ACTION_UP -> {
                                if (!aDownInHubHolder[0]) {
                                    false
                                } else {
                                    aDownInHubHolder[0] = false
                                    gamepadDispatcher.handler?.invoke(GamepadAction.ACTIVATE_PRIMARY)
                                    true
                                }
                            }
                            else -> true
                        }
                    }
                    else -> false
                }
                }
            }

            gamepadDispatcher.hints = modalGamepadStack.topHints ?: when {
                showTour -> emptyList()
                showHubSettings -> listOf(
                    GamepadHint(GamepadAction.DPAD_UP, R.string.gamepad_hint_navigate),
                    GamepadHint(GamepadAction.PREV_PAGE, R.string.game_hub_settings_tab_hint),
                    GamepadHint(GamepadAction.FIRST_PAGE, R.string.pocket_hub_jump_top_hint, buttonOverride = GamepadButton.L2),
                    GamepadHint(GamepadAction.LAST_PAGE, R.string.pocket_hub_jump_bottom_hint, buttonOverride = GamepadButton.R2),
                    GamepadHint(GamepadAction.ACTIVATE_PRIMARY, R.string.gamepad_hint_select),
                    GamepadHint(GamepadAction.BACK, R.string.gamepad_hint_close)
                )
                currentStep == GameHubStep.SYSTEMS && reorderingSystemKey != null -> listOf(
                    GamepadHint(GamepadAction.DPAD_LEFT, R.string.pocket_hub_move_hint),
                    GamepadHint(GamepadAction.ACTIVATE_PRIMARY, R.string.action_done),
                    GamepadHint(GamepadAction.TOGGLE_EDIT_MODE, R.string.action_done, buttonOverride = GamepadButton.SELECT),
                    GamepadHint(GamepadAction.BACK, R.string.gamepad_hint_back)
                )
                currentStep == GameHubStep.SYSTEMS -> listOf(
                    GamepadHint(GamepadAction.DPAD_LEFT, R.string.gamepad_hint_navigate),
                    GamepadHint(GamepadAction.ACTIVATE_PRIMARY, R.string.gamepad_hint_select),
                    GamepadHint(GamepadAction.PREV_PAGE, R.string.gamepad_hint_launcher),
                    GamepadHint(GamepadAction.TOGGLE_EDIT_MODE, R.string.pocket_hub_reorder_hint, buttonOverride = GamepadButton.SELECT),
                    GamepadHint(
                        GamepadAction.CONTEXT_MENU,
                        if (isDualScreenActive) R.string.pocket_hub_swap_screens_hint else R.string.pocket_hub_hero_toggle_hint,
                        buttonOverride = GamepadButton.Y
                    ),
                    GamepadHint(GamepadAction.ACTIVATE_OPPOSITE, R.string.pocket_hub_search_hint, buttonOverride = GamepadButton.X),
                    GamepadHint(GamepadAction.TOGGLE_SETTINGS, R.string.game_hub_options_hint, buttonOverride = GamepadButton.START),
                    GamepadHint(GamepadAction.TOGGLE_SETTINGS, R.string.game_hub_settings_hint, buttonOverride = GamepadButton.START, isHoldOverride = true),
                    GamepadHint(GamepadAction.FIRST_PAGE, R.string.pocket_hub_jump_top_hint, buttonOverride = GamepadButton.L2),
                    GamepadHint(GamepadAction.LAST_PAGE, R.string.pocket_hub_jump_bottom_hint, buttonOverride = GamepadButton.R2)
                )
                else -> buildList {
                    add(GamepadHint(GamepadAction.DPAD_UP, R.string.gamepad_hint_navigate))
                    if (filteredGames.isNotEmpty()) {
                        add(GamepadHint(GamepadAction.ACTIVATE_PRIMARY, R.string.game_hub_play))
                        if (isDualScreenActive) {
                            add(
                                GamepadHint(
                                    GamepadAction.ACTIVATE_OPPOSITE,
                                    R.string.pocket_hub_bottom_screen_hint,
                                    buttonOverride = GamepadButton.A,
                                    isHoldOverride = true
                                )
                            )
                        }
                        add(GamepadHint(GamepadAction.TOGGLE_EDIT_MODE, R.string.game_hub_favorite_hint, buttonOverride = GamepadButton.SELECT))
                        add(
                            GamepadHint(
                                GamepadAction.CONTEXT_MENU,
                                if (isDualScreenActive) R.string.pocket_hub_swap_screens_hint else R.string.pocket_hub_hero_toggle_hint,
                                buttonOverride = GamepadButton.Y
                            )
                        )
                        add(GamepadHint(GamepadAction.TOGGLE_SETTINGS, R.string.game_hub_options_hint, buttonOverride = GamepadButton.START))
                    }
                    add(GamepadHint(GamepadAction.TOGGLE_SETTINGS, R.string.game_hub_settings_hint, buttonOverride = GamepadButton.START, isHoldOverride = true))
                    add(GamepadHint(GamepadAction.ACTIVATE_OPPOSITE, R.string.pocket_hub_search_hint, buttonOverride = GamepadButton.X))
                    add(GamepadHint(GamepadAction.FIRST_PAGE, R.string.pocket_hub_jump_top_hint, buttonOverride = GamepadButton.L2))
                    add(GamepadHint(GamepadAction.LAST_PAGE, R.string.pocket_hub_jump_bottom_hint, buttonOverride = GamepadButton.R2))
                    add(GamepadHint(GamepadAction.PREV_PAGE, R.string.game_hub_switch_system_hint))
                    add(GamepadHint(GamepadAction.BACK, R.string.gamepad_hint_back))
                }
            }

            gamepadDispatcher.handler = { action ->
                when {
                    modalGamepadStack.hasActiveModal -> modalGamepadStack.dispatch(action)
                    showTour -> {
                        if (action == GamepadAction.BACK) {
                            showTour = false
                            LauncherSettings.setGameHubTourCompleted(context, true)
                            true
                        } else false
                    }
                    showHubSettings -> {
                        settingsActionHandler?.invoke(action) ?: run {
                            if (action == GamepadAction.BACK) {
                                showHubSettings = false
                                true
                            } else false
                        }
                    }
                    action == GamepadAction.OPPOSITE_SETTINGS || action == GamepadAction.OPPOSITE_DRAWER -> true
                    action == GamepadAction.TOGGLE_SETTINGS -> {
                        if (currentStep == GameHubStep.GAMES) {
                            filteredGames.getOrNull(safeGameIndex)?.let { optionsGameId = it.id }
                        } else if (collections.isNotEmpty()) {
                            contextMenuTarget = activeCollection to collectionBoundsMap[activeCollection.key]
                        }
                        true
                    }
                    currentStep == GameHubStep.SYSTEMS -> {
                        val sysHeaderActions = GameHubNavigation.systemHeaderActions(
                            showActivityLog = prefs.gameHubShowActivityLog,
                            showSurpriseMe = prefs.gameHubShowSurpriseMe
                        )
                        val headerFocused = focusedSystemHeaderAction?.takeIf { it in sysHeaderActions }
                        if (reorderingSystemKey != null) {
                            when (action) {
                                GamepadAction.ACTIVATE_PRIMARY,
                                GamepadAction.BACK -> {
                                    reorderingSystemKey = null
                                    if (prefs.hapticEnabled) view.performHapticFeedback(HapticFeedbackConstants.CONFIRM)
                                    true
                                }
                                GamepadAction.DPAD_LEFT -> {
                                    if (systemViewMode != GameHubViewMode.LIST) {
                                        val next = GameHubNavigation.moveGridIndex(
                                            safeCollectionIndex,
                                            collections.size,
                                            if (systemViewMode == GameHubViewMode.GRID) systemGridColumns else collections.size,
                                            0,
                                            -1
                                        )
                                        reorderFocusedSystem(next)
                                    }
                                    true
                                }
                                GamepadAction.DPAD_RIGHT -> {
                                    if (systemViewMode != GameHubViewMode.LIST) {
                                        val next = GameHubNavigation.moveGridIndex(
                                            safeCollectionIndex,
                                            collections.size,
                                            if (systemViewMode == GameHubViewMode.GRID) systemGridColumns else collections.size,
                                            0,
                                            1
                                        )
                                        reorderFocusedSystem(next)
                                    }
                                    true
                                }
                                GamepadAction.DPAD_UP -> {
                                    when (systemViewMode) {
                                        GameHubViewMode.GRID -> reorderFocusedSystem(
                                            GameHubNavigation.moveGridIndex(safeCollectionIndex, collections.size, systemGridColumns, -1, 0)
                                        )
                                        GameHubViewMode.LIST -> reorderFocusedSystem(safeCollectionIndex - 1)
                                        GameHubViewMode.CAROUSEL -> Unit
                                    }
                                    true
                                }
                                GamepadAction.DPAD_DOWN -> {
                                    when (systemViewMode) {
                                        GameHubViewMode.GRID -> reorderFocusedSystem(
                                            GameHubNavigation.moveGridIndex(safeCollectionIndex, collections.size, systemGridColumns, 1, 0)
                                        )
                                        GameHubViewMode.LIST -> reorderFocusedSystem(safeCollectionIndex + 1)
                                        GameHubViewMode.CAROUSEL -> Unit
                                    }
                                    true
                                }
                                else -> true
                            }
                        } else if (headerFocused != null) {
                            when (action) {
                                GamepadAction.BACK,
                                GamepadAction.DPAD_DOWN -> {
                                    focusedSystemHeaderAction = null
                                    if (prefs.hapticEnabled) view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                    true
                                }
                                GamepadAction.DPAD_LEFT -> {
                                    val next = GameHubNavigation.moveHeaderFocus(sysHeaderActions, headerFocused, -1)
                                    if (next != headerFocused && prefs.hapticEnabled) {
                                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                    }
                                    focusedSystemHeaderAction = next
                                    true
                                }
                                GamepadAction.DPAD_RIGHT -> {
                                    val next = GameHubNavigation.moveHeaderFocus(sysHeaderActions, headerFocused, 1)
                                    if (next != headerFocused && prefs.hapticEnabled) {
                                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                    }
                                    focusedSystemHeaderAction = next
                                    true
                                }
                                GamepadAction.DPAD_UP -> true
                                GamepadAction.PREV_PAGE -> {
                                    focusedSystemHeaderAction = null
                                    onClose()
                                    true
                                }
                                GamepadAction.ACTIVATE_PRIMARY -> {
                                    when (headerFocused) {
                                        SystemHeaderAction.SHRINK_GRID -> adjustGridDensity(-1)
                                        SystemHeaderAction.ENLARGE_GRID -> adjustGridDensity(1)
                                        SystemHeaderAction.ACTIVITY_LOG -> {
                                            focusedSystemHeaderAction = null
                                            showActivityLog = true
                                        }
                                        SystemHeaderAction.SURPRISE_ME -> {
                                            focusedSystemHeaderAction = null
                                            showSurpriseMe = true
                                        }
                                        SystemHeaderAction.SEARCH -> {
                                            focusedSystemHeaderAction = null
                                            val searchTarget = com.pocketlauncher.MainActivity.resolveSpotlightTargetScreen(hardwareDual, screenKey)
                                            GameLibraryRepository.setSearchOverlayOpen(true, targetScreenKey = searchTarget)
                                            if (searchTarget == "primary" && screenKey == "secondary") {
                                                onRequestFocusOppositeDisplay()
                                            }
                                        }
                                        SystemHeaderAction.SETTINGS -> {
                                            focusedSystemHeaderAction = null
                                            showHubSettings = true
                                        }
                                    }
                                    true
                                }
                                else -> false
                            }
                        } else {
                        when (action) {
                            // PocketHub is a native launcher page; B must NOT dismiss it from Step 1.
                            GamepadAction.BACK -> true
                            // L1 returns to the previous launcher page (symmetric with R1 from Home).
                            GamepadAction.PREV_PAGE -> {
                                onClose()
                                true
                            }
                            GamepadAction.NEXT_PAGE -> true
                            GamepadAction.FIRST_PAGE -> {
                                jumpToListEdge(toEnd = false)
                                true
                            }
                            GamepadAction.LAST_PAGE -> {
                                jumpToListEdge(toEnd = true)
                                true
                            }
                            GamepadAction.CONTEXT_MENU -> {
                                if (isDualScreenActive) {
                                    triggerDualSwap()
                                } else {
                                    LauncherSettings.setGameHubShowSingleScreenHero(context, !prefs.gameHubShowSingleScreenHero)
                                }
                                true
                            }
                            GamepadAction.DPAD_LEFT -> {
                                if (systemViewMode != GameHubViewMode.LIST) {
                                    activeCollectionIndex = GameHubNavigation.moveGridIndex(
                                        activeCollectionIndex,
                                        collections.size,
                                        if (systemViewMode == GameHubViewMode.GRID) systemGridColumns else collections.size,
                                        0,
                                        -1
                                    )
                                    focusedGameIndex = 0
                                }
                                true
                            }
                            GamepadAction.DPAD_RIGHT -> {
                                if (systemViewMode != GameHubViewMode.LIST) {
                                    activeCollectionIndex = GameHubNavigation.moveGridIndex(
                                        activeCollectionIndex,
                                        collections.size,
                                        if (systemViewMode == GameHubViewMode.GRID) systemGridColumns else collections.size,
                                        0,
                                        1
                                    )
                                    focusedGameIndex = 0
                                }
                                true
                            }
                            GamepadAction.DPAD_UP -> {
                                val enterHeader = when {
                                    collections.isEmpty() -> true
                                    systemViewMode == GameHubViewMode.CAROUSEL -> true
                                    systemViewMode == GameHubViewMode.LIST -> safeCollectionIndex == 0
                                    else -> safeCollectionIndex < systemGridColumns
                                }
                                if (enterHeader) {
                                    focusedSystemHeaderAction = if (systemViewMode == GameHubViewMode.GRID && collections.isNotEmpty()) {
                                        GameHubNavigation.headerActionForColumn(sysHeaderActions, safeCollectionIndex % systemGridColumns.coerceAtLeast(1), systemGridColumns)
                                    } else {
                                        SystemHeaderAction.SEARCH
                                    }
                                    if (prefs.hapticEnabled) view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                } else {
                                    when (systemViewMode) {
                                        GameHubViewMode.GRID -> {
                                            activeCollectionIndex = GameHubNavigation.moveGridIndex(activeCollectionIndex, collections.size, systemGridColumns, -1, 0)
                                            focusedGameIndex = 0
                                        }
                                        GameHubViewMode.LIST -> switchCollectionDelta(-1)
                                        GameHubViewMode.CAROUSEL -> Unit
                                    }
                                }
                                true
                            }
                            GamepadAction.DPAD_DOWN -> {
                                when (systemViewMode) {
                                    GameHubViewMode.GRID -> {
                                        activeCollectionIndex = GameHubNavigation.moveGridIndex(activeCollectionIndex, collections.size, systemGridColumns, 1, 0)
                                        focusedGameIndex = 0
                                    }
                                    GameHubViewMode.LIST -> switchCollectionDelta(1)
                                    GameHubViewMode.CAROUSEL -> Unit
                                }
                                true
                            }
                            GamepadAction.ACTIVATE_PRIMARY -> {
                                if (collections.isNotEmpty()) {
                                    focusedGameIndex = 0
                                    currentStep = GameHubStep.GAMES
                                }
                                true
                            }
                            else -> false
                        }
                        }
                    }
                    else -> {
                        val gamesHeaderActions = GameHubNavigation.gamesHeaderActions(
                            gamesViewMode = gamesViewMode,
                            showActivityLog = prefs.gameHubShowActivityLog,
                            showSurpriseMe = prefs.gameHubShowSurpriseMe
                        )
                        val headerFocused = focusedGamesHeaderAction?.takeIf { it in gamesHeaderActions }
                        if (headerFocused != null) {
                            when (action) {
                                GamepadAction.BACK,
                                GamepadAction.DPAD_DOWN -> {
                                    focusedGamesHeaderAction = null
                                    if (prefs.hapticEnabled) view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                    true
                                }
                                GamepadAction.DPAD_LEFT -> {
                                    val next = GameHubNavigation.moveHeaderFocus(gamesHeaderActions, headerFocused, -1)
                                    if (next != headerFocused && prefs.hapticEnabled) {
                                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                    }
                                    focusedGamesHeaderAction = next
                                    true
                                }
                                GamepadAction.DPAD_RIGHT -> {
                                    val next = GameHubNavigation.moveHeaderFocus(gamesHeaderActions, headerFocused, 1)
                                    if (next != headerFocused && prefs.hapticEnabled) {
                                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                    }
                                    focusedGamesHeaderAction = next
                                    true
                                }
                                GamepadAction.DPAD_UP -> true
                                GamepadAction.PREV_PAGE -> {
                                    switchCollectionDelta(-1)
                                    true
                                }
                                GamepadAction.NEXT_PAGE -> {
                                    switchCollectionDelta(1)
                                    true
                                }
                                GamepadAction.ACTIVATE_PRIMARY -> {
                                    when (headerFocused) {
                                        GamesHeaderAction.BACK -> {
                                            focusedGamesHeaderAction = null
                                            currentStep = GameHubStep.SYSTEMS
                                        }
                                        GamesHeaderAction.PREV_COLLECTION -> {
                                            if (safeCollectionIndex > 0) switchCollectionDelta(-1)
                                        }
                                        GamesHeaderAction.NEXT_COLLECTION -> {
                                            if (safeCollectionIndex < collections.lastIndex) switchCollectionDelta(1)
                                        }
                                        GamesHeaderAction.SHRINK_GRID -> adjustGridDensity(-1)
                                        GamesHeaderAction.ENLARGE_GRID -> adjustGridDensity(1)
                                        GamesHeaderAction.SURPRISE_ME -> {
                                            focusedGamesHeaderAction = null
                                            showSurpriseMe = true
                                        }
                                        GamesHeaderAction.FILTERS -> {
                                            focusedGamesHeaderAction = null
                                            showFilterDialog = true
                                        }
                                        GamesHeaderAction.FAVORITES_FIRST -> {
                                            LauncherSettings.setGameHubFavoritesFirst(context, !prefs.gameHubFavoritesFirst)
                                            if (prefs.hapticEnabled) view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                        }
                                        GamesHeaderAction.SETTINGS -> {
                                            focusedGamesHeaderAction = null
                                            showHubSettings = true
                                        }
                                    }
                                    true
                                }
                                else -> false
                            }
                        } else {
                        when (action) {
                            GamepadAction.BACK -> {
                                if (gameFilter.isActive) {
                                    gameFilter = GameHubFilterState()
                                    focusedGameIndex = 0
                                } else {
                                    currentStep = GameHubStep.SYSTEMS
                                }
                                true
                            }
                            GamepadAction.PREV_PAGE -> {
                                switchCollectionDelta(-1)
                                true
                            }
                            GamepadAction.NEXT_PAGE -> {
                                switchCollectionDelta(1)
                                true
                            }
                            GamepadAction.FIRST_PAGE -> {
                                jumpToListEdge(toEnd = false)
                                true
                            }
                            GamepadAction.LAST_PAGE -> {
                                jumpToListEdge(toEnd = true)
                                true
                            }
                            GamepadAction.DPAD_UP -> {
                                if (filteredGames.isEmpty()) {
                                    focusedGamesHeaderAction = if (gameFilter.isActive) GamesHeaderAction.FILTERS else GamesHeaderAction.BACK
                                    if (prefs.hapticEnabled) view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                } else {
                                    when (gamesViewMode) {
                                        GameHubViewMode.LIST -> {
                                            if (safeGameIndex == 0) {
                                                focusedGamesHeaderAction = GamesHeaderAction.BACK
                                                if (prefs.hapticEnabled) view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                            } else {
                                                focusedGameIndex = (focusedGameIndex - 1).coerceAtLeast(0)
                                            }
                                        }
                                        GameHubViewMode.GRID -> {
                                            if (safeGameIndex < gameGridColumns) {
                                                focusedGamesHeaderAction = GameHubNavigation.headerActionForColumn(
                                                    gamesHeaderActions,
                                                    safeGameIndex % gameGridColumns.coerceAtLeast(1),
                                                    gameGridColumns
                                                )
                                                if (prefs.hapticEnabled) view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                            } else {
                                                focusedGameIndex = GameHubNavigation.moveGridIndex(
                                                    safeGameIndex, filteredGames.size, gameGridColumns, -1, 0
                                                )
                                            }
                                        }
                                        GameHubViewMode.CAROUSEL -> {
                                            val nextIdx = GameHubNavigation.nextAlphabeticalJumpIndex(
                                                filteredGames, safeGameIndex, forward = false, favoritesFirst = prefs.gameHubFavoritesFirst
                                            )
                                            if (nextIdx == safeGameIndex) {
                                                focusedGamesHeaderAction = GamesHeaderAction.BACK
                                                if (prefs.hapticEnabled) view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                            } else {
                                                if (prefs.hapticEnabled) {
                                                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                                }
                                                focusedGameIndex = nextIdx
                                                alphaJumpLetter = GameHubNavigation.alphabeticalJumpBucket(
                                                    filteredGames[nextIdx], prefs.gameHubFavoritesFirst
                                                )
                                                alphaJumpTick++
                                            }
                                        }
                                    }
                                }
                                true
                            }
                            GamepadAction.DPAD_DOWN -> {
                                if (filteredGames.isNotEmpty()) {
                                    when (gamesViewMode) {
                                        GameHubViewMode.LIST -> {
                                            focusedGameIndex = (focusedGameIndex + 1).coerceAtMost(filteredGames.lastIndex)
                                        }
                                        GameHubViewMode.GRID -> {
                                            focusedGameIndex = GameHubNavigation.moveGridIndex(
                                                safeGameIndex, filteredGames.size, gameGridColumns, 1, 0
                                            )
                                        }
                                        GameHubViewMode.CAROUSEL -> {
                                            val nextIdx = GameHubNavigation.nextAlphabeticalJumpIndex(
                                                filteredGames, safeGameIndex, forward = true, favoritesFirst = prefs.gameHubFavoritesFirst
                                            )
                                            if (nextIdx != focusedGameIndex && prefs.hapticEnabled) {
                                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                            }
                                            focusedGameIndex = nextIdx
                                            alphaJumpLetter = GameHubNavigation.alphabeticalJumpBucket(
                                                filteredGames[nextIdx], prefs.gameHubFavoritesFirst
                                            )
                                            alphaJumpTick++
                                        }
                                    }
                                }
                                true
                            }
                            GamepadAction.DPAD_LEFT -> {
                                if (filteredGames.isNotEmpty()) {
                                    when (gamesViewMode) {
                                        GameHubViewMode.LIST -> {
                                            val nextIdx = GameHubNavigation.nextAlphabeticalJumpIndex(
                                                filteredGames, safeGameIndex, forward = false, favoritesFirst = prefs.gameHubFavoritesFirst
                                            )
                                            if (nextIdx != focusedGameIndex && prefs.hapticEnabled) {
                                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                            }
                                            focusedGameIndex = nextIdx
                                            alphaJumpLetter = GameHubNavigation.alphabeticalJumpBucket(
                                                filteredGames[nextIdx], prefs.gameHubFavoritesFirst
                                            )
                                            alphaJumpTick++
                                        }
                                        GameHubViewMode.GRID -> {
                                            focusedGameIndex = GameHubNavigation.moveGridIndex(
                                                safeGameIndex, filteredGames.size, gameGridColumns, 0, -1
                                            )
                                        }
                                        GameHubViewMode.CAROUSEL -> {
                                            focusedGameIndex = (safeGameIndex - 1).coerceAtLeast(0)
                                        }
                                    }
                                }
                                true
                            }
                            GamepadAction.DPAD_RIGHT -> {
                                if (filteredGames.isNotEmpty()) {
                                    when (gamesViewMode) {
                                        GameHubViewMode.LIST -> {
                                            val nextIdx = GameHubNavigation.nextAlphabeticalJumpIndex(
                                                filteredGames, safeGameIndex, forward = true, favoritesFirst = prefs.gameHubFavoritesFirst
                                            )
                                            if (nextIdx != focusedGameIndex && prefs.hapticEnabled) {
                                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                            }
                                            focusedGameIndex = nextIdx
                                            alphaJumpLetter = GameHubNavigation.alphabeticalJumpBucket(
                                                filteredGames[nextIdx], prefs.gameHubFavoritesFirst
                                            )
                                            alphaJumpTick++
                                        }
                                        GameHubViewMode.GRID -> {
                                            focusedGameIndex = GameHubNavigation.moveGridIndex(
                                                safeGameIndex, filteredGames.size, gameGridColumns, 0, 1
                                            )
                                        }
                                        GameHubViewMode.CAROUSEL -> {
                                            focusedGameIndex = (safeGameIndex + 1).coerceAtMost(filteredGames.lastIndex)
                                        }
                                    }
                                }
                                true
                            }
                            GamepadAction.ACTIVATE_PRIMARY -> {
                                filteredGames.getOrNull(safeGameIndex)?.let { launchGame(it, false) }
                                true
                            }
                            GamepadAction.ACTIVATE_OPPOSITE -> {
                                if (isDualScreenActive) {
                                    filteredGames.getOrNull(safeGameIndex)?.let { launchGame(it, true) }
                                }
                                true
                            }
                            GamepadAction.CONTEXT_MENU -> {
                                if (isDualScreenActive) {
                                    triggerDualSwap()
                                } else {
                                    LauncherSettings.setGameHubShowSingleScreenHero(context, !prefs.gameHubShowSingleScreenHero)
                                }
                                true
                            }
                            else -> false
                        }
                        }
                    }
                }
            }
        }
    }

    val systemCarouselState = androidx.compose.foundation.lazy.rememberLazyListState()
    val systemGridState = androidx.compose.foundation.lazy.grid.rememberLazyGridState()
    val systemListState = androidx.compose.foundation.lazy.rememberLazyListState()
    val lastSystemScrollIndex = remember { intArrayOf(-1) }
    val lastSystemScrollViewMode = remember { arrayOf<GameHubViewMode?>(null) }

    val animationsEnabled = LocalAnimationsEnabled.current
    var hubSettingsPullFraction by remember { androidx.compose.runtime.mutableFloatStateOf(0f) }
    LaunchedEffect(showHubSettings) {
        if (!showHubSettings) hubSettingsPullFraction = 0f
    }
    LaunchedEffect(currentStep, modalGamepadStack.hasActiveModal, showHubSettings, searchOverlayOpen, optionsGameId, contextMenuTarget, showFilterDialog, isActivePage) {
        if (currentStep != GameHubStep.GAMES || modalGamepadStack.hasActiveModal || showHubSettings || searchOverlayOpen || optionsGameId != null) {
            alphaJumpLetter = null
        }
        if (currentStep != GameHubStep.SYSTEMS || modalGamepadStack.hasActiveModal || showHubSettings || searchOverlayOpen || contextMenuTarget != null || !isActivePage) {
            focusedSystemHeaderAction = null
            reorderingSystemKey = null
        }
        if (currentStep != GameHubStep.GAMES || modalGamepadStack.hasActiveModal || showHubSettings || searchOverlayOpen || optionsGameId != null || showFilterDialog || !isActivePage) {
            focusedGamesHeaderAction = null
        }
    }

    LaunchedEffect(isActivePage) {
        if (!isActivePage) {
            startHoldJobHolder[0]?.cancel()
            startHoldJobHolder[0] = null
            aHoldJobHolder[0]?.cancel()
            aHoldJobHolder[0] = null
            xDownInHubHolder[0] = false
            yDownInHubHolder[0] = false
            aDownInHubHolder[0] = false
            selectDownInHubHolder[0] = false
            reorderingSystemKey = null
            GameLibraryRepository.setSearchOverlayOpen(false)
            optionsGameId = null
            contextMenuTarget = null
            showHubSettings = false
        }
    }

    val hubSettingsOpenAnim by animateFloatAsState(
        targetValue = if (showHubSettings) 1f else 0f,
        animationSpec = if (animationsEnabled) MaterialTheme.motionScheme.defaultEffectsSpec() else androidx.compose.animation.core.tween(0),
        label = "hubSettingsOpenAnim"
    )
    val hubModalOpenAnim by animateFloatAsState(
        targetValue = if (modalGamepadStack.hasBackdropModal) 1f else 0f,
        animationSpec = if (animationsEnabled) MaterialTheme.motionScheme.fastEffectsSpec() else androidx.compose.animation.core.tween(0),
        label = "hubModalOpenAnim"
    )
    val contextMenuBlurAnim by animateFloatAsState(
        targetValue = if (contextMenuTarget != null) 1f else 0f,
        animationSpec = if (animationsEnabled) MaterialTheme.motionScheme.defaultEffectsSpec() else androidx.compose.animation.core.tween(0),
        label = "hubContextMenuBlurAnim"
    )
    val effectiveHubBlurFrac = maxOf(
        hubSettingsOpenAnim * (1f - hubSettingsPullFraction.coerceIn(0f, 1f)),
        hubModalOpenAnim * 0.78f
    ).coerceIn(0f, 1f)
    val effectiveBackdropBlurFrac = maxOf(
        effectiveHubBlurFrac,
        contextMenuBlurAnim * 0.55f
    ).coerceIn(0f, 1f)
    SideEffect {
        val activeScale = if (isActivePage) 1f else 0f
        GameLibraryRepository.setHubSettingsBlurFraction(screenKey, effectiveBackdropBlurFrac * activeScale)
        GameLibraryRepository.setHubModalDimFraction(screenKey, hubModalOpenAnim * activeScale)
    }
    DisposableEffect(screenKey) {
        onDispose {
            GameLibraryRepository.setHubSettingsBlurFraction(screenKey, 0f)
            GameLibraryRepository.setHubModalDimFraction(screenKey, 0f)
            GameLibraryRepository.setSingleScreenHeroBackdrop(screenKey, false, null)
        }
    }
    val singleScreenHeroShouldShow = isActivePage && !isDualScreenActive && prefs.gameHubShowSingleScreenHero && (
        (currentStep == GameHubStep.SYSTEMS && collections.isNotEmpty()) ||
            (currentStep == GameHubStep.GAMES && filteredGames.isNotEmpty())
        )
    LaunchedEffect(singleScreenHeroShouldShow, screenKey) {
        if (!singleScreenHeroShouldShow) {
            GameLibraryRepository.setSingleScreenHeroBackdrop(screenKey, false, null)
        }
    }
    val hubSettingsBlurDp = (14f * effectiveHubBlurFrac).dp
    val gamesStepProgress by animateFloatAsState(
        targetValue = if (currentStep == GameHubStep.GAMES) 1f else 0f,
        animationSpec = if (animationsEnabled) MaterialTheme.motionScheme.fastEffectsSpec() else androidx.compose.animation.core.tween(0),
        label = "hubGamesStepProgress"
    )

    androidx.compose.runtime.CompositionLocalProvider(
        LocalHubModalGamepadStack provides modalGamepadStack
    ) {
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = androidx.compose.ui.graphics.Color.Transparent
    ) {
        Box(
            modifier = Modifier.fillMaxSize()
        ) {
            val motionScheme = MaterialTheme.motionScheme
            // Main Hub content (blurred 40% when PocketHub Settings drawer is open)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .blur(
                        radius = if (hubSettingsBlurDp > 0.2.dp) hubSettingsBlurDp else 0.dp,
                        edgeTreatment = BlurredEdgeTreatment.Rectangle
                    )
            ) {
                // Keep GameHubSystemSelector mounted so its LazyGridState / LazyListState
                // NEVER disposes or re-scrolls when returning from Step 2 (Games) to Step 1 (Systems).
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            alpha = (1f - gamesStepProgress).coerceIn(0f, 1f)
                        }
                ) {
                    val canShowSysHero = !isDualScreenActive && collections.isNotEmpty()
                    val isSysHeroActive = isActivePage && canShowSysHero && prefs.gameHubShowSingleScreenHero && currentStep == GameHubStep.SYSTEMS
                    GameHubSystemSelector(
                        collections = collections,
                        allGames = visibleGames,
                        selectedIndex = safeCollectionIndex,
                        viewMode = systemViewMode,
                        prefs = prefs,
                        isScanning = libraryState.isScanning,
                        usingGamepad = gamepadDispatcher?.usingGamepad == true,
                        focusedHeaderAction = focusedSystemHeaderAction,
                        reorderingSystemKey = reorderingSystemKey,
                        heroVisible = canShowSysHero && prefs.gameHubShowSingleScreenHero,
                        heroSyncKey = currentStep,
                        onHeroBottomPxChanged = { bottomPx ->
                            if (currentStep == GameHubStep.SYSTEMS) {
                                GameLibraryRepository.setSingleScreenHeroBottomPx(screenKey, bottomPx)
                            }
                        },
                        onHeroRevealFracChanged = { frac ->
                            if (currentStep == GameHubStep.SYSTEMS) {
                                GameLibraryRepository.setSingleScreenHeroRevealFrac(screenKey, frac)
                            }
                        },
                        heroContent = if (canShowSysHero) {
                            { _ ->
                                PocketHubSingleScreenSystemHero(
                                    collection = activeCollection,
                                    gamesInCollection = filteredGames,
                                    prefs = prefs,
                                    screenKey = screenKey,
                                    isHeroActive = isSysHeroActive,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        } else null,
                        bottomContentPadding = gamepadHintBottomInset,
                        carouselState = systemCarouselState,
                        gridState = systemGridState,
                        listState = systemListState,
                        lastScrollIndexHolder = lastSystemScrollIndex,
                        lastScrollViewModeHolder = lastSystemScrollViewMode,
                        onViewModeChange = { mode ->
                            LauncherSettings.setGameHubSystemViewMode(context, mode.name)
                        },
                        onGridColumnsChange = { systemGridColumns = it },
                        onSelectIndex = { idx ->
                            focusedSystemHeaderAction = null
                            activeCollectionIndex = idx
                            focusedGameIndex = 0
                        },
                        onOpenCollection = { idx ->
                            focusedSystemHeaderAction = null
                            lastSystemScrollIndex[0] = idx
                            lastSystemScrollViewMode[0] = systemViewMode
                            activeCollectionIndex = idx
                            val targetKey = collections.getOrNull(idx)?.key
                            focusedGameIndex = targetKey?.let { savedGameIndexByCollection[it] } ?: 0
                            currentStep = GameHubStep.GAMES
                        },
                        onOpenSystemContextMenu = { col, bounds ->
                            focusedSystemHeaderAction = null
                            contextMenuTarget = col to bounds
                        },
                        onDismissSystemContextMenu = { contextMenuTarget = null },
                        contextMenuKey = contextMenuTarget?.first?.key,
                        collectionBoundsMap = collectionBoundsMap,
                        onOpenSearch = {
                            focusedSystemHeaderAction = null
                            val searchTarget = com.pocketlauncher.MainActivity.resolveSpotlightTargetScreen(hardwareDual, screenKey)
                            GameLibraryRepository.setSearchOverlayOpen(true, targetScreenKey = searchTarget)
                            if (searchTarget == "primary" && screenKey == "secondary") {
                                onRequestFocusOppositeDisplay()
                            }
                        },
                        onOpenActivityLog = {
                            focusedSystemHeaderAction = null
                            showActivityLog = true
                        },
                        onOpenSurpriseMe = {
                            focusedSystemHeaderAction = null
                            showSurpriseMe = true
                        },
                        onRescan = { scope.launch { GameLibraryRepository.rescan(context) } },
                        onOpenSettings = {
                            focusedSystemHeaderAction = null
                            showHubSettings = true
                        }
                    )
                }

                AnimatedVisibility(
                    visible = currentStep == GameHubStep.GAMES,
                    enter = if (animationsEnabled) {
                        slideInHorizontally(
                            animationSpec = motionScheme.defaultSpatialSpec(),
                            initialOffsetX = { (it * 0.14f).toInt() }
                        ) + fadeIn(motionScheme.fastEffectsSpec())
                    } else EnterTransition.None,
                    exit = if (animationsEnabled) {
                        slideOutHorizontally(
                            animationSpec = motionScheme.fastSpatialSpec(),
                            targetOffsetX = { (it * 0.12f).toInt() }
                        ) + fadeOut(motionScheme.fastEffectsSpec())
                    } else ExitTransition.None,
                    modifier = Modifier.fillMaxSize()
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        val canShowGameHero = !isDualScreenActive && filteredGames.isNotEmpty()
                        val isGameHeroActive = isActivePage && canShowGameHero && prefs.gameHubShowSingleScreenHero && currentStep == GameHubStep.GAMES
                        GameHubGameExplorer(
                            activeCollection = activeCollection,
                            games = filteredGames,
                            recentGameIds = recentGameIds,
                            focusedIndex = safeGameIndex,
                            alphaJumpLetter = alphaJumpLetter,
                            alphaJumpTick = alphaJumpTick,
                            activeFilterCount = gameFilter.activeCount,
                            favoritesFirst = prefs.gameHubFavoritesFirst,
                            prefs = prefs,
                            isDualScreenActive = isDualScreenActive,
                            usingGamepad = gamepadDispatcher?.usingGamepad == true,
                            focusedHeaderAction = focusedGamesHeaderAction,
                            heroVisible = canShowGameHero && prefs.gameHubShowSingleScreenHero,
                            heroSyncKey = currentStep,
                            onHeroBottomPxChanged = { bottomPx ->
                                if (currentStep == GameHubStep.GAMES) {
                                    GameLibraryRepository.setSingleScreenHeroBottomPx(screenKey, bottomPx)
                                }
                            },
                            onHeroRevealFracChanged = { frac ->
                                if (currentStep == GameHubStep.GAMES) {
                                    GameLibraryRepository.setSingleScreenHeroRevealFrac(screenKey, frac)
                                }
                            },
                            heroContent = if (canShowGameHero) {
                                { isExpandedShowcase ->
                                    PocketHubSingleScreenGameHero(
                                        game = filteredGames.getOrNull(safeGameIndex),
                                        prefs = prefs,
                                        screenKey = screenKey,
                                        isHeroActive = isGameHeroActive,
                                        isExpandedShowcase = isExpandedShowcase,
                                        onOpenInfo = { singleScreenInfoGame = it },
                                        onOpenManual = { manualViewerGame = it },
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            } else null,
                            rightStickY = gamepadDispatcher?.rightStickY ?: 0f,
                            bottomContentPadding = gamepadHintBottomInset,
                            canSwitchPrev = safeCollectionIndex > 0,
                            canSwitchNext = safeCollectionIndex < collections.lastIndex,
                            onOpenFilters = {
                                focusedGamesHeaderAction = null
                                showFilterDialog = true
                            },
                            onOpenActivityLog = {
                                focusedGamesHeaderAction = null
                                showActivityLog = true
                            },
                            onOpenSurpriseMe = {
                                focusedGamesHeaderAction = null
                                showSurpriseMe = true
                            },
                            onClearFilters = {
                                gameFilter = GameHubFilterState()
                                focusedGameIndex = 0
                            },
                            onFavoritesFirstChange = {
                                LauncherSettings.setGameHubFavoritesFirst(context, it)
                            },
                            onSwitchPrevCollection = { switchCollectionDelta(-1) },
                            onSwitchNextCollection = { switchCollectionDelta(1) },
                            onFocusGame = {
                                focusedGamesHeaderAction = null
                                focusedGameIndex = it
                            },
                            onPlayGame = {
                                focusedGamesHeaderAction = null
                                launchGame(it, false)
                            },
                            onGridColumnsChange = { gameGridColumns = it },
                            onOpenGameOptions = {
                                focusedGamesHeaderAction = null
                                optionsGameId = it.id
                            },
                            onToggleFavorite = { GameLibraryRepository.toggleFavorite(context, it.id) },
                            onShowAchievements = { achievementsDialogGame = it },
                            onScrapeGame = { target ->
                                GameScraper.launchSingleGameScrape(context, target)
                            },
                            onScrapeGameWithProvider = { target, provider ->
                                GameScraper.launchSingleGameScrape(context, target, providerOverride = provider)
                            },
                            onBackToSystems = {
                                focusedGamesHeaderAction = null
                                currentStep = GameHubStep.SYSTEMS
                            },
                            onOpenSettings = {
                                focusedGamesHeaderAction = null
                                showHubSettings = true
                            },
                            savedScrollByCollection = savedListScrollByCollection
                        )
                    }
                }
            }

            singleScreenInfoGame?.let { infoGame ->
                GameInfoDialog(
                    game = infoGame,
                    showPhysicalArt = prefs.gameHubShowPhysicalArt,
                    onOpenManual = if (!infoGame.manualUri.isNullOrBlank()) {
                        {
                            singleScreenInfoGame = null
                            manualViewerGame = infoGame
                        }
                    } else null,
                    onDismiss = { singleScreenInfoGame = null }
                )
            }

            AnimatedVisibility(
                visible = showActivityLog,
                enter = if (animationsEnabled) {
                    fadeIn(motionScheme.fastEffectsSpec()) +
                        androidx.compose.animation.scaleIn(motionScheme.fastSpatialSpec(), initialScale = 0.96f)
                } else EnterTransition.None,
                exit = if (animationsEnabled) {
                    fadeOut(motionScheme.fastEffectsSpec()) +
                        androidx.compose.animation.scaleOut(motionScheme.fastEffectsSpec(), targetScale = 0.97f)
                } else ExitTransition.None
            ) {
                ActivityLogScreen(
                    games = visibleGames,
                    usingGamepad = gamepadDispatcher?.usingGamepad == true,
                    bottomInset = gamepadHintBottomInset,
                    isVisible = showActivityLog,
                    onLaunchGame = { game -> launchGame(game, false) },
                    onDismiss = { showActivityLog = false }
                )
            }

            if (showSurpriseMe) {
                SurpriseMeOverlay(
                    allGames = visibleGames,
                    scopedGames = if (currentStep == GameHubStep.GAMES) filteredGames else collectionGames,
                    scopeLabel = if (activeCollection !is GameHubCollection.All) activeCollection.label() else null,
                    usingGamepad = gamepadDispatcher?.usingGamepad == true,
                    bottomInset = gamepadHintBottomInset,
                    onLaunchGame = { game -> launchGame(game, false) },
                    onShowDetails = { game -> singleScreenInfoGame = game },
                    onDismiss = { showSurpriseMe = false }
                )
            }

            pendingScrapeReview?.let { review ->
                SingleScrapeReviewDialog(
                    review = review,
                    bottomInset = gamepadHintBottomInset,
                    onConfirm = { keptMedia, keptMeta ->
                        GameScraper.commitPendingReview(context, keptMedia, keptMeta)
                    },
                    onCancelAll = {
                        GameScraper.cancelPendingReview()
                    }
                )
            }

            achievementsDialogGame?.let { achGame ->
                HomeGameAchievementsDialog(
                    game = achGame,
                    onDismiss = { achievementsDialogGame = null }
                )
            }

            AnimatedVisibility(
                visible = (scrapeProgress?.active == true || raScanProgress?.active == true) && !showHubSettings,
                enter = if (animationsEnabled) fadeIn(motionScheme.fastEffectsSpec()) else EnterTransition.None,
                exit = if (animationsEnabled) fadeOut(motionScheme.fastEffectsSpec()) else ExitTransition.None,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 20.dp, vertical = 12.dp + gamepadHintBottomInset)
            ) {
                val sp = scrapeProgress?.takeIf { it.active }
                val rp = raScanProgress?.takeIf { it.active }
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (sp != null) {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.94f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                            shadowElevation = 6.dp,
                            modifier = Modifier
                                .widthIn(min = 220.dp, max = 380.dp)
                                .clickable {
                                    initialSettingsSection = PocketHubSettingsSection.SCRAPER
                                    showHubSettings = true
                                }
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                            ) {
                                Text(
                                    text = if (sp.total <= 1) {
                                        stringResource(R.string.pocket_hub_scraping_single_status, sp.currentTitle)
                                    } else {
                                        stringResource(R.string.settings_game_hub_scraping_progress, sp.completed + 1, sp.total, sp.currentTitle)
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (sp.total <= 1) {
                                    androidx.compose.material3.LinearWavyProgressIndicator(
                                        wavelength = 32.dp,
                                        amplitude = 0.55f,
                                        waveSpeed = 8.dp,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                } else {
                                    androidx.compose.material3.LinearWavyProgressIndicator(
                                        progress = { (sp.completed.toFloat() / sp.total.toFloat()).coerceIn(0f, 1f) },
                                        wavelength = 32.dp,
                                        amplitude = { 0.55f },
                                        waveSpeed = 8.dp,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }
                    }
                    if (rp != null) {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.94f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                            shadowElevation = 6.dp,
                            modifier = Modifier
                                .widthIn(min = 220.dp, max = 380.dp)
                                .clickable {
                                    initialSettingsSection = PocketHubSettingsSection.RETROACHIEVEMENTS
                                    showHubSettings = true
                                }
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                            ) {
                                Text(
                                    text = stringResource(
                                        R.string.pocket_hub_ra_scan_progress,
                                        rp.completed,
                                        rp.total.coerceAtLeast(1),
                                        rp.currentTitle,
                                        rp.matchedCount
                                    ),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                androidx.compose.material3.LinearWavyProgressIndicator(
                                    progress = { if (rp.total > 0) (rp.completed.toFloat() / rp.total.toFloat()).coerceIn(0f, 1f) else 0f },
                                    wavelength = 32.dp,
                                    amplitude = { 0.55f },
                                    waveSpeed = 8.dp,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }
            }

            manualViewerGame?.let { mg ->
                mg.manualUri?.takeIf { it.isNotBlank() }?.let { uri ->
                    GameManualViewerOverlay(
                        game = mg,
                        manualUri = uri,
                        onDismiss = { manualViewerGame = null }
                    )
                }
            }

            AnimatedVisibility(
                visible = showHubSettings,
                enter = if (animationsEnabled) {
                    slideInVertically(
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        ),
                        initialOffsetY = { it }
                    ) + fadeIn(animationSpec = motionScheme.defaultEffectsSpec())
                } else EnterTransition.None,
                exit = if (animationsEnabled) {
                    slideOutVertically(
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = Spring.StiffnessMedium
                        ),
                        targetOffsetY = { it }
                    ) + fadeOut(animationSpec = motionScheme.fastEffectsSpec())
                } else ExitTransition.None
            ) {
                GameHubSettingsScreen(
                    prefs = prefs,
                    isDualScreenActive = hardwareDual,
                    usingGamepad = gamepadDispatcher?.usingGamepad == true,
                    gamepadHintBottomInset = gamepadHintBottomInset,
                    initialSection = initialSettingsSection,
                    onRegisterActionHandler = { settingsActionHandler = it },
                    onPullFractionChange = { frac -> hubSettingsPullFraction = frac },
                    onLaunchTour = {
                        showHubSettings = false
                        initialSettingsSection = null
                        showTour = true
                    },
                    onBack = {
                        showHubSettings = false
                        initialSettingsSection = null
                    }
                )
            }
        }
    }

    contextMenuTarget?.let { (targetCol, targetBounds) ->
        SystemContextMenuDialog(
            collection = targetCol,
            anchorBounds = targetBounds,
            hasCustomOrder = prefs.gameHubCustomSystemOrder.isNotEmpty(),
            targetScreenKey = screenKey,
            onOpen = {
                val idx = collections.indexOfFirst { it.key == targetCol.key }
                if (idx >= 0) {
                    lastSystemScrollIndex[0] = idx
                    lastSystemScrollViewMode[0] = systemViewMode
                    activeCollectionIndex = idx
                    focusedGameIndex = 0
                    currentStep = GameHubStep.GAMES
                }
            },
            onEditSmartCollection = { smartCol ->
                editingSmartCollection = smartCol
            },
            onHide = {
                LauncherSettings.setGameHubSystemHidden(context, targetCol.key, true)
            },
            onResetOrder = {
                LauncherSettings.setGameHubCustomSystemOrder(context, emptyList())
            },
            onDismiss = { contextMenuTarget = null }
        )
    }

    editingSmartCollection?.let { targetSmart ->
        SmartCollectionEditorDialog(
            existing = targetSmart,
            allGames = visibleGames,
            onSaved = { editingSmartCollection = null },
            onDismiss = { editingSmartCollection = null }
        )
    }

    if (showFilterDialog) {
        GameHubFilterDialog(
            currentFilter = gameFilter,
            availableGenres = availableGenres,
            onApply = { next ->
                gameFilter = next
                focusedGameIndex = 0
            },
            onDismiss = { showFilterDialog = false }
        )
    }

    val optionsGame = optionsGameId?.let { id -> visibleGames.firstOrNull { it.id == id } }
    if (optionsGame != null) {
        GameOptionsDialog(
            game = optionsGame,
            isDualScreenActive = hardwareDual,
            targetScreenKey = screenKey,
            onPlay = { launchGame(optionsGame, false) },
            onPlayOpposite = { launchGame(optionsGame, true) },
            onDismiss = { optionsGameId = null }
        )
    }

    discPickerTarget?.let { (multiGame, onOpp) ->
        GameDiscPickerDialog(
            game = multiGame,
            lastPlayedDiscUri = remember(multiGame.id) { GameLibraryRepository.getLastDiscUri(context, multiGame.id) },
            onSelectDisc = { disc ->
                discPickerTarget = null
                GameLibraryRepository.setLastDiscUri(context, multiGame.id, disc.romUri)
                launchEntryDirect(multiGame.copy(romUri = disc.romUri, fileName = disc.fileName), onOpp)
            },
            onDismiss = { discPickerTarget = null }
        )
    }

    if (showTour && isActivePage) {
        GameHubWelcomeTour(
            prefs = prefs,
            screenKey = screenKey,
            isDualScreenActive = isDualScreenActive,
            onFinish = {
                showTour = false
                LauncherSettings.setGameHubTourCompleted(context, true)
            }
        )
    }
    }
}
