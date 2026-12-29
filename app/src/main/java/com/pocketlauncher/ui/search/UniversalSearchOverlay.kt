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
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shop
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.pocketlauncher.R
import com.pocketlauncher.data.AppInfo
import com.pocketlauncher.data.IconPackManager
import com.pocketlauncher.data.IconShape
import com.pocketlauncher.data.games.GameEntry
import com.pocketlauncher.data.games.GameLibraryRepository
import com.pocketlauncher.data.games.GameSystem
import com.pocketlauncher.data.games.RetroAchievementsService
import com.pocketlauncher.input.GamepadAction
import com.pocketlauncher.input.GamepadButton
import com.pocketlauncher.input.GamepadDispatcher
import com.pocketlauncher.input.GamepadHint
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

private sealed class SearchListRow {
    data class Header(val id: String, val icon: ImageVector, val title: String) : SearchListRow()
    data class GameRow(val flatIndex: Int, val game: GameEntry) : SearchListRow()
    data class AppRow(val flatIndex: Int, val app: AppInfo) : SearchListRow()
    data class QuickActionsRow(val webFlatIndex: Int, val playFlatIndex: Int) : SearchListRow()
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
    isDualScreenActive: Boolean,
    usingGamepad: Boolean,
    bottomInset: Dp = 0.dp,
    standaloneGamepadDispatcher: GamepadDispatcher,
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
                    SearchListRow.Header(
                        id = "hdr_games",
                        icon = if (searchResult.isQuerying) Icons.Rounded.SportsEsports else Icons.Rounded.History,
                        title = gamesHeaderLabel
                    )
                )
                searchResult.games.forEach { game ->
                    add(SearchListRow.GameRow(flatIdx++, game))
                }
            }
            if (searchResult.apps.isNotEmpty()) {
                add(
                    SearchListRow.Header(
                        id = "hdr_apps",
                        icon = Icons.Rounded.Apps,
                        title = appsHeaderLabel
                    )
                )
                searchResult.apps.forEach { app ->
                    add(SearchListRow.AppRow(flatIdx++, app))
                }
            }
            if (query.trim().isNotEmpty()) {
                add(
                    SearchListRow.Header(
                        id = "hdr_actions",
                        icon = Icons.Rounded.Public,
                        title = quickActionsHeaderLabel
                    )
                )
                add(SearchListRow.QuickActionsRow(webFlatIndex = flatIdx, playFlatIndex = flatIdx + 1))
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

    LaunchedEffect(Unit) {
        delay(90L)
        runCatching { searchFocusRequester.requestFocus() }
        if (!usingGamepad) {
            keyboardController?.show()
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
                is SearchListRow.GameRow -> row.flatIndex == safeFocus
                is SearchListRow.AppRow -> row.flatIndex == safeFocus
                is SearchListRow.QuickActionsRow -> safeFocus == row.webFlatIndex || safeFocus == row.playFlatIndex
                is SearchListRow.Header -> false
            }
        }
        if (rowIdx < 0) return@LaunchedEffect
        val info = listState.layoutInfo
        val viewportHeight = info.viewportEndOffset - info.viewportStartOffset
        if (viewportHeight <= 0) return@LaunchedEffect
        val viewportCenter = info.viewportStartOffset + viewportHeight / 2
        val target = info.visibleItemsInfo.firstOrNull { it.index == rowIdx }
        if (target == null) {
            val estSize = info.visibleItemsInfo.firstOrNull()?.size ?: 72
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

    val handleSearchAction: (GamepadAction) -> Boolean = { action ->
        when (action) {
            GamepadAction.DPAD_UP -> {
                keyboardController?.hide()
                if (flatItems.isNotEmpty() && focusedFlatIndex > 0) focusedFlatIndex--
                true
            }
            GamepadAction.DPAD_DOWN -> {
                keyboardController?.hide()
                if (flatItems.isNotEmpty() && focusedFlatIndex < flatItems.lastIndex) focusedFlatIndex++
                true
            }
            GamepadAction.DPAD_LEFT -> {
                val cur = flatItems.getOrNull(safeFocus)
                if (cur is UniversalSearchItem.QuickAction && cur.type == UniversalSearchActionType.PLAY_STORE) {
                    focusedFlatIndex = (safeFocus - 1).coerceAtLeast(0)
                }
                true
            }
            GamepadAction.DPAD_RIGHT -> {
                val cur = flatItems.getOrNull(safeFocus)
                if (cur is UniversalSearchItem.QuickAction && cur.type == UniversalSearchActionType.WEB_SEARCH) {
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
                    if (event.action == KeyEvent.ACTION_UP) onDismiss()
                    true
                }
                event.keyCode == KeyEvent.KEYCODE_BUTTON_START -> {
                    if (event.action == KeyEvent.ACTION_UP) {
                        (focusedItem as? UniversalSearchItem.Game)?.let { onOpenGameOptions(it.entry) }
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

    var entered by remember { mutableStateOf(!animationsEnabled) }
    LaunchedEffect(Unit) { entered = true }
    val cardScale by animateFloatAsState(
        targetValue = if (entered) 1f else 0.92f,
        animationSpec = if (animationsEnabled) spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ) else snap(),
        label = "universalSearchScale"
    )
    val cardOffsetY by animateFloatAsState(
        targetValue = if (entered) 0f else -24f,
        animationSpec = if (animationsEnabled) spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ) else snap(),
        label = "universalSearchOffsetY"
    )
    val cardAlpha by animateFloatAsState(
        targetValue = if (entered) 1f else 0f,
        animationSpec = if (animationsEnabled) MaterialTheme.motionScheme.defaultEffectsSpec() else snap(),
        label = "universalSearchAlpha"
    )

    Box(
        contentAlignment = Alignment.TopCenter,
        modifier = Modifier
            .fillMaxSize()
            .zIndex(55f)
            .background(Color.Black.copy(alpha = 0.50f * cardAlpha))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            )
            .padding(
                start = 12.dp,
                end = 12.dp,
                top = 10.dp,
                bottom = 10.dp + bottomInset
            )
    ) {
        Surface(
            shape = RoundedCornerShape(30.dp),
            color = colors.surfaceContainerHigh.copy(alpha = 0.95f),
            contentColor = colors.onSurface,
            tonalElevation = 6.dp,
            border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.45f)),
            modifier = Modifier
                .widthIn(max = 780.dp)
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.95f)
                .graphicsLayer {
                    scaleX = cardScale
                    scaleY = cardScale
                    translationY = cardOffsetY
                    alpha = cardAlpha
                }
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .then(etchedGlass())
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Expressive pill search bar
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = colors.surfaceContainerHighest,
                    border = BorderStroke(1.35.dp, colors.primary.copy(alpha = 0.50f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 6.dp, top = 4.dp, bottom = 4.dp)
                            .height(46.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = colors.primary,
                            modifier = Modifier.size(22.dp)
                        )
                        Box(
                            contentAlignment = Alignment.CenterStart,
                            modifier = Modifier.weight(1f)
                        ) {
                            if (query.isEmpty()) {
                                Text(
                                    text = stringResource(
                                        if (includeGames) R.string.universal_search_placeholder
                                        else R.string.universal_search_placeholder_apps_only
                                    ),
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = colors.onSurfaceVariant.copy(alpha = 0.72f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            BasicTextField(
                                value = query,
                                onValueChange = { query = it },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyLarge.copy(color = colors.onSurface),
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

                // Body
                if (displayRows.isEmpty()) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = null,
                                tint = colors.onSurfaceVariant.copy(alpha = 0.5f),
                                modifier = Modifier.size(34.dp)
                            )
                            Text(
                                text = stringResource(R.string.universal_search_no_results),
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        state = listState,
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .verticalFade(listState)
                    ) {
                        items(
                            count = displayRows.size,
                            key = { idx ->
                                when (val row = displayRows[idx]) {
                                    is SearchListRow.Header -> row.id
                                    is SearchListRow.GameRow -> "g_${row.game.id}"
                                    is SearchListRow.AppRow -> "a_${row.app.componentKey}"
                                    is SearchListRow.QuickActionsRow -> "quick_actions"
                                }
                            }
                        ) { idx ->
                            when (val row = displayRows[idx]) {
                                is SearchListRow.Header -> {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(start = 6.dp, end = 6.dp, top = if (idx == 0) 2.dp else 8.dp, bottom = 2.dp)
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
                                            color = colors.onSurfaceVariant
                                        )
                                    }
                                }

                                is SearchListRow.GameRow -> {
                                    val selected = row.flatIndex == safeFocus
                                    UniversalSearchGameRow(
                                        game = row.game,
                                        isSelected = selected,
                                        showFocusRing = usingGamepad && selected,
                                        isCompleted = row.game.isBeaten(raSummaries[row.game.id]),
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

                                is SearchListRow.AppRow -> {
                                    val selected = row.flatIndex == safeFocus
                                    val iconBitmap = remember(row.app.componentKey, iconPackPackage, packVersion, materialBgColor) {
                                        IconPackManager.resolveIcon(row.app, iconPackPackage, materialBgColor)
                                    }
                                    UniversalSearchAppRow(
                                        app = row.app,
                                        iconBitmap = iconBitmap,
                                        iconShape = iconShape,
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

                                is SearchListRow.QuickActionsRow -> {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = 4.dp, bottom = 6.dp)
                                    ) {
                                        UniversalSearchActionChip(
                                            icon = Icons.Rounded.Public,
                                            label = stringResource(R.string.universal_search_web),
                                            subtitle = query.trim(),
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
                                        UniversalSearchActionChip(
                                            icon = Icons.Rounded.Shop,
                                            label = stringResource(R.string.universal_search_play_store),
                                            subtitle = query.trim(),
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
private fun UniversalSearchGameRow(
    game: GameEntry,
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
        animationSpec = if (animationsEnabled) tween(120, easing = FastOutSlowInEasing) else snap(),
        label = "uSearchGameFocus"
    )
    val bg = lerp(colors.surfaceContainerLow.copy(alpha = 0.6f), colors.secondaryContainer, focusProgress)
    val fg = lerp(colors.onSurface, colors.onSecondaryContainer, focusProgress)
    val subFg = lerp(colors.onSurfaceVariant, colors.onSecondaryContainer.copy(alpha = 0.78f), focusProgress)
    val rowShape = RoundedCornerShape(18.dp)
    val coverUri = game.coverUri ?: game.screenshotUri ?: game.fanartUri

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                val s = 1f + 0.01f * focusProgress
                scaleX = s
                scaleY = s
            }
            .clip(rowShape)
            .background(bg)
            .then(
                if (showFocusRing && focusProgress > 0.01f) Modifier.border(1.5.dp, colors.primary.copy(alpha = focusProgress), rowShape)
                else Modifier
            )
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(horizontal = 10.dp, vertical = 8.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(width = 44.dp, height = 56.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(colors.surfaceContainerHighest)
        ) {
            if (!coverUri.isNullOrBlank()) {
                RemoteOrLocalImage(
                    uriString = coverUri,
                    contentDescription = game.cleanTitle,
                    maxDimension = 180,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else if (system != null) {
                GameSystemBadgeMini(system = system, size = 30.dp, highlighted = isSelected)
            } else {
                Icon(
                    imageVector = Icons.Rounded.SportsEsports,
                    contentDescription = null,
                    tint = colors.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        Column(
            verticalArrangement = Arrangement.spacedBy(2.dp),
            modifier = Modifier.weight(1f)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (isCompleted) {
                    Icon(
                        imageVector = Icons.Rounded.EmojiEvents,
                        contentDescription = null,
                        tint = colors.primary,
                        modifier = Modifier.size(15.dp)
                    )
                }
                Text(
                    text = game.cleanTitle,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                    color = fg,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }
            val meta = remember(system?.displayName, game.releaseYear, game.genre) {
                listOfNotNull(
                    system?.displayName,
                    game.releaseYear?.takeIf { it.isNotBlank() },
                    game.genre?.takeIf { it.isNotBlank() }
                ).joinToString(" · ")
            }
            if (meta.isNotBlank()) {
                Text(
                    text = meta,
                    style = MaterialTheme.typography.bodySmall,
                    color = subFg,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (game.isFavorite) {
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
private fun UniversalSearchAppRow(
    app: AppInfo,
    iconBitmap: androidx.compose.ui.graphics.ImageBitmap?,
    iconShape: IconShape,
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
        animationSpec = if (animationsEnabled) tween(120, easing = FastOutSlowInEasing) else snap(),
        label = "uSearchAppFocus"
    )
    val bg = lerp(colors.surfaceContainerLow.copy(alpha = 0.6f), colors.secondaryContainer, focusProgress)
    val fg = lerp(colors.onSurface, colors.onSecondaryContainer, focusProgress)
    val subFg = lerp(colors.onSurfaceVariant, colors.onSecondaryContainer.copy(alpha = 0.78f), focusProgress)
    val rowShape = RoundedCornerShape(18.dp)

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                val s = 1f + 0.01f * focusProgress
                scaleX = s
                scaleY = s
            }
            .clip(rowShape)
            .background(bg)
            .then(
                if (showFocusRing && focusProgress > 0.01f) Modifier.border(1.5.dp, colors.primary.copy(alpha = focusProgress), rowShape)
                else Modifier
            )
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(horizontal = 10.dp, vertical = 8.dp)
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
                style = MaterialTheme.typography.bodySmall,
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

@Composable
private fun UniversalSearchActionChip(
    icon: ImageVector,
    label: String,
    subtitle: String,
    isSelected: Boolean,
    showFocusRing: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(20.dp)
    Surface(
        shape = shape,
        color = if (isSelected) colors.primaryContainer else colors.surfaceContainerHighest,
        contentColor = if (isSelected) colors.onPrimaryContainer else colors.onSurface,
        border = BorderStroke(
            width = if (showFocusRing) 1.75.dp else 1.dp,
            color = if (showFocusRing) colors.primary else colors.outlineVariant.copy(alpha = 0.45f)
        ),
        modifier = modifier
            .clip(shape)
            .clickable(onClick = onClick)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (isSelected) colors.primary else colors.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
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
