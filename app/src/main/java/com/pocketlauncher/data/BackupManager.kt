package com.pocketlauncher.data

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

object BackupManager {
    data class ImportResult(val skippedItems: Int)

    data class BackupSummary(
        val schemaVersion: Int,
        val exportedAtMillis: Long?,
        val sourceDevice: String?,
        val isSameInstallation: Boolean,
        val homeAppAndShortcutCount: Int,
        val homeFolderCount: Int,
        val homeWidgetCount: Int,
        val dockItemCount: Int,
        val screenCount: Int,
        val totalPages: Int,
        val hasPocketHubData: Boolean,
        val pocketHubCollectionsCount: Int,
        val pocketHubMetadataCount: Int,
        val pocketHubHiddenCount: Int,
        val hasActivityLog: Boolean,
        val includesCredentials: Boolean,
        val needsFolderRelink: Boolean
    )

    private const val BACKUP_SCHEMA_VERSION = 3
    private const val SETTINGS_PREFS_NAME = "pocket_launcher_settings"
    private const val GRID_PREFS_NAME = "pocket_launcher_grid_prefs"

    private val CREDENTIAL_SETTING_KEYS = setOf(
        "game_hub_ss_password",
        "game_hub_ra_api_key",
        "game_hub_tgdb_api_key",
        "game_hub_sgdb_api_key"
    )

    /** Installation state belongs to this device, not to an exported layout. */
    internal fun isTransferableSetting(key: String, includeCredentials: Boolean = true): Boolean =
        (includeCredentials || key !in CREDENTIAL_SETTING_KEYS) &&
            !key.startsWith("welcome_tour_") && key !in setOf(
                "device_type", "dual_screen_mode_enabled", "defaults_version",
                "new_install_defaults", "default_home_pending",
                "prompted_default_home", "prompted_categories", "prompted_accessibility",
                "last_seen_app_version", "v08_bottom_hub_popup_shown", "v10_pocket_hub_popup_shown"
            )

    private fun identity(context: Context): String {
        // Android excludes this directory from device-to-device and cloud backups.
        val file = java.io.File(context.noBackupFilesDir, "backup-installation-id")
        return file.takeIf { it.isFile }?.readText()?.takeIf { it.isNotBlank() }
            ?: UUID.randomUUID().toString().also { file.writeText(it) }
    }

    private fun buildSourceDeviceLabel(): String {
        val manufacturer = runCatching { android.os.Build.MANUFACTURER }.getOrNull().orEmpty().trim()
        val model = runCatching { android.os.Build.MODEL }.getOrNull().orEmpty().trim()
        return when {
            manufacturer.isBlank() -> model
            model.isBlank() -> manufacturer
            model.startsWith(manufacturer, ignoreCase = true) -> model
            else -> "$manufacturer $model"
        }
    }

    fun exportJson(context: Context, includeCredentials: Boolean = false): String {
        val gridObj = encodePrefs(context.getSharedPreferences(GRID_PREFS_NAME, Context.MODE_PRIVATE))
        enrichGridWidgetsWithProviderInfo(context, gridObj)
        return JSONObject().apply {
            put("app", "PocketLauncher")
            put("schemaVersion", BACKUP_SCHEMA_VERSION)
            put("exportedAt", System.currentTimeMillis())
            put("sourceInstallation", identity(context))
            buildSourceDeviceLabel().takeIf { it.isNotBlank() }?.let { put("sourceDevice", it) }
            put(
                "settings",
                encodePrefs(context.getSharedPreferences(SETTINGS_PREFS_NAME, Context.MODE_PRIVATE)) { key ->
                    isTransferableSetting(key, includeCredentials)
                }
            )
            put("grid", gridObj)
            put("pocketHub", com.pocketlauncher.data.games.GameLibraryRepository.exportBackupPayload(context))
        }.toString(2)
    }

