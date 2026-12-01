package des.c5inco.pokedexer.lighting

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.lighting.Light
import androidx.compose.ui.lighting.SurfaceGeometrySpec
import androidx.compose.ui.lighting.SurfaceMaterial
import androidx.compose.ui.lighting.illuminate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

internal const val TAU = (2 * PI).toFloat()
private const val NANOS_PER_SECOND = 1_000_000_000f

/**
 * Lights the content the way light falls on a real surface: each pixel becomes `content × light`,
 * so unlit areas fall to black instead of being washed out, and a coloured light tints what it
 * touches. Glossy [specular] highlights and [fresnel] rims are then added on top.
 *
 * The diffuse pass uses [BlendMode.Modulate] inside an offscreen layer, so it multiplies only this
 * composable's own pixels and not whatever was drawn behind it.
 */
internal fun Modifier.litSurface(
    geometry: SurfaceGeometrySpec,
    lights: () -> List<Light>,
    glossLights: () -> List<Light> = lights,
    diffuse: Color = Color.White,
    specular: Color = Color.Unspecified,
    shininess: Float = 32f,
    fresnel: Float = 0f,
): Modifier {
    val glossy = specular != Color.Unspecified || fresnel > 0f
    return this
        .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
        .then(
            if (glossy) {
                Modifier.illuminate(BlendMode.Plus) {
                    this.lights = glossLights()
                    var material = SurfaceMaterial.None
                    if (specular != Color.Unspecified) {
                        material = material.specular(specular, shininess)
                    }
                    if (fresnel > 0f) material = material.fresnel(fresnel)
                    surfaceMaterial = material
                    surfaceGeometrySpec = geometry
                }
            } else {
                Modifier
            }
        )
        .illuminate(BlendMode.Modulate) {
            this.lights = lights()
            surfaceMaterial = SurfaceMaterial.diffuse(diffuse)
            surfaceGeometrySpec = geometry
        }
}

/** Hermite ease from 0 at [from] to 1 at [to]. */
internal fun smoothstep(from: Float, to: Float, t: Float): Float {
    val x = ((t - from) / (to - from)).coerceIn(0f, 1f)
    return x * x * (3f - 2f * x)
}

/** Organic 0..1-ish flame flicker made of a few incommensurate sines. */
internal fun flicker(t: Float, seed: Float = 0f): Float =
    0.82f +
        0.09f * sin(t * 9.1f + seed) +
        0.06f * sin(t * 23.7f + seed * 2.3f) +
        0.04f * sin(t * 41.3f + seed * 5.1f)

/**
 * Follows [target] every frame with exponential smoothing, so lights glide after a finger or an
 * autopilot path instead of jumping. Returns [Offset.Unspecified] until the target is specified.
 */
@Composable
internal fun rememberFollower(sharpness: Float = 10f, target: () -> Offset): State<Offset> {
    val state = remember { mutableStateOf(Offset.Unspecified) }
    LaunchedEffect(Unit) {
        var last = withFrameNanos { it }
        while (true) {
            withFrameNanos { now ->
                val dt = (now - last) / NANOS_PER_SECOND
                last = now
                val goal = target()
                val current = state.value
                state.value =
                    if (!current.isSpecified || !goal.isSpecified) {
                        goal
                    } else {
                        lerp(current, goal, 1f - exp(-sharpness * dt))
                    }
            }
        }
    }
    return state
}

internal fun Density.toDpOffset(offset: Offset): DpOffset =
    DpOffset(offset.x.toDp(), offset.y.toDp())


/** Height of the API header each lab page draws below the status bar; demos leave room for it. */
internal val LabHeaderHeight = 112.dp

private val ApiColor = Color(0xFF9FD8FF)

/** Renders `code` spans as highlighted API names. */
private fun apiLine(line: String) = buildAnnotatedString {
    line.split('`').forEachIndexed { i, part ->
        if (i % 2 == 1) {
            withStyle(SpanStyle(color = ApiColor, fontWeight = FontWeight.Bold)) { append(part) }
        } else {
            append(part)
        }
    }
}

/** The header of a lab page: which lighting APIs the demo uses and what each one does. */
@Composable
internal fun LabHeader(title: String, lines: List<String>, page: String, modifier: Modifier = Modifier) {
    Column(
        modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    0f to Color.Black.copy(alpha = 0.8f),
                    0.75f to Color.Black.copy(alpha = 0.55f),
                    1f to Color.Transparent,
                )
            )
            .statusBarsPadding()
            .height(LabHeaderHeight)
            .padding(horizontal = 20.dp, vertical = 10.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = Color.White)
            Spacer(Modifier.weight(1f))
            Text(
                apiLine("`Modifier.illuminate { }`   $page"),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Medium,
                color = Color.White.copy(alpha = 0.6f),
            )
        }
        Spacer(Modifier.height(6.dp))
        lines.forEach {
            Text(
                apiLine(it),
                style = MaterialTheme.typography.bodySmall,
                fontSize = 11.5.sp,
                lineHeight = 16.sp,
                color = Color.White.copy(alpha = 0.85f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
