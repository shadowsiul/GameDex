package com.gamedex.learnset.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.gamedex.learnset.ui.theme.AmberInk
import com.gamedex.learnset.ui.theme.artworkUrl
import com.gamedex.learnset.ui.theme.spriteUrl
import com.gamedex.learnset.ui.theme.typeColor

@Composable
fun TypeChip(type: String, modifier: Modifier = Modifier) {
    val color = typeColor(type)
    Text(
        text = type,
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .background(color)
            .padding(horizontal = 8.dp, vertical = 3.dp),
        color = AmberInk,
        fontSize = 11.sp,
        fontWeight = FontWeight.SemiBold,
        style = MaterialTheme.typography.labelMedium,
    )
}

@Composable
fun PokemonArtwork(
    pokemonId: Int,
    name: String,
    modifier: Modifier = Modifier,
    size: Dp = 56.dp,
    preferArtwork: Boolean = false,
) {
    var useArtwork by remember(pokemonId, preferArtwork) { mutableStateOf(preferArtwork) }
    val url = if (useArtwork) artworkUrl(pokemonId) else spriteUrl(pokemonId)
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        AsyncImage(
            model = ImageRequest.Builder(LocalContext.current)
                .data(url)
                .crossfade(true)
                .build(),
            contentDescription = name,
            contentScale = ContentScale.Fit,
            modifier = Modifier.size(size),
            onError = {
                if (useArtwork) useArtwork = false
            },
        )
    }
}

@Composable
fun TypeRow(type1: String, type2: String?, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TypeChip(type1)
        if (type2 != null) TypeChip(type2)
    }
}