    /**
     * Lightweight read-only inspection of a backup JSON before restoring it.
     * Returns `null` if the JSON is malformed or not a compatible PocketLauncher backup.
     */
    fun inspectBackup(context: Context, rawJson: String): BackupSummary? =
        inspectBackup(rawJson = rawJson, currentInstallationId = runCatching { identity(context) }.getOrNull())

    internal fun inspectBackup(rawJson: String, currentInstallationId: String?): BackupSummary? = runCatching {
        val root = JSONObject(rawJson)
        require(root.optString("app") == "PocketLauncher")
        val schemaVersion = root.optInt("schemaVersion", 1)
        require(schemaVersion in 1..BACKUP_SCHEMA_VERSION)

        val exportedAt = root.optLong("exportedAt", -1L).takeIf { it > 0L }
        val sourceDevice = root.optString("sourceDevice").trim().takeIf { it.isNotBlank() }
        val sourceInstallation = root.optString("sourceInstallation").trim().takeIf { it.isNotBlank() }
        val isSameInstallation = !currentInstallationId.isNullOrBlank() && sourceInstallation == currentInstallationId

        val settings = root.optJSONObject("settings")?.let { decodePrefs(it) } ?: mutableMapOf()
        val grid = root.optJSONObject("grid")?.let { decodePrefs(it) } ?: mutableMapOf()

        var homeApps = 0
        var homeFolders = 0
        var homeWidgets = 0
        var dockItems = 0
        var screenCount = 0
        var totalPages = 0

        for (prefix in listOf("primary", "secondary")) {
            val rawItems = grid["grid_items_$prefix"] as? String
            val rawDock = grid["grid_dock_$prefix"] as? String
            val pageCountPref = (grid["page_count_$prefix"] as? Int)
                ?: (settings["${prefix}_page_count"] as? Int)
            var maxPageForScreen = -1
            var hasScreenContent = false

            if (!rawItems.isNullOrBlank()) {
                val arr = runCatching { JSONArray(rawItems) }.getOrNull()
                if (arr != null && arr.length() > 0) {
                    hasScreenContent = true
                    for (i in 0 until arr.length()) {
                        val item = arr.optJSONObject(i) ?: continue
                        val page = item.optInt("page", 0)
                        if (page > maxPageForScreen) maxPageForScreen = page
                        when (item.optString("type")) {
                            "shortcut", "app_pair", "game_shortcut" -> homeApps++
                            "folder", "game_system_folder" -> homeFolders++
                            "widget", "hub_widget" -> homeWidgets++
                        }
                    }
                }
            }
            if (!rawDock.isNullOrBlank()) {
                val arr = runCatching { JSONArray(rawDock) }.getOrNull()
                if (arr != null && arr.length() > 0) {
                    hasScreenContent = true
                    dockItems += arr.length()
                }
            }
            if (hasScreenContent || (pageCountPref != null && pageCountPref > 0)) {
                screenCount++
                val inferredPages = if (maxPageForScreen >= 0) maxPageForScreen + 1 else 0
                totalPages += maxOf(pageCountPref ?: 0, inferredPages, 1)
            }
        }

        val hubObj = root.optJSONObject("pocketHub")
        val collectionsCount = (hubObj?.optJSONArray("collections")?.length() ?: 0) +
            (hubObj?.optJSONArray("smartCollections")?.length() ?: 0)
        val metadataCount = hubObj?.optJSONArray("gameUserState")?.length() ?: 0
        val hiddenCount = hubObj?.optJSONArray("hiddenGameIds")?.length() ?: 0
        val activityObj = hubObj?.optJSONObject("activityLog")
        val hasActivityLog = activityObj != null && (
            (activityObj.optJSONArray("sessions")?.length() ?: 0) > 0 ||
                activityObj.length() > 0
            )
        val hasPocketHubData = hubObj != null && (
            collectionsCount > 0 || metadataCount > 0 || hiddenCount > 0 || hasActivityLog
            )

        val includesCredentials = CREDENTIAL_SETTING_KEYS.any { key ->
            !(settings[key] as? String).isNullOrBlank()
        }
        val hasDeviceLocalFolders = DEVICE_LOCAL_URI_KEYS.any { key ->
            !(settings[key] as? String).isNullOrBlank()
        }
        val needsFolderRelink = hasDeviceLocalFolders && !isSameInstallation

        BackupSummary(
            schemaVersion = schemaVersion,
            exportedAtMillis = exportedAt,
            sourceDevice = sourceDevice,
            isSameInstallation = isSameInstallation,
            homeAppAndShortcutCount = homeApps,
            homeFolderCount = homeFolders,
            homeWidgetCount = homeWidgets,
            dockItemCount = dockItems,
            screenCount = screenCount.coerceAtLeast(if (homeApps + homeFolders + homeWidgets + dockItems > 0) 1 else 0),
            totalPages = totalPages,
            hasPocketHubData = hasPocketHubData,
            pocketHubCollectionsCount = collectionsCount,
            pocketHubMetadataCount = metadataCount,
            pocketHubHiddenCount = hiddenCount,
            hasActivityLog = hasActivityLog,
            includesCredentials = includesCredentials,
            needsFolderRelink = needsFolderRelink
        )
    }.getOrNull()

