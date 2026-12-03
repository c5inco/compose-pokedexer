package des.c5inco.pokedexer.lighting

import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.lighting.LightPosition
import androidx.compose.ui.lighting.PointLight
import androidx.compose.ui.lighting.SurfaceGeometrySpec
import androidx.compose.ui.lighting.SurfaceMaterial
import androidx.compose.ui.lighting.illuminate
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import des.c5inco.pokedexer.shared.model.Type
import des.c5inco.pokedexer.shared.theme.getSeedColorForType
import des.c5inco.pokedexer.ui.common.Pokeball
import des.c5inco.pokedexer.ui.common.PokemonImage
import des.c5inco.pokedexer.ui.common.mapTypeToIcon
import des.c5inco.pokedexer.ui.theme.PokemonTypesTheme
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

private val CardWidth = 320.dp
private val CardHeight = 456.dp
private val CardShape = RoundedCornerShape(22.dp)
private const val MAX_TILT_DEGREES = 16f
/** A release must travel this far, or flick faster than [FlingSpeed], to swap cards. */
private val SwipeThreshold = 150.dp
/** Flick speed per second that swaps cards even on a short drag. */
private val FlingSpeed = 580.dp
/** How far each face-down card peeks out above the one in front of it. */
private val DeckStep = 14.dp
/** Face-down cards drawn behind the top card. */
private const val DECK_DEPTH = 3
/** How far beside the deck a swiped card flies before it tucks back under, in card widths. */
private const val THROW = 1.4f
private const val PI_F = PI.toFloat()
private val Silver =
    Brush.linearGradient(
        listOf(Color(0xFFF4F4F8), Color(0xFF9EA3B0), Color(0xFFFFFFFF), Color(0xFFB7BCC8))
    )
private val Rainbow =
    listOf(
        Color(0xFFFF3D8B),
        Color(0xFFFFB13D),
        Color(0xFF4DFF7C),
        Color(0xFF3DC8FF),
        Color(0xFF8A4DFF),
        Color(0xFFFF3D8B),
    )

private class HoloCard(
    val id: Int,
    val name: String,
    val type: Type,
    val stage: String,
    val hp: Int,
    val attack: String,
    val damage: Int,
    val text: String,
    val number: String,
) {
    val seed = Color(getSeedColorForType(listOf(type.name)))
    /** The rainbow pulled toward the card's type colour, so every card's foil has its own cast. */
    val foil = Rainbow.map { lerp(it, seed, 0.3f) }
}

private val Cards =
    listOf(
        HoloCard(
            6,
            "Charizard",
            Type.Fire,
            "STAGE 2 · Evolves from Charmeleon",
            180,
            "Fire Spin",
            100,
            "Discard 2 Energy attached to this Pokémon. Its fiery breath melts anything.",
            "006/165",
        ),
        HoloCard(
            9,
            "Blastoise",
            Type.Water,
            "STAGE 2 · Evolves from Wartortle",
            170,
            "Hydro Pump",
            120,
            "Does 20 more damage for each Water Energy attached to this Pokémon.",
            "009/165",
        ),
        HoloCard(
            3,
            "Venusaur",
            Type.Grass,
            "STAGE 2 · Evolves from Ivysaur",
            180,
            "Solar Beam",
            90,
            "Heal 30 damage from this Pokémon. Its petals drink in the sun.",
            "003/165",
        ),
        HoloCard(
            25,
            "Pikachu",
            Type.Electric,
            "BASIC",
            70,
            "Thunderbolt",
            120,
            "Discard all Energy from this Pokémon. Sparks crackle off its cheeks.",
            "025/165",
        ),
        HoloCard(
            150,
            "Mewtwo",
            Type.Psychic,
            "BASIC",
            130,
            "Psystrike",
            160,
            "Damage isn't affected by any effects on the Defending Pokémon.",
            "150/165",
        ),
        HoloCard(
            94,
            "Gengar",
            Type.Ghost,
            "STAGE 2 · Evolves from Haunter",
            160,
            "Shadow Ball",
            130,
            "The Defending Pokémon is now Confused. It lurks in every shadow.",
            "094/165",
        ),
    )


