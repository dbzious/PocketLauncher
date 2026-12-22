package com.pocketlauncher.data

import android.content.Context
import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable
import com.pocketlauncher.R
import com.pocketlauncher.input.GamepadButton
import com.pocketlauncher.input.GamepadCommand
import com.pocketlauncher.input.defaultGamepadLongBindings
import com.pocketlauncher.input.defaultGamepadShortBindings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class IconSizePreset(val label: String, val dp: Int) {
    XS("XS", 48),
    S("S", 54),
    M("M", 60),
    L("L", 68),
    XL("XL", 76);

    companion object {
        fun fromStep(step: Int): IconSizePreset = entries[step.coerceIn(0, entries.lastIndex)]
    }
}

enum class DockStyle(@StringRes val labelRes: Int) {
    CONSOLE(R.string.dock_style_console),
    PHONE(R.string.dock_style_phone)
}

enum class DockPosition(@StringRes val labelRes: Int, @StringRes val shortLabelRes: Int) {
    BOTTOM(R.string.pos_bottom, R.string.pos_bottom),
    TOP(R.string.pos_top, R.string.pos_top),
    LEFT(R.string.pos_left, R.string.pos_left_short),
    RIGHT(R.string.pos_right, R.string.pos_right_short)
}

enum class FolderShape(@StringRes val labelRes: Int) {
    CIRCLE(R.string.shape_circle),
    SQUIRCLE(R.string.shape_squircle),
    PIXEL(R.string.shape_pixel),
    ROUNDED(R.string.shape_rounded)
}

enum class IconShape(@StringRes val labelRes: Int) {
    DEFAULT(R.string.icon_shape_default),
    CIRCLE(R.string.shape_circle),
    SQUIRCLE(R.string.shape_squircle),
    PIXEL(R.string.shape_pixel),
    ROUNDED(R.string.shape_rounded),
    TEARDROP(R.string.shape_teardrop),
    LEAF(R.string.shape_leaf),
    SUNNY(R.string.shape_sunny),
    COOKIE_9(R.string.shape_cookie_9),
    COOKIE_12(R.string.shape_cookie_12)
}

enum class SearchBarPosition(@StringRes val labelRes: Int) {
    TOP(R.string.pos_top),
    BOTTOM(R.string.pos_bottom),
    HIDDEN(R.string.pos_hidden)
}

enum class CategoryBarPosition(@StringRes val labelRes: Int) {
    TOP(R.string.pos_top),
    BOTTOM(R.string.pos_bottom),
    LEFT(R.string.pos_left),
    RIGHT(R.string.pos_right),
    HIDDEN(R.string.pos_hidden)
}

enum class StatusBarMode(@StringRes val labelRes: Int) {
    SYSTEM(R.string.status_bar_mode_system),
    CONSOLE(R.string.status_bar_mode_console),
    NONE(R.string.status_bar_mode_none)
}

