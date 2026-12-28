package com.pocketlauncher.data

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.compose.runtime.Immutable
import com.pocketlauncher.R
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

@Immutable
data class GridConfig(
    val columns: Int = 6,
    val rows: Int = 4
)

@Immutable
data class FolderItemRef(
    val packageName: String,
    val activityName: String,
    val label: String,
    val customLabel: String? = null,
    val customIconPack: String? = null,
    val customIconDrawable: String? = null
) {
    val componentKey: String get() = "$packageName/$activityName"
    val displayLabel: String get() = customLabel?.takeIf { it.isNotBlank() } ?: label
}

object DockSpecialRef {
    const val POCKET_HUB_PKG = "__pocket_hub__"
    const val SMART_FOLDER_PKG = "__smart_folder__"
    const val POCKET_PAIR_PKG = "__pocket_pair__"

    fun pocketHub(label: String): FolderItemRef =
        FolderItemRef(POCKET_HUB_PKG, "main", label)

    fun smartFolder(category: AppCategory, label: String): FolderItemRef =
        FolderItemRef(SMART_FOLDER_PKG, category.name, label)

    fun pocketPair(topComponentKey: String, bottomComponentKey: String, label: String): FolderItemRef =
        FolderItemRef(POCKET_PAIR_PKG, "$topComponentKey|$bottomComponentKey", label)

    fun isSpecial(ref: FolderItemRef?): Boolean =
        ref != null && (ref.packageName == POCKET_HUB_PKG || ref.packageName == SMART_FOLDER_PKG || ref.packageName == POCKET_PAIR_PKG)

    fun isPocketHub(ref: FolderItemRef?): Boolean = ref?.packageName == POCKET_HUB_PKG
    fun isSmartFolder(ref: FolderItemRef?): Boolean = ref?.packageName == SMART_FOLDER_PKG
    fun isPocketPair(ref: FolderItemRef?): Boolean = ref?.packageName == POCKET_PAIR_PKG

    fun parseSmartCategory(ref: FolderItemRef): AppCategory? =
        if (isSmartFolder(ref)) AppCategory.entries.firstOrNull { it.name == ref.activityName } else null

    fun parsePairKeys(ref: FolderItemRef): Pair<String, String>? {
        if (!isPocketPair(ref)) return null
        val idx = ref.activityName.indexOf('|')
        if (idx <= 0 || idx >= ref.activityName.lastIndex) return null
        return ref.activityName.substring(0, idx) to ref.activityName.substring(idx + 1)
    }
}

@Immutable
sealed interface HomeItem {
    val id: String
    val page: Int
    val col: Int
    val row: Int
    val colSpan: Int
    val rowSpan: Int

    @Immutable
    data class Shortcut(
        override val id: String = UUID.randomUUID().toString(),
        val packageName: String,
        val activityName: String,
        val label: String,
        override val page: Int = 0,
        override val col: Int,
        override val row: Int,
        val pinnedShortcutId: String? = null,
        val customLabel: String? = null,
        val customIconPack: String? = null,
        val customIconDrawable: String? = null
    ) : HomeItem {
        override val colSpan: Int = 1
        override val rowSpan: Int = 1
        val displayLabel: String get() = customLabel?.takeIf { it.isNotBlank() } ?: label
    }

    @Immutable
    data class Folder(
        override val id: String = UUID.randomUUID().toString(),
        val title: String = "Folder",
        val items: List<FolderItemRef>,
        // Store the category name so an unknown future category is preserved on older versions.
        val smartCategory: String? = null,
        val smartOrder: List<String>? = null,
        override val page: Int = 0,
        override val col: Int,
        override val row: Int
    ) : HomeItem {
        override val colSpan: Int = 1
        override val rowSpan: Int = 1
    }

    @Immutable
    data class Widget(
        override val id: String = UUID.randomUUID().toString(),
        val appWidgetId: Int,
        override val page: Int = 0,
        override val col: Int,
        override val row: Int,
        override val colSpan: Int = 2,
        override val rowSpan: Int = 2
    ) : HomeItem

    @Immutable
    data class AppPair(
        override val id: String = UUID.randomUUID().toString(),
        val topPackageName: String,
        val topActivityName: String,
        val bottomPackageName: String,
        val bottomActivityName: String,
        val label: String,
        override val page: Int = 0,
        override val col: Int,
        override val row: Int
    ) : HomeItem {
        override val colSpan: Int = 1
        override val rowSpan: Int = 1
        val topComponentKey: String get() = "$topPackageName/$topActivityName"
        val bottomComponentKey: String get() = "$bottomPackageName/$bottomActivityName"
    }

    @Immutable
    data class GameShortcut(
        override val id: String = UUID.randomUUID().toString(),
        val gameId: String,
        val systemId: String,
        val fallbackTitle: String,
        override val page: Int = 0,
        override val col: Int,
        override val row: Int,
        override val colSpan: Int = 1,
        override val rowSpan: Int = 1
    ) : HomeItem

    @Immutable
    data class GameSystemFolder(
        override val id: String = UUID.randomUUID().toString(),
        val collectionKey: String,
        val fallbackLabel: String,
        override val page: Int = 0,
        override val col: Int,
        override val row: Int,
        override val colSpan: Int = 2,
        override val rowSpan: Int = 2
    ) : HomeItem

    @Immutable
    data class HubWidget(
        override val id: String = UUID.randomUUID().toString(),
        val widgetType: String,
        override val page: Int = 0,
        override val col: Int,
        override val row: Int,
        override val colSpan: Int = 4,
        override val rowSpan: Int = 2
    ) : HomeItem
}

object HomeGridRepository {
    const val MAX_PAGES = 10

    data class ScreenTransferEvent(
        val itemId: String,
        val targetScreenKey: String,
        val page: Int,
        val col: Int,
        val row: Int,
        val timestamp: Long
    )

    private const val PREFS_NAME = "pocket_launcher_grid_prefs"
    private const val KEY_ITEMS_PREFIX = "grid_items_"
    private const val KEY_PAGES_PREFIX = "grid_pages_"
    private const val KEY_DOCK_PREFIX = "grid_dock_"

    private val _itemsByScreen = MutableStateFlow<Map<String, List<HomeItem>>>(emptyMap())
    val itemsByScreen: StateFlow<Map<String, List<HomeItem>>> = _itemsByScreen.asStateFlow()

    private val _pageCountByScreen = MutableStateFlow<Map<String, Int>>(emptyMap())
    val pageCountByScreen: StateFlow<Map<String, Int>> = _pageCountByScreen.asStateFlow()

    private val _dockByScreen = MutableStateFlow<Map<String, Map<Int, FolderItemRef>>>(emptyMap())
    val dockByScreen: StateFlow<Map<String, Map<Int, FolderItemRef>>> = _dockByScreen.asStateFlow()

    private val _currentPageByScreen = MutableStateFlow<Map<String, Int>>(emptyMap())
    val currentPageByScreen: StateFlow<Map<String, Int>> = _currentPageByScreen.asStateFlow()

    private val _scrollRequestByScreen = MutableStateFlow<Map<String, Pair<Int, Long>>>(emptyMap())
    val scrollRequestByScreen: StateFlow<Map<String, Pair<Int, Long>>> = _scrollRequestByScreen.asStateFlow()

    private val _screenTransferEvent = MutableStateFlow<ScreenTransferEvent?>(null)
    val screenTransferEvent: StateFlow<ScreenTransferEvent?> = _screenTransferEvent.asStateFlow()

    private val _defaultHomeGeneration = MutableStateFlow(0L)
    val defaultHomeGeneration: StateFlow<Long> = _defaultHomeGeneration.asStateFlow()

    fun resetAll(context: Context) {
        listOf("primary" to 1024, "secondary" to 1025).forEach { (screen, hostId) ->
            // Load persisted widgets even if this screen has not yet been opened.
            loadItems(context, screen)
            val host = com.pocketlauncher.widget.WidgetHostManager.getOrCreate(context.applicationContext, hostId)
            _itemsByScreen.value[screen].orEmpty().filterIsInstance<HomeItem.Widget>().forEach { host.deleteWidgetId(it.appWidgetId) }
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().clear().apply()
        _itemsByScreen.value = mapOf("primary" to emptyList(), "secondary" to emptyList())
        _pageCountByScreen.value = mapOf("primary" to 1, "secondary" to 1)
        _dockByScreen.value = mapOf("primary" to emptyMap(), "secondary" to emptyMap())
        _currentPageByScreen.value = mapOf("primary" to 0, "secondary" to 0)
        requestScrollToPage("primary", 0); requestScrollToPage("secondary", 0)
        _defaultHomeGeneration.value++
    }

    fun setCurrentPage(screenKey: String, page: Int) {
        if (_currentPageByScreen.value[screenKey] != page) {
            _currentPageByScreen.value = _currentPageByScreen.value + (screenKey to page)
        }
    }

    fun requestScrollToPage(screenKey: String, page: Int) {
        _scrollRequestByScreen.value = _scrollRequestByScreen.value + (screenKey to (page to android.os.SystemClock.uptimeMillis()))
    }

    fun loadItems(context: Context, screenKey: String) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString("$KEY_ITEMS_PREFIX$screenKey", null)
        val parsed = if (raw.isNullOrBlank()) emptyList() else decodeItems(raw)
        val maxItemPage = parsed.maxOfOrNull { it.page } ?: 0
        val savedPages = prefs.getInt("$KEY_PAGES_PREFIX$screenKey", 1)
        val pageCount = maxOf(1, savedPages, maxItemPage + 1).coerceAtMost(MAX_PAGES)

        val rawDock = prefs.getString("$KEY_DOCK_PREFIX$screenKey", null)
        val parsedDock = if (rawDock.isNullOrBlank()) emptyMap() else decodeDock(rawDock)

        _itemsByScreen.value = _itemsByScreen.value + (screenKey to parsed)
        _pageCountByScreen.value = _pageCountByScreen.value + (screenKey to pageCount)
        _dockByScreen.value = _dockByScreen.value + (screenKey to parsedDock)
    }

