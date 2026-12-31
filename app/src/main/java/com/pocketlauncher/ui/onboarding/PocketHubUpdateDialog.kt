package com.pocketlauncher.ui.onboarding

import android.view.KeyEvent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.pocketlauncher.R

internal const val KEY_V10_POCKET_HUB_POPUP_SHOWN = "v10_pocket_hub_popup_shown"

/**
 * Pure policy determining whether the v1.0 PocketHub update card should be displayed
 * when an existing user upgrades to 1.0+.
 */
internal fun shouldShowV10PocketHubPopup(
    isFreshInstall: Boolean,
    welcomeTourPending: Boolean,
    currentVersionName: String,
    previousVersionName: String?,
    alreadyShown: Boolean,
    pocketHubAlreadyEnabled: Boolean = false
): Boolean {
    if (alreadyShown || isFreshInstall || welcomeTourPending || pocketHubAlreadyEnabled) return false
    if (!currentVersionName.startsWith("1.")) return false
    return previousVersionName == null || !previousVersionName.startsWith("1.")
}

/**
 * Material 3 Expressive v1.0 update card introducing PocketHub with a direct enable toggle
 * and full touch + gamepad navigation (Y toggles PocketHub, A/B/Back dismisses).
 */
@Composable
fun PocketHubUpdateDialog(
    pocketHubEnabled: Boolean,
    showGamepadBadges: Boolean,
    onTogglePocketHub: (Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        com.pocketlauncher.ui.components.ConfigureDialogWindow(dimBehind = true)
        val colors = MaterialTheme.colorScheme
        val dialogFocusRequester = remember { FocusRequester() }
        LaunchedEffect(Unit) { runCatching { dialogFocusRequester.requestFocus() } }

        Surface(
            shape = RoundedCornerShape(28.dp),
            color = colors.surfaceContainerHigh,
            tonalElevation = 6.dp,
            shadowElevation = 12.dp,
            border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.45f)),
            modifier = Modifier
                .fillMaxWidth(0.88f)
                .widthIn(max = 430.dp)
                .focusRequester(dialogFocusRequester)
                .onPreviewKeyEvent { keyEvent ->
                    val native = keyEvent.nativeKeyEvent
                    when (native.keyCode) {
                        KeyEvent.KEYCODE_BUTTON_Y -> {
                            if (native.action == KeyEvent.ACTION_UP) onTogglePocketHub(!pocketHubEnabled)
                            true
                        }
                        KeyEvent.KEYCODE_BUTTON_A,
                        KeyEvent.KEYCODE_DPAD_CENTER,
                        KeyEvent.KEYCODE_ENTER,
                        KeyEvent.KEYCODE_BUTTON_B,
                        KeyEvent.KEYCODE_BACK -> {
                            if (native.action == KeyEvent.ACTION_UP) onDismiss()
                            true
                        }
                        else -> false
                    }
                }
                .focusable()
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Hero banner
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(108.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(colors.primaryContainer, colors.tertiaryContainer)
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawCircle(
                            colors.primary.copy(alpha = 0.12f),
                            radius = size.minDimension * 0.58f,
                            center = Offset(size.width * 0.85f, size.height * 0.16f)
                        )
                        drawCircle(
                            colors.tertiary.copy(alpha = 0.14f),
                            radius = size.minDimension * 0.34f,
                            center = Offset(size.width * 0.14f, size.height * 0.86f)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = colors.primary.copy(alpha = 0.18f),
                        border = BorderStroke(1.5.dp, colors.primary.copy(alpha = 0.45f)),
                        modifier = Modifier.size(62.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.SportsEsports,
                                contentDescription = null,
                                tint = colors.onPrimaryContainer,
                                modifier = Modifier.size(34.dp)
                            )
                        }
                    }
                    Surface(
                        shape = CircleShape,
                        color = colors.primary,
                        contentColor = colors.onPrimary,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(10.dp)
                    ) {
                        Text(
                            text = "v1.0",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = stringResource(R.string.whats_new_10_pocket_hub_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = colors.onSurface
                    )
                    Text(
                        text = stringResource(R.string.whats_new_10_pocket_hub_body),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant
                    )
                }

                // Feature pills
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        R.string.pocket_hub_pill_library,
                        R.string.pocket_hub_pill_themes,
                        R.string.pocket_hub_pill_scraper,
                        R.string.pocket_hub_pill_achievements,
                        R.string.pocket_hub_pill_widgets
                    ).forEach { labelRes ->
                        Surface(
                            shape = CircleShape,
                            color = colors.secondaryContainer
                        ) {
                            Text(
                                text = stringResource(labelRes),
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }

                // Interactive toggle card (disabled by default)
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = colors.surfaceContainerLow,
                    border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .clickable { onTogglePocketHub(!pocketHubEnabled) }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = stringResource(R.string.settings_pocket_hub_enable),
                            style = MaterialTheme.typography.bodyLarge,
                            color = colors.onSurface,
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 8.dp)
                        )
                        if (showGamepadBadges) {
                            Surface(
                                shape = CircleShape,
                                color = colors.secondaryContainer,
                                modifier = Modifier.padding(end = 10.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.gamepad_btn_y),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.onSecondaryContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                        Switch(
                            checked = pocketHubEnabled,
                            onCheckedChange = onTogglePocketHub
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    Button(onClick = onDismiss) {
                        if (showGamepadBadges) {
                            Surface(
                                shape = CircleShape,
                                color = colors.onPrimary.copy(alpha = 0.22f)
                            ) {
                                Text(
                                    text = stringResource(R.string.gamepad_btn_b),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.onPrimary,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                            Spacer(Modifier.size(8.dp))
                        }
                        Text(stringResource(R.string.whats_new_08_bottom_hub_dismiss))
                    }
                }
            }
        }
    }
}
