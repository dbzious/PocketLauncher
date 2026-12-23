package com.pocketlauncher.ui.games

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CollectionsBookmark
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material.icons.rounded.ViewCarousel
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pocketlauncher.R
import com.pocketlauncher.data.games.GameCollection
import com.pocketlauncher.data.games.GameEntry
import com.pocketlauncher.data.games.GameHubViewMode
import com.pocketlauncher.data.games.GameSystem
import com.pocketlauncher.ui.theme.animSpecOrSnap

internal sealed class GameHubCollection(val key: String) {
    data object All : GameHubCollection("__all__")
    data object Favorites : GameHubCollection("__favorites__")
    data object Recents : GameHubCollection("__recents__")
    data class Custom(val collection: GameCollection) : GameHubCollection("custom:${collection.id}")
    data class System(val system: GameSystem) : GameHubCollection(system.id)
}

@Composable
internal fun GameHubCollection.label(): String = when (this) {
    GameHubCollection.All -> stringResource(R.string.game_hub_collection_all)
    GameHubCollection.Favorites -> stringResource(R.string.game_hub_collection_favorites)
    GameHubCollection.Recents -> stringResource(R.string.game_hub_collection_recents)
    is GameHubCollection.Custom -> collection.name
    is GameHubCollection.System -> system.displayName
}

