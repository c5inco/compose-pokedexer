package des.c5inco.pokedexer.ui.common

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import des.c5inco.pokedexer.ui.pokedex.POKEDEX_CARD_MESH_RESOLUTION
import des.c5inco.pokedexer.ui.pokedex.clearPokedexCardMeshCacheForTest
import des.c5inco.pokedexer.ui.pokedex.resolvePokedexCardMeshColors
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

private const val EXPECTED_CARD_RESOLUTION = 4
private const val DETAIL_MESH_RESOLUTION = 32
private const val EXPECTED_VERTEX_COUNT = 25
private const val EXPECTED_INDEX_COUNT = 96
private const val EXPECTED_CARD_ROWS = 3
private const val EXPECTED_CARD_COLS = 5
private const val EXPECTED_CARD_GRID_WIDTH = 17
private const val EXPECTED_CARD_GRID_HEIGHT = 9
private const val EXPECTED_CARD_VERTICES = EXPECTED_CARD_GRID_WIDTH * EXPECTED_CARD_GRID_HEIGHT
private const val CURVE_LOW_Y = 0.2f
private const val CURVE_HIGH_Y = 0.8f
private const val CURVE_MID_X = 0.5f
private const val CURVE_STEP_TOLERANCE = 0.05f
private const val GRASS_ANALOGOUS_ARGB = 0xFF3EBA93
private const val GRASS_SURFACE_ARGB = 0xFF5AC178
private const val FIRE_ANALOGOUS_ARGB = 0xFFFB5846
private const val FIRE_SURFACE_ARGB = 0xFFFBAE46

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
    fun resolveMeshPointDataCachesSmallMeshesAndSnapshotsCallerLists() {
        clearMeshGradientCacheForTest()
        val mutableRow0 =
            mutableListOf(Offset(0f, 0f) to Color.Red, Offset(1f, 0f) to Color.Green)
        val mutableRow1 =
            mutableListOf(Offset(0f, 1f) to Color.Blue, Offset(1f, 1f) to Color.White)
        val mutableGrid = mutableListOf(mutableRow0, mutableRow1)

        val first =
            resolveMeshPointData(
                points = mutableGrid,
                resolutionX = EXPECTED_CARD_RESOLUTION,
                resolutionY = EXPECTED_CARD_RESOLUTION,
            )
        // Mutating caller list after insertion must not break cached lookup for the original grid.
        mutableRow0[0] = Offset(CURVE_MID_X, CURVE_LOW_Y) to Color.Black

        val originalGrid =
            listOf(
                listOf(Offset(0f, 0f) to Color.Red, Offset(1f, 0f) to Color.Green),
                listOf(Offset(0f, 1f) to Color.Blue, Offset(1f, 1f) to Color.White),
            )
        val second =
            resolveMeshPointData(
                points = originalGrid,
                resolutionX = EXPECTED_CARD_RESOLUTION,
                resolutionY = EXPECTED_CARD_RESOLUTION,
            )
        val differentRes =
            resolveMeshPointData(points = originalGrid, resolutionX = 2, resolutionY = 2)

        assertSame(first, second)
        assertNotSame(first, differentRes)
        assertEquals(EXPECTED_VERTEX_COUNT, first.offsets.size)
        assertEquals(EXPECTED_VERTEX_COUNT, first.colors.size)
        assertEquals(EXPECTED_INDEX_COUNT, first.indices.size)
        assertEquals(Offset(0f, 0f), first.offsets.first())
        assertEquals(Offset(1f, 1f), first.offsets.last())
        assertEquals(Color.Red, first.colors.first())
        assertEquals(Color.White, first.colors.last())
    }

    @Test
    fun resolveMeshPointDataSamplesCurvedSpansAndNonSquareCardGrids() {
        clearMeshGradientCacheForTest()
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
            resolveMeshPointData(
                curvedGrid,
                resolutionX = EXPECTED_CARD_RESOLUTION,
                resolutionY = EXPECTED_CARD_RESOLUTION,
            )
        // Along the curved top edge from (0, 0.2) to (0.5, 0.8), x and y must advance monotonically
        // and stay strictly within the curve bounding box.
        val firstEdge = (0..EXPECTED_CARD_RESOLUTION).map { curved.offsets[it] }
        for (i in 1 until firstEdge.size) {
            assertTrue(firstEdge[i].x > firstEdge[i - 1].x)
            assertTrue(firstEdge[i].y > firstEdge[i - 1].y)
        }
        assertEquals(CURVE_LOW_Y, firstEdge.first().y, CURVE_STEP_TOLERANCE)
        assertEquals(CURVE_HIGH_Y, firstEdge.last().y, CURVE_STEP_TOLERANCE)

        val cardColors =
            resolvePokedexCardMeshColors(
                analogousSurfaceColor = Color(GRASS_ANALOGOUS_ARGB),
                pokemonTypeSurfaceColor = Color(GRASS_SURFACE_ARGB),
            )
        val cardMesh =
            resolveMeshPointData(
                points = cardColors,
                resolutionX = POKEDEX_CARD_MESH_RESOLUTION,
                resolutionY = POKEDEX_CARD_MESH_RESOLUTION,
            )
        assertEquals(EXPECTED_CARD_VERTICES, cardMesh.offsets.size)
        assertEquals(Offset(0f, 0f), cardMesh.offsets.first())
        assertEquals(Offset(1f, 1f), cardMesh.offsets.last())
    }

    @Test
    fun resolveMeshPointDataSkipsGlobalCacheForLargeHighResolutionMeshes() {
        clearMeshGradientCacheForTest()
        val grid =
            listOf(
                listOf(Offset(0f, 0f) to Color.Red, Offset(1f, 0f) to Color.Green),
                listOf(Offset(0f, 1f) to Color.Blue, Offset(1f, 1f) to Color.White),
            )

        val first =
            resolveMeshPointData(
                points = grid,
                resolutionX = DETAIL_MESH_RESOLUTION,
                resolutionY = DETAIL_MESH_RESOLUTION,
            )
        val second =
            resolveMeshPointData(
                points = grid,
                resolutionX = DETAIL_MESH_RESOLUTION,
                resolutionY = DETAIL_MESH_RESOLUTION,
            )

        assertNotSame(first, second)
    }

    @Test
    fun pokedexCardCachesMeshColorGridByColors() {
        clearPokedexCardMeshCacheForTest()

        val first =
            resolvePokedexCardMeshColors(
                analogousSurfaceColor = Color(GRASS_ANALOGOUS_ARGB),
                pokemonTypeSurfaceColor = Color(GRASS_SURFACE_ARGB),
            )
        val second =
            resolvePokedexCardMeshColors(
                analogousSurfaceColor = Color(GRASS_ANALOGOUS_ARGB),
                pokemonTypeSurfaceColor = Color(GRASS_SURFACE_ARGB),
            )
        val other =
            resolvePokedexCardMeshColors(
                analogousSurfaceColor = Color(FIRE_ANALOGOUS_ARGB),
                pokemonTypeSurfaceColor = Color(FIRE_SURFACE_ARGB),
            )

        assertSame(first, second)
        assertNotSame(first, other)
        assertEquals(EXPECTED_CARD_ROWS, first.size)
        assertTrue(first.all { it.size == EXPECTED_CARD_COLS })
    }

    private fun String.toIntList(): List<Int> = split(',').map(String::toInt)
}
