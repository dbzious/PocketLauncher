package com.pocketlauncher.data.games

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.pocketlauncher.data.LauncherSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.security.MessageDigest
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger
import java.util.zip.ZipInputStream

data class RetroAchievementItem(
    val id: Int,
    val title: String,
    val description: String,
    val points: Int,
    val badgeUrl: String,
    val earned: Boolean,
    val earnedHardcore: Boolean,
    val dateEarned: String? = null
)

data class RetroAchievementsSummary(
    val gameId: Int,
    val title: String,
    val iconUrl: String?,
    val numAwarded: Int,
    val numAwardedHardcore: Int,
    val numTotal: Int,
    val pointsEarned: Int,
    val pointsTotal: Int,
    val completionPercent: Int,
    val achievements: List<RetroAchievementItem> = emptyList(),
    val fetchedAtMs: Long = System.currentTimeMillis()
) {
    val isHardcore: Boolean get() = numAwardedHardcore > 0
}

data class RaScanProgress(
    val active: Boolean = false,
    val currentTitle: String = "",
    val completed: Int = 0,
    val total: Int = 0,
    val matchedCount: Int = 0
)

object RetroAchievementsService {
    const val CONTROL_PANEL_URL = "https://retroachievements.org/settings#keys"
    private const val HASH_CACHE_FILE = "rom_hashes.json"
    private const val RA_CACHE_FILE = "retroachievements.json"
    private const val MAX_DIRECT_HASH_BYTES = 128L * 1024L * 1024L // 128 MB cap to avoid stalling on giant ISOs
    private const val CACHE_TTL_MS = 6L * 60L * 60L * 1000L // 6 hours

    private val _summariesByGameId = MutableStateFlow<Map<String, RetroAchievementsSummary>>(emptyMap())
    val summariesByGameId: StateFlow<Map<String, RetroAchievementsSummary>> = _summariesByGameId.asStateFlow()

    private val _loadingGameIds = MutableStateFlow<Set<String>>(emptySet())
    val loadingGameIds: StateFlow<Set<String>> = _loadingGameIds.asStateFlow()

    private val _scanProgress = MutableStateFlow<RaScanProgress?>(null)
    val scanProgress: StateFlow<RaScanProgress?> = _scanProgress.asStateFlow()

    @Volatile
    private var scanCancelRequested = false

    fun cancelLibraryScan() {
        scanCancelRequested = true
    }

