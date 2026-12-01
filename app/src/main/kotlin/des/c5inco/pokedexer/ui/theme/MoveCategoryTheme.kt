package des.c5inco.pokedexer.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.contentColorFor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import des.c5inco.pokedexer.shared.model.MoveCategory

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

@Composable
fun MoveCategoryTheme(
    category: MoveCategory,
    useDarkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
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
