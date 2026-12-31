package com.pocketlauncher.data.games

import android.content.Context
import android.content.pm.ApplicationInfo
import android.net.Uri
import android.provider.DocumentsContract
import com.pocketlauncher.data.AppRepository
import com.pocketlauncher.data.LauncherSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean

data class GameLibraryState(
    val games: List<GameEntry> = emptyList(),
    val isScanning: Boolean = false,
    val lastScanMs: Long = 0L,
    val scanCurrentSystem: String? = null,
    val scannedSystems: List<Pair<String, Int>> = emptyList(),
    val scannedGamesCount: Int = 0,
    val totalSystemFolders: Int = 0
)

object GameLibraryRepository {
    private const val CACHE_FILE_NAME = "game_hub_library.json"
    private const val COLLECTIONS_FILE_NAME = "game_hub_collections.json"
    private const val SMART_COLLECTIONS_FILE_NAME = "game_hub_smart_collections.json"
    private const val HIDDEN_FILE_NAME = "game_hub_hidden.json"
    private val IMAGE_EXTENSIONS = setOf("png", "jpg", "jpeg", "webp", "gif")
    private val VIDEO_EXTENSIONS = setOf("mp4", "webm", "mkv")
    private const val MIN_SESSION_SECONDS = 5L
    private const val MAX_SESSION_SECONDS = 12L * 3600L

    private val _state = MutableStateFlow(GameLibraryState())
    val state: StateFlow<GameLibraryState> = _state.asStateFlow()

    private val _customCollections = MutableStateFlow<List<GameCollection>>(emptyList())
    val customCollections: StateFlow<List<GameCollection>> = _customCollections.asStateFlow()

    private val _smartCollections = MutableStateFlow<List<SmartGameCollection>>(emptyList())
    val smartCollections: StateFlow<List<SmartGameCollection>> = _smartCollections.asStateFlow()

    enum class HubQuickOverlay { ACTIVITY_LOG, SURPRISE_ME, UNIVERSAL_SEARCH }

    data class HubOverlayRequest(
        val screenKey: String,
        val overlay: HubQuickOverlay,
        val seq: Long
    )

    private val overlayReqSeq = java.util.concurrent.atomic.AtomicLong(0L)
    private val _hubOverlayRequest = MutableStateFlow<HubOverlayRequest?>(null)
    val hubOverlayRequest: StateFlow<HubOverlayRequest?> = _hubOverlayRequest.asStateFlow()

    fun requestOpenOverlay(screenKey: String, overlay: HubQuickOverlay) {
        _hubOverlayRequest.value = HubOverlayRequest(
            screenKey = screenKey,
            overlay = overlay,
            seq = overlayReqSeq.incrementAndGet()
        )
    }

    fun consumeOverlayRequest(seq: Long) {
        if (_hubOverlayRequest.value?.seq == seq) {
            _hubOverlayRequest.value = null
        }
    }

    private val _hiddenGameIds = MutableStateFlow<Set<String>>(emptySet())
    val hiddenGameIds: StateFlow<Set<String>> = _hiddenGameIds.asStateFlow()

    private val _focusedCollectionKey = MutableStateFlow<String?>(null)
    val focusedCollectionKey: StateFlow<String?> = _focusedCollectionKey.asStateFlow()

    private val _swapTargetScreen = MutableStateFlow<Pair<String, Long>?>(null)
    val swapTargetScreen: StateFlow<Pair<String, Long>?> = _swapTargetScreen.asStateFlow()

    enum class CompanionSyncAction {
        OPEN_HUB,
        CLOSE_HUB_TO_LAST_HOME,
        GO_FIRST_HOME_PAGE
    }

    data class CompanionSyncEvent(
        val targetScreenKey: String,
        val action: CompanionSyncAction,
        val seq: Long
    ) {
        val open: Boolean get() = action == CompanionSyncAction.OPEN_HUB
    }

    private val companionSyncSeq = java.util.concurrent.atomic.AtomicLong(0L)
    private val _companionSyncEvents = MutableStateFlow<Map<String, CompanionSyncEvent>>(emptyMap())
    val companionSyncEvents: StateFlow<Map<String, CompanionSyncEvent>> = _companionSyncEvents.asStateFlow()

    fun requestCompanionSync(targetScreenKey: String, open: Boolean) {
        val action = if (open) CompanionSyncAction.OPEN_HUB else CompanionSyncAction.CLOSE_HUB_TO_LAST_HOME
        val nextSeq = companionSyncSeq.incrementAndGet()
        _companionSyncEvents.update { prev ->
            prev + (targetScreenKey to CompanionSyncEvent(targetScreenKey, action, nextSeq))
        }
    }

    fun requestGoFirstHomePage(targetScreenKey: String) {
        val nextSeq = companionSyncSeq.incrementAndGet()
        _companionSyncEvents.update { prev ->
            prev + (targetScreenKey to CompanionSyncEvent(targetScreenKey, CompanionSyncAction.GO_FIRST_HOME_PAGE, nextSeq))
        }
    }

    private val screenResumedMap = java.util.concurrent.ConcurrentHashMap<String, Boolean>()
    private val screenOnPocketHubMap = java.util.concurrent.ConcurrentHashMap<String, Boolean>()

    fun setScreenResumed(screenKey: String, resumed: Boolean) {
        screenResumedMap[screenKey] = resumed
    }

    fun isScreenResumed(screenKey: String): Boolean =
        screenResumedMap[screenKey] == true

    fun setScreenOnPocketHub(screenKey: String, onHub: Boolean) {
        screenOnPocketHubMap[screenKey] = onHub
    }

