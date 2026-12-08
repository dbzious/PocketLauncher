package com.pocketlauncher.data

import android.app.ActivityOptions
import android.content.Context
import android.content.pm.LauncherApps
import android.content.pm.ShortcutInfo
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.os.Process
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap

@Immutable
data class NativeAppShortcut(
    val id: String,
    val packageName: String,
    val label: String,
    val icon: ImageBitmap?
)

object AppShortcutsManager {

    private const val SHORTCUT_ICON_PX = 96
    private val pinnedIconCache = ConcurrentHashMap<String, ImageBitmap>()

    suspend fun loadShortcutsForPackage(
        context: Context,
        packageName: String,
        maxCount: Int = 4
    ): List<NativeAppShortcut> = withContext(Dispatchers.IO) {
        val launcherApps = context.getSystemService(LauncherApps::class.java) ?: return@withContext emptyList()
        if (!launcherApps.hasShortcutHostPermission()) return@withContext emptyList()

        val query = LauncherApps.ShortcutQuery().apply {
            setPackage(packageName)
            setQueryFlags(
                LauncherApps.ShortcutQuery.FLAG_MATCH_DYNAMIC or
                    LauncherApps.ShortcutQuery.FLAG_MATCH_MANIFEST
            )
        }
        val infos = runCatching {
            launcherApps.getShortcuts(query, Process.myUserHandle())
        }.getOrNull().orEmpty()

        val densityDpi = context.resources.displayMetrics.densityDpi
        infos
            .asSequence()
            .filter { it.isEnabled }
            .sortedBy { it.rank }
            .take(maxCount)
            .map { info ->
                val label = (info.shortLabel ?: info.longLabel ?: info.id).toString()
                val icon = runCatching {
                    launcherApps.getShortcutIconDrawable(info, densityDpi)?.let { drawableToImageBitmap(it) }
                }.getOrNull()
                NativeAppShortcut(
                    id = info.id,
                    packageName = info.`package`,
                    label = label,
                    icon = icon
                )
            }
            .toList()
    }

    suspend fun loadPinnedShortcutIcon(
        context: Context,
        packageName: String,
        shortcutId: String
    ): ImageBitmap? {
        val cacheKey = "$packageName/$shortcutId"
        pinnedIconCache[cacheKey]?.let { return it }

        return withContext(Dispatchers.IO) {
            val launcherApps = context.getSystemService(LauncherApps::class.java) ?: return@withContext null
            if (!launcherApps.hasShortcutHostPermission()) return@withContext null

            val query = LauncherApps.ShortcutQuery().apply {
                setPackage(packageName)
                setShortcutIds(listOf(shortcutId))
                setQueryFlags(
                    LauncherApps.ShortcutQuery.FLAG_MATCH_PINNED or
                        LauncherApps.ShortcutQuery.FLAG_MATCH_DYNAMIC or
                        LauncherApps.ShortcutQuery.FLAG_MATCH_MANIFEST
                )
            }
            val info: ShortcutInfo = runCatching {
                launcherApps.getShortcuts(query, Process.myUserHandle())?.firstOrNull()
            }.getOrNull() ?: return@withContext null

            val densityDpi = context.resources.displayMetrics.densityDpi
            val bmp = runCatching {
                launcherApps.getShortcutIconDrawable(info, densityDpi)?.let { drawableToImageBitmap(it) }
            }.getOrNull()
            if (bmp != null) {
                pinnedIconCache[cacheKey] = bmp
            }
            bmp
        }
    }

    fun startShortcut(
        context: Context,
        packageName: String,
        shortcutId: String,
        targetDisplayId: Int? = null
    ): Boolean {
        val launcherApps = context.getSystemService(LauncherApps::class.java) ?: return false
        val options = ActivityOptions.makeBasic().apply {
            if (targetDisplayId != null) {
                setLaunchDisplayId(targetDisplayId)
            }
        }
        return runCatching {
            launcherApps.startShortcut(
                packageName,
                shortcutId,
                null,
                options.toBundle(),
                Process.myUserHandle()
            )
            true
        }.getOrDefault(false)
    }

    fun drawableToImageBitmap(drawable: Drawable): ImageBitmap {
        if (drawable is BitmapDrawable && drawable.bitmap != null) {
            val src = drawable.bitmap
            val scaled = if (src.width > SHORTCUT_ICON_PX || src.height > SHORTCUT_ICON_PX) {
                Bitmap.createScaledBitmap(src, SHORTCUT_ICON_PX, SHORTCUT_ICON_PX, true)
            } else {
                src
            }
            return scaled.asImageBitmap()
        }
        val bitmap = Bitmap.createBitmap(SHORTCUT_ICON_PX, SHORTCUT_ICON_PX, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, canvas.width, canvas.height)
        drawable.draw(canvas)
        return bitmap.asImageBitmap()
    }
}
