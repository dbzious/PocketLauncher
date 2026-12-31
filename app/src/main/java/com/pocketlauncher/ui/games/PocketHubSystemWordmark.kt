package com.pocketlauncher.ui.games

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CollectionsBookmark
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pocketlauncher.R
import com.pocketlauncher.data.games.GameSystem

private data class SystemVisualIdentity(
    val brandEyebrow: String,
    val primaryWord: String,
    val accentWord: String?,
    val accentStart: Color,
    val accentEnd: Color,
    val joinAccentWithoutSpace: Boolean = false
)

private fun systemVisualIdentity(system: GameSystem): SystemVisualIdentity = when (system) {
    GameSystem.NES -> SystemVisualIdentity("NINTENDO", "NES", null, Color(0xFFE53935), Color(0xFFFF7043))
    GameSystem.SNES -> SystemVisualIdentity("NINTENDO", "SUPER", "NES", Color(0xFF7E57C2), Color(0xFFB388FF))
    GameSystem.N64 -> SystemVisualIdentity("NINTENDO", "NINTENDO", "64", Color(0xFF1E88E5), Color(0xFF26C6DA))
    GameSystem.GAMECUBE -> SystemVisualIdentity("NINTENDO", "GAME", "CUBE", Color(0xFF5E35B1), Color(0xFF9575CD), joinAccentWithoutSpace = true)
    GameSystem.WII -> SystemVisualIdentity("NINTENDO", "Wii", null, Color(0xFF42A5F5), Color(0xFF80DEEA))
    GameSystem.WIIU -> SystemVisualIdentity("NINTENDO", "Wii", "U", Color(0xFF00ACC1), Color(0xFF4DD0E1))
    GameSystem.GB -> SystemVisualIdentity("NINTENDO", "GAME", "BOY", Color(0xFF689F38), Color(0xFFAED581))
    GameSystem.GBC -> SystemVisualIdentity("NINTENDO", "GAME BOY", "COLOR", Color(0xFF00ACC1), Color(0xFF69F0AE))
    GameSystem.GBA -> SystemVisualIdentity("NINTENDO", "GAME BOY", "ADVANCE", Color(0xFF5C6BC0), Color(0xFF64B5F6))
    GameSystem.NDS -> SystemVisualIdentity("NINTENDO", "NINTENDO", "DS", Color(0xFF29B6F6), Color(0xFF80D8FF))
    GameSystem.N3DS -> SystemVisualIdentity("NINTENDO", "NINTENDO", "3DS", Color(0xFFEF5350), Color(0xFF42A5F5))
    GameSystem.SWITCH -> SystemVisualIdentity("NINTENDO", "SWITCH", null, Color(0xFFE53935), Color(0xFF26C6DA))
    GameSystem.PSX -> SystemVisualIdentity("SONY", "PLAYSTATION", "1", Color(0xFF3949AB), Color(0xFF7986CB))
    GameSystem.PS2 -> SystemVisualIdentity("SONY", "PLAYSTATION", "2", Color(0xFF1565C0), Color(0xFF40C4FF))
    GameSystem.PSP -> SystemVisualIdentity("SONY", "PSP", null, Color(0xFF1E88E5), Color(0xFF90CAF9))
    GameSystem.PSVITA -> SystemVisualIdentity("SONY", "PS", "VITA", Color(0xFF0277BD), Color(0xFF4FC3F7))
    GameSystem.MASTERSYSTEM -> SystemVisualIdentity("SEGA", "MASTER", "SYSTEM", Color(0xFFD32F2F), Color(0xFF42A5F5))
    GameSystem.GAMEGEAR -> SystemVisualIdentity("SEGA", "GAME", "GEAR", Color(0xFFEF5350), Color(0xFF66BB6A))
    GameSystem.MEGADRIVE -> SystemVisualIdentity("SEGA", "MEGA", "DRIVE", Color(0xFF0288D1), Color(0xFF26C6DA))
    GameSystem.SEGACD -> SystemVisualIdentity("SEGA", "SEGA", "CD", Color(0xFF1976D2), Color(0xFF4DD0E1))
    GameSystem.SATURN -> SystemVisualIdentity("SEGA", "SEGA", "SATURN", Color(0xFF283593), Color(0xFF5C6BC0))
    GameSystem.DREAMCAST -> SystemVisualIdentity("SEGA", "DREAM", "CAST", Color(0xFFFF7043), Color(0xFFFFB74D))
    GameSystem.PCENGINE -> SystemVisualIdentity("NEC", "PC", "ENGINE", Color(0xFFE65100), Color(0xFFFFB74D))
    GameSystem.NEOGEO -> SystemVisualIdentity("SNK", "NEO", "GEO", Color(0xFFFFB300), Color(0xFFFFE082))
    GameSystem.NGP -> SystemVisualIdentity("SNK", "NEOGEO", "POCKET", Color(0xFF00897B), Color(0xFF4DB6AC))
    GameSystem.ATARI2600 -> SystemVisualIdentity("ATARI", "ATARI", "2600", Color(0xFFC62828), Color(0xFFFF8A65))
    GameSystem.WONDERSWAN -> SystemVisualIdentity("BANDAI", "WONDER", "SWAN", Color(0xFF3949AB), Color(0xFF8C9EFF))
    GameSystem.PICO8 -> SystemVisualIdentity("LEXALOFFLE", "PICO", "-8", Color(0xFFFF004D), Color(0xFF29ADFF), joinAccentWithoutSpace = true)
    GameSystem.SCUMMVM -> SystemVisualIdentity("ADVENTURE", "SCUMM", "VM", Color(0xFF2E7D32), Color(0xFFFFA726), joinAccentWithoutSpace = true)
    GameSystem.WINDOWS -> SystemVisualIdentity("PC", "WINDOWS", null, Color(0xFF0288D1), Color(0xFF4FC3F7))
    GameSystem.ARCADE -> SystemVisualIdentity("COIN-OP", "ARCADE", null, Color(0xFFFFA726), Color(0xFFEC407A))
    GameSystem.ANDROID -> SystemVisualIdentity("MOBILE", "ANDROID", null, Color(0xFF43A047), Color(0xFF69F0AE))
    GameSystem.GENESIS -> SystemVisualIdentity("SEGA", "SEGA", "GENESIS", Color(0xFF0288D1), Color(0xFF26C6DA))
    GameSystem.SEGA32X -> SystemVisualIdentity("SEGA", "SEGA", "32X", Color(0xFFE53935), Color(0xFF42A5F5))
    GameSystem.NGPC -> SystemVisualIdentity("SNK", "NEOGEO", "POCKET COLOR", Color(0xFF00897B), Color(0xFF26C6DA))
    GameSystem.NEOGEOCD -> SystemVisualIdentity("SNK", "NEOGEO", "CD", Color(0xFFFFB300), Color(0xFFFF7043))
    GameSystem.WONDERSWANCOLOR -> SystemVisualIdentity("BANDAI", "WONDER", "SWAN COLOR", Color(0xFF3949AB), Color(0xFF42A5F5))
    GameSystem.FAMICOM -> SystemVisualIdentity("NINTENDO", "FAMI", "COM", Color(0xFFC62828), Color(0xFFFFCA28), joinAccentWithoutSpace = true)
    GameSystem.FDS -> SystemVisualIdentity("NINTENDO", "DISK", "SYSTEM", Color(0xFFFFB300), Color(0xFFE53935))
    GameSystem.SFC -> SystemVisualIdentity("NINTENDO", "SUPER", "FAMICOM", Color(0xFF43A047), Color(0xFFEF5350))
    GameSystem.VIRTUALBOY -> SystemVisualIdentity("NINTENDO", "VIRTUAL", "BOY", Color(0xFFD50000), Color(0xFFFF5252))
    GameSystem.PS3 -> SystemVisualIdentity("SONY", "PLAYSTATION", "3", Color(0xFF283593), Color(0xFF64B5F6))
    GameSystem.XBOX -> SystemVisualIdentity("MICROSOFT", "XBOX", null, Color(0xFF2E7D32), Color(0xFF76FF03))
    GameSystem.XBOX360 -> SystemVisualIdentity("MICROSOFT", "XBOX", "360", Color(0xFF43A047), Color(0xFFB2FF59))
    GameSystem.THREEDO -> SystemVisualIdentity("3DO", "3DO", null, Color(0xFFEF6C00), Color(0xFF42A5F5))
    GameSystem.ATARI5200 -> SystemVisualIdentity("ATARI", "ATARI", "5200", Color(0xFFC62828), Color(0xFFFF8A65))
    GameSystem.ATARI7800 -> SystemVisualIdentity("ATARI", "ATARI", "7800", Color(0xFFD84315), Color(0xFFFFAB40))
    GameSystem.ATARIJAGUAR -> SystemVisualIdentity("ATARI", "ATARI", "JAGUAR", Color(0xFFB71C1C), Color(0xFFFF5252))
    GameSystem.ATARILYNX -> SystemVisualIdentity("ATARI", "ATARI", "LYNX", Color(0xFFE65100), Color(0xFFFFCA28))
    GameSystem.TG16 -> SystemVisualIdentity("NEC", "TURBO", "GRAFX-16", Color(0xFFE65100), Color(0xFFFFB74D), joinAccentWithoutSpace = true)
    GameSystem.PCENGINECD -> SystemVisualIdentity("NEC", "PC ENGINE", "CD", Color(0xFFE65100), Color(0xFFFF8A65))
    GameSystem.TG_CD -> SystemVisualIdentity("NEC", "TURBO", "GRAFX-CD", Color(0xFFE65100), Color(0xFFFF8A65), joinAccentWithoutSpace = true)
    GameSystem.FBNEO -> SystemVisualIdentity("ARCADE", "FINALBURN", "NEO", Color(0xFFFF7043), Color(0xFFFFCA28))
    GameSystem.MAME -> SystemVisualIdentity("ARCADE", "MAME", null, Color(0xFF1E88E5), Color(0xFF29B6F6))
    GameSystem.DOS -> SystemVisualIdentity("PC", "MS-DOS", null, Color(0xFF0288D1), Color(0xFF4DD0E1))
    else -> defaultSystemVisualIdentity(system)
}