    fun setDockItem(context: Context, screenKey: String, slot: Int, app: AppInfo) {
        val current = _dockByScreen.value[screenKey] ?: emptyMap()
        val updated = current + (slot to FolderItemRef(app.packageName, app.activityName, app.label))
        saveDock(context, screenKey, updated)
    }

    fun setDockRef(context: Context, screenKey: String, slot: Int, ref: FolderItemRef) {
        val current = _dockByScreen.value[screenKey] ?: emptyMap()
        val updated = current + (slot to ref)
        saveDock(context, screenKey, updated)
    }

    fun updateShortcutCustomization(
        context: Context,
        screenKey: String,
        itemId: String,
        customLabel: String?,
        customIconPack: String?,
        customIconDrawable: String?
    ) {
        val current = _itemsByScreen.value[screenKey] ?: return
        val updated = current.map { item ->
            if (item is HomeItem.Shortcut && item.id == itemId) {
                item.copy(
                    customLabel = customLabel?.trim()?.takeIf { it.isNotBlank() },
                    customIconPack = customIconPack?.takeIf { it.isNotBlank() },
                    customIconDrawable = customIconDrawable?.takeIf { it.isNotBlank() }
                )
            } else {
                item
            }
        }
        saveItems(context, screenKey, updated)
    }

    fun addPinnedShortcut(
        context: Context,
        screenKey: String,
        packageName: String,
        shortcutId: String,
        label: String,
        preferredPage: Int,
        config: GridConfig
    ): Boolean {
        if (_itemsByScreen.value[screenKey] == null) {
            loadItems(context, screenKey)
        }
        val current = _itemsByScreen.value[screenKey] ?: emptyList()
        val pageCount = (_pageCountByScreen.value[screenKey] ?: 1).coerceAtLeast(1)
        val candidatePages = (listOf(preferredPage.coerceIn(0, pageCount - 1)) + (0 until pageCount)).distinct()

        var found: Triple<Int, Int, Int>? = null
        for (page in candidatePages) {
            for (r in 0 until config.rows) {
                for (c in 0 until config.columns) {
                    if (canPlaceItem(current, "", page, c, r, config, 1, 1)) {
                        found = Triple(page, c, r)
                        break
                    }
                }
                if (found != null) break
            }
            if (found != null) break
        }

        val target = found ?: if (pageCount < MAX_PAGES) {
            val newPageIdx = addPage(context, screenKey) - 1
            Triple(newPageIdx, 0, 0)
        } else {
            return false
        }

        val newItem = HomeItem.Shortcut(
            packageName = packageName,
            activityName = "",
            label = label,
            page = target.first,
            col = target.second,
            row = target.third,
            pinnedShortcutId = shortcutId
        )
        saveItems(context, screenKey, current + newItem)
        return true
    }

    fun removeDockItem(context: Context, screenKey: String, slot: Int) {
        val current = _dockByScreen.value[screenKey] ?: return
        saveDock(context, screenKey, current - slot)
    }

    fun reorderDockItems(context: Context, screenKey: String, fromSlot: Int, toSlot: Int, slotCount: Int) {
        if (fromSlot == toSlot || fromSlot !in 0 until slotCount || toSlot !in 0 until slotCount) return
        val current = _dockByScreen.value[screenKey] ?: return
        val slots = MutableList<FolderItemRef?>(slotCount) { current[it] }
        val moved = slots[fromSlot] ?: return
        slots.removeAt(fromSlot)
        slots.add(toSlot, moved)
        saveDock(
            context,
            screenKey,
            slots.mapIndexedNotNull { index, ref -> ref?.let { index to it } }.toMap()
        )
    }

    private fun saveDock(context: Context, screenKey: String, dock: Map<Int, FolderItemRef>) {
        _dockByScreen.value = _dockByScreen.value + (screenKey to dock)
        val arr = JSONArray()
        dock.forEach { (slot, ref) ->
            arr.put(
                JSONObject().apply {
                    put("slot", slot)
                    put("packageName", ref.packageName)
                    put("activityName", ref.activityName)
                    put("label", ref.label)
                    ref.customLabel?.let { put("customLabel", it) }
                    ref.customIconPack?.let { put("customIconPack", it) }
                    ref.customIconDrawable?.let { put("customIconDrawable", it) }
                }
            )
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString("$KEY_DOCK_PREFIX$screenKey", arr.toString())
            .apply()
    }

    private fun decodeDock(raw: String): Map<Int, FolderItemRef> {
        return runCatching {
            val arr = JSONArray(raw)
            buildMap {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    put(
                        obj.getInt("slot"),
                        FolderItemRef(
                            packageName = obj.getString("packageName"),
                            activityName = obj.getString("activityName"),
                            label = obj.getString("label"),
                            customLabel = obj.optString("customLabel", "").takeIf { it.isNotBlank() },
                            customIconPack = obj.optString("customIconPack", "").takeIf { it.isNotBlank() },
                            customIconDrawable = obj.optString("customIconDrawable", "").takeIf { it.isNotBlank() }
                        )
                    )
                }
            }
        }.getOrDefault(emptyMap())
    }

    fun addPage(context: Context, screenKey: String): Int {
        val current = _pageCountByScreen.value[screenKey] ?: 1
        if (current >= MAX_PAGES) return current
        val next = current + 1
        _pageCountByScreen.value = _pageCountByScreen.value + (screenKey to next)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putInt("$KEY_PAGES_PREFIX$screenKey", next)
            .apply()
        return next
    }

    fun canRemovePage(pageIndex: Int, pageCount: Int): Boolean = pageIndex in 1 until pageCount

    fun removePage(
        context: Context,
        screenKey: String,
        pageIndex: Int,
        onDeleteWidgetId: (Int) -> Unit
    ): Int {
        val pageCount = _pageCountByScreen.value[screenKey] ?: 1
        if (!canRemovePage(pageIndex, pageCount)) return pageCount

        val current = _itemsByScreen.value[screenKey] ?: emptyList()
        current.filter { it.page == pageIndex }.forEach { item ->
            if (item is HomeItem.Widget) {
                onDeleteWidgetId(item.appWidgetId)
            }
        }

        val updatedItems = current
            .filterNot { it.page == pageIndex }
            .map { item ->
                if (item.page > pageIndex) {
                    item.withGridPosition(page = item.page - 1)
                } else {
                    item
                }
            }

        val nextCount = (pageCount - 1).coerceAtLeast(1)
        _pageCountByScreen.value = _pageCountByScreen.value + (screenKey to nextCount)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putInt("$KEY_PAGES_PREFIX$screenKey", nextCount)
            .apply()
        saveItems(context, screenKey, updatedItems)
        return nextCount
    }

    fun addShortcut(
        context: Context,
        screenKey: String,
        app: AppInfo,
        preferredPage: Int = 0,
        config: GridConfig
    ): Boolean {
        val current = _itemsByScreen.value[screenKey] ?: emptyList()
        val pageCount = _pageCountByScreen.value[screenKey] ?: 1
        val freeOnPreferred = findFirstFreeCell(current, preferredPage, config)
        val (targetPage, cell) = if (freeOnPreferred != null) {
            preferredPage to freeOnPreferred
        } else {
            var found: Pair<Int, Pair<Int, Int>>? = null
            for (p in 0 until pageCount) {
                val c = findFirstFreeCell(current, p, config)
                if (c != null) {
                    found = p to c
                    break
                }
            }
            if (found == null && pageCount < MAX_PAGES) {
                val newCount = addPage(context, screenKey)
                (newCount - 1) to ((config.columns - 1) to (config.rows - 1))
            } else {
                found ?: return false
            }
        }

        val newItem = HomeItem.Shortcut(
            packageName = app.packageName,
            activityName = app.activityName,
            label = app.label,
            page = targetPage,
            col = cell.first,
            row = cell.second
        )
        saveItems(context, screenKey, current + newItem)
        return true
    }

