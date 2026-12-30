package com.pocketlauncher.ui.games

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.LibraryBooks
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.pocketlauncher.R
import com.pocketlauncher.data.games.ActivityBarBucket
import com.pocketlauncher.data.games.ActivityLogRepository
import com.pocketlauncher.data.games.ActivityPeriod
import com.pocketlauncher.data.games.BacklogCounts
import com.pocketlauncher.data.games.BacklogStatus
import com.pocketlauncher.data.games.GameEntry
import com.pocketlauncher.data.games.GameLibraryUtils
import com.pocketlauncher.data.games.GameSystem
import com.pocketlauncher.data.games.PlaySessionRecord
import com.pocketlauncher.data.games.RetroAchievementsService
import com.pocketlauncher.data.games.SoftwareLibrarySort
import com.pocketlauncher.data.games.SoftwareRankingRow
import com.pocketlauncher.input.GamepadAction
import com.pocketlauncher.input.GamepadButton
import com.pocketlauncher.input.GamepadHint
import com.pocketlauncher.ui.components.etchedGlass
import com.pocketlauncher.ui.components.verticalFade
import com.pocketlauncher.ui.theme.LocalAnimationsEnabled
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

private enum class ActivityLogTab(val labelRes: Int, val icon: ImageVector) {
    DAILY(R.string.activity_log_tab_daily, Icons.Rounded.BarChart),
    LIBRARY(R.string.activity_log_tab_library, Icons.AutoMirrored.Rounded.LibraryBooks),
    CALENDAR(R.string.activity_log_tab_calendar, Icons.Rounded.CalendarMonth)
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun ActivityLogScreen(
    games: List<GameEntry>,
    usingGamepad: Boolean,
    bottomInset: Dp = 0.dp,
    isVisible: Boolean = true,
    onLaunchGame: (GameEntry) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme
    val sessions by ActivityLogRepository.sessions.collectAsState()
    val backlogMap by ActivityLogRepository.backlogStatusByGameId.collectAsState()
    val raSummaries by RetroAchievementsService.summariesByGameId.collectAsState()

    LaunchedEffect(Unit) {
        ActivityLogRepository.loadIfNeeded(context)
    }

    var activeTab by remember { mutableStateOf(ActivityLogTab.DAILY) }
    var period by remember { mutableStateOf(ActivityPeriod.WEEK) }
    var anchorDate by remember { mutableStateOf(LocalDate.now()) }
    var librarySort by remember { mutableStateOf(SoftwareLibrarySort.PLAYTIME) }
    var selectedBacklogFilter by remember { mutableStateOf<BacklogStatus?>(null) }
    var libraryFocusOnBacklogPills by remember { mutableStateOf(false) }
    var focusedBacklogPillIndex by remember { mutableIntStateOf(0) }
    val backlogFilterOrder = remember {
        listOf(
            BacklogStatus.BACKLOG,
            BacklogStatus.PLAYING,
            BacklogStatus.COMPLETED,
            BacklogStatus.DROPPED
        )
    }
    var calendarMonth by remember { mutableStateOf(YearMonth.now()) }
    var selectedCalendarDay by remember { mutableIntStateOf(LocalDate.now().dayOfMonth) }
    var focusedIndex by remember { mutableIntStateOf(0) }

    val gamesById = remember(games) { games.associateBy { it.id } }

    val periodSummary = remember(sessions, period, anchorDate) {
        ActivityLogRepository.summarizePeriod(sessions, period, anchorDate)
    }

    val dailyGameEntries = remember(periodSummary, gamesById) {
        periodSummary.secondsByGameId.entries
            .sortedByDescending { it.value }
            .mapNotNull { (id, sec) ->
                val g = gamesById[id] ?: return@mapNotNull null
                Triple(g, sec, periodSummary.sessionsByGameId[id] ?: 1)
            }
    }

    val softwareRankings = remember(games, backlogMap, raSummaries, librarySort, selectedBacklogFilter) {
        ActivityLogRepository.buildSoftwareRankings(
            games = games,
            backlogMap = backlogMap,
            raSummaries = raSummaries,
            sort = librarySort,
            backlogFilter = selectedBacklogFilter
        )
    }

    val backlogCounts = remember(games, backlogMap, raSummaries) {
        ActivityLogRepository.computeBacklogCounts(games, backlogMap, raSummaries)
    }

    val topSystems = remember(games) {
        games.groupBy { it.systemId }
            .mapValues { (_, list) -> list.sumOf { it.playTimeSeconds } }
            .filterValues { it > 0L }
            .entries
            .sortedByDescending { it.value }
            .take(3)
            .mapNotNull { (sysId, sec) -> GameSystem.fromId(sysId)?.let { it to sec } }
    }

    val monthDaySeconds = remember(sessions, calendarMonth) {
        ActivityLogRepository.secondsByDateInMonth(sessions, calendarMonth)
    }
    val safeCalendarDay = selectedCalendarDay.coerceIn(1, calendarMonth.lengthOfMonth())
    if (safeCalendarDay != selectedCalendarDay) selectedCalendarDay = safeCalendarDay

    val selectedDayKey = remember(calendarMonth, safeCalendarDay) {
        calendarMonth.atDay(safeCalendarDay).format(DateTimeFormatter.ISO_LOCAL_DATE)
    }
    val calendarDayGames = remember(sessions, selectedDayKey, gamesById) {
        sessions.filter { it.dateKey == selectedDayKey }
            .groupBy { it.gameId }
            .mapNotNull { (id, list) ->
                val g = gamesById[id] ?: return@mapNotNull null
                Triple(g, list.sumOf { it.durationSeconds }, list.size)
            }
            .sortedByDescending { it.second }
    }

    fun shiftDate(delta: Long) {
        when (activeTab) {
            ActivityLogTab.DAILY -> {
                anchorDate = when (period) {
                    ActivityPeriod.DAY -> anchorDate.plusDays(delta)
                    ActivityPeriod.WEEK -> anchorDate.plusWeeks(delta)
                    ActivityPeriod.MONTH -> anchorDate.plusMonths(delta)
                    ActivityPeriod.YEAR -> anchorDate.plusYears(delta)
                }
                focusedIndex = 0
            }
            ActivityLogTab.CALENDAR -> {
                calendarMonth = calendarMonth.plusMonths(delta)
                selectedCalendarDay = selectedCalendarDay.coerceIn(1, calendarMonth.lengthOfMonth())
            }
            ActivityLogTab.LIBRARY -> {
                val sorts = SoftwareLibrarySort.entries
                val nextIdx = (sorts.indexOf(librarySort) + delta.toInt() + sorts.size) % sorts.size
                librarySort = sorts[nextIdx]
                focusedIndex = 0
            }
        }
    }

    fun cycleBacklog(game: GameEntry) {
        val cur = ActivityLogRepository.resolveEffectiveBacklogStatus(game, backlogMap[game.id], raSummaries[game.id])
        val all = BacklogStatus.entries
        val next = all[(all.indexOf(cur) + 1) % all.size]
        ActivityLogRepository.setBacklogStatus(context, game.id, next)
    }

    val activeListSize = when (activeTab) {
        ActivityLogTab.DAILY -> dailyGameEntries.size
        ActivityLogTab.LIBRARY -> softwareRankings.size
        ActivityLogTab.CALENDAR -> calendarDayGames.size
    }
    val safeFocus = if (activeListSize == 0) 0 else focusedIndex.coerceIn(0, activeListSize - 1)
    if (safeFocus != focusedIndex) focusedIndex = safeFocus

    val hints = remember(activeTab, activeListSize) {
        buildList {
            add(GamepadHint(GamepadAction.PREV_PAGE, R.string.game_hub_settings_tab_hint))
            if (activeTab == ActivityLogTab.DAILY) {
                add(GamepadHint(GamepadAction.CONTEXT_MENU, R.string.activity_log_hint_period, buttonOverride = GamepadButton.Y))
            } else if (activeTab == ActivityLogTab.LIBRARY && activeListSize > 0) {
                add(GamepadHint(GamepadAction.CONTEXT_MENU, R.string.activity_log_hint_backlog_cycle, buttonOverride = GamepadButton.Y))
            }
            if (activeListSize > 0) {
                add(GamepadHint(GamepadAction.ACTIVATE_PRIMARY, R.string.game_hub_play))
            }
            add(GamepadHint(GamepadAction.BACK, R.string.gamepad_hint_close))
        }
    }

    RegisterHubModalGamepad(
        hints = hints,
        dimAndBlurBackdrop = true,
        enabled = isVisible
    ) { action ->
        when (action) {
            GamepadAction.PREV_PAGE -> {
                val tabs = ActivityLogTab.entries
                activeTab = tabs[(tabs.indexOf(activeTab) - 1 + tabs.size) % tabs.size]
                libraryFocusOnBacklogPills = false
                focusedIndex = 0
                true
            }
            GamepadAction.NEXT_PAGE -> {
                val tabs = ActivityLogTab.entries
                activeTab = tabs[(tabs.indexOf(activeTab) + 1) % tabs.size]
                libraryFocusOnBacklogPills = false
                focusedIndex = 0
                true
            }
            GamepadAction.FIRST_PAGE -> {
                shiftDate(-1)
                true
            }
            GamepadAction.LAST_PAGE -> {
                shiftDate(1)
                true
            }
            GamepadAction.DPAD_LEFT -> {
                when {
                    activeTab == ActivityLogTab.LIBRARY && libraryFocusOnBacklogPills -> {
                        focusedBacklogPillIndex = (focusedBacklogPillIndex - 1 + backlogFilterOrder.size) % backlogFilterOrder.size
                    }
                    activeTab == ActivityLogTab.CALENDAR -> {
                        if (selectedCalendarDay > 1) selectedCalendarDay-- else {
                            calendarMonth = calendarMonth.minusMonths(1)
                            selectedCalendarDay = calendarMonth.lengthOfMonth()
                        }
                    }
                    else -> shiftDate(-1)
                }
                true
            }
            GamepadAction.DPAD_RIGHT -> {
                when {
                    activeTab == ActivityLogTab.LIBRARY && libraryFocusOnBacklogPills -> {
                        focusedBacklogPillIndex = (focusedBacklogPillIndex + 1) % backlogFilterOrder.size
                    }
                    activeTab == ActivityLogTab.CALENDAR -> {
                        if (selectedCalendarDay < calendarMonth.lengthOfMonth()) selectedCalendarDay++ else {
                            calendarMonth = calendarMonth.plusMonths(1)
                            selectedCalendarDay = 1
                        }
                    }
                    else -> shiftDate(1)
                }
                true
            }
            GamepadAction.DPAD_UP -> {
                when {
                    activeTab == ActivityLogTab.CALENDAR -> {
                        selectedCalendarDay = (selectedCalendarDay - 7).coerceAtLeast(1)
                    }
                    activeTab == ActivityLogTab.LIBRARY && !libraryFocusOnBacklogPills && (focusedIndex == 0 || softwareRankings.isEmpty()) -> {
                        libraryFocusOnBacklogPills = true
                    }
                    !libraryFocusOnBacklogPills && focusedIndex > 0 -> {
                        focusedIndex--
                    }
                }
                true
            }
            GamepadAction.DPAD_DOWN -> {
                when {
                    activeTab == ActivityLogTab.CALENDAR -> {
                        selectedCalendarDay = (selectedCalendarDay + 7).coerceAtMost(calendarMonth.lengthOfMonth())
                    }
                    activeTab == ActivityLogTab.LIBRARY && libraryFocusOnBacklogPills -> {
                        if (softwareRankings.isNotEmpty()) {
                            libraryFocusOnBacklogPills = false
                            focusedIndex = 0
                        }
                    }
                    focusedIndex < activeListSize - 1 -> {
                        focusedIndex++
                    }
                }
                true
            }
            GamepadAction.CONTEXT_MENU -> {
                when (activeTab) {
                    ActivityLogTab.DAILY -> {
                        val periods = ActivityPeriod.entries
                        period = periods[(periods.indexOf(period) + 1) % periods.size]
                        focusedIndex = 0
                    }
                    ActivityLogTab.LIBRARY -> {
                        if (!libraryFocusOnBacklogPills) {
                            softwareRankings.getOrNull(safeFocus)?.let { cycleBacklog(it.game) }
                        }
                    }
                    ActivityLogTab.CALENDAR -> {
                        calendarMonth = YearMonth.now()
                        selectedCalendarDay = LocalDate.now().dayOfMonth
                    }
                }
                true
            }
            GamepadAction.ACTIVATE_PRIMARY -> {
                if (activeTab == ActivityLogTab.LIBRARY && libraryFocusOnBacklogPills) {
                    val picked = backlogFilterOrder[focusedBacklogPillIndex.coerceIn(0, backlogFilterOrder.lastIndex)]
                    selectedBacklogFilter = if (selectedBacklogFilter == picked) null else picked
                    focusedIndex = 0
                    return@RegisterHubModalGamepad true
                }
                val targetGame = when (activeTab) {
                    ActivityLogTab.DAILY -> dailyGameEntries.getOrNull(safeFocus)?.first
                    ActivityLogTab.LIBRARY -> softwareRankings.getOrNull(safeFocus)?.game
                    ActivityLogTab.CALENDAR -> calendarDayGames.getOrNull(0)?.first
                }
                if (targetGame != null) {
                    onDismiss()
                    onLaunchGame(targetGame)
                }
                true
            }
            GamepadAction.BACK -> {
                if (activeTab == ActivityLogTab.LIBRARY && selectedBacklogFilter != null) {
                    selectedBacklogFilter = null
                    focusedIndex = 0
                    true
                } else {
                    onDismiss()
                    true
                }
            }
            else -> true
        }
    }

    BackHandler(enabled = true) { onDismiss() }

    val sheetTint = com.pocketlauncher.ui.components.drawerSurfaceColor(0.14f)
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .zIndex(52f)
            .background(Color.Transparent)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            )
            .padding(start = 12.dp, end = 12.dp, top = 10.dp, bottom = 10.dp + bottomInset)
    ) {
        Surface(
            shape = RoundedCornerShape(32.dp),
            color = sheetTint,
            contentColor = colors.onSurface,
            tonalElevation = 0.dp,
            shadowElevation = 6.dp,
            border = BorderStroke(1.dp, colors.onSurface.copy(alpha = 0.14f)),
            modifier = Modifier
                .widthIn(max = 860.dp)
                .fillMaxWidth(0.96f)
                .fillMaxHeight(0.94f)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .then(etchedGlass())
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Surface(
                        shape = CircleShape,
                        color = colors.primaryContainer,
                        modifier = Modifier.size(38.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.BarChart,
                                contentDescription = null,
                                tint = colors.onPrimaryContainer,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.activity_log_title),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val totalAllSec = remember(games) { games.sumOf { it.playTimeSeconds } }
                        Text(
                            text = stringResource(
                                R.string.activity_log_subtitle_total,
                                GameLibraryUtils.formatPlayTime(totalAllSec),
                                games.count { it.playTimeSeconds > 0L || it.playCount > 0 }
                            ),
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.action_close),
                            tint = colors.onSurfaceVariant
                        )
                    }
                }

                // Segmented tabs (3DS style: Daily Records / Software Library / Calendar)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    ActivityLogTab.entries.forEach { tab ->
                        val selected = tab == activeTab
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = if (selected) colors.primaryContainer else colors.surfaceContainerHighest.copy(alpha = 0.7f),
                            contentColor = if (selected) colors.onPrimaryContainer else colors.onSurfaceVariant,
                            border = if (selected) BorderStroke(1.25.dp, colors.primary.copy(alpha = 0.5f)) else null,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(18.dp))
                                .clickable {
                                    activeTab = tab
                                    focusedIndex = 0
                                }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp)
                            ) {
                                Icon(
                                    imageVector = tab.icon,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = stringResource(tab.labelRes),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                // Tab body
                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    when (activeTab) {
                        ActivityLogTab.DAILY -> DailyRecordsTab(
                            period = period,
                            summaryTitle = periodSummary.title,
                            totalSeconds = periodSummary.totalSeconds,
                            sessionCount = periodSummary.sessionCount,
                            buckets = periodSummary.buckets,
                            entries = dailyGameEntries,
                            focusedIndex = safeFocus,
                            usingGamepad = usingGamepad,
                            onSelectPeriod = { period = it; focusedIndex = 0 },
                            onShiftDate = ::shiftDate,
                            onSelectEntry = { idx, game ->
                                focusedIndex = idx
                                onDismiss()
                                onLaunchGame(game)
                            }
                        )

                        ActivityLogTab.LIBRARY -> SoftwareLibraryTab(
                            sort = librarySort,
                            backlogCounts = backlogCounts,
                            selectedBacklogFilter = selectedBacklogFilter,
                            topSystems = topSystems,
                            rankings = softwareRankings,
                            focusedIndex = safeFocus,
                            focusOnBacklogPills = libraryFocusOnBacklogPills,
                            focusedBacklogPillIndex = focusedBacklogPillIndex,
                            usingGamepad = usingGamepad,
                            onSelectBacklogFilter = { status ->
                                selectedBacklogFilter = if (selectedBacklogFilter == status) null else status
                                focusedIndex = 0
                            },
                            onClearBacklogFilter = {
                                selectedBacklogFilter = null
                                focusedIndex = 0
                            },
                            onSelectSort = { librarySort = it; focusedIndex = 0 },
                            onLaunchGame = { idx, game ->
                                libraryFocusOnBacklogPills = false
                                focusedIndex = idx
                                onDismiss()
                                onLaunchGame(game)
                            },
                            onCycleBacklog = { idx, game ->
                                libraryFocusOnBacklogPills = false
                                focusedIndex = idx
                                cycleBacklog(game)
                            }
                        )

                        ActivityLogTab.CALENDAR -> CalendarTab(
                            yearMonth = calendarMonth,
                            daySeconds = monthDaySeconds,
                            selectedDay = safeCalendarDay,
                            dayGames = calendarDayGames,
                            onShiftMonth = { delta ->
                                calendarMonth = calendarMonth.plusMonths(delta)
                                selectedCalendarDay = selectedCalendarDay.coerceIn(1, calendarMonth.lengthOfMonth())
                            },
                            onSelectDay = { selectedCalendarDay = it },
                            onLaunchGame = { game ->
                                onDismiss()
                                onLaunchGame(game)
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DailyRecordsTab(
    period: ActivityPeriod,
    summaryTitle: String,
    totalSeconds: Long,
    sessionCount: Int,
    buckets: List<ActivityBarBucket>,
    entries: List<Triple<GameEntry, Long, Int>>,
    focusedIndex: Int,
    usingGamepad: Boolean,
    onSelectPeriod: (ActivityPeriod) -> Unit,
    onShiftDate: (Long) -> Unit,
    onSelectEntry: (Int, GameEntry) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val listState = rememberLazyListState()
    LaunchedEffect(focusedIndex, entries.size) {
        if (entries.isNotEmpty() && focusedIndex in entries.indices) {
            listState.animateScrollToItem((focusedIndex + 1).coerceAtLeast(0))
        }
    }

    LazyColumn(
        state = listState,
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(bottom = 8.dp),
        modifier = Modifier
            .fillMaxSize()
            .verticalFade(listState)
    ) {
        item(key = "daily_chart_card") {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = colors.surfaceContainerLow,
                border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(14.dp)
                ) {
                    // Period selector + Date stepper
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            val periodLabels = listOf(
                                ActivityPeriod.DAY to R.string.activity_log_period_day,
                                ActivityPeriod.WEEK to R.string.activity_log_period_week,
                                ActivityPeriod.MONTH to R.string.activity_log_period_month,
                                ActivityPeriod.YEAR to R.string.activity_log_period_year
                            )
                            periodLabels.forEach { (p, res) ->
                                val active = p == period
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (active) colors.secondaryContainer else colors.surfaceContainerHighest.copy(alpha = 0.55f),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { onSelectPeriod(p) }
                                ) {
                                    Text(
                                        text = stringResource(res),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                        color = if (active) colors.onSecondaryContainer else colors.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { onShiftDate(-1) }, modifier = Modifier.size(30.dp)) {
                                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = null, modifier = Modifier.size(20.dp))
                            }
                            Text(
                                text = summaryTitle,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.onSurface
                            )
                            IconButton(onClick = { onShiftDate(1) }, modifier = Modifier.size(30.dp)) {
                                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, modifier = Modifier.size(20.dp))
                            }
                        }
                    }

                    // Total headline
                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = GameLibraryUtils.formatPlayTime(totalSeconds),
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = colors.primary
                        )
                        Text(
                            text = stringResource(R.string.activity_log_sessions_count, sessionCount),
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 4.dp)
                        )
                    }

                    // Expressive bar chart
                    ActivityBarChart(buckets = buckets, modifier = Modifier.fillMaxWidth().height(116.dp))
                }
            }
        }

        if (entries.isEmpty()) {
            item(key = "daily_empty") {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 28.dp)
                ) {
                    Text(
                        text = stringResource(R.string.activity_log_empty_period),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant
                    )
                }
            }
        } else {
            itemsIndexed(entries, key = { _, (g, _, _) -> g.id }) { idx, (game, sec, count) ->
                val selected = usingGamepad && idx == focusedIndex
                ActivityGameRow(
                    game = game,
                    rankLabel = null,
                    primaryStat = GameLibraryUtils.formatPlayTime(sec),
                    secondaryStat = stringResource(R.string.activity_log_sessions_count, count),
                    backlogStatus = null,
                    isFocused = selected,
                    onClick = { onSelectEntry(idx, game) },
                    onBacklogClick = null
                )
            }
        }
    }
}

