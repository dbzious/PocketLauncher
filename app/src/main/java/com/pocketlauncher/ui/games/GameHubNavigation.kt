package com.pocketlauncher.ui.games

import android.view.KeyEvent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.pocketlauncher.R
import com.pocketlauncher.data.games.GameEntry
import com.pocketlauncher.data.games.GameHubViewMode
import com.pocketlauncher.input.GamepadAction
import com.pocketlauncher.input.GamepadHint
import com.pocketlauncher.ui.components.CompactDialog
import com.pocketlauncher.ui.components.CompactDialogButton
import com.pocketlauncher.ui.components.verticalFade
import kotlinx.coroutines.launch

/**
 * LIFO stack of active PocketHub modal dialogs so gamepad navigation and hints
 * always route deterministically to the topmost dialog, even when Android/Compose
 * view focus shifts (e.g. after touching the screen or opening nested popups).
 */
internal class HubModalGamepadStack {
    private data class Entry(
        val token: Any,
        var hints: List<GamepadHint>,
        var dimAndBlurBackdrop: Boolean,
        var handler: (GamepadAction) -> Boolean
    )

    private val entries = mutableStateListOf<Entry>()

    val hasActiveModal: Boolean
        get() = entries.isNotEmpty()

    val hasBackdropModal: Boolean
        get() = entries.any { it.dimAndBlurBackdrop }

    val topHints: List<GamepadHint>?
        get() = entries.lastOrNull()?.hints

    fun dispatch(action: GamepadAction): Boolean {
        val top = entries.lastOrNull() ?: return false
        return top.handler(action)
    }

    fun pushOrUpdate(
        token: Any,
        hints: List<GamepadHint>,
        dimAndBlurBackdrop: Boolean = true,
        handler: (GamepadAction) -> Boolean
    ) {
        val idx = entries.indexOfFirst { it.token === token }
        if (idx >= 0) {
            entries[idx] = Entry(token, hints, dimAndBlurBackdrop, handler)
        } else {
            entries.add(Entry(token, hints, dimAndBlurBackdrop, handler))
        }
    }

    fun pop(token: Any) {
        entries.removeAll { it.token === token }
    }
}

internal val LocalHubModalGamepadStack = compositionLocalOf<HubModalGamepadStack?> { null }

@Composable
internal fun RegisterHubModalGamepad(
    hints: List<GamepadHint>,
    dimAndBlurBackdrop: Boolean = true,
    enabled: Boolean = true,
    onAction: (GamepadAction) -> Boolean
) {
    val stack = LocalHubModalGamepadStack.current ?: return
    val token = remember { Any() }
    val latestHints by rememberUpdatedState(hints)
    val latestAction by rememberUpdatedState(onAction)

    SideEffect {
        if (enabled) {
            stack.pushOrUpdate(token, latestHints, dimAndBlurBackdrop) { action -> latestAction(action) }
        } else {
            stack.pop(token)
        }
    }

    DisposableEffect(stack, token, dimAndBlurBackdrop, enabled) {
        if (enabled) {
            stack.pushOrUpdate(token, latestHints, dimAndBlurBackdrop) { action -> latestAction(action) }
        } else {
            stack.pop(token)
        }
        onDispose { stack.pop(token) }
    }
}

internal enum class PlayersFilter {
    ANY,
    SINGLE_PLAYER,
    MULTIPLAYER
}

internal enum class SystemHeaderAction {
    SHRINK_GRID,
    ENLARGE_GRID,
    ACTIVITY_LOG,
    SURPRISE_ME,
    SEARCH,
    SETTINGS
}

internal enum class GamesHeaderAction {
    BACK,
    PREV_COLLECTION,
    NEXT_COLLECTION,
    SHRINK_GRID,
    ENLARGE_GRID,
    SURPRISE_ME,
    FILTERS,
    FAVORITES_FIRST,
    SETTINGS
}

