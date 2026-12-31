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

object GameScraper {
    private const val USER_AGENT = "PocketLauncher/1.0"
    private const val CONNECT_TIMEOUT_MS = 10_000
    private const val READ_TIMEOUT_MS = 20_000

    internal enum class ScreenScraperError { NONE, QUOTA_EXCEEDED, AUTH_FAILED }

    @Volatile
    private var lastScreenScraperError: ScreenScraperError = ScreenScraperError.NONE

    private val _progress = MutableStateFlow<ScrapeProgress?>(null)
    val progress: StateFlow<ScrapeProgress?> = _progress.asStateFlow()

    private val _lastFailedGameIds = MutableStateFlow<List<String>>(emptyList())
    val lastFailedGameIds: StateFlow<List<String>> = _lastFailedGameIds.asStateFlow()

    private val _pendingReview = MutableStateFlow<PendingSingleScrapeReview?>(null)
    val pendingReview: StateFlow<PendingSingleScrapeReview?> = _pendingReview.asStateFlow()

    private val _pendingRetry = MutableStateFlow<PendingSingleScrapeRetry?>(null)
    val pendingRetry: StateFlow<PendingSingleScrapeRetry?> = _pendingRetry.asStateFlow()

    private val _pendingChoices = MutableStateFlow<PendingSingleScrapeChoices?>(null)
    val pendingChoices: StateFlow<PendingSingleScrapeChoices?> = _pendingChoices.asStateFlow()

    fun dismissPendingRetry() {
        _pendingRetry.value = null
    }

    fun dismissPendingChoices() {
        _pendingChoices.value = null
    }

    fun editQueryFromPendingChoices() {
        val current = _pendingChoices.value ?: return
        _pendingChoices.value = null
        _pendingRetry.value = PendingSingleScrapeRetry(
            game = current.game,
            providerOverride = current.providerOverride,
            lastQuery = current.query
        )
    }

    fun selectPendingChoice(context: Context, candidate: ScrapeMatchCandidate) {
        val choices = _pendingChoices.value ?: return
        _pendingChoices.value = null
        val appContext = context.applicationContext
        scraperScope.launch {
            val prefs = LauncherSettings.prefs.value
            cancelRequested = false
            _progress.value = ScrapeProgress(
                active = true,
                systemId = choices.system.id,
                currentTitle = candidate.title,
                completed = 0,
                total = 1,
                updatedCount = 0
            )
            val staged = try {
                val perGameTimeoutMs = if (prefs.gameHubScrapeVideos) 150_000L else 90_000L
                withTimeoutOrNull(perGameTimeoutMs) {
                    val hydrated = hydrateCandidateData(candidate, prefs)
                    stageMediaForReview(appContext, choices.game, choices.system, hydrated)
                }
            } finally {
                _progress.value = null
            }
            if (staged != null) {
                cancelPendingReview()
                _pendingReview.value = staged
            } else if (!cancelRequested) {
                _pendingRetry.value = PendingSingleScrapeRetry(choices.game, choices.providerOverride, choices.query)
            }
        }
    }

    private suspend fun hydrateCandidateData(
        candidate: ScrapeMatchCandidate,
        prefs: com.pocketlauncher.data.LauncherPrefs
    ): ScrapedGameData {
        if (candidate.id.startsWith("tgdb_")) {
            val gameId = candidate.id.removePrefix("tgdb_")
            val tgdbKey = prefs.gameHubTgdbApiKey?.takeIf { it.isNotBlank() }
                ?: com.pocketlauncher.BuildConfig.TGDB_PUBLIC_API_KEY.takeIf { it.isNotBlank() }
            if (!tgdbKey.isNullOrBlank() && gameId.isNotBlank()) {
                val imagesUrl = "https://api.thegamesdb.net/v1/Games/Images" +
                    "?apikey=${encode(tgdbKey)}" +
                    "&games_id=$gameId" +
                    "&filter[type]=boxart,fanart,screenshot,clearlogo,banner"
                val (_, imgBody) = httpGetTextWithStatus(imagesUrl)
                val extra = imgBody?.let { parseTheGamesDbImagesResponse(it, gameId) }
                if (extra != null) return mergeScrapedData(candidate.data, extra) ?: candidate.data
            }
        } else if (candidate.id.startsWith("sgdb_")) {
            val gameId = candidate.id.removePrefix("sgdb_").toIntOrNull()
            val sgdbKey = prefs.gameHubSteamGridDbApiKey?.takeIf { it.isNotBlank() }
            if (gameId != null && !sgdbKey.isNullOrBlank()) {
                val art = SteamGridDbClient.fetchArtworkForGame(
                    SteamGridDbClient.SgdbSearchHit(gameId, candidate.title, candidate.releaseYear),
                    sgdbKey
                )
                if (art != null) return mergeScrapedData(candidate.data, art) ?: candidate.data
            }
        }
        return candidate.data
    }

    internal fun buildSearchQueryVariants(rawTitle: String, romBaseName: String = ""): List<String> =
        GameScraperSearchHelpers.buildSearchQueryVariants(rawTitle, romBaseName)

    private val scraperScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun availableProvidersForGame(
        game: GameEntry,
        prefs: com.pocketlauncher.data.LauncherPrefs
    ): List<String> {
        val system = GameSystem.fromId(game.systemId)
        val hasTgdbKey = !prefs.gameHubTgdbApiKey.isNullOrBlank() ||
            com.pocketlauncher.BuildConfig.TGDB_PUBLIC_API_KEY.isNotBlank()
        val hasScreenScraper = !prefs.gameHubScreenScraperUser.isNullOrBlank() &&
            !prefs.gameHubScreenScraperPassword.isNullOrBlank()
        val hasSteamGridDb = !prefs.gameHubSteamGridDbApiKey.isNullOrBlank()
        return buildList {
            if (hasScreenScraper && system?.screenScraperSystemId != null) add("SCREENSCRAPER")
            if (hasTgdbKey && system?.tgdbPlatformId != null) add("TGDB")
            if (hasSteamGridDb) add("STEAMGRIDDB")
        }
    }

    fun launchSingleGameScrape(
        context: Context,
        game: GameEntry,
        providerOverride: String? = null,
        customQuery: String? = null
    ) {
        val appContext = context.applicationContext
        if (_progress.value?.active == true) {
            val localizedContext = LauncherSettings.localizedContext(appContext)
            android.widget.Toast.makeText(
                localizedContext,
                localizedContext.getString(com.pocketlauncher.R.string.pocket_hub_scrape_already_running),
                android.widget.Toast.LENGTH_SHORT
            ).show()
            return
        }
        _pendingRetry.value = null
        _pendingChoices.value = null
        scraperScope.launch {
            lastScreenScraperError = ScreenScraperError.NONE
            var ambiguousChoices: PendingSingleScrapeChoices? = null
            val staged = stageSingleGameScrape(
                context = appContext,
                game = game,
                providerOverride = providerOverride,
                customQuery = customQuery,
                onAmbiguousCandidates = { sys, q, list ->
                    ambiguousChoices = PendingSingleScrapeChoices(game, sys, providerOverride, q, list)
                }
            )
            if (staged != null) {
                cancelPendingReview()
                _pendingReview.value = staged
            } else if (ambiguousChoices != null && !cancelRequested) {
                _pendingChoices.value = ambiguousChoices
            } else {
                val ssErr = lastScreenScraperError
                if (ssErr == ScreenScraperError.NONE && !cancelRequested) {
                    _pendingRetry.value = PendingSingleScrapeRetry(
                        game = game,
                        providerOverride = providerOverride,
                        lastQuery = customQuery?.trim()?.takeIf { it.isNotBlank() } ?: game.cleanTitle
                    )
                } else if (ssErr != ScreenScraperError.NONE) {
                    val localizedContext = LauncherSettings.localizedContext(appContext)
                    val msgRes = if (ssErr == ScreenScraperError.QUOTA_EXCEEDED) {
                        com.pocketlauncher.R.string.pocket_hub_scrape_ss_quota
                    } else {
                        com.pocketlauncher.R.string.pocket_hub_scrape_ss_auth
                    }
                    withContext(Dispatchers.Main) {
                        android.widget.Toast.makeText(
                            localizedContext,
                            localizedContext.getString(msgRes),
                            android.widget.Toast.LENGTH_LONG
                        ).show()
                    }
                }
            }
        }
    }

    fun cancelPendingReview() {
        val current = _pendingReview.value ?: return
        _pendingReview.value = null
        scraperScope.launch {
            current.stagedMedia.values.forEach { runCatching { it.tempFile.delete() } }
        }
    }