    fun addShortcutAt(
        context: Context,
        screenKey: String,
        app: AppInfo,
        page: Int,
        col: Int,
        row: Int,
        config: GridConfig
    ): Boolean {
        val current = _itemsByScreen.value[screenKey] ?: emptyList()
        val mergeTarget = findMergeTargetAt(current, "", page, col, row)
        if (mergeTarget != null) {
            val newRef = FolderItemRef(app.packageName, app.activityName, app.label)
            val updated = when (mergeTarget) {
                is HomeItem.Folder -> {
                    val updatedFolder = mergeTarget.copy(items = mergeTarget.items + newRef)
                    current.map { if (it.id == mergeTarget.id) updatedFolder else it }
                }
                is HomeItem.Shortcut -> {
                    val existingRef = FolderItemRef(
                        mergeTarget.packageName,
                        mergeTarget.activityName,
                        mergeTarget.label,
                        mergeTarget.customLabel,
                        mergeTarget.customIconPack,
                        mergeTarget.customIconDrawable
                    )
                    val folder = HomeItem.Folder(
                        title = context.getString(R.string.default_folder_name),
                        items = listOf(existingRef, newRef),
                        page = mergeTarget.page,
                        col = mergeTarget.col,
                        row = mergeTarget.row
                    )
                    current.map { if (it.id == mergeTarget.id) folder else it }
                }
                else -> return false
            }
            saveItems(context, screenKey, updated)
            return true
        }
        if (!canPlaceItem(current, "", page, col, row, config, 1, 1)) return false
        val newItem = HomeItem.Shortcut(
            packageName = app.packageName,
            activityName = app.activityName,
            label = app.label,
            page = page,
            col = col,
            row = row
        )
        saveItems(context, screenKey, current + newItem)
        return true
    }

    fun groupItemsIntoFolder(
        context: Context,
        screenKey: String,
        itemIds: Set<String>
    ): Boolean {
        if (itemIds.size < 2) return false
        val current = _itemsByScreen.value[screenKey] ?: return false
        val selected = current.filter { it.id in itemIds }
        if (selected.size < 2 || selected.any { it.isResizableTile || it is HomeItem.AppPair || (it is HomeItem.Folder && it.smartCategory != null) }) return false

        val anchor = selected.first()
        val refs = selected.flatMap { item ->
            when (item) {
                is HomeItem.Shortcut -> listOf(FolderItemRef(item.packageName, item.activityName, item.label, item.customLabel, item.customIconPack, item.customIconDrawable))
                is HomeItem.Folder -> item.items
                else -> emptyList()
            }
        }
        if (refs.size < 2) return false

        val folder = HomeItem.Folder(
            title = context.getString(R.string.default_folder_name),
            items = refs,
            page = anchor.page,
            col = anchor.col,
            row = anchor.row
        )
        val remaining = current.filterNot { it.id in itemIds } + folder
        saveItems(context, screenKey, remaining)
        return true
    }

    fun reflowForGridConfig(
        context: Context,
        screenKey: String,
        newConfig: GridConfig,
        onWidgetDeleted: (Int) -> Unit = {}
    ) {
        val current = _itemsByScreen.value[screenKey] ?: return
        if (current.isEmpty()) return

        var pageCount = _pageCountByScreen.value[screenKey] ?: 1
        val kept = mutableListOf<HomeItem>()
        val needRelocate = mutableListOf<HomeItem>()

        for (item in current) {
            val fitsInPlace = item.col >= 0 &&
                item.row >= 0 &&
                item.col + item.colSpan <= newConfig.columns &&
                item.row + item.rowSpan <= newConfig.rows &&
                item.page in 0 until pageCount
            if (fitsInPlace && canPlaceItem(kept, item.id, item.page, item.col, item.row, newConfig, item.colSpan, item.rowSpan)) {
                kept += item
            } else {
                needRelocate += item
            }
        }

        if (needRelocate.isEmpty()) return

        for (item in needRelocate) {
            if (item.colSpan > newConfig.columns || item.rowSpan > newConfig.rows) {
                if (item is HomeItem.Widget) {
                    onWidgetDeleted(item.appWidgetId)
                }
                continue
            }

            val startPage = item.page.coerceIn(0, (pageCount - 1).coerceAtLeast(0))
            val pagesToCheck = (startPage until pageCount) + (0 until startPage)
            var placed = false

            for (p in pagesToCheck) {
                val rect = findFreeRect(kept, p, item.colSpan, item.rowSpan, newConfig)
                if (rect != null) {
                    kept += item.withGridPosition(page = p, col = rect.first, row = rect.second)
                    placed = true
                    break
                }
            }

            if (!placed && pageCount < MAX_PAGES) {
                pageCount = addPage(context, screenKey)
                val newPage = pageCount - 1
                kept += item.withGridPosition(page = newPage, col = 0, row = 0)
                placed = true
            }

            if (!placed && item is HomeItem.Widget) {
                onWidgetDeleted(item.appWidgetId)
            }
        }

        saveItems(context, screenKey, kept)
    }

    fun addWidget(
        context: Context,
        screenKey: String,
        appWidgetId: Int,
        page: Int,
        col: Int,
        row: Int,
        config: GridConfig,
        colSpan: Int = 2,
        rowSpan: Int = 2
    ) {
        val current = _itemsByScreen.value[screenKey] ?: emptyList()
        val clampedColSpan = colSpan.coerceIn(1, config.columns)
        val clampedRowSpan = rowSpan.coerceIn(1, config.rows)
        val clampedCol = col.coerceIn(0, config.columns - clampedColSpan)
        val clampedRow = row.coerceIn(0, config.rows - clampedRowSpan)
        val newItem = HomeItem.Widget(
            appWidgetId = appWidgetId,
            page = page.coerceIn(0, MAX_PAGES - 1),
            col = clampedCol,
            row = clampedRow,
            colSpan = clampedColSpan,
            rowSpan = clampedRowSpan
        )
        saveItems(context, screenKey, current + newItem)
    }

    fun addWidgetAuto(
        context: Context,
        screenKey: String,
        appWidgetId: Int,
        preferredPage: Int,
        colSpan: Int,
        rowSpan: Int,
        config: GridConfig
    ): Int? {
        val current = _itemsByScreen.value[screenKey] ?: emptyList()
        val pageCount = _pageCountByScreen.value[screenKey] ?: 1
        val clampedColSpan = colSpan.coerceIn(1, config.columns)
        val clampedRowSpan = rowSpan.coerceIn(1, config.rows)

        val pagesToCheck = (preferredPage until pageCount) + (0 until preferredPage)
        for (p in pagesToCheck) {
            val rect = findFreeRect(current, p, clampedColSpan, clampedRowSpan, config)
            if (rect != null) {
                addWidget(
                    context = context,
                    screenKey = screenKey,
                    appWidgetId = appWidgetId,
                    page = p,
                    col = rect.first,
                    row = rect.second,
                    config = config,
                    colSpan = clampedColSpan,
                    rowSpan = clampedRowSpan
                )
                return p
            }
        }

        if (pageCount < MAX_PAGES) {
            val newCount = addPage(context, screenKey)
            val newPage = newCount - 1
            addWidget(
                context = context,
                screenKey = screenKey,
                appWidgetId = appWidgetId,
                page = newPage,
                col = 0,
                row = 0,
                config = config,
                colSpan = clampedColSpan,
                rowSpan = clampedRowSpan
            )
            return newPage
        }
        return null
    }

    private fun findFreeRect(
        items: List<HomeItem>,
        page: Int,
        colSpan: Int,
        rowSpan: Int,
        config: GridConfig,
        preferBottom: Boolean = false,
        preferredCol: Int? = null
    ): Pair<Int, Int>? {
        val rows = 0..(config.rows - rowSpan)
        val maxColumn = config.columns - colSpan
        val preferredColumnOrder = orderedDestinationColumns(maxColumn, preferredCol)
        for (r in if (preferBottom) rows.reversed() else rows) {
            for (c in preferredColumnOrder) {
                if (canPlaceItem(items, "", page, c, r, config, colSpan, rowSpan)) {
                    return c to r
                }
            }
        }
        return null
    }

    internal fun orderedDestinationColumns(maxColumn: Int, preferredCol: Int?): List<Int> {
        if (maxColumn < 0) return emptyList()
        val columns = (0..maxColumn).toList()
        val preferred = preferredCol?.coerceIn(0, maxColumn) ?: return columns
        return columns.sortedBy { kotlin.math.abs(it - preferred) }
    }

    fun computeTemporaryDisplacement(
        items: List<HomeItem>,
        movingWidgetId: String,
        page: Int,
        targetCol: Int,
        targetRow: Int,
        colSpan: Int,
        rowSpan: Int,
        config: GridConfig
    ): Map<String, Pair<Int, Int>>? {
        if (targetCol < 0 || targetRow < 0 ||
            targetCol + colSpan > config.columns ||
            targetRow + rowSpan > config.rows
        ) return null

        val pageItems = items.filter { it.page == page && it.id != movingWidgetId }

        // Cannot overlap another resizable tile (widget, game, system folder, or hub widget)
        val overlapsWidget = pageItems.any { other ->
            other.isResizableTile &&
                targetCol < other.col + other.colSpan &&
                targetCol + colSpan > other.col &&
                targetRow < other.row + other.rowSpan &&
                targetRow + rowSpan > other.row
        }
        if (overlapsWidget) return null

        val overlapped = pageItems.filter { other ->
            targetCol < other.col + other.colSpan &&
                targetCol + colSpan > other.col &&
                targetRow < other.row + other.rowSpan &&
                targetRow + rowSpan > other.row
        }
        if (overlapped.isEmpty()) return emptyMap()

        // Track occupied cells: widget target rect + non-overlapped items
        val occupied = Array(config.columns) { BooleanArray(config.rows) }
        for (c in targetCol until targetCol + colSpan) {
            for (r in targetRow until targetRow + rowSpan) {
                occupied[c][r] = true
            }
        }
        val overlappedIds = overlapped.map { it.id }.toSet()
        pageItems.filterNot { it.id in overlappedIds }.forEach { other ->
            for (c in other.col until (other.col + other.colSpan).coerceAtMost(config.columns)) {
                for (r in other.row until (other.row + other.rowSpan).coerceAtMost(config.rows)) {
                    occupied[c][r] = true
                }
            }
        }

        val displacements = mutableMapOf<String, Pair<Int, Int>>()
        for (item in overlapped) {
            var bestCell: Pair<Int, Int>? = null
            var bestDist = Int.MAX_VALUE
            for (r in 0 until config.rows) {
                for (c in 0 until config.columns) {
                    if (!occupied[c][r]) {
                        val dist = kotlin.math.abs(c - item.col) + kotlin.math.abs(r - item.row)
                        if (dist < bestDist) {
                            bestDist = dist
                            bestCell = c to r
                        }
                    }
                }
            }
            val chosen = bestCell ?: return null
            occupied[chosen.first][chosen.second] = true
            displacements[item.id] = chosen
        }
        return displacements
    }

