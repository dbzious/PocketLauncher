package com.pocketlauncher.ui.games

import androidx.compose.runtime.MutableFloatState
import androidx.compose.runtime.mutableFloatStateOf
import com.pocketlauncher.data.games.GameEntry
import com.pocketlauncher.data.games.PocketHubDualScreenPolicy
import com.pocketlauncher.input.GamepadDispatcher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlin.math.abs

/**
 * Holds pure UI / Compose presentation state for PocketHub (selected game, companion
 * preview media, single-screen hero backdrop & reveal progress, blur/dim fractions,
 * active gamepad dispatchers, and overlay flags), decoupled from [com.pocketlauncher.data.games.GameLibraryRepository]'s
 * persistence and ROM-scanning responsibilities.
 */
object PocketHubUiStateStore {
    data class SingleScreenHeroBackdrop(
        val active: Boolean = false,
        val artUri: String? = null,
        val videoUri: String? = null
    )

    internal val _activeHostScreen = MutableStateFlow<String?>(null)
    val activeHostScreen: StateFlow<String?> = _activeHostScreen.asStateFlow()

    internal val _selectedGame = MutableStateFlow<GameEntry?>(null)
    val selectedGame: StateFlow<GameEntry?> = _selectedGame.asStateFlow()

    internal val _companionBackdropUri = MutableStateFlow<String?>(null)
    val companionBackdropUri: StateFlow<String?> = _companionBackdropUri.asStateFlow()

    internal val _companionVideoUri = MutableStateFlow<String?>(null)
    val companionVideoUri: StateFlow<String?> = _companionVideoUri.asStateFlow()

    internal val _isBottomScreenAutoDimmed = MutableStateFlow(false)
    val isBottomScreenAutoDimmed: StateFlow<Boolean> = _isBottomScreenAutoDimmed.asStateFlow()

    internal val _isGameRunningOnTop = MutableStateFlow(false)
    val isGameRunningOnTop: StateFlow<Boolean> = _isGameRunningOnTop.asStateFlow()

    internal val _activeSessionGame = MutableStateFlow<GameEntry?>(null)
    val activeSessionGame: StateFlow<GameEntry?> = _activeSessionGame.asStateFlow()

    internal val _activeSessionStartMs = MutableStateFlow(0L)
    val activeSessionStartMs: StateFlow<Long> = _activeSessionStartMs.asStateFlow()

    internal val _isSecondaryOnPocketHubPage = MutableStateFlow(false)
    val isSecondaryOnPocketHubPage: StateFlow<Boolean> = _isSecondaryOnPocketHubPage.asStateFlow()

    private val _primarySingleScreenHero = MutableStateFlow(SingleScreenHeroBackdrop())
    private val _secondarySingleScreenHero = MutableStateFlow(SingleScreenHeroBackdrop())
    private val primarySingleScreenHeroBottomPx = mutableFloatStateOf(0f)
    private val secondarySingleScreenHeroBottomPx = mutableFloatStateOf(0f)
    private val primarySingleScreenHeroRevealFrac = mutableFloatStateOf(0f)
    private val secondarySingleScreenHeroRevealFrac = mutableFloatStateOf(0f)

    private val primaryLiveBackdropAlpha = mutableFloatStateOf(0f)
    private val secondaryLiveBackdropAlpha = mutableFloatStateOf(0f)

    private val _hubSettingsOpenScreens = MutableStateFlow<Set<String>>(emptySet())
    val hubSettingsOpenScreens: StateFlow<Set<String>> = _hubSettingsOpenScreens.asStateFlow()

    private val primaryHubSettingsBlurFrac = mutableFloatStateOf(0f)
    private val secondaryHubSettingsBlurFrac = mutableFloatStateOf(0f)
    private val primaryHubModalDimFrac = mutableFloatStateOf(0f)
    private val secondaryHubModalDimFrac = mutableFloatStateOf(0f)
    private val primarySearchBackdropBlurFrac = mutableFloatStateOf(0f)
    private val secondarySearchBackdropBlurFrac = mutableFloatStateOf(0f)

    @Volatile
    var activeHostScreenKey: String? = null

    @Volatile
    var activeHostGamepadDispatcher: GamepadDispatcher? = null

    private val _searchOverlayOpen = MutableStateFlow(false)
    val searchOverlayOpen: StateFlow<Boolean> = _searchOverlayOpen.asStateFlow()

