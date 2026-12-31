package com.pocketlauncher.ui.games

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed as gridItemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pocketlauncher.data.LauncherPrefs
import com.pocketlauncher.data.games.GameEntry
import com.pocketlauncher.data.games.GameLibraryUtils
import com.pocketlauncher.data.games.GameSystem
import com.pocketlauncher.data.games.RetroAchievementsSummary
import com.pocketlauncher.ui.components.verticalFade
import com.pocketlauncher.ui.theme.LocalAnimationsEnabled
import kotlinx.coroutines.flow.first
import java.util.Locale

/**
 * Deterministic column count for the Games Grid view based on available width and density setting.
 * On typical compact/secondary screens (~480-560dp), yields 4 / 3 / 2 columns for
 * COMPACT / COMFORTABLE / LARGE, scaling up cleanly on wider primary/tablet screens.
 */
internal fun gameGridColumnsFor(availableWidthDp: Float, density: String): Int = when (density) {
    "COMPACT" -> when {
        availableWidthDp >= 960f -> 6
        availableWidthDp >= 740f -> 5
        availableWidthDp >= 360f -> 4
        else -> 3
    }
    "LARGE" -> when {
        availableWidthDp >= 960f -> 4
        availableWidthDp >= 740f -> 3
        else -> 2
    }
    else -> when {
        availableWidthDp >= 960f -> 5
        availableWidthDp >= 740f -> 4
        availableWidthDp >= 360f -> 3
        else -> 2
    }
}

/**
 * Fallback box-art aspect ratio (width / height) per console while the bitmap is decoding
 * or when a game has no cover artwork. Once the bitmap loads, the real bitmap aspect ratio
 * takes over so no box art is ever cropped.
 */
internal fun systemDefaultBoxAspect(systemId: String): Float = when (systemId.lowercase(Locale.ROOT)) {
    "snes", "n64" -> 1.38f
    "gb", "gbc", "gba", "psx", "dreamcast" -> 1.0f
    "nds", "n3ds" -> 1.12f
    "nes", "megadrive", "gc", "wii", "ps2" -> 0.72f
    "psp", "switch" -> 0.62f
    else -> 0.80f
}

