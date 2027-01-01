package com.pocketlauncher.data.games

import androidx.annotation.StringRes
import com.pocketlauncher.R
import com.pocketlauncher.util.TextNormalization
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale

data class SmartCollectionRule(
    val titleKeywords: String? = null,
    val playingNow: Boolean = false,
    val unplayedOnly: Boolean = false,
    val unbeatenOnly: Boolean = false,
    val completedOnly: Boolean = false,
    val favoritesOnly: Boolean = false,
    val multiplayerOnly: Boolean = false,
    val withRetroAchievementsOnly: Boolean = false,
    val raInProgressOnly: Boolean = false,
    val raAlmostMasteredOnly: Boolean = false,
    val sortByRaCompletion: Boolean = false,
    val recentlyAddedDays: Int? = null,
    val systemIds: Set<String> = emptySet(),
    val genreFilter: String? = null,
    val minRating: Float? = null
) {
    val isEmpty: Boolean
        get() = titleKeywords.isNullOrBlank() &&
            !playingNow &&
            !unplayedOnly &&
            !unbeatenOnly &&
            !completedOnly &&
            !favoritesOnly &&
            !multiplayerOnly &&
            !withRetroAchievementsOnly &&
            !raInProgressOnly &&
            !raAlmostMasteredOnly &&
            recentlyAddedDays == null &&
            systemIds.isEmpty() &&
            genreFilter.isNullOrBlank() &&
            minRating == null
}

data class SmartGameCollection(
    val id: String,
    val name: String,
    val rule: SmartCollectionRule,
    val presetKey: String? = null,
    val iconKey: String? = null
)

enum class SmartCollectionPreset(
    val key: String,
    @StringRes val labelRes: Int,
    val rule: SmartCollectionRule
) {
    PLAYING_NOW(
        key = "playing_now",
        labelRes = R.string.smart_col_preset_playing_now,
        rule = SmartCollectionRule(playingNow = true)
    ),
    UNPLAYED(
        key = "unplayed",
        labelRes = R.string.smart_col_preset_unplayed,
        rule = SmartCollectionRule(unplayedOnly = true)
    ),
    MULTIPLAYER(
        key = "multiplayer",
        labelRes = R.string.smart_col_preset_multiplayer,
        rule = SmartCollectionRule(multiplayerOnly = true)
    ),
    WITH_RA(
        key = "with_ra",
        labelRes = R.string.smart_col_preset_with_ra,
        rule = SmartCollectionRule(withRetroAchievementsOnly = true)
    ),
    RA_IN_PROGRESS(
        key = "ra_in_progress",
        labelRes = R.string.smart_col_preset_ra_in_progress,
        rule = SmartCollectionRule(raInProgressOnly = true, sortByRaCompletion = true)
    ),
    RA_ALMOST_MASTERED(
        key = "ra_almost_mastered",
        labelRes = R.string.smart_col_preset_ra_almost_mastered,
        rule = SmartCollectionRule(raAlmostMasteredOnly = true, sortByRaCompletion = true)
    ),
    RECENTLY_ADDED(
        key = "recently_added",
        labelRes = R.string.smart_col_preset_recently_added,
        rule = SmartCollectionRule(recentlyAddedDays = 14)
    )
}

object SmartCollectionEvaluator {
    private val PLAYER_NUMBER_REGEX = Regex("""\d+""")
    private const val PLAYING_NOW_RECENCY_MS = 7L * 24L * 3600L * 1000L

    fun isMultiplayer(playersText: String?): Boolean {
        if (playersText.isNullOrBlank()) return false
        val nums = PLAYER_NUMBER_REGEX.findAll(playersText).mapNotNull { it.value.toIntOrNull() }.toList()
        if (nums.isEmpty()) return false
        return (nums.maxOrNull() ?: 1) >= 2
    }

