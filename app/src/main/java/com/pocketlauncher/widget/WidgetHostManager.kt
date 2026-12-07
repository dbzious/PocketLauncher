package com.pocketlauncher.widget

import android.app.Activity
import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetHostView
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.SizeF
import android.view.MotionEvent
import android.view.ViewConfiguration
import android.widget.FrameLayout
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.pocketlauncher.data.GridConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.lang.ref.WeakReference
import kotlin.math.ceil
import kotlin.math.hypot

@Immutable
data class WidgetOption(
    val providerInfo: AppWidgetProviderInfo,
    val label: String,
    val colSpan: Int,
    val rowSpan: Int,
    val preview: ImageBitmap?
)

@Immutable
data class AppWidgetGroup(
    val packageName: String,
    val appLabel: String,
    val appIcon: ImageBitmap?,
    val widgets: List<WidgetOption>
)

class WidgetHostManager(
    private val context: Context,
    hostId: Int
) {
    val appWidgetManager: AppWidgetManager = AppWidgetManager.getInstance(context)
    val appWidgetHost: AppWidgetHost = AppWidgetHost(context.applicationContext, hostId)
    private val activeHostViews = mutableListOf<WeakReference<AppWidgetHostView>>()

    companion object {
        private val instances = java.util.concurrent.ConcurrentHashMap<Int, WidgetHostManager>()
        private val mainHandler = Handler(Looper.getMainLooper())
        private var pendingRefreshRunnable: Runnable? = null

        fun getOrCreate(context: Context, hostId: Int): WidgetHostManager {
            return instances.getOrPut(hostId) {
                WidgetHostManager(context.applicationContext, hostId)
            }
        }

        fun scheduleRefreshAllHosts(recreateViews: Boolean = true, delayMs: Long = 600L) {
            pendingRefreshRunnable?.let { mainHandler.removeCallbacks(it) }
            val runnable = Runnable {
                pendingRefreshRunnable = null
                instances.values.forEach { manager ->
                    manager.refreshActiveWidgets(recreateViews = recreateViews)
                }
            }
            pendingRefreshRunnable = runnable
            mainHandler.postDelayed(runnable, delayMs)
        }
    }

    fun startListening() {
        runCatching { appWidgetHost.startListening() }
    }

    fun refreshActiveWidgets(recreateViews: Boolean = false) {
        runCatching { appWidgetHost.stopListening() }
        runCatching { appWidgetHost.startListening() }
        val containers = mutableListOf<WidgetTouchContainer>()
        val iterator = activeHostViews.iterator()
        while (iterator.hasNext()) {
            val view = iterator.next().get()
            if (view == null) {
                iterator.remove()
            } else {
                val container = view.parent as? WidgetTouchContainer
                if (container != null && container !in containers) {
                    containers.add(container)
                }
            }
        }
        containers.forEach { container ->
            if (recreateViews) {
                container.recreateHostView(this)
            } else {
                container.refreshWidget()
            }
        }
    }

    fun stopListening() {
        runCatching { appWidgetHost.stopListening() }
    }

    fun allocateWidgetId(): Int = appWidgetHost.allocateAppWidgetId()

    fun deleteWidgetId(appWidgetId: Int) {
        runCatching { appWidgetHost.deleteAppWidgetId(appWidgetId) }
    }

    fun getProviderInfo(appWidgetId: Int): AppWidgetProviderInfo? {
        return appWidgetManager.getAppWidgetInfo(appWidgetId)
    }

    fun bindAppWidgetIdIfAllowed(appWidgetId: Int, info: AppWidgetProviderInfo): Boolean {
        return runCatching {
            appWidgetManager.bindAppWidgetIdIfAllowed(appWidgetId, info.provider)
        }.getOrDefault(false)
    }

    fun createBindIntent(appWidgetId: Int, info: AppWidgetProviderInfo): Intent {
        return Intent(AppWidgetManager.ACTION_APPWIDGET_BIND).apply {
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, info.provider)
        }
    }

    fun startConfigureIfNeeded(
        activity: Activity,
        appWidgetId: Int,
        requestCode: Int
    ): Boolean {
        val info = getProviderInfo(appWidgetId) ?: return false
        if (info.configure == null) return false
        appWidgetHost.startAppWidgetConfigureActivityForResult(
            activity,
            appWidgetId,
            0,
            requestCode,
            null
        )
        return true
    }

    fun getWidgetInfo(appWidgetId: Int): AppWidgetProviderInfo? =
        appWidgetManager.getAppWidgetInfo(appWidgetId)

    fun createHostView(appWidgetId: Int): AppWidgetHostView? {
        val info = getProviderInfo(appWidgetId) ?: return null
        return appWidgetHost.createView(context.applicationContext, appWidgetId, info).apply {
            setAppWidget(appWidgetId, info)
            setOnHierarchyChangeListener(object : android.view.ViewGroup.OnHierarchyChangeListener {
                override fun onChildViewAdded(parent: android.view.View?, child: android.view.View?) {
                    (this@apply.parent as? WidgetTouchContainer)?.scheduleRelayout()
                }

                override fun onChildViewRemoved(parent: android.view.View?, child: android.view.View?) {
                    (this@apply.parent as? WidgetTouchContainer)?.scheduleRelayout()
                }
            })
            activeHostViews.removeAll { it.get() == null || it.get()?.appWidgetId == appWidgetId }
            activeHostViews.add(WeakReference(this))
        }
    }

    suspend fun loadGroupedWidgets(gridConfig: GridConfig): List<AppWidgetGroup> {
        return withContext(Dispatchers.IO) {
            val pm = context.packageManager
            val metrics = context.resources.displayMetrics
            val density = metrics.density.coerceAtLeast(1f)
            val densityDpi = metrics.densityDpi
            val providers = appWidgetManager.installedProviders
            val grouped = linkedMapOf<String, MutableList<WidgetOption>>()

            for (info in providers) {
                val pkg = info.provider.packageName
                val label = info.loadLabel(pm) ?: pkg

                // Prefer Android 12+ targetCellWidth/Height; fallback converts minWidth/Height (px -> dp)
                val minWidthDp = info.minWidth / density
                val minHeightDp = info.minHeight / density
                val fallbackCols = ceil((minWidthDp + 30f) / 70f).toInt().coerceAtLeast(1)
                val fallbackRows = ceil((minHeightDp + 30f) / 70f).toInt().coerceAtLeast(1)

                val rawCols = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && info.targetCellWidth > 0) {
                    info.targetCellWidth
                } else {
                    fallbackCols
                }
                val rawRows = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && info.targetCellHeight > 0) {
                    info.targetCellHeight
                } else {
                    fallbackRows
                }

                val cols = rawCols.coerceIn(1, gridConfig.columns)
                val rows = rawRows.coerceIn(1, gridConfig.rows)

                val previewDrawable = runCatching {
                    info.loadPreviewImage(context, densityDpi) ?: info.loadIcon(context, densityDpi)
                }.getOrNull()
                val previewBmp = previewDrawable?.let { drawableToImageBitmap(it, 220) }

                grouped.getOrPut(pkg) { mutableListOf() }.add(
                    WidgetOption(
                        providerInfo = info,
                        label = label,
                        colSpan = cols,
                        rowSpan = rows,
                        preview = previewBmp
                    )
                )
            }

            grouped.entries.mapNotNull { (pkg, widgets) ->
                val appInfo = runCatching { pm.getApplicationInfo(pkg, 0) }.getOrNull()
                val appLabel = appInfo?.let { pm.getApplicationLabel(it).toString() } ?: pkg
                val appIcon = appInfo?.let {
                    runCatching { drawableToImageBitmap(pm.getApplicationIcon(it), 72) }.getOrNull()
                }
                AppWidgetGroup(
                    packageName = pkg,
                    appLabel = appLabel,
                    appIcon = appIcon,
                    widgets = widgets.sortedBy { it.label.lowercase() }
                )
            }.sortedBy { it.appLabel.lowercase() }
        }
    }

    private fun drawableToImageBitmap(drawable: Drawable, maxSizePx: Int): ImageBitmap {
        if (drawable is BitmapDrawable && drawable.bitmap != null) {
            val src = drawable.bitmap
            if (src.width <= maxSizePx && src.height <= maxSizePx) return src.asImageBitmap()
            val scale = maxSizePx.toFloat() / maxOf(src.width, src.height)
            val w = (src.width * scale).toInt().coerceAtLeast(1)
            val h = (src.height * scale).toInt().coerceAtLeast(1)
            return Bitmap.createScaledBitmap(src, w, h, true).asImageBitmap()
        }
        val w = drawable.intrinsicWidth.takeIf { it > 0 }?.coerceAtMost(maxSizePx) ?: maxSizePx
        val h = drawable.intrinsicHeight.takeIf { it > 0 }?.coerceAtMost(maxSizePx) ?: maxSizePx
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, canvas.width, canvas.height)
        drawable.draw(canvas)
        return bitmap.asImageBitmap()
    }
}