    private fun enrichGridWidgetsWithProviderInfo(context: Context, gridObj: JSONObject) {
        val appWidgetManager = runCatching { AppWidgetManager.getInstance(context) }.getOrNull() ?: return
        val pm = context.packageManager
        for (prefix in listOf("primary", "secondary")) {
            val key = "grid_items_$prefix"
            val entry = gridObj.optJSONObject(key) ?: continue
            val raw = entry.optString("value")
            if (raw.isBlank()) continue
            val arr = runCatching { JSONArray(raw) }.getOrNull() ?: continue
            var modified = false
            for (i in 0 until arr.length()) {
                val item = arr.optJSONObject(i) ?: continue
                if (item.optString("type") != "widget") continue
                val id = item.optInt("appWidgetId", AppWidgetManager.INVALID_APPWIDGET_ID)
                if (id == AppWidgetManager.INVALID_APPWIDGET_ID) continue
                val info = runCatching { appWidgetManager.getAppWidgetInfo(id) }.getOrNull() ?: continue
                if (item.optString("providerPackage").isBlank()) {
                    item.put("providerPackage", info.provider.packageName)
                    modified = true
                }
                if (item.optString("providerClass").isBlank()) {
                    item.put("providerClass", info.provider.className)
                    modified = true
                }
                if (item.optString("providerLabel").isBlank()) {
                    runCatching { info.loadLabel(pm) }.getOrNull()?.takeIf { it.isNotBlank() }?.let {
                        item.put("providerLabel", it)
                        modified = true
                    }
                }
            }
            if (modified) entry.put("value", arr.toString())
        }
    }

    private val DEVICE_LOCAL_URI_KEYS = setOf(
        "game_hub_roms_uri",
        "game_hub_media_uri",
        "game_hub_data_uri"
    )

    internal fun isSpecialDockPackage(pkg: String): Boolean =
        pkg == DockSpecialRef.POCKET_HUB_PKG ||
            pkg == DockSpecialRef.SMART_FOLDER_PKG ||
            pkg == DockSpecialRef.POCKET_PAIR_PKG

    internal fun isValidShortcutEntry(
        pkg: String,
        activity: String,
        hasPackage: (String) -> Boolean,
        hasActivity: (String, String) -> Boolean
    ): Boolean {
        if (!hasPackage(pkg)) return false
        // Pinned shortcuts (e.g. web apps / launcher shortcuts) are saved with an empty activityName.
        if (activity.isBlank()) return true
        return hasActivity(pkg, activity)
    }

