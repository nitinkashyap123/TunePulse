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
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nitinkashyap.spottune.data.model.HomeSection
import com.nitinkashyap.spottune.data.model.Track
import com.nitinkashyap.spottune.ui.components.FilterChipPill
import com.nitinkashyap.spottune.ui.components.HomeQuickCard
import com.nitinkashyap.spottune.ui.components.HorizontalTrackShelf
import com.nitinkashyap.spottune.ui.theme.DownloadsGradientEnd
import com.nitinkashyap.spottune.ui.theme.DownloadsGradientStart
import com.nitinkashyap.spottune.ui.theme.LikedGradientEnd
import com.nitinkashyap.spottune.ui.theme.LikedGradientStart
import com.nitinkashyap.spottune.ui.theme.LocalGradientEnd
import com.nitinkashyap.spottune.ui.theme.LocalGradientStart
import com.nitinkashyap.spottune.ui.theme.PulseBackground
import com.nitinkashyap.spottune.ui.theme.PulseBorder
import com.nitinkashyap.spottune.ui.theme.PulsePrimary
import com.nitinkashyap.spottune.ui.theme.PulseSecondary
import com.nitinkashyap.spottune.ui.theme.PulseSurface
import com.nitinkashyap.spottune.ui.theme.PulseTextPrimary
import com.nitinkashyap.spottune.ui.theme.PulseTextSecondary
import com.nitinkashyap.spottune.ui.theme.RadioGradientEnd
import com.nitinkashyap.spottune.ui.theme.RadioGradientStart
import java.util.Calendar

