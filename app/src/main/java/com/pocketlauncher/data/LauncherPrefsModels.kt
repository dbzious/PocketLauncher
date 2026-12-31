package com.pocketlauncher.data

import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable
import com.pocketlauncher.R
import com.pocketlauncher.input.GamepadButton
import com.pocketlauncher.input.GamepadCommand
import com.pocketlauncher.input.defaultGamepadLongBindings
import com.pocketlauncher.input.defaultGamepadShortBindings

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

enum class FolderStyle(@StringRes val labelRes: Int) {
    POPUP(R.string.folder_style_popup),
    IMMERSIVE(R.string.folder_style_immersive)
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
    val gameHubRomsTreeUri: String? = null,
    val gameHubMediaTreeUri: String? = null,
    val gameHubSystemEmulators: Map<String, String> = emptyMap(),
    val gameHubRetroArchCores: Map<String, String> = emptyMap(),
    val gameHubCustomFolders: Map<String, String> = emptyMap(),
    val gameHubCustomEmulators: List<com.pocketlauncher.data.games.CustomEmulatorConfig> = emptyList(),
    val gameHubGamePreferredScreens: Map<String, String> = emptyMap(),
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
    val folderStyle: FolderStyle = FolderStyle.POPUP,
    val iconShape: IconShape = IconShape.DEFAULT,
    val dockEnabled: Boolean = true,
    val showPocketHubInDock: Boolean = false,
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
    LAUNCHER_SETTINGS(R.string.gesture_action_settings),
    POCKET_HUB(R.string.gesture_action_pocket_hub),
    UNIVERSAL_SEARCH(R.string.gesture_action_universal_search)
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

enum class UiSoundPack(@StringRes val labelRes: Int) {
    MODERN(R.string.sound_pack_modern),
    RETRO(R.string.sound_pack_retro),
    SOFT(R.string.sound_pack_soft),
    CRISP(R.string.sound_pack_crisp);

