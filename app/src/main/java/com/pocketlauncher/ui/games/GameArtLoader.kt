package com.pocketlauncher.ui.games

import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.LruCache
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import com.pocketlauncher.data.games.GameEntry
import com.pocketlauncher.data.games.GameSystem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

internal object GameArtCache {
    private val maxKb: Int = (Runtime.getRuntime().maxMemory() / 1024L / 12L)
        .toInt()
        .coerceIn(16 * 1024, 48 * 1024)

    private val cache = object : LruCache<String, ImageBitmap>(maxKb) {
        override fun sizeOf(key: String, value: ImageBitmap): Int {
            return ((value.width * value.height * 4) / 1024).coerceAtLeast(1)
        }
    }

    fun get(key: String): ImageBitmap? = cache.get(key)
    fun put(key: String, bitmap: ImageBitmap) {
        cache.put(key, bitmap)
    }
    fun trimToFraction(fraction: Float) {
        val targetKb = (maxKb * fraction.coerceIn(0f, 1f)).toInt().coerceAtLeast(0)
        cache.trimToSize(targetKb)
    }
    fun evictUri(uri: String?) {
        if (uri.isNullOrBlank()) return
        val prefix = "$uri@"
        cache.snapshot().keys.forEach { key ->
            if (key == uri || key.startsWith(prefix)) {
                cache.remove(key)
            }
        }
    }
    fun evictUris(uris: Iterable<String?>) {
        val prefixes = uris.mapNotNull { it?.takeIf { s -> s.isNotBlank() } }.distinct()
        if (prefixes.isEmpty()) return
        cache.snapshot().keys.forEach { key ->
            if (prefixes.any { u -> key == u || key.startsWith("$u@") }) {
                cache.remove(key)
            }
        }
    }
    fun evictForGame(game: GameEntry) {
        evictUris(
            listOf(
                game.coverUri,
                game.backcoverUri,
                game.screenshotUri,
                game.marqueeUri,
                game.fanartUri,
                game.titlescreenUri,
                game.physicalMediaUri,
                game.box3dUri,
                game.miximageUri
            )
        )
    }
    fun clear() {
        cache.evictAll()
        packageIconCache.evictAll()
    }
}

@Composable
internal fun GameSystemBadgeMini(
    system: GameSystem,
    size: Dp = 28.dp,
    highlighted: Boolean = false
) {
    val colors = MaterialTheme.colorScheme
    val container = if (highlighted) colors.primaryContainer else colors.surfaceContainerHighest
    val content = if (highlighted) colors.onPrimaryContainer else colors.onSurfaceVariant
    val border = if (highlighted) colors.primary.copy(alpha = 0.55f) else colors.outlineVariant.copy(alpha = 0.7f)
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = container,
        border = BorderStroke(1.dp, border),
        modifier = Modifier.size(size)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = system.shortCode,
                fontSize = if (system.shortCode.length >= 4) 8.sp else 9.sp,
                fontWeight = FontWeight.Bold,
                color = content,
                maxLines = 1
            )
        }
    }
}

