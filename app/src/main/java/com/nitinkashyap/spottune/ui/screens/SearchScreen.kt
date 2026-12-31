package com.nitinkashyap.spottune.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nitinkashyap.spottune.data.model.DownloadProgress
import com.nitinkashyap.spottune.data.model.GenreTile
import com.nitinkashyap.spottune.data.model.Track
import com.nitinkashyap.spottune.ui.components.TrackRow
import com.nitinkashyap.spottune.ui.theme.PulseBackground
import com.nitinkashyap.spottune.ui.theme.PulseBorder
import com.nitinkashyap.spottune.ui.theme.PulsePrimary
import com.nitinkashyap.spottune.ui.theme.PulseSecondary
import com.nitinkashyap.spottune.ui.theme.PulseSurface
import com.nitinkashyap.spottune.ui.theme.PulseTextPrimary
import com.nitinkashyap.spottune.ui.theme.PulseTextSecondary

private val browseGenres = listOf(
    GenreTile("Pop Hits", "top pop hits songs", Color(0xFF9333EA), Color(0xFFC084FC)),
    GenreTile("Hindi Hits", "latest hindi bollywood songs", Color(0xFFE11D48), Color(0xFFFB7185)),
    GenreTile("Hip-Hop", "hip hop rap hits songs", Color(0xFFD97706), Color(0xFFFBBF24)),
    GenreTile("Lo-Fi Chill", "lofi hip hop chill beats", Color(0xFF0D9488), Color(0xFF2DD4BF)),
    GenreTile("Workout", "gym workout energy songs", Color(0xFF475569), Color(0xFF94A3B8)),
    GenreTile("Punjabi", "latest punjabi hit songs", Color(0xFF2563EB), Color(0xFF60A5FA)),
    GenreTile("Rock", "classic rock anthem songs", Color(0xFFEA580C), Color(0xFFFB923C)),
    GenreTile("Electronic", "edm electronic dance hits", Color(0xFF0284C7), Color(0xFF38BDF8)),
    GenreTile("Romantic", "romantic love songs playlist", Color(0xFFDB2777), Color(0xFFF472B6)),
    GenreTile("Indie", "indie alternative chill songs", Color(0xFF65A30D), Color(0xFFA3E635))
)

@Composable
fun SearchScreen(
    query: String,
    results: List<Track>,
    searchHistory: List<String>,
    isSearching: Boolean,
    errorMessage: String?,
    currentTrackId: String?,
    downloadProgressMap: Map<String, DownloadProgress>,
    onQueryChange: (String) -> Unit,
    onSearchSubmit: (String) -> Unit,
    onDeleteHistoryItem: (String) -> Unit,
    onClearHistory: () -> Unit,
    onTrackClick: (Track, List<Track>) -> Unit,
    onDownloadClick: (Track) -> Unit,
    onDeleteDownloadClick: (String) -> Unit,
    onMoreClick: (Track) -> Unit,
    bottomContentPadding: Dp
) {
    val keyboard = LocalSoftwareKeyboardController.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PulseBackground)
            .statusBarsPadding()
    ) {
        Text(
            text = "Search",
            style = MaterialTheme.typography.headlineLarge,
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 12.dp)
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .height(50.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(PulseSurface)
                .border(
                    width = 1.2.dp,
                    brush = Brush.horizontalGradient(listOf(PulsePrimary.copy(alpha = 0.7f), PulseSecondary.copy(alpha = 0.7f))),
                    shape = RoundedCornerShape(16.dp)
                )
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Filled.Search,
                contentDescription = "Search",
                tint = PulseSecondary,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                if (query.isEmpty()) {
                    Text(
                        text = "Search songs, artists, moods...",
                        color = PulseTextSecondary,
                        fontSize = 15.sp
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = TextStyle(
                        color = PulseTextPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    cursorBrush = SolidColor(PulseSecondary),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(
                        onSearch = {
                            keyboard?.hide()
                            onSearchSubmit(query)
                        }
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (query.isNotEmpty()) {
                IconButton(
                    onClick = { onQueryChange("") },
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Clear",
                        tint = PulseTextSecondary
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        when {
            isSearching -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(bottom = bottomContentPadding),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(color = PulseSecondary)
                        Spacer(modifier = Modifier.height(10.dp))
                        Text("Searching...", color = PulseTextSecondary, fontSize = 13.sp)
                    }
                }
            }
            !errorMessage.isNullOrBlank() && query.isNotBlank() -> {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(errorMessage, color = PulseTextPrimary, fontSize = 14.sp)
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = { onSearchSubmit(query) },
                        colors = ButtonDefaults.buttonColors(containerColor = PulsePrimary)
                    ) {
                        Text("Retry", color = Color.White)
                    }
                }
            }
            results.isNotEmpty() -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = bottomContentPadding + 16.dp)
                ) {
                    item {
                        Text(
                            text = "Top Matches",
                            style = MaterialTheme.typography.titleLarge,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                        )
                    }
                    items(results, key = { it.id }) { track ->
                        TrackRow(
                            track = track,
                            isCurrent = track.id == currentTrackId,
                            downloadProgress = downloadProgressMap[track.id],
                            onClick = { onTrackClick(track, results) },
                            onDownloadClick = { onDownloadClick(track) },
                            onDeleteDownloadClick = { onDeleteDownloadClick(track.id) },
                            onMoreClick = { onMoreClick(track) }
                        )
                    }
                }
            }
            else -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        bottom = bottomContentPadding + 16.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (searchHistory.isNotEmpty()) {
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Recent", style = MaterialTheme.typography.titleMedium)
                                TextButton(onClick = onClearHistory) {
                                    Text("Clear", color = PulseSecondary, fontSize = 12.sp)
                                }
                            }
                        }
                        items(searchHistory.take(5), key = { it }) { item ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        onQueryChange(item)
                                        onSearchSubmit(item)
                                    }
                                    .padding(vertical = 8.dp, horizontal = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.History,
                                    contentDescription = null,
                                    tint = PulseTextSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = item,
                                    color = PulseTextPrimary,
                                    fontSize = 14.sp,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = { onDeleteHistoryItem(item) },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Close,
                                        contentDescription = "Remove",
                                        tint = PulseTextSecondary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }

                    item {
                        Text(
                            text = "Explore Moods & Genres",
                            style = MaterialTheme.typography.titleLarge,
                            modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)
                        )
                    }

                    items(browseGenres.chunked(2)) { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            pair.forEach { genre ->
                                GenreCard(
                                    genre = genre,
                                    onClick = {
                                        onQueryChange(genre.title)
                                        onSearchSubmit(genre.query)
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GenreCard(
    genre: GenreTile,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .height(92.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(Brush.linearGradient(listOf(genre.color, genre.color.copy(alpha = 0.65f))))
            .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(14.dp)
    ) {
        Text(
            text = genre.title,
            color = Color.White,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.align(Alignment.TopStart)
        )
        Box(
            modifier = Modifier
                .size(52.dp)
                .align(Alignment.BottomEnd)
                .offset(x = 12.dp, y = 12.dp)
                .rotate(18f)
                .clip(RoundedCornerShape(12.dp))
                .background(genre.accentColor.copy(alpha = 0.45f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Filled.MusicNote,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

