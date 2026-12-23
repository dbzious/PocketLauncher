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
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
    primaryDisplayId: Int,
    secondaryDisplayId: Int?,
    gamepadHintBottomInset: Dp = 0.dp,
    gamepadDispatcher: GamepadDispatcher? = null,
    isActivePage: Boolean = true,
    onRequestFocusOppositeDisplay: () -> Unit = {},
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val libraryState by GameLibraryRepository.state.collectAsState()
    val customCollections by GameLibraryRepository.customCollections.collectAsState()
    val hiddenGameIds by GameLibraryRepository.hiddenGameIds.collectAsState()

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
    var searchQuery by remember { mutableStateOf("") }
    var optionsGameId by remember { mutableStateOf<String?>(null) }
    var showHubSettings by remember { mutableStateOf(false) }
    var settingsActionHandler by remember { mutableStateOf<((GamepadAction) -> Boolean)?>(null) }
    var showTour by remember(prefs.gameHubTourCompleted) {
        mutableStateOf(!prefs.gameHubTourCompleted)
    }

    val systemViewMode = GameHubViewMode.fromName(prefs.gameHubSystemViewMode)

    val visibleGames = remember(libraryState.games, hiddenGameIds, prefs.gameHubShowAndroidGames) {
        libraryState.games.filter { g ->
            g.id !in hiddenGameIds && (prefs.gameHubShowAndroidGames || g.systemId != GameSystem.ANDROID.id)
        }
    }

    val collections = remember(visibleGames, customCollections, prefs.gameHubShowEmptySystems, prefs.gameHubShowAndroidGames) {
        val counts = visibleGames.groupingBy { it.systemId }.eachCount()
        buildList {
            add(GameHubCollection.All)
            add(GameHubCollection.Favorites)
            add(GameHubCollection.Recents)
            customCollections.forEach { add(GameHubCollection.Custom(it)) }
            GameSystem.entries.forEach { sys ->
                if (sys == GameSystem.ANDROID && !prefs.gameHubShowAndroidGames) return@forEach
                if (prefs.gameHubShowEmptySystems || (counts[sys.id] ?: 0) > 0) {
                    add(GameHubCollection.System(sys))
                }
            }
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

    val filteredGames = remember(visibleGames, activeCollection, prefs.gameHubFavoritesFirst, searchQuery) {
        val base = gamesForCollection(activeCollection, visibleGames)
        val q = searchQuery.trim().lowercase(Locale.ROOT)
        val searched = if (q.isEmpty()) base else base.filter { it.cleanTitle.lowercase(Locale.ROOT).contains(q) }
        if (activeCollection is GameHubCollection.Recents) {
            searched
        } else {
            GameLibraryUtils.sortGamesAlphabetically(searched, favoritesFirst = prefs.gameHubFavoritesFirst)
        }
    }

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
            activeCollectionIndex = next
            focusedGameIndex = 0
        }
    }

    val launchGame: (GameEntry, Boolean) -> Unit = { game, onOpposite ->
        val isSecondary = screenKey == "secondary"
        val targetDisplayId = if (isDualScreenActive && secondaryDisplayId != null) {
            if (onOpposite) {
                if (isSecondary) primaryDisplayId else secondaryDisplayId
            } else {
                if (isSecondary) secondaryDisplayId else primaryDisplayId
            }
        } else {
            primaryDisplayId
        }
        val preferredPkg = prefs.gameHubSystemEmulators[game.systemId]
        val raCore = prefs.gameHubRetroArchCores[game.systemId]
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
            if (isDualScreenActive && targetDisplayId == primaryDisplayId) {
                GameLibraryRepository.onGameLaunchedOnTop(game, prefs.gameHubAutoDimBottomOnLaunch)
            }
            if (prefs.hapticEnabled) {
                view.performHapticFeedback(HapticFeedbackConstants.CONFIRM)
            }
        }
    }

    BackHandler(enabled = isActivePage) {
        when {
            showTour -> {
                showTour = false
                LauncherSettings.setGameHubTourCompleted(context, true)
            }
            showHubSettings -> showHubSettings = false
            optionsGameId != null -> optionsGameId = null
            currentStep == GameHubStep.GAMES && searchQuery.isNotEmpty() -> searchQuery = ""
            currentStep == GameHubStep.GAMES -> currentStep = GameHubStep.SYSTEMS
            else -> onClose()
        }
    }

    SideEffect {
        if (isActivePage && gamepadDispatcher != null) {
            gamepadDispatcher.rawKeyHandler = { event ->
                when {
                    !showTour && isDualScreenActive && event.keyCode == KeyEvent.KEYCODE_BUTTON_Y -> {
                        if (event.action == KeyEvent.ACTION_UP) {
                            optionsGameId = null
                            showHubSettings = false
                            GameLibraryRepository.requestSwapToOpposite(
                                currentScreenKey = screenKey,
                                stepName = currentStep.name,
                                collectionKey = activeCollection.key,
                                gameId = filteredGames.getOrNull(safeGameIndex)?.id
                            )
                            onRequestFocusOppositeDisplay()
                        }
                        true
                    }
                    !showTour && !showHubSettings && event.keyCode == KeyEvent.KEYCODE_BUTTON_START -> {
                        if (event.action == KeyEvent.ACTION_UP) {
                            if (optionsGameId != null) {
                                optionsGameId = null
                            } else if (currentStep == GameHubStep.GAMES) {
                                filteredGames.getOrNull(safeGameIndex)?.let { optionsGameId = it.id }
                            } else {
                                showHubSettings = true
                            }
                        }
                        true
                    }
                    else -> false
                }
            }

            gamepadDispatcher.hints = when {
                showTour -> listOf(
                    GamepadHint(GamepadAction.DPAD_UP, R.string.gamepad_hint_navigate),
                    GamepadHint(GamepadAction.ACTIVATE_PRIMARY, R.string.gamepad_hint_select),
                    GamepadHint(GamepadAction.BACK, R.string.gamepad_hint_back)
                )
                showHubSettings -> listOf(
                    GamepadHint(GamepadAction.DPAD_UP, R.string.gamepad_hint_navigate),
                    GamepadHint(GamepadAction.PREV_PAGE, R.string.game_hub_settings_tab_hint),
                    GamepadHint(GamepadAction.ACTIVATE_PRIMARY, R.string.gamepad_hint_select),
                    GamepadHint(GamepadAction.BACK, R.string.gamepad_hint_back)
                )
                optionsGameId != null -> listOf(
                    GamepadHint(GamepadAction.DPAD_UP, R.string.gamepad_hint_navigate),
                    GamepadHint(GamepadAction.ACTIVATE_PRIMARY, R.string.gamepad_hint_select),
                    GamepadHint(GamepadAction.CONTEXT_MENU, R.string.game_hub_favorite_toggle),
                    GamepadHint(GamepadAction.BACK, R.string.gamepad_hint_back)
                )
                currentStep == GameHubStep.SYSTEMS -> listOf(
                    GamepadHint(GamepadAction.DPAD_LEFT, R.string.gamepad_hint_navigate),
                    GamepadHint(GamepadAction.ACTIVATE_PRIMARY, R.string.gamepad_hint_select),
                    GamepadHint(
                        GamepadAction.CONTEXT_MENU,
                        if (isDualScreenActive) R.string.pocket_hub_swap_screens_hint else R.string.game_hub_view_mode_hint,
                        buttonOverride = GamepadButton.Y
                    ),
                    GamepadHint(GamepadAction.TOGGLE_SETTINGS, R.string.game_hub_settings_hint, buttonOverride = GamepadButton.START),
                    GamepadHint(GamepadAction.BACK, R.string.gamepad_hint_back)
                )
                else -> buildList {
                    add(GamepadHint(GamepadAction.DPAD_UP, R.string.gamepad_hint_navigate))
                    if (filteredGames.isNotEmpty()) {
                        add(GamepadHint(GamepadAction.ACTIVATE_PRIMARY, R.string.game_hub_play))
                        if (isDualScreenActive) {
                            add(GamepadHint(GamepadAction.ACTIVATE_OPPOSITE, R.string.gamepad_hint_opposite))
                        }
                        add(
                            GamepadHint(
                                GamepadAction.CONTEXT_MENU,
                                if (isDualScreenActive) R.string.pocket_hub_swap_screens_hint else R.string.game_hub_favorite_hint,
                                buttonOverride = GamepadButton.Y
                            )
                        )
                        add(GamepadHint(GamepadAction.TOGGLE_SETTINGS, R.string.game_hub_options_hint, buttonOverride = GamepadButton.START))
                    }
                    add(GamepadHint(GamepadAction.PREV_PAGE, R.string.game_hub_switch_system_hint))
                    add(GamepadHint(GamepadAction.BACK, R.string.gamepad_hint_back))
                }
            }

            gamepadDispatcher.handler = { action ->
                when {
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
                    optionsGameId != null -> false
                    action == GamepadAction.TOGGLE_SETTINGS -> {
                        showHubSettings = true
                        true
                    }
                    currentStep == GameHubStep.SYSTEMS -> {
                        when (action) {
                            GamepadAction.BACK -> {
                                onClose()
                                true
                            }
                            GamepadAction.PREV_PAGE -> {
                                if (safeCollectionIndex == 0) onClose() else switchCollectionDelta(-1)
                                true
                            }
                            GamepadAction.NEXT_PAGE -> {
                                switchCollectionDelta(1)
                                true
                            }
                            GamepadAction.CONTEXT_MENU -> {
                                if (isDualScreenActive) {
                                    GameLibraryRepository.requestSwapToOpposite(
                                        currentScreenKey = screenKey,
                                        stepName = currentStep.name,
                                        collectionKey = activeCollection.key,
                                        gameId = filteredGames.getOrNull(safeGameIndex)?.id
                                    )
                                } else {
                                    val nextMode = GameHubNavigation.nextViewMode(systemViewMode)
                                    LauncherSettings.setGameHubSystemViewMode(context, nextMode.name)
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
                                when (systemViewMode) {
                                    GameHubViewMode.GRID -> {
                                        activeCollectionIndex = GameHubNavigation.moveGridIndex(activeCollectionIndex, collections.size, systemGridColumns, -1, 0)
                                        focusedGameIndex = 0
                                    }
                                    GameHubViewMode.LIST -> switchCollectionDelta(-1)
                                    GameHubViewMode.CAROUSEL -> Unit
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
                    else -> {
                        when (action) {
                            GamepadAction.BACK -> {
                                if (searchQuery.isNotEmpty()) {
                                    searchQuery = ""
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
                            GamepadAction.DPAD_UP -> {
                                if (filteredGames.isNotEmpty()) {
                                    focusedGameIndex = (focusedGameIndex - 1).coerceAtLeast(0)
                                }
                                true
                            }
                            GamepadAction.DPAD_DOWN -> {
                                if (filteredGames.isNotEmpty()) {
                                    focusedGameIndex = (focusedGameIndex + 1).coerceAtMost(filteredGames.lastIndex)
                                }
                                true
                            }
                            GamepadAction.DPAD_LEFT -> {
                                if (filteredGames.isNotEmpty()) {
                                    focusedGameIndex = GameHubNavigation.nextAlphabeticalJumpIndex(filteredGames, safeGameIndex, forward = false)
                                }
                                true
                            }
                            GamepadAction.DPAD_RIGHT -> {
                                if (filteredGames.isNotEmpty()) {
                                    focusedGameIndex = GameHubNavigation.nextAlphabeticalJumpIndex(filteredGames, safeGameIndex, forward = true)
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
                                    GameLibraryRepository.requestSwapToOpposite(
                                        currentScreenKey = screenKey,
                                        stepName = currentStep.name,
                                        collectionKey = activeCollection.key,
                                        gameId = filteredGames.getOrNull(safeGameIndex)?.id
                                    )
                                } else {
                                    filteredGames.getOrNull(safeGameIndex)?.let {
                                        GameLibraryRepository.toggleFavorite(context, it.id)
                                    }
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

    val animationsEnabled = LocalAnimationsEnabled.current

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = androidx.compose.ui.graphics.Color.Transparent
    ) {
        Box(
            modifier = Modifier.fillMaxSize()
        ) {
            val motionScheme = MaterialTheme.motionScheme
            AnimatedContent(
                targetState = currentStep,
                modifier = Modifier.fillMaxSize(),
                transitionSpec = {
                    if (!animationsEnabled) {
                        EnterTransition.None togetherWith ExitTransition.None
                    } else {
                        val goingForward = targetState == GameHubStep.GAMES
                        val spatial = motionScheme.defaultSpatialSpec<androidx.compose.ui.unit.IntOffset>()
                        val scaleSpec = motionScheme.defaultSpatialSpec<Float>()
                        val effects = motionScheme.fastEffectsSpec<Float>()
                        val enter = slideInHorizontally(
                            animationSpec = spatial,
                            initialOffsetX = { if (goingForward) (it * 0.14f).toInt() else -(it * 0.14f).toInt() }
                        ) + scaleIn(
                            animationSpec = scaleSpec,
                            initialScale = if (goingForward) 0.96f else 1.03f
                        ) + fadeIn(effects)
                        val exit = slideOutHorizontally(
                            animationSpec = motionScheme.fastSpatialSpec(),
                            targetOffsetX = { if (goingForward) -(it * 0.08f).toInt() else (it * 0.08f).toInt() }
                        ) + scaleOut(
                            animationSpec = motionScheme.fastSpatialSpec(),
                            targetScale = if (goingForward) 0.97f else 0.96f
                        ) + fadeOut(effects)
                        enter togetherWith exit
                    }
                },
                label = "gameHubStepTransition"
            ) { step ->
                when (step) {
                    GameHubStep.SYSTEMS -> {
                        GameHubSystemSelector(
                            collections = collections,
                            allGames = visibleGames,
                            selectedIndex = safeCollectionIndex,
                            viewMode = systemViewMode,
                            prefs = prefs,
                            isScanning = libraryState.isScanning,
                            usingGamepad = gamepadDispatcher?.usingGamepad == true,
                            bottomContentPadding = gamepadHintBottomInset,
                            onViewModeChange = { mode ->
                                LauncherSettings.setGameHubSystemViewMode(context, mode.name)
                            },
                            onGridColumnsChange = { systemGridColumns = it },
                            onSelectIndex = { idx ->
                                activeCollectionIndex = idx
                                focusedGameIndex = 0
                            },
                            onOpenCollection = { idx ->
                                activeCollectionIndex = idx
                                focusedGameIndex = 0
                                currentStep = GameHubStep.GAMES
                            },
                            onRescan = { scope.launch { GameLibraryRepository.rescan(context) } },
                            onOpenSettings = { showHubSettings = true }
                        )
                    }
                    GameHubStep.GAMES -> {
                        GameHubGameExplorer(
                            activeCollection = activeCollection,
                            games = filteredGames,
                            focusedIndex = safeGameIndex,
                            searchQuery = searchQuery,
                            favoritesFirst = prefs.gameHubFavoritesFirst,
                            prefs = prefs,
                            isDualScreenActive = isDualScreenActive,
                            usingGamepad = gamepadDispatcher?.usingGamepad == true,
                            rightStickY = gamepadDispatcher?.rightStickY ?: 0f,
                            bottomContentPadding = gamepadHintBottomInset,
                            canSwitchPrev = safeCollectionIndex > 0,
                            canSwitchNext = safeCollectionIndex < collections.lastIndex,
                            onSearchQueryChange = {
                                searchQuery = it
                                focusedGameIndex = 0
                            },
                            onFavoritesFirstChange = {
                                LauncherSettings.setGameHubFavoritesFirst(context, it)
                            },
                            onSwitchPrevCollection = { switchCollectionDelta(-1) },
                            onSwitchNextCollection = { switchCollectionDelta(1) },
                            onFocusGame = { focusedGameIndex = it },
                            onPlayGame = { launchGame(it, false) },
                            onOpenGameOptions = { optionsGameId = it.id },
                            onToggleFavorite = { GameLibraryRepository.toggleFavorite(context, it.id) },
                            onScrapeGame = { target ->
                                scope.launch {
                                    val ok = GameScraper.scrapeGame(context, target)
                                    Toast.makeText(
                                        context,
                                        context.getString(if (ok) R.string.game_hub_scrape_done else R.string.game_hub_scrape_failed),
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            },
                            onBackToSystems = { currentStep = GameHubStep.SYSTEMS },
                            onOpenSettings = { showHubSettings = true }
                        )
                    }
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
                    isDualScreenActive = isDualScreenActive,
                    usingGamepad = gamepadDispatcher?.usingGamepad == true,
                    gamepadHintBottomInset = gamepadHintBottomInset,
                    onRegisterActionHandler = { settingsActionHandler = it },
                    onLaunchTour = {
                        showHubSettings = false
                        showTour = true
                    },
                    onBack = { showHubSettings = false }
                )
            }
        }
    }

    val optionsGame = optionsGameId?.let { id -> visibleGames.firstOrNull { it.id == id } }
    if (optionsGame != null) {
        GameOptionsDialog(
            game = optionsGame,
            isDualScreenActive = isDualScreenActive,
            onPlay = { launchGame(optionsGame, false) },
            onPlayOpposite = { launchGame(optionsGame, true) },
            onDismiss = { optionsGameId = null }
        )
    }

    if (showTour) {
        GameHubWelcomeTour(
            prefs = prefs,
            isDualScreenActive = isDualScreenActive,
            onFinish = {
                showTour = false
                LauncherSettings.setGameHubTourCompleted(context, true)
            }
        )
    }
}
