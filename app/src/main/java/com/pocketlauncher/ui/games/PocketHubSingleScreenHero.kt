package com.pocketlauncher.ui.games

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Star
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pocketlauncher.R
import com.pocketlauncher.data.LauncherPrefs
import com.pocketlauncher.data.games.EsDeThemeLoader
import com.pocketlauncher.data.games.GameEntry
import com.pocketlauncher.data.games.GameLibraryUtils
import com.pocketlauncher.data.games.GameSystem
import com.pocketlauncher.data.games.RetroAchievementsService
import com.pocketlauncher.ui.theme.LocalAnimationsEnabled
import kotlinx.coroutines.delay

/**
 * Single-screen Hero showcase for Step 1 (Systems): blends dynamic game artwork / slideshow
 * with the active theme's system logo and concise library stats, smoothly fading into the
 * system selector below. Only rendered when `!isDualScreenActive`.
 */
@Composable
internal fun PocketHubSingleScreenSystemHero(
    collection: GameHubCollection,
    gamesInCollection: List<GameEntry>,
    prefs: LauncherPrefs,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val animEnabled = LocalAnimationsEnabled.current
    val themeAssets by EsDeThemeLoader.activeAssets.collectAsState()
    val raSummaries by RetroAchievementsService.summariesByGameId.collectAsState()

    val artGames = remember(gamesInCollection, prefs.gameHubSystemFeaturedGames, collection.key) {
        val withArt = gamesInCollection.filter {
            !it.fanartUri.isNullOrBlank() || !it.screenshotUri.isNullOrBlank() || !it.coverUri.isNullOrBlank()
        }
        val featuredId = (collection as? GameHubCollection.System)?.system?.id?.let {
            prefs.gameHubSystemFeaturedGames[it]
        }
        val featured = featuredId?.let { id -> withArt.firstOrNull { it.id == id } }
        if (featured != null) listOf(featured) + withArt.filterNot { it.id == featured.id } else withArt
    }

    var slideIdx by remember(collection.key) { mutableIntStateOf(0) }
    LaunchedEffect(collection.key, artGames.size, prefs.gameHubSlideshowEnabled, prefs.gameHubSlideshowIntervalSec) {
        slideIdx = 0
        if (prefs.gameHubSlideshowEnabled && artGames.size > 1) {
            val intervalMs = prefs.gameHubSlideshowIntervalSec.coerceIn(4, 20) * 1000L
            while (true) {
                delay(intervalMs)
                slideIdx = (slideIdx + 1) % artGames.size
            }
        }
    }

    val activeGame = artGames.getOrNull(slideIdx)
    val artUri = activeGame?.let { it.fanartUri ?: it.screenshotUri ?: it.coverUri }
    val sys = (collection as? GameHubCollection.System)?.system
    val logoKey = when (collection) {
        is GameHubCollection.System -> collection.system.id
        GameHubCollection.All -> "all"
        GameHubCollection.Favorites -> "favorites"
        GameHubCollection.Recents -> "recents"
        is GameHubCollection.Custom -> null
    }
    val logoUri = remember(themeAssets, logoKey) {
        if (logoKey != null) themeAssets.systemLogos[logoKey] else null
    }
    val beatenCount = remember(gamesInCollection, raSummaries) {
        gamesInCollection.count { it.isBeaten(raSummaries[it.id]) }
    }
    val totalPlaytime = remember(gamesInCollection) {
        gamesInCollection.sumOf { it.playTimeSeconds }
    }
    val fadeBase = if (prefs.gameHubAmoledSurface) Color.Black else colors.surface

    val heroShape = RoundedCornerShape(20.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp)
            .clip(heroShape)
            .border(1.dp, colors.outlineVariant.copy(alpha = 0.28f), heroShape)
    ) {
        Crossfade(
            targetState = activeGame?.id to artUri,
            animationSpec = if (animEnabled) tween(380) else snap(),
            label = "singleScreenSystemHeroArt"
        ) { (_, uri) ->
            if (activeGame != null && !uri.isNullOrBlank()) {
                GameArtImage(
                    game = activeGame,
                    preferredUri = uri,
                    maxDimension = 960,
                    contentScale = ContentScale.Crop,
                    showPlaceholder = false,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    colors.primaryContainer.copy(alpha = 0.55f),
                                    colors.surfaceContainerHigh
                                )
                            )
                        )
                )
            }
        }

        // Cinematic gradient blending cleanly into the library below
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to Color.Black.copy(alpha = 0.28f),
                        0.55f to Color.Black.copy(alpha = 0.52f),
                        1f to fadeBase.copy(alpha = 0.96f)
                    )
                )
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .align(Alignment.Center)
                    .fillMaxWidth()
                    .padding(bottom = 18.dp)
            ) {
                if (!logoUri.isNullOrBlank()) {
                    RemoteOrLocalImage(
                        uriString = logoUri,
                        contentDescription = collection.label(),
                        maxDimension = 512,
                        contentScale = ContentScale.Fit,
                        showPlaceholder = false,
                        modifier = Modifier
                            .fillMaxWidth(0.72f)
                            .height(62.dp)
                    )
                } else {
                    Text(
                        text = collection.label(),
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontWeight = FontWeight.ExtraBold,
                            shadow = Shadow(
                                color = Color.Black.copy(alpha = 0.72f),
                                offset = Offset(0f, 3f),
                                blurRadius = 10f
                            )
                        ),
                        color = Color.White,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.align(Alignment.BottomCenter)
            ) {
                HeroStatChip(
                    icon = Icons.Rounded.SportsEsports,
                    text = gamesInCollection.size.toString()
                )
                if (beatenCount > 0) {
                    HeroStatChip(
                        icon = Icons.Rounded.EmojiEvents,
                        text = beatenCount.toString(),
                        accent = true
                    )
                }
                if (totalPlaytime > 0L) {
                    HeroStatChip(
                        icon = Icons.Rounded.Schedule,
                        text = GameLibraryUtils.formatPlayTime(totalPlaytime)
                    )
                }
            }
        }
    }
}

