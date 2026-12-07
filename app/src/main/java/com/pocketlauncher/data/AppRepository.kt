package com.pocketlauncher.data

import android.app.ActivityOptions
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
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

    private const val ICON_SIZE_PX = 112

    private val _apps = MutableStateFlow<List<AppInfo>>(emptyList())
    val apps: StateFlow<List<AppInfo>> = _apps.asStateFlow()

    private val frontendOrToolKeywords = listOf(
        "es-de", "daijisho", "pegasus", "beacon", "launchbox", "resetcollection"
    )

    private val emulatorKeywords = listOf(
        "retroarch", "dolphin", "ppsspp", "citra", "lime3ds", "azahar",
        "duckstation", "nethersx2", "aethersx2", "armsx2", "yuzu", "sudachi",
        "ryujinx", "melonds", "drastic", "cemu", "winlator", "mupen",
        "redream", "flycast", "vita3k", "rpcs3", "scummvm", "lemuroid",
        "citron", "eden", "pcsx2", "snes9x", "myboy", "pizza", "droiddeck"
    )

    private val internetKeywords = listOf(
        "browser", "chrome", "firefox", "brave", "opera", "discord",
        "telegram", "whatsapp", "reddit", "twitch", "twitter", "x.com"
    )

    private val mediaKeywords = listOf(
        "youtube", "spotify", "plex", "vlc", "kodi", "music", "video",
        "gallery", "photos", "netflix", "tidal", "soundcloud"
    )

    suspend fun loadAppsIfNeeded(
        context: Context,
        forceRefresh: Boolean = false,
        changedPackage: String? = null
    ) {
        if (!forceRefresh && _apps.value.isNotEmpty()) return
        val existingByComponent = _apps.value.associateBy { it.componentKey }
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
                    val pkg = activityInfo.packageName
                    val componentKey = "$pkg/${activityInfo.name}"
                    val cached = existingByComponent[componentKey]
                    if (cached != null && pkg != changedPackage) {
                        return@map cached
                    }

                    val appInfo = activityInfo.applicationInfo
                    val label = resolveInfo.loadLabel(pm).toString()
                    val iconBitmap = runCatching {
                        drawableToImageBitmap(resolveInfo.loadIcon(pm))
                    }.getOrNull()

                    val isSystem = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
                    AppInfo(
                        label = label,
                        packageName = pkg,
                        activityName = activityInfo.name,
                        category = classifyApp(pkg, label, appInfo),
                        icon = iconBitmap,
                        isSystemApp = isSystem
                    )
                }
                .distinctBy { it.componentKey }
                .sortedBy { it.label.lowercase() }
                .toList()
        }
        val oldKeys = _apps.value.map { it.componentKey }
        val newKeys = loaded.map { it.componentKey }
        if (oldKeys != newKeys || changedPackage != null || _apps.value.isEmpty()) {
            _apps.value = loaded
        }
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

        if (frontendOrToolKeywords.any { lowerPkg.contains(it) || lowerLabel.contains(it) }) {
            return AppCategory.TOOLS
        }
        if (emulatorKeywords.any { lowerPkg.contains(it) || lowerLabel.contains(it) }) {
            return AppCategory.EMULATORS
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

    private fun drawableToImageBitmap(drawable: Drawable): ImageBitmap {
        if (drawable is BitmapDrawable && drawable.bitmap != null) {
            val src = drawable.bitmap
            if (src.width <= ICON_SIZE_PX && src.height <= ICON_SIZE_PX) {
                return src.asImageBitmap()
            }
            val scaled = Bitmap.createScaledBitmap(src, ICON_SIZE_PX, ICON_SIZE_PX, true)
            return scaled.asImageBitmap()
        }
        val bitmap = Bitmap.createBitmap(ICON_SIZE_PX, ICON_SIZE_PX, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, canvas.width, canvas.height)
        drawable.draw(canvas)
        return bitmap.asImageBitmap()
    }
}
