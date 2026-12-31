package com.nitinkashyap.spottune.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.nitinkashyap.spottune.data.model.DownloadStatus
import com.nitinkashyap.spottune.data.model.Track

@Entity(tableName = "songs")
data class SongEntity(
    @PrimaryKey val id: String,
    val title: String,
    val artist: String,
    val album: String = "",
    val thumbnailUrl: String = "",
    val durationSec: Long = 0L,
    val videoUrl: String = "https://www.youtube.com/watch?v=$id",
    val isLiked: Boolean = false,
    val isLocal: Boolean = false,
    val localFilePath: String? = null,
    val publicUri: String? = null,
    val fileFormat: String = "m4a",
    val fileSizeBytes: Long = 0L,
    val isDownloaded: Boolean = false,
    val downloadedAt: Long = 0L,
    val lastPlayedAt: Long = 0L,
    val playCount: Int = 0
) {
    fun toTrack(): Track = Track(
        id = id,
        title = title,
        artist = artist,
        album = album,
        thumbnailUrl = thumbnailUrl,
        durationSec = durationSec,
        videoUrl = videoUrl,
        isLiked = isLiked,
        isLocal = isLocal,
        localFilePath = localFilePath,
        publicUri = publicUri,
        fileFormat = fileFormat,
        fileSizeBytes = fileSizeBytes,
        downloadStatus = if (!isLocal && isDownloaded && !localFilePath.isNullOrBlank()) {
            DownloadStatus.DOWNLOADED
        } else {
            DownloadStatus.NONE
        },
        downloadProgress = if (isDownloaded) 1f else 0f,
        lastPlayedAt = lastPlayedAt,
        downloadedAt = downloadedAt
    )

    companion object {
        fun fromTrack(track: Track): SongEntity = SongEntity(
            id = track.id,
            title = track.title,
            artist = track.artist,
            album = track.album,
            thumbnailUrl = track.thumbnailUrl,
            durationSec = track.durationSec,
            videoUrl = track.videoUrl,
            isLiked = track.isLiked,
            isLocal = track.isLocal,
            localFilePath = track.localFilePath,
            publicUri = track.publicUri,
            fileFormat = track.fileFormat,
            fileSizeBytes = track.fileSizeBytes,
            isDownloaded = !track.isLocal &&
                track.downloadStatus == DownloadStatus.DOWNLOADED &&
                !track.localFilePath.isNullOrBlank(),
            downloadedAt = track.downloadedAt,
            lastPlayedAt = track.lastPlayedAt
        )
    }
}

@Entity(tableName = "playlists")
data class PlaylistEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val description: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "playlist_songs",
    primaryKeys = ["playlistId", "songId"],
    foreignKeys = [
        ForeignKey(
            entity = PlaylistEntity::class,
            parentColumns = ["id"],
            childColumns = ["playlistId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = SongEntity::class,
            parentColumns = ["id"],
            childColumns = ["songId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("playlistId"), Index("songId")]
)
data class PlaylistSongCrossRef(
    val playlistId: Long,
    val songId: String,
    val addedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "search_history")
data class SearchHistoryEntity(
    @PrimaryKey val query: String,
    val timestamp: Long = System.currentTimeMillis()
)

data class PlaylistWithCount(
    val id: Long,
    val name: String,
    val description: String,
    val createdAt: Long,
    val songCount: Int,
    val coverUrl: String?
)

