package des.c5inco.pokedexer.ui.common

import org.junit.Assert.assertEquals
import org.junit.Test

private const val SAMPLE_MOVE_POWER = 90
private const val SAMPLE_MOVE_ACCURACY = 100

class MoveFormattingTest {
    @Test
    fun formatMoveNameCapitalizesHyphenSeparatedWords() {
        assertEquals("Pound", formatMoveName("pound"))
        assertEquals("Razor Leaf", formatMoveName("razor-leaf"))
        assertEquals("Double Iron Bash", formatMoveName("double-iron-bash"))
        assertEquals("Tackle", formatMoveName("Tackle"))
        assertEquals("A  B", formatMoveName("a--b"))
        assertEquals("", formatMoveName(""))
    }

    @Test
    fun formatMoveStatFormatsNullableNumbers() {
        assertEquals("—", formatMoveStat(null))
        assertEquals("90", formatMoveStat(SAMPLE_MOVE_POWER))
        assertEquals("100", formatMoveStat(SAMPLE_MOVE_ACCURACY))
    }
}