    fun placeOrMoveWidgetWithDisplacement(
        context: Context,
        screenKey: String,
        widgetId: String?,
        appWidgetId: Int,
        page: Int,
        col: Int,
        row: Int,
        colSpan: Int,
        rowSpan: Int,
        config: GridConfig
    ): Boolean {
        val current = _itemsByScreen.value[screenKey] ?: emptyList()
        val displacements = computeTemporaryDisplacement(
            items = current,
            movingWidgetId = widgetId ?: "",
            page = page,
            targetCol = col,
            targetRow = row,
            colSpan = colSpan,
            rowSpan = rowSpan,
            config = config
        ) ?: return false

        val updated = current.map { existing ->
            val disp = displacements[existing.id]
            when {
                existing.id == widgetId && existing.isResizableTile -> {
                    existing.withGridPosition(page = page, col = col, row = row, colSpan = colSpan, rowSpan = rowSpan)
                }
                disp != null -> existing.withGridPosition(col = disp.first, row = disp.second)
                else -> existing
            }
        }

        val finalItems = if (widgetId == null) {
            updated + HomeItem.Widget(
                appWidgetId = appWidgetId,
                page = page,
                col = col,
                row = row,
                colSpan = colSpan,
                rowSpan = rowSpan
            )
        } else {
            updated
        }
        saveItems(context, screenKey, finalItems)
        return true
    }

    fun resizeWidget(
        context: Context,
        screenKey: String,
        widgetId: String,
        newColSpan: Int,
        newRowSpan: Int,
        config: GridConfig,
        newCol: Int? = null,
        newRow: Int? = null
    ): Boolean = resizeItem(context, screenKey, widgetId, newColSpan, newRowSpan, config, newCol, newRow)

    fun resizeItem(
        context: Context,
        screenKey: String,
        itemId: String,
        newColSpan: Int,
        newRowSpan: Int,
        config: GridConfig,
        newCol: Int? = null,
        newRow: Int? = null
    ): Boolean {
        val current = _itemsByScreen.value[screenKey] ?: return false
        val item = current.firstOrNull { it.id == itemId } ?: return false
        if (!item.isResizableTile) return false
        val (minC, minR) = item.minResizeSpan()
        val clampedColSpan = newColSpan.coerceIn(minC.coerceAtMost(config.columns), config.columns)
        val clampedRowSpan = newRowSpan.coerceIn(minR.coerceAtMost(config.rows), config.rows)
        val clampedCol = (newCol ?: item.col).coerceIn(0, (config.columns - clampedColSpan).coerceAtLeast(0))
        val clampedRow = (newRow ?: item.row).coerceIn(0, (config.rows - clampedRowSpan).coerceAtLeast(0))

        // Never allow resizing any widget, game, system folder, or hub widget on top of another item
        if (!canPlaceItem(current, itemId, item.page, clampedCol, clampedRow, config, clampedColSpan, clampedRowSpan)) {
            return false
        }

        val updated = current.map { existing ->
            if (existing.id == itemId) {
                existing.withGridPosition(
                    page = item.page,
                    col = clampedCol,
                    row = clampedRow,
                    colSpan = clampedColSpan,
                    rowSpan = clampedRowSpan
                )
            } else existing
        }
        saveItems(context, screenKey, updated)
        return true
    }

    private fun addAutoTile(
        context: Context,
        screenKey: String,
        colSpan: Int,
        rowSpan: Int,
        config: GridConfig,
        builder: (page: Int, col: Int, row: Int, w: Int, h: Int) -> HomeItem
    ): Boolean {
        if (_itemsByScreen.value[screenKey] == null) loadItems(context, screenKey)
        val w = colSpan.coerceIn(1, config.columns)
        val h = rowSpan.coerceIn(1, config.rows)
        val dest = findOrCreateDestinationSlot(
            context = context,
            toScreenKey = screenKey,
            colSpan = w,
            rowSpan = h,
            toConfig = config
        ) ?: return false
        val current = _itemsByScreen.value[screenKey] ?: emptyList()
        saveItems(context, screenKey, current + builder(dest.first, dest.second, dest.third, w, h))
        requestScrollToPage(screenKey, dest.first)
        return true
    }

    fun addGameShortcut(
        context: Context,
        screenKey: String,
        gameId: String,
        systemId: String,
        fallbackTitle: String,
        config: GridConfig
    ): Boolean = addAutoTile(context, screenKey, 1, 1, config) { p, c, r, w, h ->
        HomeItem.GameShortcut(
            gameId = gameId,
            systemId = systemId,
            fallbackTitle = fallbackTitle,
            page = p,
            col = c,
            row = r,
            colSpan = w,
            rowSpan = h
        )
    }

    fun addGameSystemFolder(
        context: Context,
        screenKey: String,
        collectionKey: String,
        fallbackLabel: String,
        config: GridConfig
    ): Boolean = addAutoTile(context, screenKey, 2, 2, config) { p, c, r, w, h ->
        HomeItem.GameSystemFolder(
            collectionKey = collectionKey,
            fallbackLabel = fallbackLabel,
            page = p,
            col = c,
            row = r,
            colSpan = w,
            rowSpan = h
        )
    }

    fun addHubWidget(
        context: Context,
        screenKey: String,
        type: HubWidgetType,
        config: GridConfig
    ): Boolean = addAutoTile(context, screenKey, type.defaultColSpan, type.defaultRowSpan, config) { p, c, r, w, h ->
        HomeItem.HubWidget(
            widgetType = type.name,
            page = p,
            col = c,
            row = r,
            colSpan = w,
            rowSpan = h
        )
    }

    fun canPlaceItem(
        items: List<HomeItem>,
        movingItemId: String,
        page: Int,
        col: Int,
        row: Int,
        config: GridConfig,
        colSpan: Int = 1,
        rowSpan: Int = 1
    ): Boolean {
        if (col < 0 || row < 0 || col + colSpan > config.columns || row + rowSpan > config.rows) {
            return false
        }
        return items.none { other ->
            other.id != movingItemId &&
                other.page == page &&
                col < other.col + other.colSpan &&
                col + colSpan > other.col &&
                row < other.row + other.rowSpan &&
                row + rowSpan > other.row
        }
    }

    fun findMergeTargetAt(
        items: List<HomeItem>,
        movingItemId: String,
        page: Int,
        col: Int,
        row: Int
    ): HomeItem? {
        return items.firstOrNull { other ->
            other.id != movingItemId &&
                other.page == page &&
                other.col == col &&
                other.row == row &&
                (other is HomeItem.Shortcut || (other is HomeItem.Folder && other.smartCategory == null))
        }
    }

    fun addSmartFolder(context: Context, screenKey: String, category: AppCategory, page: Int, col: Int, row: Int, config: GridConfig): Boolean {
        val current = _itemsByScreen.value[screenKey] ?: emptyList()
        if (!canPlaceItem(current, "", page, col, row, config)) return false
        val folder = HomeItem.Folder(title = context.getString(category.labelRes), items = emptyList(), smartCategory = category.name, page = page, col = col, row = row)
        saveItems(context, screenKey, current + folder)
        return true
    }

    fun setSmartFolderOrder(context: Context, screenKey: String, folderId: String, order: List<String>) {
        val current = _itemsByScreen.value[screenKey] ?: return
        saveItems(context, screenKey, current.map { item ->
            if (item is HomeItem.Folder && item.id == folderId && item.smartCategory != null) item.copy(smartOrder = order.distinct()) else item
        })
    }

    fun convertSmartFolder(context: Context, screenKey: String, folderId: String, apps: List<AppInfo>) {
        val current = _itemsByScreen.value[screenKey] ?: return
        val folder = current.filterIsInstance<HomeItem.Folder>().firstOrNull { it.id == folderId } ?: return
        if (folder.smartCategory == null) return
        val category = AppCategory.entries.firstOrNull { it.name == folder.smartCategory }
        val items = (category?.let { SmartFolderContents.resolve(apps, it, folder.smartOrder) } ?: emptyList())
            .map { app -> folder.items.firstOrNull { it.componentKey == app.componentKey } ?: FolderItemRef(app.packageName, app.activityName, app.label) }
        saveItems(context, screenKey, current.map {
            if (it.id == folderId) folder.copy(items = items, smartCategory = null, smartOrder = null) else it
        })
    }

