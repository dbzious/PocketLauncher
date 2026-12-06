package com.pocketlauncher.data

import android.app.ActivityOptions
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

object AppRepository {

    private const val PREFS_NAME = "pocket_launcher_prefs"
    private const val KEY_FAVORITES = "favorite_packages"

    private val _apps = MutableStateFlow<List<AppInfo>>(emptyList())
    val apps: StateFlow<List<AppInfo>> = _apps.asStateFlow()

    private val _favoritePackages = MutableStateFlow<Set<String>>(emptySet())
    val favoritePackages: StateFlow<Set<String>> = _favoritePackages.asStateFlow()

    private val emulatorOrGameKeywords = listOf(
        "retroarch", "dolphin", "ppsspp", "citra", "lime3ds", "azahar",
        "duckstation", "nethersx2", "aethersx2", "yuzu", "sudachi", "ryujinx",
        "melonds", "drastic", "cemu", "winlator", "daijisho", "es-de",
        "pegasus", "mupen", "redream", "flycast", "vita3k", "rpcs3", "scummvm"
    )

    private val internetKeywords = listOf(
        "browser", "chrome", "firefox", "brave", "opera", "discord",
        "telegram", "whatsapp", "reddit", "twitch", "twitter", "x.com"
    )

    private val mediaKeywords = listOf(
        "youtube", "spotify", "plex", "vlc", "kodi", "music", "video",
        "gallery", "photos", "netflix", "tidal", "soundcloud"
    )

    fun loadFavorites(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val saved = prefs.getStringSet(KEY_FAVORITES, emptySet()) ?: emptySet()
        _favoritePackages.value = saved.toSet()
    }

    fun toggleFavorite(context: Context, packageName: String) {
        val updated = _favoritePackages.value.toMutableSet()
        if (!updated.add(packageName)) {
            updated.remove(packageName)
        }
        _favoritePackages.value = updated
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putStringSet(KEY_FAVORITES, updated)
            .apply()
    }

    suspend fun loadApps(context: Context) {
        val loaded = withContext(Dispatchers.IO) {
            val pm = context.packageManager
            val intent = Intent(Intent.ACTION_MAIN, null).apply {
                addCategory(Intent.CATEGORY_LAUNCHER)
            }
            val resolveInfos = pm.queryIntentActivities(intent, 0)
            resolveInfos
                .asSequence()
                .filter { it.activityInfo.packageName != context.packageName }
                .map { resolveInfo ->
                    val activityInfo = resolveInfo.activityInfo
                    val appInfo = activityInfo.applicationInfo
                    val label = resolveInfo.loadLabel(pm).toString()
                    val pkg = activityInfo.packageName
                    val iconBitmap = runCatching {
                        drawableToImageBitmap(resolveInfo.loadIcon(pm))
                    }.getOrNull()

                    AppInfo(
                        label = label,
                        packageName = pkg,
                        activityName = activityInfo.name,
                        category = classifyApp(pkg, label, appInfo),
                        icon = iconBitmap
                    )
                }
                .distinctBy { it.componentKey }
                .sortedBy { it.label.lowercase() }
                .toList()
        }
        _apps.value = loaded
    }

    fun launchApp(context: Context, app: AppInfo, targetDisplayId: Int? = null): Result<Unit> {
        return runCatching {
            val intent = Intent.makeMainActivity(
                ComponentName(app.packageName, app.activityName)
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
            }

            val options = ActivityOptions.makeBasic()
            if (targetDisplayId != null) {
                options.setLaunchDisplayId(targetDisplayId)
            }
            context.startActivity(intent, options.toBundle())
        }
    }

    private fun classifyApp(
        packageName: String,
        label: String,
        appInfo: ApplicationInfo
    ): AppCategory {
        val lowerPkg = packageName.lowercase()
        val lowerLabel = label.lowercase()

        if (emulatorOrGameKeywords.any { lowerPkg.contains(it) || lowerLabel.contains(it) }) {
            return AppCategory.GAMES
        }
        if (internetKeywords.any { lowerPkg.contains(it) || lowerLabel.contains(it) }) {
            return AppCategory.INTERNET
        }
        if (mediaKeywords.any { lowerPkg.contains(it) || lowerLabel.contains(it) }) {
            return AppCategory.MEDIA
        }

        return when (appInfo.category) {
            ApplicationInfo.CATEGORY_GAME -> AppCategory.GAMES
            ApplicationInfo.CATEGORY_AUDIO,
            ApplicationInfo.CATEGORY_VIDEO,
            ApplicationInfo.CATEGORY_IMAGE -> AppCategory.MEDIA
            ApplicationInfo.CATEGORY_SOCIAL,
            ApplicationInfo.CATEGORY_NEWS -> AppCategory.INTERNET
            ApplicationInfo.CATEGORY_PRODUCTIVITY,
            ApplicationInfo.CATEGORY_MAPS -> AppCategory.TOOLS
            else -> {
                val isSystem = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
                if (isSystem) AppCategory.SYSTEM else AppCategory.TOOLS
            }
        }
    }

    private fun drawableToImageBitmap(drawable: Drawable, sizePx: Int = 128): ImageBitmap {
        if (drawable is BitmapDrawable && drawable.bitmap != null) {
            return drawable.bitmap.asImageBitmap()
        }
        val width = drawable.intrinsicWidth.takeIf { it > 0 } ?: sizePx
        val height = drawable.intrinsicHeight.takeIf { it > 0 } ?: sizePx
        val bitmap = Bitmap.createBitmap(
            width.coerceAtMost(sizePx),
            height.coerceAtMost(sizePx),
            Bitmap.Config.ARGB_8888
        )
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, canvas.width, canvas.height)
        drawable.draw(canvas)
        return bitmap.asImageBitmap()
    }
}
