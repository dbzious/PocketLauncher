package com.pocketlauncher.data.games

import android.app.AppOpsManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Process
import androidx.core.content.ContextCompat
import com.pocketlauncher.data.LauncherSettings

/**
 * Tracks active game sessions with two accuracy upgrades:
 * 1. Automatically pauses elapsed time whenever the device screen turns off (sleep/standby).
 * 2. When Android Usage Access is granted and a launched package is known, sums exact
 *    foreground intervals for that emulator/game package via [UsageStatsManager].
 */
internal object PlaytimeSessionTracker {
    data class ActiveSession(
        val gameId: String,
        val launchedPackage: String?,
        val startedWallMs: Long,
        var resumedAtMs: Long,
        var accumulatedActiveMs: Long = 0L,
        var isScreenOff: Boolean = false
    )

    @Volatile
    private var session: ActiveSession? = null
    private var screenReceiver: BroadcastReceiver? = null
    private var registeredAppContext: Context? = null
    private val lock = Any()

    internal fun hasActiveSession(): Boolean = session != null

    fun startSession(
        context: Context?,
        gameId: String,
        launchedPackage: String? = null,
        nowMs: Long = System.currentTimeMillis()
    ) {
        val appContext = context?.applicationContext
        synchronized(lock) {
            unregisterReceiverLocked()
            session = ActiveSession(
                gameId = gameId,
                launchedPackage = launchedPackage?.takeIf { it.isNotBlank() },
                startedWallMs = nowMs,
                resumedAtMs = nowMs
            )
            if (appContext != null) {
                registerScreenReceiverLocked(appContext)
            }
        }
    }

    fun onScreenOff(nowMs: Long = System.currentTimeMillis()) {
        synchronized(lock) {
            val s = session ?: return
            if (!s.isScreenOff) {
                s.accumulatedActiveMs += (nowMs - s.resumedAtMs).coerceAtLeast(0L)
                s.isScreenOff = true
            }
        }
    }

    fun onScreenOn(nowMs: Long = System.currentTimeMillis()) {
        synchronized(lock) {
            val s = session ?: return
            if (s.isScreenOff) {
                s.resumedAtMs = nowMs
                s.isScreenOff = false
            }
        }
    }

    /**
     * Completes the current session if active and returns (gameId, elapsedActiveSeconds),
     * or null if no session was running or duration is shorter than [minSessionSeconds].
     */
    fun finishSession(
        context: Context?,
        minSessionSeconds: Long,
        maxSessionSeconds: Long,
        nowMs: Long = System.currentTimeMillis()
    ): Pair<String, Long>? {
        val finished = synchronized(lock) {
            val s = session ?: return null
            // Always clear the active session and unregister the screen receiver, even for short sessions.
            session = null
            unregisterReceiverLocked()
            val activeMs = computeActiveElapsedMs(s, nowMs)
            val wallElapsedSec = activeMs / 1000L
            if (wallElapsedSec < minSessionSeconds) {
                return null
            }
            s to activeMs
        }

        val (s, activeMs) = finished
        val fallbackSec = (activeMs / 1000L).coerceAtMost(maxSessionSeconds)
        val pkg = s.launchedPackage
        val useUsageStats = LauncherSettings.prefs.value.gameHubUseUsageStatsPlaytime
        val measuredSec = if (context != null && useUsageStats && !pkg.isNullOrBlank() && hasUsageStatsPermission(context)) {
            queryPackageForegroundSeconds(context, pkg, s.startedWallMs, nowMs)
                ?.takeIf { it >= minSessionSeconds }
                ?.coerceAtMost(fallbackSec)
                ?: fallbackSec
        } else {
            fallbackSec
        }
        return s.gameId to measuredSec.coerceIn(minSessionSeconds, maxSessionSeconds)
    }

    fun clear() {
        synchronized(lock) {
            session = null
            unregisterReceiverLocked()
        }
    }

    internal fun computeActiveElapsedMs(s: ActiveSession, nowMs: Long): Long {
        val tail = if (s.isScreenOff) 0L else (nowMs - s.resumedAtMs).coerceAtLeast(0L)
        return (s.accumulatedActiveMs + tail).coerceAtLeast(0L)
    }

    fun hasUsageStatsPermission(context: Context): Boolean = runCatching {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as? AppOpsManager ?: return false
        val mode = appOps.unsafeCheckOpNoThrow(
            AppOpsManager.OPSTR_GET_USAGE_STATS,
            Process.myUid(),
            context.packageName
        )
        mode == AppOpsManager.MODE_ALLOWED
    }.getOrDefault(false)

    private fun queryPackageForegroundSeconds(
        context: Context,
        packageName: String,
        startMs: Long,
        endMs: Long
    ): Long? = runCatching {
        val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager ?: return null
        val events = usm.queryEvents((startMs - 2_000L).coerceAtLeast(0L), endMs + 1_000L) ?: return null
        val event = UsageEvents.Event()
        var activeStart: Long? = null
        var totalMs = 0L
        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            if (event.packageName != packageName) continue
            when (event.eventType) {
                UsageEvents.Event.ACTIVITY_RESUMED -> {
                    if (activeStart == null) activeStart = event.timeStamp.coerceAtLeast(startMs)
                }
                UsageEvents.Event.ACTIVITY_PAUSED,
                UsageEvents.Event.ACTIVITY_STOPPED -> {
                    val began = activeStart
                    if (began != null) {
                        totalMs += (event.timeStamp - began).coerceAtLeast(0L)
                        activeStart = null
                    }
                }
            }
        }
        if (activeStart != null) {
            totalMs += (endMs - activeStart).coerceAtLeast(0L)
        }
        if (totalMs > 0L) totalMs / 1000L else null
    }.getOrNull()

    private fun registerScreenReceiverLocked(appContext: Context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                when (intent?.action) {
                    Intent.ACTION_SCREEN_OFF -> onScreenOff()
                    Intent.ACTION_SCREEN_ON -> onScreenOn()
                }
            }
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_SCREEN_ON)
        }
        runCatching {
            ContextCompat.registerReceiver(appContext, receiver, filter, ContextCompat.RECEIVER_EXPORTED)
            screenReceiver = receiver
            registeredAppContext = appContext
        }
    }

    private fun unregisterReceiverLocked() {
        val r = screenReceiver ?: return
        val ctx = registeredAppContext
        screenReceiver = null
        registeredAppContext = null
        if (ctx != null) {
            runCatching { ctx.unregisterReceiver(r) }
        }
    }
}