    fun createFolder(
        context: Context,
        screenKey: String,
        targetShortcutId: String,
        draggedShortcutId: String
    ) {
        val current = _itemsByScreen.value[screenKey] ?: return
        val target = current.firstOrNull { it.id == targetShortcutId } as? HomeItem.Shortcut ?: return
        val dragged = current.firstOrNull { it.id == draggedShortcutId } as? HomeItem.Shortcut ?: return

        val folder = HomeItem.Folder(
            title = context.getString(R.string.default_folder_name),
            items = listOf(
                FolderItemRef(target.packageName, target.activityName, target.label, target.customLabel, target.customIconPack, target.customIconDrawable),
                FolderItemRef(dragged.packageName, dragged.activityName, dragged.label, dragged.customLabel, dragged.customIconPack, dragged.customIconDrawable)
            ),
            page = target.page,
            col = target.col,
            row = target.row
        )
        val updated = current
            .filterNot { it.id == targetShortcutId || it.id == draggedShortcutId } + folder
        saveItems(context, screenKey, updated)
    }

    fun addToFolder(
        context: Context,
        screenKey: String,
        folderId: String,
        draggedShortcutId: String,
        insertAt: Int? = null
    ) {
        val current = _itemsByScreen.value[screenKey] ?: return
        val dragged = current.firstOrNull { it.id == draggedShortcutId } as? HomeItem.Shortcut ?: return
        val destination = current.firstOrNull { it.id == folderId } as? HomeItem.Folder ?: return
        if (destination.smartCategory != null) return
        val draggedRef = FolderItemRef(dragged.packageName, dragged.activityName, dragged.label, dragged.customLabel, dragged.customIconPack, dragged.customIconDrawable)

        val updated = current
            .filterNot { it.id == draggedShortcutId }
            .map { item ->
                if (item.id == folderId && item is HomeItem.Folder) {
                    item.copy(items = item.items.toMutableList().apply { add((insertAt ?: size).coerceIn(0, size), draggedRef) })
                } else {
                    item
                }
            }
        saveItems(context, screenKey, updated)
    }

    fun extractFromFolder(
        context: Context,
        screenKey: String,
        folderId: String,
        itemIndex: Int,
        newPage: Int,
        newCol: Int,
        newRow: Int,
        config: GridConfig
    ) {
        val current = _itemsByScreen.value[screenKey] ?: return
        val folder = current.firstOrNull { it.id == folderId } as? HomeItem.Folder ?: return
        if (itemIndex !in folder.items.indices) return

        val extracted = folder.items[itemIndex]
        val remaining = folder.items.toMutableList().apply { removeAt(itemIndex) }

        // If target cell is occupied by the folder itself, only allow if folder stays or dissolves?
        // Actually don't drop onto the folder's own cell unless it's dissolving, so check canPlaceItem
        if (!canPlaceItem(current, "", newPage, newCol, newRow, config, 1, 1)) return

        val newShortcut = HomeItem.Shortcut(
            packageName = extracted.packageName,
            activityName = extracted.activityName,
            label = extracted.label,
            customLabel = extracted.customLabel, customIconPack = extracted.customIconPack, customIconDrawable = extracted.customIconDrawable,
            page = newPage,
            col = newCol,
            row = newRow
        )

        val updated = current.mapNotNull { item ->
            if (item.id != folderId) {
                item
            } else {
                when (remaining.size) {
                    0 -> null
                    1 -> {
                        val sole = remaining.first()
                        HomeItem.Shortcut(
                            packageName = sole.packageName,
                            activityName = sole.activityName,
                            label = sole.label,
                            customLabel = sole.customLabel, customIconPack = sole.customIconPack, customIconDrawable = sole.customIconDrawable,
                            page = folder.page,
                            col = folder.col,
                            row = folder.row
                        )
                    }
                    else -> folder.copy(items = remaining)
                }
            }
        } + newShortcut

        saveItems(context, screenKey, updated)
    }

    fun updateFolderShortcut(context: Context, screenKey: String, folderId: String, ref: FolderItemRef) {
        val current = _itemsByScreen.value[screenKey] ?: return
        saveItems(context, screenKey, current.map { item ->
            if (item is HomeItem.Folder && item.id == folderId) item.copy(items = if (item.items.any { it.componentKey == ref.componentKey }) item.items.map { if (it.componentKey == ref.componentKey) ref else it } else item.items + ref) else item
        })
    }

    fun removeFolderShortcut(context: Context, screenKey: String, folderId: String, componentKey: String) {
        val current = _itemsByScreen.value[screenKey] ?: return
        val updated = current.mapNotNull { item ->
            if (item !is HomeItem.Folder || item.id != folderId || item.smartCategory != null) item else {
                val left = item.items.filterNot { it.componentKey == componentKey }
                when (left.size) {
                    0 -> null
                    1 -> left.first().let { ref -> HomeItem.Shortcut(packageName = ref.packageName, activityName = ref.activityName, label = ref.label, page = item.page, col = item.col, row = item.row, customLabel = ref.customLabel, customIconPack = ref.customIconPack, customIconDrawable = ref.customIconDrawable) }
                    else -> item.copy(items = left)
                }
            }
        }
        saveItems(context, screenKey, updated)
    }

    fun renameFolder(context: Context, screenKey: String, folderId: String, newTitle: String) {
        val current = _itemsByScreen.value[screenKey] ?: return
        val updated = current.map { item ->
            if (item.id == folderId && item is HomeItem.Folder) {
                item.copy(title = newTitle.ifBlank { context.getString(R.string.default_folder_name) })
            } else {
                item
            }
        }
        saveItems(context, screenKey, updated)
    }

    fun reorderFolderItem(context: Context, screenKey: String, folderId: String, fromIndex: Int, toIndex: Int) {
        val current = _itemsByScreen.value[screenKey] ?: return
        val updated = current.map { item ->
            if (item.id != folderId || item !is HomeItem.Folder ||
                fromIndex !in item.items.indices || toIndex !in item.items.indices || fromIndex == toIndex
            ) {
                item
            } else {
                val refs = item.items.toMutableList()
                val moved = refs.removeAt(fromIndex)
                refs.add(toIndex, moved)
                item.copy(items = refs)
            }
        }
        saveItems(context, screenKey, updated)
    }

    fun displacedWidgetForItem(items: List<HomeItem>, itemId: String, page: Int, col: Int, row: Int, config: GridConfig): Pair<String, Pair<Int, Int>>? {
        val widget = items.filterIsInstance<HomeItem.Widget>().firstOrNull {
            it.page == page && col in it.col until it.col + it.colSpan && row in it.row until it.row + it.rowSpan
        } ?: return null
        val otherItems = items.filterNot { it.id == itemId || it.id == widget.id }
        var destination: Pair<Int, Int>? = null
        var bestDistance = Int.MAX_VALUE
        for (r in 0..(config.rows - widget.rowSpan)) for (c in 0..(config.columns - widget.colSpan)) {
            if (col in c until c + widget.colSpan && row in r until r + widget.rowSpan) continue
            val distance = kotlin.math.abs(c - widget.col) + kotlin.math.abs(r - widget.row)
            if (distance < bestDistance && canPlaceItem(otherItems, widget.id, page, c, r, config, widget.colSpan, widget.rowSpan)) {
                destination = c to r
                bestDistance = distance
            }
        }
        destination ?: return null
        return widget.id to destination
    }

    /**
     * Finds space on the same page for the item occupying a 1x1 drop target.
     * When a 1x1 target has no free adjacent cell, pushes a contiguous 1x1 chain
     * by one cell as a block (e.g. a smart folder with a folder directly above it).
     */
    fun displacedItemsForItem(
        items: List<HomeItem>,
        itemId: String,
        page: Int,
        col: Int,
        row: Int,
        config: GridConfig
    ): Map<String, Pair<Int, Int>>? {
        val moving = items.firstOrNull { it.id == itemId } ?: return null
        if (moving.page != page || moving.colSpan != 1 || moving.rowSpan != 1) return null
        val target = items.firstOrNull {
            it.id != itemId && it.page == page &&
                col in it.col until it.col + it.colSpan &&
                row in it.row until it.row + it.rowSpan
        } ?: return null
        if (moving is HomeItem.Shortcut &&
            (target is HomeItem.Shortcut || (target is HomeItem.Folder && target.smartCategory == null))
        ) return null
        val others = items.filterNot { it.id == moving.id || it.id == target.id }
        var best: Pair<Int, Int>? = null
        var bestDistance = Int.MAX_VALUE
        for (r in 0..(config.rows - target.rowSpan)) for (c in 0..(config.columns - target.colSpan)) {
            if (col in c until c + target.colSpan && row in r until r + target.rowSpan) continue
            val distance = kotlin.math.abs(c - target.col) + kotlin.math.abs(r - target.row)
            if (distance < bestDistance && canPlaceItem(others, target.id, page, c, r, config, target.colSpan, target.rowSpan)) {
                best = c to r
                bestDistance = distance
            }
        }
        if (bestDistance > 1 && target.colSpan == 1 && target.rowSpan == 1) {
            val blockChain = findContiguousBlockPush(items, moving.id, target, page, config)
            if (blockChain != null) return blockChain
        }
        return best?.let { mapOf(target.id to it) }
    }

