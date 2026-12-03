package des.c5inco.pokedexer.lighting

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.lighting.DirectionalLight
import androidx.compose.ui.lighting.LightPosition
import androidx.compose.ui.lighting.PointLight
import androidx.compose.ui.lighting.SurfaceGeometrySpec
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import des.c5inco.pokedexer.di.metroViewModel
import des.c5inco.pokedexer.ui.pokedex.PokedexUiState
import des.c5inco.pokedexer.ui.pokedex.PokedexViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.graphicsLayer
import des.c5inco.pokedexer.ui.pokedex.PokedexCard
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin
import kotlinx.coroutines.withTimeoutOrNull

private val Cave = Color(0xFF0B0C16)
private val TorchColor = Color(0xFFFFD9A0)
private val CardShape = RoundedCornerShape(16.dp)
private val TorchReach = 380.dp
/** How quickly a flung torch slows down, per second. */
private const val COAST_DECAY = 2.5f
/** How quickly a released torch settles onto its autopilot path, per second. */
private const val RESUME_DECAY = 0.7f
private const val PATH_SEARCH_STEP = 0.05f
private const val PATH_SEARCH_STEPS = 1800

/**
 * HM05 Flash: the real Gen I Pokédex grid in a pitch-dark cave, scrolling under a torch that flies on
 * its own. Every card shares one [LightPosition.Global] point light, so a single pool of warm light
 * falls across the grid and cards scrolling through it light up as they pass; each card is a
 * convex slab, so its bevel glints on the side facing the torch. Vertical drags scroll the grid;
 * long-press and drag to carry the torch yourself.
 */
@Composable
fun FlashPokedexDemo(time: () -> Float) {
    // The real Pokédex's data path: its ViewModel from the app graph, Room, and the Gen I loader,
    // which fetches the generation on a fresh install.
    val viewModel: PokedexViewModel = metroViewModel()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val pokemon = (state as? PokedexUiState.Ready)?.pokemon.orEmpty()
    val favorites = (state as? PokedexUiState.Ready)?.favoriteIds.orEmpty()
    var touch by remember { mutableStateOf(Offset.Unspecified) }
    var screen by remember { mutableStateOf(Offset(1080f, 2400f)) }
    // Where and how fast the finger let go of the torch, and when.
    var release by remember { mutableStateOf(Offset.Unspecified) }
    var releaseVelocity by remember { mutableStateOf(Offset.Zero) }
    var releaseTime by remember { mutableFloatStateOf(0f) }
    // Shifts the autopilot's clock so its path resumes from the point nearest the release.
    var phase by remember { mutableFloatStateOf(0f) }
    val haptics = LocalHapticFeedback.current
    val path = { t: Float ->
        Offset(
            screen.x * (0.5f + 0.34f * sin(0.7f * t)),
            screen.y * (0.5f + 0.3f * sin(0.45f * t + 1f) * cos(0.2f * t)),
        )
    }
    val wander = { t: Float -> path(t + phase) }
    val torch =
        rememberFollower(sharpness = 14f) {
            val t = time()
            when {
                touch.isSpecified -> touch
                !release.isSpecified -> wander(t)
                else -> {
                    // Let go: the autopilot resumes from the nearest point on its path, so the
                    // torch carries on from the release point. The gap to that point and the
                    // fling's coast fade together, leaving the torch on its path a few seconds on.
                    val since = (t - releaseTime).coerceAtLeast(0f)
                    val coast = (1f - exp(-COAST_DECAY * since)) / COAST_DECAY
                    val gap = release - wander(releaseTime)
                    val margin = 0.08f * screen.x
                    (wander(t) + (gap + releaseVelocity * coast) * exp(-RESUME_DECAY * since)).let {
                        Offset(
                            it.x.coerceIn(margin, screen.x - margin),
                            it.y.coerceIn(margin, screen.y - margin),
                        )
                    }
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
    val bars = WindowInsets.statusBars.asPaddingValues()
    val nav = WindowInsets.navigationBars.asPaddingValues()

    Box(
        Modifier.fillMaxSize()
            .background(Cave)
            .pointerInput(Unit) {
                screen = Offset(size.width.toFloat(), size.height.toFloat())
                // Watches every touch on the Initial pass, before the grid and cards see it. A
                // touch that moves first is left alone, so the grid scrolls; one that holds still
                // for a long press grabs the torch, and from then on the grid never sees it.
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false, PointerEventPass.Initial)
                    val slop = viewConfiguration.touchSlop
                    val held =
                        withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
                            while (true) {
                                val change =
                                    awaitPointerEvent(PointerEventPass.Initial).changes.firstOrNull {
                                        it.id == down.id
                                    } ?: return@withTimeoutOrNull false
                                if (!change.pressed) return@withTimeoutOrNull false
                                if ((change.position - down.position).getDistance() > slop) {
                                    return@withTimeoutOrNull false
                                }
                            }
                            @Suppress("UNREACHABLE_CODE") false
                        } ?: true
                    if (!held) return@awaitEachGesture
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    touch = down.position
                    val tracker = VelocityTracker()
                    var last = down.position
                    while (true) {
                        val change =
                            awaitPointerEvent(PointerEventPass.Initial).changes.firstOrNull {
                                it.id == down.id
                            } ?: break
                        last = change.position
                        touch = change.position
                        tracker.addPosition(change.uptimeMillis, change.position)
                        change.consume()
                        if (!change.pressed) break
                    }
                    val velocity = tracker.calculateVelocity()
                    val now = time()
                    // The path never repeats exactly, so search the next minute and a half of it
                    // for the moment it passes closest to the release point.
                    val nearest =
                        (0 until PATH_SEARCH_STEPS)
                            .map { now + it * PATH_SEARCH_STEP }
                            .minBy { (path(it) - last).getDistanceSquared() }
                    phase = nearest - now
                    release = last
                    releaseVelocity = Offset(velocity.x, velocity.y)
                    releaseTime = now
                    touch = Offset.Unspecified
                }
            }
    ) {
        // The grid runs under the header and the page tabs, so cards scroll out behind them.
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier.fillMaxSize(),
            contentPadding =
                PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = bars.calculateTopPadding() + LabHeaderHeight + 8.dp,
                    bottom = nav.calculateBottomPadding() + 72.dp,
                ),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(pokemon, key = { it.id }) { p ->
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
                            glossLights = { if (lit) listOf(torchLight()) else emptyList() },
                            specular = Color(0xFFFFF1DC).copy(alpha = 0.55f),
                            shininess = 40f,
                            fresnel = 0.06f,
                        )
                ) {
                    PokedexCard(
                        pokemon = p,
                        isFavorite = p.id in favorites,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
        if (pokemon.isEmpty()) {
            // Until the generation arrives, the torch searches an empty cave.
            Text(
                "Searching the cave…",
                style = MaterialTheme.typography.titleMedium,
                color = TorchColor,
                modifier =
                    Modifier.align(Alignment.Center).graphicsLayer {
                        alpha = 0.35f + 0.5f * flicker(time())
                    },
            )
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

