package com.pocketlauncher.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.pocketlauncher.R
import com.pocketlauncher.data.LauncherPrefs
import com.pocketlauncher.input.GamepadAction
import com.pocketlauncher.input.GamepadButton
import com.pocketlauncher.input.GamepadDispatcher
import com.pocketlauncher.input.GamepadHint

internal fun gamepadBindingForHint(hint: GamepadHint, prefs: LauncherPrefs): Pair<GamepadButton, Boolean>? = gamepadBindingsForHint(hint, prefs).firstOrNull()

internal fun gamepadBindingsForHint(hint: GamepadHint, prefs: LauncherPrefs): List<Pair<GamepadButton, Boolean>> = buildList {
    hint.buttonOverride?.let { add(it to hint.isHoldOverride); return@buildList }
    prefs.gamepadShortBindings.forEach { (button, command) -> if (command.action == hint.action) add(button to false) }
    prefs.gamepadLongBindings.forEach { (button, command) -> if (command.action == hint.action) add(button to true) }
}

@Composable
fun GamepadHints(hints: List<GamepadHint>, prefs: LauncherPrefs, dispatcher: GamepadDispatcher?, transparency: Float, modifier: Modifier = Modifier) {
    val ignored = setOf(GamepadAction.DPAD_UP, GamepadAction.DPAD_DOWN, GamepadAction.DPAD_LEFT, GamepadAction.DPAD_RIGHT, GamepadAction.QUICK_LAUNCH_L3, GamepadAction.QUICK_LAUNCH_R3)
    val entries = hints.filterNot { it.action in ignored }.flatMap { hint ->
        gamepadBindingsForHint(hint, prefs).filterNot { it.first == GamepadButton.L3 || it.first == GamepadButton.R3 }.map { hint to it }
    }
    val scroll = rememberScrollState()
    LaunchedEffect(entries) { scroll.scrollTo(0) }
    LaunchedEffect(scroll.maxValue, dispatcher) { dispatcher?.hintScrollable = scroll.maxValue > 0 }
    DisposableEffect(dispatcher) {
        onDispose { dispatcher?.hintScrollable = false; dispatcher?.hintStickX = 0f; dispatcher?.hintBounds = androidx.compose.ui.geometry.Rect.Zero }
    }
    val stickX = dispatcher?.hintStickX ?: 0f
    LaunchedEffect(stickX, scroll.maxValue) {
        if (stickX == 0f || scroll.maxValue == 0) return@LaunchedEffect
        var lastFrame = 0L
        while (true) {
            val now = withFrameNanos { it }
            if (lastFrame != 0L) scroll.scrollBy(stickX * 750f * ((now - lastFrame).coerceAtMost(50_000_000L) / 1_000_000_000f))
            lastFrame = now
        }
    }
    if (entries.isEmpty()) return
    val tint = androidx.compose.ui.graphics.lerp(MaterialTheme.colorScheme.surfaceContainerLow, MaterialTheme.colorScheme.primaryContainer, .20f)
        .copy(alpha = (1f - transparency.coerceIn(0f, 1f)).coerceAtLeast(.92f))
    Column(
        modifier = modifier
            .fillMaxWidth()
            .onGloballyPositioned { c -> dispatcher?.hintBounds = androidx.compose.ui.geometry.Rect(c.positionInWindow(), androidx.compose.ui.geometry.Size(c.size.width.toFloat(), c.size.height.toFloat())) }
            .background(tint)
            .then(etchedGlass())
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = {})
    ) {
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f), thickness = 0.75.dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                .drawWithContent {
                    drawContent()
                    val edge = 24.dp.toPx().coerceAtMost(size.width / 2f)
                    if (scroll.value > 0) drawRect(Brush.horizontalGradient(listOf(Color.Transparent, Color.Black), 0f, edge), blendMode = BlendMode.DstIn)
                    if (scroll.value < scroll.maxValue) drawRect(Brush.horizontalGradient(listOf(Color.Black, Color.Transparent), size.width - edge, size.width), topLeft = Offset(size.width - edge, 0f), size = androidx.compose.ui.geometry.Size(edge, size.height), blendMode = BlendMode.DstIn)
                }
                .horizontalScroll(scroll)
                .padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            entries.forEach { (hint, binding) ->
                val label = stringResource(binding.first.labelRes)
                val button = if (binding.second) stringResource(R.string.gamepad_hold_fmt, label) else label
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
                    ) {
                        Text(
                            text = button,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    Text(
                        text = stringResource(hint.labelRes),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1
                    )
                }
            }
        }
    }
}