internal data class GameHubFilterState(
    val nameQuery: String = "",
    val genre: String? = null,
    val minRatingStars: Float? = null,
    val players: PlayersFilter = PlayersFilter.ANY,
    val completedOnly: Boolean = false,
    val recentOnly: Boolean = false,
    val favoritesOnly: Boolean = false
) {
    val activeCount: Int
        get() = (if (nameQuery.isNotBlank()) 1 else 0) +
            (if (!genre.isNullOrBlank()) 1 else 0) +
            (if (minRatingStars != null) 1 else 0) +
            (if (players != PlayersFilter.ANY) 1 else 0) +
            (if (completedOnly) 1 else 0) +
            (if (recentOnly) 1 else 0) +
            (if (favoritesOnly) 1 else 0)

    val isActive: Boolean get() = activeCount > 0
}

internal object GameHubNavigation {

    const val RECENT_GAMES_LIMIT = 15
    const val SEARCH_MIN_QUERY_LENGTH = 2

    fun systemHeaderActions(
        showActivityLog: Boolean = true,
        showSurpriseMe: Boolean = true
    ): List<SystemHeaderAction> = buildList {
        add(SystemHeaderAction.SHRINK_GRID)
        add(SystemHeaderAction.ENLARGE_GRID)
        if (showActivityLog) add(SystemHeaderAction.ACTIVITY_LOG)
        if (showSurpriseMe) add(SystemHeaderAction.SURPRISE_ME)
        add(SystemHeaderAction.SEARCH)
        add(SystemHeaderAction.SETTINGS)
    }

    fun gamesHeaderActions(
        gamesViewMode: GameHubViewMode,
        showActivityLog: Boolean = true,
        showSurpriseMe: Boolean = true
    ): List<GamesHeaderAction> = buildList {
        add(GamesHeaderAction.BACK)
        add(GamesHeaderAction.PREV_COLLECTION)
        add(GamesHeaderAction.NEXT_COLLECTION)
        if (gamesViewMode == GameHubViewMode.GRID) {
            add(GamesHeaderAction.SHRINK_GRID)
            add(GamesHeaderAction.ENLARGE_GRID)
        }
        if (showSurpriseMe) add(GamesHeaderAction.SURPRISE_ME)
        add(GamesHeaderAction.FILTERS)
        add(GamesHeaderAction.FAVORITES_FIRST)
        add(GamesHeaderAction.SETTINGS)
    }

    fun <T> moveHeaderFocus(actions: List<T>, current: T, delta: Int): T {
        if (actions.isEmpty()) return current
        val idx = actions.indexOf(current).let { if (it >= 0) it else 0 }
        return actions[(idx + delta).coerceIn(0, actions.lastIndex)]
    }

    fun <T> headerActionForColumn(actions: List<T>, column: Int, totalColumns: Int): T {
        require(actions.isNotEmpty())
        if (totalColumns <= 1) return actions.first()
        val fraction = column.coerceIn(0, totalColumns - 1).toFloat() / (totalColumns - 1).toFloat()
        val targetIdx = kotlin.math.round(fraction * actions.lastIndex).toInt().coerceIn(0, actions.lastIndex)
        return actions[targetIdx]
    }

    fun recentGames(visibleGames: List<GameEntry>, limit: Int = RECENT_GAMES_LIMIT): List<GameEntry> =
        visibleGames
            .filter { it.lastPlayedMs > 0L }
            .sortedByDescending { it.lastPlayedMs }
            .take(limit.coerceAtLeast(0))

    fun recentGameIds(visibleGames: List<GameEntry>, limit: Int = RECENT_GAMES_LIMIT): Set<String> =
        recentGames(visibleGames, limit).mapTo(LinkedHashSet()) { it.id }

    private val SEARCH_PUNCTUATION_REGEX = Regex("[^\\p{L}\\p{N}]+")

