package com.nitinkashyap.spottune.data.model

import androidx.compose.ui.graphics.Color

enum class DownloadStatus {
    NONE,
    QUEUED,
    DOWNLOADING,
    DOWNLOADED,
    FAILED
}

data class Track(
    val id: String,
    val title: String,
    val artist: String,
    val album: String = "",
    val thumbnailUrl: String = "",
    val durationSec: Long = 0L,
    val streamUrl: String = "",
    val videoUrl: String = "https://www.youtube.com/watch?v=$id",
    val isLiked: Boolean = false,
    val isLocal: Boolean = false,
    val localFilePath: String? = null,
    val publicUri: String? = null,
    val fileFormat: String = "m4a",
    val fileSizeBytes: Long = 0L,
    val downloadStatus: DownloadStatus = DownloadStatus.NONE,
    val downloadProgress: Float = 0f,
    val lastPlayedAt: Long = 0L,
    val downloadedAt: Long = 0L,
) {
    val isDownloaded: Boolean
        get() = !isLocal && !localFilePath.isNullOrBlank() && downloadStatus == DownloadStatus.DOWNLOADED

    val isOfflineReady: Boolean
        get() = isLocal || isDownloaded

    val formattedDuration: String
        get() {
            if (durationSec <= 0L) return ""
            val mins = durationSec / 60
            val secs = durationSec % 60
            return "%d:%02d".format(mins, secs)
        }
}

data class Playlist(
    val id: Long = 0L,
    val name: String,
    val description: String = "",
    val thumbnailUrl: String = "",
    val songCount: Int = 0,
    val createdAt: Long = System.currentTimeMillis()
)

data class HomeSection(
    val title: String,
    val subtitle: String = "",
    val tracks: List<Track> = emptyList()
)

data class LyricLine(
    val timeMs: Long,
    val text: String
)

data class LyricsResult(
    val syncedLines: List<LyricLine> = emptyList(),
    val plainLyrics: String = "",
    val source: String = "LRCLIB"
) {
    val hasSynced: Boolean get() = syncedLines.isNotEmpty()
    val isEmpty: Boolean get() = syncedLines.isEmpty() && plainLyrics.isBlank()
}

data class DownloadProgress(
    val trackId: String,
    val progress: Float = 0f,
    val status: DownloadStatus = DownloadStatus.QUEUED,
    val downloadedBytes: Long = 0L,
    val totalBytes: Long = 0L,
    val error: String? = null
)

data class GenreTile(
    val title: String,
    val query: String,
    val color: Color,
    val accentColor: Color
)