    fun commitPendingReview(
        context: Context,
        keptMediaTypes: Set<String>,
        keptMetadataFields: Set<String>
    ) {
        val review = _pendingReview.value ?: return
        _pendingReview.value = null
        val appContext = context.applicationContext
        scraperScope.launch {
            val prefs = LauncherSettings.prefs.value
            val customDataUri = prefs.gameHubDataTreeUri
            val game = GameLibraryRepository.state.value.games.firstOrNull { it.id == review.game.id } ?: review.game
            val system = review.system
            val baseName = GameLibraryUtils.mediaBaseName(system.id, game.fileName)
            val baseKey = baseName.lowercase(Locale.ROOT)

            val savedUris = mutableMapOf<String, String>()
            review.stagedMedia.forEach { (mediaType, staged) ->
                if (mediaType in keptMediaTypes && staged.tempFile.isFile) {
                    val bytes = runCatching { staged.tempFile.readBytes() }.getOrNull()
                    if (bytes != null && bytes.size >= 256) {
                        GameHubStorage.saveMediaBytes(
                            context = appContext,
                            customTreeUri = customDataUri,
                            systemId = system.id,
                            mediaType = mediaType,
                            baseName = baseName,
                            extension = staged.extension,
                            bytes = bytes
                        )?.let { savedUris[mediaType] = it }
                    }
                }
                runCatching { staged.tempFile.delete() }
            }

            val merged = review.data
            val keepTitle = "title" in keptMetadataFields && !merged.title.isNullOrBlank()
            val newScrapedTitle = if (keepTitle) merged.title else game.scrapedTitle
            val resolvedTitle = GameLibraryUtils.resolveEffectiveTitle(
                systemId = game.systemId,
                rawTitle = game.title,
                fileName = game.fileName,
                scrapedTitle = newScrapedTitle,
                useFileNameOverride = game.useFileNameAsTitle,
                preferMetadataByDefault = LauncherSettings.prefs.value.gameHubPreferMetadataTitles
            )

            val updatedEntry = game.copy(
                cleanTitle = resolvedTitle,
                scrapedTitle = newScrapedTitle,
                coverUri = savedUris[GameHubStorage.MEDIA_COVERS] ?: game.coverUri,
                backcoverUri = savedUris[GameHubStorage.MEDIA_BACKCOVERS] ?: game.backcoverUri,
                box3dUri = savedUris[GameHubStorage.MEDIA_3DBOXES] ?: game.box3dUri,
                miximageUri = savedUris[GameHubStorage.MEDIA_MIXIMAGES] ?: game.miximageUri,
                screenshotUri = savedUris[GameHubStorage.MEDIA_SCREENSHOTS] ?: game.screenshotUri,
                titlescreenUri = savedUris[GameHubStorage.MEDIA_TITLESCREENS] ?: game.titlescreenUri,
                fanartUri = savedUris[GameHubStorage.MEDIA_FANART] ?: game.fanartUri,
                marqueeUri = savedUris[GameHubStorage.MEDIA_MARQUEES] ?: game.marqueeUri,
                physicalMediaUri = savedUris[GameHubStorage.MEDIA_PHYSICAL] ?: game.physicalMediaUri,
                videoUri = savedUris[GameHubStorage.MEDIA_VIDEOS] ?: game.videoUri,
                manualUri = savedUris[GameHubStorage.MEDIA_MANUALS] ?: game.manualUri,
                description = if ("description" in keptMetadataFields && !merged.description.isNullOrBlank()) merged.description else game.description,
                developer = if ("developer" in keptMetadataFields && !merged.developer.isNullOrBlank()) merged.developer else game.developer,
                publisher = if ("publisher" in keptMetadataFields && !merged.publisher.isNullOrBlank()) merged.publisher else game.publisher,
                genre = if ("genre" in keptMetadataFields && !merged.genre.isNullOrBlank()) merged.genre else game.genre,
                releaseYear = if ("releaseYear" in keptMetadataFields && !merged.releaseYear.isNullOrBlank()) merged.releaseYear else game.releaseYear,
                players = if ("players" in keptMetadataFields && !merged.players.isNullOrBlank()) merged.players else game.players,
                rating = if ("rating" in keptMetadataFields && merged.rating != null) merged.rating else game.rating
            )

            if (savedUris.isNotEmpty()) {
                com.pocketlauncher.ui.games.GameArtCache.clear()
            }
            GameLibraryRepository.updateGameEntry(appContext, updatedEntry)

            val meta = LocalGameMetadata(
                baseKey = baseKey,
                name = updatedEntry.scrapedTitle ?: updatedEntry.cleanTitle,
                description = updatedEntry.description,
                developer = updatedEntry.developer,
                publisher = updatedEntry.publisher,
                genre = updatedEntry.genre,
                releaseYear = updatedEntry.releaseYear,
                players = updatedEntry.players,
                rating = updatedEntry.rating,
                isFavorite = updatedEntry.isFavorite,
                playCount = updatedEntry.playCount,
                lastPlayedMs = updatedEntry.lastPlayedMs,
                useFileNameAsTitle = updatedEntry.useFileNameAsTitle,
                manualBeaten = updatedEntry.manualBeaten
            )
            runCatching {
                val existingMeta = GameHubStorage.readSystemMetadata(appContext, customDataUri, system.id).toMutableMap()
                existingMeta[baseKey] = meta
                GameHubStorage.writeSystemMetadata(appContext, customDataUri, system.id, existingMeta)
            }

            val localizedContext = LauncherSettings.localizedContext(appContext)
            withContext(Dispatchers.Main) {
                android.widget.Toast.makeText(
                    localizedContext,
                    localizedContext.getString(com.pocketlauncher.R.string.game_hub_scrape_done),
                    android.widget.Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    private suspend fun stageSingleGameScrape(
        context: Context,
        game: GameEntry,
        providerOverride: String? = null,
        customQuery: String? = null,
        onAmbiguousCandidates: ((GameSystem, String, List<ScrapeMatchCandidate>) -> Unit)? = null
    ): PendingSingleScrapeReview? = withContext(Dispatchers.IO) {
        val system = GameSystem.fromId(game.systemId) ?: return@withContext null
        val prefs = LauncherSettings.prefs.value
        cancelRequested = false
        _progress.value = ScrapeProgress(
            active = true,
            systemId = system.id,
            currentTitle = customQuery?.takeIf { it.isNotBlank() } ?: game.cleanTitle,
            completed = 0,
            total = 1,
            updatedCount = 0
        )
        try {
            val perGameTimeoutMs = if (prefs.gameHubScrapeVideos) 150_000L else 90_000L
            withTimeoutOrNull(perGameTimeoutMs) {
                val merged = fetchMergedScrapedData(
                    context = context,
                    game = game,
                    system = system,
                    providerOverride = providerOverride,
                    customQuery = customQuery,
                    onAmbiguousCandidates = onAmbiguousCandidates?.let { cb ->
                        { q, list -> cb(system, q, list) }
                    }
                ) ?: return@withTimeoutOrNull null
                stageMediaForReview(context, game, system, merged)
            }
        } finally {
            _progress.value = null
        }
    }

    private suspend fun stageMediaForReview(
        context: Context,
        game: GameEntry,
        system: GameSystem,
        merged: ScrapedGameData
    ): PendingSingleScrapeReview? {
        val prefs = LauncherSettings.prefs.value
        val stageDir = java.io.File(context.cacheDir, "scrape_review_stage").apply { mkdirs() }
        val token = System.currentTimeMillis()

                suspend fun stageFirstValid(
                    enabled: Boolean,
                    urls: List<String>,
                    mediaType: String,
                    isVideo: Boolean = false,
                    isManual: Boolean = false
                ): StagedScrapeMedia? {
                    if (!enabled || urls.isEmpty()) return null
                    for (rawUrl in urls) {
                        if (cancelRequested) return null
                        val url = normalizeScraperUrl(rawUrl) ?: continue
                        val limit = when {
                            isVideo -> MAX_HTTP_VIDEO_BYTES
                            isManual -> MAX_HTTP_MANUAL_BYTES
                            else -> MAX_HTTP_IMAGE_BYTES
                        }
                        val bytes = downloadBytesSuspend(url, limit) ?: continue
                        if (bytes.size < 256) continue
                        if (isManual && !isPdfBytes(bytes)) continue
                        val ext = when {
                            isVideo -> guessVideoExtension(url)
                            isManual -> "pdf"
                            else -> guessImageExtension(url, bytes)
                        }
                        val file = java.io.File(stageDir, "${token}_${mediaType}.$ext")
                        if (runCatching { file.writeBytes(bytes) }.isFailure) continue
                        return StagedScrapeMedia(mediaType, file, ext)
                    }
                    return null
                }

                val marqueeUrls = buildList {
                    merged.marqueeUrl?.takeIf { it.isNotBlank() }?.let { add(it) }
                    merged.marqueeFallbackUrls.forEach { if (it.isNotBlank() && it !in this) add(it) }
                }

                val stagedList = coroutineScope {
                    val coverDef = async { stageFirstValid(prefs.gameHubScrapeCovers, listOfNotNull(merged.coverUrl), GameHubStorage.MEDIA_COVERS) }
                    val backcoverDef = async { stageFirstValid(prefs.gameHubScrapeBackcovers, listOfNotNull(merged.backcoverUrl), GameHubStorage.MEDIA_BACKCOVERS) }
                    val box3dDef = async { stageFirstValid(prefs.gameHubScrape3dBoxes, listOfNotNull(merged.box3dUrl), GameHubStorage.MEDIA_3DBOXES) }
                    val miximageDef = async { stageFirstValid(prefs.gameHubScrapeMiximages, listOfNotNull(merged.miximageUrl), GameHubStorage.MEDIA_MIXIMAGES) }
                    val marqueeDef = async { stageFirstValid(prefs.gameHubScrapeMarquees, marqueeUrls, GameHubStorage.MEDIA_MARQUEES) }
                    val shotDef = async { stageFirstValid(prefs.gameHubScrapeScreenshots, listOfNotNull(merged.screenshotUrl), GameHubStorage.MEDIA_SCREENSHOTS) }
                    val titleDef = async { stageFirstValid(prefs.gameHubScrapeTitlescreens, listOfNotNull(merged.titlescreenUrl), GameHubStorage.MEDIA_TITLESCREENS) }
                    val fanartDef = async { stageFirstValid(prefs.gameHubScrapeFanart, listOfNotNull(merged.fanartUrl), GameHubStorage.MEDIA_FANART) }
                    val physicalDef = async { stageFirstValid(prefs.gameHubScrapePhysicalMedia, listOfNotNull(merged.physicalMediaUrl), GameHubStorage.MEDIA_PHYSICAL) }
                    val videoDef = async { stageFirstValid(prefs.gameHubScrapeVideos, listOfNotNull(merged.videoUrl), GameHubStorage.MEDIA_VIDEOS, isVideo = true) }
                    val manualDef = async { stageFirstValid(prefs.gameHubScrapeManuals, listOfNotNull(merged.manualUrl), GameHubStorage.MEDIA_MANUALS, isManual = true) }
                    listOfNotNull(
                        coverDef.await(),
                        backcoverDef.await(),
                        box3dDef.await(),
                        miximageDef.await(),
                        shotDef.await(),
                        titleDef.await(),
                        fanartDef.await(),
                        marqueeDef.await(),
                        physicalDef.await(),
                        videoDef.await(),
                        manualDef.await()
                    )
                }

                val stagedMap = stagedList.associateBy { it.mediaType }
                val applyMeta = prefs.gameHubScrapeMetadata
                val hasMetadata = applyMeta && (listOf(
                    merged.title,
                    merged.description,
                    merged.developer,
                    merged.publisher,
                    merged.genre,
                    merged.releaseYear,
                    merged.players
                ).any { !it.isNullOrBlank() } || merged.rating != null)

        if (stagedMap.isEmpty() && !hasMetadata) return null

        return PendingSingleScrapeReview(
            game = game,
            system = system,
            data = if (applyMeta) merged else ScrapedGameData(),
            stagedMedia = stagedMap
        )
    }

    fun launchSystemsScrape(
        context: Context,
        systemIds: List<String>,
        onlyMissing: Boolean,
        label: String
    ) {
        val appContext = context.applicationContext
        if (_progress.value?.active == true) {
            val localizedContext = LauncherSettings.localizedContext(appContext)
            android.widget.Toast.makeText(
                localizedContext,
                localizedContext.getString(com.pocketlauncher.R.string.pocket_hub_scrape_already_running),
                android.widget.Toast.LENGTH_SHORT
            ).show()
            return
        }
        scraperScope.launch {
            lastScreenScraperError = ScreenScraperError.NONE
            val (count, failedCount) = scrapeSystemsDetailed(appContext, systemIds, onlyMissing = onlyMissing)
            val ssErr = lastScreenScraperError
            val localizedContext = LauncherSettings.localizedContext(appContext)
            withContext(Dispatchers.Main) {
                val msg = when {
                    count == 0 && ssErr == ScreenScraperError.QUOTA_EXCEEDED ->
                        localizedContext.getString(com.pocketlauncher.R.string.pocket_hub_scrape_ss_quota)
                    count == 0 && ssErr == ScreenScraperError.AUTH_FAILED ->
                        localizedContext.getString(com.pocketlauncher.R.string.pocket_hub_scrape_ss_auth)
                    failedCount > 0 ->
                        localizedContext.getString(
                            com.pocketlauncher.R.string.pocket_hub_scrape_batch_summary,
                            count,
                            failedCount,
                            label
                        )
                    else ->
                        localizedContext.getString(
                            com.pocketlauncher.R.string.settings_game_hub_scrape_system_done,
                            count,
                            label
                        )
                }
                android.widget.Toast.makeText(
                    localizedContext,
                    msg,
                    if (ssErr != ScreenScraperError.NONE || failedCount > 0) android.widget.Toast.LENGTH_LONG else android.widget.Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    fun launchRetryFailedScrape(context: Context) {
        val appContext = context.applicationContext
        val failedIds = _lastFailedGameIds.value
        if (failedIds.isEmpty()) return
        if (_progress.value?.active == true) {
            val localizedContext = LauncherSettings.localizedContext(appContext)
            android.widget.Toast.makeText(
                localizedContext,
                localizedContext.getString(com.pocketlauncher.R.string.pocket_hub_scrape_already_running),
                android.widget.Toast.LENGTH_SHORT
            ).show()
            return
        }
        scraperScope.launch {
            lastScreenScraperError = ScreenScraperError.NONE
            val games = GameLibraryRepository.state.value.games.filter { it.id in failedIds.toSet() }
            val (count, stillFailed) = scrapeGamesBatch(appContext, games, onlyMissing = false)
            val localizedContext = LauncherSettings.localizedContext(appContext)
            withContext(Dispatchers.Main) {
                val label = localizedContext.getString(com.pocketlauncher.R.string.pocket_hub_scrape_retry_failed, failedIds.size)
                val msg = if (stillFailed > 0) {
                    localizedContext.getString(
                        com.pocketlauncher.R.string.pocket_hub_scrape_batch_summary,
                        count,
                        stillFailed,
                        label
                    )
                } else {
                    localizedContext.getString(
                        com.pocketlauncher.R.string.settings_game_hub_scrape_system_done,
                        count,
                        label
                    )
                }
                android.widget.Toast.makeText(localizedContext, msg, android.widget.Toast.LENGTH_LONG).show()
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
    // ScreenScraper free accounts enforce 1 simultaneous thread (HTTP 429/430 if exceeded).
    // Serialize all *.screenscraper.fr calls through this gate so media downloads never drop.
    private val screenScraperGate = Semaphore(1)

    internal fun isGameMissingEnabledScrapeAssets(
        game: GameEntry,
        prefs: com.pocketlauncher.data.LauncherPrefs
    ): Boolean =
        (prefs.gameHubScrapeMetadata && game.description.isNullOrBlank()) ||
            (prefs.gameHubScrapeCovers && game.coverUri.isNullOrBlank()) ||
            (prefs.gameHubScrapeBackcovers && game.backcoverUri.isNullOrBlank()) ||
            (prefs.gameHubScrape3dBoxes && game.box3dUri.isNullOrBlank()) ||
            (prefs.gameHubScrapeMiximages && game.miximageUri.isNullOrBlank()) ||
            (prefs.gameHubScrapeScreenshots && game.screenshotUri.isNullOrBlank()) ||
            (prefs.gameHubScrapeTitlescreens && game.titlescreenUri.isNullOrBlank()) ||
            (prefs.gameHubScrapeFanart && game.fanartUri.isNullOrBlank()) ||
            (prefs.gameHubScrapeMarquees && game.marqueeUri.isNullOrBlank()) ||
            (prefs.gameHubScrapePhysicalMedia && game.physicalMediaUri.isNullOrBlank()) ||
            (prefs.gameHubScrapeVideos && game.videoUri.isNullOrBlank()) ||
            (prefs.gameHubScrapeManuals && game.manualUri.isNullOrBlank())

    fun cancelActiveScrape() {
        cancelRequested = true
    }

    suspend fun scrapeGame(context: Context, game: GameEntry): Boolean = withContext(Dispatchers.IO) {
        val system = GameSystem.fromId(game.systemId) ?: return@withContext false
        val prefs = LauncherSettings.prefs.value

        _progress.value = ScrapeProgress(
            active = true,
            systemId = system.id,
            currentTitle = game.cleanTitle,
            completed = 0,
            total = 1,
            updatedCount = 0
        )
        try {
            val perGameTimeoutMs = if (prefs.gameHubScrapeVideos) 150_000L else 90_000L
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
    ): Int = scrapeSystemsDetailed(context, systemIds, onlyMissing).first

    private suspend fun scrapeSystemsDetailed(
        context: Context,
        systemIds: List<String>,
        onlyMissing: Boolean = false
    ): Pair<Int, Int> = withContext(Dispatchers.IO) {
        val prefs = LauncherSettings.prefs.value
        val validSystems = systemIds.distinct()
            .mapNotNull { GameSystem.fromId(it) }
        if (validSystems.isEmpty()) return@withContext 0 to 0

        val validIds = validSystems.map { it.id }.toSet()
        val allGames = GameLibraryRepository.state.value.games.filter { it.systemId in validIds }
        val games = if (onlyMissing) {
            allGames.filter { isGameMissingEnabledScrapeAssets(it, prefs) }
        } else allGames
        scrapeGamesBatch(context, games, onlyMissing)
    }

    private suspend fun scrapeGamesBatch(
        context: Context,
        games: List<GameEntry>,
        onlyMissing: Boolean
    ): Pair<Int, Int> = withContext(Dispatchers.IO) {
        if (games.isEmpty()) return@withContext 0 to 0
        val prefs = LauncherSettings.prefs.value

        cancelRequested = false
        val provider = prefs.gameHubScraperProvider.uppercase(Locale.ROOT)
        val hasScreenScraper = (provider == "AUTO" || provider == "SCREENSCRAPER") &&
            !prefs.gameHubScreenScraperUser.isNullOrBlank() &&
            !prefs.gameHubScreenScraperPassword.isNullOrBlank()
        val perGameTimeoutMs = if (prefs.gameHubScrapeVideos) 150_000L else 90_000L
        // ScreenScraper free accounts enforce 1 active thread; serialize games to avoid HTTP 429/430 & timeout starvation
        val concurrency = if (hasScreenScraper) 1 else 4
        val semaphore = Semaphore(concurrency)
        val completedCount = AtomicInteger(0)
        val updatedCount = AtomicInteger(0)
        val failedIds = java.util.Collections.synchronizedList(mutableListOf<String>())
        val metaLock = Mutex()
        val pendingMetaBySystem = mutableMapOf<String, MutableMap<String, LocalGameMetadata>>()

        _progress.value = ScrapeProgress(
            active = true,
            systemId = games.first().systemId,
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
                            } else if (!cancelRequested) {
                                failedIds += game.id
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
            _lastFailedGameIds.value = failedIds.toList()
            updatedCount.get() to failedIds.size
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

    private suspend fun fetchMergedScrapedData(
        context: Context,
        game: GameEntry,
        system: GameSystem,
        providerOverride: String? = null,
        customQuery: String? = null,
        onAmbiguousCandidates: ((String, List<ScrapeMatchCandidate>) -> Unit)? = null
    ): ScrapedGameData? {
        val prefs = LauncherSettings.prefs.value
        val customDataUri = prefs.gameHubDataTreeUri
        val baseName = GameLibraryUtils.mediaBaseName(system.id, game.fileName)
        val effectiveQuery = customQuery?.trim()?.takeIf { it.isNotBlank() }
        val preferredLang = Locale.getDefault().language.lowercase(Locale.ROOT)

        val provider = (providerOverride?.takeIf { it.isNotBlank() } ?: prefs.gameHubScraperProvider)
            .uppercase(Locale.ROOT)
        var scraped: ScrapedGameData? = null
        var pausedForChoices = false

        // 1. Try ScreenScraper when selected (or AUTO) and credentials are configured
        val ssUser = prefs.gameHubScreenScraperUser
        val ssPass = prefs.gameHubScreenScraperPassword
        if ((provider == "AUTO" || provider == "SCREENSCRAPER") &&
            !ssUser.isNullOrBlank() && !ssPass.isNullOrBlank() && system.screenScraperSystemId != null
        ) {
            scraped = fetchFromScreenScraper(
                context = context,
                game = game,
                systemId = system.screenScraperSystemId,
                user = ssUser,
                pass = ssPass,
                lang = preferredLang,
                preferredRegion = prefs.gameHubScraperRegion,
                customQuery = effectiveQuery,
                onAmbiguousCandidates = onAmbiguousCandidates?.let { cb ->
                    { q, list ->
                        pausedForChoices = true
                        cb(q, list)
                    }
                }
            )
        }
        if (pausedForChoices) return null

        // 2. Try TheGamesDB when selected (or AUTO fallback) using user override key or built-in public key
        val tgdbKey = prefs.gameHubTgdbApiKey?.takeIf { it.isNotBlank() }
            ?: com.pocketlauncher.BuildConfig.TGDB_PUBLIC_API_KEY.takeIf { it.isNotBlank() }
        if (scraped == null &&
            (provider == "TGDB" || provider == "AUTO") &&
            !tgdbKey.isNullOrBlank() && system.tgdbPlatformId != null
        ) {
            scraped = fetchFromTheGamesDb(
                game = game,
                platformId = system.tgdbPlatformId,
                apiKey = tgdbKey,
                customQuery = effectiveQuery,
                onAmbiguousCandidates = onAmbiguousCandidates?.let { cb ->
                    { q, list ->
                        pausedForChoices = true
                        cb(q, list)
                    }
                }
            )
        }
        if (pausedForChoices) return null

        // 3. Try SteamGridDB when selected explicitly, or in AUTO mode (also unlocks Android, Switch & PC art)
        val sgdbKey = prefs.gameHubSteamGridDbApiKey?.takeIf { it.isNotBlank() }
        val sgdbData = if (!sgdbKey.isNullOrBlank() && (provider == "STEAMGRIDDB" || (provider == "AUTO" && (scraped == null || system == GameSystem.ANDROID || scraped.coverUrl.isNullOrBlank())))) {
            val sgdbQuery = effectiveQuery ?: game.cleanTitle.ifBlank { baseName }
            if (onAmbiguousCandidates != null && scraped == null) {
                var resolved: ScrapedGameData? = null
                for (q in buildSearchQueryVariants(sgdbQuery)) {
                    if (cancelRequested) break
                    val hits = SteamGridDbClient.searchGames(q, sgdbKey, limit = 10)
                    if (hits.isEmpty()) continue
                    val ranked = GameScraperSearchHelpers.rankSteamGridDbHits(hits, q)
                    if (isUnmistakableCandidate(ranked)) {
                        val bestId = ranked[0].second.id.removePrefix("sgdb_").toIntOrNull()
                        val bestHit = hits.firstOrNull { it.id == bestId } ?: hits.first()
                        resolved = SteamGridDbClient.fetchArtworkForGame(bestHit, sgdbKey)
                    } else {
                        pausedForChoices = true
                        onAmbiguousCandidates(q, ranked.map { it.second })
                    }
                    break
                }
                resolved
            } else {
                SteamGridDbClient.fetchBestMatch(
                    query = sgdbQuery,
                    apiKey = sgdbKey
                )
            }
        } else null
        if (pausedForChoices) return null
        scraped = mergeScrapedData(scraped, sgdbData)

        // 4. Libretro Thumbnails when explicitly selected, or last-resort fallback in AUTO mode
        val libretroFallback = if ((provider == "LIBRETRO" || (provider == "AUTO" && scraped == null)) && system.libretroSystemName != null) {
            val index = loadLibretroIndex(context, customDataUri, system)
            buildLibretroFallback(
                libretroSystemName = system.libretroSystemName,
                game = game,
                preferredRegion = prefs.gameHubScraperRegion,
                index = index
            )
        } else null

        return mergeScrapedData(scraped, libretroFallback)
    }

    private suspend fun scrapeSingleBatchEntry(
        context: Context,
        game: GameEntry,
        system: GameSystem,
        onlyMissing: Boolean
    ): LocalGameMetadata? {
        val merged = fetchMergedScrapedData(context, game, system) ?: return null
        return applyScrapedDataToGame(context, game, system, merged, onlyMissing)
    }

    suspend fun searchMatchCandidates(
        context: Context,
        game: GameEntry,
        customQuery: String
    ): List<ScrapeMatchCandidate> = withContext(Dispatchers.IO) {
        val query = customQuery.trim().ifBlank { game.cleanTitle }
        if (query.length < 2) return@withContext emptyList()
        val system = GameSystem.fromId(game.systemId) ?: return@withContext emptyList()
        val prefs = LauncherSettings.prefs.value
        val preferredLang = Locale.getDefault().language.lowercase(Locale.ROOT)
        val results = mutableListOf<ScrapeMatchCandidate>()

        // 1. SteamGridDB candidates (fast, works for Android & all platforms)
        val sgdbKey = prefs.gameHubSteamGridDbApiKey?.takeIf { it.isNotBlank() }
        if (!sgdbKey.isNullOrBlank()) {
            SteamGridDbClient.searchGames(query, sgdbKey, limit = 6).forEach { hit ->
                results += ScrapeMatchCandidate(
                    id = "sgdb_${hit.id}",
                    provider = "SteamGridDB",
                    title = hit.name,
                    releaseYear = hit.releaseYear,
                    previewCoverUrl = null,
                    data = ScrapedGameData(title = hit.name, releaseYear = hit.releaseYear)
                )
            }
        }

        // 2. ScreenScraper candidates when credentials are set
        val ssUser = prefs.gameHubScreenScraperUser
        val ssPass = prefs.gameHubScreenScraperPassword
        if (!ssUser.isNullOrBlank() && !ssPass.isNullOrBlank() && system.screenScraperSystemId != null) {
            val devId = com.pocketlauncher.BuildConfig.SCREENSCRAPER_DEV_ID
            val devPassword = com.pocketlauncher.BuildConfig.SCREENSCRAPER_DEV_PASSWORD
            val params = buildList {
                if (devId.isNotBlank() && devPassword.isNotBlank()) {
                    add("devid=${encode(devId)}")
                    add("devpassword=${encode(devPassword)}")
                }
                add("softname=${encode("PocketLauncher")}")
                add("output=json")
                add("ssid=${encode(ssUser)}")
                add("sspassword=${encode(ssPass)}")
                add("systemeid=${system.screenScraperSystemId}")
                add("recherche=${encode(query)}")
            }
            val (_, body) = httpGetTextWithStatus("https://api.screenscraper.fr/api2/jeuRecherche.php?${params.joinToString("&")}")
            if (!body.isNullOrBlank()) {
                runCatching {
                    val jeux = JSONObject(body).optJSONObject("response")?.optJSONArray("jeux")
                    if (jeux != null) {
                        for (i in 0 until minOf(jeux.length(), 8)) {
                            val jeu = jeux.optJSONObject(i) ?: continue
                            val parsed = parseScreenScraperJeu(jeu, preferredLang, prefs.gameHubScraperRegion) ?: continue
                            val title = parsed.title?.takeIf { it.isNotBlank() } ?: continue
                            val ssId = jeu.optString("id").ifBlank { "$i" }
                            results += ScrapeMatchCandidate(
                                id = "ss_$ssId",
                                provider = "ScreenScraper",
                                title = title,
                                releaseYear = parsed.releaseYear,
                                previewCoverUrl = parsed.coverUrl,
                                data = parsed
                            )
                        }
                    }
                }
            }
        }

        // 3. TheGamesDB candidates
        val tgdbKey = prefs.gameHubTgdbApiKey?.takeIf { it.isNotBlank() }
            ?: com.pocketlauncher.BuildConfig.TGDB_PUBLIC_API_KEY.takeIf { it.isNotBlank() }
        if (!tgdbKey.isNullOrBlank() && system.tgdbPlatformId != null) {
            val url = "https://api.thegamesdb.net/v1/Games/ByGameName" +
                "?apikey=${encode(tgdbKey)}&name=${encode(query)}&filter[platform]=${system.tgdbPlatformId}" +
                "&fields=players,publishers,genres,overview,rating&include=boxart"
            val (_, body) = httpGetTextWithStatus(url)
            if (!body.isNullOrBlank()) {
                runCatching {
                    val root = JSONObject(body)
                    val dataObj = root.optJSONObject("data")
                    val gamesArr = dataObj?.optJSONArray("games")
                    val includeObj = root.optJSONObject("include")
                    val boxartObj = includeObj?.optJSONObject("boxart")
                    val baseUrlObj = boxartObj?.optJSONObject("base_url")
                    val imgData = boxartObj?.optJSONObject("data")
                    if (gamesArr != null) {
                        for (i in 0 until minOf(gamesArr.length(), 8)) {
                            val gObj = gamesArr.optJSONObject(i) ?: continue
                            val gid = gObj.optInt("id", -1)
                            val title = gObj.optString("game_title").trim()
                            if (gid <= 0 || title.isBlank()) continue
                            val year = GameLibraryUtils.extractYear(gObj.optString("release_date"))
                            val overview = gObj.optString("overview").trim().takeIf { it.isNotBlank() }
                            val imgs = extractTgdbImages(baseUrlObj, imgData?.optJSONArray(gid.toString()))
                            results += ScrapeMatchCandidate(
                                id = "tgdb_$gid",
                                provider = "TheGamesDB",
                                title = title,
                                releaseYear = year,
                                previewCoverUrl = imgs.coverUrl,
                                data = ScrapedGameData(
                                    title = title,
                                    description = overview,
                                    releaseYear = year,
                                    coverUrl = imgs.coverUrl,
                                    screenshotUrl = imgs.screenshotUrl,
                                    fanartUrl = imgs.fanartUrl,
                                    marqueeUrl = imgs.marqueeUrl
                                )
                            )
                        }
                    }
                }
            }
        }
        results.distinctBy { it.id }
    }

    suspend fun applyMatchCandidate(
        context: Context,
        game: GameEntry,
        candidate: ScrapeMatchCandidate
    ): Boolean = withContext(Dispatchers.IO) {
        val system = GameSystem.fromId(game.systemId) ?: return@withContext false
        val prefs = LauncherSettings.prefs.value
        val resolvedData = if (candidate.provider == "SteamGridDB") {
            val sgdbId = candidate.id.removePrefix("sgdb_").toIntOrNull()
            val sgdbKey = prefs.gameHubSteamGridDbApiKey?.takeIf { it.isNotBlank() }
            if (sgdbId != null && !sgdbKey.isNullOrBlank()) {
                SteamGridDbClient.fetchArtworkForGame(
                    SteamGridDbClient.SgdbSearchHit(sgdbId, candidate.title, candidate.releaseYear),
                    sgdbKey
                ) ?: candidate.data
            } else candidate.data
        } else {
            candidate.data
        }
        val meta = applyScrapedDataToGame(context, game, system, resolvedData, onlyMissing = false) ?: return@withContext false
        val customDataUri = prefs.gameHubDataTreeUri
        val existingMeta = GameHubStorage.readSystemMetadata(context, customDataUri, system.id).toMutableMap()
        existingMeta[meta.baseKey] = meta
        GameHubStorage.writeSystemMetadata(context, customDataUri, system.id, existingMeta)
        true
    }

    private suspend fun applyScrapedDataToGame(
        context: Context,
        game: GameEntry,
        system: GameSystem,
        merged: ScrapedGameData,
        onlyMissing: Boolean
    ): LocalGameMetadata? {
        val prefs = LauncherSettings.prefs.value
        val customDataUri = prefs.gameHubDataTreeUri
        val baseName = GameLibraryUtils.mediaBaseName(system.id, game.fileName)
        val baseKey = baseName.lowercase(Locale.ROOT)

        suspend fun downloadFirstValid(
            enabled: Boolean,
            urls: List<String>,
            existingUri: String?,
            mediaType: String,
            isVideo: Boolean = false,
            isManual: Boolean = false
        ): String? {
            if (!enabled || urls.isEmpty()) return null
            if (onlyMissing && !existingUri.isNullOrBlank()) return null
            for (rawUrl in urls) {
                if (cancelRequested) return null
                val url = normalizeScraperUrl(rawUrl) ?: continue
                val limit = when {
                    isVideo -> MAX_HTTP_VIDEO_BYTES
                    isManual -> MAX_HTTP_MANUAL_BYTES
                    else -> MAX_HTTP_IMAGE_BYTES
                }
                val bytes = downloadBytesSuspend(url, limit) ?: continue
                if (bytes.size < 256) continue
                if (isManual && !isPdfBytes(bytes)) continue
                val ext = when {
                    isVideo -> guessVideoExtension(url)
                    isManual -> "pdf"
                    else -> guessImageExtension(url, bytes)
                }
                val saved = GameHubStorage.saveMediaBytes(
                    context = context,
                    customTreeUri = customDataUri,
                    systemId = system.id,
                    mediaType = mediaType,
                    baseName = baseName,
                    extension = ext,
                    bytes = bytes
                )
                if (saved != null) return saved
            }
            return null
        }

        val marqueeUrls = buildList {
            merged.marqueeUrl?.takeIf { it.isNotBlank() }?.let { add(it) }
            merged.marqueeFallbackUrls.forEach { if (it.isNotBlank() && it !in this) add(it) }
        }

        // Download only media assets enabled by user settings.
        // ScreenScraper media URLs are serialized through screenScraperGate inside downloadBytesSuspend
        // so we never trigger HTTP 429/430 thread-limit errors on concurrent downloads.
        val downloaded = coroutineScope {
            val coverDef = async { downloadFirstValid(prefs.gameHubScrapeCovers, listOfNotNull(merged.coverUrl), game.coverUri, GameHubStorage.MEDIA_COVERS) }
            val backcoverDef = async { downloadFirstValid(prefs.gameHubScrapeBackcovers, listOfNotNull(merged.backcoverUrl), game.backcoverUri, GameHubStorage.MEDIA_BACKCOVERS) }
            val box3dDef = async { downloadFirstValid(prefs.gameHubScrape3dBoxes, listOfNotNull(merged.box3dUrl), game.box3dUri, GameHubStorage.MEDIA_3DBOXES) }
            val miximageDef = async { downloadFirstValid(prefs.gameHubScrapeMiximages, listOfNotNull(merged.miximageUrl), game.miximageUri, GameHubStorage.MEDIA_MIXIMAGES) }
            val marqueeDef = async { downloadFirstValid(prefs.gameHubScrapeMarquees, marqueeUrls, game.marqueeUri, GameHubStorage.MEDIA_MARQUEES) }
            val shotDef = async { downloadFirstValid(prefs.gameHubScrapeScreenshots, listOfNotNull(merged.screenshotUrl), game.screenshotUri, GameHubStorage.MEDIA_SCREENSHOTS) }
            val titleDef = async { downloadFirstValid(prefs.gameHubScrapeTitlescreens, listOfNotNull(merged.titlescreenUrl), game.titlescreenUri, GameHubStorage.MEDIA_TITLESCREENS) }
            val fanartDef = async { downloadFirstValid(prefs.gameHubScrapeFanart, listOfNotNull(merged.fanartUrl), game.fanartUri, GameHubStorage.MEDIA_FANART) }
            val physicalDef = async { downloadFirstValid(prefs.gameHubScrapePhysicalMedia, listOfNotNull(merged.physicalMediaUrl), game.physicalMediaUri, GameHubStorage.MEDIA_PHYSICAL) }
            val videoDef = async { downloadFirstValid(prefs.gameHubScrapeVideos, listOfNotNull(merged.videoUrl), game.videoUri, GameHubStorage.MEDIA_VIDEOS, isVideo = true) }
            val manualDef = async { downloadFirstValid(prefs.gameHubScrapeManuals, listOfNotNull(merged.manualUrl), game.manualUri, GameHubStorage.MEDIA_MANUALS, isManual = true) }
            listOf(
                coverDef.await(),
                backcoverDef.await(),
                box3dDef.await(),
                miximageDef.await(),
                shotDef.await(),
                titleDef.await(),
                fanartDef.await(),
                marqueeDef.await(),
                physicalDef.await(),
                videoDef.await(),
                manualDef.await()
            )
        }

        val downloadedAny = downloaded.any { it != null }
        val newCover = downloaded[0] ?: game.coverUri
        val newBackcover = downloaded[1] ?: game.backcoverUri
        val newBox3d = downloaded[2] ?: game.box3dUri
        val newMiximage = downloaded[3] ?: game.miximageUri
        val newShot = downloaded[4] ?: game.screenshotUri
        val newTitle = downloaded[5] ?: game.titlescreenUri
        val newFanart = downloaded[6] ?: game.fanartUri
        val newMarquee = downloaded[7] ?: game.marqueeUri
        val newPhysical = downloaded[8] ?: game.physicalMediaUri
        val newVideo = downloaded[9] ?: game.videoUri
        val newManual = downloaded[10] ?: game.manualUri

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
        val resolvedTitle = GameLibraryUtils.resolveEffectiveTitle(
            systemId = game.systemId,
            rawTitle = game.title,
            fileName = game.fileName,
            scrapedTitle = newScrapedTitle,
            useFileNameOverride = game.useFileNameAsTitle,
            preferMetadataByDefault = prefs.gameHubPreferMetadataTitles
        )
        val updatedEntry = game.copy(
            cleanTitle = resolvedTitle,
            scrapedTitle = newScrapedTitle,
            coverUri = newCover,
            backcoverUri = newBackcover,
            box3dUri = newBox3d,
            miximageUri = newMiximage,
            screenshotUri = newShot,
            titlescreenUri = newTitle,
            fanartUri = newFanart,
            marqueeUri = newMarquee,
            physicalMediaUri = newPhysical,
            videoUri = newVideo,
            manualUri = newManual,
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

    private const val MAX_ON_DEMAND_HASH_BYTES = 64L * 1024L * 1024L

    private fun computeQuickRomMd5(context: Context, romUriStr: String?): String? {
        if (romUriStr.isNullOrBlank()) return null
        return runCatching {
            val uri = android.net.Uri.parse(romUriStr)
            val size = context.contentResolver.openAssetFileDescriptor(uri, "r")?.use { it.length } ?: -1L
            if (size <= 0L || size > MAX_ON_DEMAND_HASH_BYTES) return@runCatching null
            val md = java.security.MessageDigest.getInstance("MD5")
            context.contentResolver.openInputStream(uri)?.use { stream ->
                val buf = ByteArray(16 * 1024)
                while (true) {
                    val read = stream.read(buf)
                    if (read <= 0) break
                    md.update(buf, 0, read)
                }
            } ?: return@runCatching null
            md.digest().joinToString("") { "%02x".format(it) }
        }.getOrNull()
    }

    private suspend fun fetchFromScreenScraper(
        context: Context,
        game: GameEntry,
        systemId: Int,
        user: String,
        pass: String,
        lang: String,
        preferredRegion: String = "eu",
        customQuery: String? = null,
        onAmbiguousCandidates: ((String, List<ScrapeMatchCandidate>) -> Unit)? = null
    ): ScrapedGameData? {
        val devId = com.pocketlauncher.BuildConfig.SCREENSCRAPER_DEV_ID
        val devPassword = com.pocketlauncher.BuildConfig.SCREENSCRAPER_DEV_PASSWORD
        val commonParams = buildList {
            if (devId.isNotBlank() && devPassword.isNotBlank()) {
                add("devid=${encode(devId)}")
                add("devpassword=${encode(devPassword)}")
            }
            add("softname=${encode("PocketLauncher")}")
            add("output=json")
            add("ssid=${encode(user)}")
            add("sspassword=${encode(pass)}")
            add("systemeid=$systemId")
        }
        if (customQuery.isNullOrBlank()) {
            val effectiveMd5 = game.romHash?.takeIf { it.isNotBlank() }
                ?: computeQuickRomMd5(context, game.romUri)
            val infoParams = buildList {
                addAll(commonParams)
                add("romtype=rom")
                add("romnom=${encode(game.fileName)}")
                if (!effectiveMd5.isNullOrBlank()) {
                    add("md5=${encode(effectiveMd5)}")
                }
            }
            val infoUrl = "https://api.screenscraper.fr/api2/jeuInfos.php?${infoParams.joinToString("&")}"
            val (infoCode, infoBody) = httpGetTextWithStatus(infoUrl)
            recordScreenScraperStatus(infoCode, "jeuInfos", game.fileName)
            if (infoCode == 401 || infoCode == 403 || infoCode == 430 || infoCode == 431) {
                return null
            }
            val direct = infoBody?.let { parseScreenScraperResponse(it, lang, preferredRegion) }
            if (direct != null) return direct
        }

        // Fallback (or custom user query): search by clean title and punctuation-stripped variants via jeuRecherche.php
        val searchQueries = if (!customQuery.isNullOrBlank()) {
            buildSearchQueryVariants(customQuery)
        } else {
            buildSearchQueryVariants(game.cleanTitle, GameLibraryUtils.romBaseName(game.fileName))
        }
        for (queryTitle in searchQueries) {
            if (cancelRequested) return null
            val searchParams = buildList {
                addAll(commonParams)
                add("recherche=${encode(queryTitle)}")
            }
            val searchUrl = "https://api.screenscraper.fr/api2/jeuRecherche.php?${searchParams.joinToString("&")}"
            val (searchCode, searchBody) = httpGetTextWithStatus(searchUrl)
            recordScreenScraperStatus(searchCode, "jeuRecherche", queryTitle)
            if (searchCode == 401 || searchCode == 403 || searchCode == 430 || searchCode == 431) {
                return null
            }
            if (onAmbiguousCandidates != null && !searchBody.isNullOrBlank()) {
                val ranked = parseScreenScraperSearchCandidates(searchBody, queryTitle, lang, preferredRegion)
                if (ranked.isNotEmpty()) {
                    if (isUnmistakableCandidate(ranked)) return ranked[0].second.data
                    onAmbiguousCandidates(queryTitle, ranked.map { it.second })
                    return null
                }
            } else {
                val parsed = searchBody?.let { parseScreenScraperSearchResponse(it, queryTitle, lang, preferredRegion) }
                if (parsed != null) return parsed
            }
        }
        return null
    }

    private suspend fun fetchFromTheGamesDb(
        game: GameEntry,
        platformId: Int,
        apiKey: String,
        customQuery: String? = null,
        onAmbiguousCandidates: ((String, List<ScrapeMatchCandidate>) -> Unit)? = null
    ): ScrapedGameData? {
        val queries = if (!customQuery.isNullOrBlank()) {
            buildSearchQueryVariants(customQuery)
        } else {
            buildSearchQueryVariants(game.cleanTitle.ifBlank { GameLibraryUtils.romBaseName(game.fileName) })
        }
        var matchedPair: Pair<String?, ScrapedGameData>? = null
        for (queryName in queries) {
            if (cancelRequested) return null
            val url = "https://api.thegamesdb.net/v1/Games/ByGameName" +
                "?apikey=${encode(apiKey)}" +
                "&name=${encode(queryName)}" +
                "&filter[platform]=$platformId" +
                "&fields=players,publishers,genres,overview,rating" +
                "&include=boxart"
            val (code, body) = httpGetTextWithStatus(url)
            if (body == null) {
                runCatching { android.util.Log.w("GameScraper", "TheGamesDB ByGameName HTTP $code for $queryName") }
                continue
            }
            if (onAmbiguousCandidates != null) {
                val ranked = GameScraperSearchHelpers.parseTheGamesDbSearchCandidates(body, queryName, ::extractTgdbImages)
                if (ranked.isNotEmpty()) {
                    if (isUnmistakableCandidate(ranked)) {
                        val top = ranked[0].second
                        matchedPair = top.id.removePrefix("tgdb_") to top.data
                        break
                    } else {
                        onAmbiguousCandidates(queryName, ranked.map { it.second })
                        return null
                    }
                }
            } else {
                val parsed = parseTheGamesDbResponseWithId(body, queryName)
                if (parsed != null) {
                    matchedPair = parsed
                    break
                }
            }
        }
        val (gameId, baseData) = matchedPair ?: return null
        if (gameId == null || cancelRequested) return baseData

        // Fetch full image set (clearlogo, banner, fanart, screenshot, boxart) via /v1/Games/Images
        val imagesUrl = "https://api.thegamesdb.net/v1/Games/Images" +
            "?apikey=${encode(apiKey)}" +
            "&games_id=$gameId" +
            "&filter[type]=boxart,fanart,screenshot,clearlogo,banner"
        val (imgCode, imgBody) = httpGetTextWithStatus(imagesUrl)
        if (imgBody == null) {
            runCatching { android.util.Log.w("GameScraper", "TheGamesDB Images HTTP $imgCode for gameId=$gameId") }
            return baseData
        }
        val extraImages = parseTheGamesDbImagesResponse(imgBody, gameId) ?: return baseData
        return mergeScrapedData(baseData, extraImages)
    }

    internal fun parseTheGamesDbResponse(
        jsonText: String,
        targetTitle: String
    ): ScrapedGameData? = parseTheGamesDbResponseWithId(jsonText, targetTitle)?.second

    private fun parseTheGamesDbResponseWithId(
        jsonText: String,
        targetTitle: String
    ): Pair<String?, ScrapedGameData>? = runCatching {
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

        val boxartInc = root.optJSONObject("include")?.optJSONObject("boxart")
        val extracted = extractTgdbImages(
            baseUrlObj = boxartInc?.optJSONObject("base_url"),
            imagesForGame = gameIdStr?.let { boxartInc?.optJSONObject("data")?.optJSONArray(it) }
        )

        gameIdStr to ScrapedGameData(
            title = title,
            description = overview,
            releaseYear = releaseYear,
            players = players,
            coverUrl = extracted.coverUrl,
            screenshotUrl = extracted.screenshotUrl,
            fanartUrl = extracted.fanartUrl,
            marqueeUrl = extracted.marqueeUrl,
            marqueeFallbackUrls = extracted.marqueeFallbackUrls
        )
    }.getOrNull()

    internal fun parseTheGamesDbImagesResponse(
        jsonText: String,
        gameId: String
    ): ScrapedGameData? = GameScraperSearchHelpers.parseTheGamesDbImagesResponse(jsonText, gameId)

    private fun extractTgdbImages(
        baseUrlObj: JSONObject?,
        imagesForGame: JSONArray?
    ): ScrapedGameData = GameScraperSearchHelpers.extractTgdbImages(baseUrlObj, imagesForGame)

    internal fun parseScreenScraperResponse(
        jsonText: String,
        preferredLang: String = "en",
        preferredRegion: String = "us"
    ): ScrapedGameData? = runCatching {
        val root = JSONObject(jsonText)
        val jeu = root.optJSONObject("response")?.optJSONObject("jeu") ?: return null
        parseScreenScraperJeu(jeu, preferredLang, preferredRegion)
    }.getOrNull()

    internal fun isUnmistakableCandidate(ranked: List<Pair<Int, ScrapeMatchCandidate>>): Boolean =
        GameScraperSearchHelpers.isUnmistakableCandidate(ranked)

    internal fun parseScreenScraperSearchCandidates(
        jsonText: String,
        targetTitle: String,
        preferredLang: String = "en",
        preferredRegion: String = "us"
    ): List<Pair<Int, ScrapeMatchCandidate>> = runCatching {
        val jeux = JSONObject(jsonText).optJSONObject("response")?.optJSONArray("jeux") ?: return emptyList()
        if (jeux.length() == 0) return emptyList()
        val ranked = mutableListOf<Pair<Int, ScrapeMatchCandidate>>()
        for (i in 0 until minOf(jeux.length(), 12)) {
            val j = jeux.optJSONObject(i) ?: continue
            val noms = j.optJSONArray("noms")
            val candidateTitles = buildList {
                if (noms != null) {
                    for (k in 0 until noms.length()) {
                        noms.optJSONObject(k)?.optString("text")?.trim()?.takeIf { it.isNotBlank() }?.let { add(it) }
                    }
                }
            }
            val score = GameScraperSearchHelpers.scoreCandidateTitles(candidateTitles, targetTitle)
            val parsed = parseScreenScraperJeu(j, preferredLang, preferredRegion)
            val title = parsed.title?.takeIf { it.isNotBlank() } ?: candidateTitles.firstOrNull() ?: continue
            val ssId = j.optString("id").ifBlank { "$i" }
            ranked += score to ScrapeMatchCandidate(
                id = "ss_$ssId",
                provider = "ScreenScraper",
                title = title,
                releaseYear = parsed.releaseYear,
                previewCoverUrl = parsed.coverUrl,
                data = parsed
            )
        }
        ranked.sortedByDescending { it.first }
    }.getOrDefault(emptyList())

    internal fun parseScreenScraperSearchResponse(
        jsonText: String,
        targetTitle: String,
        preferredLang: String = "en",
        preferredRegion: String = "us"
    ): ScrapedGameData? = runCatching {
        val root = JSONObject(jsonText)
        val jeux = root.optJSONObject("response")?.optJSONArray("jeux") ?: return null
        if (jeux.length() == 0) return null
        val targetKey = normalizeMatchKey(targetTitle)
        val regionOrder = listOf(preferredRegion.lowercase(Locale.ROOT), "us", "eu", "wor", "ss", "jp", "").distinct()
        var bestJeu: JSONObject? = null
        var bestScore = Int.MIN_VALUE
        for (i in 0 until jeux.length()) {
            val j = jeux.optJSONObject(i) ?: continue
            val noms = j.optJSONArray("noms")
            val candidateTitles = buildList {
                if (noms != null) {
                    for (k in 0 until noms.length()) {
                        noms.optJSONObject(k)?.optString("text")?.trim()?.takeIf { it.isNotBlank() }?.let { add(it) }
                    }
                }
            }
            val score = candidateTitles.maxOfOrNull { t ->
                val k = normalizeMatchKey(t)
                when {
                    k == targetKey -> 1000
                    k.startsWith(targetKey) || targetKey.startsWith(k) -> 500 - kotlin.math.abs(k.length - targetKey.length)
                    else -> -kotlin.math.abs(k.length - targetKey.length)
                }
            } ?: Int.MIN_VALUE
            if (score > bestScore) {
                bestScore = score
                bestJeu = j
            }
        }
        // Only accept confident matches so we don't attach unrelated game banners
        if (bestJeu == null || bestScore < 400) return null
        parseScreenScraperJeu(bestJeu, preferredLang, preferredRegion)
    }.getOrNull()

    private fun parseScreenScraperJeu(
        jeu: JSONObject,
        preferredLang: String,
        preferredRegion: String
    ): ScrapedGameData {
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
        fun pickMediaCandidates(vararg types: String): List<String> {
            if (medias == null) return emptyList()
            val out = LinkedHashSet<String>()
            for (type in types) {
                val matches = mutableListOf<Pair<String, String>>()
                for (i in 0 until medias.length()) {
                    val m = medias.optJSONObject(i) ?: continue
                    if (!m.optString("type").equals(type, ignoreCase = true)) continue
                    val rawUrl = m.optString("url").takeIf { it.isNotBlank() } ?: continue
                    val url = normalizeScraperUrl(rawUrl) ?: continue
                    val region = m.optString("region").lowercase(Locale.ROOT)
                    matches += region to url
                }
                if (matches.isNotEmpty()) {
                    for (reg in regionOrder) {
                        matches.firstOrNull { it.first == reg }?.let { out.add(it.second) }
                    }
                    matches.forEach { out.add(it.second) }
                }
            }
            return out.toList()
        }
        fun pickMedia(vararg types: String): String? = pickMediaCandidates(*types).firstOrNull()

        val marqueeCandidates = pickMediaCandidates(
            "wheel-hd",
            "wheel",
            "wheel-carbon",
            "wheel-steel",
            "screenmarquee",
            "screenmarqueesmall",
            "marquee"
        )

        return ScrapedGameData(
            title = title,
            description = description,
            developer = developer,
            publisher = publisher,
            genre = genre,
            releaseYear = releaseYear,
            players = players,
            rating = rating,
            coverUrl = pickMedia("box-2D", "box-3D", "mixrbv2"),
            backcoverUrl = pickMedia("box-2D-back"),
            box3dUrl = pickMedia("box-3D"),
            miximageUrl = pickMedia("mixrbv2", "mixrbv1"),
            screenshotUrl = pickMedia("ss", "sstitle"),
            titlescreenUrl = pickMedia("sstitle"),
            fanartUrl = pickMedia("fanart"),
            marqueeUrl = marqueeCandidates.firstOrNull(),
            marqueeFallbackUrls = marqueeCandidates.drop(1),
            physicalMediaUrl = pickMedia("support-2D", "support-texture"),
            videoUrl = pickMedia("video-normalized", "video"),
            manualUrl = pickMedia("manuel")
        )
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
            val rawTree = httpGetTextSuspend(apiUrl) ?: return@withLock null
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

    internal fun normalizeMatchKey(raw: String): String =
        com.pocketlauncher.util.TextNormalization.normalizeTitleKey(raw, stripMetadataTags = true)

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
            backcoverUrl = primary.backcoverUrl ?: fallback.backcoverUrl,
            screenshotUrl = primary.screenshotUrl ?: fallback.screenshotUrl,
            titlescreenUrl = primary.titlescreenUrl ?: fallback.titlescreenUrl,
            fanartUrl = primary.fanartUrl ?: fallback.fanartUrl,
            marqueeUrl = primary.marqueeUrl ?: fallback.marqueeUrl,
            marqueeFallbackUrls = primary.marqueeFallbackUrls.ifEmpty { fallback.marqueeFallbackUrls },
            physicalMediaUrl = primary.physicalMediaUrl ?: fallback.physicalMediaUrl,
            box3dUrl = primary.box3dUrl ?: fallback.box3dUrl,
            miximageUrl = primary.miximageUrl ?: fallback.miximageUrl,
            videoUrl = primary.videoUrl ?: fallback.videoUrl,
            manualUrl = primary.manualUrl ?: fallback.manualUrl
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

    internal fun normalizeScraperUrl(urlStr: String): String? {
        val trimmed = urlStr.trim()
        if (trimmed.isBlank()) return null
        val lower = trimmed.lowercase(Locale.ROOT)
        if (lower.startsWith("https://")) return trimmed
        if (lower.startsWith("http://")) {
            val host = runCatching { URL(trimmed).host.lowercase(Locale.ROOT) }.getOrNull() ?: return null
            if (host.endsWith("screenscraper.fr") ||
                host.endsWith("thegamesdb.net") ||
                host.endsWith("github.com") ||
                host.endsWith("githubusercontent.com")
            ) {
                return "https://" + trimmed.substring("http://".length)
            }
        }
        return null
    }

    private fun isScreenScraperHost(urlStr: String): Boolean =
        runCatching { URL(urlStr).host.lowercase(Locale.ROOT).endsWith("screenscraper.fr") }.getOrDefault(false)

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

    private fun recordScreenScraperStatus(code: Int, endpoint: String, label: String) {
        when (code) {
            in 200..299 -> Unit
            430, 431 -> {
                lastScreenScraperError = ScreenScraperError.QUOTA_EXCEEDED
                runCatching { android.util.Log.w("GameScraper", "ScreenScraper $endpoint HTTP $code (quota exceeded) for $label") }
            }
            401, 403 -> {
                lastScreenScraperError = ScreenScraperError.AUTH_FAILED
                runCatching { android.util.Log.w("GameScraper", "ScreenScraper $endpoint HTTP $code (auth failed) for $label") }
            }
            else -> {
                runCatching { android.util.Log.w("GameScraper", "ScreenScraper $endpoint HTTP $code for $label") }
            }
        }
    }

    private suspend fun httpGetTextSuspend(urlStr: String): String? = httpGetTextWithStatus(urlStr).second

    private suspend fun httpGetTextWithStatus(urlStr: String): Pair<Int, String?> {
        val safeUrl = normalizeScraperUrl(urlStr) ?: return -1 to null
        val isSs = isScreenScraperHost(safeUrl)
        var backoffMs = 1_200L
        var lastCode = -1
        repeat(3) { attempt ->
            if (cancelRequested) return lastCode to null
            val (code, text) = if (isSs) {
                screenScraperGate.withPermit {
                    val res = executeHttpGetText(safeUrl)
                    kotlinx.coroutines.delay(140L)
                    res
                }
            } else {
                executeHttpGetText(safeUrl)
            }
            lastCode = code
            if (text != null) return code to text
            // Retry on transient timeout/network error (-1), 429 rate-limit, and 5xx server errors;
            // never retry permanent 401/403/404/430/431 responses.
            val retryable = code == -1 || code == 429 || code in 500..599
            if (retryable && attempt < 2 && !cancelRequested) {
                kotlinx.coroutines.delay(backoffMs)
                backoffMs = (backoffMs * 2).coerceAtMost(4_800L)
            } else {
                return code to null
            }
        }
        return lastCode to null
    }

    private fun executeHttpGetText(urlStr: String): Pair<Int, String?> = runCatching {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            setRequestProperty("User-Agent", USER_AGENT)
        }
        try {
            val code = conn.responseCode
            if (code in 200..299) {
                if (conn.contentLengthLong > MAX_HTTP_TEXT_BYTES) return@runCatching code to null
                val bytes = conn.inputStream.use { readBoundedBytes(it, MAX_HTTP_TEXT_BYTES) }
                code to bytes?.toString(Charsets.UTF_8)
            } else {
                code to null
            }
        } finally {
            conn.disconnect()
        }
    }.getOrDefault(-1 to null)

    private suspend fun downloadBytesSuspend(urlStr: String, maxBytes: Int = MAX_HTTP_IMAGE_BYTES): ByteArray? {
        val safeUrl = normalizeScraperUrl(urlStr) ?: return null
        val isSs = isScreenScraperHost(safeUrl)
        var backoffMs = 1_200L
        repeat(3) { attempt ->
            if (cancelRequested) return null
            val (code, bytes) = if (isSs) {
                screenScraperGate.withPermit {
                    val res = executeDownloadBytes(safeUrl, maxBytes)
                    kotlinx.coroutines.delay(140L)
                    res
                }
            } else {
                executeDownloadBytes(safeUrl, maxBytes)
            }
            if (bytes != null) return bytes
            if (isSs && (code == 430 || code == 431)) {
                recordScreenScraperStatus(code, "mediaJeu", "media")
                return null
            }
            val retryable = code == -1 || code == 429 || code in 500..599
            if (retryable && attempt < 2 && !cancelRequested) {
                kotlinx.coroutines.delay(backoffMs)
                backoffMs = (backoffMs * 2).coerceAtMost(4_800L)
            } else {
                return null
            }
        }
        return null
    }

    private fun executeDownloadBytes(urlStr: String, maxBytes: Int): Pair<Int, ByteArray?> = runCatching {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            instanceFollowRedirects = true
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = if (maxBytes > MAX_HTTP_IMAGE_BYTES) 25_000 else READ_TIMEOUT_MS
            setRequestProperty("User-Agent", USER_AGENT)
        }
        try {
            val code = conn.responseCode
            if (code in 200..299) {
                if (conn.contentLengthLong > maxBytes) return@runCatching code to null
                code to conn.inputStream.use { readBoundedBytes(it, maxBytes) }
            } else {
                code to null
            }
        } finally {
            conn.disconnect()
        }
    }.getOrDefault(-1 to null)

    private const val MAX_HTTP_MANUAL_BYTES = 25 * 1024 * 1024

    private fun isPdfBytes(bytes: ByteArray): Boolean =
        bytes.size >= 4 &&
            bytes[0] == 0x25.toByte() &&
            bytes[1] == 0x50.toByte() &&
            bytes[2] == 0x44.toByte() &&
            bytes[3] == 0x46.toByte()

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
