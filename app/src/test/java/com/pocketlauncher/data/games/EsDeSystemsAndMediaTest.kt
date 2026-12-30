package com.pocketlauncher.data.games

import com.pocketlauncher.ui.games.computeHeroSheetHeightPx
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.text.Normalizer

class EsDeSystemsAndMediaTest {

    @Test
    fun allEsDeSystemsPresentWithUniqueIdsAndLogos() {
        val ids = GameSystem.entries.map { it.id }
        assertEquals("Every GameSystem must have a unique id", ids.size, ids.toSet().size)
        assertTrue("Expected full ES-DE catalog (>= 180 systems)", GameSystem.entries.size >= 180)

        val required = listOf(
            "3do", "amiga", "amstradcpc", "arcade", "atari2600", "atari5200", "atari7800",
            "atarijaguar", "atarilynx", "atomiswave", "c64", "colecovision", "cps1", "cps2", "cps3",
            "dos", "dreamcast", "famicom", "fbneo", "fds", "gamegear", "gb", "gba", "gbc", "gc",
            "genesis", "intellivision", "mame", "mastersystem", "megacd", "megadrive", "msx",
            "n3ds", "n64", "n64dd", "naomi", "nds", "neogeo", "neogeocd", "nes", "ngp", "ngpc",
            "pcengine", "pcenginecd", "pcfx", "pico8", "pokemini", "ps2", "ps3", "psp", "psvita",
            "psx", "saturn", "scummvm", "sega32x", "segacd", "sfc", "sg-1000", "snes", "switch",
            "tg-cd", "tg16", "vectrex", "virtualboy", "wii", "wiiu", "windows", "wonderswan",
            "wonderswancolor", "x68000", "xbox", "xbox360", "zxspectrum", "android"
        )
        for (id in required) {
            val sys = GameSystem.fromId(id)
            assertNotNull("Missing ES-DE system: $id", sys)
        }

        // Verify both monochrome and color theme asset directories contain a non-empty SVG for every system
        val assetsRoot = listOf(
            File("src/main/assets/hub_themes"),
            File("app/src/main/assets/hub_themes")
        ).firstOrNull { it.isDirectory }
        assertNotNull("Expected hub_themes asset directory", assetsRoot)
        for (theme in listOf("monochrome", "color")) {
            val dir = File(assetsRoot!!, theme)
            for (sys in GameSystem.entries) {
                val svg = File(dir, "${sys.id}.svg")
                assertTrue("Missing $theme SVG for ${sys.id}", svg.isFile && svg.length() > 30L)
            }
            for (metaKey in listOf("all", "favorites", "recents")) {
                val svg = File(dir, "$metaKey.svg")
                assertTrue("Missing $theme SVG for $metaKey", svg.isFile && svg.length() > 30L)
            }
        }
    }

    @Test
    fun mediaMatching_handlesUnicodeNfdDoubleExtensionsAndSkraperSuffixes() {
        val nfdName = Normalizer.normalize("Pokémon Emerald (USA).gba", Normalizer.Form.NFD)
        val nfcMedia = Normalizer.normalize("Pokémon Emerald (USA)-boxart.png", Normalizer.Form.NFC)

        val mediaIndex = mutableMapOf<String, String>()
        for (k in GameLibraryUtils.mediaKeysForMediaFile(nfcMedia)) {
            mediaIndex.putIfAbsent(k, "content://esde/covers/pokemon.png")
        }
        val candidates = GameLibraryUtils.mediaKeyCandidatesForRom(nfdName)
        assertEquals(
            "content://esde/covers/pokemon.png",
            GameLibraryUtils.resolveMediaUri(mediaIndex, candidates)
        )

        // Double extension ROM: Super Mario World.sfc.zip -> media: Super Mario World.png
        val doubleExtMap = GameLibraryUtils.mediaKeysForMediaFile("Super Mario World.png")
            .associateWith { "content://esde/covers/smw.png" }
        assertEquals(
            "content://esde/covers/smw.png",
            GameLibraryUtils.resolveMediaUri(
                doubleExtMap,
                GameLibraryUtils.mediaKeyCandidatesForRom("Super Mario World.sfc.zip")
            )
        )

        // Subfolder multi-disc fallback: Final Fantasy VII/Disc 1.chd
        val multiDiscMap = GameLibraryUtils.mediaKeysForMediaFile("Final Fantasy VII.png")
            .associateWith { "content://esde/covers/ff7.png" }
        assertEquals(
            "content://esde/covers/ff7.png",
            GameLibraryUtils.resolveMediaUri(
                multiDiscMap,
                GameLibraryUtils.mediaKeyCandidatesForRom("Disc 1.chd", parentFolderName = "Final Fantasy VII")
            )
        )
    }