private suspend fun loadUriImageBitmap(
    context: Context,
    uriString: String,
    maxDimension: Int
): ImageBitmap? = withContext(Dispatchers.IO) {
    val cacheKey = "$uriString@$maxDimension"
    GameArtCache.get(cacheKey)?.let { return@withContext it }
    runCatching {
        if (uriString.startsWith("https://")) {
            val diskFile = httpArtDiskCacheFile(context, uriString)
            val bytes = if (diskFile.isFile && diskFile.length() > 0L) {
                runCatching { diskFile.readBytes() }.getOrNull()
            } else {
                val conn = (URL(uriString).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 8_000
                    readTimeout = 10_000
                    instanceFollowRedirects = true
                }
                val fetched = try {
                    val maxImgBytes = 8 * 1024 * 1024
                    if (conn.responseCode in 200..299 && conn.contentLengthLong <= maxImgBytes) {
                        conn.inputStream.use { stream ->
                            val out = java.io.ByteArrayOutputStream()
                            val buf = ByteArray(8 * 1024)
                            var total = 0
                            while (true) {
                                val n = stream.read(buf)
                                if (n <= 0) break
                                total += n
                                if (total > maxImgBytes) return@use null
                                out.write(buf, 0, n)
                            }
                            out.toByteArray()
                        }
                    } else null
                } finally {
                    conn.disconnect()
                }
                if (fetched != null) {
                    runCatching {
                        diskFile.parentFile?.mkdirs()
                        diskFile.writeBytes(fetched)
                    }
                }
                fetched
            } ?: return@withContext null
            val bmp = decodeSampledBytes(bytes, maxDimension) ?: return@withContext null
            val img = bmp.asImageBitmap()
            GameArtCache.put(cacheKey, img)
            return@withContext img
        }

        val uri = Uri.parse(uriString)
        val isSvg = uriString.lowercase().endsWith(".svg") ||
            runCatching { context.contentResolver.getType(uri)?.contains("svg", ignoreCase = true) == true }.getOrDefault(false)
        if (isSvg) {
            val bmp = decodeSvgUri(context, uri, maxDimension) ?: return@withContext null
            val img = bmp.asImageBitmap()
            GameArtCache.put(cacheKey, img)
            return@withContext img
        }
        if (uri.scheme == "file" && uri.path != null) {
            val file = File(uri.path!!)
            if (!file.isFile) return@withContext null
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, bounds)
            val opts = BitmapFactory.Options().apply {
                inSampleSize = computeSampleSize(bounds.outWidth, bounds.outHeight, maxDimension)
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val bmp = BitmapFactory.decodeFile(file.absolutePath, opts) ?: return@withContext null
            val img = bmp.asImageBitmap()
            GameArtCache.put(cacheKey, img)
            return@withContext img
        }

        // Single-pass SAF decode via Android 12+ ImageDecoder (avoids opening InputStream twice)
        val bmp = runCatching {
            val source = android.graphics.ImageDecoder.createSource(context.contentResolver, uri)
            android.graphics.ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                decoder.allocator = android.graphics.ImageDecoder.ALLOCATOR_SOFTWARE
                val w = info.size.width
                val h = info.size.height
                val largest = maxOf(w, h)
                if (largest > maxDimension && maxDimension > 0) {
                    val scale = maxDimension.toFloat() / largest.toFloat()
                    decoder.setTargetSize(
                        (w * scale).toInt().coerceAtLeast(1),
                        (h * scale).toInt().coerceAtLeast(1)
                    )
                }
            }
        }.getOrNull() ?: run {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, bounds)
            }
            val opts = BitmapFactory.Options().apply {
                inSampleSize = computeSampleSize(bounds.outWidth, bounds.outHeight, maxDimension)
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, opts)
            }
        } ?: return@withContext null
        val img = bmp.asImageBitmap()
        GameArtCache.put(cacheKey, img)
        img
    }.getOrNull()
}

private fun httpArtDiskCacheFile(context: Context, url: String): File {
    val digest = java.security.MessageDigest.getInstance("SHA-256")
        .digest(url.toByteArray(Charsets.UTF_8))
        .joinToString("") { "%02x".format(it) }
    return File(File(context.cacheDir, "art_http_cache"), "$digest.img")
}

