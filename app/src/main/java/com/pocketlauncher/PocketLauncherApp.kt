package com.pocketlauncher

import android.app.Application
import android.content.ComponentCallbacks2
import com.pocketlauncher.data.IconPackManager
import com.pocketlauncher.ui.games.GameArtCache

class PocketLauncherApp : Application() {

    override fun onCreate() {
        super.onCreate()
        val stageDir = java.io.File(cacheDir, "scrape_review_stage")
        if (stageDir.exists()) {
            Thread({ runCatching { stageDir.deleteRecursively() } }, "PocketLauncherStageSweep").start()
        }
    }

    @Suppress("DEPRECATION")
    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        when {
            level >= ComponentCallbacks2.TRIM_MEMORY_MODERATE ||
                level == ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW ||
                level == ComponentCallbacks2.TRIM_MEMORY_RUNNING_CRITICAL -> {
                GameArtCache.clear()
                IconPackManager.trimMemory(aggressive = true)
            }
            level >= ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN -> {
                GameArtCache.trimToFraction(0.35f)
                IconPackManager.trimMemory(aggressive = false)
            }
        }
    }

    override fun onLowMemory() {
        super.onLowMemory()
        GameArtCache.clear()
        IconPackManager.trimMemory(aggressive = true)
    }
}
