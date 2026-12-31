package com.nitinkashyap.spottune.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.PlaylistAdd
import androidx.compose.material.icons.filled.PlaylistRemove
import androidx.compose.material.icons.filled.QueueMusic
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nitinkashyap.spottune.data.local.PlaylistWithCount
import com.nitinkashyap.spottune.data.model.Track
import com.nitinkashyap.spottune.ui.theme.PulseDivider
import com.nitinkashyap.spottune.ui.theme.PulseElevated
import com.nitinkashyap.spottune.ui.theme.PulseError
import com.nitinkashyap.spottune.ui.theme.PulseSecondary
import com.nitinkashyap.spottune.ui.theme.PulseSurface
import com.nitinkashyap.spottune.ui.theme.PulseTextPrimary
import com.nitinkashyap.spottune.ui.theme.PulseTextSecondary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrackOptionsBottomSheet(
    track: Track,
    playlists: List<PlaylistWithCount>,
    onDismiss: () -> Unit,
    onToggleLike: () -> Unit,
    onStartRadio: () -> Unit,
    onDownload: () -> Unit,
    onDeleteDownload: () -> Unit,
    onAddToQueue: () -> Unit,
    onAddToPlaylist: (Long) -> Unit,
    onCreatePlaylistAndAdd: (String) -> Unit,
    onRemoveFromCurrentPlaylist: (() -> Unit)? = null
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showPlaylistPicker by remember { mutableStateOf(false) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var newPlaylistName by remember { mutableStateOf("") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = PulseSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 24.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ArtworkImage(
                    url = track.thumbnailUrl,
                    contentDescription = track.title,
                    cornerRadius = 10.dp,
                    modifier = Modifier.size(52.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = track.title,
                        color = PulseTextPrimary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = track.artist,
                        color = PulseTextSecondary,
                        fontSize = 13.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            HorizontalDivider(color = PulseDivider)
            Spacer(modifier = Modifier.height(6.dp))

            if (!showPlaylistPicker) {
                SheetActionRow(
                    icon = Icons.Filled.Radio,
                    label = "Play similar songs (Smart Radio)",
                    iconTint = PulseSecondary,
                    onClick = {
                        onStartRadio()
                        onDismiss()
                    }
                )
                SheetActionRow(
                    icon = if (track.isLiked) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                    label = if (track.isLiked) "Remove from Favorites" else "Add to Favorites",
                    iconTint = if (track.isLiked) Color(0xFFEC4899) else PulseTextPrimary,
                    onClick = {
                        onToggleLike()
                        onDismiss()
                    }
                )
                if (!track.isLocal) {
                    if (track.isDownloaded) {
                        SheetActionRow(
                            icon = Icons.Filled.DeleteOutline,
                            label = "Remove downloaded copy",
                            iconTint = PulseTextPrimary,
                            onClick = {
                                onDeleteDownload()
                                onDismiss()
                            }
                        )
                    } else {
                        SheetActionRow(
                            icon = Icons.Filled.Download,
                            label = "Download offline (Music/TunePulse)",
                            iconTint = PulseSecondary,
                            onClick = {
                                onDownload()
                                onDismiss()
                            }
                        )
                    }
                }
                SheetActionRow(
                    icon = Icons.Filled.QueueMusic,
                    label = "Add to queue",
                    onClick = {
                        onAddToQueue()
                        onDismiss()
                    }
                )
                SheetActionRow(
                    icon = Icons.Filled.PlaylistAdd,
                    label = "Add to playlist",
                    onClick = { showPlaylistPicker = true }
                )
                if (onRemoveFromCurrentPlaylist != null) {
                    SheetActionRow(
                        icon = Icons.Filled.PlaylistRemove,
                        label = "Remove from this playlist",
                        iconTint = PulseError,
                        onClick = {
                            onRemoveFromCurrentPlaylist()
                            onDismiss()
                        }
                    )
                }
            } else {
                Text(
                    text = "Add to playlist",
                    color = PulseTextPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
                )
                SheetActionRow(
                    icon = Icons.Filled.Add,
                    label = "Create new playlist",
                    iconTint = PulseSecondary,
                    onClick = { showCreateDialog = true }
                )
                playlists.forEach { playlist ->
                    SheetActionRow(
                        icon = Icons.Filled.PlaylistAdd,
                        label = "${playlist.name} (${playlist.songCount})",
                        onClick = {
                            onAddToPlaylist(playlist.id)
                            onDismiss()
                        }
                    )
                }
            }
        }
    }

    if (showCreateDialog) {
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            containerColor = PulseElevated,
            title = { Text("New Playlist", color = PulseTextPrimary) },
            text = {
                OutlinedTextField(
                    value = newPlaylistName,
                    onValueChange = { newPlaylistName = it },
                    placeholder = { Text("Late night drive") },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (newPlaylistName.isNotBlank()) {
                            onCreatePlaylistAndAdd(newPlaylistName.trim())
                            newPlaylistName = ""
                            showCreateDialog = false
                            onDismiss()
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
private fun SheetActionRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    iconTint: Color = PulseTextPrimary,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(24.dp)
        )
        Spacer(modifier = Modifier.width(16.dp))
        Text(
            text = label,
            color = PulseTextPrimary,
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