private fun formatCompactRating(rating: Float?): String? {
    val normalized = GameLibraryUtils.normalizeRating(rating) ?: return null
    if (normalized <= 0f) return null
    return String.format(Locale.US, "%.1f", normalized * 5f)
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun GameHubGamesGridView(
    collectionKey: String,
    games: List<GameEntry>,
    recentGameIds: Set<String>,
    raSummaries: Map<String, RetroAchievementsSummary>,
    focusedIndex: Int,
    showSystemTag: Boolean,
    prefs: LauncherPrefs,
    usingGamepad: Boolean,
    hasBackdrop: Boolean,
    bottomContentPadding: Dp,
    onGridColumnsChange: (Int) -> Unit,
    onFocusGame: (Int) -> Unit,
    onPlayGame: (GameEntry) -> Unit,
    onOpenGameOptions: (GameEntry) -> Unit,
    savedScrollByCollection: MutableMap<String, Pair<Int, Int>> = remember { mutableMapOf() },
    modifier: Modifier = Modifier
) {
    val animationsEnabled = LocalAnimationsEnabled.current
    val gridState = rememberLazyGridState(
        initialFirstVisibleItemIndex = savedScrollByCollection[collectionKey]?.first ?: (focusedIndex - 3).coerceAtLeast(0),
        initialFirstVisibleItemScrollOffset = savedScrollByCollection[collectionKey]?.second ?: 0
    )
    val smoothSpring = remember { spring<Float>(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 240f) }
    val artCorner = when (prefs.gameHubGamesCornerRadius) {
        "SOFT" -> 8.dp
        "EXPRESSIVE" -> 16.dp
        else -> 12.dp
    }
    val gridSpacing = when (prefs.gameHubGamesDensity) {
        "COMPACT" -> 10.dp
        "LARGE" -> 14.dp
        else -> 12.dp
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val columns = remember(maxWidth, prefs.gameHubGamesDensity) {
            gameGridColumnsFor(maxWidth.value, prefs.gameHubGamesDensity)
        }
        LaunchedEffect(columns) { onGridColumnsChange(columns) }

        val horizontalPadding = 12.dp
        val cellWidth = ((maxWidth - horizontalPadding * 2 - gridSpacing * (columns - 1)) / columns)
            .coerceAtLeast(72.dp)
        // Adapt stage height to the dominant box-art shape of the collection to avoid empty vertical gaps
        val dominantHeightRatio = remember(collectionKey, games) {
            val distinctSystems = games.asSequence().map { it.systemId }.distinct().take(2).toList()
            if (distinctSystems.size == 1) {
                val aspect = systemDefaultBoxAspect(distinctSystems.first())
                (1f / aspect).coerceIn(0.76f, 1.32f)
            } else {
                1.08f
            }
        }
        val artStageHeight = (cellWidth * dominantHeightRatio).coerceIn(84.dp, 290.dp)

        var didInitialSnap by remember(collectionKey) { mutableStateOf(false) }
        var lastGridFocusIndex by remember(collectionKey) { mutableStateOf(-1) }
        val focusedGridGameId = games.getOrNull(focusedIndex)?.id
        LaunchedEffect(collectionKey, focusedIndex, focusedGridGameId, columns) {
            if (games.isEmpty() || focusedIndex !in games.indices) return@LaunchedEffect
            val indexUnchangedListReordered = didInitialSnap && lastGridFocusIndex == focusedIndex
            lastGridFocusIndex = focusedIndex
            if (!didInitialSnap) {
                if (gridState.layoutInfo.visibleItemsInfo.isEmpty()) {
                    snapshotFlow { gridState.layoutInfo.visibleItemsInfo.isNotEmpty() }.first { it }
                }
                val savedPos = savedScrollByCollection[collectionKey]
                if (savedPos != null && savedPos.first in games.indices) {
                    gridState.scrollToItem(savedPos.first, savedPos.second)
                } else {
                    val info = gridState.layoutInfo
                    val viewportH = (info.viewportEndOffset - info.viewportStartOffset).coerceAtLeast(1)
                    val estRowH = info.visibleItemsInfo.firstOrNull()?.size?.height ?: 200
                    val centerOffset = -((viewportH - estRowH) / 2).coerceAtLeast(0)
                    gridState.scrollToItem(focusedIndex, centerOffset)
                }
                didInitialSnap = true
                return@LaunchedEffect
            }
            val info = gridState.layoutInfo
            val visible = info.visibleItemsInfo
            val viewportH = (info.viewportEndOffset - info.viewportStartOffset).coerceAtLeast(1)
            val viewportCenter = (info.viewportStartOffset + info.viewportEndOffset) / 2
            val item = visible.firstOrNull { it.index == focusedIndex }
            if (item == null || indexUnchangedListReordered) {
                val estRowH = visible.firstOrNull()?.size?.height ?: 200
                val centerOffset = -((viewportH - estRowH) / 2).coerceAtLeast(0)
                gridState.scrollToItem(focusedIndex, centerOffset)
            } else {
                val itemCenter = item.offset.y + item.size.height / 2
                val delta = itemCenter - viewportCenter
                val deadzone = (item.size.height * 0.25f).toInt().coerceAtLeast(10)
                if (kotlin.math.abs(delta) > deadzone) {
                    if (!animationsEnabled || kotlin.math.abs(delta) > viewportH * 0.95f) {
                        gridState.scrollBy(delta.toFloat())
                    } else {
                        gridState.animateScrollBy(delta.toFloat(), animationSpec = smoothSpring)
                    }
                }
            }
        }

        LaunchedEffect(collectionKey, gridState, didInitialSnap) {
            if (!didInitialSnap) return@LaunchedEffect
            snapshotFlow { gridState.firstVisibleItemIndex to gridState.firstVisibleItemScrollOffset }
                .collect { pos ->
                    if (games.isNotEmpty()) {
                        savedScrollByCollection[collectionKey] = pos
                    }
                }
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(columns),
            state = gridState,
            contentPadding = PaddingValues(
                start = horizontalPadding,
                end = horizontalPadding,
                top = 8.dp,
                bottom = 14.dp + bottomContentPadding
            ),
            horizontalArrangement = Arrangement.spacedBy(gridSpacing),
            verticalArrangement = Arrangement.spacedBy(gridSpacing),
            modifier = Modifier
                .fillMaxSize()
                .verticalFade(gridState, topOnly = true)
        ) {
            gridItemsIndexed(games, key = { _, g -> g.id }) { idx, game ->
                val raSummary = raSummaries[game.id]
                GameGridTile(
                    game = game,
                    artStageHeight = artStageHeight,
                    isSelected = idx == focusedIndex,
                    showFocusRing = usingGamepad && idx == focusedIndex,
                    showSystemTag = showSystemTag,
                    showPlaytime = prefs.gameHubShowPlaytimeInList,
                    isRecent = game.id in recentGameIds,
                    isCompleted = game.isBeaten(raSummary),
                    compact = prefs.gameHubGamesDensity == "COMPACT",
                    artCorner = artCorner,
                    hasBackdrop = hasBackdrop,
                    onClick = {
                        if (idx == focusedIndex) onPlayGame(game)
                        else onFocusGame(idx)
                    },
                    onLongClick = {
                        onFocusGame(idx)
                        onOpenGameOptions(game)
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun GameGridTile(
    game: GameEntry,
    artStageHeight: Dp,
    isSelected: Boolean,
    showFocusRing: Boolean,
    showSystemTag: Boolean,
    showPlaytime: Boolean,
    isRecent: Boolean,
    isCompleted: Boolean,
    compact: Boolean,
    artCorner: Dp,
    hasBackdrop: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val animationsEnabled = LocalAnimationsEnabled.current
    val scale by animateFloatAsState(
        targetValue = if (isSelected) 1.04f else 1f,
        animationSpec = if (animationsEnabled) MaterialTheme.motionScheme.fastSpatialSpec() else snap(),
        label = "gameGridTileScale"
    )
    val subtitleText = remember(game.releaseYear, game.rating, game.playTimeSeconds, showPlaytime) {
        buildList {
            game.releaseYear?.takeIf { it.isNotBlank() }?.let { add(it) }
            if (showPlaytime && game.playTimeSeconds > 0L) {
                add(GameLibraryUtils.formatPlayTime(game.playTimeSeconds))
            } else {
                formatCompactRating(game.rating)?.let { add("★ $it") }
            }
        }.joinToString(" · ")
    }
    val footerReserve = if (compact) 44.dp else 48.dp
    val maxArtHeight = (artStageHeight).coerceAtLeast(80.dp)
    val shape = RoundedCornerShape(artCorner)
    val system = remember(game.systemId) { GameSystem.fromId(game.systemId) }
    val borderStroke = when {
        showFocusRing -> BorderStroke(2.5.dp, colors.primary)
        isSelected -> BorderStroke(2.dp, colors.primary.copy(alpha = 0.85f))
        else -> BorderStroke(1.dp, Color.White.copy(alpha = 0.14f))
    }
    val footerBg = when {
        isSelected -> colors.secondaryContainer.copy(alpha = if (hasBackdrop) 0.96f else 1f)
        else -> colors.surfaceContainerHigh.copy(alpha = if (hasBackdrop) 0.90f else 1f)
    }

    // Cell height adapts tightly to the uniform system card aspect ratio so landscape Miximages never leave excess row gaps
    BoxWithConstraints(
        contentAlignment = Alignment.BottomCenter,
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
    ) {
        val artStyle = com.pocketlauncher.data.LauncherSettings.prefs.collectAsState().value.gameHubArtStyle
        val (artUri, preferFit) = remember(game, artStyle) { game.resolvePreferredArt(artStyle) }
        val bitmap = rememberLoadedArtBitmap(game = game, preferredUri = artUri, maxDimension = 420)
        // Uniform card aspect ratio per system + art style so every card in a system has identical dimensions
        val naturalAspect = remember(game.systemId, artStyle) {
            if (artStyle.equals("MIXIMAGES", ignoreCase = true)) 1.35f
            else systemDefaultBoxAspect(game.systemId)
        }
        val rawW = maxArtHeight * naturalAspect
        val cardW: Dp
        val artH: Dp
        if (rawW > maxWidth) {
            cardW = maxWidth
            artH = (maxWidth / naturalAspect).coerceAtMost(maxArtHeight)
        } else {
            cardW = rawW
            artH = maxArtHeight
        }

        // Unified card: uncropped box art on top + seamless title/metadata extension matching its exact width
        Surface(
            shape = shape,
            color = footerBg,
            border = borderStroke,
            shadowElevation = if (isSelected) 10.dp else 3.dp,
            modifier = Modifier
                .width(cardW)
                .clip(shape)
                .combinedClickable(
                    onClick = onClick,
                    onLongClick = onLongClick
                )
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(artH)
                        .background(if (preferFit && bitmap != null) Color.Transparent else colors.surfaceContainerHighest)
                ) {
                    if (bitmap != null) {
                        val bmpAspect = bitmap.width.toFloat() / bitmap.height.toFloat().coerceAtLeast(1f)
                        val coverScale = when {
                            preferFit -> ContentScale.Fit
                            kotlin.math.abs(bmpAspect - naturalAspect) <= 0.14f -> ContentScale.FillBounds
                            else -> ContentScale.Fit
                        }
                        Image(
                            bitmap = bitmap,
                            contentDescription = game.cleanTitle,
                            contentScale = coverScale,
                            modifier = Modifier
                                .fillMaxSize()
                                .then(if (preferFit) Modifier.padding(4.dp) else Modifier)
                        )
                    } else {
                        GameCoverPlaceholder(
                            system = system,
                            title = game.cleanTitle,
                            compact = compact
                        )
                    }

                    // Subtle top sheen
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(16.dp)
                            .align(Alignment.TopCenter)
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color.White.copy(alpha = 0.10f), Color.Transparent)
                                )
                            )
                    )

                    if (isCompleted || game.isFavorite) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(if (compact) 5.dp else 6.dp)
                        ) {
                            if (isCompleted) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(if (compact) 19.dp else 22.dp)
                                        .clip(CircleShape)
                                        .background(Color.Black.copy(alpha = 0.68f))
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.EmojiEvents,
                                        contentDescription = null,
                                        tint = colors.primary,
                                        modifier = Modifier.size(if (compact) 11.dp else 13.dp)
                                    )
                                }
                            }
                            if (game.isFavorite) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(if (compact) 19.dp else 22.dp)
                                        .clip(CircleShape)
                                        .background(Color.Black.copy(alpha = 0.68f))
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Star,
                                        contentDescription = null,
                                        tint = Color(0xFFFFC107),
                                        modifier = Modifier.size(if (compact) 11.dp else 13.dp)
                                    )
                                }
                            }
                        }
                    }

                    if (showSystemTag && system != null) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(if (compact) 5.dp else 6.dp)
                                .clip(RoundedCornerShape(7.dp))
                                .background(Color.Black.copy(alpha = 0.68f))
                                .padding(horizontal = 5.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = system.shortCode,
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                maxLines = 1
                            )
                        }
                    }
                }

                // Integrated 2-line title extension directly attached to the box art
                // Line 1: Title (1 line) | Line 2: Metadata/description (1 line, reserved even when empty)
                Column(
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            horizontal = if (compact) 7.dp else 9.dp,
                            vertical = if (compact) 6.dp else 7.dp
                        )
                ) {
                    val useMarquee = isSelected && animationsEnabled
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(
                                if (useMarquee) {
                                    Modifier.basicMarquee(
                                        iterations = Int.MAX_VALUE,
                                        initialDelayMillis = 700,
                                        repeatDelayMillis = 1200,
                                        velocity = 32.dp
                                    )
                                } else Modifier
                            )
                    ) {
                        Text(
                            text = game.cleanTitle,
                            style = if (compact) MaterialTheme.typography.labelSmall else MaterialTheme.typography.bodySmall,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                            color = if (isSelected) colors.onSecondaryContainer else colors.onSurface,
                            maxLines = 1,
                            softWrap = false,
                            overflow = if (useMarquee) TextOverflow.Clip else TextOverflow.Ellipsis,
                            lineHeight = if (compact) 14.sp else 16.sp,
                            modifier = if (useMarquee) {
                                Modifier.graphicsLayer {
                                    compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.Offscreen
                                }
                            } else {
                                Modifier.fillMaxWidth()
                            }
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (isRecent) {
                            Icon(
                                imageVector = Icons.Rounded.History,
                                contentDescription = null,
                                tint = if (isSelected) colors.onSecondaryContainer.copy(alpha = 0.8f) else colors.primary,
                                modifier = Modifier.size(10.dp)
                            )
                        }
                        Text(
                            text = subtitleText.ifEmpty { " " },
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 10.sp,
                            color = if (isSelected) colors.onSecondaryContainer.copy(alpha = 0.8f) else colors.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            lineHeight = 13.sp
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun GameHubGamesCarouselView(
    collectionKey: String,
    games: List<GameEntry>,
    recentGameIds: Set<String>,
    raSummaries: Map<String, RetroAchievementsSummary>,
    focusedIndex: Int,
    showSystemTag: Boolean,
    prefs: LauncherPrefs,
    usingGamepad: Boolean,
    hasBackdrop: Boolean,
    bottomContentPadding: Dp,
    onFocusGame: (Int) -> Unit,
    onPlayGame: (GameEntry) -> Unit,
    onOpenGameOptions: (GameEntry) -> Unit,
    modifier: Modifier = Modifier
) {
    val animationsEnabled = LocalAnimationsEnabled.current
    val rowState = rememberLazyListState(
        initialFirstVisibleItemIndex = focusedIndex.coerceAtLeast(0)
    )
    val smoothSpring = remember { spring<Float>(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 240f) }
    val artCorner = when (prefs.gameHubGamesCornerRadius) {
        "SOFT" -> 10.dp
        "EXPRESSIVE" -> 20.dp
        else -> 15.dp
    }
    val focusedGame = games.getOrNull(focusedIndex)
    val focusedRa = focusedGame?.let { raSummaries[it.id] }

    BoxWithConstraints(
        modifier = modifier.fillMaxSize()
    ) {
        val densityScale = when (prefs.gameHubGamesDensity) {
            "COMPACT" -> 0.88f
            "LARGE" -> 1.08f
            else -> 1.0f
        }
        val captionReserve = 70.dp + bottomContentPadding
        val artHeight = ((maxHeight - captionReserve - 24.dp) * densityScale).coerceIn(132.dp, 310.dp)
        val maxBoxWidth = (maxWidth * 0.62f).coerceIn(180.dp, 360.dp)
        val sidePadding = ((maxWidth - artHeight) / 2f).coerceAtLeast(24.dp)

        var didInitialSnap by remember(collectionKey) { mutableStateOf(false) }
        var lastCarouselFocusIndex by remember(collectionKey) { mutableStateOf(-1) }
        val focusedCarouselGameId = focusedGame?.id
        LaunchedEffect(collectionKey, focusedIndex, focusedCarouselGameId) {
            if (games.isEmpty() || focusedIndex !in games.indices) return@LaunchedEffect
            val indexUnchangedListReordered = didInitialSnap && lastCarouselFocusIndex == focusedIndex
            lastCarouselFocusIndex = focusedIndex
            if (!didInitialSnap) {
                if (rowState.layoutInfo.visibleItemsInfo.isEmpty()) {
                    snapshotFlow { rowState.layoutInfo.visibleItemsInfo.isNotEmpty() }.first { it }
                }
                val info = rowState.layoutInfo
                val viewportW = (info.viewportEndOffset - info.viewportStartOffset).coerceAtLeast(1)
                val estItemW = info.visibleItemsInfo.firstOrNull()?.size ?: 200
                val centerOffset = -((viewportW - estItemW) / 2).coerceAtLeast(0)
                rowState.scrollToItem(focusedIndex, centerOffset)
                didInitialSnap = true
                return@LaunchedEffect
            }
            val info = rowState.layoutInfo
            val visible = info.visibleItemsInfo
            val viewportW = (info.viewportEndOffset - info.viewportStartOffset).coerceAtLeast(1)
            val viewportCenter = (info.viewportStartOffset + info.viewportEndOffset) / 2
            val item = visible.firstOrNull { it.index == focusedIndex }
            if (item == null || indexUnchangedListReordered) {
                val estItemW = visible.firstOrNull()?.size ?: 200
                val centerOffset = -((viewportW - estItemW) / 2).coerceAtLeast(0)
                rowState.scrollToItem(focusedIndex, centerOffset)
            } else {
                val itemCenter = item.offset + item.size / 2
                val delta = itemCenter - viewportCenter
                if (kotlin.math.abs(delta) > 4) {
                    if (!animationsEnabled || kotlin.math.abs(delta) > viewportW * 1.15f) {
                        rowState.scrollBy(delta.toFloat())
                    } else {
                        rowState.animateScrollBy(delta.toFloat(), animationSpec = smoothSpring)
                    }
                }
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.fillMaxSize()
        ) {
            // Hero box-art carousel: every cover keeps its true aspect ratio with zero cropping
            LazyRow(
                state = rowState,
                contentPadding = PaddingValues(horizontal = sidePadding, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(18.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                itemsIndexed(games, key = { _, g -> g.id }) { idx, game ->
                    val raSummary = raSummaries[game.id]
                    GameCarouselCoverItem(
                        game = game,
                        artHeight = artHeight,
                        maxBoxWidth = maxBoxWidth,
                        artCorner = artCorner,
                        isSelected = idx == focusedIndex,
                        showFocusRing = usingGamepad && idx == focusedIndex,
                        showSystemTag = showSystemTag,
                        isCompleted = game.isBeaten(raSummary),
                        onClick = {
                            if (idx == focusedIndex) onPlayGame(game)
                            else onFocusGame(idx)
                        },
                        onLongClick = {
                            onFocusGame(idx)
                            onOpenGameOptions(game)
                        }
                    )
                }
            }

            // Focused game caption anchored cleanly underneath the carousel
            if (focusedGame != null) {
                CarouselFocusedCaption(
                    game = focusedGame,
                    raSummary = focusedRa,
                    isRecent = focusedGame.id in recentGameIds,
                    isCompleted = focusedGame.isBeaten(focusedRa),
                    showPlaytime = prefs.gameHubShowPlaytimeInList,
                    hasBackdrop = hasBackdrop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 6.dp + bottomContentPadding)
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun GameCarouselCoverItem(
    game: GameEntry,
    artHeight: Dp,
    maxBoxWidth: Dp,
    artCorner: Dp,
    isSelected: Boolean,
    showFocusRing: Boolean,
    showSystemTag: Boolean,
    isCompleted: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val animationsEnabled = LocalAnimationsEnabled.current
    val scale by animateFloatAsState(
        targetValue = if (isSelected) 1.06f else 0.85f,
        animationSpec = if (animationsEnabled) MaterialTheme.motionScheme.fastSpatialSpec() else snap(),
        label = "gameCarouselCoverScale"
    )
    val itemAlpha by animateFloatAsState(
        targetValue = if (isSelected) 1.0f else 0.56f,
        animationSpec = if (animationsEnabled) MaterialTheme.motionScheme.fastEffectsSpec() else snap(),
        label = "gameCarouselCoverAlpha"
    )
    val artStyle = com.pocketlauncher.data.LauncherSettings.prefs.collectAsState().value.gameHubArtStyle
    val (artUri, preferFit) = remember(game, artStyle) { game.resolvePreferredArt(artStyle) }
    val bitmap = rememberLoadedArtBitmap(game = game, preferredUri = artUri, maxDimension = 560)
    // Uniform card aspect ratio per system + art style so every carousel item in a system has identical size
    val naturalAspect = remember(game.systemId, artStyle) {
        if (artStyle.equals("MIXIMAGES", ignoreCase = true)) 1.35f
        else systemDefaultBoxAspect(game.systemId)
    }
    // Compute exact uncropped width & height for this box art's natural aspect ratio
    val rawWidth = artHeight * naturalAspect
    val finalWidth: Dp
    val finalHeight: Dp
    if (rawWidth > maxBoxWidth) {
        finalWidth = maxBoxWidth
        finalHeight = maxBoxWidth / naturalAspect
    } else {
        finalWidth = rawWidth
        finalHeight = artHeight
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .width(finalWidth)
            .height(finalHeight)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                alpha = itemAlpha
            }
            .combinedClickable(
                interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                indication = null,
                onClick = onClick,
                onLongClick = onLongClick
            )
    ) {
        UncroppedBoxArtFrame(
            game = game,
            bitmap = bitmap,
            artCorner = artCorner,
            isSelected = isSelected,
            showFocusRing = showFocusRing,
            isCompleted = isCompleted,
            isFavorite = game.isFavorite,
            showSystemTag = showSystemTag,
            compact = false,
            shadowElevation = if (isSelected) 14.dp else 4.dp,
            preferFit = preferFit,
            modifier = Modifier.fillMaxSize()
        )
    }
}

private data class CarouselCaptionState(
    val game: GameEntry,
    val raSummary: RetroAchievementsSummary?,
    val isRecent: Boolean,
    val isCompleted: Boolean
)

@Composable
private fun CarouselFocusedCaption(
    game: GameEntry,
    raSummary: RetroAchievementsSummary?,
    isRecent: Boolean,
    isCompleted: Boolean,
    showPlaytime: Boolean,
    hasBackdrop: Boolean,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val animationsEnabled = LocalAnimationsEnabled.current
    val captionState = remember(game, raSummary, isRecent, isCompleted) {
        CarouselCaptionState(game, raSummary, isRecent, isCompleted)
    }

    // Keep the outer pill Surface rock-solid so it never double-stacks or flashes during transitions
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
    ) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = colors.surfaceContainerHigh.copy(alpha = if (hasBackdrop) 0.78f else 0.90f),
            border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.25f)),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
        ) {
            AnimatedContent(
                targetState = captionState,
                contentKey = { it.game.id },
                transitionSpec = {
                    if (animationsEnabled) {
                        (fadeIn(tween(110)) togetherWith fadeOut(tween(75)))
                            .using(androidx.compose.animation.SizeTransform(clip = false))
                    } else {
                        EnterTransition.None togetherWith ExitTransition.None
                    }
                },
                label = "carouselFocusedCaption"
            ) { state ->
                val target = state.game
                val targetRa = state.raSummary
                val ratingText = remember(target.rating) { formatCompactRating(target.rating) }
                val metaParts = remember(target.releaseYear, target.genre) {
                    buildList {
                        target.releaseYear?.takeIf { it.isNotBlank() }?.let { add(it) }
                        target.genre?.substringBefore('/')?.substringBefore(',')?.trim()
                            ?.takeIf { it.isNotBlank() }?.let { add(it) }
                    }
                }
                val playtimeText = remember(target.playTimeSeconds, showPlaytime) {
                    if (showPlaytime && target.playTimeSeconds > 0L) GameLibraryUtils.formatPlayTime(target.playTimeSeconds) else null
                }
                val raText = remember(targetRa) {
                    if (targetRa != null && targetRa.numTotal > 0) {
                        val earned = maxOf(targetRa.numAwarded, targetRa.numAwardedHardcore)
                        "$earned/${targetRa.numTotal}"
                    } else null
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (state.isCompleted) {
                            Icon(
                                imageVector = Icons.Rounded.EmojiEvents,
                                contentDescription = null,
                                tint = colors.primary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Text(
                            text = target.cleanTitle,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = colors.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (metaParts.isNotEmpty()) {
                            Text(
                                text = metaParts.joinToString(" · "),
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (ratingText != null) {
                            Text(
                                text = "★ $ratingText",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                        if (playtimeText != null) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Schedule,
                                    contentDescription = null,
                                    tint = colors.onSurfaceVariant,
                                    modifier = Modifier.size(11.dp)
                                )
                                Text(
                                    text = playtimeText,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                        }
                        // Always show RetroAchievements status (earned/total or muted N/A)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.EmojiEvents,
                                contentDescription = null,
                                tint = if (raText != null) colors.primary else colors.onSurfaceVariant.copy(alpha = 0.5f),
                                modifier = Modifier.size(11.dp)
                            )
                            Text(
                                text = raText ?: "N/A",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (raText != null) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (raText != null) colors.onSurfaceVariant else colors.onSurfaceVariant.copy(alpha = 0.55f),
                                maxLines = 1
                            )
                        }
                        if (state.isRecent) {
                            Icon(
                                imageVector = Icons.Rounded.History,
                                contentDescription = null,
                                tint = colors.primary,
                                modifier = Modifier.size(12.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Pure, uncropped box-art frame whose shape matches the bitmap's exact natural aspect ratio.
 */
@Composable
private fun UncroppedBoxArtFrame(
    game: GameEntry,
    bitmap: androidx.compose.ui.graphics.ImageBitmap?,
    artCorner: Dp,
    isSelected: Boolean,
    showFocusRing: Boolean,
    isCompleted: Boolean,
    isFavorite: Boolean,
    showSystemTag: Boolean,
    compact: Boolean,
    shadowElevation: Dp,
    preferFit: Boolean = false,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(artCorner)
    val system = remember(game.systemId) { GameSystem.fromId(game.systemId) }
    val useTransparentFit = preferFit && bitmap != null
    val borderStroke = when {
        showFocusRing -> BorderStroke(2.5.dp, colors.primary)
        isSelected -> BorderStroke(2.dp, colors.primary.copy(alpha = 0.85f))
        useTransparentFit -> null
        else -> BorderStroke(1.dp, Color.White.copy(alpha = 0.14f))
    }

    Surface(
        shape = shape,
        color = if (useTransparentFit) Color.Transparent else colors.surfaceContainerHighest,
        border = borderStroke,
        shadowElevation = if (useTransparentFit) 0.dp else shadowElevation,
        modifier = modifier
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (bitmap != null) {
                val bmpAspect = bitmap.width.toFloat() / bitmap.height.toFloat().coerceAtLeast(1f)
                val expectedAspect = systemDefaultBoxAspect(game.systemId)
                val coverScale = when {
                    useTransparentFit -> ContentScale.Fit
                    kotlin.math.abs(bmpAspect - expectedAspect) <= 0.14f -> ContentScale.FillBounds
                    else -> ContentScale.Fit
                }
                Image(
                    bitmap = bitmap,
                    contentDescription = game.cleanTitle,
                    contentScale = coverScale,
                    modifier = Modifier
                        .fillMaxSize()
                        .then(if (useTransparentFit) Modifier.padding(4.dp) else Modifier)
                )
            } else {
                GameCoverPlaceholder(
                    system = system,
                    title = game.cleanTitle,
                    compact = compact
                )
            }

            // Subtle top-edge sheen for a physical box-art feel
            if (!useTransparentFit) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(18.dp)
                        .align(Alignment.TopCenter)
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.White.copy(alpha = 0.10f), Color.Transparent)
                            )
                        )
                )
            }

            // Minimal corner indicators (only when applicable)
            if (isCompleted || isFavorite) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(if (compact) 5.dp else 7.dp)
                ) {
                    if (isCompleted) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(if (compact) 20.dp else 24.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.68f))
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.EmojiEvents,
                                contentDescription = null,
                                tint = colors.primary,
                                modifier = Modifier.size(if (compact) 12.dp else 14.dp)
                            )
                        }
                    }
                    if (isFavorite) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(if (compact) 20.dp else 24.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.68f))
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Star,
                                contentDescription = null,
                                tint = Color(0xFFFFC107),
                                modifier = Modifier.size(if (compact) 12.dp else 14.dp)
                            )
                        }
                    }
                }
            }

            if (showSystemTag && system != null) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(if (compact) 5.dp else 7.dp)
                        .clip(RoundedCornerShape(7.dp))
                        .background(Color.Black.copy(alpha = 0.68f))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = system.shortCode,
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun GameCoverPlaceholder(
    system: GameSystem?,
    title: String,
    compact: Boolean
) {
    val colors = MaterialTheme.colorScheme
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(
                    listOf(
                        colors.surfaceContainerHighest,
                        colors.surfaceContainer
                    )
                )
            )
            .padding(10.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (system != null) {
                GameSystemBadgeMini(system = system, size = if (compact) 26.dp else 34.dp, highlighted = true)
            }
            Text(
                text = title,
                style = if (compact) MaterialTheme.typography.labelSmall else MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = colors.onSurface.copy(alpha = 0.82f),
                textAlign = TextAlign.Center,
                maxLines = if (compact) 3 else 4,
                overflow = TextOverflow.Ellipsis,
                lineHeight = if (compact) 14.sp else 18.sp
            )
        }
    }
}
