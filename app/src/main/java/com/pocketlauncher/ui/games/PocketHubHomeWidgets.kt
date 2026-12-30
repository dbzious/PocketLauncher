package com.pocketlauncher.ui.games

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pocketlauncher.R
import com.pocketlauncher.data.HomeItem
import com.pocketlauncher.data.HubWidgetType
import com.pocketlauncher.data.LauncherSettings
import com.pocketlauncher.data.games.GameEntry
import com.pocketlauncher.data.games.GameLibraryRepository
import com.pocketlauncher.data.games.GameLibraryUtils
import com.pocketlauncher.data.games.GameSystem
import com.pocketlauncher.data.games.RetroAchievementsService
import com.pocketlauncher.data.games.RetroAchievementsSummary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Native Material 3 Expressive PocketHub widget rendered directly on the launcher desktop.
 * Supports: LAST_PLAYED, RECENTS, ACHIEVEMENTS, FAVORITES — all resizable, interactive,
 * and supporting long-press for resize + delete popup everywhere on the card.
 */
@Composable
fun PocketHubHomeWidgetCard(
    item: HomeItem.HubWidget,
    screenKey: String,
    isFocused: Boolean,
    onOpenPocketHub: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val colors = MaterialTheme.colorScheme
    val prefs by LauncherSettings.prefs.collectAsState()
    val libraryState by GameLibraryRepository.state.collectAsState()
    val hiddenGameIds by GameLibraryRepository.hiddenGameIds.collectAsState()
    val raSummaries by RetroAchievementsService.summariesByGameId.collectAsState()
    val raUserSummary by RetroAchievementsService.userSummary.collectAsState()

    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) {
            GameLibraryRepository.loadCacheIfNeeded(context)
            RetroAchievementsService.loadCachesIfNeeded(context)
        }
    }
    LaunchedEffect(item.widgetType, prefs.gameHubRaUsername, prefs.gameHubRaApiKey) {
        if (item.widgetType == HubWidgetType.ACHIEVEMENTS.name &&
            !prefs.gameHubRaUsername.isNullOrBlank() && !prefs.gameHubRaApiKey.isNullOrBlank()
        ) {
            RetroAchievementsService.loadUserSummary(context)
        }
    }

    val visibleGames = remember(libraryState.games, hiddenGameIds, prefs.gameHubShowAndroidGames) {
        libraryState.games.filter { g ->
            g.id !in hiddenGameIds && (prefs.gameHubShowAndroidGames || g.systemId != GameSystem.ANDROID.id)
        }
    }
    val recentGames = remember(visibleGames) { GameHubNavigation.recentGames(visibleGames) }
    val favoriteGames = remember(visibleGames) {
        visibleGames.filter { it.isFavorite }.sortedByDescending { it.lastPlayedMs }
    }
    val widgetType = remember(item.widgetType) {
        HubWidgetType.fromName(item.widgetType) ?: HubWidgetType.LAST_PLAYED
    }

    // Search Bar renders as its own sleek floating Material 3 Expressive glass pill (not trapped in a bulky rectangle)
    if (widgetType == HubWidgetType.SEARCH_BAR) {
        SearchBarWidgetContent(
            gameHubEnabled = prefs.gameHubEnabled,
            isFocused = isFocused,
            onOpenUniversalSearch = {
                GameLibraryRepository.setSearchOverlayOpen(true, targetScreenKey = screenKey)
            },
            onLongClick = onLongClick,
            modifier = modifier
        )
        return
    }

    val isFrostedExtra = widgetType == HubWidgetType.ACTIVITY_LOG || widgetType == HubWidgetType.SURPRISE_ME
    val shape = RoundedCornerShape(if (isFrostedExtra) 28.dp else 24.dp)
    val cardColor = if (isFrostedExtra) {
        androidx.compose.ui.graphics.lerp(colors.surfaceContainerHigh, colors.primaryContainer, 0.20f)
            .copy(alpha = 0.68f)
    } else {
        colors.surfaceContainerHigh.copy(alpha = 0.90f)
    }
    Surface(
        shape = shape,
        color = cardColor,
        border = BorderStroke(
            width = if (isFocused) 2.5.dp else 1.dp,
            color = if (isFocused) colors.primary else Color.White.copy(alpha = if (isFrostedExtra) 0.24f else 0.16f)
        ),
        shadowElevation = if (isFocused) 8.dp else if (isFrostedExtra) 2.dp else 3.dp,
        modifier = modifier
            .fillMaxSize()
            .padding(4.dp)
    ) {
        when (widgetType) {
            HubWidgetType.LAST_PLAYED -> LastPlayedWidgetContent(
                game = recentGames.firstOrNull(),
                isCompleted = recentGames.firstOrNull()?.let { it.isBeaten(raSummaries[it.id]) } == true,
                colSpan = item.colSpan,
                rowSpan = item.rowSpan,
                onPlay = { game -> launchPocketHubGameFromHome(context, game, screenKey, scope) },
                onOpenHub = onOpenPocketHub,
                onLongClick = onLongClick
            )
            HubWidgetType.RECENTS -> GameStripWidgetContent(
                title = stringResource(R.string.pocket_hub_widget_recents_title),
                emptyLabel = stringResource(R.string.pocket_hub_widget_recents_empty),
                icon = Icons.Rounded.History,
                games = recentGames,
                raSummaries = raSummaries,
                onPlay = { game -> launchPocketHubGameFromHome(context, game, screenKey, scope) },
                onHeaderClick = onOpenPocketHub,
                onLongClick = onLongClick
            )
            HubWidgetType.FAVORITES -> GameStripWidgetContent(
                title = stringResource(R.string.pocket_hub_widget_favorites_title),
                emptyLabel = stringResource(R.string.pocket_hub_widget_favorites_empty),
                icon = Icons.Rounded.Star,
                games = favoriteGames,
                raSummaries = raSummaries,
                onPlay = { game -> launchPocketHubGameFromHome(context, game, screenKey, scope) },
                onHeaderClick = onOpenPocketHub,
                onLongClick = onLongClick
            )
            HubWidgetType.ACHIEVEMENTS -> AchievementsWidgetContent(
                games = visibleGames,
                recentGames = recentGames,
                raSummaries = raSummaries,
                userSummary = raUserSummary,
                raUsername = prefs.gameHubRaUsername,
                hasRaAccount = !prefs.gameHubRaUsername.isNullOrBlank() && !prefs.gameHubRaApiKey.isNullOrBlank(),
                colSpan = item.colSpan,
                rowSpan = item.rowSpan,
                onOpenHub = onOpenPocketHub,
                onLongClick = onLongClick
            )
            HubWidgetType.ACTIVITY_LOG -> ActivityLogWidgetContent(
                recentGames = recentGames,
                colSpan = item.colSpan,
                rowSpan = item.rowSpan,
                onOpenActivityLog = {
                    val hostTarget = if (prefs.isPocketHubDualScreen()) prefs.gameHubPreferredHostScreen else screenKey
                    onOpenPocketHub()
                    GameLibraryRepository.requestOpenOverlay(hostTarget, GameLibraryRepository.HubQuickOverlay.ACTIVITY_LOG)
                },
                onLongClick = onLongClick
            )
            HubWidgetType.SURPRISE_ME -> SurpriseMeWidgetContent(
                games = visibleGames,
                colSpan = item.colSpan,
                rowSpan = item.rowSpan,
                onLaunchGame = { game -> launchPocketHubGameFromHome(context, game, screenKey, scope) },
                onOpenSurpriseMe = {
                    val hostTarget = if (prefs.isPocketHubDualScreen()) prefs.gameHubPreferredHostScreen else screenKey
                    onOpenPocketHub()
                    GameLibraryRepository.requestOpenOverlay(hostTarget, GameLibraryRepository.HubQuickOverlay.SURPRISE_ME)
                },
                onLongClick = onLongClick
            )
            HubWidgetType.SEARCH_BAR -> Unit
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun LastPlayedWidgetContent(
    game: GameEntry?,
    isCompleted: Boolean,
    colSpan: Int,
    rowSpan: Int,
    onPlay: (GameEntry) -> Unit,
    onOpenHub: () -> Unit,
    onLongClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    if (game == null) {
        EmptyHubWidgetState(
            icon = Icons.Rounded.SportsEsports,
            title = stringResource(R.string.pocket_hub_widget_last_played_title),
            subtitle = stringResource(R.string.pocket_hub_widget_recents_empty),
            onClick = onOpenHub,
            onLongClick = onLongClick
        )
        return
    }

    val bgUri = game.fanartUri ?: game.screenshotUri ?: game.coverUri
    val coverUri = game.coverUri ?: game.screenshotUri
    val system = remember(game.systemId) { GameSystem.fromId(game.systemId) }
    val isCompact = rowSpan == 1

    Box(
        modifier = Modifier
            .fillMaxSize()
            .combinedClickable(
                onClick = { onPlay(game) },
                onLongClick = onLongClick
            )
    ) {
        if (!bgUri.isNullOrBlank()) {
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
                            Color.Black.copy(alpha = 0.82f),
                            Color.Black.copy(alpha = 0.62f),
                            Color.Black.copy(alpha = 0.36f)
                        )
                    )
                )
        )

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = if (isCompact) 8.dp else 12.dp)
        ) {
            if (!coverUri.isNullOrBlank()) {
                val bmp = rememberLoadedArtBitmap(game, coverUri, 360)
                val aspect = remember(bmp, game.systemId) {
                    if (bmp != null && bmp.height > 0) (bmp.width.toFloat() / bmp.height.toFloat()).coerceIn(0.6f, 1.5f)
                    else systemDefaultBoxAspect(game.systemId)
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = colors.surfaceContainerHighest,
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
                    shadowElevation = 6.dp,
                    modifier = Modifier
                        .fillMaxHeight()
                        .aspectRatio(aspect, matchHeightConstraintsFirst = true)
                ) {
                    if (bmp != null) {
                        Image(
                            bitmap = bmp,
                            contentDescription = game.cleanTitle,
                            contentScale = ContentScale.FillBounds,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        GameArtImage(game = game, preferredUri = coverUri, maxDimension = 360, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize())
                    }
                }
            }

            Column(
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.weight(1f)
            ) {
                if (!isCompact) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.History,
                            contentDescription = null,
                            tint = colors.primary,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = stringResource(R.string.pocket_hub_widget_last_played_title),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White.copy(alpha = 0.78f),
                            maxLines = 1
                        )
                    }
                    Spacer(Modifier.height(3.dp))
                }
                Text(
                    text = game.cleanTitle,
                    style = if (isCompact) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = if (isCompact) 1 else 2,
                    overflow = TextOverflow.Ellipsis
                )
                val meta = listOfNotNull(
                    system?.displayName,
                    game.playTimeSeconds.takeIf { it > 0L }?.let { GameLibraryUtils.formatPlayTime(it) }
                ).joinToString(" · ")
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
                        Text(
                            text = meta,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.76f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            if (colSpan >= 3) {
                Surface(
                    shape = CircleShape,
                    color = colors.primary,
                    shadowElevation = 4.dp,
                    modifier = Modifier.size(if (isCompact) 34.dp else 40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = stringResource(R.string.game_hub_play),
                            tint = colors.onPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Cinematic horizontally scrollable Recents / Favorites widget matching Last Played's polish.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun GameStripWidgetContent(
    title: String,
    emptyLabel: String,
    icon: ImageVector,
    games: List<GameEntry>,
    raSummaries: Map<String, RetroAchievementsSummary>,
    onPlay: (GameEntry) -> Unit,
    onHeaderClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    if (games.isEmpty()) {
        EmptyHubWidgetState(
            icon = icon,
            title = title,
            subtitle = emptyLabel,
            onClick = onHeaderClick,
            onLongClick = onLongClick
        )
        return
    }

    val heroGame = games.first()
    val backdropUri = heroGame.fanartUri ?: heroGame.screenshotUri ?: heroGame.coverUri

    Box(
        modifier = Modifier
            .fillMaxSize()
            .combinedClickable(
                onClick = onHeaderClick,
                onLongClick = onLongClick
            )
    ) {
        if (!backdropUri.isNullOrBlank()) {
            GameArtImage(
                game = heroGame,
                preferredUri = backdropUri,
                maxDimension = 512,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color.Black.copy(alpha = 0.72f),
                            Color.Black.copy(alpha = 0.84f)
                        )
                    )
                )
        )

        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 10.dp, bottom = 10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp)
                    .combinedClickable(
                        onClick = onHeaderClick,
                        onLongClick = onLongClick
                    )
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = colors.primary,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.14f))
                        .padding(horizontal = 7.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = games.size.toString(),
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White.copy(alpha = 0.9f)
                    )
                }
            }

            LazyRow(
                contentPadding = PaddingValues(horizontal = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                items(games.take(15), key = { it.id }) { game ->
                    val coverUri = game.coverUri ?: game.screenshotUri ?: game.fanartUri
                    val bmp = rememberLoadedArtBitmap(game, coverUri, 280)
                    val aspect = remember(bmp, game.systemId) {
                        if (bmp != null && bmp.height > 0) (bmp.width.toFloat() / bmp.height.toFloat()).coerceIn(0.62f, 1.45f)
                        else systemDefaultBoxAspect(game.systemId)
                    }
                    val isCompleted = game.isBeaten(raSummaries[game.id])

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier
                            .fillMaxHeight()
                            .combinedClickable(
                                onClick = { onPlay(game) },
                                onLongClick = onLongClick
                            )
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(aspect, matchHeightConstraintsFirst = true)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = colors.surfaceContainerHighest,
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.20f)),
                                shadowElevation = 4.dp,
                                modifier = Modifier.fillMaxSize()
                            ) {
                                if (bmp != null) {
                                    Image(
                                        bitmap = bmp,
                                        contentDescription = game.cleanTitle,
                                        contentScale = ContentScale.FillBounds,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    GameArtImage(
                                        game = game,
                                        preferredUri = coverUri,
                                        maxDimension = 280,
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            }
                            if (isCompleted) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(4.dp)
                                        .size(16.dp)
                                        .clip(CircleShape)
                                        .background(Color.Black.copy(alpha = 0.72f))
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.EmojiEvents,
                                        contentDescription = null,
                                        tint = colors.primary,
                                        modifier = Modifier.size(10.dp)
                                    )
                                }
                            }
                        }
                        Text(
                            text = game.cleanTitle,
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White.copy(alpha = 0.92f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.width(78.dp)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Image-rich RetroAchievements widget powered by API_GetUserSummary + local library cache:
 * displays global recent unlocked achievements with badge images, recently played RA games
 * with artwork & progress bars, and overall completion/points stats.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AchievementsWidgetContent(
    games: List<GameEntry>,
    recentGames: List<GameEntry>,
    raSummaries: Map<String, RetroAchievementsSummary>,
    userSummary: com.pocketlauncher.data.games.RaUserSummary?,
    raUsername: String?,
    hasRaAccount: Boolean,
    colSpan: Int,
    rowSpan: Int,
    onOpenHub: () -> Unit,
    onLongClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    if (!hasRaAccount && raSummaries.isEmpty() && userSummary == null) {
        EmptyHubWidgetState(
            icon = Icons.Rounded.EmojiEvents,
            title = stringResource(R.string.pocket_hub_widget_achievements_title),
            subtitle = stringResource(R.string.pocket_hub_widget_achievements_setup),
            onClick = onOpenHub,
            onLongClick = onLongClick
        )
        return
    }

    val gamesById = remember(games) { games.associateBy { it.id } }
    val gamesByRaId = remember(games) { games.mapNotNull { g -> g.raGameId?.let { it to g } }.toMap() }
    val completedCount = remember(games, raSummaries) {
        games.count { it.isBeaten(raSummaries[it.id]) }
    }
    val totalUnlocked = remember(raSummaries) {
        raSummaries.values.sumOf { maxOf(it.numAwarded, it.numAwardedHardcore) }
    }
    val totalPoints = remember(userSummary, raSummaries) {
        val globalPts = userSummary?.let { maxOf(it.totalPoints, it.totalSoftcorePoints) } ?: 0
        if (globalPts > 0) globalPts else raSummaries.values.sumOf { it.pointsEarned }
    }

    // Merge global recent achievements from RA UserSummary with locally cached earned achievements
    val globalRecentAchievements = remember(userSummary, raSummaries, gamesById) {
        val fromUser = userSummary?.recentAchievements.orEmpty()
        val seenIds = fromUser.mapTo(HashSet()) { it.id }
        val fromLocal = raSummaries.entries.flatMap { (gameId, summary) ->
            val gameName = gamesById[gameId]?.cleanTitle ?: summary.title
            summary.achievements
                .filter { (it.earned || it.earnedHardcore) && it.id !in seenIds }
                .map { ach ->
                    com.pocketlauncher.data.games.RaRecentAchievement(
                        id = ach.id,
                        gameId = summary.gameId,
                        gameTitle = gameName,
                        title = ach.title,
                        description = ach.description,
                        points = ach.points,
                        badgeUrl = ach.badgeUrl,
                        hardcore = ach.earnedHardcore,
                        dateAwarded = ach.dateEarned ?: ""
                    )
                }
        }
        (fromUser + fromLocal)
            .distinctBy { it.id }
            .sortedByDescending { it.dateAwarded }
            .take(12)
    }

    // Build rich recent RA games list (preferring local scraped cover art, falling back to RA boxArt/icon)
    data class RaGameVisual(
        val key: String,
        val title: String,
        val localGame: GameEntry?,
        val artUri: String?,
        val earned: Int,
        val total: Int
    )
    val recentRaGames = remember(userSummary, recentGames, games, gamesByRaId, raSummaries) {
        val list = mutableListOf<RaGameVisual>()
        val seenRaIds = HashSet<Int>()
        userSummary?.recentGames?.forEach { rg ->
            seenRaIds.add(rg.gameId)
            val local = gamesByRaId[rg.gameId]
            val art = local?.coverUri ?: local?.screenshotUri ?: rg.boxArtUrl ?: rg.iconUrl
            val earned = maxOf(rg.numAwarded, rg.numAwardedHardcore)
            list += RaGameVisual(
                key = "ra:${rg.gameId}",
                title = local?.cleanTitle ?: rg.title,
                localGame = local,
                artUri = art,
                earned = earned,
                total = rg.numTotal
            )
        }
        (recentGames + games).forEach { g ->
            val sum = raSummaries[g.id] ?: return@forEach
            if (sum.numTotal <= 0 || sum.gameId in seenRaIds) return@forEach
            seenRaIds.add(sum.gameId)
            val earned = maxOf(sum.numAwarded, sum.numAwardedHardcore)
            list += RaGameVisual(
                key = g.id,
                title = g.cleanTitle,
                localGame = g,
                artUri = g.coverUri ?: g.screenshotUri ?: sum.iconUrl,
                earned = earned,
                total = sum.numTotal
            )
        }
        list.take(10)
    }

    val heroVisual = recentRaGames.firstOrNull()
    val bgUri = heroVisual?.localGame?.let { it.fanartUri ?: it.screenshotUri ?: it.coverUri } ?: heroVisual?.artUri

    Box(
        modifier = Modifier
            .fillMaxSize()
            .combinedClickable(
                onClick = onOpenHub,
                onLongClick = onLongClick
            )
    ) {
        if (!bgUri.isNullOrBlank()) {
            RemoteOrLocalImage(
                uriString = bgUri,
                contentDescription = null,
                maxDimension = 512,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color.Black.copy(alpha = 0.74f),
                            Color.Black.copy(alpha = 0.88f)
                        )
                    )
                )
        )

        val displayUser = userSummary?.username?.takeIf { it.isNotBlank() }
            ?: raUsername?.takeIf { it.isNotBlank() }
            ?: stringResource(R.string.pocket_hub_widget_achievements_title)
        val avatarUrl = userSummary?.userPicUrl?.takeIf { it.isNotBlank() }
            ?: raUsername?.takeIf { it.isNotBlank() }?.let {
                com.pocketlauncher.data.games.RetroAchievementsUrls.userPicUrl(it)
            }

        if (rowSpan == 1) {
            // Compact 1-row layout: profile avatar + achievements badge strip only (no games row)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Surface(
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.45f),
                        border = BorderStroke(1.5.dp, colors.primary),
                        modifier = Modifier.size(30.dp)
                    ) {
                        if (!avatarUrl.isNullOrBlank()) {
                            RemoteOrLocalImage(
                                uriString = avatarUrl,
                                contentDescription = displayUser,
                                maxDimension = 128,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                Icon(
                                    imageVector = Icons.Rounded.EmojiEvents,
                                    contentDescription = null,
                                    tint = colors.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                    if (totalPoints > 0) {
                        Text(
                            text = stringResource(R.string.pocket_hub_widget_pts_tiny, totalPoints),
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.primary,
                            maxLines = 1
                        )
                    }
                }
                if (globalRecentAchievements.isNotEmpty()) {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        items(globalRecentAchievements, key = { "ach1r_${it.id}_${it.gameId}" }) { ach ->
                            Box(contentAlignment = Alignment.BottomEnd) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = Color.Black.copy(alpha = 0.45f),
                                    border = BorderStroke(
                                        width = if (ach.hardcore) 1.5.dp else 1.dp,
                                        color = if (ach.hardcore) colors.primary else Color.White.copy(alpha = 0.24f)
                                    ),
                                    modifier = Modifier.size(42.dp)
                                ) {
                                    RemoteOrLocalImage(
                                        uriString = ach.badgeUrl,
                                        contentDescription = ach.title,
                                        maxDimension = 128,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                                if (ach.points > 0) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(5.dp))
                                            .background(Color.Black.copy(alpha = 0.80f))
                                            .padding(horizontal = 3.dp, vertical = 1.dp)
                                    ) {
                                        Text(
                                            text = "+${ach.points}",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontSize = 8.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = colors.primary
                                        )
                                    }
                                }
                            }
                        }
                    }
                } else {
                    Text(
                        text = displayUser,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            return@Box
        }

        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxSize()
                .padding(vertical = 10.dp)
        ) {
            // Profile Header: RA User Avatar + Username + Global Points & Trophy stats
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(9.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.45f),
                    border = BorderStroke(1.5.dp, colors.primary),
                    modifier = Modifier.size(34.dp)
                ) {
                    if (!avatarUrl.isNullOrBlank()) {
                        RemoteOrLocalImage(
                            uriString = avatarUrl,
                            contentDescription = displayUser,
                            maxDimension = 128,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                            Icon(
                                imageVector = Icons.Rounded.EmojiEvents,
                                contentDescription = null,
                                tint = colors.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = displayUser,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = stringResource(R.string.pocket_hub_widget_achievements_title),
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 10.sp,
                        color = Color.White.copy(alpha = 0.68f),
                        maxLines = 1
                    )
                }
                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    if (totalPoints > 0) {
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(colors.primary.copy(alpha = 0.26f))
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.pocket_hub_widget_pts_short, totalPoints),
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = colors.primary
                            )
                        }
                    }
                    if (totalUnlocked > 0 && colSpan >= 3) {
                        Text(
                            text = "🏆 $completedCount · ✓ $totalUnlocked",
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color.White.copy(alpha = 0.80f)
                        )
                    }
                }
            }

            // Trophy Shelf: Clean horizontal gallery of global recent unlocked achievement badges
            if (globalRecentAchievements.isNotEmpty()) {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(globalRecentAchievements, key = { "ach_${it.id}_${it.gameId}" }) { ach ->
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                            modifier = Modifier.width(68.dp)
                        ) {
                            Box(contentAlignment = Alignment.BottomEnd) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = Color.Black.copy(alpha = 0.45f),
                                    border = BorderStroke(
                                        width = if (ach.hardcore) 1.5.dp else 1.dp,
                                        color = if (ach.hardcore) colors.primary else Color.White.copy(alpha = 0.24f)
                                    ),
                                    shadowElevation = 4.dp,
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    RemoteOrLocalImage(
                                        uriString = ach.badgeUrl,
                                        contentDescription = ach.title,
                                        maxDimension = 128,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                                if (ach.points > 0) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(Color.Black.copy(alpha = 0.80f))
                                            .padding(horizontal = 4.dp, vertical = 1.dp)
                                    ) {
                                        Text(
                                            text = "+${ach.points}",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontSize = 8.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = colors.primary
                                        )
                                    }
                                }
                            }
                            Text(
                                text = ach.title,
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White.copy(alpha = 0.94f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // Recent RA Games Strip: Clean visual game art cards with overlaid progress bar
            if (recentRaGames.isNotEmpty() && rowSpan >= 2) {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(9.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = true)
                ) {
                    items(recentRaGames, key = { it.key }) { rg ->
                        val progress = if (rg.total > 0) (rg.earned.toFloat() / rg.total.toFloat()).coerceIn(0f, 1f) else 0f
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = colors.surfaceContainerHighest,
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f)),
                            shadowElevation = 4.dp,
                            modifier = Modifier
                                .fillMaxHeight()
                                .width(if (rowSpan >= 3) 96.dp else 112.dp)
                        ) {
                            Box(modifier = Modifier.fillMaxSize()) {
                                if (!rg.artUri.isNullOrBlank()) {
                                    RemoteOrLocalImage(
                                        uriString = rg.artUri,
                                        contentDescription = rg.title,
                                        maxDimension = 240,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                        Icon(
                                            imageVector = Icons.Rounded.SportsEsports,
                                            contentDescription = null,
                                            tint = colors.primary,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.verticalGradient(
                                                listOf(
                                                    Color.Black.copy(alpha = 0.15f),
                                                    Color.Black.copy(alpha = 0.84f)
                                                )
                                            )
                                        )
                                )
                                if (rg.total > 0) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(5.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(Color.Black.copy(alpha = 0.72f))
                                            .padding(horizontal = 5.dp, vertical = 1.dp)
                                    ) {
                                        Text(
                                            text = "${rg.earned}/${rg.total}",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = colors.primary
                                        )
                                    }
                                }
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(3.dp),
                                    modifier = Modifier
                                        .align(Alignment.BottomStart)
                                        .fillMaxWidth()
                                        .padding(horizontal = 7.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = rg.title,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (rg.total > 0) {
                                        LinearProgressIndicator(
                                            progress = { progress },
                                            color = colors.primary,
                                            trackColor = Color.White.copy(alpha = 0.24f),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(3.dp)
                                                .clip(CircleShape)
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

@Composable
private fun GlassStatPill(
    icon: ImageVector,
    value: String,
    label: String,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color.White.copy(alpha = 0.11f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = colors.primary,
                modifier = Modifier.size(15.dp)
            )
            Column {
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 1
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 9.sp,
                    color = Color.White.copy(alpha = 0.72f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun EmptyHubWidgetState(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .fillMaxSize()
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(14.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = colors.primary,
            modifier = Modifier.size(26.dp)
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = colors.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.labelSmall,
            color = colors.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}
