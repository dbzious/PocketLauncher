package com.pocketlauncher.ui.components

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp

private fun Modifier.verticalFade(
    canScrollBack: () -> Boolean,
    canScrollForward: () -> Boolean,
    topOnly: Boolean = false
): Modifier =
    graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }.drawWithContent {
        drawContent()
        val edge = 24.dp.toPx().coerceAtMost(size.height / 2f)
        if (edge > 0 && canScrollBack()) drawRect(
            Brush.verticalGradient(listOf(Color.Transparent, Color.Black), 0f, edge),
            size = Size(size.width, edge), blendMode = BlendMode.DstIn
        )
        if (!topOnly && edge > 0 && canScrollForward()) drawRect(
            Brush.verticalGradient(listOf(Color.Black, Color.Transparent), size.height - edge, size.height),
            topLeft = Offset(0f, size.height - edge), size = Size(size.width, edge), blendMode = BlendMode.DstIn
        )
    }

fun Modifier.verticalFade(state: ScrollState, topOnly: Boolean = false): Modifier =
    verticalFade({ state.canScrollBackward }, { state.canScrollForward }, topOnly = topOnly)
fun Modifier.verticalFade(state: LazyListState, topOnly: Boolean = false): Modifier =
    verticalFade({ state.canScrollBackward }, { state.canScrollForward }, topOnly = topOnly)
fun Modifier.verticalFade(state: androidx.compose.foundation.lazy.grid.LazyGridState, topOnly: Boolean = false): Modifier =
    verticalFade({ state.canScrollBackward }, { state.canScrollForward }, topOnly = topOnly)
fun Modifier.horizontalFade(state: ScrollState, glowColor: Color = Color.Transparent): Modifier =
    graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }.drawWithContent {
        drawContent()
        val edge = 32.dp.toPx().coerceAtMost(size.width / 2f)
        if (edge > 0f && state.canScrollBackward) {
            drawRect(
                Brush.horizontalGradient(listOf(Color.Transparent, Color.Black), 0f, edge),
                size = Size(edge, size.height),
                blendMode = BlendMode.DstIn
            )
            if (glowColor.alpha > 0f) {
                drawRect(
                    Brush.horizontalGradient(listOf(glowColor, Color.Transparent), 0f, edge * 0.7f),
                    size = Size(edge * 0.7f, size.height)
                )
            }
        }
        if (edge > 0f && state.canScrollForward) {
            drawRect(
                Brush.horizontalGradient(listOf(Color.Black, Color.Transparent), size.width - edge, size.width),
                topLeft = Offset(size.width - edge, 0f),
                size = Size(edge, size.height),
                blendMode = BlendMode.DstIn
            )
            if (glowColor.alpha > 0f) {
                drawRect(
                    Brush.horizontalGradient(listOf(Color.Transparent, glowColor), size.width - edge * 0.7f, size.width),
                    topLeft = Offset(size.width - edge * 0.7f, 0f),
                    size = Size(edge * 0.7f, size.height)
                )
            }
        }
    }
fun Modifier.fadingVerticalScroll(enabled: Boolean = true): Modifier = composed {
    val state = rememberScrollState()
    verticalFade(state).verticalScroll(state, enabled = enabled)
}

@Composable
fun FadingLazyColumn(
    modifier: Modifier = Modifier,
    state: LazyListState = rememberLazyListState(),
    contentPadding: PaddingValues = PaddingValues(0.dp),
    verticalArrangement: Arrangement.Vertical = Arrangement.Top,
    userScrollEnabled: Boolean = true,
    content: LazyListScope.() -> Unit
) {
    LazyColumn(
        modifier = modifier.verticalFade({ state.canScrollBackward }, { state.canScrollForward }),
        state = state, contentPadding = contentPadding, verticalArrangement = verticalArrangement,
        userScrollEnabled = userScrollEnabled, content = content
    )
}
