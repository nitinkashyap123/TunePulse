package com.nitinkashyap.spottune.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.SubcomposeAsyncImage
import com.nitinkashyap.spottune.data.model.DownloadProgress
import com.nitinkashyap.spottune.data.model.DownloadStatus
import com.nitinkashyap.spottune.data.model.Track
import com.nitinkashyap.spottune.ui.theme.PulseAccentWarm
import com.nitinkashyap.spottune.ui.theme.PulseBlack
import com.nitinkashyap.spottune.ui.theme.PulseBorder
import com.nitinkashyap.spottune.ui.theme.PulseChipInactive
import com.nitinkashyap.spottune.ui.theme.PulseElevated
import com.nitinkashyap.spottune.ui.theme.PulsePrimary
import com.nitinkashyap.spottune.ui.theme.PulseSecondary
import com.nitinkashyap.spottune.ui.theme.PulseSurface
import com.nitinkashyap.spottune.ui.theme.PulseTextPrimary
import com.nitinkashyap.spottune.ui.theme.PulseTextSecondary

@Composable
fun ArtworkImage(
    url: String,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 10.dp
) {
    SubcomposeAsyncImage(
        model = url,
        contentDescription = contentDescription,
        contentScale = ContentScale.Crop,
        modifier = modifier
            .clip(RoundedCornerShape(cornerRadius))
            .background(PulseElevated),
        loading = {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(PulseElevated),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.MusicNote,
                    contentDescription = null,
                    tint = PulseTextSecondary.copy(alpha = 0.4f),
                    modifier = Modifier.size(24.dp)
                )
            }
        },
        error = {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.linearGradient(
                            listOf(PulsePrimary.copy(alpha = 0.25f), PulseElevated)
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.MusicNote,
                    contentDescription = null,
                    tint = PulseSecondary.copy(alpha = 0.85f),
                    modifier = Modifier.size(26.dp)
                )
            }
        }
    )
}

