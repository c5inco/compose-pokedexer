package des.c5inco.pokedexer.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.contentColorFor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import com.materialkolor.PaletteStyle
import com.materialkolor.dynamicColorScheme
import com.materialkolor.ktx.contrastRatio
import com.materialkolor.ktx.darken
import com.materialkolor.ktx.lighten
import com.materialkolor.rememberDynamicColorScheme
import des.c5inco.pokedexer.shared.model.MoveCategory
import des.c5inco.pokedexer.shared.model.Type
import des.c5inco.pokedexer.shared.theme.getSeedColorForType

private const val DARK_THEME_PRIMARY_DARKEN_AMOUNT = 0.4f
private const val LIGHT_THEME_COLOR_LIGHTEN_AMOUNT = 0.7f
private const val MINIMUM_SEED_COLOR_CONTRAST_RATIO = 2.2
private const val APP_THEME_SEED_COLOR = 0xff673AB7
private const val MAX_CACHED_COLOR_SCHEMES = 128
private const val CACHE_LOAD_FACTOR = 0.75f

private val LightPhysicalCategoryColors =
    MoveCategoryColorScheme(
        primary = PhysicalColors.primaryLight,
        surface = PhysicalColors.surfaceLight,
        onSurface = PhysicalColors.onSurfaceLight,
    )
private val LightSpecialCategoryColors =
    MoveCategoryColorScheme(
        primary = SpecialColors.primaryLight,
        surface = SpecialColors.surfaceLight,
        onSurface = SpecialColors.onSurfaceLight,
    )
private val LightStatusCategoryColors =
    MoveCategoryColorScheme(
        primary = StatusColors.primaryLight,
        surface = StatusColors.surfaceLight,
        onSurface = StatusColors.onSurfaceLight,
    )
private val DarkPhysicalCategoryColors =
    MoveCategoryColorScheme(
        primary = PhysicalColors.primaryDark,
        surface = PhysicalColors.surfaceDark,
        onSurface = PhysicalColors.onSurfaceDark,
    )
private val DarkSpecialCategoryColors =
    MoveCategoryColorScheme(
        primary = SpecialColors.primaryDark,
        surface = SpecialColors.surfaceDark,
        onSurface = SpecialColors.onSurfaceDark,
    )
private val DarkStatusCategoryColors =
    MoveCategoryColorScheme(
        primary = StatusColors.primaryDark,
        surface = StatusColors.surfaceDark,
        onSurface = StatusColors.onSurfaceDark,
    )

private data class TypeNameThemeKey(
    val typeName: String,
    val paletteStyle: PaletteStyle,
    val isDark: Boolean,
)

private data class ResolvedTypeTheme(
    val colorScheme: ColorScheme,
    val typeColorScheme: PokemonTypeColorScheme,
)

private val typeNameThemeCache =
    object :
        LinkedHashMap<TypeNameThemeKey, ResolvedTypeTheme>(
            MAX_CACHED_COLOR_SCHEMES,
            CACHE_LOAD_FACTOR,
            true,
        ) {
        override fun removeEldestEntry(
            eldest: MutableMap.MutableEntry<TypeNameThemeKey, ResolvedTypeTheme>?
        ): Boolean = size > MAX_CACHED_COLOR_SCHEMES
    }

