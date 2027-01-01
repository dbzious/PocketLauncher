package com.pocketlauncher.ui.games

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Shared hero presentation components reused by [PocketHubSingleScreenHero] and
 * [GameHubSecondaryPreview] to keep marquee/title rendering, metadata dividers, and
 * emulator badges consistent across single-screen and dual-screen layouts.
 */
@Composable
internal fun GameHeroTitleOrMarquee(
    title: String,
    marqueeUri: String?,
    showMarquee: Boolean,
    marqueeWidthFraction: Float = 0.72f,
    marqueeHeight: Dp = 65.dp,
    textStyle: TextStyle = MaterialTheme.typography.titleLarge,
    modifier: Modifier = Modifier
) {
    if (showMarquee && !marqueeUri.isNullOrBlank()) {
        RemoteOrLocalImage(
            uriString = marqueeUri,
            contentDescription = title,
            maxDimension = 720,
            contentScale = ContentScale.Fit,
            showPlaceholder = false,
            modifier = modifier
                .fillMaxWidth(marqueeWidthFraction)
                .height(marqueeHeight)
        )
    } else {
        Text(
            text = title,
            style = textStyle.copy(
                fontWeight = FontWeight.ExtraBold,
                shadow = Shadow(
                    color = Color.Black.copy(alpha = 0.78f),
                    offset = Offset(0f, 2f),
                    blurRadius = 8f
                )
            ),
            color = Color.White,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = modifier
        )
    }
}

@Composable
internal fun GameHeroPillDivider(height: Dp = 14.dp) {
    Box(
        modifier = Modifier
            .width(1.dp)
            .height(height)
            .background(Color.White.copy(alpha = 0.20f))
    )
}

@Composable
internal fun GameHeroEmulatorBadge(
    emulatorIcon: ImageBitmap?,
    label: String,
    iconSize: Dp = 15.dp,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        modifier = modifier
            .clip(CircleShape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
    ) {
        if (emulatorIcon != null) {
            Image(
                bitmap = emulatorIcon,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(iconSize)
                    .clip(CircleShape)
            )
        } else {
            Icon(
                Icons.Rounded.Tune,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.82f),
                modifier = Modifier.size(iconSize)
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = Color.White.copy(alpha = 0.92f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