@Composable
fun HomeScreen(
    sections: List<HomeSection>,
    recentlyPlayed: List<Track>,
    likedSongs: List<Track>,
    downloadedSongs: List<Track>,
    localSongsCount: Int,
    currentTrack: Track?,
    isLoading: Boolean,
    errorMessage: String?,
    onRefresh: () -> Unit,
    onTrackClick: (Track, List<Track>) -> Unit,
    onStartRadio: (Track) -> Unit,
    onOpenFavorites: () -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenLocalMusic: () -> Unit,
    bottomContentPadding: Dp
) {
    var selectedFilter by remember { mutableStateOf("Discover") }
    val greeting = remember {
        when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
            in 5..11 -> "Rise & listen"
            in 12..17 -> "Your afternoon sound"
            else -> "Evening vibes"
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF1A1740),
                        PulseBackground,
                        PulseBackground
                    ),
                    endY = 760f
                )
            )
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
            contentPadding = PaddingValues(bottom = bottomContentPadding + 24.dp)
        ) {

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 8.dp, top = 16.dp, bottom = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                Brush.linearGradient(listOf(PulsePrimary, PulseSecondary))
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.GraphicEq,
                            contentDescription = "TunePulse",
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "TunePulse",
                            color = PulseSecondary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.2.sp
                        )
                        Text(
                            text = greeting,
                            style = MaterialTheme.typography.headlineMedium
                        )
                    }
                    IconButton(onClick = onRefresh) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = "Refresh",
                            tint = PulseTextPrimary
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("Discover", "Downloads", "Device").forEach { filter ->
                        FilterChipPill(
                            text = filter,
                            selected = selectedFilter == filter,
                            onClick = {
                                if (filter == "Device") onOpenLocalMusic()
                                else selectedFilter = filter
                            }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
            }

            val radioSeed = currentTrack ?: recentlyPlayed.firstOrNull() ?: sections.firstOrNull()?.tracks?.firstOrNull()
            if (radioSeed != null && selectedFilter == "Discover") {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(
                                Brush.horizontalGradient(
                                    listOf(RadioGradientStart.copy(alpha = 0.85f), RadioGradientEnd.copy(alpha = 0.72f))
                                )
                            )
                            .clickable { onStartRadio(radioSeed) }
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color.White.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Radio,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Smart Mix Radio",
                                color = Color.White,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = "Play fresh songs inspired by \"${radioSeed.title}\"",
                                color = Color.White.copy(alpha = 0.88f),
                                fontSize = 12.sp,
                                maxLines = 1
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                }
            }

            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        HomeQuickCard(
                            title = "Favorites (${likedSongs.size})",
                            thumbnailUrl = "",
                            onClick = onOpenFavorites,
                            modifier = Modifier.weight(1f),
                            fallbackIcon = {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.linearGradient(listOf(LikedGradientStart, LikedGradientEnd))
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Favorite,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                        )
                        HomeQuickCard(
                            title = "Downloads (${downloadedSongs.size})",
                            thumbnailUrl = "",
                            onClick = onOpenDownloads,
                            modifier = Modifier.weight(1f),
                            fallbackIcon = {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.linearGradient(listOf(DownloadsGradientStart, DownloadsGradientEnd))
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.DownloadDone,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        HomeQuickCard(
                            title = "Local Music ($localSongsCount)",
                            thumbnailUrl = "",
                            onClick = onOpenLocalMusic,
                            modifier = Modifier.weight(1f),
                            fallbackIcon = {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.linearGradient(listOf(LocalGradientStart, LocalGradientEnd))
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.FolderOpen,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                        )
                        val recentTop = recentlyPlayed.firstOrNull()
                        if (recentTop != null) {
                            HomeQuickCard(
                                title = recentTop.title,
                                thumbnailUrl = recentTop.thumbnailUrl,
                                isPlaying = recentTop.id == currentTrack?.id,
                                onClick = { onTrackClick(recentTop, recentlyPlayed) },
                                modifier = Modifier.weight(1f)
                            )
                        } else {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
                Spacer(modifier = Modifier.height(24.dp))
            }

            if (selectedFilter == "Downloads") {
                item {
                    if (downloadedSongs.isEmpty()) {
                        EmptyStateCard(
                            icon = Icons.Filled.DownloadDone,
                            title = "No offline downloads yet",
                            subtitle = "Tap download on any song to play offline and save to Music/TunePulse."
                        )
                    } else {
                        HorizontalTrackShelf(
                            title = "Offline Vault",
                            subtitle = "Ready without internet",
                            tracks = downloadedSongs,
                            currentTrackId = currentTrack?.id,
                            onTrackClick = onTrackClick
                        )
                    }
                }
            } else {
                if (recentlyPlayed.isNotEmpty()) {
                    item {
                        HorizontalTrackShelf(
                            title = "Jump Back In",
                            subtitle = "Recently played",
                            tracks = recentlyPlayed.take(12),
                            currentTrackId = currentTrack?.id,
                            onTrackClick = onTrackClick,
                            onRadioClick = onStartRadio
                        )
                        Spacer(modifier = Modifier.height(24.dp))
                    }
                }

                when {
                    isLoading && sections.isEmpty() -> {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(220.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    CircularProgressIndicator(color = PulseSecondary)
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Text(
                                        text = "Loading fresh music...",
                                        color = PulseTextSecondary,
                                        fontSize = 13.sp
                                    )
                                }
                            }
                        }
                    }
                    !errorMessage.isNullOrBlank() && sections.isEmpty() -> {
                        item {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 24.dp, vertical = 20.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(PulseSurface)
                                    .border(1.dp, PulseBorder, RoundedCornerShape(16.dp))
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = errorMessage,
                                    color = PulseTextPrimary,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Button(
                                    onClick = onRefresh,
                                    colors = ButtonDefaults.buttonColors(containerColor = PulsePrimary)
                                ) {
                                    Text("Retry", color = Color.White)
                                }
                            }
                        }
                    }
                    else -> {
                        items(sections, key = { it.title }) { section ->
                            HorizontalTrackShelf(
                                title = section.title,
                                subtitle = section.subtitle,
                                tracks = section.tracks,
                                currentTrackId = currentTrack?.id,
                                onTrackClick = onTrackClick,
                                onRadioClick = onStartRadio
                            )
                            Spacer(modifier = Modifier.height(24.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyStateCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 20.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(PulseSurface)
            .border(1.dp, PulseBorder, RoundedCornerShape(18.dp))
            .padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = PulseSecondary,
            modifier = Modifier.size(44.dp)
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(title, color = PulseTextPrimary, fontWeight = FontWeight.Bold, fontSize = 17.sp)
        Spacer(modifier = Modifier.height(4.dp))
        Text(subtitle, color = PulseTextSecondary, fontSize = 13.sp)
    }
}

