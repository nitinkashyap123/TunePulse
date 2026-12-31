package com.nitinkashyap.spottune.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Lyrics
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.QueueMusic
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import androidx.palette.graphics.Palette
import coil.ImageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import com.nitinkashyap.spottune.data.model.DownloadProgress
import com.nitinkashyap.spottune.data.model.DownloadStatus
import com.nitinkashyap.spottune.data.model.Track
import com.nitinkashyap.spottune.player.PlayerUiState
import com.nitinkashyap.spottune.player.RepeatMode
import com.nitinkashyap.spottune.ui.components.ArtworkImage
import com.nitinkashyap.spottune.ui.theme.PulseAccentWarm
import com.nitinkashyap.spottune.ui.theme.PulseBackground
import com.nitinkashyap.spottune.ui.theme.PulseBlack
import com.nitinkashyap.spottune.ui.theme.PulseElevated
import com.nitinkashyap.spottune.ui.theme.PulseError
import com.nitinkashyap.spottune.ui.theme.PulsePrimary
import com.nitinkashyap.spottune.ui.theme.PulseSecondary
import com.nitinkashyap.spottune.ui.theme.PulseTextPrimary
import com.nitinkashyap.spottune.ui.theme.PulseTextSecondary

private enum class NowPlayingTab { PLAYER, LYRICS, QUEUE }

