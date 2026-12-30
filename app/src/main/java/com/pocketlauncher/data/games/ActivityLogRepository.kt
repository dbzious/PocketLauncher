package com.pocketlauncher.data.games

import android.content.Context
import androidx.annotation.StringRes
import com.pocketlauncher.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.Locale
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters

enum class BacklogStatus(@StringRes val labelRes: Int) {
    NONE(R.string.backlog_status_none),
    BACKLOG(R.string.backlog_status_backlog),
    PLAYING(R.string.backlog_status_playing),
    COMPLETED(R.string.backlog_status_completed),
    DROPPED(R.string.backlog_status_dropped);

    companion object {
        fun fromName(raw: String?): BacklogStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: NONE
    }
}

enum class ActivityPeriod { DAY, WEEK, MONTH, YEAR }

enum class SoftwareLibrarySort { PLAYTIME, TIMES_PLAYED, AVG_SESSION, LAST_PLAYED }

data class PlaySessionRecord(
    val dateKey: String, // yyyy-MM-dd
    val gameId: String,
    val systemId: String,
    val durationSeconds: Long,
    val timestampMs: Long
)

data class ActivityBarBucket(
    val label: String,
    val seconds: Long,
    val dateKey: String? = null
)

data class ActivityPeriodSummary(
    val title: String,
    val totalSeconds: Long,
    val sessionCount: Int,
    val buckets: List<ActivityBarBucket>,
    val secondsByGameId: Map<String, Long>,
    val sessionsByGameId: Map<String, Int>
)

data class SoftwareRankingRow(
    val game: GameEntry,
    val totalSeconds: Long,
    val playCount: Int,
    val averageSessionSeconds: Long,
    val lastPlayedMs: Long,
    val backlogStatus: BacklogStatus
)

data class BacklogCounts(
    val backlog: Int = 0,
    val playing: Int = 0,
    val completed: Int = 0,
    val dropped: Int = 0
) {
    val totalTracked: Int get() = backlog + playing + completed + dropped
}

