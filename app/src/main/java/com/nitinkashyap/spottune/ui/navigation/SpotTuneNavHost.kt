package com.nitinkashyap.spottune.ui.navigation

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.nitinkashyap.spottune.data.model.DownloadStatus
import com.nitinkashyap.spottune.data.model.HomeSection
import com.nitinkashyap.spottune.data.model.Track
import com.nitinkashyap.spottune.data.repository.MusicRepository
import com.nitinkashyap.spottune.data.update.AppUpdateManager
import com.nitinkashyap.spottune.player.PlayerController
import com.nitinkashyap.spottune.ui.components.BottomTab
import com.nitinkashyap.spottune.ui.components.FloatingBottomDock
import com.nitinkashyap.spottune.ui.components.MiniPlayerBar
import com.nitinkashyap.spottune.ui.components.TrackOptionsBottomSheet
import com.nitinkashyap.spottune.ui.components.UpdateAvailableDialog
import com.nitinkashyap.spottune.ui.screens.HomeScreen
import com.nitinkashyap.spottune.ui.screens.LibraryScreen
import com.nitinkashyap.spottune.ui.screens.NowPlayingScreen
import com.nitinkashyap.spottune.ui.screens.PlaylistDetailScreen
import com.nitinkashyap.spottune.ui.screens.SearchScreen
import com.nitinkashyap.spottune.ui.theme.DownloadsGradientStart
import com.nitinkashyap.spottune.ui.theme.LikedGradientStart
import com.nitinkashyap.spottune.ui.theme.LocalGradientStart
import com.nitinkashyap.spottune.ui.theme.PulseBackground
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch

