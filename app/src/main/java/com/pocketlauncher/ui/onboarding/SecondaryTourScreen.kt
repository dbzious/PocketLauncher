package com.pocketlauncher.ui.onboarding

import androidx.compose.foundation.Image
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import com.pocketlauncher.R
import com.pocketlauncher.ui.components.drawerSurfaceColor

@OptIn(androidx.compose.ui.text.ExperimentalTextApi::class)
@Composable
fun SecondaryTourScreen(transparency: Float, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val fredoka = remember { FontFamily(Font(R.font.fredoka, weight = FontWeight.SemiBold, variationSettings = FontVariation.Settings(FontVariation.weight(600)))) }
    val icon = remember(context) {
        context.applicationInfo.loadIcon(context.packageManager).toBitmap(256, 256).asImageBitmap()
    }
    BoxWithConstraints(modifier.fillMaxSize().padding(horizontal = 48.dp, vertical = 36.dp), contentAlignment = Alignment.Center) {
        val logoSize = minOf(maxHeight * .42f, maxWidth * .28f, 160.dp)
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = drawerSurfaceColor(transparency),
            modifier = Modifier.fillMaxWidth().widthIn(max = 760.dp).fillMaxHeight()
        ) {
            val colors = MaterialTheme.colorScheme
            Box(Modifier.fillMaxSize()) {
                Canvas(Modifier.fillMaxSize()) {
                    val base = size.minDimension
                    drawCircle(colors.primary.copy(alpha = .09f), base * .46f, Offset(size.width * .04f, size.height * .82f))
                    drawCircle(colors.tertiary.copy(alpha = .10f), base * .22f, Offset(size.width * .20f, size.height * .20f))
                    drawCircle(colors.secondary.copy(alpha = .10f), base * .38f, Offset(size.width * .94f, size.height * .18f))
                    drawCircle(colors.tertiary.copy(alpha = .08f), base * .15f, Offset(size.width * .78f, size.height * .78f))
                }
            Column(
                modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Image(icon, contentDescription = null, modifier = Modifier.size(logoSize))
                Spacer(Modifier.height(8.dp))
                Text(
                    stringResource(R.string.app_name),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = fredoka,
                    fontSize = (MaterialTheme.typography.headlineMedium.fontSize.value + 2f).sp,
                    letterSpacing = .4.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                    maxLines = 1
                )
            }
            }
        }
    }
}
