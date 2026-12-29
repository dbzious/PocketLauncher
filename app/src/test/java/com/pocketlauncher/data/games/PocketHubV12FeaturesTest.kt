package com.pocketlauncher.data.games

import com.pocketlauncher.data.AppCategory
import com.pocketlauncher.data.AppInfo
import com.pocketlauncher.ui.games.SurpriseMeEngine
import com.pocketlauncher.ui.games.SurpriseMeFilter
import com.pocketlauncher.ui.search.UniversalSearchActionType
import com.pocketlauncher.ui.search.UniversalSearchEngine
import com.pocketlauncher.ui.search.UniversalSearchItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth
import kotlin.random.Random

class PocketHubV12FeaturesTest {

    private fun game(
        id: String,
        title: String,
        systemId: String = GameSystem.GBA.id,
        genre: String? = null,
        players: String? = null,
        rating: Float? = null,
        isFavorite: Boolean = false,
        lastPlayedMs: Long = 0L,
        playTimeSeconds: Long = 0L,
        playCount: Int = 0,
        raGameId: Int? = null,
        manualBeaten: Boolean? = null
    ) = GameEntry(
        id = id,
        title = title,
        cleanTitle = title,
        systemId = systemId,
        fileName = "$title.gba",
        genre = genre,
        players = players,
        rating = rating,
        isFavorite = isFavorite,
        lastPlayedMs = lastPlayedMs,
        playTimeSeconds = playTimeSeconds,
        playCount = playCount,
        raGameId = raGameId,
        manualBeaten = manualBeaten
    )

    private fun app(pkg: String, label: String, cat: AppCategory = AppCategory.TOOLS) = AppInfo(
        packageName = pkg,
        activityName = "$pkg.MainActivity",
        label = label,
        category = cat,
        icon = null
    )

    // --- 1. Universal Search (Gamers First) ---

    @Test
    fun universalSearchPrioritizesRomsOverAppsAndNormalizesAccents() {
        val games = listOf(
            game("g1", "Pokémon Emerald", genre = "RPG"),
            game("g2", "Pokemon FireRed", genre = "RPG"),
            game("g3", "The Legend of Zelda: The Minish Cap", genre = "Adventure")
        )
        val apps = listOf(
            app("com.nianticlabs.pokemongo", "Pokémon GO", AppCategory.GAMES),
            app("com.android.chrome", "Chrome", AppCategory.INTERNET)
        )

        val res = UniversalSearchEngine.search(
            query = "pokemon",
            games = games,
            apps = apps,
            includeGames = true
        )
        assertEquals(2, res.games.size)
        assertEquals(1, res.apps.size)
        assertTrue(res.isQuerying)

        val flat = UniversalSearchEngine.flattenForNavigation(res, "pokemon")
        // Gamers first: 2 games, then 1 app, then strictly 2 quick actions (Web + Play Store)
        assertEquals(5, flat.size)
        assertTrue(flat[0] is UniversalSearchItem.Game)
        assertTrue(flat[1] is UniversalSearchItem.Game)
        assertTrue(flat[2] is UniversalSearchItem.App)
        assertEquals(UniversalSearchItem.QuickAction(UniversalSearchActionType.WEB_SEARCH), flat[3])
        assertEquals(UniversalSearchItem.QuickAction(UniversalSearchActionType.PLAY_STORE), flat[4])
    }

    @Test
    fun universalSearchSupportsMultiTokenAndIdleStateWithoutWebActions() {
        val games = listOf(
            game("g1", "Pokémon Emerald", lastPlayedMs = 5000L),
            game("g2", "Super Mario World", systemId = GameSystem.SNES.id, lastPlayedMs = 1000L)
        )
        val apps = listOf(app("com.discord", "Discord", AppCategory.INTERNET))

        val idle = UniversalSearchEngine.search("", games, apps, includeGames = true)
        assertFalse(idle.isQuerying)
        assertEquals("g1", idle.games.first().id)
        val flatIdle = UniversalSearchEngine.flattenForNavigation(idle, "")
        assertTrue(flatIdle.none { it is UniversalSearchItem.QuickAction })

        val multiToken = UniversalSearchEngine.search("mario snes", games, apps, includeGames = true)
        assertEquals(listOf("g2"), multiToken.games.map { it.id })

        val appsOnly = UniversalSearchEngine.search("discord", games, apps, includeGames = false)
        assertTrue(appsOnly.games.isEmpty())
        assertEquals(listOf("Discord"), appsOnly.apps.map { it.label })
    }

