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

    private val frontendOrToolPackages = setOf(
        "com.digdroid.alman.dig",
        "net.xdevelop.arcbrowser",
        "com.magneticchen.daijishou",
        "com.unbroken.launchbox",
        "com.limelight",
        "com.limelight.noir",
        "com.limelight.root"
    )

    private val frontendOrToolKeywords = listOf(
        "es-de", "esde", "emulationstation", "daijisho", "pegasus", "beacon",
        "launchbox", "resetcollection", "arcbrowser", "arc browser", "trinketos",
        "obtainium", "artemis", "moonlight", "parsec", "chiaki", "pxplay", "xbplay"
    )

    private val emulatorExactPackages = setOf(
        "com.xiaoji.egggame",           // GameHub / GameSir GameFusion
        "com.xiaoji.egggame.lite",      // GameHub Lite
        "com.droiddeck.launcher",       // DroidDeck (PC / Steam)
        "app.gamenative",               // GameNative (PC / Steam)
        "com.gamenative.app",           // GameNative (alt package)
        "com.virtualapplications.play", // Play! (PS2)
        "com.fastemulator.gba",
        "com.fastemulator.gbafree",
        "com.fastemulator.gbc",
        "com.fastemulator.gbcfree",
        "com.epsxe.epsxe",
        "com.emulator.fpse",
        "com.emulator.fpse64",
        "com.dsemu.drastic",
        "com.f1soft.mame4droid",
        "com.seleuco.mame4droid",
        "com.seleuco.mame4all",
        "io.recompiled.redream",
        "com.flycast.emulator",
        "dev.eden.eden_emulator",
        "org.sudachi.sudachi_emu",
        "org.citron.citron_emu",
        "org.yuzu.yuzu_emu",
        "org.suyu.suyu_emu",
        "org.uzuy.uzuy_emu",
        "org.ryujinx.android",
        "info.cemu.cemu",
        "info.cemu.cemu.debug",
        "org.vita3k.emulator",
        "org.scummvm.scummvm",
        "com.winlator",
        "com.winlator.cmod",
        "com.micewine.emu",
        "ru.playsoftware.j2meloader",
        "cyou.joiplay.joiplay",
        "org.easyrpg.player",
        "bruenor.magicbox",
        "bruenor.magicbox.free",
        "com.fishstix.dosbox",
        "com.skyemu.skyemu",
        "com.linkboy.emulator",
        "com.swordfish.lemuroid",
        "com.aenu.aps3e",
        "net.rpcsx",
        "com.armsx3",
        "com.rfandango.haku_x",         // HakuX (Xbox)
        "xendroid.compose"              // Xendroid (Xbox 360)
    )

    private val emulatorPackagePrefixes = listOf(
        "com.explusalpha.",             // NES.emu, Snes9x EX+, MD.emu, GBA.emu, PCE.emu, NEO.emu, etc.
        "com.johnemulators.",           // John GBA / GBC / NES / SNES / NESS
        "com.nostalgiaemulators.",      // Nostalgia.NES / GB / GBA / SNES
        "it.dbtecno.pizzaboy",          // Pizza Boy A / C / Pro
        "org.mupen64plusae.",           // M64Plus FZ
        "org.dolphinemu.",              // Dolphin / MMJR / MMJR2
        "org.ppsspp.",                  // PPSSPP / Gold
        "me.magnum.melon",              // melonDS / MelonDualDS
        "org.devmiyax.yabasanshioro",   // Yaba Sanshiro / 2
        "com.retroarch",                // RetroArch / 64 / 32
        "io.github.rfandango.azahar",   // Azahar
        "org.azahar_emu.",              // Azahar
        "io.github.lime3ds.",           // Lime3DS
        "org.citra.",                   // Citra
        "io.github.borked3ds.",         // Borked3DS
        "io.github.mandarine3ds.",      // Mandarine
        "com.armsx2",                   // ARMSX2
        "come.nanodata.armsx2",         // ARMSX2
        "com.armsx3",                   // ARMSX3 (PS3)
        "xyz.aethersx2.",               // AetherSX2 / NetherSX2
        "com.github.stenzek.duckstation",
        "org.vita3k.",                  // Vita3K forks
        "com.winlator",                 // Winlator forks (glibc, frost, cmod, bionic)
        "dev.eden.",                    // Eden forks
        "org.citron.",                  // Citron forks
        "org.sudachi.",                 // Sudachi forks
        "org.ryujinx.",                 // Ryujinx / KenjiNX forks
        "com.kenjinx.",
        "skyline.emu",
        "org.stratoemu."
    )

    private val emulatorKeywords = listOf(
        "retroarch", "dolphin", "ppsspp", "citra", "lime3ds", "azahar", "borked3ds",
        "mandarine3ds", "duckstation", "epsxe", "fpse", "nethersx2", "aethersx2",
        "armsx2", "armsx3", "pcsx2", "damonps2", "yuzu", "sudachi", "citron", "suyu", "uzuy",
        "torzu", "ryujinx", "kenjinx", "stratoemu", "melonds", "melondualds", "drastic",
        "desmume", "cemu", "winlator", "micewine", "mobox", "exagear", "horizonemu",
        "mupen", "m64plus", "redream", "flycast", "reicast", "yabasanshiro", "yaba sanshiro",
        "yabause", "vita3k", "rpcs3", "rpcsx", "aps3e", "scummvm", "dosbox", "magicbox",
        "lemuroid", "snes9x", "myboy", "my boy", "myoldboy", "my oldboy", "pizzaboy",
        "pizza boy", "skyemu", "linkboy", "mame4droid", "classicboy", "superretro16",
        "johngba", "johngbc", "johnnes", "johnsnes", "j2meloader", "j2me loader",
        "joiplay", "easyrpg", "droiddeck", "gamefusion", "emu64xl", "fake-08", "fake08",
        "emulator", "emulador"
    )

    private val emulatorExactLabels = setOf(
        "eden", "play!", "gamehub", "gamehub lite", "skyline", "strato", "mgba", "bsnes", "sameboy"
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

    private val mainHandler by lazy { Handler(Looper.getMainLooper()) }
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
        com.pocketlauncher.data.games.GameLibraryRepository.refreshAndroidGamesFromAppCategories(context)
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

    internal fun isKnownEmulator(packageName: String, label: String): Boolean {
        val lowerPkg = packageName.lowercase()
        val lowerLabel = label.trim().lowercase()
        if (lowerPkg in emulatorExactPackages) return true
        if (emulatorPackagePrefixes.any { lowerPkg.startsWith(it) }) return true
        if (lowerPkg.endsWith(".emu") || lowerPkg.contains(".emu.") || lowerPkg.contains("_emu")) return true
        if (lowerLabel.endsWith(".emu") || lowerLabel in emulatorExactLabels) return true
        if (emulatorKeywords.any { lowerPkg.contains(it) || lowerLabel.contains(it) }) return true
        if (com.pocketlauncher.data.games.EmulatorCatalog.definitions.any { def ->
                def.packageNames.any { it.equals(packageName, ignoreCase = true) }
            }
        ) return true
        if (LauncherSettings.prefs.value.gameHubCustomEmulators.any {
                it.packageName.equals(packageName, ignoreCase = true)
            }
        ) return true
        return false
    }

    private fun classifyApp(
        packageName: String,
        label: String,
        appInfo: ApplicationInfo
    ): AppCategory = classifyAppFields(
        packageName = packageName,
        label = label,
        appCategory = appInfo.category,
        isSystem = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
    )

    internal fun classifyAppFields(
        packageName: String,
        label: String,
        appCategory: Int,
        isSystem: Boolean
    ): AppCategory {
        val lowerPkg = packageName.lowercase()
        val lowerLabel = label.lowercase()

        if (lowerPkg in frontendOrToolPackages ||
            frontendOrToolKeywords.any { lowerPkg.contains(it) || lowerLabel.contains(it) }
        ) {
            return AppCategory.TOOLS
        }
        if (isKnownEmulator(packageName, label)) {
            return AppCategory.EMULATORS
        }
        if (internetKeywords.any { lowerPkg.contains(it) || lowerLabel.contains(it) }) {
            return AppCategory.INTERNET
        }
        if (mediaKeywords.any { lowerPkg.contains(it) || lowerLabel.contains(it) }) {
            return AppCategory.MEDIA
        }

        return when (appCategory) {
            ApplicationInfo.CATEGORY_GAME -> AppCategory.GAMES
            ApplicationInfo.CATEGORY_AUDIO,
            ApplicationInfo.CATEGORY_VIDEO,
            ApplicationInfo.CATEGORY_IMAGE -> AppCategory.MEDIA
            ApplicationInfo.CATEGORY_SOCIAL,
            ApplicationInfo.CATEGORY_NEWS -> AppCategory.INTERNET
            ApplicationInfo.CATEGORY_PRODUCTIVITY,
            ApplicationInfo.CATEGORY_MAPS -> AppCategory.TOOLS
            else -> if (isSystem) AppCategory.SYSTEM else AppCategory.TOOLS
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