private fun defaultSystemVisualIdentity(system: GameSystem): SystemVisualIdentity {
    val (eyebrow, start, end) = when (system.family) {
        com.pocketlauncher.data.games.ConsoleFamily.NINTENDO -> Triple("NINTENDO", Color(0xFFE53935), Color(0xFFFF7043))
        com.pocketlauncher.data.games.ConsoleFamily.SONY -> Triple("SONY", Color(0xFF1E88E5), Color(0xFF40C4FF))
        com.pocketlauncher.data.games.ConsoleFamily.SEGA -> Triple("SEGA", Color(0xFF0288D1), Color(0xFF26C6DA))
        com.pocketlauncher.data.games.ConsoleFamily.MICROSOFT -> Triple("MICROSOFT", Color(0xFF2E7D32), Color(0xFF69F0AE))
        com.pocketlauncher.data.games.ConsoleFamily.ATARI -> Triple("ATARI", Color(0xFFC62828), Color(0xFFFF8A65))
        com.pocketlauncher.data.games.ConsoleFamily.NEC -> Triple("NEC", Color(0xFFE65100), Color(0xFFFFB74D))
        com.pocketlauncher.data.games.ConsoleFamily.SNK -> Triple("SNK", Color(0xFFFFB300), Color(0xFF4DB6AC))
        com.pocketlauncher.data.games.ConsoleFamily.OTHER -> Triple("RETRO", Color(0xFF5C6BC0), Color(0xFF26A69A))
    }
    val upper = system.displayName.uppercase(java.util.Locale.ROOT)
    val parts = upper.split(' ').filter { it.isNotBlank() }
    val primary = if (parts.size >= 2) parts.dropLast(1).joinToString(" ") else upper
    val accent = if (parts.size >= 2) parts.last() else null
    return SystemVisualIdentity(eyebrow, primary, accent, start, end)
}