    // --- 2. Activity Log (3DS-style) & Backlog ---

    @Test
    fun activityLogAggregatesPeriodsCalendarRankingsAndBacklog() {
        val g1 = game("g1", "Metroid Fusion", playTimeSeconds = 7200L, playCount = 4, lastPlayedMs = 2000L)
        val g2 = game("g2", "Chrono Trigger", systemId = GameSystem.SNES.id, playTimeSeconds = 3600L, playCount = 1, lastPlayedMs = 5000L, manualBeaten = true)
        val g3 = game("g3", "EarthBound", systemId = GameSystem.SNES.id, playTimeSeconds = 0L, playCount = 0)

        val sessions = listOf(
            PlaySessionRecord("2026-04-06", "g1", GameSystem.GBA.id, 1800L, 1_775_476_800_000L),
            PlaySessionRecord("2026-04-07", "g1", GameSystem.GBA.id, 1200L, 1_775_563_200_000L),
            PlaySessionRecord("2026-04-07", "g2", GameSystem.SNES.id, 3600L, 1_775_570_400_000L),
            PlaySessionRecord("2026-05-01", "g1", GameSystem.GBA.id, 600L, 1_777_636_800_000L)
        )

        val week = ActivityLogRepository.summarizePeriod(sessions, ActivityPeriod.WEEK, LocalDate.of(2026, 4, 8))
        assertEquals(6600L, week.totalSeconds)
        assertEquals(3, week.sessionCount)
        assertEquals(3000L, week.secondsByGameId["g1"])
        assertEquals(3600L, week.secondsByGameId["g2"])
        assertEquals(7, week.buckets.size)

        val day = ActivityLogRepository.summarizePeriod(sessions, ActivityPeriod.DAY, LocalDate.of(2026, 4, 7))
        assertEquals(4800L, day.totalSeconds)
        assertEquals(2, day.sessionCount)

        val year = ActivityLogRepository.summarizePeriod(sessions, ActivityPeriod.YEAR, LocalDate.of(2026, 4, 7))
        assertEquals(7200L, year.totalSeconds)
        assertEquals(12, year.buckets.size)

        val cal = ActivityLogRepository.secondsByDateInMonth(sessions, YearMonth.of(2026, 4))
        assertEquals(1800L, cal[6])
        assertEquals(4800L, cal[7])

        val backlog = mapOf("g1" to BacklogStatus.PLAYING, "g3" to BacklogStatus.BACKLOG)
        val counts = ActivityLogRepository.computeBacklogCounts(listOf(g1, g2, g3), backlog, emptyMap())
        assertEquals(1, counts.playing)
        assertEquals(1, counts.completed) // g2 via manualBeaten = true
        assertEquals(1, counts.backlog)
        assertEquals(0, counts.dropped)

        val byPlaytime = ActivityLogRepository.buildSoftwareRankings(listOf(g1, g2, g3), backlog, emptyMap(), SoftwareLibrarySort.PLAYTIME)
        assertEquals("g1", byPlaytime.first().game.id)

        val byAvg = ActivityLogRepository.buildSoftwareRankings(listOf(g1, g2, g3), backlog, emptyMap(), SoftwareLibrarySort.AVG_SESSION)
        assertEquals("g2", byAvg.first().game.id) // 3600s avg vs 1800s avg

        val byRecent = ActivityLogRepository.buildSoftwareRankings(listOf(g1, g2, g3), backlog, emptyMap(), SoftwareLibrarySort.LAST_PLAYED)
        assertEquals("g2", byRecent.first().game.id)
    }

    // --- 3. What to Play Today? (Surprise Me) ---