    internal fun isValidDockEntry(
        pkg: String,
        activity: String,
        hasPackage: (String) -> Boolean,
        hasActivity: (String, String) -> Boolean
    ): Boolean {
        if (isSpecialDockPackage(pkg)) return true
        return isValidShortcutEntry(pkg, activity, hasPackage, hasActivity)
    }

    internal fun isAccessiblePersistedTreeUri(
        uriString: String?,
        persistedReadUris: Set<String>
    ): Boolean = !uriString.isNullOrBlank() && uriString in persistedReadUris

    private fun sanitizeDeviceLocalUris(
        context: Context,
        settings: MutableMap<String, Any>,
        sameInstallation: Boolean
    ): Boolean {
        val persistedReadUris = runCatching {
            context.contentResolver.persistedUriPermissions
                .filter { it.isReadPermission }
                .map { it.uri.toString() }
                .toSet()
        }.getOrDefault(emptySet())
        var droppedAny = false
        for (key in DEVICE_LOCAL_URI_KEYS) {
            val importedUri = settings[key] as? String ?: continue
            if (importedUri.isBlank()) continue
            if (!sameInstallation || !isAccessiblePersistedTreeUri(importedUri, persistedReadUris)) {
                settings[key] = ""
                droppedAny = true
            }
        }
        return droppedAny
    }

    private fun sanitizeUnavailableTheme(
        context: Context,
        settings: MutableMap<String, Any>,
        sameInstallation: Boolean
    ) {
        val importedTheme = settings["game_hub_esde_theme"] as? String ?: return
        if (com.pocketlauncher.data.games.EsDeThemeLoader.isBuiltInTheme(importedTheme)) return
        if (sameInstallation && com.pocketlauncher.data.games.EsDeThemeLoader.hasLocalTheme(context, importedTheme)) return
        if (!com.pocketlauncher.data.games.EsDeThemeLoader.hasLocalTheme(context, importedTheme)) {
            settings["game_hub_esde_theme"] = com.pocketlauncher.data.games.EsDeThemeLoader.BUILTIN_THEME_MONOCHROME
            settings["game_hub_theme_bg_variant"] = ""
            settings["game_hub_theme_bgs"] = false
        }
    }