    private fun findContiguousBlockPush(
        items: List<HomeItem>,
        movingId: String,
        target: HomeItem,
        page: Int,
        config: GridConfig
    ): Map<String, Pair<Int, Int>>? {
        val directions = listOf(0 to -1, 0 to 1, -1 to 0, 1 to 0)
        val pageOthers = items.filter { it.page == page && it.id != movingId }
        var bestChain: Map<String, Pair<Int, Int>>? = null
        for ((dc, dr) in directions) {
            val chain = mutableListOf<HomeItem>()
            var curC = target.col
            var curR = target.row
            var valid = true
            while (true) {
                if (curC !in 0 until config.columns || curR !in 0 until config.rows) {
                    valid = false
                    break
                }
                val occupant = pageOthers.firstOrNull {
                    curC in it.col until it.col + it.colSpan &&
                        curR in it.row until it.row + it.rowSpan
                }
                if (occupant == null) break
                if (occupant.colSpan != 1 || occupant.rowSpan != 1) {
                    valid = false
                    break
                }
                chain += occupant
                curC += dc
                curR += dr
            }
            if (valid && chain.size >= 2 && (bestChain == null || chain.size < bestChain.size)) {
                bestChain = chain.associate { item -> item.id to ((item.col + dc) to (item.row + dr)) }
            }
        }
        return bestChain
    }

    fun displacedItemForItem(items: List<HomeItem>, itemId: String, page: Int, col: Int, row: Int, config: GridConfig): Pair<String, Pair<Int, Int>>? =
        displacedItemsForItem(items, itemId, page, col, row, config)?.entries?.firstOrNull()?.toPair()

    fun moveItemsTogether(
        context: Context,
        screenKey: String,
        itemIds: Set<String>,
        targetPage: Int,
        deltaCol: Int,
        deltaRow: Int,
        config: GridConfig
    ): Boolean {
        val current = _itemsByScreen.value[screenKey] ?: return false
        val updated = planGroupMove(current, itemIds, targetPage, deltaCol, deltaRow, config) ?: return false
        saveItems(context, screenKey, updated)
        return true
    }

    /** Builds a complete placement before publishing any changes to the grid. */
    internal fun planGroupMove(
        current: List<HomeItem>,
        itemIds: Set<String>,
        targetPage: Int,
        deltaCol: Int,
        deltaRow: Int,
        config: GridConfig
    ): List<HomeItem>? {
        val moving = current.filter { it.id in itemIds }
        if (moving.isEmpty() || moving.size != itemIds.size || targetPage !in 0 until MAX_PAGES ||
            moving.map { it.page }.distinct().size != 1) return null
        val moved = moving.map { item ->
            item.withGridPosition(page = targetPage, col = item.col + deltaCol, row = item.row + deltaRow)
        }
        if (moved.any { !canPlaceItem(moved, it.id, targetPage, it.col, it.row, config, it.colSpan, it.rowSpan) }) return null
        val stationary = current.filterNot { it.id in itemIds }
        val collided = stationary.filter { other -> other.page == targetPage && moved.any { item ->
            item.col < other.col + other.colSpan && item.col + item.colSpan > other.col &&
                item.row < other.row + other.rowSpan && item.row + item.rowSpan > other.row
        } }
        val placed = (stationary - collided.toSet() + moved).toMutableList()
        for (item in collided.sortedByDescending { it.colSpan * it.rowSpan }) {
            val candidates = (0 until config.rows).flatMap { row -> (0 until config.columns).map { col -> col to row } }
                .sortedBy { kotlin.math.abs(it.first - item.col) + kotlin.math.abs(it.second - item.row) }
            val cell = candidates.firstOrNull { (col, row) -> canPlaceItem(placed, item.id, targetPage, col, row, config, item.colSpan, item.rowSpan) } ?: return null
            placed += item.withGridPosition(col = cell.first, row = cell.second)
        }
        val byId = placed.associateBy { it.id }
        return current.map { byId.getValue(it.id) }
    }

    fun moveItem(
        context: Context,
        screenKey: String,
        itemId: String,
        newPage: Int,
        newCol: Int,
        newRow: Int,
        config: GridConfig
    ) {
        val current = _itemsByScreen.value[screenKey] ?: return
        val item = current.firstOrNull { it.id == itemId } ?: return
        val displacements = displacedItemsForItem(current, itemId, newPage, newCol, newRow, config)
        if (displacements == null && !canPlaceItem(current, itemId, newPage, newCol, newRow, config, item.colSpan, item.rowSpan)) {
            return
        }

        val updated = current.map { existing ->
            val disp = displacements?.get(existing.id)
            if (disp != null) {
                val (col, row) = disp
                existing.withGridPosition(col = col, row = row)
            } else if (existing.id != itemId) {
                existing
            } else {
                existing.withGridPosition(page = newPage, col = newCol, row = newRow)
            }
        }
        saveItems(context, screenKey, updated)
    }

    fun addAppPairAt(
        context: Context,
        screenKey: String,
        topApp: AppInfo,
        bottomApp: AppInfo,
        label: String,
        page: Int,
        col: Int,
        row: Int,
        config: GridConfig
    ): Boolean {
        val current = _itemsByScreen.value[screenKey] ?: emptyList()
        if (!canPlaceItem(current, "", page, col, row, config, 1, 1)) return false
        val pair = HomeItem.AppPair(
            topPackageName = topApp.packageName,
            topActivityName = topApp.activityName,
            bottomPackageName = bottomApp.packageName,
            bottomActivityName = bottomApp.activityName,
            label = label.ifBlank { "${topApp.label} + ${bottomApp.label}" },
            page = page,
            col = col,
            row = row
        )
        saveItems(context, screenKey, current + pair)
        return true
    }

    fun updateAppPair(context: Context, screenKey: String, pairId: String, topApp: AppInfo, bottomApp: AppInfo, label: String) {
        val current = _itemsByScreen.value[screenKey] ?: return
        val updated = current.map { item ->
            if (item is HomeItem.AppPair && item.id == pairId) item.copy(
                topPackageName = topApp.packageName, topActivityName = topApp.activityName,
                bottomPackageName = bottomApp.packageName, bottomActivityName = bottomApp.activityName,
                label = label.ifBlank { "${topApp.label} + ${bottomApp.label}" }
            ) else item
        }
        saveItems(context, screenKey, updated)
    }

    private fun relativeDestinationColumn(sourceScreen: String, sourceCol: Int, sourceSpan: Int, destinationColumns: Int, destinationSpan: Int): Int {
        val sourceColumns = LauncherSettings.prefs.value.forScreen(sourceScreen == "secondary").gridColumns.coerceAtLeast(1)
        val relativeCenter = (sourceCol + sourceSpan / 2f) / sourceColumns
        return kotlin.math.round(relativeCenter * destinationColumns - destinationSpan / 2f).toInt()
            .coerceIn(0, (destinationColumns - destinationSpan).coerceAtLeast(0))
    }

    private fun findOrCreateDestinationSlot(
        context: Context,
        toScreenKey: String,
        colSpan: Int,
        rowSpan: Int,
        toConfig: GridConfig,
        preferBottom: Boolean = false,
        preferredCol: Int? = null
    ): Triple<Int, Int, Int>? {
        if (_itemsByScreen.value[toScreenKey] == null) {
            loadItems(context, toScreenKey)
        }
        val targetItems = _itemsByScreen.value[toScreenKey] ?: emptyList()
        val targetPageCount = (_pageCountByScreen.value[toScreenKey] ?: 1).coerceAtLeast(1)
        val targetCurrentPage = (_currentPageByScreen.value[toScreenKey] ?: 0)
            .coerceIn(0, (targetPageCount - 1).coerceAtLeast(0))

        val pagesToCheck = (listOf(targetCurrentPage) + (0 until targetPageCount)).distinct()
        for (p in pagesToCheck) {
            val rect = findFreeRect(targetItems, p, colSpan, rowSpan, toConfig, preferBottom, preferredCol)
            if (rect != null) {
                return Triple(p, rect.first, rect.second)
            }
        }

        if (targetPageCount < MAX_PAGES) {
            val newCount = addPage(context, toScreenKey)
            val newPage = (newCount - 1).coerceAtLeast(0)
            val col = preferredCol?.coerceIn(0, (toConfig.columns - colSpan).coerceAtLeast(0)) ?: 0
            val row = if (preferBottom) (toConfig.rows - rowSpan).coerceAtLeast(0) else 0
            return Triple(newPage, col, row)
        }
        return null
    }