    @Test
    fun matchingEsDeSystemDirs_mergesAllMatchesWithRomFolderHighestPriority() {
        val available = listOf("megadrive", "md", "segamegadrive")
        val ordered = GameLibraryUtils.matchingEsDeSystemDirsOrdered(
            availableDirNames = available,
            system = GameSystem.MEGADRIVE,
            romFolderName = "md"
        )
        assertEquals(listOf("segamegadrive", "megadrive", "md"), ordered)
    }

    @Test
    fun gameEntry_effectiveCoverAndBackdropFallbackToMiximageAnd3dBoxes() {
        val mixOnly = GameEntry(
            id = "rom:gba:1",
            title = "Metroid Fusion",
            cleanTitle = "Metroid Fusion",
            systemId = "gba",
            fileName = "Metroid Fusion.gba",
            miximageUri = "content://esde/miximages/metroid.png"
        )
        assertEquals("content://esde/miximages/metroid.png", mixOnly.effectiveCoverUri)
        assertEquals("content://esde/miximages/metroid.png", mixOnly.effectiveBackdropUri)

        val box3dOnly = mixOnly.copy(miximageUri = null, box3dUri = "content://esde/3dboxes/metroid.png")
        assertEquals("content://esde/3dboxes/metroid.png", box3dOnly.effectiveCoverUri)
        assertEquals("content://esde/3dboxes/metroid.png", box3dOnly.effectiveBackdropUri)
    }

    @Test
    fun computeHeroSheetHeightPx_reachesFullContainerHeightWhenCollapsed() {
        assertEquals(1080f, computeHeroSheetHeightPx(1080f, 0f, 120f), 0.01f)
        assertEquals(780f, computeHeroSheetHeightPx(1080f, 300f, 120f), 0.01f)
        assertEquals(120f, computeHeroSheetHeightPx(1080f, 1000f, 120f), 0.01f)
    }

    @Test
    fun availableScraperProviders_respectsConfiguredCredentialsAndSystemSupport() {
        val gbaGame = GameEntry(
            id = "rom:gba:1",
            title = "Metroid Fusion",
            cleanTitle = "Metroid Fusion",
            systemId = GameSystem.GBA.id,
            fileName = "Metroid Fusion.gba"
        )
        val basePrefs = com.pocketlauncher.data.LauncherPrefs(
            gameHubTgdbApiKey = "tgdb-key",
            gameHubScreenScraperUser = null,
            gameHubScreenScraperPassword = null,
            gameHubSteamGridDbApiKey = null
        )
        val baseProviders = GameScraper.availableProvidersForGame(gbaGame, basePrefs)
        assertEquals(listOf("TGDB"), baseProviders)

        val fullPrefs = basePrefs.copy(
            gameHubScreenScraperUser = "user",
            gameHubScreenScraperPassword = "pass",
            gameHubSteamGridDbApiKey = "sgdb-key"
        )
        val fullProviders = GameScraper.availableProvidersForGame(gbaGame, fullPrefs)
        assertEquals(listOf("SCREENSCRAPER", "TGDB", "STEAMGRIDDB"), fullProviders)
    }
}
