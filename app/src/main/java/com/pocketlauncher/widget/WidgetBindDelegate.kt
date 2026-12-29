package com.pocketlauncher.widget

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.ComponentName
import android.content.Intent
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import com.pocketlauncher.R
import com.pocketlauncher.data.GridConfig
import com.pocketlauncher.data.HomeGridRepository
import com.pocketlauncher.data.HomeItem
import com.pocketlauncher.data.LauncherSettings
import java.lang.ref.WeakReference
import java.util.concurrent.ConcurrentHashMap

/**
 * Shared AppWidget bind/configure/place delegate reused by both [com.pocketlauncher.MainActivity]
 * and [com.pocketlauncher.SecondaryActivity].
 */
class WidgetBindDelegate(
    private val activity: ComponentActivity,
    private val widgetHostManagerProvider: () -> WidgetHostManager,
    private val requestConfigureCode: Int
) {
    private val defaultScreenKey =
        if (activity::class.java.simpleName == "SecondaryActivity") "secondary" else "primary"

    private var pendingOption: WidgetOption? = null
    private var pendingAutoMode: Boolean = false
    private var pendingPage: Int = 0
    private var pendingCell: Pair<Int, Int> = 0 to 0
    private var pendingScreenKey: String = "primary"
    private var pendingWidgetId: Int = AppWidgetManager.INVALID_APPWIDGET_ID
    private var pendingRebindItemId: String? = null
    private var pendingRebindProviderInfo: AppWidgetProviderInfo? = null

    init {
        activeDelegates[defaultScreenKey] = WeakReference(this)
    }

    private val bindLauncher = activity.registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val widgetId = result.data?.getIntExtra(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            pendingWidgetId
        ) ?: pendingWidgetId
        if (result.resultCode == Activity.RESULT_OK && widgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
            configureOrPlace(widgetId)
        } else if (widgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
            widgetHostManagerProvider().deleteWidgetId(widgetId)
            clearPending()
        }
    }

    fun startAddWidget(
        option: WidgetOption,
        screenKey: String,
        autoMode: Boolean,
        page: Int,
        col: Int,
        row: Int
    ) {
        val host = widgetHostManagerProvider()
        val widgetId = host.allocateWidgetId()
        pendingOption = option
        pendingAutoMode = autoMode
        pendingScreenKey = screenKey
        pendingPage = page
        pendingCell = col to row
        pendingWidgetId = widgetId
        pendingRebindItemId = null
        pendingRebindProviderInfo = option.providerInfo

        if (host.bindAppWidgetIdIfAllowed(widgetId, option.providerInfo)) {
            configureOrPlace(widgetId)
        } else {
            bindLauncher.launch(host.createBindIntent(widgetId, option.providerInfo))
        }
    }

    fun startRebindPlaceholder(screenKey: String, item: HomeItem.Widget): Boolean {
        val pkg = item.providerPackage ?: return false
        val cls = item.providerClass ?: return false
        val targetComponent = ComponentName(pkg, cls)
        val manager = AppWidgetManager.getInstance(activity)
        val provider = manager.installedProviders.firstOrNull { it.provider == targetComponent }
        if (provider == null) {
            Toast.makeText(activity, activity.getString(R.string.widget_rebind_missing_app), Toast.LENGTH_SHORT).show()
            return false
        }
        val host = widgetHostManagerProvider()
        val widgetId = host.allocateWidgetId()
        pendingOption = null
        pendingAutoMode = false
        pendingScreenKey = screenKey
        pendingPage = item.page
        pendingCell = item.col to item.row
        pendingWidgetId = widgetId
        pendingRebindItemId = item.id
        pendingRebindProviderInfo = provider

        if (host.bindAppWidgetIdIfAllowed(widgetId, provider)) {
            configureOrPlace(widgetId)
        } else {
            bindLauncher.launch(host.createBindIntent(widgetId, provider))
        }
        return true
    }

    fun handleConfigureResult(requestCode: Int, resultCode: Int, data: Intent?) {
        if (requestCode != requestConfigureCode) return
        val widgetId = data?.getIntExtra(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            pendingWidgetId
        ) ?: pendingWidgetId
        if (resultCode == Activity.RESULT_OK && widgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
            addToGrid(widgetId)
        } else if (widgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
            widgetHostManagerProvider().deleteWidgetId(widgetId)
            clearPending()
        }
    }

    private fun configureOrPlace(widgetId: Int) {
        val needsConfig = runCatching {
            widgetHostManagerProvider().startConfigureIfNeeded(activity, widgetId, requestConfigureCode)
        }.getOrDefault(false)
        if (!needsConfig) addToGrid(widgetId) else pendingWidgetId = widgetId
    }

    private fun addToGrid(widgetId: Int) {
        val rebindId = pendingRebindItemId
        val providerInfo = pendingRebindProviderInfo
        val providerPkg = providerInfo?.provider?.packageName
        val providerCls = providerInfo?.provider?.className
        val providerLbl = runCatching { providerInfo?.loadLabel(activity.packageManager) }.getOrNull()

        if (rebindId != null) {
            val ok = HomeGridRepository.rebindPlaceholderWidget(
                context = activity.applicationContext,
                screenKey = pendingScreenKey,
                itemId = rebindId,
                newAppWidgetId = widgetId,
                providerPackage = providerPkg,
                providerClass = providerCls,
                providerLabel = providerLbl
            )
            if (!ok) widgetHostManagerProvider().deleteWidgetId(widgetId)
            clearPending()
            return
        }

        val screenSettings = LauncherSettings.prefs.value.forScreen(pendingScreenKey == "secondary")
        val config = GridConfig(screenSettings.gridColumns, screenSettings.gridRows)
        val colSpan = pendingOption?.colSpan ?: 2
        val rowSpan = pendingOption?.rowSpan ?: 2

        if (pendingAutoMode) {
            val addedPage = HomeGridRepository.addWidgetAuto(
                context = activity.applicationContext,
                screenKey = pendingScreenKey,
                appWidgetId = widgetId,
                preferredPage = pendingPage,
                colSpan = colSpan,
                rowSpan = rowSpan,
                config = config
            )
            if (addedPage == null) {
                widgetHostManagerProvider().deleteWidgetId(widgetId)
                Toast.makeText(activity, activity.getString(R.string.error_no_more_space), Toast.LENGTH_SHORT).show()
            }
        } else {
            val ok = HomeGridRepository.placeOrMoveWidgetWithDisplacement(
                context = activity.applicationContext,
                screenKey = pendingScreenKey,
                widgetId = null,
                appWidgetId = widgetId,
                page = pendingPage,
                col = pendingCell.first,
                row = pendingCell.second,
                colSpan = colSpan,
                rowSpan = rowSpan,
                config = config
            )
            if (!ok) {
                widgetHostManagerProvider().deleteWidgetId(widgetId)
                Toast.makeText(activity, activity.getString(R.string.error_no_space_here), Toast.LENGTH_SHORT).show()
            }
        }
        clearPending()
    }

    private fun clearPending() {
        pendingWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID
        pendingOption = null
        pendingRebindItemId = null
        pendingRebindProviderInfo = null
    }

    companion object {
        private val activeDelegates = ConcurrentHashMap<String, WeakReference<WidgetBindDelegate>>()

        fun requestRebind(screenKey: String, item: HomeItem.Widget): Boolean {
            val delegate = activeDelegates[screenKey]?.get()
                ?: activeDelegates.values.firstNotNullOfOrNull { it.get() }
                ?: return false
            return delegate.startRebindPlaceholder(screenKey, item)
        }
    }
}
