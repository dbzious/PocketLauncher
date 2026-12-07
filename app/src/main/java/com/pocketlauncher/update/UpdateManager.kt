package com.pocketlauncher.update

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.pocketlauncher.data.LauncherSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

data class UpdateInfo(
    val versionName: String,
    val releaseNotes: String,
    val apkUrl: String?,
    val releaseUrl: String
)

sealed interface UpdateCheckResult {
    data class UpdateAvailable(val info: UpdateInfo) : UpdateCheckResult
    data object UpToDate : UpdateCheckResult
    data object Error : UpdateCheckResult
}

object UpdateManager {
    private const val GITHUB_LATEST_RELEASE_URL =
        "https://api.github.com/repos/dbzious/PocketLauncher/releases/latest"
    private const val DAILY_INTERVAL_MS = 24L * 60L * 60L * 1000L

    private val _pendingUpdate = MutableStateFlow<UpdateInfo?>(null)
    val pendingUpdate: StateFlow<UpdateInfo?> = _pendingUpdate.asStateFlow()

    fun dismissPendingUpdate() {
        _pendingUpdate.value = null
    }

    /**
     * Silent daily check used on app launch when auto-updates are enabled.
     * Failures (offline, private/unreachable repo, etc.) are swallowed silently
     * and retried no sooner than 24 hours later.
     */
    suspend fun checkForUpdatesIfNeeded(context: Context) {
        if (!LauncherSettings.prefs.value.autoCheckUpdates) return
        val now = System.currentTimeMillis()
        val lastCheck = LauncherSettings.getLastUpdateCheckMs(context)
        if (now - lastCheck < DAILY_INTERVAL_MS) return

        LauncherSettings.setLastUpdateCheckMs(context, now)
        val result = fetchLatestRelease(context)
        if (result is UpdateCheckResult.UpdateAvailable) {
            _pendingUpdate.value = result.info
        }
    }

    /**
     * Explicit user-triggered check from Settings -> System.
     */
    suspend fun checkForUpdatesManually(context: Context): UpdateCheckResult {
        LauncherSettings.setLastUpdateCheckMs(context, System.currentTimeMillis())
        val result = fetchLatestRelease(context)
        if (result is UpdateCheckResult.UpdateAvailable) {
            _pendingUpdate.value = result.info
        }
        return result
    }

    private suspend fun fetchLatestRelease(context: Context): UpdateCheckResult {
        return withContext(Dispatchers.IO) {
            runCatching {
                val url = URL(GITHUB_LATEST_RELEASE_URL)
                val conn = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 8000
                    readTimeout = 8000
                    setRequestProperty("Accept", "application/vnd.github+json")
                    setRequestProperty("User-Agent", "PocketLauncher-Android")
                }
                try {
                    if (conn.responseCode !in 200..299) {
                        return@runCatching UpdateCheckResult.Error
                    }
                    val body = conn.inputStream.bufferedReader().use { it.readText() }
                    val json = JSONObject(body)
                    val tagName = json.optString("tag_name", "").trim()
                    if (tagName.isEmpty()) return@runCatching UpdateCheckResult.Error

                    val currentVersion = runCatching {
                        context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "0.0"
                    }.getOrDefault("0.0")

                    if (!isNewerVersion(tagName, currentVersion)) {
                        return@runCatching UpdateCheckResult.UpToDate
                    }

                    val releaseNotes = json.optString("body", "").trim()
                    val releaseUrl = json.optString("html_url", "https://github.com/dbzious/PocketLauncher/releases/latest")
                    val assets = json.optJSONArray("assets")
                    var apkUrl: String? = null
                    if (assets != null) {
                        for (i in 0 until assets.length()) {
                            val asset = assets.optJSONObject(i) ?: continue
                            val name = asset.optString("name", "")
                            if (name.endsWith(".apk", ignoreCase = true)) {
                                apkUrl = asset.optString("browser_download_url", "").takeIf { it.isNotBlank() }
                                break
                            }
                        }
                    }

                    UpdateCheckResult.UpdateAvailable(
                        UpdateInfo(
                            versionName = tagName.removePrefix("v").removePrefix("V"),
                            releaseNotes = releaseNotes,
                            apkUrl = apkUrl,
                            releaseUrl = releaseUrl
                        )
                    )
                } finally {
                    conn.disconnect()
                }
            }.getOrElse { UpdateCheckResult.Error }
        }
    }

    suspend fun downloadAndInstall(
        context: Context,
        info: UpdateInfo,
        onProgress: (Float?) -> Unit
    ): Boolean {
        val apkUrl = info.apkUrl
        if (apkUrl.isNullOrBlank()) {
            val browserIntent = Intent(Intent.ACTION_VIEW, android.net.Uri.parse(info.releaseUrl)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            return runCatching {
                context.startActivity(browserIntent)
                true
            }.getOrDefault(false)
        }

        val apkFile = withContext(Dispatchers.IO) {
            runCatching {
                val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
                updatesDir.listFiles()?.forEach { it.delete() }
                val targetFile = File(updatesDir, "PocketLauncher-${info.versionName}.apk")

                val conn = (URL(apkUrl).openConnection() as HttpURLConnection).apply {
                    instanceFollowRedirects = true
                    connectTimeout = 15000
                    readTimeout = 30000
                    setRequestProperty("User-Agent", "PocketLauncher-Android")
                }
                try {
                    if (conn.responseCode !in 200..299) return@runCatching null
                    val totalBytes = conn.contentLengthLong
                    var downloaded = 0L
                    conn.inputStream.use { input ->
                        FileOutputStream(targetFile).use { output ->
                            val buffer = ByteArray(8192)
                            while (true) {
                                val read = input.read(buffer)
                                if (read == -1) break
                                output.write(buffer, 0, read)
                                downloaded += read
                                if (totalBytes > 0) {
                                    onProgress((downloaded.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f))
                                } else {
                                    onProgress(null)
                                }
                            }
                        }
                    }
                    targetFile
                } finally {
                    conn.disconnect()
                }
            }.getOrNull()
        } ?: return false

        return withContext(Dispatchers.Main) {
            runCatching {
                val uri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    apkFile
                )
                val installIntent = Intent(Intent.ACTION_VIEW).apply {
                    setDataAndType(uri, "application/vnd.android.package-archive")
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(installIntent)
                true
            }.getOrDefault(false)
        }
    }

    internal fun isNewerVersion(remoteRaw: String, currentRaw: String): Boolean {
        val remoteParts = parseVersionParts(remoteRaw)
        val currentParts = parseVersionParts(currentRaw)
        val maxLen = maxOf(remoteParts.size, currentParts.size)
        for (i in 0 until maxLen) {
            val r = remoteParts.getOrElse(i) { 0 }
            val c = currentParts.getOrElse(i) { 0 }
            if (r > c) return true
            if (r < c) return false
        }
        return false
    }

    private fun parseVersionParts(raw: String): List<Int> {
        val clean = raw.trim().removePrefix("v").removePrefix("V")
        return clean.split('.', '-', '_')
            .mapNotNull { part -> part.takeWhile { it.isDigit() }.toIntOrNull() }
    }
}
