package com.pocketlauncher.ui.games

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.pocketlauncher.R
import com.pocketlauncher.data.games.ActivityLogRepository
import com.pocketlauncher.data.games.BacklogStatus
import com.pocketlauncher.data.games.GameEntry
import com.pocketlauncher.data.games.GameLibraryRepository
import com.pocketlauncher.data.games.GameLibraryUtils
import com.pocketlauncher.data.games.GameSystem
import com.pocketlauncher.data.games.RetroAchievementsService
import com.pocketlauncher.data.games.RetroAchievementsSummary
import com.pocketlauncher.data.games.SmartCollectionEvaluator
import com.pocketlauncher.input.GamepadAction
import com.pocketlauncher.input.GamepadButton
import com.pocketlauncher.input.GamepadHint
import com.pocketlauncher.ui.components.etchedGlass
import com.pocketlauncher.ui.theme.LocalAnimationsEnabled
import com.pocketlauncher.util.TextNormalization
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.random.Random

data class SurpriseMeFilter(
    val currentScopeOnly: Boolean = false,
    val favoritesOnly: Boolean = false,
    val unplayedOnly: Boolean = false,
    val unbeatenOnly: Boolean = false,
    val multiplayerOnly: Boolean = false,
    val genre: String? = null
)

object SurpriseMeEngine {
    fun filterCandidates(
        allGames: List<GameEntry>,
        scopedGames: List<GameEntry>,
        filter: SurpriseMeFilter,
        raSummaries: Map<String, RetroAchievementsSummary> = emptyMap(),
        backlogMap: Map<String, BacklogStatus> = emptyMap()
    ): List<GameEntry> {
        val source = if (filter.currentScopeOnly && scopedGames.isNotEmpty()) scopedGames else allGames
        val normGenre = filter.genre?.trim()?.takeIf { it.isNotBlank() }?.let {
            TextNormalization.stripDiacritics(it).lowercase(Locale.ROOT)
        }
        return source.filter { game ->
            if (filter.favoritesOnly && !game.isFavorite) return@filter false
            if (filter.unplayedOnly && (game.playCount > 0 || game.playTimeSeconds > 0L)) return@filter false
            if (filter.unbeatenOnly) {
                val ra = raSummaries[game.id]
                val status = ActivityLogRepository.resolveEffectiveBacklogStatus(game, backlogMap[game.id], ra)
                if (game.isBeaten(ra) || status == BacklogStatus.COMPLETED) return@filter false
            }
            if (filter.multiplayerOnly && !SmartCollectionEvaluator.isMultiplayer(game.players)) return@filter false
            if (normGenre != null) {
                val g = game.genre?.let { TextNormalization.stripDiacritics(it).lowercase(Locale.ROOT) }.orEmpty()
                if (!g.contains(normGenre)) return@filter false
            }
            true
        }
    }

    fun pickRandom(
        candidates: List<GameEntry>,
        excludeGameId: String? = null,
        random: Random = Random.Default
    ): GameEntry? {
        if (candidates.isEmpty()) return null
        if (candidates.size == 1) return candidates[0]
        val pool = if (excludeGameId != null) {
            candidates.filterNot { it.id == excludeGameId }.ifEmpty { candidates }
        } else candidates
        return pool[random.nextInt(pool.size)]
    }
}

