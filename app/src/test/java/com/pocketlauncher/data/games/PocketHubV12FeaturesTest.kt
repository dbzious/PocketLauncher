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

    @Test
    fun universalSearchDoesNotMatchPackageNamesOrPartialSystemNames() {
        val games = listOf(
            game("a1", "Minecraft", systemId = GameSystem.ANDROID.id),
            game("a2", "Hollow Knight", systemId = GameSystem.ANDROID.id),
            game("g1", "Metroid Fusion", systemId = GameSystem.GBA.id)
        )
        val apps = listOf(
            app("com.droiddeck.app", "DroidDeck", AppCategory.TOOLS),
            app("com.android.settings", "Ajustes", AppCategory.SYSTEM),
            app("com.android.documentsui", "Archivos", AppCategory.TOOLS),
            app("com.google.android.apps.photos", "Fotos", AppCategory.MEDIA)
        )

        val res = UniversalSearchEngine.search("droid", games, apps, includeGames = true)
        // Must NOT match Minecraft/Hollow Knight just because system is "Android"
        assertTrue(res.games.isEmpty())
        // Must ONLY match DroidDeck, NOT Ajustes/Archivos/Fotos whose packageName contains "android"
        assertEquals(listOf("DroidDeck"), res.apps.map { it.label })
    }

    @Test
    fun steamGridDbRejectsUnrelatedSpinoffsForRomHacks() {
        val spinoffOnly = listOf(
            SteamGridDbClient.SgdbSearchHit(1, "Pokémon Pinball", "1999"),
            SteamGridDbClient.SgdbSearchHit(2, "Pokémon Unbound", "2020"),
            SteamGridDbClient.SgdbSearchHit(3, "Pokémon Ruby", "2002")
        )
        assertEquals(null, SteamGridDbClient.pickBestHit("Pokemon Boundless Black 2", spinoffOnly))

        val withBaseGame = listOf(
            SteamGridDbClient.SgdbSearchHit(1, "Pokémon Pinball", "1999"),
            SteamGridDbClient.SgdbSearchHit(2, "Pokémon Black Version 2", "2012")
        )
        assertEquals(
            "Pokémon Black Version 2",
            SteamGridDbClient.pickBestHit("Pokemon Boundless Black 2", withBaseGame)?.name
        )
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

        // Backlog filter lists match every status bucket including unplayed backlog & manualBeaten completed
        val g4 = game("g4", "Advance Wars", playTimeSeconds = 0L, playCount = 0)
        val g5 = game("g5", "Castlevania", playTimeSeconds = 0L, playCount = 0, manualBeaten = true)
        val g6 = game("g6", "Superman 64", playTimeSeconds = 120L, playCount = 1)
        val extendedGames = listOf(g1, g2, g3, g4, g5, g6)
        val extendedBacklog = backlog + mapOf("g4" to BacklogStatus.BACKLOG, "g6" to BacklogStatus.DROPPED)

        val onlyBacklog = ActivityLogRepository.buildSoftwareRankings(
            extendedGames, extendedBacklog, emptyMap(), SoftwareLibrarySort.PLAYTIME, BacklogStatus.BACKLOG
        )
        assertEquals(listOf("g4", "g3"), onlyBacklog.map { it.game.id }) // alphabetical tie-break for 0s games

        val onlyPlaying = ActivityLogRepository.buildSoftwareRankings(
            extendedGames, extendedBacklog, emptyMap(), SoftwareLibrarySort.PLAYTIME, BacklogStatus.PLAYING
        )
        assertEquals(listOf("g1"), onlyPlaying.map { it.game.id })

        val onlyCompleted = ActivityLogRepository.buildSoftwareRankings(
            extendedGames, extendedBacklog, emptyMap(), SoftwareLibrarySort.PLAYTIME, BacklogStatus.COMPLETED
        )
        assertEquals(listOf("g2", "g5"), onlyCompleted.map { it.game.id })

        val onlyDropped = ActivityLogRepository.buildSoftwareRankings(
            extendedGames, extendedBacklog, emptyMap(), SoftwareLibrarySort.PLAYTIME, BacklogStatus.DROPPED
        )
        assertEquals(listOf("g6"), onlyDropped.map { it.game.id })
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
                ),
                iconKey = "pokeball"
            )
        )
        val parsed = SmartCollectionEvaluator.parseList(SmartCollectionEvaluator.serializeList(original))
        assertEquals(original, parsed)

        // Bespoke Smart Collection visual identities (never all the same icon!)
        assertEquals(
            com.pocketlauncher.ui.games.SmartCollectionVisualKind.POKEBALL,
            com.pocketlauncher.ui.games.resolveSmartCollectionVisual(
                SmartGameCollection("1", "Pokémon", SmartCollectionRule(titleKeywords = "pokemon"))
            ).kind
        )
        assertEquals(
            com.pocketlauncher.ui.games.SmartCollectionVisualKind.TRIFORCE,
            com.pocketlauncher.ui.games.resolveSmartCollectionVisual(
                SmartGameCollection("2", "The Legend of Zelda", SmartCollectionRule(titleKeywords = "zelda"))
            ).kind
        )
        assertEquals(
            com.pocketlauncher.ui.games.SmartCollectionVisualKind.RPG_SHIELD,
            com.pocketlauncher.ui.games.resolveSmartCollectionVisual(
                SmartGameCollection("3", "JRPG Classics", SmartCollectionRule(genreFilter = "RPG"))
            ).kind
        )
        assertEquals(
            com.pocketlauncher.ui.games.SmartCollectionVisualKind.MULTIPLAYER,
            com.pocketlauncher.ui.games.resolveSmartCollectionVisual(
                SmartGameCollection("4", "Couch Co-op", SmartCollectionPreset.MULTIPLAYER.rule)
            ).kind
        )
        assertEquals(
            com.pocketlauncher.ui.games.SmartCollectionVisualKind.TROPHY,
            com.pocketlauncher.ui.games.resolveSmartCollectionVisual(
                SmartGameCollection("5", "RA", SmartCollectionPreset.WITH_RA.rule)
            ).kind
        )
        assertEquals(
            com.pocketlauncher.ui.games.SmartCollectionVisualKind.MONOGRAM,
            com.pocketlauncher.ui.games.resolveSmartCollectionVisual(
                SmartGameCollection("6", "90s Gems", SmartCollectionRule(minRating = 0.8f))
            ).kind
        )
    }

    @Test
    fun gameTitleResolutionRespectsGlobalDefaultAndPerGameTriStateOverride() {
        val rom = GameEntry(
            id = "rom:gba:poke",
            title = "Pokemon - Emerald Version (USA, Europe)",
            cleanTitle = "Pokémon Emerald",
            systemId = GameSystem.GBA.id,
            fileName = "Pokemon - Emerald Version (USA, Europe).gba",
            scrapedTitle = "Pokémon Emerald",
            useFileNameAsTitle = null
        )

        // Default (null): follows global toggle
        assertEquals("Pokémon Emerald", rom.resolvedCleanTitle(preferMetadataByDefault = true))
        assertEquals("Pokemon - Emerald Version (USA, Europe)", rom.resolvedCleanTitle(preferMetadataByDefault = false))

        // Explicit File override (true): ignores global toggle
        val forcedFile = rom.copy(useFileNameAsTitle = true)
        assertEquals("Pokemon - Emerald Version (USA, Europe)", forcedFile.resolvedCleanTitle(preferMetadataByDefault = true))
        assertEquals("Pokemon - Emerald Version (USA, Europe)", forcedFile.resolvedCleanTitle(preferMetadataByDefault = false))

        // Explicit Metadata override (false): ignores global toggle
        val forcedMeta = rom.copy(useFileNameAsTitle = false)
        assertEquals("Pokémon Emerald", forcedMeta.resolvedCleanTitle(preferMetadataByDefault = true))
        assertEquals("Pokémon Emerald", forcedMeta.resolvedCleanTitle(preferMetadataByDefault = false))

        // Without scrapedTitle: metadata mode falls back to cleanRomTitle; file mode uses romBaseName
        val unscraped = rom.copy(scrapedTitle = null)
        assertEquals("Pokemon - Emerald Version", unscraped.resolvedCleanTitle(preferMetadataByDefault = true))
        assertEquals("Pokemon - Emerald Version (USA, Europe)", unscraped.resolvedCleanTitle(preferMetadataByDefault = false))

        // Metadata JSON tri-state round-trip (null omitted, true/false preserved)
        val metaMap = mapOf(
            "default_game" to LocalGameMetadata(baseKey = "default_game", name = "Default Game", useFileNameAsTitle = null),
            "meta_game" to LocalGameMetadata(baseKey = "meta_game", name = "Meta Game", useFileNameAsTitle = false),
            "file_game" to LocalGameMetadata(baseKey = "file_game", name = "File Game", useFileNameAsTitle = true)
        )
        val parsed = GameHubStorage.parseMetadataJson(GameHubStorage.serializeMetadataJson(metaMap))
        assertEquals(null, parsed["default_game"]?.useFileNameAsTitle)
        assertEquals(false, parsed["meta_game"]?.useFileNameAsTitle)
        assertEquals(true, parsed["file_game"]?.useFileNameAsTitle)
    }

    @Test
    fun headerActionsRespectActivityLogAndSurpriseMeVisibilityToggles() {
        val allSys = com.pocketlauncher.ui.games.GameHubNavigation.systemHeaderActions(showActivityLog = true, showSurpriseMe = true)
        assertTrue(com.pocketlauncher.ui.games.SystemHeaderAction.ACTIVITY_LOG in allSys)
        assertTrue(com.pocketlauncher.ui.games.SystemHeaderAction.SURPRISE_ME in allSys)

        val hiddenSys = com.pocketlauncher.ui.games.GameHubNavigation.systemHeaderActions(showActivityLog = false, showSurpriseMe = false)
        assertFalse(com.pocketlauncher.ui.games.SystemHeaderAction.ACTIVITY_LOG in hiddenSys)
        assertFalse(com.pocketlauncher.ui.games.SystemHeaderAction.SURPRISE_ME in hiddenSys)
        assertTrue(com.pocketlauncher.ui.games.SystemHeaderAction.SEARCH in hiddenSys)
        assertTrue(com.pocketlauncher.ui.games.SystemHeaderAction.SETTINGS in hiddenSys)

        val hiddenGames = com.pocketlauncher.ui.games.GameHubNavigation.gamesHeaderActions(
            gamesViewMode = GameHubViewMode.LIST,
            showActivityLog = false,
            showSurpriseMe = false
        )
        assertFalse(com.pocketlauncher.ui.games.GamesHeaderAction.SURPRISE_ME in hiddenGames)
        assertTrue(com.pocketlauncher.ui.games.GamesHeaderAction.FILTERS in hiddenGames)
    }

    @Test
    fun safDuplicateDirDetectionMatchesOnlyAutoRenamedCopies() {
        val siblings = setOf("gba", "gba (1)", "gba (2)", "covers", "covers (1)", "n64 (1)")
        assertTrue(GameHubStorage.isAutoRenamedDuplicateDir("gba (1)", siblings))
        assertTrue(GameHubStorage.isAutoRenamedDuplicateDir("gba (2)", siblings))
        assertTrue(GameHubStorage.isAutoRenamedDuplicateDir("covers (1)", siblings))
        assertFalse(GameHubStorage.isAutoRenamedDuplicateDir("gba", siblings))
        // Without a base "n64" sibling, do not treat "n64 (1)" as a duplicate
        assertFalse(GameHubStorage.isAutoRenamedDuplicateDir("n64 (1)", siblings))
    }

    @Test
    fun esDeMediaHierarchyAndroidGamesAndPreferredArtStyle() {
        // Android uses ES-DE canonical `androidgames` folder with `android` legacy read fallback
        assertEquals("androidgames", GameSystem.ANDROID.esDeFolderName)
        assertEquals("androidgames", GameHubStorage.systemStorageFolderName(GameSystem.ANDROID.id))
        assertEquals(listOf("android", "androidgames"), GameHubStorage.systemReadFolderNames(GameSystem.ANDROID.id))
        assertEquals(
            "downloaded_media/androidgames/manuals/com.example.game.pdf",
            GameHubStorage.resolveMediaRelativePath(GameSystem.ANDROID.id, GameHubStorage.MEDIA_MANUALS, "com.example.game", "pdf")
        )
        assertEquals(
            "downloaded_media/gba/miximages/Pokemon Emerald.png",
            GameHubStorage.resolveMediaRelativePath(GameSystem.GBA.id, GameHubStorage.MEDIA_MIXIMAGES, "Pokemon Emerald", "png")
        )

        val richGame = GameEntry(
            id = "rom:gba:emerald",
            title = "Pokemon Emerald",
            cleanTitle = "Pokémon Emerald",
            systemId = GameSystem.GBA.id,
            fileName = "Pokemon Emerald.gba",
            coverUri = "file:///covers/emerald.png",
            backcoverUri = "file:///backcovers/emerald.png",
            box3dUri = "file:///3dboxes/emerald.png",
            miximageUri = "file:///miximages/emerald.png",
            screenshotUri = "file:///screenshots/emerald.png",
            titlescreenUri = "file:///titlescreens/emerald.png",
            fanartUri = "file:///fanart/emerald.png",
            physicalMediaUri = "file:///physicalmedia/emerald.png",
            manualUri = "file:///manuals/emerald.pdf"
        )
        assertEquals("file:///miximages/emerald.png" to true, richGame.resolvePreferredArt("MIXIMAGES"))
        assertEquals("file:///3dboxes/emerald.png" to true, richGame.resolvePreferredArt("3DBOXES"))
        assertEquals("file:///covers/emerald.png" to false, richGame.resolvePreferredArt("COVERS"))
        assertEquals("file:///covers/emerald.png" to false, richGame.resolvePreferredArt("AUTO"))
        assertEquals(8, richGame.availableVisualMedia().size)
        assertEquals(GameHubStorage.MEDIA_BACKCOVERS, richGame.availableVisualMedia()[1].first)
    }

    @Test
    fun alphabeticalJumpTreatsFavoritesFirstAsSingleBlock() {
        fun g(id: String, title: String, fav: Boolean) = GameEntry(
            id = id,
            title = title,
            cleanTitle = title,
            systemId = GameSystem.GBA.id,
            fileName = "$title.gba",
            isFavorite = fav
        )
        val games = listOf(
            g("f1", "Advance Wars", fav = true),
            g("f2", "Mario Kart", fav = true),
            g("f3", "Zelda", fav = true),
            g("g1", "Aladdin", fav = false),
            g("g2", "Castlevania", fav = false),
            g("g3", "Metroid", fav = false)
        )
        // Forward from any favorite jumps straight to first non-favorite (Aladdin, index 3)
        assertEquals(3, com.pocketlauncher.ui.games.GameHubNavigation.nextAlphabeticalJumpIndex(games, 0, forward = true, favoritesFirst = true))
        assertEquals(3, com.pocketlauncher.ui.games.GameHubNavigation.nextAlphabeticalJumpIndex(games, 1, forward = true, favoritesFirst = true))
        // Forward from Aladdin (A) jumps to Castlevania (C, index 4)
        assertEquals(4, com.pocketlauncher.ui.games.GameHubNavigation.nextAlphabeticalJumpIndex(games, 3, forward = true, favoritesFirst = true))
        // Backward from Aladdin (index 3) jumps to start of Favorites block (index 0)
        assertEquals(0, com.pocketlauncher.ui.games.GameHubNavigation.nextAlphabeticalJumpIndex(games, 3, forward = false, favoritesFirst = true))
        assertEquals('★', com.pocketlauncher.ui.games.GameHubNavigation.alphabeticalJumpBucket(games[1], favoritesFirst = true))
        assertEquals('A', com.pocketlauncher.ui.games.GameHubNavigation.alphabeticalJumpBucket(games[3], favoritesFirst = true))
    }

    @Test
    fun systemCardBlurAndDimPrefsAreIndependentFromBackdropWithSafeDefaults() {
        val defaults = com.pocketlauncher.data.LauncherPrefs()
        assertEquals(0.25f, defaults.gameHubSystemCardBlur, 0.0001f)
        assertEquals(0.55f, defaults.gameHubSystemCardDim, 0.0001f)
        assertEquals(0f, defaults.gameHubBackdropBlur, 0.0001f)
        assertEquals(0.80f, defaults.gameHubBackdropDim, 0.0001f)

        // Changing backdrop blur/dim must not affect system card blur/dim
        val modified = defaults.copy(gameHubBackdropBlur = 0.05f, gameHubBackdropDim = 0.15f)
        assertEquals(0.25f, modified.gameHubSystemCardBlur, 0.0001f)
        assertEquals(0.55f, modified.gameHubSystemCardDim, 0.0001f)

        // Percentage clamping stays within [0f, 1f]
        assertEquals(0f, com.pocketlauncher.ui.settings.snapPercentage(-0.5f), 0.0001f)
        assertEquals(1f, com.pocketlauncher.ui.settings.snapPercentage(1.5f), 0.0001f)
        assertEquals(0.25f, com.pocketlauncher.ui.settings.snapPercentage(0.25f), 0.0001f)
    }

    @Test
    fun mergeVisibleReorderPreservesDisabledBuiltinCollectionPositions() {
        val initialOrder = listOf("all", "gba", "favorites", "nds", "recents")
        // Favorites disabled, user drags nds before gba
        val visibleReordered = listOf("all", "nds", "gba", "recents")
        val merged = com.pocketlauncher.ui.games.GameHubNavigation.mergeVisibleReorder(initialOrder, visibleReordered)
        assertEquals(listOf("all", "nds", "favorites", "gba", "recents"), merged)

        // Resetting order clears custom order
        assertEquals(emptyList<String>(), com.pocketlauncher.ui.games.GameHubNavigation.mergeVisibleReorder(initialOrder, emptyList()))
    }

    @Test
    fun groupMultiDiscEntriesCombinesDiscsAndIgnoresSequels() {
        val d2 = GameEntry(
            id = "rom:psx:2",
            title = "Final Fantasy VII (USA) (Disc 2)",
            cleanTitle = "Final Fantasy VII (Disc 2)",
            systemId = GameSystem.PSX.id,
            romUri = "content://roms/ff7_d2.chd",
            fileName = "Final Fantasy VII (USA) (Disc 2).chd",
            playTimeSeconds = 1200L,
            playCount = 2
        )
        val d1 = GameEntry(
            id = "rom:psx:1",
            title = "Final Fantasy VII (USA) (Disc 1)",
            cleanTitle = "Final Fantasy VII (Disc 1)",
            systemId = GameSystem.PSX.id,
            romUri = "content://roms/ff7_d1.chd",
            fileName = "Final Fantasy VII (USA) (Disc 1).chd",
            coverUri = "content://media/ff7_cover.png",
            isFavorite = true,
            playTimeSeconds = 3600L,
            playCount = 5
        )
        val d3 = GameEntry(
            id = "rom:psx:3",
            title = "Final Fantasy VII (USA) (Disc 3)",
            cleanTitle = "Final Fantasy VII (Disc 3)",
            systemId = GameSystem.PSX.id,
            romUri = "content://roms/ff7_d3.chd",
            fileName = "Final Fantasy VII (USA) (Disc 3).chd"
        )
        val sequel1 = GameEntry(
            id = "rom:psx:4",
            title = "Crash Bandicoot 2",
            cleanTitle = "Crash Bandicoot 2",
            systemId = GameSystem.PSX.id,
            romUri = "content://roms/crash2.chd",
            fileName = "Crash Bandicoot 2 (USA).chd"
        )
        val sequel2 = GameEntry(
            id = "rom:psx:5",
            title = "Crash Bandicoot 3",
            cleanTitle = "Crash Bandicoot 3",
            systemId = GameSystem.PSX.id,
            romUri = "content://roms/crash3.chd",
            fileName = "Crash Bandicoot 3 (USA).chd"
        )

        val grouped = GameLibraryUtils.groupMultiDiscEntries(listOf(d2, sequel1, d3, sequel2, d1))
        assertEquals(3, grouped.size)
        val ff7 = grouped.first { it.id == "rom:psx:1" }
        assertTrue(ff7.isMultiDisc)
        assertEquals("Final Fantasy VII", ff7.cleanTitle)
        assertEquals(listOf("Disc 1", "Disc 2", "Disc 3"), ff7.discs.map { it.label })
        assertEquals(4800L, ff7.playTimeSeconds)
        assertEquals(7, ff7.playCount)
        assertTrue(ff7.isFavorite)
        assertEquals("content://media/ff7_cover.png", ff7.coverUri)
        assertFalse(grouped.first { it.id == "rom:psx:4" }.isMultiDisc)
        assertFalse(grouped.first { it.id == "rom:psx:5" }.isMultiDisc)
    }

    @Test
    fun parseM3uReferencedPathsPreservesHiddenAndNestedRelativeSubfolders() {
        val m3u = """
            #EXTM3U
            .hidden/Final Fantasy VII (Disc 1).chd
            ./.hidden/Final Fantasy VII (Disc 2).chd
            discs\Final Fantasy VII (Disc 3).chd

            # comment
            .hidden/Final Fantasy VII (Disc 1).chd
        """.trimIndent()

        val paths = GameLibraryUtils.parseM3uReferencedPaths(m3u)
        assertEquals(
            listOf(
                ".hidden/Final Fantasy VII (Disc 1).chd",
                ".hidden/Final Fantasy VII (Disc 2).chd",
                "discs/Final Fantasy VII (Disc 3).chd"
            ),
            paths
        )
        assertEquals(
            setOf(
                "final fantasy vii (disc 1).chd",
                "final fantasy vii (disc 2).chd",
                "final fantasy vii (disc 3).chd"
            ),
            GameLibraryUtils.parseM3uReferencedFileNames(m3u)
        )
    }

    @Test
    fun allRomSystemsHaveNonEmptyValidExtensionsIncludingXboxAndXbox360() {
        val emptyRomSystems = GameSystem.entries.filter {
            it != GameSystem.ANDROID && it.validExtensions.isEmpty()
        }
        assertTrue("Unexpected ROM systems with empty validExtensions: $emptyRomSystems", emptyRomSystems.isEmpty())
        assertTrue("iso" in GameSystem.XBOX.validExtensions)
        assertTrue("xiso" in GameSystem.XBOX.validExtensions)
        assertTrue("iso" in GameSystem.XBOX360.validExtensions)
        assertTrue("xex" in GameSystem.XBOX360.validExtensions)
        assertTrue("iso" in GameSystem.TRIFORCE.validExtensions)
    }

    @Test
    fun selectBestViewActivityPrefersDedicatedEmulatorHostOverMainActivity() {
        val picked = com.pocketlauncher.data.games.EmulatorCatalog.selectBestViewActivity(
            candidateActivities = listOf("xendroid.compose.MainActivity", "xendroid.compose.EmulatorHostActivity"),
            launcherActivity = "xendroid.compose.MainActivity"
        )
        assertEquals("xendroid.compose.EmulatorHostActivity", picked)

        val single = com.pocketlauncher.data.games.EmulatorCatalog.selectBestViewActivity(
            candidateActivities = listOf("com.rfandango.haku_x.LauncherActivity"),
            launcherActivity = "com.rfandango.haku_x.LauncherActivity"
        )
        assertEquals("com.rfandango.haku_x.LauncherActivity", single)
    }

    @Test
    fun backupExportExcludesCredentialsUnlessExplicitlyEnabled() {
        assertFalse(com.pocketlauncher.data.BackupManager.isTransferableSetting("game_hub_ss_password", includeCredentials = false))
        assertFalse(com.pocketlauncher.data.BackupManager.isTransferableSetting("game_hub_ra_api_key", includeCredentials = false))
        assertFalse(com.pocketlauncher.data.BackupManager.isTransferableSetting("game_hub_tgdb_api_key", includeCredentials = false))
        assertFalse(com.pocketlauncher.data.BackupManager.isTransferableSetting("game_hub_sgdb_api_key", includeCredentials = false))
        assertTrue(com.pocketlauncher.data.BackupManager.isTransferableSetting("game_hub_ss_password", includeCredentials = true))
        assertTrue(com.pocketlauncher.data.BackupManager.isTransferableSetting("game_hub_ra_api_key", includeCredentials = true))
        assertTrue(com.pocketlauncher.data.BackupManager.isTransferableSetting("game_hub_tgdb_api_key", includeCredentials = true))
        assertTrue(com.pocketlauncher.data.BackupManager.isTransferableSetting("game_hub_sgdb_api_key", includeCredentials = true))
    }
}
