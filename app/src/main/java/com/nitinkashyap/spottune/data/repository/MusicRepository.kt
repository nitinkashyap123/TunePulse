package com.nitinkashyap.spottune.data.repository

import com.nitinkashyap.spottune.data.download.SongDownloadManager
import com.nitinkashyap.spottune.data.local.LocalMusicRepository
import com.nitinkashyap.spottune.data.local.PlaylistEntity
import com.nitinkashyap.spottune.data.local.PlaylistSongCrossRef
import com.nitinkashyap.spottune.data.local.PlaylistWithCount
import com.nitinkashyap.spottune.data.local.SearchHistoryEntity
import com.nitinkashyap.spottune.data.local.SongEntity
import com.nitinkashyap.spottune.data.local.SpotTuneDao
import com.nitinkashyap.spottune.data.model.DownloadProgress
import com.nitinkashyap.spottune.data.model.DownloadStatus
import com.nitinkashyap.spottune.data.model.HomeSection
import com.nitinkashyap.spottune.data.model.LyricsResult
import com.nitinkashyap.spottune.data.model.Track
import com.nitinkashyap.spottune.data.remote.LyricsService
import com.nitinkashyap.spottune.data.remote.ResolvedAudio
import com.nitinkashyap.spottune.data.remote.YouTubeMusicService
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import java.io.File

class MusicRepository(
    private val dao: SpotTuneDao,
    private val youTubeService: YouTubeMusicService,
    private val lyricsService: LyricsService,
    private val downloadManager: SongDownloadManager,
    private val localMusicRepository: LocalMusicRepository
) {
    val downloadProgressMap: StateFlow<Map<String, DownloadProgress>> = downloadManager.progressMap

    val likedSongs: Flow<List<Track>> = dao.observeLikedSongs().map { list -> list.map { it.toTrack() } }
    val downloadedSongs: Flow<List<Track>> = dao.observeDownloadedSongs().map { list -> list.map { it.toTrack() } }
    val recentlyPlayed: Flow<List<Track>> = dao.observeRecentlyPlayed().map { list -> list.map { it.toTrack() } }
    val playlists: Flow<List<PlaylistWithCount>> = dao.observePlaylists()
    val searchHistory: Flow<List<String>> = dao.observeSearchHistory().map { list -> list.map { it.query } }

    suspend fun searchSongs(query: String): List<Track> {
        val trimmed = query.trim()
        if (trimmed.isNotEmpty()) {
            dao.insertSearchQuery(SearchHistoryEntity(query = trimmed))
        }
        val results = youTubeService.searchSongs(trimmed)
        return enrichWithLocalState(results)
    }

    suspend fun getHomeSections(): List<HomeSection> {
        return youTubeService.fetchHomeSections().map { section ->
            section.copy(tracks = enrichWithLocalState(section.tracks))
        }
    }

    suspend fun getLocalMusic(): List<Track> {
        val scanned = localMusicRepository.scanDeviceMusic()
        val likedIds = dao.getAllLikedSongs().map { it.id }.toSet()
        return scanned.map { it.copy(isLiked = it.id in likedIds) }
    }

    suspend fun getRelatedTracks(seedTrack: Track, excludeIds: Set<String> = emptySet()): List<Track> {
        val related = youTubeService.getRelatedTracks(seedTrack, excludeIds)
        return enrichWithLocalState(related)
    }

    suspend fun resolvePlayableCandidates(track: Track, forceRefresh: Boolean = false): List<String> {

        if (track.isLocal) {
            val uri = track.publicUri ?: track.localFilePath ?: track.streamUrl
            return if (uri.isNotBlank()) listOf(uri) else emptyList()
        }

        val localEntity = dao.getSongById(track.id)
        val localPath = localEntity?.localFilePath ?: track.localFilePath
        if (!forceRefresh && !localPath.isNullOrBlank()) {
            if (localPath.startsWith("content://")) return listOf(localPath)
            val file = File(localPath)
            if (file.exists() && file.length() > 1024) {
                return listOf(file.toURI().toString())
            }
        }

        return youTubeService.resolveAudioCandidates(track.id, forceRefresh = forceRefresh)
            .map { it.url }
    }

    suspend fun prefetchStreamUrl(track: Track): ResolvedAudio? {
        if (track.isLocal || track.isDownloaded) return null
        return youTubeService.resolveAudioStream(track.id, forceRefresh = false)
    }

    suspend fun recordPlay(track: Track) {
        dao.insertSongIgnore(SongEntity.fromTrack(track))
        dao.markPlayed(track.id, System.currentTimeMillis())
    }

    suspend fun toggleLike(track: Track): Boolean {
        val existing = dao.getSongById(track.id)
        val newState = !(existing?.isLiked ?: track.isLiked)
        if (existing == null) {
            dao.insertSongIgnore(SongEntity.fromTrack(track.copy(isLiked = newState)))
        }
        dao.setLiked(track.id, newState)
        return newState
    }

    fun observeSong(trackId: String): Flow<Track?> =
        dao.observeSongById(trackId).map { it?.toTrack() }

    fun downloadSong(track: Track) {
        if (track.isLocal) return
        downloadManager.enqueueDownload(track)
    }

    fun deleteDownload(trackId: String) {
        downloadManager.deleteDownload(trackId)
    }

    suspend fun getLyrics(track: Track): LyricsResult {
        return lyricsService.getLyrics(
            trackId = track.id,
            title = track.title,
            artist = track.artist,
            durationSec = track.durationSec
        )
    }

    suspend fun createPlaylist(name: String, description: String = ""): Long {
        return dao.insertPlaylist(PlaylistEntity(name = name.trim(), description = description.trim()))
    }

    suspend fun renamePlaylist(playlistId: Long, name: String) {
        dao.renamePlaylist(playlistId, name.trim())
    }

    suspend fun deletePlaylist(playlistId: Long) {
        dao.deletePlaylist(playlistId)
    }

    suspend fun addSongToPlaylist(playlistId: Long, track: Track) {
        dao.insertSongIgnore(SongEntity.fromTrack(track))
        dao.addSongToPlaylist(PlaylistSongCrossRef(playlistId = playlistId, songId = track.id))
    }

    suspend fun removeSongFromPlaylist(playlistId: Long, songId: String) {
        dao.removeSongFromPlaylist(playlistId, songId)
    }

    fun observePlaylistById(playlistId: Long): Flow<PlaylistEntity?> =
        dao.observePlaylistById(playlistId)

    fun observeSongsInPlaylist(playlistId: Long): Flow<List<Track>> =
        dao.observeSongsInPlaylist(playlistId).map { list -> list.map { it.toTrack() } }

    suspend fun deleteSearchQuery(query: String) = dao.deleteSearchQuery(query)
    suspend fun clearSearchHistory() = dao.clearSearchHistory()

    private suspend fun enrichWithLocalState(tracks: List<Track>): List<Track> {
        val likedIds = dao.getAllLikedSongs().map { it.id }.toSet()
        val downloadedMap = dao.getAllDownloadedSongs().associateBy { it.id }
        return tracks.map { track ->
            val downloaded = downloadedMap[track.id]
            track.copy(
                isLiked = track.id in likedIds,
                localFilePath = downloaded?.localFilePath ?: track.localFilePath,
                publicUri = downloaded?.publicUri ?: track.publicUri,
                fileSizeBytes = downloaded?.fileSizeBytes ?: track.fileSizeBytes,
                downloadStatus = if (downloaded != null) {
                    DownloadStatus.DOWNLOADED
                } else {
                    track.downloadStatus
                }
            )
        }
    }
}

