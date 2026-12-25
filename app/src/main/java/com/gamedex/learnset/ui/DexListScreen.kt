package com.gamedex.learnset.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gamedex.learnset.R
import com.gamedex.learnset.data.DexSort
import com.gamedex.learnset.data.PokemonSummary
import com.gamedex.learnset.ui.theme.Amber
import com.gamedex.learnset.ui.theme.AmberInk
import com.gamedex.learnset.ui.theme.Cream
import com.gamedex.learnset.ui.theme.InkHigh
import com.gamedex.learnset.ui.theme.InkRaised
import com.gamedex.learnset.ui.theme.Mist
import com.gamedex.learnset.ui.theme.dexNumber
import com.gamedex.learnset.ui.theme.roman
import com.gamedex.learnset.ui.theme.typeColor
import com.gamedex.learnset.update.UpdatePrefs
import com.gamedex.learnset.update.Updater

@Composable
fun DexListScreen(
    state: DexUiState,
    onQueryChange: (String) -> Unit,
    onGenerationChange: (Int) -> Unit,
    onSortChange: (DexSort) -> Unit,
    onCheckForUpdates: () -> Unit,
    onOpen: (Int) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding(),
    ) {
        Column(Modifier.padding(horizontal = 20.dp, vertical = 12.dp)) {
            Box(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(end = 164.dp)) {
                    Text(
                        text = "GAMEDEX",
                        style = MaterialTheme.typography.labelMedium,
                        color = Amber,
                    )
                    Text(
                        text = "Level-up moves",
                        style = MaterialTheme.typography.displaySmall,
                    )
                }
                Row(
                    modifier = Modifier.align(Alignment.TopEnd),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SortMenu(sort = state.sort, onSortChange = onSortChange)
                    MoreMenu(onCheckForUpdates = onCheckForUpdates)
                }
            }
            Text(
                text = "What each Pokémon learns, in every main-series game.",
                style = MaterialTheme.typography.bodyMedium,
                color = Mist,
            )
            Spacer(Modifier.height(16.dp))
            SearchField(
                value = state.query,
                onValueChange = onQueryChange,
                placeholder = "Search Pokémon",
            )
            Spacer(Modifier.height(12.dp))
            Text(
                text = "INTRODUCED IN",
                style = MaterialTheme.typography.labelMedium,
                color = Mist,
            )
            Spacer(Modifier.height(8.dp))
            GenerationChips(
                selected = state.generation,
                onSelect = onGenerationChange,
            )
        }

        Box(Modifier.weight(1f).fillMaxWidth()) {
        when {
            !state.listLoaded -> {
                BoxCentered { CircularProgressIndicator(color = Amber) }
            }
            state.results.isEmpty() -> {
                BoxCentered {
                    Text(
                        text = "No Pokémon match that search.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = Mist,
                    )
                }
            }
            else -> {
                LazyColumn(
                    contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    item {
                        Text(
                            text = "${state.results.size} Pokémon",
                            style = MaterialTheme.typography.labelMedium,
                            color = Mist,
                            modifier = Modifier.padding(bottom = 4.dp),
                        )
                    }
                    items(state.results, key = { it.id }, contentType = { "pokemon" }) { pokemon ->
                        PokemonRow(pokemon = pokemon, onClick = { onOpen(pokemon.id) })
                    }
                    item {
                        Text(
                            text = "Levels come from PokéAPI. Evo means the move is learned on evolution. Fan-made and not affiliated with Nintendo, Game Freak, or Creatures.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Mist,
                            modifier = Modifier.padding(top = 12.dp, bottom = 8.dp),
                        )
                    }
                }
            }
        }
        }
    }
}

@Composable
private fun BoxCentered(content: @Composable () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        content()
    }
}

