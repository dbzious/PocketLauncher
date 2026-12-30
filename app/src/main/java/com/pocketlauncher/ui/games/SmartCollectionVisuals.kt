package com.pocketlauncher.ui.games

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NewReleases
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SportsMma
import androidx.compose.material.icons.rounded.SportsScore
import androidx.compose.material.icons.rounded.SportsSoccer
import androidx.compose.material.icons.rounded.Terrain
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pocketlauncher.data.games.SmartGameCollection
import com.pocketlauncher.ui.components.composeMaterialPolygonShape
import com.pocketlauncher.ui.components.etchedGlass
import com.pocketlauncher.util.TextNormalization
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

enum class SmartCollectionVisualKind(val key: String) {
    POKEBALL("pokeball"),
    TRIFORCE("triforce"),
    STAR_CREST("star_crest"),
    KIRBY_STAR("kirby_star"),
    VISOR_WAVE("visor_wave"),
    SPEED_RING("speed_ring"),
    RPG_SHIELD("rpg_shield"),
    MOON_CREST("moon_crest"),
    RACING("racing"),
    FIGHTING("fighting"),
    SPORTS("sports"),
    SHOOTER("shooter"),
    PUZZLE("puzzle"),
    PLATFORMER("platformer"),
    STRATEGY("strategy"),
    MUSIC("music"),
    PLAYING("playing"),
    UNPLAYED("unplayed"),
    MULTIPLAYER("multiplayer"),
    TROPHY("trophy"),
    RECENT("recent"),
    COMPLETED("completed"),
    UNBEATEN("unbeaten"),
    FAVORITES("favorites"),
    MONOGRAM("monogram");

    companion object {
        fun fromKey(raw: String?): SmartCollectionVisualKind? =
            entries.firstOrNull { it.key.equals(raw, ignoreCase = true) }

        val userPickable: List<SmartCollectionVisualKind> = listOf(
            POKEBALL,
            TRIFORCE,
            STAR_CREST,
            KIRBY_STAR,
            VISOR_WAVE,
            SPEED_RING,
            RPG_SHIELD,
            MOON_CREST,
            RACING,
            FIGHTING,
            SPORTS,
            SHOOTER,
            PUZZLE,
            PLATFORMER,
            STRATEGY,
            MUSIC,
            PLAYING,
            UNPLAYED,
            MULTIPLAYER,
            TROPHY,
            RECENT,
            COMPLETED,
            FAVORITES,
            MONOGRAM
        )
    }
}

data class SmartCollectionVisual(
    val kind: SmartCollectionVisualKind,
    val eyebrow: String,
    val accentStart: Color,
    val accentEnd: Color,
    val monogram: String
)

private val FALLBACK_PALETTES = listOf(
    Color(0xFF5C6BC0) to Color(0xFF26C6DA),
    Color(0xFFEC407A) to Color(0xFFFF7043),
    Color(0xFF26A69A) to Color(0xFF66BB6A),
    Color(0xFFAB47BC) to Color(0xFF5C6BC0),
    Color(0xFFFFA726) to Color(0xFFEF5350),
    Color(0xFF0288D1) to Color(0xFF4DD0E1)
)

internal fun smartCollectionThemeSlug(collection: SmartGameCollection): String =
    TextNormalization.stripDiacritics(collection.name)
        .lowercase(Locale.ROOT)
        .replace(Regex("""[^a-z0-9]+"""), "")

internal fun computeMonogram(name: String): String {
    val clean = TextNormalization.stripDiacritics(name).trim()
    val words = clean.split(Regex("""[\s\-_]+""")).filter { it.isNotBlank() }
    return when {
        words.size >= 2 -> "${words[0].first()}${words[1].first()}".uppercase(Locale.ROOT)
        clean.length >= 2 -> clean.take(2).uppercase(Locale.ROOT)
        clean.isNotEmpty() -> clean.uppercase(Locale.ROOT)
        else -> "SC"
    }
}

