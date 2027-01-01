package com.pocketlauncher.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsIgnoringVisibility
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableIntState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.zIndex
import androidx.core.view.WindowCompat

internal val LocalInlineModalScrimCounter = compositionLocalOf<MutableIntState?> { null }

/**
 * Draws the matching modal dim scrim over the top status bar and horizontal cutout strips
 * whenever an inline overlay dialog (`inlineOverlay = true`) is active inside an inset-padded
 * container, so the system bar is never left bright/un-dimmed.
 */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun InlineModalInsetScrim(
    activeCount: Int,
    immersiveMode: Boolean,
    modifier: Modifier = Modifier
) {
    if (immersiveMode || activeCount <= 0) return
    val density = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current
    val insets = WindowInsets.systemBarsIgnoringVisibility.union(WindowInsets.displayCutout)
    val topPx = insets.getTop(density).toFloat()
    val leftPx = insets.getLeft(density, layoutDirection).toFloat()
    val rightPx = insets.getRight(density, layoutDirection).toFloat()
    if (topPx <= 0f && leftPx <= 0f && rightPx <= 0f) return
    val scrimColor = Color.Black.copy(alpha = 0.52f)
    Box(
        modifier = modifier
            .fillMaxSize()
            .zIndex(55f)
            .drawBehind {
                if (topPx > 0f) {
                    drawRect(scrimColor, topLeft = Offset.Zero, size = Size(size.width, topPx))
                }
                val midH = (size.height - topPx).coerceAtLeast(0f)
                if (leftPx > 0f && midH > 0f) {
                    drawRect(scrimColor, topLeft = Offset(0f, topPx), size = Size(leftPx, midH))
                }
                if (rightPx > 0f && midH > 0f) {
                    drawRect(scrimColor, topLeft = Offset(size.width - rightPx, topPx), size = Size(rightPx, midH))
                }
            }
    )
}

@Composable
fun CompactDialog(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    maxWidth: Dp = 420.dp,
    maxHeight: Dp = 520.dp,
    widthFraction: Float = 1f,
    usePlatformDefaultWidth: Boolean = true,
    dimBehind: Boolean = true,
    inlineOverlay: Boolean = false,
    title: @Composable () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
    footer: @Composable RowScope.() -> Unit
) {
    val cardContent: @Composable () -> Unit = {
        val dialogShape = RoundedCornerShape(30.dp)
        Surface(
            shape = dialogShape,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            contentColor = MaterialTheme.colorScheme.onSurface,
            tonalElevation = 2.dp,
            shadowElevation = 0.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
            modifier = modifier
                .widthIn(max = maxWidth)
                .fillMaxWidth(widthFraction)
                .heightIn(max = maxHeight)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
        ) {
            Column(modifier = Modifier.fillMaxWidth().then(etchedGlass())) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 22.dp, end = 22.dp, top = 20.dp, bottom = 10.dp)
                ) {
                    title()
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .padding(horizontal = 22.dp)
                ) {
                    content()
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)
                ) {
                    footer()
                }
            }
        }
    }

    if (inlineOverlay) {
        val scrimCounter = LocalInlineModalScrimCounter.current
        DisposableEffect(dimBehind, scrimCounter) {
            if (dimBehind && scrimCounter != null) {
                scrimCounter.intValue += 1
            }
            onDispose {
                if (dimBehind && scrimCounter != null) {
                    scrimCounter.intValue = (scrimCounter.intValue - 1).coerceAtLeast(0)
                }
            }
        }
        BackHandler(enabled = true, onBack = onDismissRequest)
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .zIndex(60f)
                .background(if (dimBehind) Color.Black.copy(alpha = 0.52f) else Color.Transparent)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismissRequest
                )
                .padding(horizontal = 24.dp, vertical = 20.dp)
        ) {
            cardContent()
        }
    } else {
        Dialog(
            onDismissRequest = onDismissRequest,
            properties = DialogProperties(
                usePlatformDefaultWidth = usePlatformDefaultWidth,
                decorFitsSystemWindows = false
            )
        ) {
            ConfigureDialogWindow(dimBehind = dimBehind)
            cardContent()
        }
    }
}

@Composable
internal fun ConfigureDialogWindow(dimBehind: Boolean) {
    val view = androidx.compose.ui.platform.LocalView.current
    androidx.compose.runtime.SideEffect {
        val window = (view.parent as? androidx.compose.ui.window.DialogWindowProvider)?.window ?: return@SideEffect
        window.setWindowAnimations(0)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        @Suppress("DEPRECATION")
        window.statusBarColor = android.graphics.Color.TRANSPARENT
        @Suppress("DEPRECATION")
        window.navigationBarColor = android.graphics.Color.TRANSPARENT
        window.attributes = window.attributes.apply {
            layoutInDisplayCutoutMode = android.view.WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        }
        if (!dimBehind) {
            window.clearFlags(android.view.WindowManager.LayoutParams.FLAG_DIM_BEHIND)
        }
    }
}