    suspend fun scanAllLibrary(context: Context): Int = withContext(Dispatchers.IO) {
        val prefs = LauncherSettings.prefs.value
        val username = prefs.gameHubRaUsername?.takeIf { it.isNotBlank() } ?: return@withContext 0
        val apiKey = prefs.gameHubRaApiKey?.takeIf { it.isNotBlank() } ?: return@withContext 0
        loadCachesIfNeeded(context)

        val candidates = GameLibraryRepository.state.value.games.filter {
            !it.romUri.isNullOrBlank() && it.systemId != GameSystem.ANDROID.id &&
                GameSystem.fromId(it.systemId)?.raConsoleId != null
        }
        if (candidates.isEmpty()) return@withContext 0

        scanCancelRequested = false
        val completed = AtomicInteger(0)
        val matched = AtomicInteger(0)
        val semaphore = Semaphore(3)
        val cacheLock = Mutex()
        val updatedSummaries = _summariesByGameId.value.toMutableMap()

        _scanProgress.value = RaScanProgress(
            active = true,
            currentTitle = candidates.first().cleanTitle,
            completed = 0,
            total = candidates.size,
            matchedCount = 0
        )

        // Pre-warm per-console game lists once per console
        candidates.mapNotNull { GameSystem.fromId(it.systemId)?.raConsoleId }.distinct().forEach { consoleId ->
            if (!scanCancelRequested) {
                loadConsoleGameList(context, apiKey, consoleId)
            }
        }

        coroutineScope {
            candidates.map { game ->
                async {
                    if (scanCancelRequested) return@async
                    semaphore.withPermit {
                        if (scanCancelRequested) return@withPermit
                        var hash = game.romHash
                        var raGameId = game.raGameId
                        if (raGameId == null && game.systemId in directMd5Systems) {
                            hash = hash ?: computeAndCacheHash(context, game)
                            if (hash != null) raGameId = lookupGameIdByHash(hash)
                        }
                        if (raGameId == null) {
                            val consoleId = GameSystem.fromId(game.systemId)?.raConsoleId
                            if (consoleId != null) {
                                val list = loadConsoleGameList(context, apiKey, consoleId)
                                raGameId = matchGameIdByTitle(game.cleanTitle, list)
                                    ?: matchGameIdByTitle(GameLibraryUtils.romBaseName(game.fileName), list)
                            }
                        }
                        if (raGameId != null) {
                            val summary = fetchGameProgress(username, apiKey, raGameId)
                            if (game.romHash != hash || game.raGameId != raGameId) {
                                GameLibraryRepository.updateGameEntry(context, game.copy(romHash = hash, raGameId = raGameId))
                            }
                            if (summary != null) {
                                cacheLock.withLock { updatedSummaries[game.id] = summary }
                                matched.incrementAndGet()
                            }
                        }
                        val done = completed.incrementAndGet()
                        _scanProgress.value = RaScanProgress(
                            active = !scanCancelRequested,
                            currentTitle = game.cleanTitle,
                            completed = done,
                            total = candidates.size,
                            matchedCount = matched.get()
                        )
                    }
                }
            }.awaitAll()
        }

        _summariesByGameId.value = updatedSummaries
        saveRaCache(context, updatedSummaries)
        _scanProgress.value = null
        matched.get()
    }

    private val hashCache = ConcurrentHashMap<String, String>()
    @Volatile
    private var cachesLoaded = false
    private val cacheLoadLock = Any()
    private val cacheWriteLock = Any()
    private const val MAX_RA_HTTP_BYTES = 16 * 1024 * 1024
    private val RA_ACCENTS_REGEX = Regex("""\p{Mn}+""")
    private val RA_TILDE_REGEX = Regex("""~[^~]+~""")
    private val RA_PAREN_REGEX = Regex("""\([^)]*\)""")
    private val RA_BRACKET_REGEX = Regex("""\[[^\]]*]""")
    private val RA_NON_ALNUM_REGEX = Regex("""[^a-z0-9]+""")
    private val RA_MULTI_SPACE_REGEX = Regex("""\s+""")
    private val RA_BADGE_UNSAFE_REGEX = Regex("""[^A-Za-z0-9_-]""")

    internal data class RaConsoleGame(
        val id: Int,
        val title: String,
        val normalizedKey: String
    )

    private val consoleListCache = ConcurrentHashMap<Int, List<RaConsoleGame>>()
    private val consoleListMutex = Mutex()
    // All RetroAchievements ROM/cartridge systems that support direct MD5 hashing (per rcheevos spec)
    private val directMd5Systems = setOf(
        // Nintendo
        GameSystem.NES.id, "famicom", "fds",
        GameSystem.SNES.id, "sfc",
        GameSystem.N64.id,
        GameSystem.GB.id,
        GameSystem.GBC.id,
        GameSystem.GBA.id,
        "virtualboy", "pokemini",
        // Sega
        GameSystem.MEGADRIVE.id, "genesis",
        "mastersystem", "sms",
        "gamegear", "gg",
        "sega32x", "32x",
        "sg1000", "sg-1000",
        // NEC
        "pcengine", "pce", "tg16", "supergrafx",
        // Atari
        "atari2600", "atari5200", "atari7800",
        "atarilynx", "lynx",
        "atarijaguar", "jaguar",
        // SNK / Bandai / Other retro consoles & handhelds
        "ngp", "ngpc",
        "wonderswan", "ws", "wonderswancolor", "wsc",
        "colecovision", "coleco",
        "intellivision", "vectrex", "odyssey2", "channelf",
        "supervision", "watara", "megaduck",
        "arduboy", "wasm4", "uzebox", "tic80",
        "msx", "msx2", "amstradcpc", "apple2", "c64", "zxspectrum", "vic20"
    )