internal fun resolveSmartCollectionVisual(collection: SmartGameCollection): SmartCollectionVisual {
    val monogram = computeMonogram(collection.name)
    val explicitKind = SmartCollectionVisualKind.fromKey(collection.iconKey)
    if (explicitKind != null) {
        return visualForKind(explicitKind, collection.name, monogram)
    }

    val haystack = listOfNotNull(
        collection.name,
        collection.rule.titleKeywords,
        collection.rule.genreFilter
    ).joinToString(" ")
        .let { TextNormalization.stripDiacritics(it).lowercase(Locale.ROOT) }

    fun hasAny(vararg terms: String): Boolean = terms.any { haystack.contains(it) }

    val detectedKind = when {
        // Iconic sagas / franchises (checked first so "Pokemon", "Zelda", etc. always get their bespoke crest)
        hasAny("pokemon", "pikachu", "pokedex", "poke ") -> SmartCollectionVisualKind.POKEBALL
        hasAny("zelda", "hyrule", "triforce", "link's", "majora", "ocarina") -> SmartCollectionVisualKind.TRIFORCE
        hasAny("kart", "f-zero", "fzero", "gran turismo", "need for speed", "burnout", "out run", "outrun", "ridge racer", "racing", "carreras", "conduccion") -> SmartCollectionVisualKind.RACING
        hasAny("mario", "luigi", "yoshi", "wario", "bowser", "super star") -> SmartCollectionVisualKind.STAR_CREST
        hasAny("kirby", "dream land") -> SmartCollectionVisualKind.KIRBY_STAR
        hasAny("metroid", "samus") -> SmartCollectionVisualKind.VISOR_WAVE
        hasAny("sonic", "shadow", "tails", "knuckles") -> SmartCollectionVisualKind.SPEED_RING
        hasAny("castlevania", "resident evil", "silent hill", "horror", "terror", "survival", "bloodstained") -> SmartCollectionVisualKind.MOON_CREST
        hasAny("final fantasy", "dragon quest", "chrono", "fire emblem", "persona", "shin megami", "earthbound", "mother", "tales of", "xenoblade", "monster hunter", "kingdom hearts", "rpg", "jrpg", "rol") -> SmartCollectionVisualKind.RPG_SHIELD
        hasAny("fighting", "lucha", "pelea", "street fighter", "tekken", "mortal kombat", "smash", "king of fighters", "kof", "marvel vs", "guilty gear", "soulcalibur") -> SmartCollectionVisualKind.FIGHTING
        hasAny("sports", "deporte", "fifa", "pes", "nba", "nfl", "tennis", "tenis", "golf", "futbol", "soccer", "baseball") -> SmartCollectionVisualKind.SPORTS
        hasAny("shooter", "disparos", "fps", "shmup", "doom", "quake", "halo", "contra", "metal slug", "gradius", "r-type", "ikaruga", "galaga", "star fox") -> SmartCollectionVisualKind.SHOOTER
        hasAny("puzzle", "puzle", "tetris", "puyo", "picross", "layton", "dr. mario", "lumines", "columns") -> SmartCollectionVisualKind.PUZZLE
        hasAny("platform", "plataforma", "donkey kong", "crash", "mega man", "megaman", "rayman", "banjo", "spyro", "celeste", "shovel knight") -> SmartCollectionVisualKind.PLATFORMER
        hasAny("strategy", "estrategia", "tactics", "tactica", "advance wars", "wargroove", "civilization", "starcraft") -> SmartCollectionVisualKind.STRATEGY
        hasAny("music", "musica", "rhythm", "ritmo", "taiko", "guitar hero", "dance", "patapon", "rhythm heaven") -> SmartCollectionVisualKind.MUSIC
        // Rule / preset identities
        collection.rule.playingNow -> SmartCollectionVisualKind.PLAYING
        collection.rule.withRetroAchievementsOnly -> SmartCollectionVisualKind.TROPHY
        collection.rule.multiplayerOnly -> SmartCollectionVisualKind.MULTIPLAYER
        collection.rule.unplayedOnly -> SmartCollectionVisualKind.UNPLAYED
        collection.rule.recentlyAddedDays != null -> SmartCollectionVisualKind.RECENT
        collection.rule.completedOnly -> SmartCollectionVisualKind.COMPLETED
        collection.rule.unbeatenOnly -> SmartCollectionVisualKind.UNBEATEN
        collection.rule.favoritesOnly -> SmartCollectionVisualKind.FAVORITES
        else -> SmartCollectionVisualKind.MONOGRAM
    }

    return visualForKind(detectedKind, collection.name, monogram)
}