@OptIn(ExperimentalTextApi::class)
@Composable
private fun rememberPocketHubFredoka(): FontFamily = remember {
    FontFamily(
        Font(
            R.font.fredoka,
            weight = FontWeight.SemiBold,
            variationSettings = FontVariation.Settings(FontVariation.weight(600))
        ),
        Font(
            R.font.fredoka,
            weight = FontWeight.Bold,
            variationSettings = FontVariation.Settings(FontVariation.weight(700))
        )
    )
}

/**
 * Built-in "Pocket Type" emblem: bold Fredoka system acronym inside a console-tinted squircle.
 */
@Composable
internal fun SystemHardwareEmblem(
    system: GameSystem,
    isFocused: Boolean,
    size: Dp,
    modifier: Modifier = Modifier
) {
    val identity = systemVisualIdentity(system)
    val fredoka = rememberPocketHubFredoka()
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(if (size <= 50.dp) 14.dp else 20.dp)
    val bgBrush = if (isFocused) {
        Brush.linearGradient(
            listOf(
                identity.accentStart.copy(alpha = 0.34f),
                identity.accentEnd.copy(alpha = 0.24f)
            )
        )
    } else {
        Brush.linearGradient(
            listOf(
                colors.surfaceContainerHighest.copy(alpha = 0.92f),
                colors.surfaceContainerHigh.copy(alpha = 0.88f)
            )
        )
    }
    val borderBrush = Brush.linearGradient(
        listOf(
            identity.accentStart.copy(alpha = if (isFocused) 0.90f else 0.45f),
            identity.accentEnd.copy(alpha = if (isFocused) 0.90f else 0.34f)
        )
    )
    val codeFontSp = when {
        size <= 42.dp -> if (system.shortCode.length >= 4) 11.sp else 13.sp
        size <= 58.dp -> if (system.shortCode.length >= 4) 13.sp else 16.sp
        else -> if (system.shortCode.length >= 4) 16.sp else 20.sp
    }

    Surface(
        shape = shape,
        color = Color.Transparent,
        border = BorderStroke(if (isFocused) 1.5.dp else 1.dp, borderBrush),
        modifier = modifier.size(size)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .clip(shape)
                .background(bgBrush)
        ) {
            Text(
                text = system.shortCode,
                fontFamily = fredoka,
                fontSize = codeFontSp,
                letterSpacing = 0.5.sp,
                fontWeight = FontWeight.Bold,
                color = if (isFocused) Color.White else identity.accentEnd,
                maxLines = 1
            )
        }
    }
}

