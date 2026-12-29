package com.pocketlauncher.ui.games

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import kotlinx.coroutines.launch
import com.pocketlauncher.R
import com.pocketlauncher.data.games.GameEntry
import com.pocketlauncher.data.games.GameSystem
import com.pocketlauncher.data.games.RetroAchievementsService
import com.pocketlauncher.input.GamepadAction
import com.pocketlauncher.input.GamepadButton
import com.pocketlauncher.input.GamepadHint
import com.pocketlauncher.ui.components.etchedGlass
import com.pocketlauncher.ui.components.verticalFade

@OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalFoundationApi::class)
@Composable
internal fun GameHubSearchOverlay(
    visibleGames: List<GameEntry>,
    recentGameIds: Set<String>,
    isDualScreenActive: Boolean,
    usingGamepad: Boolean,
    bottomInset: Dp = 0.dp,
    standaloneGamepadDispatcher: com.pocketlauncher.input.GamepadDispatcher? = null,
    onFocusedGameChange: (GameEntry?) -> Unit = {},
    onLaunchGame: (GameEntry, Boolean) -> Unit,
    onOpenGameOptions: (GameEntry) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val raSummaries by RetroAchievementsService.summariesByGameId.collectAsState()
    val searchFocusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current

    var query by remember { mutableStateOf("") }
    var focusedIdx by remember { mutableIntStateOf(0) }
    val listState = rememberLazyListState()

    val isSearching = query.trim().length >= GameHubNavigation.SEARCH_MIN_QUERY_LENGTH
    val results = remember(visibleGames, query) {
        GameHubNavigation.searchGames(visibleGames, query)
    }

    val safeFocus = if (results.isEmpty()) 0 else focusedIdx.coerceIn(0, results.lastIndex)
    if (safeFocus != focusedIdx) focusedIdx = safeFocus

    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(90L)
        runCatching { searchFocusRequester.requestFocus() }
        keyboardController?.show()
    }

    LaunchedEffect(query) {
        focusedIdx = 0
        listState.scrollToItem(0)
    }

    LaunchedEffect(results, safeFocus) {
        onFocusedGameChange(results.getOrNull(safeFocus))
    }

    val searchAnimationsEnabled = com.pocketlauncher.ui.theme.LocalAnimationsEnabled.current
    val smoothSpring = remember { spring<Float>(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 220f) }
    LaunchedEffect(safeFocus, results.size) {
        if (results.isNotEmpty() && safeFocus in results.indices) {
            val info = listState.layoutInfo
            val viewportHeight = info.viewportEndOffset - info.viewportStartOffset
            if (viewportHeight <= 0) return@LaunchedEffect
            val viewportCenter = info.viewportStartOffset + viewportHeight / 2
            val target = info.visibleItemsInfo.firstOrNull { it.index == safeFocus }
            if (target == null) {
                val estSize = info.visibleItemsInfo.firstOrNull()?.size ?: 74
                listState.scrollToItem(safeFocus, -((viewportHeight - estSize) / 2).coerceAtLeast(0))
            } else {
                val itemCenter = target.offset + target.size / 2
                val delta = itemCenter - viewportCenter
                if (kotlin.math.abs(delta) > target.size / 3) {
                    if (!searchAnimationsEnabled || kotlin.math.abs(delta) > viewportHeight * 0.9f) {
                        listState.scrollBy(delta.toFloat())
                    } else {
                        listState.animateScrollBy(delta.toFloat(), animationSpec = smoothSpring)
                    }
                }
            }
        }
    }

    val hints = remember(isDualScreenActive, results.isNotEmpty()) {
        buildList {
            if (results.isNotEmpty()) {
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
                add(
                    GamepadHint(
                        GamepadAction.TOGGLE_SETTINGS,
                        R.string.game_hub_options_hint,
                        buttonOverride = GamepadButton.START
                    )
                )
            }
            add(GamepadHint(GamepadAction.BACK, R.string.gamepad_hint_close))
        }
    }

    val searchScope = androidx.compose.runtime.rememberCoroutineScope()
    val aHoldJob = remember { arrayOf<kotlinx.coroutines.Job?>(null) }
    val aHoldTriggered = remember { booleanArrayOf(false) }

    androidx.compose.runtime.DisposableEffect(standaloneGamepadDispatcher) {
        if (standaloneGamepadDispatcher != null) {
            com.pocketlauncher.data.games.GameLibraryRepository.activeSearchGamepadDispatcher = standaloneGamepadDispatcher
        }
        onDispose {
            aHoldJob[0]?.cancel()
            aHoldJob[0] = null
            if (standaloneGamepadDispatcher != null &&
                com.pocketlauncher.data.games.GameLibraryRepository.activeSearchGamepadDispatcher === standaloneGamepadDispatcher
            ) {
                com.pocketlauncher.data.games.GameLibraryRepository.activeSearchGamepadDispatcher = null
            }
        }
    }

    val handleSearchAction: (GamepadAction) -> Boolean = { action ->
        when (action) {
            GamepadAction.DPAD_UP -> {
                keyboardController?.hide()
                if (results.isNotEmpty() && focusedIdx > 0) focusedIdx--
                true
            }
            GamepadAction.DPAD_DOWN -> {
                keyboardController?.hide()
                if (results.isNotEmpty() && focusedIdx < results.lastIndex) focusedIdx++
                true
            }
            GamepadAction.ACTIVATE_PRIMARY -> {
                results.getOrNull(safeFocus)?.let { game ->
                    onLaunchGame(game, false)
                    onDismiss()
                }
                true
            }
            GamepadAction.ACTIVATE_OPPOSITE -> {
                results.getOrNull(safeFocus)?.let { game ->
                    onLaunchGame(game, isDualScreenActive)
                    onDismiss()
                }
                true
            }
            GamepadAction.TOGGLE_SETTINGS -> {
                results.getOrNull(safeFocus)?.let(onOpenGameOptions)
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

    androidx.compose.runtime.SideEffect {
        if (standaloneGamepadDispatcher != null) {
            standaloneGamepadDispatcher.hints = hints
            standaloneGamepadDispatcher.handler = handleSearchAction
            standaloneGamepadDispatcher.rawKeyHandler = { event ->
                when {
                    event.keyCode == android.view.KeyEvent.KEYCODE_BUTTON_X -> {
                        if (event.action == android.view.KeyEvent.ACTION_UP) onDismiss()
                        true
                    }
                    event.keyCode == android.view.KeyEvent.KEYCODE_BUTTON_START -> {
                        if (event.action == android.view.KeyEvent.ACTION_UP) {
                            results.getOrNull(safeFocus)?.let(onOpenGameOptions)
                        }
                        true
                    }
                    (isDualScreenActive && results.isNotEmpty() || aHoldTriggered[0] || aHoldJob[0] != null) &&
                        GamepadButton.A.matchesKeyCode(event.keyCode) -> {
                        when (event.action) {
                            android.view.KeyEvent.ACTION_DOWN -> {
                                if (event.repeatCount == 0) {
                                    aHoldTriggered[0] = false
                                    aHoldJob[0]?.cancel()
                                    aHoldJob[0] = searchScope.launch {
                                        kotlinx.coroutines.delay(380L)
                                        aHoldTriggered[0] = true
                                        results.getOrNull(safeFocus)?.let { game ->
                                            onLaunchGame(game, true)
                                            onDismiss()
                                        }
                                    }
                                }
                            }
                            android.view.KeyEvent.ACTION_UP -> {
                                aHoldJob[0]?.cancel()
                                aHoldJob[0] = null
                                if (!aHoldTriggered[0]) {
                                    results.getOrNull(safeFocus)?.let { game ->
                                        onLaunchGame(game, false)
                                        onDismiss()
                                    }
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
    }

    if (standaloneGamepadDispatcher == null) {
        RegisterHubModalGamepad(
            hints = hints,
            dimAndBlurBackdrop = true,
            onAction = handleSearchAction
        )
    }

    BackHandler(enabled = true) {
        if (query.isNotEmpty()) query = "" else onDismiss()
    }

    val animationsEnabled = com.pocketlauncher.ui.theme.LocalAnimationsEnabled.current
    var entered by remember { mutableStateOf(!animationsEnabled) }
    LaunchedEffect(Unit) { entered = true }
    val cardScale by animateFloatAsState(
        targetValue = if (entered) 1f else 0.91f,
        animationSpec = if (animationsEnabled) spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ) else androidx.compose.animation.core.snap(),
        label = "searchCardScale"
    )
    val cardOffsetY by animateFloatAsState(
        targetValue = if (entered) 0f else -28f,
        animationSpec = if (animationsEnabled) spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ) else androidx.compose.animation.core.snap(),
        label = "searchCardOffsetY"
    )
    val cardAlpha by animateFloatAsState(
        targetValue = if (entered) 1f else 0f,
        animationSpec = if (animationsEnabled) MaterialTheme.motionScheme.defaultEffectsSpec() else androidx.compose.animation.core.snap(),
        label = "searchCardAlpha"
    )

    Box(
        contentAlignment = Alignment.TopCenter,
        modifier = Modifier
            .fillMaxSize()
            .zIndex(55f)
            .background(Color.Black.copy(alpha = 0.52f * cardAlpha))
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
            color = colors.surfaceContainerHigh.copy(alpha = 0.96f),
            contentColor = colors.onSurface,
            tonalElevation = 4.dp,
            border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.45f)),
            modifier = Modifier
                .widthIn(max = 760.dp)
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
                    border = BorderStroke(1.25.dp, colors.primary.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 6.dp, top = 4.dp, bottom = 4.dp)
                            .height(44.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = colors.primary,
                            modifier = Modifier.size(21.dp)
                        )
                        Box(
                            contentAlignment = Alignment.CenterStart,
                            modifier = Modifier.weight(1f)
                        ) {
                            if (query.isEmpty()) {
                                Text(
                                    text = stringResource(R.string.pocket_hub_search_placeholder),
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

                // Section header
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp)
                ) {
                    Icon(
                        imageVector = if (isSearching) Icons.Rounded.Search else Icons.Rounded.History,
                        contentDescription = null,
                        tint = colors.primary,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = if (isSearching) {
                            stringResource(R.string.pocket_hub_search_results_count, results.size)
                        } else {
                            stringResource(R.string.pocket_hub_search_recents_header)
                        },
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.onSurfaceVariant
                    )
                }

                // Results list (1 game per row)
                if (results.isEmpty()) {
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
                                imageVector = if (isSearching) Icons.Rounded.Search else Icons.Rounded.SportsEsports,
                                contentDescription = null,
                                tint = colors.onSurfaceVariant.copy(alpha = 0.5f),
                                modifier = Modifier.size(34.dp)
                            )
                            Text(
                                text = stringResource(
                                    if (isSearching) R.string.pocket_hub_search_no_results
                                    else R.string.pocket_hub_search_no_recents
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        state = listState,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .verticalFade(listState)
                    ) {
                        itemsIndexed(results, key = { _, g -> g.id }) { idx, game ->
                            SearchGameRow(
                                game = game,
                                isSelected = idx == safeFocus,
                                showFocusRing = usingGamepad && idx == safeFocus,
                                isCompleted = game.isBeaten(raSummaries[game.id]),
                                modifier = if (animationsEnabled) {
                                    Modifier.animateItem(
                                        fadeInSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
                                        fadeOutSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
                                        placementSpec = spring(
                                            dampingRatio = Spring.DampingRatioNoBouncy,
                                            stiffness = Spring.StiffnessMediumLow
                                        )
                                    )
                                } else Modifier,
                                onClick = {
                                    focusedIdx = idx
                                    keyboardController?.hide()
                                    onLaunchGame(game, false)
                                    onDismiss()
                                },
                                onLongClick = {
                                    focusedIdx = idx
                                    keyboardController?.hide()
                                    onOpenGameOptions(game)
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SearchGameRow(
    game: GameEntry,
    isSelected: Boolean,
    showFocusRing: Boolean,
    isCompleted: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val animationsEnabled = com.pocketlauncher.ui.theme.LocalAnimationsEnabled.current
    val system = remember(game.systemId) { GameSystem.fromId(game.systemId) }
    val focusProgress by animateFloatAsState(
        targetValue = if (isSelected) 1f else 0f,
        animationSpec = if (animationsEnabled) androidx.compose.animation.core.tween(
            durationMillis = 120,
            easing = androidx.compose.animation.core.FastOutSlowInEasing
        ) else androidx.compose.animation.core.snap(),
        label = "searchRowFocus"
    )
    val bg = androidx.compose.ui.graphics.lerp(
        colors.surfaceContainerLow.copy(alpha = 0.55f),
        colors.secondaryContainer,
        focusProgress
    )
    val fg = androidx.compose.ui.graphics.lerp(colors.onSurface, colors.onSecondaryContainer, focusProgress)
    val subFg = androidx.compose.ui.graphics.lerp(colors.onSurfaceVariant, colors.onSecondaryContainer.copy(alpha = 0.78f), focusProgress)
    val borderAlpha = if (showFocusRing) focusProgress else 0f
    val rowShape = RoundedCornerShape(18.dp)
    val coverUri = game.coverUri ?: game.screenshotUri ?: game.fanartUri

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                val s = 1f + 0.01f * focusProgress
                scaleX = s
                scaleY = s
            }
            .clip(rowShape)
            .background(bg)
            .then(
                if (borderAlpha > 0.01f) Modifier.border(1.5.dp, colors.primary.copy(alpha = borderAlpha), rowShape)
                else Modifier
            )
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(horizontal = 10.dp, vertical = 8.dp)
    ) {
        // Cover art thumbnail
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(width = 46.dp, height = 58.dp)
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
                GameSystemBadgeMini(system = system, size = 32.dp, highlighted = isSelected)
            } else {
                Icon(
                    imageVector = Icons.Rounded.SportsEsports,
                    contentDescription = null,
                    tint = colors.onSurfaceVariant,
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        // Title (with trophy on the left if completed) + clean metadata line
        Column(
            verticalArrangement = Arrangement.spacedBy(3.dp),
            modifier = Modifier.weight(1f)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                if (isCompleted) {
                    Icon(
                        imageVector = Icons.Rounded.EmojiEvents,
                        contentDescription = null,
                        tint = colors.primary,
                        modifier = Modifier.size(16.dp)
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
            val metaParts = remember(system?.displayName, game.releaseYear, game.genre) {
                buildList {
                    system?.displayName?.let { add(it) }
                    game.releaseYear?.takeIf { it.isNotBlank() }?.let { add(it) }
                    game.genre?.takeIf { it.isNotBlank() }?.let { add(it) }
                }.joinToString(" · ")
            }
            if (metaParts.isNotBlank()) {
                Text(
                    text = metaParts,
                    style = MaterialTheme.typography.bodySmall,
                    color = subFg,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Subtle trailing favorite indicator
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