private enum class SurpriseChip { SCOPE, FAVORITES, UNPLAYED, UNBEATEN, MULTIPLAYER, GENRE }

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun SurpriseMeOverlay(
    allGames: List<GameEntry>,
    scopedGames: List<GameEntry>,
    scopeLabel: String?,
    usingGamepad: Boolean,
    bottomInset: Dp = 0.dp,
    onLaunchGame: (GameEntry) -> Unit,
    onShowDetails: (GameEntry) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val animationsEnabled = LocalAnimationsEnabled.current
    val scope = rememberCoroutineScope()
    val raSummaries by RetroAchievementsService.summariesByGameId.collectAsState()
    val backlogMap by ActivityLogRepository.backlogStatusByGameId.collectAsState()

    val hasDistinctScope = scopeLabel != null && scopedGames.isNotEmpty() && scopedGames.size != allGames.size
    var filter by remember(hasDistinctScope) {
        mutableStateOf(SurpriseMeFilter(currentScopeOnly = hasDistinctScope))
    }

    val availableGenres = remember(allGames, scopedGames, filter.currentScopeOnly) {
        val base = if (filter.currentScopeOnly && scopedGames.isNotEmpty()) scopedGames else allGames
        GameHubNavigation.availableGenres(base)
    }

    val candidates = remember(allGames, scopedGames, filter, raSummaries, backlogMap) {
        SurpriseMeEngine.filterCandidates(allGames, scopedGames, filter, raSummaries, backlogMap)
    }

    var currentPick by remember { mutableStateOf<GameEntry?>(null) }
    var isRolling by remember { mutableStateOf(false) }
    val rollJob = remember { arrayOf<Job?>(null) }

    fun triggerRoll(animate: Boolean) {
        rollJob[0]?.cancel()
        if (candidates.isEmpty()) {
            currentPick = null
            isRolling = false
            return
        }
        val finalPick = SurpriseMeEngine.pickRandom(candidates, excludeGameId = currentPick?.id)
        if (!animate || !animationsEnabled || candidates.size <= 1) {
            currentPick = finalPick
            isRolling = false
            if (finalPick != null) GameLibraryRepository.setSelectedGame(finalPick)
            return
        }
        isRolling = true
        rollJob[0] = scope.launch {
            val steps = minOf(8, candidates.size + 4)
            for (step in 0 until steps) {
                currentPick = candidates[Random.nextInt(candidates.size)]
                delay(45L + step * 14L)
            }
            currentPick = finalPick
            isRolling = false
            if (finalPick != null) GameLibraryRepository.setSelectedGame(finalPick)
        }
    }

    LaunchedEffect(candidates) {
        if (currentPick == null || candidates.none { it.id == currentPick?.id }) {
            triggerRoll(animate = currentPick == null)
        }
    }

    val visibleChips = remember(hasDistinctScope, availableGenres.isNotEmpty()) {
        buildList {
            if (hasDistinctScope) add(SurpriseChip.SCOPE)
            add(SurpriseChip.FAVORITES)
            add(SurpriseChip.UNPLAYED)
            add(SurpriseChip.UNBEATEN)
            add(SurpriseChip.MULTIPLAYER)
            if (availableGenres.isNotEmpty()) add(SurpriseChip.GENRE)
        }
    }

    // Focus rows: 0 = filter chips, 1 = action buttons (0=Play, 1=Reroll, 2=Details)
    var focusRow by remember { mutableIntStateOf(1) }
    var focusedChipIdx by remember { mutableIntStateOf(0) }
    var focusedActionIdx by remember { mutableIntStateOf(0) }

    fun toggleChip(chip: SurpriseChip) {
        filter = when (chip) {
            SurpriseChip.SCOPE -> filter.copy(currentScopeOnly = !filter.currentScopeOnly, genre = null)
            SurpriseChip.FAVORITES -> filter.copy(favoritesOnly = !filter.favoritesOnly)
            SurpriseChip.UNPLAYED -> filter.copy(unplayedOnly = !filter.unplayedOnly)
            SurpriseChip.UNBEATEN -> filter.copy(unbeatenOnly = !filter.unbeatenOnly)
            SurpriseChip.MULTIPLAYER -> filter.copy(multiplayerOnly = !filter.multiplayerOnly)
            SurpriseChip.GENRE -> {
                if (availableGenres.isEmpty()) filter.copy(genre = null)
                else {
                    val curIdx = availableGenres.indexOf(filter.genre)
                    val nextGenre = if (curIdx < 0) availableGenres.first()
                    else if (curIdx >= availableGenres.lastIndex) null
                    else availableGenres[curIdx + 1]
                    filter.copy(genre = nextGenre)
                }
            }
        }
    }

    val hints = remember(currentPick != null) {
        buildList {
            add(GamepadHint(GamepadAction.ACTIVATE_PRIMARY, R.string.gamepad_hint_select))
            add(GamepadHint(GamepadAction.CONTEXT_MENU, R.string.surprise_me_reroll, buttonOverride = GamepadButton.Y))
            add(GamepadHint(GamepadAction.BACK, R.string.gamepad_hint_close))
        }
    }

    RegisterHubModalGamepad(
        hints = hints,
        dimAndBlurBackdrop = true
    ) { action ->
        when (action) {
            GamepadAction.DPAD_UP -> {
                focusRow = 0
                true
            }
            GamepadAction.DPAD_DOWN -> {
                focusRow = 1
                true
            }
            GamepadAction.DPAD_LEFT -> {
                if (focusRow == 0) {
                    focusedChipIdx = (focusedChipIdx - 1).coerceAtLeast(0)
                } else {
                    focusedActionIdx = (focusedActionIdx - 1).coerceAtLeast(0)
                }
                true
            }
            GamepadAction.DPAD_RIGHT -> {
                if (focusRow == 0) {
                    focusedChipIdx = (focusedChipIdx + 1).coerceAtMost((visibleChips.lastIndex).coerceAtLeast(0))
                } else {
                    focusedActionIdx = (focusedActionIdx + 1).coerceAtMost(2)
                }
                true
            }
            GamepadAction.CONTEXT_MENU -> {
                triggerRoll(animate = true)
                true
            }
            GamepadAction.ACTIVATE_PRIMARY -> {
                if (focusRow == 0) {
                    visibleChips.getOrNull(focusedChipIdx)?.let(::toggleChip)
                } else {
                    val pick = currentPick
                    when (focusedActionIdx) {
                        0 -> if (pick != null && !isRolling) {
                            onDismiss()
                            onLaunchGame(pick)
                        }
                        1 -> triggerRoll(animate = true)
                        2 -> if (pick != null && !isRolling) {
                            onShowDetails(pick)
                        }
                    }
                }
                true
            }
            GamepadAction.BACK -> {
                onDismiss()
                true
            }
            else -> true
        }
    }

    BackHandler(enabled = true) { onDismiss() }

    val sheetTint = com.pocketlauncher.ui.components.drawerSurfaceColor(0.14f)
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .zIndex(53f)
            .background(Color.Transparent)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            )
            .padding(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 12.dp + bottomInset)
    ) {
        Surface(
            shape = RoundedCornerShape(32.dp),
            color = sheetTint,
            contentColor = colors.onSurface,
            tonalElevation = 0.dp,
            shadowElevation = 6.dp,
            border = BorderStroke(1.dp, colors.onSurface.copy(alpha = 0.14f)),
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxWidth(0.95f)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .then(etchedGlass())
                    .padding(horizontal = 18.dp, vertical = 16.dp)
            ) {
                // Header
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Surface(
                        shape = CircleShape,
                        color = colors.tertiaryContainer,
                        modifier = Modifier.size(38.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Casino,
                                contentDescription = null,
                                tint = colors.onTertiaryContainer,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.surprise_me_title),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = stringResource(R.string.surprise_me_candidates_count, candidates.size),
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.action_close),
                            tint = colors.onSurfaceVariant
                        )
                    }
                }

                // Filter chips strip
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                ) {
                    visibleChips.forEachIndexed { idx, chip ->
                        val active = when (chip) {
                            SurpriseChip.SCOPE -> filter.currentScopeOnly
                            SurpriseChip.FAVORITES -> filter.favoritesOnly
                            SurpriseChip.UNPLAYED -> filter.unplayedOnly
                            SurpriseChip.UNBEATEN -> filter.unbeatenOnly
                            SurpriseChip.MULTIPLAYER -> filter.multiplayerOnly
                            SurpriseChip.GENRE -> filter.genre != null
                        }
                        val label = when (chip) {
                            SurpriseChip.SCOPE -> if (filter.currentScopeOnly && scopeLabel != null) scopeLabel
                            else stringResource(R.string.surprise_me_scope_all)
                            SurpriseChip.FAVORITES -> stringResource(R.string.game_hub_collection_favorites)
                            SurpriseChip.UNPLAYED -> stringResource(R.string.surprise_me_filter_unplayed)
                            SurpriseChip.UNBEATEN -> stringResource(R.string.surprise_me_filter_unbeaten)
                            SurpriseChip.MULTIPLAYER -> stringResource(R.string.surprise_me_filter_multiplayer)
                            SurpriseChip.GENRE -> filter.genre ?: stringResource(R.string.surprise_me_filter_genre_any)
                        }
                        val focused = usingGamepad && focusRow == 0 && focusedChipIdx == idx
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (active) colors.primaryContainer else colors.surfaceContainerHighest.copy(alpha = 0.7f),
                            contentColor = if (active) colors.onPrimaryContainer else colors.onSurfaceVariant,
                            border = BorderStroke(
                                width = if (focused) 1.75.dp else 1.dp,
                                color = if (focused) colors.primary else if (active) colors.primary.copy(alpha = 0.45f) else colors.outlineVariant.copy(alpha = 0.35f)
                            ),
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .clickable {
                                    focusRow = 0
                                    focusedChipIdx = idx
                                    toggleChip(chip)
                                }
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (active || focused) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                            )
                        }
                    }
                }

                // Result card
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = colors.surfaceContainerLow,
                    border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    val pick = currentPick
                    if (pick == null) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.fillMaxWidth().padding(vertical = 36.dp, horizontal = 16.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.surprise_me_no_match),
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.onSurfaceVariant
                            )
                        }
                    } else {
                        AnimatedContent(
                            targetState = pick,
                            transitionSpec = {
                                if (animationsEnabled) {
                                    (fadeIn() + scaleIn(initialScale = 0.94f, animationSpec = spring(Spring.DampingRatioNoBouncy, Spring.StiffnessMedium))) togetherWith
                                        (fadeOut() + scaleOut(targetScale = 0.96f))
                                } else {
                                    androidx.compose.animation.EnterTransition.None togetherWith androidx.compose.animation.ExitTransition.None
                                }
                            },
                            label = "surprisePick"
                        ) { game ->
                            val sys = remember(game.systemId) { GameSystem.fromId(game.systemId) }
                            val coverUri = game.coverUri ?: game.screenshotUri ?: game.fanartUri
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(16.dp),
                                modifier = Modifier.fillMaxWidth().padding(14.dp)
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(width = 96.dp, height = 126.dp)
                                        .clip(RoundedCornerShape(18.dp))
                                        .background(colors.surfaceContainerHighest)
                                ) {
                                    if (!coverUri.isNullOrBlank()) {
                                        RemoteOrLocalImage(
                                            uriString = coverUri,
                                            contentDescription = game.cleanTitle,
                                            maxDimension = 360,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    } else if (sys != null) {
                                        GameSystemBadgeMini(system = sys, size = 48.dp, highlighted = true)
                                    } else {
                                        Icon(
                                            imageVector = Icons.Rounded.SportsEsports,
                                            contentDescription = null,
                                            tint = colors.onSurfaceVariant,
                                            modifier = Modifier.size(34.dp)
                                        )
                                    }
                                }
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    if (sys != null) {
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = colors.secondaryContainer
                                        ) {
                                            Text(
                                                text = sys.displayName,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = colors.onSecondaryContainer,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = game.cleanTitle,
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    val metaLine = remember(game.releaseYear, game.genre, game.players, game.playTimeSeconds) {
                                        listOfNotNull(
                                            game.releaseYear?.takeIf { it.isNotBlank() },
                                            game.genre?.takeIf { it.isNotBlank() },
                                            game.players?.takeIf { it.isNotBlank() }?.let { "${it}P" },
                                            if (game.playTimeSeconds > 0L) GameLibraryUtils.formatPlayTime(game.playTimeSeconds) else null
                                        ).joinToString(" · ")
                                    }
                                    if (metaLine.isNotBlank()) {
                                        Text(
                                            text = metaLine,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.onSurfaceVariant,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Action buttons row
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    val playFocused = usingGamepad && focusRow == 1 && focusedActionIdx == 0
                    val rerollFocused = usingGamepad && focusRow == 1 && focusedActionIdx == 1
                    val detailsFocused = usingGamepad && focusRow == 1 && focusedActionIdx == 2

                    Button(
                        onClick = {
                            currentPick?.let {
                                onDismiss()
                                onLaunchGame(it)
                            }
                        },
                        enabled = currentPick != null && !isRolling,
                        modifier = Modifier
                            .weight(1.2f)
                            .then(
                                if (playFocused) Modifier.border(2.dp, colors.tertiary, CircleShape) else Modifier
                            )
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.game_hub_play), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }

                    FilledTonalButton(
                        onClick = { triggerRoll(animate = true) },
                        enabled = candidates.isNotEmpty(),
                        modifier = Modifier
                            .weight(1.1f)
                            .then(
                                if (rerollFocused) Modifier.border(2.dp, colors.primary, CircleShape) else Modifier
                            )
                    ) {
                        Icon(Icons.Rounded.Casino, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.surprise_me_reroll), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }

                    OutlinedButton(
                        onClick = { currentPick?.let(onShowDetails) },
                        enabled = currentPick != null && !isRolling,
                        modifier = Modifier
                            .weight(0.95f)
                            .then(
                                if (detailsFocused) Modifier.border(2.dp, colors.primary, CircleShape) else Modifier
                            )
                    ) {
                        Icon(Icons.Rounded.Info, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(stringResource(R.string.surprise_me_details), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}
