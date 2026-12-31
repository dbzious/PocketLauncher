package com.pocketlauncher.service

import android.content.ComponentName
import android.content.Context
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.provider.Settings
import android.service.notification.NotificationListenerService
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class ActiveMediaInfo(
    val title: String = "",
    val artist: String = "",
    val isPlaying: Boolean = false,
    val artwork: ImageBitmap? = null,
    val durationMs: Long = 0L,
    val positionMs: Long = 0L,
    val playbackSpeed: Float = 1f,
    val positionUpdateElapsedMs: Long = 0L
)

class BottomHubMediaListenerService : NotificationListenerService() {

    private var sessionManager: MediaSessionManager? = null
    private val trackedControllers = mutableListOf<Pair<MediaController, MediaController.Callback>>()
    private var activeToken: android.media.session.MediaSession.Token? = null

    private val sessionsListener = MediaSessionManager.OnActiveSessionsChangedListener { controllers ->
        updateTrackedControllers(controllers.orEmpty())
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        activeInstance = java.lang.ref.WeakReference(this)
        val mgr = getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager ?: return
        sessionManager = mgr
        val component = ComponentName(this, BottomHubMediaListenerService::class.java)
        runCatching {
            mgr.addOnActiveSessionsChangedListener(sessionsListener, component)
            updateTrackedControllers(mgr.getActiveSessions(component))
        }
    }

    override fun onListenerDisconnected() {
        activeInstance = null
        runCatching { sessionManager?.removeOnActiveSessionsChangedListener(sessionsListener) }
        clearTrackedControllers()
        sessionManager = null
        activeToken = null
        activeControllerRef = null
        _mediaInfo.value = null
        super.onListenerDisconnected()
    }

    private fun clearTrackedControllers() {
        trackedControllers.forEach { (controller, cb) ->
            runCatching { controller.unregisterCallback(cb) }
        }
        trackedControllers.clear()
    }

    private fun updateTrackedControllers(controllers: List<MediaController>) {
        clearTrackedControllers()
        controllers.forEach { controller ->
            val cb = object : MediaController.Callback() {
                override fun onMetadataChanged(metadata: MediaMetadata?) {
                    publishBest(trackedControllers.map { it.first })
                }

                override fun onPlaybackStateChanged(state: PlaybackState?) {
                    publishBest(trackedControllers.map { it.first })
                }
            }
            runCatching { controller.registerCallback(cb) }
            trackedControllers.add(controller to cb)
        }
        publishBest(controllers)
    }

    private fun refreshFromManager() {
        val mgr = sessionManager ?: (getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager) ?: return
        val component = ComponentName(this, BottomHubMediaListenerService::class.java)
        runCatching { updateTrackedControllers(mgr.getActiveSessions(component)) }
    }