    private val _searchOverlayScreenKey = MutableStateFlow<String?>(null)
    val searchOverlayScreenKey: StateFlow<String?> = _searchOverlayScreenKey.asStateFlow()

    @Volatile
    var activeSearchGamepadDispatcher: GamepadDispatcher? = null

    fun setCompanionVideoUri(uri: String?) {
        _companionVideoUri.value = uri
    }

    fun setCompanionBackdropUri(uri: String?) {
        if (_companionBackdropUri.value != uri) {
            _companionBackdropUri.value = uri
        }
    }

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

    fun onLauncherResumedUiReset() {
        _isGameRunningOnTop.value = false
        _isBottomScreenAutoDimmed.value = false
        _activeSessionGame.value = null
        _activeSessionStartMs.value = 0L
    }

    fun singleScreenHeroState(screenKey: String): StateFlow<SingleScreenHeroBackdrop> =
        if (screenKey == "secondary") _secondarySingleScreenHero.asStateFlow()
        else _primarySingleScreenHero.asStateFlow()

    fun singleScreenHeroBottomPxState(screenKey: String): MutableFloatState =
        if (screenKey == "secondary") secondarySingleScreenHeroBottomPx
        else primarySingleScreenHeroBottomPx

    fun singleScreenHeroRevealFracState(screenKey: String): MutableFloatState =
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
        if (abs(state.floatValue - clamped) > 0.5f) {
            state.floatValue = clamped
        }
    }

    fun setSingleScreenHeroRevealFrac(screenKey: String, fraction: Float) {
        val state = singleScreenHeroRevealFracState(screenKey)
        val clamped = fraction.coerceIn(0f, 1f)
        if (abs(state.floatValue - clamped) > 0.005f) {
            state.floatValue = clamped
        }
    }

    fun liveBackdropAlphaState(screenKey: String): MutableFloatState =
        if (screenKey == "secondary") secondaryLiveBackdropAlpha else primaryLiveBackdropAlpha

    fun setLiveBackdropAlpha(screenKey: String, alpha: Float) {
        val clamped = alpha.coerceIn(0f, 1f)
        val state = liveBackdropAlphaState(screenKey)
        if (state.floatValue != clamped) {
            state.floatValue = clamped
        }
    }

    fun hubSettingsBlurFractionState(screenKey: String): MutableFloatState =
        if (screenKey == "secondary") secondaryHubSettingsBlurFrac else primaryHubSettingsBlurFrac

    fun setHubSettingsBlurFraction(screenKey: String, fraction: Float) {
        val clamped = fraction.coerceIn(0f, 1f)
        val state = hubSettingsBlurFractionState(screenKey)
        if (state.floatValue != clamped) state.floatValue = clamped
    }

    fun searchBackdropBlurFractionState(screenKey: String): MutableFloatState =
        if (screenKey == "secondary") secondarySearchBackdropBlurFrac else primarySearchBackdropBlurFrac

    fun setSearchBackdropBlurFraction(screenKey: String, fraction: Float) {
        val clamped = fraction.coerceIn(0f, 1f)
        val state = searchBackdropBlurFractionState(screenKey)
        if (state.floatValue != clamped) state.floatValue = clamped
    }

    fun hubModalDimFractionState(screenKey: String): MutableFloatState =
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

    fun setSearchOverlayOpen(open: Boolean, targetScreenKey: String? = null) {
        _searchOverlayOpen.value = open
        _searchOverlayScreenKey.value = if (open) targetScreenKey else null
    }

    fun clearAllUiState() {
        _selectedGame.value = null
        _activeSessionGame.value = null
        _isGameRunningOnTop.value = false
        _isBottomScreenAutoDimmed.value = false
        _companionBackdropUri.value = null
        _companionVideoUri.value = null
        _primarySingleScreenHero.value = SingleScreenHeroBackdrop()
        _secondarySingleScreenHero.value = SingleScreenHeroBackdrop()
        primarySingleScreenHeroBottomPx.floatValue = 0f
        secondarySingleScreenHeroBottomPx.floatValue = 0f
        primarySingleScreenHeroRevealFrac.floatValue = 0f
        secondarySingleScreenHeroRevealFrac.floatValue = 0f
        _searchOverlayOpen.value = false
        _searchOverlayScreenKey.value = null
    }

    fun clearVideoUris() {
        _selectedGame.update { it?.copy(videoUri = null) }
        _activeSessionGame.update { it?.copy(videoUri = null) }
        _companionVideoUri.value = null
    }
}
