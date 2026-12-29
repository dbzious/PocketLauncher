package com.pocketlauncher.data

import org.json.JSONArray
import org.json.JSONObject

/**
 * JSON codec for serializing and deserializing [HomeItem] desktop layouts
 * with forward/backward compatibility across app versions and backups.
 */
internal object HomeGridCodec {
    fun encodeItems(items: List<HomeItem>): String {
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
                        if (!item.pinnedShortcutId.isNullOrBlank()) put("pinnedShortcutId", item.pinnedShortcutId)
                        if (!item.customLabel.isNullOrBlank()) put("customLabel", item.customLabel)
                        if (!item.customIconPack.isNullOrBlank()) put("customIconPack", item.customIconPack)
                        if (!item.customIconDrawable.isNullOrBlank()) put("customIconDrawable", item.customIconDrawable)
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
                        item.providerPackage?.let { put("providerPackage", it) }
                        item.providerClass?.let { put("providerClass", it) }
                        item.providerLabel?.let { put("providerLabel", it) }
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

    fun decodeItems(raw: String): List<HomeItem> {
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
                        "widget" -> add(
                            HomeItem.Widget(
                                id = obj.getString("id"),
                                appWidgetId = obj.getInt("appWidgetId"),
                                page = page,
                                col = obj.getInt("col"),
                                row = obj.getInt("row"),
                                colSpan = obj.optInt("colSpan", 2),
                                rowSpan = obj.optInt("rowSpan", 2),
                                providerPackage = obj.optString("providerPackage").takeIf { it.isNotBlank() },
                                providerClass = obj.optString("providerClass").takeIf { it.isNotBlank() },
                                providerLabel = obj.optString("providerLabel").takeIf { it.isNotBlank() }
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