/**
 * Where a card sits in the deck this frame. [x] is in card widths, [y] in [DeckStep]s, [flip] is
 * the rotationY in degrees (face down past 90), [sweep] (-1..1) races the reflections across the
 * face, [tilt] scales the finger tilt and [lift] (0 resting in the stack, 1 on top) scales the
 * shadow and glare.
 */
private class Pose(
    val x: Float = 0f,
    val y: Float = 0f,
    val rotation: Float = 0f,
    val flip: Float = 0f,
    val scale: Float = 1f,
    val dim: Float = 0f,
    val sweep: Float = 0f,
    val tilt: Float = 1f,
    val lift: Float = 1f,
) {
    val faceUp
        get() = abs(flip) < 90f
}

/** A face-down card [depth] places behind the top card. */
private fun restingPose(depth: Float) =
    Pose(
        y = -depth,
        flip = 180f,
        scale = 1f - 0.05f * depth,
        dim = 0.16f * depth,
        tilt = 0f,
        lift = 0f,
    )

/**
 * The top card being swiped away ([dir] +1 to the left, -1 to the right): it follows the finger
 * out beside the deck with a twist, then slides back under the stack, turning face down.
 */
private fun outgoingPose(t: Float, dir: Int): Pose {
    val arc = sin(PI_F * t)
    val under = smoothstep(0.5f, 1f, t)
    return Pose(
        x = -dir * THROW * arc,
        y = -DECK_DEPTH * under,
        rotation = -dir * 18f * arc,
        flip = -dir * 180f * under,
        scale = 1f + 0.05f * arc * (1f - under) - 0.05f * DECK_DEPTH * under,
        dim = 0.16f * DECK_DEPTH * under,
        sweep = -dir * arc,
        tilt = 1f - smoothstep(0f, 0.5f, t),
        lift = 1f - under,
    )
}

/** The face-down card under the top one rising out of the stack and flipping face up. */
private fun incomingPose(t: Float, dir: Int): Pose {
    val turn = smoothstep(0.18f, 0.86f, t)
    val depth = 1f - smoothstep(0f, 0.86f, t)
    val pop = sin(PI_F * turn)
    return Pose(
        y = -depth - 1.8f * pop,
        flip = dir * 180f * (1f - turn),
        scale = 1f - 0.05f * depth + 0.08f * pop,
        dim = 0.16f * depth,
        sweep = dir * (1f - turn),
        tilt = turn,
        lift = 1f - depth,
    )
}

/**
 * A deck of six holographic trading cards, one per type. Dragging tilts the top card in 3D; a
 * white PointLight glare (specular + fresnel on a convex slab) slides against the tilt, and a
 * second light, multiplied into a type-tinted rainbow foil, decides where the foil shows. Swiping
 * the top card left or right throws it aside and tucks it under the deck while the next (left) or
 * previous (right) card flips face up: the lights race across both faces, the glare flares and the
 * backdrop shifts to the incoming type's colour.
 */
