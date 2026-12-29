package com.pocketlauncher.ui.settings

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.pocketlauncher.ui.theme.animSpecOrSnap

internal data class SettingsControlCallbacks(
    val onActivate: (() -> Unit)? = null,
    val onLeft: (() -> Unit)? = null,
    val onRight: (() -> Unit)? = null
)

private class SettingsControlEntry(
    var y: Float = Float.MAX_VALUE,
    var verticalGroup: Any? = null,
    var callbacks: SettingsControlCallbacks = SettingsControlCallbacks()
)

internal class SettingsFocusController {
    var focusedKey by mutableStateOf<Any?>(null)
    var hintVisible by mutableStateOf(false)
    var interactionTick by mutableIntStateOf(0)
    var suppressNextBringIntoView = false
    private val entries = mutableMapOf<Any, SettingsControlEntry>()

    fun canActivate(): Boolean = focusedKey == null || entries[focusedKey]?.callbacks?.onActivate != null
    fun canAdjust(): Boolean = entries[focusedKey]?.callbacks?.let { it.onLeft != null || it.onRight != null } == true

    fun updateCallbacks(key: Any, callbacks: SettingsControlCallbacks, verticalGroup: Any?) {
        val entry = entries.getOrPut(key) { SettingsControlEntry() }
        entry.callbacks = callbacks
        entry.verticalGroup = verticalGroup
    }

    fun updateY(key: Any, y: Float) {
        val entry = entries.getOrPut(key) { SettingsControlEntry() }
        entry.y = y
    }

    fun unregister(key: Any) {
        entries.remove(key)
        if (focusedKey == key) {
            focusedKey = null
        }
    }

    private fun sortedKeys(): List<Any> {
        return entries.entries.sortedBy { it.value.y }.map { it.key }
    }

    fun moveDown() {
        val group = entries[focusedKey]?.verticalGroup
        val keys = sortedKeys().filter { it == focusedKey || group == null || entries[it]?.verticalGroup !== group }
        if (keys.isEmpty()) return
        val idx = keys.indexOf(focusedKey)
        focusedKey = if (idx < 0) keys.first() else keys[(idx + 1).coerceAtMost(keys.lastIndex)]
        hintVisible = true
        interactionTick++
    }

    fun moveUp() {
        val group = entries[focusedKey]?.verticalGroup
        val keys = sortedKeys().filter { it == focusedKey || group == null || entries[it]?.verticalGroup !== group }
        if (keys.isEmpty()) return
        val idx = keys.indexOf(focusedKey)
        focusedKey = if (idx < 0) keys.first() else keys[(idx - 1).coerceAtLeast(0)]
        hintVisible = true
        interactionTick++
    }

    fun hasPositionedEntry(skipKey: Any? = null): Boolean =
        entries.any { (k, v) -> k != skipKey && v.y < Float.MAX_VALUE }

    fun hasEntry(key: Any): Boolean = entries[key]?.let { it.y < Float.MAX_VALUE } == true

    fun focusFirst(skipKey: Any? = null) {
        val keys = sortedKeys().let { if (skipKey != null) it.filter { k -> k != skipKey } else it }
        if (keys.isEmpty()) return
        focusedKey = keys.first()
        hintVisible = true
        interactionTick++
    }

    fun focusLast() {
        val keys = sortedKeys()
        if (keys.isEmpty()) return
        focusedKey = keys.last()
        hintVisible = true
        interactionTick++
    }

    fun clear() {
        focusedKey = null
        hintVisible = false
    }

    fun hideHint() {
        hintVisible = false
    }

    fun focus(key: Any, bringIntoView: Boolean = true) {
        if (key in entries) {
            if (!bringIntoView) suppressNextBringIntoView = true
            focusedKey = key
            hintVisible = true
            interactionTick++
        }
    }

    fun triggerActivate() {
        hintVisible = true
        interactionTick++
        val keys = sortedKeys()
        if (focusedKey == null && keys.isNotEmpty()) {
            focusedKey = keys.first()
            return
        }
        entries[focusedKey]?.callbacks?.onActivate?.invoke()
    }

    fun triggerLeft() {
        hintVisible = true
        interactionTick++
        val keys = sortedKeys()
        if (focusedKey == null && keys.isNotEmpty()) {
            focusedKey = keys.first()
            return
        }
        entries[focusedKey]?.callbacks?.onLeft?.invoke()
    }

