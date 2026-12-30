package com.pocketlauncher.data.games

import com.pocketlauncher.audio.SoundEffectManager
import com.pocketlauncher.data.LauncherSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SectionOneImprovementsTest {

    @Test
    fun expandedSystems_resolveAliasesAndRetroArchCores() {
        assertEquals(GameSystem.WIIU, GameLibraryUtils.resolveSystemForFolder("wiiu"))
        assertEquals(GameSystem.PSVITA, GameLibraryUtils.resolveSystemForFolder("vita"))
        assertEquals(GameSystem.MASTERSYSTEM, GameLibraryUtils.resolveSystemForFolder("sms"))
        assertEquals(GameSystem.GAMEGEAR, GameLibraryUtils.resolveSystemForFolder("gamegear"))
        assertEquals(GameSystem.MEGACD, GameLibraryUtils.resolveSystemForFolder("megacd"))
        assertEquals(GameSystem.SATURN, GameLibraryUtils.resolveSystemForFolder("saturn"))
        assertEquals(GameSystem.TG16, GameLibraryUtils.resolveSystemForFolder("tg16"))
        assertEquals(GameSystem.NEOGEO, GameLibraryUtils.resolveSystemForFolder("neogeo"))
        assertEquals(GameSystem.NGPC, GameLibraryUtils.resolveSystemForFolder("ngpc"))
        assertEquals(GameSystem.ATARI2600, GameLibraryUtils.resolveSystemForFolder("atari2600"))
        assertEquals(GameSystem.WONDERSWANCOLOR, GameLibraryUtils.resolveSystemForFolder("wsc"))
        assertEquals(GameSystem.PICO8, GameLibraryUtils.resolveSystemForFolder("pico-8"))
        assertEquals(GameSystem.SCUMMVM, GameLibraryUtils.resolveSystemForFolder("scummvm"))
        assertEquals(GameSystem.WINDOWS, GameLibraryUtils.resolveSystemForFolder("winlator"))

        assertTrue(EmulatorCatalog.retroArchCoresForSystem("saturn").isNotEmpty())
        assertTrue(EmulatorCatalog.retroArchCoresForSystem("mastersystem").isNotEmpty())
        assertTrue(EmulatorCatalog.retroArchCoresForSystem("pcengine").isNotEmpty())
        assertTrue(EmulatorCatalog.retroArchCoresForSystem("neogeo").isNotEmpty())
    }

    @Test
    fun m3uMixedFolder_hidesOnlyReferencedDiscsAndKeepsUnrelatedGames() {
        val m3u = """
            # Comment line
            Final Fantasy VII (Disc 1).chd
            discs/Final Fantasy VII (Disc 2).chd
            Final Fantasy VII (Disc 3).chd
        """.trimIndent()
        val m3uRefs = GameLibraryUtils.parseM3uReferencedFileNames(m3u)
        assertEquals(
            setOf(
                "final fantasy vii (disc 1).chd",
                "final fantasy vii (disc 2).chd",
                "final fantasy vii (disc 3).chd"
            ),
            m3uRefs
        )

        val files = listOf(
            "Crash Bandicoot.chd",
            "Final Fantasy VII.m3u",
            "Final Fantasy VII (Disc 1).chd",
            "Final Fantasy VII (Disc 2).chd",
            "Final Fantasy VII (Disc 3).chd",
            "Spyro the Dragon.chd"
        )
        val filtered = GameLibraryUtils.filterDirectoryRomFileNames(
            fileNames = files,
            validExtensions = GameSystem.PSX.validExtensions,
            m3uReferencedNames = m3uRefs
        )
        assertEquals(
            listOf("Crash Bandicoot.chd", "Final Fantasy VII.m3u", "Spyro the Dragon.chd"),
            filtered
        )
    }

    @Test
    fun cueSheetAndMultiDiscWithoutM3u_deduplicateCleanly() {
        val cue = """
            FILE "Tekken 3 (Track 01).bin" BINARY
              TRACK 01 MODE2/2352
            FILE "Tekken 3 (Track 02).bin" BINARY
              TRACK 02 AUDIO
        """.trimIndent()
        val cueRefs = GameLibraryUtils.parseCueReferencedFileNames(cue)
        val files = listOf(
            "Tekken 3.cue",
            "Tekken 3 (Track 01).bin",
            "Tekken 3 (Track 02).bin",
            "Metal Gear Solid (Disc 1).chd",
            "Metal Gear Solid (Disc 2).chd"
        )
        val filtered = GameLibraryUtils.filterDirectoryRomFileNames(
            fileNames = files,
            validExtensions = GameSystem.PSX.validExtensions,
            cueReferencedNames = cueRefs
        )
        assertEquals(
            listOf("Tekken 3.cue", "Metal Gear Solid (Disc 1).chd"),
            filtered
        )
    }

    @Test
    fun steamGridDb_parsesSearchAndAssetUrls() {
        val searchJson = """
            {"success":true,"data":[
                {"id":101,"name":"Hades II","release_date":1715000000},
                {"id":42,"name":"Hades","release_date":1600300800}
            ]}
        """.trimIndent()
        val hits = SteamGridDbClient.parseSearchResponse(searchJson)
        assertEquals(2, hits.size)
        val best = SteamGridDbClient.pickBestHit("Hades", hits)
        assertNotNull(best)
        assertEquals(42, best!!.id)
        assertEquals("2020", best.releaseYear)

        val assetJson = """{"success":true,"data":[{"url":"https://cdn2.steamgriddb.com/grid/abc.png"}]}"""
        assertEquals("https://cdn2.steamgriddb.com/grid/abc.png", SteamGridDbClient.parseFirstAssetUrl(assetJson))
    }

    @Test
    fun playtimeSessionTracker_pausesWhileScreenIsOff() {
        val s = PlaytimeSessionTracker.ActiveSession(
            gameId = "rom:gba:1",
            launchedPackage = "com.retroarch.aarch64",
            startedWallMs = 1_000L,
            resumedAtMs = 1_000L
        )
        // Active from 1s to 61s (60s), screen off from 61s to 3661s (1h sleep), screen on from 3661s to 3721s (60s)
        s.accumulatedActiveMs += (61_000L - s.resumedAtMs)
        s.isScreenOff = true
        // Screen turns back on at 3_661_000L
        s.resumedAtMs = 3_661_000L
        s.isScreenOff = false
        val totalMs = PlaytimeSessionTracker.computeActiveElapsedMs(s, nowMs = 3_721_000L)
        assertEquals(120_000L, totalMs)
    }

    @Test
    fun soundEffectManager_encodesValidWavHeader() {
        val pcm = ShortArray(100) { (it * 100).toShort() }
        val wav = SoundEffectManager.encodeWav16BitMono(pcm, 44100)
        assertEquals(44 + 200, wav.size)
        assertEquals("RIFF", String(wav, 0, 4, Charsets.US_ASCII))
        assertEquals("WAVE", String(wav, 8, 4, Charsets.US_ASCII))
        assertEquals("data", String(wav, 36, 4, Charsets.US_ASCII))
    }

    @Test
    fun customEmulatorConfig_roundTripsJson() {
        val original = listOf(
            CustomEmulatorConfig(
                id = "emu_1",
                displayName = "Eden Custom",
                packageName = "dev.eden.eden_emulator",
                activityName = ".EmulationActivity",
                action = "ACTION_VIEW",
                extraKey = "GamePath",
                useFilePath = false,
                supportedSystemIds = setOf("switch")
            )
        )
        val encoded = LauncherSettings.encodeCustomEmulators(original)
        val decoded = LauncherSettings.parseCustomEmulators(encoded)
        assertEquals(original, decoded)
    }

    @Test
    fun androidGames_preserveFullPackageBaseNameAndSupportTgdb() {
        assertEquals(4916, GameSystem.ANDROID.tgdbPlatformId)
        assertEquals(
            "com.mojang.minecraftpe",
            GameLibraryUtils.mediaBaseName(GameSystem.ANDROID.id, "com.mojang.minecraftpe")
        )
        assertEquals(
            "Super Metroid",
            GameLibraryUtils.mediaBaseName(GameSystem.SNES.id, "Super Metroid.sfc")
        )
    }

    @Test
    fun appClassification_separatesEmulatorsFromRealAndroidGames() {
        val gameCat = android.content.pm.ApplicationInfo.CATEGORY_GAME
        val emulators = listOf(
            "com.retroarch.aarch64" to "RetroArch",
            "org.dolphinemu.dolphinemu" to "Dolphin Emulator",
            "org.ppsspp.ppsspp" to "PPSSPP",
            "com.github.stenzek.duckstation" to "DuckStation",
            "xyz.aethersx2.android" to "NetherSX2",
            "com.armsx2" to "ARMSX2",
            "dev.eden.eden_emulator" to "Eden",
            "org.citron.citron_emu" to "Citron",
            "org.sudachi.sudachi_emu" to "Sudachi",
            "io.github.rfandango.azahar" to "Azahar",
            "me.magnum.melondualds" to "melonDS",
            "com.dsemu.drastic" to "DraStic",
            "info.cemu.cemu" to "Cemu",
            "org.vita3k.emulator" to "Vita3K",
            "org.devmiyax.yabasanshioro2.pro" to "Yaba Sanshiro 2 Pro",
            "com.explusalpha.Snes9x" to "Snes9x EX+",
            "it.dbtecno.pizzaboygbapro" to "Pizza Boy A Pro",
            "com.fastemulator.gba" to "My Boy!",
            "org.mupen64plusae.v3.fzurita.pro" to "M64Plus FZ Pro",
            "com.winlator.cmod" to "Winlator",
            "com.xiaoji.egggame" to "GameHub",
            "com.epsxe.epsxe" to "ePSXe",
            "com.micewine.emu" to "MiceWine",
            "net.rpcsx" to "RPCSX",
            "ru.playsoftware.j2meloader" to "J2ME Loader",
            "com.swordfish.lemuroid" to "Lemuroid"
        )
        emulators.forEach { (pkg, label) ->
            assertEquals(
                "Expected EMULATORS for $pkg ($label)",
                com.pocketlauncher.data.AppCategory.EMULATORS,
                com.pocketlauncher.data.AppRepository.classifyAppFields(pkg, label, gameCat, false)
            )
        }

        val realGames = listOf(
            "com.mojang.minecraftpe" to "Minecraft",
            "com.miHoYo.GenshinImpact" to "Genshin Impact",
            "com.tapblaze.pizzabusiness" to "Good Pizza, Great Pizza",
            "games.wfs.anothereden" to "Another Eden",
            "com.playdigious.deadcells.mobile" to "Dead Cells",
            "com.chucklefish.stardewvalley" to "Stardew Valley"
        )
        realGames.forEach { (pkg, label) ->
            assertEquals(
                "Expected GAMES for $pkg ($label)",
                com.pocketlauncher.data.AppCategory.GAMES,
                com.pocketlauncher.data.AppRepository.classifyAppFields(pkg, label, gameCat, false)
            )
        }
    }
}
