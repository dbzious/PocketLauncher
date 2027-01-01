package com.pocketlauncher.data

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import java.io.File
import java.io.FileOutputStream
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.PorterDuffXfermode
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.abs

@Immutable
data class IconPackInfo(
    val packageName: String,
    val label: String,
    val icon: ImageBitmap? = null
)

@Immutable
data class IconSuggestion(
    val packPackage: String,
    val packLabel: String,
    val drawableName: String,
    val icon: ImageBitmap
)

@Immutable
data class StockIconEntry(
    val packageName: String,
    val label: String
)

private enum class PackShape {
    CIRCLE,
    ROUNDED_SQUARE
}

private data class PackStyle(
    val shape: PackShape,
    val uniformBgColor: Int?,
    val accentTintColor: Int?
)

internal data class AppFilterData(
    val components: Map<String, String>,
    val packages: Map<String, String>,
    val iconBacks: List<String>,
    val iconMasks: List<String>,
    val iconUpons: List<String>,
    val scaleFactor: Float
)

object IconPackManager {
    const val STOCK_PACK_SENTINEL = "__stock__"
    private const val TINT_PREFIX = "__adaptive_tint__:"
    fun tintKey(iconPackPackage: String?): String = TINT_PREFIX + (iconPackPackage ?: "")
    private const val ICON_SIZE_PX = 112

    private val iconPackIntentActions = listOf(
        "org.adw.launcher.THEMES",
        "com.novalauncher.THEME",
        "com.gau.go.launcherex.theme",
        "com.anddoes.launcher.THEME"
    )

    private val _installedPacks = MutableStateFlow<List<IconPackInfo>>(emptyList())
    val installedPacks: StateFlow<List<IconPackInfo>> = _installedPacks.asStateFlow()

    private const val MAX_CACHED_PACKS = 3

    private val loadedPackIcons = ConcurrentHashMap<String, Map<String, ImageBitmap>>()
    private val fastDiskMemCache = android.util.LruCache<String, ImageBitmap>(128)
    @Volatile
    private var diskCacheRoot: File? = null
    @Volatile
    private var lastSystemPaletteSig: Int = 0
    private val cacheOrder = ArrayDeque<String>()
    private val loadMutex = Mutex()
    private val _packVersion = MutableStateFlow(0)
    val packVersion: StateFlow<Int> = _packVersion.asStateFlow()

    fun systemPaletteSignature(context: Context): Int {
        val res = context.resources
        var hash = res.configuration.uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK
        val colorIds = intArrayOf(
            android.R.color.system_accent1_200,
            android.R.color.system_accent1_600,
            android.R.color.system_accent2_200,
            android.R.color.system_neutral1_800
        )
        for (id in colorIds) {
            val c = runCatching { context.getColor(id) }.getOrDefault(0)
            hash = 31 * hash + c
        }
        return hash
    }

    fun initDiskCache(context: Context) {
        if (lastSystemPaletteSig == 0) {
            lastSystemPaletteSig = systemPaletteSignature(context)
        }
        if (diskCacheRoot == null) {
            diskCacheRoot = File(context.applicationContext.cacheDir, "icon_pack_cache").apply {
                mkdirs()
            }
        }
    }

    fun invalidatePackage(context: Context, packageName: String) {
        if (packageName.isBlank()) return
        initDiskCache(context)
        val prefix = "$packageName/"
        val removedComponentKeys = mutableSetOf<String>()
        for ((packKey, map) in loadedPackIcons.entries.toList()) {
            val matching = map.keys.filter { it.startsWith(prefix) }
            if (matching.isNotEmpty()) {
                removedComponentKeys += matching
                val filtered = map.filterKeys { !it.startsWith(prefix) }
                loadedPackIcons[packKey] = filtered
                matching.forEach { compKey ->
                    fastDiskMemCache.remove("$packKey|$compKey")
                    diskIconFile(packKey, compKey)?.delete()
                }
            }
        }
        // Also purge any disk-only cached entries for this package across pack dirs
        val root = diskCacheRoot
        if (root != null && removedComponentKeys.isNotEmpty()) {
            root.listFiles()?.forEach { packDir ->
                if (packDir.isDirectory) {
                    removedComponentKeys.forEach { compKey ->
                        File(packDir, "${compKey.hashCode().toUInt().toString(16)}.png").delete()
                    }
                }
            }
        }
        _packVersion.value = _packVersion.value + 1
    }