    /** Values omitted from a partial backup keep the destination's existing value. */
    fun importJson(context: Context, rawJson: String): ImportResult? = runCatching {
        val root = JSONObject(rawJson)
        require(root.optString("app") == "PocketLauncher")
        require(root.optInt("schemaVersion", 1) in 1..BACKUP_SCHEMA_VERSION)
        val settings = decodePrefs(root.getJSONObject("settings"))
        // Older backups may contain onboarding or hardware state; keep the destination's.
        settings.keys.removeAll { !isTransferableSetting(it) }
        // Backups predating per-screen themes stored only global values.
        for (key in listOf("dynamic_colors", "theme_color", "custom_theme_color")) {
            val legacyValue = settings[key] ?: continue
            for (prefix in listOf("primary", "secondary")) {
                settings.putIfAbsent("${prefix}_$key", legacyValue)
            }
        }
        val grid = decodePrefs(root.getJSONObject("grid"))
        val settingsPrefs = context.getSharedPreferences(SETTINGS_PREFS_NAME, Context.MODE_PRIVATE)
        val gridPrefs = context.getSharedPreferences(GRID_PREFS_NAME, Context.MODE_PRIVATE)
        val oldSettings = settingsPrefs.all.toMap()
        val oldGrid = gridPrefs.all.toMap()
        val targetType = LauncherSettings.prefs.value.deviceType
        val dual = targetType == DeviceType.DUAL_SCREEN_CONSOLE && com.pocketlauncher.display.DualDisplayManager.isDualDisplayHardware
        // The device type describes the destination hardware, not the source backup.
        settings["device_type"] = (if (!dual && targetType == DeviceType.DUAL_SCREEN_CONSOLE) DeviceType.CONSOLE else targetType).name
        if (!dual) {
            settings.keys.removeAll { it.startsWith("secondary_") }
            settings["preferred_screen_map"] = "{}"
            settings["game_hub_game_preferred_screens"] = "{}"
            settings["game_hub_system_preferred_screens"] = "{}"
            settings.remove("game_hub_display_mode")
            settings.remove("game_hub_preferred_host_screen")
            grid.keys.removeAll { it.endsWith("_secondary") }
            settings["sync_screens"] = false
            settings["r3_shortcut_secondary"] = false
            settings["l3_shortcut_secondary"] = false
        }
        // An explicitly imported home must not be replaced by pending first-run defaults.
        if (grid.containsKey("grid_items_primary")) settings["default_home_pending"] = false
        val sameInstallation = root.optString("sourceInstallation").takeIf { it.isNotBlank() } == identity(context)
        val droppedInaccessibleUris = sanitizeDeviceLocalUris(context, settings, sameInstallation)
        sanitizeUnavailableTheme(context, settings, sameInstallation)
        val skipped = sanitize(context, settings, grid, dual, sameInstallation)
        try {
            check(writePrefs(settingsPrefs, oldSettings + settings))
            check(writePrefs(gridPrefs, oldGrid + grid))
            LauncherSettings.load(context)
            HomeGridRepository.loadItems(context, "primary")
            HomeGridRepository.loadItems(context, "secondary")
            com.pocketlauncher.data.games.GameLibraryRepository.importBackupPayload(
                context = context,
                payload = root.optJSONObject("pocketHub"),
                clearStaleLibraryIfUnconfigured = droppedInaccessibleUris &&
                    LauncherSettings.prefs.value.gameHubRomsTreeUri.isNullOrBlank()
            )
        } catch (e: Exception) {
            writePrefs(settingsPrefs, oldSettings)
            writePrefs(gridPrefs, oldGrid)
            LauncherSettings.load(context)
            HomeGridRepository.loadItems(context, "primary")
            HomeGridRepository.loadItems(context, "secondary")
            throw e
        }
        ImportResult(skipped)
    }.getOrNull()