    fun triggerRight() {
        hintVisible = true
        interactionTick++
        val keys = sortedKeys()
        if (focusedKey == null && keys.isNotEmpty()) {
            focusedKey = keys.first()
            return
        }
        entries[focusedKey]?.callbacks?.onRight?.invoke()
    }
}

internal val SCOPE_SELECTOR_FOCUS_KEY = Any()

internal val LocalSettingsFocus = compositionLocalOf<SettingsFocusController?> { null }

@OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)
internal fun Modifier.settingsFocusable(
    onActivate: (() -> Unit)? = null,
    onLeft: (() -> Unit)? = null,
    onRight: (() -> Unit)? = null,
    focusKey: Any? = null,
    verticalGroup: Any? = null
): Modifier = composed {
    val controller = LocalSettingsFocus.current
        ?: return@composed this.padding(horizontal = 10.dp, vertical = 6.dp)
    val key = focusKey ?: remember { Any() }
    val callbacks = SettingsControlCallbacks(onActivate, onLeft, onRight)
    SideEffect {
        controller.updateCallbacks(key, callbacks, verticalGroup)
    }
    DisposableEffect(key) {
        onDispose { controller.unregister(key) }
    }
    val bringIntoViewRequester = remember { BringIntoViewRequester() }
    val isFocused = controller.focusedKey == key
    val showFocusHighlight = isFocused && controller.hintVisible
    val focusAlpha by animateFloatAsState(
        targetValue = if (showFocusHighlight) 1f else 0f,
        animationSpec = animSpecOrSnap(tween(if (showFocusHighlight) 140 else 380)),
        label = "settingsFocusAlpha"
    )
    val density = LocalDensity.current
    val focusSize = remember { arrayOf(IntSize.Zero) }

    LaunchedEffect(isFocused) {
        if (isFocused) {
            if (controller.suppressNextBringIntoView) {
                controller.suppressNextBringIntoView = false
            } else {
                val margin = with(density) { 24.dp.toPx() }
                val size = focusSize[0]
                bringIntoViewRequester.bringIntoView(
                    androidx.compose.ui.geometry.Rect(0f, -margin, size.width.toFloat(), size.height + margin)
                )
            }
        }
    }

    this
        .then(Modifier.onSizeChanged { focusSize[0] = it })
        .onGloballyPositioned { coords ->
            controller.updateY(key, coords.positionInWindow().y)
        }
        .bringIntoViewRequester(bringIntoViewRequester)
        .then(
            if (focusAlpha > 0.01f) {
                Modifier
                    .background(
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.12f * focusAlpha),
                        RoundedCornerShape(14.dp)
                    )
                    .border(
                        2.dp,
                        MaterialTheme.colorScheme.primary.copy(alpha = focusAlpha),
                        RoundedCornerShape(14.dp)
                    )
            } else {
                Modifier
            }
        )
        .padding(horizontal = 10.dp, vertical = 6.dp)
}

@Composable
internal fun SettingsScrollbar(
    scrollState: ScrollState,
    visible: Boolean,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    var trackHeightPx by remember { mutableIntStateOf(0) }
    val thumbHeightDp = 46.dp
    val thumbHeightPx = with(density) { thumbHeightDp.toPx() }
    val verticalPadPx = with(density) { 10.dp.toPx() }
    val showThumb = visible && scrollState.maxValue > 0 && trackHeightPx > thumbHeightPx
    val thumbAlpha by animateFloatAsState(
        targetValue = if (showThumb) 1f else 0f,
        animationSpec = animSpecOrSnap(tween(150)),
        label = "settingsScrollThumbAlpha"
    )
    Box(
        modifier = modifier
            .fillMaxHeight()
            .width(12.dp)
            .onSizeChanged { trackHeightPx = it.height }
    ) {
        if (thumbAlpha > 0.01f && scrollState.maxValue > 0 && trackHeightPx > thumbHeightPx) {
            val travelPx = (trackHeightPx - thumbHeightPx - verticalPadPx * 2f).coerceAtLeast(0f)
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(end = 6.dp)
                    .graphicsLayer {
                        val fraction = if (scrollState.maxValue > 0) {
                            (scrollState.value.toFloat() / scrollState.maxValue.toFloat()).coerceIn(0f, 1f)
                        } else 0f
                        translationY = verticalPadPx + travelPx * fraction
                        alpha = thumbAlpha
                    }
                    .width(4.dp)
                    .height(thumbHeightDp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary)
            )
        }
    }
}