internal fun resolvePokemonTypeColorSchemeForTypeName(
    typeName: String,
    useDarkTheme: Boolean,
    paletteStyle: PaletteStyle = PaletteStyle.TonalSpot,
): PokemonTypeColorScheme {
    val key = TypeNameThemeKey(typeName, paletteStyle, useDarkTheme)
    synchronized(themeCacheLock) {
        typeNameThemeCache[key]?.let { return it.typeColorScheme }
    }
    val canonicalName = typeName.replaceFirstChar { it.uppercase() }
    val resolvedType = Type.entries.firstOrNull { it.name == canonicalName }
    val seedColor = Color(getSeedColorForType(listOf(typeName)))
    val kolorScheme =
        resolveDynamicColorScheme(
            seedColor = seedColor,
            paletteStyle = paletteStyle,
            isDark = useDarkTheme,
        )
    val typeColorScheme =
        resolvePokemonTypeColorScheme(
            seedColor = seedColor,
            colorScheme = kolorScheme,
            useDarkTheme = useDarkTheme,
            type = resolvedType,
        )
    val entry = ResolvedTypeTheme(colorScheme = kolorScheme, typeColorScheme = typeColorScheme)
    synchronized(themeCacheLock) {
        return typeNameThemeCache.getOrPut(key) { entry }.typeColorScheme
    }
}

internal fun resolveMoveCategoryColorScheme(
    category: MoveCategory,
    isDark: Boolean,
): MoveCategoryColorScheme =
    if (!isDark) {
        when (category) {
            MoveCategory.Physical -> LightPhysicalCategoryColors
            MoveCategory.Special -> LightSpecialCategoryColors
            MoveCategory.Status -> LightStatusCategoryColors
        }
    } else {
        when (category) {
            MoveCategory.Physical -> DarkPhysicalCategoryColors
            MoveCategory.Special -> DarkSpecialCategoryColors
            MoveCategory.Status -> DarkStatusCategoryColors
        }
    }

private data class DynamicColorSchemeKey(
    val seedColor: Color,
    val paletteStyle: PaletteStyle,
    val isDark: Boolean,
)

private data class PokemonTypeColorSchemeKey(
    val seedColor: Color,
    val colorScheme: ColorScheme,
    val useDarkTheme: Boolean,
    val type: Type?,
)

private val themeCacheLock = Any()
private val dynamicColorSchemeCache =
    object :
        LinkedHashMap<DynamicColorSchemeKey, ColorScheme>(
            MAX_CACHED_COLOR_SCHEMES,
            CACHE_LOAD_FACTOR,
            true,
        ) {
        override fun removeEldestEntry(
            eldest: MutableMap.MutableEntry<DynamicColorSchemeKey, ColorScheme>?
        ): Boolean = size > MAX_CACHED_COLOR_SCHEMES
    }
private val pokemonTypeColorSchemeCache =
    object :
        LinkedHashMap<PokemonTypeColorSchemeKey, PokemonTypeColorScheme>(
            MAX_CACHED_COLOR_SCHEMES,
            CACHE_LOAD_FACTOR,
            true,
        ) {
        override fun removeEldestEntry(
            eldest: MutableMap.MutableEntry<PokemonTypeColorSchemeKey, PokemonTypeColorScheme>?
        ): Boolean = size > MAX_CACHED_COLOR_SCHEMES
    }

internal fun resolveDynamicColorScheme(
    seedColor: Color,
    paletteStyle: PaletteStyle,
    isDark: Boolean,
): ColorScheme {
    val key = DynamicColorSchemeKey(seedColor, paletteStyle, isDark)
    synchronized(themeCacheLock) {
        dynamicColorSchemeCache[key]?.let { return it }
    }
    val computed =
        dynamicColorScheme(
            seedColor = seedColor,
            isDark = isDark,
            isAmoled = false,
            style = paletteStyle,
        )
    synchronized(themeCacheLock) {
        return dynamicColorSchemeCache.getOrPut(key) { computed }
    }
}