    private fun sanitize(context: Context, settings: MutableMap<String, Any>, grid: MutableMap<String, Any>, dual: Boolean, sameInstallation: Boolean): Int {
        var skipped = 0
        val pm = context.packageManager
        val installed = HashMap<String, Boolean>()
        fun packageExists(pkg: String): Boolean = pkg.isNotBlank() && installed.getOrPut(pkg) {
            runCatching { pm.getApplicationInfo(pkg, 0) }.isSuccess
        }
        fun activityExists(pkg: String, activity: String): Boolean =
            runCatching { pm.getActivityInfo(ComponentName(pkg, activity), 0) }.isSuccess
        fun componentExists(obj: JSONObject): Boolean =
            isValidShortcutEntry(
                pkg = obj.optString("packageName"),
                activity = obj.optString("activityName"),
                hasPackage = ::packageExists,
                hasActivity = ::activityExists
            )
        fun dockEntryExists(obj: JSONObject): Boolean =
            isValidDockEntry(
                pkg = obj.optString("packageName"),
                activity = obj.optString("activityName"),
                hasPackage = ::packageExists,
                hasActivity = ::activityExists
            )
        for (prefix in listOf("primary", "secondary")) {
            val iconKey = "${prefix}_icon_pack"
            (settings[iconKey] as? String)?.let { if (it.isNotBlank() && !packageExists(it)) { settings[iconKey] = ""; skipped++ } }
            val key = "grid_items_$prefix"
            val raw = grid[key] as? String ?: continue
            val original = JSONArray(raw)
            val result = JSONArray()
            val columns = (settings["${prefix}_grid_cols"] as? Int ?: LauncherSettings.prefs.value.forScreen(prefix == "secondary").gridColumns).coerceIn(3, 12)
            val rows = (settings["${prefix}_grid_rows"] as? Int ?: LauncherSettings.prefs.value.forScreen(prefix == "secondary").gridRows).coerceIn(3, 12)
            val occupied = mutableSetOf<Triple<Int, Int, Int>>()
            val ids = mutableSetOf<String>()
            for (i in 0 until original.length()) {
                val item = original.optJSONObject(i)
                if (item == null) { skipped++; continue }
                val id = item.optString("id")
                if (id.isBlank() || !ids.add(id) || item.optInt("page", -1) !in 0 until HomeGridRepository.MAX_PAGES || item.optInt("col", -1) < 0 || item.optInt("row", -1) < 0) { skipped++; continue }
                if (!dual && item.optString("type") == "app_pair") {
                    item.put("type", "shortcut")
                    item.put("packageName", item.optString("topPackageName"))
                    item.put("activityName", item.optString("topActivityName"))
                    skipped++
                }
                val keep = when (item.optString("type")) {
                    "shortcut" -> {
                        val pack = item.optString("customIconPack")
                        if (pack.isNotBlank() && pack != IconPackManager.STOCK_PACK_SENTINEL && !packageExists(pack)) { item.remove("customIconPack"); item.remove("customIconDrawable"); skipped++ }
                        componentExists(item)
                    }
                    "folder" -> {
                        val refs = item.optJSONArray("items") ?: JSONArray()
                        val valid = JSONArray()
                        for (j in 0 until refs.length()) {
                            val ref = refs.optJSONObject(j)
                            if (ref != null && componentExists(ref)) {
                                if (ref.optString("label").isBlank()) ref.put("label", ref.optString("packageName"))
                                val pack = ref.optString("customIconPack")
                                if (pack.isNotBlank() && pack != IconPackManager.STOCK_PACK_SENTINEL && !packageExists(pack)) {
                                    ref.remove("customIconPack"); ref.remove("customIconDrawable"); skipped++
                                }
                                valid.put(ref)
                            } else skipped++
                        }
                        item.put("items", valid)
                        valid.length() > 0 || item.optString("smartCategory").isNotBlank()
                    }
                    "widget" -> {
                        val liveValid = sameInstallation &&
                            AppWidgetManager.getInstance(context).getAppWidgetInfo(item.optInt("appWidgetId", -1)) != null
                        if (liveValid) {
                            true
                        } else if (item.optString("providerPackage").isNotBlank() && item.optString("providerClass").isNotBlank()) {
                            // Keep a tappable placeholder so the user can re-link the widget on the target device.
                            item.put("appWidgetId", AppWidgetManager.INVALID_APPWIDGET_ID)
                            true
                        } else {
                            false
                        }
                    }
                    "game_shortcut" -> item.optString("gameId").isNotBlank() && item.optString("systemId").isNotBlank()
                    "game_system_folder" -> item.optString("collectionKey").isNotBlank()
                    "hub_widget" -> HubWidgetType.fromName(item.optString("widgetType")) != null
                    // Pairs with missing apps remain repairable on dual-screen devices.
                    "app_pair" -> dual && item.optString("topPackageName").isNotBlank() && item.optString("topActivityName").isNotBlank() && item.optString("bottomPackageName").isNotBlank() && item.optString("bottomActivityName").isNotBlank()
                    else -> false
                }
                if (keep) {
                    val itemType = item.optString("type")
                    val isSpanTile = itemType in setOf("widget", "game_shortcut", "game_system_folder", "hub_widget")
                    if (itemType == "shortcut" && item.optString("label").isBlank()) item.put("label", item.optString("packageName"))
                    val defaultSpan = if (itemType == "game_shortcut") 1 else 2
                    val width = if (isSpanTile) item.optInt("colSpan", defaultSpan).coerceIn(1, columns) else 1
                    val height = if (isSpanTile) item.optInt("rowSpan", defaultSpan).coerceIn(1, rows) else 1
                    if (isSpanTile) { item.put("colSpan", width); item.put("rowSpan", height) }
                    val startPage = item.optInt("page", 0)
                    val positions = sequence {
                        yield(Triple(startPage, item.optInt("col"), item.optInt("row")))
                        for (page in 0 until HomeGridRepository.MAX_PAGES) for (row in 0..rows - height) for (col in 0..columns - width) yield(Triple(page, col, row))
                    }
                    val position = positions.firstOrNull { (page, col, row) ->
                        col >= 0 && row >= 0 && col + width <= columns && row + height <= rows &&
                            (row until row + height).all { y -> (col until col + width).all { x -> Triple(page, x, y) !in occupied } }
                    }
                    if (position == null) { skipped++; continue }
                    item.put("page", position.first); item.put("col", position.second); item.put("row", position.third)
                    for (y in position.third until position.third + height) for (x in position.second until position.second + width) occupied.add(Triple(position.first, x, y))
                    result.put(item)
                } else skipped++
            }
            grid[key] = result.toString()
        }
        for (prefix in listOf("primary", "secondary")) {
            val key = "grid_dock_$prefix"
            val raw = grid[key] as? String ?: continue
            val original = JSONArray(raw)
            val valid = JSONArray()
            for (i in 0 until original.length()) {
                val item = original.optJSONObject(i)
                if (item != null && dockEntryExists(item) && item.optInt("slot", -1) in 0..6) {
                    if (item.optString("label").isBlank()) item.put("label", item.optString("packageName"))
                    valid.put(item)
                } else skipped++
            }
            grid[key] = valid.toString()
        }
        for (key in listOf("r3_shortcut_component", "l3_shortcut_component")) {
            val value = settings[key] as? String ?: continue
            if (!packageExists(value.substringBefore('/'))) { settings[key] = ""; skipped++ }
        }
        return skipped
    }

