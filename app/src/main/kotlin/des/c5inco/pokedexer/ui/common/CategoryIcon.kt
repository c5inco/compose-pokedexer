package des.c5inco.pokedexer.ui.common

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.res.painterResource
import des.c5inco.pokedexer.R
import des.c5inco.pokedexer.model.categoryIcon
import des.c5inco.pokedexer.shared.model.Move
import des.c5inco.pokedexer.shared.model.MoveCategory
import des.c5inco.pokedexer.ui.theme.LocalPokemonTypeThemeCache
import des.c5inco.pokedexer.ui.theme.resolveMoveCategoryColorScheme

private const val ICON_ROTATION_X = 40f
private const val ICON_ROTATION_Y = -15f

internal fun resolveMoveCategory(category: String): MoveCategory =
    when (category) {
        "Physical" -> MoveCategory.Physical
        "Special" -> MoveCategory.Special
        else -> MoveCategory.Status
    }

@Stable
class MoveCategoryPainters(
    private val physical: Painter,
    private val special: Painter,
    private val status: Painter,
    private val physicalTint: Color,
    private val specialTint: Color,
    private val statusTint: Color,
) {
    fun forCategory(category: String): Painter =
        when (resolveMoveCategory(category)) {
            MoveCategory.Physical -> physical
            MoveCategory.Special -> special
            MoveCategory.Status -> status
        }

    fun tintForCategory(category: String): Color =
        when (resolveMoveCategory(category)) {
            MoveCategory.Physical -> physicalTint
            MoveCategory.Special -> specialTint
            MoveCategory.Status -> statusTint
        }
}

@Composable
fun rememberMoveCategoryPainters(): MoveCategoryPainters {
    val isDark = LocalPokemonTypeThemeCache.current?.isDark ?: isSystemInDarkTheme()
    val physical = painterResource(id = R.drawable.ic_move_physical)
    val special = painterResource(id = R.drawable.ic_move_special)
    val status = painterResource(id = R.drawable.ic_move_status)
    return remember(physical, special, status, isDark) {
        MoveCategoryPainters(
            physical = physical,
            special = special,
            status = status,
            physicalTint = resolveMoveCategoryColorScheme(MoveCategory.Physical, isDark).primary,
            specialTint = resolveMoveCategoryColorScheme(MoveCategory.Special, isDark).primary,
            statusTint = resolveMoveCategoryColorScheme(MoveCategory.Status, isDark).primary,
        )
    }
}

@Composable
fun CategoryIcon(
    modifier: Modifier = Modifier,
    move: Move,
    painter: Painter? = null,
    tint: Color = Color.Unspecified,
) {
    val resolvedTint =
        if (tint != Color.Unspecified) {
            tint
        } else {
            val isDark = LocalPokemonTypeThemeCache.current?.isDark ?: isSystemInDarkTheme()
            resolveMoveCategoryColorScheme(
                    category = resolveMoveCategory(move.category),
                    isDark = isDark,
                )
                .primary
        }
    val resolvedPainter = painter ?: painterResource(id = move.categoryIcon())

    Icon(
        painter = resolvedPainter,
        contentDescription = move.category,
        tint = resolvedTint,
        modifier =
            modifier.graphicsLayer {
                rotationX = ICON_ROTATION_X
                rotationY = ICON_ROTATION_Y
            },
    )
}
