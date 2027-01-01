package com.pocketlauncher

import android.content.pm.ApplicationInfo
import com.pocketlauncher.data.AppCategory
import com.pocketlauncher.data.AppInfo
import com.pocketlauncher.data.AppRepository
import com.pocketlauncher.data.BackupManager
import com.pocketlauncher.data.DockSpecialRef
import com.pocketlauncher.data.IconPackManager
import com.pocketlauncher.data.games.GameEntry
import com.pocketlauncher.data.games.GameSystem
import com.pocketlauncher.ui.search.UniversalSearchActionType
import com.pocketlauncher.ui.search.UniversalSearchEngine
import com.pocketlauncher.ui.search.UniversalSearchItem
import com.pocketlauncher.update.UpdateManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CoreArchitectureTest {

    @Test
    fun updateManager_isNewerVersion_handlesSemanticAndPrefixedVersions() {
        assertTrue(UpdateManager.isNewerVersion("v1.5", "1.4"))
        assertTrue(UpdateManager.isNewerVersion("1.4.1", "1.4"))
        assertTrue(UpdateManager.isNewerVersion("2.0.0", "1.9.9"))
        assertTrue(UpdateManager.isNewerVersion("V1.10", "1.9"))
        assertFalse(UpdateManager.isNewerVersion("v1.4", "1.4"))
        assertFalse(UpdateManager.isNewerVersion("1.4.0", "1.4"))
        assertFalse(UpdateManager.isNewerVersion("1.3.9", "1.4"))
        assertFalse(UpdateManager.isNewerVersion("0.9", "1.0"))
    }

    @Test
    fun appRepository_classifyAppFields_detectsEmulatorsStreamingToolsAndGames() {
        assertEquals(
            AppCategory.EMULATORS,
            AppRepository.classifyAppFields(
                packageName = "dev.armsx3.emulator",
                label = "ARMSX3",
                appCategory = ApplicationInfo.CATEGORY_GAME,
                isSystem = false
            )
        )
        assertEquals(
            AppCategory.TOOLS,
            AppRepository.classifyAppFields(
                packageName = "com.limelight.noir",
                label = "Artemis",
                appCategory = ApplicationInfo.CATEGORY_GAME,
                isSystem = false
            )
        )
        assertEquals(
            AppCategory.EMULATORS,
            AppRepository.classifyAppFields(
                packageName = "com.retroarch.aarch64",
                label = "RetroArch",
                appCategory = ApplicationInfo.CATEGORY_GAME,
                isSystem = false
            )
        )
        assertEquals(
            AppCategory.GAMES,
            AppRepository.classifyAppFields(
                packageName = "com.supercell.brawlstars",
                label = "Brawl Stars",
                appCategory = ApplicationInfo.CATEGORY_GAME,
                isSystem = false
            )
        )
        assertEquals(
            AppCategory.SYSTEM,
            AppRepository.classifyAppFields(
                packageName = "com.android.settings",
                label = "Settings",
                appCategory = ApplicationInfo.CATEGORY_UNDEFINED,
                isSystem = true
            )
        )
    }

    @Test
    fun universalSearchEngine_ranksExactPrefixAndRespectsIncludeGamesFlag() {
        val games = listOf(
            GameEntry(
                id = "snes_smw",
                title = "Super Mario World (USA)",
                cleanTitle = "Super Mario World",
                systemId = GameSystem.SNES.id,
                romUri = "content://roms/snes/smw.sfc",
                fileName = "smw.sfc",
                lastPlayedMs = 2000L
            ),
            GameEntry(
                id = "gba_mf",
                title = "Metroid Fusion (USA)",
                cleanTitle = "Metroid Fusion",
                systemId = GameSystem.GBA.id,
                romUri = "content://roms/gba/mf.gba",
                fileName = "mf.gba",
                isFavorite = true
            )
        )
        val apps = listOf(
            AppInfo(
                packageName = "com.android.chrome",
                activityName = "com.google.android.apps.chrome.Main",
                label = "Chrome",
                icon = null,
                category = AppCategory.INTERNET
            ),
            AppInfo(
                packageName = "com.retroarch",
                activityName = "com.retroarch.Main",
                label = "RetroArch",
                icon = null,
                category = AppCategory.EMULATORS
            )
        )

        // Idle mode with includeGames = false (e.g. no ROM folder configured) returns apps only
        val idleAppsOnly = UniversalSearchEngine.search(
            query = "",
            games = games,
            apps = apps,
            includeGames = false,
            recentAppComponents = listOf("com.retroarch/com.retroarch.Main")
        )
        assertTrue(idleAppsOnly.games.isEmpty())
        assertEquals("RetroArch", idleAppsOnly.apps.first().label)
        assertFalse(idleAppsOnly.isQuerying)

        // Query mode with includeGames = true matches both games and quick actions
        val queryResult = UniversalSearchEngine.search(
            query = "mario",
            games = games,
            apps = apps,
            includeGames = true
        )
        assertTrue(queryResult.isQuerying)
        assertEquals(listOf("Super Mario World"), queryResult.games.map { it.cleanTitle })
        val flattened = UniversalSearchEngine.flattenForNavigation(queryResult, "mario")
        assertTrue(flattened.first() is UniversalSearchItem.Game)
        assertTrue(flattened.any { it == UniversalSearchItem.QuickAction(UniversalSearchActionType.WEB_SEARCH) })
        assertTrue(flattened.any { it == UniversalSearchItem.QuickAction(UniversalSearchActionType.PLAY_STORE) })
    }

    @Test
    fun iconPackManager_parseAppFilterXml_parsesComponentsMasksAndScale() {
        val xml = """
            <?xml version="1.0" encoding="utf-8"?>
            <resources>
                <iconback img1="iconback_1" img2="iconback_2" />
                <iconmask img1="iconmask_1" />
                <iconupon img1="iconupon_1" />
                <scale factor="0.82" />
                <item component="ComponentInfo{com.retroarch/com.retroarch.browser.mainmenu.MainMenuActivity}" drawable="ic_retroarch" />
                <item component="ComponentInfo{org.ppsspp.ppsspp/org.ppsspp.ppsspp.PpssppActivity}" drawable="ic_ppsspp" />
            </resources>
        """.trimIndent()

        val parsed = IconPackManager.parseAppFilterXml(xml)
        assertEquals(
            "ic_retroarch",
            parsed.components["ComponentInfo{com.retroarch/com.retroarch.browser.mainmenu.MainMenuActivity}"]
        )
        assertEquals("ic_retroarch", parsed.packages["com.retroarch"])
        assertEquals("ic_ppsspp", parsed.packages["org.ppsspp.ppsspp"])
        assertEquals(listOf("iconback_1", "iconback_2"), parsed.iconBacks)
        assertEquals(listOf("iconmask_1"), parsed.iconMasks)
        assertEquals(listOf("iconupon_1"), parsed.iconUpons)
        assertEquals(0.82f, parsed.scaleFactor, 0.001f)
        assertEquals(
            "com.retroarch",
            IconPackManager.extractPackageFromComponent("ComponentInfo{com.retroarch/com.retroarch.Main}")
        )
    }

    @Test
    fun backupManager_sanitizesCredentialsUrisShortcutsAndSpecialDockRefs() {
        assertFalse(BackupManager.isTransferableSetting("game_hub_ss_password", includeCredentials = false))
        assertFalse(BackupManager.isTransferableSetting("game_hub_tgdb_api_key", includeCredentials = false))
        assertTrue(BackupManager.isTransferableSetting("game_hub_ss_password", includeCredentials = true))
        assertTrue(BackupManager.isTransferableSetting("game_hub_tgdb_api_key", includeCredentials = true))

        assertTrue(BackupManager.isSpecialDockPackage(DockSpecialRef.POCKET_HUB_PKG))
        assertTrue(BackupManager.isSpecialDockPackage(DockSpecialRef.SMART_FOLDER_PKG))
        assertTrue(BackupManager.isSpecialDockPackage(DockSpecialRef.POCKET_PAIR_PKG))
        assertFalse(BackupManager.isSpecialDockPackage("com.example.app"))

        val installed = setOf("com.android.chrome")
        assertTrue(
            BackupManager.isValidShortcutEntry(
                pkg = "com.android.chrome",
                activity = "",
                hasPackage = { it in installed },
                hasActivity = { _, _ -> false }
            )
        )
        assertTrue(
            BackupManager.isValidDockEntry(
                pkg = DockSpecialRef.POCKET_HUB_PKG,
                activity = "",
                hasPackage = { false },
                hasActivity = { _, _ -> false }
            )
        )
    }

    @Test
    fun safUtils_matchesChild_isCaseInsensitiveAndRespectsDirFilter() {
        assertTrue(com.pocketlauncher.data.games.SafUtils.matchesChild("Covers", isDirectory = true, targetName = "covers", directoryOnly = true))
        assertTrue(com.pocketlauncher.data.games.SafUtils.matchesChild("covers.png", isDirectory = false, targetName = "COVERS.PNG", directoryOnly = false))
        assertFalse(com.pocketlauncher.data.games.SafUtils.matchesChild("Covers", isDirectory = true, targetName = "covers", directoryOnly = false))
        assertFalse(com.pocketlauncher.data.games.SafUtils.matchesChild("covers.png", isDirectory = false, targetName = "covers.png", directoryOnly = true))
    }

    @Test
    fun unifiedDiscParser_extractDiscInfoAndDescriptorStayConsistent() {
        val info = com.pocketlauncher.data.games.GameLibraryUtils.extractDiscInfo("Metal Gear Solid (USA) (Disc 2).chd")
        val desc = com.pocketlauncher.data.games.GameLibraryUtils.extractDiscDescriptor("Metal Gear Solid (USA) (Disc 2).chd")
        assertTrue(info != null && desc != null)
        assertEquals(2, info!!.discSortKey)
        assertEquals(2, desc!!.discOrder)
        assertEquals(info.groupBase.lowercase(), desc.groupKey)

        val sideB = com.pocketlauncher.data.games.GameLibraryUtils.extractDiscDescriptor("Zelda (Side B).fds")
        assertEquals(2, sideB?.discOrder)
    }
}