    private fun diskIconFile(packKey: String, componentKey: String): File? {
        val root = diskCacheRoot ?: return null
        val packDir = File(root, packKey.hashCode().toUInt().toString(16))
        val fileName = "${componentKey.hashCode().toUInt().toString(16)}.png"
        return File(packDir, fileName)
    }

    private fun readDiskIcon(packKey: String, componentKey: String): ImageBitmap? {
        val memKey = "$packKey|$componentKey"
        fastDiskMemCache.get(memKey)?.let { return it }
        val file = diskIconFile(packKey, componentKey) ?: return null
        if (!file.exists()) return null
        val bmp = runCatching { BitmapFactory.decodeFile(file.absolutePath) }.getOrNull() ?: return null
        val img = bmp.asImageBitmap()
        fastDiskMemCache.put(memKey, img)
        return img
    }

    private fun writeDiskIcon(packKey: String, componentKey: String, bitmap: Bitmap) {
        val file = diskIconFile(packKey, componentKey) ?: return
        runCatching {
            file.parentFile?.mkdirs()
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
        }
    }

    private fun cacheKey(
        iconPackPackage: String,
        materialBgColor: Int,
        paletteSig: Int = lastSystemPaletteSig
    ): String = "$iconPackPackage#v5#$materialBgColor#$paletteSig"

    private fun putCachedPack(key: String, icons: Map<String, ImageBitmap>) {
        loadedPackIcons[key] = icons
        synchronized(cacheOrder) {
            cacheOrder.remove(key)
            cacheOrder.addLast(key)
            while (cacheOrder.size > MAX_CACHED_PACKS) {
                val evicted = cacheOrder.removeFirst()
                loadedPackIcons.remove(evicted)
            }
        }
    }

    suspend fun discoverIconPacks(context: Context) {
        val packs = withContext(Dispatchers.IO) {
            val pm = context.packageManager
            val found = linkedMapOf<String, IconPackInfo>()
            for (action in iconPackIntentActions) {
                val intent = Intent(action)
                val results = runCatching {
                    pm.queryIntentActivities(intent, PackageManager.MATCH_DEFAULT_ONLY)
                }.getOrDefault(emptyList())
                for (info in results) {
                    val pkg = info.activityInfo?.packageName ?: continue
                    if (pkg !in found) {
                        val label = info.loadLabel(pm).toString()
                        val icon = runCatching { drawableToBitmap(info.loadIcon(pm)).asImageBitmap() }.getOrNull()
                        found[pkg] = IconPackInfo(packageName = pkg, label = label, icon = icon)
                    }
                }
            }
            found.values.sortedBy { it.label.lowercase() }
        }
        _installedPacks.value = packs
    }

