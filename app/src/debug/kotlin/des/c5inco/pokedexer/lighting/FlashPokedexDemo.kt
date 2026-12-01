package des.c5inco.pokedexer.lighting

import androidx.compose.foundation.background
import kotlin.math.exp
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.geometry.lerp
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.lighting.DirectionalLight
import androidx.compose.ui.lighting.LightPosition
import androidx.compose.ui.lighting.PointLight
import androidx.compose.ui.lighting.SurfaceGeometrySpec
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import des.c5inco.pokedexer.data.pokemon.SamplePokemonData
import des.c5inco.pokedexer.ui.pokedex.PokedexCard
import kotlin.math.cos
import kotlin.math.sin

private val Cave = Color(0xFF0B0C16)
private val TorchColor = Color(0xFFFFD9A0)
private val CardShape = RoundedCornerShape(16.dp)
private val TorchReach = 380.dp
/** How quickly a flung torch slows down, per second. */
private const val COAST_DECAY = 2.5f

/**
 * HM05 Flash: the real Pokédex grid in a pitch-dark cave. Your finger is the torch. Every card
 * shares one [LightPosition.Global] point light, so a single pool of warm light falls across the
 * grid; each card is a convex slab, so its bevel glints on the side facing the torch.
 */
@Composable
fun FlashPokedexDemo(time: () -> Float) {
    val pokemon = remember { SamplePokemonData.distinctBy { it.name } }
    var touch by remember { mutableStateOf(Offset.Unspecified) }
    var screen by remember { mutableStateOf(Offset(1080f, 2400f)) }
    // Where and how fast the finger let go of the torch, and when.
    var release by remember { mutableStateOf(Offset.Unspecified) }
    var releaseVelocity by remember { mutableStateOf(Offset.Zero) }
    var releaseTime by remember { mutableFloatStateOf(0f) }
    val wander = { t: Float ->
        Offset(
            screen.x * (0.5f + 0.34f * sin(0.7f * t)),
            screen.y * (0.5f + 0.3f * sin(0.45f * t + 1f) * cos(0.2f * t)),
        )
    }
    val torch =
        rememberFollower(sharpness = 14f) {
            val t = time()
            when {
                touch.isSpecified -> touch
                !release.isSpecified -> wander(t)
                else -> {
                    // Let go: the torch coasts on the fling, then eases back into its wander.
                    val since = (t - releaseTime).coerceAtLeast(0f)
                    val coast = (1f - exp(-COAST_DECAY * since)) / COAST_DECAY
                    val margin = 0.08f * screen.x
                    val drift =
                        (release + releaseVelocity * coast).let {
                            Offset(
                                it.x.coerceIn(margin, screen.x - margin),
                                it.y.coerceIn(margin, screen.y - margin),
                            )
                        }
                    lerp(drift, wander(t), smoothstep(0.6f, 5f, since))
                }
            }
        }
    val density = LocalDensity.current
    // Cool cave ambience from above-left: enough to read every card, dim enough for the torch to lead.
    val moonlight =
        DirectionalLight.fromAngles(
            color = Color(0xFFAFC0FF),
            planeAngleDegrees = 235f,
            elevationDegrees = 62f,
            intensity = 0.34f,
        )
    // One torch light plus the cave ambience. Each extra light costs every card's shader a full
    // pass on the GPU, so the torch is a single light, and cards it can't reach skip it entirely.
    val torchLight = {
        val pos = torch.value.takeIf { it.isSpecified } ?: Offset.Zero
        val f = flicker(time())
        PointLight(
            color = TorchColor,
            position = LightPosition.Global(density.toDpOffset(pos)),
            elevation = 100.dp,
            falloffRadius = TorchReach * (0.94f + 0.06f * f),
            intensity = 1.9f * f,
        )
    }
    val reachPx = with(density) { TorchReach.toPx() }
    val inReach = { card: Rect ->
        val pos = torch.value.takeIf { it.isSpecified } ?: Offset.Zero
        val dx = (pos.x.coerceIn(card.left, card.right) - pos.x)
        val dy = (pos.y.coerceIn(card.top, card.bottom) - pos.y)
        dx * dx + dy * dy < reachPx * reachPx
    }

    Box(
        Modifier.fillMaxSize()
            .background(Cave)
            .pointerInput(Unit) {
                screen = Offset(size.width.toFloat(), size.height.toFloat())
                // The Initial pass sees every touch before the clickable Pokédex cards consume it,
                // so the torch can be grabbed anywhere, including on top of a card.
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false, PointerEventPass.Initial)
                    val tracker = VelocityTracker()
                    var last = down
                    while (true) {
                        val change =
                            awaitPointerEvent(PointerEventPass.Initial).changes.firstOrNull {
                                it.id == down.id
                            } ?: break
                        last = change
                        touch = change.position
                        tracker.addPosition(change.uptimeMillis, change.position)
                        change.consume()
                        if (!change.pressed) break
                    }
                    val velocity = tracker.calculateVelocity()
                    release = last.position
                    releaseVelocity = Offset(velocity.x, velocity.y)
                    releaseTime = time()
                    touch = Offset.Unspecified
                }
            }
    ) {
        Column(Modifier.statusBarsPadding()) {
            Spacer(Modifier.height(LabHeaderHeight))
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                contentPadding = PaddingValues(16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                userScrollEnabled = false,
            ) {
                items(pokemon) { p ->
                    // Cards out of the torch's reach redraw only when it enters or leaves them.
                    var bounds by remember { mutableStateOf(Rect.Zero) }
                    val lit by remember { derivedStateOf { inReach(bounds) } }
                    // PokedexCard reuses its modifier internally, so light a wrapper instead.
                    Box(
                        Modifier.onGloballyPositioned { bounds = it.boundsInRoot() }
                            .litSurface(
                                geometry =
                                    SurfaceGeometrySpec.convex(
                                        CardShape,
                                        thickness = 4.dp,
                                        bevelWidth = 8.dp,
                                    ),
                                lights = {
                                    if (lit) listOf(torchLight(), moonlight) else listOf(moonlight)
                                },
                                glossLights = {
                                    if (lit) listOf(torchLight()) else emptyList()
                                },
                                specular = Color(0xFFFFF1DC).copy(alpha = 0.55f),
                                shininess = 40f,
                                fresnel = 0.06f,
                            )
                    ) {
                        PokedexCard(pokemon = p, modifier = Modifier.fillMaxWidth())
                    }
                }
            }
        }
        // The torch itself: a small flickering flame glow, drawn above the lit grid.
        Box(
            Modifier.fillMaxSize().drawBehind {
                val pos = torch.value.takeIf { it.isSpecified } ?: return@drawBehind
                val f = flicker(time())
                // Faint warm haze in the air around the torch, then a small flame core.
                val haze = 190.dp.toPx() * f
                drawCircle(
                    Brush.radialGradient(
                        0f to Color(0xFFFFB066).copy(alpha = 0.16f),
                        1f to Color.Transparent,
                        center = pos,
                        radius = haze,
                    ),
                    radius = haze,
                    center = pos,
                    blendMode = BlendMode.Plus,
                )
                val core = 26.dp.toPx() * f
                drawCircle(
                    Brush.radialGradient(
                        0f to Color.White,
                        0.25f to Color(0xFFFFE6B0),
                        0.6f to TorchColor.copy(alpha = 0.35f),
                        1f to Color.Transparent,
                        center = pos,
                        radius = core,
                    ),
                    radius = core,
                    center = pos,
                    blendMode = BlendMode.Plus,
                )
            }
        )
    }
}
