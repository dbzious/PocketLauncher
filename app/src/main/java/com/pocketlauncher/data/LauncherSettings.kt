package com.pocketlauncher.data

import android.content.Context
import com.pocketlauncher.R
import com.pocketlauncher.input.GamepadButton
import com.pocketlauncher.input.GamepadCommand
import com.pocketlauncher.input.defaultGamepadLongBindings
import com.pocketlauncher.input.defaultGamepadShortBindings
import com.pocketlauncher.input.legacyGamepadLongBindings
import com.pocketlauncher.input.legacyGamepadShortBindings
import com.pocketlauncher.ui.settings.snapPercentage
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object LauncherSettings {
    private const val PREFS_NAME = "pocket_launcher_settings"
    private const val KEY_SYNC_SCREENS = "sync_screens"
    private const val KEY_DUAL_SCREEN_MODE = "dual_screen_mode_enabled"
    private const val KEY_DEVICE_TYPE = "device_type"
    private const val KEY_ICON_SWIPE_GESTURES = "icon_swipe_gestures_enabled"
    private const val KEY_APP_LANGUAGE = "app_language"
    private const val KEY_SWIPE_DOWN_ONE = "swipe_down_one_finger"
    private const val KEY_SWIPE_DOWN_TWO = "swipe_down_two_fingers"
    private const val KEY_R3_SHORTCUT = "r3_shortcut_component"
    private const val KEY_R3_SHORTCUT_SECONDARY = "r3_shortcut_secondary"
    private const val KEY_L3_SHORTCUT = "l3_shortcut_component"
    private const val KEY_L3_SHORTCUT_SECONDARY = "l3_shortcut_secondary"
    private const val KEY_HAPTIC = "haptic_enabled"
    private const val KEY_ANIMATIONS = "animations_enabled"
    private const val KEY_UI_SOUNDS = "ui_sounds_enabled"
    private const val KEY_UI_SOUND_PACK = "ui_sound_pack"
    private const val KEY_UI_SOUND_VOLUME = "ui_sound_volume"
    private const val KEY_CONSOLE_STATUS_BAR_TEMP = "console_status_bar_show_temp"
    private const val KEY_DYNAMIC_COLORS = "dynamic_colors"
    private const val KEY_THEME_COLOR = "theme_color"
    private const val KEY_CUSTOM_THEME_COLOR = "custom_theme_color"
    private const val KEY_DRAWER_TRANSPARENCY = "drawer_transparency"
    private const val KEY_AUTO_UPDATES = "auto_check_updates"
    private const val KEY_GAMEPAD_NAV = "gamepad_nav_enabled"
    private const val KEY_GAMEPAD_HINTS = "contextual_gamepad_hints"
    private const val KEY_GAMEPAD_SHORT_BINDINGS = "gamepad_short_bindings"
    private const val KEY_GAMEPAD_LONG_BINDINGS = "gamepad_long_bindings"
    private const val KEY_GAMEPAD_BINDINGS_V2_MIGRATED = "gamepad_bindings_v2_migrated"
    private const val KEY_SCREEN_SWAP_ENABLED = "screen_swap_enabled"
    private const val KEY_BOTTOM_SCREEN_TOOLS_ENABLED = "bottom_screen_tools_enabled"
    private const val KEY_HIDE_DOCK_IN_BOTTOM_HUB = "hide_dock_in_bottom_hub"
    private const val KEY_TRACKPAD_SENSITIVITY = "trackpad_sensitivity"
    private const val KEY_TRACKPAD_HAPTIC_ENABLED = "trackpad_haptic_enabled"
    private const val KEY_TRACKPAD_SCROLL_SENSITIVITY = "trackpad_scroll_sensitivity"
    private const val KEY_TRACKPAD_INVERT_SCROLL = "trackpad_invert_scroll"
    private const val KEY_ENABLED_BOTTOM_HUB_TABS = "enabled_bottom_hub_tabs"
    private const val KEY_BOTTOM_HUB_DEFAULT_TAB = "bottom_hub_default_tab"
    private const val KEY_BOTTOM_HUB_TAB_ORDER = "bottom_hub_tab_order"
    private const val KEY_BOTTOM_HUB_NOTES = "bottom_hub_notes"
    private const val KEY_GAME_HUB_ROMS_URI = "game_hub_roms_uri"
    private const val KEY_GAME_HUB_MEDIA_URI = "game_hub_media_uri"
    private const val KEY_GAME_HUB_DATA_URI = "game_hub_data_uri"
    private const val KEY_GAME_HUB_SS_USER = "game_hub_ss_user"
    private const val KEY_GAME_HUB_SS_PASSWORD = "game_hub_ss_password"
    private const val KEY_GAME_HUB_RA_USERNAME = "game_hub_ra_username"
    private const val KEY_GAME_HUB_RA_API_KEY = "game_hub_ra_api_key"
    private const val KEY_GAME_HUB_TOUR_COMPLETED = "game_hub_tour_completed"
    private const val KEY_GAME_HUB_SYSTEM_VIEW_MODE = "game_hub_system_view_mode"
    private const val KEY_GAME_HUB_GAMES_VIEW_MODE = "game_hub_games_view_mode"
    private const val KEY_GAME_HUB_FAVORITES_FIRST = "game_hub_favorites_first"
    private const val KEY_GAME_HUB_PREFER_METADATA_TITLES = "game_hub_prefer_metadata_titles"
    private const val KEY_GAME_HUB_SLIDESHOW_ENABLED = "game_hub_slideshow_enabled"
    private const val KEY_GAME_HUB_SHOW_ANDROID_GAMES = "game_hub_show_android_games"
    private const val KEY_GAME_HUB_SHOW_EMPTY_SYSTEMS = "game_hub_show_empty_systems"
    private const val KEY_GAME_HUB_SHOW_ALL_GAMES = "game_hub_show_all_games"
    private const val KEY_GAME_HUB_SHOW_FAVORITES = "game_hub_show_favorites"
    private const val KEY_GAME_HUB_SHOW_RECENTS = "game_hub_show_recents"
    private const val KEY_GAME_HUB_SHOW_ACTIVITY_LOG = "game_hub_show_activity_log"
    private const val KEY_GAME_HUB_SHOW_SURPRISE_ME = "game_hub_show_surprise_me"
    private const val KEY_GAME_HUB_SCRAPER_REGION = "game_hub_scraper_region"
    private const val KEY_GAME_HUB_RA_PREFER_HARDCORE = "game_hub_ra_prefer_hardcore"
    private const val KEY_GAME_HUB_ESDE_THEME = "game_hub_esde_theme"
    private const val KEY_GAME_HUB_THEME_LOGOS = "game_hub_theme_logos"
    private const val KEY_GAME_HUB_THEME_BGS = "game_hub_theme_bgs"
    private const val KEY_GAME_HUB_BG_STYLE = "game_hub_bg_style"
    private const val KEY_GAME_HUB_BACKDROP_DIM = "game_hub_backdrop_dim"
    private const val KEY_GAME_HUB_SYSTEM_CARD_BLUR = "game_hub_system_card_blur"
    private const val KEY_GAME_HUB_SYSTEM_CARD_DIM = "game_hub_system_card_dim"
    private const val KEY_GAME_HUB_COMPANION_DIM = "game_hub_companion_dim"
    private const val KEY_GAME_HUB_COMPANION_BLUR_DP = "game_hub_companion_blur_dp"
    private const val KEY_GAME_HUB_COMPANION_BLUR_PCT = "game_hub_companion_blur_pct"
    private const val KEY_GAME_HUB_HERO_DIM = "game_hub_hero_dim"
    private const val KEY_GAME_HUB_HERO_BLUR_PCT = "game_hub_hero_blur_pct"
    private const val KEY_GAME_HUB_AUTO_DIM_BOTTOM_ON_LAUNCH = "game_hub_auto_dim_bottom_on_launch"
    private const val KEY_GAME_HUB_AUTO_SYNC_COMPANION = "game_hub_auto_sync_companion"
    private const val KEY_GAME_HUB_PREFERRED_HOST_SCREEN = "game_hub_preferred_host_screen"
    private const val KEY_GAME_HUB_DISPLAY_MODE = "game_hub_display_mode"
    private const val KEY_GAME_HUB_DENSITY = "game_hub_density"
    private const val KEY_GAME_HUB_GAMES_DENSITY = "game_hub_games_density"
    private const val KEY_GAME_HUB_COVER_FIT = "game_hub_cover_fit"
    private const val KEY_GAME_HUB_SHOW_PHYSICAL = "game_hub_show_physical"
    private const val KEY_GAME_HUB_SLIDESHOW_SEC = "game_hub_slideshow_sec"
    private const val KEY_GAME_HUB_CORNER_RADIUS = "game_hub_corner_radius"
    private const val KEY_GAME_HUB_GAMES_CORNER_RADIUS = "game_hub_games_corner_radius"
    private const val KEY_GAME_HUB_BACKDROP_BLUR = "game_hub_backdrop_blur"
    private const val KEY_GAME_HUB_BACKDROP_BLUR_PCT = "game_hub_backdrop_blur_pct"

    const val MAX_WINDOW_BLUR_RADIUS = 150f
    private const val BLUR_WINDOW_TO_RENDER_SIGMA_DIVISOR = 2.7f

    internal fun migrateLegacyBlurDpToFraction(dp: Int): Float =
        snapPercentage(dp.coerceIn(0, 24) / 24f)

    fun blurFractionToWindowRadius(fraction: Float): Float =
        fraction.coerceIn(0f, 1f) * MAX_WINDOW_BLUR_RADIUS

    fun blurFractionToRenderDp(fraction: Float, density: Float): Float {
        val f = fraction.coerceIn(0f, 1f)
        if (f <= 0.001f || density <= 0f) return 0f
        return (f * MAX_WINDOW_BLUR_RADIUS / BLUR_WINDOW_TO_RENDER_SIGMA_DIVISOR) / density
    }

    private fun loadBlurFraction(
        sp: android.content.SharedPreferences,
        pctKey: String,
        legacyDpKey: String
    ): Float = when {
        sp.contains(pctKey) -> snapPercentage(sp.getFloat(pctKey, 0f))
        sp.contains(legacyDpKey) -> migrateLegacyBlurDpToFraction(sp.getInt(legacyDpKey, 0))
        else -> 0f
    }
    private const val KEY_GAME_HUB_SHOW_SYS_BADGES = "game_hub_show_sys_badges"
    private const val KEY_GAME_HUB_SHOW_SYS_NAMES = "game_hub_show_sys_names"
    private const val KEY_GAME_HUB_SHOW_PLAYTIME_LIST = "game_hub_show_playtime_list"
    private const val KEY_GAME_HUB_SHOW_MARQUEE = "game_hub_show_marquee"
    private const val KEY_GAME_HUB_SHOW_SINGLE_SCREEN_HERO = "game_hub_show_single_screen_hero"
    private const val KEY_GAME_HUB_AMOLED = "game_hub_amoled"
    private const val KEY_GAME_HUB_THEME_COLOR = "game_hub_theme_color"
    private const val KEY_GAME_HUB_THEME_BG_VARIANT = "game_hub_theme_bg_variant"
    private const val KEY_GAME_HUB_SYSTEM_CARD_GAME_ART = "game_hub_system_card_game_art"
    private const val KEY_GAME_HUB_SCRAPER_PROVIDER = "game_hub_scraper_provider"
    private const val KEY_GAME_HUB_TGDB_API_KEY = "game_hub_tgdb_api_key"
    private const val KEY_GAME_HUB_SGDB_API_KEY = "game_hub_sgdb_api_key"
    private const val KEY_GAME_HUB_USE_USAGE_STATS = "game_hub_use_usage_stats_playtime"
    private const val KEY_GAME_HUB_SCRAPE_METADATA = "game_hub_scrape_metadata"
    private const val KEY_GAME_HUB_SCRAPE_COVERS = "game_hub_scrape_covers"
    private const val KEY_GAME_HUB_SCRAPE_BACKCOVERS = "game_hub_scrape_backcovers"
    private const val KEY_GAME_HUB_SCRAPE_3DBOXES = "game_hub_scrape_3dboxes"
    private const val KEY_GAME_HUB_SCRAPE_SCREENSHOTS = "game_hub_scrape_screenshots"
    private const val KEY_GAME_HUB_SCRAPE_TITLESCREENS = "game_hub_scrape_titlescreens"
    private const val KEY_GAME_HUB_SCRAPE_FANART = "game_hub_scrape_fanart"
    private const val KEY_GAME_HUB_SCRAPE_MARQUEES = "game_hub_scrape_marquees"
    private const val KEY_GAME_HUB_SCRAPE_PHYSICAL = "game_hub_scrape_physical"
    private const val KEY_GAME_HUB_SCRAPE_MIXIMAGES = "game_hub_scrape_miximages"
    private const val KEY_GAME_HUB_SCRAPE_VIDEOS = "game_hub_scrape_videos"
    private const val KEY_GAME_HUB_SCRAPE_MANUALS = "game_hub_scrape_manuals"
    private const val KEY_GAME_HUB_ART_STYLE = "game_hub_art_style"
    private const val KEY_GAME_HUB_VIDEO_SOUND = "game_hub_video_sound"
    private const val KEY_GAME_HUB_ENABLED = "game_hub_enabled"
    private const val KEY_GAME_HUB_USE_LAUNCHER_WALLPAPER = "game_hub_use_launcher_wallpaper"
    private const val KEY_GAME_HUB_USE_GAME_ART_BACKDROP = "game_hub_use_game_art_backdrop"
    private const val KEY_GAME_HUB_SYSTEM_FEATURED_GAMES = "game_hub_system_featured_games"
    private const val KEY_GAME_HUB_CUSTOM_SYSTEM_ORDER = "game_hub_custom_system_order"
    private const val KEY_GAME_HUB_HIDDEN_SYSTEMS = "game_hub_hidden_systems"
    private const val KEY_GAME_HUB_SYSTEM_EMULATORS = "game_hub_system_emulators"
    private const val KEY_GAME_HUB_GAME_PREFERRED_SCREENS = "game_hub_game_preferred_screens"
    private const val KEY_GAME_HUB_SYSTEM_PREFERRED_SCREENS = "game_hub_system_preferred_screens"
    private const val KEY_GAME_HUB_DEFAULT_DISCS = "game_hub_default_discs"
    private const val KEY_GAME_HUB_RETROARCH_CORES = "game_hub_retroarch_cores"
    private const val KEY_GAME_HUB_CUSTOM_FOLDERS = "game_hub_custom_folders"
    private const val KEY_GAME_HUB_CUSTOM_EMULATORS = "game_hub_custom_emulators"

    val DEFAULT_BOTTOM_HUB_TAB_ORDER = listOf("TRACKPAD", "MEDIA", "NOTES", "STOPWATCH", "SYSTEM")
    val DEFAULT_BOTTOM_HUB_TABS = DEFAULT_BOTTOM_HUB_TAB_ORDER.toSet()

    fun normalizeBottomHubOrder(rawOrder: List<String>): List<String> {
        val valid = rawOrder.filter { it in DEFAULT_BOTTOM_HUB_TABS }.distinct()
        return valid + DEFAULT_BOTTOM_HUB_TAB_ORDER.filter { it !in valid }
    }

    fun resolveOrderedEnabledTabs(order: List<String>, enabled: Set<String>): List<String> {
        val normalized = normalizeBottomHubOrder(order)
        return normalized.filter { it in enabled }.ifEmpty { normalized }
    }

    fun resolveDefaultBottomHubTab(defaultTab: String, order: List<String>, enabled: Set<String>): String {
        val orderedEnabled = resolveOrderedEnabledTabs(order, enabled)
        return if (defaultTab in orderedEnabled) defaultTab else orderedEnabled.first()
    }
    private const val KEY_SWAP_COMBO_FIRST = "swap_combo_first"
    private const val KEY_SWAP_COMBO_SECOND = "swap_combo_second"
    private const val KEY_LAST_UPDATE_CHECK_MS = "last_update_check_ms"
    private const val KEY_PROMPTED_DEFAULT_HOME = "prompted_default_home"
    private const val KEY_PROMPTED_CATEGORIES = "prompted_categories"
    private const val KEY_PROMPTED_ACCESSIBILITY = "prompted_accessibility"
    private const val KEY_FAVORITE_COMPONENTS = "favorite_components"
    private const val KEY_RECENT_COMPONENTS = "recent_components"
    private const val KEY_CUSTOM_CATEGORIES = "custom_categories"
    private const val KEY_PREFERRED_SCREEN_MAP = "preferred_screen_map"

    private val _prefs = MutableStateFlow(LauncherPrefs())
    val prefs: StateFlow<LauncherPrefs> = _prefs.asStateFlow()

    internal fun isFreshInstallPrefs(
        hasNewInstallFlag: Boolean,
        settingsEmpty: Boolean,
        gridEmpty: Boolean
    ): Boolean = hasNewInstallFlag || (settingsEmpty && gridEmpty)

    fun load(context: Context) {
        val sp = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        // A secondary activity or service can load preferences before MainActivity.
        // Identify a genuinely fresh installation here as well, without touching an
        // existing home layout if settings have been lost or restored separately.
        val wasFreshInstall = isFreshInstallPrefs(
            hasNewInstallFlag = sp.getBoolean("new_install_defaults", false),
            settingsEmpty = sp.all.isEmpty(),
            gridEmpty = context.getSharedPreferences("pocket_launcher_grid_prefs", Context.MODE_PRIVATE).all.isEmpty()
        )
        if (wasFreshInstall && !sp.getBoolean("new_install_defaults", false)) {
            sp.edit().putBoolean("new_install_defaults", true).putBoolean("default_home_pending", true).apply()
        }
        if (!sp.contains("defaults_version")) {
            if (!sp.getBoolean("new_install_defaults", false) && sp.all.isNotEmpty()) {
                val legacyPortrait = sp.getString(KEY_DEVICE_TYPE, null) == DeviceType.PHONE.name
                saveScreen(sp, "primary", loadScreen(sp, "primary", legacyPortrait, legacy = true))
                saveScreen(sp, "secondary", loadScreen(sp, "secondary", false, legacy = true))
            }
            sp.edit().putInt("defaults_version", 2).remove("new_install_defaults").apply()
        }
        val sync = sp.getBoolean(KEY_SYNC_SCREENS, true)
        val hasSecondDisplay = (context.getSystemService(Context.DISPLAY_SERVICE) as android.hardware.display.DisplayManager)
            .displays.any { it.displayId != android.view.Display.DEFAULT_DISPLAY }
        val isPortrait = context.resources.configuration.orientation == android.content.res.Configuration.ORIENTATION_PORTRAIT
        val deviceType = sp.getString(KEY_DEVICE_TYPE, null)?.let { raw ->
            runCatching { DeviceType.valueOf(raw) }.getOrNull()
        } ?: when {
            hasSecondDisplay && sp.getBoolean(KEY_DUAL_SCREEN_MODE, true) -> DeviceType.DUAL_SCREEN_CONSOLE
            hasSecondDisplay -> DeviceType.CONSOLE
            isPortrait -> DeviceType.PHONE
            else -> DeviceType.CONSOLE
        }
        if (!sp.contains(KEY_DEVICE_TYPE)) sp.edit().putString(KEY_DEVICE_TYPE, deviceType.name).apply()
        val r3Shortcut = sp.getString(KEY_R3_SHORTCUT, null)?.takeIf { it.isNotBlank() }
        val r3Secondary = sp.getBoolean(KEY_R3_SHORTCUT_SECONDARY, false)
        val l3Shortcut = sp.getString(KEY_L3_SHORTCUT, null)?.takeIf { it.isNotBlank() }
        val l3Secondary = sp.getBoolean(KEY_L3_SHORTCUT_SECONDARY, true)
        val haptic = sp.getBoolean(KEY_HAPTIC, true)
        val animations = sp.getBoolean(KEY_ANIMATIONS, true)
        val uiSounds = sp.getBoolean(KEY_UI_SOUNDS, false)
        val dynamicColors = sp.getBoolean(KEY_DYNAMIC_COLORS, true)
        val autoUpdates = sp.getBoolean(KEY_AUTO_UPDATES, true)
        val gamepadNav = sp.getBoolean(KEY_GAMEPAD_NAV, true)
        if (!sp.getBoolean(KEY_GAMEPAD_BINDINGS_V2_MIGRATED, false)) {
            if (!wasFreshInstall) {
                val preservedShort = legacyGamepadShortBindings() + parseBindingsMap(sp.getString(KEY_GAMEPAD_SHORT_BINDINGS, null))
                val preservedLong = legacyGamepadLongBindings() + parseBindingsMap(sp.getString(KEY_GAMEPAD_LONG_BINDINGS, null))
                sp.edit()
                    .putString(KEY_GAMEPAD_SHORT_BINDINGS, encodeStringMap(preservedShort.map { (k, v) -> k.name to v.name }.toMap()))
                    .putString(KEY_GAMEPAD_LONG_BINDINGS, encodeStringMap(preservedLong.map { (k, v) -> k.name to v.name }.toMap()))
                    .putBoolean(KEY_GAMEPAD_BINDINGS_V2_MIGRATED, true)
                    .apply()
            } else {
                sp.edit().putBoolean(KEY_GAMEPAD_BINDINGS_V2_MIGRATED, true).apply()
            }
        }
        val shortBindings = defaultGamepadShortBindings() + parseBindingsMap(sp.getString(KEY_GAMEPAD_SHORT_BINDINGS, null))
        val longBindings = defaultGamepadLongBindings() + parseBindingsMap(sp.getString(KEY_GAMEPAD_LONG_BINDINGS, null))
        val swapFirst = if (sp.contains(KEY_SWAP_COMBO_FIRST)) {
            parseGamepadButton(sp.getString(KEY_SWAP_COMBO_FIRST, null))
        } else {
            GamepadButton.START
        }
        val swapSecond = if (sp.contains(KEY_SWAP_COMBO_SECOND)) {
            parseGamepadButton(sp.getString(KEY_SWAP_COMBO_SECOND, null))
        } else {
            GamepadButton.SELECT
        }
        val promptedDefaultHome = sp.getBoolean(KEY_PROMPTED_DEFAULT_HOME, false)
        val promptedCategories = sp.getBoolean(KEY_PROMPTED_CATEGORIES, false)
        val promptedAccessibility = sp.getBoolean(KEY_PROMPTED_ACCESSIBILITY, false)
        val favorites = (sp.getStringSet(KEY_FAVORITE_COMPONENTS, emptySet()) ?: emptySet()).toSet()
        val recents = (sp.getString(KEY_RECENT_COMPONENTS, null) ?: "")
            .split('|')
            .filter { it.isNotBlank() }
        val customCats = parseStringMap(sp.getString(KEY_CUSTOM_CATEGORIES, null))
            .mapNotNull { (k, v) -> runCatching { k to AppCategory.valueOf(v) }.getOrNull() }
            .toMap()
        val preferredScreens = parseStringMap(sp.getString(KEY_PREFERRED_SCREEN_MAP, null))
            .filterValues { it == "primary" || it == "secondary" }
        val portrait = deviceType == DeviceType.PHONE
        val primary = loadScreen(sp, "primary", portrait)
        val secondary = loadScreen(sp, "secondary", false)
        _prefs.value = LauncherPrefs(
            syncScreens = sync,
            deviceType = deviceType,
            appLanguage = readAppLanguage(context),
            r3ShortcutComponent = r3Shortcut,
            r3ShortcutSecondary = r3Secondary,
            l3ShortcutComponent = l3Shortcut,
            l3ShortcutSecondary = l3Secondary,
            hapticEnabled = haptic,
            animationsEnabled = animations,
            uiSoundsEnabled = uiSounds,
            uiSoundPack = UiSoundPack.fromName(sp.getString(KEY_UI_SOUND_PACK, UiSoundPack.MODERN.name)),
            uiSoundVolume = sp.getFloat(KEY_UI_SOUND_VOLUME, 0.75f).coerceIn(0.1f, 1.0f),
            consoleStatusBarShowTemp = sp.getBoolean(KEY_CONSOLE_STATUS_BAR_TEMP, false),
            useDynamicColors = dynamicColors,
            themeColor = sp.getInt(KEY_THEME_COLOR, 0).coerceIn(0, 12),
            customThemeColor = sp.getInt(KEY_CUSTOM_THEME_COLOR, 0xFF6750A4.toInt()),
            autoCheckUpdates = autoUpdates,
            gamepadNavigationEnabled = gamepadNav,
            contextualGamepadHintsEnabled = sp.getBoolean(KEY_GAMEPAD_HINTS, true),
            gamepadShortBindings = shortBindings,
            gamepadLongBindings = longBindings,
            screenSwapEnabled = sp.getBoolean(KEY_SCREEN_SWAP_ENABLED, true),
            bottomScreenToolsEnabled = sp.getBoolean(KEY_BOTTOM_SCREEN_TOOLS_ENABLED, false),
            hideDockInBottomHub = sp.getBoolean(KEY_HIDE_DOCK_IN_BOTTOM_HUB, true),
            trackpadSensitivity = sp.getFloat(KEY_TRACKPAD_SENSITIVITY, 1.65f).coerceIn(0.8f, 3.0f),
            trackpadHapticEnabled = sp.getBoolean(KEY_TRACKPAD_HAPTIC_ENABLED, true),
            trackpadScrollSensitivity = sp.getFloat(KEY_TRACKPAD_SCROLL_SENSITIVITY, 1.0f).coerceIn(0.4f, 2.5f),
            trackpadInvertScroll = sp.getBoolean(KEY_TRACKPAD_INVERT_SCROLL, false),
            enabledBottomHubTabs = sp.getStringSet(KEY_ENABLED_BOTTOM_HUB_TABS, null)
                ?.filter { it in DEFAULT_BOTTOM_HUB_TABS }
                ?.toSet()
                ?.takeIf { it.isNotEmpty() }
                ?: DEFAULT_BOTTOM_HUB_TABS,
            bottomHubTabOrder = normalizeBottomHubOrder(
                sp.getString(KEY_BOTTOM_HUB_TAB_ORDER, null)
                    ?.split(',')
                    ?.map { it.trim() }
                    ?: DEFAULT_BOTTOM_HUB_TAB_ORDER
            ),
            bottomHubDefaultTab = run {
                val enabled = sp.getStringSet(KEY_ENABLED_BOTTOM_HUB_TABS, null)
                    ?.filter { it in DEFAULT_BOTTOM_HUB_TABS }
                    ?.toSet()
                    ?.takeIf { it.isNotEmpty() }
                    ?: DEFAULT_BOTTOM_HUB_TABS
                val order = normalizeBottomHubOrder(
                    sp.getString(KEY_BOTTOM_HUB_TAB_ORDER, null)
                        ?.split(',')
                        ?.map { it.trim() }
                        ?: DEFAULT_BOTTOM_HUB_TAB_ORDER
                )
                resolveDefaultBottomHubTab(
                    sp.getString(KEY_BOTTOM_HUB_DEFAULT_TAB, "TRACKPAD") ?: "TRACKPAD",
                    order,
                    enabled
                )
            },
            gameHubRomsTreeUri = sp.getString(KEY_GAME_HUB_ROMS_URI, null)?.takeIf { it.isNotBlank() },
            gameHubMediaTreeUri = sp.getString(KEY_GAME_HUB_MEDIA_URI, null)?.takeIf { it.isNotBlank() },
            gameHubDataTreeUri = sp.getString(KEY_GAME_HUB_DATA_URI, null)?.takeIf { it.isNotBlank() },
            gameHubScreenScraperUser = sp.getString(KEY_GAME_HUB_SS_USER, null)?.takeIf { it.isNotBlank() },
            gameHubScreenScraperPassword = sp.getString(KEY_GAME_HUB_SS_PASSWORD, null)?.takeIf { it.isNotBlank() },
            gameHubRaUsername = sp.getString(KEY_GAME_HUB_RA_USERNAME, null)?.takeIf { it.isNotBlank() },
            gameHubRaApiKey = sp.getString(KEY_GAME_HUB_RA_API_KEY, null)?.takeIf { it.isNotBlank() },
            gameHubTourCompleted = sp.getBoolean(KEY_GAME_HUB_TOUR_COMPLETED, false),
            gameHubSystemViewMode = sp.getString(KEY_GAME_HUB_SYSTEM_VIEW_MODE, "GRID") ?: "GRID",
            gameHubGamesViewMode = sp.getString(KEY_GAME_HUB_GAMES_VIEW_MODE, "LIST") ?: "LIST",
            gameHubFavoritesFirst = sp.getBoolean(KEY_GAME_HUB_FAVORITES_FIRST, true),
            gameHubPreferMetadataTitles = sp.getBoolean(KEY_GAME_HUB_PREFER_METADATA_TITLES, true),
            gameHubSlideshowEnabled = sp.getBoolean(KEY_GAME_HUB_SLIDESHOW_ENABLED, true),
            gameHubShowAndroidGames = sp.getBoolean(KEY_GAME_HUB_SHOW_ANDROID_GAMES, true),
            gameHubShowEmptySystems = sp.getBoolean(KEY_GAME_HUB_SHOW_EMPTY_SYSTEMS, false),
            gameHubShowAllGames = sp.getBoolean(KEY_GAME_HUB_SHOW_ALL_GAMES, true),
            gameHubShowFavorites = sp.getBoolean(KEY_GAME_HUB_SHOW_FAVORITES, true),
            gameHubShowRecents = sp.getBoolean(KEY_GAME_HUB_SHOW_RECENTS, true),
            gameHubShowActivityLog = sp.getBoolean(KEY_GAME_HUB_SHOW_ACTIVITY_LOG, true),
            gameHubShowSurpriseMe = sp.getBoolean(KEY_GAME_HUB_SHOW_SURPRISE_ME, true),
            gameHubScraperRegion = sp.getString(KEY_GAME_HUB_SCRAPER_REGION, "eu") ?: "eu",
            gameHubRaPreferHardcore = sp.getBoolean(KEY_GAME_HUB_RA_PREFER_HARDCORE, false),
            gameHubEsDeThemeName = sp.getString(KEY_GAME_HUB_ESDE_THEME, "builtin:monochrome")?.takeIf { it.isNotBlank() },
            gameHubThemeUseLogos = true,
            gameHubThemeUseBackgrounds = sp.getBoolean(KEY_GAME_HUB_THEME_BGS, false),
            gameHubBackgroundStyle = sp.getString(KEY_GAME_HUB_BG_STYLE, "TONAL") ?: "TONAL",
            gameHubBackdropDim = snapPercentage(sp.getFloat(KEY_GAME_HUB_BACKDROP_DIM, 0.80f)),
            gameHubSystemCardBlur = snapPercentage(sp.getFloat(KEY_GAME_HUB_SYSTEM_CARD_BLUR, 0.25f)),
            gameHubSystemCardDim = snapPercentage(sp.getFloat(KEY_GAME_HUB_SYSTEM_CARD_DIM, 0.55f)),
            gameHubHeroDim = snapPercentage(
                when {
                    sp.contains(KEY_GAME_HUB_HERO_DIM) -> sp.getFloat(KEY_GAME_HUB_HERO_DIM, 0.45f)
                    sp.contains(KEY_GAME_HUB_COMPANION_DIM) -> sp.getFloat(KEY_GAME_HUB_COMPANION_DIM, 0.25f)
                    else -> 0.45f
                }
            ),
            gameHubHeroBlur = when {
                sp.contains(KEY_GAME_HUB_HERO_BLUR_PCT) -> snapPercentage(sp.getFloat(KEY_GAME_HUB_HERO_BLUR_PCT, 0f))
                sp.contains(KEY_GAME_HUB_COMPANION_BLUR_PCT) || sp.contains(KEY_GAME_HUB_COMPANION_BLUR_DP) ->
                    loadBlurFraction(sp, KEY_GAME_HUB_COMPANION_BLUR_PCT, KEY_GAME_HUB_COMPANION_BLUR_DP)
                else -> 0f
            },
            gameHubAutoDimBottomOnLaunch = sp.getBoolean(KEY_GAME_HUB_AUTO_DIM_BOTTOM_ON_LAUNCH, true),
            gameHubAutoSyncCompanion = sp.getBoolean(KEY_GAME_HUB_AUTO_SYNC_COMPANION, true),
            gameHubPreferredHostScreen = sp.getString(KEY_GAME_HUB_PREFERRED_HOST_SCREEN, "secondary")
                ?.takeIf { it == "primary" || it == "secondary" } ?: "secondary",
            gameHubDisplayMode = sp.getString(KEY_GAME_HUB_DISPLAY_MODE, "BOTH")
                ?.takeIf { it == "BOTTOM" || it == "BOTH" || it == "TOP" } ?: "BOTH",
            gameHubDensity = sp.getString(KEY_GAME_HUB_DENSITY, "LARGE") ?: "LARGE",
            gameHubGamesDensity = sp.getString(KEY_GAME_HUB_GAMES_DENSITY, null)
                ?: (sp.getString(KEY_GAME_HUB_DENSITY, "LARGE") ?: "LARGE"),
            gameHubCoverFit = sp.getString(KEY_GAME_HUB_COVER_FIT, "CROP") ?: "CROP",
            gameHubArtStyle = sp.getString(KEY_GAME_HUB_ART_STYLE, "AUTO") ?: "AUTO",
            gameHubShowPhysicalArt = true,
            gameHubSlideshowIntervalSec = sp.getInt(KEY_GAME_HUB_SLIDESHOW_SEC, 12).coerceIn(3, 12),
            gameHubCornerRadius = sp.getString(KEY_GAME_HUB_CORNER_RADIUS, null)
                ?: sp.getString(KEY_GAME_HUB_GAMES_CORNER_RADIUS, null)
                ?: "SOFT",
            gameHubBackdropBlur = loadBlurFraction(sp, KEY_GAME_HUB_BACKDROP_BLUR_PCT, KEY_GAME_HUB_BACKDROP_BLUR),
            gameHubShowSystemBadges = sp.getBoolean(KEY_GAME_HUB_SHOW_SYS_BADGES, true),
            gameHubShowSystemNames = sp.getBoolean(KEY_GAME_HUB_SHOW_SYS_NAMES, false),
            gameHubShowPlaytimeInList = sp.getBoolean(KEY_GAME_HUB_SHOW_PLAYTIME_LIST, false),
            gameHubShowMarquee = sp.getBoolean(KEY_GAME_HUB_SHOW_MARQUEE, true),
            gameHubShowSingleScreenHero = sp.getBoolean(KEY_GAME_HUB_SHOW_SINGLE_SCREEN_HERO, true),
            gameHubAmoledSurface = sp.getBoolean(KEY_GAME_HUB_AMOLED, false),
            gameHubThemeColor = sp.getInt(KEY_GAME_HUB_THEME_COLOR, -1),
            gameHubThemeBgVariant = sp.getString(KEY_GAME_HUB_THEME_BG_VARIANT, null),
            gameHubSystemCardGameArt = sp.getBoolean(KEY_GAME_HUB_SYSTEM_CARD_GAME_ART, true),
            gameHubScraperProvider = when (val raw = sp.getString(KEY_GAME_HUB_SCRAPER_PROVIDER, "AUTO")?.uppercase()) {
                "TGDB", "SCREENSCRAPER", "AUTO" -> raw
                "STEAMGRIDDB" -> if (!sp.getString(KEY_GAME_HUB_SGDB_API_KEY, null).isNullOrBlank()) "STEAMGRIDDB" else "AUTO"
                else -> "AUTO"
            },
            gameHubTgdbApiKey = sp.getString(KEY_GAME_HUB_TGDB_API_KEY, null),
            gameHubSteamGridDbApiKey = sp.getString(KEY_GAME_HUB_SGDB_API_KEY, null),
            gameHubUseUsageStatsPlaytime = sp.getBoolean(KEY_GAME_HUB_USE_USAGE_STATS, true),
            gameHubScrapeMetadata = sp.getBoolean(KEY_GAME_HUB_SCRAPE_METADATA, true),
            gameHubScrapeCovers = sp.getBoolean(KEY_GAME_HUB_SCRAPE_COVERS, true),
            gameHubScrapeBackcovers = sp.getBoolean(KEY_GAME_HUB_SCRAPE_BACKCOVERS, false),
            gameHubScrape3dBoxes = sp.getBoolean(KEY_GAME_HUB_SCRAPE_3DBOXES, false),
            gameHubScrapeScreenshots = sp.getBoolean(KEY_GAME_HUB_SCRAPE_SCREENSHOTS, true),
            gameHubScrapeTitlescreens = sp.getBoolean(KEY_GAME_HUB_SCRAPE_TITLESCREENS, false),
            gameHubScrapeFanart = sp.getBoolean(KEY_GAME_HUB_SCRAPE_FANART, true),
            gameHubScrapeMarquees = sp.getBoolean(KEY_GAME_HUB_SCRAPE_MARQUEES, true),
            gameHubScrapePhysicalMedia = sp.getBoolean(KEY_GAME_HUB_SCRAPE_PHYSICAL, true),
            gameHubScrapeMiximages = sp.getBoolean(KEY_GAME_HUB_SCRAPE_MIXIMAGES, false),
            gameHubScrapeVideos = sp.getBoolean(KEY_GAME_HUB_SCRAPE_VIDEOS, false),
            gameHubScrapeManuals = sp.getBoolean(KEY_GAME_HUB_SCRAPE_MANUALS, false),
            gameHubVideoSoundEnabled = sp.getBoolean(KEY_GAME_HUB_VIDEO_SOUND, false),
            gameHubEnabled = sp.getBoolean(KEY_GAME_HUB_ENABLED, false),
            gameHubUseLauncherWallpaper = sp.getBoolean(KEY_GAME_HUB_USE_LAUNCHER_WALLPAPER, true),
            gameHubUseGameArtBackdrop = sp.getBoolean(KEY_GAME_HUB_USE_GAME_ART_BACKDROP, false),
            gameHubSystemFeaturedGames = parseStringMap(sp.getString(KEY_GAME_HUB_SYSTEM_FEATURED_GAMES, null)),
            gameHubCustomSystemOrder = parseStringList(sp.getString(KEY_GAME_HUB_CUSTOM_SYSTEM_ORDER, null)),
            gameHubHiddenSystems = sp.getStringSet(KEY_GAME_HUB_HIDDEN_SYSTEMS, emptySet())?.toSet() ?: emptySet(),
            gameHubSystemEmulators = parseStringMap(sp.getString(KEY_GAME_HUB_SYSTEM_EMULATORS, null)),
            gameHubGamePreferredScreens = parseStringMap(sp.getString(KEY_GAME_HUB_GAME_PREFERRED_SCREENS, null)),
            gameHubSystemPreferredScreens = parseStringMap(sp.getString(KEY_GAME_HUB_SYSTEM_PREFERRED_SCREENS, null)),
            gameHubDefaultDiscs = parseStringMap(sp.getString(KEY_GAME_HUB_DEFAULT_DISCS, null)),
            gameHubRetroArchCores = parseStringMap(sp.getString(KEY_GAME_HUB_RETROARCH_CORES, null)),
            gameHubCustomFolders = parseStringMap(sp.getString(KEY_GAME_HUB_CUSTOM_FOLDERS, null)),
            gameHubCustomEmulators = parseCustomEmulators(sp.getString(KEY_GAME_HUB_CUSTOM_EMULATORS, null)),
            swapComboFirst = swapFirst,
            swapComboSecond = swapSecond,
            hasPromptedDefaultHome = promptedDefaultHome,
            hasPromptedCategories = promptedCategories,
            hasPromptedAccessibility = promptedAccessibility,
            favoriteComponents = favorites,
            recentComponents = recents,
            customCategories = customCats,
            preferredScreenByPackage = preferredScreens,
            primary = primary,
            secondary = secondary
        )
    }

    private fun parseStringList(raw: String?): List<String> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = org.json.JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val v = arr.optString(i)
                    if (v.isNotBlank()) add(v)
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun encodeStringList(list: List<String>): String =
        org.json.JSONArray().apply { list.forEach { put(it) } }.toString()

    private fun parseStringMap(raw: String?): Map<String, String> {
        if (raw.isNullOrBlank()) return emptyMap()
        val map = linkedMapOf<String, String>()
        runCatching {
            val obj = org.json.JSONObject(raw)
            obj.keys().forEach { k -> map[k] = obj.optString(k) }
        }
        return map
    }

    private fun encodeStringMap(map: Map<String, String>): String {
        val obj = org.json.JSONObject()
        map.forEach { (k, v) -> obj.put(k, v) }
        return obj.toString()
    }

    private fun defaultScreen(prefix: String, portrait: Boolean): ScreenSettings = ScreenSettings().let { d ->
        when {
            portrait -> d.copy(gridColumns = 4, gridRows = 6, dockStyle = DockStyle.PHONE, dockPosition = DockPosition.BOTTOM)
            prefix == "secondary" -> d.copy(gridColumns = 5, gridRows = 4, iconSizeStep = 1, dockPosition = DockPosition.BOTTOM)
            else -> d
        }
    }

    private fun loadScreen(sp: android.content.SharedPreferences, prefix: String, portrait: Boolean, legacy: Boolean = false): ScreenSettings {
        val d = if (legacy) ScreenSettings().copy(gridColumns = if (portrait) 4 else 6, gridRows = if (portrait) 6 else 4, tintAdaptiveIcons = false, dockEnabled = portrait, dockPosition = DockPosition.BOTTOM, dockIconSizeDp = 42, dockIconSizeMatchesHome = true, dockBackgroundAlpha = .56f, drawerTransparency = .22f, maxBlurRadius = 72f) else defaultScreen(prefix, portrait)
        return ScreenSettings(
            useDynamicColors = sp.getBoolean("${prefix}_dynamic_colors", sp.getBoolean(KEY_DYNAMIC_COLORS, true)),
            themeColor = sp.getInt("${prefix}_theme_color", sp.getInt(KEY_THEME_COLOR, 0)).coerceIn(0, 12),
            customThemeColor = sp.getInt("${prefix}_custom_theme_color", sp.getInt(KEY_CUSTOM_THEME_COLOR, 0xFF6750A4.toInt())),
            gridColumns = sp.getInt("${prefix}_grid_cols", d.gridColumns).coerceIn(3, 12),
            contextualGamepadHintsEnabled = sp.getBoolean("${prefix}_contextual_gamepad_hints", sp.getBoolean(KEY_GAMEPAD_HINTS, true)),
            gridRows = sp.getInt("${prefix}_grid_rows", d.gridRows).coerceIn(3, 12),
            showIconLabels = sp.getBoolean("${prefix}_show_labels", true),
            iconSizeStep = sp.getInt("${prefix}_icon_size_step", d.iconSizeStep).coerceIn(0, 4),
            drawerColumns = sp.getInt("${prefix}_drawer_cols", 6).coerceIn(3, 8),
            drawerIconSizeMatchesHome = sp.getBoolean("${prefix}_drawer_icon_same", true),
            drawerIconSizeStep = sp.getInt("${prefix}_drawer_icon_step", 2).coerceIn(0, 4),
            drawerSearchPosition = runCatching {
                sp.getString("${prefix}_drawer_search_pos", null)?.let { SearchBarPosition.valueOf(it) }
            }.getOrNull() ?: if (sp.getBoolean("${prefix}_drawer_search_bottom", false)) SearchBarPosition.BOTTOM else SearchBarPosition.TOP,
            showCategories = sp.getBoolean("${prefix}_show_categories", false),
            categoryBarPosition = runCatching {
                val raw = sp.getString("${prefix}_category_bar_pos", null)
                if (raw != null) CategoryBarPosition.valueOf(raw)
                else if (sp.getBoolean("${prefix}_show_categories", false)) CategoryBarPosition.LEFT else CategoryBarPosition.HIDDEN
            }.getOrDefault(CategoryBarPosition.LEFT),
            showSystemApps = sp.getBoolean("${prefix}_show_system", true),
            iconPackPackage = sp.getString("${prefix}_icon_pack", null)?.takeIf { it.isNotBlank() },
            tintAdaptiveIcons = sp.getBoolean("${prefix}_tint_adaptive_icons", d.tintAdaptiveIcons),

            folderShape = runCatching {
                FolderShape.valueOf(sp.getString("${prefix}_folder_shape", FolderShape.CIRCLE.name)!!)
            }.getOrDefault(FolderShape.CIRCLE),
            folderStyle = parseFolderStyle(sp.getString("${prefix}_folder_style", null)),
            iconShape = runCatching {
                IconShape.valueOf(sp.getString("${prefix}_icon_shape", IconShape.DEFAULT.name)!!)
            }.getOrDefault(IconShape.DEFAULT),
            dockEnabled = sp.getBoolean("${prefix}_dock_enabled", d.dockEnabled),
            dockStyle = runCatching { DockStyle.valueOf(sp.getString("${prefix}_dock_style", if (portrait) "PHONE" else "CONSOLE")!!) }.getOrDefault(DockStyle.CONSOLE),
            dockPosition = runCatching {
                DockPosition.valueOf(sp.getString("${prefix}_dock_pos", d.dockPosition.name)!!)
            }.getOrDefault(DockPosition.BOTTOM),
            dockIconCount = sp.getInt("${prefix}_dock_count", 5).coerceIn(3, 7),
            dockIconSizeDp = sp.getInt("${prefix}_dock_icon_size_dp", d.dockIconSizeDp).coerceIn(34, 76),
            dockIconSizeMatchesHome = sp.getBoolean("${prefix}_dock_icon_same", d.dockIconSizeMatchesHome),
            dockBackgroundAlpha = sp.getFloat("${prefix}_dock_bg_alpha", d.dockBackgroundAlpha).coerceIn(0f, 1f),
            wallpaperDim = sp.getFloat("${prefix}_wallpaper_dim", 0f).coerceIn(0f, 0.7f),
            drawerTransparency = sp.getFloat("${prefix}_drawer_transparency", sp.getFloat(KEY_DRAWER_TRANSPARENCY, d.drawerTransparency)).coerceIn(0f, 1f),
            maxBlurRadius = sp.getFloat("${prefix}_max_blur_radius", d.maxBlurRadius).coerceIn(0f, 150f),
            iconSwipeGesturesEnabled = sp.getBoolean("${prefix}_icon_swipe", sp.getBoolean(KEY_ICON_SWIPE_GESTURES, true)),
            pairSwipeGesturesEnabled = sp.getBoolean("${prefix}_pair_swipe", true),
            swipeDownOneFinger = runCatching { SwipeDownAction.valueOf(sp.getString("${prefix}_swipe_one", sp.getString(KEY_SWIPE_DOWN_ONE, "NONE")) ?: "NONE") }.getOrDefault(SwipeDownAction.NONE),
            swipeDownTwoFingers = runCatching { SwipeDownAction.valueOf(sp.getString("${prefix}_swipe_two", sp.getString(KEY_SWIPE_DOWN_TWO, "NONE")) ?: "NONE") }.getOrDefault(SwipeDownAction.NONE),
            statusBarMode = sp.getString("${prefix}_status_bar_mode", null)?.let { raw ->
                runCatching { StatusBarMode.valueOf(raw) }.getOrNull()
            } ?: run {
                val legacyImmersive = sp.getBoolean("${prefix}_immersive_mode", false)
                val legacyConsole = sp.getBoolean("${prefix}_console_status_bar", false)
                when {
                    legacyImmersive && legacyConsole -> StatusBarMode.CONSOLE
                    legacyImmersive -> StatusBarMode.NONE
                    else -> StatusBarMode.SYSTEM
                }
            },
            lockLayout = sp.getBoolean("${prefix}_lock_layout", false),
            hiddenPackages = (sp.getStringSet("${prefix}_hidden_pkgs", emptySet()) ?: emptySet()).toSet(),
            categoryOrder = parseCategoryOrder(sp.getString("${prefix}_category_order", null)),
            hiddenCategories = (sp.getStringSet("${prefix}_hidden_categories", emptySet()) ?: emptySet())
                .mapNotNull { name -> runCatching { AppCategory.valueOf(name) }.getOrNull() }
                .toSet()
        )
    }

    internal fun parseFolderStyle(raw: String?): FolderStyle =
        if (raw.isNullOrBlank()) FolderStyle.POPUP
        else runCatching { FolderStyle.valueOf(raw) }.getOrDefault(FolderStyle.POPUP)

    internal fun resetAppearanceDefaults(s: ScreenSettings, d: ScreenSettings): ScreenSettings =
        s.copy(
            useDynamicColors = d.useDynamicColors,
            themeColor = d.themeColor,
            customThemeColor = d.customThemeColor,
            iconPackPackage = d.iconPackPackage,
            tintAdaptiveIcons = d.tintAdaptiveIcons,
            folderShape = d.folderShape,
            folderStyle = d.folderStyle,
            iconShape = d.iconShape,
            wallpaperDim = d.wallpaperDim,
            drawerTransparency = d.drawerTransparency,
            maxBlurRadius = d.maxBlurRadius,
            statusBarMode = d.statusBarMode
        )

    private fun parseCategoryOrder(raw: String?): List<AppCategory> {
        if (raw.isNullOrBlank()) return AppCategory.entries
        val parsed = raw.split(',')
            .mapNotNull { name -> runCatching { AppCategory.valueOf(name) }.getOrNull() }
        return (parsed + AppCategory.entries).distinct()
    }

    private fun saveScreen(
        sp: android.content.SharedPreferences,
        prefix: String,
        settings: ScreenSettings
    ) {
        sp.edit()
            .putBoolean("${prefix}_dynamic_colors", settings.useDynamicColors)
            .putInt("${prefix}_theme_color", settings.themeColor)
            .putInt("${prefix}_custom_theme_color", settings.customThemeColor)
            .putBoolean("${prefix}_contextual_gamepad_hints", settings.contextualGamepadHintsEnabled)
            .putInt("${prefix}_grid_cols", settings.gridColumns)
            .putInt("${prefix}_grid_rows", settings.gridRows)
            .putBoolean("${prefix}_show_labels", settings.showIconLabels)
            .putInt("${prefix}_icon_size_step", settings.iconSizeStep)
            .putInt("${prefix}_drawer_cols", settings.drawerColumns)
            .putBoolean("${prefix}_drawer_icon_same", settings.drawerIconSizeMatchesHome)
            .putInt("${prefix}_drawer_icon_step", settings.drawerIconSizeStep)
            .putBoolean("${prefix}_drawer_search_bottom", settings.drawerSearchPosition == SearchBarPosition.BOTTOM)
            .putString("${prefix}_drawer_search_pos", settings.drawerSearchPosition.name)
            .putBoolean("${prefix}_show_categories", settings.showCategories && settings.categoryBarPosition != CategoryBarPosition.HIDDEN)
            .putString("${prefix}_category_bar_pos", settings.categoryBarPosition.name)
            .putBoolean("${prefix}_show_system", settings.showSystemApps)
            .putString("${prefix}_icon_pack", settings.iconPackPackage)
            .putBoolean("${prefix}_tint_adaptive_icons", settings.tintAdaptiveIcons)
            .putString("${prefix}_folder_shape", settings.folderShape.name)
            .putString("${prefix}_folder_style", settings.folderStyle.name)
            .putString("${prefix}_icon_shape", settings.iconShape.name)
            .putBoolean("${prefix}_dock_enabled", settings.dockEnabled)
            .putString("${prefix}_dock_style", settings.dockStyle.name)
            .putString("${prefix}_dock_pos", settings.dockPosition.name)
            .putInt("${prefix}_dock_count", settings.dockIconCount)
            .putInt("${prefix}_dock_icon_size_dp", settings.dockIconSizeDp)
            .putBoolean("${prefix}_dock_icon_same", settings.dockIconSizeMatchesHome)
            .putFloat("${prefix}_dock_bg_alpha", settings.dockBackgroundAlpha)
            .putFloat("${prefix}_wallpaper_dim", settings.wallpaperDim)
            .putFloat("${prefix}_drawer_transparency", settings.drawerTransparency)
            .putFloat("${prefix}_max_blur_radius", settings.maxBlurRadius)
            .putBoolean("${prefix}_icon_swipe", settings.iconSwipeGesturesEnabled)
            .putBoolean("${prefix}_pair_swipe", settings.pairSwipeGesturesEnabled)
            .putString("${prefix}_swipe_one", settings.swipeDownOneFinger.name)
            .putString("${prefix}_swipe_two", settings.swipeDownTwoFingers.name)
            .putString("${prefix}_status_bar_mode", settings.statusBarMode.name)
            .putBoolean("${prefix}_immersive_mode", settings.immersiveMode)
            .putBoolean("${prefix}_console_status_bar", settings.consoleStatusBar)
            .putBoolean("${prefix}_lock_layout", settings.lockLayout)
            .putStringSet("${prefix}_hidden_pkgs", settings.hiddenPackages)
            .putString("${prefix}_category_order", settings.categoryOrder.joinToString(",") { it.name })
            .putStringSet("${prefix}_hidden_categories", settings.hiddenCategories.map { it.name }.toSet())
            .apply()
    }

    /** Reset a settings section without affecting preferences belonging to other sections. */
    fun resetSection(context: Context, section: String, isSecondary: Boolean) {
        fun resetScreen(s: ScreenSettings, secondary: Boolean): ScreenSettings {
            val d = defaultScreen(if (secondary) "secondary" else "primary", _prefs.value.deviceType == DeviceType.PHONE && !secondary)
            when (section) {
                "HOME" -> s.copy(gridColumns = d.gridColumns, gridRows = d.gridRows, showIconLabels = d.showIconLabels, iconSizeStep = d.iconSizeStep, lockLayout = d.lockLayout, dockEnabled = d.dockEnabled, dockPosition = d.dockPosition, dockStyle = d.dockStyle, dockIconCount = d.dockIconCount, dockIconSizeDp = d.dockIconSizeDp, dockIconSizeMatchesHome = d.dockIconSizeMatchesHome, dockBackgroundAlpha = d.dockBackgroundAlpha)
                "DRAWER" -> s.copy(drawerColumns = d.drawerColumns, drawerIconSizeMatchesHome = d.drawerIconSizeMatchesHome, drawerIconSizeStep = d.drawerIconSizeStep, drawerSearchPosition = d.drawerSearchPosition, showCategories = d.showCategories, categoryBarPosition = d.categoryBarPosition, showSystemApps = d.showSystemApps, hiddenPackages = d.hiddenPackages, categoryOrder = d.categoryOrder, hiddenCategories = d.hiddenCategories)
                "APPEARANCE" -> resetAppearanceDefaults(s, d)
                "GESTURES" -> s.copy(iconSwipeGesturesEnabled = d.iconSwipeGesturesEnabled, pairSwipeGesturesEnabled = d.pairSwipeGesturesEnabled, swipeDownOneFinger = d.swipeDownOneFinger, swipeDownTwoFingers = d.swipeDownTwoFingers)
                "CONTROLLER" -> s.copy(contextualGamepadHintsEnabled = d.contextualGamepadHintsEnabled)
                else -> s
            }.also { return it }
        }
        val current = _prefs.value
        val sp = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (current.syncScreens && current.isDualScreenActive()) {
            val primary = resetScreen(current.primary, false); val secondary = resetScreen(current.secondary, true)
            _prefs.value = current.copy(primary = primary, secondary = secondary)
            saveScreen(sp, "primary", primary); saveScreen(sp, "secondary", secondary)
        } else {
            updateScreenSettings(context, isSecondary) { resetScreen(it, isSecondary) }
        }
        if (section == "BOTTOM_HUB") {
            setBottomScreenToolsEnabled(context, false)
            setHideDockInBottomHub(context, true)
            setTrackpadSensitivity(context, 1.65f)
        }
        if (section == "APPEARANCE") { setHapticEnabled(context, true); setUiSoundsEnabled(context, false) }
        if (section == "CONTROLLER") {
            setGamepadNavigationEnabled(context, true)
            resetGamepadBindings(context)
            setScreenSwapEnabled(context, true)
            setR3ShortcutComponent(context, null); setR3ShortcutSecondary(context, false)
            setL3ShortcutComponent(context, null); setL3ShortcutSecondary(context, true)
        }
    }

    /** Keep device identification and one-time onboarding state when restoring user settings. */
    fun resetAll(context: Context) {
        val sp = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val keep = setOf(KEY_DEVICE_TYPE, KEY_DUAL_SCREEN_MODE, KEY_PROMPTED_DEFAULT_HOME, KEY_PROMPTED_CATEGORIES, KEY_PROMPTED_ACCESSIBILITY)
        val editor = sp.edit()
        sp.all.keys.filterNot { it in keep || it.contains("tour", ignoreCase = true) }.forEach(editor::remove)
        editor
            .putInt("defaults_version", 2)
            .putBoolean("default_home_pending", true)
            .putBoolean(KEY_GAMEPAD_BINDINGS_V2_MIGRATED, true)
            .commit()
        HomeGridRepository.resetAll(context)
        load(context)
    }

    fun setSyncScreens(context: Context, sync: Boolean) {
        val current = _prefs.value
        _prefs.value = current.copy(syncScreens = sync)
        val sp = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        sp.edit().putBoolean(KEY_SYNC_SCREENS, sync).apply()
    }

    fun setUseSecondaryScreen(context: Context, enabled: Boolean) {
        val type = if (enabled) DeviceType.DUAL_SCREEN_CONSOLE else DeviceType.CONSOLE
        _prefs.value = _prefs.value.copy(deviceType = type)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putBoolean(KEY_DUAL_SCREEN_MODE, enabled)
            .putString(KEY_DEVICE_TYPE, type.name)
            .apply()
    }

    fun readAppLanguage(context: Context): AppLanguage {
        val tag = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getString(KEY_APP_LANGUAGE, "")
        return AppLanguage.entries.firstOrNull { it.tag == tag } ?: AppLanguage.SYSTEM
    }

    fun localizedContext(context: Context): Context {
        val language = readAppLanguage(context)
        if (language == AppLanguage.SYSTEM) return context
        val configuration = android.content.res.Configuration(context.resources.configuration)
        configuration.setLocale(java.util.Locale.forLanguageTag(language.tag))
        return context.createConfigurationContext(configuration)
    }

    fun setAppLanguage(context: Context, language: AppLanguage) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().putString(KEY_APP_LANGUAGE, language.tag).apply()
        _prefs.value = _prefs.value.copy(appLanguage = language)
    }

    fun setR3ShortcutComponent(context: Context, componentKey: String?) {
        _prefs.value = _prefs.value.copy(r3ShortcutComponent = componentKey)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_R3_SHORTCUT, componentKey)
            .apply()
    }

    fun setR3ShortcutSecondary(context: Context, secondary: Boolean) {
        _prefs.value = _prefs.value.copy(r3ShortcutSecondary = secondary)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_R3_SHORTCUT_SECONDARY, secondary)
            .apply()
    }

    fun setL3ShortcutComponent(context: Context, componentKey: String?) {
        _prefs.value = _prefs.value.copy(l3ShortcutComponent = componentKey)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_L3_SHORTCUT, componentKey)
            .apply()
    }

    fun setL3ShortcutSecondary(context: Context, secondary: Boolean) {
        _prefs.value = _prefs.value.copy(l3ShortcutSecondary = secondary)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_L3_SHORTCUT_SECONDARY, secondary)
            .apply()
    }

    fun setHapticEnabled(context: Context, enabled: Boolean) {
        _prefs.value = _prefs.value.copy(hapticEnabled = enabled)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_HAPTIC, enabled)
            .apply()
    }

    fun setAnimationsEnabled(context: Context, enabled: Boolean) {
        _prefs.value = _prefs.value.copy(animationsEnabled = enabled)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_ANIMATIONS, enabled)
            .apply()
    }

    fun setUiSoundsEnabled(context: Context, enabled: Boolean) {
        _prefs.value = _prefs.value.copy(uiSoundsEnabled = enabled)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_UI_SOUNDS, enabled)
            .apply()
    }

    fun setUiSoundPack(context: Context, pack: UiSoundPack) {
        _prefs.value = _prefs.value.copy(uiSoundPack = pack)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_UI_SOUND_PACK, pack.name)
            .apply()
    }

    fun setUiSoundVolume(context: Context, volume: Float) {
        val clamped = volume.coerceIn(0.1f, 1.0f)
        _prefs.value = _prefs.value.copy(uiSoundVolume = clamped)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putFloat(KEY_UI_SOUND_VOLUME, clamped)
            .apply()
    }

    fun setConsoleStatusBarShowTemp(context: Context, show: Boolean) {
        _prefs.value = _prefs.value.copy(consoleStatusBarShowTemp = show)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_CONSOLE_STATUS_BAR_TEMP, show)
            .apply()
    }

    fun toggleFavorite(context: Context, componentKey: String) {
        val current = _prefs.value.favoriteComponents
        val next = if (componentKey in current) current - componentKey else current + componentKey
        _prefs.value = _prefs.value.copy(favoriteComponents = next)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putStringSet(KEY_FAVORITE_COMPONENTS, next)
            .apply()
    }

    fun recordRecentLaunch(context: Context, componentKey: String) {
        val next = (listOf(componentKey) + _prefs.value.recentComponents.filterNot { it == componentKey }).take(12)
        _prefs.value = _prefs.value.copy(recentComponents = next)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_RECENT_COMPONENTS, next.joinToString("|"))
            .apply()
    }

    fun setCustomCategory(context: Context, packageName: String, category: AppCategory?) {
        val current = _prefs.value.customCategories.toMutableMap()
        if (category == null) current.remove(packageName) else current[packageName] = category
        _prefs.value = _prefs.value.copy(customCategories = current)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_CUSTOM_CATEGORIES, encodeStringMap(current.mapValues { it.value.name }))
            .apply()
    }

    fun setPreferredScreen(context: Context, packageName: String, screenKey: String?) {
        val current = _prefs.value.preferredScreenByPackage.toMutableMap()
        if (screenKey == null) current.remove(packageName) else current[packageName] = screenKey
        _prefs.value = _prefs.value.copy(preferredScreenByPackage = current)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_PREFERRED_SCREEN_MAP, encodeStringMap(current))
            .apply()
    }

    fun setThemeColor(context: Context, color: Int) {
        val selected = color.coerceIn(0, 12)
        _prefs.value = _prefs.value.copy(themeColor = selected)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().putInt(KEY_THEME_COLOR, selected).apply()
    }

    fun setCustomThemeColor(context: Context, color: Int) {
        val opaque = color or (0xFF000000.toInt())
        _prefs.value = _prefs.value.copy(themeColor = 12, customThemeColor = opaque)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().putInt(KEY_THEME_COLOR, 12).putInt(KEY_CUSTOM_THEME_COLOR, opaque).apply()
    }

    fun setDynamicColors(context: Context, enabled: Boolean) {
        _prefs.value = _prefs.value.copy(useDynamicColors = enabled)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_DYNAMIC_COLORS, enabled)
            .apply()
    }

    fun setAutoCheckUpdates(context: Context, enabled: Boolean) {
        _prefs.value = _prefs.value.copy(autoCheckUpdates = enabled)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_AUTO_UPDATES, enabled)
            .apply()
    }

    fun setGamepadNavigationEnabled(context: Context, enabled: Boolean) {
        _prefs.value = _prefs.value.copy(gamepadNavigationEnabled = enabled)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_GAMEPAD_NAV, enabled)
            .apply()
    }

    fun setContextualGamepadHintsEnabled(context: Context, enabled: Boolean) {
        _prefs.value = _prefs.value.copy(contextualGamepadHintsEnabled = enabled)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().putBoolean(KEY_GAMEPAD_HINTS, enabled).apply()
    }

    fun getLastUpdateCheckMs(context: Context): Long {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getLong(KEY_LAST_UPDATE_CHECK_MS, 0L)
    }

    fun setLastUpdateCheckMs(context: Context, timeMs: Long) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putLong(KEY_LAST_UPDATE_CHECK_MS, timeMs)
            .apply()
    }

    fun setHasPromptedDefaultHome(context: Context, prompted: Boolean) {
        _prefs.value = _prefs.value.copy(hasPromptedDefaultHome = prompted)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_PROMPTED_DEFAULT_HOME, prompted)
            .apply()
    }

    fun setHasPromptedCategories(context: Context, prompted: Boolean) {
        _prefs.value = _prefs.value.copy(hasPromptedCategories = prompted)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_PROMPTED_CATEGORIES, prompted)
            .apply()
    }

    fun setHasPromptedAccessibility(context: Context, prompted: Boolean) {
        _prefs.value = _prefs.value.copy(hasPromptedAccessibility = prompted)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_PROMPTED_ACCESSIBILITY, prompted)
            .apply()
    }

    private fun parseBindingsMap(raw: String?): Map<GamepadButton, GamepadCommand> {
        return parseStringMap(raw).mapNotNull { (k, v) ->
            val btn = runCatching { GamepadButton.valueOf(k) }.getOrNull() ?: return@mapNotNull null
            val cmd = runCatching { GamepadCommand.valueOf(v) }.getOrNull() ?: return@mapNotNull null
            btn to cmd
        }.toMap()
    }

    private fun parseGamepadButton(raw: String?): GamepadButton? {
        if (raw.isNullOrBlank() || raw == "NONE") return null
        return runCatching { GamepadButton.valueOf(raw) }.getOrNull()
    }

    fun setGamepadBinding(
        context: Context,
        button: GamepadButton,
        isLongPress: Boolean,
        command: GamepadCommand
    ) {
        val current = _prefs.value
        val nextMap = (if (isLongPress) current.gamepadLongBindings else current.gamepadShortBindings)
            .toMutableMap()
        if (command == GamepadCommand.NONE && isLongPress) {
            nextMap.remove(button)
        } else {
            nextMap[button] = command
        }
        _prefs.value = if (isLongPress) {
            current.copy(gamepadLongBindings = nextMap)
        } else {
            current.copy(gamepadShortBindings = nextMap)
        }
        val key = if (isLongPress) KEY_GAMEPAD_LONG_BINDINGS else KEY_GAMEPAD_SHORT_BINDINGS
        val encoded = encodeStringMap(nextMap.map { (k, v) -> k.name to v.name }.toMap())
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(key, encoded)
            .apply()
    }

    /**
     * Assigns [command] to ([button], [isLongPress]). If [command] is non-NONE and was previously
     * assigned to another slot, clears that previous slot and returns `(previousButton, previousIsLong)`.
     */
    fun setGamepadBindingWithConflictCheck(
        context: Context,
        button: GamepadButton,
        isLongPress: Boolean,
        command: GamepadCommand
    ): Pair<GamepadButton, Boolean>? {
        var previousSlot: Pair<GamepadButton, Boolean>? = null
        if (command != GamepadCommand.NONE) {
            val current = _prefs.value
            val prevShortBtn = current.gamepadShortBindings.entries
                .firstOrNull { (b, c) -> c == command && (b != button || isLongPress) }?.key
            if (prevShortBtn != null) {
                setGamepadBinding(context, prevShortBtn, isLongPress = false, GamepadCommand.NONE)
                previousSlot = prevShortBtn to false
            } else {
                val prevLongBtn = current.gamepadLongBindings.entries
                    .firstOrNull { (b, c) -> c == command && (b != button || !isLongPress) }?.key
                if (prevLongBtn != null) {
                    setGamepadBinding(context, prevLongBtn, isLongPress = true, GamepadCommand.NONE)
                    previousSlot = prevLongBtn to true
                }
            }
        }
        setGamepadBinding(context, button, isLongPress, command)
        return previousSlot
    }

    fun clearAllGamepadBindings(context: Context) {
        val emptyShort = GamepadButton.remappableEntries.associateWith { GamepadCommand.NONE }
        _prefs.value = _prefs.value.copy(
            gamepadShortBindings = emptyShort,
            gamepadLongBindings = emptyMap()
        )
        val encodedShort = encodeStringMap(emptyShort.map { (k, v) -> k.name to v.name }.toMap())
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_GAMEPAD_SHORT_BINDINGS, encodedShort)
            .putString(KEY_GAMEPAD_LONG_BINDINGS, "{}")
            .apply()
    }

    fun setScreenSwapEnabled(context: Context, enabled: Boolean) {
        _prefs.value = _prefs.value.copy(screenSwapEnabled = enabled)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putBoolean(KEY_SCREEN_SWAP_ENABLED, enabled).apply()
    }

    fun setBottomScreenToolsEnabled(context: Context, enabled: Boolean) {
        _prefs.value = _prefs.value.copy(bottomScreenToolsEnabled = enabled)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putBoolean(KEY_BOTTOM_SCREEN_TOOLS_ENABLED, enabled).apply()
    }

    fun setHideDockInBottomHub(context: Context, hide: Boolean) {
        _prefs.value = _prefs.value.copy(hideDockInBottomHub = hide)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putBoolean(KEY_HIDE_DOCK_IN_BOTTOM_HUB, hide).apply()
    }

    fun setTrackpadHapticEnabled(context: Context, enabled: Boolean) {
        _prefs.value = _prefs.value.copy(trackpadHapticEnabled = enabled)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putBoolean(KEY_TRACKPAD_HAPTIC_ENABLED, enabled).apply()
    }

    fun setTrackpadScrollSensitivity(context: Context, sensitivity: Float) {
        val clamped = sensitivity.coerceIn(0.4f, 2.5f)
        _prefs.value = _prefs.value.copy(trackpadScrollSensitivity = clamped)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putFloat(KEY_TRACKPAD_SCROLL_SENSITIVITY, clamped).apply()
    }

    fun setTrackpadInvertScroll(context: Context, invert: Boolean) {
        _prefs.value = _prefs.value.copy(trackpadInvertScroll = invert)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putBoolean(KEY_TRACKPAD_INVERT_SCROLL, invert).apply()
    }

    fun setBottomHubDefaultTab(context: Context, tabKey: String) {
        val resolved = resolveDefaultBottomHubTab(tabKey, _prefs.value.bottomHubTabOrder, _prefs.value.enabledBottomHubTabs)
        _prefs.value = _prefs.value.copy(bottomHubDefaultTab = resolved)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putString(KEY_BOTTOM_HUB_DEFAULT_TAB, resolved).apply()
    }

    fun moveBottomHubTab(context: Context, tabKey: String, delta: Int) {
        val current = normalizeBottomHubOrder(_prefs.value.bottomHubTabOrder).toMutableList()
        val idx = current.indexOf(tabKey)
        val target = idx + delta
        if (idx < 0 || target !in current.indices) return
        val item = current.removeAt(idx)
        current.add(target, item)
        _prefs.value = _prefs.value.copy(bottomHubTabOrder = current)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putString(KEY_BOTTOM_HUB_TAB_ORDER, current.joinToString(",")).apply()
    }

    fun setBottomHubTabEnabled(context: Context, tabKey: String, enabled: Boolean) {
        if (tabKey !in DEFAULT_BOTTOM_HUB_TABS) return
        val current = _prefs.value.enabledBottomHubTabs
        val updated = if (enabled) {
            current + tabKey
        } else {
            val next = current - tabKey
            if (next.isEmpty()) return else next
        }
        val nextDefault = resolveDefaultBottomHubTab(_prefs.value.bottomHubDefaultTab, _prefs.value.bottomHubTabOrder, updated)
        _prefs.value = _prefs.value.copy(
            enabledBottomHubTabs = updated,
            bottomHubDefaultTab = nextDefault
        )
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putStringSet(KEY_ENABLED_BOTTOM_HUB_TABS, updated)
            .putString(KEY_BOTTOM_HUB_DEFAULT_TAB, nextDefault)
            .apply()
    }

    fun getBottomHubNotes(context: Context): String =
        getBottomHubNotesList(context).firstOrNull()?.content ?: ""

    fun setBottomHubNotes(context: Context, notes: String) {
        val list = getBottomHubNotesList(context).toMutableList()
        if (list.isEmpty()) {
            list.add(BottomHubNote(id = "note_1", content = notes))
        } else {
            list[0] = list[0].copy(content = notes)
        }
        saveBottomHubNotesList(context, list)
    }

    fun setGameHubRomsTreeUri(context: Context, uri: String?) {
        val clean = uri?.takeIf { it.isNotBlank() }
        _prefs.value = _prefs.value.copy(gameHubRomsTreeUri = clean)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putString(KEY_GAME_HUB_ROMS_URI, clean).apply()
    }

    fun setGameHubMediaTreeUri(context: Context, uri: String?) {
        val clean = uri?.takeIf { it.isNotBlank() }
        _prefs.value = _prefs.value.copy(gameHubMediaTreeUri = clean)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putString(KEY_GAME_HUB_MEDIA_URI, clean).apply()
    }

    fun setGameHubDataTreeUri(context: Context, uri: String?) {
        val clean = uri?.takeIf { it.isNotBlank() }
        _prefs.value = _prefs.value.copy(gameHubDataTreeUri = clean)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putString(KEY_GAME_HUB_DATA_URI, clean).apply()
    }

    fun setGameHubScreenScraperCredentials(context: Context, user: String?, password: String?) {
        val cleanUser = user?.trim()?.takeIf { it.isNotBlank() }
        val cleanPass = password?.trim()?.takeIf { it.isNotBlank() }
        _prefs.value = _prefs.value.copy(
            gameHubScreenScraperUser = cleanUser,
            gameHubScreenScraperPassword = cleanPass
        )
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putString(KEY_GAME_HUB_SS_USER, cleanUser)
            .putString(KEY_GAME_HUB_SS_PASSWORD, cleanPass)
            .apply()
    }

    fun setGameHubRetroAchievementsCredentials(context: Context, username: String?, apiKey: String?) {
        val cleanUser = username?.trim()?.takeIf { it.isNotBlank() }
        val cleanKey = apiKey?.trim()?.takeIf { it.isNotBlank() }
        _prefs.value = _prefs.value.copy(
            gameHubRaUsername = cleanUser,
            gameHubRaApiKey = cleanKey
        )
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putString(KEY_GAME_HUB_RA_USERNAME, cleanUser)
            .putString(KEY_GAME_HUB_RA_API_KEY, cleanKey)
            .apply()
    }

    fun setGameHubTourCompleted(context: Context, completed: Boolean) {
        _prefs.value = _prefs.value.copy(gameHubTourCompleted = completed)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putBoolean(KEY_GAME_HUB_TOUR_COMPLETED, completed).apply()
    }

    fun setGameHubSystemViewMode(context: Context, mode: String) {
        _prefs.value = _prefs.value.copy(gameHubSystemViewMode = mode)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putString(KEY_GAME_HUB_SYSTEM_VIEW_MODE, mode).apply()
    }

    fun setGameHubGamesViewMode(context: Context, mode: String) {
        _prefs.value = _prefs.value.copy(gameHubGamesViewMode = mode)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putString(KEY_GAME_HUB_GAMES_VIEW_MODE, mode).apply()
    }

    fun setGameHubFavoritesFirst(context: Context, enabled: Boolean) {
        _prefs.value = _prefs.value.copy(gameHubFavoritesFirst = enabled)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putBoolean(KEY_GAME_HUB_FAVORITES_FIRST, enabled).apply()
    }

    fun setGameHubPreferMetadataTitles(context: Context, enabled: Boolean) {
        _prefs.value = _prefs.value.copy(gameHubPreferMetadataTitles = enabled)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putBoolean(KEY_GAME_HUB_PREFER_METADATA_TITLES, enabled).apply()
        com.pocketlauncher.data.games.GameLibraryRepository.recomputeGameTitles(context, enabled)
    }

    fun setGameHubSlideshowEnabled(context: Context, enabled: Boolean) {
        _prefs.value = _prefs.value.copy(gameHubSlideshowEnabled = enabled)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putBoolean(KEY_GAME_HUB_SLIDESHOW_ENABLED, enabled).apply()
    }

    fun setGameHubShowAndroidGames(context: Context, enabled: Boolean) {
        _prefs.value = _prefs.value.copy(gameHubShowAndroidGames = enabled)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putBoolean(KEY_GAME_HUB_SHOW_ANDROID_GAMES, enabled).apply()
    }

    fun setGameHubShowEmptySystems(context: Context, enabled: Boolean) {
        _prefs.value = _prefs.value.copy(gameHubShowEmptySystems = enabled)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putBoolean(KEY_GAME_HUB_SHOW_EMPTY_SYSTEMS, enabled).apply()
    }

    fun setGameHubShowAllGames(context: Context, enabled: Boolean) {
        val nextHidden = if (enabled) _prefs.value.gameHubHiddenSystems - "all" else _prefs.value.gameHubHiddenSystems
        _prefs.value = _prefs.value.copy(gameHubShowAllGames = enabled, gameHubHiddenSystems = nextHidden)
        val editor = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putBoolean(KEY_GAME_HUB_SHOW_ALL_GAMES, enabled)
        if (enabled) editor.putString(KEY_GAME_HUB_HIDDEN_SYSTEMS, encodeStringList(nextHidden.toList()))
        editor.apply()
    }

    fun setGameHubShowFavorites(context: Context, enabled: Boolean) {
        val nextHidden = if (enabled) _prefs.value.gameHubHiddenSystems - "favorites" else _prefs.value.gameHubHiddenSystems
        _prefs.value = _prefs.value.copy(gameHubShowFavorites = enabled, gameHubHiddenSystems = nextHidden)
        val editor = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putBoolean(KEY_GAME_HUB_SHOW_FAVORITES, enabled)
        if (enabled) editor.putString(KEY_GAME_HUB_HIDDEN_SYSTEMS, encodeStringList(nextHidden.toList()))
        editor.apply()
    }

    fun setGameHubShowRecents(context: Context, enabled: Boolean) {
        val nextHidden = if (enabled) _prefs.value.gameHubHiddenSystems - "recents" else _prefs.value.gameHubHiddenSystems
        _prefs.value = _prefs.value.copy(gameHubShowRecents = enabled, gameHubHiddenSystems = nextHidden)
        val editor = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putBoolean(KEY_GAME_HUB_SHOW_RECENTS, enabled)
        if (enabled) editor.putString(KEY_GAME_HUB_HIDDEN_SYSTEMS, encodeStringList(nextHidden.toList()))
        editor.apply()
    }

    fun setGameHubShowActivityLog(context: Context, enabled: Boolean) {
        _prefs.value = _prefs.value.copy(gameHubShowActivityLog = enabled)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putBoolean(KEY_GAME_HUB_SHOW_ACTIVITY_LOG, enabled).apply()
    }

    fun setGameHubShowSurpriseMe(context: Context, enabled: Boolean) {
        _prefs.value = _prefs.value.copy(gameHubShowSurpriseMe = enabled)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putBoolean(KEY_GAME_HUB_SHOW_SURPRISE_ME, enabled).apply()
    }

    fun setGameHubScraperRegion(context: Context, region: String) {
        _prefs.value = _prefs.value.copy(gameHubScraperRegion = region)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putString(KEY_GAME_HUB_SCRAPER_REGION, region).apply()
    }

    fun setGameHubRaPreferHardcore(context: Context, preferHardcore: Boolean) {
        _prefs.value = _prefs.value.copy(gameHubRaPreferHardcore = preferHardcore)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putBoolean(KEY_GAME_HUB_RA_PREFER_HARDCORE, preferHardcore).apply()
    }

    fun setGameHubEsDeThemeName(context: Context, themeName: String?) {
        val clean = themeName?.takeIf { it.isNotBlank() }
        _prefs.value = _prefs.value.copy(gameHubEsDeThemeName = clean)
        // Store "" (not null) for Pocket Type so SharedPreferences keeps the explicit user choice
        // instead of removing the key and falling back to "builtin:monochrome" on next startup.
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putString(KEY_GAME_HUB_ESDE_THEME, clean ?: "").apply()
    }

    fun setGameHubThemeUseLogos(context: Context, enabled: Boolean) {
        _prefs.value = _prefs.value.copy(gameHubThemeUseLogos = enabled)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putBoolean(KEY_GAME_HUB_THEME_LOGOS, enabled).apply()
    }

    fun setGameHubThemeUseBackgrounds(context: Context, enabled: Boolean) {
        _prefs.value = _prefs.value.copy(gameHubThemeUseBackgrounds = enabled)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putBoolean(KEY_GAME_HUB_THEME_BGS, enabled).apply()
    }

    fun setGameHubBackgroundStyle(context: Context, style: String) {
        _prefs.value = _prefs.value.copy(gameHubBackgroundStyle = style)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putString(KEY_GAME_HUB_BG_STYLE, style).apply()
    }

    fun setGameHubBackdropDim(context: Context, dim: Float) {
        val clamped = snapPercentage(dim)
        _prefs.value = _prefs.value.copy(gameHubBackdropDim = clamped)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putFloat(KEY_GAME_HUB_BACKDROP_DIM, clamped).apply()
    }

    fun setGameHubSystemCardBlur(context: Context, blurFraction: Float) {
        val clamped = snapPercentage(blurFraction)
        _prefs.value = _prefs.value.copy(gameHubSystemCardBlur = clamped)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putFloat(KEY_GAME_HUB_SYSTEM_CARD_BLUR, clamped).apply()
    }

    fun setGameHubSystemCardDim(context: Context, dim: Float) {
        val clamped = snapPercentage(dim)
        _prefs.value = _prefs.value.copy(gameHubSystemCardDim = clamped)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putFloat(KEY_GAME_HUB_SYSTEM_CARD_DIM, clamped).apply()
    }

    fun setGameHubHeroDim(context: Context, dim: Float) {
        val clamped = snapPercentage(dim)
        _prefs.value = _prefs.value.copy(gameHubHeroDim = clamped)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putFloat(KEY_GAME_HUB_HERO_DIM, clamped).apply()
    }

    fun setGameHubHeroBlur(context: Context, blurFraction: Float) {
        val clamped = snapPercentage(blurFraction)
        _prefs.value = _prefs.value.copy(gameHubHeroBlur = clamped)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putFloat(KEY_GAME_HUB_HERO_BLUR_PCT, clamped).apply()
    }

    fun setGameHubAutoDimBottomOnLaunch(context: Context, enabled: Boolean) {
        _prefs.value = _prefs.value.copy(gameHubAutoDimBottomOnLaunch = enabled)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putBoolean(KEY_GAME_HUB_AUTO_DIM_BOTTOM_ON_LAUNCH, enabled).apply()
    }

    fun setGameHubAutoSyncCompanion(context: Context, enabled: Boolean) {
        _prefs.value = _prefs.value.copy(gameHubAutoSyncCompanion = enabled)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putBoolean(KEY_GAME_HUB_AUTO_SYNC_COMPANION, enabled).apply()
    }

    fun setGameHubPreferredHostScreen(context: Context, screenKey: String) {
        val safe = if (screenKey == "secondary") "secondary" else "primary"
        if (_prefs.value.gameHubPreferredHostScreen == safe) return
        _prefs.value = _prefs.value.copy(gameHubPreferredHostScreen = safe)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putString(KEY_GAME_HUB_PREFERRED_HOST_SCREEN, safe).apply()
    }

    fun setGameHubDensity(context: Context, density: String) {
        _prefs.value = _prefs.value.copy(gameHubDensity = density)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putString(KEY_GAME_HUB_DENSITY, density).apply()
    }

    fun setGameHubGamesDensity(context: Context, density: String) {
        _prefs.value = _prefs.value.copy(gameHubGamesDensity = density)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putString(KEY_GAME_HUB_GAMES_DENSITY, density).apply()
    }

    fun setGameHubCoverFit(context: Context, fit: String) {
        _prefs.value = _prefs.value.copy(gameHubCoverFit = fit)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putString(KEY_GAME_HUB_COVER_FIT, fit).apply()
    }

    fun setGameHubArtStyle(context: Context, style: String) {
        val normalized = when (style.uppercase()) {
            "COVERS", "3DBOXES", "MIXIMAGES", "AUTO" -> style.uppercase()
            else -> "AUTO"
        }
        _prefs.value = _prefs.value.copy(gameHubArtStyle = normalized)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putString(KEY_GAME_HUB_ART_STYLE, normalized).apply()
    }

    fun setGameHubScrapeBackcovers(context: Context, enabled: Boolean) {
        _prefs.value = _prefs.value.copy(gameHubScrapeBackcovers = enabled)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putBoolean(KEY_GAME_HUB_SCRAPE_BACKCOVERS, enabled).apply()
    }

    fun setGameHubScrape3dBoxes(context: Context, enabled: Boolean) {
        _prefs.value = _prefs.value.copy(gameHubScrape3dBoxes = enabled)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putBoolean(KEY_GAME_HUB_SCRAPE_3DBOXES, enabled).apply()
    }

    fun setGameHubScrapeTitlescreens(context: Context, enabled: Boolean) {
        _prefs.value = _prefs.value.copy(gameHubScrapeTitlescreens = enabled)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putBoolean(KEY_GAME_HUB_SCRAPE_TITLESCREENS, enabled).apply()
    }

    fun setGameHubScrapeMiximages(context: Context, enabled: Boolean) {
        _prefs.value = _prefs.value.copy(gameHubScrapeMiximages = enabled)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putBoolean(KEY_GAME_HUB_SCRAPE_MIXIMAGES, enabled).apply()
    }

    fun setGameHubScrapeManuals(context: Context, enabled: Boolean) {
        _prefs.value = _prefs.value.copy(gameHubScrapeManuals = enabled)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putBoolean(KEY_GAME_HUB_SCRAPE_MANUALS, enabled).apply()
    }

    fun setGameHubShowPhysicalArt(context: Context, show: Boolean) {
        _prefs.value = _prefs.value.copy(gameHubShowPhysicalArt = show)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putBoolean(KEY_GAME_HUB_SHOW_PHYSICAL, show).apply()
    }

    fun setGameHubSlideshowIntervalSec(context: Context, seconds: Int) {
        val clamped = seconds.coerceIn(3, 12)
        _prefs.value = _prefs.value.copy(gameHubSlideshowIntervalSec = clamped)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putInt(KEY_GAME_HUB_SLIDESHOW_SEC, clamped).apply()
    }

    fun setGameHubCornerRadius(context: Context, style: String) {
        _prefs.value = _prefs.value.copy(gameHubCornerRadius = style)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putString(KEY_GAME_HUB_CORNER_RADIUS, style).apply()
    }

    fun setGameHubBackdropBlur(context: Context, blurFraction: Float) {
        val clamped = snapPercentage(blurFraction)
        _prefs.value = _prefs.value.copy(gameHubBackdropBlur = clamped)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putFloat(KEY_GAME_HUB_BACKDROP_BLUR_PCT, clamped)
            .putInt(KEY_GAME_HUB_BACKDROP_BLUR, (clamped * 24f).roundToInt().coerceIn(0, 24))
            .apply()
    }

    fun setGameHubShowSystemBadges(context: Context, show: Boolean) {
        _prefs.value = _prefs.value.copy(gameHubShowSystemBadges = show)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putBoolean(KEY_GAME_HUB_SHOW_SYS_BADGES, show).apply()
    }

    fun setGameHubShowSystemNames(context: Context, show: Boolean) {
        _prefs.value = _prefs.value.copy(gameHubShowSystemNames = show)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putBoolean(KEY_GAME_HUB_SHOW_SYS_NAMES, show).apply()
    }

    fun setGameHubShowPlaytimeInList(context: Context, show: Boolean) {
        _prefs.value = _prefs.value.copy(gameHubShowPlaytimeInList = show)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putBoolean(KEY_GAME_HUB_SHOW_PLAYTIME_LIST, show).apply()
    }

    fun setGameHubShowMarquee(context: Context, show: Boolean) {
        _prefs.value = _prefs.value.copy(gameHubShowMarquee = show)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putBoolean(KEY_GAME_HUB_SHOW_MARQUEE, show).apply()
    }

    fun setGameHubAmoledSurface(context: Context, enabled: Boolean) {
        _prefs.value = _prefs.value.copy(gameHubAmoledSurface = enabled)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putBoolean(KEY_GAME_HUB_AMOLED, enabled).apply()
    }

    fun setGameHubThemeColor(context: Context, colorIndex: Int) {
        _prefs.value = _prefs.value.copy(gameHubThemeColor = colorIndex)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putInt(KEY_GAME_HUB_THEME_COLOR, colorIndex).apply()
    }

    fun setGameHubThemeBgVariant(context: Context, variantId: String?) {
        val clean = variantId?.trim()?.takeIf { it.isNotBlank() }
        _prefs.value = _prefs.value.copy(gameHubThemeBgVariant = clean)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putString(KEY_GAME_HUB_THEME_BG_VARIANT, clean).apply()
    }

    fun setGameHubSystemCardGameArt(context: Context, enabled: Boolean) {
        _prefs.value = _prefs.value.copy(gameHubSystemCardGameArt = enabled)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putBoolean(KEY_GAME_HUB_SYSTEM_CARD_GAME_ART, enabled).apply()
    }

    fun setGameHubScraperProvider(context: Context, provider: String) {
        val normalized = when (provider.uppercase()) {
            "TGDB", "SCREENSCRAPER", "AUTO" -> provider.uppercase()
            "STEAMGRIDDB" -> if (!_prefs.value.gameHubSteamGridDbApiKey.isNullOrBlank()) "STEAMGRIDDB" else "AUTO"
            else -> "AUTO"
        }
        _prefs.value = _prefs.value.copy(gameHubScraperProvider = normalized)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putString(KEY_GAME_HUB_SCRAPER_PROVIDER, normalized).apply()
    }

    fun setGameHubTgdbApiKey(context: Context, apiKey: String?) {
        val clean = apiKey?.trim()?.takeIf { it.isNotBlank() }
        _prefs.value = _prefs.value.copy(gameHubTgdbApiKey = clean)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putString(KEY_GAME_HUB_TGDB_API_KEY, clean).apply()
    }

    fun setGameHubSteamGridDbApiKey(context: Context, apiKey: String?) {
        val clean = apiKey?.trim()?.takeIf { it.isNotBlank() }
        val nextProvider = if (clean == null && _prefs.value.gameHubScraperProvider.equals("STEAMGRIDDB", ignoreCase = true)) {
            "AUTO"
        } else {
            _prefs.value.gameHubScraperProvider
        }
        _prefs.value = _prefs.value.copy(
            gameHubSteamGridDbApiKey = clean,
            gameHubScraperProvider = nextProvider
        )
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putString(KEY_GAME_HUB_SGDB_API_KEY, clean)
            .putString(KEY_GAME_HUB_SCRAPER_PROVIDER, nextProvider)
            .apply()
    }

    fun setGameHubUseUsageStatsPlaytime(context: Context, enabled: Boolean) {
        _prefs.value = _prefs.value.copy(gameHubUseUsageStatsPlaytime = enabled)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putBoolean(KEY_GAME_HUB_USE_USAGE_STATS, enabled).apply()
    }

    fun setGameHubEnabled(context: Context, enabled: Boolean) {
        _prefs.value = _prefs.value.copy(gameHubEnabled = enabled)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putBoolean(KEY_GAME_HUB_ENABLED, enabled).apply()
    }

    fun setGameHubUseLauncherWallpaper(context: Context, enabled: Boolean) {
        _prefs.value = _prefs.value.copy(gameHubUseLauncherWallpaper = enabled)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putBoolean(KEY_GAME_HUB_USE_LAUNCHER_WALLPAPER, enabled).apply()
    }

    fun setGameHubUseGameArtBackdrop(context: Context, enabled: Boolean) {
        _prefs.value = _prefs.value.copy(gameHubUseGameArtBackdrop = enabled)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putBoolean(KEY_GAME_HUB_USE_GAME_ART_BACKDROP, enabled).apply()
    }

    fun setGameHubSystemFeaturedGame(context: Context, systemId: String, gameId: String?) {
        val updated = _prefs.value.gameHubSystemFeaturedGames.toMutableMap()
        if (gameId.isNullOrBlank()) updated.remove(systemId) else updated[systemId] = gameId
        _prefs.value = _prefs.value.copy(gameHubSystemFeaturedGames = updated)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putString(KEY_GAME_HUB_SYSTEM_FEATURED_GAMES, encodeStringMap(updated)).apply()
    }

    fun setGameHubCustomSystemOrder(context: Context, order: List<String>) {
        val merged = if (order.isEmpty()) {
            emptyList()
        } else {
            com.pocketlauncher.ui.games.GameHubNavigation.mergeVisibleReorder(
                _prefs.value.gameHubCustomSystemOrder,
                order.distinct()
            )
        }
        _prefs.value = _prefs.value.copy(gameHubCustomSystemOrder = merged)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putString(KEY_GAME_HUB_CUSTOM_SYSTEM_ORDER, encodeStringList(merged)).apply()
    }

    fun setGameHubSystemHidden(context: Context, collectionKey: String, hidden: Boolean) {
        val updated = _prefs.value.gameHubHiddenSystems.toMutableSet()
        if (hidden) updated.add(collectionKey) else updated.remove(collectionKey)
        _prefs.value = _prefs.value.copy(gameHubHiddenSystems = updated)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putStringSet(KEY_GAME_HUB_HIDDEN_SYSTEMS, updated).apply()
    }

    fun restoreAllHiddenSystems(context: Context) {
        _prefs.value = _prefs.value.copy(gameHubHiddenSystems = emptySet())
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putStringSet(KEY_GAME_HUB_HIDDEN_SYSTEMS, emptySet()).apply()
    }

    fun setGameHubSystemEmulator(context: Context, systemId: String, packageName: String?) {
        val updated = _prefs.value.gameHubSystemEmulators.toMutableMap()
        if (packageName.isNullOrBlank()) updated.remove(systemId) else updated[systemId] = packageName
        _prefs.value = _prefs.value.copy(gameHubSystemEmulators = updated)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putString(KEY_GAME_HUB_SYSTEM_EMULATORS, encodeStringMap(updated)).apply()
    }

    fun setGameHubGamePreferredScreen(context: Context, gameId: String, screen: String?) {
        val updated = _prefs.value.gameHubGamePreferredScreens.toMutableMap()
        if (screen.isNullOrBlank()) updated.remove(gameId) else updated[gameId] = screen
        _prefs.value = _prefs.value.copy(gameHubGamePreferredScreens = updated)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putString(KEY_GAME_HUB_GAME_PREFERRED_SCREENS, encodeStringMap(updated)).apply()
    }

    fun setGameHubSystemPreferredScreen(context: Context, systemId: String, screen: String?) {
        val updated = _prefs.value.gameHubSystemPreferredScreens.toMutableMap()
        if (screen.isNullOrBlank()) updated.remove(systemId) else updated[systemId] = screen
        _prefs.value = _prefs.value.copy(gameHubSystemPreferredScreens = updated)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putString(KEY_GAME_HUB_SYSTEM_PREFERRED_SCREENS, encodeStringMap(updated)).apply()
    }

    fun setGameHubDefaultDisc(context: Context, gameId: String, discFileName: String?) {
        val updated = _prefs.value.gameHubDefaultDiscs.toMutableMap()
        if (discFileName.isNullOrBlank()) updated.remove(gameId) else updated[gameId] = discFileName
        _prefs.value = _prefs.value.copy(gameHubDefaultDiscs = updated)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putString(KEY_GAME_HUB_DEFAULT_DISCS, encodeStringMap(updated)).apply()
    }

    fun resolveGamePreferredScreen(
        prefs: LauncherPrefs,
        gameId: String,
        systemId: String,
        isDualScreen: Boolean
    ): String? {
        if (!isDualScreen) return null
        return prefs.gameHubGamePreferredScreens[gameId]?.takeIf { it == "primary" || it == "secondary" }
            ?: prefs.gameHubSystemPreferredScreens[systemId]?.takeIf { it == "primary" || it == "secondary" }
    }

    fun resolveDefaultDisc(
        game: com.pocketlauncher.data.games.GameEntry,
        defaultDiscs: Map<String, String>
    ): com.pocketlauncher.data.games.GameDisc? {
        if (!game.isMultiDisc) return null
        val savedName = defaultDiscs[game.id]?.takeIf { it.isNotBlank() } ?: return null
        return game.discs.firstOrNull { it.fileName.equals(savedName, ignoreCase = true) }
    }

    fun setGameHubRetroArchCore(context: Context, systemId: String, coreFileName: String?) {
        val updated = _prefs.value.gameHubRetroArchCores.toMutableMap()
        if (coreFileName.isNullOrBlank()) updated.remove(systemId) else updated[systemId] = coreFileName
        _prefs.value = _prefs.value.copy(gameHubRetroArchCores = updated)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putString(KEY_GAME_HUB_RETROARCH_CORES, encodeStringMap(updated)).apply()
    }

    fun setGameHubCustomFolder(context: Context, folderName: String, systemId: String?) {
        val updated = _prefs.value.gameHubCustomFolders.toMutableMap()
        if (systemId.isNullOrBlank()) updated.remove(folderName) else updated[folderName] = systemId
        _prefs.value = _prefs.value.copy(gameHubCustomFolders = updated)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putString(KEY_GAME_HUB_CUSTOM_FOLDERS, encodeStringMap(updated)).apply()
    }

    fun upsertGameHubCustomEmulator(
        context: Context,
        config: com.pocketlauncher.data.games.CustomEmulatorConfig
    ) {
        val updated = _prefs.value.gameHubCustomEmulators
            .filterNot { it.id == config.id } + config
        _prefs.value = _prefs.value.copy(gameHubCustomEmulators = updated)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putString(KEY_GAME_HUB_CUSTOM_EMULATORS, encodeCustomEmulators(updated)).apply()
    }

    fun removeGameHubCustomEmulator(context: Context, id: String) {
        val updated = _prefs.value.gameHubCustomEmulators.filterNot { it.id == id }
        _prefs.value = _prefs.value.copy(gameHubCustomEmulators = updated)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putString(KEY_GAME_HUB_CUSTOM_EMULATORS, encodeCustomEmulators(updated)).apply()
    }

    internal fun parseCustomEmulators(raw: String?): List<com.pocketlauncher.data.games.CustomEmulatorConfig> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = org.json.JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val pkg = obj.optString("packageName").trim()
                    if (pkg.isBlank()) continue
                    val id = obj.optString("id").ifBlank { "emu_$i" }
                    val displayName = obj.optString("displayName").ifBlank { pkg.substringAfterLast('.') }
                    val activityName = obj.optString("activityName").trim().takeIf { it.isNotBlank() }
                    val action = obj.optString("action").ifBlank { "ACTION_VIEW" }
                    val extraKey = obj.optString("extraKey").trim().takeIf { it.isNotBlank() }
                    val useFilePath = obj.optBoolean("useFilePath", true)
                    val systemsArr = obj.optJSONArray("supportedSystemIds")
                    val systems = buildSet {
                        if (systemsArr != null) {
                            for (j in 0 until systemsArr.length()) {
                                systemsArr.optString(j).takeIf { it.isNotBlank() }?.let(::add)
                            }
                        }
                    }
                    add(
                        com.pocketlauncher.data.games.CustomEmulatorConfig(
                            id = id,
                            displayName = displayName,
                            packageName = pkg,
                            activityName = activityName,
                            action = action,
                            extraKey = extraKey,
                            useFilePath = useFilePath,
                            supportedSystemIds = systems
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    internal fun encodeCustomEmulators(list: List<com.pocketlauncher.data.games.CustomEmulatorConfig>): String {
        val arr = org.json.JSONArray()
        list.forEach { cfg ->
            arr.put(org.json.JSONObject().apply {
                put("id", cfg.id)
                put("displayName", cfg.displayName)
                put("packageName", cfg.packageName)
                put("activityName", cfg.activityName ?: "")
                put("action", cfg.action)
                put("extraKey", cfg.extraKey ?: "")
                put("useFilePath", cfg.useFilePath)
                put("supportedSystemIds", org.json.JSONArray(cfg.supportedSystemIds.toList()))
            })
        }
        return arr.toString()
    }

    fun setGameHubScrapeMetadata(context: Context, enabled: Boolean) {
        _prefs.value = _prefs.value.copy(gameHubScrapeMetadata = enabled)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putBoolean(KEY_GAME_HUB_SCRAPE_METADATA, enabled).apply()
    }

    fun setGameHubScrapeCovers(context: Context, enabled: Boolean) {
        _prefs.value = _prefs.value.copy(gameHubScrapeCovers = enabled)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putBoolean(KEY_GAME_HUB_SCRAPE_COVERS, enabled).apply()
    }

    fun setGameHubScrapeScreenshots(context: Context, enabled: Boolean) {
        _prefs.value = _prefs.value.copy(gameHubScrapeScreenshots = enabled)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putBoolean(KEY_GAME_HUB_SCRAPE_SCREENSHOTS, enabled).apply()
    }

    fun setGameHubScrapeFanart(context: Context, enabled: Boolean) {
        _prefs.value = _prefs.value.copy(gameHubScrapeFanart = enabled)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putBoolean(KEY_GAME_HUB_SCRAPE_FANART, enabled).apply()
    }

    fun setGameHubScrapeMarquees(context: Context, enabled: Boolean) {
        _prefs.value = _prefs.value.copy(gameHubScrapeMarquees = enabled)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putBoolean(KEY_GAME_HUB_SCRAPE_MARQUEES, enabled).apply()
    }

    fun setGameHubScrapePhysicalMedia(context: Context, enabled: Boolean) {
        _prefs.value = _prefs.value.copy(gameHubScrapePhysicalMedia = enabled)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putBoolean(KEY_GAME_HUB_SCRAPE_PHYSICAL, enabled).apply()
    }

    fun setGameHubScrapeVideos(context: Context, enabled: Boolean) {
        _prefs.value = _prefs.value.copy(gameHubScrapeVideos = enabled)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putBoolean(KEY_GAME_HUB_SCRAPE_VIDEOS, enabled).apply()
    }

    fun setGameHubVideoSoundEnabled(context: Context, enabled: Boolean) {
        _prefs.value = _prefs.value.copy(gameHubVideoSoundEnabled = enabled)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putBoolean(KEY_GAME_HUB_VIDEO_SOUND, enabled).apply()
    }

    fun setGameHubShowSingleScreenHero(context: Context, enabled: Boolean) {
        _prefs.value = _prefs.value.copy(gameHubShowSingleScreenHero = enabled)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putBoolean(KEY_GAME_HUB_SHOW_SINGLE_SCREEN_HERO, enabled).apply()
    }

    fun setGameHubDisplayMode(context: Context, mode: String) {
        val safe = if (mode == "BOTTOM" || mode == "TOP") mode else "BOTH"
        if (_prefs.value.gameHubDisplayMode == safe) return
        _prefs.value = _prefs.value.copy(gameHubDisplayMode = safe)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putString(KEY_GAME_HUB_DISPLAY_MODE, safe).apply()
    }

    /**
     * Resets all PocketHub-specific preferences (`game_hub_*`) back to defaults while preserving
     * `game_hub_enabled` and all PocketLauncher desktop, dock, widget, and general settings.
     */
    fun resetPocketHubSettings(context: Context) {
        val sp = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val keysToRemove = pocketHubResettableKeys(sp.all.keys)
        if (keysToRemove.isNotEmpty()) {
            val editor = sp.edit()
            keysToRemove.forEach { editor.remove(it) }
            editor.commit()
        }
        load(context)
    }

    internal fun pocketHubResettableKeys(allKeys: Set<String>): List<String> =
        allKeys.filter { it.startsWith("game_hub_") && it != KEY_GAME_HUB_ENABLED }

    data class BottomHubNote(val id: String, val content: String)

    private const val KEY_BOTTOM_HUB_NOTES_LIST = "bottom_hub_notes_list"

    fun getBottomHubNotesList(context: Context): List<BottomHubNote> {
        val sp = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = sp.getString(KEY_BOTTOM_HUB_NOTES_LIST, null)
        if (!raw.isNullOrBlank()) {
            val parsed = runCatching {
                val arr = org.json.JSONArray(raw)
                buildList {
                    for (i in 0 until arr.length()) {
                        val obj = arr.optJSONObject(i) ?: continue
                        val id = obj.optString("id").ifBlank { "note_${i + 1}" }
                        val content = obj.optString("content", "")
                        add(BottomHubNote(id = id, content = content))
                    }
                }
            }.getOrNull()
            if (!parsed.isNullOrEmpty()) return parsed
        }
        val legacy = sp.getString(KEY_BOTTOM_HUB_NOTES, "") ?: ""
        return listOf(BottomHubNote(id = "note_1", content = legacy))
    }

    fun saveBottomHubNotesList(context: Context, notes: List<BottomHubNote>) {
        val safe = notes.ifEmpty { listOf(BottomHubNote(id = "note_1", content = "")) }
        val arr = org.json.JSONArray()
        safe.forEach { note ->
            arr.put(org.json.JSONObject().apply {
                put("id", note.id)
                put("content", note.content)
            })
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putString(KEY_BOTTOM_HUB_NOTES_LIST, arr.toString())
            .putString(KEY_BOTTOM_HUB_NOTES, safe.first().content)
            .apply()
    }

    fun setTrackpadSensitivity(context: Context, sensitivity: Float) {
        val clamped = sensitivity.coerceIn(0.8f, 3.0f)
        _prefs.value = _prefs.value.copy(trackpadSensitivity = clamped)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putFloat(KEY_TRACKPAD_SENSITIVITY, clamped).apply()
    }

    fun setSwapCombo(
        context: Context,
        first: GamepadButton?,
        second: GamepadButton?
    ) {
        val validPair = first != null && second != null && first != second
        val nextFirst = if (validPair) first else null
        val nextSecond = if (validPair) second else null
        _prefs.value = _prefs.value.copy(
            swapComboFirst = nextFirst,
            swapComboSecond = nextSecond
        )
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_SWAP_COMBO_FIRST, nextFirst?.name ?: "NONE")
            .putString(KEY_SWAP_COMBO_SECOND, nextSecond?.name ?: "NONE")
            .apply()
    }

    fun resetGamepadBindings(context: Context) {
        val defShort = defaultGamepadShortBindings()
        val defLong = defaultGamepadLongBindings()
        _prefs.value = _prefs.value.copy(
            gamepadShortBindings = defShort,
            gamepadLongBindings = defLong,
            swapComboFirst = GamepadButton.START,
            swapComboSecond = GamepadButton.SELECT
        )
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .remove(KEY_GAMEPAD_SHORT_BINDINGS)
            .remove(KEY_GAMEPAD_LONG_BINDINGS)
            .remove(KEY_SWAP_COMBO_FIRST)
            .remove(KEY_SWAP_COMBO_SECOND)
            .apply()
    }

    fun updateScreenSettings(
        context: Context,
        isSecondary: Boolean,
        transform: (ScreenSettings) -> ScreenSettings
    ) {
        val current = _prefs.value
        val sp = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (current.syncScreens && current.isDualScreenActive()) {
            val nextPrimary = transform(current.primary)
            val nextSecondary = transform(current.secondary)
            _prefs.value = current.copy(primary = nextPrimary, secondary = nextSecondary)
            saveScreen(sp, "primary", nextPrimary)
            saveScreen(sp, "secondary", nextSecondary)
        } else if (!isSecondary) {
            val next = transform(current.primary)
            _prefs.value = current.copy(primary = next)
            saveScreen(sp, "primary", next)
        } else {
            val next = transform(current.secondary)
            _prefs.value = current.copy(secondary = next)
            saveScreen(sp, "secondary", next)
        }
    }
}