/**
 * Compact "Pocket Type" hero wordmark for the single-screen hero header when no SVG logo is active.
 */
@Composable
internal fun PocketHubSystemCompactHeroWordmark(
    collection: GameHubCollection,
    onDarkBackdrop: Boolean = true,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val fredoka = rememberPocketHubFredoka()
    val textColor = if (onDarkBackdrop) Color.White else colors.onSurface
    val textShadow = Shadow(
        color = Color.Black.copy(alpha = if (onDarkBackdrop) 0.78f else 0.18f),
        offset = Offset(0f, 3f),
        blurRadius = 12f
    )

    if (collection is GameHubCollection.System) {
        val id = systemVisualIdentity(collection.system)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = modifier
        ) {
            SystemHardwareEmblem(
                system = collection.system,
                isFocused = true,
                size = 46.dp
            )
            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .width(12.dp)
                            .height(2.dp)
                            .clip(CircleShape)
                            .background(Brush.horizontalGradient(listOf(id.accentStart, id.accentEnd)))
                    )
                    Text(
                        text = id.brandEyebrow,
                        fontFamily = fredoka,
                        fontSize = 9.5.sp,
                        letterSpacing = 2.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = textColor.copy(alpha = 0.82f),
                        maxLines = 1
                    )
                }
                Text(
                    text = buildAnnotatedString {
                        if (id.accentWord.isNullOrBlank()) {
                            withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = id.accentEnd)) {
                                append(id.primaryWord)
                            }
                        } else {
                            withStyle(SpanStyle(fontWeight = FontWeight.SemiBold, color = textColor)) {
                                append(id.primaryWord)
                            }
                            if (!id.joinAccentWithoutSpace) append(" ")
                            withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = id.accentEnd)) {
                                append(id.accentWord)
                            }
                        }
                    },
                    fontFamily = fredoka,
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontSize = 22.sp,
                        lineHeight = 25.sp,
                        letterSpacing = 0.4.sp,
                        shadow = textShadow
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        return
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = modifier
    ) {
        if (collection is GameHubCollection.Smart) {
            SmartCollectionEmblem(
                collection = collection.smartCollection,
                isFocused = true,
                size = 40.dp
            )
        }
        Text(
            text = collection.label(),
            fontFamily = fredoka,
            style = MaterialTheme.typography.headlineSmall.copy(
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.4.sp,
                shadow = textShadow
            ),
            color = textColor,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Built-in "Pocket Type" hero wordmark for the Info Screen when no logo theme is active.
 */
@Composable
internal fun PocketHubSystemHeroWordmark(
    collection: GameHubCollection,
    onDarkBackdrop: Boolean,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val fredoka = rememberPocketHubFredoka()
    val textColor = if (onDarkBackdrop) Color.White else colors.onSurface
    val textShadow = Shadow(
        color = Color.Black.copy(alpha = if (onDarkBackdrop) 0.78f else 0.18f),
        offset = Offset(0f, 4f),
        blurRadius = 14f
    )

    if (collection is GameHubCollection.System) {
        val id = systemVisualIdentity(collection.system)
        val glassShape = RoundedCornerShape(26.dp)
        val glassBg = if (onDarkBackdrop) {
            Color(0xFF14161D).copy(alpha = 0.68f)
        } else {
            colors.surfaceContainerHigh.copy(alpha = 0.72f)
        }
        val glassBorder = BorderStroke(
            1.dp,
            Brush.linearGradient(
                listOf(
                    id.accentStart.copy(alpha = 0.42f),
                    Color.White.copy(alpha = if (onDarkBackdrop) 0.16f else 0.10f),
                    id.accentEnd.copy(alpha = 0.42f)
                )
            )
        )
        Surface(
            shape = glassShape,
            color = glassBg,
            border = glassBorder,
            modifier = modifier
                .width(332.dp)
                .height(164.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 20.dp)
                ) {
                    SystemHardwareEmblem(
                        system = collection.system,
                        isFocused = true,
                        size = 58.dp
                    )
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(14.dp)
                                    .height(2.dp)
                                    .clip(CircleShape)
                                    .background(Brush.horizontalGradient(listOf(id.accentStart, id.accentEnd)))
                            )
                            Text(
                                text = id.brandEyebrow,
                                fontFamily = fredoka,
                                fontSize = 10.sp,
                                letterSpacing = 2.4.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = textColor.copy(alpha = 0.82f),
                                maxLines = 1
                            )
                            Box(
                                modifier = Modifier
                                    .width(14.dp)
                                    .height(2.dp)
                                    .clip(CircleShape)
                                    .background(Brush.horizontalGradient(listOf(id.accentEnd, id.accentStart)))
                            )
                        }
                        Text(
                            text = buildAnnotatedString {
                                if (id.accentWord.isNullOrBlank()) {
                                    withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = id.accentEnd)) {
                                        append(id.primaryWord)
                                    }
                                } else {
                                    withStyle(SpanStyle(fontWeight = FontWeight.SemiBold, color = textColor)) {
                                        append(id.primaryWord)
                                    }
                                    if (!id.joinAccentWithoutSpace) append(" ")
                                    withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = id.accentEnd)) {
                                        append(id.accentWord)
                                    }
                                }
                            },
                            fontFamily = fredoka,
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontSize = 21.sp,
                                lineHeight = 25.sp,
                                letterSpacing = 0.5.sp,
                                shadow = textShadow
                            ),
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    } else if (collection is GameHubCollection.Smart) {
        val visual = remember(collection.smartCollection) {
            resolveSmartCollectionVisual(collection.smartCollection)
        }
        val glassShape = RoundedCornerShape(26.dp)
        val glassBg = if (onDarkBackdrop) {
            Color(0xFF14161D).copy(alpha = 0.68f)
        } else {
            colors.surfaceContainerHigh.copy(alpha = 0.72f)
        }
        val glassBorder = BorderStroke(
            1.dp,
            Brush.linearGradient(
                listOf(
                    visual.accentStart.copy(alpha = 0.45f),
                    Color.White.copy(alpha = if (onDarkBackdrop) 0.16f else 0.10f),
                    visual.accentEnd.copy(alpha = 0.45f)
                )
            )
        )
        Surface(
            shape = glassShape,
            color = glassBg,
            border = glassBorder,
            modifier = modifier
                .width(332.dp)
                .height(164.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 18.dp)
                ) {
                    SmartCollectionEmblem(
                        collection = collection.smartCollection,
                        isFocused = true,
                        size = 62.dp
                    )
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(14.dp)
                                    .height(2.dp)
                                    .clip(CircleShape)
                                    .background(Brush.horizontalGradient(listOf(visual.accentStart, visual.accentEnd)))
                            )
                            Text(
                                text = visual.eyebrow,
                                fontFamily = fredoka,
                                fontSize = 10.sp,
                                letterSpacing = 2.4.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = textColor.copy(alpha = 0.82f),
                                maxLines = 1
                            )
                            Box(
                                modifier = Modifier
                                    .width(14.dp)
                                    .height(2.dp)
                                    .clip(CircleShape)
                                    .background(Brush.horizontalGradient(listOf(visual.accentEnd, visual.accentStart)))
                            )
                        }
                        Text(
                            text = collection.label(),
                            fontFamily = fredoka,
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontSize = 21.sp,
                                lineHeight = 25.sp,
                                letterSpacing = 0.6.sp,
                                shadow = textShadow
                            ),
                            fontWeight = FontWeight.Bold,
                            color = textColor,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    } else {
        val icon = when (collection) {
            GameHubCollection.All -> Icons.Rounded.SportsEsports
            GameHubCollection.Favorites -> Icons.Rounded.Star
            GameHubCollection.Recents -> Icons.Rounded.History
            is GameHubCollection.Custom -> Icons.Rounded.CollectionsBookmark
            is GameHubCollection.Smart -> Icons.Rounded.AutoAwesome
            is GameHubCollection.System -> Icons.Rounded.SportsEsports
        }
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = if (onDarkBackdrop) Color(0xFF14161D).copy(alpha = 0.68f) else colors.surfaceContainerHigh.copy(alpha = 0.72f),
            border = BorderStroke(1.dp, Color.White.copy(alpha = if (onDarkBackdrop) 0.16f else 0.10f)),
            modifier = modifier
                .width(332.dp)
                .height(164.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 20.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = colors.primaryContainer.copy(alpha = 0.90f),
                        border = BorderStroke(1.5.dp, colors.primary.copy(alpha = 0.65f)),
                        modifier = Modifier.size(58.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = colors.onPrimaryContainer,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }
                    Text(
                        text = collection.label(),
                        fontFamily = fredoka,
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontSize = 21.sp,
                            lineHeight = 25.sp,
                            letterSpacing = 0.6.sp,
                            shadow = textShadow
                        ),
                        fontWeight = FontWeight.Bold,
                        color = textColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