@Composable
private fun ActivityBarChart(
    buckets: List<ActivityBarBucket>,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val animationsEnabled = LocalAnimationsEnabled.current
    val maxSec = remember(buckets) { (buckets.maxOfOrNull { it.seconds } ?: 0L).coerceAtLeast(1L) }

    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.Bottom,
        modifier = modifier
    ) {
        buckets.forEach { bucket ->
            val targetFrac = if (bucket.seconds <= 0L) 0.04f else (bucket.seconds.toFloat() / maxSec.toFloat()).coerceIn(0.10f, 1f)
            val animFrac by animateFloatAsState(
                targetValue = targetFrac,
                animationSpec = if (animationsEnabled) spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow) else snap(),
                label = "barHeight_${bucket.label}"
            )
            val isPeak = bucket.seconds > 0L && bucket.seconds == maxSec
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
                            .fillMaxWidth(0.68f)
                            .fillMaxHeight(animFrac)
                            .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp, bottomStart = 3.dp, bottomEnd = 3.dp))
                            .background(
                                when {
                                    bucket.seconds <= 0L -> colors.surfaceContainerHighest.copy(alpha = 0.65f)
                                    isPeak -> colors.primary
                                    else -> colors.primary.copy(alpha = 0.62f)
                                }
                            )
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = bucket.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isPeak) colors.primary else colors.onSurfaceVariant,
                    fontWeight = if (isPeak) FontWeight.Bold else FontWeight.Normal,
                    maxLines = 1,
                    overflow = TextOverflow.Clip
                )
            }
        }
    }
}