    suspend fun ensurePackLoaded(
        context: Context,
        iconPackPackage: String?,
        apps: List<AppInfo>,
        materialBgColor: Int,
        materialTintColor: Int
    ) {
        if (iconPackPackage.isNullOrBlank() || apps.isEmpty()) return
        initDiskCache(context)
        val paletteSig = systemPaletteSignature(context) * 31 + materialTintColor
        lastSystemPaletteSig = paletteSig
        val key = cacheKey(iconPackPackage, materialBgColor, paletteSig)
        val fastExisting = loadedPackIcons[key]
        if (fastExisting != null && apps.all { it.componentKey in fastExisting }) return

        loadMutex.withLock {
            val existing = loadedPackIcons[key]
            if (existing != null && apps.all { it.componentKey in existing }) return

            withContext(Dispatchers.IO) {
                val resolved = HashMap<String, ImageBitmap>(apps.size)
                val missingFromDisk = mutableListOf<AppInfo>()
                for (app in apps) {
                    val cached = existing?.get(app.componentKey) ?: readDiskIcon(key, app.componentKey)
                    if (cached != null) {
                        resolved[app.componentKey] = cached
                    } else {
                        missingFromDisk.add(app)
                    }
                }
                if (missingFromDisk.isEmpty()) {
                    putCachedPack(key, resolved)
                    _packVersion.value = _packVersion.value + 1
                    return@withContext
                }

                val pm = context.packageManager
                val tintAdaptive = iconPackPackage.startsWith(TINT_PREFIX)
                val actualPack = if (tintAdaptive) iconPackPackage.removePrefix(TINT_PREFIX) else iconPackPackage
                val res = actualPack.takeIf { it.isNotBlank() }?.let {
                    runCatching { pm.getResourcesForApplication(it) }.getOrNull()
                }
                if (res == null && actualPack.isNotBlank()) return@withContext
                val filterData = if (res != null) parseAppFilter(res, actualPack)
                    else AppFilterData(emptyMap(), emptyMap(), emptyList(), emptyList(), emptyList(), 1f)
                val backBitmaps = filterData.iconBacks.mapNotNull {
                    res?.let { resources -> loadBitmapFromPack(resources, actualPack, it) }
                }
                val maskBitmap = filterData.iconMasks.firstNotNullOfOrNull {
                    res?.let { resources -> loadBitmapFromPack(resources, actualPack, it) }
                }
                val uponBitmap = filterData.iconUpons.firstNotNullOfOrNull {
                    res?.let { resources -> loadBitmapFromPack(resources, actualPack, it) }
                }
                val hasMasking = backBitmaps.isNotEmpty() || maskBitmap != null || uponBitmap != null

                val unthemedApps = mutableListOf<AppInfo>()
                val sampleBitmaps = mutableListOf<Bitmap>()
                resolved.values.take(16).forEach { sampleBitmaps.add(it.asAndroidBitmap()) }

                for (app in missingFromDisk) {

                    val compKey = "ComponentInfo{${app.packageName}/${app.activityName}}"
                    val drawableName = filterData.components[compKey]
                        ?: filterData.components[compKey.lowercase()]
                        ?: filterData.packages[app.packageName]
                        ?: filterData.packages[app.packageName.lowercase()]

                    val themed = if (drawableName != null && res != null) {
                        loadBitmapFromPack(res, actualPack, drawableName)
                    } else {
                        null
                    }

                    if (themed != null) {
                        val img = themed.asImageBitmap()
                        resolved[app.componentKey] = img
                        writeDiskIcon(key, app.componentKey, themed)
                        if (sampleBitmaps.size < 16) sampleBitmaps.add(themed)
                    } else {
                        unthemedApps.add(app)
                    }
                }

                val detectedStyle = detectPackStyle(sampleBitmaps)

                for (app in unthemedApps) {
                    val baseBitmap = app.icon?.asAndroidBitmap() ?: continue
                    val adapted = if (hasMasking) {
                        val back = if (backBitmaps.isNotEmpty()) {
                            backBitmaps[(app.packageName.hashCode() and Int.MAX_VALUE) % backBitmaps.size]
                        } else null
                        composePackMaskedIcon(
                            base = baseBitmap,
                            back = back,
                            mask = maskBitmap,
                            upon = uponBitmap,
                            scaleFactor = filterData.scaleFactor,
                            tintColor = if (tintAdaptive) materialTintColor else null
                        )
                    } else {
                        composeAdaptiveFallback(
                            pm, app, baseBitmap,
                            if (actualPack.isBlank()) PackStyle(PackShape.CIRCLE, null, null) else detectedStyle,
                            materialBgColor, materialTintColor,
                            applyTint = tintAdaptive
                        )
                    }
                    resolved[app.componentKey] = adapted.asImageBitmap()
                    writeDiskIcon(key, app.componentKey, adapted)
                }

                putCachedPack(key, resolved)
                _packVersion.value = _packVersion.value + 1
            }
        }
    }

    fun resolveCachedIcon(
        componentKey: String,
        iconPackPackage: String?,
        materialBgColor: Int = 0
    ): ImageBitmap? {
        if (iconPackPackage.isNullOrBlank()) return null
        val key = cacheKey(iconPackPackage, materialBgColor)
        loadedPackIcons[key]?.get(componentKey)?.let { return it }
        readDiskIcon(key, componentKey)?.let { return it }
        val previousKeys = synchronized(cacheOrder) { cacheOrder.toList().asReversed() }
        return previousKeys.firstNotNullOfOrNull { previous ->
            if (previous.startsWith("$iconPackPackage#")) loadedPackIcons[previous]?.get(componentKey) else null
        }
    }

    fun resolveIcon(
        app: AppInfo,
        iconPackPackage: String?,
        materialBgColor: Int = 0
    ): ImageBitmap? {
        if (iconPackPackage.isNullOrBlank() ) return app.icon
        val key = cacheKey(iconPackPackage, materialBgColor)
        loadedPackIcons[key]?.get(app.componentKey)?.let { return it }
        // Pack is still warming up on cold start: serve from fast disk cache on frame 1 (no stock flash!)
        readDiskIcon(key, app.componentKey)?.let { return it }
        // Keep the previous themed icon visible while the new palette is prepared.
        val previousKeys = synchronized(cacheOrder) { cacheOrder.toList().asReversed() }
        previousKeys.firstNotNullOfOrNull { previous ->
            if (previous.startsWith("$iconPackPackage#")) loadedPackIcons[previous]?.get(app.componentKey) else null
        }?.let { return it }
        return if (loadedPackIcons.containsKey(key)) app.icon else null
    }