internal fun resolvePokemonTypeColorScheme(
    seedColor: Color,
    colorScheme: ColorScheme,
    useDarkTheme: Boolean,
    type: Type? = null,
): PokemonTypeColorScheme {
    val key = PokemonTypeColorSchemeKey(seedColor, colorScheme, useDarkTheme, type)
    synchronized(themeCacheLock) {
        pokemonTypeColorSchemeCache[key]?.let { return it }
    }
    val computed =
        if (useDarkTheme) {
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
    synchronized(themeCacheLock) {
        return pokemonTypeColorSchemeCache.getOrPut(key) { computed }
    }
}

internal fun clearPokemonThemeCachesForTest() {
    synchronized(themeCacheLock) {
        dynamicColorSchemeCache.clear()
        pokemonTypeColorSchemeCache.clear()
        typeNameThemeCache.clear()
    }
}

@Composable
fun AppTheme(useDarkTheme: Boolean = isSystemInDarkTheme(), content: @Composable() () -> Unit) {
    val colors =
        rememberDynamicColorScheme(
            seedColor = Color(APP_THEME_SEED_COLOR),
            isDark = useDarkTheme,
            isAmoled = false,
        )

    MaterialTheme(
        colorScheme = colors,
        typography = AppTypography,
        shapes = AppShapes,
        content = content,
    )
}

@Composable
fun PokemonTypesTheme(
    types: List<String>,
    paletteStyle: PaletteStyle = PaletteStyle.TonalSpot,
    content: @Composable () -> Unit,
) {
    val isDark = isSystemInDarkTheme()
    val firstType = types.firstOrNull()
    val resolved =
        if (firstType != null) {
            val key = TypeNameThemeKey(firstType, paletteStyle, isDark)
            val cached = synchronized(themeCacheLock) { typeNameThemeCache[key] }
            cached
                ?: run {
                    val canonicalName = firstType.replaceFirstChar { it.uppercase() }
                    val resolvedType = Type.entries.firstOrNull { it.name == canonicalName }
                    val seedColor = Color(getSeedColorForType(types))
                    val kolorScheme =
                        resolveDynamicColorScheme(
                            seedColor = seedColor,
                            paletteStyle = paletteStyle,
                            isDark = isDark,
                        )
                    val extended =
                        resolvePokemonTypeColorScheme(
                            seedColor = seedColor,
                            colorScheme = kolorScheme,
                            useDarkTheme = isDark,
                            type = resolvedType,
                        )
                    val built = ResolvedTypeTheme(kolorScheme, extended)
                    synchronized(themeCacheLock) { typeNameThemeCache.getOrPut(key) { built } }
                }
        } else {
            val seedColor = Color(getSeedColorForType(types))
            val kolorScheme =
                resolveDynamicColorScheme(
                    seedColor = seedColor,
                    paletteStyle = paletteStyle,
                    isDark = isDark,
                )
            val extended =
                resolvePokemonTypeColorScheme(
                    seedColor = seedColor,
                    colorScheme = kolorScheme,
                    useDarkTheme = isDark,
                    type = null,
                )
            ResolvedTypeTheme(kolorScheme, extended)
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
    isDark: Boolean = isSystemInDarkTheme(),
): ColorScheme = resolveDynamicColorScheme(seedColor, paletteStyle, isDark)

@Composable
fun mapDynamicPokemonColorScheme(
    seedColor: Color,
    colorScheme: ColorScheme,
    useDarkTheme: Boolean = isSystemInDarkTheme(),
): PokemonTypeColorScheme =
    resolvePokemonTypeColorScheme(
        seedColor = seedColor,
        colorScheme = colorScheme,
        useDarkTheme = useDarkTheme,
    )

@Composable
fun MoveCategoryTheme(
    category: MoveCategory,
    useDarkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable() () -> Unit,
) {
    val extendedCategoryColors =
        resolveMoveCategoryColorScheme(category = category, isDark = useDarkTheme)

    CompositionLocalProvider(
        LocalMoveCategoryColorScheme provides extendedCategoryColors,
        LocalContentColor provides
            if (extendedCategoryColors.onSurface != Color.Unspecified) {
                extendedCategoryColors.onSurface
            } else {
                contentColorFor(extendedCategoryColors.surface)
            },
    ) {
        content()
    }
}

object MoveCategoryTheme {
    val colorScheme: MoveCategoryColorScheme
        @Composable get() = LocalMoveCategoryColorScheme.current
}