private fun decodeSvgUri(context: Context, uri: Uri, maxDimension: Int): Bitmap? = runCatching {
    val svg = when {
        uri.scheme == "asset" -> {
            val assetPath = uri.toString().removePrefix("asset://")
            context.assets.open(assetPath).use { com.caverock.androidsvg.SVG.getFromInputStream(it) }
        }
        uri.scheme == "file" && uri.path != null -> {
            File(uri.path!!).inputStream().use { com.caverock.androidsvg.SVG.getFromInputStream(it) }
        }
        else -> {
            context.contentResolver.openInputStream(uri)?.use { com.caverock.androidsvg.SVG.getFromInputStream(it) }
        }
    } ?: return null
    val docW = svg.documentWidth.takeIf { it > 0f } ?: svg.documentViewBox?.width()?.takeIf { it > 0f } ?: maxDimension.toFloat()
    val docH = svg.documentHeight.takeIf { it > 0f } ?: svg.documentViewBox?.height()?.takeIf { it > 0f } ?: (maxDimension * 0.5f)
    if (svg.documentViewBox == null) {
        svg.setDocumentViewBox(0f, 0f, docW, docH)
    }
    val scale = maxDimension.toFloat() / maxOf(docW, docH)
    val outW = (docW * scale).toInt().coerceIn(32, maxDimension)
    val outH = (docH * scale).toInt().coerceIn(32, maxDimension)
    svg.documentWidth = outW.toFloat()
    svg.documentHeight = outH.toFloat()
    val bitmap = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
    val canvas = android.graphics.Canvas(bitmap)
    svg.renderToCanvas(canvas)
    bitmap
}.getOrNull()

private fun decodeSampledBytes(bytes: ByteArray, maxDimension: Int): Bitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
    val opts = BitmapFactory.Options().apply {
        inSampleSize = computeSampleSize(bounds.outWidth, bounds.outHeight, maxDimension)
        inPreferredConfig = Bitmap.Config.ARGB_8888
    }
    return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
}

private fun computeSampleSize(width: Int, height: Int, maxDimension: Int): Int {
    var sample = 1
    while (width / (sample * 2) >= maxDimension || height / (sample * 2) >= maxDimension) {
        sample *= 2
    }
    return sample
}

private suspend fun loadAndroidAppArt(
    context: Context,
    componentName: String
): ImageBitmap? = withContext(Dispatchers.IO) {
    val cacheKey = "android:$componentName"
    GameArtCache.get(cacheKey)?.let { return@withContext it }
    runCatching {
        val parts = componentName.split('/')
        if (parts.size != 2) return@withContext null
        val drawable = context.packageManager.getActivityIcon(ComponentName(parts[0], parts[1]))
        val img = drawable.toBitmap(192, 192).asImageBitmap()
        GameArtCache.put(cacheKey, img)
        img
    }.getOrNull()
}

@Composable
internal fun RemoteOrLocalImage(
    uriString: String?,
    contentDescription: String?,
    maxDimension: Int = 256,
    contentScale: ContentScale = ContentScale.Fit,
    showPlaceholder: Boolean = true,
    colorFilter: androidx.compose.ui.graphics.ColorFilter? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val cacheKey = uriString?.takeIf { it.isNotBlank() }?.let { "$it@$maxDimension" }
    var image by remember(cacheKey) { mutableStateOf(cacheKey?.let { GameArtCache.get(it) }) }
    var loadFinished by remember(cacheKey) { mutableStateOf(image != null || cacheKey == null) }

    LaunchedEffect(cacheKey) {
        if (image != null || cacheKey == null || uriString.isNullOrBlank()) {
            loadFinished = true
            return@LaunchedEffect
        }
        image = loadUriImageBitmap(context, uriString, maxDimension)
        loadFinished = true
    }

    if (image != null) {
        Image(
            bitmap = image!!,
            contentDescription = contentDescription,
            contentScale = contentScale,
            colorFilter = colorFilter,
            modifier = modifier
        )
    } else if (showPlaceholder && loadFinished) {
        Box(
            modifier = modifier.background(MaterialTheme.colorScheme.surfaceContainerHighest),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.SportsEsports,
                contentDescription = contentDescription,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                modifier = Modifier.size(18.dp)
            )
        }
    } else {
        Box(modifier = modifier)
    }
}

@Composable
internal fun rememberLoadedArtBitmap(
    game: GameEntry,
    preferredUri: String? = game.coverUri,
    maxDimension: Int = 420
): ImageBitmap? {
    val context = LocalContext.current
    val cacheKey = when {
        !preferredUri.isNullOrBlank() -> "$preferredUri@$maxDimension"
        !game.androidComponentName.isNullOrBlank() -> "android:${game.androidComponentName}"
        else -> null
    }
    var image by remember(cacheKey) { mutableStateOf(cacheKey?.let { GameArtCache.get(it) }) }

    LaunchedEffect(cacheKey) {
        if (image != null || cacheKey == null) return@LaunchedEffect
        image = if (!preferredUri.isNullOrBlank()) {
            loadUriImageBitmap(context, preferredUri, maxDimension)
        } else if (!game.androidComponentName.isNullOrBlank()) {
            loadAndroidAppArt(context, game.androidComponentName)
        } else null
    }
    return image
}