    private val customIconCache = android.util.LruCache<String, ImageBitmap>(64)
    private val parsedFilterCache = java.util.concurrent.ConcurrentHashMap<String, AppFilterData>()
    private val packDrawablesCache = java.util.concurrent.ConcurrentHashMap<String, List<String>>()

    fun trimMemory(aggressive: Boolean) {
        fastDiskMemCache.evictAll()
        parsedFilterCache.clear()
        packDrawablesCache.clear()
        if (aggressive) {
            customIconCache.evictAll()
            synchronized(cacheOrder) {
                while (cacheOrder.size > 1) {
                    val evicted = cacheOrder.removeFirst()
                    loadedPackIcons.remove(evicted)
                }
            }
        } else {
            customIconCache.trimToSize(32)
        }
    }

    fun getCachedCustomIcon(iconPackPackage: String, drawableName: String): ImageBitmap? {
        val key = "$iconPackPackage/$drawableName"
        customIconCache.get(key)?.let { return it }
        val fromDisk = readDiskIcon("__custom__$iconPackPackage", drawableName)
        if (fromDisk != null) {
            customIconCache.put(key, fromDisk)
        }
        return fromDisk
    }

    suspend fun loadCustomIcon(
        context: Context,
        iconPackPackage: String,
        drawableName: String
    ): ImageBitmap? {
        initDiskCache(context)
        val key = "$iconPackPackage/$drawableName"
        customIconCache.get(key)?.let { return it }
        return withContext(Dispatchers.IO) {
            val fromDisk = readDiskIcon("__custom__$iconPackPackage", drawableName)
            if (fromDisk != null) {
                customIconCache.put(key, fromDisk)
                return@withContext fromDisk
            }
            val rawBitmap = if (iconPackPackage == STOCK_PACK_SENTINEL) {
                runCatching {
                    val d = context.packageManager.getApplicationIcon(drawableName)
                    drawableToBitmap(d)
                }.getOrNull()
            } else {
                val res = runCatching {
                    context.packageManager.getResourcesForApplication(iconPackPackage)
                }.getOrNull() ?: return@withContext null
                loadBitmapFromPack(res, iconPackPackage, drawableName)
            }
            if (rawBitmap != null) {
                val bmp = rawBitmap.asImageBitmap()
                customIconCache.put(key, bmp)
                writeDiskIcon("__custom__$iconPackPackage", drawableName, rawBitmap)
                bmp
            } else {
                null
            }
        }
    }

    private fun getOrParseAppFilter(context: Context, iconPackPackage: String): AppFilterData? {
        parsedFilterCache[iconPackPackage]?.let { return it }
        val res = runCatching {
            context.packageManager.getResourcesForApplication(iconPackPackage)
        }.getOrNull() ?: return null
        val parsed = parseAppFilter(res, iconPackPackage)
        parsedFilterCache[iconPackPackage] = parsed
        return parsed
    }

    suspend fun listPackDrawables(
        context: Context,
        iconPackPackage: String
    ): List<String> {
        packDrawablesCache[iconPackPackage]?.let { return it }
        return withContext(Dispatchers.IO) {
            val filterData = getOrParseAppFilter(context, iconPackPackage) ?: return@withContext emptyList()
            val list = filterData.components.values
                .asSequence()
                .filter { it.isNotBlank() && it.first().isLetter() }
                .distinct()
                .sorted()
                .toList()
            packDrawablesCache[iconPackPackage] = list
            list
        }
    }

    suspend fun listStockIcons(context: Context): List<StockIconEntry> = withContext(Dispatchers.IO) {
        val existing = AppRepository.apps.value
        if (existing.isNotEmpty()) {
            return@withContext existing
                .distinctBy { it.packageName }
                .map { StockIconEntry(packageName = it.packageName, label = it.label) }
                .sortedBy { it.label.lowercase() }
        }
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val resolved = runCatching { pm.queryIntentActivities(intent, 0) }.getOrDefault(emptyList())
        resolved
            .mapNotNull { info ->
                val pkg = info.activityInfo?.packageName ?: return@mapNotNull null
                val label = info.loadLabel(pm).toString()
                StockIconEntry(packageName = pkg, label = label)
            }
            .distinctBy { it.packageName }
            .sortedBy { it.label.lowercase() }
    }

