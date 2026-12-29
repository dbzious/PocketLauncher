package com.pocketlauncher.ui.home

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.pocketlauncher.input.GamepadAction

internal fun editFooterActions(dualScreen: Boolean, canDeletePage: Boolean): List<Int> =
    listOfNotNull(3, 4, 5.takeIf { dualScreen }, 6.takeIf { canDeletePage }, 7)

internal fun nextEditFooterFocus(current: Int, action: GamepadAction, actions: List<Int>): Int = when (action) {
    GamepadAction.DPAD_LEFT -> actions.lastOrNull { it < current } ?: actions.first()
    GamepadAction.DPAD_RIGHT -> actions.firstOrNull { it > current } ?: actions.last()
    GamepadAction.DPAD_UP, GamepadAction.BACK -> -1
    else -> current
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun EditFooterButton(focused: Boolean, onClick: () -> Unit, content: @Composable RowScope.() -> Unit) {
    val requester = remember { BringIntoViewRequester() }
    LaunchedEffect(focused) { if (focused) requester.bringIntoView() }
    val scale by animateFloatAsState(
        targetValue = if (focused) 1.05f else 1f,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "editFooterScale"
    )
    FilledTonalButton(
        onClick = onClick,
        shape = CircleShape,
        modifier = Modifier
            .bringIntoViewRequester(requester)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .then(if (focused) Modifier.border(2.dp, MaterialTheme.colorScheme.primary, CircleShape) else Modifier),
        content = content
    )
}

@Composable
internal fun rememberEditFooterScroll(stick: Float, dialogOpen: Boolean): androidx.compose.foundation.ScrollState {
    val state = androidx.compose.foundation.rememberScrollState()
    LaunchedEffect(stick, dialogOpen) {
        while (stick != 0f && !dialogOpen) {
            state.scrollTo((state.value + stick * 18f).toInt().coerceIn(0, state.maxValue))
            kotlinx.coroutines.delay(16)
        }
    }
    return state
}