@Immutable
data class ScreenSettings(
    val useDynamicColors: Boolean = true,
    val themeColor: Int = 0,
    val bottomScreenToolsEnabled: Boolean = false,
    val hideDockInBottomHub: Boolean = true,
    val trackpadSensitivity: Float = 1.65f,
    val trackpadHapticEnabled: Boolean = true,
    val trackpadScrollSensitivity: Float = 1.0f,
    val trackpadInvertScroll: Boolean = false,
    val enabledBottomHubTabs: Set<String> = LauncherSettings.DEFAULT_BOTTOM_HUB_TABS,
    val bottomHubDefaultTab: String = "TRACKPAD",
    val bottomHubTabOrder: List<String> = LauncherSettings.DEFAULT_BOTTOM_HUB_TAB_ORDER,
    val customThemeColor: Int = 0xFF6750A4.toInt(),
    val contextualGamepadHintsEnabled: Boolean = true,
    val gridColumns: Int = 6,
    val gridRows: Int = 5,
    val showIconLabels: Boolean = true,
    val iconSizeStep: Int = 2, // 0=XS, 1=S, 2=M, 3=L, 4=XL
    val drawerColumns: Int = 6,
    val drawerIconSizeMatchesHome: Boolean = true,
    val drawerIconSizeStep: Int = 2,
    val drawerSearchAtBottom: Boolean = false,
    val drawerSearchPosition: SearchBarPosition = SearchBarPosition.TOP,
    val showCategories: Boolean = false,
    val categoryBarPosition: CategoryBarPosition = CategoryBarPosition.LEFT,
    val showSystemApps: Boolean = true,
    val iconPackPackage: String? = null,
    val tintAdaptiveIcons: Boolean = true,

    val folderShape: FolderShape = FolderShape.CIRCLE,
    val iconShape: IconShape = IconShape.DEFAULT,
    val dockEnabled: Boolean = true,
    val dockPosition: DockPosition = DockPosition.RIGHT,
    val dockStyle: DockStyle = DockStyle.CONSOLE,
    val dockIconCount: Int = 5,
    val dockIconSizeDp: Int = 54,
    val dockIconSizeMatchesHome: Boolean = false,
    val dockBackgroundAlpha: Float = 0.75f,
    val wallpaperDim: Float = 0f,
    val drawerTransparency: Float = 0.20f,
    val maxBlurRadius: Float = 75f,
    val iconSwipeGesturesEnabled: Boolean = true,
    val pairSwipeGesturesEnabled: Boolean = true,
    val swipeDownOneFinger: SwipeDownAction = SwipeDownAction.NONE,
    val swipeDownTwoFingers: SwipeDownAction = SwipeDownAction.NONE,
    val statusBarMode: StatusBarMode = StatusBarMode.SYSTEM,
    val lockLayout: Boolean = false,
    val hiddenPackages: Set<String> = emptySet(),
    val categoryOrder: List<AppCategory> = AppCategory.entries,
    val hiddenCategories: Set<AppCategory> = emptySet()
) {
    val iconSizeDp: Int get() = IconSizePreset.fromStep(iconSizeStep).dp
    val immersiveMode: Boolean get() = statusBarMode != StatusBarMode.SYSTEM
    val consoleStatusBar: Boolean get() = statusBarMode == StatusBarMode.CONSOLE
}

enum class SwipeDownAction(@StringRes val labelRes: Int) {
    NONE(R.string.gesture_action_none),
    NOTIFICATIONS(R.string.gesture_action_notifications),
    QUICK_SETTINGS(R.string.gesture_action_quick_settings),
    APP_DRAWER(R.string.gesture_action_drawer),
    LAUNCHER_SETTINGS(R.string.gesture_action_settings)
}

enum class AppLanguage(val tag: String, @StringRes val labelRes: Int) {
    SYSTEM("", R.string.language_system),
    ENGLISH("en", R.string.language_english),
    SPANISH("es", R.string.language_spanish)
}

enum class DeviceType(@StringRes val labelRes: Int) {
    CONSOLE(R.string.device_type_console),
    DUAL_SCREEN_CONSOLE(R.string.device_type_dual_console),
    PHONE(R.string.device_type_phone)
}