private fun visualForKind(
    kind: SmartCollectionVisualKind,
    name: String,
    monogram: String
): SmartCollectionVisual = when (kind) {
    SmartCollectionVisualKind.POKEBALL -> SmartCollectionVisual(kind, "SAGA", Color(0xFFE53935), Color(0xFFFFCA28), monogram)
    SmartCollectionVisualKind.TRIFORCE -> SmartCollectionVisual(kind, "SAGA", Color(0xFF2E7D32), Color(0xFFFFD54F), monogram)
    SmartCollectionVisualKind.STAR_CREST -> SmartCollectionVisual(kind, "SAGA", Color(0xFFE53935), Color(0xFF42A5F5), monogram)
    SmartCollectionVisualKind.KIRBY_STAR -> SmartCollectionVisual(kind, "SAGA", Color(0xFFEC407A), Color(0xFFFFAB91), monogram)
    SmartCollectionVisualKind.VISOR_WAVE -> SmartCollectionVisual(kind, "SAGA", Color(0xFFFF6D00), Color(0xFF26C6DA), monogram)
    SmartCollectionVisualKind.SPEED_RING -> SmartCollectionVisual(kind, "SAGA", Color(0xFF1565C0), Color(0xFFFFD740), monogram)
    SmartCollectionVisualKind.RPG_SHIELD -> SmartCollectionVisual(kind, "RPG", Color(0xFF5C6BC0), Color(0xFFB388FF), monogram)
    SmartCollectionVisualKind.MOON_CREST -> SmartCollectionVisual(kind, "DARK", Color(0xFF8E24AA), Color(0xFFEF5350), monogram)
    SmartCollectionVisualKind.RACING -> SmartCollectionVisual(kind, "GENRE", Color(0xFFFB8C00), Color(0xFFFFEE58), monogram)
    SmartCollectionVisualKind.FIGHTING -> SmartCollectionVisual(kind, "GENRE", Color(0xFFD81B60), Color(0xFFFF7043), monogram)
    SmartCollectionVisualKind.SPORTS -> SmartCollectionVisual(kind, "GENRE", Color(0xFF43A047), Color(0xFF26A69A), monogram)
    SmartCollectionVisualKind.SHOOTER -> SmartCollectionVisual(kind, "GENRE", Color(0xFF0288D1), Color(0xFF00E5FF), monogram)
    SmartCollectionVisualKind.PUZZLE -> SmartCollectionVisual(kind, "GENRE", Color(0xFF00897B), Color(0xFFAED581), monogram)
    SmartCollectionVisualKind.PLATFORMER -> SmartCollectionVisual(kind, "GENRE", Color(0xFF039BE5), Color(0xFF66BB6A), monogram)
    SmartCollectionVisualKind.STRATEGY -> SmartCollectionVisual(kind, "GENRE", Color(0xFF00695C), Color(0xFFFFB300), monogram)
    SmartCollectionVisualKind.MUSIC -> SmartCollectionVisual(kind, "GENRE", Color(0xFFAB47BC), Color(0xFFFF4081), monogram)
    SmartCollectionVisualKind.PLAYING -> SmartCollectionVisual(kind, "NOW", Color(0xFF1E88E5), Color(0xFF26C6DA), monogram)
    SmartCollectionVisualKind.UNPLAYED -> SmartCollectionVisual(kind, "BACKLOG", Color(0xFF5E35B1), Color(0xFF64B5F6), monogram)
    SmartCollectionVisualKind.MULTIPLAYER -> SmartCollectionVisual(kind, "CO-OP", Color(0xFF00897B), Color(0xFF69F0AE), monogram)
    SmartCollectionVisualKind.TROPHY -> SmartCollectionVisual(kind, "RA", Color(0xFFF57F17), Color(0xFFFFD54F), monogram)
    SmartCollectionVisualKind.RECENT -> SmartCollectionVisual(kind, "NEW", Color(0xFFE91E63), Color(0xFFFF8A65), monogram)
    SmartCollectionVisualKind.COMPLETED -> SmartCollectionVisual(kind, "100%", Color(0xFF2E7D32), Color(0xFFFFCA28), monogram)
    SmartCollectionVisualKind.UNBEATEN -> SmartCollectionVisual(kind, "QUEST", Color(0xFFE65100), Color(0xFFFFAB40), monogram)
    SmartCollectionVisualKind.FAVORITES -> SmartCollectionVisual(kind, "TOP", Color(0xFFD81B60), Color(0xFFFF80AB), monogram)
    SmartCollectionVisualKind.MONOGRAM -> {
        val pair = FALLBACK_PALETTES[abs(name.lowercase(Locale.ROOT).hashCode()) % FALLBACK_PALETTES.size]
        SmartCollectionVisual(kind, "SMART", pair.first, pair.second, monogram)
    }
}