@Composable
fun NowPlayingScreen(
    state: PlayerUiState,
    isLiked: Boolean,
    isDownloaded: Boolean,
    downloadProgress: DownloadProgress?,
    onDismiss: () -> Unit,
    onPlayPause: () -> Unit,
    onRetry: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSeek: (Long) -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleAutoplay: () -> Unit,
    onStartRadio: () -> Unit,
    onToggleLike: () -> Unit,
    onDownloadClick: () -> Unit,
    onDeleteDownloadClick: () -> Unit,
    onQueueTrackClick: (Track) -> Unit,
    onRemoveFromQueue: (String) -> Unit,
    onMoreClick: () -> Unit
) {
    val track = state.currentTrack ?: return
    val context = LocalContext.current
    var dominantColor by remember { mutableStateOf(Color(0xFF282058)) }
    var activeTab by remember { mutableStateOf(NowPlayingTab.PLAYER) }

    BackHandler(enabled = true) {
        if (activeTab != NowPlayingTab.PLAYER) {
            activeTab = NowPlayingTab.PLAYER
        } else {
            onDismiss()
        }
    }

    LaunchedEffect(track.thumbnailUrl) {
        if (track.thumbnailUrl.isBlank()) {
            dominantColor = Color(0xFF282058)
            return@LaunchedEffect
        }
        val result = runCatching {
            val request = ImageRequest.Builder(context)
                .data(track.thumbnailUrl)
                .allowHardware(false)
                .build()
            (ImageLoader(context).execute(request) as? SuccessResult)?.drawable
        }.getOrNull()
        result?.let { drawable ->
            val bitmap = drawable.toBitmap()
            val palette = Palette.from(bitmap).generate()
            val rgb = palette.getDarkVibrantColor(
                palette.getVibrantColor(
                    palette.getDominantColor(0xFF282058.toInt())
                )
            )
            dominantColor = Color(rgb)
        }
    }

    val animatedBgColor by animateColorAsState(
        targetValue = dominantColor,
        animationSpec = tween(600),
        label = "npBg"
    )

    val artworkScale by animateFloatAsState(
        targetValue = if (state.isPlaying) 1f else 0.92f,
        animationSpec = tween(320),
        label = "artScale"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(PulseBlack)
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        animatedBgColor.copy(alpha = 0.96f),
                        animatedBgColor.copy(alpha = 0.4f),
                        PulseBackground,
                        PulseBlack
                    )
                )
            )

            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {}
            )
            .pointerInput(Unit) {
                detectDragGestures { _, _ -> }
            }
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Filled.KeyboardArrowDown,
                        contentDescription = "Back",
                        tint = PulseTextPrimary,
                        modifier = Modifier.size(32.dp)
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = state.queueSourceLabel,
                        color = PulseSecondary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.4.sp
                    )
                    Text(
                        text = track.artist,
                        color = PulseTextPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = onMoreClick) {
                    Icon(
                        imageVector = Icons.Filled.MoreVert,
                        contentDescription = "Options",
                        tint = PulseTextPrimary
                    )
                }
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                when (activeTab) {
                    NowPlayingTab.PLAYER -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(1f)
                                    .scale(artworkScale)
                                    .shadow(28.dp, RoundedCornerShape(26.dp))
                                    .border(
                                        width = 1.5.dp,
                                        brush = Brush.linearGradient(
                                            listOf(
                                                PulsePrimary.copy(alpha = 0.7f),
                                                PulseSecondary.copy(alpha = 0.5f)
                                            )
                                        ),
                                        shape = RoundedCornerShape(26.dp)
                                    )
                            ) {
                                ArtworkImage(
                                    url = track.thumbnailUrl,
                                    contentDescription = track.title,
                                    cornerRadius = 26.dp,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                    }

                    NowPlayingTab.LYRICS -> LyricsPanel(state = state, onSeek = onSeek)
                    NowPlayingTab.QUEUE -> QueuePanel(
                        queue = state.queue,
                        currentTrackId = track.id,
                        onTrackClick = onQueueTrackClick,
                        onRemoveClick = onRemoveFromQueue
                    )
                }
            }

            if (!state.error.isNullOrBlank()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 4.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(PulseError.copy(alpha = 0.16f))
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = state.error,
                        color = PulseError,
                        fontSize = 12.sp,
                        modifier = Modifier.weight(1f),
                        maxLines = 2
                    )
                    IconButton(onClick = onRetry, modifier = Modifier.size(32.dp)) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = "Retry",
                            tint = PulseError,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = track.title,
                        color = PulseTextPrimary,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        modifier = Modifier.basicMarquee()
                    )
                    Text(
                        text = track.artist,
                        color = PulseTextSecondary,
                        fontSize = 15.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = onToggleLike) {
                    Icon(
                        imageVector = if (isLiked) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                        contentDescription = "Favorite",
                        tint = if (isLiked) Color(0xFFEC4899) else PulseTextPrimary,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (track.isLocal) {
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(PulseAccentWarm.copy(alpha = 0.2f))
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.FolderOpen,
                            contentDescription = null,
                            tint = PulseAccentWarm,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("On Device", color = PulseAccentWarm, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                } else {
                    val dlStatus = when {
                        downloadProgress?.status == DownloadStatus.DOWNLOADING ||
                            downloadProgress?.status == DownloadStatus.QUEUED -> downloadProgress.status
                        isDownloaded || downloadProgress?.status == DownloadStatus.DOWNLOADED -> DownloadStatus.DOWNLOADED
                        else -> DownloadStatus.NONE
                    }
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(
                                if (dlStatus == DownloadStatus.DOWNLOADED) PulseSecondary.copy(alpha = 0.2f)
                                else Color.White.copy(alpha = 0.1f)
                            )
                            .clickable {
                                when (dlStatus) {
                                    DownloadStatus.DOWNLOADED -> onDeleteDownloadClick()
                                    DownloadStatus.NONE, DownloadStatus.FAILED -> onDownloadClick()
                                    else -> Unit
                                }
                            }
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        when (dlStatus) {
                            DownloadStatus.QUEUED -> {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(13.dp),
                                    color = PulseSecondary,
                                    strokeWidth = 2.dp
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text("Preparing", color = PulseTextPrimary, fontSize = 12.sp)
                            }
                            DownloadStatus.DOWNLOADING -> {
                                CircularProgressIndicator(
                                    progress = { downloadProgress?.progress?.coerceIn(0.05f, 1f) ?: 0.2f },
                                    modifier = Modifier.size(13.dp),
                                    color = PulseSecondary,
                                    strokeWidth = 2.dp
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                val pct = ((downloadProgress?.progress ?: 0f) * 100).toInt()
                                Text("$pct%", color = PulseTextPrimary, fontSize = 12.sp)
                            }
                            DownloadStatus.DOWNLOADED -> {
                                Icon(
                                    imageVector = Icons.Filled.CheckCircle,
                                    contentDescription = null,
                                    tint = PulseSecondary,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text("Saved", color = PulseSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            }
                            else -> {
                                Icon(
                                    imageVector = Icons.Filled.Download,
                                    contentDescription = null,
                                    tint = PulseTextPrimary,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text("Save", color = PulseTextPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Brush.horizontalGradient(listOf(PulsePrimary.copy(alpha = 0.65f), PulseSecondary.copy(alpha = 0.5f))))
                        .clickable { onStartRadio() }
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (state.isRadioLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(13.dp),
                            color = Color.White,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Filled.Radio,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(5.dp))
                    Text("Play Similar", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }

                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(
                            if (state.autoplayRadio) PulsePrimary.copy(alpha = 0.28f)
                            else Color.White.copy(alpha = 0.08f)
                        )
                        .clickable(onClick = onToggleAutoplay)
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.AutoAwesome,
                        contentDescription = null,
                        tint = if (state.autoplayRadio) PulseSecondary else PulseTextSecondary,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (state.autoplayRadio) "Auto" else "Manual",
                        color = if (state.autoplayRadio) PulseSecondary else PulseTextSecondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            val duration = state.durationMs.coerceAtLeast(1L)
            var isDragging by remember { mutableStateOf(false) }
            var dragFraction by remember { mutableFloatStateOf(0f) }
            val currentFraction = if (isDragging) dragFraction else (state.positionMs.toFloat() / duration.toFloat()).coerceIn(0f, 1f)

            Column(modifier = Modifier.padding(horizontal = 20.dp)) {
                Slider(
                    value = currentFraction,
                    onValueChange = {
                        isDragging = true
                        dragFraction = it
                    },
                    onValueChangeFinished = {
                        isDragging = false
                        onSeek((dragFraction * duration).toLong())
                    },
                    colors = SliderDefaults.colors(
                        thumbColor = PulseSecondary,
                        activeTrackColor = PulseSecondary,
                        inactiveTrackColor = Color.White.copy(alpha = 0.2f)
                    )
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = formatMs(if (isDragging) (dragFraction * duration).toLong() else state.positionMs),
                        color = PulseTextSecondary,
                        fontSize = 12.sp
                    )
                    Text(
                        text = formatMs(state.durationMs),
                        color = PulseTextSecondary,
                        fontSize = 12.sp
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onToggleShuffle) {
                    Icon(
                        imageVector = Icons.Filled.Shuffle,
                        contentDescription = "Shuffle",
                        tint = if (state.shuffleEnabled) PulseSecondary else PulseTextSecondary,
                        modifier = Modifier.size(24.dp)
                    )
                }
                IconButton(onClick = onPrevious) {
                    Icon(
                        imageVector = Icons.Filled.SkipPrevious,
                        contentDescription = "Previous",
                        tint = PulseTextPrimary,
                        modifier = Modifier.size(38.dp)
                    )
                }
                Box(
                    modifier = Modifier
                        .size(width = 74.dp, height = 62.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(Brush.linearGradient(listOf(PulsePrimary, PulseSecondary)))
                        .clickable(onClick = onPlayPause),
                    contentAlignment = Alignment.Center
                ) {
                    if (state.isBuffering) {
                        CircularProgressIndicator(
                            color = Color.White,
                            strokeWidth = 3.dp,
                            modifier = Modifier.size(28.dp)
                        )
                    } else {
                        Icon(
                            imageVector = if (state.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = if (state.isPlaying) "Pause" else "Play",
                            tint = Color.White,
                            modifier = Modifier.size(36.dp)
                        )
                    }
                }
                IconButton(onClick = onNext) {
                    Icon(
                        imageVector = Icons.Filled.SkipNext,
                        contentDescription = "Next",
                        tint = PulseTextPrimary,
                        modifier = Modifier.size(38.dp)
                    )
                }
                IconButton(onClick = onCycleRepeat) {
                    Icon(
                        imageVector = if (state.repeatMode == RepeatMode.ONE) {
                            Icons.Filled.RepeatOne
                        } else {
                            Icons.Filled.Repeat
                        },
                        contentDescription = "Repeat",
                        tint = if (state.repeatMode != RepeatMode.OFF) PulseSecondary else PulseTextSecondary,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                ModePill(
                    icon = Icons.Filled.Lyrics,
                    label = "Lyrics",
                    selected = activeTab == NowPlayingTab.LYRICS,
                    onClick = {
                        activeTab = if (activeTab == NowPlayingTab.LYRICS) NowPlayingTab.PLAYER else NowPlayingTab.LYRICS
                    }
                )
                ModePill(
                    icon = Icons.Filled.QueueMusic,
                    label = "Queue (${state.queue.size})",
                    selected = activeTab == NowPlayingTab.QUEUE,
                    onClick = {
                        activeTab = if (activeTab == NowPlayingTab.QUEUE) NowPlayingTab.PLAYER else NowPlayingTab.QUEUE
                    }
                )
            }
        }
    }
}

@Composable
private fun ModePill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .background(if (selected) PulseElevated else Color.White.copy(alpha = 0.06f))
            .border(
                1.dp,
                if (selected) PulseSecondary.copy(alpha = 0.7f) else Color.Transparent,
                RoundedCornerShape(16.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (selected) PulseSecondary else PulseTextSecondary,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            color = if (selected) PulseTextPrimary else PulseTextSecondary,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun LyricsPanel(
    state: PlayerUiState,
    onSeek: (Long) -> Unit
) {
    val lyrics = state.lyrics
    val listState = rememberLazyListState()

    val activeIndex = remember(state.positionMs, lyrics.syncedLines) {
        if (lyrics.syncedLines.isEmpty()) -1
        else lyrics.syncedLines.indexOfLast { it.timeMs <= state.positionMs + 200L }.coerceAtLeast(0)
    }

    LaunchedEffect(activeIndex) {
        if (activeIndex >= 0) {
            runCatching { listState.animateScrollToItem((activeIndex - 2).coerceAtLeast(0)) }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 8.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(Color.Black.copy(alpha = 0.4f))
    ) {
        when {
            state.isLoadingLyrics -> {
                CircularProgressIndicator(
                    color = PulseSecondary,
                    modifier = Modifier.align(Alignment.Center)
                )
            }
            lyrics.hasSynced -> {
                LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    itemsIndexed(lyrics.syncedLines) { idx, line ->
                        val isActive = idx == activeIndex
                        Text(
                            text = line.text,
                            color = if (isActive) PulseSecondary else Color.White.copy(alpha = 0.42f),
                            fontSize = if (isActive) 22.sp else 17.sp,
                            fontWeight = if (isActive) FontWeight.ExtraBold else FontWeight.SemiBold,
                            lineHeight = 28.sp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSeek(line.timeMs) }
                        )
                    }
                }
            }
            lyrics.plainLyrics.isNotBlank() -> {
                LazyColumn(contentPadding = PaddingValues(20.dp)) {
                    item {
                        Text(
                            text = lyrics.plainLyrics,
                            color = PulseTextPrimary.copy(alpha = 0.9f),
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Medium,
                            lineHeight = 28.sp
                        )
                    }
                }
            }
            else -> {
                Text(
                    text = "No lyrics found for this track yet.",
                    color = PulseTextSecondary,
                    fontSize = 15.sp,
                    modifier = Modifier.align(Alignment.Center)
                )
            }
        }
    }
}

@Composable
private fun QueuePanel(
    queue: List<Track>,
    currentTrackId: String,
    onTrackClick: (Track) -> Unit,
    onRemoveClick: (String) -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(Color.Black.copy(alpha = 0.4f)),
        contentPadding = PaddingValues(vertical = 12.dp)
    ) {
        item {
            Text(
                text = "Up Next",
                color = PulseTextPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )
        }
        itemsIndexed(queue, key = { idx, t -> "${t.id}_$idx" }) { _, item ->
            val isCurrent = item.id == currentTrackId
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(if (isCurrent) PulseElevated.copy(alpha = 0.7f) else Color.Transparent)
                    .clickable { onTrackClick(item) }
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ArtworkImage(
                    url = item.thumbnailUrl,
                    contentDescription = item.title,
                    cornerRadius = 8.dp,
                    modifier = Modifier.size(44.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.title,
                        color = if (isCurrent) PulseSecondary else PulseTextPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = item.artist,
                        color = PulseTextSecondary,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (!isCurrent) {
                    IconButton(
                        onClick = { onRemoveClick(item.id) },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Remove from queue",
                            tint = PulseTextSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

private fun formatMs(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val min = totalSec / 60L
    val sec = totalSec % 60L
    return "%d:%02d".format(min, sec)
}