    companion object {
        fun fromName(raw: String?): UiSoundPack =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: MODERN
    }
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
    val uiSoundPack: UiSoundPack = UiSoundPack.MODERN,
    val uiSoundVolume: Float = 0.75f,
    val consoleStatusBarShowTemp: Boolean = false,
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
    val gameHubRomsTreeUri: String? = null,
    val gameHubMediaTreeUri: String? = null,
    val gameHubDataTreeUri: String? = null,
    val gameHubScreenScraperUser: String? = null,
    val gameHubScreenScraperPassword: String? = null,
    val gameHubRaUsername: String? = null,
    val gameHubRaApiKey: String? = null,
    val gameHubTourCompleted: Boolean = false,
    val gameHubSystemViewMode: String = "GRID",
    val gameHubGamesViewMode: String = "LIST",
    val gameHubFavoritesFirst: Boolean = true,
    val gameHubPreferMetadataTitles: Boolean = true,
    val gameHubSlideshowEnabled: Boolean = true,
    val gameHubShowAndroidGames: Boolean = true,
    val gameHubShowEmptySystems: Boolean = false,
    val gameHubShowAllGames: Boolean = true,
    val gameHubShowFavorites: Boolean = true,
    val gameHubShowRecents: Boolean = true,
    val gameHubShowActivityLog: Boolean = true,
    val gameHubShowSurpriseMe: Boolean = true,
    val gameHubScraperRegion: String = "eu",
    val gameHubRaPreferHardcore: Boolean = false,
    val gameHubEsDeThemeName: String? = "builtin:monochrome",
    val gameHubThemeUseLogos: Boolean = true,
    val gameHubThemeUseBackgrounds: Boolean = false,
    val gameHubBackgroundStyle: String = "TONAL",
    val gameHubBackdropDim: Float = 0.80f,
    val gameHubSystemCardBlur: Float = 0.25f,
    val gameHubSystemCardDim: Float = 0.55f,
    val gameHubCompanionDim: Float = 0.25f,
    val gameHubCompanionBlur: Float = 0f,
    val gameHubHeroDim: Float = 0.45f,
    val gameHubHeroBlur: Float = 0f,
    val gameHubAutoDimBottomOnLaunch: Boolean = true,
    val gameHubAutoSyncCompanion: Boolean = true,
    val gameHubPreferredHostScreen: String = "secondary",
    val gameHubDisplayMode: String = "BOTH", // BOTTOM, BOTH, TOP
    val gameHubDensity: String = "LARGE",
    val gameHubGamesDensity: String = "LARGE",
    val gameHubCoverFit: String = "CROP",
    val gameHubArtStyle: String = "AUTO", // AUTO, COVERS, 3DBOXES, MIXIMAGES
    val gameHubShowPhysicalArt: Boolean = true,
    val gameHubSlideshowIntervalSec: Int = 12,
    val gameHubCornerRadius: String = "SOFT",
    val gameHubGamesCornerRadius: String = "SOFT",
    val gameHubBackdropBlur: Float = 0f,
    val gameHubShowSystemBadges: Boolean = true,
    val gameHubShowSystemNames: Boolean = false,
    val gameHubShowPlaytimeInList: Boolean = false,
    val gameHubShowMarquee: Boolean = true,
    val gameHubShowSingleScreenHero: Boolean = true,
    val gameHubAmoledSurface: Boolean = false,
    val gameHubThemeColor: Int = -1, // -1 = Material You dynamic, 0..11 = themeColorChoices index
    val gameHubThemeBgVariant: String? = null,
    val gameHubSystemCardGameArt: Boolean = true,
    val gameHubScraperProvider: String = "AUTO", // AUTO, TGDB, SCREENSCRAPER, STEAMGRIDDB
    val gameHubTgdbApiKey: String? = null,
    val gameHubSteamGridDbApiKey: String? = null,
    val gameHubUseUsageStatsPlaytime: Boolean = true,
    val gameHubScrapeMetadata: Boolean = true,
    val gameHubScrapeCovers: Boolean = true,
    val gameHubScrapeBackcovers: Boolean = false,
    val gameHubScrape3dBoxes: Boolean = false,
    val gameHubScrapeScreenshots: Boolean = true,
    val gameHubScrapeTitlescreens: Boolean = false,
    val gameHubScrapeFanart: Boolean = true,
    val gameHubScrapeMarquees: Boolean = true,
    val gameHubScrapePhysicalMedia: Boolean = true,
    val gameHubScrapeMiximages: Boolean = false,
    val gameHubScrapeVideos: Boolean = false,
    val gameHubScrapeManuals: Boolean = false,
    val gameHubVideoSoundEnabled: Boolean = false,
    val gameHubEnabled: Boolean = false,
    val gameHubUseLauncherWallpaper: Boolean = true,
    val gameHubUseGameArtBackdrop: Boolean = false,
    val gameHubSystemFeaturedGames: Map<String, String> = emptyMap(),
    val gameHubCustomSystemOrder: List<String> = emptyList(),
    val gameHubHiddenSystems: Set<String> = emptySet(),
    val gameHubSystemEmulators: Map<String, String> = emptyMap(),
    val gameHubRetroArchCores: Map<String, String> = emptyMap(),
    val gameHubCustomFolders: Map<String, String> = emptyMap(),
    val gameHubCustomEmulators: List<com.pocketlauncher.data.games.CustomEmulatorConfig> = emptyList(),
    val gameHubGamePreferredScreens: Map<String, String> = emptyMap(),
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

    /** True when PocketHub runs across both displays (selector + companion info screen). */
    fun isPocketHubDualScreen(
        hasHardwareDualScreen: Boolean = com.pocketlauncher.display.DualDisplayManager.isDualDisplayHardware
    ): Boolean = isDualScreenActive(hasHardwareDualScreen) && gameHubDisplayMode == "BOTH"

    /** True when the given display should host a PocketHub page and page-indicator icon. */
    fun isPocketHubVisibleOnScreen(
        isSecondaryScreen: Boolean,
        hasHardwareDualScreen: Boolean = com.pocketlauncher.display.DualDisplayManager.isDualDisplayHardware
    ): Boolean {
        if (!gameHubEnabled) return false
        if (!isDualScreenActive(hasHardwareDualScreen)) return !isSecondaryScreen
        return when (gameHubDisplayMode) {
            "TOP" -> !isSecondaryScreen
            "BOTTOM" -> isSecondaryScreen
            else -> true
        }
    }
}