internal fun gamesForCollection(
    collection: GameHubCollection,
    visibleGames: List<GameEntry>
): List<GameEntry> = when (collection) {
    GameHubCollection.All -> visibleGames
    GameHubCollection.Favorites -> visibleGames.filter { it.isFavorite }
    GameHubCollection.Recents -> visibleGames
        .filter { it.lastPlayedMs > 0L }
        .sortedByDescending { it.lastPlayedMs }
    is GameHubCollection.Custom -> visibleGames.filter { it.id in collection.collection.gameIds }
    is GameHubCollection.System -> visibleGames.filter { it.systemId == collection.system.id }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun GameHubSystemSelector(
    collections: List<GameHubCollection>,
    allGames: List<GameEntry>,
    selectedIndex: Int,
    viewMode: GameHubViewMode,
    prefs: com.pocketlauncher.data.LauncherPrefs,
    isScanning: Boolean,
    usingGamepad: Boolean,
    bottomContentPadding: androidx.compose.ui.unit.Dp = 0.dp,
    onViewModeChange: (GameHubViewMode) -> Unit,
    onGridColumnsChange: (Int) -> Unit,
    onSelectIndex: (Int) -> Unit,
    onOpenCollection: (Int) -> Unit,
    onRescan: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val themeAssets by com.pocketlauncher.data.games.EsDeThemeLoader.activeAssets.collectAsState()
    val useThemeLogos = prefs.gameHubThemeUseLogos && themeAssets.systemLogos.isNotEmpty()
    val useThemeBgs = prefs.gameHubThemeUseBackgrounds &&
        (themeAssets.systemBackgrounds.isNotEmpty() || themeAssets.backgroundVariants.isNotEmpty() || !themeAssets.defaultBackgroundUri.isNullOrBlank())
    fun themeKeyFor(col: GameHubCollection): String? = when (col) {
        is GameHubCollection.System -> col.system.id
        GameHubCollection.All -> "all"
        GameHubCollection.Favorites -> "favorites"
        GameHubCollection.Recents -> "recents"
        is GameHubCollection.Custom -> null
    }
    val densityScale = when (prefs.gameHubDensity) {
        "COMPACT" -> 0.88f
        "LARGE" -> 1.12f
        else -> 1.0f
    }
    val carouselState = rememberLazyListState()
    val gridState = rememberLazyGridState()
    val listState = rememberLazyListState()

    // Ultra-smooth critically damped spring scroll per view mode (preserves momentum during continuous D-Pad hold)
    val smoothSpring = remember { spring<Float>(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 220f) }
    LaunchedEffect(selectedIndex, viewMode) {
        if (selectedIndex !in collections.indices) return@LaunchedEffect
        when (viewMode) {
            GameHubViewMode.CAROUSEL -> {
                val info = carouselState.layoutInfo
                val visible = info.visibleItemsInfo
                val viewportCenter = (info.viewportStartOffset + info.viewportEndOffset) / 2
                val target = visible.firstOrNull { it.index == selectedIndex }
                if (target == null) {
                    carouselState.animateScrollToItem(selectedIndex)
                } else {
                    val delta = (target.offset + target.size / 2) - viewportCenter
                    if (kotlin.math.abs(delta) > 4) {
                        carouselState.animateScrollBy(delta.toFloat(), animationSpec = smoothSpring)
                    }
                }
            }
            GameHubViewMode.GRID -> {
                val info = gridState.layoutInfo
                val visible = info.visibleItemsInfo
                val viewportHeight = (info.viewportEndOffset - info.viewportStartOffset).coerceAtLeast(1)
                val viewportCenter = (info.viewportStartOffset + info.viewportEndOffset) / 2
                val target = visible.firstOrNull { it.index == selectedIndex }
                if (target == null) {
                    gridState.animateScrollToItem(selectedIndex)
                } else {
                    val itemCenter = target.offset.y + target.size.height / 2
                    val delta = itemCenter - viewportCenter
                    if (kotlin.math.abs(delta) > target.size.height / 4) {
                        if (kotlin.math.abs(delta) > viewportHeight * 0.9f) {
                            gridState.scrollBy(delta.toFloat())
                        } else {
                            gridState.animateScrollBy(delta.toFloat(), animationSpec = smoothSpring)
                        }
                    }
                }
            }
            GameHubViewMode.LIST -> {
                val info = listState.layoutInfo
                val visible = info.visibleItemsInfo
                val viewportHeight = (info.viewportEndOffset - info.viewportStartOffset).coerceAtLeast(1)
                val viewportCenter = (info.viewportStartOffset + info.viewportEndOffset) / 2
                val target = visible.firstOrNull { it.index == selectedIndex }
                if (target == null) {
                    val estSize = visible.firstOrNull()?.size ?: 68
                    listState.scrollToItem(selectedIndex, -((viewportHeight - estSize) / 2).coerceAtLeast(0))
                } else {
                    val itemCenter = target.offset + target.size / 2
                    val delta = itemCenter - viewportCenter
                    if (kotlin.math.abs(delta) > target.size / 4) {
                        if (kotlin.math.abs(delta) > viewportHeight * 0.9f) {
                            listState.scrollBy(delta.toFloat())
                        } else {
                            listState.animateScrollBy(delta.toFloat(), animationSpec = smoothSpring)
                        }
                    }
                }
            }
        }
    }

    val countsByCollection = remember(collections, allGames) {
        collections.associate { col -> col.key to gamesForCollection(col, allGames).size }
    }

    val previewGameByCollection = remember(collections, allGames) {
        collections.associate { col ->
            val pool = gamesForCollection(col, allGames)
            val pick = pool.firstOrNull { !it.fanartUri.isNullOrBlank() || !it.screenshotUri.isNullOrBlank() }
                ?: pool.firstOrNull { !it.coverUri.isNullOrBlank() }
                ?: pool.firstOrNull()
            col.key to pick
        }
    }

    val surfaceBg = if (prefs.gameHubAmoledSurface) androidx.compose.ui.graphics.Color.Black else colors.surface
    val hasWindowThemeBg = remember(prefs.gameHubUseLauncherWallpaper, useThemeBgs, selectedIndex, collections, themeAssets, prefs.gameHubThemeBgVariant) {
        if (prefs.gameHubUseLauncherWallpaper) true
        else if (!useThemeBgs) false
        else {
            val col = collections.getOrNull(selectedIndex)
            val key = col?.let { themeKeyFor(it) }
            !themeAssets.resolveBackgroundUri(prefs.gameHubThemeBgVariant, key).isNullOrBlank()
        }
    }
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(if (hasWindowThemeBg) androidx.compose.ui.graphics.Color.Transparent else surfaceBg)
    ) {
    Column(
        modifier = Modifier.fillMaxSize()
    ) {
        // Header bar (without welcome tour or back arrow; with Carousel / Grid / List switcher)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = colors.primaryContainer,
                modifier = Modifier.size(34.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.SportsEsports,
                        contentDescription = null,
                        tint = colors.onPrimaryContainer,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.game_hub_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = colors.onSurface,
                    maxLines = 1
                )
                Text(
                    text = stringResource(
                        R.string.game_hub_select_system_subtitle,
                        allGames.size,
                        collections.count { it is GameHubCollection.System }
                    ),
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // View mode switcher: Carousel / Grid / List
            val viewSwitcherShape = RoundedCornerShape(16.dp)
            Surface(
                shape = viewSwitcherShape,
                color = colors.surfaceContainerHigh.copy(alpha = if (hasWindowThemeBg) 0.84f else 1f)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    modifier = Modifier.then(com.pocketlauncher.ui.components.etchedGlass()).padding(3.dp)
                ) {
                    ViewModeChip(
                        icon = Icons.Rounded.ViewCarousel,
                        contentDescription = stringResource(R.string.game_hub_view_carousel),
                        selected = viewMode == GameHubViewMode.CAROUSEL,
                        onClick = { onViewModeChange(GameHubViewMode.CAROUSEL) }
                    )
                    ViewModeChip(
                        icon = Icons.Rounded.GridView,
                        contentDescription = stringResource(R.string.game_hub_view_grid),
                        selected = viewMode == GameHubViewMode.GRID,
                        onClick = { onViewModeChange(GameHubViewMode.GRID) }
                    )
                    ViewModeChip(
                        icon = Icons.Rounded.ViewAgenda,
                        contentDescription = stringResource(R.string.game_hub_view_list),
                        selected = viewMode == GameHubViewMode.LIST,
                        onClick = { onViewModeChange(GameHubViewMode.LIST) }
                    )
                }
            }

            FilledTonalIconButton(
                enabled = !isScanning,
                onClick = onRescan
            ) {
                if (isScanning) {
                    CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                } else {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = stringResource(R.string.settings_game_hub_scan_now)
                    )
                }
            }
            FilledTonalIconButton(onClick = onOpenSettings) {
                Icon(
                    imageVector = Icons.Rounded.Settings,
                    contentDescription = stringResource(R.string.game_hub_settings_title)
                )
            }
        }

        if (allGames.isEmpty() && collections.none { it is GameHubCollection.System }) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = colors.surfaceContainerLow,
                    border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.5f))
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.padding(horizontal = 28.dp, vertical = 24.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = colors.primaryContainer,
                            modifier = Modifier.size(56.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.FolderOpen,
                                    contentDescription = null,
                                    tint = colors.onPrimaryContainer,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                        }
                        Text(
                            text = stringResource(R.string.game_hub_empty_library_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.onSurface,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = stringResource(R.string.game_hub_empty_library_body),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        Button(onClick = onOpenSettings) {
                            Text(stringResource(R.string.game_hub_open_settings))
                        }
                    }
                }
            }
        } else {
            when (viewMode) {
                GameHubViewMode.CAROUSEL -> {
                    BoxWithConstraints(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        val cardWidth = ((if (maxWidth < 460.dp) 186f else 232f) * densityScale).dp
                        val cardHeight = (maxHeight * 0.80f).coerceIn(168.dp, 286.dp)
                        val horizontalPad = ((maxWidth - cardWidth) / 2).coerceAtLeast(20.dp)

                        LazyRow(
                            state = carouselState,
                            contentPadding = PaddingValues(horizontal = horizontalPad, vertical = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            itemsIndexed(collections, key = { _, c -> c.key }) { idx, col ->
                                val isFocused = idx == selectedIndex
                                val themeKey = themeKeyFor(col)
                                SystemSelectorCard(
                                    collection = col,
                                    count = countsByCollection[col.key] ?: 0,
                                    previewGame = if (prefs.gameHubSystemCardGameArt) previewGameByCollection[col.key] else null,
                                    themeLogoUri = if (useThemeLogos && themeKey != null) themeAssets.systemLogos[themeKey] else null,
                                    themeBgUri = if (!prefs.gameHubSystemCardGameArt && useThemeBgs) themeAssets.resolveBackgroundUri(prefs.gameHubThemeBgVariant, themeKey) else null,
                                    backdropDim = prefs.gameHubBackdropDim,
                                    backdropBlurDp = prefs.gameHubBackdropBlurDp,
                                    cornerStyle = prefs.gameHubCornerRadius,
                                    showSystemName = prefs.gameHubShowSystemNames,
                                    isFocused = isFocused,
                                    showFocusRing = usingGamepad && isFocused,
                                    modifier = Modifier
                                        .width(cardWidth)
                                        .height(cardHeight),
                                    onClick = {
                                        onSelectIndex(idx)
                                        onOpenCollection(idx)
                                    }
                                )
                            }
                        }
                    }

                    // Bottom indicator dots inside an expressive translucent capsule
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 10.dp + bottomContentPadding),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = colors.surfaceContainerHigh.copy(alpha = if (hasWindowThemeBg) 0.72f else 0.85f)
                        ) {
                            val maxDots = 12
                            val windowStart = if (collections.size <= maxDots) 0
                            else (selectedIndex - maxDots / 2).coerceIn(0, collections.size - maxDots)
                            val windowEnd = minOf(collections.size, windowStart + maxDots)
                            Row(
                                modifier = Modifier
                                    .then(com.pocketlauncher.ui.components.etchedGlass())
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                for (idx in windowStart until windowEnd) {
                                    val selected = idx == selectedIndex
                                    val dotColor by animateColorAsState(
                                        targetValue = if (selected) colors.primary else colors.onSurfaceVariant.copy(alpha = 0.45f),
                                        animationSpec = animSpecOrSnap(MaterialTheme.motionScheme.fastEffectsSpec()),
                                        label = "sysDotC_$idx"
                                    )
                                    val dotWidth by animateDpAsState(
                                        targetValue = if (selected) 20.dp else 6.dp,
                                        animationSpec = animSpecOrSnap(MaterialTheme.motionScheme.fastSpatialSpec()),
                                        label = "sysDotW_$idx"
                                    )
                                    Box(
                                        modifier = Modifier
                                            .padding(horizontal = 3.dp)
                                            .size(width = dotWidth, height = 6.dp)
                                            .clip(CircleShape)
                                            .background(dotColor)
                                    )
                                }
                            }
                        }
                    }
                }

                GameHubViewMode.GRID -> {
                    BoxWithConstraints(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    ) {
                        val cols = maxOf(2, ((maxWidth - 24.dp) / (168f * densityScale).dp).toInt())
                        SideEffect { onGridColumnsChange(cols) }

                        LazyVerticalGrid(
                            state = gridState,
                            columns = GridCells.Fixed(cols),
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 10.dp + bottomContentPadding),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            gridItemsIndexed(collections, key = { _, c -> c.key }) { idx, col ->
                                val isFocused = idx == selectedIndex
                                val themeKey = themeKeyFor(col)
                                SystemSelectorCard(
                                    collection = col,
                                    count = countsByCollection[col.key] ?: 0,
                                    previewGame = if (prefs.gameHubSystemCardGameArt) previewGameByCollection[col.key] else null,
                                    themeLogoUri = if (useThemeLogos && themeKey != null) themeAssets.systemLogos[themeKey] else null,
                                    themeBgUri = if (!prefs.gameHubSystemCardGameArt && useThemeBgs) themeAssets.resolveBackgroundUri(prefs.gameHubThemeBgVariant, themeKey) else null,
                                    backdropDim = prefs.gameHubBackdropDim,
                                    backdropBlurDp = prefs.gameHubBackdropBlurDp,
                                    cornerStyle = prefs.gameHubCornerRadius,
                                    showSystemName = prefs.gameHubShowSystemNames,
                                    isFocused = isFocused,
                                    showFocusRing = usingGamepad && isFocused,
                                    compact = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(1.22f),
                                    onClick = {
                                        onSelectIndex(idx)
                                        onOpenCollection(idx)
                                    }
                                )
                            }
                        }
                    }
                }

                GameHubViewMode.LIST -> {
                    LazyColumn(
                        state = listState,
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 8.dp + bottomContentPadding),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    ) {
                        itemsIndexed(collections, key = { _, c -> c.key }) { idx, col ->
                            val isFocused = idx == selectedIndex
                            val themeKey = themeKeyFor(col)
                            SystemSelectorListRow(
                                collection = col,
                                count = countsByCollection[col.key] ?: 0,
                                previewGame = if (prefs.gameHubSystemCardGameArt) previewGameByCollection[col.key] else null,
                                themeLogoUri = if (useThemeLogos && themeKey != null) themeAssets.systemLogos[themeKey] else null,
                                themeBgUri = if (!prefs.gameHubSystemCardGameArt && useThemeBgs) themeAssets.resolveBackgroundUri(prefs.gameHubThemeBgVariant, themeKey) else null,
                                backdropDim = prefs.gameHubBackdropDim,
                                backdropBlurDp = prefs.gameHubBackdropBlurDp,
                                cornerStyle = prefs.gameHubCornerRadius,
                                showSystemName = prefs.gameHubShowSystemNames,
                                isFocused = isFocused,
                                showFocusRing = usingGamepad && isFocused,
                                onClick = {
                                    onSelectIndex(idx)
                                    onOpenCollection(idx)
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

@Composable
private fun ViewModeChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (selected) colors.primaryContainer else colors.surfaceContainerHigh,
        modifier = Modifier
            .size(32.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (selected) colors.onPrimaryContainer else colors.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SystemSelectorCard(
    collection: GameHubCollection,
    count: Int,
    previewGame: GameEntry?,
    themeLogoUri: String? = null,
    themeBgUri: String? = null,
    backdropDim: Float = 0.55f,
    backdropBlurDp: Int = 0,
    cornerStyle: String = "ROUNDED",
    showSystemName: Boolean = true,
    isFocused: Boolean,
    showFocusRing: Boolean,
    compact: Boolean = false,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val scale by animateFloatAsState(
        targetValue = if (isFocused && !compact) 1.05f else if (isFocused) 1.02f else 0.96f,
        animationSpec = animSpecOrSnap(MaterialTheme.motionScheme.defaultSpatialSpec()),
        label = "sysCardScale"
    )
    val cardAlpha by animateFloatAsState(
        targetValue = if (isFocused || compact) 1f else 0.84f,
        animationSpec = animSpecOrSnap(MaterialTheme.motionScheme.fastEffectsSpec()),
        label = "sysCardAlpha"
    )
    val containerColor by animateColorAsState(
        targetValue = if (isFocused) colors.surfaceContainerHigh else colors.surfaceContainerLow,
        animationSpec = animSpecOrSnap(MaterialTheme.motionScheme.fastEffectsSpec()),
        label = "sysCardBg"
    )
    val borderColor by animateColorAsState(
        targetValue = when {
            showFocusRing -> colors.primary
            isFocused -> colors.primary.copy(alpha = 0.72f)
            else -> colors.outlineVariant.copy(alpha = 0.45f)
        },
        animationSpec = animSpecOrSnap(MaterialTheme.motionScheme.fastEffectsSpec()),
        label = "sysCardBorder"
    )
    val elevation by animateDpAsState(
        targetValue = if (isFocused && !compact) 10.dp else if (isFocused) 6.dp else 2.dp,
        animationSpec = animSpecOrSnap(MaterialTheme.motionScheme.fastSpatialSpec()),
        label = "sysCardElev"
    )

    val cornerDp = when (cornerStyle) {
        "SOFT" -> if (compact) 12.dp else 14.dp
        "EXPRESSIVE" -> if (compact) 26.dp else 32.dp
        else -> if (compact) 20.dp else 26.dp
    }
    val shape = RoundedCornerShape(cornerDp)
    Surface(
        shape = shape,
        color = containerColor.copy(alpha = 0.92f),
        tonalElevation = if (isFocused) 4.dp else 0.dp,
        shadowElevation = elevation,
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                alpha = cardAlpha
            }
            .clip(shape)
            .border(if (isFocused) 2.dp else 1.dp, borderColor, shape)
            .clickable(onClick = onClick)
    ) {
        Box(modifier = Modifier.fillMaxSize().then(com.pocketlauncher.ui.components.etchedGlass())) {
            // Theme background or representative game art backdrop
            val artUri = themeBgUri ?: previewGame?.fanartUri ?: previewGame?.screenshotUri ?: previewGame?.coverUri
            if (!artUri.isNullOrBlank()) {
                RemoteOrLocalImage(
                    uriString = artUri,
                    contentDescription = null,
                    maxDimension = 256,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .then(
                            if (backdropBlurDp > 0) {
                                Modifier.blur(backdropBlurDp.dp, edgeTreatment = BlurredEdgeTreatment.Rectangle)
                            } else Modifier
                        )
                        .alpha(if (isFocused) (1f - backdropDim * 0.65f).coerceIn(0.20f, 0.90f) else 0.34f)
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                colors.surface.copy(alpha = (backdropDim * 0.35f).coerceIn(0.08f, 0.45f)),
                                containerColor.copy(alpha = (backdropDim + 0.25f).coerceIn(0.55f, 0.90f))
                            )
                        )
                    )
            )
            if (showSystemName) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(if (compact) 12.dp else 18.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isFocused) colors.primaryContainer.copy(alpha = 0.94f) else colors.surfaceContainerHighest.copy(alpha = 0.90f)
                        ) {
                            Text(
                                text = stringResource(R.string.game_hub_system_game_count, count),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isFocused) colors.onPrimaryContainer else colors.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }

                    CollectionEmblem(
                        collection = collection,
                        themeLogoUri = themeLogoUri,
                        isFocused = isFocused,
                        size = if (compact) 52.dp else 74.dp
                    )

                    Text(
                        text = collection.label(),
                        style = if (compact) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = colors.onSurface,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(if (compact) 12.dp else 18.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (isFocused) colors.primaryContainer.copy(alpha = 0.94f) else colors.surfaceContainerHighest.copy(alpha = 0.90f),
                        modifier = Modifier.align(Alignment.TopEnd)
                    ) {
                        Text(
                            text = stringResource(R.string.game_hub_system_game_count, count),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isFocused) colors.onPrimaryContainer else colors.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    Box(
                        modifier = Modifier.align(Alignment.Center),
                        contentAlignment = Alignment.Center
                    ) {
                        CollectionEmblem(
                            collection = collection,
                            themeLogoUri = themeLogoUri,
                            isFocused = isFocused,
                            size = if (compact) 62.dp else 88.dp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SystemSelectorListRow(
    collection: GameHubCollection,
    count: Int,
    previewGame: GameEntry?,
    themeLogoUri: String? = null,
    themeBgUri: String? = null,
    backdropDim: Float = 0.55f,
    backdropBlurDp: Int = 0,
    cornerStyle: String = "ROUNDED",
    showSystemName: Boolean = true,
    isFocused: Boolean,
    showFocusRing: Boolean,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(
        when (cornerStyle) {
            "SOFT" -> 10.dp
            "EXPRESSIVE" -> 24.dp
            else -> 18.dp
        }
    )
    val bg = if (isFocused) colors.surfaceContainerHigh else colors.surfaceContainerLow

    Surface(
        shape = shape,
        color = bg,
        modifier = Modifier
            .fillMaxWidth()
            .height(68.dp)
            .clip(shape)
            .border(
                width = if (isFocused) 2.dp else 1.dp,
                color = if (showFocusRing) colors.primary else if (isFocused) colors.primary.copy(alpha = 0.55f) else colors.outlineVariant.copy(alpha = 0.4f),
                shape = shape
            )
            .clickable(onClick = onClick)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            val artUri = themeBgUri ?: previewGame?.fanartUri ?: previewGame?.screenshotUri ?: previewGame?.coverUri
            if (!artUri.isNullOrBlank()) {
                RemoteOrLocalImage(
                    uriString = artUri,
                    contentDescription = null,
                    maxDimension = 220,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .then(
                            if (backdropBlurDp > 0) {
                                Modifier.blur(backdropBlurDp.dp, edgeTreatment = BlurredEdgeTreatment.Rectangle)
                            } else Modifier
                        )
                        .alpha(if (isFocused) (1f - backdropDim * 0.65f).coerceIn(0.18f, 0.65f) else 0.18f)
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                bg.copy(alpha = 0.88f),
                                bg.copy(alpha = 0.55f),
                                bg.copy(alpha = 0.85f)
                            )
                        )
                    )
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp)
            ) {
                CollectionEmblem(collection = collection, themeLogoUri = themeLogoUri, isFocused = isFocused, size = 44.dp)
                if (showSystemName) {
                    Text(
                        text = collection.label(),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = colors.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                } else {
                    Spacer(Modifier.weight(1f))
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (isFocused) colors.primaryContainer else colors.surfaceContainerHighest
                ) {
                    Text(
                        text = stringResource(R.string.game_hub_system_game_count, count),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isFocused) colors.onPrimaryContainer else colors.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }
}

@Composable
internal fun CollectionEmblem(
    collection: GameHubCollection,
    themeLogoUri: String? = null,
    isFocused: Boolean,
    size: androidx.compose.ui.unit.Dp
) {
    if (!themeLogoUri.isNullOrBlank()) {
        Box(
            modifier = Modifier
                .width((size.value * 1.9f).dp)
                .height(size),
            contentAlignment = Alignment.Center
        ) {
            RemoteOrLocalImage(
                uriString = themeLogoUri,
                contentDescription = collection.label(),
                maxDimension = 320,
                contentScale = ContentScale.Fit,
                showPlaceholder = false,
                modifier = Modifier.fillMaxSize()
            )
        }
        return
    }
    val colors = MaterialTheme.colorScheme
    val iconSize = (size.value * 0.48f).dp
    Surface(
        shape = RoundedCornerShape(if (size <= 50.dp) 14.dp else 22.dp),
        color = if (isFocused) colors.primaryContainer.copy(alpha = 0.94f) else colors.surfaceContainerHighest.copy(alpha = 0.90f),
        border = BorderStroke(
            1.dp,
            if (isFocused) colors.primary.copy(alpha = 0.5f) else colors.outlineVariant.copy(alpha = 0.5f)
        ),
        modifier = Modifier.size(size)
    ) {
        Box(contentAlignment = Alignment.Center) {
            when (collection) {
                GameHubCollection.All -> Icon(
                    imageVector = Icons.Rounded.SportsEsports,
                    contentDescription = null,
                    tint = if (isFocused) colors.onPrimaryContainer else colors.onSurfaceVariant,
                    modifier = Modifier.size(iconSize)
                )
                GameHubCollection.Favorites -> Icon(
                    imageVector = Icons.Rounded.Star,
                    contentDescription = null,
                    tint = if (isFocused) colors.onPrimaryContainer else colors.onSurfaceVariant,
                    modifier = Modifier.size(iconSize)
                )
                GameHubCollection.Recents -> Icon(
                    imageVector = Icons.Rounded.History,
                    contentDescription = null,
                    tint = if (isFocused) colors.onPrimaryContainer else colors.onSurfaceVariant,
                    modifier = Modifier.size(iconSize)
                )
                is GameHubCollection.Custom -> Icon(
                    imageVector = Icons.Rounded.CollectionsBookmark,
                    contentDescription = null,
                    tint = if (isFocused) colors.onPrimaryContainer else colors.onSurfaceVariant,
                    modifier = Modifier.size(iconSize)
                )
                is GameHubCollection.System -> Text(
                    text = collection.system.shortCode,
                    style = if (size <= 50.dp) MaterialTheme.typography.labelLarge else MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (isFocused) colors.onPrimaryContainer else colors.onSurface,
                    maxLines = 1
                )
            }
        }
    }
}
