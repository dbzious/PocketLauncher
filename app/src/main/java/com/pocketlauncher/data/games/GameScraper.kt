package com.pocketlauncher.data.games

import android.content.Context
import com.pocketlauncher.data.LauncherSettings
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale
import java.util.concurrent.atomic.AtomicInteger

data class ScrapedGameData(
    val title: String? = null,
    val description: String? = null,
    val developer: String? = null,
    val publisher: String? = null,
    val genre: String? = null,
    val releaseYear: String? = null,
    val players: String? = null,
    val rating: Float? = null,
    val coverUrl: String? = null,
    val screenshotUrl: String? = null,
    val titlescreenUrl: String? = null,
    val fanartUrl: String? = null,
    val marqueeUrl: String? = null,
    val physicalMediaUrl: String? = null,
    val box3dUrl: String? = null,
    val miximageUrl: String? = null,
    val videoUrl: String? = null
)

data class ScrapeProgress(
    val active: Boolean = false,
    val systemId: String? = null,
    val currentTitle: String = "",
    val completed: Int = 0,
    val total: Int = 0,
    val updatedCount: Int = 0
)

object GameScraper {
    private const val USER_AGENT = "PocketLauncher/1.0"
    private const val CONNECT_TIMEOUT_MS = 5_000
    private const val READ_TIMEOUT_MS = 8_000

    private val _progress = MutableStateFlow<ScrapeProgress?>(null)
    val progress: StateFlow<ScrapeProgress?> = _progress.asStateFlow()

