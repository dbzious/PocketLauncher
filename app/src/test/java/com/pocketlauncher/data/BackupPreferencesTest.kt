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
}
