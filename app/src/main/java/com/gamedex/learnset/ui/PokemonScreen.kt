package com.gamedex.learnset.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.gamedex.learnset.data.DexRepository
import com.gamedex.learnset.data.Game
import com.gamedex.learnset.data.LearnedMove
import com.gamedex.learnset.ui.theme.Amber
import com.gamedex.learnset.ui.theme.AmberInk
import com.gamedex.learnset.ui.theme.Cream
import com.gamedex.learnset.ui.theme.InkHigh
import com.gamedex.learnset.ui.theme.InkRaised
import com.gamedex.learnset.ui.theme.Mist
import com.gamedex.learnset.ui.theme.dexNumber
import com.gamedex.learnset.ui.theme.roman

@Composable
fun PokemonScreen(
    pokemonId: Int?,
    state: DexUiState,
    onBack: () -> Unit,
    onSelectGame: (Int) -> Unit,
    onSelectVariant: (Int) -> Unit,
    onMoveQueryChange: (String) -> Unit,
) {
    val detail = state.detail?.takeIf { entry ->
        entry.pokemon.id == pokemonId || entry.variants.any { it.id == pokemonId }
    }
    val active = detail?.variants?.firstOrNull { it.id == state.openedPokemonId }
        ?: detail?.pokemon
    val selectedGame = state.games.firstOrNull { it.id == state.selectedGameId }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = Cream,
                )
            }
            Column(Modifier.weight(1f)) {
                Text(
                    text = active?.let { dexNumber(it.speciesId) } ?: "",
                    style = MaterialTheme.typography.labelMedium,
                    color = Amber,
                )
                Text(
                    text = active?.name ?: "Pokémon",
                    style = MaterialTheme.typography.titleLarge,
                )
            }
        }

        if (detail == null || active == null || selectedGame == null) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                CircularProgressIndicator(color = Amber)
            }
            return
        }

        val pokemon = if (detail.pokemon.id == active.id) detail.pokemon else active
        val formReady = detail.pokemon.id == active.id
        val generations = remember(detail.games) { detail.games.map { it.generation }.distinct() }
        var shownGeneration by rememberSaveable(pokemon.id) {
            mutableIntStateOf(
                detail.games.firstOrNull { it.id == selectedGame.id }?.generation
                    ?: generations.firstOrNull()
                    ?: selectedGame.generation,
            )
        }
        LaunchedEffect(selectedGame.id, pokemon.id) {
            val matching = detail.games.firstOrNull { it.id == selectedGame.id }?.generation
            if (matching != null) shownGeneration = matching
        }
        val gamesInView = detail.games.filter { it.generation == shownGeneration }
        val showingSelectedGame = gamesInView.any { it.id == selectedGame.id } && detail.inSelectedGame
        val (byLevel, onEvolution) = remember(detail.moves, state.moveQuery) {
            filterMoves(detail.moves, state.moveQuery).partition { it.level > 0 }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(
                start = 20.dp,
                end = 20.dp,
                bottom = 32.dp,
            ),
        ) {
            item {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    PokemonArtwork(
                        pokemonId = pokemon.id,
                        name = pokemon.name,
                        size = 180.dp,
                        preferArtwork = true,
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Generation ${roman(pokemon.generation)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Mist,
                    )
                    Spacer(Modifier.height(8.dp))
                    TypeRow(pokemon.type1, pokemon.type2)
                }
                if (detail.variants.size > 1) {
                    Spacer(Modifier.height(20.dp))
                    Text(
                        text = "FORM",
                        style = MaterialTheme.typography.labelMedium,
                        color = Mist,
                    )
                    Spacer(Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(detail.variants, key = { it.id }) { form ->
                            FilterChip(
                                selected = form.id == active.id,
                                onClick = { onSelectVariant(form.id) },
                                label = { Text(form.name) },
                                colors = chipColors(form.id == active.id),
                                border = chipBorder(form.id == active.id),
                            )
                        }
                    }
                }
                if (!formReady) {
                    Spacer(Modifier.height(32.dp))
                    CircularProgressIndicator(color = Amber)
                } else {
                Spacer(Modifier.height(20.dp))
                Text(
                    text = "GENERATION",
                    style = MaterialTheme.typography.labelMedium,
                    color = Mist,
                )
                Spacer(Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(generations) { generation ->
                        FilterChip(
                            selected = shownGeneration == generation,
                            onClick = { shownGeneration = generation },
                            label = { Text(roman(generation)) },
                            colors = chipColors(shownGeneration == generation),
                            border = chipBorder(shownGeneration == generation),
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    text = "GAME",
                    style = MaterialTheme.typography.labelMedium,
                    color = Mist,
                )
                Spacer(Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(gamesInView, key = { it.id }) { game ->
                        FilterChip(
                            selected = selectedGame.id == game.id,
                            onClick = { onSelectGame(game.id) },
                            label = { Text(game.name) },
                            colors = chipColors(selectedGame.id == game.id),
                            border = chipBorder(selectedGame.id == game.id),
                        )
                    }
                }
                Spacer(Modifier.height(16.dp))
                }
            }

            if (formReady && !detail.inSelectedGame) {
                item {
                    MissingGameCard(
                        pokemonName = pokemon.name,
                        selectedGame = selectedGame,
                        alternatives = detail.games,
                        onSelectGame = onSelectGame,
                    )
                }
            } else if (formReady && !showingSelectedGame) {
                item {
                    Text(
                        text = "Choose a Generation ${roman(shownGeneration)} game to see this learnset.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = Mist,
                    )
                }
            } else if (formReady) {
                item {
                    Text(
                        text = "${detail.moves.size} level-up moves in ${selectedGame.name}",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        text = "Evo is learned when this Pokémon evolves, not at a level.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Mist,
                    )
                    Spacer(Modifier.height(12.dp))
                    SearchField(
                        value = state.moveQuery,
                        onValueChange = onMoveQueryChange,
                        placeholder = "Filter moves",
                    )
                    Spacer(Modifier.height(16.dp))
                }
                if (byLevel.isEmpty() && onEvolution.isEmpty()) {
                    item {
                        Text(
                            text = "No moves match that filter.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = Mist,
                        )
                    }
                } else {
                    if (byLevel.isNotEmpty()) {
                        item { SectionLabel("By level") }
                        items(byLevel, key = { "lv-${it.level}-${it.name}" }, contentType = { "move" }) { move ->
                            MoveRow(move)
                        }
                    }
                    if (onEvolution.isNotEmpty()) {
                        item { SectionLabel("On evolution") }
                        items(onEvolution, key = { "evo-${it.name}" }, contentType = { "move" }) { move ->
                            MoveRow(move)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionLabel(title: String) {
    Text(
        text = title.uppercase(),
        style = MaterialTheme.typography.labelMedium,
        color = Amber,
        modifier = Modifier.padding(top = 8.dp, bottom = 8.dp),
    )
}

@Composable
private fun MoveRow(move: LearnedMove) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(InkRaised)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LevelBadge(move.level)
        Spacer(Modifier.width(12.dp))
        Text(
            text = move.name,
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.weight(1f),
        )
        TypeChip(move.type)
    }
}

@Composable
private fun LevelBadge(level: Int) {
    Text(
        text = if (level == 0) "Evo" else level.toString(),
        modifier = Modifier
            .width(48.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(Amber)
            .padding(vertical = 6.dp),
        color = AmberInk,
        textAlign = TextAlign.Center,
        style = MaterialTheme.typography.labelLarge,
    )
}

@Composable
private fun MissingGameCard(
    pokemonName: String,
    selectedGame: Game,
    alternatives: List<Game>,
    onSelectGame: (Int) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(InkHigh)
            .padding(16.dp),
    ) {
        Text(
            text = "$pokemonName has no level-up moves in ${selectedGame.name}.",
            style = MaterialTheme.typography.bodyLarge,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = "Pick a game it appears in.",
            style = MaterialTheme.typography.bodyMedium,
            color = Mist,
        )
        Spacer(Modifier.height(12.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(alternatives, key = { it.id }) { game ->
                FilterChip(
                    selected = false,
                    onClick = { onSelectGame(game.id) },
                    label = { Text("${roman(game.generation)}  ${game.name}") },
                    colors = chipColors(selected = false),
                    border = chipBorder(selected = false),
                )
            }
        }
    }
}

@Composable
private fun chipColors(selected: Boolean) = FilterChipDefaults.filterChipColors(
    selectedContainerColor = Amber,
    selectedLabelColor = AmberInk,
    containerColor = InkRaised,
    labelColor = Cream,
)

@Composable
private fun chipBorder(selected: Boolean) = FilterChipDefaults.filterChipBorder(
    enabled = true,
    selected = selected,
    borderColor = InkHigh,
    selectedBorderColor = Amber,
)

private fun filterMoves(moves: List<LearnedMove>, rawQuery: String): List<LearnedMove> {
    val key = DexRepository.normalize(rawQuery)
    if (key.isEmpty()) return moves
    return moves.filter { DexRepository.normalize(it.name).contains(key) }
}