    fun loadCachesIfNeeded(context: Context) {
        if (cachesLoaded) return
        synchronized(cacheLoadLock) {
            if (cachesLoaded) return
            cachesLoaded = true
            val customDataUri = LauncherSettings.prefs.value.gameHubDataTreeUri
            GameHubStorage.readCacheJson(context, customDataUri, HASH_CACHE_FILE)?.let { raw ->
                runCatching {
                    val obj = JSONObject(raw)
                    obj.keys().forEach { k ->
                        val v = obj.optString(k)
                        if (v.isNotBlank()) hashCache[k] = v
                    }
                }
            }
            GameHubStorage.readCacheJson(context, customDataUri, RA_CACHE_FILE)?.let { raw ->
                runCatching {
                    val obj = JSONObject(raw)
                    val map = mutableMapOf<String, RetroAchievementsSummary>()
                    obj.keys().forEach { gameKey ->
                        val item = obj.optJSONObject(gameKey) ?: return@forEach
                        deserializeSummary(item)?.let { map[gameKey] = it }
                    }
                    _summariesByGameId.value = map
                }
            }
        }
    }

    suspend fun loadForGame(context: Context, game: GameEntry, forceRefresh: Boolean = false): RetroAchievementsSummary? {
        val prefs = LauncherSettings.prefs.value
        val username = prefs.gameHubRaUsername?.takeIf { it.isNotBlank() } ?: return null
        val apiKey = prefs.gameHubRaApiKey?.takeIf { it.isNotBlank() } ?: return null
        if (game.romUri.isNullOrBlank() || game.systemId == GameSystem.ANDROID.id) return null

        return withContext(Dispatchers.IO) {
            loadCachesIfNeeded(context)
            val cached = _summariesByGameId.value[game.id]
            if (!forceRefresh && cached != null && (System.currentTimeMillis() - cached.fetchedAtMs) < CACHE_TTL_MS) {
                return@withContext cached
            }

            _loadingGameIds.update { it + game.id }
            try {
                var hash: String? = game.romHash
                var raGameId: Int? = game.raGameId

                // 1. Try fast MD5 lookup for cartridge systems that use standard MD5 in rcheevos
                if (raGameId == null && game.systemId in directMd5Systems) {
                    hash = hash ?: computeAndCacheHash(context, game)
                    if (hash != null) {
                        raGameId = lookupGameIdByHash(hash)
                    }
                }

                // 2. Fallback (and primary path for NDS/3DS/PSX/PS2/PSP/GC/DC/patched/compressed ROMs):
                // match against RA's official per-console game list (cached locally)
                if (raGameId == null) {
                    val consoleId = GameSystem.fromId(game.systemId)?.raConsoleId
                    if (consoleId != null) {
                        val consoleGames = loadConsoleGameList(context, apiKey, consoleId)
                        raGameId = matchGameIdByTitle(game.cleanTitle, consoleGames)
                            ?: matchGameIdByTitle(GameLibraryUtils.romBaseName(game.fileName), consoleGames)
                    }
                }

                if (raGameId == null) return@withContext cached
                val summary = fetchGameProgress(username, apiKey, raGameId) ?: return@withContext cached

                if (game.romHash != hash || game.raGameId != raGameId) {
                    GameLibraryRepository.updateGameEntry(
                        context,
                        game.copy(romHash = hash, raGameId = raGameId)
                    )
                }

                lateinit var snapshotMap: Map<String, RetroAchievementsSummary>
                _summariesByGameId.update { prev ->
                    (prev + (game.id to summary)).also { snapshotMap = it }
                }
                saveRaCache(context, snapshotMap)
                summary
            } finally {
                _loadingGameIds.update { it - game.id }
            }
        }
    }