@Composable
fun FilterChipPill(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bgBrush = if (selected) {
        Brush.horizontalGradient(listOf(PulsePrimary, PulseSecondary))
    } else {
        Brush.horizontalGradient(listOf(PulseChipInactive, PulseChipInactive))
    }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(bgBrush)
            .border(
                width = 1.dp,
                color = if (selected) Color.Transparent else PulseBorder,
                shape = RoundedCornerShape(14.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = if (selected) Color.White else PulseTextPrimary,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
    }
}

@Composable
fun HomeQuickCard(
    title: String,
    thumbnailUrl: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isPlaying: Boolean = false,
    fallbackIcon: @Composable (() -> Unit)? = null
) {
    Row(
        modifier = modifier
            .height(60.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(PulseSurface)
            .border(
                width = 1.dp,
                color = if (isPlaying) PulseSecondary.copy(alpha = 0.7f) else PulseBorder.copy(alpha = 0.6f),
                shape = RoundedCornerShape(14.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (thumbnailUrl.isNotBlank()) {
            ArtworkImage(
                url = thumbnailUrl,
                contentDescription = title,
                cornerRadius = 10.dp,
                modifier = Modifier.size(48.dp)
            )
        } else if (fallbackIcon != null) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                fallbackIcon()
            }
        }
        Text(
            text = title,
            color = if (isPlaying) PulseSecondary else PulseTextPrimary,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            lineHeight = 16.sp,
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 10.dp)
        )
    }
}

@Composable
fun HorizontalTrackShelf(
    title: String,
    subtitle: String = "",
    tracks: List<Track>,
    currentTrackId: String?,
    onTrackClick: (Track, List<Track>) -> Unit,
    onRadioClick: ((Track) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(horizontal = 16.dp)) {
            if (subtitle.isNotBlank()) {
                Text(
                    text = subtitle.uppercase(),
                    color = PulseSecondary,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.3.sp
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(tracks, key = { it.id }) { track ->
                val isCurrent = track.id == currentTrackId
                Column(
                    modifier = Modifier
                        .width(152.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(PulseSurface)
                        .border(1.dp, PulseBorder.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                        .clickable { onTrackClick(track, tracks) }
                        .padding(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(136.dp)
                    ) {
                        ArtworkImage(
                            url = track.thumbnailUrl,
                            contentDescription = track.title,
                            cornerRadius = 10.dp,
                            modifier = Modifier.fillMaxSize()
                        )
                        if (isCurrent) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(6.dp)
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        Brush.horizontalGradient(listOf(PulsePrimary, PulseSecondary))
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.PlayArrow,
                                    contentDescription = "Playing",
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        } else if (track.isDownloaded) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(6.dp)
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(PulseBlack.copy(alpha = 0.75f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.DownloadDone,
                                    contentDescription = "Downloaded",
                                    tint = PulseSecondary,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        } else if (onRadioClick != null) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(6.dp)
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(PulseBlack.copy(alpha = 0.65f))
                                    .clickable { onRadioClick(track) },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Radio,
                                    contentDescription = "Start radio",
                                    tint = PulseSecondary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = track.title,
                        color = if (isCurrent) PulseSecondary else PulseTextPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = track.artist,
                        color = PulseTextSecondary,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun DownloadActionButton(
    isLocal: Boolean,
    isDownloaded: Boolean,
    progress: DownloadProgress?,
    onDownloadClick: () -> Unit,
    onDeleteClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (isLocal) {
        Box(
            modifier = modifier.size(40.dp),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Filled.FolderOpen,
                contentDescription = "On device",
                tint = PulseAccentWarm.copy(alpha = 0.85f),
                modifier = Modifier.size(19.dp)
            )
        }
        return
    }

    val status = when {
        progress?.status == DownloadStatus.DOWNLOADING || progress?.status == DownloadStatus.QUEUED ->
            progress.status
        isDownloaded || progress?.status == DownloadStatus.DOWNLOADED ->
            DownloadStatus.DOWNLOADED
        else -> DownloadStatus.NONE
    }

    IconButton(
        onClick = {
            if (status == DownloadStatus.DOWNLOADED) onDeleteClick()
            else if (status == DownloadStatus.NONE || status == DownloadStatus.FAILED) onDownloadClick()
        },
        modifier = modifier.size(40.dp)
    ) {
        when (status) {
            DownloadStatus.QUEUED -> {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    color = PulseSecondary,
                    strokeWidth = 2.dp
                )
            }
            DownloadStatus.DOWNLOADING -> {
                CircularProgressIndicator(
                    progress = { progress?.progress?.coerceIn(0.05f, 1f) ?: 0.2f },
                    modifier = Modifier.size(22.dp),
                    color = PulseSecondary,
                    trackColor = PulseElevated,
                    strokeWidth = 2.5.dp
                )
            }
            DownloadStatus.DOWNLOADED -> {
                Icon(
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = "Downloaded",
                    tint = PulseSecondary,
                    modifier = Modifier.size(22.dp)
                )
            }
            else -> {
                Icon(
                    imageVector = Icons.Filled.Download,
                    contentDescription = "Download song",
                    tint = PulseTextSecondary,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

@Composable
fun TrackRow(
    track: Track,
    isCurrent: Boolean,
    downloadProgress: DownloadProgress?,
    onClick: () -> Unit,
    onDownloadClick: () -> Unit,
    onDeleteDownloadClick: () -> Unit,
    onMoreClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (isCurrent) PulseElevated.copy(alpha = 0.85f) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ArtworkImage(
            url = track.thumbnailUrl,
            contentDescription = track.title,
            cornerRadius = 10.dp,
            modifier = Modifier.size(50.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = track.title,
                color = if (isCurrent) PulseSecondary else PulseTextPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (track.isDownloaded || downloadProgress?.status == DownloadStatus.DOWNLOADED) {
                    Icon(
                        imageVector = Icons.Filled.DownloadDone,
                        contentDescription = "Offline",
                        tint = PulseSecondary,
                        modifier = Modifier
                            .size(14.dp)
                            .padding(end = 3.dp)
                    )
                }
                val meta = buildString {
                    append(track.artist)
                    if (track.formattedDuration.isNotBlank()) {
                        append(" • ")
                        append(track.formattedDuration)
                    }
                }
                Text(
                    text = meta,
                    color = PulseTextSecondary,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        DownloadActionButton(
            isLocal = track.isLocal,
            isDownloaded = track.isDownloaded,
            progress = downloadProgress,
            onDownloadClick = onDownloadClick,
            onDeleteClick = onDeleteDownloadClick
        )
        IconButton(onClick = onMoreClick, modifier = Modifier.size(36.dp)) {
            Icon(
                imageVector = Icons.Filled.MoreVert,
                contentDescription = "More options",
                tint = PulseTextSecondary,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
fun MiniPlayerBar(
    track: Track,
    isPlaying: Boolean,
    isBuffering: Boolean,
    progressFraction: Float,
    isLiked: Boolean,
    onBarClick: () -> Unit,
    onLikeClick: () -> Unit,
    onPlayPauseClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(
                Brush.horizontalGradient(
                    colors = listOf(Color(0xFF1E2438), Color(0xFF192234))
                )
            )
            .border(1.dp, PulsePrimary.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
            .clickable(onClick = onBarClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ArtworkImage(
                url = track.thumbnailUrl,
                contentDescription = track.title,
                cornerRadius = 10.dp,
                modifier = Modifier.size(44.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = track.title,
                    color = PulseTextPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    modifier = Modifier.basicMarquee()
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (track.isLocal) {
                        Icon(
                            imageVector = Icons.Filled.FolderOpen,
                            contentDescription = "Local",
                            tint = PulseAccentWarm,
                            modifier = Modifier
                                .size(13.dp)
                                .padding(end = 3.dp)
                        )
                    } else if (track.isDownloaded) {
                        Icon(
                            imageVector = Icons.Filled.DownloadDone,
                            contentDescription = "Offline",
                            tint = PulseSecondary,
                            modifier = Modifier
                                .size(13.dp)
                                .padding(end = 3.dp)
                        )
                    }
                    Text(
                        text = track.artist,
                        color = PulseTextSecondary,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            IconButton(onClick = onLikeClick, modifier = Modifier.size(38.dp)) {
                Icon(
                    imageVector = if (isLiked) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                    contentDescription = "Like",
                    tint = if (isLiked) Color(0xFFEC4899) else PulseTextPrimary,
                    modifier = Modifier.size(21.dp)
                )
            }
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        Brush.horizontalGradient(listOf(PulsePrimary, PulseSecondary))
                    )
                    .clickable(onClick = onPlayPauseClick),
                contentAlignment = Alignment.Center
            ) {
                if (isBuffering) {
                    CircularProgressIndicator(
                        color = Color.White,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(18.dp)
                    )
                } else {
                    Icon(
                        imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = if (isPlaying) "Pause" else "Play",
                        tint = Color.White,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }
        LinearProgressIndicator(
            progress = { progressFraction.coerceIn(0f, 1f) },
            modifier = Modifier
                .fillMaxWidth()
                .height(3.dp),
            color = PulseSecondary,
            trackColor = Color.White.copy(alpha = 0.1f)
        )
    }
}

enum class BottomTab(val route: String, val label: String) {
    HOME("home", "Discover"),
    SEARCH("search", "Search"),
    LIBRARY("library", "Library")
}

@Composable
fun FloatingBottomDock(
    currentRoute: String?,
    onTabSelected: (BottomTab) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(28.dp))
                .background(PulseSurface.copy(alpha = 0.96f))
                .border(1.dp, PulseBorder, RoundedCornerShape(28.dp))
                .padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            BottomTab.entries.forEach { tab ->
                val selected = currentRoute == tab.route ||
                    (tab == BottomTab.LIBRARY && currentRoute?.startsWith("playlist") == true)
                val icon = when (tab) {
                    BottomTab.HOME -> if (selected) Icons.Filled.Explore else Icons.Outlined.Home
                    BottomTab.SEARCH -> if (selected) Icons.Filled.Search else Icons.Outlined.Search
                    BottomTab.LIBRARY -> if (selected) Icons.Filled.LibraryMusic else Icons.Outlined.LibraryMusic
                }
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(
                            if (selected) {
                                Brush.horizontalGradient(
                                    listOf(PulsePrimary.copy(alpha = 0.3f), PulseSecondary.copy(alpha = 0.22f))
                                )
                            } else {
                                Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent))
                            }
                        )
                        .clickable { onTabSelected(tab) }
                        .padding(horizontal = if (selected) 18.dp else 14.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = tab.label,
                        tint = if (selected) PulseSecondary else PulseTextSecondary,
                        modifier = Modifier.size(22.dp)
                    )
                    if (selected) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = tab.label,
                            color = PulseTextPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