    private val scraperScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun launchSingleGameScrape(context: Context, game: GameEntry) {
        if (_progress.value?.active == true) return
        val appContext = context.applicationContext
        scraperScope.launch {
            val ok = scrapeGame(appContext, game)
            val localizedContext = LauncherSettings.localizedContext(appContext)
            withContext(Dispatchers.Main) {
                android.widget.Toast.makeText(
                    localizedContext,
                    localizedContext.getString(
                        if (ok) com.pocketlauncher.R.string.game_hub_scrape_done
                        else com.pocketlauncher.R.string.game_hub_scrape_failed
                    ),
                    android.widget.Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    fun launchSystemsScrape(
        context: Context,
        systemIds: List<String>,
        onlyMissing: Boolean,
        label: String
    ) {
        if (_progress.value?.active == true) return
        val appContext = context.applicationContext
        scraperScope.launch {
            val count = scrapeSystems(appContext, systemIds, onlyMissing = onlyMissing)
            val localizedContext = LauncherSettings.localizedContext(appContext)
            withContext(Dispatchers.Main) {
                android.widget.Toast.makeText(
                    localizedContext,
                    localizedContext.getString(
                        com.pocketlauncher.R.string.settings_game_hub_scrape_system_done,
                        count,
                        label
                    ),
                    android.widget.Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    @Volatile
    private var cancelRequested = false

    internal data class LibretroSystemIndex(
        val boxarts: Map<String, List<String>>,
        val snaps: Map<String, List<String>>,
        val titles: Map<String, List<String>>
    )

    private val libretroIndexCache = java.util.concurrent.ConcurrentHashMap<String, LibretroSystemIndex>()
    private val indexLoadMutex = Mutex()

    fun cancelActiveScrape() {
        cancelRequested = true
    }

    suspend fun scrapeGame(context: Context, game: GameEntry): Boolean = withContext(Dispatchers.IO) {
        val system = GameSystem.fromId(game.systemId) ?: return@withContext false
        if (system == GameSystem.ANDROID) return@withContext false

        _progress.value = ScrapeProgress(
            active = true,
            systemId = system.id,
            currentTitle = game.cleanTitle,
            completed = 0,
            total = 1,
            updatedCount = 0
        )
        try {
            val perGameTimeoutMs = if (LauncherSettings.prefs.value.gameHubScrapeVideos) 90_000L else 45_000L
            withTimeoutOrNull(perGameTimeoutMs) {
                try {
                    scrapeSingleInternal(context, game, system, onlyMissing = false)
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Throwable) {
                    false
                }
            } ?: false
        } finally {
            _progress.value = null
        }
    }

    suspend fun scrapeSystem(context: Context, systemId: String, onlyMissing: Boolean = false): Int =
        scrapeSystems(context, listOf(systemId), onlyMissing = onlyMissing)

    suspend fun scrapeSystems(
        context: Context,
        systemIds: List<String>,
        onlyMissing: Boolean = false
    ): Int = withContext(Dispatchers.IO) {
        val validSystems = systemIds.distinct()
            .mapNotNull { GameSystem.fromId(it) }
            .filter { it != GameSystem.ANDROID }
        if (validSystems.isEmpty()) return@withContext 0

        val validIds = validSystems.map { it.id }.toSet()
        val allGames = GameLibraryRepository.state.value.games.filter { it.systemId in validIds }
        val games = if (onlyMissing) {
            allGames.filter { it.coverUri.isNullOrBlank() || it.description.isNullOrBlank() }
        } else allGames
        if (games.isEmpty()) return@withContext 0

        cancelRequested = false
        val prefs = LauncherSettings.prefs.value
        val hasScreenScraper = !prefs.gameHubScreenScraperUser.isNullOrBlank() && !prefs.gameHubScreenScraperPassword.isNullOrBlank()
        val perGameTimeoutMs = if (prefs.gameHubScrapeVideos) 90_000L else 45_000L
        // ScreenScraper free accounts allow limited parallel threads; Libretro CDN handles higher concurrency well
        val concurrency = if (hasScreenScraper) 2 else 4
        val semaphore = Semaphore(concurrency)
        val completedCount = AtomicInteger(0)
        val updatedCount = AtomicInteger(0)
        val metaLock = Mutex()
        val pendingMetaBySystem = mutableMapOf<String, MutableMap<String, LocalGameMetadata>>()

        _progress.value = ScrapeProgress(
            active = true,
            systemId = validSystems.first().id,
            currentTitle = games.first().cleanTitle,
            completed = 0,
            total = games.size,
            updatedCount = 0
        )

        try {
            coroutineScope {
                games.map { game ->
                    async {
                        if (cancelRequested) return@async
                        semaphore.withPermit {
                            if (cancelRequested) return@withPermit
                            val system = GameSystem.fromId(game.systemId) ?: return@withPermit
                            _progress.value = ScrapeProgress(
                                active = true,
                                systemId = system.id,
                                currentTitle = game.cleanTitle,
                                completed = completedCount.get(),
                                total = games.size,
                                updatedCount = updatedCount.get()
                            )
                            val metaEntry = withTimeoutOrNull(perGameTimeoutMs) {
                                try {
                                    scrapeSingleBatchEntry(context, game, system, onlyMissing = onlyMissing)
                                } catch (e: CancellationException) {
                                    throw e
                                } catch (_: Throwable) {
                                    null
                                }
                            }
                            if (metaEntry != null) {
                                updatedCount.incrementAndGet()
                                metaLock.withLock {
                                    pendingMetaBySystem
                                        .getOrPut(system.id) { mutableMapOf() }[metaEntry.baseKey] = metaEntry
                                }
                            }
                            val done = completedCount.incrementAndGet()
                            _progress.value = ScrapeProgress(
                                active = !cancelRequested,
                                systemId = system.id,
                                currentTitle = game.cleanTitle,
                                completed = done,
                                total = games.size,
                                updatedCount = updatedCount.get()
                            )
                        }
                    }
                }.awaitAll()
            }

            // Flush metadata JSON once per system instead of once per game
            val customDataUri = prefs.gameHubDataTreeUri
            pendingMetaBySystem.forEach { (sysId, newMeta) ->
                if (newMeta.isNotEmpty()) {
                    runCatching {
                        val merged = GameHubStorage.readSystemMetadata(context, customDataUri, sysId).toMutableMap()
                        merged.putAll(newMeta)
                        GameHubStorage.writeSystemMetadata(context, customDataUri, sysId, merged)
                    }
                }
            }
            updatedCount.get()
        } finally {
            _progress.value = null
        }
    }

    private suspend fun scrapeSingleInternal(
        context: Context,
        game: GameEntry,
        system: GameSystem,
        onlyMissing: Boolean
    ): Boolean {
        val meta = scrapeSingleBatchEntry(context, game, system, onlyMissing = onlyMissing) ?: return false
        val customDataUri = LauncherSettings.prefs.value.gameHubDataTreeUri
        val existingMeta = GameHubStorage.readSystemMetadata(context, customDataUri, system.id).toMutableMap()
        existingMeta[meta.baseKey] = meta
        GameHubStorage.writeSystemMetadata(context, customDataUri, system.id, existingMeta)
        return true
    }

    private suspend fun scrapeSingleBatchEntry(
        context: Context,
        game: GameEntry,
        system: GameSystem,
        onlyMissing: Boolean
    ): LocalGameMetadata? {
        val prefs = LauncherSettings.prefs.value
        val customDataUri = prefs.gameHubDataTreeUri
        val baseName = GameLibraryUtils.romBaseName(game.fileName)
        val baseKey = baseName.lowercase(Locale.ROOT)
        val preferredLang = Locale.getDefault().language.lowercase(Locale.ROOT)

        val provider = prefs.gameHubScraperProvider.uppercase(Locale.ROOT)
        var scraped: ScrapedGameData? = null

        // 1. Try ScreenScraper when selected (or AUTO) and credentials are configured
        val ssUser = prefs.gameHubScreenScraperUser
        val ssPass = prefs.gameHubScreenScraperPassword
        if ((provider == "AUTO" || provider == "SCREENSCRAPER") &&
            !ssUser.isNullOrBlank() && !ssPass.isNullOrBlank() && system.screenScraperSystemId != null
        ) {
            scraped = fetchFromScreenScraper(
                game = game,
                systemId = system.screenScraperSystemId,
                user = ssUser,
                pass = ssPass,
                lang = preferredLang,
                preferredRegion = prefs.gameHubScraperRegion
            )
        }

        // 2. Try TheGamesDB when selected (or AUTO fallback) and API key is configured
        val tgdbKey = prefs.gameHubTgdbApiKey
        if (scraped == null &&
            (provider == "TGDB" || provider == "AUTO") &&
            !tgdbKey.isNullOrBlank() && system.tgdbPlatformId != null
        ) {
            scraped = fetchFromTheGamesDb(
                game = game,
                platformId = system.tgdbPlatformId,
                apiKey = tgdbKey
            )
        }

        // 3. Fallback to Libretro Thumbnails (GitHub raw CDN + cached system tree index) for missing art
        val libretroFallback = if (system.libretroSystemName != null) {
            val index = loadLibretroIndex(context, customDataUri, system)
            buildLibretroFallback(
                libretroSystemName = system.libretroSystemName,
                game = game,
                preferredRegion = prefs.gameHubScraperRegion,
                index = index
            )
        } else null

        val merged = mergeScrapedData(scraped, libretroFallback) ?: return null

        suspend fun downloadIfNeeded(
            enabled: Boolean,
            url: String?,
            existingUri: String?,
            mediaType: String,
            isVideo: Boolean = false
        ): String? {
            if (!enabled || url.isNullOrBlank()) return null
            if (onlyMissing && !existingUri.isNullOrBlank()) return null
            val bytes = downloadBytes(url, if (isVideo) MAX_HTTP_VIDEO_BYTES else MAX_HTTP_IMAGE_BYTES) ?: return null
            if (bytes.size < 256) return null
            val ext = if (isVideo) guessVideoExtension(url) else guessImageExtension(url, bytes)
            return GameHubStorage.saveMediaBytes(
                context = context,
                customTreeUri = customDataUri,
                systemId = system.id,
                mediaType = mediaType,
                baseName = baseName,
                extension = ext,
                bytes = bytes
            )
        }

        // Download only media assets actually used in PocketHub and enabled by user settings
        val downloaded = coroutineScope {
            val coverDef = async { downloadIfNeeded(prefs.gameHubScrapeCovers, merged.coverUrl, game.coverUri, GameHubStorage.MEDIA_COVERS) }
            val shotDef = async { downloadIfNeeded(prefs.gameHubScrapeScreenshots, merged.screenshotUrl, game.screenshotUri, GameHubStorage.MEDIA_SCREENSHOTS) }
            val fanartDef = async { downloadIfNeeded(prefs.gameHubScrapeFanart, merged.fanartUrl, game.fanartUri, GameHubStorage.MEDIA_FANART) }
            val marqueeDef = async { downloadIfNeeded(prefs.gameHubScrapeMarquees, merged.marqueeUrl, game.marqueeUri, GameHubStorage.MEDIA_MARQUEES) }
            val physicalDef = async { downloadIfNeeded(prefs.gameHubScrapePhysicalMedia, merged.physicalMediaUrl, game.physicalMediaUri, GameHubStorage.MEDIA_PHYSICAL) }
            val videoDef = async { downloadIfNeeded(prefs.gameHubScrapeVideos, merged.videoUrl, game.videoUri, GameHubStorage.MEDIA_VIDEOS, isVideo = true) }
            listOf(
                coverDef.await(),
                shotDef.await(),
                fanartDef.await(),
                marqueeDef.await(),
                physicalDef.await(),
                videoDef.await()
            )
        }

        val downloadedAny = downloaded.any { it != null }
        val newCover = downloaded[0] ?: game.coverUri
        val newShot = downloaded[1] ?: game.screenshotUri
        val newFanart = downloaded[2] ?: game.fanartUri
        val newMarquee = downloaded[3] ?: game.marqueeUri
        val newPhysical = downloaded[4] ?: game.physicalMediaUri
        val newVideo = downloaded[5] ?: game.videoUri

        val applyMetadata = prefs.gameHubScrapeMetadata
        val hasMetadata = applyMetadata && (listOf(
            merged.title,
            merged.description,
            merged.developer,
            merged.publisher,
            merged.genre,
            merged.releaseYear,
            merged.players
        ).any { !it.isNullOrBlank() } || merged.rating != null)

        if (!downloadedAny && !hasMetadata) return null

        val newScrapedTitle = if (applyMetadata) merged.title?.takeIf { it.isNotBlank() } ?: game.scrapedTitle else game.scrapedTitle
        val resolvedTitle = if (game.useFileNameAsTitle) {
            GameLibraryUtils.romBaseName(game.fileName)
        } else {
            newScrapedTitle ?: game.cleanTitle
        }
        val updatedEntry = game.copy(
            cleanTitle = resolvedTitle,
            scrapedTitle = newScrapedTitle,
            coverUri = newCover,
            screenshotUri = newShot,
            fanartUri = newFanart,
            marqueeUri = newMarquee,
            physicalMediaUri = newPhysical,
            videoUri = newVideo,
            description = if (applyMetadata) merged.description ?: game.description else game.description,
            developer = if (applyMetadata) merged.developer ?: game.developer else game.developer,
            publisher = if (applyMetadata) merged.publisher ?: game.publisher else game.publisher,
            genre = if (applyMetadata) merged.genre ?: game.genre else game.genre,
            releaseYear = if (applyMetadata) merged.releaseYear ?: game.releaseYear else game.releaseYear,
            players = if (applyMetadata) merged.players ?: game.players else game.players,
            rating = if (applyMetadata) merged.rating ?: game.rating else game.rating
        )

        GameLibraryRepository.updateGameEntry(context, updatedEntry)

        return LocalGameMetadata(
            baseKey = baseKey,
            name = updatedEntry.cleanTitle,
            description = updatedEntry.description,
            developer = updatedEntry.developer,
            publisher = updatedEntry.publisher,
            genre = updatedEntry.genre,
            releaseYear = updatedEntry.releaseYear,
            players = updatedEntry.players,
            rating = updatedEntry.rating,
            isFavorite = updatedEntry.isFavorite,
            playCount = updatedEntry.playCount,
            lastPlayedMs = updatedEntry.lastPlayedMs
        )
    }

    private fun fetchFromScreenScraper(
        game: GameEntry,
        systemId: Int,
        user: String,
        pass: String,
        lang: String,
        preferredRegion: String = "eu"
    ): ScrapedGameData? {
        val devId = com.pocketlauncher.BuildConfig.SCREENSCRAPER_DEV_ID
        val devPassword = com.pocketlauncher.BuildConfig.SCREENSCRAPER_DEV_PASSWORD
        val params = buildList {
            if (devId.isNotBlank() && devPassword.isNotBlank()) {
                add("devid=${encode(devId)}")
                add("devpassword=${encode(devPassword)}")
            }
            add("softname=${encode("PocketLauncher")}")
            add("output=json")
            add("ssid=${encode(user)}")
            add("sspassword=${encode(pass)}")
            add("romtype=rom")
            add("systemeid=$systemId")
            add("romnom=${encode(game.fileName)}")
            if (!game.romHash.isNullOrBlank()) {
                add("md5=${encode(game.romHash)}")
            }
        }
        val url = "https://api.screenscraper.fr/api2/jeuInfos.php?${params.joinToString("&")}"
        val body = httpGetText(url) ?: return null
        return parseScreenScraperResponse(body, lang, preferredRegion)
    }

    private fun fetchFromTheGamesDb(
        game: GameEntry,
        platformId: Int,
        apiKey: String
    ): ScrapedGameData? {
        val queryName = game.cleanTitle.ifBlank { GameLibraryUtils.romBaseName(game.fileName) }
        val url = "https://api.thegamesdb.net/v1/Games/ByGameName" +
            "?apikey=${encode(apiKey)}" +
            "&name=${encode(queryName)}" +
            "&filter[platform]=$platformId" +
            "&fields=players,publishers,genres,overview,rating" +
            "&include=boxart"
        val body = httpGetText(url) ?: return null
        return parseTheGamesDbResponse(body, queryName)
    }

    internal fun parseTheGamesDbResponse(
        jsonText: String,
        targetTitle: String
    ): ScrapedGameData? = runCatching {
        val root = JSONObject(jsonText)
        val data = root.optJSONObject("data") ?: return null
        val gamesArr = data.optJSONArray("games") ?: return null
        if (gamesArr.length() == 0) return null

        val targetKey = normalizeMatchKey(targetTitle)
        var bestObj: JSONObject? = null
        var bestScore = Int.MIN_VALUE
        for (i in 0 until gamesArr.length()) {
            val g = gamesArr.optJSONObject(i) ?: continue
            val gTitle = g.optString("game_title").trim()
            if (gTitle.isBlank()) continue
            val gKey = normalizeMatchKey(gTitle)
            val score = when {
                gKey == targetKey -> 1000
                gKey.startsWith(targetKey) || targetKey.startsWith(gKey) -> 500 - kotlin.math.abs(gKey.length - targetKey.length)
                else -> -kotlin.math.abs(gKey.length - targetKey.length)
            }
            if (score > bestScore) {
                bestScore = score
                bestObj = g
            }
        }
        val chosen = bestObj ?: return null
        val gameIdStr = chosen.optInt("id", 0).takeIf { it > 0 }?.toString()
        val title = chosen.optString("game_title").trim().takeIf { it.isNotBlank() }
        val overview = chosen.optString("overview").trim().takeIf { it.isNotBlank() }
        val releaseYear = GameLibraryUtils.extractYear(chosen.optString("release_date"))
        val players = chosen.optInt("players", 0).takeIf { it > 0 }?.toString()

        // Extract images from include.boxart
        var coverUrl: String? = null
        var screenshotUrl: String? = null
        var fanartUrl: String? = null
        var marqueeUrl: String? = null

        val boxartInc = root.optJSONObject("include")?.optJSONObject("boxart")
        val baseUrlObj = boxartInc?.optJSONObject("base_url")
        val baseUrl = baseUrlObj?.optString("large")?.takeIf { it.isNotBlank() }
            ?: baseUrlObj?.optString("medium")?.takeIf { it.isNotBlank() }
            ?: baseUrlObj?.optString("original")?.takeIf { it.isNotBlank() }
        val imagesForGame = gameIdStr?.let { boxartInc?.optJSONObject("data")?.optJSONArray(it) }
        if (!baseUrl.isNullOrBlank() && imagesForGame != null) {
            for (i in 0 until imagesForGame.length()) {
                val img = imagesForGame.optJSONObject(i) ?: continue
                val type = img.optString("type").lowercase(Locale.ROOT)
                val side = img.optString("side").lowercase(Locale.ROOT)
                val file = img.optString("filename").trim().takeIf { it.isNotBlank() } ?: continue
                val full = "$baseUrl$file"
                when {
                    type == "boxart" && (side == "front" || coverUrl == null) -> coverUrl = full
                    type == "screenshot" && screenshotUrl == null -> screenshotUrl = full
                    type == "fanart" && fanartUrl == null -> fanartUrl = full
                    type == "clearlogo" && marqueeUrl == null -> marqueeUrl = full
                }
            }
        }

        ScrapedGameData(
            title = title,
            description = overview,
            releaseYear = releaseYear,
            players = players,
            coverUrl = coverUrl,
            screenshotUrl = screenshotUrl,
            fanartUrl = fanartUrl,
            marqueeUrl = marqueeUrl
        )
    }.getOrNull()

    internal fun parseScreenScraperResponse(
        jsonText: String,
        preferredLang: String = "en",
        preferredRegion: String = "us"
    ): ScrapedGameData? {
        return runCatching {
            val root = JSONObject(jsonText)
            val jeu = root.optJSONObject("response")?.optJSONObject("jeu") ?: return null
            val regionOrder = listOf(preferredRegion.lowercase(Locale.ROOT), "us", "eu", "wor", "ss", "jp", "").distinct()

            val title = pickLocalizedText(jeu.optJSONArray("noms"), "region", regionOrder)
            val description = pickLocalizedText(
                jeu.optJSONArray("synopsis"),
                "langue",
                listOf(preferredLang, "en", "es", "fr")
            )
            val developer = jeu.optJSONObject("developpeur")?.optString("text")?.takeIf { it.isNotBlank() }
            val publisher = jeu.optJSONObject("editeur")?.optString("text")?.takeIf { it.isNotBlank() }
            val players = jeu.optJSONObject("joueurs")?.optString("text")?.takeIf { it.isNotBlank() }
            val rating = GameLibraryUtils.normalizeRating(
                jeu.optJSONObject("note")?.optString("text")?.toFloatOrNull()
            )
            val releaseYear = GameLibraryUtils.extractYear(
                pickLocalizedText(jeu.optJSONArray("dates"), "region", regionOrder)
            )
            val genre = extractFirstGenre(jeu.optJSONArray("genres"), preferredLang)

            val medias = jeu.optJSONArray("medias")
            fun pickMedia(vararg types: String): String? {
                if (medias == null) return null
                for (type in types) {
                    val matches = mutableListOf<Pair<String, String>>()
                    for (i in 0 until medias.length()) {
                        val m = medias.optJSONObject(i) ?: continue
                        if (!m.optString("type").equals(type, ignoreCase = true)) continue
                        val url = m.optString("url").takeIf { it.isNotBlank() } ?: continue
                        val region = m.optString("region").lowercase(Locale.ROOT)
                        matches += region to url
                    }
                    if (matches.isNotEmpty()) {
                        for (reg in regionOrder) {
                            matches.firstOrNull { it.first == reg }?.let { return it.second }
                        }
                        return matches.first().second
                    }
                }
                return null
            }

            ScrapedGameData(
                title = title,
                description = description,
                developer = developer,
                publisher = publisher,
                genre = genre,
                releaseYear = releaseYear,
                players = players,
                rating = rating,
                coverUrl = pickMedia("box-2D", "box-3D", "mixrbv2"),
                screenshotUrl = pickMedia("ss", "sstitle"),
                fanartUrl = pickMedia("fanart"),
                marqueeUrl = pickMedia("wheel-hd", "wheel", "marquee"),
                physicalMediaUrl = pickMedia("support-2D", "support-texture"),
                videoUrl = pickMedia("video-normalized", "video")
            )
        }.getOrNull()
    }

    private suspend fun loadLibretroIndex(
        context: Context,
        customDataUri: String?,
        system: GameSystem
    ): LibretroSystemIndex? {
        libretroIndexCache[system.id]?.let { return it }
        val repoName = system.libretroSystemName?.replace(' ', '_') ?: return null
        return indexLoadMutex.withLock {
            libretroIndexCache[system.id]?.let { return@withLock it }
            val cacheFile = "libretro_idx_${system.id}.json"
            val cachedJson = GameHubStorage.readCacheJson(context, customDataUri, cacheFile)
            val parsedCached = cachedJson?.let { parseLibretroIndexCache(it) }
            if (parsedCached != null) {
                libretroIndexCache[system.id] = parsedCached
                return@withLock parsedCached
            }

            val apiUrl = "https://api.github.com/repos/libretro-thumbnails/$repoName/git/trees/master?recursive=1"
            val rawTree = httpGetText(apiUrl) ?: return@withLock null
            val parsed = parseLibretroGitTree(rawTree) ?: return@withLock null
            libretroIndexCache[system.id] = parsed
            runCatching {
                GameHubStorage.writeCacheJson(context, customDataUri, cacheFile, serializeLibretroIndex(parsed))
            }
            parsed
        }
    }

    private fun parseLibretroGitTree(rawJson: String): LibretroSystemIndex? = runCatching {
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

    private fun serializeLibretroIndex(idx: LibretroSystemIndex): String {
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

    private fun parseLibretroIndexCache(raw: String): LibretroSystemIndex? = runCatching {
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

    private val ACCENTS_REGEX = Regex("""\p{Mn}+""")
    private val PAREN_REGEX = Regex("""\([^)]*\)""")
    private val BRACKET_REGEX = Regex("""\[[^\]]*]""")
    private val NON_ALNUM_REGEX = Regex("""[^a-z0-9]+""")
    private val MULTI_SPACE_REGEX = Regex("""\s+""")
    private val LIBRETRO_UNSAFE_REGEX = Regex("""[&*/:`<>?\\|"]""")
    private const val MAX_HTTP_TEXT_BYTES = 16 * 1024 * 1024
    private const val MAX_HTTP_IMAGE_BYTES = 10 * 1024 * 1024
    private const val MAX_HTTP_VIDEO_BYTES = 40 * 1024 * 1024

    internal fun normalizeMatchKey(raw: String): String {
        val noAccents = java.text.Normalizer.normalize(raw, java.text.Normalizer.Form.NFD)
            .replace(ACCENTS_REGEX, "")
        return noAccents
            .replace(PAREN_REGEX, " ")
            .replace(BRACKET_REGEX, " ")
            .lowercase(Locale.ROOT)
            .replace(NON_ALNUM_REGEX, " ")
            .replace(MULTI_SPACE_REGEX, " ")
            .trim()
    }

    internal fun pickBestLibretroMatch(
        candidates: List<String>,
        preferredRegion: String
    ): String? {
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

    internal fun buildLibretroFallback(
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
            map[normKey]?.let { return pickBestLibretroMatch(it, preferredRegion) }
            // Soft prefix match when ROM title omits subtitle or vice versa
            if (normKey.length >= 6) {
                val partial = map.entries.firstOrNull { (k, _) ->
                    k.startsWith(normKey) || normKey.startsWith(k)
                }?.value
                if (partial != null) return pickBestLibretroMatch(partial, preferredRegion)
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

        // Fallback when GitHub tree index couldn't be fetched
        val rawBase = sanitizeLibretroName(GameLibraryUtils.romBaseName(game.fileName))
        val clean = sanitizeLibretroName(game.cleanTitle)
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

    internal fun sanitizeLibretroName(name: String): String =
        name.replace(LIBRETRO_UNSAFE_REGEX, "_").trim()

    private fun mergeScrapedData(primary: ScrapedGameData?, fallback: ScrapedGameData?): ScrapedGameData? {
        if (primary == null) return fallback
        if (fallback == null) return primary
        return primary.copy(
            coverUrl = primary.coverUrl ?: fallback.coverUrl,
            screenshotUrl = primary.screenshotUrl ?: fallback.screenshotUrl,
            titlescreenUrl = primary.titlescreenUrl ?: fallback.titlescreenUrl,
            fanartUrl = primary.fanartUrl ?: fallback.fanartUrl,
            marqueeUrl = primary.marqueeUrl ?: fallback.marqueeUrl,
            physicalMediaUrl = primary.physicalMediaUrl ?: fallback.physicalMediaUrl,
            box3dUrl = primary.box3dUrl ?: fallback.box3dUrl,
            miximageUrl = primary.miximageUrl ?: fallback.miximageUrl,
            videoUrl = primary.videoUrl ?: fallback.videoUrl
        )
    }

    private fun pickLocalizedText(arr: JSONArray?, keyField: String, priorities: List<String>): String? {
        if (arr == null || arr.length() == 0) return null
        val entries = mutableListOf<Pair<String, String>>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val text = obj.optString("text").trim().takeIf { it.isNotBlank() } ?: continue
            val key = obj.optString(keyField).lowercase(Locale.ROOT)
            entries += key to text
        }
        if (entries.isEmpty()) return null
        for (pref in priorities) {
            entries.firstOrNull { it.first == pref }?.let { return it.second }
        }
        return entries.first().second
    }

    private fun extractFirstGenre(genresArr: JSONArray?, preferredLang: String): String? {
        if (genresArr == null || genresArr.length() == 0) return null
        val first = genresArr.optJSONObject(0) ?: return null
        return pickLocalizedText(first.optJSONArray("noms"), "langue", listOf(preferredLang, "en", "es"))
    }

    private fun isSafeHttpsUrl(urlStr: String): Boolean {
        val lower = urlStr.trim().lowercase(Locale.ROOT)
        return lower.startsWith("https://")
    }

    private fun readBoundedBytes(stream: java.io.InputStream, maxBytes: Int): ByteArray? {
        val out = java.io.ByteArrayOutputStream()
        val buf = ByteArray(8 * 1024)
        var total = 0
        while (true) {
            val n = stream.read(buf)
            if (n <= 0) break
            total += n
            if (total > maxBytes) return null
            out.write(buf, 0, n)
        }
        return out.toByteArray()
    }

    private fun httpGetText(urlStr: String): String? = runCatching {
        if (!isSafeHttpsUrl(urlStr)) return@runCatching null
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            setRequestProperty("User-Agent", USER_AGENT)
        }
        try {
            if (conn.responseCode in 200..299) {
                if (conn.contentLengthLong > MAX_HTTP_TEXT_BYTES) return@runCatching null
                val bytes = conn.inputStream.use { readBoundedBytes(it, MAX_HTTP_TEXT_BYTES) } ?: return@runCatching null
                bytes.toString(Charsets.UTF_8)
            } else null
        } finally {
            conn.disconnect()
        }
    }.getOrNull()

    private fun downloadBytes(urlStr: String, maxBytes: Int = MAX_HTTP_IMAGE_BYTES): ByteArray? = runCatching {
        if (!isSafeHttpsUrl(urlStr)) return@runCatching null
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            instanceFollowRedirects = true
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = if (maxBytes > MAX_HTTP_IMAGE_BYTES) 25_000 else READ_TIMEOUT_MS
            setRequestProperty("User-Agent", USER_AGENT)
        }
        try {
            if (conn.responseCode in 200..299) {
                if (conn.contentLengthLong > maxBytes) return@runCatching null
                conn.inputStream.use { readBoundedBytes(it, maxBytes) }
            } else null
        } finally {
            conn.disconnect()
        }
    }.getOrNull()

    private fun guessVideoExtension(url: String): String {
        val lower = url.substringBefore('?').lowercase(Locale.ROOT)
        return when {
            lower.endsWith(".webm") -> "webm"
            lower.endsWith(".mkv") -> "mkv"
            else -> "mp4"
        }
    }

    private fun guessImageExtension(url: String, bytes: ByteArray): String {
        if (bytes.size >= 3 && bytes[0] == 0xFF.toByte() && bytes[1] == 0xD8.toByte()) return "jpg"
        if (bytes.size >= 4 && bytes[0] == 0x89.toByte() && bytes[1] == 0x50.toByte()) return "png"
        val lower = url.lowercase(Locale.ROOT)
        return when {
            lower.endsWith(".jpg") || lower.endsWith(".jpeg") -> "jpg"
            lower.endsWith(".webp") -> "webp"
            else -> "png"
        }
    }

    private fun encode(value: String): String = URLEncoder.encode(value, "UTF-8")

    private fun encodePathSegment(segment: String): String =
        URLEncoder.encode(segment, "UTF-8").replace("+", "%20")
}
