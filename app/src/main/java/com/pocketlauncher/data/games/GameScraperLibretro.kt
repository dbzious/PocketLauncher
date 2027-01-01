package com.pocketlauncher.data.games

import android.content.Context
import com.pocketlauncher.data.games.GameScraper.LibretroSystemIndex
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

/**
 * Libretro Thumbnails index loader, cache serializer, and ROM title matcher,
 * extracted from [GameScraper] to keep scraper modules cohesive and below 2,000 LOC.
 */
internal object GameScraperLibretro {
    private val indexCache = ConcurrentHashMap<String, LibretroSystemIndex>()
    private val indexLoadMutex = Mutex()
    private val LIBRETRO_UNSAFE_REGEX = Regex("""[&*/:`<>?\\|"]""")

    suspend fun loadIndex(
        context: Context,
        customDataUri: String?,
        system: GameSystem,
        fetchText: suspend (String) -> String?
    ): LibretroSystemIndex? {
        indexCache[system.id]?.let { return it }
        val repoName = system.libretroSystemName?.replace(' ', '_') ?: return null
        return indexLoadMutex.withLock {
            indexCache[system.id]?.let { return@withLock it }
            val cacheFile = "libretro_idx_${system.id}.json"
            val cachedJson = GameHubStorage.readCacheJson(context, customDataUri, cacheFile)
            val parsedCached = cachedJson?.let { parseIndexCache(it) }
            if (parsedCached != null) {
                indexCache[system.id] = parsedCached
                return@withLock parsedCached
            }

            val apiUrl = "https://api.github.com/repos/libretro-thumbnails/$repoName/git/trees/master?recursive=1"
            val rawTree = fetchText(apiUrl) ?: return@withLock null
            val parsed = parseGitTree(rawTree) ?: return@withLock null
            indexCache[system.id] = parsed
            runCatching {
                GameHubStorage.writeCacheJson(context, customDataUri, cacheFile, serializeIndex(parsed))
            }
            parsed
        }
    }

    fun parseGitTree(rawJson: String): LibretroSystemIndex? = runCatching {
        val root = JSONObject(rawJson)
        val tree = root.optJSONArray("tree") ?: return null
        val boxarts = mutableMapOf<String, MutableList<String>>()
        val snaps = mutableMapOf<String, MutableList<String>>()
        val titles = mutableMapOf<String, MutableList<String>>()
        for (i in 0 until tree.length()) {
            val item = tree.optJSONObject(i) ?: continue
            val path = item.optString("path")
            if (!path.endsWith(".png", ignoreCase = true)) continue
            val targetMap = when {
                path.startsWith("Named_Boxarts/") -> boxarts
                path.startsWith("Named_Snaps/") -> snaps
                path.startsWith("Named_Titles/") -> titles
                else -> continue
            }
            val fileName = path.substringAfter('/')
            val key = normalizeMatchKey(fileName.removeSuffix(".png"))
            if (key.isNotBlank()) {
                targetMap.getOrPut(key) { mutableListOf() }.add(fileName)
            }
        }
        LibretroSystemIndex(boxarts, snaps, titles)
    }.getOrNull()

    fun serializeIndex(idx: LibretroSystemIndex): String {
        fun listOfAll(map: Map<String, List<String>>): JSONArray {
            val arr = JSONArray()
            map.values.forEach { list -> list.forEach { arr.put(it) } }
            return arr
        }
        return JSONObject().apply {
            put("boxarts", listOfAll(idx.boxarts))
            put("snaps", listOfAll(idx.snaps))
            put("titles", listOfAll(idx.titles))
        }.toString()
    }

