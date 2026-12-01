package des.c5inco.pokedexer.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import des.c5inco.pokedexer.R
import des.c5inco.pokedexer.shared.model.Type
import des.c5inco.pokedexer.ui.theme.AppTheme
import des.c5inco.pokedexer.ui.theme.PokemonTypeColorScheme
import des.c5inco.pokedexer.ui.theme.PokemonTypesTheme
import des.c5inco.pokedexer.ui.theme.SuperEllipse
import des.c5inco.pokedexer.ui.theme.resolvePokemonTypeColorSchemeForTypeName

private const val UNCOLORED_LABEL_BACKGROUND = 0x38FFFFFF
private val TypeIcons =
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

@Immutable
data class TypeLabelMetrics(
    val cornerRadius: Dp,
    val fontSize: TextUnit,
    val fontWeight: FontWeight = FontWeight.Normal,
    val verticalPadding: Dp,
    val horizontalPadding: Dp,
    val elementSpacing: Dp,
) {
    val shape: RoundedCornerShape = RoundedCornerShape(cornerRadius)

    companion object {
        val SMALL =
            TypeLabelMetrics(
                cornerRadius = 24.dp,
                fontSize = 10.sp,
                verticalPadding = 0.dp,
                horizontalPadding = 10.dp,
                elementSpacing = 4.dp,
            )
        val MEDIUM =
            TypeLabelMetrics(
                cornerRadius = 24.dp,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                verticalPadding = 0.dp,
                horizontalPadding = 12.dp,
                elementSpacing = 8.dp,
            )
        val LARGE =
            TypeLabelMetrics(
                cornerRadius = 24.dp,
                fontSize = 14.sp,
                fontWeight = FontWeight.Normal,
                verticalPadding = 4.dp,
                horizontalPadding = 16.dp,
                elementSpacing = 12.dp,
            )
    }
}

@Composable
fun PokemonTypeLabels(
    modifier: Modifier = Modifier,
    types: List<String>,
    metrics: TypeLabelMetrics = TypeLabelMetrics.MEDIUM,
) {
    val isDark = isSystemInDarkTheme()
    val firstType = types.firstOrNull()
    val typeColors =
        remember(firstType, isDark) {
            firstType?.let { resolvePokemonTypeColorSchemeForTypeName(it, useDarkTheme = isDark) }
        }
    types.forEach {
        TypeLabel(modifier = modifier, text = it, metrics = metrics, colorScheme = typeColors)
        Spacer(modifier = Modifier.size(metrics.elementSpacing))
    }
}

@Composable
fun TypeLabel(
    modifier: Modifier = Modifier,
    text: String,
    colored: Boolean = false,
    metrics: TypeLabelMetrics = TypeLabelMetrics.MEDIUM,
    colorScheme: PokemonTypeColorScheme? = null,
) {
    val resolvedScheme = colorScheme ?: PokemonTypesTheme.colorScheme
    val resolvedContainerColor =
        if (colored) resolvedScheme.surface else Color(UNCOLORED_LABEL_BACKGROUND)
    val baseTextStyle = LocalTextStyle.current
    val labelTextStyle =
        remember(baseTextStyle, metrics, resolvedScheme.onSurface) {
            baseTextStyle.merge(
                TextStyle(
                    color = resolvedScheme.onSurface,
                    fontSize = metrics.fontSize,
                    fontWeight = metrics.fontWeight,
                    textAlign = TextAlign.Center,
                )
            )
        }

    Box(
        modifier =
            modifier
                .clip(metrics.shape)
                .background(color = resolvedContainerColor, shape = metrics.shape),
        contentAlignment = Alignment.Center,
    ) {
        BasicText(
            text = text,
            style = labelTextStyle,
            modifier =
                Modifier.padding(
                    start = metrics.horizontalPadding,
                    end = metrics.horizontalPadding,
                    top = metrics.verticalPadding,
                    bottom = metrics.verticalPadding,
                ),
        )
    }
}

@PreviewLightDark
@Composable
private fun PokemonTypeLabelsPreview() {
    AppTheme {
        Surface {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text("Small")
                FlowRow(
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Type.entries.forEach {
                        PokemonTypesTheme(types = listOf(it.toString())) {
                            TypeLabel(
                                text = it.toString(),
                                colored = true,
                                metrics = TypeLabelMetrics.SMALL,
                            )
                        }
                    }
                }
                Text("Medium")
                FlowRow(
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Type.entries.forEach {
                        PokemonTypesTheme(types = listOf(it.toString())) {
                            TypeLabel(text = it.toString(), colored = true)
                        }
                    }
                }
                Text("Large")
                FlowRow(
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Type.entries.forEach {
                        PokemonTypesTheme(types = listOf(it.toString())) {
                            TypeLabel(
                                text = it.toString(),
                                colored = true,
                                metrics = TypeLabelMetrics.LARGE,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TypeIconLabel(modifier: Modifier = Modifier, type: Type) {
    val shape = remember { SuperEllipse() }

    PokemonTypesTheme(types = listOf(type.toString())) {
        Surface(
            modifier = modifier.clip(shape),
            color = PokemonTypesTheme.colorScheme.surface,
            contentColor = PokemonTypesTheme.colorScheme.onSurface,
        ) {
            Icon(
                painter = painterResource(id = mapTypeToIcon(type)),
                contentDescription = null,
                modifier = Modifier.padding(1.dp).size(24.dp),
            )
        }
    }
}

fun mapTypeToIcon(type: Type): Int {
    return TypeIcons.getValue(type)
}

@PreviewLightDark
@Composable
private fun TypeIconLabelPreview() {
    AppTheme {
        Surface {
            FlowRow(
                verticalArrangement = Arrangement.spacedBy(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.padding(8.dp),
            ) {
                Type.entries.forEach { TypeIconLabel(type = it) }
            }
        }
    }
}