/**
 * Displays game artwork or a clean, minimalist Material 3 tonal placeholder
 * without repeating the game title or duplicating system badges.
 */
@Composable
internal fun GameArtImage(
    game: GameEntry,
    preferredUri: String? = game.coverUri,
    maxDimension: Int = 360,
    contentScale: ContentScale = ContentScale.Crop,
    colorFilter: androidx.compose.ui.graphics.ColorFilter? = null,
    showPlaceholder: Boolean = true,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val cacheKey = when {
        !preferredUri.isNullOrBlank() -> "$preferredUri@$maxDimension"
        !game.androidComponentName.isNullOrBlank() -> "android:${game.androidComponentName}"
        else -> null
    }
    var image by remember(cacheKey) { mutableStateOf(cacheKey?.let { GameArtCache.get(it) }) }
    var loadFinished by remember(cacheKey) { mutableStateOf(image != null || cacheKey == null) }

    LaunchedEffect(cacheKey) {
        if (image != null || cacheKey == null) {
            loadFinished = true
            return@LaunchedEffect
        }
        image = if (!preferredUri.isNullOrBlank()) {
            loadUriImageBitmap(context, preferredUri, maxDimension)
        } else if (!game.androidComponentName.isNullOrBlank()) {
            loadAndroidAppArt(context, game.androidComponentName)
        } else null
        loadFinished = true
    }

    if (image != null) {
        Image(
            bitmap = image!!,
            contentDescription = game.cleanTitle,
            contentScale = if (preferredUri.isNullOrBlank() && game.androidComponentName != null) {
                ContentScale.Fit
            } else {
                contentScale
            },
            colorFilter = colorFilter,
            modifier = modifier.then(
                if (preferredUri.isNullOrBlank() && game.androidComponentName != null) {
                    Modifier
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                        .padding(16.dp)
                } else {
                    Modifier
                }
            )
        )
    } else if (showPlaceholder && loadFinished) {
        val colors = MaterialTheme.colorScheme
        val system = GameSystem.fromId(game.systemId)
        Box(
            modifier = modifier.background(
                Brush.linearGradient(
                    listOf(
                        colors.surfaceContainerHigh,
                        colors.surfaceContainerHighest
                    )
                )
            ),
            contentAlignment = Alignment.Center
        ) {
            if (system != null) {
                Text(
                    text = system.shortCode,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = colors.onSurfaceVariant.copy(alpha = 0.24f),
                    maxLines = 1
                )
            } else {
                Icon(
                    imageVector = Icons.Rounded.SportsEsports,
                    contentDescription = null,
                    tint = colors.onSurfaceVariant.copy(alpha = 0.28f),
                    modifier = Modifier.size(36.dp)
                )
            }
        }
    }
}

private val packageIconCache = LruCache<String, ImageBitmap>(48)

@Composable
internal fun rememberPackageIconBitmap(
    packageName: String?,
    sizePx: Int = 48
): ImageBitmap? {
    val pkg = packageName?.takeIf { it.isNotBlank() } ?: return null
    val context = LocalContext.current
    val cacheKey = "$pkg@$sizePx"
    var icon by remember(cacheKey) { mutableStateOf(packageIconCache.get(cacheKey)) }
    LaunchedEffect(cacheKey) {
        if (icon != null) return@LaunchedEffect
        val loaded = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            runCatching {
                val drawable = context.packageManager.getApplicationIcon(pkg)
                drawable.toBitmap(sizePx, sizePx).asImageBitmap()
            }.getOrNull()
        }
        if (loaded != null) {
            packageIconCache.put(cacheKey, loaded)
            icon = loaded
        }
    }
    return icon
}