object ActivityLogRepository {
    private const val LOG_FILE_NAME = "game_hub_activity_log.json"
    private const val MAX_STORED_SESSIONS = 4000
    private val DATE_FMT: DateTimeFormatter = DateTimeFormatter.ISO_LOCAL_DATE

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO.limitedParallelism(1))

    private val _sessions = MutableStateFlow<List<PlaySessionRecord>>(emptyList())
    val sessions: StateFlow<List<PlaySessionRecord>> = _sessions.asStateFlow()

    private val _backlogStatusByGameId = MutableStateFlow<Map<String, BacklogStatus>>(emptyMap())
    val backlogStatusByGameId: StateFlow<Map<String, BacklogStatus>> = _backlogStatusByGameId.asStateFlow()

    private val _firstSeenMsByGameId = MutableStateFlow<Map<String, Long>>(emptyMap())
    val firstSeenMsByGameId: StateFlow<Map<String, Long>> = _firstSeenMsByGameId.asStateFlow()

    @Volatile
    private var loaded = false

    fun loadIfNeeded(context: Context) {
        if (loaded) return
        val appContext = context.applicationContext
        val file = File(appContext.noBackupFilesDir, LOG_FILE_NAME)
        loaded = true
        if (!file.isFile) return
        runCatching {
            val root = JSONObject(file.readText())
            applyJsonPayload(root)
        }
    }

    fun recordSession(
        context: Context,
        gameId: String,
        systemId: String,
        durationSeconds: Long,
        endedAtMs: Long = System.currentTimeMillis()
    ) {
        if (durationSeconds <= 0L) return
        loadIfNeeded(context)
        val dateKey = epochMsToDateKey(endedAtMs)
        val entry = PlaySessionRecord(
            dateKey = dateKey,
            gameId = gameId,
            systemId = systemId,
            durationSeconds = durationSeconds,
            timestampMs = endedAtMs
        )
        val next = (_sessions.value + entry).takeLast(MAX_STORED_SESSIONS)
        _sessions.value = next
        // If the game was sitting in BACKLOG or NONE and user played >= 60s, gently promote to PLAYING
        val currentStatus = _backlogStatusByGameId.value[gameId]
        if (durationSeconds >= 60L && (currentStatus == null || currentStatus == BacklogStatus.NONE || currentStatus == BacklogStatus.BACKLOG)) {
            _backlogStatusByGameId.value = _backlogStatusByGameId.value + (gameId to BacklogStatus.PLAYING)
        }
        persistAsync(context.applicationContext)
    }

    fun setBacklogStatus(context: Context, gameId: String, status: BacklogStatus) {
        loadIfNeeded(context)
        val next = _backlogStatusByGameId.value.toMutableMap()
        if (status == BacklogStatus.NONE) next.remove(gameId) else next[gameId] = status
        _backlogStatusByGameId.value = next
        // Keep manualBeaten aligned when explicitly marking Completed vs non-Completed
        val liveGame = GameLibraryRepository.state.value.games.firstOrNull { it.id == gameId }
        if (liveGame != null) {
            val desiredBeaten = when (status) {
                BacklogStatus.COMPLETED -> true
                BacklogStatus.BACKLOG, BacklogStatus.PLAYING, BacklogStatus.DROPPED -> false
                BacklogStatus.NONE -> null
            }
            if (liveGame.manualBeaten != desiredBeaten) {
                GameLibraryRepository.persistGameMetadataEdit(context, liveGame.copy(manualBeaten = desiredBeaten))
            }
        }
        persistAsync(context.applicationContext)
    }

    fun recordDiscoveredGames(context: Context, gameIds: Collection<String>, nowMs: Long = System.currentTimeMillis()) {
        loadIfNeeded(context)
        val current = _firstSeenMsByGameId.value
        val additions = mutableMapOf<String, Long>()
        gameIds.forEach { id ->
            if (id !in current) additions[id] = nowMs
        }
        if (additions.isNotEmpty()) {
            _firstSeenMsByGameId.value = current + additions
            persistAsync(context.applicationContext)
        }
    }

    fun clearAll(context: Context) {
        _sessions.value = emptyList()
        _backlogStatusByGameId.value = emptyMap()
        _firstSeenMsByGameId.value = emptyMap()
        runCatching { File(context.applicationContext.noBackupFilesDir, LOG_FILE_NAME).delete() }
    }

    fun exportBackupJson(context: Context): JSONObject {
        loadIfNeeded(context)
        return serializeToJson(_sessions.value, _backlogStatusByGameId.value, _firstSeenMsByGameId.value)
    }

    fun importBackupJson(context: Context, payload: JSONObject?) {
        if (payload == null) return
        loaded = true
        applyJsonPayload(payload)
        persistAsync(context.applicationContext)
    }

    internal fun serializeToJson(
        sessions: List<PlaySessionRecord>,
        backlog: Map<String, BacklogStatus>,
        firstSeen: Map<String, Long>
    ): JSONObject = JSONObject().apply {
        val sArr = JSONArray()
        sessions.forEach { s ->
            sArr.put(JSONObject().apply {
                put("d", s.dateKey)
                put("g", s.gameId)
                put("s", s.systemId)
                put("sec", s.durationSeconds)
                put("ts", s.timestampMs)
            })
        }
        put("sessions", sArr)
        val bObj = JSONObject()
        backlog.forEach { (k, v) -> if (v != BacklogStatus.NONE) bObj.put(k, v.name) }
        put("backlog", bObj)
        val fObj = JSONObject()
        firstSeen.forEach { (k, v) -> fObj.put(k, v) }
        put("firstSeen", fObj)
    }

    private fun applyJsonPayload(root: JSONObject) {
        root.optJSONArray("sessions")?.let { arr ->
            val parsed = buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val d = o.optString("d").takeIf { it.length == 10 } ?: continue
                    val g = o.optString("g").takeIf { it.isNotBlank() } ?: continue
                    val s = o.optString("s").takeIf { it.isNotBlank() } ?: continue
                    val sec = o.optLong("sec", 0L)
                    if (sec <= 0L) continue
                    add(PlaySessionRecord(d, g, s, sec, o.optLong("ts", 0L)))
                }
            }
            _sessions.value = parsed.takeLast(MAX_STORED_SESSIONS)
        }
        root.optJSONObject("backlog")?.let { bObj ->
            val map = mutableMapOf<String, BacklogStatus>()
            val keys = bObj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                val st = BacklogStatus.fromName(bObj.optString(k))
                if (st != BacklogStatus.NONE) map[k] = st
            }
            _backlogStatusByGameId.value = map
        }
        root.optJSONObject("firstSeen")?.let { fObj ->
            val map = mutableMapOf<String, Long>()
            val keys = fObj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                val ts = fObj.optLong(k, 0L)
                if (ts > 0L) map[k] = ts
            }
            _firstSeenMsByGameId.value = map
        }
    }

    private fun persistAsync(appContext: Context) {
        val snapSessions = _sessions.value
        val snapBacklog = _backlogStatusByGameId.value
        val snapFirstSeen = _firstSeenMsByGameId.value
        ioScope.launch {
            runCatching {
                val target = File(appContext.noBackupFilesDir, LOG_FILE_NAME)
                val tmp = File(target.parentFile, "${target.name}.tmp")
                tmp.writeText(serializeToJson(snapSessions, snapBacklog, snapFirstSeen).toString())
                if (!tmp.renameTo(target)) {
                    target.writeText(tmp.readText())
                    tmp.delete()
                }
            }
        }
    }

    fun epochMsToDateKey(epochMs: Long, zoneId: ZoneId = ZoneId.systemDefault()): String =
        Instant.ofEpochMilli(epochMs).atZone(zoneId).toLocalDate().format(DATE_FMT)

    fun resolveEffectiveBacklogStatus(
        game: GameEntry,
        explicitStatus: BacklogStatus?,
        raSummary: RetroAchievementsSummary?
    ): BacklogStatus {
        if (explicitStatus != null && explicitStatus != BacklogStatus.NONE) return explicitStatus
        if (game.isBeaten(raSummary)) return BacklogStatus.COMPLETED
        return BacklogStatus.NONE
    }

    fun computeBacklogCounts(
        games: List<GameEntry>,
        backlogMap: Map<String, BacklogStatus>,
        raSummaries: Map<String, RetroAchievementsSummary>
    ): BacklogCounts {
        var backlog = 0
        var playing = 0
        var completed = 0
        var dropped = 0
        for (g in games) {
            when (resolveEffectiveBacklogStatus(g, backlogMap[g.id], raSummaries[g.id])) {
                BacklogStatus.BACKLOG -> backlog++
                BacklogStatus.PLAYING -> playing++
                BacklogStatus.COMPLETED -> completed++
                BacklogStatus.DROPPED -> dropped++
                BacklogStatus.NONE -> Unit
            }
        }
        return BacklogCounts(backlog, playing, completed, dropped)
    }

    fun summarizePeriod(
        sessions: List<PlaySessionRecord>,
        period: ActivityPeriod,
        anchorDate: LocalDate
    ): ActivityPeriodSummary {
        val byGame = mutableMapOf<String, Long>()
        val countByGame = mutableMapOf<String, Int>()
        var totalSec = 0L
        var sessionCount = 0

        fun accept(record: PlaySessionRecord) {
            totalSec += record.durationSeconds
            sessionCount++
            byGame[record.gameId] = (byGame[record.gameId] ?: 0L) + record.durationSeconds
            countByGame[record.gameId] = (countByGame[record.gameId] ?: 0) + 1
        }

        val buckets: List<ActivityBarBucket>
        val title: String

        when (period) {
            ActivityPeriod.DAY -> {
                val targetKey = anchorDate.format(DATE_FMT)
                title = targetKey
                val hourly = LongArray(6) // 6 blocks of 4h (00-04, 04-08, ..., 20-24)
                val zone = ZoneId.systemDefault()
                sessions.filter { it.dateKey == targetKey }.forEach { s ->
                    accept(s)
                    val hour = if (s.timestampMs > 0L) {
                        Instant.ofEpochMilli(s.timestampMs).atZone(zone).hour
                    } else 12
                    hourly[(hour / 4).coerceIn(0, 5)] += s.durationSeconds
                }
                val labels = listOf("0h", "4h", "8h", "12h", "16h", "20h")
                buckets = labels.mapIndexed { idx, lbl -> ActivityBarBucket(lbl, hourly[idx], targetKey) }
            }
            ActivityPeriod.WEEK -> {
                val monday = anchorDate.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
                val sunday = monday.plusDays(6)
                title = "${monday.dayOfMonth}/${monday.monthValue} – ${sunday.dayOfMonth}/${sunday.monthValue}"
                val days = (0..6).map { monday.plusDays(it.toLong()) }
                val dayKeys = days.map { it.format(DATE_FMT) }.toSet()
                val perDay = mutableMapOf<String, Long>()
                sessions.filter { it.dateKey in dayKeys }.forEach { s ->
                    accept(s)
                    perDay[s.dateKey] = (perDay[s.dateKey] ?: 0L) + s.durationSeconds
                }
                buckets = days.map { d ->
                    val k = d.format(DATE_FMT)
                    val shortDay = d.dayOfWeek.name.take(3).lowercase().replaceFirstChar { it.uppercase() }
                    ActivityBarBucket(shortDay, perDay[k] ?: 0L, k)
                }
            }
            ActivityPeriod.MONTH -> {
                val ym = YearMonth.from(anchorDate)
                title = "${ym.month.name.take(3).lowercase().replaceFirstChar { it.uppercase() }} ${ym.year}"
                val prefix = "${ym}-"
                val perWeekOfMonth = LongArray(5)
                sessions.filter { it.dateKey.startsWith(prefix) }.forEach { s ->
                    accept(s)
                    val day = s.dateKey.substring(8, 10).toIntOrNull() ?: 1
                    perWeekOfMonth[((day - 1) / 7).coerceIn(0, 4)] += s.durationSeconds
                }
                buckets = (0..4).map { w ->
                    val startD = w * 7 + 1
                    val endD = minOf(startD + 6, ym.lengthOfMonth())
                    ActivityBarBucket("$startD-$endD", perWeekOfMonth[w], null)
                }
            }
            ActivityPeriod.YEAR -> {
                val year = anchorDate.year
                title = year.toString()
                val prefix = "$year-"
                val perMonth = LongArray(12)
                sessions.filter { it.dateKey.startsWith(prefix) }.forEach { s ->
                    accept(s)
                    val m = s.dateKey.substring(5, 7).toIntOrNull() ?: 1
                    perMonth[(m - 1).coerceIn(0, 11)] += s.durationSeconds
                }
                val labels = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "10", "11", "12")
                buckets = labels.mapIndexed { idx, lbl -> ActivityBarBucket(lbl, perMonth[idx], null) }
            }
        }

        return ActivityPeriodSummary(
            title = title,
            totalSeconds = totalSec,
            sessionCount = sessionCount,
            buckets = buckets,
            secondsByGameId = byGame,
            sessionsByGameId = countByGame
        )
    }

    fun buildSoftwareRankings(
        games: List<GameEntry>,
        backlogMap: Map<String, BacklogStatus>,
        raSummaries: Map<String, RetroAchievementsSummary>,
        sort: SoftwareLibrarySort,
        backlogFilter: BacklogStatus? = null
    ): List<SoftwareRankingRow> {
        val rows = games
            .mapNotNull { g ->
                val effectiveStatus = resolveEffectiveBacklogStatus(g, backlogMap[g.id], raSummaries[g.id])
                val include = if (backlogFilter != null) {
                    effectiveStatus == backlogFilter
                } else {
                    g.playTimeSeconds > 0L || g.playCount > 0 || effectiveStatus != BacklogStatus.NONE
                }
                if (!include) return@mapNotNull null
                val count = g.playCount.coerceAtLeast(if (g.playTimeSeconds > 0L) 1 else 0)
                val avg = if (count > 0) g.playTimeSeconds / count else 0L
                SoftwareRankingRow(
                    game = g,
                    totalSeconds = g.playTimeSeconds,
                    playCount = g.playCount,
                    averageSessionSeconds = avg,
                    lastPlayedMs = g.lastPlayedMs,
                    backlogStatus = effectiveStatus
                )
            }
        return when (sort) {
            SoftwareLibrarySort.PLAYTIME -> rows.sortedWith(
                compareByDescending<SoftwareRankingRow> { it.totalSeconds }
                    .thenByDescending { it.playCount }
                    .thenBy { it.game.cleanTitle.lowercase(Locale.ROOT) }
            )
            SoftwareLibrarySort.TIMES_PLAYED -> rows.sortedWith(
                compareByDescending<SoftwareRankingRow> { it.playCount }
                    .thenByDescending { it.totalSeconds }
                    .thenBy { it.game.cleanTitle.lowercase(Locale.ROOT) }
            )
            SoftwareLibrarySort.AVG_SESSION -> rows.sortedWith(
                compareByDescending<SoftwareRankingRow> { it.averageSessionSeconds }
                    .thenByDescending { it.totalSeconds }
                    .thenBy { it.game.cleanTitle.lowercase(Locale.ROOT) }
            )
            SoftwareLibrarySort.LAST_PLAYED -> rows.sortedWith(
                compareByDescending<SoftwareRankingRow> { it.lastPlayedMs }
                    .thenByDescending { it.totalSeconds }
                    .thenBy { it.game.cleanTitle.lowercase(Locale.ROOT) }
            )
        }
    }

    fun secondsByDateInMonth(sessions: List<PlaySessionRecord>, ym: YearMonth): Map<Int, Long> {
        val prefix = "$ym-"
        val map = mutableMapOf<Int, Long>()
        sessions.filter { it.dateKey.startsWith(prefix) }.forEach { s ->
            val day = s.dateKey.substring(8, 10).toIntOrNull() ?: return@forEach
            map[day] = (map[day] ?: 0L) + s.durationSeconds
        }
        return map
    }
}
