package com.nitinkashyap.spottune.data.remote

import com.nitinkashyap.spottune.data.model.HomeSection
import com.nitinkashyap.spottune.data.model.Track
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import org.schabi.newpipe.extractor.MediaFormat
import org.schabi.newpipe.extractor.ServiceList
import org.schabi.newpipe.extractor.services.youtube.linkHandler.YoutubeSearchQueryHandlerFactory
import org.schabi.newpipe.extractor.stream.AudioStream
import org.schabi.newpipe.extractor.stream.StreamInfo
import org.schabi.newpipe.extractor.stream.StreamInfoItem
import java.util.concurrent.ConcurrentHashMap

data class ResolvedAudio(
    val url: String,
    val formatExtension: String,
    val mimeType: String,
    val bitrateKbps: Int,
    val isHls: Boolean = false,
    val resolvedAtMs: Long = System.currentTimeMillis()
) {
    val isExpired: Boolean
        get() = System.currentTimeMillis() - resolvedAtMs > 2 * 60 * 60 * 1000L
}

class YouTubeMusicService {

    private val streamCache = ConcurrentHashMap<String, List<ResolvedAudio>>()

    suspend fun searchSongs(query: String, limit: Int = 25): List<Track> =
        withContext(Dispatchers.IO) {
            val trimmed = query.trim()
            if (trimmed.isEmpty()) return@withContext emptyList()

            val musicResults = runCatching {
                searchWithFilter(trimmed, YoutubeSearchQueryHandlerFactory.MUSIC_SONGS, limit)
            }.getOrDefault(emptyList())

            if (musicResults.isNotEmpty()) {
                return@withContext musicResults
            }

            runCatching {
                searchWithFilter("$trimmed song", YoutubeSearchQueryHandlerFactory.VIDEOS, limit)
            }.getOrDefault(emptyList())
        }

    private fun searchWithFilter(query: String, filter: String, limit: Int): List<Track> {
        val service = ServiceList.YouTube
        val handler = service.searchQHFactory.fromQuery(query, listOf(filter), "")
        val extractor = service.getSearchExtractor(handler)
        extractor.fetchPage()

        return extractor.initialPage.items
            .filterIsInstance<StreamInfoItem>()
            .filter { !it.url.isNullOrBlank() && !it.isShortFormContent }
            .take(limit)
            .map { item -> item.toTrack() }
            .filter { it.id.isNotBlank() }
    }

    suspend fun fetchHomeSections(): List<HomeSection> = withContext(Dispatchers.IO) {
        val sectionSpecs = listOf(
            HomeSpec("Trending Right Now", "Popular tracks worldwide", "top trending hits songs 2026"),
            HomeSpec("Chill & Lo-Fi Beats", "Focus, unwind, and relax", "lofi chill beats songs"),
            HomeSpec("Bollywood & Hindi Hits", "Chartbusters from India", "latest hindi bollywood hit songs"),
            HomeSpec("Workout Energy", "High tempo tracks to keep you moving", "workout gym energy songs"),
            HomeSpec("Throwback Classics", "Timeless tracks everyone loves", "best throwback pop classic songs")
        )

        coroutineScope {
            sectionSpecs.map { spec ->
                async {
                    val tracks = runCatching { searchSongs(spec.query, limit = 12) }
                        .getOrDefault(emptyList())
                    HomeSection(
                        title = spec.title,
                        subtitle = spec.subtitle,
                        tracks = tracks
                    )
                }
            }.awaitAll().filter { it.tracks.isNotEmpty() }
        }
    }

    suspend fun resolveAudioCandidates(
        videoIdOrUrl: String,
        forceRefresh: Boolean = false
    ): List<ResolvedAudio> = withContext(Dispatchers.IO) {
        val videoId = extractVideoId(videoIdOrUrl)
        if (!forceRefresh) {
            streamCache[videoId]?.takeIf { it.isNotEmpty() && !it.first().isExpired }?.let {
                return@withContext it
            }
        }

        val url = if (videoIdOrUrl.startsWith("http")) {
            videoIdOrUrl
        } else {
            "https://www.youtube.com/watch?v=$videoId"
        }

        val info = runCatching {
            StreamInfo.getInfo(ServiceList.YouTube, url)
        }.getOrNull() ?: return@withContext emptyList()

        val candidates = mutableListOf<ResolvedAudio>()

        val audioDirect = info.audioStreams.filter { !it.content.isNullOrBlank() && it.isUrl }
        val m4a = audioDirect.filter { it.format == MediaFormat.M4A }
            .sortedByDescending { it.averageBitrate }
        val others = audioDirect.filter { it.format != MediaFormat.M4A }
            .sortedByDescending { it.averageBitrate }

        (m4a + others).forEach { stream ->
            candidates.add(stream.toResolvedAudio())
        }

        val hlsUrl = info.hlsUrl
        if (!hlsUrl.isNullOrBlank()) {
            candidates.add(
                ResolvedAudio(
                    url = hlsUrl,
                    formatExtension = "m3u8",
                    mimeType = "application/x-mpegURL",
                    bitrateKbps = 128,
                    isHls = true
                )
            )
        }

        info.videoStreams
            .filter { !it.content.isNullOrBlank() && it.isUrl }
            .sortedBy { it.height }
            .take(1)
            .forEach { vs ->
                candidates.add(
                    ResolvedAudio(
                        url = vs.content,
                        formatExtension = vs.format?.suffix ?: "mp4",
                        mimeType = vs.format?.mimeType ?: "video/mp4",
                        bitrateKbps = 128
                    )
                )
            }

        val distinct = candidates.distinctBy { it.url }
        if (distinct.isNotEmpty()) {
            streamCache[videoId] = distinct
        }
        distinct
    }

