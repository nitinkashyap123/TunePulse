package com.nitinkashyap.spottune.player

import android.content.Context
import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.cache.CacheWriter
import com.nitinkashyap.spottune.data.model.Track
import com.nitinkashyap.spottune.data.repository.MusicRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap

@OptIn(UnstableApi::class)
class AudioPrefetcher(
    private val context: Context,
    private val repository: MusicRepository
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var activeJob: Job? = null
    private val prefetchedTrackIds = ConcurrentHashMap.newKeySet<String>()

    fun preloadUpcoming(tracks: List<Track>) {
        if (tracks.isEmpty()) return
        activeJob?.cancel()
        activeJob = scope.launch {
            for (track in tracks) {
                if (track.isLocal || track.isDownloaded) continue
                try {

                    val resolved = repository.prefetchStreamUrl(track)

                    runCatching { repository.getLyrics(track) }

                    if (resolved != null && !resolved.isHls && prefetchedTrackIds.add(track.id)) {
                        val cacheDataSource = AudioCacheProvider.createCacheDataSourceFactory(context)
                            .createDataSource()
                        val dataSpec = DataSpec.Builder()
                            .setUri(Uri.parse(resolved.url))
                            .setKey(track.id)
                            .setPosition(0L)
                            .setLength(PREFETCH_BYTES)
                            .build()

                        val writer = CacheWriter(cacheDataSource, dataSpec, ByteArray(16 * 1024), null)
                        runCatching { writer.cache() }.onFailure { err ->

                            prefetchedTrackIds.remove(track.id)
                            if (err is CancellationException) throw err
                        }
                    }
                } catch (ce: CancellationException) {
                    throw ce
                } catch (_: Exception) {

                }
            }
        }
    }

    fun release() {
        activeJob?.cancel()
    }

    companion object {
        private const val PREFETCH_BYTES = 1_536_000L
    }
}