/**
 * Single-screen Hero showcase for Step 2 (Games): displays the selected game's fanart/screenshot
 * backdrop, marquee/banner logo, key metadata, RetroAchievements progress, and a direct Info button
 * between the top header and the game list/grid/carousel.
 */
@Composable
internal fun PocketHubSingleScreenGameHero(
    game: GameEntry?,
    prefs: LauncherPrefs,
    onOpenInfo: (GameEntry) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val animEnabled = LocalAnimationsEnabled.current
    val raSummaries by RetroAchievementsService.summariesByGameId.collectAsState()
    val fadeBase = if (prefs.gameHubAmoledSurface) Color.Black else colors.surface
    val heroShape = RoundedCornerShape(20.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp)
            .clip(heroShape)
            .border(1.dp, colors.outlineVariant.copy(alpha = 0.28f), heroShape)
    ) {
        val bgUri = game?.let { it.fanartUri ?: it.screenshotUri ?: it.coverUri }
        val marqueeUri = game?.let { it.marqueeUri ?: it.titlescreenUri }
        val system = remember(game?.systemId) { game?.systemId?.let { GameSystem.fromId(it) } }
        val raSummary = game?.let { raSummaries[it.id] }
        val isBeaten = game?.isBeaten(raSummary) == true

        Crossfade(
            targetState = game?.id to bgUri,
            animationSpec = if (animEnabled) tween(260) else snap(),
            label = "singleScreenGameHeroBg"
        ) { (_, uri) ->
            if (game != null && !uri.isNullOrBlank()) {
                GameArtImage(
                    game = game,
                    preferredUri = uri,
                    maxDimension = 960,
                    contentScale = ContentScale.Crop,
                    showPlaceholder = false,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    colors.surfaceContainerHighest,
                                    colors.surfaceContainerHigh
                                )
                            )
                        )
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to Color.Black.copy(alpha = 0.25f),
                        0.45f to Color.Black.copy(alpha = 0.62f),
                        1f to fadeBase.copy(alpha = 0.97f)
                    )
                )
        )

        if (game != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                // Centered game banner (+30% larger) / title along the screen's vertical axis
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .fillMaxWidth()
                        .padding(horizontal = 36.dp)
                        .padding(bottom = 18.dp)
                ) {
                    if (prefs.gameHubShowMarquee && !marqueeUri.isNullOrBlank()) {
                        RemoteOrLocalImage(
                            uriString = marqueeUri,
                            contentDescription = game.cleanTitle,
                            maxDimension = 720,
                            contentScale = ContentScale.Fit,
                            showPlaceholder = false,
                            modifier = Modifier
                                .fillMaxWidth(0.86f)
                                .height(65.dp)
                        )
                    } else {
                        Text(
                            text = game.cleanTitle,
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.ExtraBold,
                                shadow = Shadow(
                                    color = Color.Black.copy(alpha = 0.78f),
                                    offset = Offset(0f, 2f),
                                    blurRadius = 8f
                                )
                            ),
                            color = Color.White,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Centered key metadata strip along bottom
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                ) {
                    val meta = remember(system, game.releaseYear, game.genre) {
                        listOfNotNull(
                            system?.shortCode,
                            game.releaseYear?.takeIf { it.isNotBlank() },
                            game.genre?.takeIf { it.isNotBlank() }?.substringBefore(",")?.trim()
                        ).joinToString(" · ")
                    }
                    if (meta.isNotEmpty()) {
                        Text(
                            text = meta,
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White.copy(alpha = 0.86f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                    }
                    game.rating?.takeIf { it > 0f }?.let { r ->
                        val scaled = if (r <= 1f) r * 10f else r
                        HeroStatChip(
                            icon = Icons.Rounded.Star,
                            text = String.format(java.util.Locale.US, "%.1f", scaled)
                        )
                    }
                    if (game.playTimeSeconds > 0L) {
                        HeroStatChip(
                            icon = Icons.Rounded.Schedule,
                            text = GameLibraryUtils.formatPlayTime(game.playTimeSeconds)
                        )
                    }
                    if (raSummary != null && raSummary.numTotal > 0) {
                        val earned = maxOf(raSummary.numAwarded, raSummary.numAwardedHardcore)
                        HeroStatChip(
                            icon = Icons.Rounded.EmojiEvents,
                            text = "$earned/${raSummary.numTotal}",
                            accent = isBeaten || earned > 0
                        )
                    } else if (isBeaten) {
                        HeroStatChip(
                            icon = Icons.Rounded.EmojiEvents,
                            text = "✓",
                            accent = true
                        )
                    }
                }

                // Quick Info action tucked cleanly at TopEnd so banner & metadata stay perfectly centered
                Surface(
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.48f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
                    modifier = Modifier.align(Alignment.TopEnd)
                ) {
                    IconButton(
                        onClick = { onOpenInfo(game) },
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = stringResource(R.string.pocket_hub_game_info_title),
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroStatChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String,
    accent: Boolean = false
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        shape = CircleShape,
        color = if (accent) colors.primary.copy(alpha = 0.28f) else Color.Black.copy(alpha = 0.45f),
        border = BorderStroke(
            width = 1.dp,
            color = if (accent) colors.primary.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.18f)
        )
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (accent) colors.primary else Color.White.copy(alpha = 0.9f),
                modifier = Modifier.size(12.dp)
            )
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 1
            )
        }
    }
}

/**
 * Standard stacked dual-screen icon matching PocketLauncher's dual-screen glyph
 * (wider top display rectangle above a narrower bottom display rectangle).
 */
@Composable
internal fun DualScreenMiniIcon(
    tint: Color,
    size: androidx.compose.ui.unit.Dp = 20.dp
) {
    androidx.compose.foundation.Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = androidx.compose.ui.graphics.drawscope.Stroke(width = (w * 0.085f).coerceAtLeast(1.4.dp.toPx()))
        val radius = androidx.compose.ui.geometry.CornerRadius(w * 0.13f, w * 0.13f)
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.10f, h * 0.08f),
            size = androidx.compose.ui.geometry.Size(w * 0.80f, h * 0.38f),
            cornerRadius = radius,
            style = stroke
        )
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.18f, h * 0.56f),
            size = androidx.compose.ui.geometry.Size(w * 0.64f, h * 0.36f),
            cornerRadius = radius,
            style = stroke
        )
    }
}
