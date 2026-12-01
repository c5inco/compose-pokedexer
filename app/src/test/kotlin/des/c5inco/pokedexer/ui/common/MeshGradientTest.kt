package des.c5inco.pokedexer.ui.common

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import des.c5inco.pokedexer.shared.model.Type
import des.c5inco.pokedexer.ui.pokedex.POKEDEX_CARD_MESH_RESOLUTION
import des.c5inco.pokedexer.ui.pokedex.POKEMON_DETAILS_MESH_RESOLUTION
import des.c5inco.pokedexer.ui.pokedex.PokedexCardMeshCache
import des.c5inco.pokedexer.ui.pokedex.PokemonDetailsMeshCache
import des.c5inco.pokedexer.ui.pokedex.buildPokedexCardMeshData
import des.c5inco.pokedexer.ui.pokedex.buildPokemonDetailsMeshData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

private const val EXPECTED_CARD_RESOLUTION = 4
private const val EXPECTED_DETAILS_RESOLUTION = 16
private const val EXPECTED_VERTEX_COUNT = 25
private const val EXPECTED_INDEX_COUNT = 96
private const val EXPECTED_CARD_GRID_WIDTH = 17
private const val EXPECTED_CARD_GRID_HEIGHT = 9
private const val EXPECTED_CARD_VERTICES = EXPECTED_CARD_GRID_WIDTH * EXPECTED_CARD_GRID_HEIGHT
private const val EXPECTED_DETAILS_GRID_WIDTH = 49
private const val EXPECTED_DETAILS_GRID_HEIGHT = 33
private const val EXPECTED_DETAILS_VERTICES =
    EXPECTED_DETAILS_GRID_WIDTH * EXPECTED_DETAILS_GRID_HEIGHT
private const val CURVE_LOW_Y = 0.2f
private const val CURVE_HIGH_Y = 0.8f
private const val CURVE_MID_X = 0.5f
private const val CURVE_STEP_TOLERANCE = 0.05f
private const val GRASS_ANALOGOUS_ARGB = 0xFF3EBA93
private const val GRASS_SURFACE_ARGB = 0xFF5AC178
private const val GRASS_PRIMARY_ARGB = 0xFFCDEED7
private const val FIRE_ANALOGOUS_ARGB = 0xFFFB5846
private const val FIRE_SURFACE_ARGB = 0xFFFBAE46
private const val FIRE_PRIMARY_ARGB = 0xFFFEE7C8

class MeshGradientTest {
    @Test
    fun optionsDefaultsPreserveExistingMeshBehavior() {
        val options = MeshGradientOptions()

        assertEquals(BlendMode.DstIn, options.blendMode)
        assertFalse(options.showPoints)
        assertEquals(listOf(0, 1, 2), options.modifyIndices(listOf(0, 1, 2)))
    }

    @Test
    fun triangleIndicesPreserveExistingVertexOrder() {
        assertEquals(
            "0,3,4,0,1,4,1,4,5,1,2,5".toIntList(),
            buildTriangleIndices(columns = 3, rows = 2),
        )
    }

    @Test
    fun triangleIndicesPreserveRowMajorBlockOrder() {
        assertEquals(
            "0,3,4,0,1,4,1,4,5,1,2,5,3,6,7,3,4,7,4,7,8,4,5,8".toIntList(),
            buildTriangleIndices(columns = 3, rows = 3),
        )
    }