    fun normalizeForSearch(input: String): String =
        com.pocketlauncher.util.TextNormalization.stripDiacritics(input)
            .lowercase(java.util.Locale.ROOT)
            .replace(SEARCH_PUNCTUATION_REGEX, " ")
            .trim()

    /**
     * Dynamic multi-token search for PocketHub:
     * - If trimmed query has < [SEARCH_MIN_QUERY_LENGTH] chars, returns [recentGames] (most recent first, max 15).
     * - If trimmed query has >= [SEARCH_MIN_QUERY_LENGTH] chars, normalizes diacritics & punctuation and matches
     *   all space-separated tokens across title and system name/shortCode (e.g. "pokemon black", "version",
     *   "pokemon version" all match "Pokémon - Black Version").
     */
    fun searchGames(visibleGames: List<GameEntry>, rawQuery: String): List<GameEntry> {
        val trimmed = rawQuery.trim()
        if (trimmed.length < SEARCH_MIN_QUERY_LENGTH) {
            return recentGames(visibleGames)
        }
        val needle = normalizeForSearch(trimmed)
        if (needle.length < SEARCH_MIN_QUERY_LENGTH) {
            return recentGames(visibleGames)
        }
        val queryTokens = needle.split(' ').filter { it.isNotEmpty() }
        if (queryTokens.isEmpty()) return recentGames(visibleGames)

        data class Scored(val game: GameEntry, val rank: Int)
        return visibleGames.mapNotNull { game ->
            val titleNorm = normalizeForSearch(game.cleanTitle)
            val titleWords = if (titleNorm.isEmpty()) emptyList() else titleNorm.split(' ')
            val sys = com.pocketlauncher.data.games.GameSystem.fromId(game.systemId)
            val sysNameNorm = sys?.let { normalizeForSearch(it.displayName) } ?: ""
            val sysShortNorm = sys?.let { normalizeForSearch(it.shortCode) } ?: ""
            val combinedText = "$titleNorm $sysShortNorm $sysNameNorm"
            val combinedWords = combinedText.split(' ').filter { it.isNotEmpty() }

            val allTokensInTitleWords = queryTokens.all { tok -> titleWords.any { it.startsWith(tok) } }
            val allTokensInTitle = queryTokens.all { tok -> titleNorm.contains(tok) }
            val allTokensInCombinedWords = queryTokens.all { tok -> combinedWords.any { it.startsWith(tok) } }
            val allTokensInCombined = queryTokens.all { tok -> combinedText.contains(tok) }

            val rank = when {
                titleNorm == needle -> 0
                titleNorm.startsWith(needle) -> 1
                titleNorm.contains(needle) -> 2
                allTokensInTitleWords -> 3
                allTokensInTitle -> 4
                sysShortNorm == needle || sysNameNorm.startsWith(needle) -> 5
                allTokensInCombinedWords -> 6
                allTokensInCombined -> 7
                else -> -1
            }
            if (rank >= 0) Scored(game, rank) else null
        }.sortedWith(
            compareBy<Scored> { it.rank }
                .thenByDescending { it.game.lastPlayedMs }
                .thenBy { it.game.cleanTitle.lowercase(java.util.Locale.ROOT) }
        ).map { it.game }
    }

    private val PLAYERS_NUMBER_REGEX = Regex("\\d+")

    fun maxPlayersCount(playersRaw: String?): Int? {
        if (playersRaw.isNullOrBlank()) return null
        return PLAYERS_NUMBER_REGEX.findAll(playersRaw)
            .mapNotNull { it.value.toIntOrNull() }
            .maxOrNull()
    }

    fun availableGenres(games: List<GameEntry>): List<String> =
        games.mapNotNull { it.genre?.trim()?.takeIf { g -> g.isNotEmpty() } }
            .distinctBy { it.lowercase(java.util.Locale.ROOT) }
            .sortedBy { it.lowercase(java.util.Locale.ROOT) }

