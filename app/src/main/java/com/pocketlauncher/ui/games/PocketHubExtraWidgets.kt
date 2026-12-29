package com.pocketlauncher.ui.games

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SportsEsports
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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

    Column(
        verticalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxSize()
            .combinedClickable(onClick = onOpenActivityLog, onLongClick = onLongClick)
            .padding(horizontal = 14.dp, vertical = if (compact) 10.dp else 12.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Surface(
                    shape = CircleShape,
                    color = colors.primaryContainer,
                    modifier = Modifier.size(if (compact) 28.dp else 32.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.BarChart,
                            contentDescription = null,
                            tint = colors.onPrimaryContainer,
                            modifier = Modifier.size(if (compact) 16.dp else 18.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.activity_log_title),
                        style = MaterialTheme.typography.labelLarge,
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
                        color = colors.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (!compact) {
                Text(
                    text = GameLibraryUtils.formatPlayTime(weekSummary.totalSeconds),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = colors.primary
                )
            }
        }

        if (!compact) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.Bottom,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(top = 8.dp, bottom = 4.dp)
            ) {
                weekSummary.buckets.forEach { b ->
                    val frac = if (b.seconds <= 0L) 0.12f else (b.seconds.toFloat() / maxBucket.toFloat()).coerceIn(0.2f, 1f)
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
                                    .fillMaxWidth(0.65f)
                                    .fillMaxHeight(frac)
                                    .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp, bottomStart = 2.dp, bottomEnd = 2.dp))
                                    .background(
                                        when {
                                            b.seconds <= 0L -> colors.surfaceContainerHighest
                                            isToday -> colors.primary
                                            else -> colors.primary.copy(alpha = 0.58f)
                                        }
                                    )
                            )
                        }
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = b.label.take(1),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isToday) colors.primary else colors.onSurfaceVariant,
                            fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal,
                            maxLines = 1
                        )
                    }
                }
            }
            recentGames.firstOrNull()?.let { latest ->
                Text(
                    text = stringResource(R.string.activity_log_widget_recent_fmt, latest.cleanTitle),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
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

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxSize()
            .combinedClickable(
                onClick = {
                    if (picked != null) onLaunchGame(picked) else onOpenSurpriseMe()
                },
                onLongClick = onLongClick
            )
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        if (picked != null) {
            val sys = remember(picked.systemId) { GameSystem.fromId(picked.systemId) }
            val coverUri = picked.coverUri ?: picked.screenshotUri ?: picked.fanartUri
            if (!compact) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(width = 58.dp, height = 76.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(colors.surfaceContainerHighest)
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
                verticalArrangement = Arrangement.spacedBy(3.dp),
                modifier = Modifier.weight(1f)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.clickable(onClick = onOpenSurpriseMe)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Casino,
                        contentDescription = null,
                        tint = colors.tertiary,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = stringResource(R.string.surprise_me_title),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = colors.tertiary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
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
                        color = colors.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Column(
                verticalArrangement = Arrangement.spacedBy(6.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Surface(
                    shape = CircleShape,
                    color = colors.tertiaryContainer,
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
                            .size(32.dp)
                            .clip(CircleShape)
                            .clickable { onLaunchGame(picked) }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = stringResource(R.string.game_hub_play),
                                tint = colors.onPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        } else {
            Icon(
                imageVector = Icons.Rounded.Casino,
                contentDescription = null,
                tint = colors.tertiary,
                modifier = Modifier.size(26.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.surprise_me_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = stringResource(R.string.surprise_me_widget_empty),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun SearchBarWidgetContent(
    gameHubEnabled: Boolean,
    onOpenUniversalSearch: () -> Unit,
    onLongClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxSize()
            .combinedClickable(onClick = onOpenUniversalSearch, onLongClick = onLongClick)
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.Search,
            contentDescription = null,
            tint = colors.primary,
            modifier = Modifier.size(20.dp)
        )
        Text(
            text = stringResource(
                if (gameHubEnabled) R.string.universal_search_placeholder
                else R.string.universal_search_placeholder_apps_only
            ),
            style = MaterialTheme.typography.bodyMedium,
            color = colors.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (gameHubEnabled) {
            Icon(
                imageVector = Icons.Rounded.SportsEsports,
                contentDescription = null,
                tint = colors.primary.copy(alpha = 0.72f),
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
