package com.pocketlauncher.ui.games

import com.pocketlauncher.ui.components.verticalFade
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material.icons.rounded.ViewCarousel
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilledTonalIconToggleButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.first
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import com.pocketlauncher.R
import com.pocketlauncher.data.LauncherPrefs
import com.pocketlauncher.data.LauncherSettings
import com.pocketlauncher.data.games.EmulatorCatalog
import com.pocketlauncher.data.games.GameEntry
import com.pocketlauncher.data.games.GameHubViewMode
import com.pocketlauncher.data.games.GameLibraryUtils
import com.pocketlauncher.data.games.GameSystem
import com.pocketlauncher.ui.theme.LocalAnimationsEnabled
import java.util.Locale

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun GameHubGameExplorer(
    activeCollection: GameHubCollection,
    games: List<GameEntry>,
    recentGameIds: Set<String> = emptySet(),
    focusedIndex: Int,
    alphaJumpLetter: Char? = null,
    alphaJumpTick: Int = 0,
    activeFilterCount: Int = 0,
    favoritesFirst: Boolean,
    prefs: LauncherPrefs,
    isDualScreenActive: Boolean,
    usingGamepad: Boolean,
    rightStickY: Float = 0f,
    bottomContentPadding: androidx.compose.ui.unit.Dp = 0.dp,
    canSwitchPrev: Boolean,
    canSwitchNext: Boolean,
    onOpenFilters: () -> Unit,
    onClearFilters: () -> Unit = {},
    onFavoritesFirstChange: (Boolean) -> Unit,
    onSwitchPrevCollection: () -> Unit,
    onSwitchNextCollection: () -> Unit,
    onFocusGame: (Int) -> Unit,
    onPlayGame: (GameEntry) -> Unit,
    onOpenGameOptions: (GameEntry) -> Unit,
    onToggleFavorite: (GameEntry) -> Unit,
    onScrapeGame: (GameEntry) -> Unit,
    onBackToSystems: () -> Unit,
    onOpenSettings: () -> Unit,
    onGridColumnsChange: (Int) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val context = LocalContext.current
    val gamesViewMode = remember(prefs.gameHubGamesViewMode) {
        GameHubViewMode.fromName(prefs.gameHubGamesViewMode)
    }
    val raSummaries by com.pocketlauncher.data.games.RetroAchievementsService.summariesByGameId.collectAsState()
    val listState = rememberLazyListState(
        initialFirstVisibleItemIndex = (focusedIndex - 3).coerceAtLeast(0)
    )
    val selectedGame = games.getOrNull(focusedIndex)

    // Ultra-smooth critically damped spring scroll (preserves momentum during continuous D-Pad hold)
    val smoothSpring = remember { spring<Float>(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 220f) }
    var didInitialSnap by remember(activeCollection.key, gamesViewMode) { mutableStateOf(false) }
    LaunchedEffect(activeCollection.key, focusedIndex, gamesViewMode) {
        if (gamesViewMode != GameHubViewMode.LIST) return@LaunchedEffect
        if (games.isEmpty() || focusedIndex !in games.indices) return@LaunchedEffect
        if (!didInitialSnap) {
            if (listState.layoutInfo.visibleItemsInfo.isEmpty()) {
                snapshotFlow { listState.layoutInfo.visibleItemsInfo.isNotEmpty() }.first { it }
            }
            val info = listState.layoutInfo
            val viewportHeight = (info.viewportEndOffset - info.viewportStartOffset).coerceAtLeast(1)
            val estItemHeight = info.visibleItemsInfo.firstOrNull()?.size ?: 48
            val centerOffset = -((viewportHeight - estItemHeight) / 2).coerceAtLeast(0)
            listState.scrollToItem(focusedIndex, centerOffset)
            didInitialSnap = true
            return@LaunchedEffect
        }
        val info = listState.layoutInfo
        val visible = info.visibleItemsInfo
        val viewportHeight = (info.viewportEndOffset - info.viewportStartOffset).coerceAtLeast(1)
        val viewportCenter = (info.viewportStartOffset + info.viewportEndOffset) / 2
        val item = visible.firstOrNull { it.index == focusedIndex }
        if (item == null) {
            val estItemHeight = visible.firstOrNull()?.size ?: 48
            val centerOffset = -((viewportHeight - estItemHeight) / 2).coerceAtLeast(0)
            listState.scrollToItem(focusedIndex, centerOffset)
        } else {
            val itemCenter = item.offset + item.size / 2
            val delta = itemCenter - viewportCenter
            val deadzone = (item.size * 0.25f).toInt().coerceAtLeast(6)
            if (kotlin.math.abs(delta) > deadzone) {
                if (kotlin.math.abs(delta) > viewportHeight * 0.9f) {
                    listState.scrollBy(delta.toFloat())
                } else {
                    listState.animateScrollBy(
                        delta.toFloat(),
                        animationSpec = smoothSpring
                    )
                }
            }
        }
    }

    val surfaceBg = if (prefs.gameHubAmoledSurface) androidx.compose.ui.graphics.Color.Black else colors.surface
    val themeAssets by com.pocketlauncher.data.games.EsDeThemeLoader.activeAssets.collectAsState()
    val isBlurredGameArt = prefs.gameHubBackgroundStyle == "BLURRED_ART"
    val explorerBgUri = remember(
        prefs.gameHubBackgroundStyle,
        prefs.gameHubThemeUseBackgrounds,
        prefs.gameHubThemeBgVariant,
        activeCollection,
        selectedGame?.id,
        themeAssets
    ) {
        when (prefs.gameHubBackgroundStyle) {
            "BLURRED_ART" -> selectedGame?.fanartUri ?: selectedGame?.screenshotUri ?: selectedGame?.coverUri
            "THEME_BG" -> {
                val sysId = (activeCollection as? GameHubCollection.System)?.system?.id
                themeAssets.resolveBackgroundUri(prefs.gameHubThemeBgVariant, sysId)
            }
            else -> if (prefs.gameHubThemeUseBackgrounds) {
                val sysId = (activeCollection as? GameHubCollection.System)?.system?.id
                themeAssets.resolveBackgroundUri(prefs.gameHubThemeBgVariant, sysId)
            } else null
        }
    }
    val hasBackdrop = prefs.gameHubUseLauncherWallpaper || !explorerBgUri.isNullOrBlank()
    val usesWindowThemeBg = prefs.gameHubUseLauncherWallpaper || (hasBackdrop && !isBlurredGameArt)
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(if (usesWindowThemeBg) androidx.compose.ui.graphics.Color.Transparent else surfaceBg)
    ) {
        if (hasBackdrop && isBlurredGameArt) {
            val blurDp = if (prefs.gameHubBackdropBlurDp > 0) prefs.gameHubBackdropBlurDp else 10
            RemoteOrLocalImage(
                uriString = explorerBgUri,
                contentDescription = null,
                maxDimension = 960,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .blur(blurDp.dp)
            )
            val dim = prefs.gameHubBackdropDim.coerceIn(0.15f, 0.85f)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        androidx.compose.ui.graphics.Brush.verticalGradient(
                            listOf(
                                surfaceBg.copy(alpha = (dim * 0.50f).coerceIn(0.15f, 0.65f)),
                                surfaceBg.copy(alpha = (dim * 0.78f).coerceIn(0.28f, 0.82f))
                            )
                        )
                    )
            )
        }
    Column(
        modifier = Modifier.fillMaxSize()
    ) {
        // Slim compact header bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IconButton(
                onClick = onBackToSystems,
                modifier = Modifier.size(36.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = stringResource(R.string.cd_back),
                    tint = colors.onSurface,
                    modifier = Modifier.size(20.dp)
                )
            }

            // Active system pill with quick prev/next chevrons
            val sysPillShape = RoundedCornerShape(16.dp)
            Surface(
                shape = sysPillShape,
                color = colors.surfaceContainerHigh.copy(alpha = if (hasBackdrop) 0.86f else 1f)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.then(com.pocketlauncher.ui.components.etchedGlass()).padding(horizontal = 6.dp, vertical = 4.dp)
                ) {
                    IconButton(
                        onClick = onSwitchPrevCollection,
                        enabled = canSwitchPrev,
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ChevronLeft,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(onClick = onBackToSystems)
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        if (activeCollection is GameHubCollection.System) {
                            GameSystemBadgeMini(system = activeCollection.system, size = 22.dp, highlighted = true)
                        }
                        Text(
                            text = activeCollection.label(),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = colors.onSurface,
                            maxLines = 1
                        )
                        Text(
                            text = games.size.toString(),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = onSwitchNextCollection,
                        enabled = canSwitchNext,
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            val squircleShape = RoundedCornerShape(12.dp)
            // Compact 3DS-style grid size stepper when in Grid mode
            if (gamesViewMode == GameHubViewMode.GRID) {
                val densityLevels = listOf("COMPACT", "COMFORTABLE", "LARGE")
                val currentDensityIdx = densityLevels.indexOf(prefs.gameHubDensity).let { if (it >= 0) it else 1 }
                Surface(
                    shape = RoundedCornerShape(13.dp),
                    color = colors.surfaceContainerHigh.copy(alpha = if (hasBackdrop) 0.84f else 1f)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        modifier = Modifier.then(com.pocketlauncher.ui.components.etchedGlass()).padding(2.dp)
                    ) {
                        GridSizeIconButton(
                            cellsPerSide = 3,
                            enabled = currentDensityIdx > 0,
                            contentDescription = stringResource(R.string.pocket_hub_density_compact),
                            onClick = {
                                val next = densityLevels[(currentDensityIdx - 1).coerceAtLeast(0)]
                                LauncherSettings.setGameHubDensity(context, next)
                            }
                        )
                        GridSizeIconButton(
                            cellsPerSide = 2,
                            enabled = currentDensityIdx < densityLevels.lastIndex,
                            contentDescription = stringResource(R.string.pocket_hub_density_large),
                            onClick = {
                                val next = densityLevels[(currentDensityIdx + 1).coerceAtMost(densityLevels.lastIndex)]
                                LauncherSettings.setGameHubDensity(context, next)
                            }
                        )
                    }
                }
            }

            // Quick view mode switcher (LIST -> GRID -> CAROUSEL)
            FilledTonalIconButton(
                onClick = {
                    val nextMode = when (gamesViewMode) {
                        GameHubViewMode.LIST -> GameHubViewMode.GRID
                        GameHubViewMode.GRID -> GameHubViewMode.CAROUSEL
                        GameHubViewMode.CAROUSEL -> GameHubViewMode.LIST
                    }
                    LauncherSettings.setGameHubGamesViewMode(context, nextMode.name)
                },
                shape = squircleShape,
                modifier = Modifier.size(36.dp)
            ) {
                Icon(
                    imageVector = when (gamesViewMode) {
                        GameHubViewMode.LIST -> Icons.Rounded.ViewAgenda
                        GameHubViewMode.GRID -> Icons.Rounded.GridView
                        GameHubViewMode.CAROUSEL -> Icons.Rounded.ViewCarousel
                    },
                    contentDescription = stringResource(R.string.game_hub_settings_games_view_mode),
                    modifier = Modifier.size(19.dp)
                )
            }

            // Filters button (replaces inline search bar)
            Surface(
                shape = squircleShape,
                color = if (activeFilterCount > 0) colors.primaryContainer else colors.surfaceContainerHigh,
                border = if (activeFilterCount > 0) BorderStroke(1.dp, colors.primary.copy(alpha = 0.6f)) else null,
                modifier = Modifier
                    .height(36.dp)
                    .clip(squircleShape)
                    .clickable(onClick = onOpenFilters)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(horizontal = 11.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.FilterList,
                        contentDescription = stringResource(R.string.pocket_hub_filters_title),
                        tint = if (activeFilterCount > 0) colors.onPrimaryContainer else colors.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = stringResource(R.string.pocket_hub_filters_title),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (activeFilterCount > 0) FontWeight.Bold else FontWeight.SemiBold,
                        color = if (activeFilterCount > 0) colors.onPrimaryContainer else colors.onSurface,
                        maxLines = 1
                    )
                    if (activeFilterCount > 0) {
                        Surface(
                            shape = CircleShape,
                            color = colors.primary
                        ) {
                            Text(
                                text = activeFilterCount.toString(),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = colors.onPrimary,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                            )
                        }
                    }
                }
            }

            FilledTonalIconToggleButton(
                checked = favoritesFirst,
                onCheckedChange = onFavoritesFirstChange,
                shape = squircleShape,
                modifier = Modifier.size(36.dp)
            ) {
                Icon(
                    imageVector = if (favoritesFirst) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                    contentDescription = stringResource(R.string.game_hub_settings_favorites_first),
                    modifier = Modifier.size(19.dp)
                )
            }

            FilledTonalIconButton(
                onClick = onOpenSettings,
                shape = squircleShape,
                modifier = Modifier.size(36.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Settings,
                    contentDescription = stringResource(R.string.settings_game_hub_title),
                    modifier = Modifier.size(19.dp)
                )
            }
        }

        // Main Split Explorer
        if (games.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = colors.surfaceContainerLow,
                    border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.4f))
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(24.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.game_hub_empty_filter_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.onSurface
                        )
                        Text(
                            text = if (activeFilterCount > 0) stringResource(R.string.pocket_hub_filter_no_matches)
                            else stringResource(R.string.game_hub_empty_filter_body),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant
                        )
                        if (activeFilterCount > 0) {
                            Spacer(modifier = Modifier.height(4.dp))
                            androidx.compose.material3.FilledTonalButton(
                                onClick = onClearFilters,
                                shape = CircleShape
                            ) {
                                Text(stringResource(R.string.pocket_hub_filter_clear))
                            }
                        }
                    }
                }
            }
        } else if (gamesViewMode == GameHubViewMode.GRID) {
            GameHubGamesGridView(
                collectionKey = activeCollection.key,
                games = games,
                recentGameIds = recentGameIds,
                raSummaries = raSummaries,
                focusedIndex = focusedIndex,
                showSystemTag = prefs.gameHubShowSystemBadges && activeCollection !is GameHubCollection.System,
                prefs = prefs,
                usingGamepad = usingGamepad,
                hasBackdrop = hasBackdrop,
                bottomContentPadding = bottomContentPadding,
                onGridColumnsChange = onGridColumnsChange,
                onFocusGame = onFocusGame,
                onPlayGame = onPlayGame,
                onOpenGameOptions = onOpenGameOptions,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp)
            )
        } else if (gamesViewMode == GameHubViewMode.CAROUSEL) {
            GameHubGamesCarouselView(
                collectionKey = activeCollection.key,
                games = games,
                recentGameIds = recentGameIds,
                raSummaries = raSummaries,
                focusedIndex = focusedIndex,
                showSystemTag = prefs.gameHubShowSystemBadges && activeCollection !is GameHubCollection.System,
                prefs = prefs,
                usingGamepad = usingGamepad,
                hasBackdrop = hasBackdrop,
                bottomContentPadding = bottomContentPadding,
                onFocusGame = onFocusGame,
                onPlayGame = onPlayGame,
                onOpenGameOptions = onOpenGameOptions,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            )
        } else {
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp)
            ) {
                val panelCorner = when (prefs.gameHubCornerRadius) {
                    "SOFT" -> 12.dp
                    "EXPRESSIVE" -> 28.dp
                    else -> 20.dp
                }
                val isSplitLayout = maxWidth >= 500.dp
                if (isSplitLayout) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Left column (~42%): Fast game list
                        val panelShape = RoundedCornerShape(panelCorner)
                        Surface(
                            shape = panelShape,
                            color = colors.surfaceContainerLow.copy(alpha = if (hasBackdrop) 0.84f else 1f),
                            modifier = Modifier
                                .weight(0.42f)
                                .fillMaxHeight()
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .then(com.pocketlauncher.ui.components.etchedGlass())
                            ) {
                                LazyColumn(
                                    state = listState,
                                    contentPadding = PaddingValues(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .verticalFade(listState, topOnly = true)
                                ) {
                                    itemsIndexed(games, key = { _, g -> g.id }) { idx, game ->
                                        GameListRow(
                                            game = game,
                                            isSelected = idx == focusedIndex,
                                            showFocusRing = usingGamepad && idx == focusedIndex,
                                            showSystemTag = prefs.gameHubShowSystemBadges && activeCollection !is GameHubCollection.System,
                                            showPlaytime = prefs.gameHubShowPlaytimeInList,
                                            isRecent = game.id in recentGameIds,
                                            isCompleted = game.isBeaten(raSummaries[game.id]),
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

                        // Right column (~58%): Cover + physical media (top) & rich metadata (bottom)
                        Surface(
                            shape = panelShape,
                            color = colors.surfaceContainerLow.copy(alpha = if (hasBackdrop) 0.84f else 1f),
                            modifier = Modifier
                                .weight(0.58f)
                                .fillMaxHeight()
                        ) {
                            GameInspectorPane(
                                game = selectedGame,
                                prefs = prefs,
                                rightStickY = rightStickY,
                                showInlineActions = !isDualScreenActive,
                                onPlay = { selectedGame?.let(onPlayGame) },
                                onToggleFavorite = { selectedGame?.let(onToggleFavorite) },
                                onScrape = { selectedGame?.let(onScrapeGame) },
                                onDetails = { selectedGame?.let(onOpenGameOptions) }
                            )
                        }
                    }
                } else {
                    // Compact portrait/phone layout: stacked inspector + list
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = colors.surfaceContainerLow,
                            border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.35f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(0.46f)
                        ) {
                            GameInspectorPane(
                                game = selectedGame,
                                prefs = prefs,
                                rightStickY = rightStickY,
                                showInlineActions = true,
                                onPlay = { selectedGame?.let(onPlayGame) },
                                onToggleFavorite = { selectedGame?.let(onToggleFavorite) },
                                onScrape = { selectedGame?.let(onScrapeGame) },
                                onDetails = { selectedGame?.let(onOpenGameOptions) }
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = colors.surfaceContainerLow,
                            border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.35f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(0.54f)
                        ) {
                            LazyColumn(
                                state = listState,
                                contentPadding = PaddingValues(8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier
                                    .fillMaxSize()
                                    .verticalFade(listState, topOnly = true)
                            ) {
                                itemsIndexed(games, key = { _, g -> g.id }) { idx, game ->
                                    GameListRow(
                                        game = game,
                                        isSelected = idx == focusedIndex,
                                        showFocusRing = usingGamepad && idx == focusedIndex,
                                        showSystemTag = prefs.gameHubShowSystemBadges && activeCollection !is GameHubCollection.System,
                                        showPlaytime = prefs.gameHubShowPlaytimeInList,
                                        isRecent = game.id in recentGameIds,
                                        isCompleted = game.isBeaten(raSummaries[game.id]),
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
                }
            }
        }
    }

    // Floating Alphabet Jump HUD (purely visual, never intercepts touch/gamepad)
    var showAlphaHud by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    var displayedAlphaChar by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf<Char?>(null) }
    LaunchedEffect(alphaJumpLetter, alphaJumpTick) {
        if (alphaJumpLetter != null && alphaJumpTick > 0) {
            displayedAlphaChar = alphaJumpLetter
            showAlphaHud = true
            kotlinx.coroutines.delay(750L)
            showAlphaHud = false
        } else if (alphaJumpLetter == null) {
            showAlphaHud = false
        }
    }
    val animationsEnabled = LocalAnimationsEnabled.current
    val hudAlpha by animateFloatAsState(
        targetValue = if (showAlphaHud) 1f else 0f,
        animationSpec = if (animationsEnabled) MaterialTheme.motionScheme.fastEffectsSpec() else androidx.compose.animation.core.snap(),
        label = "alphaJumpHudAlpha"
    )
    val hudScale by animateFloatAsState(
        targetValue = if (showAlphaHud) 1f else 0.86f,
        animationSpec = if (animationsEnabled) MaterialTheme.motionScheme.fastSpatialSpec() else androidx.compose.animation.core.snap(),
        label = "alphaJumpHudScale"
    )
    val hudChar = displayedAlphaChar
    if (hudChar != null && hudAlpha > 0.01f) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    alpha = hudAlpha
                    scaleX = hudScale
                    scaleY = hudScale
                }
        ) {
            Surface(
                shape = RoundedCornerShape(26.dp),
                color = colors.surfaceContainerHighest.copy(alpha = 0.94f),
                border = BorderStroke(1.5.dp, colors.primary.copy(alpha = 0.55f)),
                tonalElevation = 6.dp,
                shadowElevation = 10.dp,
                modifier = Modifier.size(84.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxSize()
                        .then(com.pocketlauncher.ui.components.etchedGlass())
                ) {
                    Text(
                        text = hudChar.toString(),
                        style = MaterialTheme.typography.displayMedium,
                        fontWeight = FontWeight.Bold,
                        color = colors.primary,
                        maxLines = 1
                    )
                }
            }
        }
    }
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun GameListRow(
    game: GameEntry,
    isSelected: Boolean,
    showFocusRing: Boolean,
    showSystemTag: Boolean,
    showPlaytime: Boolean = false,
    isRecent: Boolean = false,
    isCompleted: Boolean = false,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val animationsEnabled = LocalAnimationsEnabled.current
    val focusProgress by animateFloatAsState(
        targetValue = if (isSelected) 1f else 0f,
        animationSpec = if (animationsEnabled) {
            androidx.compose.animation.core.tween(
                durationMillis = 120,
                easing = androidx.compose.animation.core.FastOutSlowInEasing
            )
        } else {
            androidx.compose.animation.core.snap()
        },
        label = "gameRowFocus"
    )
    val bg = androidx.compose.ui.graphics.lerp(
        colors.surfaceContainerLow.copy(alpha = 0.01f),
        colors.secondaryContainer,
        focusProgress
    )
    val fg = androidx.compose.ui.graphics.lerp(colors.onSurface, colors.onSecondaryContainer, focusProgress)
    val borderAlpha = if (showFocusRing) focusProgress else 0f
    val shape = RoundedCornerShape(14.dp)

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                val s = 1f + 0.012f * focusProgress
                scaleX = s
                scaleY = s
            }
            .clip(shape)
            .background(bg)
            .then(
                if (borderAlpha > 0.01f) Modifier.border(1.5.dp, colors.primary.copy(alpha = borderAlpha), shape)
                else Modifier
            )
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        if (focusProgress > 0.05f) {
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height((18f * focusProgress).dp)
                    .clip(CircleShape)
                    .background(colors.primary.copy(alpha = focusProgress))
            )
        }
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
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
            color = fg,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (showSystemTag) {
            GameSystem.fromId(game.systemId)?.let { sys ->
                Text(
                    text = sys.shortCode,
                    style = MaterialTheme.typography.labelSmall,
                    color = fg.copy(alpha = 0.65f),
                    maxLines = 1
                )
            }
        }
        if (showPlaytime && game.playTimeSeconds > 0L) {
            Text(
                text = GameLibraryUtils.formatPlayTime(game.playTimeSeconds),
                style = MaterialTheme.typography.labelSmall,
                color = fg.copy(alpha = 0.65f),
                maxLines = 1
            )
        }
        if (isRecent) {
            Icon(
                imageVector = Icons.Rounded.History,
                contentDescription = null,
                tint = fg.copy(alpha = 0.55f),
                modifier = Modifier.size(14.dp)
            )
        }
        if (game.isFavorite) {
            Icon(
                imageVector = Icons.Rounded.Star,
                contentDescription = null,
                tint = if (isSelected) colors.primary else colors.tertiary,
                modifier = Modifier.size(15.dp)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun GameInspectorPane(
    game: GameEntry?,
    prefs: LauncherPrefs,
    rightStickY: Float = 0f,
    showInlineActions: Boolean,
    onPlay: () -> Unit,
    onToggleFavorite: () -> Unit,
    onScrape: () -> Unit,
    onDetails: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val context = LocalContext.current
    val animationsEnabled = LocalAnimationsEnabled.current

    AnimatedContent(
        targetState = game,
        contentKey = { it?.id },
        transitionSpec = {
            if (animationsEnabled) {
                val ease = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
                (fadeIn(tween(150, easing = ease)) +
                    slideInVertically(tween(155, easing = ease)) { (it * 0.008f).toInt() }) togetherWith
                    fadeOut(tween(95))
            } else {
                EnterTransition.None togetherWith ExitTransition.None
            }
        },
        label = "gameInspectorTransition"
    ) { target ->
        if (target == null) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.SportsEsports,
                    contentDescription = null,
                    tint = colors.onSurfaceVariant.copy(alpha = 0.3f),
                    modifier = Modifier.size(48.dp)
                )
            }
        } else {
            val secondaryArtUri = if (prefs.gameHubShowPhysicalArt) {
                target.physicalMediaUri ?: target.box3dUri ?: target.miximageUri ?: target.screenshotUri
            } else target.screenshotUri
            val isSecondaryScreenshot = secondaryArtUri != null && secondaryArtUri == target.screenshotUri
            val installedForSystem = remember(target.systemId) {
                if (target.androidComponentName != null) emptyList()
                else EmulatorCatalog.getInstalledEmulatorsForSystem(context, target.systemId)
            }
            val emulatorLabel = remember(target.systemId, target.androidComponentName, target.customEmulatorPackage, prefs.gameHubSystemEmulators, installedForSystem) {
                if (target.androidComponentName != null) {
                    "Android"
                } else {
                    val pkg = target.customEmulatorPackage ?: prefs.gameHubSystemEmulators[target.systemId]
                    installedForSystem.firstOrNull { it.packageName == pkg }?.definition?.displayName
                        ?: installedForSystem.firstOrNull()?.definition?.displayName
                        ?: pkg?.substringAfterLast('.')
                }
            }
            val heroBackdropUri = target.fanartUri ?: target.screenshotUri ?: target.coverUri

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Top Showcase Stage (56% height): Atmospheric art stage with crisp Cover + Screenshot/Physical art
                val stageShape = RoundedCornerShape(18.dp)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(0.56f)
                        .clip(stageShape)
                        .background(colors.surfaceContainer)
                ) {
                    if (!heroBackdropUri.isNullOrBlank()) {
                        GameArtImage(
                            game = target,
                            preferredUri = heroBackdropUri,
                            maxDimension = 512,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .blur(14.dp)
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    androidx.compose.ui.graphics.Brush.verticalGradient(
                                        listOf(
                                            colors.surface.copy(alpha = 0.42f),
                                            colors.surface.copy(alpha = 0.72f)
                                        )
                                    )
                                )
                        )
                    }

                    BoxWithConstraints(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(10.dp)
                    ) {
                        val stageW = maxWidth
                        val stageH = maxHeight
                        val hasSecondary = !secondaryArtUri.isNullOrBlank()
                        val coverBitmap = rememberLoadedArtBitmap(
                            game = target,
                            preferredUri = target.coverUri,
                            maxDimension = 540
                        )
                        val coverAspect = remember(coverBitmap, target.systemId) {
                            if (coverBitmap != null && coverBitmap.height > 0) {
                                (coverBitmap.width.toFloat() / coverBitmap.height.toFloat()).coerceIn(0.54f, 1.85f)
                            } else {
                                systemDefaultBoxAspect(target.systemId)
                            }
                        }
                        // Give the uncropped box art priority (up to 64% width when physical media/screenshot is shown)
                        val maxCoverW = stageW * (if (hasSecondary) 0.64f else 0.52f)
                        val rawCoverW = stageH * coverAspect
                        val coverW: androidx.compose.ui.unit.Dp
                        val coverH: androidx.compose.ui.unit.Dp
                        if (rawCoverW > maxCoverW) {
                            coverW = maxCoverW
                            coverH = (maxCoverW / coverAspect).coerceAtMost(stageH)
                        } else {
                            coverW = rawCoverW
                            coverH = stageH
                        }

                        Row(
                            modifier = Modifier.fillMaxSize(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Uncropped box art at its exact natural aspect ratio
                            val coverShape = RoundedCornerShape(12.dp)
                            Surface(
                                shape = coverShape,
                                color = colors.surfaceContainerHigh.copy(alpha = 0.65f),
                                border = BorderStroke(1.dp, androidx.compose.ui.graphics.Color.White.copy(alpha = 0.14f)),
                                shadowElevation = 6.dp,
                                modifier = Modifier
                                    .width(coverW)
                                    .height(coverH)
                            ) {
                                if (coverBitmap != null) {
                                    androidx.compose.foundation.Image(
                                        bitmap = coverBitmap,
                                        contentDescription = target.title,
                                        contentScale = ContentScale.FillBounds,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    GameArtImage(
                                        game = target,
                                        preferredUri = target.coverUri,
                                        maxDimension = 540,
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            }

                            if (hasSecondary) {
                                val artShape = RoundedCornerShape(14.dp)
                                Surface(
                                    shape = artShape,
                                    color = if (isSecondaryScreenshot) colors.surfaceContainerHigh.copy(alpha = 0.55f) else androidx.compose.ui.graphics.Color.Transparent,
                                    shadowElevation = if (isSecondaryScreenshot) 4.dp else 0.dp,
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight(if (isSecondaryScreenshot) 1f else 0.84f)
                                ) {
                                    GameArtImage(
                                        game = target,
                                        preferredUri = secondaryArtUri,
                                        maxDimension = 540,
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(if (isSecondaryScreenshot) 2.dp else 4.dp)
                                    )
                                }
                            } else {
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight(),
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        text = target.cleanTitle,
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = colors.onSurface,
                                        maxLines = 3,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    val devPub = listOfNotNull(target.developer, target.publisher)
                                        .distinct()
                                        .joinToString(" · ")
                                    if (devPub.isNotBlank()) {
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = devPub,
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

                // Bottom Details Zone (44% height): Title header + pill metadata chips + framed scrollable description
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(0.44f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (!secondaryArtUri.isNullOrBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = target.cleanTitle,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val devPub = listOfNotNull(target.developer, target.publisher)
                                    .distinct()
                                    .joinToString(" · ")
                                if (devPub.isNotBlank()) {
                                    Text(
                                        text = devPub,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    // Metadata chips
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        target.releaseYear?.let { MetaChip(it) }
                        target.genre?.let { MetaChip(it) }
                        target.players?.let { MetaChip(stringResource(R.string.game_hub_meta_players, it)) }
                        target.rating?.let { r ->
                            val stars = String.format(Locale.ROOT, "%.1f", r * 5f)
                            MetaChip("★ $stars")
                        }
                        if (target.playTimeSeconds > 0L) {
                            MetaChip(GameLibraryUtils.formatPlayTime(target.playTimeSeconds))
                        }
                        emulatorLabel?.let { MetaChip(it, emphasized = true) }
                    }

                    // Scrollable description inside subtle tonal card (touch + right stick)
                    val descScroll = rememberScrollState()
                    val latestStickY by androidx.compose.runtime.rememberUpdatedState(rightStickY)
                    val isStickActive = kotlin.math.abs(rightStickY) > 0.25f
                    LaunchedEffect(isStickActive, target.id) {
                        if (isStickActive) {
                            while (kotlin.math.abs(latestStickY) > 0.25f) {
                                val delta = (latestStickY * 22f).toInt()
                                descScroll.scrollTo((descScroll.value + delta).coerceIn(0, descScroll.maxValue))
                                kotlinx.coroutines.delay(16L)
                            }
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = colors.surfaceContainer.copy(alpha = 0.55f),
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(descScroll)
                                .padding(horizontal = 10.dp, vertical = 8.dp)
                        ) {
                            val desc = target.description?.takeIf { it.isNotBlank() }
                            Text(
                                text = desc ?: stringResource(R.string.game_hub_no_description),
                                style = MaterialTheme.typography.bodySmall,
                                color = if (desc != null) colors.onSurface.copy(alpha = 0.88f) else colors.onSurfaceVariant.copy(alpha = 0.7f)
                            )
                        }
                    }

                    if (showInlineActions) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Button(
                                onClick = onPlay,
                                shape = CircleShape,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(stringResource(R.string.game_hub_play), fontWeight = FontWeight.Bold)
                            }
                            FilledTonalIconToggleButton(
                                checked = target.isFavorite,
                                onCheckedChange = { onToggleFavorite() }
                            ) {
                                Icon(
                                    imageVector = if (target.isFavorite) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                                    contentDescription = stringResource(R.string.game_hub_favorite_toggle)
                                )
                            }
                            if (target.androidComponentName == null) {
                                FilledTonalIconButton(onClick = onScrape) {
                                    Icon(
                                        imageVector = Icons.Rounded.CloudDownload,
                                        contentDescription = stringResource(R.string.game_hub_scrape_game)
                                    )
                                }
                            }
                            FilledTonalIconButton(onClick = onDetails) {
                                Icon(
                                    imageVector = Icons.Rounded.Info,
                                    contentDescription = stringResource(R.string.game_hub_details_hint)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MetaChip(
    label: String,
    emphasized: Boolean = false
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        shape = CircleShape,
        color = if (emphasized) colors.primaryContainer else colors.surfaceContainerHigh
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (emphasized) FontWeight.SemiBold else FontWeight.Medium,
            color = if (emphasized) colors.onPrimaryContainer else colors.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}