@Composable
private fun SortMenu(
    sort: DexSort,
    onSortChange: (DexSort) -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }
    val label = when (sort) {
        DexSort.National -> "National"
        DexSort.Species -> "Species"
    }
    Box(modifier) {
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .background(InkHigh)
                .clickable { expanded = true }
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_sort),
                contentDescription = "Change sort",
                tint = Amber,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = Cream,
            )
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            containerColor = InkRaised,
        ) {
            DropdownMenuItem(
                text = { Text("National dex") },
                onClick = {
                    onSortChange(DexSort.National)
                    expanded = false
                },
                leadingIcon = if (sort == DexSort.National) {
                    { Icon(Icons.Filled.Check, contentDescription = null, tint = Amber) }
                } else {
                    null
                },
            )
            DropdownMenuItem(
                text = { Text("Species family") },
                onClick = {
                    onSortChange(DexSort.Species)
                    expanded = false
                },
                leadingIcon = if (sort == DexSort.Species) {
                    { Icon(Icons.Filled.Check, contentDescription = null, tint = Amber) }
                } else {
                    null
                },
            )
        }
    }
}

/** The version and its update options. */
@Composable
private fun MoreMenu(onCheckForUpdates: () -> Unit) {
    val context = LocalContext.current
    val version = remember { Updater.installedName(context) }
    val prefs = remember { UpdatePrefs(context) }
    var expanded by remember { mutableStateOf(false) }
    var autoCheck by remember { mutableStateOf(prefs.autoCheck) }
    Box {
        IconButton(onClick = { expanded = true }, modifier = Modifier.size(40.dp)) {
            Icon(Icons.Filled.MoreVert, contentDescription = "More options", tint = Mist)
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            containerColor = InkRaised,
        ) {
            Text(
                text = stringResource(R.string.version, version),
                style = MaterialTheme.typography.labelMedium,
                color = Mist,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.update_check)) },
                onClick = {
                    expanded = false
                    onCheckForUpdates()
                },
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.update_auto)) },
                onClick = {
                    autoCheck = !autoCheck
                    prefs.autoCheck = autoCheck
                },
                trailingIcon = if (autoCheck) {
                    { Icon(Icons.Filled.Check, contentDescription = "On", tint = Amber) }
                } else {
                    null
                },
            )
        }
    }
}

@Composable
fun SearchField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(InkRaised)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.Filled.Search,
            contentDescription = null,
            tint = Mist,
            modifier = Modifier.size(20.dp),
        )
        Spacer(Modifier.width(10.dp))
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            textStyle = TextStyle(
                color = Cream,
                fontSize = 16.sp,
                fontFamily = MaterialTheme.typography.bodyLarge.fontFamily,
            ),
            cursorBrush = SolidColor(Amber),
            modifier = Modifier.fillMaxWidth(),
            decorationBox = { inner ->
                if (value.isEmpty()) {
                    Text(placeholder, color = Mist, style = MaterialTheme.typography.bodyLarge)
                }
                inner()
            },
        )
    }
}

/** 0 means every generation. */
private val GenerationOptions = (0..9).toList()

@Composable
private fun GenerationChips(selected: Int, onSelect: (Int) -> Unit) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(GenerationOptions) { generation ->
            val label = if (generation == 0) "All" else roman(generation)
            FilterChip(
                selected = selected == generation,
                onClick = { onSelect(generation) },
                label = { Text(label) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = Amber,
                    selectedLabelColor = AmberInk,
                    containerColor = InkRaised,
                    labelColor = Cream,
                ),
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = selected == generation,
                    borderColor = InkHigh,
                    selectedBorderColor = Amber,
                ),
            )
        }
    }
}

@Composable
private fun PokemonRow(pokemon: PokemonSummary, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(InkRaised)
            .clickable(onClick = onClick)
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BoxAccent(type = pokemon.type1) {
            PokemonArtwork(
                pokemonId = pokemon.id,
                name = pokemon.name,
                size = 56.dp,
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = "${dexNumber(pokemon.speciesId)}   Gen ${roman(pokemon.generation)}",
                style = MaterialTheme.typography.labelMedium,
                color = Amber,
            )
            Text(
                text = pokemon.name,
                style = MaterialTheme.typography.titleMedium,
            )
            Spacer(Modifier.height(6.dp))
            TypeRow(pokemon.type1, pokemon.type2)
        }
    }
}

@Composable
private fun BoxAccent(type: String, content: @Composable () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Spacer(
            Modifier
                .width(4.dp)
                .height(48.dp)
                .clip(RoundedCornerShape(99.dp))
                .background(typeColor(type)),
        )
        Spacer(Modifier.width(8.dp))
        content()
    }
}
