package com.pocketlauncher.ui.games

import android.content.Context
import android.view.Display
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.pocketlauncher.R
import com.pocketlauncher.data.HomeItem
import com.pocketlauncher.data.LauncherSettings
import com.pocketlauncher.data.games.EmulatorCatalog
import com.pocketlauncher.data.games.EsDeThemeLoader
import com.pocketlauncher.data.games.GameCollection
import com.pocketlauncher.data.games.GameEntry
import com.pocketlauncher.data.games.GameLibraryRepository
import com.pocketlauncher.data.games.GameLibraryUtils
import com.pocketlauncher.data.games.GameSystem
import com.pocketlauncher.data.games.RetroAchievementsService
import com.pocketlauncher.display.DualDisplayManager
import com.pocketlauncher.ui.components.CompactDialog
import com.pocketlauncher.ui.components.verticalFade
import com.pocketlauncher.ui.theme.LocalAnimationsEnabled
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal fun resolveTargetDisplayIdForScreen(context: Context, screenKey: String): Int {
    val prefs = LauncherSettings.prefs.value
    if (!prefs.isDualScreenActive()) return Display.DEFAULT_DISPLAY
    return if (screenKey == "secondary") {
        val dm = context.getSystemService(Context.DISPLAY_SERVICE) as? android.hardware.display.DisplayManager
        dm?.displays?.firstOrNull { it.displayId != Display.DEFAULT_DISPLAY }?.displayId ?: Display.DEFAULT_DISPLAY
    } else {
        Display.DEFAULT_DISPLAY
    }
}

internal fun launchPocketHubGameFromHome(
    context: Context,
    game: GameEntry?,
    screenKey: String,
    scope: CoroutineScope,
    overrideScreenKey: String? = null
) {
    if (game == null) {
        Toast.makeText(context, context.getString(R.string.pocket_hub_game_missing_toast), Toast.LENGTH_SHORT).show()
        return
    }
    val prefs = LauncherSettings.prefs.value
    val effectiveScreenKey = overrideScreenKey
        ?: (if (prefs.isDualScreenActive()) prefs.gameHubGamePreferredScreens[game.id] else null)
        ?: screenKey
    val targetDisplayId = resolveTargetDisplayIdForScreen(context, effectiveScreenKey)
    val preferredPkg = prefs.gameHubSystemEmulators[game.systemId]
    val raCore = prefs.gameHubRetroArchCores[game.systemId]
    scope.launch {
        val result = EmulatorCatalog.launchGame(
            context = context,
            game = game,
            preferredSystemEmulatorPkg = preferredPkg,
            retroArchCoreFileName = raCore,
            targetDisplayId = targetDisplayId
        )
        if (result.isFailure) {
            val isNoEmulator = result.exceptionOrNull()?.message == "NO_EMULATOR"
            Toast.makeText(
                context,
                context.getString(
                    if (isNoEmulator) R.string.game_hub_no_emulator_toast
                    else R.string.game_hub_launch_failed
                ),
                Toast.LENGTH_SHORT
            ).show()
        } else {
            GameLibraryRepository.recordPlayed(context, game.id)
        }
    }
}

internal fun resolveHomeCollection(
    collectionKey: String,
    customCollections: List<GameCollection>
): GameHubCollection = when {
    collectionKey == GameHubCollection.All.key -> GameHubCollection.All
    collectionKey == GameHubCollection.Favorites.key -> GameHubCollection.Favorites
    collectionKey == GameHubCollection.Recents.key -> GameHubCollection.Recents
    collectionKey.startsWith("custom:") -> {
        val id = collectionKey.removePrefix("custom:")
        customCollections.firstOrNull { it.id == id }?.let { GameHubCollection.Custom(it) } ?: GameHubCollection.All
    }
    collectionKey.startsWith("sys:") -> {
        val sysId = collectionKey.removePrefix("sys:")
        GameSystem.fromId(sysId)?.let { GameHubCollection.System(it) } ?: GameHubCollection.All
    }
    else -> GameSystem.fromId(collectionKey)?.let { GameHubCollection.System(it) } ?: GameHubCollection.All
}

/**
 * Adaptive PocketHub game shortcut tile for the launcher desktop:
 * - 1x1: Cartridge/disc icon (physicalMediaUri fallback to coverUri) + optional label
 * - Square >= 2x2: Crisp box art + title + trophy/system badge
 * - Horizontal rectangle (colSpan > rowSpan): Fanart banner + uncropped cover + marquee/title + metadata
 * - Vertical rectangle (rowSpan > colSpan): Uncropped box art poster + expressive tonal footer
 */
