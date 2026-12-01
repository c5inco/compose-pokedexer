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
    fun dynamicColorSchemeForCachesBySeedAndPaletteWithinThemeMode() {
        val lightCache = PokemonTypeThemeCache(isDark = false)
        val darkCache = PokemonTypeThemeCache(isDark = true)
        val grassSeed = Color(GRASS_SEED_ARGB)
        val fireSeed = Color(FIRE_SEED_ARGB)

        val first = lightCache.dynamicColorSchemeFor(grassSeed, PaletteStyle.TonalSpot)
        val second = lightCache.dynamicColorSchemeFor(grassSeed, PaletteStyle.TonalSpot)
        val dark = darkCache.dynamicColorSchemeFor(grassSeed, PaletteStyle.TonalSpot)
        val rainbow = lightCache.dynamicColorSchemeFor(grassSeed, PaletteStyle.Rainbow)
        val fire = lightCache.dynamicColorSchemeFor(fireSeed, PaletteStyle.TonalSpot)

        assertSame(first, second)
        assertNotSame(first, dark)
        assertNotSame(first, rainbow)
        assertNotSame(first, fire)
    }

    @Test
    fun pokemonTypeColorSchemeForPreservesLightAndDarkMapping() {
        val lightCache = PokemonTypeThemeCache(isDark = false)
        val darkCache = PokemonTypeThemeCache(isDark = true)
        val grassSeed = Color(GRASS_SEED_ARGB)
        val lightScheme = lightCache.dynamicColorSchemeFor(grassSeed, PaletteStyle.TonalSpot)
        val darkScheme = darkCache.dynamicColorSchemeFor(grassSeed, PaletteStyle.TonalSpot)

        val lightMapped =
            lightCache.pokemonTypeColorSchemeFor(
                seedColor = grassSeed,
                colorScheme = lightScheme,
                type = Type.Grass,
            )
        val darkMapped =
            darkCache.pokemonTypeColorSchemeFor(
                seedColor = grassSeed,
                colorScheme = darkScheme,
                type = Type.Grass,
            )

        assertEquals(grassSeed, lightMapped.surface)
        assertEquals(Type.Grass, lightMapped.type)
        assertEquals(darkScheme.primaryContainer, darkMapped.surface)
        assertEquals(darkScheme.onSurface, darkMapped.onSurface)
        assertEquals(Type.Grass, darkMapped.type)
    }

    @Test
    fun themeForAndTypeColorSchemeForMatchSharedSeedBehaviorAndCache() {
        val lightCache = PokemonTypeThemeCache(isDark = false)
        val darkCache = PokemonTypeThemeCache(isDark = true)

        val firstTheme = lightCache.themeFor(listOf("Grass", "Poison"))
        val secondTheme = lightCache.themeFor(listOf("Grass"))
        val byName = lightCache.typeColorSchemeFor("Grass")
        val lower = lightCache.typeColorSchemeFor("grass")
        val dark = darkCache.typeColorSchemeFor("Grass")
        val upperUnknown = lightCache.typeColorSchemeFor("GRASS")
        val emptyTheme = lightCache.themeFor(emptyList())

        assertSame(firstTheme, secondTheme)
        assertSame(firstTheme.typeColorScheme, byName)
        assertEquals(byName, lower)
        assertNotSame(byName, dark)
        assertEquals(Type.Grass, byName.type)
        assertEquals(
            Color(getSeedColorForType(listOf("Grass", "Poison"))),
            firstTheme.typeColorScheme.surface,
        )
        assertEquals(Color(getSeedColorForType(listOf("Grass"))), byName.surface)
        // Shared getSeedColorForType only capitalizes the first char, so all-caps falls back.
        assertNull(upperUnknown.type)
        assertEquals(Color(getSeedColorForType(listOf("GRASS"))), upperUnknown.surface)
        assertNull(emptyTheme.typeColorScheme.type)
        assertEquals(Color(getSeedColorForType(emptyList())), emptyTheme.typeColorScheme.surface)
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
