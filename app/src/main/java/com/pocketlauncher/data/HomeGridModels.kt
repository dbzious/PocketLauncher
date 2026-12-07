package com.pocketlauncher.data

import android.content.Context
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
    val label: String
) {
    val componentKey: String get() = "$packageName/$activityName"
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
}

object HomeGridRepository {
    const val MAX_PAGES = 10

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
                            label = obj.getString("label")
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

    fun removePage(
        context: Context,
        screenKey: String,
        pageIndex: Int,
        onDeleteWidgetId: (Int) -> Unit
    ): Int {
        val pageCount = _pageCountByScreen.value[screenKey] ?: 1
        if (pageCount <= 1 || pageIndex !in 0 until pageCount) return pageCount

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
                    when (item) {
                        is HomeItem.Shortcut -> item.copy(page = item.page - 1)
                        is HomeItem.Folder -> item.copy(page = item.page - 1)
                        is HomeItem.Widget -> item.copy(page = item.page - 1)
                    }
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
                (newCount - 1) to (0 to 0)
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
                        mergeTarget.label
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
        if (selected.size < 2 || selected.any { it is HomeItem.Widget }) return false

        val anchor = selected.first()
        val refs = selected.flatMap { item ->
            when (item) {
                is HomeItem.Shortcut -> listOf(FolderItemRef(item.packageName, item.activityName, item.label))
                is HomeItem.Folder -> item.items
                is HomeItem.Widget -> emptyList()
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
                    kept += when (item) {
                        is HomeItem.Shortcut -> item.copy(page = p, col = rect.first, row = rect.second)
                        is HomeItem.Folder -> item.copy(page = p, col = rect.first, row = rect.second)
                        is HomeItem.Widget -> item.copy(page = p, col = rect.first, row = rect.second)
                    }
                    placed = true
                    break
                }
            }

            if (!placed && pageCount < MAX_PAGES) {
                pageCount = addPage(context, screenKey)
                val newPage = pageCount - 1
                kept += when (item) {
                    is HomeItem.Shortcut -> item.copy(page = newPage, col = 0, row = 0)
                    is HomeItem.Folder -> item.copy(page = newPage, col = 0, row = 0)
                    is HomeItem.Widget -> item.copy(page = newPage, col = 0, row = 0)
                }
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
        config: GridConfig
    ): Pair<Int, Int>? {
        for (r in 0..(config.rows - rowSpan)) {
            for (c in 0..(config.columns - colSpan)) {
                if (canPlaceItem(items, "", page, c, r, config, colSpan, rowSpan)) {
                    return c to r
                }
            }
        }
        return null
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

        // Cannot overlap another widget
        val overlapsWidget = pageItems.any { other ->
            other is HomeItem.Widget &&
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
                existing.id == widgetId && existing is HomeItem.Widget -> {
                    existing.copy(page = page, col = col, row = row, colSpan = colSpan, rowSpan = rowSpan)
                }
                disp != null && existing is HomeItem.Shortcut -> {
                    existing.copy(col = disp.first, row = disp.second)
                }
                disp != null && existing is HomeItem.Folder -> {
                    existing.copy(col = disp.first, row = disp.second)
                }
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
    ): Boolean {
        val current = _itemsByScreen.value[screenKey] ?: return false
        val widget = current.firstOrNull { it.id == widgetId } as? HomeItem.Widget ?: return false
        val clampedColSpan = newColSpan.coerceIn(1, config.columns)
        val clampedRowSpan = newRowSpan.coerceIn(1, config.rows)
        val clampedCol = (newCol ?: widget.col).coerceIn(0, (config.columns - clampedColSpan).coerceAtLeast(0))
        val clampedRow = (newRow ?: widget.row).coerceIn(0, (config.rows - clampedRowSpan).coerceAtLeast(0))

        return placeOrMoveWidgetWithDisplacement(
            context = context,
            screenKey = screenKey,
            widgetId = widgetId,
            appWidgetId = widget.appWidgetId,
            page = widget.page,
            col = clampedCol,
            row = clampedRow,
            colSpan = clampedColSpan,
            rowSpan = clampedRowSpan,
            config = config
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
                (other is HomeItem.Shortcut || other is HomeItem.Folder)
        }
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
                FolderItemRef(target.packageName, target.activityName, target.label),
                FolderItemRef(dragged.packageName, dragged.activityName, dragged.label)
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
        draggedShortcutId: String
    ) {
        val current = _itemsByScreen.value[screenKey] ?: return
        val dragged = current.firstOrNull { it.id == draggedShortcutId } as? HomeItem.Shortcut ?: return
        val draggedRef = FolderItemRef(dragged.packageName, dragged.activityName, dragged.label)

        val updated = current
            .filterNot { it.id == draggedShortcutId }
            .map { item ->
                if (item.id == folderId && item is HomeItem.Folder) {
                    item.copy(items = item.items + draggedRef)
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
        if (!canPlaceItem(current, itemId, newPage, newCol, newRow, config, item.colSpan, item.rowSpan)) {
            return
        }

        val updated = current.map { existing ->
            if (existing.id != itemId) {
                existing
            } else {
                when (existing) {
                    is HomeItem.Shortcut -> existing.copy(page = newPage, col = newCol, row = newRow)
                    is HomeItem.Folder -> existing.copy(page = newPage, col = newCol, row = newRow)
                    is HomeItem.Widget -> existing.copy(page = newPage, col = newCol, row = newRow)
                }
            }
        }
        saveItems(context, screenKey, updated)
    }

    fun removeItem(context: Context, screenKey: String, itemId: String) {
        val current = _itemsByScreen.value[screenKey] ?: return
        saveItems(context, screenKey, current.filterNot { it.id == itemId })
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
        for (r in 0 until config.rows) {
            for (c in 0 until config.columns) {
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
                        val folderArr = JSONArray()
                        item.items.forEach { ref ->
                            folderArr.put(
                                JSONObject().apply {
                                    put("packageName", ref.packageName)
                                    put("activityName", ref.activityName)
                                    put("label", ref.label)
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
                                            label = r.getString("label")
                                        )
                                    )
                                }
                            }
                            if (refs.isNotEmpty()) {
                                add(
                                    HomeItem.Folder(
                                        id = obj.getString("id"),
                                        title = obj.optString("title", "Folder"),
                                        items = refs,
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
                    }
                }
            }
        }.getOrDefault(emptyList())
    }
}