    fun filterGames(
        games: List<GameEntry>,
        filter: GameHubFilterState,
        recentGameIds: Set<String>,
        completedGameIds: Set<String>
    ): List<GameEntry> {
        if (!filter.isActive) return games
        val nameNeedle = normalizeForSearch(filter.nameQuery)
        val nameTokens = if (nameNeedle.isEmpty()) emptyList() else nameNeedle.split(' ').filter { it.isNotEmpty() }
        val genreFilter = filter.genre?.trim()?.lowercase(java.util.Locale.ROOT)?.takeIf { it.isNotEmpty() }
        val minStars = filter.minRatingStars

        return games.filter { game ->
            if (nameTokens.isNotEmpty()) {
                val titleNorm = "${normalizeForSearch(game.title)} ${normalizeForSearch(game.cleanTitle)}"
                if (!nameTokens.all { tok -> titleNorm.contains(tok) }) return@filter false
            }
            if (genreFilter != null) {
                val g = game.genre?.trim()?.lowercase(java.util.Locale.ROOT) ?: return@filter false
                if (g != genreFilter) return@filter false
            }
            if (minStars != null) {
                val norm = com.pocketlauncher.data.games.GameLibraryUtils.normalizeRating(game.rating)
                    ?: return@filter false
                val stars = norm * 5f
                if (stars + 0.001f < minStars) return@filter false
            }
            when (filter.players) {
                PlayersFilter.ANY -> Unit
                PlayersFilter.SINGLE_PLAYER -> {
                    val maxP = maxPlayersCount(game.players) ?: return@filter false
                    if (maxP != 1) return@filter false
                }
                PlayersFilter.MULTIPLAYER -> {
                    val maxP = maxPlayersCount(game.players) ?: return@filter false
                    if (maxP < 2) return@filter false
                }
            }
            if (filter.completedOnly && game.id !in completedGameIds && game.manualBeaten != true) return@filter false
            if (filter.recentOnly && game.id !in recentGameIds) return@filter false
            if (filter.favoritesOnly && !game.isFavorite) return@filter false
            true
        }
    }

    fun nextViewMode(current: GameHubViewMode): GameHubViewMode = when (current) {
        GameHubViewMode.CAROUSEL -> GameHubViewMode.GRID
        GameHubViewMode.GRID -> GameHubViewMode.LIST
        GameHubViewMode.LIST -> GameHubViewMode.CAROUSEL
    }

    fun moveGridIndex(current: Int, total: Int, columns: Int, deltaRow: Int, deltaCol: Int): Int {
        if (total <= 0) return 0
        val cols = columns.coerceAtLeast(1)
        val clamped = current.coerceIn(0, total - 1)
        val row = clamped / cols
        val col = clamped % cols
        val targetRow = (row + deltaRow).coerceAtLeast(0)
        val targetCol = (col + deltaCol).coerceIn(0, cols - 1)
        val candidate = if (deltaCol != 0) {
            (clamped + deltaCol).coerceIn(0, total - 1)
        } else {
            (targetRow * cols + targetCol).coerceIn(0, total - 1)
        }
        return candidate
    }

    fun nextTabIndex(current: Int, totalTabs: Int, delta: Int): Int {
        if (totalTabs <= 0) return 0
        return (current + delta).coerceIn(0, totalTabs - 1)
    }

    fun <T> reorderByInsertion(items: List<T>, fromIndex: Int, toIndex: Int): List<T> {
        if (fromIndex !in items.indices || toIndex !in items.indices || fromIndex == toIndex) return items
        val mutable = items.toMutableList()
        val moved = mutable.removeAt(fromIndex)
        mutable.add(toIndex, moved)
        return mutable
    }

