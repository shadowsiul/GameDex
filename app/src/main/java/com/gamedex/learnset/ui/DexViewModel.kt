package com.gamedex.learnset.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.gamedex.learnset.data.DexRepository
import com.gamedex.learnset.data.DexSort
import com.gamedex.learnset.data.Game
import com.gamedex.learnset.data.PokemonDetail
import com.gamedex.learnset.data.PokemonSummary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class DexUiState(
    val ready: Boolean = false,
    val games: List<Game> = emptyList(),
    val selectedGameId: Int? = null,
    val query: String = "",
    val generation: Int = 0,
    val sort: DexSort = DexSort.National,
    val results: List<PokemonSummary> = emptyList(),
    val listLoaded: Boolean = false,
    val detail: PokemonDetail? = null,
    val moveQuery: String = "",
    val openedPokemonId: Int? = null,
)

@OptIn(FlowPreview::class)
class DexViewModel(app: Application) : AndroidViewModel(app) {
    private val repository = DexRepository(app)
    private val _state = MutableStateFlow(DexUiState())
    val state: StateFlow<DexUiState> = _state.asStateFlow()

    private val query = MutableStateFlow("")
    private val generation = MutableStateFlow(0)
    private val sort = MutableStateFlow(DexSort.National)
    private val selectedGameId = MutableStateFlow<Int?>(null)
    private val openedPokemonId = MutableStateFlow<Int?>(null)

    init {
        viewModelScope.launch {
            val loaded = withContext(Dispatchers.IO) { repository.games() }
            val latest = loaded.maxByOrNull { it.sortOrder }?.id
            selectedGameId.value = latest
            _state.update { it.copy(ready = true, games = loaded, selectedGameId = latest) }
        }
        viewModelScope.launch {
            // Only wait while someone is typing, not for the first list or a cleared search.
            combine(query.debounce { if (it.isEmpty()) 0L else 120L }, generation, sort) { text, gen, sortMode ->
                Triple(text, gen, sortMode)
            }.collectLatest { (text, gen, sortMode) ->
                val results = withContext(Dispatchers.IO) { repository.search(text, gen, sortMode) }
                _state.update { it.copy(results = results, listLoaded = true, sort = sortMode) }
            }
        }
        viewModelScope.launch {
            combine(openedPokemonId, selectedGameId) { id, gameId -> id to gameId }
                .collectLatest { (id, gameId) ->
                    val detail = if (id == null || gameId == null) {
                        null
                    } else {
                        withContext(Dispatchers.IO) { loadDetail(id, gameId) }
                    }
                    _state.update { it.copy(detail = detail, openedPokemonId = id) }
                }
        }
    }

    fun onQueryChange(value: String) {
        query.value = value
        _state.update { it.copy(query = value) }
    }

    fun onGenerationChange(generationId: Int) {
        generation.value = generationId
        _state.update { it.copy(generation = generationId) }
    }

    fun onSortChange(sortMode: DexSort) {
        sort.value = sortMode
        _state.update { it.copy(sort = sortMode) }
    }

    fun selectGame(gameId: Int) {
        selectedGameId.value = gameId
        _state.update { it.copy(selectedGameId = gameId, moveQuery = "") }
    }

    fun openPokemon(pokemonId: Int) {
        if (openedPokemonId.value == pokemonId) return
        openedPokemonId.value = pokemonId
        _state.update { it.copy(openedPokemonId = pokemonId, moveQuery = "", detail = null) }
    }

    fun selectVariant(pokemonId: Int) {
        if (openedPokemonId.value == pokemonId) return
        openedPokemonId.value = pokemonId
        _state.update { it.copy(openedPokemonId = pokemonId, moveQuery = "") }
    }

    fun onMoveQueryChange(value: String) {
        _state.update { it.copy(moveQuery = value) }
    }

    private fun loadDetail(pokemonId: Int, gameId: Int): PokemonDetail? {
        val pokemon = repository.pokemon(pokemonId) ?: return null
        val available = repository.gamesFor(pokemonId)
        val inGame = available.any { it.id == gameId }
        val moves = if (inGame) repository.learnset(pokemonId, gameId) else emptyList()
        return PokemonDetail(
            pokemon = pokemon,
            variants = repository.variants(pokemon.speciesId),
            games = available,
            moves = moves,
            inSelectedGame = inGame,
        )
    }
}
