package des.c5inco.pokedexer.ui.common

import androidx.compose.animation.core.InfiniteRepeatableSpec
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.PointMode
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.VertexMode
import androidx.compose.ui.graphics.Vertices
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.tooling.preview.Preview
import des.c5inco.pokedexer.ui.theme.AppTheme
import kotlin.math.hypot

private const val POINT_STROKE_WIDTH = 4f * 0.001f
private const val DEBUG_POINT_ALPHA = 0.9f
private const val CUBIC_CONTROL_FRACTION = 0.5f
private const val CUBIC_COEFF_THREE = 3f
private const val BEZIER_ARC_SAMPLES = 16
private const val MAX_CACHED_MESHES = 64
private const val MAX_CACHED_MESH_VERTICES = 512
private const val CACHE_LOAD_FACTOR = 0.75f
private const val EDGE_START_POSITION = 0
private const val EDGE_MIDDLE_POSITION = 1
private const val EDGE_END_POSITION = 2
private const val TRIANGLES_PER_QUAD_INDICES = 6

private val DefaultModifyIndices: (List<Int>) -> List<Int> = { it }

data class MeshGradientOptions(
    val blendMode: BlendMode = BlendMode.DstIn,
    val showPoints: Boolean = false,
    val modifyIndices: (List<Int>) -> List<Int> = DefaultModifyIndices,
)

@Preview
@Composable
private fun MeshGradientPreview() {
    val indigo700 = Color(0xFF3F51B5)
    val magenta = Color(0xFFFF00FF)
    val midpoint = 0.5f
    val lowerRowY = 0.4f
    val infiniteTransition = rememberInfiniteTransition(label = "meshGradientTransition")
    val animatedPoint by
        infiniteTransition.animateFloat(
            initialValue = .8f,
            targetValue = .1f,
            animationSpec =
                InfiniteRepeatableSpec(
                    animation = tween(durationMillis = 10_000, easing = LinearEasing),
                    repeatMode = RepeatMode.Reverse,
                ),
            label = "animatedPoint",
        )

    val colors =
        listOf(
            listOf(
                Offset(0f, 0f) to magenta,
                Offset(midpoint, 0f) to magenta,
                Offset(1f, 0f) to magenta,
            ),
            listOf(
                Offset(0f, lowerRowY) to indigo700,
                Offset(midpoint, animatedPoint) to indigo700,
                Offset(1f, lowerRowY) to indigo700,
            ),
            listOf(
                Offset(0f, 1f) to Color.DarkGray,
                Offset(midpoint, 1f) to Color.DarkGray,
                Offset(1f, 1f) to Color.DarkGray,
            ),
        )

    AppTheme {
        Surface(modifier = Modifier.fillMaxSize(), color = Color.DarkGray) {
            Row(Modifier.fillMaxSize()) {
                Column(
                    Modifier.fillMaxSize()
                        .meshGradient(points = colors, resolutionX = 32, resolutionY = 32)
                ) {}
            }
        }
    }
}

private data class MeshCacheKey(
    val points: List<List<Pair<Offset, Color>>>,
    val resolutionX: Int,
    val resolutionY: Int,
)

private val meshCacheLock = Any()
private val meshPointDataCache =
    object : LinkedHashMap<MeshCacheKey, PointData>(MAX_CACHED_MESHES, CACHE_LOAD_FACTOR, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<MeshCacheKey, PointData>?): Boolean =
            size > MAX_CACHED_MESHES
    }

internal fun resolveMeshPointData(
    points: List<List<Pair<Offset, Color>>>,
    resolutionX: Int,
    resolutionY: Int,
): PointData {
    val gridWidth = (points[0].size * resolutionX) - (resolutionX - 1)
    val gridHeight = (points.size * resolutionY) - (resolutionY - 1)
    if (gridWidth * gridHeight > MAX_CACHED_MESH_VERTICES) {
        return PointData(points, resolutionX, resolutionY)
    }

    val lookupKey = MeshCacheKey(points, resolutionX, resolutionY)
    val cached = synchronized(meshCacheLock) { meshPointDataCache[lookupKey] }
    return cached
        ?: run {
            val frozenPoints = points.map { it.toList() }
            val computed = PointData(frozenPoints, resolutionX, resolutionY)
            val insertKey = MeshCacheKey(frozenPoints, resolutionX, resolutionY)
            synchronized(meshCacheLock) { meshPointDataCache.getOrPut(insertKey) { computed } }
        }
}

internal fun clearMeshGradientCacheForTest() {
    synchronized(meshCacheLock) { meshPointDataCache.clear() }
}

