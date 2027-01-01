package com.pocketlauncher.data.games

import com.pocketlauncher.data.isResizableTile
import com.pocketlauncher.data.minResizeSpan
import com.pocketlauncher.data.withGridPosition

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream

class GameHubFeaturesTest {

    @Test
    fun gamelistXmlParser_parsesEsDeFieldsCorrectly() {
        val xml = """
            <?xml version="1.0"?>
            <gameList>
              <game>
                <path>./Super Metroid (Japan, USA) (En,Ja).sfc</path>
                <name>Super Metroid</name>
                <desc>Samus Aran returns to Planet Zebes to recover the last Metroid.</desc>
                <rating>0.95</rating>
                <releasedate>19940319T000000</releasedate>
                <developer>Nintendo R&amp;D1</developer>
                <publisher>Nintendo</publisher>
                <genre>Action-Adventure</genre>
                <players>1</players>
                <favorite>true</favorite>
                <playcount>7</playcount>
                <lastplayed>20250115T183000</lastplayed>
              </game>
              <game>
                <path>./Chrono Trigger (USA).sfc</path>
                <name>Chrono Trigger</name>
                <releasedate>1995-03-11</releasedate>
                <favorite>false</favorite>
              </game>
            </gameList>
        """.trimIndent()

        val parsed = GamelistXmlParser.parse(xml)
        assertEquals(2, parsed.size)

        val metroid = parsed["super metroid (japan, usa) (en,ja)"]
        assertNotNull(metroid)
        assertEquals("Super Metroid", metroid!!.name)
        assertEquals("Samus Aran returns to Planet Zebes to recover the last Metroid.", metroid.description)
        assertEquals("Nintendo R&D1", metroid.developer)
        assertEquals("Nintendo", metroid.publisher)
        assertEquals("Action-Adventure", metroid.genre)
        assertEquals("1994", metroid.releaseYear)
        assertEquals("1", metroid.players)
        assertEquals(0.95f, metroid.rating!!, 0.001f)
        assertTrue(metroid.isFavorite)
        assertEquals(7, metroid.playCount)
        assertTrue(metroid.lastPlayedMs > 0L)

        val chrono = parsed["chrono trigger (usa)"]
        assertNotNull(chrono)
        assertEquals("1995", chrono!!.releaseYear)
        assertFalse(chrono.isFavorite)
    }

    @Test
    fun gameHubStorage_formatsDefaultAndCustomPaths() {
        val defaultAbs = "/storage/emulated/0/Android/data/com.pocketlauncher/files/GameHub"
        assertEquals(
            "Internal/Android/data/com.pocketlauncher/files/GameHub",
            GameHubStorage.formatDisplayPath(defaultAbs, null)
        )
        assertEquals(
            "Internal/Games/PocketGameHub",
            GameHubStorage.formatDisplayPath(defaultAbs, "content://com.android.externalstorage.documents/tree/primary%3AGames%2FPocketGameHub")
        )
        assertEquals(
            "6945-78DB/ROMs",
            GameHubStorage.formatDisplayPath("", "content://com.android.externalstorage.documents/tree/6945-78DB%3AROMs")
        )
        val variants = GameScraper.buildSearchQueryVariants("Dragon Ball Z: Sparking! Zero", "Dragon Ball Z - Sparking! Zero")
        assertEquals("Dragon Ball Z: Sparking! Zero", variants[0])
        assertEquals("Dragon Ball Z Sparking Zero", variants[1])

        val multiJson = """
            {"response":{"jeux":[
              {"id":"1","noms":[{"region":"us","text":"Dragon Ball FighterZ"}]},
              {"id":"2","noms":[{"region":"us","text":"Dragon Ball: Sparking! ZERO"}]}
            ]}}
        """.trimIndent()
        val ambiguous = GameScraper.parseScreenScraperSearchCandidates(multiJson, "dragon ball")
        assertEquals(2, ambiguous.size)
        assertFalse(GameScraper.isUnmistakableCandidate(ambiguous))

        val exact = GameScraper.parseScreenScraperSearchCandidates(multiJson, "Dragon Ball: Sparking! ZERO")
        assertTrue(GameScraper.isUnmistakableCandidate(exact))
        assertEquals("Dragon Ball: Sparking! ZERO", exact.first().second.title)

        val sgdbAmbiguous = GameScraperSearchHelpers.rankSteamGridDbHits(
            listOf(
                SteamGridDbClient.SgdbSearchHit(10, "Dragon Ball FighterZ", "2018"),
                SteamGridDbClient.SgdbSearchHit(20, "DRAGON BALL: Sparking! ZERO", "2024")
            ),
            "dragon ball"
        )
        assertEquals(2, sgdbAmbiguous.size)
        assertFalse(GameScraperSearchHelpers.isUnmistakableCandidate(sgdbAmbiguous))

        val tgdbJson = """
            {"data":{"games":[
              {"id":101,"game_title":"Dragon Ball FighterZ","release_date":"2018-09-28"},
              {"id":102,"game_title":"Dragon Ball: Sparking! ZERO","release_date":"2024-10-11"}
            ]}}
        """.trimIndent()
        val tgdbAmbiguous = GameScraperSearchHelpers.parseTheGamesDbSearchCandidates(tgdbJson, "dragon ball") { _, _ -> ScrapedGameData() }
        assertEquals(2, tgdbAmbiguous.size)
        assertFalse(GameScraperSearchHelpers.isUnmistakableCandidate(tgdbAmbiguous))
        assertEquals(
            "downloaded_media/snes/covers/Super_Metroid.png",
            GameHubStorage.resolveMediaRelativePath("snes", GameHubStorage.MEDIA_COVERS, "Super:Metroid", ".PNG")
        )
        assertEquals(
            "downloaded_media/androidgames/manuals/Stardew Valley.pdf",
            GameHubStorage.resolveMediaRelativePath("android", GameHubStorage.MEDIA_MANUALS, "Stardew Valley", ".PDF")
        )
    }

    @Test
    fun gameLibraryUtils_formatsPlayTimeAndNormalizesMetadata() {
        assertEquals("0m", GameLibraryUtils.formatPlayTime(0L))
        assertEquals("< 1m", GameLibraryUtils.formatPlayTime(42L))
        assertEquals("15m", GameLibraryUtils.formatPlayTime(15 * 60L))
        assertEquals("2h", GameLibraryUtils.formatPlayTime(2 * 3600L))
        assertEquals("2h 35m", GameLibraryUtils.formatPlayTime(2 * 3600L + 35 * 60L))

        assertEquals("1998", GameLibraryUtils.extractYear("19981121T000000"))
        assertEquals("2001", GameLibraryUtils.extractYear("2001-09-14"))
        assertNull(GameLibraryUtils.extractYear("unknown"))

        assertEquals(0.9f, GameLibraryUtils.normalizeRating(0.9f)!!, 0.001f)
        assertEquals(0.8f, GameLibraryUtils.normalizeRating(4.0f)!!, 0.001f)
        assertEquals(0.85f, GameLibraryUtils.normalizeRating(17f)!!, 0.001f)
        assertEquals(0.75f, GameLibraryUtils.normalizeRating(75f)!!, 0.001f)
        assertNull(GameLibraryUtils.normalizeRating(0f))
    }

    @Test
    fun gameScraper_parsesScreenScraperJsonAndBuildsLibretroFallback() {
        val ssJson = """
            {
              "response": {
                "jeu": {
                  "noms": [
                    { "region": "jp", "text": "Super Metroid JP" },
                    { "region": "us", "text": "Super Metroid" }
                  ],
                  "synopsis": [
                    { "langue": "en", "text": "English synopsis" },
                    { "langue": "es", "text": "Sinopsis en español" }
                  ],
                  "developpeur": { "text": "Nintendo" },
                  "editeur": { "text": "Nintendo" },
                  "joueurs": { "text": "1" },
                  "note": { "text": "19" },
                  "dates": [
                    { "region": "us", "text": "1994-04-18" }
                  ],
                  "genres": [
                    { "noms": [ { "langue": "es", "text": "Aventura" }, { "langue": "en", "text": "Adventure" } ] }
                  ],
                  "medias": [
                    { "type": "box-2D", "region": "us", "url": "https://ss.example/box2d.png" },
                    { "type": "ss", "region": "wor", "url": "https://ss.example/ss.png" },
                    { "type": "fanart", "region": "wor", "url": "https://ss.example/fanart.jpg" },
                    { "type": "wheel-hd", "region": "us", "url": "https://ss.example/marquee.png" },
                    { "type": "support-2D", "region": "us", "url": "https://ss.example/cart.png" }
                  ]
                }
              }
            }
        """.trimIndent()

        val parsed = GameScraper.parseScreenScraperResponse(ssJson, preferredLang = "es")
        assertNotNull(parsed)
        assertEquals("Super Metroid", parsed!!.title)
        assertEquals("Sinopsis en español", parsed.description)
        assertEquals("Nintendo", parsed.developer)
        assertEquals("Aventura", parsed.genre)
        assertEquals("1994", parsed.releaseYear)
        assertEquals(0.95f, parsed.rating!!, 0.001f)
        assertEquals("https://ss.example/box2d.png", parsed.coverUrl)
        assertEquals("https://ss.example/ss.png", parsed.screenshotUrl)
        assertEquals("https://ss.example/fanart.jpg", parsed.fanartUrl)
        assertEquals("https://ss.example/marquee.png", parsed.marqueeUrl)
        assertEquals("https://ss.example/cart.png", parsed.physicalMediaUrl)

        val fallback = GameScraper.buildLibretroFallback(
            "Nintendo - Super Nintendo Entertainment System",
            GameEntry(
                id = "rom:snes:1",
                title = "Super Metroid (USA)",
                cleanTitle = "Super Metroid",
                systemId = "snes",
                fileName = "Super Metroid (USA).sfc"
            )
        )
        assertTrue(fallback.coverUrl!!.contains("raw.githubusercontent.com/libretro-thumbnails"))
        assertEquals(
            "Ace Attorney (Europe).png",
            GameScraper.pickBestLibretroMatch(
                listOf("Ace Attorney (Japan).png", "Ace Attorney (USA).png", "Ace Attorney (Europe).png"),
                preferredRegion = "eu"
            )
        )
        assertEquals(
            "castlevania dawn of sorrow",
            GameScraper.normalizeMatchKey("Castlevania - Dawn of Sorrow (D-Pad patched)")
        )
        assertEquals(
            "pokemon platinum version",
            GameScraper.normalizeMatchKey("Pokémon Platinum Version (USA)")
        )
        assertTrue(fallback.coverUrl!!.contains("Named_Boxarts"))
        assertTrue(fallback.screenshotUrl!!.contains("Named_Snaps"))
    }

    @Test
    fun retroAchievements_parsesApiResponsesAndComputesNormalizedHashes() {
        assertEquals(1446, RetroAchievementsService.parseGameIdResponse("""{"Success":true,"GameID":1446}"""))
        assertNull(RetroAchievementsService.parseGameIdResponse("""{"Success":true,"GameID":0}"""))

        val raJson = """
            {
              "ID": 1446,
              "Title": "Super Metroid",
              "ImageIcon": "/Images/012345.png",
              "NumAchievements": 4,
              "NumAwardedToUser": 2,
              "NumAwardedToUserHardcore": 2,
              "Achievements": {
                "101": {
                  "ID": 101,
                  "Title": "First Morph",
                  "Description": "Collect the Morph Ball",
                  "Points": 5,
                  "BadgeName": "11111",
                  "type": "win_condition",
                  "DateEarned": "2025-02-01 12:00:00",
                  "DateEarnedHardcore": "2025-02-01 12:00:00"
                },
                "102": {
                  "ID": 102,
                  "Title": "Ridley Defeated",
                  "Description": "Defeat Ridley in Norfair",
                  "Points": 25,
                  "BadgeName": "22222"
                }
              }
            }
        """.trimIndent()

        val summary = RetroAchievementsService.parseGameProgressJson(raJson)
        assertNotNull(summary)
        assertEquals(1446, summary!!.gameId)
        assertEquals("Super Metroid", summary.title)
        assertEquals("https://media.retroachievements.org/Images/012345.png", summary.iconUrl)
        assertEquals(2, summary.numAwarded)
        assertEquals(4, summary.numTotal)
        assertEquals(50, summary.completionPercent)
        assertEquals(5, summary.pointsEarned)
        assertEquals(30, summary.pointsTotal)
        assertTrue(summary.isHardcore)
        assertTrue(summary.isBeatenOrCompleted)
        assertEquals(2, summary.achievements.size)
        assertTrue(summary.achievements.first().earned)
        assertFalse(summary.achievements.last().earned)

        // NES iNES header stripping produces the same MD5 as headerless ROM
        val payload = byteArrayOf(1, 2, 3, 4, 5, 6, 7, 8)
        val inesHeader = byteArrayOf('N'.code.toByte(), 'E'.code.toByte(), 'S'.code.toByte(), 0x1A, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0)
        val hashWithHeader = RetroAchievementsService.computeRaCompatibleMd5(
            ByteArrayInputStream(inesHeader + payload),
            GameSystem.NES.id
        )
        val hashWithoutHeader = RetroAchievementsService.computeRaCompatibleMd5(
            ByteArrayInputStream(payload),
            GameSystem.NES.id
        )
        assertEquals(hashWithoutHeader, hashWithHeader)
    }