@Immutable
data class LauncherPrefs(
    val syncScreens: Boolean = true,
    val deviceType: DeviceType = DeviceType.CONSOLE,
    val appLanguage: AppLanguage = AppLanguage.SYSTEM,
    val r3ShortcutComponent: String? = null,
    val r3ShortcutSecondary: Boolean = false,
    val l3ShortcutComponent: String? = null,
    val l3ShortcutSecondary: Boolean = true,
    val hapticEnabled: Boolean = true,
    val animationsEnabled: Boolean = true,
    val uiSoundsEnabled: Boolean = false,
    val useDynamicColors: Boolean = true,
    val themeColor: Int = 0,
    val bottomScreenToolsEnabled: Boolean = false,
    val hideDockInBottomHub: Boolean = true,
    val trackpadSensitivity: Float = 1.65f,
    val trackpadHapticEnabled: Boolean = true,
    val trackpadScrollSensitivity: Float = 1.0f,
    val trackpadInvertScroll: Boolean = false,
    val enabledBottomHubTabs: Set<String> = LauncherSettings.DEFAULT_BOTTOM_HUB_TABS,
    val bottomHubDefaultTab: String = "TRACKPAD",
    val bottomHubTabOrder: List<String> = LauncherSettings.DEFAULT_BOTTOM_HUB_TAB_ORDER,
    val customThemeColor: Int = 0xFF6750A4.toInt(),
    val autoCheckUpdates: Boolean = true,
    val gamepadNavigationEnabled: Boolean = true,
    val contextualGamepadHintsEnabled: Boolean = true,
    val gamepadShortBindings: Map<GamepadButton, GamepadCommand> = defaultGamepadShortBindings(),
    val gamepadLongBindings: Map<GamepadButton, GamepadCommand> = defaultGamepadLongBindings(),
    val screenSwapEnabled: Boolean = true,
    val swapComboFirst: GamepadButton? = GamepadButton.START,
    val swapComboSecond: GamepadButton? = GamepadButton.SELECT,
    val hasPromptedDefaultHome: Boolean = false,
    val hasPromptedCategories: Boolean = false,
    val hasPromptedAccessibility: Boolean = false,
    val favoriteComponents: Set<String> = emptySet(),
    val recentComponents: List<String> = emptyList(),
    val customCategories: Map<String, AppCategory> = emptyMap(),
    val preferredScreenByPackage: Map<String, String> = emptyMap(),
    val primary: ScreenSettings = ScreenSettings(),
    val secondary: ScreenSettings = ScreenSettings()
) {
    fun forScreen(isSecondary: Boolean): ScreenSettings {
        return if (isSecondary) secondary else primary
    }

    fun isDualScreenActive(
        hasHardwareDualScreen: Boolean = com.pocketlauncher.display.DualDisplayManager.isDualDisplayHardware
    ): Boolean = hasHardwareDualScreen && deviceType == DeviceType.DUAL_SCREEN_CONSOLE
}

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
    private const val KEY_DYNAMIC_COLORS = "dynamic_colors"
    private const val KEY_THEME_COLOR = "theme_color"
    private const val KEY_CUSTOM_THEME_COLOR = "custom_theme_color"
    private const val KEY_DRAWER_TRANSPARENCY = "drawer_transparency"
    private const val KEY_AUTO_UPDATES = "auto_check_updates"
    private const val KEY_GAMEPAD_NAV = "gamepad_nav_enabled"
    private const val KEY_GAMEPAD_HINTS = "contextual_gamepad_hints"
    private const val KEY_GAMEPAD_SHORT_BINDINGS = "gamepad_short_bindings"
    private const val KEY_GAMEPAD_LONG_BINDINGS = "gamepad_long_bindings"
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

    fun load(context: Context) {
        val sp = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        // A secondary activity or service can load preferences before MainActivity.
        // Identify a genuinely fresh installation here as well, without touching an
        // existing home layout if settings have been lost or restored separately.
        if (sp.all.isEmpty() && context.getSharedPreferences("pocket_launcher_grid_prefs", Context.MODE_PRIVATE).all.isEmpty()) {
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
            drawerSearchAtBottom = sp.getBoolean("${prefix}_drawer_search_bottom", false),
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
                "DRAWER" -> s.copy(drawerColumns = d.drawerColumns, drawerIconSizeMatchesHome = d.drawerIconSizeMatchesHome, drawerIconSizeStep = d.drawerIconSizeStep, drawerSearchAtBottom = d.drawerSearchAtBottom, drawerSearchPosition = d.drawerSearchPosition, showCategories = d.showCategories, categoryBarPosition = d.categoryBarPosition, showSystemApps = d.showSystemApps, hiddenPackages = d.hiddenPackages, categoryOrder = d.categoryOrder, hiddenCategories = d.hiddenCategories)
                "APPEARANCE" -> s.copy(useDynamicColors = d.useDynamicColors, themeColor = d.themeColor, customThemeColor = d.customThemeColor, iconPackPackage = d.iconPackPackage, tintAdaptiveIcons = d.tintAdaptiveIcons, folderShape = d.folderShape, iconShape = d.iconShape, wallpaperDim = d.wallpaperDim, drawerTransparency = d.drawerTransparency, maxBlurRadius = d.maxBlurRadius, statusBarMode = d.statusBarMode)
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
        editor.putInt("defaults_version", 2).putBoolean("default_home_pending", true).apply()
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
