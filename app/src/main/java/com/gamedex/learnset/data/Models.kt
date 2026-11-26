package com.gamedex.learnset.data

enum class DexSort {
    National,
    Species,
}

data class PokemonSummary(
    val id: Int,
    val speciesId: Int,
    val name: String,
    val generation: Int,
    val type1: String,
    val type2: String?,
)

data class Game(
    val id: Int,
    val generation: Int,
    val name: String,
    val sortOrder: Int,
)

data class LearnedMove(
    val name: String,
    val type: String,
    val level: Int,
)

data class PokemonDetail(
    val pokemon: PokemonSummary,
    val variants: List<PokemonSummary>,
    val games: List<Game>,
    val moves: List<LearnedMove>,
    val inSelectedGame: Boolean,
)
