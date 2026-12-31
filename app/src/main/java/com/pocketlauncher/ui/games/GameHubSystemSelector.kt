package com.pocketlauncher.ui.games

import com.pocketlauncher.ui.components.verticalFade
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
import android.os.SystemClock
import android.view.HapticFeedbackConstants
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.zIndex
import kotlin.math.roundToInt
import com.pocketlauncher.data.LauncherSettings
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.CollectionsBookmark
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.OpenWith
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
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
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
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
    data class Smart(val smartCollection: com.pocketlauncher.data.games.SmartGameCollection) : GameHubCollection("smart:${smartCollection.id}")
    data class System(val system: GameSystem) : GameHubCollection(system.id)
}

@Composable
internal fun GameHubCollection.label(): String = when (this) {
    GameHubCollection.All -> stringResource(R.string.game_hub_collection_all)
    GameHubCollection.Favorites -> stringResource(R.string.game_hub_collection_favorites)
    GameHubCollection.Recents -> stringResource(R.string.game_hub_collection_recents)
    is GameHubCollection.Custom -> collection.name
    is GameHubCollection.Smart -> smartCollection.name
    is GameHubCollection.System -> system.displayName
}

internal fun gamesForCollection(
    collection: GameHubCollection,
    visibleGames: List<GameEntry>
): List<GameEntry> = when (collection) {
    GameHubCollection.All -> visibleGames
    GameHubCollection.Favorites -> visibleGames.filter { it.isFavorite }
    GameHubCollection.Recents -> GameHubNavigation.recentGames(visibleGames)
    is GameHubCollection.Custom -> visibleGames.filter { it.id in collection.collection.gameIds }
    is GameHubCollection.Smart -> com.pocketlauncher.data.games.SmartCollectionEvaluator.evaluate(
        games = visibleGames,
        rule = collection.smartCollection.rule,
        raSummaries = com.pocketlauncher.data.games.RetroAchievementsService.summariesByGameId.value,
        backlogMap = com.pocketlauncher.data.games.ActivityLogRepository.backlogStatusByGameId.value,
        firstSeenMap = com.pocketlauncher.data.games.ActivityLogRepository.firstSeenMsByGameId.value
    )
    is GameHubCollection.System -> visibleGames.filter { it.systemId == collection.system.id }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalTextApi::class)