    fun isScreenOnPocketHub(screenKey: String): Boolean =
        screenOnPocketHubMap[screenKey] == true

    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO.limitedParallelism(1))
    private val scanningFlag = AtomicBoolean(false)

    @Volatile
    var preservedStepName: String? = null
    @Volatile
    var preservedCollectionKey: String? = null
    @Volatile
    var preservedGameId: String? = null
    @Volatile
    private var lastSwapTimeMs: Long = 0L

    fun syncActiveHubState(stepName: String, collectionKey: String, gameId: String?) {
        preservedStepName = stepName
        preservedCollectionKey = collectionKey
        preservedGameId = gameId
    }

    fun requestSwapToOpposite(currentScreenKey: String, stepName: String, collectionKey: String, gameId: String?): Boolean {
        val now = System.currentTimeMillis()
        if (now - lastSwapTimeMs < 100L) return false
        lastSwapTimeMs = now
        preservedStepName = stepName
        preservedCollectionKey = collectionKey
        preservedGameId = gameId
        val target = if (currentScreenKey == "secondary") "primary" else "secondary"
        _activeHostScreen.value = target
        _swapTargetScreen.value = target to now
        return true
    }

    fun requestOpenOnPreferredScreen(preferredScreenKey: String) {
        val target = if (preferredScreenKey == "secondary") "secondary" else "primary"
        _activeHostScreen.value = target
        requestCompanionSync(target, open = true)
    }

    fun isRecentSwap(windowMs: Long = 900L): Boolean =
        System.currentTimeMillis() - lastSwapTimeMs < windowMs

    fun requestSwapToScreen(targetScreenKey: String) {
        val now = System.currentTimeMillis()
        if (now - lastSwapTimeMs < 100L) return
        lastSwapTimeMs = now
        _activeHostScreen.value = targetScreenKey
        _swapTargetScreen.value = targetScreenKey to now
    }

    private val awaitingExternalReturn = AtomicBoolean(false)

    fun setFocusedCollectionKey(key: String?) {
        _focusedCollectionKey.value = key
    }

    fun markAwaitingExternalReturn() {
        awaitingExternalReturn.set(true)
    }

    fun consumeExternalReturnFlag(): Boolean = awaitingExternalReturn.getAndSet(false)

    suspend fun deleteAllPocketHubData(context: Context) {
        val appContext = context.applicationContext
        withContext(Dispatchers.IO) {
            GameHubStorage.deleteDefaultDataDirs(appContext)
            EsDeThemeLoader.clearAllThemes(appContext)
            RetroAchievementsService.clearAllCaches()
            com.pocketlauncher.ui.games.GameArtCache.clear()
            LauncherSettings.resetPocketHubSettings(appContext)
            _state.value = GameLibraryState()
            _customCollections.value = emptyList()
            _smartCollections.value = emptyList()
            runCatching { File(appContext.noBackupFilesDir, SMART_COLLECTIONS_FILE_NAME).delete() }
            ActivityLogRepository.clearAll(appContext)
            _hiddenGameIds.value = emptySet()
            _selectedGame.value = null
            _activeSessionGame.value = null
            _isGameRunningOnTop.value = false
            _companionBackdropUri.value = null
            _companionVideoUri.value = null
            _primarySingleScreenHero.value = SingleScreenHeroBackdrop()
            _secondarySingleScreenHero.value = SingleScreenHeroBackdrop()
            primarySingleScreenHeroBottomPx.floatValue = 0f
            secondarySingleScreenHeroBottomPx.floatValue = 0f
            primarySingleScreenHeroRevealFrac.floatValue = 0f
            secondarySingleScreenHeroRevealFrac.floatValue = 0f
            _focusedCollectionKey.value = null
            _searchOverlayOpen.value = false
            preservedStepName = null
            preservedCollectionKey = null
            preservedGameId = null
            activePlaySession = null
            PlaytimeSessionTracker.clear()
        }
    }

    data class HubMaintenanceProgress(
        val active: Boolean = false,
        val taskKey: String = "",
        val processed: Int = 0,
        val total: Int = 0,
        val detail: String = ""
    )

    private val _maintenanceProgress = MutableStateFlow<HubMaintenanceProgress?>(null)
    val maintenanceProgress: StateFlow<HubMaintenanceProgress?> = _maintenanceProgress.asStateFlow()

    /**
     * Rescans ROMs first so the live library is up to date, then removes any media/metadata files
     * whose ROM no longer exists on disk. Returns the number of cleaned files/entries.
     */
    suspend fun cleanOrphanedData(context: Context): Int {
        val appContext = context.applicationContext
        val localizedContext = LauncherSettings.localizedContext(appContext)
        _maintenanceProgress.value = HubMaintenanceProgress(
            active = true,
            taskKey = "clean_orphans",
            processed = 0,
            total = 0,
            detail = localizedContext.getString(com.pocketlauncher.R.string.pocket_hub_clean_orphans_stage_rescan)
        )
        return try {
            rescan(appContext)
            withContext(Dispatchers.IO) {
                val prefs = LauncherSettings.prefs.value
                val validKeysBySystem = mutableMapOf<String, MutableSet<String>>()
                _state.value.games.forEach { game ->
                    val base = GameLibraryUtils.mediaBaseName(game.systemId, game.fileName)
                    val rawKey = base.lowercase(Locale.ROOT)
                    val sanitizedKey = GameHubStorage.sanitizeFileName(base).lowercase(Locale.ROOT)
                    val set = validKeysBySystem.getOrPut(game.systemId) { mutableSetOf() }
                    set += rawKey
                    set += sanitizedKey
                }
                val cleaned = GameHubStorage.cleanOrphanedMedia(
                    context = appContext,
                    customTreeUri = prefs.gameHubDataTreeUri,
                    validBaseKeysBySystem = validKeysBySystem,
                    onProgress = { processed, total, name ->
                        _maintenanceProgress.value = HubMaintenanceProgress(
                            active = true,
                            taskKey = "clean_orphans",
                            processed = processed,
                            total = total,
                            detail = name
                        )
                    }
                )
                if (cleaned > 0) {
                    com.pocketlauncher.ui.games.GameArtCache.clear()
                }
                cleaned
            }
        } finally {
            _maintenanceProgress.value = null
        }
    }

    /**
     * Deletes all downloaded video previews and clears videoUri from all cached/in-memory games.
     */
    suspend fun deleteAllDownloadedVideos(context: Context): Int {
        val appContext = context.applicationContext
        val localizedContext = LauncherSettings.localizedContext(appContext)
        _maintenanceProgress.value = HubMaintenanceProgress(
            active = true,
            taskKey = "delete_videos",
            processed = 0,
            total = 0,
            detail = localizedContext.getString(com.pocketlauncher.R.string.pocket_hub_delete_videos_stage_scan)
        )
        return try {
            withContext(Dispatchers.IO) {
                val prefs = LauncherSettings.prefs.value
                val deleted = GameHubStorage.deleteAllVideos(
                    context = appContext,
                    customTreeUri = prefs.gameHubDataTreeUri,
                    onProgress = { processed, total, name ->
                        _maintenanceProgress.value = HubMaintenanceProgress(
                            active = true,
                            taskKey = "delete_videos",
                            processed = processed,
                            total = total,
                            detail = name
                        )
                    }
                )
                val updatedGames = _state.value.games.map { g ->
                    if (g.videoUri != null) g.copy(videoUri = null) else g
                }
                _state.update { it.copy(games = updatedGames) }
                _selectedGame.update { it?.copy(videoUri = null) }
                _activeSessionGame.update { it?.copy(videoUri = null) }
                _companionVideoUri.value = null
                saveCache(appContext, updatedGames, _state.value.lastScanMs)
                deleted
            }
        } finally {
            _maintenanceProgress.value = null
        }
    }

    private val _activeHostScreen = MutableStateFlow<String?>(null)
    val activeHostScreen: StateFlow<String?> = _activeHostScreen.asStateFlow()

    private val _selectedGame = MutableStateFlow<GameEntry?>(null)
    val selectedGame: StateFlow<GameEntry?> = _selectedGame.asStateFlow()

    private val _companionBackdropUri = MutableStateFlow<String?>(null)
    val companionBackdropUri: StateFlow<String?> = _companionBackdropUri.asStateFlow()

    private val _companionVideoUri = MutableStateFlow<String?>(null)
    val companionVideoUri: StateFlow<String?> = _companionVideoUri.asStateFlow()

    fun setCompanionVideoUri(uri: String?) {
        _companionVideoUri.value = uri
    }

    private val _isBottomScreenAutoDimmed = MutableStateFlow(false)
    val isBottomScreenAutoDimmed: StateFlow<Boolean> = _isBottomScreenAutoDimmed.asStateFlow()

    private val _isGameRunningOnTop = MutableStateFlow(false)
    val isGameRunningOnTop: StateFlow<Boolean> = _isGameRunningOnTop.asStateFlow()

    private val _activeSessionGame = MutableStateFlow<GameEntry?>(null)
    val activeSessionGame: StateFlow<GameEntry?> = _activeSessionGame.asStateFlow()

    private val _activeSessionStartMs = MutableStateFlow(0L)
    val activeSessionStartMs: StateFlow<Long> = _activeSessionStartMs.asStateFlow()

    private val _isSecondaryOnPocketHubPage = MutableStateFlow(false)
    val isSecondaryOnPocketHubPage: StateFlow<Boolean> = _isSecondaryOnPocketHubPage.asStateFlow()

    fun setSecondaryOnPocketHubPage(onPage: Boolean) {
        if (_isSecondaryOnPocketHubPage.value != onPage) {
            _isSecondaryOnPocketHubPage.value = onPage
        }
        if (!onPage && _isBottomScreenAutoDimmed.value) {
            _isBottomScreenAutoDimmed.value = false
        }
    }

    fun setBottomScreenAutoDimmed(dimmed: Boolean) {
        val effective = dimmed && _isSecondaryOnPocketHubPage.value
        if (_isBottomScreenAutoDimmed.value != effective) {
            _isBottomScreenAutoDimmed.value = effective
        }
    }

    fun onGameLaunchedOnTop(game: GameEntry?, autoDim: Boolean) {
        _activeSessionGame.value = game
        _activeSessionStartMs.value = System.currentTimeMillis()
        _isGameRunningOnTop.value = true
        _isBottomScreenAutoDimmed.value = PocketHubDualScreenPolicy.shouldApplyAutoDim(
            isGameRunningOnTop = true,
            autoDimEnabled = autoDim,
            isSecondaryOnPocketHubPage = _isSecondaryOnPocketHubPage.value
        )
    }

    fun setCompanionBackdropUri(uri: String?) {
        if (_companionBackdropUri.value != uri) {
            _companionBackdropUri.value = uri
        }
    }

    data class SingleScreenHeroBackdrop(
        val active: Boolean = false,
        val artUri: String? = null,
        val videoUri: String? = null
    )

    private val _primarySingleScreenHero = MutableStateFlow(SingleScreenHeroBackdrop())
    private val _secondarySingleScreenHero = MutableStateFlow(SingleScreenHeroBackdrop())
    private val primarySingleScreenHeroBottomPx = androidx.compose.runtime.mutableFloatStateOf(0f)
    private val secondarySingleScreenHeroBottomPx = androidx.compose.runtime.mutableFloatStateOf(0f)
    private val primarySingleScreenHeroRevealFrac = androidx.compose.runtime.mutableFloatStateOf(0f)
    private val secondarySingleScreenHeroRevealFrac = androidx.compose.runtime.mutableFloatStateOf(0f)

    fun singleScreenHeroState(screenKey: String): StateFlow<SingleScreenHeroBackdrop> =
        if (screenKey == "secondary") _secondarySingleScreenHero.asStateFlow()
        else _primarySingleScreenHero.asStateFlow()

    fun singleScreenHeroBottomPxState(screenKey: String): androidx.compose.runtime.MutableFloatState =
        if (screenKey == "secondary") secondarySingleScreenHeroBottomPx
        else primarySingleScreenHeroBottomPx

    fun singleScreenHeroRevealFracState(screenKey: String): androidx.compose.runtime.MutableFloatState =
        if (screenKey == "secondary") secondarySingleScreenHeroRevealFrac
        else primarySingleScreenHeroRevealFrac

    fun setSingleScreenHeroBackdrop(
        screenKey: String,
        active: Boolean,
        artUri: String?,
        videoUri: String? = null
    ) {
        val target = if (screenKey == "secondary") _secondarySingleScreenHero else _primarySingleScreenHero
        val next = SingleScreenHeroBackdrop(
            active = active,
            artUri = if (active) artUri else null,
            videoUri = if (active) videoUri else null
        )
        if (target.value != next) {
            target.value = next
        }
        if (!active) {
            setSingleScreenHeroRevealFrac(screenKey, 0f)
        }
    }

    fun setSingleScreenHeroBottomPx(screenKey: String, bottomPx: Float) {
        val state = singleScreenHeroBottomPxState(screenKey)
        val clamped = bottomPx.coerceAtLeast(0f)
        if (kotlin.math.abs(state.floatValue - clamped) > 0.5f) {
            state.floatValue = clamped
        }
    }

    fun setSingleScreenHeroRevealFrac(screenKey: String, fraction: Float) {
        val state = singleScreenHeroRevealFracState(screenKey)
        val clamped = fraction.coerceIn(0f, 1f)
        if (kotlin.math.abs(state.floatValue - clamped) > 0.005f) {
            state.floatValue = clamped
        }
    }

    private val primaryLiveBackdropAlpha = androidx.compose.runtime.mutableFloatStateOf(0f)
    private val secondaryLiveBackdropAlpha = androidx.compose.runtime.mutableFloatStateOf(0f)

    fun liveBackdropAlphaState(screenKey: String): androidx.compose.runtime.MutableFloatState =
        if (screenKey == "secondary") secondaryLiveBackdropAlpha else primaryLiveBackdropAlpha

    fun setLiveBackdropAlpha(screenKey: String, alpha: Float) {
        val clamped = alpha.coerceIn(0f, 1f)
        val state = liveBackdropAlphaState(screenKey)
        if (state.floatValue != clamped) {
            state.floatValue = clamped
        }
    }

    private val _hubSettingsOpenScreens = MutableStateFlow<Set<String>>(emptySet())
    val hubSettingsOpenScreens: StateFlow<Set<String>> = _hubSettingsOpenScreens.asStateFlow()

    private val primaryHubSettingsBlurFrac = androidx.compose.runtime.mutableFloatStateOf(0f)
    private val secondaryHubSettingsBlurFrac = androidx.compose.runtime.mutableFloatStateOf(0f)
    private val primaryHubModalDimFrac = androidx.compose.runtime.mutableFloatStateOf(0f)
    private val secondaryHubModalDimFrac = androidx.compose.runtime.mutableFloatStateOf(0f)
    private val primarySearchBackdropBlurFrac = androidx.compose.runtime.mutableFloatStateOf(0f)
    private val secondarySearchBackdropBlurFrac = androidx.compose.runtime.mutableFloatStateOf(0f)

    fun hubSettingsBlurFractionState(screenKey: String): androidx.compose.runtime.MutableFloatState =
        if (screenKey == "secondary") secondaryHubSettingsBlurFrac else primaryHubSettingsBlurFrac

    fun setHubSettingsBlurFraction(screenKey: String, fraction: Float) {
        val clamped = fraction.coerceIn(0f, 1f)
        val state = hubSettingsBlurFractionState(screenKey)
        if (state.floatValue != clamped) state.floatValue = clamped
    }

    fun searchBackdropBlurFractionState(screenKey: String): androidx.compose.runtime.MutableFloatState =
        if (screenKey == "secondary") secondarySearchBackdropBlurFrac else primarySearchBackdropBlurFrac

    fun setSearchBackdropBlurFraction(screenKey: String, fraction: Float) {
        val clamped = fraction.coerceIn(0f, 1f)
        val state = searchBackdropBlurFractionState(screenKey)
        if (state.floatValue != clamped) state.floatValue = clamped
    }

    fun hubModalDimFractionState(screenKey: String): androidx.compose.runtime.MutableFloatState =
        if (screenKey == "secondary") secondaryHubModalDimFrac else primaryHubModalDimFrac

    fun setHubModalDimFraction(screenKey: String, fraction: Float) {
        val clamped = fraction.coerceIn(0f, 1f)
        val state = hubModalDimFractionState(screenKey)
        if (state.floatValue != clamped) state.floatValue = clamped
    }

    fun setHubSettingsOpen(screenKey: String, open: Boolean) {
        _hubSettingsOpenScreens.update { prev ->
            if (open) prev + screenKey else prev - screenKey
        }
        if (!open) setHubSettingsBlurFraction(screenKey, 0f)
    }

    @Volatile
    var activeHostScreenKey: String? = null

    @Volatile
    var activeHostGamepadDispatcher: com.pocketlauncher.input.GamepadDispatcher? = null

    private val _searchOverlayOpen = MutableStateFlow(false)
    val searchOverlayOpen: StateFlow<Boolean> = _searchOverlayOpen.asStateFlow()

    private val _searchOverlayScreenKey = MutableStateFlow<String?>(null)
    val searchOverlayScreenKey: StateFlow<String?> = _searchOverlayScreenKey.asStateFlow()

    fun setSearchOverlayOpen(open: Boolean, targetScreenKey: String? = null) {
        _searchOverlayOpen.value = open
        _searchOverlayScreenKey.value = if (open) targetScreenKey else null
    }

    @Volatile
    var activeSearchGamepadDispatcher: com.pocketlauncher.input.GamepadDispatcher? = null

    @Volatile
    private var activePlaySession: Pair<String, Long>? = null

    fun setHostScreen(screenKey: String?, active: Boolean) {
        if (active) {
            _activeHostScreen.value = screenKey
        } else if (_activeHostScreen.value == screenKey) {
            _activeHostScreen.value = null
            _selectedGame.value = null
        }
    }

    fun setSelectedGame(game: GameEntry?) {
        _selectedGame.value = game
    }

    private var cacheLoaded = false

    fun getLastDiscUri(context: Context, gameId: String): String? =
        context.getSharedPreferences("pocket_hub_last_disc", Context.MODE_PRIVATE)
            .getString(gameId, null)

    fun setLastDiscUri(context: Context, gameId: String, romUri: String) {
        context.getSharedPreferences("pocket_hub_last_disc", Context.MODE_PRIVATE)
            .edit().putString(gameId, romUri).apply()
    }

    fun loadCacheIfNeeded(context: Context) {
        if (cacheLoaded) return
        cacheLoaded = true
        loadCollections(context)
        loadSmartCollections(context)
        loadHiddenGames(context)
        ActivityLogRepository.loadIfNeeded(context)
        val file = File(context.noBackupFilesDir, CACHE_FILE_NAME)
        if (!file.isFile) return
        runCatching {
            val root = JSONObject(file.readText())
            val lastScan = root.optLong("lastScanMs", 0L)
            val schemaVersion = root.optInt("mediaSchemaVersion", 1)
            val arr = root.optJSONArray("games") ?: JSONArray()
            val list = buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    add(
                        GameEntry(
                            id = obj.optString("id"),
                            title = obj.optString("title"),
                            cleanTitle = obj.optString("cleanTitle"),
                            systemId = obj.optString("systemId"),
                            romUri = obj.optString("romUri").takeIf { it.isNotBlank() },
                            fileName = obj.optString("fileName"),
                            coverUri = obj.optString("coverUri").takeIf { it.isNotBlank() },
                            backcoverUri = obj.optString("backcoverUri").takeIf { it.isNotBlank() },
                            screenshotUri = obj.optString("screenshotUri").takeIf { it.isNotBlank() },
                            marqueeUri = obj.optString("marqueeUri").takeIf { it.isNotBlank() },
                            fanartUri = obj.optString("fanartUri").takeIf { it.isNotBlank() },
                            titlescreenUri = obj.optString("titlescreenUri").takeIf { it.isNotBlank() },
                            physicalMediaUri = obj.optString("physicalMediaUri").takeIf { it.isNotBlank() },
                            box3dUri = obj.optString("box3dUri").takeIf { it.isNotBlank() },
                            miximageUri = obj.optString("miximageUri").takeIf { it.isNotBlank() },
                            videoUri = obj.optString("videoUri").takeIf { it.isNotBlank() },
                            manualUri = obj.optString("manualUri").takeIf { it.isNotBlank() },
                            description = GameLibraryUtils.decodeHtmlEntities(obj.optString("description"))?.takeIf { it.isNotBlank() },
                            developer = GameLibraryUtils.decodeHtmlEntities(obj.optString("developer"))?.takeIf { it.isNotBlank() },
                            publisher = GameLibraryUtils.decodeHtmlEntities(obj.optString("publisher"))?.takeIf { it.isNotBlank() },
                            genre = GameLibraryUtils.decodeHtmlEntities(obj.optString("genre"))?.takeIf { it.isNotBlank() },
                            releaseYear = obj.optString("releaseYear").takeIf { it.isNotBlank() },
                            players = obj.optString("players").takeIf { it.isNotBlank() },
                            rating = if (obj.has("rating") && !obj.isNull("rating")) obj.optDouble("rating").toFloat() else null,
                            isFavorite = obj.optBoolean("isFavorite", false),
                            lastPlayedMs = obj.optLong("lastPlayedMs", 0L),
                            playTimeSeconds = obj.optLong("playTimeSeconds", 0L),
                            playCount = obj.optInt("playCount", 0),
                            romHash = obj.optString("romHash").takeIf { it.isNotBlank() },
                            raGameId = if (obj.has("raGameId") && !obj.isNull("raGameId")) obj.optInt("raGameId").takeIf { it > 0 } else null,
                            customEmulatorPackage = obj.optString("customEmulatorPackage").takeIf { it.isNotBlank() },
                            customRetroArchCore = obj.optString("customRetroArchCore").takeIf { it.isNotBlank() },
                            androidComponentName = obj.optString("androidComponentName").takeIf { it.isNotBlank() },
                            scrapedTitle = obj.optString("scrapedTitle").takeIf { it.isNotBlank() },
                            useFileNameAsTitle = if (obj.has("useFileNameAsTitle") && !obj.isNull("useFileNameAsTitle")) obj.optBoolean("useFileNameAsTitle") else null,
                            manualBeaten = if (obj.has("manualBeaten") && !obj.isNull("manualBeaten")) obj.optBoolean("manualBeaten") else null,
                            discs = obj.optJSONArray("discs")?.let { dArr ->
                                buildList {
                                    for (di in 0 until dArr.length()) {
                                        val dObj = dArr.optJSONObject(di) ?: continue
                                        val dUri = dObj.optString("romUri").takeIf { it.isNotBlank() } ?: continue
                                        val dFile = dObj.optString("fileName").takeIf { it.isNotBlank() } ?: continue
                                        val dLabel = dObj.optString("label").takeIf { it.isNotBlank() } ?: "Disc ${di + 1}"
                                        add(GameDisc(label = dLabel, romUri = dUri, fileName = dFile))
                                    }
                                }
                            } ?: emptyList()
                        )
                    )
                }
            }
            val preferMetadata = LauncherSettings.prefs.value.gameHubPreferMetadataTitles
            val customCats = LauncherSettings.prefs.value.customCategories
            val sanitizedList = GameLibraryUtils.groupMultiDiscEntries(list.filterNot { entry ->
                entry.systemId == GameSystem.ANDROID.id &&
                    customCats[entry.fileName] != com.pocketlauncher.data.AppCategory.GAMES &&
                    (customCats[entry.fileName] != null || AppRepository.isKnownEmulator(entry.fileName, entry.title))
            }).map { entry ->
                val resolved = entry.resolvedCleanTitle(preferMetadata)
                if (resolved != entry.cleanTitle) entry.copy(cleanTitle = resolved) else entry
            }
            _state.value = GameLibraryState(games = sanitizedList, isScanning = false, lastScanMs = lastScan)
            ActivityLogRepository.recordDiscoveredGames(context, sanitizedList.map { it.id })
            if (schemaVersion < MEDIA_SCHEMA_VERSION && sanitizedList.isNotEmpty()) {
                refreshMediaForCachedGames(context.applicationContext)
            }
            if (sanitizedList.any { it.fileName.endsWith(".m3u", ignoreCase = true) && !it.isMultiDisc }) {
                hydrateCachedM3uDiscs(context.applicationContext)
            }
        }
    }

    private fun hydrateCachedM3uDiscs(appContext: Context) {
        ioScope.launch {
            val romsTreeStr = LauncherSettings.prefs.value.gameHubRomsTreeUri?.takeIf { it.isNotBlank() } ?: return@launch
            val romsTreeUri = Uri.parse(romsTreeStr)
            val candidates = _state.value.games.filter {
                it.fileName.endsWith(".m3u", ignoreCase = true) && !it.isMultiDisc && !it.romUri.isNullOrBlank()
            }
            if (candidates.isEmpty()) return@launch
            val childrenCache = mutableMapOf<String, List<SafDoc>>()
            val resolvedById = mutableMapOf<String, List<GameDisc>>()
            for (entry in candidates) {
                val romUri = runCatching { Uri.parse(entry.romUri) }.getOrNull() ?: continue
                val docId = runCatching { DocumentsContract.getDocumentId(romUri) }.getOrNull() ?: continue
                val parentDocId = when {
                    '/' in docId -> docId.substringBeforeLast('/')
                    ':' in docId -> docId.substringBeforeLast(':') + ":"
                    else -> ""
                }
                if (parentDocId.isBlank()) continue
                val m3uText = readSmallSafText(appContext, romUri) ?: continue
                val parentChildren = childrenCache.getOrPut(parentDocId) { queryChildren(appContext, romsTreeUri, parentDocId) }
                val discs = resolveM3uDiscs(appContext, romsTreeUri, parentDocId, parentChildren, m3uText, childrenCache)
                if (discs.size > 1) {
                    resolvedById[entry.id] = discs
                }
            }
            if (resolvedById.isEmpty()) return@launch
            val updated = _state.value.games.map { g ->
                val discs = resolvedById[g.id]
                if (discs != null && g.discs.isEmpty()) g.copy(discs = discs) else g
            }
            _state.update { it.copy(games = updated) }
            saveCache(appContext, updated, _state.value.lastScanMs)
        }
    }

    private const val MEDIA_SCHEMA_VERSION = 2

    private fun refreshMediaForCachedGames(appContext: Context) {
        ioScope.launch {
            val current = _state.value.games
            if (current.isEmpty()) return@launch
            val prefs = LauncherSettings.prefs.value
            val customDataTreeUri = prefs.gameHubDataTreeUri
            val mediaTreeUri = prefs.gameHubMediaTreeUri?.takeIf { it.isNotBlank() }?.let { Uri.parse(it) }
            val esDeMediaRootDocId = mediaTreeUri?.let { resolveEsDeMediaRootDocId(appContext, it) }
            val esDeSystemDirs = if (mediaTreeUri != null && esDeMediaRootDocId != null) {
                queryChildren(appContext, mediaTreeUri, esDeMediaRootDocId).filter { it.isDirectory }
            } else emptyList()

            val systemIds = current.map { it.systemId }.distinct()
            val indexBySystem = mutableMapOf<String, SystemMediaIndex>()
            for (sysId in systemIds) {
                val sys = GameSystem.fromId(sysId)
                val esDeMedia = if (mediaTreeUri != null && esDeSystemDirs.isNotEmpty() && sys != null) {
                    buildEsDeSystemMediaIndex(appContext, mediaTreeUri, esDeSystemDirs, sys, sys.esDeFolderName)
                } else SystemMediaIndex()
                val localMedia = GameHubStorage.scanLocalSystemMedia(appContext, customDataTreeUri, sysId)
                indexBySystem[sysId] = esDeMedia.mergeWith(localMedia)
            }

            val updated = _state.value.games.map { g ->
                val idx = indexBySystem[g.systemId] ?: return@map g
                val keys = if (g.systemId == GameSystem.ANDROID.id) {
                    listOf(g.fileName.lowercase(Locale.ROOT), g.title.lowercase(Locale.ROOT)).distinct()
                } else {
                    GameLibraryUtils.mediaKeyCandidatesForRom(g.fileName, null)
                }
                g.copy(
                    coverUri = GameLibraryUtils.resolveMediaUri(idx.covers, keys) ?: g.coverUri,
                    backcoverUri = GameLibraryUtils.resolveMediaUri(idx.backcovers, keys) ?: g.backcoverUri,
                    screenshotUri = GameLibraryUtils.resolveMediaUri(idx.screenshots, keys) ?: g.screenshotUri,
                    marqueeUri = GameLibraryUtils.resolveMediaUri(idx.marquees, keys) ?: g.marqueeUri,
                    fanartUri = GameLibraryUtils.resolveMediaUri(idx.fanart, keys) ?: g.fanartUri,
                    titlescreenUri = GameLibraryUtils.resolveMediaUri(idx.titlescreens, keys) ?: g.titlescreenUri,
                    physicalMediaUri = GameLibraryUtils.resolveMediaUri(idx.physicalMedia, keys) ?: g.physicalMediaUri,
                    box3dUri = GameLibraryUtils.resolveMediaUri(idx.boxes3d, keys) ?: g.box3dUri,
                    miximageUri = GameLibraryUtils.resolveMediaUri(idx.miximages, keys) ?: g.miximageUri,
                    videoUri = GameLibraryUtils.resolveMediaUri(idx.videos, keys) ?: g.videoUri,
                    manualUri = GameLibraryUtils.resolveMediaUri(idx.manuals, keys) ?: g.manualUri
                )
            }
            _state.update { it.copy(games = updated) }
            saveCache(appContext, updated, _state.value.lastScanMs)
        }
    }

    private fun saveCache(context: Context, games: List<GameEntry>, lastScanMs: Long) {
        runCatching {
            val arr = JSONArray()
            games.forEach { g ->
                arr.put(JSONObject().apply {
                    put("id", g.id)
                    put("title", g.title)
                    put("cleanTitle", g.cleanTitle)
                    put("systemId", g.systemId)
                    put("romUri", g.romUri ?: "")
                    put("fileName", g.fileName)
                    put("coverUri", g.coverUri ?: "")
                    put("backcoverUri", g.backcoverUri ?: "")
                    put("screenshotUri", g.screenshotUri ?: "")
                    put("marqueeUri", g.marqueeUri ?: "")
                    put("fanartUri", g.fanartUri ?: "")
                    put("titlescreenUri", g.titlescreenUri ?: "")
                    put("physicalMediaUri", g.physicalMediaUri ?: "")
                    put("box3dUri", g.box3dUri ?: "")
                    put("miximageUri", g.miximageUri ?: "")
                    put("videoUri", g.videoUri ?: "")
                    put("manualUri", g.manualUri ?: "")
                    put("description", g.description ?: "")
                    put("developer", g.developer ?: "")
                    put("publisher", g.publisher ?: "")
                    put("genre", g.genre ?: "")
                    put("releaseYear", g.releaseYear ?: "")
                    put("players", g.players ?: "")
                    if (g.rating != null) put("rating", g.rating.toDouble())
                    put("isFavorite", g.isFavorite)
                    put("lastPlayedMs", g.lastPlayedMs)
                    put("playTimeSeconds", g.playTimeSeconds)
                    put("playCount", g.playCount)
                    put("romHash", g.romHash ?: "")
                    if (g.raGameId != null) put("raGameId", g.raGameId)
                    put("customEmulatorPackage", g.customEmulatorPackage ?: "")
                    if (!g.customRetroArchCore.isNullOrBlank()) put("customRetroArchCore", g.customRetroArchCore)
                    put("androidComponentName", g.androidComponentName ?: "")
                    if (!g.scrapedTitle.isNullOrBlank()) put("scrapedTitle", g.scrapedTitle)
                    if (g.useFileNameAsTitle != null) put("useFileNameAsTitle", g.useFileNameAsTitle)
                    if (g.manualBeaten != null) put("manualBeaten", g.manualBeaten)
                    if (g.discs.isNotEmpty()) {
                        put("discs", JSONArray().apply {
                            g.discs.forEach { d ->
                                put(JSONObject().apply {
                                    put("label", d.label)
                                    put("romUri", d.romUri)
                                    put("fileName", d.fileName)
                                })
                            }
                        })
                    }
                })
            }
            val root = JSONObject().apply {
                put("lastScanMs", lastScanMs)
                put("mediaSchemaVersion", MEDIA_SCHEMA_VERSION)
                put("games", arr)
            }
            writeAtomicText(File(context.noBackupFilesDir, CACHE_FILE_NAME), root.toString())
        }
    }

    private fun writeAtomicText(target: File, content: String) {
        val tmp = File(target.parentFile, "${target.name}.tmp")
        tmp.writeText(content)
        if (!tmp.renameTo(target)) {
            target.writeText(content)
            tmp.delete()
        }
    }

    private fun scheduleSaveCache(context: Context) {
        val appCtx = context.applicationContext
        ioScope.launch {
            val snap = _state.value
            saveCache(appCtx, snap.games, snap.lastScanMs)
        }
    }

    private val pendingRescan = AtomicBoolean(false)

    /**
     * Launches a rescan on the repository's long-lived IO scope so leaving Settings or a picker
     * screen never cancels an in-progress ROM/ES-DE media scan.
     */
    fun launchRescan(context: Context) {
        val appCtx = context.applicationContext
        ioScope.launch { rescan(appCtx) }
    }

    suspend fun rescan(context: Context) {
        val appCtx = context.applicationContext
        if (!scanningFlag.compareAndSet(false, true)) {
            pendingRescan.set(true)
            return
        }
        try {
        val existingById = _state.value.games.associateBy { it.id }
        _state.update {
            it.copy(
                isScanning = true,
                scanCurrentSystem = null,
                scannedSystems = emptyList(),
                scannedGamesCount = 0,
                totalSystemFolders = 0
            )
        }
        val scanned = withContext(Dispatchers.IO) {
            val prefs = LauncherSettings.prefs.value
            val romsUri = prefs.gameHubRomsTreeUri?.let { runCatching { Uri.parse(it) }.getOrNull() }
            val mediaUri = prefs.gameHubMediaTreeUri?.let { runCatching { Uri.parse(it) }.getOrNull() }
            val customDataUri = prefs.gameHubDataTreeUri

            val romGames = if (romsUri != null) {
                scanRomsTree(appCtx, romsUri, mediaUri, customDataUri, prefs.gameHubCustomFolders)
            } else {
                emptyList()
            }
            _state.update { it.copy(scanCurrentSystem = GameSystem.ANDROID.displayName) }
            val androidGames = scanAndroidGames(appCtx)
            if (androidGames.isNotEmpty()) {
                _state.update {
                    it.copy(
                        scannedSystems = it.scannedSystems + (GameSystem.ANDROID.displayName to androidGames.size),
                        scannedGamesCount = romGames.size + androidGames.size
                    )
                }
            }
            val preferMetadata = prefs.gameHubPreferMetadataTitles
            (romGames + androidGames)
                .map { entry ->
                    val prev = existingById[entry.id]
                    if (prev != null) {
                        val mergedUseFile = entry.useFileNameAsTitle ?: prev.useFileNameAsTitle
                        val mergedScraped = entry.scrapedTitle ?: prev.scrapedTitle
                        val resolvedClean = GameLibraryUtils.resolveEffectiveTitle(
                            systemId = entry.systemId,
                            rawTitle = entry.title,
                            fileName = entry.fileName,
                            scrapedTitle = mergedScraped,
                            useFileNameOverride = mergedUseFile,
                            preferMetadataByDefault = preferMetadata
                        )
                        entry.copy(
                            cleanTitle = resolvedClean,
                            scrapedTitle = mergedScraped,
                            useFileNameAsTitle = mergedUseFile,
                            manualBeaten = entry.manualBeaten ?: prev.manualBeaten,
                            isFavorite = prev.isFavorite || entry.isFavorite,
                            lastPlayedMs = maxOf(prev.lastPlayedMs, entry.lastPlayedMs),
                            playTimeSeconds = maxOf(prev.playTimeSeconds, entry.playTimeSeconds),
                            playCount = maxOf(prev.playCount, entry.playCount),
                            romHash = prev.romHash ?: entry.romHash,
                            raGameId = prev.raGameId ?: entry.raGameId,
                            customEmulatorPackage = prev.customEmulatorPackage,
                            customRetroArchCore = prev.customRetroArchCore,
                            description = entry.description ?: prev.description,
                            developer = entry.developer ?: prev.developer,
                            publisher = entry.publisher ?: prev.publisher,
                            genre = entry.genre ?: prev.genre,
                            releaseYear = entry.releaseYear ?: prev.releaseYear,
                            players = entry.players ?: prev.players,
                            rating = entry.rating ?: prev.rating
                        )
                    } else entry
                }
                .sortedBy { it.cleanTitle.lowercase(Locale.ROOT) }
        }
        val now = System.currentTimeMillis()
        _state.update { prev ->
            GameLibraryState(
                games = scanned,
                isScanning = false,
                lastScanMs = now,
                scanCurrentSystem = null,
                scannedSystems = prev.scannedSystems,
                scannedGamesCount = scanned.size,
                totalSystemFolders = prev.totalSystemFolders
            )
        }
        _selectedGame.value?.let { currentSel ->
            _selectedGame.value = scanned.firstOrNull { it.id == currentSel.id }
        }
        ActivityLogRepository.loadIfNeeded(appCtx)
        ActivityLogRepository.recordDiscoveredGames(appCtx, scanned.map { it.id }, now)
        scheduleSaveCache(appCtx)
        } finally {
            scanningFlag.set(false)
            _state.update { if (it.isScanning) it.copy(isScanning = false, scanCurrentSystem = null) else it }
            if (pendingRescan.compareAndSet(true, false)) {
                ioScope.launch { rescan(appCtx) }
            }
        }
    }

    fun updateGameEntry(context: Context, updatedEntry: GameEntry) {
        _state.update { st ->
            st.copy(games = st.games.map { if (it.id == updatedEntry.id) updatedEntry else it })
        }
        if (_selectedGame.value?.id == updatedEntry.id) {
            _selectedGame.value = updatedEntry
        }
        scheduleSaveCache(context)
    }

    /**
     * Immediately recomputes [GameEntry.cleanTitle] for every cached game when the user toggles
     * the global default between metadata titles and ROM/file names.
     */
    fun recomputeGameTitles(context: Context, preferMetadataTitles: Boolean) {
        val currentGames = _state.value.games
        if (currentGames.isEmpty()) return
        var changed = false
        val updated = currentGames.map { g ->
            val resolved = g.resolvedCleanTitle(preferMetadataTitles)
            if (resolved != g.cleanTitle) {
                changed = true
                g.copy(cleanTitle = resolved)
            } else g
        }.sortedBy { it.cleanTitle.lowercase(Locale.ROOT) }
        if (!changed) return
        _state.update { it.copy(games = updated) }
        _selectedGame.value?.let { sel ->
            _selectedGame.value = updated.firstOrNull { it.id == sel.id } ?: sel
        }
        _activeSessionGame.value?.let { active ->
            _activeSessionGame.value = updated.firstOrNull { it.id == active.id } ?: active
        }
        scheduleSaveCache(context.applicationContext)
    }

    /**
     * Persists manual metadata edits (title mode, rating, favorite, beaten, cleared fields,
     * replaced/deleted artwork) to both the library cache and per-system gamelist.json.
     */
    fun persistGameMetadataEdit(context: Context, updatedEntry: GameEntry) {
        val appContext = context.applicationContext
        updateGameEntry(appContext, updatedEntry)
        if (_activeSessionGame.value?.id == updatedEntry.id) {
            _activeSessionGame.value = updatedEntry
        }
        ioScope.launch {
            runCatching {
                val customDataUri = LauncherSettings.prefs.value.gameHubDataTreeUri
                val baseKey = GameLibraryUtils.mediaBaseName(updatedEntry.systemId, updatedEntry.fileName).lowercase(Locale.ROOT)
                val existing = GameHubStorage.readSystemMetadata(appContext, customDataUri, updatedEntry.systemId).toMutableMap()
                existing[baseKey] = LocalGameMetadata(
                    baseKey = baseKey,
                    name = updatedEntry.scrapedTitle,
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
                GameHubStorage.writeSystemMetadata(appContext, customDataUri, updatedEntry.systemId, existing)
            }
        }
    }

    suspend fun replaceGameMediaFromUri(
        context: Context,
        game: GameEntry,
        mediaType: String,
        sourceUri: Uri
    ): GameEntry? = withContext(Dispatchers.IO) {
        val appContext = context.applicationContext
        val bytes = runCatching {
            appContext.contentResolver.openInputStream(sourceUri)?.use { it.readBytes() }
        }.getOrNull() ?: return@withContext null
        if (bytes.size < 64) return@withContext null
        val ext = when {
            mediaType == GameHubStorage.MEDIA_MANUALS -> "pdf"
            bytes.size >= 4 && bytes[0] == 0x25.toByte() && bytes[1] == 0x50.toByte() && bytes[2] == 0x44.toByte() && bytes[3] == 0x46.toByte() -> "pdf"
            bytes.size >= 3 && bytes[0] == 0xFF.toByte() && bytes[1] == 0xD8.toByte() -> "jpg"
            bytes.size >= 4 && bytes[0] == 0x89.toByte() && bytes[1] == 0x50.toByte() -> "png"
            else -> "webp"
        }
        val baseName = GameLibraryUtils.mediaBaseName(game.systemId, game.fileName)
        val savedUri = GameHubStorage.saveMediaBytes(
            context = appContext,
            customTreeUri = LauncherSettings.prefs.value.gameHubDataTreeUri,
            systemId = game.systemId,
            mediaType = mediaType,
            baseName = baseName,
            extension = ext,
            bytes = bytes
        ) ?: return@withContext null

        val updated = when (mediaType) {
            GameHubStorage.MEDIA_COVERS -> game.copy(coverUri = savedUri)
            GameHubStorage.MEDIA_BACKCOVERS -> game.copy(backcoverUri = savedUri)
            GameHubStorage.MEDIA_3DBOXES -> game.copy(box3dUri = savedUri)
            GameHubStorage.MEDIA_MIXIMAGES -> game.copy(miximageUri = savedUri)
            GameHubStorage.MEDIA_SCREENSHOTS -> game.copy(screenshotUri = savedUri)
            GameHubStorage.MEDIA_TITLESCREENS -> game.copy(titlescreenUri = savedUri)
            GameHubStorage.MEDIA_FANART -> game.copy(fanartUri = savedUri)
            GameHubStorage.MEDIA_MARQUEES -> game.copy(marqueeUri = savedUri)
            GameHubStorage.MEDIA_PHYSICAL -> game.copy(physicalMediaUri = savedUri)
            GameHubStorage.MEDIA_MANUALS -> game.copy(manualUri = savedUri)
            else -> game
        }
        com.pocketlauncher.ui.games.GameArtCache.clear()
        persistGameMetadataEdit(appContext, updated)
        updated
    }

    fun toggleFavorite(context: Context, gameId: String) {
        var toggled: GameEntry? = null
        _state.update { st ->
            st.copy(games = st.games.map {
                if (it.id == gameId) it.copy(isFavorite = !it.isFavorite).also { e -> toggled = e } else it
            })
        }
        if (_selectedGame.value?.id == gameId && toggled != null) {
            _selectedGame.value = toggled
        }
        scheduleSaveCache(context)
    }

    fun recordPlayed(context: Context, gameId: String, launchedPackage: String? = null) {
        val now = System.currentTimeMillis()
        activePlaySession = gameId to now
        PlaytimeSessionTracker.startSession(context, gameId, launchedPackage, now)
        var recorded: GameEntry? = null
        _state.update { st ->
            st.copy(games = st.games.map {
                if (it.id == gameId) it.copy(lastPlayedMs = now, playCount = it.playCount + 1).also { e -> recorded = e } else it
            })
        }
        if (_selectedGame.value?.id == gameId && recorded != null) {
            _selectedGame.value = recorded
        }
        scheduleSaveCache(context)
    }

    fun onLauncherResumed(context: Context) {
        _isGameRunningOnTop.value = false
        _isBottomScreenAutoDimmed.value = false
        _activeSessionGame.value = null
        _activeSessionStartMs.value = 0L
        val tracked = PlaytimeSessionTracker.finishSession(
            context = context,
            minSessionSeconds = MIN_SESSION_SECONDS,
            maxSessionSeconds = MAX_SESSION_SECONDS
        )
        val (gameId, clampedSec) = if (tracked != null) {
            activePlaySession = null
            tracked
        } else {
            val session = activePlaySession ?: return
            val elapsedSec = ((System.currentTimeMillis() - session.second) / 1000L)
            if (elapsedSec < MIN_SESSION_SECONDS) return
            activePlaySession = null
            PlaytimeSessionTracker.clear()
            session.first to elapsedSec.coerceAtMost(MAX_SESSION_SECONDS)
        }
        var updatedEntry: GameEntry? = null
        _state.update { st ->
            st.copy(games = st.games.map {
                if (it.id == gameId) it.copy(playTimeSeconds = it.playTimeSeconds + clampedSec).also { e -> updatedEntry = e } else it
            })
        }
        if (_selectedGame.value?.id == gameId && updatedEntry != null) {
            _selectedGame.value = updatedEntry
        }
        val sysId = updatedEntry?.systemId ?: _state.value.games.firstOrNull { it.id == gameId }?.systemId ?: "unknown"
        ActivityLogRepository.recordSession(context, gameId, sysId, clampedSec)
        scheduleSaveCache(context)
    }

    fun setCustomEmulator(
        context: Context,
        gameId: String,
        packageName: String?,
        coreFileName: String? = null
    ) {
        val cleanCore = if (packageName?.startsWith("com.retroarch") == true) coreFileName?.takeIf { it.isNotBlank() } else null
        val updated = _state.value.games.map {
            if (it.id == gameId) it.copy(customEmulatorPackage = packageName, customRetroArchCore = cleanCore) else it
        }
        _state.value = _state.value.copy(games = updated)
        if (_selectedGame.value?.id == gameId) {
            _selectedGame.value = updated.firstOrNull { it.id == gameId }
        }
        saveCache(context, updated, _state.value.lastScanMs)
    }

    fun createCollection(context: Context, name: String): GameCollection? {
        val clean = name.trim()
        if (clean.isBlank()) return null
        val col = GameCollection(
            id = "col_${System.currentTimeMillis()}_${clean.hashCode().toString(16)}",
            name = clean,
            gameIds = emptySet()
        )
        val updated = _customCollections.value + col
        _customCollections.value = updated
        saveCollections(context, updated)
        return col
    }

    fun renameCollection(context: Context, collectionId: String, newName: String) {
        val clean = newName.trim()
        if (clean.isBlank()) return
        val updated = _customCollections.value.map {
            if (it.id == collectionId) it.copy(name = clean) else it
        }
        _customCollections.value = updated
        saveCollections(context, updated)
    }

    fun deleteCollection(context: Context, collectionId: String) {
        val updated = _customCollections.value.filterNot { it.id == collectionId }
        _customCollections.value = updated
        saveCollections(context, updated)
    }

    fun upsertSmartCollection(context: Context, collection: SmartGameCollection): SmartGameCollection {
        val cleanName = collection.name.trim()
        val normalized = collection.copy(
            id = collection.id.ifBlank { "smart_${System.currentTimeMillis()}_${cleanName.hashCode().toString(16)}" },
            name = cleanName
        )
        val current = _smartCollections.value
        val updated = if (current.any { it.id == normalized.id }) {
            current.map { if (it.id == normalized.id) normalized else it }
        } else {
            current + normalized
        }
        _smartCollections.value = updated
        saveSmartCollections(context, updated)
        return normalized
    }

    fun deleteSmartCollection(context: Context, smartCollectionId: String) {
        val updated = _smartCollections.value.filterNot { it.id == smartCollectionId }
        _smartCollections.value = updated
        saveSmartCollections(context, updated)
    }

    private fun loadSmartCollections(context: Context) {
        val file = File(context.noBackupFilesDir, SMART_COLLECTIONS_FILE_NAME)
        if (!file.isFile) return
        runCatching { _smartCollections.value = SmartCollectionEvaluator.parseList(file.readText()) }
    }

    private fun saveSmartCollections(context: Context, list: List<SmartGameCollection>) {
        runCatching {
            writeAtomicText(
                File(context.noBackupFilesDir, SMART_COLLECTIONS_FILE_NAME),
                SmartCollectionEvaluator.serializeList(list)
            )
        }
    }

    fun toggleGameInCollection(context: Context, collectionId: String, gameId: String) {
        val updated = _customCollections.value.map { col ->
            if (col.id == collectionId) {
                val nextIds = if (gameId in col.gameIds) col.gameIds - gameId else col.gameIds + gameId
                col.copy(gameIds = nextIds)
            } else col
        }
        _customCollections.value = updated
        saveCollections(context, updated)
    }

    fun hideGame(context: Context, gameId: String) {
        val updated = _hiddenGameIds.value + gameId
        _hiddenGameIds.value = updated
        saveHiddenGames(context, updated)
    }

    fun unhideGame(context: Context, gameId: String) {
        val updated = _hiddenGameIds.value - gameId
        _hiddenGameIds.value = updated
        saveHiddenGames(context, updated)
    }

    fun unhideAllGames(context: Context) {
        _hiddenGameIds.value = emptySet()
        saveHiddenGames(context, emptySet())
    }

    fun clearLocalCaches(context: Context) {
        runCatching { File(context.noBackupFilesDir, CACHE_FILE_NAME).delete() }
        _state.value = GameLibraryState()
        cacheLoaded = false
    }

    internal fun serializeCollectionsJson(collections: List<GameCollection>): String {
        val arr = JSONArray()
        collections.forEach { col ->
            val ids = JSONArray()
            col.gameIds.forEach { ids.put(it) }
            arr.put(JSONObject().apply {
                put("id", col.id)
                put("name", col.name)
                put("gameIds", ids)
            })
        }
        return arr.toString()
    }

    internal fun parseCollectionsJson(raw: String): List<GameCollection> {
        val list = mutableListOf<GameCollection>()
        runCatching {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val id = obj.optString("id").takeIf { it.isNotBlank() } ?: continue
                val name = obj.optString("name").takeIf { it.isNotBlank() } ?: continue
                val idsArr = obj.optJSONArray("gameIds") ?: JSONArray()
                val ids = buildSet {
                    for (j in 0 until idsArr.length()) {
                        idsArr.optString(j)?.takeIf { it.isNotBlank() }?.let { add(it) }
                    }
                }
                list.add(GameCollection(id = id, name = name, gameIds = ids))
            }
        }
        return list
    }

    private fun loadCollections(context: Context) {
        val file = File(context.noBackupFilesDir, COLLECTIONS_FILE_NAME)
        if (!file.isFile) return
        runCatching { _customCollections.value = parseCollectionsJson(file.readText()) }
    }

    private fun saveCollections(context: Context, collections: List<GameCollection>) {
        runCatching {
            File(context.noBackupFilesDir, COLLECTIONS_FILE_NAME).writeText(serializeCollectionsJson(collections))
        }
    }

    private fun loadHiddenGames(context: Context) {
        val file = File(context.noBackupFilesDir, HIDDEN_FILE_NAME)
        if (!file.isFile) return
        runCatching {
            val arr = JSONArray(file.readText())
            _hiddenGameIds.value = buildSet {
                for (i in 0 until arr.length()) {
                    arr.optString(i)?.takeIf { it.isNotBlank() }?.let { add(it) }
                }
            }
        }
    }

    private fun saveHiddenGames(context: Context, hidden: Set<String>) {
        runCatching {
            val arr = JSONArray()
            hidden.forEach { arr.put(it) }
            File(context.noBackupFilesDir, HIDDEN_FILE_NAME).writeText(arr.toString())
        }
    }

    /**
     * Exports PocketHub user state (collections, hidden games, play stats, favorites, beaten flags,
     * and manual metadata) so BackupManager preserves the full library setup across installs/devices.
     */
    fun exportBackupPayload(context: Context): JSONObject {
        val appContext = context.applicationContext
        if (_customCollections.value.isEmpty()) loadCollections(appContext)
        if (_smartCollections.value.isEmpty()) loadSmartCollections(appContext)
        if (_hiddenGameIds.value.isEmpty()) loadHiddenGames(appContext)
        ActivityLogRepository.loadIfNeeded(appContext)
        val root = JSONObject()
        root.put("collections", JSONArray(serializeCollectionsJson(_customCollections.value)))
        root.put("smartCollections", JSONArray(SmartCollectionEvaluator.serializeList(_smartCollections.value)))
        root.put("activityLog", ActivityLogRepository.exportBackupJson(appContext))
        root.put("hiddenGameIds", JSONArray(_hiddenGameIds.value.toList()))
        val statsArr = JSONArray()
        _state.value.games.forEach { g ->
            val hasUserState = g.isFavorite || g.playTimeSeconds > 0L || g.playCount > 0 ||
                g.lastPlayedMs > 0L || g.manualBeaten != null || !g.customEmulatorPackage.isNullOrBlank() ||
                !g.customRetroArchCore.isNullOrBlank() ||
                g.useFileNameAsTitle != null || !g.scrapedTitle.isNullOrBlank()
            if (!hasUserState) return@forEach
            statsArr.put(JSONObject().apply {
                put("systemId", g.systemId)
                put("fileName", g.fileName)
                put("isFavorite", g.isFavorite)
                put("playTimeSeconds", g.playTimeSeconds)
                put("playCount", g.playCount)
                put("lastPlayedMs", g.lastPlayedMs)
                g.manualBeaten?.let { put("manualBeaten", it) }
                g.customEmulatorPackage?.let { put("customEmulatorPackage", it) }
                g.customRetroArchCore?.let { put("customRetroArchCore", it) }
                g.useFileNameAsTitle?.let { put("useFileNameAsTitle", it) }
                g.scrapedTitle?.let { put("scrapedTitle", it) }
                g.description?.let { put("description", it) }
                g.developer?.let { put("developer", it) }
                g.publisher?.let { put("publisher", it) }
                g.genre?.let { put("genre", it) }
                g.releaseYear?.let { put("releaseYear", it) }
                g.players?.let { put("players", it) }
                g.rating?.let { put("rating", it.toDouble()) }
            })
        }
        root.put("gameUserState", statsArr)
        return root
    }

    fun importBackupPayload(context: Context, payload: JSONObject?) {
        if (payload == null) return
        val appContext = context.applicationContext
        payload.optJSONArray("collections")?.let { colsArr ->
            val parsed = parseCollectionsJson(colsArr.toString())
            _customCollections.value = parsed
            saveCollections(appContext, parsed)
        }
        payload.optJSONArray("smartCollections")?.let { smartArr ->
            val parsed = SmartCollectionEvaluator.parseList(smartArr.toString())
            _smartCollections.value = parsed
            saveSmartCollections(appContext, parsed)
        }
        payload.optJSONObject("activityLog")?.let { logObj ->
            ActivityLogRepository.importBackupJson(appContext, logObj)
        }
        payload.optJSONArray("hiddenGameIds")?.let { hidArr ->
            val hidden = buildSet {
                for (i in 0 until hidArr.length()) {
                    hidArr.optString(i)?.takeIf { it.isNotBlank() }?.let(::add)
                }
            }
            _hiddenGameIds.value = hidden
            saveHiddenGames(appContext, hidden)
        }
        payload.optJSONArray("gameUserState")?.let { statsArr ->
            val byKey = mutableMapOf<String, JSONObject>()
            val metaBySystem = mutableMapOf<String, MutableMap<String, LocalGameMetadata>>()
            for (i in 0 until statsArr.length()) {
                val obj = statsArr.optJSONObject(i) ?: continue
                val sysId = obj.optString("systemId").takeIf { it.isNotBlank() } ?: continue
                val fileName = obj.optString("fileName").takeIf { it.isNotBlank() } ?: continue
                byKey["$sysId::${fileName.lowercase(Locale.ROOT)}"] = obj
                val baseKey = GameLibraryUtils.mediaBaseName(sysId, fileName).lowercase(Locale.ROOT)
                val meta = LocalGameMetadata(
                    baseKey = baseKey,
                    name = obj.optString("scrapedTitle").takeIf { it.isNotBlank() },
                    description = obj.optString("description").takeIf { it.isNotBlank() },
                    developer = obj.optString("developer").takeIf { it.isNotBlank() },
                    publisher = obj.optString("publisher").takeIf { it.isNotBlank() },
                    genre = obj.optString("genre").takeIf { it.isNotBlank() },
                    releaseYear = obj.optString("releaseYear").takeIf { it.isNotBlank() },
                    players = obj.optString("players").takeIf { it.isNotBlank() },
                    rating = if (obj.has("rating")) obj.optDouble("rating").toFloat() else null,
                    isFavorite = obj.optBoolean("isFavorite", false),
                    playCount = obj.optInt("playCount", 0),
                    lastPlayedMs = obj.optLong("lastPlayedMs", 0L),
                    useFileNameAsTitle = if (obj.has("useFileNameAsTitle") && !obj.isNull("useFileNameAsTitle")) obj.optBoolean("useFileNameAsTitle") else null,
                    manualBeaten = if (obj.has("manualBeaten")) obj.optBoolean("manualBeaten") else null
                )
                metaBySystem.getOrPut(sysId) { mutableMapOf() }[baseKey] = meta
            }
            if (byKey.isNotEmpty() && _state.value.games.isNotEmpty()) {
                val preferMetadata = LauncherSettings.prefs.value.gameHubPreferMetadataTitles
                val updatedGames = _state.value.games.map { g ->
                    val obj = byKey["${g.systemId}::${g.fileName.lowercase(Locale.ROOT)}"] ?: return@map g
                    val restoredUseFile = if (obj.has("useFileNameAsTitle") && !obj.isNull("useFileNameAsTitle")) {
                        obj.optBoolean("useFileNameAsTitle")
                    } else g.useFileNameAsTitle
                    val restoredScraped = obj.optString("scrapedTitle").takeIf { it.isNotBlank() } ?: g.scrapedTitle
                    val restoredClean = GameLibraryUtils.resolveEffectiveTitle(
                        systemId = g.systemId,
                        rawTitle = g.title,
                        fileName = g.fileName,
                        scrapedTitle = restoredScraped,
                        useFileNameOverride = restoredUseFile,
                        preferMetadataByDefault = preferMetadata
                    )
                    g.copy(
                        cleanTitle = restoredClean,
                        isFavorite = obj.optBoolean("isFavorite", g.isFavorite),
                        playTimeSeconds = maxOf(g.playTimeSeconds, obj.optLong("playTimeSeconds", 0L)),
                        playCount = maxOf(g.playCount, obj.optInt("playCount", 0)),
                        lastPlayedMs = maxOf(g.lastPlayedMs, obj.optLong("lastPlayedMs", 0L)),
                        manualBeaten = if (obj.has("manualBeaten")) obj.optBoolean("manualBeaten") else g.manualBeaten,
                        customEmulatorPackage = obj.optString("customEmulatorPackage").takeIf { it.isNotBlank() } ?: g.customEmulatorPackage,
                        customRetroArchCore = obj.optString("customRetroArchCore").takeIf { it.isNotBlank() } ?: g.customRetroArchCore,
                        useFileNameAsTitle = restoredUseFile,
                        scrapedTitle = restoredScraped,
                        description = obj.optString("description").takeIf { it.isNotBlank() } ?: g.description,
                        developer = obj.optString("developer").takeIf { it.isNotBlank() } ?: g.developer,
                        publisher = obj.optString("publisher").takeIf { it.isNotBlank() } ?: g.publisher,
                        genre = obj.optString("genre").takeIf { it.isNotBlank() } ?: g.genre,
                        releaseYear = obj.optString("releaseYear").takeIf { it.isNotBlank() } ?: g.releaseYear,
                        players = obj.optString("players").takeIf { it.isNotBlank() } ?: g.players,
                        rating = if (obj.has("rating")) obj.optDouble("rating").toFloat() else g.rating
                    )
                }
                _state.value = _state.value.copy(games = updatedGames)
                saveCache(appContext, updatedGames, _state.value.lastScanMs)
            }
            if (metaBySystem.isNotEmpty()) {
                val customDataUri = LauncherSettings.prefs.value.gameHubDataTreeUri
                ioScope.launch {
                    metaBySystem.forEach { (sysId, restoredMeta) ->
                        runCatching {
                            val existing = GameHubStorage.readSystemMetadata(appContext, customDataUri, sysId).toMutableMap()
                            restoredMeta.forEach { (k, v) -> existing.putIfAbsent(k, v) }
                            GameHubStorage.writeSystemMetadata(appContext, customDataUri, sysId, existing)
                        }
                    }
                }
            }
        }
    }

    private data class SafDoc(
        val docId: String,
        val name: String,
        val isDirectory: Boolean,
        val uri: Uri
    )

    private fun queryChildren(context: Context, treeUri: Uri, parentDocId: String): List<SafDoc> {
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentDocId)
        val projection = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_MIME_TYPE
        )
        val result = mutableListOf<SafDoc>()
        runCatching {
            context.contentResolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
                val idIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
                val nameIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                val mimeIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_MIME_TYPE)
                if (idIdx < 0 || nameIdx < 0) return@use
                while (cursor.moveToNext()) {
                    val docId = cursor.getString(idIdx) ?: continue
                    val name = cursor.getString(nameIdx) ?: continue
                    val mime = if (mimeIdx >= 0) cursor.getString(mimeIdx) ?: "" else ""
                    val docUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
                    result.add(
                        SafDoc(
                            docId = docId,
                            name = name,
                            isDirectory = mime == DocumentsContract.Document.MIME_TYPE_DIR,
                            uri = docUri
                        )
                    )
                }
            }
        }
        return result
    }

    private fun scanRomsTree(
        context: Context,
        romsTreeUri: Uri,
        mediaTreeUri: Uri?,
        customDataTreeUri: String?,
        customMappings: Map<String, String>
    ): List<GameEntry> {
        val rootDocId = DocumentsContract.getTreeDocumentId(romsTreeUri)
        val topDirs = queryChildren(context, romsTreeUri, rootDocId).filter { it.isDirectory }
        val matchedDirs = topDirs.mapNotNull { dir ->
            if (GameLibraryUtils.isHiddenOrBiosPath(dir.name)) null
            else GameLibraryUtils.resolveSystemForFolder(dir.name, customMappings)?.let { dir to it }
        }
        _state.value = _state.value.copy(totalSystemFolders = matchedDirs.size)

        // Query ES-DE top-level media & gamelists directories ONCE to avoid repeated SAF round-trips
        val esDeMediaSystemDirs = if (mediaTreeUri != null) {
            val esDeMediaRootDocId = resolveEsDeMediaRootDocId(context, mediaTreeUri)
            queryChildren(context, mediaTreeUri, esDeMediaRootDocId).filter { it.isDirectory }
        } else emptyList()
        val esDeGamelistSystemDirs = if (mediaTreeUri != null) {
            resolveEsDeGamelistsRootDocId(context, mediaTreeUri)?.let { root ->
                queryChildren(context, mediaTreeUri, root).filter { it.isDirectory }
            } ?: emptyList()
        } else emptyList()

        val mediaCache = mutableMapOf<String, SystemMediaIndex>()
        val metadataCache = mutableMapOf<String, Map<String, LocalGameMetadata>>()
        val completedSystems = mutableListOf<Pair<String, Int>>()

        val collected = mutableListOf<GameEntry>()
        for ((dir, system) in matchedDirs) {
            _state.value = _state.value.copy(scanCurrentSystem = system.displayName)
            val beforeCount = collected.size
            val cacheKey = "${system.id}|${dir.name.lowercase(Locale.ROOT)}"

            val mediaIndex = mediaCache.getOrPut(cacheKey) {
                val esDeMedia = if (mediaTreeUri != null && esDeMediaSystemDirs.isNotEmpty()) {
                    buildEsDeSystemMediaIndex(context, mediaTreeUri, esDeMediaSystemDirs, system, dir.name)
                } else SystemMediaIndex()
                val localMedia = GameHubStorage.scanLocalSystemMedia(context, customDataTreeUri, system.id)
                esDeMedia.mergeWith(localMedia)
            }

            val metadataMap = metadataCache.getOrPut(cacheKey) {
                val fromRomDirXml = readGamelistXmlInDir(context, romsTreeUri, dir.docId)
                val fromEsDeXml = if (mediaTreeUri != null && esDeGamelistSystemDirs.isNotEmpty()) {
                    readEsDeGamelistXml(context, mediaTreeUri, esDeGamelistSystemDirs, system, dir.name)
                } else emptyMap()
                val fromLocalJson = GameHubStorage.readSystemMetadata(context, customDataTreeUri, system.id)
                fromRomDirXml + fromEsDeXml + fromLocalJson
            }

            val systemCollected = mutableListOf<GameEntry>()
            collectRomsInDir(
                context = context,
                romsTreeUri = romsTreeUri,
                dirDocId = dir.docId,
                system = system,
                mediaIndex = mediaIndex,
                metadataMap = metadataMap,
                out = systemCollected
            )
            val groupedForSystem = GameLibraryUtils.groupMultiDiscEntries(systemCollected)
            collected.addAll(groupedForSystem)

            val addedForSystem = collected.size - beforeCount
            completedSystems.add(system.displayName to addedForSystem)
            _state.value = _state.value.copy(
                scannedSystems = completedSystems.toList(),
                scannedGamesCount = collected.size
            )
        }
        return collected
    }

    private fun readSmallSafText(context: Context, uri: Uri, maxBytes: Int = 64 * 1024): String? = runCatching {
        context.contentResolver.openInputStream(uri)?.use { stream ->
            val buf = ByteArray(maxBytes)
            val n = stream.read(buf)
            if (n > 0) String(buf, 0, n, Charsets.UTF_8) else ""
        }
    }.getOrNull()

    private fun resolveM3uDiscs(
        context: Context,
        romsTreeUri: Uri,
        parentDirDocId: String,
        parentChildren: List<SafDoc>,
        m3uText: String,
        childrenCache: MutableMap<String, List<SafDoc>>
    ): List<GameDisc> {
        val relPaths = GameLibraryUtils.parseM3uReferencedPaths(m3uText)
        if (relPaths.isEmpty()) return emptyList()
        childrenCache.putIfAbsent(parentDirDocId, parentChildren)
        val resolved = mutableListOf<GameDisc>()
        relPaths.forEachIndexed { idx, relPath ->
            val segments = relPath.split('/').filter { it.isNotBlank() && it != "." }
            if (segments.isEmpty()) return@forEachIndexed
            var curDocId = parentDirDocId
            var curChildren = childrenCache.getOrPut(curDocId) { queryChildren(context, romsTreeUri, curDocId) }
            var targetDoc: SafDoc? = null
            for (i in segments.indices) {
                val seg = segments[i]
                if (i == segments.lastIndex) {
                    targetDoc = curChildren.firstOrNull { !it.isDirectory && it.name.equals(seg, ignoreCase = true) }
                } else {
                    val subDir = curChildren.firstOrNull { it.isDirectory && it.name.equals(seg, ignoreCase = true) }
                        ?: break
                    curDocId = subDir.docId
                    curChildren = childrenCache.getOrPut(curDocId) { queryChildren(context, romsTreeUri, curDocId) }
                }
            }
            if (targetDoc != null) {
                val info = GameLibraryUtils.extractDiscInfo(targetDoc.name)
                resolved += GameDisc(
                    label = info?.discLabel ?: "Disc ${idx + 1}",
                    romUri = targetDoc.uri.toString(),
                    fileName = targetDoc.name
                )
            }
        }
        return if (resolved.size > 1) resolved else emptyList()
    }

    private fun collectRomsInDir(
        context: Context,
        romsTreeUri: Uri,
        dirDocId: String,
        system: GameSystem,
        mediaIndex: SystemMediaIndex,
        metadataMap: Map<String, LocalGameMetadata>,
        out: MutableList<GameEntry>,
        inheritedM3uRefs: Set<String> = emptySet(),
        parentSubdirName: String? = null
    ) {
        val children = queryChildren(context, romsTreeUri, dirDocId)
        val files = children.filter { !it.isDirectory && !GameLibraryUtils.isHiddenOrBiosPath(it.name) }
        val m3uRefs = inheritedM3uRefs.toMutableSet()
        val m3uDiscMap = mutableMapOf<String, List<GameDisc>>()
        val m3uChildrenCache = mutableMapOf<String, List<SafDoc>>()
        val cueRefs = mutableSetOf<String>()
        for (file in files) {
            when (GameLibraryUtils.fileExtension(file.name)) {
                "m3u" -> readSmallSafText(context, file.uri)?.let { text ->
                    m3uRefs += GameLibraryUtils.parseM3uReferencedFileNames(text)
                    val resolved = resolveM3uDiscs(context, romsTreeUri, dirDocId, children, text, m3uChildrenCache)
                    if (resolved.size > 1) {
                        m3uDiscMap[file.name] = resolved
                    }
                }
                "cue" -> readSmallSafText(context, file.uri)?.let { cueRefs += GameLibraryUtils.parseCueReferencedFileNames(it) }
            }
        }
        val keptNames = GameLibraryUtils.filterDirectoryRomFileNames(
            fileNames = files.map { it.name },
            validExtensions = system.validExtensions,
            m3uReferencedNames = m3uRefs,
            cueReferencedNames = cueRefs
        ).toSet()
        val romFiles = files.filter { it.name in keptNames }

        for (rom in romFiles) {
            val base = GameLibraryUtils.romBaseName(rom.name)
            val mediaKeys = GameLibraryUtils.mediaKeyCandidatesForRom(rom.name, parentSubdirName)
            val meta = mediaKeys.firstNotNullOfOrNull { metadataMap[it] }
            val useFileTitle = meta?.useFileNameAsTitle
            val scrapedName = meta?.name?.takeIf { it.isNotBlank() }
            val clean = GameLibraryUtils.resolveEffectiveTitle(
                systemId = system.id,
                rawTitle = base,
                fileName = rom.name,
                scrapedTitle = scrapedName,
                useFileNameOverride = useFileTitle,
                preferMetadataByDefault = LauncherSettings.prefs.value.gameHubPreferMetadataTitles
            )
            out.add(
                GameEntry(
                    id = "rom:${system.id}:${rom.docId}",
                    title = base,
                    cleanTitle = clean,
                    systemId = system.id,
                    romUri = rom.uri.toString(),
                    fileName = rom.name,
                    coverUri = GameLibraryUtils.resolveMediaUri(mediaIndex.covers, mediaKeys),
                    backcoverUri = GameLibraryUtils.resolveMediaUri(mediaIndex.backcovers, mediaKeys),
                    screenshotUri = GameLibraryUtils.resolveMediaUri(mediaIndex.screenshots, mediaKeys),
                    marqueeUri = GameLibraryUtils.resolveMediaUri(mediaIndex.marquees, mediaKeys),
                    fanartUri = GameLibraryUtils.resolveMediaUri(mediaIndex.fanart, mediaKeys),
                    titlescreenUri = GameLibraryUtils.resolveMediaUri(mediaIndex.titlescreens, mediaKeys),
                    physicalMediaUri = GameLibraryUtils.resolveMediaUri(mediaIndex.physicalMedia, mediaKeys),
                    box3dUri = GameLibraryUtils.resolveMediaUri(mediaIndex.boxes3d, mediaKeys),
                    miximageUri = GameLibraryUtils.resolveMediaUri(mediaIndex.miximages, mediaKeys),
                    videoUri = GameLibraryUtils.resolveMediaUri(mediaIndex.videos, mediaKeys),
                    manualUri = GameLibraryUtils.resolveMediaUri(mediaIndex.manuals, mediaKeys),
                    description = meta?.description,
                    developer = meta?.developer,
                    publisher = meta?.publisher,
                    genre = meta?.genre,
                    releaseYear = meta?.releaseYear,
                    players = meta?.players,
                    rating = meta?.rating,
                    isFavorite = meta?.isFavorite ?: false,
                    playCount = meta?.playCount ?: 0,
                    lastPlayedMs = meta?.lastPlayedMs ?: 0L,
                    scrapedTitle = scrapedName,
                    useFileNameAsTitle = useFileTitle,
                    manualBeaten = meta?.manualBeaten,
                    discs = m3uDiscMap[rom.name] ?: emptyList()
                )
            )
        }

        for (subDir in children.filter { it.isDirectory && !GameLibraryUtils.isHiddenOrBiosPath(it.name) }) {
            collectRomsInDir(context, romsTreeUri, subDir.docId, system, mediaIndex, metadataMap, out, m3uRefs, subDir.name)
        }
    }

    private fun readGamelistXmlInDir(
        context: Context,
        treeUri: Uri,
        dirDocId: String
    ): Map<String, LocalGameMetadata> {
        val xmlDoc = queryChildren(context, treeUri, dirDocId)
            .firstOrNull { !it.isDirectory && it.name.equals("gamelist.xml", ignoreCase = true) }
            ?: return emptyMap()
        return runCatching {
            context.contentResolver.openInputStream(xmlDoc.uri)?.use { stream ->
                GamelistXmlParser.parse(stream)
            } ?: emptyMap()
        }.getOrDefault(emptyMap())
    }

    private fun resolveEsDeGamelistsRootDocId(context: Context, mediaTreeUri: Uri): String? {
        val rootDocId = DocumentsContract.getTreeDocumentId(mediaTreeUri)
        val children = queryChildren(context, mediaTreeUri, rootDocId).filter { it.isDirectory }
        children.firstOrNull { it.name.equals("gamelists", ignoreCase = true) }?.let { return it.docId }
        val nestedEsDe = children.firstOrNull {
            it.name.equals("ES-DE", ignoreCase = true) || it.name.equals("es_de", ignoreCase = true)
        }
        if (nestedEsDe != null) {
            queryChildren(context, mediaTreeUri, nestedEsDe.docId)
                .firstOrNull { it.isDirectory && it.name.equals("gamelists", ignoreCase = true) }
                ?.let { return it.docId }
        }
        return null
    }

    private fun readEsDeGamelistXml(
        context: Context,
        mediaTreeUri: Uri,
        sysDirs: List<SafDoc>,
        system: GameSystem,
        romFolderName: String
    ): Map<String, LocalGameMetadata> {
        val orderedNames = GameLibraryUtils.matchingEsDeSystemDirsOrdered(
            availableDirNames = sysDirs.map { it.name },
            system = system,
            romFolderName = romFolderName
        )
        if (orderedNames.isEmpty()) return emptyMap()
        val byName = sysDirs.associateBy { it.name }
        val merged = LinkedHashMap<String, LocalGameMetadata>()
        for (name in orderedNames) {
            val dir = byName[name] ?: continue
            merged.putAll(readGamelistXmlInDir(context, mediaTreeUri, dir.docId))
        }
        return merged
    }

    private fun resolveEsDeMediaRootDocId(context: Context, mediaTreeUri: Uri): String {
        val rootDocId = DocumentsContract.getTreeDocumentId(mediaTreeUri)
        val children = queryChildren(context, mediaTreeUri, rootDocId).filter { it.isDirectory }
        children.firstOrNull { it.name.equals("downloaded_media", ignoreCase = true) }?.let { return it.docId }
        children.firstOrNull { it.name.equals("media", ignoreCase = true) }?.let { return it.docId }
        val nestedEsDe = children.firstOrNull {
            it.name.equals("ES-DE", ignoreCase = true) || it.name.equals("es_de", ignoreCase = true)
        }
        if (nestedEsDe != null) {
            val nestedChildren = queryChildren(context, mediaTreeUri, nestedEsDe.docId).filter { it.isDirectory }
            nestedChildren.firstOrNull { it.name.equals("downloaded_media", ignoreCase = true) }?.let { return it.docId }
            nestedChildren.firstOrNull { it.name.equals("media", ignoreCase = true) }?.let { return it.docId }
        }
        return rootDocId
    }

    private fun collectSafMediaRecursive(
        context: Context,
        treeUri: Uri,
        dirDocId: String,
        extensions: Set<String>,
        out: MutableMap<String, String>,
        depth: Int = 0
    ) {
        if (depth > 4) return
        val children = queryChildren(context, treeUri, dirDocId)
        for (child in children) {
            if (child.isDirectory) {
                if (!child.name.startsWith(".")) {
                    collectSafMediaRecursive(context, treeUri, child.docId, extensions, out, depth + 1)
                }
            } else if (GameLibraryUtils.fileExtension(child.name) in extensions) {
                val uriStr = child.uri.toString()
                val keys = GameLibraryUtils.mediaKeysForMediaFile(child.name)
                if (keys.isNotEmpty()) {
                    // Exact filename stem always wins; derived fallback keys fill only if absent
                    out[keys.first()] = uriStr
                    for (i in 1 until keys.size) {
                        out.putIfAbsent(keys[i], uriStr)
                    }
                }
            }
        }
    }

    private fun buildEsDeSystemMediaIndex(
        context: Context,
        mediaTreeUri: Uri,
        systemDirs: List<SafDoc>,
        system: GameSystem,
        romFolderName: String
    ): SystemMediaIndex {
        val orderedNames = GameLibraryUtils.matchingEsDeSystemDirsOrdered(
            availableDirNames = systemDirs.map { it.name },
            system = system,
            romFolderName = romFolderName
        )
        if (orderedNames.isEmpty()) return SystemMediaIndex()
        val byName = systemDirs.associateBy { it.name }

        var combined = SystemMediaIndex()
        for (dirName in orderedNames) {
            val matchedSystemDir = byName[dirName] ?: continue
            val mediaTypeDirs = queryChildren(context, mediaTreeUri, matchedSystemDir.docId).filter { it.isDirectory }
            if (mediaTypeDirs.isEmpty()) continue

            fun readTypes(folderNames: List<String>, extensions: Set<String> = IMAGE_EXTENSIONS): Map<String, String> {
                val map = LinkedHashMap<String, String>()
                // Scan fallback names first so canonical ES-DE folder name takes precedence on collisions
                for (folderName in folderNames.asReversed()) {
                    val dir = mediaTypeDirs.firstOrNull { it.name.equals(folderName, ignoreCase = true) } ?: continue
                    collectSafMediaRecursive(context, mediaTreeUri, dir.docId, extensions, map)
                }
                return map
            }

            val indexForDir = SystemMediaIndex(
                covers = readTypes(listOf("covers", "boxart", "box2dfront", "boxfront", "images")),
                backcovers = readTypes(listOf("backcovers", "boxback", "box2dback")),
                screenshots = readTypes(listOf("screenshots", "snaps", "snap")),
                marquees = readTypes(listOf("marquees", "wheel", "wheels", "logos", "clearlogos")),
                fanart = readTypes(listOf("fanart", "backdrops", "backgrounds")),
                titlescreens = readTypes(listOf("titlescreens", "titles")),
                physicalMedia = readTypes(listOf("physicalmedia", "cartridges", "discs")),
                boxes3d = readTypes(listOf("3dboxes", "box3d")),
                miximages = readTypes(listOf("miximages", "mix")),
                videos = readTypes(listOf("videos", "video"), VIDEO_EXTENSIONS),
                manuals = readTypes(listOf("manuals", "manual"), setOf("pdf"))
            )
            combined = combined.mergeWith(indexForDir)
        }
        return combined
    }

    fun refreshAndroidGamesFromAppCategories(context: Context) {
        val appContext = context.applicationContext
        ioScope.launch {
            val current = _state.value.games
            if (current.isEmpty() && _state.value.lastScanMs == 0L) return@launch
            val existingById = current.associateBy { it.id }
            val nonAndroid = current.filter { it.systemId != GameSystem.ANDROID.id }
            val refreshedAndroid = scanAndroidGames(appContext).map { fresh ->
                val prev = existingById[fresh.id] ?: return@map fresh
                fresh.copy(
                    isFavorite = prev.isFavorite || fresh.isFavorite,
                    lastPlayedMs = maxOf(prev.lastPlayedMs, fresh.lastPlayedMs),
                    playTimeSeconds = maxOf(prev.playTimeSeconds, fresh.playTimeSeconds),
                    playCount = maxOf(prev.playCount, fresh.playCount),
                    manualBeaten = fresh.manualBeaten ?: prev.manualBeaten
                )
            }
            val merged = nonAndroid + refreshedAndroid
            _state.update { it.copy(games = merged) }
            saveCache(appContext, merged, _state.value.lastScanMs)
        }
    }

    private fun scanAndroidGames(context: Context): List<GameEntry> {
        val pm = context.packageManager
        val apps = AppRepository.apps.value
        val customCategories = LauncherSettings.prefs.value.customCategories
        val customDataUri = LauncherSettings.prefs.value.gameHubDataTreeUri
        val mediaTreeUriStr = LauncherSettings.prefs.value.gameHubMediaTreeUri
        val esDeMedia = if (!mediaTreeUriStr.isNullOrBlank()) {
            runCatching {
                val mediaUri = Uri.parse(mediaTreeUriStr)
                val mediaRootId = resolveEsDeMediaRootDocId(context, mediaUri)
                val systemDirs = queryChildren(context, mediaUri, mediaRootId).filter { it.isDirectory }
                buildEsDeSystemMediaIndex(context, mediaUri, systemDirs, GameSystem.ANDROID, GameSystem.ANDROID.esDeFolderName)
            }.getOrDefault(SystemMediaIndex())
        } else SystemMediaIndex()
        val mediaIndex = esDeMedia.mergeWith(
            GameHubStorage.scanLocalSystemMedia(context, customDataUri, GameSystem.ANDROID.id)
        )
        val metadataMap = GameHubStorage.readSystemMetadata(context, customDataUri, GameSystem.ANDROID.id)
        return apps.mapNotNull { app ->
            val explicitCategory = customCategories[app.packageName]
            val isGame = when {
                explicitCategory != null -> explicitCategory == com.pocketlauncher.data.AppCategory.GAMES
                app.category != com.pocketlauncher.data.AppCategory.GAMES -> false
                AppRepository.isKnownEmulator(app.packageName, app.label) -> false
                else -> {
                    val appInfo = runCatching { pm.getApplicationInfo(app.packageName, 0) }.getOrNull()
                    appInfo != null && appInfo.category == ApplicationInfo.CATEGORY_GAME
                }
            }
            if (!isGame) return@mapNotNull null
            val baseKey = app.packageName.lowercase(Locale.ROOT)
            val meta = metadataMap[baseKey]
            val useFileTitle = meta?.useFileNameAsTitle
            val scrapedName = meta?.name?.takeIf { it.isNotBlank() }
            val clean = GameLibraryUtils.resolveEffectiveTitle(
                systemId = GameSystem.ANDROID.id,
                rawTitle = app.label,
                fileName = app.packageName,
                scrapedTitle = scrapedName,
                useFileNameOverride = useFileTitle,
                preferMetadataByDefault = LauncherSettings.prefs.value.gameHubPreferMetadataTitles
            )
            GameEntry(
                id = "android:${app.componentKey}",
                title = app.label,
                cleanTitle = clean,
                systemId = GameSystem.ANDROID.id,
                fileName = app.packageName,
                coverUri = mediaIndex.covers[baseKey],
                backcoverUri = mediaIndex.backcovers[baseKey],
                screenshotUri = mediaIndex.screenshots[baseKey],
                marqueeUri = mediaIndex.marquees[baseKey],
                fanartUri = mediaIndex.fanart[baseKey],
                titlescreenUri = mediaIndex.titlescreens[baseKey],
                physicalMediaUri = mediaIndex.physicalMedia[baseKey],
                box3dUri = mediaIndex.boxes3d[baseKey],
                miximageUri = mediaIndex.miximages[baseKey],
                videoUri = mediaIndex.videos[baseKey],
                manualUri = mediaIndex.manuals[baseKey],
                description = meta?.description,
                developer = meta?.developer,
                publisher = meta?.publisher,
                genre = meta?.genre,
                releaseYear = meta?.releaseYear,
                players = meta?.players,
                rating = meta?.rating,
                isFavorite = meta?.isFavorite ?: false,
                playCount = meta?.playCount ?: 0,
                lastPlayedMs = meta?.lastPlayedMs ?: 0L,
                androidComponentName = app.componentKey,
                scrapedTitle = scrapedName,
                useFileNameAsTitle = useFileTitle,
                manualBeaten = meta?.manualBeaten
            )
        }
    }
}
