package des.c5inco.pokedexer.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import com.materialkolor.rememberDynamicColorScheme

private const val APP_THEME_SEED_COLOR = 0xff673AB7

@Composable
fun AppTheme(useDarkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    val colors =
        rememberDynamicColorScheme(
            seedColor = Color(APP_THEME_SEED_COLOR),
            isDark = useDarkTheme,
            isAmoled = false,
        )
    val themeCache = remember(useDarkTheme) { PokemonTypeThemeCache(isDark = useDarkTheme) }

    CompositionLocalProvider(LocalPokemonTypeThemeCache provides themeCache) {
        MaterialTheme(
            colorScheme = colors,
            typography = AppTypography,
            shapes = AppShapes,
            content = content,
        )
    }
}
