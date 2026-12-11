package com.pocketlauncher.ui.components

import com.pocketlauncher.ui.components.fadingVerticalScroll
import com.pocketlauncher.ui.components.verticalFade
import android.app.WallpaperManager
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.Color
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
            Box(Modifier.size(36.dp).clip(CircleShape).background(color).clickable(enabled = enabled) { if (index == 12) onCustom() else onSelect(index) }, contentAlignment = Alignment.Center) {
                if (selected == index) Icon(Icons.Rounded.Check, contentDescription = stringResource(R.string.settings_theme_color_selected), tint = Color.White)
                else if (index == 12) Text("+", color = Color.White, style = MaterialTheme.typography.titleLarge)
            }
        }
        TextButton(onClick = onCustom, enabled = enabled) { Text(stringResource(R.string.theme_color_custom)) }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CustomThemeColorDialog(initialColor: Int, onDismiss: () -> Unit, onApply: (Int) -> Unit) {
    val context = LocalContext.current
    val initialFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) { initialFocus.requestFocus() }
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
    AlertDialog(onDismissRequest = onDismiss, title = { Text(stringResource(R.string.theme_color_custom_title)) }, text = {
        Column(Modifier.fillMaxWidth().heightIn(max = 520.dp).fadingVerticalScroll(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            var wheelSize by remember { mutableFloatStateOf(1f) }
            fun updateWheel(pos: Offset) {
                val center = wheelSize / 2f
                val x = pos.x - center; val y = pos.y - center
                val h = ((Math.toDegrees(atan2(y.toDouble(), x.toDouble())) + 360.0) % 360.0).toFloat()
                setHsv(h = h, s = (hypot(x, y) / center).coerceIn(0f, 1f))
            }
            val hues = (0..12).map { Color(android.graphics.Color.HSVToColor(floatArrayOf(it * 30f, 1f, 1f))) }
            Canvas(Modifier.align(Alignment.CenterHorizontally).size(180.dp).pointerInput(Unit) { detectTapGestures { updateWheel(it) } }.pointerInput(Unit) { detectDragGestures { change, _ -> updateWheel(change.position); change.consume() } }) {
                wheelSize = size.minDimension
                drawCircle(brush = Brush.sweepGradient(hues))
                drawCircle(brush = Brush.radialGradient(listOf(Color.White, Color.Transparent), radius = size.minDimension / 2f))
            }
            Text(stringResource(R.string.theme_color_hue)); Slider(value = hue, onValueChange = { setHsv(h = it) }, valueRange = 0f..360f, modifier = Modifier.focusRequester(initialFocus))
            Text(stringResource(R.string.theme_color_saturation)); Slider(value = saturation, onValueChange = { setHsv(s = it) })
            Text(stringResource(R.string.theme_color_brightness)); Slider(value = brightness, onValueChange = { setHsv(v = it) })
            OutlinedTextField(value = hex, onValueChange = { raw -> hex = raw.removePrefix("#").take(6); if (hex.length == 6) hex.toLongOrNull(16)?.let { setColor(it.toInt()) } }, label = { Text(stringResource(R.string.theme_color_hex)) }, prefix = { Text("#") }, singleLine = true)
            val wallpaperColors = listOfNotNull(wallpaper?.primaryColor, wallpaper?.secondaryColor, wallpaper?.tertiaryColor)
            if (wallpaperColors.isNotEmpty()) {
                Text(stringResource(R.string.theme_color_wallpaper))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { wallpaperColors.forEach { sample ->
                    val sampleColor = sample.toArgb() or 0xFF000000.toInt()
                    Box(Modifier.size(36.dp).clip(CircleShape).background(Color(sampleColor)).clickable { setColor(sampleColor) }, contentAlignment = Alignment.Center) {
                        if (color == sampleColor) Icon(Icons.Rounded.Check, contentDescription = stringResource(R.string.settings_theme_color_selected), tint = if (Color(sampleColor).luminance() > .5f) Color.Black else Color.White)
                    }
                } }
            }
        }
    }, confirmButton = { TextButton(onClick = { onApply(color) }) { Text(stringResource(R.string.theme_color_apply)) } }, dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.theme_color_cancel)) } })
}