    @Test
    fun surpriseMeFiltersCandidatesAndAvoidsImmediateRepeat() {
        val g1 = game("g1", "Mario Kart", genre = "Racing", players = "1-4", isFavorite = true, playCount = 0)
        val g2 = game("g2", "F-Zero", genre = "Racing", players = "1", isFavorite = true, playCount = 3, playTimeSeconds = 900L)
        val g3 = game("g3", "Super Mario World", genre = "Platformer", players = "1-2", manualBeaten = true, playCount = 10)
        val all = listOf(g1, g2, g3)

        val mpUnplayed = SurpriseMeEngine.filterCandidates(
            allGames = all,
            scopedGames = all,
            filter = SurpriseMeFilter(unplayedOnly = true, multiplayerOnly = true)
        )
        assertEquals(listOf("g1"), mpUnplayed.map { it.id })

        val unbeatenRacing = SurpriseMeEngine.filterCandidates(
            allGames = all,
            scopedGames = all,
            filter = SurpriseMeFilter(unbeatenOnly = true, genre = "racing")
        )
        assertEquals(setOf("g1", "g2"), unbeatenRacing.map { it.id }.toSet())

        val picked = SurpriseMeEngine.pickRandom(unbeatenRacing, excludeGameId = "g1", random = Random(42))
        assertNotNull(picked)
        assertNotEquals("g1", picked!!.id)
    }

    // --- 4. Smart Collections ---

    @Test
    fun smartCollectionsEvaluateAccentInsensitiveKeywordsRulesAndJsonRoundTrip() {
        val now = 1_776_000_000_000L
        val twoDaysAgo = now - 2L * 24L * 3600L * 1000L
        val thirtyDaysAgo = now - 30L * 24L * 3600L * 1000L

        val games = listOf(
            game("p1", "Pokémon Emerald", systemId = GameSystem.GBA.id, genre = "RPG", players = "1-2", rating = 0.9f, raGameId = 123, lastPlayedMs = twoDaysAgo, playCount = 3, playTimeSeconds = 4000L),
            game("p2", "Pokemon Red", systemId = GameSystem.GB.id, genre = "RPG", players = "1-2", rating = 0.85f, playCount = 0),
            game("z1", "The Legend of Zelda", systemId = GameSystem.NES.id, genre = "Adventure", players = "1", rating = 0.95f, manualBeaten = true, playCount = 5, playTimeSeconds = 5000L)
        )
        val firstSeen = mapOf("p1" to twoDaysAgo, "p2" to twoDaysAgo, "z1" to thirtyDaysAgo)
        val backlog = mapOf("p1" to BacklogStatus.PLAYING)

        // Accent-insensitive title match: "pokemon" includes both "Pokémon Emerald" and "Pokemon Red"
        val pokemonMatches = SmartCollectionEvaluator.evaluate(
            games = games,
            rule = SmartCollectionRule(titleKeywords = "pokemon"),
            firstSeenMap = firstSeen,
            backlogMap = backlog,
            nowMs = now
        )
        assertEquals(setOf("p1", "p2"), pokemonMatches.map { it.id }.toSet())

        // Comma-separated keywords
        val multiKw = SmartCollectionEvaluator.evaluate(
            games = games,
            rule = SmartCollectionRule(titleKeywords = "pokémon, zelda"),
            nowMs = now
        )
        assertEquals(3, multiKw.size)

        // Combined AND rule: Multiplayer + With RA + Recently added
        val combined = SmartCollectionEvaluator.evaluate(
            games = games,
            rule = SmartCollectionRule(
                multiplayerOnly = true,
                withRetroAchievementsOnly = true,
                recentlyAddedDays = 14
            ),
            firstSeenMap = firstSeen,
            backlogMap = backlog,
            nowMs = now
        )
        assertEquals(listOf("p1"), combined.map { it.id })

        // Unplayed preset
        val unplayed = SmartCollectionEvaluator.evaluate(
            games = games,
            rule = SmartCollectionPreset.UNPLAYED.rule,
            nowMs = now
        )
        assertEquals(listOf("p2"), unplayed.map { it.id })

        // JSON persistence round-trip
        val original = listOf(
            SmartGameCollection(
                id = "smart_poke",
                name = "Pokémon",
                rule = SmartCollectionRule(
                    titleKeywords = "pokemon",
                    multiplayerOnly = true,
                    systemIds = setOf(GameSystem.GBA.id, GameSystem.GB.id),
                    minRating = 0.8f
                )
            )
        )
        val parsed = SmartCollectionEvaluator.parseList(SmartCollectionEvaluator.serializeList(original))
        assertEquals(original, parsed)
    }
}