@Composable
private fun SoftwareLibraryTab(
    sort: SoftwareLibrarySort,
    backlogCounts: BacklogCounts,
    selectedBacklogFilter: BacklogStatus?,
    topSystems: List<Pair<GameSystem, Long>>,
    rankings: List<SoftwareRankingRow>,
    focusedIndex: Int,
    focusOnBacklogPills: Boolean,
    focusedBacklogPillIndex: Int,
    usingGamepad: Boolean,
    onSelectBacklogFilter: (BacklogStatus) -> Unit,
    onClearBacklogFilter: () -> Unit,
    onSelectSort: (SoftwareLibrarySort) -> Unit,
    onLaunchGame: (Int, GameEntry) -> Unit,
    onCycleBacklog: (Int, GameEntry) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val listState = rememberLazyListState()
    LaunchedEffect(focusedIndex, focusOnBacklogPills, usingGamepad) {
        if (!usingGamepad) return@LaunchedEffect
        if (focusOnBacklogPills) {
            listState.animateScrollToItem(0)
        } else if (focusedIndex > 0 && focusedIndex in rankings.indices) {
            val targetItem = focusedIndex + 2
            val visibleIndices = listState.layoutInfo.visibleItemsInfo.map { it.index }
            if (targetItem !in visibleIndices) {
                listState.animateScrollToItem(targetItem)
            }
        }
    }

    LazyColumn(
        state = listState,
        verticalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(bottom = 8.dp),
        modifier = Modifier
            .fillMaxSize()
            .verticalFade(listState)
    ) {
        item(key = "backlog_card") {
            BacklogSummaryCard(
                counts = backlogCounts,
                selectedFilter = selectedBacklogFilter,
                focusedPillIndex = if (usingGamepad && focusOnBacklogPills) focusedBacklogPillIndex else -1,
                topSystems = topSystems,
                onSelectFilter = onSelectBacklogFilter,
                onClearFilter = onClearBacklogFilter
            )
        }

        item(key = "sort_chips") {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                val sorts = listOf(
                    SoftwareLibrarySort.PLAYTIME to R.string.activity_log_sort_playtime,
                    SoftwareLibrarySort.TIMES_PLAYED to R.string.activity_log_sort_times,
                    SoftwareLibrarySort.AVG_SESSION to R.string.activity_log_sort_avg,
                    SoftwareLibrarySort.LAST_PLAYED to R.string.activity_log_sort_recent
                )
                sorts.forEach { (s, res) ->
                    val active = s == sort
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (active) colors.primaryContainer else colors.surfaceContainerHighest.copy(alpha = 0.65f),
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onSelectSort(s) }
                    ) {
                        Text(
                            text = stringResource(res),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                            color = if (active) colors.onPrimaryContainer else colors.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 7.dp)
                        )
                    }
                }
            }
        }

        if (rankings.isEmpty()) {
            item(key = "rankings_empty") {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 28.dp)
                ) {
                    Text(
                        text = if (selectedBacklogFilter != null) {
                            stringResource(
                                R.string.activity_log_empty_backlog_filter,
                                stringResource(selectedBacklogFilter.labelRes)
                            )
                        } else {
                            stringResource(R.string.activity_log_empty_library)
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant
                    )
                }
            }
        } else {
            itemsIndexed(rankings, key = { _, row -> row.game.id }) { idx, row ->
                val primaryText = when (sort) {
                    SoftwareLibrarySort.PLAYTIME -> GameLibraryUtils.formatPlayTime(row.totalSeconds)
                    SoftwareLibrarySort.TIMES_PLAYED -> stringResource(R.string.activity_log_times_fmt, row.playCount)
                    SoftwareLibrarySort.AVG_SESSION -> GameLibraryUtils.formatPlayTime(row.averageSessionSeconds)
                    SoftwareLibrarySort.LAST_PLAYED -> GameLibraryUtils.formatPlayTime(row.totalSeconds)
                }
                val secondaryText = stringResource(
                    R.string.activity_log_row_meta,
                    row.playCount,
                    GameLibraryUtils.formatPlayTime(row.averageSessionSeconds)
                )
                ActivityGameRow(
                    game = row.game,
                    rankLabel = "#${idx + 1}",
                    primaryStat = primaryText,
                    secondaryStat = secondaryText,
                    backlogStatus = row.backlogStatus,
                    isFocused = usingGamepad && !focusOnBacklogPills && idx == focusedIndex,
                    onClick = { onLaunchGame(idx, row.game) },
                    onBacklogClick = { onCycleBacklog(idx, row.game) }
                )
            }
        }
    }
}

