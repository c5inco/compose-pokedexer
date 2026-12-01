package des.c5inco.pokedexer.ui.pokedex

import androidx.compose.runtime.Stable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import des.c5inco.pokedexer.shared.model.Type
import des.c5inco.pokedexer.shared.model.mapTypeToCuratedAnalogousHue
import des.c5inco.pokedexer.ui.common.PointData
import des.c5inco.pokedexer.ui.common.calculateAnalogousColors

private const val ANALOGOUS_HUE_OFFSET_DEGREES = 24f
internal const val POKEMON_DETAILS_MESH_RESOLUTION = 16
private const val GRADIENT_FIRST_THIRD = 0.33f
private const val GRADIENT_SECOND_THIRD = 0.66f
private const val GRADIENT_LOWER_ROW_Y = 0.6f
private const val GRADIENT_INNER_LEFT_X = 0.25f
private const val GRADIENT_INNER_LEFT_Y = 0.4f
private const val GRADIENT_INNER_RIGHT_X = 0.8f
private const val GRADIENT_MIDDLE_Y = 0.5f
private const val GRADIENT_FINAL_SECOND_THIRD = 0.67f

private data class PokemonDetailsMeshKey(
    val surfaceColor: Color,
    val primaryColor: Color,
    val type: Type?,
)

@Stable
internal class PokemonDetailsMeshCache(
    private val resolveAnalogousColor: (Color, Type?) -> Color = ::resolveAnalogousDetailsColor
) {
    private val meshes = HashMap<PokemonDetailsMeshKey, PointData>()

    fun meshFor(surfaceColor: Color, primaryColor: Color, type: Type?): PointData =
        meshes.getOrPut(PokemonDetailsMeshKey(surfaceColor, primaryColor, type)) {
            buildPokemonDetailsMeshData(
                analogousSurfaceColor = resolveAnalogousColor(surfaceColor, type),
                surfaceColor = surfaceColor,
                primaryColor = primaryColor,
            )
        }
}

private fun resolveAnalogousDetailsColor(surfaceColor: Color, type: Type?): Color {
    val hueIndex = mapTypeToCuratedAnalogousHue(type)
    return calculateAnalogousColors(surfaceColor, ANALOGOUS_HUE_OFFSET_DEGREES)[hueIndex]
}

internal fun buildPokemonDetailsMeshData(
    analogousSurfaceColor: Color,
    surfaceColor: Color,
    primaryColor: Color,
): PointData =
    PointData(
        points =
            listOf(
                listOf(
                    Offset(0f, 0f) to analogousSurfaceColor,
                    Offset(GRADIENT_FIRST_THIRD, 0f) to analogousSurfaceColor,
                    Offset(GRADIENT_SECOND_THIRD, 0f) to analogousSurfaceColor,
                    Offset(1f, 0f) to analogousSurfaceColor,
                ),
                listOf(
                    Offset(0f, GRADIENT_LOWER_ROW_Y) to surfaceColor,
                    Offset(GRADIENT_INNER_LEFT_X, GRADIENT_INNER_LEFT_Y) to surfaceColor,
                    Offset(GRADIENT_INNER_RIGHT_X, GRADIENT_LOWER_ROW_Y) to surfaceColor,
                    Offset(1f, GRADIENT_MIDDLE_Y) to surfaceColor,
                ),
                listOf(
                    Offset(0f, 1f) to primaryColor,
                    Offset(GRADIENT_FIRST_THIRD, 1f) to primaryColor,
                    Offset(GRADIENT_FINAL_SECOND_THIRD, 1f) to primaryColor,
                    Offset(1f, 1f) to primaryColor,
                ),
            ),
        stepsX = POKEMON_DETAILS_MESH_RESOLUTION,
        stepsY = POKEMON_DETAILS_MESH_RESOLUTION,
    )
