package com.pocketlauncher.ui.search

import android.view.KeyEvent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shop
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.compose.ui.zIndex
import com.pocketlauncher.R
import com.pocketlauncher.data.AppInfo
import com.pocketlauncher.data.IconPackManager
import com.pocketlauncher.data.IconShape
import com.pocketlauncher.data.games.GameEntry
import com.pocketlauncher.data.games.GameLibraryRepository
import com.pocketlauncher.data.games.GameLibraryUtils
import com.pocketlauncher.data.games.GameSystem
import com.pocketlauncher.data.games.RetroAchievementsService
import com.pocketlauncher.data.games.RetroAchievementsSummary
import com.pocketlauncher.input.GamepadAction
import com.pocketlauncher.input.GamepadButton
import com.pocketlauncher.input.GamepadDispatcher
import com.pocketlauncher.input.GamepadHint
import com.pocketlauncher.ui.components.composeMaterialPolygonShape
import com.pocketlauncher.ui.components.drawerSurfaceColor
import com.pocketlauncher.ui.components.etchedGlass
import com.pocketlauncher.ui.components.verticalFade
import com.pocketlauncher.ui.games.GameSystemBadgeMini
import com.pocketlauncher.ui.games.RemoteOrLocalImage
import com.pocketlauncher.ui.home.clipIconShape
import com.pocketlauncher.ui.home.scaleForIconShape
import com.pocketlauncher.ui.theme.LocalAnimationsEnabled
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private sealed class SpotlightRow {
    data class Header(val id: String, val icon: ImageVector, val title: String) : SpotlightRow()
    data class GameRow(val flatIndex: Int, val game: GameEntry) : SpotlightRow()
    data class RecentAppsGridRow(val startFlatIndex: Int, val apps: List<AppInfo>) : SpotlightRow()
    data class AppRow(val flatIndex: Int, val app: AppInfo) : SpotlightRow()
    data class QuickActionsRow(val webFlatIndex: Int, val playFlatIndex: Int) : SpotlightRow()
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalFoundationApi::class)
@Composable
fun UniversalSearchOverlay(
    visibleGames: List<GameEntry>,
    includeGames: Boolean,
    apps: List<AppInfo>,
    favoriteAppComponents: Set<String>,
    recentAppComponents: List<String>,
    iconPackPackage: String?,
    iconShape: IconShape,
    drawerTransparency: Float = 0.22f,
    isDualScreenActive: Boolean,
    usingGamepad: Boolean,
    bottomInset: Dp = 0.dp,
    standaloneGamepadDispatcher: GamepadDispatcher,
    onPullFractionChange: (Float) -> Unit = {},
    onFocusedGameChange: (GameEntry?) -> Unit = {},
    onLaunchGame: (GameEntry, Boolean) -> Unit,
    onOpenGameOptions: (GameEntry) -> Unit,
    onLaunchApp: (AppInfo, Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme
    val animationsEnabled = LocalAnimationsEnabled.current
    val raSummaries by RetroAchievementsService.summariesByGameId.collectAsState()
    val packVersion by IconPackManager.packVersion.collectAsState()
    val materialBgColor = colors.primaryContainer.toArgb()

    val searchFocusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current
    val listState = rememberLazyListState()
    val searchScope = rememberCoroutineScope()

    var query by remember { mutableStateOf("") }
    var focusedFlatIndex by remember { mutableIntStateOf(0) }

    val searchResult = remember(
        query,
        visibleGames,
        includeGames,
        apps,
        favoriteAppComponents,
        recentAppComponents
    ) {
        UniversalSearchEngine.search(
            query = query,
            games = visibleGames,
            apps = apps,
            includeGames = includeGames,
            favoriteAppComponents = favoriteAppComponents,
            recentAppComponents = recentAppComponents
        )
    }

    val flatItems = remember(searchResult, query) {
        UniversalSearchEngine.flattenForNavigation(searchResult, query)
    }

    val safeFocus = if (flatItems.isEmpty()) 0 else focusedFlatIndex.coerceIn(0, flatItems.lastIndex)
    if (safeFocus != focusedFlatIndex) focusedFlatIndex = safeFocus
    val focusedItem = flatItems.getOrNull(safeFocus)

    val gamesHeaderLabel = if (searchResult.isQuerying) {
        stringResource(R.string.universal_search_section_games_count, searchResult.games.size)
    } else {
        stringResource(R.string.universal_search_recent_games)
    }
    val appsHeaderLabel = if (searchResult.isQuerying) {
        stringResource(R.string.universal_search_section_apps_count, searchResult.apps.size)
    } else {
        stringResource(R.string.universal_search_recent_apps)
    }
    val quickActionsHeaderLabel = stringResource(R.string.universal_search_section_more)

    val displayRows = remember(searchResult, query, gamesHeaderLabel, appsHeaderLabel, quickActionsHeaderLabel) {
        buildList {
            var flatIdx = 0
            if (searchResult.games.isNotEmpty()) {
                add(
                    SpotlightRow.Header(
                        id = "hdr_games",
                        icon = if (searchResult.isQuerying) Icons.Rounded.SportsEsports else Icons.Rounded.History,
                        title = gamesHeaderLabel
                    )
                )
                searchResult.games.forEach { game ->
                    add(SpotlightRow.GameRow(flatIdx++, game))
                }
            }
            if (searchResult.apps.isNotEmpty()) {
                add(
                    SpotlightRow.Header(
                        id = "hdr_apps",
                        icon = Icons.Rounded.Apps,
                        title = appsHeaderLabel
                    )
                )
                if (!searchResult.isQuerying) {
                    add(SpotlightRow.RecentAppsGridRow(startFlatIndex = flatIdx, apps = searchResult.apps))
                    flatIdx += searchResult.apps.size
                } else {
                    searchResult.apps.forEach { app ->
                        add(SpotlightRow.AppRow(flatIdx++, app))
                    }
                }
            }
            if (query.trim().isNotEmpty()) {
                add(
                    SpotlightRow.Header(
                        id = "hdr_actions",
                        icon = Icons.Rounded.Public,
                        title = quickActionsHeaderLabel
                    )
                )
                add(SpotlightRow.QuickActionsRow(webFlatIndex = flatIdx, playFlatIndex = flatIdx + 1))
            }
        }
    }

    val sectionStartIndices = remember(searchResult, query) {
        buildList {
            var cursor = 0
            if (searchResult.games.isNotEmpty()) {
                add(cursor)
                cursor += searchResult.games.size
            }
            if (searchResult.apps.isNotEmpty()) {
                add(cursor)
                cursor += searchResult.apps.size
            }
            if (query.trim().isNotEmpty()) {
                add(cursor)
            }
        }
    }

    LaunchedEffect(query) {
        focusedFlatIndex = 0
        listState.scrollToItem(0)
    }

    LaunchedEffect(focusedItem) {
        onFocusedGameChange((focusedItem as? UniversalSearchItem.Game)?.entry)
    }

    val smoothSpring = remember { spring<Float>(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 220f) }
    LaunchedEffect(safeFocus, displayRows.size) {
        if (displayRows.isEmpty()) return@LaunchedEffect
        val rowIdx = displayRows.indexOfFirst { row ->
            when (row) {
                is SpotlightRow.GameRow -> row.flatIndex == safeFocus
                is SpotlightRow.RecentAppsGridRow -> safeFocus in row.startFlatIndex until (row.startFlatIndex + row.apps.size)
                is SpotlightRow.AppRow -> row.flatIndex == safeFocus
                is SpotlightRow.QuickActionsRow -> safeFocus == row.webFlatIndex || safeFocus == row.playFlatIndex
                is SpotlightRow.Header -> false
            }
        }
        if (rowIdx < 0) return@LaunchedEffect
        val info = listState.layoutInfo
        val viewportHeight = info.viewportEndOffset - info.viewportStartOffset
        if (viewportHeight <= 0) return@LaunchedEffect
        val viewportCenter = info.viewportStartOffset + viewportHeight / 2
        val target = info.visibleItemsInfo.firstOrNull { it.index == rowIdx }
        if (target == null) {
            val estSize = info.visibleItemsInfo.firstOrNull()?.size ?: 84
            listState.scrollToItem(rowIdx, -((viewportHeight - estSize) / 2).coerceAtLeast(0))
        } else {
            val itemCenter = target.offset + target.size / 2
            val delta = itemCenter - viewportCenter
            if (kotlin.math.abs(delta) > target.size / 3) {
                if (!animationsEnabled || kotlin.math.abs(delta) > viewportHeight * 0.9f) {
                    listState.scrollBy(delta.toFloat())
                } else {
                    listState.animateScrollBy(delta.toFloat(), animationSpec = smoothSpring)
                }
            }
        }
    }

    fun activateItem(item: UniversalSearchItem?, onOpposite: Boolean) {
        if (item == null) return
        keyboardController?.hide()
        when (item) {
            is UniversalSearchItem.Game -> {
                onLaunchGame(item.entry, onOpposite && isDualScreenActive)
                onDismiss()
            }
            is UniversalSearchItem.App -> {
                onLaunchApp(item.info, onOpposite && isDualScreenActive)
                onDismiss()
            }
            is UniversalSearchItem.QuickAction -> {
                when (item.type) {
                    UniversalSearchActionType.WEB_SEARCH -> UniversalSearchIntents.launchWebSearch(context, query)
                    UniversalSearchActionType.PLAY_STORE -> UniversalSearchIntents.launchPlayStoreSearch(context, query)
                }
                onDismiss()
            }
        }
    }

    fun jumpSection(delta: Int) {
        if (sectionStartIndices.size <= 1) return
        val currentSec = sectionStartIndices.indexOfLast { it <= safeFocus }.coerceAtLeast(0)
        val nextSec = (currentSec + delta).coerceIn(0, sectionStartIndices.lastIndex)
        focusedFlatIndex = sectionStartIndices[nextSec]
    }

    val hints = remember(isDualScreenActive, focusedItem, sectionStartIndices.size) {
        buildList {
            if (focusedItem != null) {
                val primaryLabel = when (focusedItem) {
                    is UniversalSearchItem.Game -> R.string.game_hub_play
                    else -> R.string.gamepad_hint_open
                }
                add(GamepadHint(GamepadAction.ACTIVATE_PRIMARY, primaryLabel))
                if (isDualScreenActive && focusedItem !is UniversalSearchItem.QuickAction) {
                    add(
                        GamepadHint(
                            GamepadAction.ACTIVATE_OPPOSITE,
                            R.string.pocket_hub_bottom_screen_hint,
                            buttonOverride = GamepadButton.A,
                            isHoldOverride = true
                        )
                    )
                }
                if (focusedItem is UniversalSearchItem.Game) {
                    add(
                        GamepadHint(
                            GamepadAction.TOGGLE_SETTINGS,
                            R.string.game_hub_options_hint,
                            buttonOverride = GamepadButton.START
                        )
                    )
                }
            }
            if (sectionStartIndices.size > 1) {
                add(GamepadHint(GamepadAction.PREV_PAGE, R.string.universal_search_hint_section))
            }
            add(GamepadHint(GamepadAction.BACK, R.string.gamepad_hint_close))
        }
    }

    val aHoldJob = remember { arrayOf<Job?>(null) }
    val aHoldTriggered = remember { booleanArrayOf(false) }
    val xDownInOverlay = remember { booleanArrayOf(false) }
    val startDownInOverlay = remember { booleanArrayOf(false) }

    DisposableEffect(standaloneGamepadDispatcher) {
        GameLibraryRepository.activeSearchGamepadDispatcher = standaloneGamepadDispatcher
        onDispose {
            aHoldJob[0]?.cancel()
            aHoldJob[0] = null
            if (GameLibraryRepository.activeSearchGamepadDispatcher === standaloneGamepadDispatcher) {
                GameLibraryRepository.activeSearchGamepadDispatcher = null
            }
        }
    }

    val recentAppsStart = searchResult.games.size
    val recentAppsEndExclusive = recentAppsStart + searchResult.apps.size
    val isInRecentAppsGrid = !searchResult.isQuerying &&
        searchResult.apps.isNotEmpty() &&
        safeFocus in recentAppsStart until recentAppsEndExclusive

    val handleSearchAction: (GamepadAction) -> Boolean = { action ->
        when (action) {
            GamepadAction.DPAD_UP -> {
                keyboardController?.hide()
                if (isInRecentAppsGrid) {
                    if (searchResult.games.isNotEmpty()) focusedFlatIndex = searchResult.games.lastIndex
                } else if (flatItems.isNotEmpty() && focusedFlatIndex > 0) {
                    focusedFlatIndex--
                }
                true
            }
            GamepadAction.DPAD_DOWN -> {
                keyboardController?.hide()
                if (isInRecentAppsGrid) {
                    // Bottom row when idle
                } else if (flatItems.isNotEmpty() && focusedFlatIndex < flatItems.lastIndex) {
                    focusedFlatIndex++
                }
                true
            }
            GamepadAction.DPAD_LEFT -> {
                val cur = flatItems.getOrNull(safeFocus)
                when {
                    isInRecentAppsGrid && safeFocus > recentAppsStart -> focusedFlatIndex = safeFocus - 1
                    cur is UniversalSearchItem.QuickAction && cur.type == UniversalSearchActionType.PLAY_STORE ->
                        focusedFlatIndex = (safeFocus - 1).coerceAtLeast(0)
                }
                true
            }
            GamepadAction.DPAD_RIGHT -> {
                val cur = flatItems.getOrNull(safeFocus)
                when {
                    isInRecentAppsGrid && safeFocus < recentAppsEndExclusive - 1 -> focusedFlatIndex = safeFocus + 1
                    cur is UniversalSearchItem.QuickAction && cur.type == UniversalSearchActionType.WEB_SEARCH ->
                        focusedFlatIndex = (safeFocus + 1).coerceAtMost(flatItems.lastIndex)
                }
                true
            }
            GamepadAction.PREV_PAGE -> {
                keyboardController?.hide()
                jumpSection(-1)
                true
            }
            GamepadAction.NEXT_PAGE -> {
                keyboardController?.hide()
                jumpSection(1)
                true
            }
            GamepadAction.ACTIVATE_PRIMARY -> {
                activateItem(focusedItem, onOpposite = false)
                true
            }
            GamepadAction.ACTIVATE_OPPOSITE -> {
                activateItem(focusedItem, onOpposite = true)
                true
            }
            GamepadAction.TOGGLE_SETTINGS -> {
                (focusedItem as? UniversalSearchItem.Game)?.let { onOpenGameOptions(it.entry) }
                true
            }
            GamepadAction.UNIVERSAL_SEARCH -> {
                onDismiss()
                true
            }
            GamepadAction.BACK -> {
                if (query.isNotEmpty()) {
                    query = ""
                } else {
                    onDismiss()
                }
                true
            }
            else -> true
        }
    }

    SideEffect {
        standaloneGamepadDispatcher.hints = hints
        standaloneGamepadDispatcher.handler = handleSearchAction
        standaloneGamepadDispatcher.rawKeyHandler = { event ->
            when {
                event.keyCode == KeyEvent.KEYCODE_BUTTON_X -> {
                    when (event.action) {
                        KeyEvent.ACTION_DOWN -> {
                            if (event.repeatCount == 0) xDownInOverlay[0] = true
                        }
                        KeyEvent.ACTION_UP -> {
                            // Ignore the matching ACTION_UP from the X press that just opened Spotlight.
                            if (xDownInOverlay[0]) {
                                xDownInOverlay[0] = false
                                onDismiss()
                            }
                        }
                    }
                    true
                }
                event.keyCode == KeyEvent.KEYCODE_BUTTON_START -> {
                    when (event.action) {
                        KeyEvent.ACTION_DOWN -> {
                            if (event.repeatCount == 0) startDownInOverlay[0] = true
                        }
                        KeyEvent.ACTION_UP -> {
                            if (startDownInOverlay[0]) {
                                startDownInOverlay[0] = false
                                (focusedItem as? UniversalSearchItem.Game)?.let { onOpenGameOptions(it.entry) }
                            }
                        }
                    }
                    true
                }
                (isDualScreenActive && focusedItem != null && focusedItem !is UniversalSearchItem.QuickAction ||
                    aHoldTriggered[0] || aHoldJob[0] != null) && GamepadButton.A.matchesKeyCode(event.keyCode) -> {
                    when (event.action) {
                        KeyEvent.ACTION_DOWN -> {
                            if (event.repeatCount == 0) {
                                aHoldTriggered[0] = false
                                aHoldJob[0]?.cancel()
                                aHoldJob[0] = searchScope.launch {
                                    delay(380L)
                                    aHoldTriggered[0] = true
                                    activateItem(focusedItem, onOpposite = true)
                                }
                            }
                        }
                        KeyEvent.ACTION_UP -> {
                            aHoldJob[0]?.cancel()
                            aHoldJob[0] = null
                            if (!aHoldTriggered[0]) {
                                activateItem(focusedItem, onOpposite = false)
                            }
                            aHoldTriggered[0] = false
                        }
                    }
                    true
                }
                else -> false
            }
        }
    }

    BackHandler(enabled = true) {
        if (query.isNotEmpty()) query = "" else onDismiss()
    }

    val density = LocalDensity.current
    val dismissThresholdPx = remember(density) { with(density) { 110.dp.toPx() } }
    val maxBlurFadePx = remember(density) { with(density) { 220.dp.toPx() } }
    var rawPullPx by remember { mutableStateOf(0f) }
    var isPulling by remember { mutableStateOf(false) }
    val animatedPullPx by animateFloatAsState(
        targetValue = if (isPulling) rawPullPx else 0f,
        animationSpec = if (animationsEnabled && !isPulling) spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ) else snap(),
        label = "spotlightPull"
    )
    val effectivePullPx = if (isPulling) rawPullPx else animatedPullPx
    val pullProgress = (effectivePullPx / maxBlurFadePx).coerceIn(0f, 1f)
    LaunchedEffect(pullProgress) {
        onPullFractionChange(pullProgress)
    }
    DisposableEffect(Unit) {
        onDispose { onPullFractionChange(0f) }
    }

    val searchBadgeShape = remember { composeMaterialPolygonShape(MaterialShapes.Cookie9Sided) }
    val pillSurfaceColor = drawerSurfaceColor((drawerTransparency * 0.72f).coerceIn(0.10f, 0.48f))
    val cardAlpha = (0.76f - drawerTransparency * 0.40f).coerceIn(0.42f, 0.80f)

    val listPullNestedScroll = remember(dismissThresholdPx) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (source == NestedScrollSource.UserInput && rawPullPx > 0f && available.y < 0f) {
                    val consumed = available.y.coerceAtLeast(-rawPullPx)
                    rawPullPx = (rawPullPx + consumed).coerceAtLeast(0f)
                    if (rawPullPx <= 0f) isPulling = false
                    return Offset(0f, consumed)
                }
                return Offset.Zero
            }

            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (source == NestedScrollSource.UserInput && available.y > 0f &&
                    listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset == 0
                ) {
                    isPulling = true
                    rawPullPx = (rawPullPx + available.y).coerceAtLeast(0f)
                    return Offset(0f, available.y)
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (rawPullPx > 0f) {
                    val shouldClose = rawPullPx > dismissThresholdPx || available.y > 1400f
                    isPulling = false
                    rawPullPx = 0f
                    if (shouldClose) {
                        keyboardController?.hide()
                        onDismiss()
                    }
                    return available
                }
                return Velocity.Zero
            }
        }
    }

    val dialogGamepadHandler = remember { com.pocketlauncher.input.GamepadInputHandler() }

    // Host Spotlight in a dim-free, transparent focusable Dialog on the target display so
    // Android WindowManager ALWAYS transfers global IME focus to this display (even when
    // triggered from the opposite screen on dual-screen handhelds) and opens the keyboard reliably.
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
            dismissOnBackPress = false,
            dismissOnClickOutside = false
        )
    ) {
        val dialogView = androidx.compose.ui.platform.LocalView.current
        val dialogKeyboardController = LocalSoftwareKeyboardController.current
        var searchFieldScreenCenter by remember { mutableStateOf<Offset?>(null) }

        SideEffect {
            val dialogWindow = (dialogView.parent as? DialogWindowProvider)?.window
            if (dialogWindow != null) {
                dialogWindow.clearFlags(android.view.WindowManager.LayoutParams.FLAG_DIM_BEHIND)
                dialogWindow.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(android.graphics.Color.TRANSPARENT))
                dialogWindow.setSoftInputMode(
                    android.view.WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_VISIBLE or
                        android.view.WindowManager.LayoutParams.SOFT_INPUT_ADJUST_NOTHING
                )
            }
        }

        fun isDialogImeVisible(): Boolean {
            val rootInsets = dialogView.rootWindowInsets ?: return false
            return androidx.core.view.WindowInsetsCompat
                .toWindowInsetsCompat(rootInsets, dialogView)
                .isVisible(androidx.core.view.WindowInsetsCompat.Type.ime())
        }

        fun focusDialogInput() {
            runCatching { dialogView.requestFocus() }
            runCatching { searchFocusRequester.requestFocus() }
            dialogKeyboardController?.show()
            runCatching {
                val imm = context.getSystemService(android.content.Context.INPUT_METHOD_SERVICE) as? android.view.inputmethod.InputMethodManager
                imm?.showSoftInput(dialogView, android.view.inputmethod.InputMethodManager.SHOW_IMPLICIT)
            }
        }

        LaunchedEffect(Unit) {
            delay(60L)
            focusDialogInput()
            delay(180L)
            if (!isDialogImeVisible()) {
                val pt = searchFieldScreenCenter
                val onPrimaryDisplay = dialogView.display?.displayId == android.view.Display.DEFAULT_DISPLAY
                if (onPrimaryDisplay && pt != null &&
                    com.pocketlauncher.service.SecondaryHomeAccessibilityService.tapPrimaryDisplayAt(pt.x, pt.y)
                ) {
                    delay(180L)
                }
                if (!isDialogImeVisible()) {
                    focusDialogInput()
                }
            }
        }

        // Floating full-screen Spotlight (NOT a drawer) over the live blurred wallpaper
        Box(
            contentAlignment = Alignment.TopCenter,
            modifier = Modifier
                .fillMaxSize()
                .zIndex(55f)
                .background(Color.Transparent)
                .onPreviewKeyEvent { keyEvent ->
                    val native = keyEvent.nativeKeyEvent
                    if (standaloneGamepadDispatcher.rawKeyHandler?.invoke(native) == true) {
                        if (native.action == KeyEvent.ACTION_UP) {
                            dialogGamepadHandler.releaseIfStuck(native.keyCode)
                        }
                        standaloneGamepadDispatcher.usingGamepad = true
                        true
                    } else {
                        dialogGamepadHandler.handleKeyEvent(native) { action ->
                            standaloneGamepadDispatcher.usingGamepad = true
                            handleSearchAction(action)
                        }
                    }
                }
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {
                        dialogKeyboardController?.hide()
                        onDismiss()
                    }
                )
                .windowInsetsPadding(WindowInsets.systemBars.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
                .padding(
                    start = 16.dp,
                    end = 16.dp,
                    top = 12.dp,
                    bottom = 8.dp + bottomInset
                )
        ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .widthIn(max = 780.dp)
                .fillMaxSize()
                .graphicsLayer {
                    translationY = effectivePullPx.coerceAtLeast(0f)
                    alpha = (1f - pullProgress * 0.45f).coerceIn(0.4f, 1f)
                    val s = 1f - pullProgress * 0.04f
                    scaleX = s
                    scaleY = s
                }
        ) {
            // Pull-down-to-dismiss floating Spotlight header pill
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .pointerInput(Unit) {
                        detectVerticalDragGestures(
                            onDragStart = {
                                isPulling = true
                                rawPullPx = 0f
                            },
                            onVerticalDrag = { _, dragAmount ->
                                rawPullPx = (rawPullPx + dragAmount).coerceAtLeast(0f)
                            },
                            onDragEnd = {
                                val shouldClose = rawPullPx > dismissThresholdPx
                                isPulling = false
                                rawPullPx = 0f
                                if (shouldClose) {
                                    keyboardController?.hide()
                                    onDismiss()
                                }
                            },
                            onDragCancel = {
                                isPulling = false
                                rawPullPx = 0f
                            }
                        )
                    }
            ) {
                Box(
                    modifier = Modifier
                        .width(38.dp)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(colors.onSurface.copy(alpha = 0.28f))
                )

                // Floating Material 3 Expressive frosted Search Pill (tight M3 shape badge, no border)
                Surface(
                    shape = CircleShape,
                    color = pillSurfaceColor,
                    contentColor = colors.onSurface,
                    tonalElevation = 0.dp,
                    shadowElevation = 0.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .onGloballyPositioned { coords ->
                            val loc = IntArray(2)
                            dialogView.getLocationOnScreen(loc)
                            val winPos = coords.positionInWindow()
                            searchFieldScreenCenter = Offset(
                                x = loc[0] + winPos.x + coords.size.width * 0.5f,
                                y = loc[1] + winPos.y + coords.size.height * 0.5f
                            )
                        }
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = { focusDialogInput() }
                        )
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        colors.primary.copy(alpha = 0.14f),
                                        Color.Transparent,
                                        colors.tertiary.copy(alpha = 0.10f)
                                    )
                                )
                            )
                            .then(etchedGlass())
                            .padding(start = 3.dp, end = 8.dp, top = 2.dp, bottom = 2.dp)
                    ) {
                        Surface(
                            shape = searchBadgeShape,
                            color = colors.primaryContainer.copy(alpha = 0.94f),
                            modifier = Modifier.size(46.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Search,
                                    contentDescription = null,
                                    tint = colors.onPrimaryContainer,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                        Box(
                            contentAlignment = Alignment.CenterStart,
                            modifier = Modifier.weight(1f)
                        ) {
                            if (query.isEmpty()) {
                                Text(
                                    text = stringResource(R.string.universal_search_widget_label),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.onSurfaceVariant.copy(alpha = 0.70f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            BasicTextField(
                                value = query,
                                onValueChange = { query = it },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.titleMedium.copy(color = colors.onSurface),
                                cursorBrush = SolidColor(colors.primary),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                keyboardActions = KeyboardActions(
                                    onSearch = {
                                        if (focusedItem != null) {
                                            activateItem(focusedItem, onOpposite = false)
                                        } else if (query.isNotBlank()) {
                                            UniversalSearchIntents.launchWebSearch(context, query)
                                            onDismiss()
                                        }
                                    }
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .focusRequester(searchFocusRequester)
                            )
                        }
                        if (query.isNotEmpty()) {
                            IconButton(
                                onClick = { query = "" },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = stringResource(R.string.action_clear),
                                    tint = colors.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        } else {
                            IconButton(
                                onClick = onDismiss,
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = stringResource(R.string.action_close),
                                    tint = colors.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Floating Material 3 Expressive Rows (Rich ROM banner cards -> Clean App rows -> Web & Play Store pills)
            if (displayRows.isEmpty()) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    Surface(
                        shape = RoundedCornerShape(26.dp),
                        color = colors.surfaceContainerHigh.copy(alpha = cardAlpha)
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .then(etchedGlass())
                                .padding(horizontal = 28.dp, vertical = 22.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = null,
                                tint = colors.onSurfaceVariant.copy(alpha = 0.65f),
                                modifier = Modifier.size(32.dp)
                            )
                            Text(
                                text = stringResource(R.string.universal_search_no_results),
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(start = 6.dp, end = 6.dp, top = 6.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .nestedScroll(listPullNestedScroll)
                        .verticalFade(listState)
                ) {
                    items(
                        count = displayRows.size,
                        key = { idx ->
                            when (val row = displayRows[idx]) {
                                is SpotlightRow.Header -> row.id
                                is SpotlightRow.GameRow -> "g_${row.game.id}"
                                is SpotlightRow.RecentAppsGridRow -> "recent_apps_grid"
                                is SpotlightRow.AppRow -> "a_${row.app.componentKey}"
                                is SpotlightRow.QuickActionsRow -> "quick_actions"
                            }
                        }
                    ) { idx ->
                        when (val row = displayRows[idx]) {
                            is SpotlightRow.Header -> {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = if (idx == 0) 2.dp else 8.dp, bottom = 2.dp)
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = colors.surfaceContainerHigh.copy(alpha = (cardAlpha * 0.85f).coerceIn(0.35f, 0.72f))
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            modifier = Modifier
                                                .then(etchedGlass())
                                                .padding(horizontal = 12.dp, vertical = 5.dp)
                                        ) {
                                            Icon(
                                                imageVector = row.icon,
                                                contentDescription = null,
                                                tint = colors.primary,
                                                modifier = Modifier.size(15.dp)
                                            )
                                            Text(
                                                text = row.title,
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.SemiBold,
                                                color = colors.onSurface
                                            )
                                        }
                                    }
                                }
                            }

                            is SpotlightRow.GameRow -> {
                                val selected = row.flatIndex == safeFocus
                                val raSummary = raSummaries[row.game.id]
                                SpotlightRichGameRow(
                                    game = row.game,
                                    raSummary = raSummary,
                                    cardAlpha = cardAlpha,
                                    isSelected = selected,
                                    showFocusRing = usingGamepad && selected,
                                    isCompleted = row.game.isBeaten(raSummary),
                                    onClick = {
                                        focusedFlatIndex = row.flatIndex
                                        activateItem(UniversalSearchItem.Game(row.game), onOpposite = false)
                                    },
                                    onLongClick = {
                                        focusedFlatIndex = row.flatIndex
                                        keyboardController?.hide()
                                        onOpenGameOptions(row.game)
                                    }
                                )
                            }

                            is SpotlightRow.RecentAppsGridRow -> {
                                Surface(
                                    shape = RoundedCornerShape(24.dp),
                                    color = colors.surfaceContainerHigh.copy(alpha = cardAlpha * 0.88f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .then(etchedGlass())
                                            .padding(horizontal = 10.dp, vertical = 10.dp)
                                    ) {
                                        row.apps.forEachIndexed { localIdx, app ->
                                            val itemFlatIdx = row.startFlatIndex + localIdx
                                            val selected = itemFlatIdx == safeFocus
                                            val iconBitmap = remember(app.componentKey, iconPackPackage, packVersion, materialBgColor) {
                                                IconPackManager.resolveIcon(app, iconPackPackage, materialBgColor)
                                            }
                                            SpotlightRecentAppIconTile(
                                                app = app,
                                                iconBitmap = iconBitmap,
                                                iconShape = iconShape,
                                                isSelected = selected,
                                                showFocusRing = usingGamepad && selected,
                                                modifier = Modifier.weight(1f),
                                                onClick = {
                                                    focusedFlatIndex = itemFlatIdx
                                                    activateItem(UniversalSearchItem.App(app), onOpposite = false)
                                                },
                                                onLongClick = {
                                                    focusedFlatIndex = itemFlatIdx
                                                    if (isDualScreenActive) {
                                                        activateItem(UniversalSearchItem.App(app), onOpposite = true)
                                                    }
                                                }
                                            )
                                        }
                                    }
                                }
                            }

                            is SpotlightRow.AppRow -> {
                                val selected = row.flatIndex == safeFocus
                                val iconBitmap = remember(row.app.componentKey, iconPackPackage, packVersion, materialBgColor) {
                                    IconPackManager.resolveIcon(row.app, iconPackPackage, materialBgColor)
                                }
                                SpotlightAppRow(
                                    app = row.app,
                                    iconBitmap = iconBitmap,
                                    iconShape = iconShape,
                                    cardAlpha = cardAlpha,
                                    isFavorite = row.app.componentKey in favoriteAppComponents,
                                    isSelected = selected,
                                    showFocusRing = usingGamepad && selected,
                                    onClick = {
                                        focusedFlatIndex = row.flatIndex
                                        activateItem(UniversalSearchItem.App(row.app), onOpposite = false)
                                    },
                                    onLongClick = {
                                        focusedFlatIndex = row.flatIndex
                                        if (isDualScreenActive) {
                                            activateItem(UniversalSearchItem.App(row.app), onOpposite = true)
                                        }
                                    }
                                )
                            }

                            is SpotlightRow.QuickActionsRow -> {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 2.dp)
                                ) {
                                    SpotlightActionPill(
                                        icon = Icons.Rounded.Public,
                                        label = stringResource(R.string.universal_search_web),
                                        subtitle = query.trim(),
                                        cardAlpha = cardAlpha,
                                        isSelected = safeFocus == row.webFlatIndex,
                                        showFocusRing = usingGamepad && safeFocus == row.webFlatIndex,
                                        modifier = Modifier.weight(1f),
                                        onClick = {
                                            focusedFlatIndex = row.webFlatIndex
                                            activateItem(
                                                UniversalSearchItem.QuickAction(UniversalSearchActionType.WEB_SEARCH),
                                                onOpposite = false
                                            )
                                        }
                                    )
                                    SpotlightActionPill(
                                        icon = Icons.Rounded.Shop,
                                        label = stringResource(R.string.universal_search_play_store),
                                        subtitle = query.trim(),
                                        cardAlpha = cardAlpha,
                                        isSelected = safeFocus == row.playFlatIndex,
                                        showFocusRing = usingGamepad && safeFocus == row.playFlatIndex,
                                        modifier = Modifier.weight(1f),
                                        onClick = {
                                            focusedFlatIndex = row.playFlatIndex
                                            activateItem(
                                                UniversalSearchItem.QuickAction(UniversalSearchActionType.PLAY_STORE),
                                                onOpposite = false
                                            )
                                        }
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

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SpotlightRichGameRow(
    game: GameEntry,
    raSummary: RetroAchievementsSummary?,
    cardAlpha: Float,
    isSelected: Boolean,
    showFocusRing: Boolean,
    isCompleted: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val animationsEnabled = LocalAnimationsEnabled.current
    val system = remember(game.systemId) { GameSystem.fromId(game.systemId) }
    val focusProgress by animateFloatAsState(
        targetValue = if (isSelected) 1f else 0f,
        animationSpec = if (animationsEnabled) tween(140, easing = FastOutSlowInEasing) else snap(),
        label = "spotlightGameRowFocus"
    )
    val baseSurface = lerp(
        colors.surfaceContainerHigh.copy(alpha = cardAlpha),
        colors.primaryContainer.copy(alpha = 0.88f),
        focusProgress
    )
    val fg = lerp(colors.onSurface, colors.onPrimaryContainer, focusProgress)
    val subFg = lerp(colors.onSurfaceVariant, colors.onPrimaryContainer.copy(alpha = 0.82f), focusProgress)
    val rowShape = RoundedCornerShape(24.dp)
    val coverUri = game.coverUri ?: game.screenshotUri ?: game.fanartUri
    val backdropUri = game.fanartUri ?: game.screenshotUri ?: game.coverUri

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                val s = 1f + 0.006f * focusProgress
                scaleX = s
                scaleY = s
            }
            .clip(rowShape)
            .background(baseSurface)
            .then(
                if (showFocusRing && focusProgress > 0.01f) Modifier.border(2.dp, colors.primary.copy(alpha = focusProgress), rowShape)
                else Modifier
            )
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
    ) {
        // Atmospheric art banner wash so every ROM card feels rich and alive
        if (!backdropUri.isNullOrBlank()) {
            RemoteOrLocalImage(
                uriString = backdropUri,
                contentDescription = null,
                maxDimension = 320,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .matchParentSize()
                    .alpha(0.20f + 0.10f * focusProgress)
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.horizontalGradient(
                            0f to baseSurface.copy(alpha = 0.84f),
                            0.55f to baseSurface.copy(alpha = 0.56f),
                            1f to baseSurface.copy(alpha = 0.34f)
                        )
                    )
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .then(etchedGlass())
                .padding(horizontal = 11.dp, vertical = 10.dp)
        ) {
            // Crisp poster artwork
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(width = 56.dp, height = 72.dp)
                    .clip(RoundedCornerShape(15.dp))
                    .background(colors.surfaceContainerHighest.copy(alpha = 0.72f))
                    .border(0.75.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(15.dp))
            ) {
                if (!coverUri.isNullOrBlank()) {
                    RemoteOrLocalImage(
                        uriString = coverUri,
                        contentDescription = game.cleanTitle,
                        maxDimension = 220,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else if (system != null) {
                    GameSystemBadgeMini(system = system, size = 34.dp, highlighted = isSelected)
                } else {
                    Icon(
                        imageVector = Icons.Rounded.SportsEsports,
                        contentDescription = null,
                        tint = colors.onSurfaceVariant,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            // Title + expressive metadata chips
            Column(
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = game.cleanTitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = fg,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (system != null) {
                        Surface(
                            shape = CircleShape,
                            color = if (isSelected) colors.primary.copy(alpha = 0.22f) else colors.secondaryContainer.copy(alpha = 0.85f)
                        ) {
                            Text(
                                text = system.displayName,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (isSelected) colors.onPrimaryContainer else colors.onSecondaryContainer,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                            )
                        }
                    }

                    val secondaryMeta = remember(game.releaseYear, game.genre, game.players) {
                        listOfNotNull(
                            game.releaseYear?.takeIf { it.isNotBlank() },
                            game.genre?.takeIf { it.isNotBlank() },
                            game.players?.takeIf { it.isNotBlank() }?.let { "${it}P" }
                        ).joinToString(" · ")
                    }
                    if (secondaryMeta.isNotBlank()) {
                        Text(
                            text = secondaryMeta,
                            style = MaterialTheme.typography.labelSmall,
                            color = subFg,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                    }
                }
            }

            // Trailing expressive badges (playtime, RA / beaten, favorite) + action pill
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                if (game.playTimeSeconds > 0L) {
                    Surface(
                        shape = CircleShape,
                        color = colors.surfaceContainerHighest.copy(alpha = 0.72f)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Schedule,
                                contentDescription = null,
                                tint = colors.onSurfaceVariant,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = GameLibraryUtils.formatPlayTime(game.playTimeSeconds),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.onSurface
                            )
                        }
                    }
                }

                if (isCompleted || (raSummary != null && raSummary.numTotal > 0)) {
                    Surface(
                        shape = CircleShape,
                        color = if (isCompleted) colors.tertiaryContainer.copy(alpha = 0.88f) else colors.surfaceContainerHighest.copy(alpha = 0.72f)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.EmojiEvents,
                                contentDescription = null,
                                tint = if (isCompleted) colors.onTertiaryContainer else colors.primary,
                                modifier = Modifier.size(13.dp)
                            )
                            if (raSummary != null && raSummary.numTotal > 0) {
                                Text(
                                    text = "${raSummary.numAwarded}/${raSummary.numTotal}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isCompleted) colors.onTertiaryContainer else colors.onSurface
                                )
                            }
                        }
                    }
                }

                if (game.isFavorite) {
                    Icon(
                        imageVector = Icons.Rounded.Star,
                        contentDescription = null,
                        tint = if (isSelected) colors.primary else colors.tertiary,
                        modifier = Modifier.size(18.dp)
                    )
                }

                Surface(
                    shape = CircleShape,
                    color = if (isSelected) colors.primary else colors.surfaceContainerHighest.copy(alpha = 0.72f),
                    modifier = Modifier.size(34.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = stringResource(R.string.game_hub_play),
                            tint = if (isSelected) colors.onPrimary else colors.onSurfaceVariant,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SpotlightAppRow(
    app: AppInfo,
    iconBitmap: androidx.compose.ui.graphics.ImageBitmap?,
    iconShape: IconShape,
    cardAlpha: Float,
    isFavorite: Boolean,
    isSelected: Boolean,
    showFocusRing: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val animationsEnabled = LocalAnimationsEnabled.current
    val focusProgress by animateFloatAsState(
        targetValue = if (isSelected) 1f else 0f,
        animationSpec = if (animationsEnabled) tween(130, easing = FastOutSlowInEasing) else snap(),
        label = "spotlightAppRowFocus"
    )
    val bg = lerp(
        colors.surfaceContainerHigh.copy(alpha = cardAlpha * 0.90f),
        colors.primaryContainer.copy(alpha = 0.88f),
        focusProgress
    )
    val fg = lerp(colors.onSurface, colors.onPrimaryContainer, focusProgress)
    val subFg = lerp(colors.onSurfaceVariant, colors.onPrimaryContainer.copy(alpha = 0.78f), focusProgress)
    val rowShape = RoundedCornerShape(22.dp)

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                val s = 1f + 0.006f * focusProgress
                scaleX = s
                scaleY = s
            }
            .clip(rowShape)
            .background(bg)
            .then(etchedGlass())
            .then(
                if (showFocusRing && focusProgress > 0.01f) Modifier.border(2.dp, colors.primary.copy(alpha = focusProgress), rowShape)
                else Modifier
            )
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(horizontal = 12.dp, vertical = 9.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(44.dp)
                .clipIconShape(iconShape)
        ) {
            if (iconBitmap != null) {
                Image(
                    bitmap = iconBitmap,
                    contentDescription = app.label,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .scaleForIconShape(iconShape)
                )
            } else {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.surfaceContainerHighest)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Apps,
                        contentDescription = null,
                        tint = colors.onSurfaceVariant,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
        Column(
            verticalArrangement = Arrangement.spacedBy(2.dp),
            modifier = Modifier.weight(1f)
        ) {
            Text(
                text = app.label,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                color = fg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = stringResource(app.category.labelRes),
                style = MaterialTheme.typography.labelSmall,
                color = subFg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (isFavorite) {
            Icon(
                imageVector = Icons.Rounded.Star,
                contentDescription = null,
                tint = if (isSelected) colors.primary else colors.tertiary,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SpotlightRecentAppIconTile(
    app: AppInfo,
    iconBitmap: androidx.compose.ui.graphics.ImageBitmap?,
    iconShape: IconShape,
    isSelected: Boolean,
    showFocusRing: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val animationsEnabled = LocalAnimationsEnabled.current
    val focusProgress by animateFloatAsState(
        targetValue = if (isSelected) 1f else 0f,
        animationSpec = if (animationsEnabled) tween(130, easing = FastOutSlowInEasing) else snap(),
        label = "recentAppIconFocus"
    )
    val tileShape = RoundedCornerShape(18.dp)
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .clip(tileShape)
            .background(
                lerp(
                    Color.Transparent,
                    colors.primaryContainer.copy(alpha = 0.85f),
                    focusProgress
                )
            )
            .then(
                if (showFocusRing && focusProgress > 0.01f) Modifier.border(2.dp, colors.primary.copy(alpha = focusProgress), tileShape)
                else Modifier
            )
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(vertical = 8.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(48.dp)
                .clipIconShape(iconShape)
        ) {
            if (iconBitmap != null) {
                Image(
                    bitmap = iconBitmap,
                    contentDescription = app.label,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .scaleForIconShape(iconShape)
                )
            } else {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(14.dp))
                        .background(colors.surfaceContainerHighest)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Apps,
                        contentDescription = null,
                        tint = colors.onSurfaceVariant,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun SpotlightActionPill(
    icon: ImageVector,
    label: String,
    subtitle: String,
    cardAlpha: Float,
    isSelected: Boolean,
    showFocusRing: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(24.dp)
    Surface(
        shape = shape,
        color = if (isSelected) colors.primaryContainer.copy(alpha = 0.92f) else colors.surfaceContainerHigh.copy(alpha = cardAlpha),
        contentColor = if (isSelected) colors.onPrimaryContainer else colors.onSurface,
        border = if (showFocusRing) BorderStroke(2.dp, colors.primary) else null,
        modifier = modifier
            .clip(shape)
            .clickable(onClick = onClick)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .then(etchedGlass())
                .padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = if (isSelected) colors.primary.copy(alpha = 0.18f) else colors.surfaceContainerHighest.copy(alpha = 0.65f),
                modifier = Modifier.size(34.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (isSelected) colors.primary else colors.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Column(
                verticalArrangement = Arrangement.spacedBy(1.dp),
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "\"$subtitle\"",
                    style = MaterialTheme.typography.labelSmall,
                    color = (if (isSelected) colors.onPrimaryContainer else colors.onSurfaceVariant).copy(alpha = 0.78f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
