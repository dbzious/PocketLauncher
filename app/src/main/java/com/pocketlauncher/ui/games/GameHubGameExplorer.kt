package com.pocketlauncher.ui.games

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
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
import androidx.compose.foundation.basicMarquee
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
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.MoreVert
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
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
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
    focusedHeaderAction: GamesHeaderAction? = null,
    heroContent: (@Composable (isExpandedShowcase: Boolean) -> Unit)? = null,
    heroVisible: Boolean = false,
    heroSyncKey: Any = Unit,
    onHeroBottomPxChanged: (Float) -> Unit = {},
    onHeroRevealFracChanged: (Float) -> Unit = {},
    rightStickY: Float = 0f,
    bottomContentPadding: androidx.compose.ui.unit.Dp = 0.dp,
    canSwitchPrev: Boolean,
    canSwitchNext: Boolean,
    onOpenFilters: () -> Unit,
    onOpenActivityLog: () -> Unit = {},
    onOpenSurpriseMe: () -> Unit = {},
    onClearFilters: () -> Unit = {},
    onFavoritesFirstChange: (Boolean) -> Unit,
    onSwitchPrevCollection: () -> Unit,
    onSwitchNextCollection: () -> Unit,
    onFocusGame: (Int) -> Unit,
    onPlayGame: (GameEntry) -> Unit,
    onOpenGameOptions: (GameEntry) -> Unit,
    onToggleFavorite: (GameEntry) -> Unit,
    onShowAchievements: (GameEntry) -> Unit = {},
    onScrapeGame: (GameEntry) -> Unit,
    onScrapeGameWithProvider: (GameEntry, String?) -> Unit = { game, _ -> onScrapeGame(game) },
    onBackToSystems: () -> Unit,
    onOpenSettings: () -> Unit,
    onGridColumnsChange: (Int) -> Unit = {},
    savedScrollByCollection: MutableMap<String, Pair<Int, Int>> = remember { mutableMapOf() },
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val itemFocusActive = usingGamepad && focusedHeaderAction == null
    val context = LocalContext.current
    val explorerAnimationsEnabled = LocalAnimationsEnabled.current
    val gamesViewMode = remember(prefs.gameHubGamesViewMode) {
        GameHubViewMode.fromName(prefs.gameHubGamesViewMode)
    }
    val raSummaries by com.pocketlauncher.data.games.RetroAchievementsService.summariesByGameId.collectAsState()
    val listState = rememberLazyListState(
        initialFirstVisibleItemIndex = savedScrollByCollection[activeCollection.key]?.first ?: (focusedIndex - 3).coerceAtLeast(0),
        initialFirstVisibleItemScrollOffset = savedScrollByCollection[activeCollection.key]?.second ?: 0
    )
    val selectedGame = games.getOrNull(focusedIndex)

    // Ultra-smooth critically damped spring scroll (preserves momentum during continuous D-Pad hold)
    val smoothSpring = remember { spring<Float>(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 220f) }
    var didInitialSnap by remember(activeCollection.key, gamesViewMode) { mutableStateOf(false) }
    var lastScrolledFocusIndex by remember(activeCollection.key, gamesViewMode) { mutableStateOf(-1) }
    LaunchedEffect(activeCollection.key, listState, didInitialSnap) {
        if (!didInitialSnap) return@LaunchedEffect
        snapshotFlow { listState.firstVisibleItemIndex to listState.firstVisibleItemScrollOffset }
            .collect { pos ->
                if (games.isNotEmpty()) {
                    savedScrollByCollection[activeCollection.key] = pos
                }
            }
    }
    val focusedGameId = selectedGame?.id
    LaunchedEffect(activeCollection.key, focusedIndex, focusedGameId, gamesViewMode) {
        if (gamesViewMode != GameHubViewMode.LIST) return@LaunchedEffect
        if (games.isEmpty() || focusedIndex !in games.indices) return@LaunchedEffect
        val indexUnchangedListReordered = didInitialSnap && lastScrolledFocusIndex == focusedIndex
        lastScrolledFocusIndex = focusedIndex
        if (!didInitialSnap) {
            if (listState.layoutInfo.visibleItemsInfo.isEmpty()) {
                snapshotFlow { listState.layoutInfo.visibleItemsInfo.isNotEmpty() }.first { it }
            }
            val savedPos = savedScrollByCollection[activeCollection.key]
            if (savedPos != null && savedPos.first in games.indices) {
                listState.scrollToItem(savedPos.first, savedPos.second)
            } else {
                val info = listState.layoutInfo
                val viewportHeight = (info.viewportEndOffset - info.viewportStartOffset).coerceAtLeast(1)
                val estItemHeight = info.visibleItemsInfo.firstOrNull()?.size ?: 48
                val centerOffset = -((viewportHeight - estItemHeight) / 2).coerceAtLeast(0)
                listState.scrollToItem(focusedIndex, centerOffset)
            }
            didInitialSnap = true
            return@LaunchedEffect
        }
        val info = listState.layoutInfo
        val visible = info.visibleItemsInfo
        val viewportHeight = (info.viewportEndOffset - info.viewportStartOffset).coerceAtLeast(1)
        val viewportCenter = (info.viewportStartOffset + info.viewportEndOffset) / 2
        val item = visible.firstOrNull { it.index == focusedIndex }
        if (item == null || indexUnchangedListReordered) {
            val estItemHeight = visible.firstOrNull()?.size ?: 48
            val centerOffset = -((viewportHeight - estItemHeight) / 2).coerceAtLeast(0)
            listState.scrollToItem(focusedIndex, centerOffset)
        } else {
            val itemCenter = item.offset + item.size / 2
            val delta = itemCenter - viewportCenter
            val deadzone = (item.size * 0.25f).toInt().coerceAtLeast(6)
            if (kotlin.math.abs(delta) > deadzone) {
                if (!explorerAnimationsEnabled || kotlin.math.abs(delta) > viewportHeight * 0.9f) {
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
    val hasBackdrop = prefs.gameHubUseLauncherWallpaper || prefs.gameHubUseGameArtBackdrop || !explorerBgUri.isNullOrBlank()
    val usesWindowThemeBg = prefs.gameHubUseLauncherWallpaper || prefs.gameHubUseGameArtBackdrop || (hasBackdrop && !isBlurredGameArt)
    val sheetBgColor = when {
        prefs.gameHubAmoledSurface -> androidx.compose.ui.graphics.Color.Black
        hasBackdrop -> colors.surface.copy(alpha = 0.16f)
        else -> surfaceBg
    }
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(if (usesWindowThemeBg || heroContent != null) androidx.compose.ui.graphics.Color.Transparent else surfaceBg)
    ) {
        if (hasBackdrop && isBlurredGameArt && !prefs.gameHubUseGameArtBackdrop && !(heroContent != null && heroVisible)) {
            val blurDp = com.pocketlauncher.data.LauncherSettings.blurFractionToRenderDp(
                prefs.gameHubBackdropBlur,
                androidx.compose.ui.platform.LocalDensity.current.density
            )
            RemoteOrLocalImage(
                uriString = explorerBgUri,
                contentDescription = null,
                maxDimension = 960,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .then(if (blurDp > 0.2f) Modifier.blur(blurDp.dp) else Modifier)
            )
            val dim = prefs.gameHubBackdropDim.coerceIn(0f, 1f)
            if (dim > 0.005f) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(androidx.compose.ui.graphics.Color.Black.copy(alpha = dim))
                )
            }
        }
    PocketHubHeroSheetContainer(
        heroSupported = heroContent != null,
        heroVisible = heroVisible,
        defaultHeroHeightFraction = 0.30f,
        minHeroHeight = 118.dp,
        maxHeroHeight = 198.dp,
        sheetBgColor = sheetBgColor,
        transparentSheetWhenFlat = usesWindowThemeBg,
        bottomInset = bottomContentPadding,
        hapticEnabled = prefs.hapticEnabled,
        syncKey = heroSyncKey,
        onSheetTopInWindowChanged = onHeroBottomPxChanged,
        onRevealFractionChanged = onHeroRevealFracChanged,
        heroContent = heroContent,
        headerContent = {
        // Slim compact header bar
        val backFocused = usingGamepad && focusedHeaderAction == GamesHeaderAction.BACK
        val prevFocused = usingGamepad && focusedHeaderAction == GamesHeaderAction.PREV_COLLECTION
        val nextFocused = usingGamepad && focusedHeaderAction == GamesHeaderAction.NEXT_COLLECTION
        val shrinkFocused = usingGamepad && focusedHeaderAction == GamesHeaderAction.SHRINK_GRID
        val enlargeFocused = usingGamepad && focusedHeaderAction == GamesHeaderAction.ENLARGE_GRID
        val surpriseFocused = usingGamepad && focusedHeaderAction == GamesHeaderAction.SURPRISE_ME
        val filtersFocused = usingGamepad && focusedHeaderAction == GamesHeaderAction.FILTERS
        val favFirstFocused = usingGamepad && focusedHeaderAction == GamesHeaderAction.FAVORITES_FIRST
        val settingsFocused = usingGamepad && focusedHeaderAction == GamesHeaderAction.SETTINGS
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IconButton(
                onClick = onBackToSystems,
                modifier = Modifier
                    .size(36.dp)
                    .then(
                        if (backFocused) {
                            Modifier
                                .background(colors.primaryContainer.copy(alpha = 0.65f), CircleShape)
                                .border(2.dp, colors.primary, CircleShape)
                        } else Modifier
                    )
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
                        modifier = Modifier
                            .size(28.dp)
                            .then(
                                if (prevFocused) {
                                    Modifier
                                        .background(colors.primaryContainer.copy(alpha = 0.65f), CircleShape)
                                        .border(2.dp, colors.primary, CircleShape)
                                } else Modifier
                            )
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
                        modifier = Modifier
                            .size(28.dp)
                            .then(
                                if (nextFocused) {
                                    Modifier
                                        .background(colors.primaryContainer.copy(alpha = 0.65f), CircleShape)
                                        .border(2.dp, colors.primary, CircleShape)
                                } else Modifier
                            )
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
                val currentDensityIdx = densityLevels.indexOf(prefs.gameHubGamesDensity).let { if (it >= 0) it else 1 }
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
                            focused = shrinkFocused,
                            contentDescription = stringResource(R.string.pocket_hub_density_compact),
                            onClick = {
                                val next = densityLevels[(currentDensityIdx - 1).coerceAtLeast(0)]
                                LauncherSettings.setGameHubGamesDensity(context, next)
                            }
                        )
                        GridSizeIconButton(
                            cellsPerSide = 2,
                            enabled = currentDensityIdx < densityLevels.lastIndex,
                            focused = enlargeFocused,
                            contentDescription = stringResource(R.string.pocket_hub_density_large),
                            onClick = {
                                val next = densityLevels[(currentDensityIdx + 1).coerceAtMost(densityLevels.lastIndex)]
                                LauncherSettings.setGameHubGamesDensity(context, next)
                            }
                        )
                    }
                }
            }

            // Surprise Me quick action
            if (prefs.gameHubShowSurpriseMe) {
                FilledTonalIconButton(
                    onClick = onOpenSurpriseMe,
                    shape = squircleShape,
                    modifier = Modifier
                        .size(36.dp)
                        .then(if (surpriseFocused) Modifier.border(2.dp, colors.primary, squircleShape) else Modifier)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Casino,
                        contentDescription = stringResource(R.string.surprise_me_title),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            // Filters button (replaces inline search bar)
            Surface(
                shape = squircleShape,
                color = if (activeFilterCount > 0) colors.primaryContainer else colors.surfaceContainerHigh,
                border = when {
                    filtersFocused -> BorderStroke(2.dp, colors.primary)
                    activeFilterCount > 0 -> BorderStroke(1.dp, colors.primary.copy(alpha = 0.6f))
                    else -> null
                },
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
                modifier = Modifier
                    .size(36.dp)
                    .then(if (favFirstFocused) Modifier.border(2.dp, colors.primary, squircleShape) else Modifier)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ArrowUpward,
                        contentDescription = null,
                        modifier = Modifier.size(13.dp)
                    )
                    Icon(
                        imageVector = if (favoritesFirst) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                        contentDescription = stringResource(R.string.game_hub_settings_favorites_first),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            FilledTonalIconButton(
                onClick = onOpenSettings,
                shape = squircleShape,
                modifier = Modifier
                    .size(36.dp)
                    .then(if (settingsFocused) Modifier.border(2.dp, colors.primary, squircleShape) else Modifier)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Settings,
                    contentDescription = stringResource(R.string.settings_game_hub_title),
                    modifier = Modifier.size(19.dp)
                )
            }
        }
        },
        bodyContent = {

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
                usingGamepad = itemFocusActive,
                hasBackdrop = hasBackdrop,
                bottomContentPadding = bottomContentPadding,
                onGridColumnsChange = onGridColumnsChange,
                onFocusGame = onFocusGame,
                onPlayGame = onPlayGame,
                onOpenGameOptions = onOpenGameOptions,
                savedScrollByCollection = savedScrollByCollection,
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
                usingGamepad = itemFocusActive,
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
                    .padding(start = 12.dp, end = 12.dp, top = 4.dp)
            ) {
                val panelCorner = when (prefs.gameHubCornerRadius) {
                    "SOFT" -> 12.dp
                    "EXPRESSIVE" -> 28.dp
                    else -> 20.dp
                }
                val isSplitLayout = maxWidth >= 500.dp
                val listPanelColor = colors.surfaceContainerLow.copy(alpha = if (hasBackdrop) 0.84f else 1f)
                if (isSplitLayout) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Left column (~42%): Edge-to-edge fast game list with rounded start & end inside scroll
                        EdgeToEdgeGamesList(
                            games = games,
                            listState = listState,
                            focusedIndex = focusedIndex,
                            itemFocusActive = itemFocusActive,
                            showSystemTag = prefs.gameHubShowSystemBadges && activeCollection !is GameHubCollection.System,
                            showPlaytime = prefs.gameHubShowPlaytimeInList,
                            recentGameIds = recentGameIds,
                            raSummaries = raSummaries,
                            panelCorner = panelCorner,
                            panelColor = listPanelColor,
                            bottomContentPadding = bottomContentPadding,
                            onFocusGame = onFocusGame,
                            onPlayGame = onPlayGame,
                            onOpenGameOptions = onOpenGameOptions,
                            modifier = Modifier
                                .weight(0.42f)
                                .fillMaxHeight()
                        )

                        // Right column (~58%): Cover + physical media (top) & rich metadata (bottom), flush to bottom edge
                        Surface(
                            shape = RoundedCornerShape(topStart = panelCorner, topEnd = panelCorner),
                            color = listPanelColor,
                            modifier = Modifier
                                .weight(0.58f)
                                .fillMaxHeight()
                        ) {
                            GameInspectorPane(
                                game = selectedGame,
                                prefs = prefs,
                                rightStickY = rightStickY,
                                showInlineActions = true,
                                compactLayout = heroContent != null && heroVisible,
                                bottomContentPadding = bottomContentPadding,
                                onPlay = { selectedGame?.let(onPlayGame) },
                                onToggleFavorite = { selectedGame?.let(onToggleFavorite) },
                                onAchievements = { selectedGame?.let(onShowAchievements) },
                                onScrape = { selectedGame?.let(onScrapeGame) },
                                onScrapeWithProvider = { provider ->
                                    selectedGame?.let { onScrapeGameWithProvider(it, provider) }
                                },
                                onDetails = { selectedGame?.let(onOpenGameOptions) }
                            )
                        }
                    }
                } else {
                    // Compact portrait/square layout: stacked inspector + edge-to-edge game list
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(panelCorner),
                            color = listPanelColor,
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
                                compactLayout = heroContent != null && heroVisible,
                                bottomContentPadding = 0.dp,
                                onPlay = { selectedGame?.let(onPlayGame) },
                                onToggleFavorite = { selectedGame?.let(onToggleFavorite) },
                                onAchievements = { selectedGame?.let(onShowAchievements) },
                                onScrape = { selectedGame?.let(onScrapeGame) },
                                onScrapeWithProvider = { provider ->
                                    selectedGame?.let { onScrapeGameWithProvider(it, provider) }
                                },
                                onDetails = { selectedGame?.let(onOpenGameOptions) }
                            )
                        }
                        EdgeToEdgeGamesList(
                            games = games,
                            listState = listState,
                            focusedIndex = focusedIndex,
                            itemFocusActive = itemFocusActive,
                            showSystemTag = prefs.gameHubShowSystemBadges && activeCollection !is GameHubCollection.System,
                            showPlaytime = prefs.gameHubShowPlaytimeInList,
                            recentGameIds = recentGameIds,
                            raSummaries = raSummaries,
                            panelCorner = panelCorner,
                            panelColor = listPanelColor,
                            bottomContentPadding = bottomContentPadding,
                            onFocusGame = onFocusGame,
                            onPlayGame = onPlayGame,
                            onOpenGameOptions = onOpenGameOptions,
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(0.54f)
                        )
                    }
                }
            }
        }
        }
    )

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
        val alphaBadgeShape = remember {
            com.pocketlauncher.ui.components.composeMaterialPolygonShape(androidx.compose.material3.MaterialShapes.Cookie9Sided)
        }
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
                shape = alphaBadgeShape,
                color = colors.primaryContainer.copy(alpha = 0.96f),
                tonalElevation = 6.dp,
                shadowElevation = 10.dp,
                modifier = Modifier.size(96.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxSize()
                        .then(com.pocketlauncher.ui.components.etchedGlass())
                ) {
                    if (hudChar == '★') {
                        Icon(
                            imageVector = Icons.Rounded.Star,
                            contentDescription = null,
                            tint = colors.onPrimaryContainer,
                            modifier = Modifier.size(44.dp)
                        )
                    } else {
                        Text(
                            text = hudChar.toString(),
                            style = MaterialTheme.typography.displayMedium,
                            fontWeight = FontWeight.Bold,
                            color = colors.onPrimaryContainer,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
    }
}

@Composable
private fun EdgeToEdgeGamesList(
    games: List<GameEntry>,
    listState: androidx.compose.foundation.lazy.LazyListState,
    focusedIndex: Int,
    itemFocusActive: Boolean,
    showSystemTag: Boolean,
    showPlaytime: Boolean,
    recentGameIds: Set<String>,
    raSummaries: Map<String, com.pocketlauncher.data.games.RetroAchievementsSummary>,
    panelCorner: androidx.compose.ui.unit.Dp,
    panelColor: androidx.compose.ui.graphics.Color,
    bottomContentPadding: androidx.compose.ui.unit.Dp,
    onFocusGame: (Int) -> Unit,
    onPlayGame: (GameEntry) -> Unit,
    onOpenGameOptions: (GameEntry) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        state = listState,
        contentPadding = PaddingValues(bottom = 12.dp + bottomContentPadding),
        verticalArrangement = Arrangement.spacedBy(0.dp),
        modifier = modifier
            .clip(RoundedCornerShape(topStart = panelCorner, topEnd = panelCorner))
    ) {
        itemsIndexed(games, key = { _, g -> g.id }) { idx, game ->
            val isFirst = idx == 0
            val isLast = idx == games.lastIndex
            val itemShape = when {
                isFirst && isLast -> RoundedCornerShape(panelCorner)
                isFirst -> RoundedCornerShape(topStart = panelCorner, topEnd = panelCorner)
                isLast -> RoundedCornerShape(bottomStart = panelCorner, bottomEnd = panelCorner)
                else -> androidx.compose.ui.graphics.RectangleShape
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(itemShape)
                    .background(panelColor)
                    .padding(
                        start = 8.dp,
                        end = 8.dp,
                        top = if (isFirst) 8.dp else 2.dp,
                        bottom = if (isLast) 8.dp else 2.dp
                    )
            ) {
                GameListRow(
                    game = game,
                    isSelected = idx == focusedIndex,
                    showFocusRing = itemFocusActive && idx == focusedIndex,
                    showSystemTag = showSystemTag,
                    showPlaytime = showPlaytime,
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
        if (isCompleted) {
            Icon(
                imageVector = Icons.Rounded.EmojiEvents,
                contentDescription = null,
                tint = colors.primary,
                modifier = Modifier.size(16.dp)
            )
        }
        val useMarquee = isSelected && animationsEnabled
        Box(
            modifier = Modifier
                .weight(1f)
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
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                color = fg,
                maxLines = 1,
                softWrap = false,
                overflow = if (useMarquee) TextOverflow.Clip else TextOverflow.Ellipsis,
                modifier = if (useMarquee) {
                    Modifier.graphicsLayer {
                        compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.Offscreen
                    }
                } else {
                    Modifier.fillMaxWidth()
                }
            )
        }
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
    compactLayout: Boolean = false,
    bottomContentPadding: androidx.compose.ui.unit.Dp = 0.dp,
    onPlay: () -> Unit,
    onToggleFavorite: () -> Unit,
    onAchievements: () -> Unit,
    onScrape: () -> Unit,
    onScrapeWithProvider: (String?) -> Unit = { onScrape() },
    onDetails: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val context = LocalContext.current
    val explorerAnimationsEnabled = LocalAnimationsEnabled.current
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
            val (primaryCoverUri, preferFitPrimary) = remember(target, prefs.gameHubArtStyle) {
                target.resolvePreferredArt(prefs.gameHubArtStyle)
            }
            val rawSecondaryArtUri = if (prefs.gameHubShowPhysicalArt) {
                target.physicalMediaUri ?: target.box3dUri ?: target.miximageUri ?: target.screenshotUri
            } else target.screenshotUri
            val secondaryArtUri = rawSecondaryArtUri?.takeIf { it != primaryCoverUri }
            val isSecondaryScreenshot = secondaryArtUri != null && secondaryArtUri == target.screenshotUri
            val installedForSystem = remember(target.systemId) {
                if (target.androidComponentName != null) emptyList()
                else EmulatorCatalog.getInstalledEmulatorsForSystem(context, target.systemId)
            }
            val emulatorBadge = remember(
                target.systemId,
                target.androidComponentName,
                target.customEmulatorPackage,
                target.customRetroArchCore,
                prefs.gameHubSystemEmulators,
                prefs.gameHubRetroArchCores,
                installedForSystem
            ) {
                EmulatorCatalog.resolveEmulatorBadge(context, target, prefs, installedForSystem)
            }
            val emulatorIcon = rememberPackageIconBitmap(emulatorBadge?.packageName)
            val heroBackdropUri = target.effectiveBackdropUri
            val effectiveBottomPad = maxOf(10.dp, bottomContentPadding)
            val heroMetrics = LocalHeroSheetMetrics.current
            val heroProg = (heroMetrics?.heroVisibleProgress ?: if (compactLayout) 1f else 0f).coerceIn(0f, 1f)
            val detailsProg = (1f - heroProg).coerceIn(0f, 1f)
            // Constant target details height and base full-stage height computed from the fixed full-screen body height
            // (never from animated sheetHeight), so State 0 and State 2 are pixel-identical and the assets scale
            // purely on the GPU with floating-point coordinates (zero integer re-measurement, zero tremble).
            val fullWeightedAvailDp = remember(heroMetrics?.fullBodyHeightDp, showInlineActions, effectiveBottomPad) {
                val fullBody = heroMetrics?.fullBodyHeightDp ?: 380.dp
                val nonWeightedChrome = 10.dp + effectiveBottomPad + 44.dp + (if (showInlineActions) 38.dp else 0.dp) + 24.dp
                (fullBody - nonWeightedChrome).coerceAtLeast(160.dp)
            }
            val fixedNoHeroDetailsHeight = remember(fullWeightedAvailDp, showInlineActions) {
                fullWeightedAvailDp * (if (showInlineActions) 0.44f else 0.40f)
            }
            val baseStageHeightDp = remember(fullWeightedAvailDp, fixedNoHeroDetailsHeight) {
                (fullWeightedAvailDp - fixedNoHeroDetailsHeight - 20.dp).coerceAtLeast(100.dp)
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = 12.dp, end = 12.dp, top = 10.dp, bottom = effectiveBottomPad)
            ) {
                val stageShape = RoundedCornerShape(18.dp)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .clip(stageShape)
                        .background(colors.surfaceContainer)
                ) {
                    if (!heroBackdropUri.isNullOrBlank()) {
                        GameArtImage(
                            game = target,
                            preferredUri = heroBackdropUri,
                            maxDimension = 512,
                            contentScale = ContentScale.Crop,
                            showPlaceholder = false,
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

                    val hasSecondary = !secondaryArtUri.isNullOrBlank()
                    val coverBitmap = rememberLoadedArtBitmap(
                        game = target,
                        preferredUri = primaryCoverUri,
                        maxDimension = 540
                    )
                    val defaultCoverAspect = remember(target.systemId, preferFitPrimary, primaryCoverUri) {
                        if (preferFitPrimary && primaryCoverUri == target.miximageUri) 1.35f
                        else systemDefaultBoxAspect(target.systemId)
                    }
                    val coverAspect = remember(coverBitmap, defaultCoverAspect) {
                        if (coverBitmap != null && coverBitmap.height > 0) {
                            (coverBitmap.width.toFloat() / coverBitmap.height.toFloat()).coerceIn(0.54f, 1.85f)
                        } else {
                            defaultCoverAspect
                        }
                    }

                    // Custom single-pass Layout measuring assets ONCE at their constant full State-2 size and
                    // scaling/centering them purely in GPU floating-point graphicsLayer coordinates (zero integer
                    // re-measurement, zero pixel-parity jitter, zero tremble, pixel-symmetric horizontal margins).
                    val densityLocal = androidx.compose.ui.platform.LocalDensity.current
                    val gapPx = remember(densityLocal) { with(densityLocal) { 14.dp.roundToPx() } }
                    val baseStageHPx = remember(densityLocal, baseStageHeightDp) {
                        with(densityLocal) { baseStageHeightDp.roundToPx() }.coerceAtLeast(1)
                    }
                    val secondaryAspect = if (isSecondaryScreenshot) 1.33f else 1.0f
                    val secondaryHeightFrac = if (isSecondaryScreenshot) 0.90f else 0.82f
                    androidx.compose.ui.layout.Layout(
                        content = {
                            val coverShape = RoundedCornerShape(12.dp)
                            val hasCoverLoaded = coverBitmap != null
                            if (preferFitPrimary) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                    if (coverBitmap != null) {
                                        androidx.compose.foundation.Image(
                                            bitmap = coverBitmap,
                                            contentDescription = target.title,
                                            contentScale = ContentScale.Fit,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    } else if (primaryCoverUri.isNullOrBlank()) {
                                        GameArtImage(
                                            game = target,
                                            preferredUri = null,
                                            maxDimension = 540,
                                            contentScale = ContentScale.Fit,
                                            showPlaceholder = true,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                }
                            } else {
                                Surface(
                                    shape = coverShape,
                                    color = androidx.compose.ui.graphics.Color.Transparent,
                                    border = if (hasCoverLoaded) BorderStroke(1.dp, androidx.compose.ui.graphics.Color.White.copy(alpha = 0.14f)) else null,
                                    shadowElevation = if (hasCoverLoaded) 6.dp else 0.dp,
                                    modifier = Modifier.fillMaxSize()
                                ) {
                                    if (coverBitmap != null) {
                                        androidx.compose.foundation.Image(
                                            bitmap = coverBitmap,
                                            contentDescription = target.title,
                                            contentScale = ContentScale.FillBounds,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    } else if (primaryCoverUri.isNullOrBlank()) {
                                        GameArtImage(
                                            game = target,
                                            preferredUri = null,
                                            maxDimension = 540,
                                            contentScale = ContentScale.Fit,
                                            showPlaceholder = true,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                }
                            }

                            if (hasSecondary) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                    GameArtImage(
                                        game = target,
                                        preferredUri = secondaryArtUri,
                                        maxDimension = 420,
                                        contentScale = ContentScale.Fit,
                                        showPlaceholder = false,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(if (isSecondaryScreenshot) 2.dp else 4.dp)
                                    )
                                }
                            } else {
                                Column(
                                    modifier = Modifier.fillMaxSize(),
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
                        },
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(10.dp)
                    ) { measurables, constraints ->
                        val stageW = constraints.maxWidth.coerceAtLeast(1)
                        val stageH = constraints.maxHeight.coerceAtLeast(1)
                        val stageWf = stageW.toFloat()
                        val stageHf = stageH.toFloat()
                        val gapF = gapPx.toFloat()

                        // Fixed State-2 base dimensions (constant during vertical Hero animation -> zero re-rasterization!)
                        val maxCoverWf = stageWf * (if (hasSecondary) 0.62f else 0.56f)
                        val baseHRef = baseStageHPx.toFloat()
                        val baseRawCoverWf = baseHRef * coverAspect
                        val baseCoverW = if (baseRawCoverWf > maxCoverWf) maxCoverWf.toInt().coerceAtLeast(1)
                        else baseRawCoverWf.toInt().coerceAtLeast(1)
                        val baseCoverH = if (baseRawCoverWf > maxCoverWf) (maxCoverWf / coverAspect).toInt().coerceIn(1, baseStageHPx)
                        else baseStageHPx

                        val coverPlaceable = measurables[0].measure(
                            androidx.compose.ui.unit.Constraints.fixed(baseCoverW, baseCoverH)
                        )

                        // Exact floating-point target size for the current animated stageH
                        val rawCoverWf = stageHf * coverAspect
                        val targetCoverWf: Float
                        val targetCoverHf: Float
                        if (rawCoverWf > maxCoverWf) {
                            targetCoverWf = maxCoverWf
                            targetCoverHf = (maxCoverWf / coverAspect).coerceIn(1f, stageHf)
                        } else {
                            targetCoverWf = rawCoverWf
                            targetCoverHf = stageHf
                        }
                        val coverScale = (targetCoverHf / baseCoverH.toFloat()).coerceIn(0.1f, 2.5f)
                        val centerYf = stageHf * 0.5f

                        if (hasSecondary && measurables.size > 1) {
                            val maxSecWf = (stageWf * 0.34f - gapF).coerceAtLeast(1f)
                            val baseSecTargetHf = baseHRef * secondaryHeightFrac
                            val baseSecW = minOf(maxSecWf, baseSecTargetHf * secondaryAspect).toInt().coerceAtLeast(1)
                            val baseSecH = minOf(baseSecTargetHf, baseSecW / secondaryAspect).toInt().coerceAtLeast(1)
                            val secPlaceable = measurables[1].measure(
                                androidx.compose.ui.unit.Constraints.fixed(baseSecW, baseSecH)
                            )

                            val secTargetHf = stageHf * secondaryHeightFrac
                            val targetSecWf = minOf(maxSecWf, secTargetHf * secondaryAspect).coerceAtLeast(1f)
                            val targetSecHf = minOf(secTargetHf, targetSecWf / secondaryAspect).coerceAtLeast(1f)
                            val secScale = (targetSecHf / baseSecH.toFloat()).coerceIn(0.1f, 2.5f)

                            val totalWf = targetCoverWf + gapF + targetSecWf
                            val startXf = ((stageWf - totalWf) * 0.5f).coerceAtLeast(0f)
                            val coverCenterXf = startXf + targetCoverWf * 0.5f
                            val secCenterXf = startXf + targetCoverWf + gapF + targetSecWf * 0.5f

                            layout(stageW, stageH) {
                                coverPlaceable.placeRelativeWithLayer(0, 0) {
                                    scaleX = coverScale
                                    scaleY = coverScale
                                    translationX = coverCenterXf - baseCoverW * 0.5f
                                    translationY = centerYf - baseCoverH * 0.5f
                                }
                                secPlaceable.placeRelativeWithLayer(0, 0) {
                                    scaleX = secScale
                                    scaleY = secScale
                                    translationX = secCenterXf - baseSecW * 0.5f
                                    translationY = centerYf - baseSecH * 0.5f
                                }
                            }
                        } else if (measurables.size > 1) {
                            val textW = (stageW - targetCoverWf.toInt() - gapPx).coerceAtLeast(1)
                            val textPlaceable = measurables[1].measure(
                                androidx.compose.ui.unit.Constraints.fixed(textW, stageH)
                            )
                            val coverCenterXf = targetCoverWf * 0.5f
                            layout(stageW, stageH) {
                                coverPlaceable.placeRelativeWithLayer(0, 0) {
                                    scaleX = coverScale
                                    scaleY = coverScale
                                    translationX = coverCenterXf - baseCoverW * 0.5f
                                    translationY = centerYf - baseCoverH * 0.5f
                                }
                                textPlaceable.placeRelative(targetCoverWf.toInt() + gapPx, 0)
                            }
                        } else {
                            val coverCenterXf = stageWf * 0.5f
                            layout(stageW, stageH) {
                                coverPlaceable.placeRelativeWithLayer(0, 0) {
                                    scaleX = coverScale
                                    scaleY = coverScale
                                    translationX = coverCenterXf - baseCoverW * 0.5f
                                    translationY = centerYf - baseCoverH * 0.5f
                                }
                            }
                        }
                    }
                }

                // Bottom Details Zone: Title header + scrollable metadata chips & description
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
                // Title + Developer always stay at fixed natural height outside the weighted details block
                // so toggling the Hero NEVER squishes or jumps the header.
                if (!secondaryArtUri.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Column(modifier = Modifier.fillMaxWidth()) {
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

                if (detailsProg > 0.005f) {
                    Spacer(modifier = Modifier.height(8.dp * detailsProg))
                    Column(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(fixedNoHeroDetailsHeight * detailsProg)
                            .graphicsLayer { alpha = detailsProg }
                            .clip(RoundedCornerShape(12.dp))
                            .verticalScroll(descScroll)
                    ) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            target.releaseYear?.let { MetaChip(it) }
                            target.genre?.let { MetaChip(it) }
                            target.rating?.let { r ->
                                GameLibraryUtils.normalizeRating(r)?.takeIf { it > 0f }?.let { norm ->
                                    val stars = String.format(Locale.ROOT, "%.1f", norm * 5f)
                                    MetaChip("★ $stars")
                                }
                            }
                            if (target.isMultiDisc) {
                                MetaChip(
                                    label = target.discs.size.toString(),
                                    leadingIcon = Icons.Rounded.Album
                                )
                            }
                            if (target.playTimeSeconds > 0L) {
                                MetaChip(GameLibraryUtils.formatPlayTime(target.playTimeSeconds))
                            }
                            emulatorBadge?.let { badge ->
                                MetaChip(
                                    label = badge.label,
                                    emphasized = true,
                                    iconBitmap = emulatorIcon
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = colors.surfaceContainer.copy(alpha = 0.55f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 8.dp)
                            ) {
                                val desc = remember(target.description) {
                                    GameLibraryUtils.decodeHtmlEntities(target.description)?.trim()?.takeIf { it.isNotBlank() }
                                }
                                Text(
                                    text = desc ?: stringResource(R.string.game_hub_no_description),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (desc != null) colors.onSurface.copy(alpha = 0.88f) else colors.onSurfaceVariant.copy(alpha = 0.7f)
                                )
                            }
                        }
                    }
                }

                // Pinned action bar outside weighted zones so Play / Fav / Scrape / Options are always full-height & visible
                if (showInlineActions) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Button(
                            onClick = onPlay,
                            shape = CircleShape,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(38.dp)
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.game_hub_play), fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                        FilledTonalIconToggleButton(
                            checked = target.isFavorite,
                            onCheckedChange = { onToggleFavorite() },
                            modifier = Modifier.size(38.dp)
                        ) {
                            Icon(
                                imageVector = if (target.isFavorite) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                                contentDescription = stringResource(R.string.game_hub_favorite_toggle),
                                modifier = Modifier.size(19.dp)
                            )
                        }
                        if (target.androidComponentName == null) {
                            FilledTonalIconButton(
                                onClick = onAchievements,
                                modifier = Modifier.size(38.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.EmojiEvents,
                                    contentDescription = stringResource(R.string.pocket_hub_show_achievements),
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                        Box {
                            var showScraperMenu by remember(target.id) { mutableStateOf(false) }
                            val view = androidx.compose.ui.platform.LocalView.current
                            val availableProviders = remember(
                                target.id,
                                prefs.gameHubTgdbApiKey,
                                prefs.gameHubScreenScraperUser,
                                prefs.gameHubScreenScraperPassword,
                                prefs.gameHubSteamGridDbApiKey
                            ) {
                                com.pocketlauncher.data.games.GameScraper.availableProvidersForGame(target, prefs)
                            }
                            Surface(
                                shape = CircleShape,
                                color = colors.secondaryContainer,
                                contentColor = colors.onSecondaryContainer,
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .combinedClickable(
                                        onClick = onScrape,
                                        onLongClick = {
                                            if (availableProviders.isNotEmpty()) {
                                                if (prefs.hapticEnabled) {
                                                    view.performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS)
                                                }
                                                showScraperMenu = true
                                            }
                                        }
                                    )
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                    Icon(
                                        imageVector = Icons.Rounded.CloudDownload,
                                        contentDescription = stringResource(R.string.game_hub_scrape_game),
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                            }
                            if (showScraperMenu) {
                                val density = androidx.compose.ui.platform.LocalDensity.current
                                val yOffsetPx = with(density) { 44.dp.roundToPx() }
                                androidx.compose.ui.window.Popup(
                                    alignment = Alignment.BottomEnd,
                                    offset = androidx.compose.ui.unit.IntOffset(0, -yOffsetPx),
                                    onDismissRequest = { showScraperMenu = false },
                                    properties = androidx.compose.ui.window.PopupProperties(focusable = true)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = colors.surfaceContainerHigh,
                                        tonalElevation = 4.dp,
                                        shadowElevation = 6.dp,
                                        border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.45f)),
                                        modifier = Modifier.width(190.dp)
                                    ) {
                                        Column(modifier = Modifier.padding(vertical = 6.dp)) {
                                            Text(
                                                text = stringResource(R.string.pocket_hub_scrape_with_title),
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = colors.onSurfaceVariant,
                                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                            )
                                            availableProviders.forEach { providerCode ->
                                                val labelRes = when (providerCode) {
                                                    "SCREENSCRAPER" -> R.string.pocket_hub_scraper_provider_ss
                                                    "STEAMGRIDDB" -> R.string.pocket_hub_scraper_provider_sgdb
                                                    else -> R.string.pocket_hub_scraper_provider_tgdb
                                                }
                                                val isDefault = prefs.gameHubScraperProvider.equals(providerCode, ignoreCase = true)
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clickable {
                                                            showScraperMenu = false
                                                            onScrapeWithProvider(providerCode)
                                                        }
                                                        .padding(horizontal = 14.dp, vertical = 10.dp)
                                                ) {
                                                    Text(
                                                        text = stringResource(labelRes),
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        fontWeight = if (isDefault) FontWeight.Bold else FontWeight.Normal,
                                                        color = if (isDefault) colors.primary else colors.onSurface
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        FilledTonalIconButton(
                            onClick = onDetails,
                            modifier = Modifier.size(38.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MoreVert,
                                contentDescription = stringResource(R.string.game_hub_options_hint),
                                modifier = Modifier.size(19.dp)
                            )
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
    emphasized: Boolean = false,
    iconBitmap: androidx.compose.ui.graphics.ImageBitmap? = null,
    leadingIcon: androidx.compose.ui.graphics.vector.ImageVector? = null
) {
    val colors = MaterialTheme.colorScheme
    val contentColor = if (emphasized) colors.onPrimaryContainer else colors.onSurfaceVariant
    Surface(
        shape = CircleShape,
        color = if (emphasized) colors.primaryContainer else colors.surfaceContainerHigh
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            modifier = Modifier.padding(
                start = if (iconBitmap != null || leadingIcon != null) 6.dp else 8.dp,
                end = 8.dp,
                top = 4.dp,
                bottom = 4.dp
            )
        ) {
            if (iconBitmap != null) {
                androidx.compose.foundation.Image(
                    bitmap = iconBitmap,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(15.dp)
                        .clip(CircleShape)
                )
            } else if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(13.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (emphasized) FontWeight.SemiBold else FontWeight.Medium,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