    suspend fun findSuggestionsAcrossPacks(
        context: Context,
        appLabel: String,
        packageName: String,
        stockPackLabel: String,
        maxPerPack: Int = 2,
        maxTotal: Int = 16
    ): List<IconSuggestion> = withContext(Dispatchers.IO) {
        val results = mutableListOf<IconSuggestion>()
        val seen = HashSet<String>()

        // 1. Always include the app's own stock icon first
        val stockBmp = loadCustomIcon(context, STOCK_PACK_SENTINEL, packageName)
        if (stockBmp != null) {
            seen.add("$STOCK_PACK_SENTINEL/$packageName")
            results.add(
                IconSuggestion(
                    packPackage = STOCK_PACK_SENTINEL,
                    packLabel = stockPackLabel,
                    drawableName = packageName,
                    icon = stockBmp
                )
            )
        }

        // Build normalized search tokens from label and package name
        val stopWords = setOf("com", "org", "net", "io", "app", "android", "free", "pro", "lite", "beta", "the", "for", "and")
        val rawTokens = linkedSetOf<String>()
        val joinedLabel = appLabel.lowercase().replace(Regex("[^a-z0-9]"), "")
        if (joinedLabel.length >= 2) rawTokens.add(joinedLabel)
        appLabel.lowercase()
            .split(Regex("[^a-z0-9]+"))
            .filter { it.length >= 2 && it !in stopWords }
            .forEach { rawTokens.add(it) }
        packageName.lowercase()
            .split('.')
            .filter { it.length >= 3 && it !in stopWords }
            .forEach { rawTokens.add(it) }

        val packs = _installedPacks.value
        for (pack in packs) {
            if (results.size >= maxTotal) break
            val filterData = getOrParseAppFilter(context, pack.packageName) ?: continue
            val candidates = linkedSetOf<String>()

            // Exact package mapping from appfilter.xml first
            val exactDrawable = filterData.packages[packageName]
                ?: filterData.packages[packageName.lowercase()]
            if (!exactDrawable.isNullOrBlank()) {
                candidates.add(exactDrawable)
            }

            if (rawTokens.isNotEmpty()) {
                val allDrawables = filterData.components.values
                    .asSequence()
                    .filter { it.isNotBlank() }
                    .distinct()
                    .toList()

                val scored = allDrawables.mapNotNull { name ->
                    val norm = name.lowercase().replace("_", "")
                    var bestScore = Int.MAX_VALUE
                    for (token in rawTokens) {
                        val score = when {
                            norm == token -> 0
                            norm.startsWith(token) -> 1
                            norm.contains(token) -> 2
                            else -> Int.MAX_VALUE
                        }
                        if (score < bestScore) bestScore = score
                    }
                    if (bestScore < Int.MAX_VALUE) bestScore to name else null
                }.sortedWith(compareBy<Pair<Int, String>> { it.first }.thenBy { it.second.length })

                for ((_, drawableName) in scored) {
                    if (candidates.size >= maxPerPack) break
                    candidates.add(drawableName)
                }
            }

            for (drawableName in candidates) {
                if (results.size >= maxTotal) break
                val key = "${pack.packageName}/$drawableName"
                if (!seen.add(key)) continue
                val bmp = loadCustomIcon(context, pack.packageName, drawableName) ?: continue
                results.add(
                    IconSuggestion(
                        packPackage = pack.packageName,
                        packLabel = pack.label,
                        drawableName = drawableName,
                        icon = bmp
                    )
                )
            }
        }
        results
    }

    private fun detectPackStyle(samples: List<Bitmap>): PackStyle {
        if (samples.isEmpty()) return PackStyle(PackShape.ROUNDED_SQUARE, null, null)

        var circleVotes = 0
        var squareVotes = 0
        val edgeColors = mutableListOf<Int>()
        val centerColors = mutableListOf<Int>()

        for (bmp in samples) {
            val w = bmp.width
            val h = bmp.height
            if (w < 16 || h < 16) continue

            // Check diagonal corner (18% from edge) vs cardinal top-center (50%, 10%)
            val diagAlpha = Color.alpha(bmp.getPixel((w * 0.14f).toInt(), (h * 0.14f).toInt()))
            val cardinalPixel = bmp.getPixel(w / 2, (h * 0.10f).toInt())
            val cardinalAlpha = Color.alpha(cardinalPixel)

            if (diagAlpha < 40 && cardinalAlpha > 180) {
                circleVotes++
            } else if (cardinalAlpha > 180) {
                squareVotes++
            }

            if (cardinalAlpha > 200) {
                edgeColors.add(cardinalPixel)
            }
            val centerPixel = bmp.getPixel(w / 2, h / 2)
            if (Color.alpha(centerPixel) > 200 && centerPixel != cardinalPixel) {
                centerColors.add(centerPixel)
            }
        }

        val shape = if (circleVotes >= squareVotes && circleVotes > 0) {
            PackShape.CIRCLE
        } else {
            PackShape.ROUNDED_SQUARE
        }

        // Detect if the pack uses a consistent background color (like Pix Material)
        val uniformBg = findDominantSimilarColor(edgeColors)
        val accentTint = if (uniformBg != null) {
            centerColors.firstOrNull { !colorsSimilar(it, uniformBg, 45) }
        } else {
            null
        }

        return PackStyle(shape = shape, uniformBgColor = uniformBg, accentTintColor = accentTint)
    }

