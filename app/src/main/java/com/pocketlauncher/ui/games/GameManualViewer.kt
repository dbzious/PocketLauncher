package com.pocketlauncher.ui.games

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material.icons.rounded.ZoomOut
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.pocketlauncher.R
import com.pocketlauncher.data.games.GameEntry
import com.pocketlauncher.input.GamepadAction
import com.pocketlauncher.input.GamepadHint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File

private const val MANUAL_PREFS_NAME = "pocket_hub_manual_pages"

internal object ManualPageProgressStore {
    fun getLastPage(context: Context, gameId: String): Int =
        context.getSharedPreferences(MANUAL_PREFS_NAME, Context.MODE_PRIVATE)
            .getInt(gameId, 0)
            .coerceAtLeast(0)

    fun saveLastPage(context: Context, gameId: String, pageIndex: Int) {
        context.getSharedPreferences(MANUAL_PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putInt(gameId, pageIndex.coerceAtLeast(0))
            .apply()
    }
}

private class PdfManualSession(
    val pfd: ParcelFileDescriptor,
    val renderer: PdfRenderer
) {
    val mutex = Mutex()
    val pageCount: Int get() = renderer.pageCount

    suspend fun renderPage(index: Int, targetWidthPx: Int): ImageBitmap? = mutex.withLock {
        if (index !in 0 until renderer.pageCount) return@withLock null
        withContext(Dispatchers.IO) {
            runCatching {
                renderer.openPage(index).use { page ->
                    val w = targetWidthPx.coerceIn(480, 1600)
                    val ratio = if (page.width > 0) page.height.toFloat() / page.width.toFloat() else 1.41f
                    val h = (w * ratio).toInt().coerceIn(320, 2400)
                    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                    bmp.eraseColor(AndroidColor.WHITE)
                    page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    bmp.asImageBitmap()
                }
            }.getOrNull()
        }
    }

    fun close() {
        runCatching { renderer.close() }
        runCatching { pfd.close() }
    }
}

private fun openPdfSession(context: Context, uriString: String): PdfManualSession? = runCatching {
    val uri = Uri.parse(uriString)
    val pfd = when (uri.scheme) {
        "file" -> uri.path?.let { ParcelFileDescriptor.open(File(it), ParcelFileDescriptor.MODE_READ_ONLY) }
        else -> context.contentResolver.openFileDescriptor(uri, "r")
    } ?: return null
    val renderer = PdfRenderer(pfd)
    if (renderer.pageCount <= 0) {
        runCatching { renderer.close() }
        runCatching { pfd.close() }
        return null
    }
    PdfManualSession(pfd, renderer)
}.getOrNull()

/**
 * Full-screen inline PDF manual viewer powered by Android's native [PdfRenderer].
 * Renders inline inside the host screen (so in dual-screen mode it can open on the bottom
 * companion screen without interrupting the emulator running on the top screen).
 */
@Composable
internal fun GameManualViewerOverlay(
    game: GameEntry,
    manualUri: String,
    registerGamepad: Boolean = true,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme

    var session by remember(manualUri) { mutableStateOf<PdfManualSession?>(null) }
    var loadFailed by remember(manualUri) { mutableStateOf(false) }
    var pageIndex by remember(game.id, manualUri) {
        mutableIntStateOf(ManualPageProgressStore.getLastPage(context, game.id))
    }
    var currentBitmap by remember(manualUri) { mutableStateOf<ImageBitmap?>(null) }
    var renderingPage by remember(manualUri) { mutableStateOf(true) }
    var zoom by remember(manualUri) { mutableFloatStateOf(1f) }
    var pan by remember(manualUri) { mutableStateOf(Offset.Zero) }
    var showChrome by remember(manualUri) { mutableStateOf(true) }
    var swipeAccumX by remember(manualUri) { mutableFloatStateOf(0f) }

    LaunchedEffect(manualUri) {
        loadFailed = false
        renderingPage = true
        val opened = withContext(Dispatchers.IO) { openPdfSession(context, manualUri) }
        if (opened == null) {
            loadFailed = true
            renderingPage = false
        } else {
            session = opened
            if (pageIndex >= opened.pageCount) {
                pageIndex = (opened.pageCount - 1).coerceAtLeast(0)
            }
        }
    }

    DisposableEffect(manualUri) {
        onDispose {
            session?.close()
            session = null
        }
    }

    val totalPages = session?.pageCount ?: 0

    fun goToPage(next: Int) {
        val max = (totalPages - 1).coerceAtLeast(0)
        val clamped = next.coerceIn(0, max)
        if (clamped != pageIndex) {
            pageIndex = clamped
            zoom = 1f
            pan = Offset.Zero
            ManualPageProgressStore.saveLastPage(context, game.id, clamped)
        }
    }

    if (registerGamepad) {
        RegisterHubModalGamepad(
            hints = remember {
                listOf(
                    GamepadHint(GamepadAction.PREV_PAGE, R.string.manual_viewer_prev_next),
                    GamepadHint(GamepadAction.DPAD_UP, R.string.manual_viewer_pan_zoom),
                    GamepadHint(GamepadAction.BACK, R.string.gamepad_hint_close)
                )
            },
            dimAndBlurBackdrop = false
        ) { action ->
            when (action) {
                GamepadAction.PREV_PAGE -> {
                    goToPage(pageIndex - 1)
                    true
                }
                GamepadAction.NEXT_PAGE -> {
                    goToPage(pageIndex + 1)
                    true
                }
                GamepadAction.DPAD_LEFT -> {
                    if (zoom > 1.05f) pan = Offset(pan.x + 120f, pan.y)
                    else goToPage(pageIndex - 1)
                    true
                }
                GamepadAction.DPAD_RIGHT -> {
                    if (zoom > 1.05f) pan = Offset(pan.x - 120f, pan.y)
                    else goToPage(pageIndex + 1)
                    true
                }
                GamepadAction.DPAD_UP -> {
                    if (zoom > 1.05f) pan = Offset(pan.x, pan.y + 120f)
                    true
                }
                GamepadAction.DPAD_DOWN -> {
                    if (zoom > 1.05f) pan = Offset(pan.x, pan.y - 120f)
                    true
                }
                GamepadAction.ACTIVATE_PRIMARY -> {
                    zoom = if (zoom < 1.8f) 2f else 1f
                    if (zoom <= 1.05f) pan = Offset.Zero
                    true
                }
                GamepadAction.BACK -> {
                    onDismiss()
                    true
                }
                else -> true
            }
        }
    }

    BackHandler(enabled = true, onBack = onDismiss)

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .zIndex(70f)
            .background(Color(0xFF0E1015))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {}
            )
    ) {
        val targetWidthPx = remember(constraints.maxWidth) {
            (constraints.maxWidth * 1.35f).toInt().coerceIn(720, 1440)
        }
        LaunchedEffect(session, pageIndex, targetWidthPx) {
            val s = session ?: return@LaunchedEffect
            renderingPage = true
            val bmp = s.renderPage(pageIndex, targetWidthPx)
            currentBitmap = bmp
            renderingPage = false
            ManualPageProgressStore.saveLastPage(context, game.id, pageIndex)
        }

        // Main PDF page canvas with pinch-to-zoom, pan, double-tap zoom, and horizontal page swipe
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(pageIndex, totalPages) {
                    detectTapGestures(
                        onTap = { showChrome = !showChrome },
                        onDoubleTap = {
                            zoom = if (zoom < 1.8f) 2.2f else 1f
                            if (zoom <= 1.05f) pan = Offset.Zero
                        }
                    )
                }
                .pointerInput(pageIndex, totalPages) {
                    detectTransformGestures { _, panChange, zoomChange, _ ->
                        val nextZoom = (zoom * zoomChange).coerceIn(1f, 3.5f)
                        zoom = nextZoom
                        if (nextZoom > 1.05f) {
                            swipeAccumX = 0f
                            val maxPanX = (size.width * (nextZoom - 1f)) * 0.55f
                            val maxPanY = (size.height * (nextZoom - 1f)) * 0.55f
                            pan = Offset(
                                (pan.x + panChange.x).coerceIn(-maxPanX, maxPanX),
                                (pan.y + panChange.y).coerceIn(-maxPanY, maxPanY)
                            )
                        } else {
                            pan = Offset.Zero
                            swipeAccumX += panChange.x
                            if (swipeAccumX < -110f) {
                                swipeAccumX = 0f
                                goToPage(pageIndex + 1)
                            } else if (swipeAccumX > 110f) {
                                swipeAccumX = 0f
                                goToPage(pageIndex - 1)
                            }
                        }
                    }
                }
        ) {
            when {
                loadFailed -> {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(24.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MenuBook,
                            contentDescription = null,
                            tint = colors.error,
                            modifier = Modifier.size(40.dp)
                        )
                        Text(
                            text = stringResource(R.string.manual_viewer_open_failed),
                            style = MaterialTheme.typography.titleSmall,
                            color = Color.White
                        )
                    }
                }
                currentBitmap != null -> {
                    Image(
                        bitmap = currentBitmap!!,
                        contentDescription = stringResource(R.string.manual_viewer_page_fmt, pageIndex + 1, totalPages.coerceAtLeast(1)),
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 8.dp, vertical = 12.dp)
                            .graphicsLayer {
                                scaleX = zoom
                                scaleY = zoom
                                translationX = pan.x
                                translationY = pan.y
                            }
                    )
                }
                renderingPage -> {
                    CircularProgressIndicator(color = colors.primary)
                }
            }
        }

        // Top floating bar
        if (showChrome) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = Color(0xFF171922).copy(alpha = 0.88f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MenuBook,
                        contentDescription = null,
                        tint = colors.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = game.cleanTitle,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (totalPages > 0) {
                            Text(
                                text = stringResource(R.string.manual_viewer_page_fmt, pageIndex + 1, totalPages),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.72f)
                            )
                        }
                    }
                    IconButton(
                        onClick = {
                            zoom = (zoom - 0.5f).coerceAtLeast(1f)
                            if (zoom <= 1.05f) pan = Offset.Zero
                        },
                        enabled = zoom > 1.05f,
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(
                            Icons.Rounded.ZoomOut,
                            contentDescription = null,
                            tint = if (zoom > 1.05f) Color.White else Color.White.copy(alpha = 0.32f),
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    IconButton(
                        onClick = { zoom = (zoom + 0.5f).coerceAtMost(3.5f) },
                        enabled = zoom < 3.45f,
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(
                            Icons.Rounded.ZoomIn,
                            contentDescription = null,
                            tint = if (zoom < 3.45f) Color.White else Color.White.copy(alpha = 0.32f),
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = colors.primaryContainer.copy(alpha = 0.92f),
                        modifier = Modifier
                            .size(34.dp)
                            .clickable(onClick = onDismiss)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.gamepad_hint_close),
                                tint = colors.onPrimaryContainer,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }

        // Bottom page navigation bar
        if (showChrome && totalPages > 1) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = Color(0xFF171922).copy(alpha = 0.88f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    IconButton(
                        onClick = { goToPage(pageIndex - 1) },
                        enabled = pageIndex > 0,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            Icons.Rounded.ChevronLeft,
                            contentDescription = null,
                            tint = if (pageIndex > 0) Color.White else Color.White.copy(alpha = 0.30f)
                        )
                    }
                    Slider(
                        value = pageIndex.toFloat(),
                        onValueChange = { goToPage(it.toInt()) },
                        valueRange = 0f..(totalPages - 1).coerceAtLeast(1).toFloat(),
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(2.dp))
                    Text(
                        text = "${pageIndex + 1}/$totalPages",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White.copy(alpha = 0.88f)
                    )
                    IconButton(
                        onClick = { goToPage(pageIndex + 1) },
                        enabled = pageIndex < totalPages - 1,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            tint = if (pageIndex < totalPages - 1) Color.White else Color.White.copy(alpha = 0.30f)
                        )
                    }
                }
            }
        }
    }
}