    fun parseIndexCache(raw: String): LibretroSystemIndex? = runCatching {
        val root = JSONObject(raw)
        fun readMap(key: String): Map<String, List<String>> {
            val arr = root.optJSONArray(key) ?: return emptyMap()
            val map = mutableMapOf<String, MutableList<String>>()
            for (i in 0 until arr.length()) {
                val fileName = arr.optString(i).takeIf { it.isNotBlank() } ?: continue
                val norm = normalizeMatchKey(fileName.removeSuffix(".png"))
                if (norm.isNotBlank()) map.getOrPut(norm) { mutableListOf() }.add(fileName)
            }
            return map
        }
        val b = readMap("boxarts")
        val s = readMap("snaps")
        val t = readMap("titles")
        if (b.isEmpty() && s.isEmpty() && t.isEmpty()) null else LibretroSystemIndex(b, s, t)
    }.getOrNull()

    fun normalizeMatchKey(raw: String): String =
        com.pocketlauncher.util.TextNormalization.normalizeTitleKey(raw, stripMetadataTags = true)

    fun pickBestMatch(candidates: List<String>, preferredRegion: String): String? {
        if (candidates.isEmpty()) return null
        val regionTokens = when (preferredRegion.lowercase(Locale.ROOT)) {
            "eu" -> listOf("(europe", "(world", "(usa", "(en")
            "jp" -> listOf("(japan", "(world", "(usa", "(europe")
            "wor" -> listOf("(world", "(usa", "(europe", "(japan")
            else -> listOf("(usa", "(world", "(europe", "(en")
        }
        for (token in regionTokens) {
            candidates.firstOrNull { it.lowercase(Locale.ROOT).contains(token) }?.let { return it }
        }
        return candidates.first()
    }

    fun buildFallback(
        libretroSystemName: String,
        game: GameEntry,
        preferredRegion: String = "eu",
        index: LibretroSystemIndex? = null
    ): ScrapedGameData {
        val repoName = libretroSystemName.replace(' ', '_')
        val baseUrl = "https://raw.githubusercontent.com/libretro-thumbnails/$repoName/master"
        val normKey = normalizeMatchKey(game.cleanTitle).ifBlank {
            normalizeMatchKey(GameLibraryUtils.romBaseName(game.fileName))
        }

        fun resolveFromMap(map: Map<String, List<String>>): String? {
            map[normKey]?.let { return pickBestMatch(it, preferredRegion) }
            if (normKey.length >= 6) {
                val partial = map.entries.firstOrNull { (k, _) ->
                    k.startsWith(normKey) || normKey.startsWith(k)
                }?.value
                if (partial != null) return pickBestMatch(partial, preferredRegion)
            }
            return null
        }

        val boxFile = index?.let { resolveFromMap(it.boxarts) }
        val snapFile = index?.let { resolveFromMap(it.snaps) }
        val titleFile = index?.let { resolveFromMap(it.titles) }

        if (index != null) {
            return ScrapedGameData(
                coverUrl = boxFile?.let { "$baseUrl/Named_Boxarts/${encodePathSegment(it)}" },
                screenshotUrl = snapFile?.let { "$baseUrl/Named_Snaps/${encodePathSegment(it)}" },
                titlescreenUrl = titleFile?.let { "$baseUrl/Named_Titles/${encodePathSegment(it)}" }
            )
        }

        val rawBase = sanitizeName(GameLibraryUtils.romBaseName(game.fileName))
        val clean = sanitizeName(game.cleanTitle)
        val regionTag = when (preferredRegion.lowercase(Locale.ROOT)) {
            "eu" -> "Europe"
            "jp" -> "Japan"
            "wor" -> "World"
            else -> "USA"
        }
        val guess = if (rawBase.contains("(")) rawBase else "$clean ($regionTag)"
        val encodedName = encodePathSegment(guess)
        return ScrapedGameData(
            coverUrl = "$baseUrl/Named_Boxarts/$encodedName.png",
            screenshotUrl = "$baseUrl/Named_Snaps/$encodedName.png",
            titlescreenUrl = "$baseUrl/Named_Titles/$encodedName.png"
        )
    }

    fun sanitizeName(name: String): String = name.replace(LIBRETRO_UNSAFE_REGEX, "_").trim()

    private fun encodePathSegment(segment: String): String =
        URLEncoder.encode(segment, "UTF-8").replace("+", "%20")
}