    /**
     * Merges a reordered list of currently-visible collection keys into [existingOrder]
     * so hidden or temporarily disabled collections retain their exact saved slots.
     */
    fun mergeVisibleReorder(existingOrder: List<String>, visibleReordered: List<String>): List<String> {
        if (visibleReordered.isEmpty()) return emptyList()
        if (existingOrder.isEmpty()) return visibleReordered
        val visibleSet = visibleReordered.toHashSet()
        val iter = visibleReordered.iterator()
        val merged = ArrayList<String>(maxOf(existingOrder.size, visibleReordered.size))
        for (key in existingOrder) {
            if (key in visibleSet) {
                if (iter.hasNext()) merged.add(iter.next())
            } else {
                merged.add(key)
            }
        }
        while (iter.hasNext()) merged.add(iter.next())
        return merged
    }

    fun jumpToEdgeIndex(total: Int, toEnd: Boolean): Int {
        if (total <= 0) return 0
        return if (toEnd) total - 1 else 0
    }

    fun alphabeticalBucket(title: String): Char {
        val trimmed = title.trim()
        if (trimmed.isEmpty()) return '#'
        val normalized = normalizeForSearch(trimmed)
        val ch = normalized.firstOrNull()?.uppercaseChar() ?: '#'
        return if (ch in 'A'..'Z') ch else '#'
    }

    fun alphabeticalJumpBucket(game: GameEntry, favoritesFirst: Boolean): Char =
        if (favoritesFirst && game.isFavorite) '★' else alphabeticalBucket(game.cleanTitle)

    fun nextAlphabeticalJumpIndex(
        games: List<GameEntry>,
        currentIndex: Int,
        forward: Boolean,
        favoritesFirst: Boolean = false
    ): Int {
        if (games.isEmpty()) return 0
        val idx = currentIndex.coerceIn(0, games.lastIndex)
        val currentBucket = alphabeticalJumpBucket(games[idx], favoritesFirst)
        if (forward) {
            for (i in (idx + 1)..games.lastIndex) {
                if (alphabeticalJumpBucket(games[i], favoritesFirst) != currentBucket) return i
            }
            return games.lastIndex
        } else {
            var firstOfCurrent = idx
            while (firstOfCurrent > 0 && alphabeticalJumpBucket(games[firstOfCurrent - 1], favoritesFirst) == currentBucket) {
                firstOfCurrent--
            }
            if (firstOfCurrent < idx) return firstOfCurrent
            if (firstOfCurrent == 0) return 0
            val prevBucket = alphabeticalJumpBucket(games[firstOfCurrent - 1], favoritesFirst)
            var firstOfPrev = firstOfCurrent - 1
            while (firstOfPrev > 0 && alphabeticalJumpBucket(games[firstOfPrev - 1], favoritesFirst) == prevBucket) {
                firstOfPrev--
            }
            return firstOfPrev
        }
    }
}

internal data class ControllerPickerOption<T>(
    val value: T,
    val label: String,
    val selected: Boolean = false,
    val icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    val subtitle: String? = null
)

