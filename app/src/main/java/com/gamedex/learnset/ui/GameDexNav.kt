package com.gamedex.learnset.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument

@Composable
fun GameDexNav(viewModel: DexViewModel, onCheckForUpdates: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val navController = rememberNavController()

    NavHost(navController = navController, startDestination = "dex") {
        composable("dex") {
            DexListScreen(
                state = state,
                onQueryChange = viewModel::onQueryChange,
                onGenerationChange = viewModel::onGenerationChange,
                onSortChange = viewModel::onSortChange,
                onCheckForUpdates = onCheckForUpdates,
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
                onSelectVariant = viewModel::selectVariant,
                onMoveQueryChange = viewModel::onMoveQueryChange,
            )
        }
    }
}
