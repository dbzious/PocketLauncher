package com.pocketlauncher.data.games

/**
 * Pure policy helpers governing decoupled dual-screen PocketHub ↔ PocketLauncher behavior.
 */
object PocketHubDualScreenPolicy {

    /**
     * Whether the host screen settling on the PocketHub page should auto-slide
     * the opposite screen to its companion PocketHub page once.
     */
    fun shouldAutoSyncCompanionOnHostEnter(
        isDualScreenActive: Boolean,
        autoSyncEnabled: Boolean,
        isHostScreen: Boolean
    ): Boolean = isDualScreenActive && autoSyncEnabled && isHostScreen

    /**
     * Whether the companion screen should auto-return to Home when the host screen
     * leaves PocketHub. If the user already swiped the companion screen away to Home
     * or Bottom Hub, we leave it untouched.
     */
    fun shouldAutoReturnCompanionOnHostExit(
        isDualScreenActive: Boolean,
        isCurrentlyOnCompanionPage: Boolean
    ): Boolean = isDualScreenActive && isCurrentlyOnCompanionPage

    /**
     * Whether the gamepad page indicator on the current screen should highlight
     * subtly to signal that PocketHub (or a live game session) is active on the other screen.
     */
    fun shouldShowLiveCompanionIndicator(
        isDualScreenActive: Boolean,
        activeHostScreen: String?,
        currentScreenKey: String,
        isGameRunningOnTop: Boolean,
        isCurrentScreenOnPocketHubPage: Boolean
    ): Boolean {
        if (!isDualScreenActive || isCurrentScreenOnPocketHubPage) return false
        val hubActiveOnOther = activeHostScreen != null && activeHostScreen != currentScreenKey
        val gameRunningOnOther = isGameRunningOnTop && currentScreenKey == "secondary"
        return hubActiveOnOther || gameRunningOnOther
    }

    /**
     * Whether auto-dim on the secondary screen should engage after launching a game on top.
     * Only applies while the secondary screen is resting on the PocketHub companion page;
     * if the user swipes to Home or Bottom Hub, auto-dim is paused/cleared.
     */
    fun shouldApplyAutoDim(
        isGameRunningOnTop: Boolean,
        autoDimEnabled: Boolean,
        isSecondaryOnPocketHubPage: Boolean
    ): Boolean = isGameRunningOnTop && autoDimEnabled && isSecondaryOnPocketHubPage

    /**
     * Resolves which game the companion page should display:
     * prioritizes the active Now Playing session when a game is running on the top screen,
     * otherwise falls back to the currently selected game in PocketHub.
     */
    fun resolveCompanionDisplayGame(
        selectedGame: GameEntry?,
        activeSessionGame: GameEntry?,
        isGameRunningOnTop: Boolean
    ): GameEntry? = if (isGameRunningOnTop && activeSessionGame != null) {
        activeSessionGame
    } else {
        selectedGame
    }

    /**
     * Formats an elapsed live session duration in seconds as `MM:SS` or `H:MM:SS`.
     */
    fun formatSessionDuration(elapsedSeconds: Long): String {
        val safe = elapsedSeconds.coerceAtLeast(0L)
        val hours = safe / 3600L
        val minutes = (safe % 3600L) / 60L
        val seconds = safe % 60L
        return if (hours > 0L) {
            String.format(java.util.Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(java.util.Locale.US, "%02d:%02d", minutes, seconds)
        }
    }
}

enum class PocketHubHomeAction {
    /** Returning from an external app/game: stay on the screen's previous page without touching the opposite screen. */
    STAY_CURRENT_PAGE,
    /** Pressing Home while inside PocketHub: close overlays and return both screens (or single screen) to the first Launcher page. */
    RETURN_BOTH_TO_FIRST_HOME_PAGE,
    /** Pressing Home while in Launcher with an overlay open: close overlays and return to the first Launcher page. */
    CLOSE_OVERLAYS_AND_GO_FIRST_HOME_PAGE,
    /** Pressing Home while already in Launcher (both screens in Launcher if dual, no overlays open): open PocketHub. */
    OPEN_POCKET_HUB,
    /** Pressing Home while in Launcher when PocketHub cannot be opened: return this screen only to its first Launcher page. */
    GO_FIRST_HOME_PAGE_ONLY
}

object PocketHubHomeButtonPolicy {
    fun resolve(
        fromExternal: Boolean,
        isCurrentScreenOnPocketHub: Boolean,
        hasOpenOverlays: Boolean,
        pocketHubEnabled: Boolean,
        isDualScreenActive: Boolean,
        isOppositeScreenResumedInLauncher: Boolean,
        isOppositeScreenOnPocketHub: Boolean
    ): PocketHubHomeAction {
        if (fromExternal) {
            return PocketHubHomeAction.STAY_CURRENT_PAGE
        }
        if (isCurrentScreenOnPocketHub) {
            return PocketHubHomeAction.RETURN_BOTH_TO_FIRST_HOME_PAGE
        }
        if (hasOpenOverlays) {
            return PocketHubHomeAction.CLOSE_OVERLAYS_AND_GO_FIRST_HOME_PAGE
        }
        if (pocketHubEnabled) {
            val canOpenHub = if (isDualScreenActive) {
                isOppositeScreenResumedInLauncher && !isOppositeScreenOnPocketHub
            } else {
                true
            }
            if (canOpenHub) {
                return PocketHubHomeAction.OPEN_POCKET_HUB
            }
        }
        return PocketHubHomeAction.GO_FIRST_HOME_PAGE_ONLY
    }
}
