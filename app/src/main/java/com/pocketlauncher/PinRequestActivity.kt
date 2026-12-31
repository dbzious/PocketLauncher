package com.pocketlauncher

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.content.pm.LauncherApps
import android.os.Build
import android.os.Bundle
import android.view.KeyEvent
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.pocketlauncher.data.AppShortcutsManager
import com.pocketlauncher.data.GridConfig
import com.pocketlauncher.data.HomeGridRepository
import com.pocketlauncher.data.LauncherSettings
import com.pocketlauncher.display.DualDisplayManager
import com.pocketlauncher.ui.components.CompactDialogButton
import com.pocketlauncher.ui.theme.PocketLauncherTheme
import com.pocketlauncher.widget.WidgetHostManager
import kotlin.math.ceil

private data class ActivePinPayload(
    val request: LauncherApps.PinItemRequest,
    val isShortcut: Boolean,
    val itemLabel: String,
    val itemIcon: ImageBitmap?
)

class PinRequestActivity : ComponentActivity() {

    private val activePayload = mutableStateOf<ActivePinPayload?>(null)

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(LauncherSettings.localizedContext(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        LauncherSettings.load(applicationContext)
        val dualManager = DualDisplayManager(applicationContext)
        val isDualScreenActive = LauncherSettings.prefs.value.isDualScreenActive(
            dualManager.displayState.value.hasSecondaryDisplay
        )

        val initial = parsePinIntent(intent)
        if (initial == null) {
            finishCleanly()
            return
        }
        activePayload.value = initial

        setContent {
            val prefs by LauncherSettings.prefs.collectAsState()
            val payload = activePayload.value
            if (payload == null) {
                finishCleanly()
                return@setContent
            }
            var targetSecondary by remember(payload) { mutableStateOf(false) }
            // Controller focus slots:
            // When dual-screen: 0 = Top Screen, 1 = Bottom Screen, 2 = Cancel, 3 = Add
            // When single-screen: 2 = Cancel, 3 = Add
            var focusedSlot by remember(payload, isDualScreenActive) {
                mutableIntStateOf(if (isDualScreenActive) 0 else 3)
            }
            val dialogFocusRequester = remember { FocusRequester() }
            LaunchedEffect(payload) {
                runCatching { dialogFocusRequester.requestFocus() }
            }
            val confirmAdd = {
                val screenKey = if (isDualScreenActive && targetSecondary) "secondary" else "primary"
                val screenSettings = prefs.forScreen(screenKey == "secondary")
                val config = GridConfig(screenSettings.gridColumns, screenSettings.gridRows)
                val ok = if (payload.isShortcut) {
                    acceptPinnedShortcut(payload.request, screenKey, payload.itemLabel, config)
                } else {
                    acceptPinnedWidget(payload.request, screenKey, config)
                }
                Toast.makeText(
                    this@PinRequestActivity,
                    getString(if (ok) R.string.pin_added_success else R.string.error_no_more_space),
                    Toast.LENGTH_SHORT
                ).show()
                finishCleanly()
            }

            BackHandler(enabled = true) { finishCleanly() }

            PocketLauncherTheme(dynamicColor = prefs.primary.useDynamicColors, themeColor = prefs.primary.themeColor, customThemeColor = prefs.primary.customThemeColor, animationsEnabled = prefs.animationsEnabled) {
                // Render directly inside the translucent activity window (no nested Dialog sub-window)
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.55f))
                        .focusRequester(dialogFocusRequester)
                        .onPreviewKeyEvent { keyEvent ->
                            val native = keyEvent.nativeKeyEvent
                            if (native.action != KeyEvent.ACTION_DOWN) return@onPreviewKeyEvent false
                            when (native.keyCode) {
                                KeyEvent.KEYCODE_DPAD_LEFT -> {
                                    focusedSlot = when (focusedSlot) {
                                        1 -> 0
                                        3 -> 2
                                        else -> focusedSlot
                                    }
                                    true
                                }
                                KeyEvent.KEYCODE_DPAD_RIGHT -> {
                                    focusedSlot = when (focusedSlot) {
                                        0 -> 1
                                        2 -> 3
                                        else -> focusedSlot
                                    }
                                    true
                                }
                                KeyEvent.KEYCODE_DPAD_DOWN -> {
                                    if (isDualScreenActive && (focusedSlot == 0 || focusedSlot == 1)) {
                                        focusedSlot = 3
                                    }
                                    true
                                }
                                KeyEvent.KEYCODE_DPAD_UP -> {
                                    if (isDualScreenActive && (focusedSlot == 2 || focusedSlot == 3)) {
                                        focusedSlot = if (targetSecondary) 1 else 0
                                    }
                                    true
                                }
                                KeyEvent.KEYCODE_BUTTON_A,
                                KeyEvent.KEYCODE_DPAD_CENTER,
                                KeyEvent.KEYCODE_ENTER -> {
                                    when (focusedSlot) {
                                        0 -> targetSecondary = false
                                        1 -> targetSecondary = true
                                        2 -> finishCleanly()
                                        3 -> confirmAdd()
                                    }
                                    true
                                }
                                KeyEvent.KEYCODE_BUTTON_B,
                                KeyEvent.KEYCODE_BACK -> {
                                    finishCleanly()
                                    true
                                }
                                else -> false
                            }
                        }
                        .focusable()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = { finishCleanly() }
                        )
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        tonalElevation = 6.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 420.dp)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = {}
                            )
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 10.dp)
                            ) {
                                Text(
                                    text = stringResource(
                                        if (payload.isShortcut) R.string.pin_shortcut_title else R.string.pin_widget_title
                                    ),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    payload.itemIcon?.let { bmp ->
                                        Image(
                                            bitmap = bmp,
                                            contentDescription = payload.itemLabel,
                                            modifier = Modifier.size(48.dp)
                                        )
                                    }
                                    Text(
                                        text = payload.itemLabel,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }

                                if (isDualScreenActive) {
                                    Spacer(Modifier.height(2.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        PinScreenOptionTile(
                                            label = stringResource(R.string.settings_top_screen),
                                            topActive = true,
                                            bottomActive = false,
                                            selected = !targetSecondary,
                                            focused = focusedSlot == 0,
                                            onClick = {
                                                targetSecondary = false
                                                focusedSlot = 0
                                            },
                                            modifier = Modifier.weight(1f)
                                        )
                                        PinScreenOptionTile(
                                            label = stringResource(R.string.settings_bottom_screen),
                                            topActive = false,
                                            bottomActive = true,
                                            selected = targetSecondary,
                                            focused = focusedSlot == 1,
                                            onClick = {
                                                targetSecondary = true
                                                focusedSlot = 1
                                            },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)
                            ) {
                                CompactDialogButton(
                                    onClick = { finishCleanly() },
                                    modifier = if (focusedSlot == 2) {
                                        Modifier.border(2.dp, MaterialTheme.colorScheme.primary, CircleShape)
                                    } else Modifier
                                ) {
                                    Text(stringResource(R.string.action_cancel))
                                }
                                CompactDialogButton(
                                    onClick = confirmAdd,
                                    modifier = if (focusedSlot == 3) {
                                        Modifier.border(2.dp, MaterialTheme.colorScheme.primary, CircleShape)
                                    } else Modifier
                                ) {
                                    Text(stringResource(R.string.action_add))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val parsed = parsePinIntent(intent)
        if (parsed != null) {
            activePayload.value = parsed
        }
    }

    private fun parsePinIntent(intent: Intent?): ActivePinPayload? {
        if (intent == null) return null
        val launcherApps = getSystemService(LauncherApps::class.java) ?: return null
        val request = launcherApps.getPinItemRequest(intent) ?: return null
        if (!request.isValid) return null

        val isShortcut = request.requestType == LauncherApps.PinItemRequest.REQUEST_TYPE_SHORTCUT
        val isWidget = request.requestType == LauncherApps.PinItemRequest.REQUEST_TYPE_APPWIDGET
        if (!isShortcut && !isWidget) return null

        val densityDpi = resources.displayMetrics.densityDpi
        val itemLabel = if (isShortcut) {
            val info = request.shortcutInfo
            (info?.shortLabel ?: info?.longLabel ?: getString(R.string.app_name)).toString()
        } else {
            val info = request.getAppWidgetProviderInfo(applicationContext)
            info?.loadLabel(packageManager) ?: getString(R.string.menu_add_widget)
        }
        val itemIcon = runCatching {
            if (isShortcut) {
                request.shortcutInfo?.let { info ->
                    launcherApps.getShortcutIconDrawable(info, densityDpi)
                        ?.let { AppShortcutsManager.drawableToImageBitmap(it) }
                }
            } else {
                request.getAppWidgetProviderInfo(applicationContext)
                    ?.loadPreviewImage(applicationContext, densityDpi)
                    ?.let { AppShortcutsManager.drawableToImageBitmap(it) }
                    ?: request.getAppWidgetProviderInfo(applicationContext)
                        ?.loadIcon(applicationContext, densityDpi)
                        ?.let { AppShortcutsManager.drawableToImageBitmap(it) }
            }
        }.getOrNull()

        return ActivePinPayload(
            request = request,
            isShortcut = isShortcut,
            itemLabel = itemLabel,
            itemIcon = itemIcon
        )
    }

    private fun finishCleanly() {
        finish()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            overrideActivityTransition(OVERRIDE_TRANSITION_CLOSE, 0, 0)
        } else {
            @Suppress("DEPRECATION")
            overridePendingTransition(0, 0)
        }
    }

    private fun acceptPinnedShortcut(
        request: LauncherApps.PinItemRequest,
        screenKey: String,
        label: String,
        config: GridConfig
    ): Boolean {
        val info = request.shortcutInfo ?: return false
        if (!HomeGridRepository.hasSpaceForItem(applicationContext, screenKey, 1, 1, config)) {
            return false
        }
        if (!request.accept()) return false
        return HomeGridRepository.addPinnedShortcut(
            context = applicationContext,
            screenKey = screenKey,
            packageName = info.`package`,
            shortcutId = info.id,
            label = label,
            preferredPage = 0,
            config = config
        )
    }

    private fun acceptPinnedWidget(
        request: LauncherApps.PinItemRequest,
        screenKey: String,
        config: GridConfig
    ): Boolean {
        val providerInfo = request.getAppWidgetProviderInfo(applicationContext) ?: return false
        val density = resources.displayMetrics.density.coerceAtLeast(1f)
        val minW = (providerInfo.minWidth / density).coerceAtLeast(60f)
        val minH = (providerInfo.minHeight / density).coerceAtLeast(60f)
        val colSpan = ceil((minW + 20f) / 76f).toInt().coerceIn(1, config.columns)
        val rowSpan = ceil((minH + 20f) / 76f).toInt().coerceIn(1, config.rows)
        if (!HomeGridRepository.hasSpaceForItem(applicationContext, screenKey, colSpan, rowSpan, config)) {
            return false
        }

        val hostId = if (screenKey == "secondary") 1025 else 1024
        val manager = WidgetHostManager.getOrCreate(applicationContext, hostId)
        val widgetId = manager.allocateWidgetId()

        // Bind the widget ID first using launcher's widget bind grant, then notify the requesting app via accept(extras)
        val bound = runCatching {
            manager.appWidgetManager.bindAppWidgetIdIfAllowed(
                widgetId,
                providerInfo.profile,
                providerInfo.provider,
                null
            )
        }.getOrDefault(false)
        if (!bound) {
            manager.deleteWidgetId(widgetId)
            return false
        }

        val extras = Bundle().apply {
            putInt(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
        }
        val accepted = runCatching { request.accept(extras) }.getOrDefault(false)
        if (!accepted) {
            manager.deleteWidgetId(widgetId)
            return false
        }

        HomeGridRepository.loadItems(applicationContext, screenKey)
        val addedPage = HomeGridRepository.addWidgetAuto(
            context = applicationContext,
            screenKey = screenKey,
            appWidgetId = widgetId,
            preferredPage = 0,
            colSpan = colSpan,
            rowSpan = rowSpan,
            config = config
        )
        if (addedPage == null) {
            manager.deleteWidgetId(widgetId)
            return false
        }
        manager.startListening()
        manager.refreshActiveWidgets()
        return true
    }
}

@Composable
private fun PinScreenOptionTile(
    label: String,
    topActive: Boolean,
    bottomActive: Boolean,
    selected: Boolean,
    focused: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.surfaceContainerHighest
        } else {
            MaterialTheme.colorScheme.surfaceContainer
        },
        border = when {
            focused -> androidx.compose.foundation.BorderStroke(2.5.dp, MaterialTheme.colorScheme.primary)
            selected -> androidx.compose.foundation.BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.65f))
            else -> null
        },
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 30.dp, height = 18.dp)
                        .border(
                            width = if (topActive) 2.5.dp else 1.dp,
                            color = Color.White.copy(alpha = if (topActive) 1f else 0.45f),
                            shape = RoundedCornerShape(4.dp)
                        )
                )
                Box(
                    modifier = Modifier
                        .size(width = 24.dp, height = 18.dp)
                        .border(
                            width = if (bottomActive) 2.5.dp else 1.dp,
                            color = Color.White.copy(alpha = if (bottomActive) 1f else 0.45f),
                            shape = RoundedCornerShape(4.dp)
                        )
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                maxLines = 1
            )
        }
    }
}
