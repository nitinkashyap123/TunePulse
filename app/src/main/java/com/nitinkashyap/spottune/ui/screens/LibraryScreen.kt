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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nitinkashyap.spottune.data.local.PlaylistWithCount
import com.nitinkashyap.spottune.data.model.Track
import com.nitinkashyap.spottune.ui.components.ArtworkImage
import com.nitinkashyap.spottune.ui.components.FilterChipPill
import com.nitinkashyap.spottune.ui.theme.DownloadsGradientEnd
import com.nitinkashyap.spottune.ui.theme.DownloadsGradientStart
import com.nitinkashyap.spottune.ui.theme.LikedGradientEnd
import com.nitinkashyap.spottune.ui.theme.LikedGradientStart
import com.nitinkashyap.spottune.ui.theme.LocalGradientEnd
import com.nitinkashyap.spottune.ui.theme.LocalGradientStart
import com.nitinkashyap.spottune.ui.theme.PulseBackground
import com.nitinkashyap.spottune.ui.theme.PulseBorder
import com.nitinkashyap.spottune.ui.theme.PulseElevated
import com.nitinkashyap.spottune.ui.theme.PulseSecondary
import com.nitinkashyap.spottune.ui.theme.PulseSurface
import com.nitinkashyap.spottune.ui.theme.PulseTextPrimary
import com.nitinkashyap.spottune.ui.theme.PulseTextSecondary

@Composable
fun LibraryScreen(
    likedSongs: List<Track>,
    downloadedSongs: List<Track>,
    localSongsCount: Int,
    playlists: List<PlaylistWithCount>,
    onOpenFavorites: () -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenLocalMusic: () -> Unit,
    onOpenPlaylist: (Long) -> Unit,
    onCreatePlaylist: (String) -> Unit,
    onCheckForUpdates: () -> Unit,
    bottomContentPadding: Dp
) {
    var selectedFilter by remember { mutableStateOf("All") }
    var showCreateDialog by remember { mutableStateOf(false) }
    var newPlaylistName by remember { mutableStateOf("") }

    val totalDownloadMb = remember(downloadedSongs) {
        val bytes = downloadedSongs.sumOf { it.fileSizeBytes }
        "%.1f MB".format(bytes / (1024f * 1024f))
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PulseBackground)
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 8.dp, top = 16.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Your Library",
                style = MaterialTheme.typography.headlineLarge,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onCheckForUpdates) {
                Icon(
                    imageVector = Icons.Filled.SystemUpdate,
                    contentDescription = "Check for updates",
                    tint = PulseTextSecondary,
                    modifier = Modifier.size(24.dp)
                )
            }
            IconButton(onClick = { showCreateDialog = true }) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = "New playlist",
                    tint = PulseSecondary,
                    modifier = Modifier.size(28.dp)
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("All", "Playlists", "Downloads", "Device").forEach { filter ->
                FilterChipPill(
                    text = filter,
                    selected = selectedFilter == filter,
                    onClick = { selectedFilter = filter }
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp)
        ) {
            if (selectedFilter == "All" || selectedFilter == "Device") {
                item {
                    LibraryCardRow(
                        title = "Local Music",
                        subtitle = "On this phone • $localSongsCount songs",
                        onClick = onOpenLocalMusic,
                        artwork = {
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Brush.linearGradient(listOf(LocalGradientStart, LocalGradientEnd))),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.FolderOpen,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                        }
                    )
                }
            }

            if (selectedFilter == "All" || selectedFilter == "Playlists") {
                item {
                    LibraryCardRow(
                        title = "Favorites",
                        subtitle = "Collection • ${likedSongs.size} songs",
                        onClick = onOpenFavorites,
                        artwork = {
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Brush.linearGradient(listOf(LikedGradientStart, LikedGradientEnd))),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Favorite,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                    )
                }
            }

            if (selectedFilter == "All" || selectedFilter == "Downloads") {
                item {
                    LibraryCardRow(
                        title = "Downloaded Songs",
                        subtitle = "Offline • ${downloadedSongs.size} songs • $totalDownloadMb",
                        onClick = onOpenDownloads,
                        artwork = {
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Brush.linearGradient(listOf(DownloadsGradientStart, DownloadsGradientEnd))),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.DownloadDone,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                        }
                    )
                }
            }

            if (selectedFilter == "All" || selectedFilter == "Playlists") {
                items(playlists, key = { it.id }) { playlist ->
                    LibraryCardRow(
                        title = playlist.name,
                        subtitle = "Playlist • ${playlist.songCount} songs",
                        onClick = { onOpenPlaylist(playlist.id) },
                        artwork = {
                            if (!playlist.coverUrl.isNullOrBlank()) {
                                ArtworkImage(
                                    url = playlist.coverUrl,
                                    contentDescription = playlist.name,
                                    cornerRadius = 14.dp,
                                    modifier = Modifier.size(56.dp)
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(56.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(PulseElevated),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.MusicNote,
                                        contentDescription = null,
                                        tint = PulseSecondary,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            }
                        }
                    )
                }

                item {
                    LibraryCardRow(
                        title = "Create new playlist",
                        subtitle = "Organize online, downloaded & local songs",
                        onClick = { showCreateDialog = true },
                        artwork = {
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(PulseElevated),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Add,
                                    contentDescription = null,
                                    tint = PulseSecondary,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                        }
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(bottomContentPadding + 20.dp)) }
        }
    }

    if (showCreateDialog) {
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            containerColor = PulseElevated,
            title = { Text("Create Playlist", color = PulseTextPrimary) },
            text = {
                OutlinedTextField(
                    value = newPlaylistName,
                    onValueChange = { newPlaylistName = it },
                    placeholder = { Text("Road Trip Mix") },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (newPlaylistName.isNotBlank()) {
                            onCreatePlaylist(newPlaylistName.trim())
                            newPlaylistName = ""
                            showCreateDialog = false
                        }
                    }
                ) {
                    Text("Create", color = PulseSecondary, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) {
                    Text("Cancel", color = PulseTextSecondary)
                }
            }
        )
    }
}

@Composable
private fun LibraryCardRow(
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    artwork: @Composable () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(PulseSurface)
            .border(1.dp, PulseBorder.copy(alpha = 0.55f), RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        artwork()
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = PulseTextPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                color = PulseTextSecondary,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

