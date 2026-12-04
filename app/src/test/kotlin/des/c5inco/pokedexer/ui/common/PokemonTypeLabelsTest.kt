package des.c5inco.pokedexer.ui.common

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.unit.dp
import des.c5inco.pokedexer.R
import des.c5inco.pokedexer.shared.model.MoveCategory
import des.c5inco.pokedexer.shared.model.Type
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test

private const val CUSTOM_CORNER_RADIUS_DP = 12

class PokemonTypeLabelsTest {
    @Test
    fun mapTypeToIconReturnsExpectedIconForEveryType() {
        val expectedIcons =
            mapOf(
                Type.Normal to R.drawable.ic_type_normal,
                Type.Fire to R.drawable.ic_type_fire,
                Type.Water to R.drawable.ic_type_water,
                Type.Electric to R.drawable.ic_type_electric,
                Type.Grass to R.drawable.ic_type_grass,
                Type.Ice to R.drawable.ic_type_ice,
                Type.Fighting to R.drawable.ic_type_fighting,
                Type.Poison to R.drawable.ic_type_poison,
                Type.Ground to R.drawable.ic_type_ground,
                Type.Flying to R.drawable.ic_type_flying,
                Type.Psychic to R.drawable.ic_type_psychic,
                Type.Bug to R.drawable.ic_type_bug,
                Type.Rock to R.drawable.ic_type_rock,
                Type.Ghost to R.drawable.ic_type_ghost,
                Type.Dragon to R.drawable.ic_type_dragon,
                Type.Dark to R.drawable.ic_type_dark,
                Type.Steel to R.drawable.ic_type_steel,
                Type.Fairy to R.drawable.ic_type_fairy,
            )

        assertEquals(Type.entries.toSet(), expectedIcons.keys)
        expectedIcons.forEach { (type, icon) -> assertEquals(type.name, icon, mapTypeToIcon(type)) }
    }

    @Test
    fun typeLabelMetricsDeriveRoundedShapeAndUpdateOnCopy() {
        assertEquals(
            RoundedCornerShape(TypeLabelMetrics.SMALL.cornerRadius),
            TypeLabelMetrics.SMALL.shape,
        )
        assertEquals(
            RoundedCornerShape(TypeLabelMetrics.MEDIUM.cornerRadius),
            TypeLabelMetrics.MEDIUM.shape,
        )

        val copied = TypeLabelMetrics.MEDIUM.copy(cornerRadius = CUSTOM_CORNER_RADIUS_DP.dp)
        assertEquals(RoundedCornerShape(CUSTOM_CORNER_RADIUS_DP.dp), copied.shape)
    }

    @Test
    fun moveCategoryPaintersMapsCategoryStringsConsistently() {
        val physicalPainter = StubPainter()
        val specialPainter = StubPainter()
        val statusPainter = StubPainter()
        val painters =
            MoveCategoryPainters(
                physical = physicalPainter,
                special = specialPainter,
                status = statusPainter,
                physicalTint = Color.Red,
                specialTint = Color.Blue,
                statusTint = Color.Gray,
            )

        assertEquals(MoveCategory.Physical, resolveMoveCategory("Physical"))
        assertEquals(MoveCategory.Special, resolveMoveCategory("Special"))
        assertEquals(MoveCategory.Status, resolveMoveCategory("Status"))
        assertEquals(MoveCategory.Status, resolveMoveCategory("Unknown"))

        assertSame(physicalPainter, painters.forCategory("Physical"))
        assertSame(specialPainter, painters.forCategory("Special"))
        assertSame(statusPainter, painters.forCategory("Status"))
        assertSame(statusPainter, painters.forCategory("Other"))

        assertEquals(Color.Red, painters.tintForCategory("Physical"))
        assertEquals(Color.Blue, painters.tintForCategory("Special"))
        assertEquals(Color.Gray, painters.tintForCategory("Status"))
        assertEquals(Color.Gray, painters.tintForCategory("Other"))
    }

    private class StubPainter : Painter() {
        override val intrinsicSize: Size = Size.Unspecified

        override fun DrawScope.onDraw() = Unit
    }
}
