package des.c5inco.pokedexer.lighting

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.lighting.DirectionalLight
import androidx.compose.ui.lighting.LightPosition
import androidx.compose.ui.lighting.PointLight
import androidx.compose.ui.lighting.SpotLight
import androidx.compose.ui.lighting.SurfaceGeometrySpec
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import des.c5inco.pokedexer.data.pokemon.SamplePokemonData
import des.c5inco.pokedexer.ui.common.PokemonImage
import des.c5inco.pokedexer.ui.theme.PokemonTypesTheme
import kotlin.math.cos
import kotlin.math.sin

private const val ROUND_SECONDS = 6f
private const val REVEAL_AT = 3.4f
private const val RAY_COUNT = 18
private val Sapphire = Color(0xFF123C9C)
private val RayBlue = Color(0xFF3C8CFF)
private val Banner = Color(0xFFFFD43B)

private fun smooth(x: Float): Float = x.coerceIn(0f, 1f).let { it * it * (3 - 2 * it) }

/**
 * "Who's that Pokémon?" as a stage show. Two hard-edged SpotLights hunt across a sunburst
 * backdrop while the Pokémon is a silhouette; at the reveal they converge, open up and a
 * type-coloured PointLight floods the stage as the silhouette fills with colour.
 */
@Composable
fun WhosThatPokemonDemo(time: () -> Float) {
    val cast = remember {
        listOf("Pikachu", "Charizard", "Blastoise", "Venusaur").map { name ->
            SamplePokemonData.first { it.name == name }
        }
    }
    val round by remember { derivedStateOf { (time() / ROUND_SECONDS).toInt() % cast.size } }
    val pokemon = cast[round]
    val reveal = {
        val s = time() % ROUND_SECONDS
        smooth((s - REVEAL_AT) / 0.6f) * (1f - smooth((s - (ROUND_SECONDS - 0.35f)) / 0.35f))
    }

    PokemonTypesTheme(types = pokemon.typeOfPokemon) {
        val typeLight = lerp(PokemonTypesTheme.colorScheme.surface, Color.White, 0.35f)
        BoxWithConstraints(Modifier.fillMaxSize().background(Color.Black)) {
            val w = maxWidth
            val h = maxHeight
            val stage = DpOffset(w * 0.5f, h * 0.47f)
            val lights = {
                val t = time()
                val r = reveal()
                fun hunt(ax: Float, ay: Float) =
                    DpOffset(
                        lerp(w * ax, stage.x, r),
                        lerp(h * ay, stage.y, r),
                    )
                val aimA = hunt(0.5f + 0.34f * sin(1.7f * t), 0.47f + 0.16f * sin(2.3f * t))
                val aimB = hunt(0.5f - 0.32f * sin(1.3f * t + 1f), 0.47f + 0.14f * cos(1.9f * t))
                fun spot(lamp: DpOffset, aim: DpOffset, color: Color) =
                    SpotLight(
                        color = color,
                        position = LightPosition.Local(lamp),
                        targetOffset = DpOffset(aim.x - lamp.x, aim.y - lamp.y),
                        elevation = 320.dp,
                        falloffRadius = 2400.dp,
                        coneAngleDegrees = 9f + 9f * r,
                        intensity = 1.6f,
                    )
                listOf(
                    spot(DpOffset(w * 0.08f, h * 0.04f), aimA, lerp(Color.White, typeLight, r)),
                    spot(DpOffset(w * 0.92f, h * 0.04f), aimB, lerp(Color(0xFFDDE8FF), typeLight, r)),
                    PointLight(
                        color = typeLight,
                        position = LightPosition.Local(stage),
                        elevation = 140.dp,
                        falloffRadius = 520.dp,
                        intensity = 2.4f * r,
                    ),
                    DirectionalLight.fromAngles(
                        color = Color.White,
                        planeAngleDegrees = 270f,
                        elevationDegrees = 90f,
                        intensity = 0.07f + 0.3f * r,
                    ),
                )
            }
            // Sunburst backdrop, visible only where the lights reach it.
            Box(
                Modifier.fillMaxSize()
                    .litSurface(SurfaceGeometrySpec.flat(RectangleShape, 0.dp), lights)
                    .drawBehind {
                        drawRect(Sapphire)
                        val c = Offset(size.width * 0.5f, size.height * 0.47f)
                        val reach = size.maxDimension
                        val spin = time() * 0.08f
                        repeat(RAY_COUNT) { i ->
                            val a0 = spin + i * TAU / RAY_COUNT
                            val a1 = a0 + TAU / (2 * RAY_COUNT)
                            val path =
                                Path().apply {
                                    moveTo(c.x, c.y)
                                    lineTo(c.x + reach * cos(a0), c.y + reach * sin(a0))
                                    lineTo(c.x + reach * cos(a1), c.y + reach * sin(a1))
                                    close()
                                }
                            drawPath(path, RayBlue)
                        }
                    }
            )
            Box(
                Modifier.size(300.dp).offset(stage.x - 150.dp, stage.y - 150.dp),
                contentAlignment = Alignment.Center,
            ) {
                PokemonImage(
                    image = pokemon.image,
                    description = null,
                    tint = Color(0xFF0A0F2A),
                    modifier = Modifier.fillMaxSize(),
                )
                PokemonImage(
                    image = pokemon.image,
                    description = pokemon.name,
                    modifier = Modifier.fillMaxSize().graphicsLayer { alpha = reveal() },
                )
            }
            // The app's own type scale (Circular Std Black) for the show's banners.
            val bannerStyle =
                MaterialTheme.typography.displaySmall.copy(
                    color = Banner,
                    lineHeight = 38.sp,
                    shadow = Shadow(Color(0xFF0B2A80), Offset(0f, 8f), 6f),
                )
            // The question and the answer share one spot at the bottom and hand off in turn: the
            // question lifts away in the first half of the reveal, then the answer settles in.
            Box(
                Modifier.align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 96.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    "Who's that Pokémon?",
                    style = bannerStyle,
                    maxLines = 1,
                    modifier =
                        Modifier.graphicsLayer {
                            val out = smooth(reveal() / 0.5f)
                            alpha = 1f - out
                            translationY = -20.dp.toPx() * out
                            scaleX = 1f + 0.08f * out
                            scaleY = 1f + 0.08f * out
                        },
                )
                Text(
                    "It's ${pokemon.name}!",
                    style = bannerStyle,
                    maxLines = 1,
                    modifier =
                        Modifier.graphicsLayer {
                            val r = smooth((reveal() - 0.5f) / 0.5f)
                            alpha = r
                            translationY = 20.dp.toPx() * (1f - r)
                            scaleX = 0.85f + 0.15f * r
                            scaleY = 0.85f + 0.15f * r
                        },
                )
            }
        }
    }
}

private fun lerp(a: androidx.compose.ui.unit.Dp, b: androidx.compose.ui.unit.Dp, f: Float) =
    a + (b - a) * f
