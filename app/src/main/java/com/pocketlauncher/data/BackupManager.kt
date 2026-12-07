package com.pocketlauncher.data

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject

object BackupManager {

    private const val BACKUP_SCHEMA_VERSION = 1
    private const val SETTINGS_PREFS_NAME = "pocket_launcher_settings"
    private const val GRID_PREFS_NAME = "pocket_launcher_grid_prefs"

    fun exportJson(context: Context): String {
        val root = JSONObject().apply {
            put("app", "PocketLauncher")
            put("schemaVersion", BACKUP_SCHEMA_VERSION)
            put("exportedAt", System.currentTimeMillis())
            put("settings", encodePrefs(context.getSharedPreferences(SETTINGS_PREFS_NAME, Context.MODE_PRIVATE)))
            put("grid", encodePrefs(context.getSharedPreferences(GRID_PREFS_NAME, Context.MODE_PRIVATE)))
        }
        return root.toString(2)
    }

    fun importJson(context: Context, rawJson: String): Boolean {
        return runCatching {
            val root = JSONObject(rawJson)
            if (root.optString("app") != "PocketLauncher") return false
            val settingsObj = root.optJSONObject("settings") ?: return false
            val gridObj = root.optJSONObject("grid") ?: return false

            restorePrefs(
                context.getSharedPreferences(SETTINGS_PREFS_NAME, Context.MODE_PRIVATE),
                settingsObj
            )
            restorePrefs(
                context.getSharedPreferences(GRID_PREFS_NAME, Context.MODE_PRIVATE),
                gridObj
            )

            LauncherSettings.load(context)
            HomeGridRepository.loadItems(context, "primary")
            HomeGridRepository.loadItems(context, "secondary")
            true
        }.getOrDefault(false)
    }

    private fun encodePrefs(sp: SharedPreferences): JSONObject {
        val out = JSONObject()
        sp.all.forEach { (key, value) ->
            val entry = JSONObject()
            when (value) {
                is Boolean -> {
                    entry.put("type", "boolean")
                    entry.put("value", value)
                }
                is Int -> {
                    entry.put("type", "int")
                    entry.put("value", value)
                }
                is Long -> {
                    entry.put("type", "long")
                    entry.put("value", value)
                }
                is Float -> {
                    entry.put("type", "float")
                    entry.put("value", value.toDouble())
                }
                is String -> {
                    entry.put("type", "string")
                    entry.put("value", value)
                }
                is Set<*> -> {
                    entry.put("type", "stringSet")
                    val arr = JSONArray()
                    value.filterIsInstance<String>().forEach { arr.put(it) }
                    entry.put("value", arr)
                }
                else -> return@forEach
            }
            out.put(key, entry)
        }
        return out
    }

    private fun restorePrefs(sp: SharedPreferences, data: JSONObject) {
        val editor = sp.edit().clear()
        val keys = data.keys()
        while (keys.hasNext()) {
            val key = keys.next()
            val entry = data.optJSONObject(key) ?: continue
            when (entry.optString("type")) {
                "boolean" -> editor.putBoolean(key, entry.optBoolean("value"))
                "int" -> editor.putInt(key, entry.optInt("value"))
                "long" -> editor.putLong(key, entry.optLong("value"))
                "float" -> editor.putFloat(key, entry.optDouble("value", 0.0).toFloat())
                "string" -> editor.putString(key, entry.optString("value"))
                "stringSet" -> {
                    val arr = entry.optJSONArray("value") ?: JSONArray()
                    val set = LinkedHashSet<String>(arr.length())
                    for (i in 0 until arr.length()) {
                        set.add(arr.getString(i))
                    }
                    editor.putStringSet(key, set)
                }
            }
        }
        editor.commit()
    }
}
