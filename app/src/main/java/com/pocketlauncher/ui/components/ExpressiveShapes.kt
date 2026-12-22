package com.pocketlauncher.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.RoundedPolygon
import androidx.graphics.shapes.toPath
import com.pocketlauncher.data.IconShape
import com.pocketlauncher.ui.theme.LocalAnimationsEnabled

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun segmentedGroupShape(
    isFirst: Boolean,
    isLast: Boolean,
    pressed: Boolean,
    outer: Dp = 20.dp,
    inner: Dp = 5.dp
): Shape {
    val animationsEnabled = LocalAnimationsEnabled.current
    val targetTop = if (isFirst || pressed) outer else inner
    val targetBottom = if (isLast || pressed) outer else inner
    if (!animationsEnabled) {
        return RoundedCornerShape(
            topStart = targetTop,
            topEnd = targetTop,
            bottomStart = targetBottom,
            bottomEnd = targetBottom
        )
    }
    val spec = MaterialTheme.motionScheme.fastSpatialSpec<Dp>()
    val top by animateDpAsState(targetTop, spec, label = "segmentTop")
    val bottom by animateDpAsState(targetBottom, spec, label = "segmentBottom")
    return RoundedCornerShape(topStart = top, topEnd = top, bottomStart = bottom, bottomEnd = bottom)
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
internal fun materialPolygonForIconShape(iconShape: IconShape): RoundedPolygon? =
    when (iconShape) {
        IconShape.SUNNY -> MaterialShapes.Sunny
        IconShape.COOKIE_9 -> MaterialShapes.Cookie9Sided
        IconShape.COOKIE_12 -> MaterialShapes.Cookie12Sided
        else -> null
    }

private val polygonShapeLock = Any()
private val polygonShapeCache = mutableMapOf<RoundedPolygon, Shape>()

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
internal fun composeMaterialPolygonShape(polygon: RoundedPolygon): Shape {
    synchronized(polygonShapeLock) { polygonShapeCache[polygon] }?.let { return it }
    val sourcePath = polygon.toPath().asComposePath()
    val shape = FittedPolygonShape(sourcePath)
    synchronized(polygonShapeLock) {
        if (polygonShapeCache.size < 64) polygonShapeCache[polygon] = shape
    }
    return shape
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
internal fun buildFittedAndroidPolygonPath(
    polygon: RoundedPolygon,
    width: Float,
    height: Float
): android.graphics.Path {
    val androidPath = polygon.toPath()
    val bounds = android.graphics.RectF()
    androidPath.computeBounds(bounds, true)
    if (bounds.width() > 0f && bounds.height() > 0f && width > 0f && height > 0f) {
        val scale = minOf(width / bounds.width(), height / bounds.height())
        val matrix = android.graphics.Matrix().apply {
            postTranslate(-bounds.centerX(), -bounds.centerY())
            postScale(scale, scale)
            postTranslate(width / 2f, height / 2f)
        }
        androidPath.transform(matrix)
    }
    return androidPath
}

internal class FittedPolygonShape(
    private val sourcePath: Path
) : Shape {
    private val sourceBounds = sourcePath.getBounds()

    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline {
        val path = Path().apply { addPath(sourcePath) }
        if (sourceBounds.width > 0f && sourceBounds.height > 0f && size.width > 0f && size.height > 0f) {
            val scale = minOf(size.width / sourceBounds.width, size.height / sourceBounds.height)
            path.translate(-sourceBounds.center)
            path.transform(Matrix().apply { scale(scale, scale) })
            path.translate(Offset(size.width / 2f, size.height / 2f))
        }
        return Outline.Generic(path)
    }
}