    private fun findDominantSimilarColor(colors: List<Int>): Int? {
        if (colors.size < 4) return null
        val first = colors.first()
        val matching = colors.count { colorsSimilar(it, first, 40) }
        return if (matching >= colors.size * 0.6f) first else null
    }

    private fun colorsSimilar(a: Int, b: Int, tolerance: Int): Boolean {
        return abs(Color.red(a) - Color.red(b)) <= tolerance &&
            abs(Color.green(a) - Color.green(b)) <= tolerance &&
            abs(Color.blue(a) - Color.blue(b)) <= tolerance
    }

    private fun composeAdaptiveFallback(
        pm: PackageManager,
        app: AppInfo,
        base: Bitmap,
        style: PackStyle,
        materialBgColor: Int,
        materialTintColor: Int,
        applyTint: Boolean = true
    ): Bitmap {
        val result = Bitmap.createBitmap(ICON_SIZE_PX, ICON_SIZE_PX, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(result)
        val path = buildShapePath(style.shape)
        canvas.clipPath(path)

        val bgColor = style.uniformBgColor ?: materialBgColor
        val tintColor = style.accentTintColor ?: materialTintColor
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = bgColor }
        canvas.drawRect(0f, 0f, ICON_SIZE_PX.toFloat(), ICON_SIZE_PX.toFloat(), bgPaint)

        val appDrawable = runCatching {
            pm.getActivityIcon(android.content.ComponentName(app.packageName, app.activityName))
        }.getOrElse { runCatching { pm.getApplicationIcon(app.packageName) }.getOrNull() }

        // 1. Android 13+ native monochrome adaptive layer
        if (applyTint && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            appDrawable is AdaptiveIconDrawable &&
            appDrawable.monochrome != null
        ) {
            val mono = appDrawable.monochrome!!
            mono.colorFilter = PorterDuffColorFilter(tintColor, PorterDuff.Mode.SRC_IN)
            val pad = (ICON_SIZE_PX * 0.14f).toInt()
            mono.setBounds(pad, pad, ICON_SIZE_PX - pad, ICON_SIZE_PX - pad)
            mono.draw(canvas)
            return result
        }

        // 2. AdaptiveIconDrawable without monochrome: tint its foreground with Material/Pack tint
        if (appDrawable is AdaptiveIconDrawable && appDrawable.foreground != null) {
            val fg = appDrawable.foreground!!
            val fgBitmap = drawableToBitmap(fg)
            val tintedPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
                if (applyTint) colorFilter = createMonochromeTintFilter(tintColor)
            }
            val inset = -ICON_SIZE_PX * 0.10f
            canvas.drawBitmap(
                fgBitmap,
                null,
                RectF(inset, inset, ICON_SIZE_PX - inset, ICON_SIZE_PX - inset),
                tintedPaint
            )
            return result
        }