    private fun computeAndCacheHash(context: Context, game: GameEntry): String? {
        val uriStr = game.romUri ?: return null
        val uri = Uri.parse(uriStr)
        val size = queryFileSize(context, uri)
        val cacheKey = "$uriStr|$size"
        hashCache[cacheKey]?.let { return it }
        if (size > MAX_DIRECT_HASH_BYTES) return null

        val computed = runCatching {
            val isZip = game.fileName.endsWith(".zip", ignoreCase = true)
            context.contentResolver.openInputStream(uri)?.use { stream ->
                if (isZip) {
                    ZipInputStream(stream).use { zis ->
                        var entry = zis.nextEntry
                        while (entry != null && entry.isDirectory) {
                            entry = zis.nextEntry
                        }
                        if (entry != null && entry.size <= MAX_DIRECT_HASH_BYTES) {
                            computeRaCompatibleMd5(zis, game.systemId, entry.size)
                        } else null
                    }
                } else {
                    computeRaCompatibleMd5(stream, game.systemId, size)
                }
            }
        }.getOrNull() ?: return null

        hashCache[cacheKey] = computed
        saveHashCache(context)
        return computed
    }

    internal fun computeRaCompatibleMd5(stream: InputStream, systemId: String, fileSize: Long = -1L): String {
        val md = MessageDigest.getInstance("MD5")
        when (systemId) {
            GameSystem.NES.id, "famicom" -> {
                val header = ByteArray(16)
                val read = readFully(stream, header)
                val isInes = read == 16 &&
                    header[0] == 'N'.code.toByte() &&
                    header[1] == 'E'.code.toByte() &&
                    header[2] == 'S'.code.toByte() &&
                    header[3] == 0x1A.toByte()
                if (!isInes && read > 0) {
                    md.update(header, 0, read)
                }
                feedStream(stream, md)
            }
            "fds" -> {
                val header = ByteArray(16)
                val read = readFully(stream, header)
                val isFds = read == 16 &&
                    header[0] == 'F'.code.toByte() &&
                    header[1] == 'D'.code.toByte() &&
                    header[2] == 'S'.code.toByte() &&
                    header[3] == 0x1A.toByte()
                if (!isFds && read > 0) {
                    md.update(header, 0, read)
                }
                feedStream(stream, md)
            }
            GameSystem.SNES.id, "sfc", "pcengine", "pce", "tg16", "supergrafx" -> {
                // Strip 512-byte copier/SMC header if present
                if (fileSize > 512L && (fileSize % 1024L) == 512L) {
                    val skipBuf = ByteArray(512)
                    readFully(stream, skipBuf)
                }
                feedStream(stream, md)
            }
            "atari7800" -> {
                // Strip 128-byte .a78 header ("ATARI7800" at bytes 1..9)
                val header = ByteArray(128)
                val read = readFully(stream, header)
                val isA78 = read == 128 && String(header, 1, 9, Charsets.US_ASCII) == "ATARI7800"
                if (!isA78 && read > 0) {
                    md.update(header, 0, read)
                }
                feedStream(stream, md)
            }
            "atarilynx", "lynx" -> {
                // Strip 64-byte .lnx header ("LYNX" at bytes 0..3)
                val header = ByteArray(64)
                val read = readFully(stream, header)
                val isLnx = read == 64 && String(header, 0, 4, Charsets.US_ASCII) == "LYNX"
                if (!isLnx && read > 0) {
                    md.update(header, 0, read)
                }
                feedStream(stream, md)
            }
            GameSystem.N64.id -> {
                val first4 = ByteArray(4)
                val read = readFully(stream, first4)
                if (read == 4) {
                    val isV64 = first4[0] == 0x37.toByte() && first4[1] == 0x80.toByte()
                    val isN64 = first4[0] == 0x40.toByte() && first4[1] == 0x12.toByte()
                    if (isV64 || isN64) {
                        val normalizedFirst = normalizeN64Chunk(first4, 4, isV64)
                        md.update(normalizedFirst, 0, 4)
                        val buf = ByteArray(16 * 1024) // always multiple of 4
                        var totalRead = 4L
                        while (true) {
                            val n = readFully(stream, buf)
                            if (n <= 0) break
                            totalRead += n
                            if (totalRead > MAX_DIRECT_HASH_BYTES) {
                                throw java.io.IOException("ROM exceeds max hash size")
                            }
                            val norm = normalizeN64Chunk(buf, n, isV64)
                            md.update(norm, 0, n)
                        }
                    } else {
                        md.update(first4, 0, 4)
                        feedStream(stream, md)
                    }
                } else if (read > 0) {
                    md.update(first4, 0, read)
                }
            }
            else -> feedStream(stream, md)
        }
        return md.digest().joinToString("") { "%02x".format(it) }
    }

