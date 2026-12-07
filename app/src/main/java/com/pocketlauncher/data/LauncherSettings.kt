package com.pocketlauncher.data

import android.content.Context
import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable
import com.pocketlauncher.R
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

enum class CategoryBarPosition(@StringRes val labelRes: Int) {
    LEFT(R.string.pos_left),
    RIGHT(R.string.pos_right)
}

@Immutable
data class ScreenSettings(
    val gridColumns: Int = 6,
    val gridRows: Int = 4,
    val showIconLabels: Boolean = true,
    val iconSizeStep: Int = 2, // 0=XS, 1=S, 2=M, 3=L, 4=XL
    val drawerColumns: Int = 6,
    val showCategories: Boolean = false,
    val categoryBarPosition: CategoryBarPosition = CategoryBarPosition.LEFT,
    val showSystemApps: Boolean = true,
    val iconPackPackage: String? = null,
    val folderShape: FolderShape = FolderShape.CIRCLE,
    val dockEnabled: Boolean = false,
    val dockPosition: DockPosition = DockPosition.BOTTOM,
    val dockIconCount: Int = 5,
    val dockBackgroundAlpha: Float = 0.56f,
    val hiddenPackages: Set<String> = emptySet(),
    val categoryOrder: List<AppCategory> = AppCategory.entries,
    val hiddenCategories: Set<AppCategory> = emptySet()
) {
    val iconSizeDp: Int get() = IconSizePreset.fromStep(iconSizeStep).dp
}

@Immutable
data class LauncherPrefs(
    val syncScreens: Boolean = true,
    val hapticEnabled: Boolean = true,
    val useDynamicColors: Boolean = true,
    val autoCheckUpdates: Boolean = true,
    val gamepadNavigationEnabled: Boolean = true,
    val hasPromptedDefaultHome: Boolean = false,
    val hasPromptedCategories: Boolean = false,
    val primary: ScreenSettings = ScreenSettings(),
    val secondary: ScreenSettings = ScreenSettings()
) {
    fun forScreen(isSecondary: Boolean): ScreenSettings {
        return if (isSecondary) secondary else primary
    }
}

object LauncherSettings {
    private const val PREFS_NAME = "pocket_launcher_settings"
    private const val KEY_SYNC_SCREENS = "sync_screens"
    private const val KEY_HAPTIC = "haptic_enabled"
    private const val KEY_DYNAMIC_COLORS = "dynamic_colors"
    private const val KEY_AUTO_UPDATES = "auto_check_updates"
    private const val KEY_GAMEPAD_NAV = "gamepad_nav_enabled"
    private const val KEY_LAST_UPDATE_CHECK_MS = "last_update_check_ms"
    private const val KEY_PROMPTED_DEFAULT_HOME = "prompted_default_home"
    private const val KEY_PROMPTED_CATEGORIES = "prompted_categories"

    private val _prefs = MutableStateFlow(LauncherPrefs())
    val prefs: StateFlow<LauncherPrefs> = _prefs.asStateFlow()

    fun load(context: Context) {
        val sp = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val sync = sp.getBoolean(KEY_SYNC_SCREENS, true)
        val haptic = sp.getBoolean(KEY_HAPTIC, true)
        val dynamicColors = sp.getBoolean(KEY_DYNAMIC_COLORS, true)
        val autoUpdates = sp.getBoolean(KEY_AUTO_UPDATES, true)
        val gamepadNav = sp.getBoolean(KEY_GAMEPAD_NAV, true)
        val promptedDefaultHome = sp.getBoolean(KEY_PROMPTED_DEFAULT_HOME, false)
        val promptedCategories = sp.getBoolean(KEY_PROMPTED_CATEGORIES, false)
        val primary = loadScreen(sp, "primary")
        val secondary = loadScreen(sp, "secondary")
        _prefs.value = LauncherPrefs(
            syncScreens = sync,
            hapticEnabled = haptic,
            useDynamicColors = dynamicColors,
            autoCheckUpdates = autoUpdates,
            gamepadNavigationEnabled = gamepadNav,
            hasPromptedDefaultHome = promptedDefaultHome,
            hasPromptedCategories = promptedCategories,
            primary = primary,
            secondary = secondary
        )
    }

