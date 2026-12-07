package com.pocketlauncher.data

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.Canvas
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

private enum class PackShape {
    CIRCLE,
    ROUNDED_SQUARE
}

private data class PackStyle(
    val shape: PackShape,
    val uniformBgColor: Int?,
    val accentTintColor: Int?
)

private data class AppFilterData(
    val components: Map<String, String>,
    val packages: Map<String, String>,
    val iconBacks: List<String>,
    val iconMasks: List<String>,
    val iconUpons: List<String>,
    val scaleFactor: Float
)

object IconPackManager {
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
    private val cacheOrder = ArrayDeque<String>()
    private val loadMutex = Mutex()
    private val _packVersion = MutableStateFlow(0)
    val packVersion: StateFlow<Int> = _packVersion.asStateFlow()

    private fun cacheKey(iconPackPackage: String, materialBgColor: Int): String =
        "$iconPackPackage#$materialBgColor"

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
        if (iconPackPackage.isNullOrBlank()) return
        val key = cacheKey(iconPackPackage, materialBgColor)
        val fastExisting = loadedPackIcons[key]
        if (fastExisting != null && apps.all { it.componentKey in fastExisting }) return

        loadMutex.withLock {
            val existing = loadedPackIcons[key]
            if (existing != null && apps.all { it.componentKey in existing }) return

            withContext(Dispatchers.IO) {
                val pm = context.packageManager
                val res = runCatching { pm.getResourcesForApplication(iconPackPackage) }.getOrNull()
                    ?: return@withContext

                val filterData = parseAppFilter(res, iconPackPackage)
                val backBitmaps = filterData.iconBacks.mapNotNull {
                    loadBitmapFromPack(res, iconPackPackage, it)
                }
                val maskBitmap = filterData.iconMasks.firstNotNullOfOrNull {
                    loadBitmapFromPack(res, iconPackPackage, it)
                }
                val uponBitmap = filterData.iconUpons.firstNotNullOfOrNull {
                    loadBitmapFromPack(res, iconPackPackage, it)
                }
                val hasMasking = backBitmaps.isNotEmpty() || maskBitmap != null || uponBitmap != null

                val resolved = HashMap<String, ImageBitmap>(apps.size)
                val unthemedApps = mutableListOf<AppInfo>()
                val sampleBitmaps = mutableListOf<Bitmap>()

                for (app in apps) {
                    val already = existing?.get(app.componentKey)
                    if (already != null) {
                        resolved[app.componentKey] = already
                        if (sampleBitmaps.size < 16) sampleBitmaps.add(already.asAndroidBitmap())
                        continue
                    }

                    val compKey = "ComponentInfo{${app.packageName}/${app.activityName}}"
                    val drawableName = filterData.components[compKey]
                        ?: filterData.components[compKey.lowercase()]
                        ?: filterData.packages[app.packageName]
                        ?: filterData.packages[app.packageName.lowercase()]

                    val themed = if (drawableName != null) {
                        loadBitmapFromPack(res, iconPackPackage, drawableName)
                    } else {
                        null
                    }

                    if (themed != null) {
                        resolved[app.componentKey] = themed.asImageBitmap()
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
                            backBitmaps[abs(app.packageName.hashCode()) % backBitmaps.size]
                        } else {
                            null
                        }
                        composePackMaskedIcon(
                            base = baseBitmap,
                            back = back,
                            mask = maskBitmap,
                            upon = uponBitmap,
                            scaleFactor = filterData.scaleFactor,
                            tintColor = materialTintColor
                        )
                    } else {
                        composeAdaptiveFallback(
                            pm = pm,
                            app = app,
                            base = baseBitmap,
                            style = detectedStyle,
                            materialBgColor = materialBgColor,
                            materialTintColor = materialTintColor
                        )
                    }
                    resolved[app.componentKey] = adapted.asImageBitmap()
                }

                putCachedPack(key, resolved)
                _packVersion.value = _packVersion.value + 1
            }
        }
    }

    fun resolveIcon(
        app: AppInfo,
        iconPackPackage: String?,
        materialBgColor: Int = 0
    ): ImageBitmap? {
        if (iconPackPackage.isNullOrBlank()) return app.icon
        val key = cacheKey(iconPackPackage, materialBgColor)
        return loadedPackIcons[key]?.get(app.componentKey) ?: app.icon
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
        materialTintColor: Int
    ): Bitmap {
        val result = Bitmap.createBitmap(ICON_SIZE_PX, ICON_SIZE_PX, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(result)
        val path = buildShapePath(style.shape)
        canvas.clipPath(path)

        val bgColor = style.uniformBgColor ?: materialBgColor
        val tintColor = style.accentTintColor ?: materialTintColor
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = bgColor }
        canvas.drawRect(0f, 0f, ICON_SIZE_PX.toFloat(), ICON_SIZE_PX.toFloat(), bgPaint)

        val appDrawable = runCatching { pm.getApplicationIcon(app.packageName) }.getOrNull()

        // 1. Android 13+ native monochrome adaptive layer
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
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
                colorFilter = createMonochromeTintFilter(tintColor)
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
            colorFilter = createMonochromeTintFilter(tintColor)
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
        tintColor: Int
    ): Bitmap {
        val result = Bitmap.createBitmap(ICON_SIZE_PX, ICON_SIZE_PX, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(result)
        val fullRect = Rect(0, 0, ICON_SIZE_PX, ICON_SIZE_PX)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        val tintedIconPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            colorFilter = createMonochromeTintFilter(tintColor)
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

    @SuppressLint("DiscouragedApi")
    private fun parseAppFilter(res: Resources, packageName: String): AppFilterData {
        val components = HashMap<String, String>()
        val packages = HashMap<String, String>()
        val backs = mutableListOf<String>()
        val masks = mutableListOf<String>()
        val upons = mutableListOf<String>()
        var scaleFactor = 0.75f

        fun parse(parser: XmlPullParser) {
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
        }

        val xmlId = res.getIdentifier("appfilter", "xml", packageName)
        if (xmlId != 0) {
            runCatching { parse(res.getXml(xmlId)) }
        }
        if (components.isEmpty()) {
            runCatching {
                res.assets.open("appfilter.xml").use { stream ->
                    val parser = XmlPullParserFactory.newInstance().newPullParser()
                    parser.setInput(stream, "UTF-8")
                    parse(parser)
                }
            }
        }
        return AppFilterData(components, packages, backs, masks, upons, scaleFactor)
    }

    private fun extractPackageFromComponent(component: String): String? {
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