    fun matchesTitleKeywords(game: GameEntry, rawKeywords: String?): Boolean {
        if (rawKeywords.isNullOrBlank()) return true
        val keywords = rawKeywords.split(',')
            .map { TextNormalization.stripDiacritics(it).lowercase(Locale.ROOT).trim() }
            .filter { it.isNotBlank() }
        if (keywords.isEmpty()) return true
        val normClean = TextNormalization.stripDiacritics(game.cleanTitle).lowercase(Locale.ROOT)
        val normRaw = TextNormalization.stripDiacritics(game.title).lowercase(Locale.ROOT)
        val normScraped = game.scrapedTitle?.let { TextNormalization.stripDiacritics(it).lowercase(Locale.ROOT) }.orEmpty()
        return keywords.any { kw ->
            normClean.contains(kw) || normRaw.contains(kw) || normScraped.contains(kw)
        }
    }

    fun evaluate(
        games: List<GameEntry>,
        rule: SmartCollectionRule,
        raSummaries: Map<String, RetroAchievementsSummary> = emptyMap(),
        backlogMap: Map<String, BacklogStatus> = emptyMap(),
        firstSeenMap: Map<String, Long> = emptyMap(),
        nowMs: Long = System.currentTimeMillis()
    ): List<GameEntry> {
        if (rule.isEmpty) return emptyList()
        val normGenre = rule.genreFilter?.trim()?.takeIf { it.isNotBlank() }?.let {
            TextNormalization.stripDiacritics(it).lowercase(Locale.ROOT)
        }
        return games.filter { game ->
            val ra = raSummaries[game.id]
            val status = ActivityLogRepository.resolveEffectiveBacklogStatus(game, backlogMap[game.id], ra)
            val beaten = game.isBeaten(ra) || status == BacklogStatus.COMPLETED

            if (!matchesTitleKeywords(game, rule.titleKeywords)) return@filter false
            if (rule.playingNow) {
                val recent = game.lastPlayedMs > 0L && (nowMs - game.lastPlayedMs) <= PLAYING_NOW_RECENCY_MS
                if (status != BacklogStatus.PLAYING && !recent) return@filter false
            }
            if (rule.unplayedOnly && (game.playCount > 0 || game.playTimeSeconds > 0L)) return@filter false
            if (rule.unbeatenOnly && beaten) return@filter false
            if (rule.completedOnly && !beaten) return@filter false
            if (rule.favoritesOnly && !game.isFavorite) return@filter false
            if (rule.multiplayerOnly && !isMultiplayer(game.players)) return@filter false
            if (rule.withRetroAchievementsOnly && (game.raGameId ?: 0) <= 0 && (ra == null || ra.numTotal <= 0)) return@filter false
            if (rule.raInProgressOnly) {
                if (ra == null || ra.numTotal <= 0 || ra.numAwarded <= 0 || ra.numAwarded >= ra.numTotal) {
                    return@filter false
                }
            }
            if (rule.raAlmostMasteredOnly) {
                if (ra == null || ra.numTotal <= 0) return@filter false
                val remaining = ra.numTotal - ra.numAwarded
                if (remaining !in 1..3) return@filter false
            }
            if (rule.recentlyAddedDays != null) {
                val seen = firstSeenMap[game.id] ?: 0L
                val windowMs = rule.recentlyAddedDays.coerceAtLeast(1) * 24L * 3600L * 1000L
                if (seen <= 0L || (nowMs - seen) > windowMs) return@filter false
            }
            if (rule.systemIds.isNotEmpty() && game.systemId !in rule.systemIds) return@filter false
            if (normGenre != null) {
                val gGenre = game.genre?.let { TextNormalization.stripDiacritics(it).lowercase(Locale.ROOT) }.orEmpty()
                if (!gGenre.contains(normGenre)) return@filter false
            }
            if (rule.minRating != null) {
                val r = game.rating ?: return@filter false
                if (r < rule.minRating) return@filter false
            }
            true
        }.let { matched ->
            if (!rule.sortByRaCompletion) {
                matched
            } else {
                matched.sortedWith(
                    compareByDescending<GameEntry> { g ->
                        val ra = raSummaries[g.id]
                        if (ra != null && ra.numTotal > 0) ra.numAwarded.toFloat() / ra.numTotal.toFloat() else -1f
                    }.thenByDescending { g ->
                        raSummaries[g.id]?.numAwarded ?: -1
                    }.thenBy { g ->
                        g.cleanTitle.lowercase(Locale.ROOT)
                    }
                )
            }
        }
    }