    @Test
    fun sortGamesAlphabetically_supportsFavoritesFirst() {
        val g1 = GameEntry(id = "1", title = "Zelda", cleanTitle = "Zelda", systemId = "snes", fileName = "z.sfc", isFavorite = true)
        val g2 = GameEntry(id = "2", title = "Aladdin", cleanTitle = "Aladdin", systemId = "snes", fileName = "a.sfc", isFavorite = false)
        val g3 = GameEntry(id = "3", title = "Chrono Trigger", cleanTitle = "Chrono Trigger", systemId = "snes", fileName = "c.sfc", isFavorite = true)
        val g4 = GameEntry(id = "4", title = "Mario", cleanTitle = "Mario", systemId = "snes", fileName = "m.sfc", isFavorite = false)

        val alphaOnly = GameLibraryUtils.sortGamesAlphabetically(listOf(g1, g2, g3, g4), favoritesFirst = false)
        assertEquals(listOf("Aladdin", "Chrono Trigger", "Mario", "Zelda"), alphaOnly.map { it.cleanTitle })

        val favFirst = GameLibraryUtils.sortGamesAlphabetically(listOf(g1, g2, g3, g4), favoritesFirst = true)
        assertEquals(listOf("Chrono Trigger", "Zelda", "Aladdin", "Mario"), favFirst.map { it.cleanTitle })
    }

    @Test
    fun customCollections_serializeAndDeserializeRoundTrip() {
        val cols = listOf(
            GameCollection(id = "c1", name = "RPG Classics", gameIds = setOf("rom:snes:1", "rom:psx:2")),
            GameCollection(id = "c2", name = "Co-op", gameIds = emptySet())
        )
        val json = GameLibraryRepository.serializeCollectionsJson(cols)
        val restored = GameLibraryRepository.parseCollectionsJson(json)
        assertEquals(2, restored.size)
        assertEquals("RPG Classics", restored[0].name)
        assertEquals(setOf("rom:snes:1", "rom:psx:2"), restored[0].gameIds)
        assertEquals("Co-op", restored[1].name)
        assertTrue(restored[1].gameIds.isEmpty())
    }

    @Test
    fun slideshowUrisAndViewMode_behaveAsExpected() {
        val gamesWithShots = listOf(
            GameEntry(id = "1", title = "A", cleanTitle = "A", systemId = "snes", fileName = "a.sfc", coverUri = "c1", screenshotUri = "s1", fanartUri = "f1"),
            GameEntry(id = "2", title = "B", cleanTitle = "B", systemId = "snes", fileName = "b.sfc", coverUri = "c2", screenshotUri = "s2")
        )
        assertEquals(listOf("s1", "f1", "s2"), GameLibraryUtils.collectSlideshowUris(gamesWithShots))

        val gamesOnlyCovers = listOf(
            GameEntry(id = "1", title = "A", cleanTitle = "A", systemId = "snes", fileName = "a.sfc", coverUri = "c1")
        )
        assertEquals(listOf("c1"), GameLibraryUtils.collectSlideshowUris(gamesOnlyCovers))

        assertEquals(GameHubViewMode.GRID, GameHubViewMode.fromName("GRID"))
        assertEquals(GameHubViewMode.LIST, GameHubViewMode.fromName("list"))
        assertEquals(GameHubViewMode.CAROUSEL, GameHubViewMode.fromName("unknown"))
    }

    @Test
    fun pocketHubStorage_preservesLegacyGameHubFolderWhenNonEmpty() {
        val tempRoot = java.nio.file.Files.createTempDirectory("pockethub_test").toFile()
        try {
            // Fresh install resolves to PocketHub
            val fresh = GameHubStorage.resolveDefaultRootDir(tempRoot)
            assertEquals("PocketHub", fresh.name)

            // Existing non-empty legacy GameHub folder is preserved for backward compatibility
            val legacy = java.io.File(tempRoot, "GameHub").apply { mkdirs() }
            java.io.File(legacy, "marker.json").writeText("{}")
            val resolvedLegacy = GameHubStorage.resolveDefaultRootDir(tempRoot)
            assertEquals("GameHub", resolvedLegacy.name)
        } finally {
            tempRoot.deleteRecursively()
        }
    }

    @Test
    fun pocketHubLaunchEntrypoints_existInCommandsAndGestures() {
        assertEquals(
            com.pocketlauncher.input.GamepadAction.OPEN_POCKET_HUB,
            com.pocketlauncher.input.GamepadCommand.OPEN_POCKET_HUB.action
        )
        assertTrue(com.pocketlauncher.input.GamepadCommand.OPEN_POCKET_HUB.isUserAssignable)
        assertTrue(com.pocketlauncher.data.SwipeDownAction.POCKET_HUB in com.pocketlauncher.data.SwipeDownAction.entries)
    }

    @Test
    fun dockSpecialRef_andEsDeThemeSystemResolution_workAsExpected() {
        val hubRef = com.pocketlauncher.data.DockSpecialRef.pocketHub("Pocket Hub")
        assertTrue(com.pocketlauncher.data.DockSpecialRef.isPocketHub(hubRef))
        assertTrue(com.pocketlauncher.data.DockSpecialRef.isSpecial(hubRef))

        val smartRef = com.pocketlauncher.data.DockSpecialRef.smartFolder(com.pocketlauncher.data.AppCategory.GAMES, "Games")
        assertTrue(com.pocketlauncher.data.DockSpecialRef.isSmartFolder(smartRef))
        assertEquals(com.pocketlauncher.data.AppCategory.GAMES, com.pocketlauncher.data.DockSpecialRef.parseSmartCategory(smartRef))

        val pairRef = com.pocketlauncher.data.DockSpecialRef.pocketPair("pkg.a/A", "pkg.b/B", "A + B")
        assertTrue(com.pocketlauncher.data.DockSpecialRef.isPocketPair(pairRef))
        assertEquals("pkg.a/A" to "pkg.b/B", com.pocketlauncher.data.DockSpecialRef.parsePairKeys(pairRef))

        assertEquals("snes", EsDeThemeLoader.resolveThemeSystemId("snes"))
        assertEquals("psx", EsDeThemeLoader.resolveThemeSystemId("ps1"))
        assertEquals("android", EsDeThemeLoader.resolveThemeSystemId("android"))
    }

    @Test
    fun esDeThemeLoader_extractsZipArchiveAndNormalizesThemeName() {
        val tempRoot = java.nio.file.Files.createTempDirectory("esde_zip_test").toFile()
        try {
            val baos = java.io.ByteArrayOutputStream()
            java.util.zip.ZipOutputStream(baos).use { zos ->
                zos.putNextEntry(java.util.zip.ZipEntry("art-book-next-es-de-main/_inc/systems/logos/snes.svg"))
                zos.write("<svg></svg>".toByteArray())
                zos.closeEntry()
                zos.putNextEntry(java.util.zip.ZipEntry("art-book-next-es-de-main/_inc/systems/backgrounds/snes.jpg"))
                zos.write(byteArrayOf(1, 2, 3, 4))
                zos.closeEntry()
            }
            val importedName = EsDeThemeLoader.extractThemeZipToDir(
                ByteArrayInputStream(baos.toByteArray()),
                tempRoot,
                "fallback"
            )
            assertEquals("art-book-next-es-de", importedName)
            val dest = java.io.File(tempRoot, importedName)
            assertTrue(java.io.File(dest, "_inc/systems/logos/snes.svg").isFile)
            assertTrue(java.io.File(dest, "_inc/systems/backgrounds/snes.jpg").isFile)
        } finally {
            tempRoot.deleteRecursively()
        }
    }

    @Test
    fun esDeThemeLoader_matchesVariantLogoFoldersAndAutoCollections() {
        assertTrue(EsDeThemeLoader.isLogoFolderName("logo-white"))
        assertTrue(EsDeThemeLoader.isLogoFolderName("logos-color"))
        assertTrue(EsDeThemeLoader.isLogoFolderName("system-logos"))
        assertTrue(EsDeThemeLoader.isBackgroundFolderName("background-art"))
        assertEquals("all", EsDeThemeLoader.resolveThemeSystemId("auto-allgames"))
        assertEquals("favorites", EsDeThemeLoader.resolveThemeSystemId("auto-favorites"))
        assertEquals("recents", EsDeThemeLoader.resolveThemeSystemId("auto-lastplayed"))
        assertEquals("android", EsDeThemeLoader.resolveThemeSystemId("androidgames"))
    }