@Composable
fun HomeGameShortcutTile(
    item: HomeItem.GameShortcut,
    showLabel: Boolean,
    isFocused: Boolean,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme
    val libraryState by GameLibraryRepository.state.collectAsState()
    val raSummaries by RetroAchievementsService.summariesByGameId.collectAsState()
    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) {
            GameLibraryRepository.loadCacheIfNeeded(context)
            RetroAchievementsService.loadCachesIfNeeded(context)
        }
    }

    val game = remember(libraryState.games, item.gameId) {
        libraryState.games.firstOrNull { it.id == item.gameId }
    }
    val system = remember(item.systemId) { GameSystem.fromId(item.systemId) }
    val title = game?.cleanTitle ?: item.fallbackTitle
    val isCompleted = game?.isBeaten(raSummaries[game.id]) == true
    val is1x1 = item.colSpan == 1 && item.rowSpan == 1
    val isSquareLarge = item.colSpan == item.rowSpan && item.colSpan >= 2
    val isHorizontal = item.colSpan > item.rowSpan

    if (is1x1) {
        // 1x1 desktop icon: pure floating cartridge/disc artwork (no background card, no trophy/fav badges)
        val artUri = game?.physicalMediaUri ?: game?.coverUri ?: game?.screenshotUri
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = modifier
                .fillMaxSize()
                .padding(horizontal = 3.dp, vertical = 2.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f, fill = false)
                    .aspectRatio(1f)
            ) {
                if (game != null && !artUri.isNullOrBlank()) {
                    GameArtImage(
                        game = game,
                        preferredUri = artUri,
                        maxDimension = 256,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(2.dp)
                    )
                } else if (system != null) {
                    GameSystemBadgeMini(system = system, size = 34.dp, highlighted = true)
                } else {
                    Icon(
                        imageVector = Icons.Rounded.SportsEsports,
                        contentDescription = null,
                        tint = colors.primary,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }
            if (showLabel) {
                Spacer(Modifier.height(3.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 11.sp,
                    fontWeight = if (isFocused) FontWeight.Bold else FontWeight.Medium,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
        return
    }

    val cardShape = RoundedCornerShape(22.dp)
    val borderStroke = BorderStroke(
        width = if (isFocused) 2.5.dp else 1.dp,
        color = if (isFocused) colors.primary else Color.White.copy(alpha = 0.16f)
    )

    Surface(
        shape = cardShape,
        color = colors.surfaceContainerHigh.copy(alpha = 0.90f),
        border = borderStroke,
        shadowElevation = if (isFocused) 8.dp else 3.dp,
        modifier = modifier
            .fillMaxSize()
            .padding(4.dp)
    ) {
        when {
            isSquareLarge -> {
                // Square >= 2x2: Hero box art + subtle bottom scrim + title + trophy/system badge
                val coverUri = game?.coverUri ?: game?.screenshotUri ?: game?.fanartUri
                Box(modifier = Modifier.fillMaxSize()) {
                    if (game != null && !coverUri.isNullOrBlank()) {
                        GameArtImage(
                            game = game,
                            preferredUri = coverUri,
                            maxDimension = 512,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxSize()
                                .background(colors.surfaceContainerHighest)
                        ) {
                            if (system != null) GameSystemBadgeMini(system = system, size = 44.dp, highlighted = true)
                        }
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .fillMaxHeight(0.45f)
                            .align(Alignment.BottomCenter)
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color.Transparent, Color.Black.copy(alpha = 0.82f))
                                )
                            )
                    )
                    if (isCompleted) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(8.dp)
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.68f))
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.EmojiEvents,
                                contentDescription = null,
                                tint = colors.primary,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                    if (system != null) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(8.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color.Black.copy(alpha = 0.68f))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = system.shortCode,
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth()
                            .padding(horizontal = if (item.colSpan >= 3) 14.dp else 10.dp, vertical = if (item.colSpan >= 3) 12.dp else 8.dp)
                    ) {
                        val squareMarqueeUri = game?.marqueeUri ?: game?.titlescreenUri
                        if (game != null && !squareMarqueeUri.isNullOrBlank() && item.colSpan >= 3) {
                            val bannerH = (44 + (item.rowSpan - 2) * 24).coerceIn(52, 116).dp
                            RemoteOrLocalImage(
                                uriString = squareMarqueeUri,
                                contentDescription = title,
                                maxDimension = 720,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxWidth(0.92f)
                                    .height(bannerH)
                            )
                        } else {
                            Text(
                                text = title,
                                style = if (item.colSpan >= 3) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                lineHeight = if (item.colSpan >= 3) 20.sp else 16.sp
                            )
                        }
                    }
                }
            }

            isHorizontal -> {
                // Horizontal rectangle: Fanart/screenshot banner + uncropped cover + marquee/title + metadata
                val bgUri = game?.fanartUri ?: game?.screenshotUri ?: game?.coverUri
                val coverUri = game?.coverUri ?: game?.screenshotUri
                val marqueeUri = game?.marqueeUri ?: game?.titlescreenUri
                Box(modifier = Modifier.fillMaxSize()) {
                    if (game != null && !bgUri.isNullOrBlank()) {
                        GameArtImage(
                            game = game,
                            preferredUri = bgUri,
                            maxDimension = 640,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        Color.Black.copy(alpha = 0.78f),
                                        Color.Black.copy(alpha = 0.56f),
                                        Color.Black.copy(alpha = 0.35f)
                                    )
                                )
                            )
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        if (game != null && !coverUri.isNullOrBlank()) {
                            val bmp = rememberLoadedArtBitmap(game, coverUri, 320)
                            val aspect = remember(bmp, game.systemId) {
                                if (bmp != null && bmp.height > 0) (bmp.width.toFloat() / bmp.height.toFloat()).coerceIn(0.6f, 1.5f)
                                else systemDefaultBoxAspect(game.systemId)
                            }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = colors.surfaceContainerHighest,
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f)),
                                shadowElevation = 4.dp,
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .aspectRatio(aspect, matchHeightConstraintsFirst = true)
                            ) {
                                if (bmp != null) {
                                    Image(
                                        bitmap = bmp,
                                        contentDescription = title,
                                        contentScale = ContentScale.FillBounds,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    GameArtImage(game = game, preferredUri = coverUri, maxDimension = 320, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize())
                                }
                            }
                        }
                        Column(
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier.weight(1f)
                        ) {
                            if (game != null && !marqueeUri.isNullOrBlank() && item.rowSpan >= 2) {
                                val bannerHeight = (54 + (item.rowSpan - 2) * 32 + (item.colSpan - 3).coerceAtLeast(0) * 8)
                                    .coerceIn(54, 148).dp
                                RemoteOrLocalImage(
                                    uriString = marqueeUri,
                                    contentDescription = title,
                                    maxDimension = 768,
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .fillMaxWidth(0.95f)
                                        .height(bannerHeight)
                                )
                                Spacer(Modifier.height(6.dp))
                            } else {
                                Text(
                                    text = title,
                                    style = if (item.colSpan >= 4 && item.rowSpan >= 2) MaterialTheme.typography.titleLarge
                                    else if (item.rowSpan >= 2) MaterialTheme.typography.titleMedium
                                    else MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    maxLines = if (item.rowSpan >= 2) 2 else 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            val meta = remember(system, game?.releaseYear, game?.playTimeSeconds) {
                                buildList {
                                    system?.shortCode?.let { add(it) }
                                    game?.releaseYear?.takeIf { it.isNotBlank() }?.let { add(it) }
                                    if ((game?.playTimeSeconds ?: 0L) > 0L) {
                                        add(GameLibraryUtils.formatPlayTime(game!!.playTimeSeconds))
                                    }
                                }.joinToString(" · ")
                            }
                            if (meta.isNotEmpty() || isCompleted) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    modifier = Modifier.padding(top = 2.dp)
                                ) {
                                    if (isCompleted) {
                                        Icon(
                                            imageVector = Icons.Rounded.EmojiEvents,
                                            contentDescription = null,
                                            tint = colors.primary,
                                            modifier = Modifier.size(13.dp)
                                        )
                                    }
                                    if (meta.isNotEmpty()) {
                                        Text(
                                            text = meta,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White.copy(alpha = 0.80f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            else -> {
                // Vertical rectangle (rowSpan > colSpan): Poster card with uncropped cover + tonal footer
                val coverUri = game?.coverUri ?: game?.screenshotUri ?: game?.fanartUri
                Column(modifier = Modifier.fillMaxSize()) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .background(colors.surfaceContainerHighest)
                    ) {
                        if (game != null && !coverUri.isNullOrBlank()) {
                            GameArtImage(
                                game = game,
                                preferredUri = coverUri,
                                maxDimension = 480,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else if (system != null) {
                            GameSystemBadgeMini(system = system, size = 40.dp, highlighted = true)
                        }
                        if (isCompleted) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(6.dp)
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(Color.Black.copy(alpha = 0.68f))
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.EmojiEvents,
                                    contentDescription = null,
                                    tint = colors.primary,
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                        }
                    }
                    Column(
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 9.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = colors.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            lineHeight = 14.sp
                        )
                        val sub = listOfNotNull(
                            system?.shortCode,
                            game?.playTimeSeconds?.takeIf { it > 0L }?.let { GameLibraryUtils.formatPlayTime(it) }
                        ).joinToString(" · ")
                        if (sub.isNotEmpty()) {
                            Text(
                                text = sub,
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 10.sp,
                                color = colors.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Resizable PocketHub system folder tile for the desktop (default 2x2).
 * Respects the active PocketHub theme (Pocket Type / Monochrome Classics / Classic Color / ES-DE).
 */
@Composable
fun HomeGameSystemFolderTile(
    item: HomeItem.GameSystemFolder,
    showLabel: Boolean,
    isFocused: Boolean,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme
    val prefs by LauncherSettings.prefs.collectAsState()
    val libraryState by GameLibraryRepository.state.collectAsState()
    val customCollections by GameLibraryRepository.customCollections.collectAsState()
    val hiddenGameIds by GameLibraryRepository.hiddenGameIds.collectAsState()
    val themeAssets by EsDeThemeLoader.activeAssets.collectAsState()

    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) {
            GameLibraryRepository.loadCacheIfNeeded(context)
            EsDeThemeLoader.refreshThemes(context, prefs.gameHubMediaTreeUri, prefs.gameHubEsDeThemeName)
        }
    }

    val collection = remember(item.collectionKey, customCollections) {
        resolveHomeCollection(item.collectionKey, customCollections)
    }
    val visibleGames = remember(libraryState.games, hiddenGameIds, prefs.gameHubShowAndroidGames) {
        libraryState.games.filter { g ->
            g.id !in hiddenGameIds && (prefs.gameHubShowAndroidGames || g.systemId != GameSystem.ANDROID.id)
        }
    }
    val colGames = remember(collection, visibleGames) {
        gamesForCollection(collection, visibleGames)
    }
    val themeKey = when (collection) {
        is GameHubCollection.System -> collection.system.id
        GameHubCollection.All -> "all"
        GameHubCollection.Favorites -> "favorites"
        GameHubCollection.Recents -> "recents"
        is GameHubCollection.Custom -> null
    }
    val themeLogoUri = if (prefs.gameHubThemeUseLogos && themeKey != null) themeAssets.systemLogos[themeKey] else null
    val featuredId = (collection as? GameHubCollection.System)?.let { prefs.gameHubSystemFeaturedGames[it.system.id] }
    val bgArtUri = remember(colGames, featuredId) {
        val featured = featuredId?.let { id -> colGames.firstOrNull { it.id == id } }
        (featured?.fanartUri ?: featured?.screenshotUri ?: featured?.coverUri)
            ?: colGames.firstNotNullOfOrNull { it.fanartUri ?: it.screenshotUri ?: it.coverUri }
    }
    val isCompact = item.colSpan == 1 && item.rowSpan == 1
    val shape = RoundedCornerShape(if (isCompact) 18.dp else 24.dp)

    Surface(
        shape = shape,
        color = colors.surfaceContainerHigh.copy(alpha = 0.88f),
        border = BorderStroke(
            width = if (isFocused) 2.5.dp else 1.dp,
            color = if (isFocused) colors.primary else Color.White.copy(alpha = 0.16f)
        ),
        shadowElevation = if (isFocused) 8.dp else 3.dp,
        modifier = modifier
            .fillMaxSize()
            .padding(if (isCompact) 3.dp else 4.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.fillMaxSize()
        ) {
            if (!bgArtUri.isNullOrBlank() && !isCompact) {
                RemoteOrLocalImage(
                    uriString = bgArtUri,
                    contentDescription = null,
                    maxDimension = 480,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color.Black.copy(alpha = 0.48f),
                                    Color.Black.copy(alpha = 0.72f)
                                )
                            )
                        )
                )
            }

            if (!themeLogoUri.isNullOrBlank()) {
                RemoteOrLocalImage(
                    uriString = themeLogoUri,
                    contentDescription = item.fallbackLabel,
                    maxDimension = 420,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth(if (isCompact) 0.80f else 0.78f)
                        .fillMaxHeight(if (isCompact) 0.56f else 0.50f)
                )
            } else {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(horizontal = 8.dp)
                ) {
                    val sys = (collection as? GameHubCollection.System)?.system
                    if (sys != null) {
                        SystemHardwareEmblem(
                            system = sys,
                            size = if (isCompact) 32.dp else 48.dp,
                            isFocused = true
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Folder,
                            contentDescription = null,
                            tint = colors.primary,
                            modifier = Modifier.size(if (isCompact) 26.dp else 36.dp)
                        )
                    }
                    if (!isCompact && showLabel) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = collection.label(),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = if (!bgArtUri.isNullOrBlank()) Color.White else colors.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

/**
 * Folder-style popup opened when clicking a HomeGameSystemFolder on the desktop.
 */
@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun HomeSystemFolderPopup(
    item: HomeItem.GameSystemFolder,
    screenKey: String,
    onOpenGameMenu: (GameEntry) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val colors = MaterialTheme.colorScheme
    val animationsEnabled = LocalAnimationsEnabled.current
    val prefs by LauncherSettings.prefs.collectAsState()
    val libraryState by GameLibraryRepository.state.collectAsState()
    val customCollections by GameLibraryRepository.customCollections.collectAsState()
    val hiddenGameIds by GameLibraryRepository.hiddenGameIds.collectAsState()

    val collection = remember(item.collectionKey, customCollections) {
        resolveHomeCollection(item.collectionKey, customCollections)
    }
    val visibleGames = remember(libraryState.games, hiddenGameIds, prefs.gameHubShowAndroidGames) {
        libraryState.games.filter { g ->
            g.id !in hiddenGameIds && (prefs.gameHubShowAndroidGames || g.systemId != GameSystem.ANDROID.id)
        }
    }
    val games = remember(collection, visibleGames, prefs.gameHubFavoritesFirst) {
        val list = gamesForCollection(collection, visibleGames)
        if (collection is GameHubCollection.Recents) list
        else GameLibraryUtils.sortGamesAlphabetically(list, favoritesFirst = prefs.gameHubFavoritesFirst)
    }

    var entered by remember { mutableStateOf(!animationsEnabled) }
    LaunchedEffect(Unit) { entered = true }
    val scale by animateFloatAsState(
        targetValue = if (entered) 1f else 0.92f,
        animationSpec = if (animationsEnabled) MaterialTheme.motionScheme.fastSpatialSpec() else snap(),
        label = "sysFolderPopupScale"
    )
    val alpha by animateFloatAsState(
        targetValue = if (entered) 1f else 0f,
        animationSpec = if (animationsEnabled) MaterialTheme.motionScheme.fastEffectsSpec() else snap(),
        label = "sysFolderPopupAlpha"
    )
    val density = LocalDensity.current
    val dismissThresholdPx = with(density) { 100.dp.toPx() }
    val pullOffset = remember { Animatable(0f) }
    val gridState = rememberLazyGridState()
    BackHandler(enabled = true, onBack = onDismiss)

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .zIndex(70f)
            .background(Color.Black.copy(alpha = 0.52f * alpha * (1f - (pullOffset.value / (dismissThresholdPx * 2.5f)).coerceIn(0f, 0.7f))))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            )
            .padding(20.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = colors.surfaceContainerHigh.copy(alpha = 0.96f),
            border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.45f)),
            shadowElevation = 14.dp,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 460.dp)
                .heightIn(max = 440.dp)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    this.alpha = alpha
                    translationY = pullOffset.value
                }
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .pointerInput(Unit) {
                            detectVerticalDragGestures(
                                onDragEnd = {
                                    if (pullOffset.value > dismissThresholdPx) {
                                        onDismiss()
                                    } else {
                                        scope.launch {
                                            if (animationsEnabled) pullOffset.animateTo(0f)
                                            else pullOffset.snapTo(0f)
                                        }
                                    }
                                },
                                onDragCancel = {
                                    scope.launch {
                                        if (animationsEnabled) pullOffset.animateTo(0f)
                                        else pullOffset.snapTo(0f)
                                    }
                                },
                                onVerticalDrag = { change, dragAmount ->
                                    change.consume()
                                    scope.launch {
                                        pullOffset.snapTo((pullOffset.value + dragAmount).coerceAtLeast(0f))
                                    }
                                }
                            )
                        }
                ) {
                    Box(
                        modifier = Modifier
                            .width(34.dp)
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(colors.onSurfaceVariant.copy(alpha = 0.45f))
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        (collection as? GameHubCollection.System)?.system?.let { sys ->
                            GameSystemBadgeMini(system = sys, size = 30.dp, highlighted = true)
                        }
                        Text(
                            text = collection.label(),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = colors.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = games.size.toString(),
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.onSurfaceVariant
                        )
                        IconButton(onClick = onDismiss, modifier = Modifier.size(30.dp)) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.action_close),
                                tint = colors.onSurface,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                if (games.isEmpty()) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(120.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.game_hub_empty_filter_body),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onSurfaceVariant
                        )
                    }
                } else {
                    BoxWithConstraints(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 350.dp)
                    ) {
                        val cols = (maxWidth.value / 96f).toInt().coerceIn(3, 5)
                        var focusedIdx by remember(games.size) { mutableIntStateOf(0) }
                        val focusReq = remember { FocusRequester() }
                        LaunchedEffect(Unit) { runCatching { focusReq.requestFocus() } }
                        LaunchedEffect(focusedIdx, games.size) {
                            if (games.isNotEmpty()) {
                                val safeIdx = focusedIdx.coerceIn(0, games.lastIndex)
                                if (safeIdx != focusedIdx) focusedIdx = safeIdx
                                runCatching { gridState.animateScrollToItem(safeIdx) }
                            }
                        }

                        LazyVerticalGrid(
                            columns = GridCells.Fixed(cols),
                            state = gridState,
                            contentPadding = PaddingValues(vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .verticalFade(gridState, topOnly = true)
                                .focusRequester(focusReq)
                                .onPreviewKeyEvent { keyEvent ->
                                    val native = keyEvent.nativeKeyEvent
                                    if (native.action != android.view.KeyEvent.ACTION_DOWN) return@onPreviewKeyEvent false
                                    if (games.isEmpty()) return@onPreviewKeyEvent false
                                    when (native.keyCode) {
                                        android.view.KeyEvent.KEYCODE_DPAD_LEFT -> {
                                            focusedIdx = GameHubNavigation.moveGridIndex(focusedIdx, games.size, cols, 0, -1)
                                            true
                                        }
                                        android.view.KeyEvent.KEYCODE_DPAD_RIGHT -> {
                                            focusedIdx = GameHubNavigation.moveGridIndex(focusedIdx, games.size, cols, 0, 1)
                                            true
                                        }
                                        android.view.KeyEvent.KEYCODE_DPAD_UP -> {
                                            focusedIdx = GameHubNavigation.moveGridIndex(focusedIdx, games.size, cols, -1, 0)
                                            true
                                        }
                                        android.view.KeyEvent.KEYCODE_DPAD_DOWN -> {
                                            focusedIdx = GameHubNavigation.moveGridIndex(focusedIdx, games.size, cols, 1, 0)
                                            true
                                        }
                                        android.view.KeyEvent.KEYCODE_BUTTON_A,
                                        android.view.KeyEvent.KEYCODE_DPAD_CENTER,
                                        android.view.KeyEvent.KEYCODE_ENTER -> {
                                            games.getOrNull(focusedIdx)?.let { g ->
                                                onDismiss()
                                                launchPocketHubGameFromHome(context, g, screenKey, scope)
                                            }
                                            true
                                        }
                                        android.view.KeyEvent.KEYCODE_BUTTON_START,
                                        android.view.KeyEvent.KEYCODE_BUTTON_X,
                                        android.view.KeyEvent.KEYCODE_MENU -> {
                                            games.getOrNull(focusedIdx)?.let { g -> onOpenGameMenu(g) }
                                            true
                                        }
                                        android.view.KeyEvent.KEYCODE_BUTTON_B,
                                        android.view.KeyEvent.KEYCODE_BACK -> {
                                            onDismiss()
                                            true
                                        }
                                        else -> false
                                    }
                                }
                                .focusable()
                        ) {
                            itemsIndexed(games, key = { _, g -> g.id }) { idx, game ->
                                val artUri = game.coverUri ?: game.screenshotUri ?: game.fanartUri
                                val isFocused = idx == focusedIdx
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(5.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .then(
                                            if (isFocused) Modifier
                                                .background(colors.primaryContainer.copy(alpha = 0.28f), RoundedCornerShape(14.dp))
                                                .border(2.dp, colors.primary, RoundedCornerShape(14.dp))
                                            else Modifier
                                        )
                                        .combinedClickable(
                                            onClick = {
                                                focusedIdx = idx
                                                onDismiss()
                                                launchPocketHubGameFromHome(context, game, screenKey, scope)
                                            },
                                            onLongClick = {
                                                focusedIdx = idx
                                                onOpenGameMenu(game)
                                            }
                                        )
                                        .padding(4.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = colors.surfaceContainerHighest,
                                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .aspectRatio(0.85f)
                                    ) {
                                        GameArtImage(
                                            game = game,
                                            preferredUri = artUri,
                                            maxDimension = 256,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                    Text(
                                        text = game.cleanTitle,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (isFocused) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isFocused) colors.primary else colors.onSurface,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.Center,
                                        lineHeight = 13.sp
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

/**
 * Context menu for a PocketHub game shortcut on the desktop:
 * Show game info, Change emulator, Show achievements, Resize, Delete.
 */
@Composable
fun HomeGameShortcutMenuDialog(
    item: HomeItem.GameShortcut?,
    directGame: GameEntry? = null,
    screenKey: String = "primary",
    onResize: (() -> Unit)? = null,
    onRemove: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val colors = MaterialTheme.colorScheme
    val prefs by LauncherSettings.prefs.collectAsState()
    val isDual = prefs.isDualScreenActive()
    val libraryState by GameLibraryRepository.state.collectAsState()
    val game = directGame ?: item?.let { gs -> libraryState.games.firstOrNull { it.id == gs.gameId } }
    val system = remember(game?.systemId, item?.systemId) {
        GameSystem.fromId(game?.systemId ?: item?.systemId ?: "")
    }
    val isSecondaryScreen = screenKey == "secondary"
    val curPreferred = game?.let { prefs.gameHubGamePreferredScreens[it.id] }
    val prefScreenLabel = when (curPreferred) {
        "primary" -> stringResource(R.string.settings_top_screen)
        "secondary" -> stringResource(R.string.settings_bottom_screen)
        else -> stringResource(R.string.preferred_screen_auto)
    }

    var showInfo by remember { mutableStateOf(false) }
    var showEmulator by remember { mutableStateOf(false) }
    var showAchievements by remember { mutableStateOf(false) }
    var showPreferredScreen by remember { mutableStateOf(false) }

    if (!showInfo && !showEmulator && !showAchievements && !showPreferredScreen) {
        CompactDialog(
            onDismissRequest = onDismiss,
            inlineOverlay = true,
            maxWidth = 300.dp,
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (system != null) GameSystemBadgeMini(system = system, size = 28.dp, highlighted = true)
                    Text(
                        text = game?.cleanTitle ?: item?.fallbackTitle.orEmpty(),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }
            },
            content = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (game != null) {
                        if (isDual) {
                            HomeTileMenuRow(
                                icon = if (isSecondaryScreen) Icons.Rounded.ArrowUpward else Icons.Rounded.ArrowDownward,
                                label = stringResource(if (isSecondaryScreen) R.string.menu_open_top_screen else R.string.menu_open_bottom_screen),
                                accent = true,
                                onClick = {
                                    onDismiss()
                                    launchPocketHubGameFromHome(
                                        context,
                                        game,
                                        screenKey,
                                        scope,
                                        overrideScreenKey = if (isSecondaryScreen) "primary" else "secondary"
                                    )
                                }
                            )
                            HomeTileMenuRow(
                                icon = Icons.Rounded.SwapVert,
                                label = stringResource(R.string.menu_preferred_screen_format, prefScreenLabel),
                                onClick = { showPreferredScreen = true }
                            )
                            HorizontalDivider(
                                color = colors.outlineVariant.copy(alpha = 0.35f),
                                modifier = Modifier.padding(vertical = 2.dp)
                            )
                        }
                        HomeTileMenuRow(
                            icon = Icons.Rounded.Info,
                            label = stringResource(R.string.pocket_hub_game_info_title),
                            onClick = { showInfo = true }
                        )
                        if (game.androidComponentName == null && system != null) {
                            HomeTileMenuRow(
                                icon = Icons.Rounded.Tune,
                                label = stringResource(R.string.game_hub_detail_emulator_picker_title),
                                onClick = { showEmulator = true }
                            )
                        }
                        HomeTileMenuRow(
                            icon = Icons.Rounded.EmojiEvents,
                            label = stringResource(R.string.pocket_hub_show_achievements),
                            onClick = { showAchievements = true }
                        )
                    }
                    if (onRemove != null) {
                        HorizontalDivider(
                            color = colors.outlineVariant.copy(alpha = 0.35f),
                            modifier = Modifier.padding(vertical = 2.dp)
                        )
                        HomeTileMenuRow(
                            icon = Icons.Rounded.DeleteOutline,
                            label = stringResource(R.string.action_remove),
                            destructive = true,
                            onClick = {
                                onRemove()
                                onDismiss()
                            }
                        )
                    }
                }
            },
            footer = {}
        )
    }

    if (showInfo && game != null) {
        GameInfoDialog(
            game = game,
            showPhysicalArt = prefs.gameHubShowPhysicalArt,
            onDismiss = { showInfo = false }
        )
    }
    if (showEmulator && game != null && system != null) {
        EmulatorPickerDialog(
            title = stringResource(R.string.game_hub_detail_emulator_picker_title),
            system = system,
            selectedPackage = game.customEmulatorPackage,
            includeRetroArchCores = false,
            defaultOptionLabel = stringResource(R.string.game_hub_detail_emulator_default),
            onSelect = { pkg, _ ->
                GameLibraryRepository.setCustomEmulator(context, game.id, pkg)
                showEmulator = false
            },
            onDismiss = { showEmulator = false }
        )
    }
    if (showAchievements && game != null) {
        HomeGameAchievementsDialog(
            game = game,
            onDismiss = { showAchievements = false }
        )
    }
    if (showPreferredScreen && game != null) {
        com.pocketlauncher.ui.components.PreferredScreenDialog(
            appLabel = game.cleanTitle,
            currentScreenKey = curPreferred,
            onSelectScreen = { selected ->
                LauncherSettings.setGameHubGamePreferredScreen(context, game.id, selected)
            },
            onDismiss = { showPreferredScreen = false }
        )
    }
}

@Composable
fun HomeGameAchievementsDialog(
    game: GameEntry,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme
    val raSummaries by RetroAchievementsService.summariesByGameId.collectAsState()
    val loadingIds by RetroAchievementsService.loadingGameIds.collectAsState()
    val summary = raSummaries[game.id]
    val isLoading = game.id in loadingIds

    LaunchedEffect(game.id, summary?.numTotal, summary?.achievements?.size) {
        val needsFull = summary == null || (summary.numTotal > 0 && summary.achievements.size < summary.numTotal)
        if (needsFull) {
            RetroAchievementsService.loadForGame(context, game, forceRefresh = summary != null)
        }
    }

    CompactDialog(
        onDismissRequest = onDismiss,
        inlineOverlay = true,
        maxWidth = 400.dp,
        widthFraction = 0.90f,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (!summary?.iconUrl.isNullOrBlank()) {
                    RemoteOrLocalImage(
                        uriString = summary?.iconUrl,
                        contentDescription = game.cleanTitle,
                        maxDimension = 128,
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(9.dp))
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.EmojiEvents,
                        contentDescription = null,
                        tint = colors.primary,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = game.cleanTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (summary != null && summary.pointsTotal > 0) {
                            "${stringResource(R.string.pocket_hub_show_achievements)} · ${summary.pointsEarned}/${summary.pointsTotal} pts"
                        } else {
                            stringResource(R.string.pocket_hub_show_achievements)
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onSurfaceVariant
                    )
                }
            }
        },
        content = {
            if (isLoading && (summary == null || summary.achievements.isEmpty())) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 28.dp)
                ) {
                    androidx.compose.material3.CircularProgressIndicator(
                        modifier = Modifier.size(28.dp),
                        strokeWidth = 2.5.dp
                    )
                }
            } else if (summary == null || summary.numTotal <= 0) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 24.dp)
                ) {
                    Text(
                        text = stringResource(R.string.pocket_hub_no_achievements_available),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                val earned = maxOf(summary.numAwarded, summary.numAwardedHardcore)
                val progress = (earned.toFloat() / summary.numTotal.toFloat()).coerceIn(0f, 1f)
                val sortedAchs = remember(summary.achievements) {
                    summary.achievements.sortedWith(
                        compareByDescending<com.pocketlauncher.data.games.RetroAchievementItem> { it.earned || it.earnedHardcore }
                            .thenByDescending { it.dateEarned ?: "" }
                            .thenByDescending { it.points }
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "$earned / ${summary.numTotal}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = colors.primary
                        )
                        Text(
                            text = "${(progress * 100f).toInt()}%",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.onSurfaceVariant
                        )
                    }
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(CircleShape)
                    )
                    if (sortedAchs.isNotEmpty()) {
                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 280.dp)
                        ) {
                            items(sortedAchs, key = { it.id }) { ach ->
                                val unlocked = ach.earned || ach.earnedHardcore
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(
                                            if (unlocked) colors.primaryContainer.copy(alpha = 0.42f)
                                            else colors.surfaceContainerHighest.copy(alpha = 0.50f)
                                        )
                                        .padding(horizontal = 10.dp, vertical = 7.dp)
                                ) {
                                    RemoteOrLocalImage(
                                        uriString = ach.badgeUrl,
                                        contentDescription = ach.title,
                                        maxDimension = 96,
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .then(if (unlocked) Modifier else Modifier.graphicsLayer { alpha = 0.45f })
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = ach.title,
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (unlocked) colors.onSurface else colors.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (ach.description.isNotBlank()) {
                                            Text(
                                                text = ach.description,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = colors.onSurfaceVariant,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    if (ach.points > 0) {
                                        Surface(
                                            shape = CircleShape,
                                            color = if (unlocked) colors.primary else colors.surfaceContainerHigh
                                        ) {
                                            Text(
                                                text = "${ach.points}",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = if (unlocked) colors.onPrimary else colors.onSurfaceVariant,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        footer = {}
    )
}

@Composable
private fun HomeTileMenuRow(
    icon: ImageVector,
    label: String,
    destructive: Boolean = false,
    accent: Boolean = false,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val fg = when {
        destructive -> colors.error
        accent -> colors.primary
        else -> colors.onSurface
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 10.dp)
    ) {
        Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(19.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = fg,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
    }
}

/**
 * Centralized overlay host for PocketHub desktop sub-dialogs (system folder popup,
 * game info, emulator picker, achievements, and folder game options).
 * Desktop context menus themselves are anchored HubTilePopupMenus inside HomeHubTileWrapper.
 */
@Composable
fun PocketHubHomeOverlays(
    screenKey: String,
    homeItems: List<HomeItem>,
    openGameSystemFolderId: String?,
    folderGameMenuEntry: GameEntry?,
    gameInfoDialogEntry: GameEntry?,
    gameEmulatorDialogEntry: GameEntry?,
    gameAchievementsDialogEntry: GameEntry?,
    gamePreferredScreenDialogEntry: GameEntry?,
    onDismissSystemFolder: () -> Unit,
    onOpenFolderGameMenu: (GameEntry) -> Unit,
    onDismissFolderGameMenu: () -> Unit,
    onDismissGameInfo: () -> Unit,
    onDismissGameEmulator: () -> Unit,
    onDismissGameAchievements: () -> Unit,
    onDismissGamePreferredScreen: () -> Unit
) {
    val context = LocalContext.current
    val prefs by LauncherSettings.prefs.collectAsState()

    openGameSystemFolderId?.let { id ->
        val folder = homeItems.filterIsInstance<HomeItem.GameSystemFolder>().firstOrNull { it.id == id }
        if (folder != null) {
            HomeSystemFolderPopup(
                item = folder,
                screenKey = screenKey,
                onOpenGameMenu = onOpenFolderGameMenu,
                onDismiss = onDismissSystemFolder
            )
        }
    }

    // Render sub-dialogs above HomeSystemFolderPopup (which uses zIndex 70f)
    if (folderGameMenuEntry != null || gameInfoDialogEntry != null ||
        gameEmulatorDialogEntry != null || gameAchievementsDialogEntry != null ||
        gamePreferredScreenDialogEntry != null
    ) {
        Box(modifier = Modifier.fillMaxSize().zIndex(85f)) {
            folderGameMenuEntry?.let { g ->
                HomeGameShortcutMenuDialog(
                    item = null,
                    directGame = g,
                    screenKey = screenKey,
                    onDismiss = onDismissFolderGameMenu
                )
            }

            gameInfoDialogEntry?.let { g ->
                GameInfoDialog(
                    game = g,
                    showPhysicalArt = prefs.gameHubShowPhysicalArt,
                    onDismiss = onDismissGameInfo
                )
            }

            gameEmulatorDialogEntry?.let { g ->
                val sys = remember(g.systemId) { GameSystem.fromId(g.systemId) }
                if (sys != null) {
                    EmulatorPickerDialog(
                        title = stringResource(R.string.game_hub_detail_emulator_picker_title),
                        system = sys,
                        selectedPackage = g.customEmulatorPackage,
                        includeRetroArchCores = false,
                        defaultOptionLabel = stringResource(R.string.game_hub_detail_emulator_default),
                        onSelect = { pkg, _ ->
                            GameLibraryRepository.setCustomEmulator(context, g.id, pkg)
                            onDismissGameEmulator()
                        },
                        onDismiss = onDismissGameEmulator
                    )
                }
            }

            gameAchievementsDialogEntry?.let { g ->
                HomeGameAchievementsDialog(
                    game = g,
                    onDismiss = onDismissGameAchievements
                )
            }

            gamePreferredScreenDialogEntry?.let { g ->
                com.pocketlauncher.ui.components.PreferredScreenDialog(
                    appLabel = g.cleanTitle,
                    currentScreenKey = prefs.gameHubGamePreferredScreens[g.id],
                    onSelectScreen = { selected ->
                        LauncherSettings.setGameHubGamePreferredScreen(context, g.id, selected)
                    },
                    onDismiss = onDismissGamePreferredScreen
                )
            }
        }
    }
}