@Composable
fun HoloCardDemo(time: () -> Float) {
    var touch by remember { mutableStateOf(Offset.Unspecified) }
    var top by remember { mutableIntStateOf(0) }
    // +1 while the next card comes up (swipe left), -1 for the previous one (swipe right).
    var dir by remember { mutableIntStateOf(0) }
    // Swipe progress: 0 at rest, 1 once the incoming card lies on top.
    var t by remember { mutableFloatStateOf(0f) }
    var settling by remember { mutableStateOf<Job?>(null) }
    var committing by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val tiltState =
        rememberFollower(sharpness = 7f) {
            if (touch.isSpecified) {
                touch
            } else {
                val t = time()
                Offset(0.85f * sin(0.9f * t), 0.55f * sin(1.4f * t + 0.6f))
            }
        }
    val tilt = { tiltState.value.takeIf { it.isSpecified } ?: Offset.Zero }
    val motion = { if (dir == 0) 0f else sin(PI_F * t.coerceIn(0f, 1f)) }
    val tucked by remember { derivedStateOf { dir != 0 && t > 0.5f } }
    fun land() {
        if (committing) top = (top + dir).mod(Cards.size)
        dir = 0
        t = 0f
    }

    Box(
        Modifier.fillMaxSize()
            .drawBehind {
                val from = Cards[top].seed
                val tint =
                    if (dir == 0) from
                    else lerp(from, Cards[(top + dir).mod(Cards.size)].seed, smoothstep(0.2f, 0.9f, t))
                drawRect(
                    Brush.radialGradient(
                        0f to lerp(tint, Color.Black, 0.45f),
                        0.55f to lerp(tint, Color.Black, 0.82f),
                        1f to Color(0xFF060509),
                        center = center,
                        radius = size.maxDimension * 0.6f,
                    )
                )
            }
            .pointerInput(Unit) {
                val half = Offset(CardWidth.toPx() / 2, CardHeight.toPx() / 2)
                val reach = THROW * CardWidth.toPx()
                fun normalize(p: Offset): Offset {
                    val c = Offset(size.width / 2f, size.height / 2f)
                    return Offset(
                        ((p.x - c.x) / half.x).coerceIn(-1f, 1f),
                        ((p.y - c.y) / half.y).coerceIn(-1f, 1f),
                    )
                }
                awaitEachGesture {
                    val down = awaitFirstDown()
                    // A new touch lands a card that is still settling, so quick swipes flip on.
                    settling?.takeIf { it.isActive }?.let {
                        it.cancel()
                        land()
                    }
                    touch = normalize(down.position)
                    val tracker = VelocityTracker()
                    tracker.addPosition(down.uptimeMillis, down.position)
                    var swiping = false
                    var dx = 0f
                    while (true) {
                        val change =
                            awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                        touch = normalize(change.position)
                        tracker.addPosition(change.uptimeMillis, change.position)
                        val delta = change.position - down.position
                        // Small or mostly vertical drags only tilt; a clear sideways drag swipes.
                        if (
                            !swiping &&
                                abs(delta.x) > viewConfiguration.touchSlop * 2 &&
                                abs(delta.x) > abs(delta.y)
                        ) {
                            swiping = true
                        }
                        if (swiping) {
                            dx = delta.x
                            dir = if (dx < 0f) 1 else -1
                            // The card's x is THROW * sin(πt) card widths: it tracks the finger.
                            t = asin((abs(dx) / reach).coerceAtMost(0.98f)) / PI_F
                        }
                        change.consume()
                        if (!change.pressed) break
                    }
                    touch = Offset.Unspecified
                    if (!swiping || dir == 0) return@awaitEachGesture
                    // Finger speed away from the deck, converted to progress per second.
                    val outward = -dir * tracker.calculateVelocity().x
                    val fling = FlingSpeed.toPx()
                    committing =
                        outward > fling || (abs(dx) > SwipeThreshold.toPx() && outward > -fling)
                    val velocity =
                        (outward / (PI_F * reach * cos(PI_F * t).coerceAtLeast(0.35f))).coerceIn(
                            -6f,
                            6f,
                        )
                    settling =
                        scope.launch {
                            animate(
                                initialValue = t,
                                targetValue = if (committing) 1f else 0f,
                                initialVelocity = velocity,
                                animationSpec =
                                    if (committing) spring(dampingRatio = 1f, stiffness = 55f)
                                    else spring(dampingRatio = 0.55f, stiffness = 320f),
                            ) { value, _ ->
                                t = if (committing) value.coerceAtMost(1f) else value
                            }
                            land()
                        }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        // Face-down cards further back. They shuffle up a place while a card flips over.
        val shuffle = { if (dir == 0) 0f else t.coerceIn(0f, 1f) }
        for (depth in DECK_DEPTH downTo (if (dir == 0) 1 else 2)) {
            key("back", depth) {
                CardBack(
                    pose = { restingPose(depth - shuffle()) },
                    modifier = Modifier.zIndex(-depth.toFloat()),
                )
            }
        }
        // The top card and both neighbours stay composed so their art is loaded before they flip.
        for (index in listOf(top - 1, top, top + 1).map { it.mod(Cards.size) }) {
            key(index) {
                val incoming = dir != 0 && index == (top + dir).mod(Cards.size)
                if (index == top || incoming) {
                    DeckCard(
                        card = Cards[index],
                        pose =
                            if (index == top) {
                                { outgoingPose(t.coerceIn(-0.1f, 1f), dir) }
                            } else {
                                { incomingPose(t.coerceIn(0f, 1f), dir) }
                            },
                        tilt = tilt,
                        motion = motion,
                        modifier =
                            Modifier.zIndex(
                                when {
                                    index != top -> 2f
                                    tucked -> -10f
                                    else -> 3f
                                }
                            ),
                    )
                } else {
                    // Fetch the art without drawing it, so the card has it the moment it flips.
                    PokemonImage(
                        image = Cards[index].id,
                        modifier = Modifier.size(300.dp).graphicsLayer { alpha = 0f },
                    )
                }
            }
        }
    }
}

/**
 * One card in the deck: the holo face, or the back once [Pose.flip] turns it face down. The glare
 * light sits on the whole card, so the back catches it too while it flips.
 */
@Composable
private fun DeckCard(
    card: HoloCard,
    pose: () -> Pose,
    tilt: () -> Offset,
    motion: () -> Float,
    modifier: Modifier = Modifier,
) {
    val cardTilt = { tilt() * pose().tilt }
    // Where the light reflects, as a fraction of the card. It slides against the tilt and races
    // across the card while it is thrown or flipped.
    val reflection = { parallax: Float ->
        val tl = cardTilt()
        Offset(0.5f - parallax * tl.x + 0.9f * pose().sweep, 0.5f - parallax * tl.y)
    }
    val shift = {
        val tl = cardTilt()
        tl.x * 1.4f + tl.y * 0.8f + pose().sweep * 2.6f
    }
    PokemonTypesTheme(types = listOf(card.type.name)) {
        val surface = PokemonTypesTheme.colorScheme.surface
        Box(
            modifier
                .size(CardWidth, CardHeight)
                .graphicsLayer {
                    val p = pose()
                    val tl = cardTilt()
                    translationX = p.x * size.width
                    translationY = p.y * DeckStep.toPx()
                    rotationZ = p.rotation
                    rotationY = p.flip + tl.x * MAX_TILT_DEGREES
                    rotationX = -tl.y * MAX_TILT_DEGREES
                    scaleX = p.scale
                    scaleY = p.scale
                    cameraDistance = 14f * density
                    shadowElevation = (3f + 25f * p.lift).dp.toPx()
                    shape = CardShape
                    clip = true
                    val shadow = if (p.faceUp) card.seed else Color.Black
                    spotShadowColor = shadow
                    ambientShadowColor = shadow
                }
                // Glare: a white light reflecting off the whole card's glossy convex slab. It
                // flares while the card is thrown and flipped.
                .illuminate(BlendMode.Screen) {
                    lights =
                        listOf(
                            PointLight(
                                color = Color.White,
                                position = LightPosition.Local(reflection(0.8f).toCard()),
                                elevation = 160.dp,
                                falloffRadius = 700.dp,
                                intensity = (1.4f + 2.2f * motion()) * pose().lift,
                            )
                        )
                    surfaceMaterial =
                        SurfaceMaterial.specular(Color.White.copy(alpha = 0.55f), 40f)
                            .fresnel(reflectivity = 0.04f)
                    surfaceGeometrySpec =
                        SurfaceGeometrySpec.convex(CardShape, thickness = 2.dp, bevelWidth = 14.dp)
                }
        ) {
            Box(Modifier.matchParentSize().graphicsLayer { alpha = if (pose().faceUp) 1f else 0f }) {
                CardArt(card = card, surface = surface)
                HoloFoil(card.foil, reflection, shift, motion, Modifier.matchParentSize())
                CardText(card = card, surface = surface)
            }
            CardBackFace(
                dim = { pose().dim },
                modifier =
                    Modifier.matchParentSize().graphicsLayer {
                        alpha = if (pose().faceUp) 0f else 1f
                    },
            )
        }
    }
}

/** A face-down card resting in the deck: no lights, just the printed back. */
@Composable
private fun CardBack(pose: () -> Pose, modifier: Modifier = Modifier) {
    CardBackFace(
        dim = { pose().dim },
        modifier =
            modifier.size(CardWidth, CardHeight).graphicsLayer {
                val p = pose()
                translationY = p.y * DeckStep.toPx()
                scaleX = p.scale
                scaleY = p.scale
                shadowElevation = 3.dp.toPx()
                shape = CardShape
                clip = true
            },
    )
}

private val BackBlue =
    Brush.radialGradient(listOf(Color(0xFF4C86F0), Color(0xFF1D46B0), Color(0xFF0C1D57)))
/** 24 faint rays fanning out from the centre, as one sweep gradient with hard stops. */
private val BackRays =
    Brush.sweepGradient(
        *Array(96) { i ->
            val ray = i / 2 % 2 == 0
            (i + 1) / 2 / 48f to Color.White.copy(alpha = if (ray) 0.06f else 0f)
        }
    )
private val BackBorder = Brush.linearGradient(listOf(Color(0xFF2C55C2), Color(0xFF0E2266)))
private val BallRed = Color(0xFFE3350D)
private val BallInk = Color(0xFF15131C)
private val Gold = Color(0xFFE9C766)

/** The printed card back: a blue sunburst around a Poké Ball, symmetric so a flip can't mirror it. */
@Composable
private fun CardBackFace(dim: () -> Float, modifier: Modifier = Modifier) {
    Box(
        modifier.drawWithContent {
            drawContent()
            val d = dim()
            if (d > 0f) drawRect(Color.Black, alpha = d.coerceAtMost(1f))
        }
    ) {
        CardBackArt()
    }
}

/**
 * The back's art never changes, so it renders once into its own layer and every later frame
 * draws that texture instead of re-filling the gradients and the Poké Ball.
 */
@Composable
private fun CardBackArt() {
    Box(
        Modifier.fillMaxSize()
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            .background(BackBlue)
            .border(9.dp, BackBorder, CardShape)
            .drawWithContent {
                val c = center
                val r = size.maxDimension
                drawRect(BackRays)
                listOf(84.dp, 104.dp, 124.dp).forEach {
                    drawCircle(Color.White, it.toPx(), c, alpha = 0.1f, style = Stroke(1.5.dp.toPx()))
                }
                val inset = 17.dp.toPx()
                drawRoundRect(
                    Gold,
                    topLeft = Offset(inset, inset),
                    size = Size(size.width - 2 * inset, size.height - 2 * inset),
                    cornerRadius = CornerRadius(13.dp.toPx()),
                    alpha = 0.7f,
                    style = Stroke(1.5.dp.toPx()),
                )
                val ball = 58.dp.toPx()
                val box = Size(2 * ball, 2 * ball)
                drawCircle(BallInk, ball + 5.dp.toPx(), c)
                drawArc(BallRed, 180f, 180f, true, c - Offset(ball, ball), box)
                drawArc(Color(0xFFF2F1F5), 0f, 180f, true, c - Offset(ball, ball), box)
                drawRect(
                    BallInk,
                    topLeft = Offset(c.x - ball, c.y - 5.dp.toPx()),
                    size = Size(2 * ball, 10.dp.toPx()),
                )
                drawCircle(BallInk, 19.dp.toPx(), c)
                drawCircle(Color(0xFFF2F1F5), 12.dp.toPx(), c)
                drawCircle(BallInk, 12.dp.toPx(), c, alpha = 0.25f, style = Stroke(2.dp.toPx()))
                drawCircle(
                    Color.White,
                    10.dp.toPx(),
                    c + Offset(-ball * 0.45f, -ball * 0.5f),
                    alpha = 0.45f,
                )
            }
    )
}

private fun Offset.toCard() = DpOffset(CardWidth * x, CardHeight * y)

private val TextShadow = Shadow(Color.Black.copy(alpha = 0.6f), Offset(0f, 2f), 6f)

/**
 * Full-art illustration: the Pokémon fills the whole card, framed by a silver border. It is static,
 * so it renders once into a layer that later frames draw as a texture.
 */
@Composable
private fun CardArt(card: HoloCard, surface: Color) {
    Box(
        Modifier.fillMaxSize()
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            .background(
                Brush.verticalGradient(
                    listOf(
                        lerp(surface, Color.White, 0.3f),
                        lerp(surface, Color.Black, 0.2f),
                        lerp(surface, Color(0xFF0E0A14), 0.75f),
                    )
                )
            )
            .border(9.dp, Silver, CardShape)
    ) {
        Pokeball(
            tint = Color.White.copy(alpha = 0.16f),
            modifier = Modifier.size(380.dp).align(Alignment.Center).offset(x = 60.dp, y = -40.dp),
        )
        PokemonImage(
            image = card.id,
            description = card.name,
            modifier = Modifier.size(300.dp).align(Alignment.Center).offset(y = -6.dp),
        )
    }
}

/** Card text sits above the foil so it stays crisp, with shadows and a scrim for contrast. */
@Composable
private fun CardText(card: HoloCard, surface: Color) {
    val white = Color.White
    val type = MaterialTheme.typography
    val energy = lerp(surface, card.seed, 0.5f)
    Column(
        Modifier.fillMaxSize()
            // Static, so it renders once into a layer; the text shadows aren't re-blurred per frame.
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            .padding(9.dp)
            .background(
                Brush.verticalGradient(
                    0f to Color.Black.copy(alpha = 0.35f),
                    0.16f to Color.Transparent,
                    0.62f to Color.Transparent,
                    1f to Color.Black.copy(alpha = 0.55f),
                )
            )
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Text(
            card.stage,
            style = type.labelSmall.copy(shadow = TextShadow),
            color = white.copy(alpha = 0.85f),
            fontWeight = FontWeight.Medium,
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(card.name, style = type.headlineSmall.copy(shadow = TextShadow), color = white)
            Spacer(Modifier.weight(1f))
            Text("HP", style = type.labelSmall.copy(shadow = TextShadow), color = white)
            Text(
                "${card.hp}",
                style = type.headlineSmall.copy(fontSize = 26.sp, shadow = TextShadow),
                color = white,
            )
            Spacer(Modifier.width(4.dp))
            EnergyDot(card.type, energy)
        }
        Spacer(Modifier.weight(1f))
        Column(
            Modifier.fillMaxWidth()
                .background(Color.Black.copy(alpha = 0.32f), RoundedCornerShape(10.dp))
                .border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(10.dp))
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                EnergyDot(card.type, energy)
                Spacer(Modifier.width(3.dp))
                EnergyDot(card.type, energy)
                Spacer(Modifier.width(10.dp))
                Text(card.attack, style = type.titleMedium.copy(fontSize = 18.sp), color = white)
                Spacer(Modifier.weight(1f))
                Text("${card.damage}", style = type.headlineSmall.copy(fontSize = 24.sp), color = white)
            }
            Spacer(Modifier.height(4.dp))
            Text(card.text, style = type.bodySmall, color = white.copy(alpha = 0.9f))
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            Text(
                card.type.name,
                style = type.labelSmall.copy(shadow = TextShadow),
                color = white.copy(alpha = 0.85f),
                fontWeight = FontWeight.Medium,
            )
            Text(
                "${card.number} ★",
                style = type.labelSmall.copy(shadow = TextShadow),
                color = white.copy(alpha = 0.85f),
                fontWeight = FontWeight.Medium,
            )
        }
    }
}

