package com.pocketlauncher.ui.onboarding

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.graphics.drawable.toBitmap
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import android.view.WindowManager
import com.pocketlauncher.ui.components.drawerSurfaceColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.pocketlauncher.R

/** A bounded, responsive shell keeps actions reachable on short console displays. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun TourFrame(
    page: Int,
    lastPage: Int,
    isDualPage: Boolean,
    transparency: Float,
    blurRadius: Int,
    wallpaperDim: Float,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    illustration: (@Composable (Modifier) -> Unit)? = null,
    title: @Composable (Int) -> Unit,
    content: @Composable ColumnScope.(Int) -> Unit,
    footer: @Composable RowScope.() -> Unit
) {
    Dialog(onDismissRequest = onDismissRequest, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        val dialogWindow = (LocalView.current.parent as? DialogWindowProvider)?.window
        SideEffect {
            dialogWindow?.let { window ->
                WindowCompat.getInsetsController(window, window.decorView).apply {
                    systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                    show(WindowInsetsCompat.Type.systemBars())
                }
                @Suppress("DEPRECATION")
                window.statusBarColor = android.graphics.Color.TRANSPARENT
                WindowCompat.setDecorFitsSystemWindows(window, false)
                // The home already applies the configured wallpaper dim; avoid applying it twice.
                window.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
                if (blurRadius > 0) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
                    window.attributes = window.attributes.apply { blurBehindRadius = blurRadius }
                    window.setBackgroundBlurRadius(blurRadius)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
                    window.attributes = window.attributes.apply { blurBehindRadius = 0 }
                    window.setBackgroundBlurRadius(0)
                }
            }
        }
        androidx.compose.runtime.DisposableEffect(dialogWindow) {
            onDispose {
                dialogWindow?.let { window ->
                    window.clearFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
                    window.attributes = window.attributes.apply { blurBehindRadius = 0 }
                    window.setBackgroundBlurRadius(0)
                }
            }
        }
        Box(Modifier.fillMaxSize()) {
        BoxWithConstraints(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp), contentAlignment = Alignment.Center) {
            val availableHeight = maxHeight
            val wide = maxWidth > 500.dp && availableHeight < 520.dp
            val frameHeight = availableHeight.coerceAtMost(if (wide) 400.dp else 460.dp)
            Surface(
                modifier = modifier.fillMaxWidth().widthIn(max = if (wide) 760.dp else 460.dp).height(frameHeight),
                shape = RoundedCornerShape(28.dp),
                color = drawerSurfaceColor(transparency),
                tonalElevation = 0.dp
            ) {
                Column(Modifier.fillMaxSize()) {
                    Row(Modifier.fillMaxWidth().weight(1f)) {
                        if (wide) {
                            val illMod = Modifier.weight(.42f).fillMaxHeight().padding(12.dp)
                            if (illustration != null) {
                                illustration(illMod)
                            } else {
                                TourIllustration(page, lastPage, isDualPage, illMod)
                            }
                        }
                        Column(Modifier.weight(1f).fillMaxHeight().padding(start = if (wide) 12.dp else 20.dp, end = 20.dp, top = 18.dp)) {
                            if (!wide) {
                                val illMod = Modifier.fillMaxWidth().height(if (availableHeight < 500.dp) 72.dp else 116.dp)
                                if (illustration != null) {
                                    illustration(illMod)
                                } else {
                                    TourIllustration(page, lastPage, isDualPage, illMod)
                                }
                                Spacer(Modifier.height(14.dp))
                            }
                            val anims = com.pocketlauncher.ui.theme.LocalAnimationsEnabled.current
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                repeat(lastPage + 1) { index ->
                                    val selected = index == page
                                    val dotWidth by animateDpAsState(
                                        targetValue = if (selected) 20.dp else 6.dp,
                                        animationSpec = com.pocketlauncher.ui.theme.animSpecOrSnap(MaterialTheme.motionScheme.fastSpatialSpec()),
                                        label = "tourDotW_$index"
                                    )
                                    val dotColor by animateColorAsState(
                                        targetValue = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                        animationSpec = com.pocketlauncher.ui.theme.animSpecOrSnap(MaterialTheme.motionScheme.fastEffectsSpec()),
                                        label = "tourDotC_$index"
                                    )
                                    Box(Modifier.size(width = dotWidth, height = 6.dp).background(dotColor, CircleShape))
                                }
                                Spacer(Modifier.weight(1f))
                                Text(stringResource(R.string.tour_progress, page + 1, lastPage + 1), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Spacer(Modifier.height(12.dp))
                            AnimatedContent(targetState = page, transitionSpec = {
                                if (anims) (fadeIn(tween(200)) togetherWith fadeOut(tween(160))) using SizeTransform(clip = false) { _, _ -> snap() }
                                else androidx.compose.animation.EnterTransition.None togetherWith androidx.compose.animation.ExitTransition.None
                            }, label = "tour title") { slide -> title(slide) }
                            Spacer(Modifier.height(10.dp))
                            AnimatedContent(targetState = page, modifier = Modifier.weight(1f), transitionSpec = {
                                if (anims) (fadeIn(tween(200)) togetherWith fadeOut(tween(160))) using SizeTransform(clip = false) { _, _ -> snap() }
                                else androidx.compose.animation.EnterTransition.None togetherWith androidx.compose.animation.ExitTransition.None
                            }, label = "tour content") { slide -> Column(Modifier.fillMaxSize()) { content(slide) } }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.End),
                        verticalAlignment = Alignment.CenterVertically,
                        content = footer
                    )
                }
            }
        }
        if (wallpaperDim > 0f) {
            Box(
                Modifier.align(Alignment.TopCenter).fillMaxWidth()
                    .windowInsetsTopHeight(WindowInsets.statusBars)
                    .background(androidx.compose.ui.graphics.Color.Black.copy(alpha = wallpaperDim.coerceIn(0f, .7f)))
            )
        }
        }
    }
}

@Composable
private fun TourIllustration(page: Int, lastPage: Int, dual: Boolean, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val artKey = when { dual -> 4; page == lastPage -> 6; lastPage == 7 && page == 5 -> 7; page >= 4 -> 5; else -> page }
    Box(
        modifier.background(Brush.linearGradient(listOf(colors.primaryContainer, colors.secondaryContainer, colors.tertiaryContainer)), RoundedCornerShape(22.dp)),
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.fillMaxSize()) {
            drawCircle(colors.primary.copy(alpha = .09f), radius = size.minDimension * .52f, center = Offset(size.width * .78f, size.height * .18f))
            drawCircle(colors.tertiary.copy(alpha = .12f), radius = size.minDimension * .24f, center = Offset(size.width * .12f, size.height * .88f))
        }
        val anims = com.pocketlauncher.ui.theme.LocalAnimationsEnabled.current
        AnimatedContent(targetState = artKey, modifier = Modifier.size(112.dp), contentAlignment = Alignment.Center, transitionSpec = {
            if (anims) (fadeIn(tween(320)) + scaleIn(tween(320), initialScale = .94f)) togetherWith (fadeOut(tween(260)) + scaleOut(tween(260), targetScale = .96f))
            else androidx.compose.animation.EnterTransition.None togetherWith androidx.compose.animation.ExitTransition.None
        }, label = "tour illustration") { key ->
            if (key == 0) {
                val context = LocalContext.current
                val icon = remember(context) { context.applicationInfo.loadIcon(context.packageManager).toBitmap(192, 192).asImageBitmap() }
                Image(bitmap = icon, contentDescription = null, modifier = Modifier.size(82.dp))
            } else if (key == 4) {
                Box(Modifier.size(width = 112.dp, height = 112.dp), contentAlignment = Alignment.Center) {
                    Canvas(Modifier.fillMaxSize()) {
                        val w = size.width; val h = size.height
                        drawRoundRect(colors.onPrimaryContainer.copy(alpha = .86f), Offset(w * .15f, h * .02f), Size(w * .70f, h * .42f), CornerRadius(w * .08f))
                        drawRoundRect(colors.onPrimaryContainer.copy(alpha = .86f), Offset(w * .22f, h * .56f), Size(w * .56f, h * .42f), CornerRadius(w * .08f))
                    }
                    Surface(shape = CircleShape, color = colors.tertiary, contentColor = colors.onTertiary) {
                        Icon(Icons.Rounded.SwapVert, contentDescription = null, modifier = Modifier.padding(7.dp).size(27.dp))
                    }
                }
            } else if (key == 7) {
                Box(Modifier.size(width = 112.dp, height = 112.dp), contentAlignment = Alignment.Center) {
                    Canvas(Modifier.fillMaxSize()) {
                        val w = size.width; val h = size.height
                        drawRoundRect(
                            colors.onPrimaryContainer.copy(alpha = .75f),
                            Offset(w * .15f, h * .04f),
                            Size(w * .70f, h * .40f),
                            CornerRadius(w * .08f),
                            style = androidx.compose.ui.graphics.drawscope.Stroke(width = 3.dp.toPx())
                        )
                        drawRoundRect(
                            colors.onPrimaryContainer.copy(alpha = .92f),
                            Offset(w * .22f, h * .56f),
                            Size(w * .56f, h * .40f),
                            CornerRadius(w * .08f)
                        )
                    }
                    Icon(
                        Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = colors.primaryContainer,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .offset(y = 29.dp)
                            .size(22.dp)
                    )
                }
            } else {
                val icon = when (key) {
                    0 -> Icons.Rounded.AutoAwesome
                    1 -> Icons.Rounded.Home
                    2 -> Icons.Rounded.AccessibilityNew
                    3 -> Icons.Rounded.SportsEsports
                    5 -> Icons.Rounded.Widgets
                    else -> Icons.Rounded.CheckCircle
                }
                Surface(shape = RoundedCornerShape(24.dp), color = colors.primary.copy(alpha = .18f), contentColor = colors.onPrimaryContainer) {
                    Icon(icon, contentDescription = null, modifier = Modifier.padding(18.dp).size(46.dp))
                }
            }
        }
    }
}
