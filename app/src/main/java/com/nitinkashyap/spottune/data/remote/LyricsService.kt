package com.nitinkashyap.spottune.data.remote

import com.google.gson.JsonParser
import com.nitinkashyap.spottune.data.model.LyricLine
import com.nitinkashyap.spottune.data.model.LyricsResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.URLEncoder
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

class LyricsService(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()
) {
    private val cache = ConcurrentHashMap<String, LyricsResult>()

    suspend fun getLyrics(trackId: String, title: String, artist: String, durationSec: Long): LyricsResult =
        withContext(Dispatchers.IO) {
            cache[trackId]?.let { return@withContext it }

            val cleanTitle = cleanQuery(title)
            val cleanArtist = cleanArtist(artist)

            val exact = runCatching {
                val url = buildString {
                    append("https://lrclib.net/api/get?")
                    append("track_name=").append(encode(cleanTitle))
                    append("&artist_name=").append(encode(cleanArtist))
                    if (durationSec > 0) append("&duration=").append(durationSec)
                }
                fetchJsonObject(url)?.let { parseLyricsObject(it) }
            }.getOrNull()

            if (exact != null && !exact.isEmpty) {
                cache[trackId] = exact
                return@withContext exact
            }

            val searched = runCatching {
                val query = encode("$cleanTitle $cleanArtist".trim())
                val url = "https://lrclib.net/api/search?q=$query"
                val request = Request.Builder()
                    .url(url)
                    .header("User-Agent", "TunePulse/2.0 (Android Music Player)")
                    .build()
                client.newCall(request).execute().use { resp ->
                    if (!resp.isSuccessful) return@use null
                    val body = resp.body?.string() ?: return@use null
                    val arr = JsonParser.parseString(body).asJsonArray
                    if (arr.size() == 0) return@use null
                    val best = arr.map { it.asJsonObject }
                        .firstOrNull { !it.get("syncedLyrics").isJsonNullOrBlank() }
                        ?: arr[0].asJsonObject
                    parseLyricsObject(best)
                }
            }.getOrNull() ?: LyricsResult()

            cache[trackId] = searched
            searched
        }

    private fun fetchJsonObject(url: String) = run {
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", "SpotTune/1.0 (Android Music Player)")
            .build()
        client.newCall(request).execute().use { resp ->
            if (!resp.isSuccessful) return@use null
            val body = resp.body?.string() ?: return@use null
            JsonParser.parseString(body).takeIf { it.isJsonObject }?.asJsonObject
        }
    }

    private fun parseLyricsObject(obj: com.google.gson.JsonObject): LyricsResult {
        val synced = obj.get("syncedLyrics")?.takeIf { !it.isJsonNull }?.asString.orEmpty()
        val plain = obj.get("plainLyrics")?.takeIf { !it.isJsonNull }?.asString.orEmpty()
        return LyricsResult(
            syncedLines = parseLrc(synced),
            plainLyrics = plain,
            source = "LRCLIB"
        )
    }

    private fun com.google.gson.JsonElement?.isJsonNullOrBlank(): Boolean =
        this == null || this.isJsonNull || this.asString.isBlank()

    private fun cleanQuery(title: String): String {
        return title
            .replace(Regex("\\((official|lyric|audio|video|hd|4k|visualizer|remastered).*?\\)", RegexOption.IGNORE_CASE), "")
            .replace(Regex("\\[(official|lyric|audio|video|hd|4k|visualizer|remastered).*?]", RegexOption.IGNORE_CASE), "")
            .replace(Regex("\\bfeat\\.?.*$", RegexOption.IGNORE_CASE), "")
            .replace(Regex("\\bft\\.?.*$", RegexOption.IGNORE_CASE), "")
            .trim()
    }

    private fun cleanArtist(artist: String): String {
        return artist
            .replace(Regex(" - Topic$", RegexOption.IGNORE_CASE), "")
            .replace(Regex("VEVO$", RegexOption.IGNORE_CASE), "")
            .trim()
    }

    private fun encode(s: String): String = URLEncoder.encode(s, "UTF-8")

    companion object {
        private val LRC_REGEX = Regex("\\[(\\d{1,2}):(\\d{2})(?:[.:](\\d{1,3}))?](.*)")

        fun parseLrc(lrc: String): List<LyricLine> {
            if (lrc.isBlank()) return emptyList()
            val lines = mutableListOf<LyricLine>()
            for (raw in lrc.lineSequence()) {
                val match = LRC_REGEX.find(raw.trim()) ?: continue
                val min = match.groupValues[1].toLongOrNull() ?: continue
                val sec = match.groupValues[2].toLongOrNull() ?: continue
                val fracRaw = match.groupValues[3]
                val millis = when (fracRaw.length) {
                    0 -> 0L
                    1 -> (fracRaw.toLongOrNull() ?: 0L) * 100
                    2 -> (fracRaw.toLongOrNull() ?: 0L) * 10
                    else -> fracRaw.take(3).toLongOrNull() ?: 0L
                }
                val text = match.groupValues[4].trim()
                val timeMs = min * 60_000L + sec * 1_000L + millis
                lines.add(LyricLine(timeMs = timeMs, text = text.ifEmpty { "♪" }))
            }
            return lines.sortedBy { it.timeMs }
        }
    }
}