    @Test
    fun pointDataComputesExpectedVerticesAndSamplesCurvedSpans() {
        val squareGrid =
            listOf(
                listOf(Offset(0f, 0f) to Color.Red, Offset(1f, 0f) to Color.Green),
                listOf(Offset(0f, 1f) to Color.Blue, Offset(1f, 1f) to Color.White),
            )
        val square =
            PointData(
                points = squareGrid,
                stepsX = EXPECTED_CARD_RESOLUTION,
                stepsY = EXPECTED_CARD_RESOLUTION,
            )

        assertEquals(EXPECTED_VERTEX_COUNT, square.offsets.size)
        assertEquals(EXPECTED_VERTEX_COUNT, square.colors.size)
        assertEquals(EXPECTED_INDEX_COUNT, square.indices.size)
        assertEquals(Offset(0f, 0f), square.offsets.first())
        assertEquals(Offset(1f, 1f), square.offsets.last())
        assertEquals(Color.Red, square.colors.first())
        assertEquals(Color.White, square.colors.last())

        val curvedGrid =
            listOf(
                listOf(
                    Offset(0f, CURVE_LOW_Y) to Color.Red,
                    Offset(CURVE_MID_X, CURVE_HIGH_Y) to Color.Green,
                    Offset(1f, CURVE_LOW_Y) to Color.Blue,
                ),
                listOf(
                    Offset(0f, 1f) to Color.Black,
                    Offset(CURVE_MID_X, 1f) to Color.Gray,
                    Offset(1f, 1f) to Color.White,
                ),
            )
        val curved =
            PointData(
                points = curvedGrid,
                stepsX = EXPECTED_CARD_RESOLUTION,
                stepsY = EXPECTED_CARD_RESOLUTION,
            )
        val firstEdge = (0..EXPECTED_CARD_RESOLUTION).map { curved.offsets[it] }
        for (i in 1 until firstEdge.size) {
            assertTrue(firstEdge[i].x > firstEdge[i - 1].x)
            assertTrue(firstEdge[i].y > firstEdge[i - 1].y)
        }
        assertEquals(CURVE_LOW_Y, firstEdge.first().y, CURVE_STEP_TOLERANCE)
        assertEquals(CURVE_HIGH_Y, firstEdge.last().y, CURVE_STEP_TOLERANCE)
    }

    @Test
    fun pokedexCardMeshCacheReusesPointDataPerSurfaceColorAndType() {
        val grassAnalogous = Color(GRASS_ANALOGOUS_ARGB)
        val grassSurface = Color(GRASS_SURFACE_ARGB)
        val fireAnalogous = Color(FIRE_ANALOGOUS_ARGB)
        val fireSurface = Color(FIRE_SURFACE_ARGB)
        val cache =
            PokedexCardMeshCache { surfaceColor, _ ->
                if (surfaceColor == grassSurface) grassAnalogous else fireAnalogous
            }

        val first = cache.meshFor(grassSurface, Type.Grass)
        val second = cache.meshFor(grassSurface, Type.Grass)
        val other = cache.meshFor(fireSurface, Type.Fire)
        val uncached = buildPokedexCardMeshData(grassAnalogous, grassSurface)

        assertEquals(EXPECTED_CARD_RESOLUTION, POKEDEX_CARD_MESH_RESOLUTION)
        assertSame(first, second)
        assertNotSame(first, other)
        assertNotSame(first, uncached)
        assertEquals(EXPECTED_CARD_VERTICES, first.offsets.size)
        assertEquals(Offset(0f, 0f), first.offsets.first())
        assertEquals(Offset(1f, 1f), first.offsets.last())
    }

    @Test
    fun pokemonDetailsMeshCacheUses16x16ResolutionAndReusesPointDataPerThemeColors() {
        val grassAnalogous = Color(GRASS_ANALOGOUS_ARGB)
        val grassSurface = Color(GRASS_SURFACE_ARGB)
        val grassPrimary = Color(GRASS_PRIMARY_ARGB)
        val fireAnalogous = Color(FIRE_ANALOGOUS_ARGB)
        val fireSurface = Color(FIRE_SURFACE_ARGB)
        val firePrimary = Color(FIRE_PRIMARY_ARGB)
        val cache =
            PokemonDetailsMeshCache { surfaceColor, _ ->
                if (surfaceColor == grassSurface) grassAnalogous else fireAnalogous
            }

        val first = cache.meshFor(grassSurface, grassPrimary, Type.Grass)
        val second = cache.meshFor(grassSurface, grassPrimary, Type.Grass)
        val other = cache.meshFor(fireSurface, firePrimary, Type.Fire)
        val uncached = buildPokemonDetailsMeshData(grassAnalogous, grassSurface, grassPrimary)

        assertEquals(EXPECTED_DETAILS_RESOLUTION, POKEMON_DETAILS_MESH_RESOLUTION)
        assertSame(first, second)
        assertNotSame(first, other)
        assertNotSame(first, uncached)
        assertEquals(EXPECTED_DETAILS_VERTICES, first.offsets.size)
        assertEquals(Offset(0f, 0f), first.offsets.first())
        assertEquals(Offset(1f, 1f), first.offsets.last())
    }

    private fun String.toIntList(): List<Int> = split(',').map(String::toInt)
}