    private fun normalizeN64Chunk(input: ByteArray, length: Int, byteSwappedV64: Boolean): ByteArray {
        val out = input.copyOf(length)
        if (byteSwappedV64) {
            var i = 0
            while (i + 1 < length) {
                val tmp = out[i]
                out[i] = out[i + 1]
                out[i + 1] = tmp
                i += 2
            }
        } else {
            var i = 0
            while (i + 3 < length) {
                val b0 = out[i]
                val b1 = out[i + 1]
                out[i] = out[i + 3]
                out[i + 1] = out[i + 2]
                out[i + 2] = b1
                out[i + 3] = b0
                i += 4
            }
        }
        return out
    }

    private fun readFully(stream: InputStream, buf: ByteArray): Int {
        var total = 0
        while (total < buf.size) {
            val n = stream.read(buf, total, buf.size - total)
            if (n <= 0) break
            total += n
        }
        return total
    }

    private fun feedStream(stream: InputStream, md: MessageDigest) {
        val buf = ByteArray(16 * 1024)
        var total = 0L
        while (true) {
            val n = stream.read(buf)
            if (n <= 0) break
            total += n
            if (total > MAX_DIRECT_HASH_BYTES) {
                throw java.io.IOException("ROM exceeds max hash size")
            }
            md.update(buf, 0, n)
        }
    }