@Composable
internal fun GameHubSystemSelector(
    collections: List<GameHubCollection>,
    allGames: List<GameEntry>,
    selectedIndex: Int,
    viewMode: GameHubViewMode,
    prefs: com.pocketlauncher.data.LauncherPrefs,
    isScanning: Boolean,
    usingGamepad: Boolean,
    focusedHeaderAction: SystemHeaderAction? = null,
    reorderingSystemKey: String? = null,
    heroContent: (@Composable (isExpandedShowcase: Boolean) -> Unit)? = null,
    heroVisible: Boolean = false,
    heroSyncKey: Any = Unit,
    onHeroBottomPxChanged: (Float) -> Unit = {},
    onHeroRevealFracChanged: (Float) -> Unit = {},
    bottomContentPadding: androidx.compose.ui.unit.Dp = 0.dp,
    carouselState: androidx.compose.foundation.lazy.LazyListState = rememberLazyListState(),
    gridState: androidx.compose.foundation.lazy.grid.LazyGridState = rememberLazyGridState(),
    listState: androidx.compose.foundation.lazy.LazyListState = rememberLazyListState(),
    lastScrollIndexHolder: IntArray = remember { intArrayOf(-1) },
    lastScrollViewModeHolder: Array<GameHubViewMode?> = remember { arrayOf(null) },
    onViewModeChange: (GameHubViewMode) -> Unit,
    onGridColumnsChange: (Int) -> Unit,
    onSelectIndex: (Int) -> Unit,
    onOpenCollection: (Int) -> Unit,
    onOpenSystemContextMenu: (GameHubCollection, IntRect?) -> Unit = { _, _ -> },
    onDismissSystemContextMenu: () -> Unit = {},
    contextMenuKey: String? = null,
    collectionBoundsMap: MutableMap<String, IntRect>? = null,
    onOpenSearch: () -> Unit = {},
    onOpenActivityLog: () -> Unit = {},
    onOpenSurpriseMe: () -> Unit = {},
    onRescan: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val itemFocusActive = usingGamepad && focusedHeaderAction == null
    val themeAssets by com.pocketlauncher.data.games.EsDeThemeLoader.activeAssets.collectAsState()
    val useThemeLogos = themeAssets.systemLogos.isNotEmpty()
    val useThemeBgs = prefs.gameHubThemeUseBackgrounds &&
        (themeAssets.systemBackgrounds.isNotEmpty() || themeAssets.backgroundVariants.isNotEmpty() || !themeAssets.defaultBackgroundUri.isNullOrBlank())
    fun themeKeyFor(col: GameHubCollection): String? = when (col) {
        is GameHubCollection.System -> col.system.id
        GameHubCollection.All -> "all"
        GameHubCollection.Favorites -> "favorites"
        GameHubCollection.Recents -> "recents"
        is GameHubCollection.Custom -> com.pocketlauncher.util.TextNormalization.stripDiacritics(col.collection.name)
            .lowercase(java.util.Locale.ROOT).replace(Regex("""[^a-z0-9]+"""), "").takeIf { it.isNotBlank() }
        is GameHubCollection.Smart -> smartCollectionThemeSlug(col.smartCollection).takeIf { it.isNotBlank() }
    }
    val densityScale = when (prefs.gameHubDensity) {
        "COMPACT" -> 0.88f
        "LARGE" -> 1.12f
        else -> 1.0f
    }
    // Ultra-smooth critically damped spring scroll per view mode (preserves momentum during continuous D-Pad hold).
    // When returning from Step 2 (Games) to the same system & viewMode, do NOT touch scroll at all —
    // the hoisted LazyListState / LazyGridState already preserves the exact pixel position.
    val smoothSpring = remember { spring<Float>(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 220f) }
    val mountedFresh = remember { BooleanArray(1) { true } }
    LaunchedEffect(selectedIndex, viewMode) {
        if (selectedIndex !in collections.indices) return@LaunchedEffect
        val prevIndex = lastScrollIndexHolder[0]
        val prevMode = lastScrollViewModeHolder[0]
        val wasFreshMount = mountedFresh[0]
        mountedFresh[0] = false
        lastScrollIndexHolder[0] = selectedIndex
        lastScrollViewModeHolder[0] = viewMode

        if (prevIndex == selectedIndex && prevMode == viewMode) {
            return@LaunchedEffect
        }
        val animate = !wasFreshMount && prevIndex >= 0 && prevMode == viewMode
        when (viewMode) {
            GameHubViewMode.CAROUSEL -> {
                val info = carouselState.layoutInfo
                val visible = info.visibleItemsInfo
                val viewportCenter = (info.viewportStartOffset + info.viewportEndOffset) / 2
                val target = visible.firstOrNull { it.index == selectedIndex }
                if (target == null) {
                    if (animate) carouselState.animateScrollToItem(selectedIndex)
                    else carouselState.scrollToItem(selectedIndex)
                } else {
                    val delta = (target.offset + target.size / 2) - viewportCenter
                    if (kotlin.math.abs(delta) > 4) {
                        if (animate) carouselState.animateScrollBy(delta.toFloat(), animationSpec = smoothSpring)
                        else carouselState.scrollBy(delta.toFloat())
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
                    if (animate) gridState.animateScrollToItem(selectedIndex)
                    else gridState.scrollToItem(selectedIndex)
                } else {
                    val itemCenter = target.offset.y + target.size.height / 2
                    val delta = itemCenter - viewportCenter
                    if (kotlin.math.abs(delta) > target.size.height / 4) {
                        if (!animate || kotlin.math.abs(delta) > viewportHeight * 0.9f) {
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
                        if (!animate || kotlin.math.abs(delta) > viewportHeight * 0.9f) {
                            listState.scrollBy(delta.toFloat())
                        } else {
                            listState.animateScrollBy(delta.toFloat(), animationSpec = smoothSpring)
                        }
                    }
                }
            }
        }
    }

    val context = LocalContext.current
    val view = LocalView.current
    val density = LocalDensity.current
    val dragSlopPx = remember(density) { with(density) { 14.dp.toPx() } }

    var draggingKey by remember { mutableStateOf<String?>(null) }
    var dragOffset by remember { mutableStateOf(Offset.Zero) }
    var totalDragDelta by remember { mutableStateOf(Offset.Zero) }
    var selectorRootOrigin by remember { mutableStateOf(Offset.Zero) }
    var dragOverlayOriginInRoot by remember { mutableStateOf(Offset.Zero) }
    var dragOverlaySize by remember { mutableStateOf(androidx.compose.ui.unit.IntSize.Zero) }
    var hasDraggedBeyondSlop by remember { mutableStateOf(false) }
    var suppressClicksUntilMs by remember { mutableLongStateOf(0L) }
    val latestCollections by androidx.compose.runtime.rememberUpdatedState(collections)
    val latestOnOpenSystemContextMenu by androidx.compose.runtime.rememberUpdatedState(onOpenSystemContextMenu)
    val latestOnDismissSystemContextMenu by androidx.compose.runtime.rememberUpdatedState(onDismissSystemContextMenu)
    val latestOnSelectIndex by androidx.compose.runtime.rememberUpdatedState(onSelectIndex)
    val contextBlurRadius by animateFloatAsState(
        targetValue = if (contextMenuKey != null && draggingKey == null) 10f else 0f,
        animationSpec = animSpecOrSnap(MaterialTheme.motionScheme.defaultEffectsSpec()),
        label = "hubSysContextBlur"
    )
    var liveCollections by remember { mutableStateOf(collections) }
    LaunchedEffect(collections, draggingKey) {
        if (draggingKey == null) liveCollections = collections
    }
    val displayCollections = if (draggingKey != null) liveCollections else collections

    val countsByCollection = remember(displayCollections, allGames) {
        displayCollections.associate { col -> col.key to gamesForCollection(col, allGames).size }
    }

    val previewGameByCollection = remember(displayCollections, allGames, prefs.gameHubSystemFeaturedGames) {
        displayCollections.associate { col ->
            val pool = gamesForCollection(col, allGames)
            val featuredId = (col as? GameHubCollection.System)?.let { prefs.gameHubSystemFeaturedGames[it.system.id] }
            val featured = featuredId?.let { id -> pool.firstOrNull { it.id == id } }
            val pick = featured?.takeIf { !it.effectiveBackdropUri.isNullOrBlank() }
                ?: pool.firstOrNull { !it.fanartUri.isNullOrBlank() || !it.screenshotUri.isNullOrBlank() }
                ?: pool.firstOrNull { !it.effectiveBackdropUri.isNullOrBlank() }
                ?: pool.firstOrNull()
            col.key to pick
        }
    }

    val surfaceBg = if (prefs.gameHubAmoledSurface) androidx.compose.ui.graphics.Color.Black else colors.surface
    val hasWindowThemeBg = remember(
        prefs.gameHubUseLauncherWallpaper,
        prefs.gameHubUseGameArtBackdrop,
        useThemeBgs,
        selectedIndex,
        displayCollections,
        themeAssets,
        prefs.gameHubThemeBgVariant
    ) {
        if (prefs.gameHubUseLauncherWallpaper || prefs.gameHubUseGameArtBackdrop) true
        else if (!useThemeBgs) false
        else {
            val col = displayCollections.getOrNull(selectedIndex)
            val key = col?.let { themeKeyFor(it) }
            !themeAssets.resolveBackgroundUri(prefs.gameHubThemeBgVariant, key).isNullOrBlank()
        }
    }
    val sheetBgColor = when {
        prefs.gameHubAmoledSurface -> androidx.compose.ui.graphics.Color.Black
        hasWindowThemeBg -> colors.surface.copy(alpha = 0.16f)
        else -> surfaceBg
    }
    Box(
        modifier = modifier
            .fillMaxSize()
            .onGloballyPositioned { coords ->
                selectorRootOrigin = coords.positionInWindow()
            }
            .background(if (hasWindowThemeBg || heroContent != null) androidx.compose.ui.graphics.Color.Transparent else surfaceBg)
    ) {
    PocketHubHeroSheetContainer(
        heroSupported = heroContent != null,
        heroVisible = heroVisible,
        defaultHeroHeightFraction = 0.28f,
        minHeroHeight = 112.dp,
        maxHeroHeight = 188.dp,
        sheetBgColor = sheetBgColor,
        transparentSheetWhenFlat = hasWindowThemeBg,
        bottomInset = bottomContentPadding,
        hapticEnabled = prefs.hapticEnabled,
        syncKey = heroSyncKey,
        heroBlurDp = if (contextBlurRadius > 0.1f) contextBlurRadius.dp else 0.dp,
        headerBlurDp = if (contextBlurRadius > 0.1f) contextBlurRadius.dp else 0.dp,
        onSheetTopInWindowChanged = onHeroBottomPxChanged,
        onRevealFractionChanged = onHeroRevealFracChanged,
        heroContent = heroContent,
        headerContent = {
        // Slim header bar with Fredoka brand title and squircle action buttons
        val fredoka = remember {
            FontFamily(
                Font(
                    R.font.fredoka,
                    weight = FontWeight.SemiBold,
                    variationSettings = FontVariation.Settings(FontVariation.weight(600))
                )
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(11.dp),
                color = colors.primaryContainer,
                modifier = Modifier.size(30.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.SportsEsports,
                        contentDescription = null,
                        tint = colors.onPrimaryContainer,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Text(
                text = stringResource(R.string.game_hub_title),
                style = MaterialTheme.typography.titleLarge,
                fontFamily = fredoka,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.4.sp,
                color = colors.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )

            // Nintendo 3DS-style grid size stepper (smaller / larger tiles)
            val densityLevels = listOf("COMPACT", "COMFORTABLE", "LARGE")
            val currentDensityIdx = densityLevels.indexOf(prefs.gameHubDensity).let { if (it >= 0) it else 1 }
            val canShrink = currentDensityIdx > 0
            val canEnlarge = currentDensityIdx < densityLevels.lastIndex
            val viewSwitcherShape = RoundedCornerShape(13.dp)
            Surface(
                shape = viewSwitcherShape,
                color = colors.surfaceContainerHigh.copy(alpha = if (hasWindowThemeBg) 0.84f else 1f)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    modifier = Modifier.then(com.pocketlauncher.ui.components.etchedGlass()).padding(2.dp)
                ) {
                    GridSizeIconButton(
                        cellsPerSide = 3,
                        enabled = canShrink,
                        focused = usingGamepad && focusedHeaderAction == SystemHeaderAction.SHRINK_GRID,
                        contentDescription = stringResource(R.string.pocket_hub_density_compact),
                        onClick = {
                            val next = densityLevels[(currentDensityIdx - 1).coerceAtLeast(0)]
                            LauncherSettings.setGameHubDensity(context, next)
                        }
                    )
                    GridSizeIconButton(
                        cellsPerSide = 2,
                        enabled = canEnlarge,
                        focused = usingGamepad && focusedHeaderAction == SystemHeaderAction.ENLARGE_GRID,
                        contentDescription = stringResource(R.string.pocket_hub_density_large),
                        onClick = {
                            val next = densityLevels[(currentDensityIdx + 1).coerceAtMost(densityLevels.lastIndex)]
                            LauncherSettings.setGameHubDensity(context, next)
                        }
                    )
                }
            }

            val squircleShape = RoundedCornerShape(12.dp)
            val activityFocused = usingGamepad && focusedHeaderAction == SystemHeaderAction.ACTIVITY_LOG
            val surpriseFocused = usingGamepad && focusedHeaderAction == SystemHeaderAction.SURPRISE_ME
            val searchFocused = usingGamepad && focusedHeaderAction == SystemHeaderAction.SEARCH
            val settingsFocused = usingGamepad && focusedHeaderAction == SystemHeaderAction.SETTINGS
            if (prefs.gameHubShowActivityLog) {
                FilledTonalIconButton(
                    onClick = onOpenActivityLog,
                    shape = squircleShape,
                    modifier = Modifier
                        .size(36.dp)
                        .then(if (activityFocused) Modifier.border(2.dp, colors.primary, squircleShape) else Modifier)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.BarChart,
                        contentDescription = stringResource(R.string.activity_log_title),
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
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
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
            FilledTonalIconButton(
                onClick = onOpenSearch,
                shape = squircleShape,
                modifier = Modifier
                    .size(36.dp)
                    .then(if (searchFocused) Modifier.border(2.dp, colors.primary, squircleShape) else Modifier)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = stringResource(R.string.pocket_hub_search_hint),
                    modifier = Modifier.size(19.dp)
                )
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
                    contentDescription = stringResource(R.string.game_hub_settings_title),
                    modifier = Modifier.size(19.dp)
                )
            }
        }
        },
        bodyContent = {

        if (allGames.isEmpty() && collections.none { it is GameHubCollection.System }) {
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                val compactEmpty = maxHeight < 290.dp
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = colors.surfaceContainerLow,
                    border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.5f))
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(if (compactEmpty) 6.dp else 10.dp),
                        modifier = Modifier
                            .verticalScroll(rememberScrollState())
                            .padding(
                                horizontal = if (compactEmpty) 20.dp else 28.dp,
                                vertical = if (compactEmpty) 12.dp else 20.dp
                            )
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = colors.primaryContainer,
                            modifier = Modifier.size(if (compactEmpty) 38.dp else 50.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.FolderOpen,
                                    contentDescription = null,
                                    tint = colors.onPrimaryContainer,
                                    modifier = Modifier.size(if (compactEmpty) 20.dp else 26.dp)
                                )
                            }
                        }
                        Text(
                            text = stringResource(R.string.game_hub_empty_library_title),
                            style = if (compactEmpty) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.onSurface,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = stringResource(R.string.game_hub_empty_library_body),
                            style = if (compactEmpty) MaterialTheme.typography.bodySmall else MaterialTheme.typography.bodyMedium,
                            color = colors.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        Button(
                            onClick = onOpenSettings,
                            contentPadding = PaddingValues(
                                horizontal = 20.dp,
                                vertical = if (compactEmpty) 6.dp else 10.dp
                            )
                        ) {
                            Text(stringResource(R.string.game_hub_open_settings), maxLines = 1)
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
                            itemsIndexed(displayCollections, key = { _, c -> c.key }) { idx, col ->
                                val isFocused = draggingKey == null && idx == selectedIndex
                                val themeKey = themeKeyFor(col)
                                val isDraggingThis = draggingKey == col.key
                                val dragScale by animateFloatAsState(
                                    targetValue = if (isDraggingThis) 1.06f else 1f,
                                    animationSpec = animSpecOrSnap(MaterialTheme.motionScheme.fastSpatialSpec()),
                                    label = "carouselDragScale"
                                )
                                var itemBounds by remember(col.key) { mutableStateOf<IntRect?>(null) }
                                SystemSelectorCard(
                                    collection = col,
                                    count = countsByCollection[col.key] ?: 0,
                                    previewGame = if (prefs.gameHubSystemCardGameArt) previewGameByCollection[col.key] else null,
                                    themeLogoUri = if (useThemeLogos && themeKey != null) themeAssets.systemLogos[themeKey] else null,
                                    themeBgUri = null,
                                    backdropDim = prefs.gameHubSystemCardDim,
                                    backdropBlur = prefs.gameHubSystemCardBlur,
                                    cornerStyle = prefs.gameHubCornerRadius,
                                    showSystemName = prefs.gameHubShowSystemNames,
                                    isFocused = isFocused,
                                    showFocusRing = itemFocusActive && isFocused && draggingKey == null,
                                    isReordering = reorderingSystemKey == col.key,
                                    modifier = Modifier
                                        .zIndex(if (isDraggingThis) 100f else if (col.key == contextMenuKey) 50f else 0f)
                                        .onGloballyPositioned { coords ->
                                            val r = coords.boundsInWindow()
                                            val rect = IntRect(r.left.roundToInt(), r.top.roundToInt(), r.right.roundToInt(), r.bottom.roundToInt())
                                            itemBounds = rect
                                            collectionBoundsMap?.put(col.key, rect)
                                        }
                                        .then(
                                            if (!isDraggingThis) {
                                                Modifier.animateItem(
                                                    placementSpec = if (com.pocketlauncher.ui.theme.LocalAnimationsEnabled.current) {
                                                        spring(
                                                            dampingRatio = Spring.DampingRatioNoBouncy,
                                                            stiffness = Spring.StiffnessMediumLow
                                                        )
                                                    } else null
                                                )
                                            } else Modifier
                                        )
                                        .then(
                                            if (contextBlurRadius > 0.1f && col.key != contextMenuKey) {
                                                Modifier.blur(contextBlurRadius.dp, edgeTreatment = BlurredEdgeTreatment.Unbounded)
                                            } else Modifier
                                        )
                                        .graphicsLayer {
                                            if (isDraggingThis) {
                                                alpha = 0f
                                            }
                                        }
                                        .pointerInput(col.key) {
                                            detectDragGesturesAfterLongPress(
                                                onDragStart = {
                                                    if (prefs.hapticEnabled) {
                                                        view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                                                    }
                                                    suppressClicksUntilMs = SystemClock.uptimeMillis() + 500L
                                                    liveCollections = latestCollections
                                                    dragOffset = Offset.Zero
                                                    totalDragDelta = Offset.Zero
                                                    hasDraggedBeyondSlop = false
                                                    itemBounds?.let { b ->
                                                        dragOverlayOriginInRoot = Offset(
                                                            b.left - selectorRootOrigin.x,
                                                            b.top - selectorRootOrigin.y
                                                        )
                                                        dragOverlaySize = androidx.compose.ui.unit.IntSize(b.width, b.height)
                                                    }
                                                    latestOnOpenSystemContextMenu(col, itemBounds)
                                                },
                                                onDrag = { change, dragAmount ->
                                                    change.consume()
                                                    dragOffset += dragAmount
                                                    totalDragDelta += dragAmount
                                                    if (!hasDraggedBeyondSlop && totalDragDelta.getDistance() > dragSlopPx) {
                                                        hasDraggedBeyondSlop = true
                                                        draggingKey = col.key
                                                        latestOnDismissSystemContextMenu()
                                                    }
                                                    if (hasDraggedBeyondSlop) {
                                                        val curIdx = liveCollections.indexOfFirst { it.key == col.key }
                                                        val visible = carouselState.layoutInfo.visibleItemsInfo
                                                        val curInfo = visible.firstOrNull { it.index == curIdx }
                                                        if (curIdx >= 0 && curInfo != null) {
                                                            val draggedCenterX = curInfo.offset + curInfo.size / 2f + dragOffset.x
                                                            val target = visible.firstOrNull { item ->
                                                                val pad = item.size * 0.16f
                                                                item.index != curIdx &&
                                                                    draggedCenterX in (item.offset + pad)..(item.offset + item.size - pad)
                                                            }
                                                            if (target != null) {
                                                                val shiftX = target.offset - curInfo.offset
                                                                liveCollections = GameHubNavigation.reorderByInsertion(liveCollections, curIdx, target.index)
                                                                dragOffset = dragOffset.copy(x = dragOffset.x - shiftX)
                                                                if (prefs.hapticEnabled) {
                                                                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                                                }
                                                            }
                                                        }
                                                    }
                                                },
                                                onDragEnd = {
                                                    val moved = hasDraggedBeyondSlop
                                                    val finalOrder = liveCollections
                                                    suppressClicksUntilMs = SystemClock.uptimeMillis() + 500L
                                                    draggingKey = null
                                                    dragOffset = Offset.Zero
                                                    totalDragDelta = Offset.Zero
                                                    hasDraggedBeyondSlop = false
                                                    if (moved) {
                                                        LauncherSettings.setGameHubCustomSystemOrder(context, finalOrder.map { it.key })
                                                        val newIdx = finalOrder.indexOfFirst { it.key == col.key }
                                                        if (newIdx >= 0) latestOnSelectIndex(newIdx)
                                                    }
                                                },
                                                onDragCancel = {
                                                    suppressClicksUntilMs = SystemClock.uptimeMillis() + 500L
                                                    draggingKey = null
                                                    dragOffset = Offset.Zero
                                                    totalDragDelta = Offset.Zero
                                                    hasDraggedBeyondSlop = false
                                                }
                                            )
                                        }
                                        .width(cardWidth)
                                        .height(cardHeight),
                                    onClick = {
                                        if (contextMenuKey != null || draggingKey != null || SystemClock.uptimeMillis() < suppressClicksUntilMs) return@SystemSelectorCard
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
                            .then(if (contextBlurRadius > 0.1f) Modifier.blur(contextBlurRadius.dp, edgeTreatment = BlurredEdgeTreatment.Unbounded) else Modifier)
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
                        val baseCols = ((maxWidth - 24.dp) / 150.dp).toInt().coerceAtLeast(3)
                        val cols = when (prefs.gameHubDensity) {
                            "LARGE" -> (baseCols - 1).coerceAtLeast(2)
                            "COMPACT" -> (baseCols + 1).coerceAtLeast(4)
                            else -> baseCols
                        }
                        SideEffect { onGridColumnsChange(cols) }

                        LazyVerticalGrid(
                            state = gridState,
                            columns = GridCells.Fixed(cols),
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 10.dp + bottomContentPadding),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalFade(gridState, topOnly = true)
                        ) {
                            gridItemsIndexed(displayCollections, key = { _, c -> c.key }) { idx, col ->
                                val isFocused = draggingKey == null && idx == selectedIndex
                                val themeKey = themeKeyFor(col)
                                val isDraggingThis = draggingKey == col.key
                                val dragScale by animateFloatAsState(
                                    targetValue = if (isDraggingThis) 1.06f else 1f,
                                    animationSpec = animSpecOrSnap(MaterialTheme.motionScheme.fastSpatialSpec()),
                                    label = "gridDragScale"
                                )
                                var itemBounds by remember(col.key) { mutableStateOf<IntRect?>(null) }
                                SystemSelectorCard(
                                    collection = col,
                                    count = countsByCollection[col.key] ?: 0,
                                    previewGame = if (prefs.gameHubSystemCardGameArt) previewGameByCollection[col.key] else null,
                                    themeLogoUri = if (useThemeLogos && themeKey != null) themeAssets.systemLogos[themeKey] else null,
                                    themeBgUri = null,
                                    backdropDim = prefs.gameHubSystemCardDim,
                                    backdropBlur = prefs.gameHubSystemCardBlur,
                                    cornerStyle = prefs.gameHubCornerRadius,
                                    showSystemName = prefs.gameHubShowSystemNames,
                                    isFocused = isFocused,
                                    showFocusRing = itemFocusActive && isFocused && draggingKey == null,
                                    isReordering = reorderingSystemKey == col.key,
                                    compact = true,
                                    modifier = Modifier
                                        .zIndex(if (isDraggingThis) 100f else if (col.key == contextMenuKey) 50f else 0f)
                                        .onGloballyPositioned { coords ->
                                            val r = coords.boundsInWindow()
                                            val rect = IntRect(r.left.roundToInt(), r.top.roundToInt(), r.right.roundToInt(), r.bottom.roundToInt())
                                            itemBounds = rect
                                            collectionBoundsMap?.put(col.key, rect)
                                        }
                                        .then(
                                            if (!isDraggingThis) {
                                                Modifier.animateItem(
                                                    placementSpec = if (com.pocketlauncher.ui.theme.LocalAnimationsEnabled.current) {
                                                        spring(
                                                            dampingRatio = Spring.DampingRatioNoBouncy,
                                                            stiffness = Spring.StiffnessMediumLow
                                                        )
                                                    } else null
                                                )
                                            } else Modifier
                                        )
                                        .then(
                                            if (contextBlurRadius > 0.1f && col.key != contextMenuKey) {
                                                Modifier.blur(contextBlurRadius.dp, edgeTreatment = BlurredEdgeTreatment.Unbounded)
                                            } else Modifier
                                        )
                                        .graphicsLayer {
                                            if (isDraggingThis) {
                                                alpha = 0f
                                            }
                                        }
                                        .pointerInput(col.key) {
                                            detectDragGesturesAfterLongPress(
                                                onDragStart = {
                                                    if (prefs.hapticEnabled) {
                                                        view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                                                    }
                                                    suppressClicksUntilMs = SystemClock.uptimeMillis() + 500L
                                                    liveCollections = latestCollections
                                                    dragOffset = Offset.Zero
                                                    totalDragDelta = Offset.Zero
                                                    hasDraggedBeyondSlop = false
                                                    itemBounds?.let { b ->
                                                        dragOverlayOriginInRoot = Offset(
                                                            b.left - selectorRootOrigin.x,
                                                            b.top - selectorRootOrigin.y
                                                        )
                                                        dragOverlaySize = androidx.compose.ui.unit.IntSize(b.width, b.height)
                                                    }
                                                    latestOnOpenSystemContextMenu(col, itemBounds)
                                                },
                                                onDrag = { change, dragAmount ->
                                                    change.consume()
                                                    dragOffset += dragAmount
                                                    totalDragDelta += dragAmount
                                                    if (!hasDraggedBeyondSlop && totalDragDelta.getDistance() > dragSlopPx) {
                                                        hasDraggedBeyondSlop = true
                                                        draggingKey = col.key
                                                        latestOnDismissSystemContextMenu()
                                                    }
                                                    if (hasDraggedBeyondSlop) {
                                                        val curIdx = liveCollections.indexOfFirst { it.key == col.key }
                                                        val visible = gridState.layoutInfo.visibleItemsInfo
                                                        val curInfo = visible.firstOrNull { it.index == curIdx }
                                                        if (curIdx >= 0 && curInfo != null) {
                                                            val draggedCenterX = curInfo.offset.x + curInfo.size.width / 2f + dragOffset.x
                                                            val draggedCenterY = curInfo.offset.y + curInfo.size.height / 2f + dragOffset.y
                                                            val target = visible.firstOrNull { item ->
                                                                val padX = item.size.width * 0.16f
                                                                val padY = item.size.height * 0.16f
                                                                item.index != curIdx &&
                                                                    draggedCenterX in (item.offset.x + padX)..(item.offset.x + item.size.width - padX) &&
                                                                    draggedCenterY in (item.offset.y + padY)..(item.offset.y + item.size.height - padY)
                                                            }
                                                            if (target != null) {
                                                                val shiftX = target.offset.x - curInfo.offset.x
                                                                val shiftY = target.offset.y - curInfo.offset.y
                                                                liveCollections = GameHubNavigation.reorderByInsertion(liveCollections, curIdx, target.index)
                                                                dragOffset = Offset(dragOffset.x - shiftX, dragOffset.y - shiftY)
                                                                if (prefs.hapticEnabled) {
                                                                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                                                }
                                                            }
                                                        }
                                                    }
                                                },
                                                onDragEnd = {
                                                    val moved = hasDraggedBeyondSlop
                                                    val finalOrder = liveCollections
                                                    suppressClicksUntilMs = SystemClock.uptimeMillis() + 500L
                                                    draggingKey = null
                                                    dragOffset = Offset.Zero
                                                    totalDragDelta = Offset.Zero
                                                    hasDraggedBeyondSlop = false
                                                    if (moved) {
                                                        LauncherSettings.setGameHubCustomSystemOrder(context, finalOrder.map { it.key })
                                                        val newIdx = finalOrder.indexOfFirst { it.key == col.key }
                                                        if (newIdx >= 0) latestOnSelectIndex(newIdx)
                                                    }
                                                },
                                                onDragCancel = {
                                                    suppressClicksUntilMs = SystemClock.uptimeMillis() + 500L
                                                    draggingKey = null
                                                    dragOffset = Offset.Zero
                                                    totalDragDelta = Offset.Zero
                                                    hasDraggedBeyondSlop = false
                                                }
                                            )
                                        }
                                        .fillMaxWidth()
                                        .aspectRatio(1.22f),
                                    onClick = {
                                        if (contextMenuKey != null || draggingKey != null || SystemClock.uptimeMillis() < suppressClicksUntilMs) return@SystemSelectorCard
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
                            .verticalFade(listState, topOnly = true)
                    ) {
                        itemsIndexed(displayCollections, key = { _, c -> c.key }) { idx, col ->
                            val isFocused = draggingKey == null && idx == selectedIndex
                            val themeKey = themeKeyFor(col)
                            val isDraggingThis = draggingKey == col.key
                            val dragScale by animateFloatAsState(
                                targetValue = if (isDraggingThis) 1.04f else 1f,
                                animationSpec = animSpecOrSnap(MaterialTheme.motionScheme.fastSpatialSpec()),
                                label = "listDragScale"
                            )
                            var itemBounds by remember(col.key) { mutableStateOf<IntRect?>(null) }
                            Box(
                                modifier = Modifier
                                    .zIndex(if (isDraggingThis) 100f else if (col.key == contextMenuKey) 50f else 0f)
                                    .onGloballyPositioned { coords ->
                                        val r = coords.boundsInWindow()
                                        val rect = IntRect(r.left.roundToInt(), r.top.roundToInt(), r.right.roundToInt(), r.bottom.roundToInt())
                                        itemBounds = rect
                                        collectionBoundsMap?.put(col.key, rect)
                                    }
                                    .then(
                                        if (!isDraggingThis) {
                                            Modifier.animateItem(
                                                placementSpec = if (com.pocketlauncher.ui.theme.LocalAnimationsEnabled.current) {
                                                    spring(
                                                        dampingRatio = Spring.DampingRatioNoBouncy,
                                                        stiffness = Spring.StiffnessMediumLow
                                                    )
                                                } else null
                                            )
                                        } else Modifier
                                    )
                                    .then(
                                        if (contextBlurRadius > 0.1f && col.key != contextMenuKey) {
                                            Modifier.blur(contextBlurRadius.dp, edgeTreatment = BlurredEdgeTreatment.Unbounded)
                                        } else Modifier
                                    )
                                    .graphicsLayer {
                                        if (isDraggingThis) {
                                            alpha = 0f
                                        }
                                    }
                                    .pointerInput(col.key) {
                                        detectDragGesturesAfterLongPress(
                                            onDragStart = {
                                                if (prefs.hapticEnabled) {
                                                    view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                                                }
                                                suppressClicksUntilMs = SystemClock.uptimeMillis() + 500L
                                                liveCollections = latestCollections
                                                dragOffset = Offset.Zero
                                                totalDragDelta = Offset.Zero
                                                hasDraggedBeyondSlop = false
                                                itemBounds?.let { b ->
                                                    dragOverlayOriginInRoot = Offset(
                                                        b.left - selectorRootOrigin.x,
                                                        b.top - selectorRootOrigin.y
                                                    )
                                                    dragOverlaySize = androidx.compose.ui.unit.IntSize(b.width, b.height)
                                                }
                                                latestOnOpenSystemContextMenu(col, itemBounds)
                                            },
                                            onDrag = { change, dragAmount ->
                                                change.consume()
                                                dragOffset += dragAmount
                                                totalDragDelta += dragAmount
                                                if (!hasDraggedBeyondSlop && totalDragDelta.getDistance() > dragSlopPx) {
                                                    hasDraggedBeyondSlop = true
                                                    draggingKey = col.key
                                                    latestOnDismissSystemContextMenu()
                                                }
                                                if (hasDraggedBeyondSlop) {
                                                    val curIdx = liveCollections.indexOfFirst { it.key == col.key }
                                                    val visible = listState.layoutInfo.visibleItemsInfo
                                                    val curInfo = visible.firstOrNull { it.index == curIdx }
                                                    if (curIdx >= 0 && curInfo != null) {
                                                        val draggedCenterY = curInfo.offset + curInfo.size / 2f + dragOffset.y
                                                        val target = visible.firstOrNull { item ->
                                                            val padY = item.size * 0.18f
                                                            item.index != curIdx &&
                                                                draggedCenterY in (item.offset + padY)..(item.offset + item.size - padY)
                                                        }
                                                        if (target != null) {
                                                            val shiftY = target.offset - curInfo.offset
                                                            liveCollections = GameHubNavigation.reorderByInsertion(liveCollections, curIdx, target.index)
                                                            dragOffset = dragOffset.copy(y = dragOffset.y - shiftY)
                                                            if (prefs.hapticEnabled) {
                                                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                                            }
                                                        }
                                                    }
                                                }
                                            },
                                            onDragEnd = {
                                                val moved = hasDraggedBeyondSlop
                                                val finalOrder = liveCollections
                                                suppressClicksUntilMs = SystemClock.uptimeMillis() + 500L
                                                draggingKey = null
                                                dragOffset = Offset.Zero
                                                totalDragDelta = Offset.Zero
                                                hasDraggedBeyondSlop = false
                                                if (moved) {
                                                    LauncherSettings.setGameHubCustomSystemOrder(context, finalOrder.map { it.key })
                                                    val newIdx = finalOrder.indexOfFirst { it.key == col.key }
                                                    if (newIdx >= 0) latestOnSelectIndex(newIdx)
                                                }
                                            },
                                            onDragCancel = {
                                                suppressClicksUntilMs = SystemClock.uptimeMillis() + 500L
                                                draggingKey = null
                                                dragOffset = Offset.Zero
                                                totalDragDelta = Offset.Zero
                                                hasDraggedBeyondSlop = false
                                            }
                                        )
                                    }
                            ) {
                                SystemSelectorListRow(
                                    collection = col,
                                    count = countsByCollection[col.key] ?: 0,
                                    previewGame = if (prefs.gameHubSystemCardGameArt) previewGameByCollection[col.key] else null,
                                    themeLogoUri = if (useThemeLogos && themeKey != null) themeAssets.systemLogos[themeKey] else null,
                                    themeBgUri = null,
                                    backdropDim = prefs.gameHubSystemCardDim,
                                    backdropBlur = prefs.gameHubSystemCardBlur,
                                    cornerStyle = prefs.gameHubCornerRadius,
                                    showSystemName = prefs.gameHubShowSystemNames,
                                    isFocused = isFocused,
                                    showFocusRing = itemFocusActive && isFocused && draggingKey == null,
                                    isReordering = reorderingSystemKey == col.key,
                                    onClick = {
                                        if (contextMenuKey != null || draggingKey != null || SystemClock.uptimeMillis() < suppressClicksUntilMs) return@SystemSelectorListRow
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
    )

    val draggedCol = draggingKey?.let { key -> displayCollections.firstOrNull { it.key == key } }
    if (draggedCol != null && dragOverlaySize.width > 0 && dragOverlaySize.height > 0) {
        val overlayScale by animateFloatAsState(
            targetValue = if (viewMode == GameHubViewMode.LIST) 1.04f else 1.06f,
            animationSpec = animSpecOrSnap(MaterialTheme.motionScheme.fastSpatialSpec()),
            label = "sysDragOverlayScale"
        )
        val themeKey = themeKeyFor(draggedCol)
        val overlayX = if (viewMode == GameHubViewMode.LIST) dragOverlayOriginInRoot.x else dragOverlayOriginInRoot.x + totalDragDelta.x
        val overlayY = dragOverlayOriginInRoot.y + totalDragDelta.y
        Box(
            modifier = Modifier
                .zIndex(200f)
                .graphicsLayer {
                    translationX = overlayX
                    translationY = overlayY
                    scaleX = overlayScale
                    scaleY = overlayScale
                    shadowElevation = with(density) { 18.dp.toPx() }
                    clip = false
                    alpha = 0.96f
                }
                .size(
                    width = with(density) { dragOverlaySize.width.toDp() },
                    height = with(density) { dragOverlaySize.height.toDp() }
                )
        ) {
            if (viewMode == GameHubViewMode.LIST) {
                SystemSelectorListRow(
                    collection = draggedCol,
                    count = countsByCollection[draggedCol.key] ?: 0,
                    previewGame = if (prefs.gameHubSystemCardGameArt) previewGameByCollection[draggedCol.key] else null,
                    themeLogoUri = if (useThemeLogos && themeKey != null) themeAssets.systemLogos[themeKey] else null,
                    themeBgUri = null,
                    backdropDim = prefs.gameHubSystemCardDim,
                    backdropBlur = prefs.gameHubSystemCardBlur,
                    cornerStyle = prefs.gameHubCornerRadius,
                    showSystemName = prefs.gameHubShowSystemNames,
                    isFocused = false,
                    showFocusRing = false,
                    onClick = {}
                )
            } else {
                SystemSelectorCard(
                    collection = draggedCol,
                    count = countsByCollection[draggedCol.key] ?: 0,
                    previewGame = if (prefs.gameHubSystemCardGameArt) previewGameByCollection[draggedCol.key] else null,
                    themeLogoUri = if (useThemeLogos && themeKey != null) themeAssets.systemLogos[themeKey] else null,
                    themeBgUri = null,
                    backdropDim = prefs.gameHubSystemCardDim,
                    backdropBlur = prefs.gameHubSystemCardBlur,
                    cornerStyle = prefs.gameHubCornerRadius,
                    showSystemName = prefs.gameHubShowSystemNames,
                    isFocused = false,
                    showFocusRing = false,
                    compact = viewMode == GameHubViewMode.GRID,
                    modifier = Modifier.fillMaxSize(),
                    onClick = {}
                )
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
    backdropBlur: Float = 0f,
    cornerStyle: String = "ROUNDED",
    showSystemName: Boolean = true,
    isFocused: Boolean,
    showFocusRing: Boolean,
    isReordering: Boolean = false,
    compact: Boolean = false,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val scale by animateFloatAsState(
        targetValue = when {
            isReordering -> 1.07f
            isFocused && !compact -> 1.05f
            isFocused -> 1.02f
            else -> 0.96f
        },
        animationSpec = animSpecOrSnap(MaterialTheme.motionScheme.defaultSpatialSpec()),
        label = "sysCardScale"
    )
    val cardAlpha by animateFloatAsState(
        targetValue = if (isFocused || compact) 1f else 0.84f,
        animationSpec = animSpecOrSnap(MaterialTheme.motionScheme.fastEffectsSpec()),
        label = "sysCardAlpha"
    )
    val containerColor by animateColorAsState(
        targetValue = if (isReordering) colors.tertiaryContainer else if (isFocused) colors.surfaceContainerHigh else colors.surfaceContainerLow,
        animationSpec = animSpecOrSnap(MaterialTheme.motionScheme.fastEffectsSpec()),
        label = "sysCardBg"
    )
    val borderColor by animateColorAsState(
        targetValue = when {
            isReordering -> colors.tertiary
            showFocusRing -> colors.primary
            isFocused -> colors.primary.copy(alpha = 0.72f)
            else -> colors.outlineVariant.copy(alpha = 0.45f)
        },
        animationSpec = animSpecOrSnap(MaterialTheme.motionScheme.fastEffectsSpec()),
        label = "sysCardBorder"
    )
    val elevation by animateDpAsState(
        targetValue = if (isReordering) 14.dp else if (isFocused && !compact) 10.dp else if (isFocused) 6.dp else 2.dp,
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
            .border(if (isReordering) 3.dp else if (isFocused) 2.dp else 1.dp, borderColor, shape)
            .clickable(onClick = onClick)
    ) {
        Box(modifier = Modifier.fillMaxSize().then(com.pocketlauncher.ui.components.etchedGlass())) {
            // Theme background or representative game art backdrop
            val artUri = themeBgUri ?: previewGame?.effectiveBackdropUri
            if (!artUri.isNullOrBlank()) {
                val cardBlurDp = com.pocketlauncher.data.LauncherSettings.blurFractionToRenderDp(
                    backdropBlur,
                    LocalDensity.current.density
                )
                RemoteOrLocalImage(
                    uriString = artUri,
                    contentDescription = null,
                    maxDimension = 256,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .then(
                            if (cardBlurDp > 0.2f) {
                                Modifier.blur(cardBlurDp.dp, edgeTreatment = BlurredEdgeTreatment.Rectangle)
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
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val tightCard = maxWidth < 130.dp || maxHeight < 115.dp
                val cardPad = when {
                    tightCard -> 8.dp
                    compact -> 12.dp
                    else -> 18.dp
                }
                if (showSystemName) {
                    val availEmblem = (minOf(maxWidth - cardPad * 2, maxHeight - cardPad * 2 - 28.dp) * 0.78f)
                        .coerceIn(34.dp, if (compact) 58.dp else 82.dp)
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(cardPad),
                        verticalArrangement = Arrangement.spacedBy(if (tightCard) 4.dp else 8.dp, Alignment.CenterVertically),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        CollectionEmblem(
                            collection = collection,
                            themeLogoUri = themeLogoUri,
                            isFocused = isFocused,
                            size = availEmblem
                        )
                        Text(
                            text = collection.label(),
                            style = if (tightCard) MaterialTheme.typography.labelMedium else if (compact) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = colors.onSurface,
                            textAlign = TextAlign.Center,
                            maxLines = if (tightCard) 1 else 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                } else {
                    val availEmblem = (minOf(maxWidth - cardPad * 2, maxHeight - cardPad * 2) * 0.84f)
                        .coerceIn(38.dp, if (compact) 68.dp else 97.dp)
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(cardPad),
                        contentAlignment = Alignment.Center
                    ) {
                        CollectionEmblem(
                            collection = collection,
                            themeLogoUri = themeLogoUri,
                            isFocused = isFocused,
                            size = availEmblem
                        )
                    }
                }
            }
            if (isReordering) {
                Surface(
                    shape = CircleShape,
                    color = colors.tertiary,
                    shadowElevation = 4.dp,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                        .size(26.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.OpenWith,
                            contentDescription = stringResource(R.string.pocket_hub_move_hint),
                            tint = colors.onTertiary,
                            modifier = Modifier.size(16.dp)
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
    backdropBlur: Float = 0f,
    cornerStyle: String = "ROUNDED",
    showSystemName: Boolean = true,
    isFocused: Boolean,
    showFocusRing: Boolean,
    isReordering: Boolean = false,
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
    val bg = if (isReordering) colors.tertiaryContainer else if (isFocused) colors.surfaceContainerHigh else colors.surfaceContainerLow

    Surface(
        shape = shape,
        color = bg,
        modifier = Modifier
            .fillMaxWidth()
            .height(68.dp)
            .clip(shape)
            .border(
                width = if (isReordering) 3.dp else if (isFocused) 2.dp else 1.dp,
                color = when {
                    isReordering -> colors.tertiary
                    showFocusRing -> colors.primary
                    isFocused -> colors.primary.copy(alpha = 0.55f)
                    else -> colors.outlineVariant.copy(alpha = 0.4f)
                },
                shape = shape
            )
            .clickable(onClick = onClick)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            val artUri = themeBgUri ?: previewGame?.effectiveBackdropUri
            if (!artUri.isNullOrBlank()) {
                val rowBlurDp = com.pocketlauncher.data.LauncherSettings.blurFractionToRenderDp(
                    backdropBlur,
                    LocalDensity.current.density
                )
                RemoteOrLocalImage(
                    uriString = artUri,
                    contentDescription = null,
                    maxDimension = 220,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .then(
                            if (rowBlurDp > 0.2f) {
                                Modifier.blur(rowBlurDp.dp, edgeTreatment = BlurredEdgeTreatment.Rectangle)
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
                if (isReordering) {
                    Surface(
                        shape = CircleShape,
                        color = colors.tertiary,
                        modifier = Modifier.size(26.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.OpenWith,
                                contentDescription = stringResource(R.string.pocket_hub_move_hint),
                                tint = colors.onTertiary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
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
internal fun GridSizeIconButton(
    cellsPerSide: Int,
    enabled: Boolean,
    focused: Boolean = false,
    contentDescription: String,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val tint = if (enabled) colors.onSurface else colors.onSurfaceVariant.copy(alpha = 0.35f)
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (focused) colors.primaryContainer.copy(alpha = 0.65f) else androidx.compose.ui.graphics.Color.Transparent,
        border = if (focused) BorderStroke(2.dp, colors.primary) else null,
        modifier = Modifier
            .size(32.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(enabled = enabled, onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center) {
            androidx.compose.foundation.Canvas(modifier = Modifier.size(16.dp)) {
                val gap = size.width * 0.14f
                val cell = (size.width - gap * (cellsPerSide - 1)) / cellsPerSide
                val corner = cell * 0.28f
                for (r in 0 until cellsPerSide) {
                    for (c in 0 until cellsPerSide) {
                        drawRoundRect(
                            color = tint,
                            topLeft = androidx.compose.ui.geometry.Offset(c * (cell + gap), r * (cell + gap)),
                            size = androidx.compose.ui.geometry.Size(cell, cell),
                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(corner, corner)
                        )
                    }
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
    if (collection is GameHubCollection.System) {
        SystemHardwareEmblem(
            system = collection.system,
            isFocused = isFocused,
            size = size
        )
        return
    }
    if (collection is GameHubCollection.Smart) {
        SmartCollectionEmblem(
            collection = collection.smartCollection,
            isFocused = isFocused,
            size = size
        )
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
                is GameHubCollection.Smart -> Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = if (isFocused) colors.onPrimaryContainer else colors.primary,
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
