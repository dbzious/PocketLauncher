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
}
