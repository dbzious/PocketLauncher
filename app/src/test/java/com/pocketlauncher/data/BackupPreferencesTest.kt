package com.pocketlauncher.data

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupPreferencesTest {
    @Test fun installationStateIsNotTransferred() {
        listOf("welcome_tour_pending", "welcome_tour_initialized", "welcome_tour_page", "device_type", "dual_screen_mode_enabled", "defaults_version", "new_install_defaults", "default_home_pending", "prompted_accessibility").forEach {
            assertFalse(it, BackupManager.isTransferableSetting(it))
        }
    }

    @Test fun userPreferencesRemainTransferable() {
        listOf(
            "primary_grid_cols",
            "secondary_contextual_gamepad_hints",
            "primary_dynamic_colors",
            "primary_custom_theme_color",
            "primary_folder_style",
            "secondary_folder_style",
            "ui_sound_pack",
            "ui_sound_volume",
            "console_status_bar_show_temp",
            "game_hub_sgdb_api_key",
            "game_hub_custom_emulators",
            "bottom_hub_notes_list",
            "gamepad_short_bindings",
            "screen_swap_enabled",
            "primary_hidden_pkgs"
        ).forEach {
            assertTrue(it, BackupManager.isTransferableSetting(it))
        }
    }

    @Test fun credentialsAreExcludedWhenIncludeCredentialsIsFalse() {
        val creds = listOf(
            "game_hub_ss_password",
            "game_hub_ra_api_key",
            "game_hub_tgdb_api_key",
            "game_hub_sgdb_api_key"
        )
        creds.forEach { key ->
            assertFalse("$key must be excluded when includeCredentials=false", BackupManager.isTransferableSetting(key, includeCredentials = false))
            assertTrue("$key must be included when includeCredentials=true", BackupManager.isTransferableSetting(key, includeCredentials = true))
        }
    }

    @Test fun pinnedShortcutsAndSpecialDockRefsArePreservedOnRestore() {
        val installed = setOf("com.example.browser", "com.example.game")
        val activities = setOf("com.example.game" to "com.example.game.MainActivity")
        val hasPkg: (String) -> Boolean = { it in installed }
        val hasAct: (String, String) -> Boolean = { p, a -> (p to a) in activities }

        // Pinned shortcut with blank activityName is kept when package is installed
        assertTrue(BackupManager.isValidShortcutEntry("com.example.browser", "", hasPkg, hasAct))
        assertFalse(BackupManager.isValidShortcutEntry("com.missing.app", "", hasPkg, hasAct))
        // Normal shortcut requires valid activity
        assertTrue(BackupManager.isValidShortcutEntry("com.example.game", "com.example.game.MainActivity", hasPkg, hasAct))
        assertFalse(BackupManager.isValidShortcutEntry("com.example.game", "com.example.game.Missing", hasPkg, hasAct))
        // Special Dock refs are always preserved
        assertTrue(BackupManager.isValidDockEntry(DockSpecialRef.POCKET_HUB_PKG, "main", hasPkg, hasAct))
        assertTrue(BackupManager.isValidDockEntry(DockSpecialRef.SMART_FOLDER_PKG, "GAMES", hasPkg, hasAct))
        assertTrue(BackupManager.isValidDockEntry(DockSpecialRef.POCKET_PAIR_PKG, "a|b", hasPkg, hasAct))
    }

    @Test fun inspectBackupParsesFullBackupWithCredentialsAndRelinkWarning() {
        val raw = """
            {
              "app": "PocketLauncher",
              "schemaVersion": 3,
              "exportedAt": 1735689600000,
              "sourceInstallation": "install-retroid",
              "sourceDevice": "Retroid Pocket Duo",
              "settings": {
                "game_hub_roms_uri": { "type": "string", "value": "content://com.android.externalstorage.documents/tree/SD%3Aroms" },
                "game_hub_sgdb_api_key": { "type": "string", "value": "secret-key" }
              },
              "grid": {
                "grid_items_primary": {
                  "type": "string",
                  "value": "[{\"id\":\"1\",\"type\":\"shortcut\",\"page\":0},{\"id\":\"2\",\"type\":\"folder\",\"page\":1},{\"id\":\"3\",\"type\":\"widget\",\"page\":1}]"
                },
                "grid_dock_primary": {
                  "type": "string",
                  "value": "[{\"slot\":0,\"packageName\":\"a\"},{\"slot\":1,\"packageName\":\"b\"}]"
                },
                "grid_items_secondary": {
                  "type": "string",
                  "value": "[{\"id\":\"4\",\"type\":\"shortcut\",\"page\":0}]"
                }
              },
              "pocketHub": {
                "collections": [{"id":"c1"}],
                "smartCollections": [{"id":"s1"}],
                "gameUserState": [{"systemId":"nes","fileName":"mario.nes"}],
                "hiddenGameIds": ["nes:old.nes"],
                "activityLog": { "sessions": [{"gameId":"nes:mario.nes"}] }
              }
            }
        """.trimIndent()

        val summary = BackupManager.inspectBackup(raw, currentInstallationId = "install-odin")
        org.junit.Assert.assertNotNull(summary)
        summary!!
        org.junit.Assert.assertEquals(3, summary.schemaVersion)
        org.junit.Assert.assertEquals(1735689600000L, summary.exportedAtMillis)
        org.junit.Assert.assertEquals("Retroid Pocket Duo", summary.sourceDevice)
        assertFalse(summary.isSameInstallation)
        org.junit.Assert.assertEquals(2, summary.homeAppAndShortcutCount)
        org.junit.Assert.assertEquals(1, summary.homeFolderCount)
        org.junit.Assert.assertEquals(1, summary.homeWidgetCount)
        org.junit.Assert.assertEquals(2, summary.dockItemCount)
        org.junit.Assert.assertEquals(2, summary.screenCount)
        org.junit.Assert.assertEquals(3, summary.totalPages)
        assertTrue(summary.hasPocketHubData)
        org.junit.Assert.assertEquals(2, summary.pocketHubCollectionsCount)
        org.junit.Assert.assertEquals(1, summary.pocketHubMetadataCount)
        org.junit.Assert.assertEquals(1, summary.pocketHubHiddenCount)
        assertTrue(summary.hasActivityLog)
        assertTrue(summary.includesCredentials)
        assertTrue(summary.needsFolderRelink)

        val sameDeviceSummary = BackupManager.inspectBackup(raw, currentInstallationId = "install-retroid")!!
        assertTrue(sameDeviceSummary.isSameInstallation)
        assertFalse(sameDeviceSummary.needsFolderRelink)
    }

    @Test fun inspectBackupHandlesLegacyMinimalBackupWithoutCredentials() {
        val raw = """
            {
              "app": "PocketLauncher",
              "schemaVersion": 1,
              "settings": {},
              "grid": {}
            }
        """.trimIndent()
        val summary = BackupManager.inspectBackup(raw, currentInstallationId = "install-a")
        org.junit.Assert.assertNotNull(summary)
        summary!!
        org.junit.Assert.assertEquals(1, summary.schemaVersion)
        org.junit.Assert.assertNull(summary.sourceDevice)
        org.junit.Assert.assertNull(summary.exportedAtMillis)
        assertFalse(summary.hasPocketHubData)
        assertFalse(summary.includesCredentials)
        assertFalse(summary.needsFolderRelink)
    }

    @Test fun inspectBackupRejectsInvalidOrForeignJson() {
        org.junit.Assert.assertNull(BackupManager.inspectBackup("not json", "install-a"))
        org.junit.Assert.assertNull(BackupManager.inspectBackup("{\"app\":\"OtherApp\",\"schemaVersion\":1}", "install-a"))
        org.junit.Assert.assertNull(BackupManager.inspectBackup("{\"app\":\"PocketLauncher\",\"schemaVersion\":99}", "install-a"))
    }
}