    private fun hasMediaTitle(controller: MediaController): Boolean {
        val m = controller.metadata ?: return false
        return !m.getString(MediaMetadata.METADATA_KEY_TITLE).isNullOrBlank() ||
            !m.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE).isNullOrBlank()
    }

    private fun isControllerPlaying(controller: MediaController): Boolean =
        controller.playbackState?.state == PlaybackState.STATE_PLAYING

    private fun publishBest(controllers: List<MediaController>) {
        val currentSticky = activeToken?.let { token ->
            controllers.firstOrNull { it.sessionToken == token }
        }
        val otherPlaying = controllers.firstOrNull {
            isControllerPlaying(it) && it.sessionToken != activeToken
        }
        val chosen = when {
            otherPlaying != null -> otherPlaying
            currentSticky != null && hasMediaTitle(currentSticky) -> currentSticky
            else -> controllers.firstOrNull { isControllerPlaying(it) }
                ?: controllers.firstOrNull { hasMediaTitle(it) }
                ?: controllers.firstOrNull()
        }

        if (chosen == null) {
            activeToken = null
            activeControllerRef = null
            _mediaInfo.value = null
            return
        }
        activeToken = chosen.sessionToken
        activeControllerRef = java.lang.ref.WeakReference(chosen)
        val meta = chosen.metadata
        val pbState = chosen.playbackState
        val title = meta?.getString(MediaMetadata.METADATA_KEY_TITLE)
            ?: meta?.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE)
            ?: ""
        val artist = meta?.getString(MediaMetadata.METADATA_KEY_ARTIST)
            ?: meta?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)
            ?: ""
        val art = (meta?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
            ?: meta?.getBitmap(MediaMetadata.METADATA_KEY_ART))?.asImageBitmap()
        val playing = pbState?.state == PlaybackState.STATE_PLAYING ||
            (pbState?.state == PlaybackState.STATE_BUFFERING && chosen == currentSticky)
        val durationMs = meta?.getLong(MediaMetadata.METADATA_KEY_DURATION)?.coerceAtLeast(0L) ?: 0L
        val positionMs = pbState?.position?.coerceAtLeast(0L) ?: 0L
        val playbackSpeed = pbState?.playbackSpeed?.takeIf { it > 0f } ?: 1f
        val positionUpdateElapsedMs = pbState?.lastPositionUpdateTime?.takeIf { it > 0L }
            ?: android.os.SystemClock.elapsedRealtime()
        _mediaInfo.value = ActiveMediaInfo(
            title = title,
            artist = artist,
            isPlaying = playing,
            artwork = art,
            durationMs = durationMs,
            positionMs = positionMs,
            playbackSpeed = playbackSpeed,
            positionUpdateElapsedMs = positionUpdateElapsedMs
        )
    }

    companion object {
        private var activeInstance: java.lang.ref.WeakReference<BottomHubMediaListenerService>? = null
        private var activeControllerRef: java.lang.ref.WeakReference<MediaController>? = null
        private val _mediaInfo = MutableStateFlow<ActiveMediaInfo?>(null)
        val mediaInfo: StateFlow<ActiveMediaInfo?> = _mediaInfo.asStateFlow()

        fun playPause(): Boolean {
            val controller = activeControllerRef?.get() ?: return false
            return runCatching {
                if (controller.playbackState?.state == PlaybackState.STATE_PLAYING) {
                    controller.transportControls.pause()
                } else {
                    controller.transportControls.play()
                }
                true
            }.getOrDefault(false)
        }

        fun skipToNext(): Boolean {
            val controller = activeControllerRef?.get() ?: return false
            return runCatching {
                controller.transportControls.skipToNext()
                true
            }.getOrDefault(false)
        }

        fun skipToPrevious(): Boolean {
            val controller = activeControllerRef?.get() ?: return false
            return runCatching {
                controller.transportControls.skipToPrevious()
                true
            }.getOrDefault(false)
        }

        fun seekTo(positionMs: Long): Boolean {
            val controller = activeControllerRef?.get() ?: return false
            return runCatching {
                controller.transportControls.seekTo(positionMs.coerceAtLeast(0L))
                true
            }.getOrDefault(false)
        }

        fun refresh(context: Context) {
            activeInstance?.get()?.refreshFromManager() ?: run {
                if (isNotificationAccessEnabled(context)) {
                    val mgr = context.getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager ?: return
                    val component = ComponentName(context, BottomHubMediaListenerService::class.java)
                    val controllers = runCatching { mgr.getActiveSessions(component) }.getOrNull() ?: return
                    val chosen = controllers.firstOrNull {
                        it.playbackState?.state == PlaybackState.STATE_PLAYING
                    } ?: controllers.firstOrNull()
                    activeControllerRef = chosen?.let { java.lang.ref.WeakReference(it) }
                    if (chosen != null) {
                        val meta = chosen.metadata
                        val pbState = chosen.playbackState
                        _mediaInfo.value = ActiveMediaInfo(
                            title = meta?.getString(MediaMetadata.METADATA_KEY_TITLE)
                                ?: meta?.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE) ?: "",
                            artist = meta?.getString(MediaMetadata.METADATA_KEY_ARTIST)
                                ?: meta?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST) ?: "",
                            isPlaying = pbState?.state == PlaybackState.STATE_PLAYING,
                            artwork = (meta?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
                                ?: meta?.getBitmap(MediaMetadata.METADATA_KEY_ART))?.asImageBitmap(),
                            durationMs = meta?.getLong(MediaMetadata.METADATA_KEY_DURATION)?.coerceAtLeast(0L) ?: 0L,
                            positionMs = pbState?.position?.coerceAtLeast(0L) ?: 0L,
                            playbackSpeed = pbState?.playbackSpeed?.takeIf { it > 0f } ?: 1f,
                            positionUpdateElapsedMs = pbState?.lastPositionUpdateTime?.takeIf { it > 0L }
                                ?: android.os.SystemClock.elapsedRealtime()
                        )
                    } else {
                        _mediaInfo.value = null
                    }
                }
            }
        }

        fun isNotificationAccessEnabled(context: Context): Boolean {
            val enabled = Settings.Secure.getString(
                context.contentResolver,
                "enabled_notification_listeners"
            ) ?: return false
            val flat = ComponentName(context, BottomHubMediaListenerService::class.java).flattenToString()
            return enabled.split(':').any { it.equals(flat, ignoreCase = true) }
        }
    }
}
