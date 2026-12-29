package com.pocketlauncher.widget

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import com.pocketlauncher.R
import com.pocketlauncher.data.GridConfig
import com.pocketlauncher.data.HomeGridRepository
import com.pocketlauncher.data.LauncherSettings

/**
 * Shared AppWidget bind/configure/place delegate reused by both [com.pocketlauncher.MainActivity]
 * and [com.pocketlauncher.SecondaryActivity].
 */
class WidgetBindDelegate(
    private val activity: ComponentActivity,
    private val widgetHostManagerProvider: () -> WidgetHostManager,
    private val requestConfigureCode: Int
) {
    private var pendingOption: WidgetOption? = null
    private var pendingAutoMode: Boolean = false
    private var pendingPage: Int = 0
    private var pendingCell: Pair<Int, Int> = 0 to 0
    private var pendingScreenKey: String = "primary"
    private var pendingWidgetId: Int = AppWidgetManager.INVALID_APPWIDGET_ID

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
            pendingWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID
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

        if (host.bindAppWidgetIdIfAllowed(widgetId, option.providerInfo)) {
            configureOrPlace(widgetId)
        } else {
            bindLauncher.launch(host.createBindIntent(widgetId, option.providerInfo))
        }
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
            pendingWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID
        }
    }

    private fun configureOrPlace(widgetId: Int) {
        val needsConfig = runCatching {
            widgetHostManagerProvider().startConfigureIfNeeded(activity, widgetId, requestConfigureCode)
        }.getOrDefault(false)
        if (!needsConfig) addToGrid(widgetId) else pendingWidgetId = widgetId
    }

    private fun addToGrid(widgetId: Int) {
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
        pendingWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID
        pendingOption = null
    }
}
