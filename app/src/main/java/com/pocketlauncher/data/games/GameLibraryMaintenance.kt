package com.pocketlauncher.data.games

import android.content.Context
import com.pocketlauncher.data.LauncherSettings
import com.pocketlauncher.data.games.GameLibraryRepository.HubMaintenanceProgress
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

internal object GameLibraryMaintenance {
    suspend fun scanOrphanedData(
        context: Context,
        rescanLibrary: suspend (Context) -> Unit,
        currentGames: () -> List<GameEntry>,
        onProgress: (HubMaintenanceProgress?) -> Unit
    ): GameHubStorage.OrphanCleanupPlan {
        val appContext = context.applicationContext
        val localizedContext = LauncherSettings.localizedContext(appContext)
        onProgress(
            HubMaintenanceProgress(
                active = true,
                taskKey = "clean_orphans",
                processed = 0,
                total = 0,
                detail = localizedContext.getString(com.pocketlauncher.R.string.pocket_hub_clean_orphans_stage_rescan)
            )
        )
        return try {
            rescanLibrary(appContext)
            withContext(Dispatchers.IO) {
                val prefs = LauncherSettings.prefs.value
                val validKeysBySystem = mutableMapOf<String, MutableSet<String>>()
                currentGames().forEach { game ->
                    val base = GameLibraryUtils.mediaBaseName(game.systemId, game.fileName)
                    val rawKey = base.lowercase(Locale.ROOT)
                    val sanitizedKey = GameHubStorage.sanitizeFileName(base).lowercase(Locale.ROOT)
                    val set = validKeysBySystem.getOrPut(game.systemId) { mutableSetOf() }
                    set += rawKey
                    set += sanitizedKey
                }
                onProgress(
                    HubMaintenanceProgress(
                        active = true,
                        taskKey = "clean_orphans",
                        processed = 0,
                        total = 0,
                        detail = localizedContext.getString(com.pocketlauncher.R.string.pocket_hub_clean_orphans_stage_scan)
                    )
                )
                GameHubStorage.scanOrphanedMedia(
                    context = appContext,
                    customTreeUri = prefs.gameHubDataTreeUri,
                    validBaseKeysBySystem = validKeysBySystem,
                    onProgress = { processed, total, name ->
                        onProgress(
                            HubMaintenanceProgress(
                                active = true,
                                taskKey = "clean_orphans",
                                processed = processed,
                                total = total,
                                detail = name
                            )
                        )
                    }
                )
            }
        } finally {
            onProgress(null)
        }
    }

    suspend fun executeOrphanedDataCleanup(
        context: Context,
        plan: GameHubStorage.OrphanCleanupPlan,
        backupToDeletedFolder: Boolean,
        onProgress: (HubMaintenanceProgress?) -> Unit
    ): GameHubStorage.OrphanCleanupResult {
        val appContext = context.applicationContext
        val localizedContext = LauncherSettings.localizedContext(appContext)
        onProgress(
            HubMaintenanceProgress(
                active = true,
                taskKey = "clean_orphans",
                processed = 0,
                total = plan.totalFiles,
                detail = localizedContext.getString(
                    if (backupToDeletedFolder) com.pocketlauncher.R.string.pocket_hub_clean_orphans_stage_backup
                    else com.pocketlauncher.R.string.pocket_hub_clean_orphans_stage_delete
                )
            )
        )
        return try {
            withContext(Dispatchers.IO) {
                val result = GameHubStorage.executeOrphanCleanup(
                    context = appContext,
                    plan = plan,
                    backupToDeletedFolder = backupToDeletedFolder,
                    onProgress = { processed, total, name ->
                        onProgress(
                            HubMaintenanceProgress(
                                active = true,
                                taskKey = "clean_orphans",
                                processed = processed,
                                total = total,
                                detail = name
                            )
                        )
                    }
                )
                if (result.totalCleaned > 0) {
                    com.pocketlauncher.ui.games.GameArtCache.clear()
                }
                result
            }
        } finally {
            onProgress(null)
        }
    }

    suspend fun scanDownloadedVideos(
        context: Context,
        onProgress: (HubMaintenanceProgress?) -> Unit
    ): GameHubStorage.VideoCleanupPlan {
        val appContext = context.applicationContext
        val localizedContext = LauncherSettings.localizedContext(appContext)
        onProgress(
            HubMaintenanceProgress(
                active = true,
                taskKey = "delete_videos",
                processed = 0,
                total = 0,
                detail = localizedContext.getString(com.pocketlauncher.R.string.pocket_hub_delete_videos_stage_scan)
            )
        )
        return try {
            withContext(Dispatchers.IO) {
                val prefs = LauncherSettings.prefs.value
                GameHubStorage.scanDownloadedVideos(
                    context = appContext,
                    customTreeUri = prefs.gameHubDataTreeUri,
                    onProgress = { processed, total, name ->
                        onProgress(
                            HubMaintenanceProgress(
                                active = true,
                                taskKey = "delete_videos",
                                processed = processed,
                                total = total,
                                detail = name
                            )
                        )
                    }
                )
            }
        } finally {
            onProgress(null)
        }
    }

    suspend fun executeDeleteVideos(
        context: Context,
        plan: GameHubStorage.VideoCleanupPlan,
        onProgress: (HubMaintenanceProgress?) -> Unit,
        onVideosCleared: (Context) -> Unit
    ): Int {
        val appContext = context.applicationContext
        val localizedContext = LauncherSettings.localizedContext(appContext)
        onProgress(
            HubMaintenanceProgress(
                active = true,
                taskKey = "delete_videos",
                processed = 0,
                total = plan.totalFiles,
                detail = localizedContext.getString(com.pocketlauncher.R.string.pocket_hub_delete_videos_stage_delete)
            )
        )
        return try {
            withContext(Dispatchers.IO) {
                val deleted = GameHubStorage.executeDeleteVideos(
                    context = appContext,
                    plan = plan,
                    onProgress = { processed, total, name ->
                        onProgress(
                            HubMaintenanceProgress(
                                active = true,
                                taskKey = "delete_videos",
                                processed = processed,
                                total = total,
                                detail = name
                            )
                        )
                    }
                )
                onVideosCleared(appContext)
                deleted
            }
        } finally {
            onProgress(null)
        }
    }

    suspend fun deleteAllDownloadedVideos(
        context: Context,
        onProgress: (HubMaintenanceProgress?) -> Unit,
        onVideosCleared: (Context) -> Unit
    ): Int {
        val plan = scanDownloadedVideos(context, onProgress)
        if (plan.isEmpty) return 0
        return executeDeleteVideos(context, plan, onProgress, onVideosCleared)
    }
}
