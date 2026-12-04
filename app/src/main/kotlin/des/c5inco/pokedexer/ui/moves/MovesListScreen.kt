package des.c5inco.pokedexer.ui.moves

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.BasicText
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MediumTopAppBar
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import des.c5inco.pokedexer.R
import des.c5inco.pokedexer.data.moves.SampleMoves
import des.c5inco.pokedexer.shared.model.Move
import des.c5inco.pokedexer.ui.common.CategoryIcon
import des.c5inco.pokedexer.ui.common.LoadingIndicator
import des.c5inco.pokedexer.ui.common.MoveCategoryPainters
import des.c5inco.pokedexer.ui.common.TypeLabel
import des.c5inco.pokedexer.ui.common.TypeLabelMetrics.Companion.MEDIUM
import des.c5inco.pokedexer.ui.common.formatMoveName
import des.c5inco.pokedexer.ui.common.formatMoveStat
import des.c5inco.pokedexer.ui.common.rememberMoveCategoryPainters
import des.c5inco.pokedexer.ui.theme.AppTheme
import des.c5inco.pokedexer.ui.theme.PokemonTypeThemeCache
import des.c5inco.pokedexer.ui.theme.rememberPokemonTypeThemeCache

private val MoveRowModifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
private val TypeColumnModifier = Modifier.requiredWidth(75.dp)
private val CategoryColumnModifier = Modifier.requiredWidth(48.dp)
private val CategoryIconModifier = Modifier.size(24.dp)
private val StatColumnModifier = Modifier.requiredWidth(40.dp)

@Composable
fun MovesListScreenRoute(viewModel: MovesListViewModel, onBackClick: () -> Unit = {}) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    MovesListScreen(state = state, onBackClick = onBackClick)
}

@Composable
fun MovesListScreen(
    state: MovesListUiState = MovesListUiState.Loading,
    onBackClick: () -> Unit = {},
) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

    Scaffold(
        modifier = Modifier.fillMaxSize().nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            MediumTopAppBar(
                title = { Text(stringResource(R.string.movesLabel)) },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription =
                                stringResource(R.string.backActionContentDescription),
                        )
                    }
                },
                scrollBehavior = scrollBehavior,
            )
        },
    ) { innerPadding ->
        Column(Modifier.padding(top = innerPadding.calculateTopPadding()).fillMaxSize()) {
            AnimatedContent(
                targetState = state,
                transitionSpec = {
                    fadeIn().togetherWith(fadeOut()).using(SizeTransform(clip = false))
                },
                label = "movesListContentTransition",
            ) { targetState ->
                when (val s = targetState) {
                    is MovesListUiState.Ready -> {
                        MovesList(moves = s.moves)
                    }
                    is MovesListUiState.Loading -> {
                        LoadingIndicator()
                    }
                }
            }
        }
    }
}

@Stable
private data class MoveRowStyles(
    val nameStyle: TextStyle,
    val statStyle: TextStyle,
    val themeCache: PokemonTypeThemeCache,
    val categoryPainters: MoveCategoryPainters,
)

@Composable
private fun MovesList(modifier: Modifier = Modifier, moves: List<Move> = SampleMoves) {
    val themeCache = rememberPokemonTypeThemeCache()
    val categoryPainters = rememberMoveCategoryPainters()
    val baseTextStyle = LocalTextStyle.current
    val contentColor = LocalContentColor.current
    val rowStyles =
        remember(baseTextStyle, contentColor, themeCache, categoryPainters) {
            val nameStyle = baseTextStyle.merge(TextStyle(color = contentColor))
            MoveRowStyles(
                nameStyle = nameStyle,
                statStyle = nameStyle.copy(textAlign = TextAlign.End),
                themeCache = themeCache,
                categoryPainters = categoryPainters,
            )
        }

    LazyColumn(
        modifier = modifier.padding(horizontal = 16.dp).testTag("MovesLazyColumn"),
        contentPadding = WindowInsets.navigationBars.asPaddingValues(),
    ) {
        stickyHeader {
            val textStyle = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold)

            CompositionLocalProvider(
                LocalTextStyle provides textStyle,
                LocalContentColor provides MaterialTheme.colorScheme.onSurfaceVariant,
            ) {
                Row(
                    Modifier.fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surface)
                        .padding(vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = stringResource(R.string.nameTableHeader),
                        modifier = Modifier.weight(1f),
                    )
                    Box(TypeColumnModifier, contentAlignment = Alignment.Center) {
                        Text(stringResource(R.string.typeTableHeader))
                    }
                    Box(CategoryColumnModifier, contentAlignment = Alignment.Center) {
                        Text(stringResource(R.string.categoryTableHeader))
                    }
                    Text(
                        text = stringResource(R.string.powerTableHeader),
                        textAlign = TextAlign.End,
                        modifier = StatColumnModifier,
                    )
                    Text(
                        text = stringResource(R.string.accuracyTableHeader),
                        textAlign = TextAlign.End,
                        modifier = StatColumnModifier,
                    )
                }
            }
        }
        items(items = moves, key = { it.id }) { move ->
            MoveRow(move = move, styles = rowStyles)
        }
    }
}

@Composable
private fun MoveRow(move: Move, styles: MoveRowStyles) {
    val formattedName = remember(move.name) { formatMoveName(move.name) }
    val typeColors =
        remember(move.type, styles.themeCache) {
            styles.themeCache.typeColorSchemeFor(move.type)
        }

    Row(modifier = MoveRowModifier, horizontalArrangement = Arrangement.SpaceBetween) {
        BasicText(text = formattedName, style = styles.nameStyle, modifier = Modifier.weight(1f))
        TypeLabel(
            modifier = TypeColumnModifier,
            text = move.type,
            colored = true,
            metrics = MEDIUM,
            colorScheme = typeColors,
        )
        Box(CategoryColumnModifier, contentAlignment = Alignment.Center) {
            CategoryIcon(
                modifier = CategoryIconModifier,
                move = move,
                painter = styles.categoryPainters.forCategory(move.category),
                tint = styles.categoryPainters.tintForCategory(move.category),
            )
        }
        BasicText(
            text = formatMoveStat(move.power),
            style = styles.statStyle,
            modifier = StatColumnModifier,
        )
        BasicText(
            text = formatMoveStat(move.accuracy),
            style = styles.statStyle,
            modifier = StatColumnModifier,
        )
    }
}

@Preview
@Composable
private fun MovesListScreenPreview() {
    val previewMoves =
        List(6) { batch ->
                SampleMoves.mapIndexed { index, move ->
                    move.copy(id = (batch * SampleMoves.size) + index + 1)
                }
            }
            .flatten()
    val state: MovesListUiState = MovesListUiState.Ready(moves = previewMoves)

    AppTheme { Surface { MovesListScreen(state = state) } }
}

@Preview
@Composable
fun MovesListPreview() {
    AppTheme { Surface { MovesList() } }
}
