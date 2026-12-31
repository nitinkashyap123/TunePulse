package com.nitinkashyap.spottune.player

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import com.nitinkashyap.spottune.data.model.LyricsResult
import com.nitinkashyap.spottune.data.model.Track
import com.nitinkashyap.spottune.data.repository.MusicRepository
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

enum class RepeatMode {
    OFF, ALL, ONE
}

data class PlayerUiState(
    val currentTrack: Track? = null,
    val queue: List<Track> = emptyList(),
    val currentIndex: Int = -1,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val shuffleEnabled: Boolean = false,
    val repeatMode: RepeatMode = RepeatMode.OFF,
    val autoplayRadio: Boolean = true,
    val isRadioLoading: Boolean = false,
    val queueSourceLabel: String = "PLAYING NOW",
    val error: String? = null,
    val lyrics: LyricsResult = LyricsResult(),
    val isLoadingLyrics: Boolean = false,
    val showNowPlaying: Boolean = false,
)

class PlayerController(
    private val context: Context,
    private val repository: MusicRepository
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val prefetcher = AudioPrefetcher(context.applicationContext, repository)
    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var controllerDeferred = CompletableDeferred<MediaController>()
    private var mediaController: MediaController? = null
    private var progressJob: Job? = null
    private var resolveJob: Job? = null
    private var radioJob: Job? = null

    private var currentCandidates: List<String> = emptyList()
    private var candidateIndex: Int = 0
    private var hasForcedRefreshForTrack: Boolean = false
    private val playedHistoryIds = LinkedHashSet<String>()

    private val _state = MutableStateFlow(PlayerUiState())
    val state: StateFlow<PlayerUiState> = _state.asStateFlow()

    init {
        connectController()
    }

    private fun connectController() {
        val token = SessionToken(context, ComponentName(context, MusicPlaybackService::class.java))
        controllerFuture = MediaController.Builder(context, token).buildAsync().also { future ->
            future.addListener({
                runCatching { future.get() }.getOrNull()?.let { controller ->
                    mediaController = controller
                    controller.addListener(playerListener)
                    if (!controllerDeferred.isCompleted) {
                        controllerDeferred.complete(controller)
                    }
                    startProgressTicker()
                }
            }, ContextCompat.getMainExecutor(context))
        }
    }

    private suspend fun awaitController(): MediaController? {
        mediaController?.let { return it }
        return withTimeoutOrNull(6000L) {
            controllerDeferred.await()
        }
    }

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            _state.update { it.copy(isPlaying = isPlaying) }
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            val buffering = playbackState == Player.STATE_BUFFERING
            _state.update {
                it.copy(
                    isBuffering = buffering,
                    durationMs = mediaController?.duration?.takeIf { d -> d > 0 } ?: it.durationMs
                )
            }
            if (playbackState == Player.STATE_READY) {
                _state.update { it.copy(error = null) }
            }
            if (playbackState == Player.STATE_ENDED) {
                handleTrackEnded()
            }
        }

        override fun onPlayerError(error: PlaybackException) {
            val track = _state.value.currentTrack ?: return

            if (candidateIndex + 1 < currentCandidates.size) {
                candidateIndex++
                scope.launch {
                    playUriOnController(track, currentCandidates[candidateIndex])
                }
                return
            }

            if (!track.isLocal && !hasForcedRefreshForTrack) {
                hasForcedRefreshForTrack = true
                resolveAndPlay(track, forceRefresh = true)
                return
            }

            _state.update {
                it.copy(
                    isBuffering = false,
                    isPlaying = false,
                    error = "Couldn't play this track. Tap Next or Retry."
                )
            }
        }
    }

    fun playTrack(
        track: Track,
        newQueue: List<Track>? = null,
        openFullPlayer: Boolean = false,
        sourceLabel: String? = null
    ) {
        val queue = when {
            !newQueue.isNullOrEmpty() -> newQueue
            _state.value.queue.any { it.id == track.id } -> _state.value.queue
            else -> listOf(track)
        }
        val index = queue.indexOfFirst { it.id == track.id }.coerceAtLeast(0)
        playedHistoryIds.add(track.id)
        if (playedHistoryIds.size > 100) {
            playedHistoryIds.remove(playedHistoryIds.first())
        }

        currentCandidates = emptyList()
        candidateIndex = 0
        hasForcedRefreshForTrack = false

        _state.update {
            it.copy(
                currentTrack = track,
                queue = queue,
                currentIndex = index,
                isBuffering = true,
                error = null,
                positionMs = 0L,
                durationMs = track.durationSec * 1000L,
                lyrics = LyricsResult(),
                isLoadingLyrics = true,
                queueSourceLabel = sourceLabel ?: when {
                    track.isLocal -> "LOCAL DEVICE"
                    track.isDownloaded -> "PLAYING OFFLINE"
                    else -> "PLAYING NOW"
                },
                showNowPlaying = if (openFullPlayer) true else it.showNowPlaying
            )
        }

        resolveAndPlay(track, forceRefresh = false)
        loadLyrics(track)
        schedulePreloadNextTracks()
        scope.launch { repository.recordPlay(track) }
    }

    private fun schedulePreloadNextTracks() {
        val current = _state.value
        if (current.queue.size <= 1 || current.currentIndex < 0) return

        val upcoming = mutableListOf<Track>()
        for (offset in 1..2) {
            val idx = current.currentIndex + offset
            when {
                idx < current.queue.size -> upcoming.add(current.queue[idx])
                current.repeatMode == RepeatMode.ALL -> upcoming.add(current.queue[idx % current.queue.size])
            }
        }
        val uniqueUpcoming = upcoming.distinctBy { it.id }.filter { it.id != current.currentTrack?.id }
        if (uniqueUpcoming.isNotEmpty()) {
            prefetcher.preloadUpcoming(uniqueUpcoming)
        }
    }

    private fun resolveAndPlay(track: Track, forceRefresh: Boolean) {
        resolveJob?.cancel()
        resolveJob = scope.launch {
            _state.update { it.copy(isBuffering = true, error = null) }
            val candidates = runCatching {
                repository.resolvePlayableCandidates(track, forceRefresh = forceRefresh)
            }.getOrDefault(emptyList())

            if (_state.value.currentTrack?.id != track.id) return@launch

            if (candidates.isEmpty()) {
                _state.update {
                    it.copy(
                        isBuffering = false,
                        isPlaying = false,
                        error = if (track.isLocal) {
                            "Local file couldn't be accessed. Check audio permission."
                        } else {
                            "Stream unavailable. Check connection or try another track."
                        }
                    )
                }
                return@launch
            }

            currentCandidates = candidates
            candidateIndex = 0
            playUriOnController(track, candidates[0])
        }
    }

    private suspend fun playUriOnController(track: Track, uri: String) {
        val controller = awaitController()
        if (controller == null) {
            _state.update {
                it.copy(
                    isBuffering = false,
                    isPlaying = false,
                    error = "Player service is still starting. Please tap play again."
                )
            }
            return
        }

        val metadata = MediaMetadata.Builder()
            .setTitle(track.title)
            .setArtist(track.artist)
            .setAlbumTitle(track.album.ifBlank { "TunePulse" })
            .setArtworkUri(if (track.thumbnailUrl.isNotBlank()) Uri.parse(track.thumbnailUrl) else null)
            .build()

        val mediaItem = MediaItem.Builder()
            .setMediaId(track.id)
            .setUri(uri)
            .apply {
                if (!track.isLocal && !track.isDownloaded && candidateIndex == 0 && !hasForcedRefreshForTrack) {
                    setCustomCacheKey(track.id)
                }
            }
            .setMediaMetadata(metadata)
            .build()

        controller.setMediaItem(mediaItem)
        controller.prepare()
        controller.play()
    }

    fun retryCurrentTrack() {
        val track = _state.value.currentTrack ?: return
        hasForcedRefreshForTrack = false
        resolveAndPlay(track, forceRefresh = true)
    }

    fun startRadioFrom(seedTrack: Track, openFullPlayer: Boolean = true) {
        if (_state.value.isRadioLoading) return
        _state.update {
            it.copy(
                isRadioLoading = true,
                autoplayRadio = true,
                error = null,
                queueSourceLabel = "SMART RADIO"
            )
        }

        radioJob?.cancel()
        radioJob = scope.launch {
            val exclude = playedHistoryIds + seedTrack.id
            val related = runCatching {
                repository.getRelatedTracks(seedTrack, excludeIds = exclude)
            }.getOrDefault(emptyList())

            _state.update { it.copy(isRadioLoading = false) }

            if (related.isNotEmpty()) {
                val newQueue = listOf(seedTrack) + related
                val isAlreadyPlayingSeed = _state.value.currentTrack?.id == seedTrack.id
                if (isAlreadyPlayingSeed) {
                    _state.update {
                        it.copy(
                            queue = newQueue,
                            currentIndex = 0,
                            queueSourceLabel = "SMART RADIO",
                            showNowPlaying = if (openFullPlayer) true else it.showNowPlaying
                        )
                    }

                    playTrack(related.first(), newQueue, openFullPlayer = openFullPlayer, sourceLabel = "SMART RADIO")
                } else {
                    playTrack(related.first(), newQueue, openFullPlayer = openFullPlayer, sourceLabel = "SMART RADIO")
                }
            } else {
                _state.update {
                    it.copy(error = "Couldn't load similar songs right now. Check your connection.")
                }
            }
        }
    }

    fun toggleAutoplayRadio() {
        _state.update { it.copy(autoplayRadio = !it.autoplayRadio) }
    }

    private fun loadLyrics(track: Track) {
        scope.launch {
            val result = runCatching { repository.getLyrics(track) }
                .getOrDefault(LyricsResult())
            if (_state.value.currentTrack?.id == track.id) {
                _state.update { it.copy(lyrics = result, isLoadingLyrics = false) }
            }
        }
    }

    fun togglePlayPause() {
        val controller = mediaController
        if (controller == null) {
            _state.value.currentTrack?.let { retryCurrentTrack() }
            return
        }
        if (controller.playbackState == Player.STATE_IDLE && _state.value.currentTrack != null) {
            retryCurrentTrack()
            return
        }
        if (controller.isPlaying) {
            controller.pause()
        } else {
            controller.play()
        }
    }

    fun seekTo(positionMs: Long) {
        mediaController?.seekTo(positionMs.coerceAtLeast(0L))
        _state.update { it.copy(positionMs = positionMs.coerceAtLeast(0L)) }
    }

    fun playNext() {
        val current = _state.value
        if (current.queue.isEmpty()) return

        if (current.shuffleEnabled && current.queue.size > 1) {
            val candidates = current.queue.indices.filter { it != current.currentIndex }
            playTrack(current.queue[candidates.random()], current.queue, sourceLabel = current.queueSourceLabel)
            return
        }

        val next = current.currentIndex + 1
        if (next < current.queue.size) {
            playTrack(current.queue[next], current.queue, sourceLabel = current.queueSourceLabel)
        } else if (current.repeatMode == RepeatMode.ALL) {
            playTrack(current.queue[0], current.queue, sourceLabel = current.queueSourceLabel)
        } else if (current.autoplayRadio && current.currentTrack != null) {
            fetchAndPlayAutoplayNext(current.currentTrack)
        }
    }

    private fun fetchAndPlayAutoplayNext(seedTrack: Track) {
        if (_state.value.isRadioLoading) return
        _state.update { it.copy(isRadioLoading = true, isBuffering = true) }
        radioJob?.cancel()
        radioJob = scope.launch {
            val exclude = playedHistoryIds + _state.value.queue.map { it.id }
            val related = runCatching {
                repository.getRelatedTracks(seedTrack, excludeIds = exclude.toSet())
            }.getOrDefault(emptyList())

            _state.update { it.copy(isRadioLoading = false) }
            if (related.isNotEmpty()) {
                val updatedQueue = _state.value.queue + related
                playTrack(related.first(), updatedQueue, sourceLabel = "SMART RADIO")
            } else {
                _state.update { it.copy(isPlaying = false, isBuffering = false) }
            }
        }
    }

    fun playPrevious() {
        val current = _state.value
        if (current.positionMs > 3000L) {
            seekTo(0L)
            return
        }
        if (current.queue.isEmpty()) return
        val prevIndex = if (current.currentIndex > 0) current.currentIndex - 1 else current.queue.lastIndex
        playTrack(current.queue[prevIndex], current.queue, sourceLabel = current.queueSourceLabel)
    }

    private fun handleTrackEnded() {
        val current = _state.value
        when (current.repeatMode) {
            RepeatMode.ONE -> {
                seekTo(0L)
                mediaController?.play()
            }
            RepeatMode.ALL -> playNext()
            RepeatMode.OFF -> {
                if (current.currentIndex < current.queue.lastIndex) {
                    playNext()
                } else if (current.autoplayRadio && current.currentTrack != null) {
                    fetchAndPlayAutoplayNext(current.currentTrack)
                } else {
                    _state.update { it.copy(isPlaying = false, positionMs = 0L) }
                }
            }
        }
    }

    fun toggleShuffle() {
        _state.update { it.copy(shuffleEnabled = !it.shuffleEnabled) }
    }

    fun cycleRepeatMode() {
        _state.update {
            val next = when (it.repeatMode) {
                RepeatMode.OFF -> RepeatMode.ALL
                RepeatMode.ALL -> RepeatMode.ONE
                RepeatMode.ONE -> RepeatMode.OFF
            }
            it.copy(repeatMode = next)
        }
    }

    fun addToQueue(track: Track) {
        _state.update { current ->
            if (current.queue.any { it.id == track.id }) current
            else current.copy(queue = current.queue + track)
        }
        schedulePreloadNextTracks()
    }

    fun removeFromQueue(trackId: String) {
        _state.update { current ->
            val updated = current.queue.filterNot { it.id == trackId }
            val newIndex = updated.indexOfFirst { it.id == current.currentTrack?.id }
            current.copy(queue = updated, currentIndex = newIndex)
        }
        schedulePreloadNextTracks()
    }

    fun setCurrentTrackLiked(liked: Boolean) {
        _state.update { current ->
            val track = current.currentTrack ?: return@update current
            current.copy(currentTrack = track.copy(isLiked = liked))
        }
    }

    fun openNowPlaying() {
        if (_state.value.currentTrack != null) {
            _state.update { it.copy(showNowPlaying = true) }
        }
    }

    fun closeNowPlaying() {
        _state.update { it.copy(showNowPlaying = false) }
    }

    fun clearError() {
        _state.update { it.copy(error = null) }
    }

    private fun startProgressTicker() {
        progressJob?.cancel()
        progressJob = scope.launch {
            while (true) {
                val controller = mediaController
                if (controller != null && _state.value.currentTrack != null) {
                    val pos = controller.currentPosition.coerceAtLeast(0L)
                    val dur = controller.duration.takeIf { it > 0L } ?: _state.value.durationMs
                    _state.update { it.copy(positionMs = pos, durationMs = dur) }
                }
                delay(300L)
            }
        }
    }

    fun release() {
        progressJob?.cancel()
        resolveJob?.cancel()
        radioJob?.cancel()
        prefetcher.release()
        mediaController?.removeListener(playerListener)
        controllerFuture?.let { MediaController.releaseFuture(it) }
    }
}

