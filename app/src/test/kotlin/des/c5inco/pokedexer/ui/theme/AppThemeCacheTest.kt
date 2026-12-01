package des.c5inco.pokedexer.ui.theme

import androidx.compose.ui.graphics.Color
import com.materialkolor.PaletteStyle
import des.c5inco.pokedexer.shared.model.MoveCategory
import des.c5inco.pokedexer.shared.model.Type
import des.c5inco.pokedexer.shared.theme.getSeedColorForType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Test

private const val GRASS_SEED_ARGB = 0xFF5AC178
private const val FIRE_SEED_ARGB = 0xFFFBAE46

class AppThemeCacheTest {
    @Test
    fun resolveDynamicColorSchemeCachesBySeedPaletteAndThemeMode() {
        clearPokemonThemeCachesForTest()
        val grassSeed = Color(GRASS_SEED_ARGB)
        val fireSeed = Color(FIRE_SEED_ARGB)

        val first = resolveDynamicColorScheme(grassSeed, PaletteStyle.TonalSpot, isDark = false)
        val second = resolveDynamicColorScheme(grassSeed, PaletteStyle.TonalSpot, isDark = false)
        val dark = resolveDynamicColorScheme(grassSeed, PaletteStyle.TonalSpot, isDark = true)
        val rainbow = resolveDynamicColorScheme(grassSeed, PaletteStyle.Rainbow, isDark = false)
        val fire = resolveDynamicColorScheme(fireSeed, PaletteStyle.TonalSpot, isDark = false)

        assertSame(first, second)
        assertNotSame(first, dark)
        assertNotSame(first, rainbow)
        assertNotSame(first, fire)
    }

    @Test
    fun resolvePokemonTypeColorSchemeCachesAndPreservesLightAndDarkMapping() {
        clearPokemonThemeCachesForTest()
        val grassSeed = Color(GRASS_SEED_ARGB)
        val lightScheme =
            resolveDynamicColorScheme(grassSeed, PaletteStyle.TonalSpot, isDark = false)
        val darkScheme = resolveDynamicColorScheme(grassSeed, PaletteStyle.TonalSpot, isDark = true)

        val lightFirst =
            resolvePokemonTypeColorScheme(
                seedColor = grassSeed,
                colorScheme = lightScheme,
                useDarkTheme = false,
                type = Type.Grass,
            )
        val lightSecond =
            resolvePokemonTypeColorScheme(
                seedColor = grassSeed,
                colorScheme = lightScheme,
                useDarkTheme = false,
                type = Type.Grass,
            )
        val darkMapped =
            resolvePokemonTypeColorScheme(
                seedColor = grassSeed,
                colorScheme = darkScheme,
                useDarkTheme = true,
                type = Type.Grass,
            )

        assertSame(lightFirst, lightSecond)
        assertEquals(grassSeed, lightFirst.surface)
        assertEquals(Type.Grass, lightFirst.type)
        assertEquals(darkScheme.primaryContainer, darkMapped.surface)
        assertEquals(darkScheme.onSurface, darkMapped.onSurface)
        assertEquals(Type.Grass, darkMapped.type)
    }

    @Test
    fun resolvePokemonTypeColorSchemeForTypeNameMatchesSharedSeedBehaviorAndCaches() {
        clearPokemonThemeCachesForTest()

        val first = resolvePokemonTypeColorSchemeForTypeName("Grass", useDarkTheme = false)
        val second = resolvePokemonTypeColorSchemeForTypeName("Grass", useDarkTheme = false)
        val lower = resolvePokemonTypeColorSchemeForTypeName("grass", useDarkTheme = false)
        val dark = resolvePokemonTypeColorSchemeForTypeName("Grass", useDarkTheme = true)
        val upperUnknown = resolvePokemonTypeColorSchemeForTypeName("GRASS", useDarkTheme = false)

        assertSame(first, second)
        assertEquals(first, lower)
        assertNotSame(first, dark)
        assertEquals(Type.Grass, first.type)
        assertEquals(Color(getSeedColorForType(listOf("Grass"))), first.surface)
        // Shared getSeedColorForType only capitalizes the first char, so all-caps falls back.
        assertNull(upperUnknown.type)
        assertEquals(Color(getSeedColorForType(listOf("GRASS"))), upperUnknown.surface)
    }

    @Test
    fun resolveMoveCategoryColorSchemeReusesPreallocatedInstances() {
        val lightPhysicalFirst =
            resolveMoveCategoryColorScheme(MoveCategory.Physical, isDark = false)
        val lightPhysicalSecond =
            resolveMoveCategoryColorScheme(MoveCategory.Physical, isDark = false)
        val darkPhysical = resolveMoveCategoryColorScheme(MoveCategory.Physical, isDark = true)
        val lightSpecial = resolveMoveCategoryColorScheme(MoveCategory.Special, isDark = false)

        assertSame(lightPhysicalFirst, lightPhysicalSecond)
        assertNotSame(lightPhysicalFirst, darkPhysical)
        assertNotSame(lightPhysicalFirst, lightSpecial)
    }
}
