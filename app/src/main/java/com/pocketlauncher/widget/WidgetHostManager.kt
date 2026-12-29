package com.pocketlauncher.widget

import android.app.Activity
import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetHostView
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Animatable
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import android.util.SizeF
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.ViewGroup
import android.widget.Advanceable
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.RemoteViews
import android.widget.ViewFlipper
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
    val appWidgetHost: AppWidgetHost = PocketAppWidgetHost(context.applicationContext, hostId)
    private val activeHostViews = mutableListOf<WeakReference<AppWidgetHostView>>()
    private val activeOwners = java.util.Collections.newSetFromMap(java.util.WeakHashMap<Activity, Boolean>())
    private var isHostListening = false

    private class PocketAppWidgetHost(
        context: Context,
        hostId: Int
    ) : AppWidgetHost(context, hostId) {
        override fun onCreateView(
            context: Context,
            appWidgetId: Int,
            appWidget: AppWidgetProviderInfo?
        ): AppWidgetHostView {
            return PocketAppWidgetHostView(context)
        }
    }

    private class PocketAppWidgetHostView(
        context: Context
    ) : AppWidgetHostView(context) {
        private var autoAdvancePosting = false
        private var isApplyingForwarded = false
        private val autoAdvanceRunnable = object : Runnable {
            override fun run() {
                autoAdvancePosting = false
                if (!isAttachedToWindow || windowVisibility != View.VISIBLE) return
                val id = appWidgetInfo?.autoAdvanceViewId ?: -1
                if (id != -1) {
                    val adv = findViewById<View>(id)
                    if (adv is Advanceable) {
                        runCatching { adv.advance() }
                        scheduleAutoAdvanceIfNeeded()
                    }
                }
            }
        }

        private fun scheduleAutoAdvanceIfNeeded() {
            if (autoAdvancePosting || !isAttachedToWindow || windowVisibility != View.VISIBLE) return
            val id = appWidgetInfo?.autoAdvanceViewId ?: -1
            if (id != -1 && findViewById<View>(id) is Advanceable) {
                autoAdvancePosting = true
                postDelayed(autoAdvanceRunnable, 5000L)
            }
        }

        fun applyForwardedRemoteViews(remoteViews: RemoteViews) {
            if (isApplyingForwarded) return
            isApplyingForwarded = true
            try {
                super.updateAppWidget(remoteViews)
            } finally {
                isApplyingForwarded = false
            }
            post {
                startWidgetAnimations(this)
                scheduleAutoAdvanceIfNeeded()
                (parent as? WidgetTouchContainer)?.scheduleRelayout()
            }
        }

        override fun updateAppWidget(remoteViews: RemoteViews?) {
            super.updateAppWidget(remoteViews)
            val id = appWidgetId
            if (remoteViews != null && !isApplyingForwarded && id != AppWidgetManager.INVALID_APPWIDGET_ID) {
                latestRemoteViews[id] = remoteViews
                fanOutRemoteViews(id, this, remoteViews)
            }
            post {
                startWidgetAnimations(this)
                scheduleAutoAdvanceIfNeeded()
                (parent as? WidgetTouchContainer)?.scheduleRelayout()
            }
        }

        override fun requestLayout() {
            super.requestLayout()
            (parent as? WidgetTouchContainer)?.scheduleRelayout()
        }

        override fun onAttachedToWindow() {
            super.onAttachedToWindow()
            post {
                startWidgetAnimations(this)
                scheduleAutoAdvanceIfNeeded()
                (parent as? WidgetTouchContainer)?.scheduleRelayout()
            }
        }

        override fun onDetachedFromWindow() {
            removeCallbacks(autoAdvanceRunnable)
            autoAdvancePosting = false
            super.onDetachedFromWindow()
        }

        override fun onWindowVisibilityChanged(visibility: Int) {
            super.onWindowVisibilityChanged(visibility)
            if (visibility == View.VISIBLE) {
                post {
                    startWidgetAnimations(this)
                    scheduleAutoAdvanceIfNeeded()
                    (parent as? WidgetTouchContainer)?.scheduleRelayout()
                }
            } else {
                removeCallbacks(autoAdvanceRunnable)
                autoAdvancePosting = false
            }
        }
    }

    companion object {
        private val instances = java.util.concurrent.ConcurrentHashMap<Int, WidgetHostManager>()
        private val allViewsByWidgetId = java.util.concurrent.ConcurrentHashMap<Int, java.util.concurrent.CopyOnWriteArrayList<WeakReference<PocketAppWidgetHostView>>>()
        private val latestRemoteViews = java.util.concurrent.ConcurrentHashMap<Int, RemoteViews>()
        private val mainHandler = Handler(Looper.getMainLooper())

        private fun fanOutRemoteViews(
            appWidgetId: Int,
            source: PocketAppWidgetHostView,
            remoteViews: RemoteViews
        ) {
            val list = allViewsByWidgetId[appWidgetId] ?: return
            val dead = mutableListOf<WeakReference<PocketAppWidgetHostView>>()
            for (ref in list) {
                val v = ref.get()
                if (v == null) {
                    dead.add(ref)
                } else if (v !== source) {
                    v.post { v.applyForwardedRemoteViews(remoteViews) }
                }
            }
            if (dead.isNotEmpty()) {
                list.removeAll(dead.toSet())
            }
        }
        private var pendingRefreshRunnable: Runnable? = null
        private var screenReceiverRegistered = false

        private fun ensureScreenReceiver(appContext: Context) {
            if (screenReceiverRegistered) return
            screenReceiverRegistered = true
            val filter = IntentFilter().apply {
                addAction(Intent.ACTION_SCREEN_ON)
                addAction(Intent.ACTION_SCREEN_OFF)
                addAction(Intent.ACTION_USER_PRESENT)
                addAction(Intent.ACTION_TIME_TICK)
                addAction(Intent.ACTION_TIME_CHANGED)
                addAction(Intent.ACTION_TIMEZONE_CHANGED)
            }
            runCatching {
                appContext.registerReceiver(
                    object : BroadcastReceiver() {
                        override fun onReceive(ctx: Context?, intent: Intent?) {
                            when (intent?.action) {
                                Intent.ACTION_SCREEN_OFF -> {
                                    instances.values.forEach { it.stopListeningInternal() }
                                }
                                Intent.ACTION_SCREEN_ON,
                                Intent.ACTION_USER_PRESENT,
                                Intent.ACTION_TIME_TICK,
                                Intent.ACTION_TIME_CHANGED,
                                Intent.ACTION_TIMEZONE_CHANGED -> {
                                    val pm = appContext.getSystemService(PowerManager::class.java)
                                    if (pm?.isInteractive != false) {
                                        instances.values.forEach {
                                            it.startListening()
                                            it.refreshActiveWidgets(recreateViews = false)
                                        }
                                    }
                                }
                            }
                        }
                    },
                    filter
                )
            }
        }

        fun getOrCreate(context: Context, hostId: Int): WidgetHostManager {
            val appCtx = context.applicationContext
            ensureScreenReceiver(appCtx)
            return instances.getOrPut(hostId) {
                WidgetHostManager(appCtx, hostId)
            }
        }

        private fun startDrawableAnimations(drawable: Drawable?) {
            if (drawable == null) return
            if (drawable is Animatable) {
                runCatching {
                    drawable.setVisible(true, true)
                    if (!drawable.isRunning) drawable.start()
                }
            }
            if (drawable is android.graphics.drawable.DrawableWrapper) {
                startDrawableAnimations(drawable.drawable)
            } else if (drawable is android.graphics.drawable.LayerDrawable) {
                for (i in 0 until drawable.numberOfLayers) {
                    startDrawableAnimations(drawable.getDrawable(i))
                }
            }
        }

        fun startWidgetAnimations(view: View?) {
            if (view == null) return
            if (view is ImageView) {
                startDrawableAnimations(view.drawable)
            }
            startDrawableAnimations(view.background)
            if (view is ViewFlipper && view.isAutoStart && !view.isFlipping) {
                runCatching { view.startFlipping() }
            }
            if (view is ViewGroup) {
                for (i in 0 until view.childCount) {
                    startWidgetAnimations(view.getChildAt(i))
                }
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
        runCatching {
            appWidgetHost.startListening()
            isHostListening = true
        }
    }

    fun onActivityStarted(activity: Activity) {
        activeOwners.add(activity)
        // Ensure sibling dual-screen host (1024 & 1025) is also listening so widgets moved across screens continue receiving live updates
        getOrCreate(context, 1024).startListening()
        getOrCreate(context, 1025).startListening()
    }

    fun onActivityStopped(activity: Activity) {
        activeOwners.remove(activity)
        val pm = context.getSystemService(PowerManager::class.java)
        val isScreenOn = pm?.isInteractive ?: true
        // Keep listening while the screen is interactive (like AOSP Launcher3) so live/clock
        // widgets stay updated across dual displays and old-activity teardown never kills callbacks.
        if (!isScreenOn && activeOwners.isEmpty()) {
            stopListeningInternal()
        }
    }

    private fun stopListeningInternal() {
        runCatching {
            appWidgetHost.stopListening()
            isHostListening = false
        }
    }

    fun onActivityResumed() {
        refreshActiveWidgets(recreateViews = false)
        // Recover widgets whose provider process was killed (e.g. Recents -> Clear All)
        scheduleRefreshAllHosts(recreateViews = true, delayMs = 350L)
    }

    fun refreshActiveWidgets(recreateViews: Boolean = false) {
        if (recreateViews && isHostListening) {
            stopListeningInternal()
        }
        startListening()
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
            if (recreateViews || container.needsRecreate()) {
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
        latestRemoteViews.remove(appWidgetId)
        allViewsByWidgetId.remove(appWidgetId)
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

    fun createHostView(appWidgetId: Int, viewContext: Context = context.applicationContext): AppWidgetHostView? {
        val info = getProviderInfo(appWidgetId) ?: return null
        return appWidgetHost.createView(viewContext, appWidgetId, info).apply {
            // Controller navigation is handled by the launcher grid. Prevent the provider
            // view from entering its own focused state and tinting its background.
            isFocusable = false
            isFocusableInTouchMode = false
            descendantFocusability = android.view.ViewGroup.FOCUS_BLOCK_DESCENDANTS
            defaultFocusHighlightEnabled = false
            setOnHierarchyChangeListener(object : android.view.ViewGroup.OnHierarchyChangeListener {
                override fun onChildViewAdded(parent: android.view.View?, child: android.view.View?) {
                    (this@apply.parent as? WidgetTouchContainer)?.scheduleRelayout()
                }

                override fun onChildViewRemoved(parent: android.view.View?, child: android.view.View?) {
                    (this@apply.parent as? WidgetTouchContainer)?.scheduleRelayout()
                }
            })
            if (this is PocketAppWidgetHostView) {
                val list = allViewsByWidgetId.getOrPut(appWidgetId) {
                    java.util.concurrent.CopyOnWriteArrayList()
                }
                list.removeAll { it.get() == null }
                list.add(WeakReference(this))
                val cached = latestRemoteViews[appWidgetId]
                if (cached != null && findViewById<View>(android.R.id.background) != null) {
                    applyForwardedRemoteViews(cached)
                }
            }
            activeHostViews.removeAll { it.get() == null }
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
        val sourceWidth = drawable.intrinsicWidth.takeIf { it > 0 } ?: maxSizePx
        val sourceHeight = drawable.intrinsicHeight.takeIf { it > 0 } ?: maxSizePx
        val scale = minOf(1f, maxSizePx.toFloat() / maxOf(sourceWidth, sourceHeight))
        val w = (sourceWidth * scale).toInt().coerceAtLeast(1)
        val h = (sourceHeight * scale).toInt().coerceAtLeast(1)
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
    var onDragStart: (rawX: Float, rawY: Float) -> Unit = { _, _ -> }
    var onDragMove: (dx: Float, dy: Float, rawX: Float, rawY: Float) -> Unit = { _, _, _, _ -> }
    var onDragEnd: (didDrag: Boolean) -> Unit = {}
    var onVisualUpdate: () -> Unit = {}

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
    private var redrawPosted = false

    private var lastProviderRefreshMs = 0L

    private fun requestProviderUpdate(host: AppWidgetHostView) {
        val id = boundWidgetId
        if (id == AppWidgetManager.INVALID_APPWIDGET_ID) return
        val now = SystemClock.uptimeMillis()
        if (now - lastProviderRefreshMs < 1500L) return
        lastProviderRefreshMs = now
        runCatching {
            val wm = AppWidgetManager.getInstance(context)
            val currentOpts = Bundle(wm.getAppWidgetOptions(id))
            currentOpts.putLong("pocket_refresh_ts", System.currentTimeMillis())
            wm.updateAppWidgetOptions(id, currentOpts)
        }
    }

    fun updateWidgetSizeIfNeeded(widthDp: Int, heightDp: Int) {
        val next = widthDp to heightDp
        if (lastSizeDp == next) return
        val host = getChildAt(0) as? AppWidgetHostView ?: return
        lastSizeDp = next
        host.updateAppWidgetSize(
            Bundle(),
            listOf(SizeF(widthDp.toFloat(), heightDp.toFloat()))
        )
        scheduleRelayout()
    }

    fun recreateHostView(manager: WidgetHostManager) {
        val widgetId = boundWidgetId
        if (widgetId == AppWidgetManager.INVALID_APPWIDGET_ID) return
        val newHost = manager.createHostView(widgetId, context) ?: return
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

    fun needsRecreate(): Boolean {
        val host = getChildAt(0) as? AppWidgetHostView ?: return boundWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID
        if (host.childCount == 0) return true
        val content = host.getChildAt(0)
        return content != null && isAttachedToWindow && width > 0 && height > 0 && (content.width == 0 || content.height == 0)
    }

    fun refreshWidget() {
        val host = getChildAt(0) as? AppWidgetHostView ?: return
        requestProviderUpdate(host)
        WidgetHostManager.startWidgetAnimations(host)
        scheduleRelayout()
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        scheduleRelayout()
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        if (w > 0 && h > 0) {
            post {
                if (isAttachedToWindow && width == w && height == h) {
                    val density = resources.displayMetrics.density
                    updateWidgetSizeIfNeeded((w / density).toInt().coerceAtLeast(1), (h / density).toInt().coerceAtLeast(1))
                }
            }
            scheduleRelayout()
        }
    }

    private fun notifyComposeRedraw() {
        var p = parent
        while (p != null) {
            if (p is View) {
                p.postInvalidateOnAnimation()
            }
            p = p.parent
        }
        if (!redrawPosted && isAttachedToWindow) {
            redrawPosted = true
            postOnAnimation {
                redrawPosted = false
                onVisualUpdate()
            }
        }
    }

    override fun onDescendantInvalidated(child: View, target: View) {
        super.onDescendantInvalidated(child, target)
        notifyComposeRedraw()
    }

    fun scheduleRelayout() {
        if (pendingRelayout) return
        pendingRelayout = true
        post {
            pendingRelayout = false
            if (isAttachedToWindow && width > 0 && height > 0) {
                val wSpec = MeasureSpec.makeMeasureSpec(width, MeasureSpec.EXACTLY)
                val hSpec = MeasureSpec.makeMeasureSpec(height, MeasureSpec.EXACTLY)
                for (i in 0 until childCount) {
                    val child = getChildAt(i)
                    child.measure(wSpec, hSpec)
                    child.layout(0, 0, width, height)
                    child.invalidate()
                }
                invalidate()
                notifyComposeRedraw()
            }
        }
    }

    private val longPressRunnable = Runnable {
        longPressTriggered = true
        didDrag = false
        parent?.requestDisallowInterceptTouchEvent(true)
        val now = SystemClock.uptimeMillis()
        val cancelEv = MotionEvent.obtain(now, now, MotionEvent.ACTION_CANCEL, downX, downY, 0)
        for (i in 0 until childCount) {
            getChildAt(i).dispatchTouchEvent(cancelEv)
        }
        cancelEv.recycle()
        onLongPress()
    }

    override fun onInterceptTouchEvent(ev: MotionEvent): Boolean {
        if (longPressTriggered) {
            if (ev.actionMasked == MotionEvent.ACTION_UP || ev.actionMasked == MotionEvent.ACTION_CANCEL) {
                handler.removeCallbacks(longPressRunnable)
                onDragEnd(didDrag)
                longPressTriggered = false
                didDrag = false
            }
            return true
        }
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
                    onDragStart(event.rawX, event.rawY)
                }
                if (didDrag) {
                    onDragMove(dx, dy, event.rawX, event.rawY)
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
