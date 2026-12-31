package com.pocketlauncher.data.games

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.pocketlauncher.data.LauncherSettings
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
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
    val highestAwardKind: String? = null,
    val achievements: List<RetroAchievementItem> = emptyList(),
    val fetchedAtMs: Long = System.currentTimeMillis()
) {
    val isHardcore: Boolean get() = numAwardedHardcore > 0
    val isBeatenOrCompleted: Boolean
        get() = !highestAwardKind.isNullOrBlank() || (numTotal > 0 && completionPercent >= 100)
}

data class RaRecentAchievement(
    val id: Int,
    val gameId: Int,
    val gameTitle: String,
    val title: String,
    val description: String,
    val points: Int,
    val badgeUrl: String,
    val hardcore: Boolean,
    val dateAwarded: String
)

data class RaRecentGame(
    val gameId: Int,
    val title: String,
    val consoleName: String,
    val iconUrl: String?,
    val boxArtUrl: String?,
    val numAwarded: Int,
    val numAwardedHardcore: Int,
    val numTotal: Int
)

data class RaUserSummary(
    val username: String,
    val userPicUrl: String? = null,
    val totalPoints: Int,
    val totalSoftcorePoints: Int,
    val recentGames: List<RaRecentGame> = emptyList(),
    val recentAchievements: List<RaRecentAchievement> = emptyList(),
    val fetchedAtMs: Long = System.currentTimeMillis()
)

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
    private const val RA_USER_SUMMARY_FILE = "ra_user_summary.json"
    private const val MAX_DIRECT_HASH_BYTES = 128L * 1024L * 1024L // 128 MB cap to avoid stalling on giant ISOs
    private const val CACHE_TTL_MS = 6L * 60L * 60L * 1000L // 6 hours
    private const val USER_SUMMARY_TTL_MS = 15L * 60L * 1000L // 15 minutes

    private val _summariesByGameId = MutableStateFlow<Map<String, RetroAchievementsSummary>>(emptyMap())
    val summariesByGameId: StateFlow<Map<String, RetroAchievementsSummary>> = _summariesByGameId.asStateFlow()

    private val _userSummary = MutableStateFlow<RaUserSummary?>(null)
    val userSummary: StateFlow<RaUserSummary?> = _userSummary.asStateFlow()

    private val _loadingGameIds = MutableStateFlow<Set<String>>(emptySet())
    val loadingGameIds: StateFlow<Set<String>> = _loadingGameIds.asStateFlow()

    private val _scanProgress = MutableStateFlow<RaScanProgress?>(null)
    val scanProgress: StateFlow<RaScanProgress?> = _scanProgress.asStateFlow()

    private val raScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    private var activeScanJob: Job? = null

    fun clearAllCaches() {
        cancelLibraryScan()
        _summariesByGameId.value = emptyMap()
        _userSummary.value = null
        _loadingGameIds.value = emptySet()
        _scanProgress.value = null
        hashCache.clear()
        consoleListCache.clear()
    }

    @Volatile
    private var scanCancelRequested = false

    fun cancelLibraryScan() {
        scanCancelRequested = true
        val job = activeScanJob
        if (job != null && job.isActive) {
            job.cancel()
        } else {
            _scanProgress.value = null
        }
    }

    /**
     * Launches a full RetroAchievements library link & sync scan on a process-scoped
     * IO coroutine so closing Settings does not cancel or stall the scan.
     */
    fun launchLibraryScan(context: Context) {
        if (activeScanJob?.isActive == true) return
        val appContext = context.applicationContext
        scanCancelRequested = false
        val job = raScope.launch {
            val linked = scanAllLibrary(appContext)
            val wasCancelled = scanCancelRequested
            if (!wasCancelled) {
                runCatching { loadUserSummary(appContext, forceRefresh = true) }
                val localizedContext = LauncherSettings.localizedContext(appContext)
                withContext(Dispatchers.Main) {
                    android.widget.Toast.makeText(
                        localizedContext,
                        localizedContext.getString(com.pocketlauncher.R.string.pocket_hub_ra_scan_done, linked),
                        android.widget.Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }
        activeScanJob = job
        job.invokeOnCompletion {
            if (activeScanJob === job) {
                activeScanJob = null
            }
            if (_scanProgress.value != null) {
                _scanProgress.value = null
            }
        }
    }

    suspend fun scanAllLibrary(context: Context): Int = withContext(Dispatchers.IO) {
        val appContext = context.applicationContext
        val prefs = LauncherSettings.prefs.value
        val username = prefs.gameHubRaUsername?.takeIf { it.isNotBlank() } ?: return@withContext 0
        val apiKey = prefs.gameHubRaApiKey?.takeIf { it.isNotBlank() } ?: return@withContext 0
        loadCachesIfNeeded(appContext)

        val candidates = GameLibraryRepository.state.value.games.filter {
            !it.romUri.isNullOrBlank() && it.systemId != GameSystem.ANDROID.id &&
                GameSystem.fromId(it.systemId)?.raConsoleId != null
        }
        if (candidates.isEmpty()) return@withContext 0

        scanCancelRequested = false
        val completed = AtomicInteger(0)
        val matched = AtomicInteger(0)
        val updatedSummaries = _summariesByGameId.value.toMutableMap()
        val pendingLibraryUpdates = mutableMapOf<String, Pair<String?, Int>>()
        var hashesDirty = false
        var summariesDirty = false

        _scanProgress.value = RaScanProgress(
            active = true,
            currentTitle = candidates.first().cleanTitle,
            completed = 0,
            total = candidates.size,
            matchedCount = 0
        )

        try {
            // 1. Single fast API call to get user's completion progress (including HighestAwardKind) for all played games
            val userCompletionByGameId = withTimeoutOrNull(25_000L) {
                try {
                    fetchUserCompletionProgress(username, apiKey)
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Throwable) {
                    emptyMap()
                }
            } ?: emptyMap()

            // 2. Pre-warm per-console game lists once per console (cached locally, guarded by timeout)
            val distinctSystems = candidates
                .mapNotNull { g -> GameSystem.fromId(g.systemId)?.let { sys -> sys.raConsoleId?.let { id -> id to sys.displayName } } }
                .distinctBy { it.first }
            for ((consoleId, sysName) in distinctSystems) {
                if (scanCancelRequested || !currentCoroutineContext().isActive) break
                _scanProgress.value = RaScanProgress(
                    active = true,
                    currentTitle = sysName,
                    completed = 0,
                    total = candidates.size,
                    matchedCount = 0
                )
                withTimeoutOrNull(20_000L) {
                    try {
                        loadConsoleGameList(appContext, apiKey, consoleId)
                    } catch (e: CancellationException) {
                        throw e
                    } catch (_: Throwable) {
                        emptyList()
                    }
                }
            }

            // 3. Match every candidate ROM sequentially with gentle pacing & per-game timeout so RA never stalls
            for (game in candidates) {
                if (scanCancelRequested || !currentCoroutineContext().isActive) break
                _scanProgress.value = RaScanProgress(
                    active = true,
                    currentTitle = game.cleanTitle,
                    completed = completed.get(),
                    total = candidates.size,
                    matchedCount = matched.get()
                )
                val perGameMatched = withTimeoutOrNull(20_000L) {
                    try {
                        var hash = game.romHash
                        var raGameId = game.raGameId
                        var consoleGame: RaConsoleGame? = null
                        val consoleId = GameSystem.fromId(game.systemId)?.raConsoleId
                        val consoleList = if (consoleId != null) {
                            consoleListCache[consoleId] ?: loadConsoleGameList(appContext, apiKey, consoleId)
                        } else emptyList()

                        if (raGameId == null && game.systemId in directMd5Systems) {
                            val prevHash = hash
                            hash = hash ?: computeAndCacheHash(appContext, game, saveImmediately = false)
                            if (hash != null && prevHash == null) hashesDirty = true
                            if (hash != null && !scanCancelRequested) {
                                raGameId = lookupGameIdByHash(hash)
                                kotlinx.coroutines.delay(140L)
                            }
                        }
                        if (raGameId == null && consoleList.isNotEmpty() && !scanCancelRequested) {
                            raGameId = matchGameIdByTitle(game.cleanTitle, consoleList)
                                ?: matchGameIdByTitle(GameLibraryUtils.romBaseName(game.fileName), consoleList)
                        }
                        if (raGameId != null && !scanCancelRequested) {
                            consoleGame = consoleList.firstOrNull { it.id == raGameId }
                            if (game.romHash != hash || game.raGameId != raGameId) {
                                pendingLibraryUpdates[game.id] = hash to raGameId
                            }
                            val userProg = userCompletionByGameId[raGameId]
                            val existing = updatedSummaries[game.id]
                            val summary = when {
                                userProg != null -> {
                                    // Fetch full achievement list for games the user has actually played on RA,
                                    // preserving HighestAwardKind from API_GetUserCompletionProgress (which
                                    // API_GetGameInfoAndUserProgress often omits).
                                    val full = fetchGameProgress(username, apiKey, raGameId)
                                    kotlinx.coroutines.delay(180L)
                                    full?.copy(highestAwardKind = full.highestAwardKind ?: userProg.highestAwardKind) ?: userProg
                                }
                                existing != null && existing.gameId == raGameId -> existing
                                consoleGame != null -> RetroAchievementsSummary(
                                    gameId = raGameId,
                                    title = consoleGame.title,
                                    iconUrl = consoleGame.iconUrl,
                                    numAwarded = 0,
                                    numAwardedHardcore = 0,
                                    numTotal = consoleGame.numAchievements,
                                    pointsEarned = 0,
                                    pointsTotal = consoleGame.points,
                                    completionPercent = 0,
                                    highestAwardKind = null,
                                    achievements = emptyList()
                                )
                                else -> {
                                    val full = fetchGameProgress(username, apiKey, raGameId)
                                    kotlinx.coroutines.delay(180L)
                                    full
                                }
                            }
                            if (summary != null) {
                                updatedSummaries[game.id] = summary
                                summariesDirty = true
                            }
                            true
                        } else {
                            false
                        }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (_: Throwable) {
                        false
                    }
                } ?: false

                if (perGameMatched) {
                    val m = matched.incrementAndGet()
                    if (m % 10 == 0) {
                        val snapshot = updatedSummaries.toMap()
                        _summariesByGameId.value = snapshot
                        runCatching { saveRaCache(appContext, snapshot) }
                        if (pendingLibraryUpdates.isNotEmpty()) {
                            GameLibraryRepository.updateGameRaMetadataBatch(appContext, pendingLibraryUpdates.toMap())
                            pendingLibraryUpdates.clear()
                        }
                        if (hashesDirty) {
                            runCatching { saveHashCache(appContext) }
                            hashesDirty = false
                        }
                        summariesDirty = false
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
            matched.get()
        } finally {
            if (pendingLibraryUpdates.isNotEmpty()) {
                GameLibraryRepository.updateGameRaMetadataBatch(appContext, pendingLibraryUpdates.toMap())
                pendingLibraryUpdates.clear()
            }
            if (summariesDirty || updatedSummaries.size != _summariesByGameId.value.size) {
                val snapshot = updatedSummaries.toMap()
                _summariesByGameId.value = snapshot
                runCatching { saveRaCache(appContext, snapshot) }
            }
            if (hashesDirty) {
                runCatching { saveHashCache(appContext) }
            }
            _scanProgress.value = null
        }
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
        val normalizedKey: String,
        val iconUrl: String? = null,
        val numAchievements: Int = 0,
        val points: Int = 0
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

    @Volatile
    private var lastCompletionSyncMs: Long = 0L

    /**
     * Lightweight 1-request sync of user completion/beaten awards from API_GetUserCompletionProgress
     * so the bottom-screen trophy counter stays accurate even after app restarts or single-game loads.
     */
    suspend fun syncUserCompletionAwardsIfNeeded(context: Context, force: Boolean = false) = withContext(Dispatchers.IO) {
        loadCachesIfNeeded(context)
        val prefs = LauncherSettings.prefs.value
        val username = prefs.gameHubRaUsername?.takeIf { it.isNotBlank() } ?: return@withContext
        val apiKey = prefs.gameHubRaApiKey?.takeIf { it.isNotBlank() } ?: return@withContext
        val now = System.currentTimeMillis()
        if (!force && now - lastCompletionSyncMs < 30L * 60L * 1000L) return@withContext
        lastCompletionSyncMs = now

        val userCompletion = fetchUserCompletionProgress(username, apiKey)
        if (userCompletion.isEmpty()) return@withContext

        val games = GameLibraryRepository.state.value.games
        val updated = _summariesByGameId.value.toMutableMap()
        var changed = false
        for (game in games) {
            val existing = updated[game.id]
            val raId = game.raGameId ?: existing?.gameId ?: continue
            val prog = userCompletion[raId] ?: continue
            if (existing == null) {
                updated[game.id] = prog
                changed = true
            } else if (existing.highestAwardKind != prog.highestAwardKind ||
                prog.numAwarded > existing.numAwarded ||
                prog.numAwardedHardcore > existing.numAwardedHardcore
            ) {
                updated[game.id] = existing.copy(
                    highestAwardKind = prog.highestAwardKind ?: existing.highestAwardKind,
                    numAwarded = maxOf(existing.numAwarded, prog.numAwarded),
                    numAwardedHardcore = maxOf(existing.numAwardedHardcore, prog.numAwardedHardcore),
                    numTotal = maxOf(existing.numTotal, prog.numTotal),
                    completionPercent = maxOf(existing.completionPercent, prog.completionPercent)
                )
                changed = true
            }
        }
        if (changed) {
            _summariesByGameId.value = updated
            saveRaCache(context, updated)
        }
    }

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
            GameHubStorage.readCacheJson(context, customDataUri, RA_USER_SUMMARY_FILE)?.let { raw ->
                runCatching {
                    deserializeUserSummary(JSONObject(raw))?.let { _userSummary.value = it }
                }
            }
        }
    }

    suspend fun loadUserSummary(context: Context, forceRefresh: Boolean = false): RaUserSummary? {
        val prefs = LauncherSettings.prefs.value
        val username = prefs.gameHubRaUsername?.takeIf { it.isNotBlank() } ?: return null
        val apiKey = prefs.gameHubRaApiKey?.takeIf { it.isNotBlank() } ?: return null
        return withContext(Dispatchers.IO) {
            loadCachesIfNeeded(context)
            val cached = _userSummary.value
            if (!forceRefresh && cached != null &&
                cached.username.equals(username, ignoreCase = true) &&
                !cached.userPicUrl.isNullOrBlank() &&
                (System.currentTimeMillis() - cached.fetchedAtMs) < USER_SUMMARY_TTL_MS
            ) {
                return@withContext cached
            }
            val u = URLEncoder.encode(username, "UTF-8")
            val y = URLEncoder.encode(apiKey, "UTF-8")
            val url = "https://retroachievements.org/API/API_GetUserSummary.php?y=$y&u=$u&g=8&a=12"
            val body = httpGet(url) ?: return@withContext cached
            val parsed = parseUserSummaryJson(body, username) ?: return@withContext cached
            _userSummary.value = parsed
            saveUserSummaryCache(context, parsed)
            parsed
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
            val hasCompleteAchievements = cached != null && (cached.numTotal == 0 || cached.achievements.size >= cached.numTotal)
            if (!forceRefresh && cached != null && hasCompleteAchievements && (System.currentTimeMillis() - cached.fetchedAtMs) < CACHE_TTL_MS) {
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
                val fetched = fetchGameProgress(username, apiKey, raGameId) ?: return@withContext cached
                val summary = fetched.copy(
                    highestAwardKind = fetched.highestAwardKind ?: cached?.highestAwardKind
                )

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

    private fun computeAndCacheHash(context: Context, game: GameEntry, saveImmediately: Boolean = true): String? {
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
                        if (entry != null && (entry.size < 0L || entry.size <= MAX_DIRECT_HASH_BYTES)) {
                            computeRaCompatibleMd5(zis, game.systemId, entry.size)
                        } else null
                    }
                } else {
                    computeRaCompatibleMd5(stream, game.systemId, size)
                }
            }
        }.getOrNull() ?: return null

        hashCache[cacheKey] = computed
        if (saveImmediately) {
            saveHashCache(context)
        }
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
                // Strip 512-byte copier/SMC header if present.
                // When ZipEntry.size is unknown (-1L), read into memory to measure exact uncompressed length.
                if (fileSize < 0L) {
                    val out = java.io.ByteArrayOutputStream()
                    val buf = ByteArray(16 * 1024)
                    var total = 0L
                    while (true) {
                        val n = stream.read(buf)
                        if (n <= 0) break
                        total += n
                        if (total > MAX_DIRECT_HASH_BYTES) {
                            throw IllegalStateException("ROM exceeds max direct hash size")
                        }
                        out.write(buf, 0, n)
                    }
                    val bytes = out.toByteArray()
                    val offset = if (bytes.size > 512 && (bytes.size % 1024) == 512) 512 else 0
                    md.update(bytes, offset, bytes.size - offset)
                } else {
                    if (fileSize > 512L && (fileSize % 1024L) == 512L) {
                        val skipBuf = ByteArray(512)
                        readFully(stream, skipBuf)
                    }
                    feedStream(stream, md)
                }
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
                val iconUrl = RetroAchievementsUrls.resolveMediaUrl(obj.optString("ImageIcon"))
                add(
                    RaConsoleGame(
                        id = id,
                        title = title,
                        normalizedKey = normalizeRaTitle(title),
                        iconUrl = iconUrl,
                        numAchievements = obj.optInt("NumAchievements", 0),
                        points = obj.optInt("Points", 0)
                    )
                )
            }
        }
    }.getOrDefault(emptyList())

    internal fun normalizeRaTitle(raw: String): String =
        com.pocketlauncher.util.TextNormalization.normalizeTitleKey(raw, stripMetadataTags = true)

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
            val iconUrl = RetroAchievementsUrls.resolveMediaUrl(obj.optString("ImageIcon"))
            val numTotal = obj.optInt("NumAchievements", 0)
            val numAwarded = obj.optInt("NumAwardedToUser", 0)
            val numAwardedHardcore = obj.optInt("NumAwardedToUserHardcore", 0)

            val achievements = mutableListOf<RetroAchievementItem>()
            var pointsTotal = 0
            var pointsEarned = 0
            var earnedWinCondition = false
            var totalProgression = 0
            var earnedProgression = 0
            val achObj = obj.optJSONObject("Achievements")
            val achArrFallback = if (achObj == null) obj.optJSONArray("Achievements") else null
            fun parseAchObject(a: JSONObject) {
                val points = a.optInt("Points", 0)
                val achType = a.optString("type").lowercase(Locale.ROOT)
                val dateHardcore = a.optString("DateEarnedHardcore").takeIf { it.isNotBlank() && it != "null" }
                val dateSoftcore = a.optString("DateEarned").takeIf { it.isNotBlank() && it != "null" }
                val earnedHardcore = dateHardcore != null
                val earned = earnedHardcore || dateSoftcore != null
                if (achType == "win_condition" && earned) earnedWinCondition = true
                if (achType == "progression") {
                    totalProgression++
                    if (earned) earnedProgression++
                }
                pointsTotal += points
                if (earned) pointsEarned += points
                achievements += RetroAchievementItem(
                    id = a.optInt("ID", 0),
                    title = a.optString("Title"),
                    description = a.optString("Description"),
                    points = points,
                    badgeUrl = RetroAchievementsUrls.badgeUrl(a.optString("BadgeName"), earned),
                    earned = earned,
                    earnedHardcore = earnedHardcore,
                    dateEarned = dateHardcore ?: dateSoftcore
                )
            }
            if (achObj != null) {
                val keys = achObj.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    val a = achObj.optJSONObject(key) ?: continue
                    parseAchObject(a)
                }
            } else if (achArrFallback != null) {
                for (i in 0 until achArrFallback.length()) {
                    val a = achArrFallback.optJSONObject(i) ?: continue
                    parseAchObject(a)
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

            val rawAwardKind = obj.optString("HighestAwardKind")
                .takeIf { it.isNotBlank() && !it.equals("null", ignoreCase = true) }
            val inferredAwardKind = when {
                rawAwardKind != null -> rawAwardKind
                numTotal > 0 && completionPercent >= 100 -> if (numAwardedHardcore >= numTotal) "mastered" else "completed"
                earnedWinCondition && (totalProgression == 0 || earnedProgression >= totalProgression) -> "beaten"
                else -> null
            }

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
                highestAwardKind = inferredAwardKind,
                achievements = sortedAchievements
            )
        }.getOrNull()
    }

    internal fun parseUserSummaryJson(jsonText: String, username: String): RaUserSummary? = runCatching {
        val root = JSONObject(jsonText)
        fun raMediaUrl(raw: String?): String? {
            val trimmed = raw?.trim()?.takeIf { it.isNotBlank() && !it.equals("null", ignoreCase = true) } ?: return null
            return when {
                trimmed.startsWith("https://") -> trimmed
                trimmed.startsWith("/") -> "https://media.retroachievements.org$trimmed"
                else -> "https://media.retroachievements.org/$trimmed"
            }
        }
        val awardedObj = root.optJSONObject("Awarded")
        val recentGames = buildList {
            val arr = root.optJSONArray("RecentlyPlayed") ?: JSONArray()
            for (i in 0 until arr.length()) {
                val g = arr.optJSONObject(i) ?: continue
                val gId = g.optInt("GameID", 0)
                val title = g.optString("Title").trim()
                if (gId <= 0 || title.isBlank()) continue
                val aw = awardedObj?.optJSONObject(gId.toString())
                add(
                    RaRecentGame(
                        gameId = gId,
                        title = title,
                        consoleName = g.optString("ConsoleName").trim(),
                        iconUrl = raMediaUrl(g.optString("ImageIcon")),
                        boxArtUrl = raMediaUrl(g.optString("ImageBoxArt"))
                            ?: raMediaUrl(g.optString("ImageTitle"))
                            ?: raMediaUrl(g.optString("ImageIngame")),
                        numAwarded = aw?.optInt("NumAchieved", 0) ?: 0,
                        numAwardedHardcore = aw?.optInt("NumAchievedHardcore", 0) ?: 0,
                        numTotal = aw?.optInt("NumPossibleAchievements", g.optInt("NumPossibleAchievements", 0))
                            ?: g.optInt("NumPossibleAchievements", 0)
                    )
                )
            }
        }
        val recentAchievements = buildList {
            val recentObj = root.optJSONObject("RecentAchievements")
            if (recentObj != null) {
                val gameKeys = recentObj.keys()
                while (gameKeys.hasNext()) {
                    val gk = gameKeys.next()
                    val gameAchs = recentObj.optJSONObject(gk) ?: continue
                    val achKeys = gameAchs.keys()
                    while (achKeys.hasNext()) {
                        val ak = achKeys.next()
                        val a = gameAchs.optJSONObject(ak) ?: continue
                        val isAwarded = a.optString("IsAwarded") == "1" || a.optInt("IsAwarded", 0) == 1 ||
                            a.optString("DateAwarded").isNotBlank()
                        if (!isAwarded) continue
                        val rawBadge = a.optString("BadgeName").replace(RA_BADGE_UNSAFE_REGEX, "")
                        val badgeName = rawBadge.ifBlank { "00000" }
                        val hardcore = a.optString("HardcoreAchieved") == "1" || a.optInt("HardcoreAchieved", 0) == 1
                        add(
                            RaRecentAchievement(
                                id = a.optInt("ID", 0),
                                gameId = a.optInt("GameID", gk.toIntOrNull() ?: 0),
                                gameTitle = a.optString("GameTitle").trim(),
                                title = a.optString("Title").trim(),
                                description = a.optString("Description").trim(),
                                points = a.optInt("Points", 0),
                                badgeUrl = "https://media.retroachievements.org/Badge/$badgeName.png",
                                hardcore = hardcore,
                                dateAwarded = a.optString("DateAwarded").trim()
                            )
                        )
                    }
                }
            }
        }.sortedByDescending { it.dateAwarded }

        val resolvedUser = root.optString("User").takeIf { it.isNotBlank() } ?: username
        val resolvedPic = RetroAchievementsUrls.resolveMediaUrl(root.optString("UserPic"))
            ?: RetroAchievementsUrls.userPicUrl(resolvedUser)
        RaUserSummary(
            username = resolvedUser,
            userPicUrl = resolvedPic,
            totalPoints = root.optInt("TotalPoints", 0),
            totalSoftcorePoints = root.optInt("TotalSoftcorePoints", 0),
            recentGames = recentGames,
            recentAchievements = recentAchievements,
            fetchedAtMs = System.currentTimeMillis()
        )
    }.getOrNull()

    private fun saveUserSummaryCache(context: Context, summary: RaUserSummary) {
        synchronized(cacheWriteLock) {
            val customDataUri = LauncherSettings.prefs.value.gameHubDataTreeUri
            val root = JSONObject().apply {
                put("username", summary.username)
                if (summary.userPicUrl != null) put("userPicUrl", summary.userPicUrl)
                put("totalPoints", summary.totalPoints)
                put("totalSoftcorePoints", summary.totalSoftcorePoints)
                put("fetchedAtMs", summary.fetchedAtMs)
                put("recentGames", JSONArray().apply {
                    summary.recentGames.forEach { g ->
                        put(JSONObject().apply {
                            put("gameId", g.gameId)
                            put("title", g.title)
                            put("consoleName", g.consoleName)
                            if (g.iconUrl != null) put("iconUrl", g.iconUrl)
                            if (g.boxArtUrl != null) put("boxArtUrl", g.boxArtUrl)
                            put("numAwarded", g.numAwarded)
                            put("numAwardedHardcore", g.numAwardedHardcore)
                            put("numTotal", g.numTotal)
                        })
                    }
                })
                put("recentAchievements", JSONArray().apply {
                    summary.recentAchievements.forEach { a ->
                        put(JSONObject().apply {
                            put("id", a.id)
                            put("gameId", a.gameId)
                            put("gameTitle", a.gameTitle)
                            put("title", a.title)
                            put("description", a.description)
                            put("points", a.points)
                            put("badgeUrl", a.badgeUrl)
                            put("hardcore", a.hardcore)
                            put("dateAwarded", a.dateAwarded)
                        })
                    }
                })
            }
            GameHubStorage.writeCacheJson(context, customDataUri, RA_USER_SUMMARY_FILE, root.toString())
        }
    }

    private fun deserializeUserSummary(obj: JSONObject): RaUserSummary? = runCatching {
        val gamesArr = obj.optJSONArray("recentGames") ?: JSONArray()
        val games = buildList {
            for (i in 0 until gamesArr.length()) {
                val g = gamesArr.optJSONObject(i) ?: continue
                add(
                    RaRecentGame(
                        gameId = g.optInt("gameId"),
                        title = g.optString("title"),
                        consoleName = g.optString("consoleName"),
                        iconUrl = g.optString("iconUrl").takeIf { it.isNotBlank() },
                        boxArtUrl = g.optString("boxArtUrl").takeIf { it.isNotBlank() },
                        numAwarded = g.optInt("numAwarded"),
                        numAwardedHardcore = g.optInt("numAwardedHardcore"),
                        numTotal = g.optInt("numTotal")
                    )
                )
            }
        }
        val achArr = obj.optJSONArray("recentAchievements") ?: JSONArray()
        val achs = buildList {
            for (i in 0 until achArr.length()) {
                val a = achArr.optJSONObject(i) ?: continue
                add(
                    RaRecentAchievement(
                        id = a.optInt("id"),
                        gameId = a.optInt("gameId"),
                        gameTitle = a.optString("gameTitle"),
                        title = a.optString("title"),
                        description = a.optString("description"),
                        points = a.optInt("points"),
                        badgeUrl = a.optString("badgeUrl"),
                        hardcore = a.optBoolean("hardcore"),
                        dateAwarded = a.optString("dateAwarded")
                    )
                )
            }
        }
        RaUserSummary(
            username = obj.optString("username"),
            userPicUrl = obj.optString("userPicUrl").takeIf { it.isNotBlank() },
            totalPoints = obj.optInt("totalPoints"),
            totalSoftcorePoints = obj.optInt("totalSoftcorePoints"),
            recentGames = games,
            recentAchievements = achs,
            fetchedAtMs = obj.optLong("fetchedAtMs", 0L)
        )
    }.getOrNull()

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
                if (summary.highestAwardKind != null) put("highestAwardKind", summary.highestAwardKind)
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
            highestAwardKind = obj.optString("highestAwardKind").takeIf { it.isNotBlank() && !it.equals("null", ignoreCase = true) },
            achievements = list,
            fetchedAtMs = obj.optLong("fetchedAtMs", 0L)
        )
    }.getOrNull()

    private fun fetchUserCompletionProgress(username: String, apiKey: String): Map<Int, RetroAchievementsSummary> {
        val result = mutableMapOf<Int, RetroAchievementsSummary>()
        val u = URLEncoder.encode(username, "UTF-8")
        val y = URLEncoder.encode(apiKey, "UTF-8")
        var offset = 0
        val pageSize = 500
        repeat(4) { // up to 2,000 played games
            val url = "https://retroachievements.org/API/API_GetUserCompletionProgress.php?y=$y&u=$u&c=$pageSize&o=$offset"
            val body = httpGet(url) ?: return result
            val parsedCount = runCatching {
                val root = JSONObject(body)
                val arr = root.optJSONArray("Results") ?: return@runCatching 0
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val gameId = obj.optInt("GameID", 0)
                    if (gameId <= 0) continue
                    val title = obj.optString("Title")
                    if (title.isBlank()) continue
                    val rawIcon = obj.optString("ImageIcon").takeIf { it.isNotBlank() }
                    val iconUrl = rawIcon?.let {
                        if (it.startsWith("https://")) it
                        else if (it.startsWith("/")) "https://media.retroachievements.org$it"
                        else "https://media.retroachievements.org/$it"
                    }
                    val numAwarded = obj.optInt("NumAwarded", 0)
                    val numAwardedHardcore = obj.optInt("NumAwardedHardcore", 0)
                    val maxPossible = obj.optInt("MaxPossible", 0)
                    val pct = if (maxPossible > 0) ((maxOf(numAwarded, numAwardedHardcore) * 100f) / maxPossible).toInt().coerceIn(0, 100) else 0
                    val awardKind = obj.optString("HighestAwardKind")
                        .takeIf { it.isNotBlank() && !it.equals("null", ignoreCase = true) }
                    result[gameId] = RetroAchievementsSummary(
                        gameId = gameId,
                        title = title,
                        iconUrl = iconUrl,
                        numAwarded = numAwarded,
                        numAwardedHardcore = numAwardedHardcore,
                        numTotal = maxPossible,
                        pointsEarned = 0,
                        pointsTotal = 0,
                        completionPercent = pct,
                        highestAwardKind = awardKind,
                        achievements = emptyList()
                    )
                }
                arr.length()
            }.getOrDefault(0)
            if (parsedCount < pageSize) return result
            offset += parsedCount
        }
        return result
    }

    private fun httpGet(urlStr: String): String? {
        if (!urlStr.startsWith("https://")) return null
        var backoffMs = 1_000L
        repeat(3) { attempt ->
            if (Thread.currentThread().isInterrupted) return null
            val outcome = runCatching {
                val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 8_000
                    readTimeout = 15_000
                    setRequestProperty("User-Agent", "PocketLauncher/1.0")
                }
                try {
                    val code = conn.responseCode
                    if (code in 200..299) {
                        if (conn.contentLengthLong > MAX_RA_HTTP_BYTES) return@runCatching Pair(code, null as String?)
                        val out = java.io.ByteArrayOutputStream()
                        val buf = ByteArray(8 * 1024)
                        var total = 0
                        conn.inputStream.use { stream ->
                            while (true) {
                                if (Thread.currentThread().isInterrupted) return@runCatching Pair(code, null as String?)
                                val n = stream.read(buf)
                                if (n <= 0) break
                                total += n
                                if (total > MAX_RA_HTTP_BYTES) return@runCatching Pair(code, null as String?)
                                out.write(buf, 0, n)
                            }
                        }
                        Pair(code, out.toString(Charsets.UTF_8.name()))
                    } else {
                        val retryAfterSec = conn.getHeaderField("Retry-After")?.toLongOrNull()
                        if (code == 429 && retryAfterSec != null && retryAfterSec in 1..8) {
                            backoffMs = retryAfterSec * 1_000L
                        }
                        Pair(code, null as String?)
                    }
                } finally {
                    conn.disconnect()
                }
            }.getOrNull() ?: return null

            if (outcome.second != null) return outcome.second
            if ((outcome.first == 429 || outcome.first in 500..599) && attempt < 2) {
                var remaining = backoffMs
                while (remaining > 0L) {
                    if (scanCancelRequested || Thread.currentThread().isInterrupted) return null
                    val slice = minOf(remaining, 150L)
                    try {
                        Thread.sleep(slice)
                    } catch (_: InterruptedException) {
                        Thread.currentThread().interrupt()
                        return null
                    }
                    remaining -= slice
                }
                backoffMs = (backoffMs * 2).coerceAtMost(5_000L)
            } else {
                return null
            }
        }
        return null
    }
}