    private fun encodePrefs(sp: SharedPreferences, include: (String) -> Boolean = { true }): JSONObject = JSONObject().apply {
        sp.all.forEach { (key, value) ->
            if (!include(key)) return@forEach
            val entry = JSONObject()
            when (value) {
                is Boolean -> { entry.put("type", "boolean"); entry.put("value", value) }
                is Int -> { entry.put("type", "int"); entry.put("value", value) }
                is Long -> { entry.put("type", "long"); entry.put("value", value) }
                is Float -> { entry.put("type", "float"); entry.put("value", value.toDouble()) }
                is String -> { entry.put("type", "string"); entry.put("value", value) }
                is Set<*> -> { entry.put("type", "stringSet"); entry.put("value", JSONArray(value.filterIsInstance<String>())) }
                else -> return@forEach
            }
            put(key, entry)
        }
    }

    private fun decodePrefs(data: JSONObject): MutableMap<String, Any> = mutableMapOf<String, Any>().apply {
        val keys = data.keys()
        while (keys.hasNext()) {
            val key = keys.next()
            val entry = data.getJSONObject(key)
            val value: Any = when (entry.getString("type")) {
                "boolean" -> entry.getBoolean("value")
                "int" -> entry.getInt("value")
                "long" -> entry.getLong("value")
                "float" -> entry.getDouble("value").toFloat().also { require(it.isFinite()) }
                "string" -> entry.getString("value")
                "stringSet" -> entry.getJSONArray("value").let { arr -> (0 until arr.length()).map { arr.getString(it) }.toSet() }
                else -> continue
            }
            put(key, value)
        }
    }

    private fun writePrefs(sp: SharedPreferences, values: Map<String, Any?>): Boolean {
        val editor = sp.edit().clear()
        values.forEach { (key, value) -> when (value) {
            is Boolean -> editor.putBoolean(key, value)
            is Int -> editor.putInt(key, value)
            is Long -> editor.putLong(key, value)
            is Float -> editor.putFloat(key, value)
            is String -> editor.putString(key, value)
            is Set<*> -> editor.putStringSet(key, value.filterIsInstance<String>().toSet())
        } }
        return editor.commit()
    }
}
