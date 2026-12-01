package des.c5inco.pokedexer.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.materialkolor.PaletteStyle
import com.materialkolor.dynamicColorScheme
import com.materialkolor.ktx.contrastRatio
import com.materialkolor.ktx.darken
import com.materialkolor.ktx.lighten
import des.c5inco.pokedexer.shared.model.Type
import des.c5inco.pokedexer.shared.theme.getSeedColorForType

private const val DARK_THEME_PRIMARY_DARKEN_AMOUNT = 0.4f
private const val LIGHT_THEME_COLOR_LIGHTEN_AMOUNT = 0.7f
private const val MINIMUM_SEED_COLOR_CONTRAST_RATIO = 2.2

@Immutable
internal data class ResolvedTypeTheme(
    val colorScheme: ColorScheme,
    val typeColorScheme: PokemonTypeColorScheme,
)

private data class TypeThemeKey(val typeName: String, val paletteStyle: PaletteStyle)

private data class DynamicSchemeKey(val seedColor: Color, val paletteStyle: PaletteStyle)

@Stable
internal class PokemonTypeThemeCache(val isDark: Boolean) {
    // Composition-scoped caches; mutated only on the composition thread.
    private val themesByTypeName = HashMap<TypeThemeKey, ResolvedTypeTheme>()
    private val dynamicSchemes = HashMap<DynamicSchemeKey, ColorScheme>()

    fun themeFor(
        types: List<String>,
        paletteStyle: PaletteStyle = PaletteStyle.TonalSpot,
    ): ResolvedTypeTheme {
        val firstType = types.firstOrNull()
        return if (firstType != null) {
            resolveByTypeName(typeName = firstType, paletteStyle = paletteStyle)
        } else {
            val seedColor = Color(getSeedColorForType(types))
            val kolorScheme = dynamicColorSchemeFor(seedColor, paletteStyle)
            val typeColorScheme = pokemonTypeColorSchemeFor(seedColor, kolorScheme, type = null)
            ResolvedTypeTheme(colorScheme = kolorScheme, typeColorScheme = typeColorScheme)
        }
    }

    fun typeColorSchemeFor(
        typeName: String,
        paletteStyle: PaletteStyle = PaletteStyle.TonalSpot,
    ): PokemonTypeColorScheme =
        resolveByTypeName(typeName = typeName, paletteStyle = paletteStyle).typeColorScheme

    fun dynamicColorSchemeFor(seedColor: Color, paletteStyle: PaletteStyle): ColorScheme =
        dynamicSchemes.getOrPut(DynamicSchemeKey(seedColor, paletteStyle)) {
            dynamicColorScheme(
                seedColor = seedColor,
                isDark = isDark,
                isAmoled = false,
                style = paletteStyle,
            )
        }

    fun pokemonTypeColorSchemeFor(
        seedColor: Color,
        colorScheme: ColorScheme,
        type: Type? = null,
    ): PokemonTypeColorScheme =
        if (isDark) {
            PokemonTypeColorScheme(
                type = type,
                primary = colorScheme.primaryContainer.darken(DARK_THEME_PRIMARY_DARKEN_AMOUNT),
                surface = colorScheme.primaryContainer,
                onSurface = colorScheme.onSurface,
                surfaceVariant = colorScheme.onPrimary,
                secondary = colorScheme.secondary,
                tertiary = colorScheme.secondary,
            )
        } else {
            PokemonTypeColorScheme(
                type = type,
                primary = seedColor.lighten(LIGHT_THEME_COLOR_LIGHTEN_AMOUNT),
                surface = seedColor,
                onSurface =
                    if (
                        seedColor.contrastRatio(colorScheme.onSecondary) >
                            MINIMUM_SEED_COLOR_CONTRAST_RATIO
                    ) {
                        colorScheme.onSecondary
                    } else {
                        colorScheme.onSecondaryContainer
                    },
                surfaceVariant = seedColor.lighten(LIGHT_THEME_COLOR_LIGHTEN_AMOUNT),
                secondary = colorScheme.primary,
                tertiary = colorScheme.secondary,
            )
        }

    private fun resolveByTypeName(typeName: String, paletteStyle: PaletteStyle): ResolvedTypeTheme =
        themesByTypeName.getOrPut(TypeThemeKey(typeName, paletteStyle)) {
            val canonicalName = typeName.replaceFirstChar { it.uppercase() }
            val resolvedType = Type.entries.firstOrNull { it.name == canonicalName }
            val seedColor = Color(getSeedColorForType(listOf(typeName)))
            val kolorScheme = dynamicColorSchemeFor(seedColor, paletteStyle)
            val typeColorScheme = pokemonTypeColorSchemeFor(seedColor, kolorScheme, resolvedType)
            ResolvedTypeTheme(colorScheme = kolorScheme, typeColorScheme = typeColorScheme)
        }
}

internal val LocalPokemonTypeThemeCache = staticCompositionLocalOf<PokemonTypeThemeCache?> { null }

@Composable
internal fun rememberPokemonTypeThemeCache(useDarkTheme: Boolean? = null): PokemonTypeThemeCache {
    val provided = LocalPokemonTypeThemeCache.current
    val resolvedDark = useDarkTheme ?: provided?.isDark ?: isSystemInDarkTheme()
    return if (provided != null && provided.isDark == resolvedDark) {
        provided
    } else {
        remember(resolvedDark) { PokemonTypeThemeCache(isDark = resolvedDark) }
    }
}

@Composable
fun PokemonTypesTheme(
    types: List<String>,
    paletteStyle: PaletteStyle = PaletteStyle.TonalSpot,
    content: @Composable () -> Unit,
) {
    val themeCache = rememberPokemonTypeThemeCache()
    val firstType = types.firstOrNull()
    val resolved =
        remember(firstType, paletteStyle, themeCache) {
            themeCache.themeFor(types = types, paletteStyle = paletteStyle)
        }

    CompositionLocalProvider(
        LocalPokemonTypeColorScheme provides resolved.typeColorScheme,
        LocalContentColor provides resolved.typeColorScheme.onSurface,
    ) {
        MaterialTheme(colorScheme = resolved.colorScheme) { content() }
    }
}

object PokemonTypesTheme {
    val colorScheme: PokemonTypeColorScheme
        @Composable get() = LocalPokemonTypeColorScheme.current
}

@Composable
fun getDynamicColorScheme(
    seedColor: Color,
    paletteStyle: PaletteStyle,
    isDark: Boolean = LocalPokemonTypeThemeCache.current?.isDark ?: isSystemInDarkTheme(),
): ColorScheme {
    val themeCache = rememberPokemonTypeThemeCache(useDarkTheme = isDark)
    return remember(seedColor, paletteStyle, themeCache) {
        themeCache.dynamicColorSchemeFor(seedColor = seedColor, paletteStyle = paletteStyle)
    }
}

@Composable
fun mapDynamicPokemonColorScheme(
    seedColor: Color,
    colorScheme: ColorScheme,
    useDarkTheme: Boolean = LocalPokemonTypeThemeCache.current?.isDark ?: isSystemInDarkTheme(),
): PokemonTypeColorScheme {
    val themeCache = rememberPokemonTypeThemeCache(useDarkTheme = useDarkTheme)
    return remember(seedColor, colorScheme, themeCache) {
        themeCache.pokemonTypeColorSchemeFor(seedColor = seedColor, colorScheme = colorScheme)
    }
}
