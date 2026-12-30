package com.pocketlauncher.ui.games

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pocketlauncher.R
import com.pocketlauncher.data.games.ActivityLogRepository
import com.pocketlauncher.data.games.ActivityPeriod
import com.pocketlauncher.data.games.GameEntry
import com.pocketlauncher.data.games.GameLibraryUtils
import com.pocketlauncher.data.games.GameSystem
import com.pocketlauncher.ui.components.etchedGlass
import java.time.LocalDate

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun ActivityLogWidgetContent(
    recentGames: List<GameEntry>,
    colSpan: Int,
    rowSpan: Int,
    onOpenActivityLog: () -> Unit,
    onLongClick: () -> Unit
) {
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme
    val sessions by ActivityLogRepository.sessions.collectAsState()

    LaunchedEffect(Unit) {
        ActivityLogRepository.loadIfNeeded(context)
    }

    val today = remember { LocalDate.now() }
    val weekSummary = remember(sessions, today) {
        ActivityLogRepository.summarizePeriod(sessions, ActivityPeriod.WEEK, today)
    }
    val todayKey = remember(today) { today.toString() }
    val todaySeconds = remember(sessions, todayKey) {
        sessions.filter { it.dateKey == todayKey }.sumOf { it.durationSeconds }
    }
    val maxBucket = remember(weekSummary.buckets) {
        (weekSummary.buckets.maxOfOrNull { it.seconds } ?: 0L).coerceAtLeast(1L)
    }
    val compact = rowSpan <= 1 || colSpan <= 2

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        colors.primaryContainer.copy(alpha = 0.24f),
                        Color.Transparent
                    )
                )
            )
            .then(etchedGlass())
            .combinedClickable(onClick = onOpenActivityLog, onLongClick = onLongClick)
            .padding(horizontal = 14.dp, vertical = if (compact) 10.dp else 12.dp)
    ) {
        Column(
            verticalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxSize()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(9.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = colors.primaryContainer.copy(alpha = 0.90f),
                        modifier = Modifier.size(if (compact) 30.dp else 34.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.BarChart,
                                contentDescription = null,
                                tint = colors.onPrimaryContainer,
                                modifier = Modifier.size(if (compact) 17.dp else 19.dp)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.activity_log_title),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = colors.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = stringResource(
                                R.string.activity_log_widget_today_week,
                                GameLibraryUtils.formatPlayTime(todaySeconds),
                                GameLibraryUtils.formatPlayTime(weekSummary.totalSeconds)
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.onSurface.copy(alpha = 0.72f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (!compact) {
                    Surface(
                        shape = CircleShape,
                        color = colors.primary.copy(alpha = 0.18f),
                        border = BorderStroke(1.dp, colors.primary.copy(alpha = 0.35f))
                    ) {
                        Text(
                            text = GameLibraryUtils.formatPlayTime(weekSummary.totalSeconds),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = colors.primary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            if (!compact) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.Bottom,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(top = 10.dp, bottom = 4.dp)
                ) {
                    weekSummary.buckets.forEach { b ->
                        val frac = if (b.seconds <= 0L) 0.14f else (b.seconds.toFloat() / maxBucket.toFloat()).coerceIn(0.24f, 1f)
                        val isToday = b.dateKey == todayKey
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Bottom,
                            modifier = Modifier.weight(1f).fillMaxHeight()
                        ) {
                            Box(
                                contentAlignment = Alignment.BottomCenter,
                                modifier = Modifier.weight(1f).fillMaxWidth()
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(0.62f)
                                        .fillMaxHeight(frac)
                                        .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp, bottomStart = 3.dp, bottomEnd = 3.dp))
                                        .background(
                                            when {
                                                b.seconds <= 0L -> colors.onSurface.copy(alpha = 0.12f)
                                                isToday -> colors.primary
                                                else -> colors.primary.copy(alpha = 0.56f)
                                            }
                                        )
                                )
                            }
                            Spacer(Modifier.height(3.dp))
                            Text(
                                text = b.label.take(1),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isToday) colors.primary else colors.onSurface.copy(alpha = 0.68f),
                                fontWeight = if (isToday) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1
                            )
                        }
                    }
                }
                recentGames.firstOrNull()?.let { latest ->
                    Text(
                        text = stringResource(R.string.activity_log_widget_recent_fmt, latest.cleanTitle),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onSurface.copy(alpha = 0.72f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun SurpriseMeWidgetContent(
    games: List<GameEntry>,
    colSpan: Int,
    rowSpan: Int,
    onLaunchGame: (GameEntry) -> Unit,
    onOpenSurpriseMe: () -> Unit,
    onLongClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    var suggestedId by remember { mutableStateOf<String?>(null) }

    val picked = remember(games, suggestedId) {
        games.firstOrNull { it.id == suggestedId }
            ?: SurpriseMeEngine.pickRandom(games)?.also { suggestedId = it.id }
    }
    val compact = rowSpan <= 1 || colSpan <= 2
    val backdropArt = picked?.fanartUri ?: picked?.screenshotUri ?: picked?.coverUri

    Box(
        modifier = Modifier
            .fillMaxSize()
            .combinedClickable(
                onClick = {
                    if (picked != null) onLaunchGame(picked) else onOpenSurpriseMe()
                },
                onLongClick = onLongClick
            )
    ) {
        // Soft atmospheric game art wash behind frosted glass
        if (!backdropArt.isNullOrBlank()) {
            RemoteOrLocalImage(
                uriString = backdropArt,
                contentDescription = null,
                maxDimension = 260,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .alpha(0.24f)
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                colors.surfaceContainerHigh.copy(alpha = 0.45f),
                                colors.surfaceContainerHigh.copy(alpha = 0.76f)
                            )
                        )
                    )
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxSize()
                .then(etchedGlass())
                .padding(horizontal = 13.dp, vertical = 10.dp)
        ) {
            if (picked != null) {
                val sys = remember(picked.systemId) { GameSystem.fromId(picked.systemId) }
                val coverUri = picked.coverUri ?: picked.screenshotUri ?: picked.fanartUri
                if (!compact) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(width = 58.dp, height = 78.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(colors.surfaceContainerHighest.copy(alpha = 0.7f))
                            .border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(16.dp))
                    ) {
                        if (!coverUri.isNullOrBlank()) {
                            RemoteOrLocalImage(
                                uriString = coverUri,
                                contentDescription = picked.cleanTitle,
                                maxDimension = 200,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else if (sys != null) {
                            GameSystemBadgeMini(system = sys, size = 32.dp, highlighted = true)
                        } else {
                            Icon(Icons.Rounded.SportsEsports, contentDescription = null, tint = colors.onSurfaceVariant)
                        }
                    }
                }
                Column(
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = colors.tertiaryContainer.copy(alpha = 0.88f),
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable(onClick = onOpenSurpriseMe)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Casino,
                                contentDescription = null,
                                tint = colors.onTertiaryContainer,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = stringResource(R.string.surprise_me_title),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = colors.onTertiaryContainer,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Text(
                        text = picked.cleanTitle,
                        style = if (compact) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = colors.onSurface,
                        maxLines = if (compact) 1 else 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (sys != null) {
                        Text(
                            text = sys.displayName,
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.onSurface.copy(alpha = 0.74f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Column(
                    verticalArrangement = Arrangement.spacedBy(7.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Surface(
                        shape = CircleShape,
                        color = colors.tertiaryContainer.copy(alpha = 0.92f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f)),
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .clickable {
                                suggestedId = SurpriseMeEngine.pickRandom(games, excludeGameId = picked.id)?.id
                            }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Casino,
                                contentDescription = stringResource(R.string.surprise_me_reroll),
                                tint = colors.onTertiaryContainer,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                    if (!compact) {
                        Surface(
                            shape = CircleShape,
                            color = colors.primary,
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .clickable { onLaunchGame(picked) }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.PlayArrow,
                                    contentDescription = stringResource(R.string.game_hub_play),
                                    tint = colors.onPrimary,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                    }
                }
            } else {
                Surface(
                    shape = CircleShape,
                    color = colors.tertiaryContainer.copy(alpha = 0.88f),
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Casino,
                            contentDescription = null,
                            tint = colors.onTertiaryContainer,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.surprise_me_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = stringResource(R.string.surprise_me_widget_empty),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onSurface.copy(alpha = 0.72f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun SearchBarWidgetContent(
    gameHubEnabled: Boolean,
    isFocused: Boolean = false,
    onOpenUniversalSearch: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val pillTint = lerp(colors.surfaceContainerHigh, colors.primaryContainer, 0.22f).copy(alpha = 0.56f)
    val badgeShape = remember {
        com.pocketlauncher.ui.components.composeMaterialPolygonShape(MaterialShapes.Cookie9Sided)
    }
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 6.dp, vertical = 4.dp)
    ) {
        Surface(
            shape = CircleShape,
            color = pillTint,
            contentColor = colors.onSurface,
            border = if (isFocused) BorderStroke(2.5.dp, colors.primary) else null,
            shadowElevation = if (isFocused) 6.dp else 0.dp,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 50.dp, max = 56.dp)
                .clip(CircleShape)
                .combinedClickable(onClick = onOpenUniversalSearch, onLongClick = onLongClick)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                colors.primary.copy(alpha = 0.12f),
                                Color.Transparent,
                                colors.tertiary.copy(alpha = 0.08f)
                            )
                        )
                    )
                    .then(etchedGlass())
                    .padding(start = 3.dp, end = 16.dp, top = 2.dp, bottom = 2.dp)
            ) {
                Surface(
                    shape = badgeShape,
                    color = colors.primaryContainer.copy(alpha = 0.94f),
                    modifier = Modifier.size(46.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = colors.onPrimaryContainer,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                Text(
                    text = stringResource(R.string.universal_search_widget_label),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Medium,
                    color = colors.onSurfaceVariant.copy(alpha = 0.72f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    if (gameHubEnabled) {
                        Icon(
                            imageVector = Icons.Rounded.SportsEsports,
                            contentDescription = null,
                            tint = colors.onSurfaceVariant.copy(alpha = 0.56f),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.Apps,
                        contentDescription = null,
                        tint = colors.onSurfaceVariant.copy(alpha = 0.48f),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}
