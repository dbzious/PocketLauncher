package com.pocketlauncher.ui.components

import android.app.WallpaperManager
import android.view.KeyEvent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.pocketlauncher.R
import com.pocketlauncher.ui.theme.themeColorChoices
import com.pocketlauncher.ui.theme.themeColorDisplayOrder
import kotlin.math.atan2
import kotlin.math.hypot

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ThemeColorChoices(selected: Int, customColor: Int, enabled: Boolean, onSelect: (Int) -> Unit, onCustom: () -> Unit, modifier: Modifier = Modifier) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp), modifier = modifier.alpha(if (enabled) 1f else .45f)) {
        themeColorDisplayOrder.forEach { index ->
            val color = if (index == 12) Color(customColor) else themeColorChoices[index]
            var isFocused by remember { mutableStateOf(false) }
            val action = { if (index == 12) onCustom() else onSelect(index) }
            Box(
                Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(color)
                    .then(if (isFocused) Modifier.border(2.5.dp, MaterialTheme.colorScheme.onSurface, CircleShape) else Modifier)
                    .onFocusChanged { isFocused = it.isFocused }
                    .onPreviewKeyEvent { ev ->
                        if (!enabled) return@onPreviewKeyEvent false
                        val native = ev.nativeKeyEvent
                        if (native.action == KeyEvent.ACTION_DOWN &&
                            (native.keyCode == KeyEvent.KEYCODE_BUTTON_A || native.keyCode == KeyEvent.KEYCODE_DPAD_CENTER || native.keyCode == KeyEvent.KEYCODE_ENTER)
                        ) {
                            action()
                            true
                        } else false
                    }
                    .focusable(enabled = enabled)
                    .clickable(enabled = enabled, onClick = action),
                contentAlignment = Alignment.Center
            ) {
                if (selected == index) Icon(Icons.Rounded.Check, contentDescription = stringResource(R.string.settings_theme_color_selected), tint = Color.White)
                else if (index == 12) Text("+", color = Color.White, style = MaterialTheme.typography.titleLarge)
            }
        }
        var customBtnFocused by remember { mutableStateOf(false) }
        TextButton(
            onClick = onCustom,
            enabled = enabled,
            modifier = Modifier
                .onFocusChanged { customBtnFocused = it.isFocused }
                .then(if (customBtnFocused) Modifier.border(2.dp, MaterialTheme.colorScheme.primary, CircleShape) else Modifier)
        ) { Text(stringResource(R.string.theme_color_custom)) }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CustomThemeColorDialog(initialColor: Int, onDismiss: () -> Unit, onApply: (Int) -> Unit) {
    val context = LocalContext.current
    val initialFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { initialFocus.requestFocus() } }
    val initialHsv = remember(initialColor) { FloatArray(3).also { android.graphics.Color.colorToHSV(initialColor, it) } }
    var hue by remember(initialColor) { mutableFloatStateOf(initialHsv[0]) }
    var saturation by remember(initialColor) { mutableFloatStateOf(initialHsv[1]) }
    var brightness by remember(initialColor) { mutableFloatStateOf(initialHsv[2]) }
    var color by remember(initialColor) { mutableIntStateOf(initialColor) }
    var hex by remember(initialColor) { mutableStateOf(String.format(java.util.Locale.ROOT, "%06X", initialColor and 0xFFFFFF)) }
    fun setColor(value: Int) {
        color = value or 0xFF000000.toInt()
        hex = String.format(java.util.Locale.ROOT, "%06X", color and 0xFFFFFF)
        val components = FloatArray(3).also { android.graphics.Color.colorToHSV(color, it) }
        hue = components[0]; saturation = components[1]; brightness = components[2]
    }
    fun setHsv(h: Float = hue, s: Float = saturation, v: Float = brightness) {
        hue = h.coerceIn(0f, 360f); saturation = s.coerceIn(0f, 1f); brightness = v.coerceIn(0f, 1f)
        color = android.graphics.Color.HSVToColor(floatArrayOf(hue, saturation, brightness))
        hex = String.format(java.util.Locale.ROOT, "%06X", color and 0xFFFFFF)
    }
    val wallpaper = remember(context) { runCatching { WallpaperManager.getInstance(context).getWallpaperColors(WallpaperManager.FLAG_SYSTEM) }.getOrNull() }

    CompactDialog(
        onDismissRequest = onDismiss,
        maxWidth = 440.dp,
        maxHeight = 600.dp,
        modifier = Modifier.onPreviewKeyEvent { ev ->
            val native = ev.nativeKeyEvent
            if (native.action == KeyEvent.ACTION_DOWN &&
                (native.keyCode == KeyEvent.KEYCODE_BUTTON_B || native.keyCode == KeyEvent.KEYCODE_BACK)
            ) {
                onDismiss()
                true
            } else false
        },
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(Color(color))
                        .border(1.5.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
                )
                Text(
                    text = stringResource(R.string.theme_color_custom_title),
                    style = MaterialTheme.typography.titleLarge
                )
            }
        },
        content = {
            Column(
                Modifier
                    .fillMaxWidth()
                    .fadingVerticalScroll(),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                var wheelSize by remember { mutableFloatStateOf(1f) }
                fun updateWheel(pos: Offset) {
                    val center = wheelSize / 2f
                    val x = pos.x - center; val y = pos.y - center
                    val h = ((Math.toDegrees(atan2(y.toDouble(), x.toDouble())) + 360.0) % 360.0).toFloat()
                    setHsv(h = h, s = (hypot(x, y) / center).coerceIn(0f, 1f))
                }
                val hues = (0..12).map { Color(android.graphics.Color.HSVToColor(floatArrayOf(it * 30f, 1f, 1f))) }
                Canvas(
                    Modifier
                        .align(Alignment.CenterHorizontally)
                        .size(164.dp)
                        .pointerInput(Unit) { detectTapGestures { updateWheel(it) } }
                        .pointerInput(Unit) { detectDragGestures { change, _ -> updateWheel(change.position); change.consume() } }
                ) {
                    wheelSize = size.minDimension
                    drawCircle(brush = Brush.sweepGradient(hues))
                    drawCircle(brush = Brush.radialGradient(listOf(Color.White, Color.Transparent), radius = size.minDimension / 2f))
                }

                ColorSliderRow(
                    label = stringResource(R.string.theme_color_hue),
                    value = hue,
                    valueRange = 0f..360f,
                    step = 10f,
                    onValueChange = { setHsv(h = it) },
                    modifier = Modifier.focusRequester(initialFocus)
                )
                ColorSliderRow(
                    label = stringResource(R.string.theme_color_saturation),
                    value = saturation,
                    valueRange = 0f..1f,
                    step = 0.05f,
                    onValueChange = { setHsv(s = it) }
                )
                ColorSliderRow(
                    label = stringResource(R.string.theme_color_brightness),
                    value = brightness,
                    valueRange = 0f..1f,
                    step = 0.05f,
                    onValueChange = { setHsv(v = it) }
                )

                OutlinedTextField(
                    value = hex,
                    onValueChange = { raw ->
                        hex = raw.removePrefix("#").take(6)
                        if (hex.length == 6) hex.toLongOrNull(16)?.let { setColor(it.toInt()) }
                    },
                    label = { Text(stringResource(R.string.theme_color_hex)) },
                    prefix = { Text("#") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                val wallpaperColors = listOfNotNull(wallpaper?.primaryColor, wallpaper?.secondaryColor, wallpaper?.tertiaryColor)
                if (wallpaperColors.isNotEmpty()) {
                    Text(stringResource(R.string.theme_color_wallpaper), style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        wallpaperColors.forEach { sample ->
                            val sampleColor = sample.toArgb() or 0xFF000000.toInt()
                            var swatchFocused by remember { mutableStateOf(false) }
                            Box(
                                Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(Color(sampleColor))
                                    .then(
                                        if (swatchFocused) Modifier.border(2.5.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                                        else Modifier
                                    )
                                    .onFocusChanged { swatchFocused = it.isFocused }
                                    .onPreviewKeyEvent { ev ->
                                        val native = ev.nativeKeyEvent
                                        if (native.action == KeyEvent.ACTION_DOWN &&
                                            (native.keyCode == KeyEvent.KEYCODE_BUTTON_A || native.keyCode == KeyEvent.KEYCODE_DPAD_CENTER || native.keyCode == KeyEvent.KEYCODE_ENTER)
                                        ) {
                                            setColor(sampleColor)
                                            true
                                        } else false
                                    }
                                    .focusable()
                                    .clickable { setColor(sampleColor) },
                                contentAlignment = Alignment.Center
                            ) {
                                if (color == sampleColor) {
                                    Icon(
                                        Icons.Rounded.Check,
                                        contentDescription = stringResource(R.string.settings_theme_color_selected),
                                        tint = if (Color(sampleColor).luminance() > .5f) Color.Black else Color.White
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        footer = {
            var cancelFocused by remember { mutableStateOf(false) }
            var applyFocused by remember { mutableStateOf(false) }
            CompactDialogButton(
                onClick = onDismiss,
                modifier = Modifier
                    .onFocusChanged { cancelFocused = it.isFocused }
                    .then(if (cancelFocused) Modifier.border(2.dp, MaterialTheme.colorScheme.primary, CircleShape) else Modifier)
                    .onPreviewKeyEvent { ev ->
                        val native = ev.nativeKeyEvent
                        if (native.action == KeyEvent.ACTION_DOWN &&
                            (native.keyCode == KeyEvent.KEYCODE_BUTTON_A || native.keyCode == KeyEvent.KEYCODE_DPAD_CENTER || native.keyCode == KeyEvent.KEYCODE_ENTER)
                        ) {
                            onDismiss()
                            true
                        } else false
                    }
            ) {
                Text(stringResource(R.string.theme_color_cancel))
            }
            CompactDialogButton(
                onClick = { onApply(color) },
                modifier = Modifier
                    .onFocusChanged { applyFocused = it.isFocused }
                    .then(if (applyFocused) Modifier.border(2.dp, MaterialTheme.colorScheme.primary, CircleShape) else Modifier)
                    .onPreviewKeyEvent { ev ->
                        val native = ev.nativeKeyEvent
                        if (native.action == KeyEvent.ACTION_DOWN &&
                            (native.keyCode == KeyEvent.KEYCODE_BUTTON_A || native.keyCode == KeyEvent.KEYCODE_DPAD_CENTER || native.keyCode == KeyEvent.KEYCODE_ENTER)
                        ) {
                            onApply(color)
                            true
                        } else false
                    }
            ) {
                Text(stringResource(R.string.theme_color_apply))
            }
        }
    )
}

@Composable
private fun ColorSliderRow(
    label: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    step: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    var focused by remember { mutableStateOf(false) }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .then(
                if (focused) {
                    Modifier
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f))
                        .border(2.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(12.dp))
                } else Modifier
            )
            .onFocusChanged { focused = it.isFocused }
            .onPreviewKeyEvent { ev ->
                val native = ev.nativeKeyEvent
                if (native.action != KeyEvent.ACTION_DOWN) return@onPreviewKeyEvent false
                when (native.keyCode) {
                    KeyEvent.KEYCODE_DPAD_LEFT -> {
                        onValueChange((value - step).coerceIn(valueRange.start, valueRange.endInclusive))
                        true
                    }
                    KeyEvent.KEYCODE_DPAD_RIGHT -> {
                        onValueChange((value + step).coerceIn(valueRange.start, valueRange.endInclusive))
                        true
                    }
                    else -> false
                }
            }
            .focusable()
            .padding(horizontal = 8.dp, vertical = 2.dp)
    ) {
        Text(label, style = MaterialTheme.typography.labelMedium)
        Slider(value = value, onValueChange = onValueChange, valueRange = valueRange)
    }
}