// Code adapted from: https://gist.github.com/sinasamaki/05725557c945c5329fdba4a3494aaecb
@Composable
fun Modifier.meshGradient(
    points: List<List<Pair<Offset, Color>>>,
    resolutionX: Int = 1,
    resolutionY: Int = 1,
    options: MeshGradientOptions = MeshGradientOptions(),
): Modifier {
    val pointData =
        remember(points, resolutionX, resolutionY) {
            resolveMeshPointData(points, resolutionX, resolutionY)
        }

    return drawWithCache {
        val vertices =
            if (options.modifyIndices === DefaultModifyIndices) {
                pointData.defaultVertices()
            } else {
                Vertices(
                    vertexMode = VertexMode.Triangles,
                    positions = pointData.offsets,
                    textureCoordinates = pointData.offsets,
                    colors = pointData.colors,
                    indices = options.modifyIndices(pointData.indices),
                )
            }

        onDrawBehind {
            drawIntoCanvas { canvas ->
                scale(scaleX = size.width, scaleY = size.height, pivot = Offset.Zero) {
                    canvas.drawVertices(
                        vertices = vertices,
                        blendMode = options.blendMode,
                        paint = paint,
                    )
                }

                if (options.showPoints) {
                    scale(scaleX = size.width, scaleY = size.height, pivot = Offset.Zero) {
                        canvas.drawPoints(
                            pointMode = PointMode.Points,
                            points = pointData.offsets,
                            paint = debugPointPaint,
                        )
                    }
                }
            }
        }
    }
}

internal class PointData(
    points: List<List<Pair<Offset, Color>>>,
    private val stepsX: Int,
    private val stepsY: Int,
) {
    private val mutableOffsets: MutableList<Offset>
    private val mutableColors: MutableList<Color>
    val offsets: List<Offset>
        get() = mutableOffsets

    val colors: List<Color>
        get() = mutableColors

    val indices: List<Int>
    private val xLength: Int = (points[0].size * stepsX) - (stepsX - 1)
    private val yLength: Int = (points.size * stepsY) - (stepsY - 1)

    @Volatile private var cachedDefaultVertices: Vertices? = null

    init {
        val totalVertices = xLength * yLength
        mutableOffsets = MutableList(totalVertices) { Offset.Zero }
        mutableColors = MutableList(totalVertices) { Color.Transparent }
        indices = buildTriangleIndices(columns = xLength, rows = yLength)
        val sampler = CubicArcSampler()
        generateHorizontalOffsets(points, sampler)
        generateVerticalOffsets(points, sampler)
    }

    internal fun defaultVertices(): Vertices {
        cachedDefaultVertices?.let { return it }
        val built =
            Vertices(
                vertexMode = VertexMode.Triangles,
                positions = offsets,
                textureCoordinates = offsets,
                colors = colors,
                indices = indices,
            )
        cachedDefaultVertices = built
        return built
    }

    private fun generateHorizontalOffsets(
        points: List<List<Pair<Offset, Color>>>,
        sampler: CubicArcSampler,
    ) {
        for (y in 0..points.lastIndex) {
            val row = points[y]
            val targetY = y * stepsY
            for (x in 0..row.lastIndex) {
                val startOffset = row[x].first
                val startColor = row[x].second
                setVertex(x * stepsX, targetY, startOffset, startColor)

                if (x == row.lastIndex) continue

                val endOffset = row[x + 1].first
                val endColor = row[x + 1].second
                val position =
                    when (x) {
                        0 -> EDGE_START_POSITION
                        row.lastIndex - 1 -> EDGE_END_POSITION
                        else -> EDGE_MIDDLE_POSITION
                    }
                val delta = (endOffset.x - startOffset.x) * CUBIC_CONTROL_FRACTION
                val c1x =
                    if (position == EDGE_START_POSITION) startOffset.x else startOffset.x + delta
                val c2x = if (position == EDGE_END_POSITION) endOffset.x else endOffset.x - delta

                sampler.prepare(
                    p0 = startOffset,
                    c1 = Offset(c1x, startOffset.y),
                    c2 = Offset(c2x, endOffset.y),
                    p3 = endOffset,
                )

                for (i in 1..<stepsX) {
                    val fraction = i / stepsX.toFloat()
                    setVertex(
                        x = (x * stepsX) + i,
                        y = targetY,
                        offset = sampler.positionAt(fraction),
                        color = lerp(startColor, endColor, fraction),
                    )
                }
            }
        }
    }

    private fun generateVerticalOffsets(
        points: List<List<Pair<Offset, Color>>>,
        sampler: CubicArcSampler,
    ) {
        for (y in 0..<points.lastIndex) {
            // Preserve the legacy vertical edge condition (points[y].lastIndex - 1) for parity.
            val position =
                when (y) {
                    0 -> EDGE_START_POSITION
                    points[y].lastIndex - 1 -> EDGE_END_POSITION
                    else -> EDGE_MIDDLE_POSITION
                }
            for (x in 0..<xLength) {
                val startOffset = getOffset(x, y * stepsY)
                val endOffset = getOffset(x, (y + 1) * stepsY)
                val startColor = getColor(x, y * stepsY)
                val endColor = getColor(x, (y + 1) * stepsY)
                val delta = (endOffset.y - startOffset.y) * CUBIC_CONTROL_FRACTION
                val c1y =
                    if (position == EDGE_START_POSITION) startOffset.y else startOffset.y + delta
                val c2y = if (position == EDGE_END_POSITION) endOffset.y else endOffset.y - delta

                sampler.prepare(
                    p0 = startOffset,
                    c1 = Offset(startOffset.x, c1y),
                    c2 = Offset(endOffset.x, c2y),
                    p3 = endOffset,
                )

                for (i in 1..<stepsY) {
                    val fraction = i / stepsY.toFloat()
                    setVertex(
                        x = x,
                        y = (y * stepsY) + i,
                        offset = sampler.positionAt(fraction),
                        color = lerp(startColor, endColor, fraction),
                    )
                }
            }
        }
    }

    private fun getOffset(x: Int, y: Int): Offset = mutableOffsets[(y * xLength) + x]

    private fun getColor(x: Int, y: Int): Color = mutableColors[(y * xLength) + x]

    private fun setVertex(x: Int, y: Int, offset: Offset, color: Color) {
        val index = (y * xLength) + x
        mutableOffsets[index] = offset
        mutableColors[index] = color
    }
}