    @Test
    fun esDeThemeLoader_parsesBackgroundSubsetsFromThemeXml() {
        val tempDir = java.nio.file.Files.createTempDirectory("esde_subsets_test").toFile()
        try {
            java.io.File(tempDir, "theme.xml").writeText(
                """
                <theme>
                  <subset name="background-art" displayName="Art Style: ">
                    <include name="blue" displayName="Blue Goo">./_inc/subsets/backgrounds/background-art-blue.xml</include>
                  </subset>
                </theme>
                """.trimIndent()
            )
            val subDir = java.io.File(tempDir, "_inc/subsets/backgrounds").apply { mkdirs() }
            java.io.File(subDir, "background-art-blue.xml").writeText(
                """
                <theme>
                  <view name="system">
                    <image name="staticBackground" extra="true">
                      <path>./_inc/systems/default/fullscreen-blue.png</path>
                    </image>
                  </view>
                </theme>
                """.trimIndent()
            )
            val defDir = java.io.File(tempDir, "_inc/systems/default").apply { mkdirs() }
            java.io.File(defDir, "fullscreen-blue.png").writeBytes(ByteArray(12_000) { 1 })

            val variants = EsDeThemeLoader.parseBackgroundSubsets(tempDir)
            assertEquals(1, variants.size)
            assertEquals("blue", variants[0].id)
            assertEquals("Blue Goo", variants[0].displayName)
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun retroAchievements_matchesConsoleGameListByNormalizedTitle() {
        val json = """
            [
              {"ID": 1001, "Title": "Castlevania: Dawn of Sorrow"},
              {"ID": 1002, "Title": "~Hack~ Castlevania: Dawn of Sorrow Definitive"},
              {"ID": 1003, "Title": "Pokemon Platinum Version"},
              {"ID": 1004, "Title": "~Hack~ Pokémon Unbound"}
            ]
        """.trimIndent()
        val list = RetroAchievementsService.parseConsoleGameListJson(json)
        assertEquals(1001, RetroAchievementsService.matchGameIdByTitle("Castlevania - Dawn of Sorrow (D-Pad patched)", list))
        assertEquals(1003, RetroAchievementsService.matchGameIdByTitle("Pokemon Platinum", list))
        assertEquals(1004, RetroAchievementsService.matchGameIdByTitle("Pokemon Unbound v2.1.1.1", list))
    }

    @Test
    fun gameScraper_parsesTheGamesDbJsonResponse() {
        val json = """
            {
              "data": {
                "games": [
                  {
                    "id": 4242,
                    "game_title": "Chrono Trigger",
                    "release_date": "1995-03-11",
                    "players": 1,
                    "overview": "A classic time-travel RPG."
                  }
                ]
              },
              "include": {
                "boxart": {
                  "base_url": { "large": "https://cdn.thegamesdb.net/images/large/" },
                  "data": {
                    "4242": [
                      { "type": "boxart", "side": "front", "filename": "boxart/front/4242.jpg" },
                      { "type": "fanart", "side": "", "filename": "fanart/4242.jpg" },
                      { "type": "clearlogo", "side": "", "filename": "clearlogo/4242.png" }
                    ]
                  }
                }
              }
            }
        """.trimIndent()
        val parsed = GameScraper.parseTheGamesDbResponse(json, "Chrono Trigger")
        assertNotNull(parsed)
        assertEquals("Chrono Trigger", parsed!!.title)
        assertEquals("A classic time-travel RPG.", parsed.description)
        assertEquals("1995", parsed.releaseYear)
        assertEquals("1", parsed.players)
        assertEquals("https://cdn.thegamesdb.net/images/large/boxart/front/4242.jpg", parsed.coverUrl)
        assertEquals("https://cdn.thegamesdb.net/images/large/fanart/4242.jpg", parsed.fanartUrl)
        assertEquals("https://cdn.thegamesdb.net/images/large/clearlogo/4242.png", parsed.marqueeUrl)
    }

    @Test
    fun esDeThemeLoader_classifiesCarouselStaticImageAsLogosNotBackgrounds() {
        val tempTheme = java.nio.file.Files.createTempDirectory("iisu_theme_test").toFile()
        try {
            val artworkDir = java.io.File(tempTheme, "_inc/systems/artwork").apply { mkdirs() }
            java.io.File(artworkDir, "gba.webp").writeBytes(ByteArray(12_000))
            java.io.File(artworkDir, "snes.webp").writeBytes(ByteArray(12_000))
            java.io.File(artworkDir, "n64.svg").writeText("<svg/>")
            java.io.File(artworkDir, "n64dd.svg").writeText("<svg/>")
            java.io.File(artworkDir, "auto-allgames.webp").writeBytes(ByteArray(12_000))
            val imagesDir = java.io.File(tempTheme, "_inc/images").apply { mkdirs() }
            java.io.File(imagesDir, "space.png").writeBytes(ByteArray(256))
            java.io.File(imagesDir, "fundo_bolinhas.png").writeBytes(ByteArray(12_000))
            val hiddenShots = java.io.File(tempTheme, ".screenshots").apply { mkdirs() }
            java.io.File(hiddenShots, "dark-system.jpg").writeBytes(ByteArray(20_000))

            java.io.File(tempTheme, "theme.xml").writeText(
                """
                <theme>
                  <variables>
                    <spacerImage>./_inc/images/space.png</spacerImage>
                    <artworkFolder>./_inc/systems/artwork/${'$'}{system.theme}.webp</artworkFolder>
                  </variables>
                  <view name="system,gamelist">
                    <image name="system-background">
                      <size>1 1</size>
                      <path>${'$'}{spacerImage}</path>
                      <tile>true</tile>
                    </image>
                  </view>
                  <view name="system">
                    <image name="system-background-bolinhas">
                      <size>1 1</size>
                      <path>./_inc/images/fundo_bolinhas.png</path>
                      <tile>true</tile>
                    </image>
                    <carousel name="system-carousel">
                      <staticImage>${'$'}{artworkFolder}</staticImage>
                    </carousel>
                  </view>
                </theme>
                """.trimIndent()
            )

            val assets = EsDeThemeLoader.scanLocalThemeDir(tempTheme)
            assertTrue(assets.systemLogos.containsKey("gba"))
            assertTrue(assets.systemLogos.containsKey("snes"))
            assertTrue(assets.systemLogos["n64"]?.endsWith("/n64.svg") == true)
            assertTrue(assets.systemLogos.containsKey("all"))
            assertTrue(assets.systemBackgrounds.isEmpty())
            assertEquals(null, assets.defaultBackgroundUri)
            assertEquals(null, assets.resolveBackgroundUri(null, "gba"))
        } finally {
            tempTheme.deleteRecursively()
        }
    }

    @Test
    fun esDeThemeLoader_parsesColorSchemeBackgroundArtPathVariantsWithoutPollutingSystemBgs() {
        val tempTheme = java.nio.file.Files.createTempDirectory("canvas_theme_test").toFile()
        try {
            val wallpapersDir = java.io.File(tempTheme, "wallpapers").apply { mkdirs() }
            java.io.File(wallpapersDir, "dark.webp").writeBytes(ByteArray(16_000))
            java.io.File(wallpapersDir, "snes.webp").writeBytes(ByteArray(16_000))
            java.io.File(wallpapersDir, "neon.webp").writeBytes(ByteArray(16_000))

            java.io.File(tempTheme, "capabilities.xml").writeText(
                """
                <themeCapabilities>
                  <colorScheme name="dark-capsule"><label>[Capsule] Dark</label></colorScheme>
                  <colorScheme name="snes-capsule"><label>[Capsule] SNES</label></colorScheme>
                </themeCapabilities>
                """.trimIndent()
            )
            java.io.File(tempTheme, "colors.xml").writeText(
                """
                <theme>
                  <colorScheme name="dark,dark-capsule">
                    <variables><backgroundArtPath>./wallpapers/dark</backgroundArtPath></variables>
                  </colorScheme>
                  <colorScheme name="snes,snes-capsule">
                    <variables><backgroundArtPath>./wallpapers/snes</backgroundArtPath></variables>
                  </colorScheme>
                  <colorScheme name="neon">
                    <variables><backgroundArtPath>./wallpapers/neon</backgroundArtPath></variables>
                  </colorScheme>
                </theme>
                """.trimIndent()
            )
            java.io.File(tempTheme, "theme.xml").writeText(
                """
                <theme>
                  <include>./colors.xml</include>
                </theme>
                """.trimIndent()
            )

            val assets = EsDeThemeLoader.scanLocalThemeDir(tempTheme)
            assertEquals(3, assets.backgroundVariants.size)
            assertEquals(listOf("dark", "snes", "neon"), assets.backgroundVariants.map { it.id })
            assertEquals("Dark", assets.backgroundVariants[0].displayName)
            assertEquals("SNES", assets.backgroundVariants[1].displayName)
            assertEquals("Neon", assets.backgroundVariants[2].displayName)
            assertTrue(assets.systemBackgrounds.isEmpty())
            assertTrue(assets.resolveBackgroundUri("neon", "snes")?.endsWith("/neon.webp") == true)
        } finally {
            tempTheme.deleteRecursively()
        }
    }

    @Test
    fun familyAlphaComparatorAndInsertionReorder_workDeterministically() {
        val sample = listOf(GameSystem.PSP, GameSystem.DREAMCAST, GameSystem.SNES, GameSystem.GBA, GameSystem.PSX, GameSystem.MEGADRIVE)
        val sorted = sample.sortedWith(GameSystem.FAMILY_ALPHA_COMPARATOR)
        assertEquals(
            listOf(GameSystem.GBA, GameSystem.SNES, GameSystem.PSX, GameSystem.PSP, GameSystem.DREAMCAST, GameSystem.MEGADRIVE),
            sorted
        )

        val list = listOf("A", "B", "C", "D", "E")
        assertEquals(listOf("A", "C", "D", "B", "E"), com.pocketlauncher.ui.games.GameHubNavigation.reorderByInsertion(list, 1, 3))
        assertEquals(listOf("A", "D", "B", "C", "E"), com.pocketlauncher.ui.games.GameHubNavigation.reorderByInsertion(list, 3, 1))
    }

    @Test
    fun recentGames_cappedAtFifteenAndSortedMostRecentFirst() {
        val games = (1..20).map { i ->
            GameEntry(
                id = "g$i",
                systemId = GameSystem.GBA.id,
                title = "Game $i",
                cleanTitle = "Game $i",
                romUri = "content://rom/$i",
                fileName = "game$i.gba",
                lastPlayedMs = if (i == 20) 0L else i * 1000L
            )
        }
        val recents = com.pocketlauncher.ui.games.GameHubNavigation.recentGames(games)
        assertEquals(15, recents.size)
        assertEquals("g19", recents.first().id)
        assertEquals("g5", recents.last().id)
        val ids = com.pocketlauncher.ui.games.GameHubNavigation.recentGameIds(games)
        assertEquals(15, ids.size)
        assertTrue("g19" in ids)
        assertFalse("g4" in ids)
        assertFalse("g20" in ids)
    }

    @Test
    fun dynamicSearch_showsRecentsUnderTwoCharsAndFiltersDiacriticsFromTwoChars() {
        val g1 = GameEntry(
            id = "pkmn",
            systemId = GameSystem.GBA.id,
            title = "Pokémon Emerald",
            cleanTitle = "Pokémon Emerald",
            romUri = "content://rom/pkmn",
            fileName = "pkmn.gba",
            lastPlayedMs = 5000L
        )
        val g2 = GameEntry(
            id = "mario",
            systemId = GameSystem.SNES.id,
            title = "Super Mario World",
            cleanTitle = "Super Mario World",
            romUri = "content://rom/mario",
            fileName = "mario.sfc",
            lastPlayedMs = 9000L
        )
        val g3 = GameEntry(
            id = "zelda",
            systemId = GameSystem.N64.id,
            title = "The Legend of Zelda",
            cleanTitle = "The Legend of Zelda",
            romUri = "content://rom/zelda",
            fileName = "zelda.z64",
            lastPlayedMs = 0L
        )
        val pool = listOf(g1, g2, g3)

        // < 2 chars -> recent games ordered most-recent-first
        assertEquals(listOf("mario", "pkmn"), com.pocketlauncher.ui.games.GameHubNavigation.searchGames(pool, "").map { it.id })
        assertEquals(listOf("mario", "pkmn"), com.pocketlauncher.ui.games.GameHubNavigation.searchGames(pool, "p").map { it.id })

        // >= 2 chars -> diacritic-insensitive title and system search
        assertEquals(listOf("pkmn"), com.pocketlauncher.ui.games.GameHubNavigation.searchGames(pool, "pokemon").map { it.id })
        assertEquals(listOf("mario"), com.pocketlauncher.ui.games.GameHubNavigation.searchGames(pool, "snes").map { it.id })
        assertEquals(listOf("zelda"), com.pocketlauncher.ui.games.GameHubNavigation.searchGames(pool, "ze").map { it.id })
    }

    @Test
    fun retroAchievementsSummary_completedFlagReflectsBeatenOrMastered() {
        val beaten = RetroAchievementsSummary(
            gameId = 1, title = "G1", iconUrl = null, numAwarded = 5, numAwardedHardcore = 5,
            numTotal = 10, pointsEarned = 50, pointsTotal = 100, completionPercent = 50, highestAwardKind = "beaten"
        )
        val mastered = RetroAchievementsSummary(
            gameId = 2, title = "G2", iconUrl = null, numAwarded = 10, numAwardedHardcore = 10,
            numTotal = 10, pointsEarned = 100, pointsTotal = 100, completionPercent = 100, highestAwardKind = "mastered"
        )
        val inProgress = RetroAchievementsSummary(
            gameId = 3, title = "G3", iconUrl = null, numAwarded = 3, numAwardedHardcore = 0,
            numTotal = 10, pointsEarned = 30, pointsTotal = 100, completionPercent = 30, highestAwardKind = null
        )
        assertTrue(beaten.isBeatenOrCompleted)
        assertTrue(mastered.isBeatenOrCompleted)
        assertFalse(inProgress.isBeatenOrCompleted)
    }

    @Test
    fun alphabeticalBucketAndJumpIndex_normalizeDiacriticsAndLandOnFirstOfBucket() {
        assertEquals('E', com.pocketlauncher.ui.games.GameHubNavigation.alphabeticalBucket("Élite Beat Agents"))
        assertEquals('P', com.pocketlauncher.ui.games.GameHubNavigation.alphabeticalBucket("pokémon Emerald"))
        assertEquals('#', com.pocketlauncher.ui.games.GameHubNavigation.alphabeticalBucket("007 GoldenEye"))
        assertEquals('#', com.pocketlauncher.ui.games.GameHubNavigation.alphabeticalBucket("  "))

        val games = listOf(
            "007 Nightfire",
            "Advance Wars",
            "Aladdin",
            "Élite",
            "Metroid Fusion",
            "Metroid Zero Mission",
            "Pokémon Emerald",
            "Zelda Minish Cap"
        ).mapIndexed { i, t ->
            GameEntry(
                id = "g$i",
                systemId = GameSystem.GBA.id,
                title = t,
                cleanTitle = t,
                romUri = "content://rom/$i",
                fileName = "g$i.gba"
            )
        }

        // Forward jumps land on first game of the next distinct letter
        assertEquals(1, com.pocketlauncher.ui.games.GameHubNavigation.nextAlphabeticalJumpIndex(games, 0, forward = true)) // # -> A
        assertEquals(3, com.pocketlauncher.ui.games.GameHubNavigation.nextAlphabeticalJumpIndex(games, 1, forward = true)) // A -> E
        assertEquals(4, com.pocketlauncher.ui.games.GameHubNavigation.nextAlphabeticalJumpIndex(games, 3, forward = true)) // E -> M
        assertEquals(6, com.pocketlauncher.ui.games.GameHubNavigation.nextAlphabeticalJumpIndex(games, 4, forward = true)) // M -> P
        assertEquals(7, com.pocketlauncher.ui.games.GameHubNavigation.nextAlphabeticalJumpIndex(games, 6, forward = true)) // P -> Z
        assertEquals(7, com.pocketlauncher.ui.games.GameHubNavigation.nextAlphabeticalJumpIndex(games, 7, forward = true)) // Z -> Z

        // Backward jumps land on first game of current letter (if mid-letter), else first game of previous letter
        assertEquals(4, com.pocketlauncher.ui.games.GameHubNavigation.nextAlphabeticalJumpIndex(games, 5, forward = false)) // 2nd M -> 1st M
        assertEquals(3, com.pocketlauncher.ui.games.GameHubNavigation.nextAlphabeticalJumpIndex(games, 4, forward = false)) // 1st M -> E
        assertEquals(1, com.pocketlauncher.ui.games.GameHubNavigation.nextAlphabeticalJumpIndex(games, 3, forward = false)) // E -> 1st A
        assertEquals(0, com.pocketlauncher.ui.games.GameHubNavigation.nextAlphabeticalJumpIndex(games, 1, forward = false)) // 1st A -> #
        assertEquals(0, com.pocketlauncher.ui.games.GameHubNavigation.nextAlphabeticalJumpIndex(games, 0, forward = false)) // # -> #

        // ZL/ZR edge jumps
        assertEquals(0, com.pocketlauncher.ui.games.GameHubNavigation.jumpToEdgeIndex(games.size, toEnd = false))
        assertEquals(7, com.pocketlauncher.ui.games.GameHubNavigation.jumpToEdgeIndex(games.size, toEnd = true))
        assertEquals(0, com.pocketlauncher.ui.games.GameHubNavigation.jumpToEdgeIndex(0, toEnd = true))
    }

    @Test
    fun collectSlideshowUris_placesFeaturedGameArtworkFirstWithoutDuplicates() {
        val g1 = GameEntry(
            id = "snes_1",
            systemId = "snes",
            title = "Chrono Trigger",
            cleanTitle = "Chrono Trigger",
            romUri = "content://rom/1",
            fileName = "ct.sfc",
            screenshotUri = "file:///shot1.png",
            fanartUri = "file:///fan1.png"
        )
        val g2 = GameEntry(
            id = "snes_2",
            systemId = "snes",
            title = "Super Metroid",
            cleanTitle = "Super Metroid",
            romUri = "content://rom/2",
            fileName = "sm.sfc",
            screenshotUri = "file:///shot2.png",
            fanartUri = "file:///fan2.png"
        )
        val uris = GameLibraryUtils.collectSlideshowUris(
            games = listOf(g1, g2),
            featuredGameId = "snes_2"
        )
        assertEquals("file:///fan2.png", uris.first())
        assertEquals(uris.distinct(), uris)
        assertTrue(uris.contains("file:///shot1.png"))
        assertTrue(uris.contains("file:///shot2.png"))
    }

    @Test
    fun searchGames_matchesPunctuationSeparatedAndMultiTokenQueries() {
        val black = GameEntry(
            id = "nds_black",
            systemId = "nds",
            title = "Pokémon - Black Version",
            cleanTitle = "Pokémon - Black Version",
            romUri = "content://rom/black",
            fileName = "black.nds"
        )
        val emerald = GameEntry(
            id = "gba_emerald",
            systemId = "gba",
            title = "Pokémon - Emerald Version",
            cleanTitle = "Pokémon - Emerald Version",
            romUri = "content://rom/emerald",
            fileName = "emerald.gba"
        )
        val zelda = GameEntry(
            id = "gba_zelda",
            systemId = "gba",
            title = "The Legend of Zelda: The Minish Cap",
            cleanTitle = "The Legend of Zelda: The Minish Cap",
            romUri = "content://rom/zelda",
            fileName = "zelda.gba"
        )
        val pool = listOf(black, emerald, zelda)

        assertEquals(listOf("nds_black"), com.pocketlauncher.ui.games.GameHubNavigation.searchGames(pool, "pokemon black").map { it.id })
        assertEquals(setOf("nds_black", "gba_emerald"), com.pocketlauncher.ui.games.GameHubNavigation.searchGames(pool, "version").map { it.id }.toSet())
        assertEquals(setOf("nds_black", "gba_emerald"), com.pocketlauncher.ui.games.GameHubNavigation.searchGames(pool, "pokemon version").map { it.id }.toSet())
        assertEquals(listOf("nds_black"), com.pocketlauncher.ui.games.GameHubNavigation.searchGames(pool, "pokemon nds").map { it.id })
        assertEquals(listOf("gba_zelda"), com.pocketlauncher.ui.games.GameHubNavigation.searchGames(pool, "zelda minish").map { it.id })
    }

    @Test
    fun filterGames_appliesMetadataStatusAndPlayersFilters() {
        val g1 = GameEntry(
            id = "g1",
            systemId = "snes",
            title = "Chrono Trigger",
            cleanTitle = "Chrono Trigger",
            romUri = "content://rom/1",
            fileName = "ct.sfc",
            genre = "RPG",
            players = "1",
            rating = 0.96f,
            isFavorite = true,
            lastPlayedMs = 2000L
        )
        val g2 = GameEntry(
            id = "g2",
            systemId = "snes",
            title = "Super Mario Kart",
            cleanTitle = "Super Mario Kart",
            romUri = "content://rom/2",
            fileName = "smk.sfc",
            genre = "Racing",
            players = "1-2",
            rating = 0.82f,
            isFavorite = false,
            lastPlayedMs = 1000L
        )
        val g3 = GameEntry(
            id = "g3",
            systemId = "snes",
            title = "Secret of Mana",
            cleanTitle = "Secret of Mana",
            romUri = "content://rom/3",
            fileName = "som.sfc",
            genre = "RPG",
            players = "1-3",
            rating = 0.70f,
            isFavorite = false,
            lastPlayedMs = 0L
        )
        val pool = listOf(g1, g2, g3)
        val recents = setOf("g1", "g2")
        val completed = setOf("g1")

        assertEquals(listOf("Racing", "RPG"), com.pocketlauncher.ui.games.GameHubNavigation.availableGenres(pool))
        assertEquals(
            listOf("g1"),
            com.pocketlauncher.ui.games.GameHubNavigation.filterGames(
                pool,
                com.pocketlauncher.ui.games.GameHubFilterState(genre = "RPG", minRatingStars = 4.5f, completedOnly = true),
                recents,
                completed
            ).map { it.id }
        )
        assertEquals(
            listOf("g2", "g3"),
            com.pocketlauncher.ui.games.GameHubNavigation.filterGames(
                pool,
                com.pocketlauncher.ui.games.GameHubFilterState(players = com.pocketlauncher.ui.games.PlayersFilter.MULTIPLAYER),
                recents,
                completed
            ).map { it.id }
        )
        assertEquals(
            listOf("g2"),
            com.pocketlauncher.ui.games.GameHubNavigation.filterGames(
                pool,
                com.pocketlauncher.ui.games.GameHubFilterState(players = com.pocketlauncher.ui.games.PlayersFilter.MULTIPLAYER, recentOnly = true),
                recents,
                completed
            ).map { it.id }
        )
    }

    @Test
    fun homeButtonPolicyCoversAllFourRulesInDualAndSingleScreen() {
        // 1. Returning from a game launched from PocketHub -> stay on PocketHub on this screen only
        assertEquals(
            PocketHubHomeAction.STAY_CURRENT_PAGE,
            PocketHubHomeButtonPolicy.resolve(
                fromExternal = true,
                isCurrentScreenOnPocketHub = true,
                hasOpenOverlays = false,
                pocketHubEnabled = true,
                isDualScreenActive = true,
                isOppositeScreenResumedInLauncher = true,
                isOppositeScreenOnPocketHub = true
            )
        )

        // 2. Returning from any other external app -> stay on previous Launcher page on this screen only
        assertEquals(
            PocketHubHomeAction.STAY_CURRENT_PAGE,
            PocketHubHomeButtonPolicy.resolve(
                fromExternal = true,
                isCurrentScreenOnPocketHub = false,
                hasOpenOverlays = false,
                pocketHubEnabled = true,
                isDualScreenActive = true,
                isOppositeScreenResumedInLauncher = true,
                isOppositeScreenOnPocketHub = false
            )
        )

        // 3. Pressing Home while inside PocketHub -> return both screens to first Launcher page
        assertEquals(
            PocketHubHomeAction.RETURN_BOTH_TO_FIRST_HOME_PAGE,
            PocketHubHomeButtonPolicy.resolve(
                fromExternal = false,
                isCurrentScreenOnPocketHub = true,
                hasOpenOverlays = false,
                pocketHubEnabled = true,
                isDualScreenActive = true,
                isOppositeScreenResumedInLauncher = true,
                isOppositeScreenOnPocketHub = true
            )
        )

        // 4a. Pressing Home in Launcher with both screens in Launcher and no overlays -> open PocketHub
        assertEquals(
            PocketHubHomeAction.OPEN_POCKET_HUB,
            PocketHubHomeButtonPolicy.resolve(
                fromExternal = false,
                isCurrentScreenOnPocketHub = false,
                hasOpenOverlays = false,
                pocketHubEnabled = true,
                isDualScreenActive = true,
                isOppositeScreenResumedInLauncher = true,
                isOppositeScreenOnPocketHub = false
            )
        )

        // 4b. Pressing Home in Launcher when opposite screen is in an external app -> only go to first page locally
        assertEquals(
            PocketHubHomeAction.GO_FIRST_HOME_PAGE_ONLY,
            PocketHubHomeButtonPolicy.resolve(
                fromExternal = false,
                isCurrentScreenOnPocketHub = false,
                hasOpenOverlays = false,
                pocketHubEnabled = true,
                isDualScreenActive = true,
                isOppositeScreenResumedInLauncher = false,
                isOppositeScreenOnPocketHub = false
            )
        )

        // 4c. Pressing Home in Launcher with an overlay open -> close overlay and go to first page
        assertEquals(
            PocketHubHomeAction.CLOSE_OVERLAYS_AND_GO_FIRST_HOME_PAGE,
            PocketHubHomeButtonPolicy.resolve(
                fromExternal = false,
                isCurrentScreenOnPocketHub = false,
                hasOpenOverlays = true,
                pocketHubEnabled = true,
                isDualScreenActive = true,
                isOppositeScreenResumedInLauncher = true,
                isOppositeScreenOnPocketHub = false
            )
        )

        // 4d. Single-screen / phone mode: Home in Launcher with no overlays -> open PocketHub
        assertEquals(
            PocketHubHomeAction.OPEN_POCKET_HUB,
            PocketHubHomeButtonPolicy.resolve(
                fromExternal = false,
                isCurrentScreenOnPocketHub = false,
                hasOpenOverlays = false,
                pocketHubEnabled = true,
                isDualScreenActive = false,
                isOppositeScreenResumedInLauncher = false,
                isOppositeScreenOnPocketHub = false
            )
        )
    }

    @Test
    fun resetPocketHubSettingsTargetsOnlyPocketHubKeysExceptEnabled() {
        val sampleKeys = setOf(
            "game_hub_enabled",
            "game_hub_roms_uri",
            "game_hub_ra_api_key",
            "game_hub_system_emulators",
            "game_hub_custom_system_order",
            "game_hub_hidden_systems",
            "desktop_grid_columns",
            "dock_apps_primary",
            "theme_color"
        )
        val resettable = com.pocketlauncher.data.LauncherSettings.pocketHubResettableKeys(sampleKeys).toSet()
        assertEquals(
            setOf(
                "game_hub_roms_uri",
                "game_hub_ra_api_key",
                "game_hub_system_emulators",
                "game_hub_custom_system_order",
                "game_hub_hidden_systems"
            ),
            resettable
        )
    }

    @Test
    fun cleanOrphanedMediaDeletesOnlyRemovedRomsMediaAndEmptyDirs() {
        val tempRoot = java.nio.file.Files.createTempDirectory("pockethub_orphans_test").toFile()
        try {
            val snesCovers = java.io.File(tempRoot, "snes/covers").apply { mkdirs() }
            val snesVideos = java.io.File(tempRoot, "snes/videos").apply { mkdirs() }
            val gbaCovers = java.io.File(tempRoot, "gba/covers").apply { mkdirs() }

            val keepCover = java.io.File(snesCovers, "Super Mario World.png").apply { writeText("ok") }
            val orphanCover = java.io.File(snesCovers, "Deleted Game.png").apply { writeText("old") }
            val orphanVideo = java.io.File(snesVideos, "Deleted Game.mp4").apply { writeText("oldvid") }
            val removedSysCover = java.io.File(gbaCovers, "Metroid.png").apply { writeText("old") }

            val validKeys = mapOf("snes" to setOf("super mario world"))
            val cleaned = GameHubStorage.cleanOrphanedMediaInDir(tempRoot, validKeys)

            assertEquals(3, cleaned)
            assertTrue(keepCover.exists())
            assertFalse(orphanCover.exists())
            assertFalse(orphanVideo.exists())
            assertFalse(removedSysCover.exists())
            assertFalse(java.io.File(tempRoot, "gba").exists())
        } finally {
            tempRoot.deleteRecursively()
        }
    }

    @Test
    fun scanOrphanedMediaDetectsEsDeSidecarsNestedSubfoldersAndEmptyDirs() {
        val tempRoot = java.nio.file.Files.createTempDirectory("pockethub_orphans_esde_test").toFile()
        try {
            val snesDir = java.io.File(tempRoot, "snes").apply { mkdirs() }
            val snesCovers = java.io.File(snesDir, "covers").apply { mkdirs() }
            val snesNested = java.io.File(snesCovers, "Translations").apply { mkdirs() }
            val emptySysDir = java.io.File(tempRoot, "atarist").apply { mkdirs() }
            java.io.File(emptySysDir, "covers").mkdirs()
            java.io.File(emptySysDir, "screenshots").mkdirs()

            java.io.File(tempRoot, ".nomedia").writeText("")
            val keepCover = java.io.File(snesCovers, "Super Mario World.png").apply { writeText("keep-bytes") }
            val snesMetaTxt = java.io.File(snesDir, "metadata.txt").apply { writeText("esde") }
            val snesGamelistXml = java.io.File(snesDir, "gamelist.xml").apply { writeText("<xml/>") }
            val snesNestedJson = java.io.File(snesNested, "extra.json").apply { writeText("{}") }
            val snesNestedOrphan = java.io.File(snesNested, "Removed Hack.png").apply { writeText("123456") }
            val emptySysMeta = java.io.File(emptySysDir, "metadata.txt").apply { writeText("meta") }
            val emptySysInfo = java.io.File(emptySysDir, "systeminfo.txt").apply { writeText("info") }

            val validKeys = mapOf("snes" to setOf("super mario world"))
            val (orphans, emptyDirs) = GameHubStorage.scanOrphanedMediaInDir(tempRoot, "downloaded_media", validKeys)

            val orphanPaths = orphans.map { it.relativePath }.toSet()
            assertEquals(6, orphans.size)
            assertTrue("downloaded_media/snes/metadata.txt" in orphanPaths)
            assertTrue("downloaded_media/snes/gamelist.xml" in orphanPaths)
            assertTrue("downloaded_media/snes/covers/Translations/extra.json" in orphanPaths)
            assertTrue("downloaded_media/snes/covers/Translations/Removed Hack.png" in orphanPaths)
            assertTrue("downloaded_media/atarist/metadata.txt" in orphanPaths)
            assertTrue("downloaded_media/atarist/systeminfo.txt" in orphanPaths)
            assertFalse(orphans.any { it.file == keepCover })
            // Translations + atarist/covers + atarist/screenshots + atarist = 4 empty dirs
            assertEquals(4, emptyDirs)
            assertEquals(
                snesMetaTxt.length() + snesGamelistXml.length() + snesNestedJson.length() +
                    snesNestedOrphan.length() + emptySysMeta.length() + emptySysInfo.length(),
                orphans.sumOf { it.sizeBytes }
            )

            val cleaned = GameHubStorage.cleanOrphanedMediaInDir(tempRoot, validKeys)
            assertEquals(6, cleaned)
            assertTrue(keepCover.exists())
            assertFalse(snesNested.exists())
            assertFalse(emptySysDir.exists())
            assertTrue(java.io.File(tempRoot, ".nomedia").exists())
        } finally {
            tempRoot.deleteRecursively()
        }
    }

    @Test
    fun screenScraperParserExtractsVideoUrl() {
        val sampleJson = """
            {
              "response": {
                "jeu": {
                  "noms": [{"region": "us", "text": "Super Metroid"}],
                  "medias": [
                    {"type": "box-2D", "region": "us", "url": "https://screenscraper.fr/box.png"},
                    {"type": "video-normalized", "region": "us", "url": "https://screenscraper.fr/preview.mp4"}
                  ]
                }
              }
            }
        """.trimIndent()
        val parsed = GameScraper.parseScreenScraperResponse(sampleJson, preferredLang = "en", preferredRegion = "us")
        assertNotNull(parsed)
        assertEquals("https://screenscraper.fr/box.png", parsed?.coverUrl)
        assertEquals("https://screenscraper.fr/preview.mp4", parsed?.videoUrl)
    }

    @Test
    fun manualBeatenOverridesRetroAchievementsSummary() {
        val base = GameEntry(
            id = "rom:snes:1",
            title = "Chrono Trigger",
            cleanTitle = "Chrono Trigger",
            systemId = "snes",
            fileName = "Chrono Trigger.sfc"
        )
        val raCompleted = RetroAchievementsSummary(
            gameId = 1,
            title = "Chrono Trigger",
            iconUrl = null,
            numAwarded = 10,
            numAwardedHardcore = 0,
            numTotal = 10,
            pointsEarned = 100,
            pointsTotal = 100,
            completionPercent = 100,
            highestAwardKind = "beaten-softcore"
        )
        assertTrue(base.isBeaten(raCompleted))
        assertFalse(base.isBeaten(null))
        assertTrue(base.copy(manualBeaten = true).isBeaten(null))
        assertFalse(base.copy(manualBeaten = false).isBeaten(raCompleted))
    }

    @Test
    fun metadataJsonRoundTripsTitleModeAndManualBeaten() {
        val meta = mapOf(
            "xmen2p" to LocalGameMetadata(
                baseKey = "xmen2p",
                name = "X-Men",
                rating = 0.8f,
                useFileNameAsTitle = true,
                manualBeaten = true
            )
        )
        val json = GameHubStorage.serializeMetadataJson(meta)
        val parsed = GameHubStorage.parseMetadataJson(json)
        assertEquals(true, parsed["xmen2p"]?.useFileNameAsTitle)
        assertEquals(true, parsed["xmen2p"]?.manualBeaten)
        assertEquals("X-Men", parsed["xmen2p"]?.name)
    }

    @Test
    fun autoRetroArchCoreFallsBackToDefaultCoreAndFormatsLabel() {
        assertEquals(
            "gambatte_libretro_android.so",
            EmulatorCatalog.resolveEffectiveRetroArchCore("com.retroarch.aarch64", "gbc", null)
        )
        assertEquals(
            "mgba_libretro_android.so",
            EmulatorCatalog.resolveEffectiveRetroArchCore("com.retroarch.aarch64", "gbc", "mgba_libretro_android.so")
        )
        assertNull(
            EmulatorCatalog.resolveEffectiveRetroArchCore("org.dolphinemu.dolphinemu", "gc", null)
        )
        assertEquals("mGBA (RetroArch)", EmulatorCatalog.formatRetroArchCoreLabel("mGBA"))
    }

    @Test
    fun gamesViewModeDefaultsResetAndGridColumnsScaleByWidthAndDensity() {
        // Default games view mode is LIST and its pref key is included in PocketHub reset
        assertEquals("LIST", com.pocketlauncher.data.LauncherPrefs().gameHubGamesViewMode)
        val resettable = com.pocketlauncher.data.LauncherSettings.pocketHubResettableKeys(
            setOf("game_hub_enabled", "game_hub_games_view_mode", "game_hub_system_view_mode", "theme_color")
        ).toSet()
        assertTrue("game_hub_games_view_mode" in resettable)

        // Handheld / secondary screen (~500-640dp): strictly distinct 4 / 3 / 2 columns
        assertEquals(4, com.pocketlauncher.ui.games.gameGridColumnsFor(500f, "COMPACT"))
        assertEquals(3, com.pocketlauncher.ui.games.gameGridColumnsFor(500f, "COMFORTABLE"))
        assertEquals(2, com.pocketlauncher.ui.games.gameGridColumnsFor(500f, "LARGE"))
        assertEquals(4, com.pocketlauncher.ui.games.gameGridColumnsFor(630f, "COMPACT"))
        assertEquals(3, com.pocketlauncher.ui.games.gameGridColumnsFor(630f, "COMFORTABLE"))
        assertEquals(2, com.pocketlauncher.ui.games.gameGridColumnsFor(630f, "LARGE"))

        // Wide primary screen (~800dp): 5 / 4 / 3 columns; tablet (~1000dp): 6 / 5 / 4
        assertEquals(5, com.pocketlauncher.ui.games.gameGridColumnsFor(800f, "COMPACT"))
        assertEquals(4, com.pocketlauncher.ui.games.gameGridColumnsFor(800f, "COMFORTABLE"))
        assertEquals(3, com.pocketlauncher.ui.games.gameGridColumnsFor(800f, "LARGE"))
        assertEquals(6, com.pocketlauncher.ui.games.gameGridColumnsFor(1000f, "COMPACT"))
        assertEquals(5, com.pocketlauncher.ui.games.gameGridColumnsFor(1000f, "COMFORTABLE"))
        assertEquals(4, com.pocketlauncher.ui.games.gameGridColumnsFor(1000f, "LARGE"))

        // 2D grid navigation on a 3-column game grid of 8 items
        assertEquals(3, com.pocketlauncher.ui.games.GameHubNavigation.moveGridIndex(0, 8, 3, 1, 0))
        assertEquals(6, com.pocketlauncher.ui.games.GameHubNavigation.moveGridIndex(3, 8, 3, 1, 0))
        assertEquals(7, com.pocketlauncher.ui.games.GameHubNavigation.moveGridIndex(6, 8, 3, 0, 1))
        assertEquals(4, com.pocketlauncher.ui.games.GameHubNavigation.moveGridIndex(7, 8, 3, -1, 0))

        // Android Games always sorts last by default
        val sortedSystems = GameSystem.entries.sortedWith(GameSystem.FAMILY_ALPHA_COMPARATOR)
        assertEquals(GameSystem.ANDROID, sortedSystems.last())
    }

    @Test
    fun pocketHubHomeItemsSupportResizingAndGridPositioning() {
        val gs = com.pocketlauncher.data.HomeItem.GameShortcut(
            id = "gs1",
            gameId = "rom:gba:1",
            systemId = "gba",
            fallbackTitle = "Metroid Fusion",
            page = 0,
            col = 0,
            row = 0
        )
        val sf = com.pocketlauncher.data.HomeItem.GameSystemFolder(
            id = "sf1",
            collectionKey = "sys:gba",
            fallbackLabel = "Game Boy Advance",
            page = 0,
            col = 1,
            row = 0
        )
        val hw = com.pocketlauncher.data.HomeItem.HubWidget(
            id = "hw1",
            widgetType = com.pocketlauncher.data.HubWidgetType.LAST_PLAYED.name,
            page = 0,
            col = 0,
            row = 2
        )

        assertTrue(gs.isResizableTile)
        assertTrue(sf.isResizableTile)
        assertTrue(hw.isResizableTile)
        assertEquals(1 to 1, gs.minResizeSpan())
        assertEquals(2, sf.colSpan)
        assertEquals(2, sf.rowSpan)
        assertEquals(2 to 1, hw.minResizeSpan())

        val resizedGs = gs.withGridPosition(page = 1, col = 2, row = 1, colSpan = 3, rowSpan = 2)
        assertEquals(1, resizedGs.page)
        assertEquals(2, resizedGs.col)
        assertEquals(1, resizedGs.row)
        assertEquals(3, resizedGs.colSpan)
        assertEquals(2, resizedGs.rowSpan)
    }

    @Test
    fun pocketHubTilesSupportDisplacementAndBlockOverlappingResize() {
        val config = com.pocketlauncher.data.GridConfig(columns = 5, rows = 4)
        val shortcut = com.pocketlauncher.data.HomeItem.Shortcut(
            id = "sc1",
            packageName = "com.example.app",
            activityName = "MainActivity",
            label = "App",
            page = 0,
            col = 2,
            row = 0
        )
        val gs = com.pocketlauncher.data.HomeItem.GameShortcut(
            id = "gs1",
            gameId = "rom:gba:1",
            systemId = "gba",
            fallbackTitle = "Metroid Fusion",
            page = 0,
            col = 0,
            row = 0,
            colSpan = 1,
            rowSpan = 1
        )
        val sf = com.pocketlauncher.data.HomeItem.GameSystemFolder(
            id = "sf1",
            collectionKey = "sys:gba",
            fallbackLabel = "GBA",
            page = 0,
            col = 3,
            row = 0,
            colSpan = 2,
            rowSpan = 2
        )
        val hw = com.pocketlauncher.data.HomeItem.HubWidget(
            id = "hw1",
            widgetType = com.pocketlauncher.data.HubWidgetType.RECENTS.name,
            page = 0,
            col = 0,
            row = 2,
            colSpan = 3,
            rowSpan = 2
        )
        val items = listOf(shortcut, gs, sf, hw)

        // Moving GameShortcut onto a regular Shortcut computes a valid displacement
        val disp = com.pocketlauncher.data.HomeGridRepository.computeTemporaryDisplacement(
            items = items,
            movingWidgetId = gs.id,
            page = 0,
            targetCol = 2,
            targetRow = 0,
            colSpan = 1,
            rowSpan = 1,
            config = config
        )
        assertNotNull(disp)
        assertTrue(disp!!.containsKey(shortcut.id))

        // Moving GameShortcut onto a GameSystemFolder or HubWidget is rejected
        assertNull(
            com.pocketlauncher.data.HomeGridRepository.computeTemporaryDisplacement(
                items = items,
                movingWidgetId = gs.id,
                page = 0,
                targetCol = 3,
                targetRow = 0,
                colSpan = 1,
                rowSpan = 1,
                config = config
            )
        )
        assertNull(
            com.pocketlauncher.data.HomeGridRepository.computeTemporaryDisplacement(
                items = items,
                movingWidgetId = hw.id,
                page = 0,
                targetCol = 2,
                targetRow = 1,
                colSpan = 3,
                rowSpan = 2,
                config = config
            )
        )

        // Resizing GameShortcut into empty cell (2x2) is allowed, but expanding into shortcut (3x1) or HubWidget (1x3) is blocked
        assertTrue(
            com.pocketlauncher.data.HomeGridRepository.canPlaceItem(
                items = items,
                movingItemId = gs.id,
                page = 0,
                col = 0,
                row = 0,
                config = config,
                colSpan = 2,
                rowSpan = 2
            )
        )
        assertFalse(
            com.pocketlauncher.data.HomeGridRepository.canPlaceItem(
                items = items,
                movingItemId = gs.id,
                page = 0,
                col = 0,
                row = 0,
                config = config,
                colSpan = 3,
                rowSpan = 1
            )
        )
        assertFalse(
            com.pocketlauncher.data.HomeGridRepository.canPlaceItem(
                items = items,
                movingItemId = gs.id,
                page = 0,
                col = 0,
                row = 0,
                config = config,
                colSpan = 1,
                rowSpan = 3
            )
        )
    }

    @Test
    fun retroAchievementsParsesBothUnlockedAndLockedAndUserSummary() {
        val gameJson = """
            {
              "ID": 777,
              "Title": "Summon Night: Swordcraft Story",
              "ImageIcon": "/Images/012345.png",
              "NumAchievements": 2,
              "NumAwardedToUser": 1,
              "NumAwardedToUserHardcore": 1,
              "Achievements": {
                "101": {
                  "ID": 101,
                  "Title": "First Forge",
                  "Description": "Forge your first weapon",
                  "Points": 5,
                  "BadgeName": "11111",
                  "DateEarned": "2026-12-20 12:00:00",
                  "DateEarnedHardcore": "2026-12-20 12:00:00"
                },
                "102": {
                  "ID": 102,
                  "Title": "Master Craftknight",
                  "Description": "Win the tournament",
                  "Points": 25,
                  "BadgeName": "22222"
                }
              }
            }
        """.trimIndent()
        val parsedGame = RetroAchievementsService.parseGameProgressJson(gameJson)
        assertNotNull(parsedGame)
        assertEquals(2, parsedGame!!.achievements.size)
        assertEquals(1, parsedGame.achievements.count { it.earned })
        assertEquals(1, parsedGame.achievements.count { !it.earned })
        assertEquals(5, parsedGame.pointsEarned)
        assertEquals(30, parsedGame.pointsTotal)

        val userSummaryJson = """
            {
              "TotalPoints": 1450,
              "TotalSoftcorePoints": 200,
              "RecentlyPlayed": [
                {
                  "GameID": 777,
                  "Title": "Summon Night: Swordcraft Story",
                  "ConsoleName": "Game Boy Advance",
                  "ImageIcon": "/Images/012345.png",
                  "ImageBoxArt": "/Images/box777.png",
                  "NumPossibleAchievements": 36
                }
              ],
              "Awarded": {
                "777": {
                  "NumAchieved": 18,
                  "NumAchievedHardcore": 18,
                  "NumPossibleAchievements": 36
                }
              },
              "RecentAchievements": {
                "777": {
                  "101": {
                    "ID": 101,
                    "GameID": 777,
                    "GameTitle": "Summon Night: Swordcraft Story",
                    "Title": "First Forge",
                    "Description": "Forge your first weapon",
                    "Points": 5,
                    "BadgeName": "11111",
                    "IsAwarded": "1",
                    "HardcoreAchieved": "1",
                    "DateAwarded": "2026-12-20 12:00:00"
                  }
                }
              }
            }
        """.trimIndent()
        val parsedUser = RetroAchievementsService.parseUserSummaryJson(userSummaryJson, "tester")
        assertNotNull(parsedUser)
        assertEquals(1450, parsedUser!!.totalPoints)
        assertEquals(1, parsedUser.recentGames.size)
        assertEquals(18, parsedUser.recentGames.first().numAwarded)
        assertEquals(1, parsedUser.recentAchievements.size)
        assertEquals("First Forge", parsedUser.recentAchievements.first().title)
        assertEquals("https://media.retroachievements.org/Badge/11111.png", parsedUser.recentAchievements.first().badgeUrl)
    }

    @Test
    fun sharedHysteresisNormalizationAndRaUrlsWorkConsistently() {
        // Resize hysteresis deadband: midpoint 0.50 stays at 0, crossing 0.62 steps cleanly
        assertEquals(0, com.pocketlauncher.ui.home.computeHysteresisStep(0.50f, 0))
        assertEquals(0, com.pocketlauncher.ui.home.computeHysteresisStep(-0.55f, 0))
        assertEquals(1, com.pocketlauncher.ui.home.computeHysteresisStep(0.65f, 0))
        assertEquals(1, com.pocketlauncher.ui.home.computeHysteresisStep(0.45f, 1))
        assertEquals(0, com.pocketlauncher.ui.home.computeHysteresisStep(0.35f, 1))
        assertEquals(-1, com.pocketlauncher.ui.home.computeHysteresisStep(-0.65f, 0))

        // Shared text normalization
        assertEquals("pokemon black version", com.pocketlauncher.util.TextNormalization.normalizeTitleKey("Pokémon - Black Version (USA) [!]"))
        assertEquals("elite", com.pocketlauncher.util.TextNormalization.stripDiacritics("Élite").lowercase())

        // Shared RA URL builder
        assertEquals("https://media.retroachievements.org/Images/123.png", RetroAchievementsUrls.resolveMediaUrl("/Images/123.png"))
        assertEquals("https://media.retroachievements.org/UserPic/dbzious.png", RetroAchievementsUrls.userPicUrl("dbzious"))
        assertEquals("https://media.retroachievements.org/Badge/99999.png", RetroAchievementsUrls.badgeUrl("99999", earned = true))
        assertEquals("https://media.retroachievements.org/Badge/99999_lock.png", RetroAchievementsUrls.badgeUrl("99999", earned = false))
    }

    @Test
    fun v10PocketHubDefaultsUpdatePopupAndWelcomeTourSlidesMatchSpec() {
        // v1.0 PocketHub defaults: disabled by default, visual theme & layout defaults preserved, no private data
        val defaults = com.pocketlauncher.data.LauncherPrefs()
        assertFalse(defaults.gameHubEnabled)
        assertEquals("builtin:monochrome", defaults.gameHubEsDeThemeName)
        assertEquals("GRID", defaults.gameHubSystemViewMode)
        assertEquals("LIST", defaults.gameHubGamesViewMode)
        assertEquals("LARGE", defaults.gameHubDensity)
        assertEquals("SOFT", defaults.gameHubCornerRadius)
        assertTrue(defaults.gameHubUseLauncherWallpaper)
        assertFalse(defaults.gameHubShowSystemNames)
        assertTrue(defaults.gameHubAutoDimBottomOnLaunch)
        assertTrue(defaults.gameHubShowSingleScreenHero)
        assertEquals("BOTH", defaults.gameHubDisplayMode)
        assertEquals(0f, defaults.gameHubBackdropBlur, 0.0001f)
        assertEquals(0.80f, defaults.gameHubBackdropDim, 0.0001f)
        assertEquals(0.25f, defaults.gameHubSystemCardBlur, 0.0001f)
        assertEquals(0.55f, defaults.gameHubSystemCardDim, 0.0001f)
        assertEquals(0.45f, defaults.gameHubHeroDim, 0.0001f)
        assertEquals(0f, defaults.gameHubHeroBlur, 0.0001f)
        listOf(
            defaults.gameHubBackdropBlur,
            defaults.gameHubBackdropDim,
            defaults.gameHubSystemCardBlur,
            defaults.gameHubSystemCardDim,
            defaults.gameHubHeroDim,
            defaults.gameHubHeroBlur
        ).forEach { pct ->
            assertEquals(pct, com.pocketlauncher.ui.settings.snapPercentage(pct), 0.0001f)
        }

        // 1:1 blur radius parity with Launcher's 0%..100% -> 0..150px scale + legacy dp migration
        assertEquals(0f, com.pocketlauncher.data.LauncherSettings.blurFractionToWindowRadius(0f), 0.0001f)
        assertEquals(67.5f, com.pocketlauncher.data.LauncherSettings.blurFractionToWindowRadius(0.45f), 0.0001f)
        assertEquals(150f, com.pocketlauncher.data.LauncherSettings.blurFractionToWindowRadius(1f), 0.0001f)
        assertEquals(0f, com.pocketlauncher.data.LauncherSettings.blurFractionToRenderDp(0f, 2f), 0.0001f)
        assertTrue(
            com.pocketlauncher.data.LauncherSettings.blurFractionToRenderDp(1f, 2f) >
                com.pocketlauncher.data.LauncherSettings.blurFractionToRenderDp(0.45f, 2f)
        )
        assertEquals(0f, com.pocketlauncher.data.LauncherSettings.migrateLegacyBlurDpToFraction(0), 0.0001f)
        assertEquals(0.50f, com.pocketlauncher.data.LauncherSettings.migrateLegacyBlurDpToFraction(12), 0.0001f)
        assertEquals(1.0f, com.pocketlauncher.data.LauncherSettings.migrateLegacyBlurDpToFraction(24), 0.0001f)

        // Resettable keys include new percentage blur & hero preferences
        val resettable = com.pocketlauncher.data.LauncherSettings.pocketHubResettableKeys(
            setOf(
                "game_hub_enabled",
                "game_hub_backdrop_blur_pct",
                "game_hub_companion_blur_pct",
                "game_hub_hero_dim",
                "game_hub_hero_blur_pct"
            )
        )
        assertFalse("game_hub_enabled" in resettable)
        assertTrue("game_hub_backdrop_blur_pct" in resettable)
        assertTrue("game_hub_companion_blur_pct" in resettable)
        assertTrue("game_hub_hero_dim" in resettable)
        assertTrue("game_hub_hero_blur_pct" in resettable)

        // Dual-screen PocketHub display mode visibility rules (BOTTOM / BOTH / TOP)
        val dualBoth = defaults.copy(
            deviceType = com.pocketlauncher.data.DeviceType.DUAL_SCREEN_CONSOLE,
            gameHubEnabled = true,
            gameHubDisplayMode = "BOTH"
        )
        assertTrue(dualBoth.isPocketHubDualScreen(hasHardwareDualScreen = true))
        assertTrue(dualBoth.isPocketHubVisibleOnScreen(isSecondaryScreen = false, hasHardwareDualScreen = true))
        assertTrue(dualBoth.isPocketHubVisibleOnScreen(isSecondaryScreen = true, hasHardwareDualScreen = true))

        val dualBottom = dualBoth.copy(gameHubDisplayMode = "BOTTOM")
        assertFalse(dualBottom.isPocketHubDualScreen(hasHardwareDualScreen = true))
        assertFalse(dualBottom.isPocketHubVisibleOnScreen(isSecondaryScreen = false, hasHardwareDualScreen = true))
        assertTrue(dualBottom.isPocketHubVisibleOnScreen(isSecondaryScreen = true, hasHardwareDualScreen = true))

        val dualTop = dualBoth.copy(gameHubDisplayMode = "TOP")
        assertFalse(dualTop.isPocketHubDualScreen(hasHardwareDualScreen = true))
        assertTrue(dualTop.isPocketHubVisibleOnScreen(isSecondaryScreen = false, hasHardwareDualScreen = true))
        assertFalse(dualTop.isPocketHubVisibleOnScreen(isSecondaryScreen = true, hasHardwareDualScreen = true))

        val singleConsole = dualBottom.copy(deviceType = com.pocketlauncher.data.DeviceType.CONSOLE)
        assertFalse(singleConsole.isPocketHubDualScreen(hasHardwareDualScreen = true))
        assertTrue(singleConsole.isPocketHubVisibleOnScreen(isSecondaryScreen = false, hasHardwareDualScreen = true))
        assertFalse(singleConsole.isPocketHubVisibleOnScreen(isSecondaryScreen = true, hasHardwareDualScreen = true))

        // Backup transfer rules for v1.0 settings
        assertFalse(com.pocketlauncher.data.BackupManager.isTransferableSetting("v10_pocket_hub_popup_shown"))
        assertTrue(com.pocketlauncher.data.BackupManager.isTransferableSetting("game_hub_display_mode"))
        assertTrue(com.pocketlauncher.data.BackupManager.isTransferableSetting("game_hub_show_single_screen_hero"))
        assertEquals(12, defaults.gameHubSlideshowIntervalSec)
        assertNull(defaults.gameHubRomsTreeUri)
        assertNull(defaults.gameHubRaApiKey)
        assertNull(defaults.gameHubScreenScraperPassword)

        // v1.0 update popup policy
        assertTrue(
            com.pocketlauncher.ui.onboarding.shouldShowV10PocketHubPopup(
                isFreshInstall = false,
                welcomeTourPending = false,
                currentVersionName = "1.0",
                previousVersionName = "0.9",
                alreadyShown = false,
                pocketHubAlreadyEnabled = false
            )
        )
        assertFalse(
            com.pocketlauncher.ui.onboarding.shouldShowV10PocketHubPopup(
                isFreshInstall = false,
                welcomeTourPending = false,
                currentVersionName = "1.0",
                previousVersionName = "0.9",
                alreadyShown = false,
                pocketHubAlreadyEnabled = true
            )
        )
        assertFalse(
            com.pocketlauncher.ui.onboarding.shouldShowV10PocketHubPopup(
                isFreshInstall = true,
                welcomeTourPending = false,
                currentVersionName = "1.0",
                previousVersionName = null,
                alreadyShown = false
            )
        )
        assertFalse(
            com.pocketlauncher.ui.onboarding.shouldShowV10PocketHubPopup(
                isFreshInstall = false,
                welcomeTourPending = false,
                currentVersionName = "1.0",
                previousVersionName = "1.0",
                alreadyShown = false
            )
        )
        assertFalse(
            com.pocketlauncher.ui.onboarding.shouldShowV10PocketHubPopup(
                isFreshInstall = false,
                welcomeTourPending = false,
                currentVersionName = "1.0",
                previousVersionName = "0.8",
                alreadyShown = true
            )
        )

        // Header D-Pad navigation helpers (1-screen and 2-screen)
        val sysActions = com.pocketlauncher.ui.games.GameHubNavigation.systemHeaderActions()
        assertEquals(
            listOf(
                com.pocketlauncher.ui.games.SystemHeaderAction.SHRINK_GRID,
                com.pocketlauncher.ui.games.SystemHeaderAction.ENLARGE_GRID,
                com.pocketlauncher.ui.games.SystemHeaderAction.ACTIVITY_LOG,
                com.pocketlauncher.ui.games.SystemHeaderAction.SURPRISE_ME,
                com.pocketlauncher.ui.games.SystemHeaderAction.SEARCH,
                com.pocketlauncher.ui.games.SystemHeaderAction.SETTINGS
            ),
            sysActions
        )
        assertEquals(
            com.pocketlauncher.ui.games.SystemHeaderAction.ENLARGE_GRID,
            com.pocketlauncher.ui.games.GameHubNavigation.moveHeaderFocus(sysActions, com.pocketlauncher.ui.games.SystemHeaderAction.SHRINK_GRID, 1)
        )
        assertEquals(
            com.pocketlauncher.ui.games.SystemHeaderAction.SHRINK_GRID,
            com.pocketlauncher.ui.games.GameHubNavigation.moveHeaderFocus(sysActions, com.pocketlauncher.ui.games.SystemHeaderAction.SHRINK_GRID, -1)
        )

        val gridGameActions = com.pocketlauncher.ui.games.GameHubNavigation.gamesHeaderActions(GameHubViewMode.GRID)
        val listGameActions = com.pocketlauncher.ui.games.GameHubNavigation.gamesHeaderActions(GameHubViewMode.LIST)
        assertTrue(com.pocketlauncher.ui.games.GamesHeaderAction.SHRINK_GRID in gridGameActions)
        assertFalse(com.pocketlauncher.ui.games.GamesHeaderAction.SHRINK_GRID in listGameActions)
        assertEquals(
            com.pocketlauncher.ui.games.GamesHeaderAction.BACK,
            com.pocketlauncher.ui.games.GameHubNavigation.headerActionForColumn(listGameActions, 0, 3)
        )
        assertEquals(
            com.pocketlauncher.ui.games.GamesHeaderAction.SETTINGS,
            com.pocketlauncher.ui.games.GameHubNavigation.headerActionForColumn(listGameActions, 2, 3)
        )

        // Welcome Tour slides per device mode (<= 6 slides max)
        val dualSlides = com.pocketlauncher.ui.onboarding.welcomeTourSlidesFor(isDualScreen = true, isPhone = false)
        assertEquals(6, dualSlides.size)
        assertTrue(com.pocketlauncher.ui.onboarding.WelcomeTourSlide.DUAL_SCREEN in dualSlides)
        assertTrue(com.pocketlauncher.ui.onboarding.WelcomeTourSlide.POCKET_HUB in dualSlides)

        val singleSlides = com.pocketlauncher.ui.onboarding.welcomeTourSlidesFor(isDualScreen = false, isPhone = false)
        assertEquals(5, singleSlides.size)
        assertFalse(com.pocketlauncher.ui.onboarding.WelcomeTourSlide.DUAL_SCREEN in singleSlides)
        assertTrue(com.pocketlauncher.ui.onboarding.WelcomeTourSlide.CONTROLLER in singleSlides)
        assertTrue(com.pocketlauncher.ui.onboarding.WelcomeTourSlide.POCKET_HUB in singleSlides)

        val phoneSlides = com.pocketlauncher.ui.onboarding.welcomeTourSlidesFor(isDualScreen = false, isPhone = true)
        assertEquals(4, phoneSlides.size)
        assertFalse(com.pocketlauncher.ui.onboarding.WelcomeTourSlide.CONTROLLER in phoneSlides)
        assertFalse(com.pocketlauncher.ui.onboarding.WelcomeTourSlide.DUAL_SCREEN in phoneSlides)
        assertTrue(com.pocketlauncher.ui.onboarding.WelcomeTourSlide.POCKET_HUB in phoneSlides)
    }

    @Test
    fun raCancelLibraryScan_clearsScanProgressWhenIdle() {
        RetroAchievementsService.cancelLibraryScan()
        assertNull(RetroAchievementsService.scanProgress.value)
    }

    @Test
    fun singleScreenHeroBackdrop_isolatesPerScreenAndClearsCleanly() {
        GameLibraryRepository.setSingleScreenHeroBackdrop("primary", active = true, artUri = "file:///fanart_a.jpg")
        GameLibraryRepository.setSingleScreenHeroBackdrop("secondary", active = false, artUri = "file:///ignored.jpg")
        GameLibraryRepository.setSingleScreenHeroBottomPx("primary", 420f)
        GameLibraryRepository.setSingleScreenHeroBottomPx("secondary", -10f)

        val primaryHero = GameLibraryRepository.singleScreenHeroState("primary").value
        val secondaryHero = GameLibraryRepository.singleScreenHeroState("secondary").value
        assertTrue(primaryHero.active)
        assertEquals("file:///fanart_a.jpg", primaryHero.artUri)
        assertFalse(secondaryHero.active)
        assertNull(secondaryHero.artUri)
        assertEquals(420f, GameLibraryRepository.singleScreenHeroBottomPxState("primary").floatValue, 0.01f)
        assertEquals(0f, GameLibraryRepository.singleScreenHeroBottomPxState("secondary").floatValue, 0.01f)

        // Reset clean state
        GameLibraryRepository.setSingleScreenHeroBackdrop("primary", active = false, artUri = null)
        GameLibraryRepository.setSingleScreenHeroBottomPx("primary", 0f)
        assertFalse(GameLibraryRepository.singleScreenHeroState("primary").value.active)
        assertNull(GameLibraryRepository.singleScreenHeroState("primary").value.artUri)
    }

    @Test
    fun heroSheetDragBounds_neverExceedRestTopOrFooterLimit() {
        // Dragging UP past 0 must clamp to 0 (never dismiss the hero)
        assertEquals(0f, com.pocketlauncher.ui.games.clampHeroExtraDrag(-120f, 500f), 0.01f)
        // Dragging DOWN past max must clamp to footer limit
        assertEquals(500f, com.pocketlauncher.ui.games.clampHeroExtraDrag(820f, 500f), 0.01f)
        // In-range drag preserved 1:1
        assertEquals(210f, com.pocketlauncher.ui.games.clampHeroExtraDrag(210f, 500f), 0.01f)

        // Detent resolution: downward flick or drag past 28% snaps to footer showcase
        assertTrue(com.pocketlauncher.ui.games.resolveHeroSheetShowcaseDetent(false, 40f, 500f, 480f))
        assertTrue(com.pocketlauncher.ui.games.resolveHeroSheetShowcaseDetent(false, 180f, 500f, 0f))
        assertFalse(com.pocketlauncher.ui.games.resolveHeroSheetShowcaseDetent(false, 90f, 500f, 0f))
        // Upward flick or pulling back above 72% returns to rest position
        assertFalse(com.pocketlauncher.ui.games.resolveHeroSheetShowcaseDetent(true, 460f, 500f, -450f))
        assertFalse(com.pocketlauncher.ui.games.resolveHeroSheetShowcaseDetent(true, 300f, 500f, 0f))
        assertTrue(com.pocketlauncher.ui.games.resolveHeroSheetShowcaseDetent(true, 400f, 500f, 0f))
    }

    @Test
    fun gameScraper_normalizesTrustedHttpUrlsAndExtractsMarqueeFallbacks() {
        assertEquals(
            "https://neoclone.screenscraper.fr/api2/mediaJeu.php?type=wheel",
            GameScraper.normalizeScraperUrl("http://neoclone.screenscraper.fr/api2/mediaJeu.php?type=wheel")
        )
        assertNull(GameScraper.normalizeScraperUrl("http://untrusted.example.com/logo.png"))

        val ssJson = """
            {
              "response": {
                "jeu": {
                  "noms": [{"region": "us", "text": "Metroid Fusion"}],
                  "medias": [
                    {"type": "wheel-carbon", "region": "us", "url": "http://neoclone.screenscraper.fr/wheel-carbon.png"},
                    {"type": "screenmarquee", "region": "wor", "url": "https://neoclone.screenscraper.fr/marquee.png"}
                  ]
                }
              }
            }
        """.trimIndent()
        val parsed = GameScraper.parseScreenScraperResponse(ssJson, "en", "us")
        assertNotNull(parsed)
        assertEquals("https://neoclone.screenscraper.fr/wheel-carbon.png", parsed!!.marqueeUrl)
        assertEquals(listOf("https://neoclone.screenscraper.fr/marquee.png"), parsed.marqueeFallbackUrls)

        val prefs = com.pocketlauncher.data.LauncherPrefs(
            gameHubScrapeCovers = true,
            gameHubScrapeMetadata = true,
            gameHubScrapeMarquees = true,
            gameHubScrapeScreenshots = false,
            gameHubScrapeFanart = false,
            gameHubScrapePhysicalMedia = false,
            gameHubScrapeVideos = false
        )
        val missingBannerGame = GameEntry(
            id = "gba_mf",
            systemId = "gba",
            title = "Metroid Fusion",
            cleanTitle = "Metroid Fusion",
            romUri = "content://rom/mf",
            fileName = "mf.gba",
            coverUri = "file:///cover.png",
            description = "Classic action adventure",
            marqueeUri = null
        )
        assertTrue(GameScraper.isGameMissingEnabledScrapeAssets(missingBannerGame, prefs))
        assertFalse(GameScraper.isGameMissingEnabledScrapeAssets(missingBannerGame.copy(marqueeUri = "file:///m.png"), prefs))

        val tgdbImagesJson = """
            {
              "data": {
                "base_url": {
                  "original": "https://cdn.thegamesdb.net/images/original/",
                  "large": "https://cdn.thegamesdb.net/images/large/"
                },
                "images": {
                  "3513": [
                    {"type": "boxart", "side": "front", "filename": "boxart/front/3513-1.jpg"},
                    {"type": "fanart", "side": null, "filename": "fanart/3513-1.jpg"},
                    {"type": "clearlogo", "side": null, "filename": "clearlogo/3513.png"},
                    {"type": "banner", "side": null, "filename": "graphical/3513-g.jpg"},
                    {"type": "screenshot", "side": null, "filename": "screenshot/3513-1.jpg"}
                  ]
                }
              }
            }
        """.trimIndent()
        val tgdbImgs = GameScraper.parseTheGamesDbImagesResponse(tgdbImagesJson, "3513")
        assertNotNull(tgdbImgs)
        assertEquals("https://cdn.thegamesdb.net/images/large/boxart/front/3513-1.jpg", tgdbImgs!!.coverUrl)
        assertEquals("https://cdn.thegamesdb.net/images/large/fanart/3513-1.jpg", tgdbImgs.fanartUrl)
        assertEquals("https://cdn.thegamesdb.net/images/original/clearlogo/3513.png", tgdbImgs.marqueeUrl)
        assertEquals(listOf("https://cdn.thegamesdb.net/images/large/graphical/3513-g.jpg"), tgdbImgs.marqueeFallbackUrls)
        assertEquals("https://cdn.thegamesdb.net/images/large/screenshot/3513-1.jpg", tgdbImgs.screenshotUrl)
    }

    @Test
    fun looseMultiDiscRoms_inSameFolder_areGroupedIntoSingleMultiDiscEntry() {
        val files = listOf(
            "Final Fantasy VII (USA) (Disc 2).chd",
            "Final Fantasy VII (USA) (Disc 1).chd",
            "Final Fantasy VII (USA) (Disc 3).chd",
            "Metal Gear Solid (USA).chd"
        )
        val kept = GameLibraryUtils.filterDirectoryRomFileNames(
            fileNames = files,
            validExtensions = setOf("chd", "cue", "bin", "m3u"),
            collapseMultiDisc = false
        )
        assertEquals(4, kept.size)

        val entries = kept.map { name ->
            GameEntry(
                id = "psx_$name",
                systemId = GameSystem.PSX.id,
                title = name.substringBeforeLast('.'),
                cleanTitle = GameLibraryUtils.cleanRomTitle(name),
                romUri = "content://roms/psx/$name",
                fileName = name
            )
        }
        val grouped = GameLibraryUtils.groupMultiDiscEntries(entries)
        assertEquals(2, grouped.size)

        val ff7 = grouped.firstOrNull { it.cleanTitle.contains("Final Fantasy VII") }
        assertNotNull(ff7)
        assertTrue(ff7!!.isMultiDisc)
        assertEquals(3, ff7.discs.size)
        assertEquals(
            listOf(
                "Final Fantasy VII (USA) (Disc 1).chd",
                "Final Fantasy VII (USA) (Disc 2).chd",
                "Final Fantasy VII (USA) (Disc 3).chd"
            ),
            ff7.discs.map { it.fileName }
        )
        assertEquals("Final Fantasy VII (USA) (Disc 1).chd", ff7.fileName)
    }

    @Test
    fun playtimeSessionTracker_clearsSessionEvenWhenShorterThanMinimum() {
        PlaytimeSessionTracker.clear()
        val startMs = 10_000L
        PlaytimeSessionTracker.startSession(
            context = null,
            gameId = "psx_ff7",
            launchedPackage = "com.duckstation",
            nowMs = startMs
        )
        assertTrue(PlaytimeSessionTracker.hasActiveSession())

        val result = PlaytimeSessionTracker.finishSession(
            context = null,
            minSessionSeconds = 5L,
            maxSessionSeconds = 3600L,
            nowMs = startMs + 2_000L
        )
        assertNull(result)
        assertFalse(PlaytimeSessionTracker.hasActiveSession())
    }

    @Test
    fun retroAchievements_snesZipUnknownSize_strips512ByteSmcHeader() {
        val rawRom = ByteArray(1024) { (it % 251).toByte() }
        val headeredRom = ByteArray(512 + rawRom.size) { idx ->
            if (idx < 512) 0xAA.toByte() else rawRom[idx - 512]
        }
        val expectedHash = RetroAchievementsService.computeRaCompatibleMd5(
            ByteArrayInputStream(rawRom),
            GameSystem.SNES.id,
            rawRom.size.toLong()
        )
        val unknownSizeHash = RetroAchievementsService.computeRaCompatibleMd5(
            ByteArrayInputStream(headeredRom),
            GameSystem.SNES.id,
            -1L
        )
        assertEquals(expectedHash, unknownSizeHash)
    }

    @Test
    fun smartCollections_raInProgressAlmostMasteredAndSortByCompletion() {
        val gNone = GameEntry("gba:none.gba", "None", "None", "gba", null, "none.gba")
        val gZero = GameEntry("gba:zero.gba", "Zero", "Zero", "gba", null, "zero.gba", raGameId = 10)
        val gLow = GameEntry("gba:low.gba", "Low", "Low", "gba", null, "low.gba", raGameId = 11)
        val gAlmost = GameEntry("gba:almost.gba", "Almost", "Almost", "gba", null, "almost.gba", raGameId = 12)
        val gMastered = GameEntry("gba:mastered.gba", "Mastered", "Mastered", "gba", null, "mastered.gba", raGameId = 13)
        val all = listOf(gNone, gZero, gLow, gAlmost, gMastered)
        val summaries = mapOf(
            gZero.id to RetroAchievementsSummary(10, "Zero", null, 0, 0, 20, 0, 100, 0),
            gLow.id to RetroAchievementsSummary(11, "Low", null, 5, 0, 20, 25, 100, 25),       // 25%, 15 left
            gAlmost.id to RetroAchievementsSummary(12, "Almost", null, 18, 0, 20, 90, 100, 90), // 90%, 2 left (<=3)
            gMastered.id to RetroAchievementsSummary(13, "Mastered", null, 20, 20, 20, 100, 100, 100) // 100%, 0 left
        )

        val inProgress = SmartCollectionEvaluator.evaluate(
            games = all,
            rule = SmartCollectionRule(raInProgressOnly = true, sortByRaCompletion = true),
            raSummaries = summaries
        )
        assertEquals(listOf(gAlmost.id, gLow.id), inProgress.map { it.id })

        val almostMastered = SmartCollectionEvaluator.evaluate(
            games = all,
            rule = SmartCollectionRule(raAlmostMasteredOnly = true, sortByRaCompletion = true),
            raSummaries = summaries
        )
        assertEquals(listOf(gAlmost.id), almostMastered.map { it.id })

        // Round-trip serialization preserves new RA flags
        val saved = listOf(
            SmartGameCollection(
                id = "sc_ra",
                name = "Almost",
                rule = SmartCollectionRule(raAlmostMasteredOnly = true, sortByRaCompletion = true),
                presetKey = SmartCollectionPreset.RA_ALMOST_MASTERED.key
            )
        )
        val parsed = SmartCollectionEvaluator.parseList(SmartCollectionEvaluator.serializeList(saved))
        assertEquals(1, parsed.size)
        assertTrue(parsed[0].rule.raAlmostMasteredOnly)
        assertTrue(parsed[0].rule.sortByRaCompletion)
        assertFalse(parsed[0].rule.raInProgressOnly)
    }

    @Test
    fun launchScreenOverrideAndDefaultDiscResolution() {
        val prefs = com.pocketlauncher.data.LauncherPrefs(
            gameHubSystemPreferredScreens = mapOf("nds" to "secondary"),
            gameHubGamePreferredScreens = mapOf("nds:special.nds" to "primary")
        )
        // Per-game override wins over per-system override
        assertEquals(
            "primary",
            com.pocketlauncher.data.LauncherSettings.resolveGamePreferredScreen(prefs, "nds:special.nds", "nds", isDualScreen = true)
        )
        // Per-system override applies to other games in that system
        assertEquals(
            "secondary",
            com.pocketlauncher.data.LauncherSettings.resolveGamePreferredScreen(prefs, "nds:mario.nds", "nds", isDualScreen = true)
        )
        // Single-screen ignores dual-screen overrides
        assertNull(
            com.pocketlauncher.data.LauncherSettings.resolveGamePreferredScreen(prefs, "nds:mario.nds", "nds", isDualScreen = false)
        )

        val disc1 = GameDisc("Disc 1", "content://d1", "FF7 (Disc 1).chd")
        val disc3 = GameDisc("Disc 3", "content://d3", "FF7 (Disc 3).chd")
        val multi = GameEntry(
            id = "psx:ff7",
            title = "FF7",
            cleanTitle = "FF7",
            systemId = "psx",
            romUri = disc1.romUri,
            fileName = disc1.fileName,
            discs = listOf(disc1, disc3)
        )
        assertNull(com.pocketlauncher.data.LauncherSettings.resolveDefaultDisc(multi, emptyMap()))
        assertEquals(
            disc3,
            com.pocketlauncher.data.LauncherSettings.resolveDefaultDisc(multi, mapOf("psx:ff7" to "ff7 (disc 3).chd"))
        )
    }
}