    /**
     * Moves [itemId] from [fromScreenKey] to [toScreenKey], creating a new page if needed up to [MAX_PAGES].
     * Requests the opposite screen to scroll to the destination page if it differs from its currently visible page.
     * Returns `true` if moved, or `false` if all [MAX_PAGES] on [toScreenKey] are full.
     */
    fun moveItemToOppositeScreen(
        context: Context,
        fromScreenKey: String,
        toScreenKey: String,
        itemId: String,
        toConfig: GridConfig
    ): Boolean {
        if (fromScreenKey == toScreenKey) return false
        if (_itemsByScreen.value[fromScreenKey] == null) {
            loadItems(context, fromScreenKey)
        }
        val fromItems = _itemsByScreen.value[fromScreenKey] ?: return false
        val item = fromItems.firstOrNull { it.id == itemId } ?: return false

        val reqColSpan = item.colSpan.coerceIn(1, toConfig.columns)
        val reqRowSpan = item.rowSpan.coerceIn(1, toConfig.rows)

        val targetVisibleBefore = (_currentPageByScreen.value[toScreenKey] ?: 0)
            .coerceAtLeast(0)
        val dest = findOrCreateDestinationSlot(
            context = context,
            toScreenKey = toScreenKey,
            colSpan = reqColSpan,
            rowSpan = reqRowSpan,
            toConfig = toConfig,
            preferBottom = fromScreenKey == "secondary" && toScreenKey == "primary",
            preferredCol = relativeDestinationColumn(fromScreenKey, item.col, item.colSpan, toConfig.columns, reqColSpan)
        ) ?: return false

        val (destPage, destCol, destRow) = dest
        val movedItem: HomeItem = item.withGridPosition(
            page = destPage,
            col = destCol,
            row = destRow,
            colSpan = reqColSpan,
            rowSpan = reqRowSpan
        )

        val targetItems = _itemsByScreen.value[toScreenKey] ?: emptyList()
        _screenTransferEvent.value = ScreenTransferEvent(movedItem.id, toScreenKey, destPage, destCol, destRow, android.os.SystemClock.uptimeMillis())
        saveItems(context, fromScreenKey, fromItems.filterNot { it.id == itemId })
        saveItems(context, toScreenKey, targetItems + movedItem)

        if (destPage != targetVisibleBefore) {
            requestScrollToPage(toScreenKey, destPage)
        }
        return true
    }

    fun moveGroupToOppositeScreen(
        context: Context,
        fromScreenKey: String,
        toScreenKey: String,
        itemIds: Set<String>,
        toConfig: GridConfig
    ): Boolean {
        if (fromScreenKey == toScreenKey || itemIds.isEmpty()) return false
        if (_itemsByScreen.value[toScreenKey] == null) loadItems(context, toScreenKey)
        val source = _itemsByScreen.value[fromScreenKey] ?: return false
        val moving = source.filter { it.id in itemIds }
        if (moving.size != itemIds.size || moving.map { it.page }.distinct().size != 1) return false
        val left = moving.minOf { it.col }
        val top = moving.minOf { it.row }
        val width = moving.maxOf { it.col + it.colSpan } - left
        val height = moving.maxOf { it.row + it.rowSpan } - top
        if (width > toConfig.columns || height > toConfig.rows) return false
        val destination = findOrCreateDestinationSlot(context, toScreenKey, width, height, toConfig,
            preferBottom = toScreenKey == "primary", preferredCol = relativeDestinationColumn(fromScreenKey, left, width, toConfig.columns, width)) ?: return false
        val moved = planGroupMove(moving, itemIds, destination.first,
            destination.second - left, destination.third - top, toConfig) ?: return false
        val target = _itemsByScreen.value[toScreenKey].orEmpty()
        val sourceAfter = source.filterNot { it.id in itemIds }
        val targetAfter = target + moved
        // Publish both screens together so neither observes a partial transfer.
        _itemsByScreen.value = _itemsByScreen.value + mapOf(fromScreenKey to sourceAfter, toScreenKey to targetAfter)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putString("$KEY_ITEMS_PREFIX$fromScreenKey", encodeItems(sourceAfter))
            .putString("$KEY_ITEMS_PREFIX$toScreenKey", encodeItems(targetAfter)).apply()
        requestScrollToPage(toScreenKey, destination.first)
        return true
    }

    fun moveExtractedFolderItemToOppositeScreen(
        context: Context,
        fromScreenKey: String,
        folderId: String,
        itemIndex: Int,
        toScreenKey: String,
        toConfig: GridConfig
    ): Boolean {
        if (fromScreenKey == toScreenKey) return false
        if (_itemsByScreen.value[fromScreenKey] == null) {
            loadItems(context, fromScreenKey)
        }
        val fromItems = _itemsByScreen.value[fromScreenKey] ?: return false
        val folder = fromItems.firstOrNull { it.id == folderId } as? HomeItem.Folder ?: return false
        if (itemIndex !in folder.items.indices) return false

        val targetVisibleBefore = (_currentPageByScreen.value[toScreenKey] ?: 0).coerceAtLeast(0)
        val dest = findOrCreateDestinationSlot(
            context = context,
            toScreenKey = toScreenKey,
            colSpan = 1,
            rowSpan = 1,
            toConfig = toConfig,
            preferBottom = fromScreenKey == "secondary" && toScreenKey == "primary",
            preferredCol = relativeDestinationColumn(fromScreenKey, folder.col, 1, toConfig.columns, 1)
        ) ?: return false

        val (destPage, destCol, destRow) = dest
        val extracted = folder.items[itemIndex]
        val remaining = folder.items.toMutableList().apply { removeAt(itemIndex) }

        val updatedFrom = fromItems.mapNotNull { item ->
            if (item.id != folderId) {
                item
            } else {
                when (remaining.size) {
                    0 -> null
                    1 -> {
                        val sole = remaining.first()
                        HomeItem.Shortcut(
                            packageName = sole.packageName,
                            activityName = sole.activityName,
                            label = sole.label,
                            customLabel = sole.customLabel, customIconPack = sole.customIconPack, customIconDrawable = sole.customIconDrawable,
                            page = folder.page,
                            col = folder.col,
                            row = folder.row
                        )
                    }
                    else -> folder.copy(items = remaining)
                }
            }
        }

        val newShortcut = HomeItem.Shortcut(
            packageName = extracted.packageName,
            activityName = extracted.activityName,
            label = extracted.label,
            customLabel = extracted.customLabel,
            customIconPack = extracted.customIconPack,
            customIconDrawable = extracted.customIconDrawable,
            page = destPage,
            col = destCol,
            row = destRow
        )

        val targetItems = _itemsByScreen.value[toScreenKey] ?: emptyList()
        _screenTransferEvent.value = ScreenTransferEvent(newShortcut.id, toScreenKey, destPage, destCol, destRow, android.os.SystemClock.uptimeMillis())
        saveItems(context, fromScreenKey, updatedFrom)
        saveItems(context, toScreenKey, targetItems + newShortcut)

        if (destPage != targetVisibleBefore) {
            requestScrollToPage(toScreenKey, destPage)
        }
        return true
    }

    fun removeItem(context: Context, screenKey: String, itemId: String) {
        val current = _itemsByScreen.value[screenKey] ?: return
        saveItems(context, screenKey, current.filterNot { it.id == itemId })
    }

    private fun pruneScreenItemsByPredicate(
        context: Context,
        screenKey: String,
        keepPackage: (String) -> Boolean
    ) {
        loadItems(context, screenKey)
        val current = _itemsByScreen.value[screenKey] ?: emptyList()
        val cleaned = current.mapNotNull { item ->
            when (item) {
                is HomeItem.Shortcut -> if (keepPackage(item.packageName)) item else null
                // Keep pairs when a package disappears so the user can repair them.
                is HomeItem.AppPair -> item
                is HomeItem.Folder -> {
                    if (item.smartCategory != null) return@mapNotNull item
                    val remaining = item.items.filter { keepPackage(it.packageName) }
                    if (remaining.isEmpty() && item.items.isNotEmpty()) null else item.copy(items = remaining)
                }
                is HomeItem.Widget,
                is HomeItem.GameShortcut,
                is HomeItem.GameSystemFolder,
                is HomeItem.HubWidget -> item
            }
        }
        if (cleaned != current) {
            saveItems(context, screenKey, cleaned)
        }

        val currentDock = _dockByScreen.value[screenKey] ?: emptyMap()
        val cleanedDock = currentDock.filterValues { DockSpecialRef.isSpecial(it) || keepPackage(it.packageName) }
        if (cleanedDock.size != currentDock.size) {
            saveDock(context, screenKey, cleanedDock)
        }
    }

    fun removeItemsForPackage(context: Context, packageName: String) {
        if (packageName.isBlank()) return
        listOf("primary", "secondary").forEach { screenKey ->
            pruneScreenItemsByPredicate(context, screenKey) { it != packageName }
        }
    }