private fun materialIconForKind(kind: SmartCollectionVisualKind): ImageVector? = when (kind) {
    SmartCollectionVisualKind.RACING -> Icons.Rounded.SportsScore
    SmartCollectionVisualKind.FIGHTING -> Icons.Rounded.SportsMma
    SmartCollectionVisualKind.SPORTS -> Icons.Rounded.SportsSoccer
    SmartCollectionVisualKind.SHOOTER -> Icons.Rounded.GpsFixed
    SmartCollectionVisualKind.PUZZLE -> Icons.Rounded.Extension
    SmartCollectionVisualKind.PLATFORMER -> Icons.Rounded.Terrain
    SmartCollectionVisualKind.STRATEGY -> Icons.Rounded.GridView
    SmartCollectionVisualKind.MUSIC -> Icons.Rounded.MusicNote
    SmartCollectionVisualKind.PLAYING -> Icons.Rounded.PlayArrow
    SmartCollectionVisualKind.UNPLAYED -> Icons.Rounded.Explore
    SmartCollectionVisualKind.MULTIPLAYER -> Icons.Rounded.Groups
    SmartCollectionVisualKind.TROPHY -> Icons.Rounded.EmojiEvents
    SmartCollectionVisualKind.RECENT -> Icons.Rounded.NewReleases
    SmartCollectionVisualKind.COMPLETED -> Icons.Rounded.WorkspacePremium
    SmartCollectionVisualKind.UNBEATEN -> Icons.Rounded.Flag
    SmartCollectionVisualKind.FAVORITES -> Icons.Rounded.Favorite
    else -> null
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun SmartCollectionEmblem(
    collection: SmartGameCollection,
    isFocused: Boolean,
    size: Dp,
    modifier: Modifier = Modifier
) {
    val visual = remember(collection.name, collection.rule, collection.iconKey) {
        resolveSmartCollectionVisual(collection)
    }
    SmartCollectionVisualBadge(
        visual = visual,
        isFocused = isFocused,
        size = size,
        modifier = modifier
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun SmartCollectionVisualBadge(
    visual: SmartCollectionVisual,
    isFocused: Boolean,
    size: Dp,
    modifier: Modifier = Modifier
) {
    val badgeShape = remember(visual.kind, size) {
        when (visual.kind) {
            SmartCollectionVisualKind.POKEBALL,
            SmartCollectionVisualKind.SPEED_RING,
            SmartCollectionVisualKind.PLAYING -> composeMaterialPolygonShape(MaterialShapes.Sunny)
            SmartCollectionVisualKind.TRIFORCE,
            SmartCollectionVisualKind.RPG_SHIELD,
            SmartCollectionVisualKind.TROPHY,
            SmartCollectionVisualKind.UNPLAYED -> composeMaterialPolygonShape(MaterialShapes.Cookie9Sided)
            SmartCollectionVisualKind.MULTIPLAYER,
            SmartCollectionVisualKind.RECENT,
            SmartCollectionVisualKind.STAR_CREST,
            SmartCollectionVisualKind.KIRBY_STAR -> composeMaterialPolygonShape(MaterialShapes.Cookie12Sided)
            else -> RoundedCornerShape(if (size <= 40.dp) 12.dp else 20.dp)
        }
    }
    val gradient = remember(visual.accentStart, visual.accentEnd, isFocused) {
        Brush.linearGradient(
            listOf(
                visual.accentStart.copy(alpha = if (isFocused) 0.96f else 0.80f),
                visual.accentEnd.copy(alpha = if (isFocused) 0.96f else 0.80f)
            )
        )
    }
    val iconSize = (size.value * 0.50f).dp
    val fgColor = Color.White

    Surface(
        shape = badgeShape,
        color = Color.Transparent,
        border = if (size >= 44.dp && badgeShape is RoundedCornerShape) {
            BorderStroke(1.dp, Color.White.copy(alpha = if (isFocused) 0.35f else 0.18f))
        } else null,
        modifier = modifier.size(size)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .background(gradient)
                .then(etchedGlass())
        ) {
            val stdIcon = materialIconForKind(visual.kind)
            when {
                stdIcon != null -> Icon(
                    imageVector = stdIcon,
                    contentDescription = null,
                    tint = fgColor,
                    modifier = Modifier.size(iconSize)
                )
                visual.kind == SmartCollectionVisualKind.MONOGRAM -> Text(
                    text = visual.monogram,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = (size.value * 0.34f).sp
                    ),
                    fontWeight = FontWeight.ExtraBold,
                    color = fgColor,
                    maxLines = 1
                )
                else -> Canvas(modifier = Modifier.size(iconSize)) {
                    drawBespokeSagaGlyph(visual.kind, fgColor)
                }
            }
        }
    }
}

private fun DrawScope.drawBespokeSagaGlyph(kind: SmartCollectionVisualKind, tint: Color) {
    val w = size.width
    val h = size.height
    val cx = w / 2f
    val cy = h / 2f
    val r = minOf(w, h) * 0.44f
    val strokeW = (minOf(w, h) * 0.11f).coerceAtLeast(2f)

    when (kind) {
        SmartCollectionVisualKind.POKEBALL -> {
            // Minimalist split Poké-sphere crest
            drawArc(
                color = tint,
                startAngle = 188f,
                sweepAngle = 164f,
                useCenter = false,
                topLeft = Offset(cx - r, cy - r),
                size = Size(r * 2f, r * 2f),
                style = Stroke(width = strokeW * 1.15f, cap = StrokeCap.Round)
            )
            drawArc(
                color = tint.copy(alpha = 0.78f),
                startAngle = 8f,
                sweepAngle = 164f,
                useCenter = false,
                topLeft = Offset(cx - r, cy - r),
                size = Size(r * 2f, r * 2f),
                style = Stroke(width = strokeW, cap = StrokeCap.Round)
            )
            val innerR = r * 0.34f
            drawLine(tint, Offset(cx - r, cy), Offset(cx - innerR, cy), strokeWidth = strokeW, cap = StrokeCap.Round)
            drawLine(tint, Offset(cx + innerR, cy), Offset(cx + r, cy), strokeWidth = strokeW, cap = StrokeCap.Round)
            drawCircle(tint, radius = innerR, center = Offset(cx, cy), style = Stroke(width = strokeW))
            drawCircle(tint, radius = innerR * 0.42f, center = Offset(cx, cy))
        }

        SmartCollectionVisualKind.TRIFORCE -> {
            // Classic 3-triangle geometric crest
            val triH = h * 0.41f
            val triW = w * 0.46f
            fun drawTri(topX: Float, topY: Float) {
                val p = Path().apply {
                    moveTo(topX, topY)
                    lineTo(topX - triW / 2f, topY + triH)
                    lineTo(topX + triW / 2f, topY + triH)
                    close()
                }
                drawPath(p, color = tint)
            }
            val topY = cy - triH
            drawTri(cx, topY)
            drawTri(cx - triW * 0.52f, cy + h * 0.02f)
            drawTri(cx + triW * 0.52f, cy + h * 0.02f)
        }

        SmartCollectionVisualKind.STAR_CREST,
        SmartCollectionVisualKind.KIRBY_STAR -> {
            val outerR = r * 1.05f
            val innerR = outerR * 0.44f
            val path = Path()
            for (i in 0 until 10) {
                val angle = -PI / 2.0 + i * PI / 5.0
                val rad = if (i % 2 == 0) outerR else innerR
                val px = cx + (rad * cos(angle)).toFloat()
                val py = cy + (rad * sin(angle)).toFloat()
                if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
            }
            path.close()
            drawPath(path, color = tint)
        }

        SmartCollectionVisualKind.VISOR_WAVE -> {
            // Stylized energy screw/visor emblem
            drawCircle(tint.copy(alpha = 0.85f), radius = r, center = Offset(cx, cy), style = Stroke(width = strokeW))
            val bolt = Path().apply {
                moveTo(cx + r * 0.24f, cy - r * 0.65f)
                lineTo(cx - r * 0.34f, cy + r * 0.02f)
                lineTo(cx + r * 0.08f, cy + r * 0.02f)
                lineTo(cx - r * 0.24f, cy + r * 0.65f)
            }
            drawPath(bolt, color = tint, style = Stroke(width = strokeW * 1.1f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }

        SmartCollectionVisualKind.SPEED_RING -> {
            // Golden speed ring + diagonal motion streak
            drawCircle(tint, radius = r * 0.86f, center = Offset(cx, cy), style = Stroke(width = strokeW * 1.45f))
            drawLine(
                tint.copy(alpha = 0.72f),
                Offset(cx - r * 1.05f, cy + r * 0.32f),
                Offset(cx - r * 0.45f, cy + r * 0.32f),
                strokeWidth = strokeW * 0.85f,
                cap = StrokeCap.Round
            )
            drawLine(
                tint.copy(alpha = 0.72f),
                Offset(cx - r * 0.92f, cy - r * 0.32f),
                Offset(cx - r * 0.36f, cy - r * 0.32f),
                strokeWidth = strokeW * 0.85f,
                cap = StrokeCap.Round
            )
        }

        SmartCollectionVisualKind.RPG_SHIELD -> {
            // Heraldic RPG shield + vertical diamond crystal
            val shield = Path().apply {
                moveTo(cx, cy - r)
                lineTo(cx + r * 0.82f, cy - r * 0.58f)
                lineTo(cx + r * 0.70f, cy + r * 0.24f)
                lineTo(cx, cy + r)
                lineTo(cx - r * 0.70f, cy + r * 0.24f)
                lineTo(cx - r * 0.82f, cy - r * 0.58f)
                close()
            }
            drawPath(shield, color = tint, style = Stroke(width = strokeW, join = StrokeJoin.Round))
            val gem = Path().apply {
                moveTo(cx, cy - r * 0.42f)
                lineTo(cx + r * 0.28f, cy)
                lineTo(cx, cy + r * 0.42f)
                lineTo(cx - r * 0.28f, cy)
                close()
            }
            drawPath(gem, color = tint)
        }

        SmartCollectionVisualKind.MOON_CREST -> {
            // Crescent moon crest
            val moon = Path().apply {
                addOval(androidx.compose.ui.geometry.Rect(cx - r * 0.85f, cy - r * 0.85f, cx + r * 0.85f, cy + r * 0.85f))
            }
            val cutout = Path().apply {
                addOval(androidx.compose.ui.geometry.Rect(cx - r * 0.30f, cy - r * 0.95f, cx + r * 1.05f, cy + r * 0.58f))
            }
            val crescent = Path.combine(androidx.compose.ui.graphics.PathOperation.Difference, moon, cutout)
            drawPath(crescent, color = tint)
        }

        else -> {
            drawCircle(tint, radius = r * 0.5f, center = Offset(cx, cy))
        }
    }
}