@Composable
private fun BacklogSummaryCard(
    counts: BacklogCounts,
    selectedFilter: BacklogStatus?,
    focusedPillIndex: Int,
    topSystems: List<Pair<GameSystem, Long>>,
    onSelectFilter: (BacklogStatus) -> Unit,
    onClearFilter: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = colors.surfaceContainerLow,
        border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = stringResource(R.string.activity_log_backlog_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                if (selectedFilter != null) {
                    val clearShape = RoundedCornerShape(10.dp)
                    Surface(
                        shape = clearShape,
                        color = colors.secondaryContainer,
                        contentColor = colors.onSecondaryContainer,
                        modifier = Modifier
                            .clip(clearShape)
                            .clickable(onClick = onClearFilter)
                    ) {
                        Text(
                            text = stringResource(R.string.activity_log_backlog_filter_clear),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }
                } else {
                    Text(
                        text = stringResource(R.string.activity_log_backlog_tap_hint),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onSurfaceVariant
                    )
                }
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                val pills = listOf(
                    Triple(BacklogStatus.BACKLOG, counts.backlog, colors.surfaceContainerHighest to colors.onSurface),
                    Triple(BacklogStatus.PLAYING, counts.playing, colors.primaryContainer to colors.onPrimaryContainer),
                    Triple(BacklogStatus.COMPLETED, counts.completed, colors.tertiaryContainer to colors.onTertiaryContainer),
                    Triple(BacklogStatus.DROPPED, counts.dropped, colors.errorContainer.copy(alpha = 0.7f) to colors.onErrorContainer)
                )
                pills.forEachIndexed { idx, (status, count, pair) ->
                    val isSelected = selectedFilter == status
                    val isDimmed = selectedFilter != null && !isSelected
                    BacklogPillStat(
                        label = stringResource(status.labelRes),
                        count = count,
                        bg = if (isDimmed) pair.first.copy(alpha = 0.45f) else pair.first,
                        fg = if (isDimmed) pair.second.copy(alpha = 0.6f) else pair.second,
                        selected = isSelected,
                        focused = focusedPillIndex == idx,
                        onClick = { onSelectFilter(status) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            if (topSystems.isNotEmpty()) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = stringResource(R.string.activity_log_top_systems),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onSurfaceVariant
                    )
                    topSystems.forEach { (sys, sec) ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = colors.surfaceContainerHighest.copy(alpha = 0.75f)
                        ) {
                            Text(
                                text = "${sys.shortCode} · ${GameLibraryUtils.formatPlayTime(sec)}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BacklogPillStat(
    label: String,
    count: Int,
    bg: Color,
    fg: Color,
    selected: Boolean = false,
    focused: Boolean = false,
    onClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(16.dp)
    Surface(
        shape = shape,
        color = bg,
        contentColor = fg,
        border = when {
            focused -> BorderStroke(2.dp, colors.primary)
            selected -> BorderStroke(1.75.dp, fg.copy(alpha = 0.8f))
            else -> null
        },
        modifier = modifier
            .clip(shape)
            .clickable(onClick = onClick)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp)
        ) {
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun CalendarTab(
    yearMonth: YearMonth,
    daySeconds: Map<Int, Long>,
    selectedDay: Int,
    dayGames: List<Triple<GameEntry, Long, Int>>,
    onShiftMonth: (Long) -> Unit,
    onSelectDay: (Int) -> Unit,
    onLaunchGame: (GameEntry) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val maxDaySec = remember(daySeconds) { (daySeconds.values.maxOrNull() ?: 0L).coerceAtLeast(1L) }
    val firstDayOfWeekOffset = remember(yearMonth) {
        (yearMonth.atDay(1).dayOfWeek.value - DayOfWeek.MONDAY.value + 7) % 7
    }
    val daysInMonth = yearMonth.lengthOfMonth()
    val monthTitle = remember(yearMonth) {
        val m = yearMonth.month.getDisplayName(TextStyle.FULL, Locale.getDefault())
            .replaceFirstChar { it.uppercase() }
        "$m ${yearMonth.year}"
    }
    val listState = rememberLazyListState()

    LazyColumn(
        state = listState,
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(bottom = 8.dp),
        modifier = Modifier
            .fillMaxSize()
            .verticalFade(listState)
    ) {
        item(key = "calendar_grid_card") {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = colors.surfaceContainerLow,
                border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(14.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        IconButton(onClick = { onShiftMonth(-1) }, modifier = Modifier.size(32.dp)) {
                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = null)
                        }
                        Text(
                            text = monthTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        IconButton(onClick = { onShiftMonth(1) }, modifier = Modifier.size(32.dp)) {
                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null)
                        }
                    }

                    // Weekday headers Mon..Sun
                    Row(modifier = Modifier.fillMaxWidth()) {
                        DayOfWeek.entries.forEach { dow ->
                            Text(
                                text = dow.getDisplayName(TextStyle.NARROW, Locale.getDefault()),
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    // Weeks rows
                    val totalCells = firstDayOfWeekOffset + daysInMonth
                    val rows = (totalCells + 6) / 7
                    for (r in 0 until rows) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            for (c in 0 until 7) {
                                val cell = r * 7 + c
                                val day = cell - firstDayOfWeekOffset + 1
                                if (day !in 1..daysInMonth) {
                                    Spacer(Modifier.weight(1f))
                                } else {
                                    val sec = daySeconds[day] ?: 0L
                                    val intensity = if (sec <= 0L) 0f else (sec.toFloat() / maxDaySec.toFloat()).coerceIn(0.25f, 1f)
                                    val isSel = day == selectedDay
                                    val cellBg = when {
                                        sec <= 0L -> colors.surfaceContainerHighest.copy(alpha = 0.42f)
                                        intensity >= 0.72f -> colors.primary
                                        else -> colors.primary.copy(alpha = 0.22f + 0.50f * intensity)
                                    }
                                    val cellFg = if (sec > 0L && intensity >= 0.72f) colors.onPrimary else colors.onSurface
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(34.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(cellBg)
                                            .then(
                                                if (isSel) Modifier.border(2.dp, colors.tertiary, RoundedCornerShape(10.dp))
                                                else Modifier
                                            )
                                            .clickable { onSelectDay(day) }
                                    ) {
                                        Text(
                                            text = day.toString(),
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = if (isSel || sec > 0L) FontWeight.Bold else FontWeight.Normal,
                                            color = cellFg
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        item(key = "calendar_day_header") {
            val totalDaySec = dayGames.sumOf { it.second }
            val dayDate = yearMonth.atDay(selectedDay)
            Text(
                text = stringResource(
                    R.string.activity_log_calendar_day_header,
                    dayDate.format(DateTimeFormatter.ISO_LOCAL_DATE),
                    GameLibraryUtils.formatPlayTime(totalDaySec)
                ),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = colors.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
        }

        if (dayGames.isEmpty()) {
            item(key = "calendar_day_empty") {
                Text(
                    text = stringResource(R.string.activity_log_calendar_no_play),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 10.dp)
                )
            }
        } else {
            itemsIndexed(dayGames, key = { _, (g, _, _) -> g.id }) { _, (game, sec, count) ->
                ActivityGameRow(
                    game = game,
                    rankLabel = null,
                    primaryStat = GameLibraryUtils.formatPlayTime(sec),
                    secondaryStat = stringResource(R.string.activity_log_sessions_count, count),
                    backlogStatus = null,
                    isFocused = false,
                    onClick = { onLaunchGame(game) },
                    onBacklogClick = null
                )
            }
        }
    }
}

@Composable
private fun ActivityGameRow(
    game: GameEntry,
    rankLabel: String?,
    primaryStat: String,
    secondaryStat: String,
    backlogStatus: BacklogStatus?,
    isFocused: Boolean,
    onClick: () -> Unit,
    onBacklogClick: (() -> Unit)?
) {
    val colors = MaterialTheme.colorScheme
    val system = remember(game.systemId) { GameSystem.fromId(game.systemId) }
    val shape = RoundedCornerShape(18.dp)
    val coverUri = game.coverUri ?: game.screenshotUri ?: game.fanartUri

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (isFocused) colors.secondaryContainer else colors.surfaceContainerLow)
            .then(if (isFocused) Modifier.border(1.5.dp, colors.primary, shape) else Modifier)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp)
    ) {
        if (rankLabel != null) {
            Text(
                text = rankLabel,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = colors.primary,
                modifier = Modifier.width(30.dp),
                textAlign = TextAlign.Center
            )
        }
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(width = 40.dp, height = 50.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(colors.surfaceContainerHighest)
        ) {
            if (!coverUri.isNullOrBlank()) {
                RemoteOrLocalImage(
                    uriString = coverUri,
                    contentDescription = game.cleanTitle,
                    maxDimension = 150,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Icon(
                    imageVector = Icons.Rounded.SportsEsports,
                    contentDescription = null,
                    tint = colors.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = game.cleanTitle,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = listOfNotNull(system?.shortCode, secondaryStat).joinToString(" · "),
                style = MaterialTheme.typography.labelSmall,
                color = colors.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        if (backlogStatus != null && onBacklogClick != null) {
            val pillBg = when (backlogStatus) {
                BacklogStatus.PLAYING -> colors.primaryContainer
                BacklogStatus.COMPLETED -> colors.tertiaryContainer
                BacklogStatus.DROPPED -> colors.errorContainer.copy(alpha = 0.75f)
                BacklogStatus.BACKLOG -> colors.secondaryContainer
                BacklogStatus.NONE -> colors.surfaceContainerHighest
            }
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = pillBg,
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onBacklogClick)
            ) {
                Text(
                    text = stringResource(backlogStatus.labelRes),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }

        Text(
            text = primaryStat,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = colors.primary
        )
    }
}