@Composable
private fun EnergyDot(type: Type, color: Color) {
    Box(
        Modifier.size(20.dp).background(color, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painterResource(mapTypeToIcon(type)),
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(13.dp),
        )
    }
}

/**
 * Type-tinted rainbow foil over the whole card, border included. The foil is multiplied by a white
 * PointLight (diffuse) so it only shines where the light reflects, and is screened onto the card.
 * Tilting or turning slides the light, the bands and a bright sweep by different amounts.
 */
@Composable
private fun HoloFoil(
    colors: List<Color>,
    reflection: (Float) -> Offset,
    shift: () -> Float,
    motion: () -> Float,
    modifier: Modifier = Modifier,
) {
    val sparkles = remember {
        val random = Random(7)
        List(140) { Triple(random.nextFloat(), random.nextFloat(), 0.5f + random.nextFloat() * 1.4f) }
    }
    Box(
        modifier
            .graphicsLayer {
                compositingStrategy = CompositingStrategy.Offscreen
                blendMode = BlendMode.Screen
            }
            .illuminate(BlendMode.Modulate) {
                lights =
                    listOf(
                        PointLight(
                            color = Color.White,
                            position = LightPosition.Local(reflection(0.6f).toCard()),
                            elevation = 90.dp,
                            falloffRadius = 620.dp,
                            intensity = 2.6f + 1.4f * motion(),
                        )
                    )
                surfaceMaterial = SurfaceMaterial.diffuse(Color.White)
            }
            .drawBehind {
                val shiftPx = shift()
                val band = 170.dp.toPx()
                val start = Offset(shiftPx * band, 0f)
                drawRect(
                    Brush.linearGradient(
                        colors,
                        start = start,
                        end = start + Offset(band, band * 0.75f),
                        tileMode = TileMode.Repeated,
                    ),
                    alpha = 0.95f,
                )
                // A bright diagonal sweep that travels further than the bands.
                val sweep = Offset(size.width * (0.5f + 0.9f * shiftPx), size.height * 0.5f)
                drawRect(
                    Brush.linearGradient(
                        0f to Color.Transparent,
                        0.5f to Color.White.copy(alpha = 0.55f),
                        1f to Color.Transparent,
                        start = sweep - Offset(90.dp.toPx(), -60.dp.toPx()),
                        end = sweep + Offset(90.dp.toPx(), -60.dp.toPx()),
                    )
                )
            }
    ) {
        // Etched texture: fine diagonal lines plus glitter. It never moves, so it renders once into
        // its own layer and the foil draws that texture each frame instead of 140 circles.
        Box(
            Modifier.matchParentSize()
                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                .drawBehind {
                    val stripe = 7.dp.toPx()
                    drawRect(
                        Brush.linearGradient(
                            0f to Color.Transparent,
                            0.5f to Color.White.copy(alpha = 0.22f),
                            1f to Color.Transparent,
                            start = Offset.Zero,
                            end = Offset(stripe, -stripe),
                            tileMode = TileMode.Repeated,
                        )
                    )
                    sparkles.forEach { (x, y, r) ->
                        drawCircle(Color.White, r.dp.toPx(), Offset(x * size.width, y * size.height))
                    }
                }
        )
    }
}