        // 3. Legacy icon fallback: grayscale + Material/Pack tint inside the themed plate
        val tintedPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            if (applyTint) colorFilter = createMonochromeTintFilter(tintColor)
        }
        val inset = ICON_SIZE_PX * 0.16f
        canvas.drawBitmap(
            base,
            null,
            RectF(inset, inset, ICON_SIZE_PX - inset, ICON_SIZE_PX - inset),
            tintedPaint
        )
        return result
    }

    private fun createMonochromeTintFilter(tintColor: Int): ColorMatrixColorFilter {
        val r = Color.red(tintColor) / 255f
        val g = Color.green(tintColor) / 255f
        val b = Color.blue(tintColor) / 255f
        // Convert RGB to luminance and tint toward (r, g, b)
        val matrix = ColorMatrix(
            floatArrayOf(
                0.299f * r, 0.587f * r, 0.114f * r, 0f, r * 40f,
                0.299f * g, 0.587f * g, 0.114f * g, 0f, g * 40f,
                0.299f * b, 0.587f * b, 0.114f * b, 0f, b * 40f,
                0f, 0f, 0f, 1f, 0f
            )
        )
        return ColorMatrixColorFilter(matrix)
    }

    private fun buildShapePath(shape: PackShape): Path {
        return Path().apply {
            when (shape) {
                PackShape.CIRCLE -> {
                    val half = ICON_SIZE_PX / 2f
                    addCircle(half, half, half - 3f, Path.Direction.CW)
                }
                PackShape.ROUNDED_SQUARE -> {
                    val r = ICON_SIZE_PX * 0.24f
                    addRoundRect(
                        RectF(4f, 4f, ICON_SIZE_PX - 4f, ICON_SIZE_PX - 4f),
                        r,
                        r,
                        Path.Direction.CW
                    )
                }
            }
        }
    }

    private fun composePackMaskedIcon(
        base: Bitmap,
        back: Bitmap?,
        mask: Bitmap?,
        upon: Bitmap?,
        scaleFactor: Float,
        tintColor: Int?
    ): Bitmap {
        val result = Bitmap.createBitmap(ICON_SIZE_PX, ICON_SIZE_PX, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(result)
        val fullRect = Rect(0, 0, ICON_SIZE_PX, ICON_SIZE_PX)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        val tintedIconPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            colorFilter = tintColor?.let { createMonochromeTintFilter(it) }
        }

        if (back != null) {
            canvas.drawBitmap(back, null, fullRect, paint)
        }

        val iconLayer = Bitmap.createBitmap(ICON_SIZE_PX, ICON_SIZE_PX, Bitmap.Config.ARGB_8888)
        val layerCanvas = Canvas(iconLayer)
        val effectiveScale = scaleFactor.coerceIn(0.45f, 1.0f)
        val scaledSize = ICON_SIZE_PX * effectiveScale
        val inset = (ICON_SIZE_PX - scaledSize) / 2f
        val dstRect = RectF(inset, inset, inset + scaledSize, inset + scaledSize)
        layerCanvas.drawBitmap(base, null, dstRect, tintedIconPaint)

        if (mask != null) {
            val maskPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
                xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_OUT)
            }
            layerCanvas.drawBitmap(mask, null, fullRect, maskPaint)
        }

        canvas.drawBitmap(iconLayer, 0f, 0f, paint)
        iconLayer.recycle()

        if (upon != null) {
            canvas.drawBitmap(upon, null, fullRect, paint)
        }
        return result
    }

    internal fun parseAppFilterXml(xml: String): AppFilterData {
        val components = HashMap<String, String>()
        val packages = HashMap<String, String>()
        val backs = mutableListOf<String>()
        val masks = mutableListOf<String>()
        val upons = mutableListOf<String>()
        var scaleFactor = 0.75f

        val factory = javax.xml.parsers.DocumentBuilderFactory.newInstance()
        val doc = factory.newDocumentBuilder().parse(org.xml.sax.InputSource(java.io.StringReader(xml)))
        val nodes = doc.getElementsByTagName("*")
        for (idx in 0 until nodes.length) {
            val el = nodes.item(idx) as? org.w3c.dom.Element ?: continue
            when (el.tagName) {
                "item" -> {
                    val component = el.getAttribute("component")
                    val drawable = el.getAttribute("drawable")
                    if (component.isNotBlank() && drawable.isNotBlank()) {
                        components[component] = drawable
                        components[component.lowercase()] = drawable
                        val pkg = extractPackageFromComponent(component)
                        if (pkg != null) {
                            packages.putIfAbsent(pkg, drawable)
                            packages.putIfAbsent(pkg.lowercase(), drawable)
                        }
                    }
                }
                "iconback" -> {
                    val attrs = el.attributes
                    for (i in 0 until attrs.length) {
                        val v = attrs.item(i)?.nodeValue
                        if (!v.isNullOrBlank()) backs.add(v)
                    }
                }
                "iconmask" -> {
                    val attrs = el.attributes
                    for (i in 0 until attrs.length) {
                        val v = attrs.item(i)?.nodeValue
                        if (!v.isNullOrBlank()) masks.add(v)
                    }
                }
                "iconupon" -> {
                    val attrs = el.attributes
                    for (i in 0 until attrs.length) {
                        val v = attrs.item(i)?.nodeValue
                        if (!v.isNullOrBlank()) upons.add(v)
                    }
                }
                "scale" -> {
                    el.getAttribute("factor").toFloatOrNull()?.let { scaleFactor = it }
                }
            }
        }
        return AppFilterData(components, packages, backs, masks, upons, scaleFactor)
    }

    internal fun parseAppFilterFromParser(parser: XmlPullParser): AppFilterData {
        val components = HashMap<String, String>()
        val packages = HashMap<String, String>()
        val backs = mutableListOf<String>()
        val masks = mutableListOf<String>()
        val upons = mutableListOf<String>()
        var scaleFactor = 0.75f

        var eventType = parser.eventType
        while (eventType != XmlPullParser.END_DOCUMENT) {
            if (eventType == XmlPullParser.START_TAG) {
                when (parser.name) {
                    "item" -> {
                        val component = parser.getAttributeValue(null, "component")
                        val drawable = parser.getAttributeValue(null, "drawable")
                        if (!component.isNullOrBlank() && !drawable.isNullOrBlank()) {
                            components[component] = drawable
                            components[component.lowercase()] = drawable
                            val pkg = extractPackageFromComponent(component)
                            if (pkg != null) {
                                packages.putIfAbsent(pkg, drawable)
                                packages.putIfAbsent(pkg.lowercase(), drawable)
                            }
                        }
                    }
                    "iconback" -> {
                        for (i in 0 until parser.attributeCount) {
                            val v = parser.getAttributeValue(i)
                            if (!v.isNullOrBlank()) backs.add(v)
                        }
                    }
                    "iconmask" -> {
                        for (i in 0 until parser.attributeCount) {
                            val v = parser.getAttributeValue(i)
                            if (!v.isNullOrBlank()) masks.add(v)
                        }
                    }
                    "iconupon" -> {
                        for (i in 0 until parser.attributeCount) {
                            val v = parser.getAttributeValue(i)
                            if (!v.isNullOrBlank()) upons.add(v)
                        }
                    }
                    "scale" -> {
                        val factor = parser.getAttributeValue(null, "factor")?.toFloatOrNull()
                        if (factor != null) scaleFactor = factor
                    }
                }
            }
            eventType = parser.next()
        }
        return AppFilterData(components, packages, backs, masks, upons, scaleFactor)
    }

    @SuppressLint("DiscouragedApi")
    private fun parseAppFilter(res: Resources, packageName: String): AppFilterData {
        val xmlId = res.getIdentifier("appfilter", "xml", packageName)
        if (xmlId != 0) {
            val parsed = runCatching { parseAppFilterFromParser(res.getXml(xmlId)) }.getOrNull()
            if (parsed != null && parsed.components.isNotEmpty()) return parsed
        }
        return runCatching {
            res.assets.open("appfilter.xml").use { stream ->
                val parser = XmlPullParserFactory.newInstance().newPullParser()
                parser.setInput(stream, "UTF-8")
                parseAppFilterFromParser(parser)
            }
        }.getOrElse { AppFilterData(emptyMap(), emptyMap(), emptyList(), emptyList(), emptyList(), 0.75f) }
    }

    internal fun extractPackageFromComponent(component: String): String? {
        val start = component.indexOf('{')
        val slash = component.indexOf('/')
        if (start == -1 || slash <= start + 1) return null
        return component.substring(start + 1, slash)
    }

    @SuppressLint("DiscouragedApi")
    private fun loadBitmapFromPack(
        res: Resources,
        packageName: String,
        drawableName: String
    ): Bitmap? {
        val cleanName = drawableName.substringBeforeLast('.')
        val id = res.getIdentifier(cleanName, "drawable", packageName)
        if (id == 0) return null
        val drawable = runCatching { res.getDrawable(id, null) }.getOrNull() ?: return null
        return drawableToBitmap(drawable)
    }

    private fun drawableToBitmap(drawable: Drawable): Bitmap {
        if (drawable is BitmapDrawable && drawable.bitmap != null) {
            val src = drawable.bitmap
            if (src.width == ICON_SIZE_PX && src.height == ICON_SIZE_PX) return src
            return Bitmap.createScaledBitmap(src, ICON_SIZE_PX, ICON_SIZE_PX, true)
        }
        val bitmap = Bitmap.createBitmap(ICON_SIZE_PX, ICON_SIZE_PX, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, canvas.width, canvas.height)
        drawable.draw(canvas)
        return bitmap
    }
}