    private fun loadScreen(sp: android.content.SharedPreferences, prefix: String): ScreenSettings {
        return ScreenSettings(
            gridColumns = sp.getInt("${prefix}_grid_cols", 6).coerceIn(3, 8),
            gridRows = sp.getInt("${prefix}_grid_rows", 4).coerceIn(3, 8),
            showIconLabels = sp.getBoolean("${prefix}_show_labels", true),
            iconSizeStep = sp.getInt("${prefix}_icon_size_step", 2).coerceIn(0, 4),
            drawerColumns = sp.getInt("${prefix}_drawer_cols", 6).coerceIn(3, 8),
            showCategories = sp.getBoolean("${prefix}_show_categories", false),
            categoryBarPosition = runCatching {
                CategoryBarPosition.valueOf(
                    sp.getString("${prefix}_category_bar_pos", CategoryBarPosition.LEFT.name)!!
                )
            }.getOrDefault(CategoryBarPosition.LEFT),
            showSystemApps = sp.getBoolean("${prefix}_show_system", true),
            iconPackPackage = sp.getString("${prefix}_icon_pack", null),
            folderShape = runCatching {
                FolderShape.valueOf(sp.getString("${prefix}_folder_shape", FolderShape.CIRCLE.name)!!)
            }.getOrDefault(FolderShape.CIRCLE),
            dockEnabled = sp.getBoolean("${prefix}_dock_enabled", false),
            dockPosition = runCatching {
                DockPosition.valueOf(sp.getString("${prefix}_dock_pos", DockPosition.BOTTOM.name)!!)
            }.getOrDefault(DockPosition.BOTTOM),
            dockIconCount = sp.getInt("${prefix}_dock_count", 5).coerceIn(3, 7),
            dockBackgroundAlpha = sp.getFloat("${prefix}_dock_bg_alpha", 0.56f).coerceIn(0f, 1f),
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
            .putInt("${prefix}_grid_cols", settings.gridColumns)
            .putInt("${prefix}_grid_rows", settings.gridRows)
            .putBoolean("${prefix}_show_labels", settings.showIconLabels)
            .putInt("${prefix}_icon_size_step", settings.iconSizeStep)
            .putInt("${prefix}_drawer_cols", settings.drawerColumns)
            .putBoolean("${prefix}_show_categories", settings.showCategories)
            .putString("${prefix}_category_bar_pos", settings.categoryBarPosition.name)
            .putBoolean("${prefix}_show_system", settings.showSystemApps)
            .putString("${prefix}_icon_pack", settings.iconPackPackage)
            .putString("${prefix}_folder_shape", settings.folderShape.name)
            .putBoolean("${prefix}_dock_enabled", settings.dockEnabled)
            .putString("${prefix}_dock_pos", settings.dockPosition.name)
            .putInt("${prefix}_dock_count", settings.dockIconCount)
            .putFloat("${prefix}_dock_bg_alpha", settings.dockBackgroundAlpha)
            .putStringSet("${prefix}_hidden_pkgs", settings.hiddenPackages)
            .putString("${prefix}_category_order", settings.categoryOrder.joinToString(",") { it.name })
            .putStringSet("${prefix}_hidden_categories", settings.hiddenCategories.map { it.name }.toSet())
            .apply()
    }

    fun setSyncScreens(context: Context, sync: Boolean) {
        val current = _prefs.value
        _prefs.value = current.copy(syncScreens = sync)
        val sp = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        sp.edit().putBoolean(KEY_SYNC_SCREENS, sync).apply()
    }

    fun setHapticEnabled(context: Context, enabled: Boolean) {
        _prefs.value = _prefs.value.copy(hapticEnabled = enabled)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_HAPTIC, enabled)
            .apply()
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

    fun updateScreenSettings(
        context: Context,
        isSecondary: Boolean,
        transform: (ScreenSettings) -> ScreenSettings
    ) {
        val current = _prefs.value
        val sp = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (current.syncScreens) {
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