private class CubicArcSampler {
    private val sampleX = FloatArray(BEZIER_ARC_SAMPLES + 1)
    private val sampleY = FloatArray(BEZIER_ARC_SAMPLES + 1)
    private val cumulativeLength = FloatArray(BEZIER_ARC_SAMPLES + 1)

    fun prepare(p0: Offset, c1: Offset, c2: Offset, p3: Offset) {
        sampleX[0] = p0.x
        sampleY[0] = p0.y
        cumulativeLength[0] = 0f

        var prevX = p0.x
        var prevY = p0.y
        var total = 0f

        for (step in 1..BEZIER_ARC_SAMPLES) {
            val t = step / BEZIER_ARC_SAMPLES.toFloat()
            val u = 1f - t
            val uu = u * u
            val tt = t * t
            val uuu = uu * u
            val ttt = tt * t
            val threeUuT = CUBIC_COEFF_THREE * uu * t
            val threeUTt = CUBIC_COEFF_THREE * u * tt

            val x = (uuu * p0.x) + (threeUuT * c1.x) + (threeUTt * c2.x) + (ttt * p3.x)
            val y = (uuu * p0.y) + (threeUuT * c1.y) + (threeUTt * c2.y) + (ttt * p3.y)
            total += hypot(x - prevX, y - prevY)

            sampleX[step] = x
            sampleY[step] = y
            cumulativeLength[step] = total
            prevX = x
            prevY = y
        }
    }

    fun positionAt(fraction: Float): Offset {
        val totalLength = cumulativeLength[BEZIER_ARC_SAMPLES]
        if (totalLength <= 0f) {
            return Offset(sampleX[0], sampleY[0])
        }
        val target = fraction * totalLength
        var step = 1
        while (step < BEZIER_ARC_SAMPLES && cumulativeLength[step] < target) {
            step++
        }
        val previous = cumulativeLength[step - 1]
        val segment = cumulativeLength[step] - previous
        val alpha = if (segment > 0f) (target - previous) / segment else 0f
        val x = sampleX[step - 1] + alpha * (sampleX[step] - sampleX[step - 1])
        val y = sampleY[step - 1] + alpha * (sampleY[step] - sampleY[step - 1])
        return Offset(x, y)
    }
}

internal fun buildTriangleIndices(columns: Int, rows: Int): List<Int> {
    val indices = ArrayList<Int>((columns - 1) * (rows - 1) * TRIANGLES_PER_QUAD_INDICES)
    for (y in 0..<rows - 1) {
        for (x in 0..<columns - 1) {
            val topLeft = (y * columns) + x
            val topRight = topLeft + 1
            val bottomLeft = ((y + 1) * columns) + x
            val bottomRight = bottomLeft + 1

            indices.add(topLeft)
            indices.add(bottomLeft)
            indices.add(bottomRight)
            indices.add(topLeft)
            indices.add(topRight)
            indices.add(bottomRight)
        }
    }
    return indices
}

private val paint by lazy(LazyThreadSafetyMode.NONE) { Paint() }
private val debugPointPaint by
    lazy(LazyThreadSafetyMode.NONE) {
        Paint().apply {
            color = Color.White.copy(alpha = DEBUG_POINT_ALPHA)
            strokeWidth = POINT_STROKE_WIDTH
            strokeCap = StrokeCap.Round
            blendMode = BlendMode.SrcOver
        }
    }