@Composable
fun SpotTuneNavHost(
    repository: MusicRepository,
    playerController: PlayerController,
    updateManager: AppUpdateManager
) {
    val context = LocalContext.current
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val playerState by playerController.state.collectAsState()
    val updateState by updateManager.state.collectAsState()
    val downloadProgressMap by repository.downloadProgressMap.collectAsState()
    val likedSongs by repository.likedSongs.collectAsState(initial = emptyList())
    val downloadedSongs by repository.downloadedSongs.collectAsState(initial = emptyList())
    val recentlyPlayed by repository.recentlyPlayed.collectAsState(initial = emptyList())
    val playlists by repository.playlists.collectAsState(initial = emptyList())
    val searchHistory by repository.searchHistory.collectAsState(initial = emptyList())

    val audioPermission = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.READ_MEDIA_AUDIO
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }
    }
    var hasAudioPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, audioPermission) == PackageManager.PERMISSION_GRANTED
        )
    }
    var localSongs by remember { mutableStateOf<List<Track>>(emptyList()) }

    fun scanLocalMusic() {
        if (!hasAudioPermission) return
        scope.launch {
            localSongs = runCatching { repository.getLocalMusic() }.getOrDefault(emptyList())
        }
    }

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasAudioPermission = granted
        if (granted) scanLocalMusic()
    }

    LaunchedEffect(hasAudioPermission) {
        if (hasAudioPermission) scanLocalMusic()
    }

    var homeSections by remember { mutableStateOf<List<HomeSection>>(emptyList()) }
    var isLoadingHome by remember { mutableStateOf(false) }
    var homeError by remember { mutableStateOf<String?>(null) }

    fun loadHome() {
        scope.launch {
            isLoadingHome = true
            homeError = null
            val loaded = runCatching { repository.getHomeSections() }.getOrNull()
            if (loaded.isNullOrEmpty()) {
                homeError = "Couldn't load music feed. Check your internet connection."
            } else {
                homeSections = loaded
            }
            isLoadingHome = false
        }
    }

    LaunchedEffect(Unit) {
        loadHome()
        updateManager.checkForUpdates(manual = false)
    }

    LaunchedEffect(updateState.statusMessage, updateState.errorMessage) {
        val msg = updateState.statusMessage ?: updateState.errorMessage
        if (!msg.isNullOrBlank() && !updateState.showDialog) {
            snackbarHostState.showSnackbar(msg)
            updateManager.clearStatusMessage()
        }
    }

    var searchQuery by remember { mutableStateOf("") }
    var searchResults by remember { mutableStateOf<List<Track>>(emptyList()) }
    var isSearching by remember { mutableStateOf(false) }
    var searchError by remember { mutableStateOf<String?>(null) }

    fun runSearch(query: String) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) {
            searchResults = emptyList()
            searchError = null
            return
        }
        scope.launch {
            isSearching = true
            searchError = null
            val fetched = runCatching { repository.searchSongs(trimmed) }.getOrNull()
            if (fetched == null) {
                searchError = "Search failed. Please check your connection and try again."
            } else {
                searchResults = fetched
                if (fetched.isEmpty()) {
                    searchError = "No songs found for \"$trimmed\"."
                }
            }
            isSearching = false
        }
    }

    LaunchedEffect(searchQuery) {
        val q = searchQuery.trim()
        if (q.length >= 3) {
            delay(650L)
            runSearch(q)
        }
    }

    var optionsTrack by remember { mutableStateOf<Track?>(null) }
    var optionsPlaylistId by remember { mutableStateOf<Long?>(null) }

    val currentTrack = playerState.currentTrack
    val currentTrackDb by remember(currentTrack?.id) {
        if (currentTrack != null) repository.observeSong(currentTrack.id) else flowOf(null)
    }.collectAsState(initial = null)
    val isCurrentLiked = currentTrackDb?.isLiked ?: currentTrack?.isLiked ?: false
    val isCurrentDownloaded = currentTrackDb?.isDownloaded ?: currentTrack?.isDownloaded ?: false

    val likedIds = remember(likedSongs) { likedSongs.map { it.id }.toSet() }
    val downloadedIds = remember(downloadedSongs) { downloadedSongs.map { it.id }.toSet() }

    val bottomPadding = if (currentTrack != null) 148.dp else 84.dp

    var lastBackPressMs by remember { mutableLongStateOf(0L) }
    BackHandler(enabled = optionsTrack != null) {
        optionsTrack = null
        optionsPlaylistId = null
    }
    BackHandler(
        enabled = !playerState.showNowPlaying && optionsTrack == null && currentRoute == BottomTab.HOME.route
    ) {
        val now = System.currentTimeMillis()
        if (now - lastBackPressMs < 2000L) {
            (context as? android.app.Activity)?.finish()
        } else {
            lastBackPressMs = now
            Toast.makeText(context, "Press back again to exit TunePulse", Toast.LENGTH_SHORT).show()
        }
    }

    fun handleDownload(track: Track) {
        if (track.isLocal) return
        repository.downloadSong(track)
        scope.launch {
            snackbarHostState.showSnackbar("Downloading \"${track.title}\" to Music/TunePulse")
        }
    }

    fun handleDeleteDownload(trackId: String) {
        repository.deleteDownload(trackId)
        scope.launch {
            snackbarHostState.showSnackbar("Removed downloaded copy")
        }
    }

    fun handleToggleLike(track: Track) {
        scope.launch {
            val liked = repository.toggleLike(track)
            if (currentTrack?.id == track.id) {
                playerController.setCurrentTrackLiked(liked)
            }
            snackbarHostState.showSnackbar(
                if (liked) "Added to Favorites" else "Removed from Favorites"
            )
        }
    }

    fun handleStartRadio(track: Track) {
        playerController.startRadioFrom(track, openFullPlayer = true)
        scope.launch {
            snackbarHostState.showSnackbar("Starting Smart Radio from \"${track.title}\"")
        }
    }

    Scaffold(
        containerColor = PulseBackground,
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.padding(bottom = bottomPadding)
            )
        }
    ) { _ ->
        Box(modifier = Modifier.fillMaxSize()) {
            NavHost(
                navController = navController,
                startDestination = BottomTab.HOME.route,
                modifier = Modifier.fillMaxSize()
            ) {
                composable(BottomTab.HOME.route) {
                    HomeScreen(
                        sections = homeSections,
                        recentlyPlayed = recentlyPlayed,
                        likedSongs = likedSongs,
                        downloadedSongs = downloadedSongs,
                        localSongsCount = localSongs.size,
                        currentTrack = currentTrack,
                        isLoading = isLoadingHome,
                        errorMessage = homeError,
                        onRefresh = { loadHome() },
                        onTrackClick = { track, queue ->
                            playerController.playTrack(track, queue)
                        },
                        onStartRadio = { handleStartRadio(it) },
                        onOpenFavorites = { navController.navigate("playlist/liked") },
                        onOpenDownloads = { navController.navigate("playlist/downloads") },
                        onOpenLocalMusic = { navController.navigate("playlist/local") },
                        bottomContentPadding = bottomPadding
                    )
                }

                composable(BottomTab.SEARCH.route) {
                    val enrichedResults = remember(searchResults, likedIds, downloadedIds) {
                        searchResults.map { t ->
                            t.copy(
                                isLiked = t.id in likedIds,
                                downloadStatus = if (t.id in downloadedIds) {
                                    DownloadStatus.DOWNLOADED
                                } else {
                                    t.downloadStatus
                                },
                                localFilePath = if (t.id in downloadedIds) "local" else t.localFilePath
                            )
                        }
                    }
                    SearchScreen(
                        query = searchQuery,
                        results = enrichedResults,
                        searchHistory = searchHistory,
                        isSearching = isSearching,
                        errorMessage = searchError,
                        currentTrackId = currentTrack?.id,
                        downloadProgressMap = downloadProgressMap,
                        onQueryChange = {
                            searchQuery = it
                            if (it.isBlank()) {
                                searchResults = emptyList()
                                searchError = null
                            }
                        },
                        onSearchSubmit = { runSearch(it) },
                        onDeleteHistoryItem = { q ->
                            scope.launch { repository.deleteSearchQuery(q) }
                        },
                        onClearHistory = {
                            scope.launch { repository.clearSearchHistory() }
                        },
                        onTrackClick = { track, queue ->
                            playerController.playTrack(track, queue)
                        },
                        onDownloadClick = { handleDownload(it) },
                        onDeleteDownloadClick = { handleDeleteDownload(it) },
                        onMoreClick = {
                            optionsTrack = it
                            optionsPlaylistId = null
                        },
                        bottomContentPadding = bottomPadding
                    )
                }

                composable(BottomTab.LIBRARY.route) {
                    LibraryScreen(
                        likedSongs = likedSongs,
                        downloadedSongs = downloadedSongs,
                        localSongsCount = localSongs.size,
                        playlists = playlists,
                        onOpenFavorites = { navController.navigate("playlist/liked") },
                        onOpenDownloads = { navController.navigate("playlist/downloads") },
                        onOpenLocalMusic = { navController.navigate("playlist/local") },
                        onOpenPlaylist = { id -> navController.navigate("playlist/$id") },
                        onCreatePlaylist = { name ->
                            scope.launch {
                                repository.createPlaylist(name)
                                snackbarHostState.showSnackbar("Created playlist \"$name\"")
                            }
                        },
                        onCheckForUpdates = { updateManager.checkForUpdates(manual = true) },
                        bottomContentPadding = bottomPadding
                    )
                }

                composable("playlist/local") {
                    LaunchedEffect(hasAudioPermission) {
                        if (hasAudioPermission) scanLocalMusic()
                    }
                    val enrichedLocal = remember(localSongs, likedIds) {
                        localSongs.map { it.copy(isLiked = it.id in likedIds) }
                    }
                    PlaylistDetailScreen(
                        title = "Local Music",
                        subtitle = if (hasAudioPermission) {
                            "${enrichedLocal.size} audio files on this device"
                        } else {
                            "Permission required to read phone audio"
                        },
                        headerColor = LocalGradientStart,
                        tracks = enrichedLocal,
                        currentTrackId = currentTrack?.id,
                        downloadProgressMap = downloadProgressMap,
                        showDownloadAll = false,
                        isLocalScreen = true,
                        needsAudioPermission = !hasAudioPermission,
                        onRequestAudioPermission = {
                            audioPermissionLauncher.launch(audioPermission)
                        },
                        onRescanLocal = { scanLocalMusic() },
                        onBack = { navController.popBackStack() },
                        onPlayAll = { shuffle ->
                            if (enrichedLocal.isNotEmpty()) {
                                val list = if (shuffle) enrichedLocal.shuffled() else enrichedLocal
                                playerController.playTrack(
                                    list.first(),
                                    list,
                                    openFullPlayer = true,
                                    sourceLabel = "LOCAL DEVICE"
                                )
                            }
                        },
                        onDownloadAll = {},
                        onTrackClick = { track, queue ->
                            playerController.playTrack(track, queue, sourceLabel = "LOCAL DEVICE")
                        },
                        onDownloadClick = {},
                        onDeleteDownloadClick = {},
                        onMoreClick = {
                            optionsTrack = it
                            optionsPlaylistId = null
                        },
                        bottomContentPadding = bottomPadding
                    )
                }

                composable("playlist/liked") {
                    PlaylistDetailScreen(
                        title = "Favorites",
                        subtitle = "${likedSongs.size} saved tracks",
                        headerColor = LikedGradientStart,
                        tracks = likedSongs,
                        currentTrackId = currentTrack?.id,
                        downloadProgressMap = downloadProgressMap,
                        onBack = { navController.popBackStack() },
                        onPlayAll = { shuffle ->
                            if (likedSongs.isNotEmpty()) {
                                val list = if (shuffle) likedSongs.shuffled() else likedSongs
                                playerController.playTrack(
                                    list.first(),
                                    list,
                                    openFullPlayer = true,
                                    sourceLabel = "FAVORITES"
                                )
                            }
                        },
                        onDownloadAll = {
                            likedSongs.filterNot { it.isDownloaded || it.isLocal }.forEach { handleDownload(it) }
                        },
                        onTrackClick = { track, queue ->
                            playerController.playTrack(track, queue, sourceLabel = "FAVORITES")
                        },
                        onDownloadClick = { handleDownload(it) },
                        onDeleteDownloadClick = { handleDeleteDownload(it) },
                        onMoreClick = {
                            optionsTrack = it
                            optionsPlaylistId = null
                        },
                        bottomContentPadding = bottomPadding
                    )
                }

                composable("playlist/downloads") {
                    val totalMb = "%.1f MB".format(downloadedSongs.sumOf { it.fileSizeBytes } / (1024f * 1024f))
                    PlaylistDetailScreen(
                        title = "Downloaded Songs",
                        subtitle = "${downloadedSongs.size} offline songs • $totalMb • Music/TunePulse",
                        headerColor = DownloadsGradientStart,
                        tracks = downloadedSongs,
                        currentTrackId = currentTrack?.id,
                        downloadProgressMap = downloadProgressMap,
                        showDownloadAll = false,
                        onBack = { navController.popBackStack() },
                        onPlayAll = { shuffle ->
                            if (downloadedSongs.isNotEmpty()) {
                                val list = if (shuffle) downloadedSongs.shuffled() else downloadedSongs
                                playerController.playTrack(
                                    list.first(),
                                    list,
                                    openFullPlayer = true,
                                    sourceLabel = "PLAYING OFFLINE"
                                )
                            }
                        },
                        onDownloadAll = {},
                        onTrackClick = { track, queue ->
                            playerController.playTrack(track, queue, sourceLabel = "PLAYING OFFLINE")
                        },
                        onDownloadClick = { handleDownload(it) },
                        onDeleteDownloadClick = { handleDeleteDownload(it) },
                        onMoreClick = {
                            optionsTrack = it
                            optionsPlaylistId = null
                        },
                        bottomContentPadding = bottomPadding
                    )
                }

                composable(
                    route = "playlist/{playlistId}",
                    arguments = listOf(navArgument("playlistId") { type = NavType.LongType })
                ) { entry ->
                    val playlistId = entry.arguments?.getLong("playlistId") ?: return@composable
                    val playlistEntity by repository.observePlaylistById(playlistId).collectAsState(initial = null)
                    val songs by repository.observeSongsInPlaylist(playlistId).collectAsState(initial = emptyList())

                    PlaylistDetailScreen(
                        title = playlistEntity?.name ?: "Playlist",
                        subtitle = "${songs.size} songs",
                        headerColor = Color(0xFF3730A3),
                        tracks = songs,
                        currentTrackId = currentTrack?.id,
                        downloadProgressMap = downloadProgressMap,
                        canEditPlaylist = true,
                        onBack = { navController.popBackStack() },
                        onPlayAll = { shuffle ->
                            if (songs.isNotEmpty()) {
                                val list = if (shuffle) songs.shuffled() else songs
                                playerController.playTrack(
                                    list.first(),
                                    list,
                                    openFullPlayer = true,
                                    sourceLabel = playlistEntity?.name?.uppercase() ?: "PLAYLIST"
                                )
                            }
                        },
                        onDownloadAll = {
                            songs.filterNot { it.isDownloaded || it.isLocal }.forEach { handleDownload(it) }
                        },
                        onRenamePlaylist = { newName ->
                            scope.launch {
                                repository.renamePlaylist(playlistId, newName)
                                snackbarHostState.showSnackbar("Renamed playlist to \"$newName\"")
                            }
                        },
                        onDeletePlaylist = {
                            scope.launch {
                                repository.deletePlaylist(playlistId)
                                navController.popBackStack()
                            }
                        },
                        onTrackClick = { track, queue ->
                            playerController.playTrack(
                                track,
                                queue,
                                sourceLabel = playlistEntity?.name?.uppercase() ?: "PLAYLIST"
                            )
                        },
                        onDownloadClick = { handleDownload(it) },
                        onDeleteDownloadClick = { handleDeleteDownload(it) },
                        onMoreClick = {
                            optionsTrack = it
                            optionsPlaylistId = playlistId
                        },
                        bottomContentPadding = bottomPadding
                    )
                }
            }

            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
            ) {
                if (currentTrack != null && !playerState.showNowPlaying) {
                    val dur = playerState.durationMs.coerceAtLeast(1L)
                    MiniPlayerBar(
                        track = currentTrack.copy(
                            isLiked = isCurrentLiked,
                            localFilePath = if (isCurrentDownloaded) "local" else currentTrack.localFilePath,
                            downloadStatus = if (isCurrentDownloaded) {
                                DownloadStatus.DOWNLOADED
                            } else {
                                currentTrack.downloadStatus
                            }
                        ),
                        isPlaying = playerState.isPlaying,
                        isBuffering = playerState.isBuffering,
                        progressFraction = playerState.positionMs.toFloat() / dur.toFloat(),
                        isLiked = isCurrentLiked,
                        onBarClick = { playerController.openNowPlaying() },
                        onLikeClick = { handleToggleLike(currentTrack) },
                        onPlayPauseClick = { playerController.togglePlayPause() }
                    )
                }
                FloatingBottomDock(
                    currentRoute = currentRoute,
                    onTabSelected = { tab ->
                        navController.navigate(tab.route) {
                            popUpTo(BottomTab.HOME.route) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                )
            }

            AnimatedVisibility(
                visible = playerState.showNowPlaying && currentTrack != null,
                enter = slideInVertically(initialOffsetY = { it }),
                exit = slideOutVertically(targetOffsetY = { it })
            ) {
                currentTrack?.let { track ->
                    NowPlayingScreen(
                        state = playerState,
                        isLiked = isCurrentLiked,
                        isDownloaded = isCurrentDownloaded,
                        downloadProgress = downloadProgressMap[track.id],
                        onDismiss = { playerController.closeNowPlaying() },
                        onPlayPause = { playerController.togglePlayPause() },
                        onRetry = { playerController.retryCurrentTrack() },
                        onNext = { playerController.playNext() },
                        onPrevious = { playerController.playPrevious() },
                        onSeek = { playerController.seekTo(it) },
                        onToggleShuffle = { playerController.toggleShuffle() },
                        onCycleRepeat = { playerController.cycleRepeatMode() },
                        onToggleAutoplay = { playerController.toggleAutoplayRadio() },
                        onStartRadio = { handleStartRadio(track) },
                        onToggleLike = { handleToggleLike(track) },
                        onDownloadClick = { handleDownload(track) },
                        onDeleteDownloadClick = { handleDeleteDownload(track.id) },
                        onQueueTrackClick = { playerController.playTrack(it, playerState.queue, sourceLabel = playerState.queueSourceLabel) },
                        onRemoveFromQueue = { playerController.removeFromQueue(it) },
                        onMoreClick = {
                            optionsTrack = track.copy(
                                isLiked = isCurrentLiked,
                                localFilePath = if (isCurrentDownloaded) "local" else track.localFilePath,
                                downloadStatus = if (isCurrentDownloaded) {
                                    DownloadStatus.DOWNLOADED
                                } else {
                                    track.downloadStatus
                                }
                            )
                            optionsPlaylistId = null
                        }
                    )
                }
            }
        }
    }

    optionsTrack?.let { track ->
        val activePlaylistId = optionsPlaylistId
        TrackOptionsBottomSheet(
            track = track,
            playlists = playlists,
            onDismiss = {
                optionsTrack = null
                optionsPlaylistId = null
            },
            onToggleLike = { handleToggleLike(track) },
            onStartRadio = { handleStartRadio(track) },
            onDownload = { handleDownload(track) },
            onDeleteDownload = { handleDeleteDownload(track.id) },
            onAddToQueue = {
                playerController.addToQueue(track)
                scope.launch { snackbarHostState.showSnackbar("Added \"${track.title}\" to queue") }
            },
            onAddToPlaylist = { playlistId ->
                scope.launch {
                    repository.addSongToPlaylist(playlistId, track)
                    snackbarHostState.showSnackbar("Added to playlist")
                }
            },
            onCreatePlaylistAndAdd = { name ->
                scope.launch {
                    val id = repository.createPlaylist(name)
                    repository.addSongToPlaylist(id, track)
                    snackbarHostState.showSnackbar("Created \"$name\" and added song")
                }
            },
            onRemoveFromCurrentPlaylist = if (activePlaylistId != null) {
                {
                    scope.launch {
                        repository.removeSongFromPlaylist(activePlaylistId, track.id)
                        snackbarHostState.showSnackbar("Removed from playlist")
                    }
                }
            } else null
        )
    }

    if (updateState.showDialog && updateState.availableUpdate != null) {
        UpdateAvailableDialog(
            state = updateState,
            onUpdateNow = { updateManager.downloadAndInstallUpdate() },
            onDismiss = { updateManager.dismissDialog() }
        )
    }
}

