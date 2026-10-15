package com.gamedex.learnset.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.gamedex.learnset.data.Game
import com.gamedex.learnset.ui.theme.Amber
import com.gamedex.learnset.ui.theme.Cream
import com.gamedex.learnset.ui.theme.Ink
import com.gamedex.learnset.ui.theme.InkRaised
import com.gamedex.learnset.ui.theme.Mist
import com.gamedex.learnset.ui.theme.roman

@Composable
fun GameDexNav(viewModel: DexViewModel) {
    val state by viewModel.state.collectAsState()
    val navController = rememberNavController()
    var showGames by remember { mutableStateOf(false) }

    NavHost(navController = navController, startDestination = "dex") {
        composable("dex") {
            DexListScreen(
                state = state,
                onQueryChange = viewModel::onQueryChange,
                onGenerationChange = viewModel::onGenerationChange,
                onPickGame = { showGames = true },
                onOpen = { pokemonId ->
                    viewModel.openPokemon(pokemonId)
                    navController.navigate("pokemon/$pokemonId")
                },
            )
        }
        composable(
            route = "pokemon/{id}",
            arguments = listOf(navArgument("id") { type = NavType.IntType }),
        ) { entry ->
            PokemonScreen(
                pokemonId = entry.arguments?.getInt("id"),
                state = state,
                onBack = { navController.popBackStack() },
                onSelectGame = viewModel::selectGame,
                onMoveQueryChange = viewModel::onMoveQueryChange,
            )
        }
    }

    if (showGames) {
        GamePickerSheet(
            games = state.games,
            selectedGameId = state.selectedGameId,
            onDismiss = { showGames = false },
            onSelect = { gameId ->
                viewModel.selectGame(gameId)
                showGames = false
            },
        )
    }
}

private sealed interface PickerLine {
    data class Header(val generation: Int) : PickerLine
    data class Entry(val game: Game) : PickerLine
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GamePickerSheet(
    games: List<Game>,
    selectedGameId: Int?,
    onDismiss: () -> Unit,
    onSelect: (Int) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val lines = remember(games) {
        games.groupBy { it.generation }.flatMap { (generation, grouped) ->
            listOf(PickerLine.Header(generation)) + grouped.map { PickerLine.Entry(it) }
        }
    }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Ink,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp),
        ) {
            Text(
                text = "Choose a game",
                style = MaterialTheme.typography.headlineMedium,
            )
            Text(
                text = "Level-up lists follow the game you pick.",
                style = MaterialTheme.typography.bodyMedium,
                color = Mist,
            )
            Spacer(Modifier.height(12.dp))
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(480.dp),
            ) {
                items(lines) { line ->
                    when (line) {
                        is PickerLine.Header -> {
                            Text(
                                text = "Generation ${roman(line.generation)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = Amber,
                                modifier = Modifier.padding(top = 14.dp, bottom = 6.dp),
                            )
                        }
                        is PickerLine.Entry -> {
                            val selected = line.game.id == selectedGameId
                            Text(
                                text = line.game.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = if (selected) Amber else Cream,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (selected) InkRaised else Ink)
                                    .clickable { onSelect(line.game.id) }
                                    .padding(horizontal = 12.dp, vertical = 12.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}