    private fun queryFileSize(context: Context, uri: Uri): Long {
        if (uri.scheme == "file") {
            return uri.path?.let { java.io.File(it).length() } ?: -1L
        }
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use { c ->
                if (c.moveToFirst()) {
                    val idx = c.getColumnIndex(OpenableColumns.SIZE)
                    if (idx >= 0) c.getLong(idx) else -1L
                } else -1L
            } ?: -1L
        }.getOrDefault(-1L)
    }

    private fun lookupGameIdByHash(md5: String): Int? {
        val url = "https://retroachievements.org/dorequest.php?r=gameid&m=${URLEncoder.encode(md5, "UTF-8")}"
        val body = httpGet(url) ?: return null
        return parseGameIdResponse(body)
    }

    private suspend fun loadConsoleGameList(
        context: Context,
        apiKey: String,
        consoleId: Int
    ): List<RaConsoleGame> {
        consoleListCache[consoleId]?.let { return it }
        return consoleListMutex.withLock {
            consoleListCache[consoleId]?.let { return@withLock it }
            val customDataUri = LauncherSettings.prefs.value.gameHubDataTreeUri
            val cacheFile = "ra_gamelist_$consoleId.json"
            val cachedRaw = GameHubStorage.readCacheJson(context, customDataUri, cacheFile)
            val fromCache = cachedRaw?.let { parseConsoleGameListJson(it) }
            if (!fromCache.isNullOrEmpty()) {
                consoleListCache[consoleId] = fromCache
                return@withLock fromCache
            }

            val y = URLEncoder.encode(apiKey, "UTF-8")
            val url = "https://retroachievements.org/API/API_GetGameList.php?y=$y&i=$consoleId&f=1"
            val body = httpGet(url) ?: return@withLock emptyList()
            val parsed = parseConsoleGameListJson(body)
            if (parsed.isNotEmpty()) {
                consoleListCache[consoleId] = parsed
                runCatching { GameHubStorage.writeCacheJson(context, customDataUri, cacheFile, body) }
            }
            parsed
        }
    }

    internal fun parseConsoleGameListJson(rawJson: String): List<RaConsoleGame> = runCatching {
        val arr = JSONArray(rawJson)
        buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val id = obj.optInt("ID", 0)
                val title = obj.optString("Title").trim()
                if (id <= 0 || title.isBlank()) continue
                // Skip pure hack/subset/prototype entries unless no retail title exists
                val lower = title.lowercase(Locale.ROOT)
                if (lower.contains("[subset")) continue
                add(RaConsoleGame(id = id, title = title, normalizedKey = normalizeRaTitle(title)))
            }
        }
    }.getOrDefault(emptyList())

    internal fun normalizeRaTitle(raw: String): String {
        val noAccents = java.text.Normalizer.normalize(raw, java.text.Normalizer.Form.NFD)
            .replace(RA_ACCENTS_REGEX, "")
        return noAccents
            .replace(RA_TILDE_REGEX, " ")
            .replace(RA_PAREN_REGEX, " ")
            .replace(RA_BRACKET_REGEX, " ")
            .lowercase(Locale.ROOT)
            .replace("&", " and ")
            .replace(RA_NON_ALNUM_REGEX, " ")
            .replace(RA_MULTI_SPACE_REGEX, " ")
            .trim()
    }

    internal fun matchGameIdByTitle(rawTitle: String, consoleGames: List<RaConsoleGame>): Int? {
        if (consoleGames.isEmpty()) return null
        val target = normalizeRaTitle(rawTitle)
        if (target.isBlank()) return null

        fun pickPreferred(matches: List<RaConsoleGame>): Int? {
            if (matches.isEmpty()) return null
            return matches.firstOrNull { !it.title.contains("~") }?.id ?: matches.first().id
        }

        // 1. Exact normalized match (prefer retail over ~Hack~ when both exist, but match hacks like Pokémon Unbound)
        val exactMatches = consoleGames.filter { it.normalizedKey == target }
        pickPreferred(exactMatches)?.let { return it }

        // 2. Match ignoring leading "the "
        val targetNoThe = target.removePrefix("the ").trim()
        val noTheMatches = consoleGames.filter {
            it.normalizedKey.removePrefix("the ").trim() == targetNoThe
        }
        pickPreferred(noTheMatches)?.let { return it }

        // 3. Prefix/contains match for subtitles (prefer retail, fallback to hacks)
        if (targetNoThe.length >= 6) {
            val candidates = consoleGames.filter {
                it.normalizedKey.startsWith(targetNoThe) ||
                    (targetNoThe.startsWith(it.normalizedKey) && it.normalizedKey.length >= 6)
            }
            if (candidates.isNotEmpty()) {
                val retail = candidates.filterNot { it.title.contains("~") }
                val pool = retail.ifEmpty { candidates }
                return pool.minByOrNull { kotlin.math.abs(it.normalizedKey.length - targetNoThe.length) }?.id
            }
        }
        return null
    }

    internal fun parseGameIdResponse(jsonText: String): Int? = runCatching {
        val obj = JSONObject(jsonText)
        val id = obj.optInt("GameID", 0)
        if (id > 0) id else null
    }.getOrNull()

    private fun fetchGameProgress(username: String, apiKey: String, gameId: Int): RetroAchievementsSummary? {
        val u = URLEncoder.encode(username, "UTF-8")
        val y = URLEncoder.encode(apiKey, "UTF-8")
        val url = "https://retroachievements.org/API/API_GetGameInfoAndUserProgress.php?y=$y&u=$u&g=$gameId"
        val body = httpGet(url) ?: return null
        return parseGameProgressJson(body, gameId)
    }

    internal fun parseGameProgressJson(jsonText: String, fallbackGameId: Int = 0): RetroAchievementsSummary? {
        return runCatching {
            val obj = JSONObject(jsonText)
            val gameId = obj.optInt("ID", fallbackGameId).takeIf { it > 0 } ?: return null
            val title = obj.optString("Title").ifBlank { return null }
            val rawIcon = obj.optString("ImageIcon").takeIf { it.isNotBlank() }
            val iconUrl = rawIcon?.let {
                if (it.startsWith("https://")) it
                else if (it.startsWith("/")) "https://media.retroachievements.org$it"
                else null
            }
            val numTotal = obj.optInt("NumAchievements", 0)
            val numAwarded = obj.optInt("NumAwardedToUser", 0)
            val numAwardedHardcore = obj.optInt("NumAwardedToUserHardcore", 0)

            val achievements = mutableListOf<RetroAchievementItem>()
            var pointsTotal = 0
            var pointsEarned = 0
            val achObj = obj.optJSONObject("Achievements")
            if (achObj != null) {
                val keys = achObj.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    val a = achObj.optJSONObject(key) ?: continue
                    val points = a.optInt("Points", 0)
                    val dateHardcore = a.optString("DateEarnedHardcore").takeIf { it.isNotBlank() }
                    val dateSoftcore = a.optString("DateEarned").takeIf { it.isNotBlank() }
                    val earnedHardcore = dateHardcore != null
                    val earned = earnedHardcore || dateSoftcore != null
                    pointsTotal += points
                    if (earned) pointsEarned += points
                    val rawBadge = a.optString("BadgeName").replace(RA_BADGE_UNSAFE_REGEX, "")
                    val badgeName = rawBadge.ifBlank { "00000" }
                    val badgeSuffix = if (earned) "" else "_lock"
                    achievements += RetroAchievementItem(
                        id = a.optInt("ID", 0),
                        title = a.optString("Title"),
                        description = a.optString("Description"),
                        points = points,
                        badgeUrl = "https://media.retroachievements.org/Badge/$badgeName$badgeSuffix.png",
                        earned = earned,
                        earnedHardcore = earnedHardcore,
                        dateEarned = dateHardcore ?: dateSoftcore
                    )
                }
            }

            val sortedAchievements = achievements.sortedWith(
                compareByDescending<RetroAchievementItem> { it.earned }
                    .thenByDescending { it.dateEarned ?: "" }
                    .thenByDescending { it.points }
            )

            val completionPercent = if (numTotal > 0) {
                ((maxOf(numAwarded, numAwardedHardcore) * 100f) / numTotal).toInt().coerceIn(0, 100)
            } else 0

            RetroAchievementsSummary(
                gameId = gameId,
                title = title,
                iconUrl = iconUrl,
                numAwarded = numAwarded,
                numAwardedHardcore = numAwardedHardcore,
                numTotal = numTotal,
                pointsEarned = pointsEarned,
                pointsTotal = pointsTotal,
                completionPercent = completionPercent,
                achievements = sortedAchievements
            )
        }.getOrNull()
    }

    private fun saveHashCache(context: Context) {
        synchronized(cacheWriteLock) {
            val customDataUri = LauncherSettings.prefs.value.gameHubDataTreeUri
            val obj = JSONObject()
            hashCache.forEach { (k, v) -> obj.put(k, v) }
            GameHubStorage.writeCacheJson(context, customDataUri, HASH_CACHE_FILE, obj.toString())
        }
    }

    private fun saveRaCache(context: Context, map: Map<String, RetroAchievementsSummary>) {
        synchronized(cacheWriteLock) {
            val customDataUri = LauncherSettings.prefs.value.gameHubDataTreeUri
            val root = JSONObject()
            map.forEach { (key, summary) ->
                val achArr = JSONArray()
                summary.achievements.forEach { a ->
                achArr.put(JSONObject().apply {
                    put("id", a.id)
                    put("title", a.title)
                    put("description", a.description)
                    put("points", a.points)
                    put("badgeUrl", a.badgeUrl)
                    put("earned", a.earned)
                    put("earnedHardcore", a.earnedHardcore)
                    if (a.dateEarned != null) put("dateEarned", a.dateEarned)
                })
            }
            root.put(key, JSONObject().apply {
                put("gameId", summary.gameId)
                put("title", summary.title)
                if (summary.iconUrl != null) put("iconUrl", summary.iconUrl)
                put("numAwarded", summary.numAwarded)
                put("numAwardedHardcore", summary.numAwardedHardcore)
                put("numTotal", summary.numTotal)
                put("pointsEarned", summary.pointsEarned)
                put("pointsTotal", summary.pointsTotal)
                put("completionPercent", summary.completionPercent)
                put("fetchedAtMs", summary.fetchedAtMs)
                put("achievements", achArr)
            })
        }
        GameHubStorage.writeCacheJson(context, customDataUri, RA_CACHE_FILE, root.toString())
        }
    }

    private fun deserializeSummary(obj: JSONObject): RetroAchievementsSummary? = runCatching {
        val achArr = obj.optJSONArray("achievements") ?: JSONArray()
        val list = buildList {
            for (i in 0 until achArr.length()) {
                val a = achArr.optJSONObject(i) ?: continue
                add(
                    RetroAchievementItem(
                        id = a.optInt("id"),
                        title = a.optString("title"),
                        description = a.optString("description"),
                        points = a.optInt("points"),
                        badgeUrl = a.optString("badgeUrl"),
                        earned = a.optBoolean("earned"),
                        earnedHardcore = a.optBoolean("earnedHardcore"),
                        dateEarned = a.optString("dateEarned").takeIf { it.isNotBlank() }
                    )
                )
            }
        }
        RetroAchievementsSummary(
            gameId = obj.optInt("gameId"),
            title = obj.optString("title"),
            iconUrl = obj.optString("iconUrl").takeIf { it.isNotBlank() },
            numAwarded = obj.optInt("numAwarded"),
            numAwardedHardcore = obj.optInt("numAwardedHardcore"),
            numTotal = obj.optInt("numTotal"),
            pointsEarned = obj.optInt("pointsEarned"),
            pointsTotal = obj.optInt("pointsTotal"),
            completionPercent = obj.optInt("completionPercent"),
            achievements = list,
            fetchedAtMs = obj.optLong("fetchedAtMs", 0L)
        )
    }.getOrNull()

    private fun httpGet(urlStr: String): String? = runCatching {
        if (!urlStr.startsWith("https://")) return@runCatching null
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 8_000
            readTimeout = 12_000
            setRequestProperty("User-Agent", "PocketLauncher/1.0")
        }
        try {
            if (conn.responseCode in 200..299) {
                if (conn.contentLengthLong > MAX_RA_HTTP_BYTES) return@runCatching null
                val out = java.io.ByteArrayOutputStream()
                val buf = ByteArray(8 * 1024)
                var total = 0
                conn.inputStream.use { stream ->
                    while (true) {
                        val n = stream.read(buf)
                        if (n <= 0) break
                        total += n
                        if (total > MAX_RA_HTTP_BYTES) return@runCatching null
                        out.write(buf, 0, n)
                    }
                }
                out.toString(Charsets.UTF_8.name())
            } else null
        } finally {
            conn.disconnect()
        }
    }.getOrNull()
}
