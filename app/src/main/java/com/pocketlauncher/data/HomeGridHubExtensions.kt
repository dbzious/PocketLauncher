package com.pocketlauncher.data

enum class HubWidgetType(
    val defaultColSpan: Int,
    val defaultRowSpan: Int,
    val minColSpan: Int,
    val minRowSpan: Int
) {
    LAST_PLAYED(defaultColSpan = 4, defaultRowSpan = 2, minColSpan = 2, minRowSpan = 1),
    RECENTS(defaultColSpan = 4, defaultRowSpan = 2, minColSpan = 2, minRowSpan = 2),
    ACHIEVEMENTS(defaultColSpan = 4, defaultRowSpan = 2, minColSpan = 2, minRowSpan = 1),
    FAVORITES(defaultColSpan = 4, defaultRowSpan = 2, minColSpan = 2, minRowSpan = 2),
    ACTIVITY_LOG(defaultColSpan = 4, defaultRowSpan = 2, minColSpan = 2, minRowSpan = 1),
    SURPRISE_ME(defaultColSpan = 4, defaultRowSpan = 2, minColSpan = 2, minRowSpan = 1),
    SEARCH_BAR(defaultColSpan = 4, defaultRowSpan = 1, minColSpan = 2, minRowSpan = 1);

    companion object {
        fun fromName(raw: String?): HubWidgetType? =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) }
    }
}

val HomeItem.isResizableTile: Boolean
    get() = this is HomeItem.Widget ||
        this is HomeItem.GameShortcut ||
        this is HomeItem.GameSystemFolder ||
        this is HomeItem.HubWidget

fun HomeItem.minResizeSpan(): Pair<Int, Int> = when (this) {
    is HomeItem.HubWidget -> {
        val t = HubWidgetType.fromName(widgetType)
        (t?.minColSpan ?: 2) to (t?.minRowSpan ?: 1)
    }
    else -> 1 to 1
}

fun HomeItem.withGridPosition(
    page: Int = this.page,
    col: Int = this.col,
    row: Int = this.row,
    colSpan: Int = this.colSpan,
    rowSpan: Int = this.rowSpan
): HomeItem = when (this) {
    is HomeItem.Shortcut -> copy(page = page, col = col, row = row)
    is HomeItem.Folder -> copy(page = page, col = col, row = row)
    is HomeItem.AppPair -> copy(page = page, col = col, row = row)
    is HomeItem.Widget -> copy(page = page, col = col, row = row, colSpan = colSpan, rowSpan = rowSpan)
    is HomeItem.GameShortcut -> copy(page = page, col = col, row = row, colSpan = colSpan, rowSpan = rowSpan)
    is HomeItem.GameSystemFolder -> copy(page = page, col = col, row = row, colSpan = colSpan, rowSpan = rowSpan)
    is HomeItem.HubWidget -> copy(page = page, col = col, row = row, colSpan = colSpan, rowSpan = rowSpan)
}
