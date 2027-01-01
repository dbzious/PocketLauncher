package com.pocketlauncher.ui.games

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import com.pocketlauncher.data.LauncherPrefs
import com.pocketlauncher.data.LauncherSettings
import com.pocketlauncher.data.games.EsDeThemeLoader
import com.pocketlauncher.data.games.GameLibraryRepository
import kotlinx.coroutines.launch

/**
 * Unified SAF `OpenDocumentTree` launchers for PocketHub's ROMs, Data, and ES-DE/Media folders,
 * shared across [GameHubSettingsScreen] and [GameHubWelcomeTour].
 */
internal class PocketHubFolderPickers(
    val launchRoms: () -> Unit,
    val launchData: () -> Unit,
    val launchMedia: () -> Unit
)

@Composable
internal fun rememberPocketHubFolderPickers(
    context: Context,
    prefs: LauncherPrefs,
    triggerRescan: Boolean = true,
    clearArtCacheOnFolderChange: Boolean = false
): PocketHubFolderPickers {
    val scope = rememberCoroutineScope()

    val romsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            LauncherSettings.setGameHubRomsTreeUri(context, uri.toString())
            if (triggerRescan) GameLibraryRepository.launchRescan(context)
        }
    }

    val dataLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                )
            }
            LauncherSettings.setGameHubDataTreeUri(context, uri.toString())
            if (clearArtCacheOnFolderChange) GameArtCache.clear()
            if (triggerRescan) GameLibraryRepository.launchRescan(context)
        }
    }

    val mediaLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            LauncherSettings.setGameHubMediaTreeUri(context, uri.toString())
            if (clearArtCacheOnFolderChange) GameArtCache.clear()
            scope.launch {
                EsDeThemeLoader.refreshThemes(
                    context = context,
                    esDeTreeUriStr = uri.toString(),
                    selectedThemeName = prefs.gameHubEsDeThemeName,
                    force = true
                )
            }
            if (triggerRescan) GameLibraryRepository.launchRescan(context)
        }
    }

    return remember(romsLauncher, dataLauncher, mediaLauncher) {
        PocketHubFolderPickers(
            launchRoms = { romsLauncher.launch(null) },
            launchData = { dataLauncher.launch(null) },
            launchMedia = { mediaLauncher.launch(null) }
        )
    }
}