/**
 * Wraps an AppWidgetHostView so normal taps/scrolls go to the widget,
 * while long-press + optional drag are cleanly intercepted by the launcher.
 */
class WidgetTouchContainer(
    context: Context
) : FrameLayout(context) {

    var boundWidgetId: Int = AppWidgetManager.INVALID_APPWIDGET_ID
    var isInteractive: Boolean = true
    var onLongPress: () -> Unit = {}
    var onDragStart: () -> Unit = {}
    var onDragMove: (dx: Float, dy: Float) -> Unit = { _, _ -> }
    var onDragEnd: (didDrag: Boolean) -> Unit = {}

    private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop.toFloat()
    private val longPressTimeout = ViewConfiguration.getLongPressTimeout().toLong()
    private val handler = Handler(Looper.getMainLooper())

    private var downX = 0f
    private var downY = 0f
    private var lastRawX = 0f
    private var lastRawY = 0f
    private var longPressTriggered = false
    private var didDrag = false
    private var lastSizeDp: Pair<Int, Int>? = null
    private var pendingRelayout = false

    fun updateWidgetSizeIfNeeded(widthDp: Int, heightDp: Int) {
        val next = widthDp to heightDp
        if (lastSizeDp == next) return
        lastSizeDp = next
        val host = getChildAt(0) as? AppWidgetHostView ?: return
        host.updateAppWidgetSize(
            Bundle(),
            listOf(SizeF(widthDp.toFloat(), heightDp.toFloat()))
        )
        scheduleRelayout()
    }

    fun recreateHostView(manager: WidgetHostManager) {
        val widgetId = boundWidgetId
        if (widgetId == AppWidgetManager.INVALID_APPWIDGET_ID) return
        val newHost = manager.createHostView(widgetId) ?: return
        removeAllViews()
        addView(
            newHost,
            LayoutParams(
                android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                android.view.ViewGroup.LayoutParams.MATCH_PARENT
            )
        )
        val size = lastSizeDp
        if (size != null) {
            runCatching {
                val opts = Bundle().apply {
                    putLong("pocket_refresh_ts", System.currentTimeMillis())
                }
                newHost.updateAppWidgetSize(
                    opts,
                    listOf(SizeF(size.first.toFloat(), size.second.toFloat()))
                )
            }
        }
        scheduleRelayout()
    }

    fun refreshWidget() {
        val host = getChildAt(0) as? AppWidgetHostView ?: return
        val size = lastSizeDp
        if (size != null) {
            runCatching {
                val opts = Bundle().apply {
                    putLong("pocket_refresh_ts", System.currentTimeMillis())
                }
                host.updateAppWidgetSize(
                    opts,
                    listOf(SizeF(size.first.toFloat(), size.second.toFloat()))
                )
            }
        }
        scheduleRelayout()
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        scheduleRelayout()
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        if (w > 0 && h > 0) {
            scheduleRelayout()
        }
    }

    fun scheduleRelayout() {
        if (pendingRelayout) return
        pendingRelayout = true
        post {
            pendingRelayout = false
            if (isAttachedToWindow && width > 0 && height > 0) {
                measure(
                    MeasureSpec.makeMeasureSpec(width, MeasureSpec.EXACTLY),
                    MeasureSpec.makeMeasureSpec(height, MeasureSpec.EXACTLY)
                )
                layout(left, top, right, bottom)
                invalidate()
                getChildAt(0)?.invalidate()
            }
        }
    }

    override fun requestLayout() {
        super.requestLayout()
        if (isAttachedToWindow && width > 0 && height > 0) {
            scheduleRelayout()
        }
    }

    private val longPressRunnable = Runnable {
        longPressTriggered = true
        didDrag = false
        parent?.requestDisallowInterceptTouchEvent(true)
        onLongPress()
    }

    override fun onInterceptTouchEvent(ev: MotionEvent): Boolean {
        if (!isInteractive) return false
        when (ev.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downX = ev.rawX
                downY = ev.rawY
                lastRawX = ev.rawX
                lastRawY = ev.rawY
                longPressTriggered = false
                didDrag = false
                handler.postDelayed(longPressRunnable, longPressTimeout)
            }
            MotionEvent.ACTION_MOVE -> {
                if (longPressTriggered) return true
                if (hypot(ev.rawX - downX, ev.rawY - downY) > touchSlop) {
                    handler.removeCallbacks(longPressRunnable)
                }
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                handler.removeCallbacks(longPressRunnable)
                if (longPressTriggered) {
                    onDragEnd(didDrag)
                    longPressTriggered = false
                }
            }
        }
        return longPressTriggered
    }

    override fun onDetachedFromWindow() {
        handler.removeCallbacks(longPressRunnable)
        longPressTriggered = false
        didDrag = false
        super.onDetachedFromWindow()
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (!longPressTriggered) return super.onTouchEvent(event)
        when (event.actionMasked) {
            MotionEvent.ACTION_MOVE -> {
                val dx = event.rawX - lastRawX
                val dy = event.rawY - lastRawY
                lastRawX = event.rawX
                lastRawY = event.rawY
                if (!didDrag && hypot(event.rawX - downX, event.rawY - downY) > touchSlop) {
                    didDrag = true
                    onDragStart()
                }
                if (didDrag) {
                    onDragMove(dx, dy)
                }
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                handler.removeCallbacks(longPressRunnable)
                onDragEnd(didDrag)
                longPressTriggered = false
                didDrag = false
            }
        }
        return true
    }
}