    /** Removes grid shortcuts, folders, app pairs, and dock items whose target packages are no longer installed. */
    fun pruneUninstalledPackages(context: Context) {
        val pm = context.packageManager
        val installedCache = HashMap<String, Boolean>()
        val isInstalled: (String) -> Boolean = { pkg ->
            installedCache.getOrPut(pkg) {
                try {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        pm.getPackageInfo(pkg, PackageManager.PackageInfoFlags.of(0))
                    } else {
                        @Suppress("DEPRECATION")
                        pm.getPackageInfo(pkg, 0)
                    }
                    true
                } catch (_: PackageManager.NameNotFoundException) {
                    false
                }
            }
        }
        listOf("primary", "secondary").forEach { screenKey ->
            pruneScreenItemsByPredicate(context, screenKey, isInstalled)
        }
    }

    fun pruneInvalidWidgets(
        context: Context,
        screenKey: String,
        isValidWidgetId: (Int) -> Boolean,
        onPruned: (Int) -> Unit = {}
    ) {
        val current = _itemsByScreen.value[screenKey] ?: return
        val invalidWidgets = current.filterIsInstance<HomeItem.Widget>()
            .filter { !isValidWidgetId(it.appWidgetId) }
        if (invalidWidgets.isEmpty()) return
        val invalidIds = invalidWidgets.map { it.id }.toSet()
        saveItems(context, screenKey, current.filterNot { it.id in invalidIds })
        invalidWidgets.forEach { onPruned(it.appWidgetId) }
    }

    private fun findFirstFreeCell(
        items: List<HomeItem>,
        page: Int,
        config: GridConfig
    ): Pair<Int, Int>? {
        for (r in config.rows - 1 downTo 0) {
            for (c in config.columns - 1 downTo 0) {
                if (!isCellOccupied(items, page, c, r)) {
                    return c to r
                }
            }
        }
        return null
    }

    fun isCellOccupied(items: List<HomeItem>, page: Int, col: Int, row: Int): Boolean {
        return items.any { item ->
            item.page == page &&
                col in item.col until (item.col + item.colSpan) &&
                row in item.row until (item.row + item.rowSpan)
        }
    }

    private fun saveItems(context: Context, screenKey: String, items: List<HomeItem>) {
        _itemsByScreen.value = _itemsByScreen.value + (screenKey to items)
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString("$KEY_ITEMS_PREFIX$screenKey", encodeItems(items)).apply()
    }

    private fun encodeItems(items: List<HomeItem>): String {
        val arr = JSONArray()
        items.forEach { item ->
            val obj = JSONObject().apply {
                put("id", item.id)
                put("page", item.page)
                put("col", item.col)
                put("row", item.row)
                when (item) {
                    is HomeItem.Shortcut -> {
                        put("type", "shortcut")
                        put("packageName", item.packageName)
                        put("activityName", item.activityName)
                        put("label", item.label)
                        if (!item.pinnedShortcutId.isNullOrBlank()) {
                            put("pinnedShortcutId", item.pinnedShortcutId)
                        }
                        if (!item.customLabel.isNullOrBlank()) {
                            put("customLabel", item.customLabel)
                        }
                        if (!item.customIconPack.isNullOrBlank()) {
                            put("customIconPack", item.customIconPack)
                        }
                        if (!item.customIconDrawable.isNullOrBlank()) {
                            put("customIconDrawable", item.customIconDrawable)
                        }
                    }
                    is HomeItem.Folder -> {
                        put("type", "folder")
                        put("title", item.title)
                        item.smartCategory?.let { put("smartCategory", it) }
                        item.smartOrder?.let { order -> put("smartOrder", JSONArray().apply { order.forEach { put(it) } }) }
                        val folderArr = JSONArray()
                        item.items.forEach { ref ->
                            folderArr.put(
                                JSONObject().apply {
                                    put("packageName", ref.packageName)
                                    put("activityName", ref.activityName)
                                    put("label", ref.label)
                                    ref.customLabel?.let { put("customLabel", it) }
                                    ref.customIconPack?.let { put("customIconPack", it) }
                                    ref.customIconDrawable?.let { put("customIconDrawable", it) }
                                }
                            )
                        }
                        put("items", folderArr)
                    }
                    is HomeItem.Widget -> {
                        put("type", "widget")
                        put("appWidgetId", item.appWidgetId)
                        put("colSpan", item.colSpan)
                        put("rowSpan", item.rowSpan)
                    }
                    is HomeItem.AppPair -> {
                        put("type", "app_pair")
                        put("topPackageName", item.topPackageName)
                        put("topActivityName", item.topActivityName)
                        put("bottomPackageName", item.bottomPackageName)
                        put("bottomActivityName", item.bottomActivityName)
                        put("label", item.label)
                    }
                    is HomeItem.GameShortcut -> {
                        put("type", "game_shortcut")
                        put("gameId", item.gameId)
                        put("systemId", item.systemId)
                        put("fallbackTitle", item.fallbackTitle)
                        put("colSpan", item.colSpan)
                        put("rowSpan", item.rowSpan)
                    }
                    is HomeItem.GameSystemFolder -> {
                        put("type", "game_system_folder")
                        put("collectionKey", item.collectionKey)
                        put("fallbackLabel", item.fallbackLabel)
                        put("colSpan", item.colSpan)
                        put("rowSpan", item.rowSpan)
                    }
                    is HomeItem.HubWidget -> {
                        put("type", "hub_widget")
                        put("widgetType", item.widgetType)
                        put("colSpan", item.colSpan)
                        put("rowSpan", item.rowSpan)
                    }
                }
            }
            arr.put(obj)
        }
        return arr.toString()
    }

    private fun decodeItems(raw: String): List<HomeItem> {
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val page = obj.optInt("page", 0)
                    when (obj.optString("type")) {
                        "shortcut" -> add(
                            HomeItem.Shortcut(
                                id = obj.getString("id"),
                                packageName = obj.getString("packageName"),
                                activityName = obj.getString("activityName"),
                                label = obj.getString("label"),
                                page = page,
                                col = obj.getInt("col"),
                                row = obj.getInt("row"),
                                pinnedShortcutId = obj.optString("pinnedShortcutId", "").takeIf { it.isNotBlank() },
                                customLabel = obj.optString("customLabel", "").takeIf { it.isNotBlank() },
                                customIconPack = obj.optString("customIconPack", "").takeIf { it.isNotBlank() },
                                customIconDrawable = obj.optString("customIconDrawable", "").takeIf { it.isNotBlank() }
                            )
                        )
                        "folder" -> {
                            val folderArr = obj.optJSONArray("items") ?: JSONArray()
                            val refs = buildList {
                                for (j in 0 until folderArr.length()) {
                                    val r = folderArr.getJSONObject(j)
                                    add(
                                        FolderItemRef(
                                            packageName = r.getString("packageName"),
                                            activityName = r.getString("activityName"),
                                            label = r.getString("label"),
                                            customLabel = r.optString("customLabel", "").takeIf { it.isNotBlank() },
                                            customIconPack = r.optString("customIconPack", "").takeIf { it.isNotBlank() },
                                            customIconDrawable = r.optString("customIconDrawable", "").takeIf { it.isNotBlank() }
                                        )
                                    )
                                }
                            }
                            val smartCategory = obj.optString("smartCategory", "").takeIf { it.isNotBlank() }
                            val smartOrder = obj.optJSONArray("smartOrder")?.let { order ->
                                buildList { for (index in 0 until order.length()) order.optString(index).takeIf { it.isNotBlank() }?.let { add(it) } }
                            }
                            run {
                                add(
                                    HomeItem.Folder(
                                        id = obj.getString("id"),
                                        title = obj.optString("title", "Folder"),
                                        items = refs,
                                        smartCategory = smartCategory,
                                        smartOrder = smartOrder,
                                        page = page,
                                        col = obj.getInt("col"),
                                        row = obj.getInt("row")
                                    )
                                )
                            }
                        }
                        "widget" -> add(
                            HomeItem.Widget(
                                id = obj.getString("id"),
                                appWidgetId = obj.getInt("appWidgetId"),
                                page = page,
                                col = obj.getInt("col"),
                                row = obj.getInt("row"),
                                colSpan = obj.optInt("colSpan", 2),
                                rowSpan = obj.optInt("rowSpan", 2)
                            )
                        )
                        "app_pair" -> add(
                            HomeItem.AppPair(
                                id = obj.getString("id"),
                                topPackageName = obj.getString("topPackageName"),
                                topActivityName = obj.getString("topActivityName"),
                                bottomPackageName = obj.getString("bottomPackageName"),
                                bottomActivityName = obj.getString("bottomActivityName"),
                                label = obj.getString("label"),
                                page = page,
                                col = obj.getInt("col"),
                                row = obj.getInt("row")
                            )
                        )
                        "game_shortcut" -> {
                            val gameId = obj.optString("gameId")
                            val systemId = obj.optString("systemId")
                            if (gameId.isNotBlank() && systemId.isNotBlank()) {
                                add(
                                    HomeItem.GameShortcut(
                                        id = obj.getString("id"),
                                        gameId = gameId,
                                        systemId = systemId,
                                        fallbackTitle = obj.optString("fallbackTitle", gameId),
                                        page = page,
                                        col = obj.getInt("col"),
                                        row = obj.getInt("row"),
                                        colSpan = obj.optInt("colSpan", 1).coerceAtLeast(1),
                                        rowSpan = obj.optInt("rowSpan", 1).coerceAtLeast(1)
                                    )
                                )
                            }
                        }
                        "game_system_folder" -> {
                            val collectionKey = obj.optString("collectionKey")
                            if (collectionKey.isNotBlank()) {
                                add(
                                    HomeItem.GameSystemFolder(
                                        id = obj.getString("id"),
                                        collectionKey = collectionKey,
                                        fallbackLabel = obj.optString("fallbackLabel", collectionKey),
                                        page = page,
                                        col = obj.getInt("col"),
                                        row = obj.getInt("row"),
                                        colSpan = obj.optInt("colSpan", 2).coerceAtLeast(1),
                                        rowSpan = obj.optInt("rowSpan", 2).coerceAtLeast(1)
                                    )
                                )
                            }
                        }
                        "hub_widget" -> {
                            val widgetType = obj.optString("widgetType")
                            if (HubWidgetType.fromName(widgetType) != null) {
                                add(
                                    HomeItem.HubWidget(
                                        id = obj.getString("id"),
                                        widgetType = widgetType,
                                        page = page,
                                        col = obj.getInt("col"),
                                        row = obj.getInt("row"),
                                        colSpan = obj.optInt("colSpan", 4).coerceAtLeast(1),
                                        rowSpan = obj.optInt("rowSpan", 2).coerceAtLeast(1)
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }.getOrDefault(emptyList())
    }
}
