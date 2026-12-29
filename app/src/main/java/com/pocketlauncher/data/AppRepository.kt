package com.pocketlauncher.data

import android.app.Activity
import android.app.ActivityOptions
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.os.Handler
import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.lifecycle.Lifecycle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.lang.ref.WeakReference
import java.util.concurrent.ConcurrentHashMap

object AppRepository {

    private const val ICON_SIZE_PX = 112

    private val _apps = MutableStateFlow<List<AppInfo>>(emptyList())
    val apps: StateFlow<List<AppInfo>> = _apps.asStateFlow()
    private val loadMutex = Mutex()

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
        loadMutex.withLock {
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
                    val autoCategory = classifyApp(pkg, label, appInfo)
                    val effectiveCategory = LauncherSettings.prefs.value.customCategories[pkg] ?: autoCategory
                    AppInfo(
                        label = label,
                        packageName = pkg,
                        activityName = activityInfo.name,
                        category = effectiveCategory,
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
    }

    private val mainHandler = Handler(Looper.getMainLooper())
    private val displayActivities = ConcurrentHashMap<Int, WeakReference<ComponentActivity>>()
    private val lastLaunchedPackageByDisplay = ConcurrentHashMap<Int, String>()
    private val pendingLaunchRetries = mutableMapOf<Int, Runnable>()

    fun setAppCustomCategory(context: Context, packageName: String, category: AppCategory?) {
        LauncherSettings.setCustomCategory(context, packageName, category)
        val pm = context.packageManager
        val current = _apps.value
        if (current.isEmpty()) return
        _apps.value = current.map { app ->
            if (app.packageName != packageName) return@map app
            val resolvedCategory = if (category != null) {
                category
            } else {
                val appInfo = runCatching { pm.getApplicationInfo(packageName, 0) }.getOrNull()
                if (appInfo != null) classifyApp(packageName, app.label, appInfo) else app.category
            }
            app.copy(category = resolvedCategory)
        }
    }

    fun getLastLaunchedPackage(displayId: Int): String? = lastLaunchedPackageByDisplay[displayId]

    fun registerDisplayActivity(displayId: Int, activity: ComponentActivity) {
        displayActivities[displayId] = WeakReference(activity)
    }

    fun unregisterDisplayActivity(activity: ComponentActivity) {
        displayActivities.entries.removeIf { (_, ref) ->
            val current = ref.get()
            current == null || current === activity
        }
    }

    fun cancelPendingLaunchRetry(displayId: Int?) {
        val key = displayId ?: android.view.Display.DEFAULT_DISPLAY
        pendingLaunchRetries.remove(key)?.let { mainHandler.removeCallbacks(it) }
    }

    fun launchApp(context: Context, app: AppInfo, targetDisplayId: Int? = null): Result<Unit> {
        LauncherSettings.recordRecentLaunch(context.applicationContext, app.componentKey)
        return launchComponent(context, ComponentName(app.packageName, app.activityName), targetDisplayId)
    }

    /** Shared by direct launches and screen swaps so task and display routing stay identical. */
    fun launchComponent(context: Context, component: ComponentName, targetDisplayId: Int? = null): Result<Unit> {
        // Automatic means the caller's display, not an unspecified Android task destination.
        // Resolve once so launch options, activity routing, history and recovery agree.
        val resolvedDisplayId = resolveLaunchDisplayId(targetDisplayId, (context as? Activity)?.display?.displayId)
        lastLaunchedPackageByDisplay[resolvedDisplayId] = component.packageName
        return runCatching {
            val intent = Intent.makeMainActivity(component).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
            }
            val options = ActivityOptions.makeBasic()
            options.setLaunchDisplayId(resolvedDisplayId)
            val bundle = options.toBundle()
            val targetActivity = displayActivities[resolvedDisplayId]?.get()
                ?.takeIf { !it.isFinishing && !it.isDestroyed }
            val launchContext: Context = targetActivity ?: context

            val retryKey = resolvedDisplayId
            pendingLaunchRetries.remove(retryKey)?.let { mainHandler.removeCallbacks(it) }

            // Post off input/key dispatch so startActivity never blocks InputDispatcher across displays
            mainHandler.post {
                runCatching { launchContext.startActivity(intent, bundle) }
            }

            // Some singleTop/SDL apps (e.g. ES-DE) exit on the first cross-display reparent attempt.
            // If the target display's launcher activity is still RESUMED 1.2s later, retry once.
            if (targetActivity != null) {
                val retry = Runnable {
                    pendingLaunchRetries.remove(retryKey)
                    val act = displayActivities[resolvedDisplayId]?.get()
                    if (act != null &&
                        !act.isFinishing &&
                        !act.isDestroyed &&
                        act.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)
                    ) {
                        runCatching { act.startActivity(intent, bundle) }
                    }
                }
                pendingLaunchRetries[retryKey] = retry
                mainHandler.postDelayed(retry, 1200L)
            }
        }
    }

    fun launchIntentOnDisplay(
        context: Context,
        intent: Intent,
        targetDisplayId: Int? = null,
        packageName: String? = null
    ): Result<Unit> {
        val resolvedDisplayId = resolveLaunchDisplayId(targetDisplayId, (context as? Activity)?.display?.displayId)
        val pkg = packageName ?: intent.component?.packageName ?: intent.`package`
        return runCatching {
            val options = ActivityOptions.makeBasic()
            options.setLaunchDisplayId(resolvedDisplayId)
            val bundle = options.toBundle()
            val targetActivity = displayActivities[resolvedDisplayId]?.get()
                ?.takeIf { !it.isFinishing && !it.isDestroyed }
            val launchContext: Context = targetActivity ?: context

            val retryKey = resolvedDisplayId
            pendingLaunchRetries.remove(retryKey)?.let { mainHandler.removeCallbacks(it) }

            // The caller schedules this outside input dispatch. Report the actual
            // start failure so it can try another intent or inform the user.
            launchContext.startActivity(intent, bundle)
            if (!pkg.isNullOrBlank()) lastLaunchedPackageByDisplay[resolvedDisplayId] = pkg

            if (targetActivity != null) {
                val retry = Runnable {
                    pendingLaunchRetries.remove(retryKey)
                    val act = displayActivities[resolvedDisplayId]?.get()
                    if (act != null &&
                        !act.isFinishing &&
                        !act.isDestroyed &&
                        act.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)
                    ) {
                        runCatching { act.startActivity(intent, bundle) }
                    }
                }
                pendingLaunchRetries[retryKey] = retry
                mainHandler.postDelayed(retry, 1200L)
            }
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