@Composable
internal fun NoDialogDim() {
    ConfigureDialogWindow(dimBehind = false)
}

@Composable
fun CompactDialogButton(
    onClick: () -> Unit,
    enabled: Boolean = true,
    colors: ButtonColors = ButtonDefaults.textButtonColors(),
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit
) {
    TextButton(
        onClick = onClick,
        enabled = enabled,
        shape = CircleShape,
        modifier = modifier,
        colors = colors,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        content = content
    )
}

/**
 * Reusable confirmation dialog with built-in controller navigation (`DPAD_LEFT`/`DPAD_RIGHT`,
 * `A` confirm, `B` dismiss) for non-inline modal dialogs, eliminating repeated key-handling
 * boilerplate across settings and maintenance screens.
 */
@Composable
fun CompactConfirmDialog(
    title: String,
    body: String,
    confirmLabel: String,
    cancelLabel: String,
    destructive: Boolean = false,
    confirmEnabled: Boolean = true,
    inlineOverlay: Boolean = false,
    maxWidth: Dp = 380.dp,
    headerIcon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val dialogFocus = remember { FocusRequester() }
    var confirmFocused by remember { mutableStateOf(false) }

    if (!inlineOverlay) {
        LaunchedEffect(Unit) {
            runCatching { dialogFocus.requestFocus() }
        }
    }

    CompactDialog(
        onDismissRequest = { if (confirmEnabled) onDismiss() },
        inlineOverlay = inlineOverlay,
        maxWidth = maxWidth,
        modifier = if (!inlineOverlay) {
            Modifier
                .focusRequester(dialogFocus)
                .onPreviewKeyEventCompat(
                    onLeftRight = { confirmFocused = !confirmFocused },
                    onConfirm = {
                        if (confirmEnabled) {
                            if (confirmFocused) onConfirm() else onDismiss()
                        }
                    },
                    onBack = { if (confirmEnabled) onDismiss() }
                )
        } else Modifier,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (headerIcon != null) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (destructive) colors.errorContainer else colors.primaryContainer,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            androidx.compose.material3.Icon(
                                imageVector = headerIcon,
                                contentDescription = null,
                                tint = if (destructive) colors.onErrorContainer else colors.onPrimaryContainer,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                    }
                }
                androidx.compose.material3.Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold
                )
            }
        },
        content = {
            androidx.compose.material3.Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant
            )
        },
        footer = {
            androidx.compose.material3.OutlinedButton(
                onClick = { if (confirmEnabled) onDismiss() },
                shape = CircleShape,
                border = if (!confirmFocused) {
                    BorderStroke(2.dp, colors.primary)
                } else {
                    BorderStroke(1.dp, colors.outlineVariant)
                }
            ) {
                androidx.compose.material3.Text(cancelLabel)
            }
            androidx.compose.material3.Button(
                onClick = { if (confirmEnabled) onConfirm() },
                enabled = confirmEnabled,
                shape = CircleShape,
                colors = if (destructive) {
                    ButtonDefaults.buttonColors(
                        containerColor = colors.error,
                        contentColor = colors.onError
                    )
                } else {
                    ButtonDefaults.buttonColors()
                },
                border = if (confirmFocused) BorderStroke(2.dp, colors.onSurface) else null
            ) {
                androidx.compose.material3.Text(confirmLabel, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold)
            }
        }
    )
}

private fun Modifier.onPreviewKeyEventCompat(
    onLeftRight: () -> Unit,
    onConfirm: () -> Unit,
    onBack: () -> Unit
): Modifier = this
    .onPreviewKeyEvent { keyEvent ->
        val native = keyEvent.nativeKeyEvent
        if (native.action != android.view.KeyEvent.ACTION_DOWN) return@onPreviewKeyEvent false
        when (native.keyCode) {
            android.view.KeyEvent.KEYCODE_DPAD_LEFT,
            android.view.KeyEvent.KEYCODE_DPAD_RIGHT -> {
                onLeftRight()
                true
            }
            android.view.KeyEvent.KEYCODE_BUTTON_A,
            android.view.KeyEvent.KEYCODE_DPAD_CENTER,
            android.view.KeyEvent.KEYCODE_ENTER -> {
                onConfirm()
                true
            }
            android.view.KeyEvent.KEYCODE_BUTTON_B,
            android.view.KeyEvent.KEYCODE_BACK -> {
                onBack()
                true
            }
            else -> false
        }
    }
    .focusable()