    fun serializeList(collections: List<SmartGameCollection>): String {
        val arr = JSONArray()
        collections.forEach { sc ->
            arr.put(JSONObject().apply {
                put("id", sc.id)
                put("name", sc.name)
                sc.presetKey?.let { put("presetKey", it) }
                sc.iconKey?.let { put("iconKey", it) }
                put("rule", JSONObject().apply {
                    sc.rule.titleKeywords?.takeIf { it.isNotBlank() }?.let { put("titleKeywords", it) }
                    if (sc.rule.playingNow) put("playingNow", true)
                    if (sc.rule.unplayedOnly) put("unplayedOnly", true)
                    if (sc.rule.unbeatenOnly) put("unbeatenOnly", true)
                    if (sc.rule.completedOnly) put("completedOnly", true)
                    if (sc.rule.favoritesOnly) put("favoritesOnly", true)
                    if (sc.rule.multiplayerOnly) put("multiplayerOnly", true)
                    if (sc.rule.withRetroAchievementsOnly) put("withRa", true)
                    if (sc.rule.raInProgressOnly) put("raInProgress", true)
                    if (sc.rule.raAlmostMasteredOnly) put("raAlmostMastered", true)
                    if (sc.rule.sortByRaCompletion) put("sortByRaCompletion", true)
                    sc.rule.recentlyAddedDays?.let { put("recentlyAddedDays", it) }
                    if (sc.rule.systemIds.isNotEmpty()) put("systemIds", JSONArray(sc.rule.systemIds.toList()))
                    sc.rule.genreFilter?.takeIf { it.isNotBlank() }?.let { put("genreFilter", it) }
                    sc.rule.minRating?.let { put("minRating", it.toDouble()) }
                })
            })
        }
        return arr.toString()
    }

    fun parseList(rawJson: String?): List<SmartGameCollection> {
        if (rawJson.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(rawJson)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val id = o.optString("id").takeIf { it.isNotBlank() } ?: continue
                    val name = o.optString("name").takeIf { it.isNotBlank() } ?: continue
                    val rObj = o.optJSONObject("rule") ?: continue
                    val sysArr = rObj.optJSONArray("systemIds")
                    val sysIds = buildSet {
                        if (sysArr != null) {
                            for (j in 0 until sysArr.length()) {
                                sysArr.optString(j).takeIf { it.isNotBlank() }?.let(::add)
                            }
                        }
                    }
                    val rule = SmartCollectionRule(
                        titleKeywords = rObj.optString("titleKeywords").takeIf { it.isNotBlank() },
                        playingNow = rObj.optBoolean("playingNow", false),
                        unplayedOnly = rObj.optBoolean("unplayedOnly", false),
                        unbeatenOnly = rObj.optBoolean("unbeatenOnly", false),
                        completedOnly = rObj.optBoolean("completedOnly", false),
                        favoritesOnly = rObj.optBoolean("favoritesOnly", false),
                        multiplayerOnly = rObj.optBoolean("multiplayerOnly", false),
                        withRetroAchievementsOnly = rObj.optBoolean("withRa", false),
                        raInProgressOnly = rObj.optBoolean("raInProgress", false),
                        raAlmostMasteredOnly = rObj.optBoolean("raAlmostMastered", false),
                        sortByRaCompletion = rObj.optBoolean("sortByRaCompletion", false),
                        recentlyAddedDays = if (rObj.has("recentlyAddedDays")) rObj.optInt("recentlyAddedDays").takeIf { it > 0 } else null,
                        systemIds = sysIds,
                        genreFilter = rObj.optString("genreFilter").takeIf { it.isNotBlank() },
                        minRating = if (rObj.has("minRating")) rObj.optDouble("minRating").toFloat() else null
                    )
                    add(
                        SmartGameCollection(
                            id = id,
                            name = name,
                            rule = rule,
                            presetKey = o.optString("presetKey").takeIf { it.isNotBlank() },
                            iconKey = o.optString("iconKey").takeIf { it.isNotBlank() }
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }
}