    suspend fun resolveAudioStream(videoIdOrUrl: String, forceRefresh: Boolean = false): ResolvedAudio? =
        resolveAudioCandidates(videoIdOrUrl, forceRefresh).firstOrNull()

    suspend fun getRelatedTracks(
        seedTrack: Track,
        excludeIds: Set<String> = emptySet(),
        limit: Int = 15
    ): List<Track> = withContext(Dispatchers.IO) {
        val collected = mutableListOf<Track>()

        if (!seedTrack.isLocal) {
            val url = "https://www.youtube.com/watch?v=${extractVideoId(seedTrack.id)}"
            val related = runCatching {
                val info = StreamInfo.getInfo(ServiceList.YouTube, url)
                info.relatedItems
                    .filterIsInstance<StreamInfoItem>()
                    .filter { !it.url.isNullOrBlank() && !it.isShortFormContent }
                    .map { it.toTrack() }
                    .filter { it.id.isNotBlank() && it.id !in excludeIds && it.id != seedTrack.id }
            }.getOrDefault(emptyList())
            collected.addAll(related)
        }

        if (collected.size < limit) {
            val cleanArtist = seedTrack.artist
                .replace(Regex(" - Topic$", RegexOption.IGNORE_CASE), "")
                .replace("Unknown Artist", "", ignoreCase = true)
                .trim()
            val query = if (cleanArtist.isNotBlank()) {
                "$cleanArtist similar songs mix"
            } else {
                "${seedTrack.title} similar songs"
            }
            val searched = runCatching { searchSongs(query, limit = 18) }.getOrDefault(emptyList())
            collected.addAll(
                searched.filter { it.id !in excludeIds && it.id != seedTrack.id }
            )
        }

        collected
            .distinctBy { it.id }
            .shuffled()
            .take(limit)
    }

    private fun AudioStream.toResolvedAudio(): ResolvedAudio = ResolvedAudio(
        url = content,
        formatExtension = when (format) {
            MediaFormat.M4A -> "m4a"
            MediaFormat.WEBMA, MediaFormat.WEBMA_OPUS -> "webm"
            MediaFormat.MP3 -> "mp3"
            MediaFormat.OPUS -> "opus"
            else -> format?.suffix ?: "m4a"
        },
        mimeType = format?.mimeType ?: "audio/mp4",
        bitrateKbps = averageBitrate
    )

    private fun StreamInfoItem.toTrack(): Track {
        val id = extractVideoId(url)
        val bestThumb = thumbnails.maxByOrNull { it.width }?.url
            ?: if (id.isNotBlank()) "https://i.ytimg.com/vi/$id/hqdefault.jpg" else ""
        return Track(
            id = id,
            title = name.orEmpty().ifBlank { "Unknown Track" },
            artist = uploaderName.orEmpty().ifBlank { "Unknown Artist" },
            thumbnailUrl = bestThumb,
            durationSec = duration.coerceAtLeast(0L),
            videoUrl = url
        )
    }

    private data class HomeSpec(
        val title: String,
        val subtitle: String,
        val query: String
    )

    companion object {
        fun extractVideoId(urlOrId: String): String {
            if (!urlOrId.contains("/") && !urlOrId.contains("?")) return urlOrId.trim()
            val vParam = Regex("[?&]v=([a-zA-Z0-9_-]{6,})").find(urlOrId)?.groupValues?.get(1)
            if (!vParam.isNullOrBlank()) return vParam
            val short = Regex("youtu\\.be/([a-zA-Z0-9_-]{6,})").find(urlOrId)?.groupValues?.get(1)
            if (!short.isNullOrBlank()) return short
            val music = Regex("music\\.youtube\\.com/watch\\?v=([a-zA-Z0-9_-]{6,})").find(urlOrId)?.groupValues?.get(1)
            if (!music.isNullOrBlank()) return music
            return urlOrId.trim()
        }
    }
}