@Composable
internal fun <T> ControllerPickerDialog(
    title: String,
    subtitle: String? = null,
    headerIcon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    options: List<ControllerPickerOption<T>>,
    onSelect: (T) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val focusRequester = remember { FocusRequester() }
    var focusedIdx by remember(options) {
        mutableIntStateOf(options.indexOfFirst { it.selected }.coerceAtLeast(0))
    }

    fun moveFocus(delta: Int) {
        if (options.isEmpty()) return
        val next = (focusedIdx + delta).coerceIn(0, options.lastIndex)
        if (next != focusedIdx) {
            focusedIdx = next
            scope.launch { listState.animateScrollToItem((next - 1).coerceAtLeast(0)) }
        }
    }

    RegisterHubModalGamepad(
        hints = remember {
            listOf(
                GamepadHint(GamepadAction.DPAD_UP, R.string.gamepad_hint_navigate),
                GamepadHint(GamepadAction.ACTIVATE_PRIMARY, R.string.gamepad_hint_select),
                GamepadHint(GamepadAction.BACK, R.string.gamepad_hint_close)
            )
        }
    ) { action ->
        when (action) {
            GamepadAction.DPAD_UP -> { moveFocus(-1); true }
            GamepadAction.DPAD_DOWN -> { moveFocus(1); true }
            GamepadAction.ACTIVATE_PRIMARY -> {
                options.getOrNull(focusedIdx)?.let { onSelect(it.value) }
                true
            }
            GamepadAction.BACK -> { onDismiss(); true }
            else -> true
        }
    }

    LaunchedEffect(Unit) {
        runCatching { focusRequester.requestFocus() }
        if (focusedIdx > 0) listState.scrollToItem((focusedIdx - 1).coerceAtLeast(0))
    }

    CompactDialog(
        onDismissRequest = onDismiss,
        inlineOverlay = true,
        maxWidth = 380.dp,
        modifier = Modifier
            .focusRequester(focusRequester)
            .onPreviewKeyEvent { keyEvent ->
                val native = keyEvent.nativeKeyEvent
                when (native.keyCode) {
                    KeyEvent.KEYCODE_DPAD_UP -> {
                        if (native.action == KeyEvent.ACTION_DOWN) moveFocus(-1)
                        true
                    }
                    KeyEvent.KEYCODE_DPAD_DOWN -> {
                        if (native.action == KeyEvent.ACTION_DOWN) moveFocus(1)
                        true
                    }
                    KeyEvent.KEYCODE_BUTTON_A,
                    KeyEvent.KEYCODE_DPAD_CENTER,
                    KeyEvent.KEYCODE_ENTER -> {
                        if (native.action == KeyEvent.ACTION_UP) options.getOrNull(focusedIdx)?.let { onSelect(it.value) }
                        true
                    }
                    KeyEvent.KEYCODE_BUTTON_B,
                    KeyEvent.KEYCODE_BACK -> {
                        if (native.action == KeyEvent.ACTION_UP) onDismiss()
                        true
                    }
                    else -> false
                }
            }
            .focusable(),
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (headerIcon != null) {
                    androidx.compose.material3.Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = colors.primaryContainer,
                        modifier = Modifier.size(40.dp)
                    ) {
                        androidx.compose.foundation.layout.Box(contentAlignment = Alignment.Center) {
                            androidx.compose.material3.Icon(
                                imageVector = headerIcon,
                                contentDescription = null,
                                tint = colors.onPrimaryContainer,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = colors.onSurface
                    )
                    if (!subtitle.isNullOrBlank()) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant
                        )
                    }
                }
            }
        },
        content = {
            LazyColumn(
                state = listState,
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 330.dp)
                    .verticalFade(listState)
            ) {
                itemsIndexed(options) { idx, opt ->
                    val isFocused = idx == focusedIdx
                    val shape = RoundedCornerShape(16.dp)
                    val containerColor = when {
                        isFocused -> colors.secondaryContainer
                        opt.selected -> colors.primaryContainer.copy(alpha = 0.55f)
                        else -> colors.surfaceContainerHigh.copy(alpha = 0.65f)
                    }
                    androidx.compose.material3.Surface(
                        shape = shape,
                        color = containerColor,
                        border = when {
                            isFocused -> androidx.compose.foundation.BorderStroke(2.dp, colors.primary)
                            opt.selected -> androidx.compose.foundation.BorderStroke(1.dp, colors.primary.copy(alpha = 0.45f))
                            else -> androidx.compose.foundation.BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.35f))
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(shape)
                            .clickable { onSelect(opt.value) }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            if (opt.icon != null) {
                                androidx.compose.material3.Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (opt.selected || isFocused) colors.primary.copy(alpha = 0.16f) else colors.surfaceContainerHighest,
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    androidx.compose.foundation.layout.Box(contentAlignment = Alignment.Center) {
                                        androidx.compose.material3.Icon(
                                            imageVector = opt.icon,
                                            contentDescription = null,
                                            tint = if (opt.selected || isFocused) colors.primary else colors.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                Text(
                                    text = opt.label,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = if (opt.selected || isFocused) FontWeight.SemiBold else FontWeight.Medium,
                                    color = if (isFocused) colors.onSecondaryContainer else colors.onSurface,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (!opt.subtitle.isNullOrBlank()) {
                                    Text(
                                        text = opt.subtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (isFocused) colors.onSecondaryContainer.copy(alpha = 0.78f) else colors.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            if (opt.selected) {
                                androidx.compose.material3.Icon(
                                    imageVector = androidx.compose.material.icons.Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = colors.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }
        },
        footer = {
            androidx.compose.material3.FilledTonalButton(
                onClick = onDismiss,
                shape = androidx.compose.foundation.shape.CircleShape
            ) {
                Text(stringResource(R.string.action_close))
            }
        }
    )
}

/**
 * Unified CompactDialog wrapper for text-input / credentials forms in PocketHub,
 * with reliable gamepad navigation (B always closes, D-Pad Left/Right selects Cancel/Save, A confirms).
 */
@Composable
internal fun HubFormDialog(
    title: String,
    subtitle: String? = null,
    headerIcon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    confirmLabel: String = stringResource(R.string.action_save),
    confirmEnabled: Boolean = true,
    maxWidth: Dp = 400.dp,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = MaterialTheme.colorScheme
    // 0 = Cancel, 1 = Save
    var focusedFooter by remember { mutableIntStateOf(1) }

    RegisterHubModalGamepad(
        hints = remember {
            listOf(
                GamepadHint(GamepadAction.DPAD_LEFT, R.string.gamepad_hint_navigate),
                GamepadHint(GamepadAction.ACTIVATE_PRIMARY, R.string.gamepad_hint_confirm),
                GamepadHint(GamepadAction.BACK, R.string.gamepad_hint_close)
            )
        }
    ) { action ->
        when (action) {
            GamepadAction.BACK -> { onDismiss(); true }
            GamepadAction.DPAD_LEFT -> { focusedFooter = 0; true }
            GamepadAction.DPAD_RIGHT -> { focusedFooter = 1; true }
            GamepadAction.ACTIVATE_PRIMARY -> {
                if (focusedFooter == 0) {
                    onDismiss()
                } else if (confirmEnabled) {
                    onConfirm()
                }
                true
            }
            else -> true
        }
    }

    CompactDialog(
        onDismissRequest = onDismiss,
        inlineOverlay = true,
        maxWidth = maxWidth,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (headerIcon != null) {
                    androidx.compose.material3.Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = colors.primaryContainer,
                        modifier = Modifier.size(40.dp)
                    ) {
                        androidx.compose.foundation.layout.Box(contentAlignment = Alignment.Center) {
                            androidx.compose.material3.Icon(
                                imageVector = headerIcon,
                                contentDescription = null,
                                tint = colors.onPrimaryContainer,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = colors.onSurface
                    )
                    if (!subtitle.isNullOrBlank()) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant
                        )
                    }
                }
            }
        },
        content = content,
        footer = {
            androidx.compose.material3.OutlinedButton(
                onClick = onDismiss,
                shape = androidx.compose.foundation.shape.CircleShape,
                border = if (focusedFooter == 0) {
                    androidx.compose.foundation.BorderStroke(2.dp, colors.primary)
                } else {
                    androidx.compose.foundation.BorderStroke(1.dp, colors.outlineVariant)
                }
            ) {
                Text(stringResource(android.R.string.cancel))
            }
            androidx.compose.material3.Button(
                enabled = confirmEnabled,
                onClick = onConfirm,
                shape = androidx.compose.foundation.shape.CircleShape,
                border = if (focusedFooter == 1) {
                    androidx.compose.foundation.BorderStroke(2.dp, colors.onSurface)
                } else null
            ) {
                Text(confirmLabel, fontWeight = FontWeight.SemiBold)
            }
        }
    )
}
