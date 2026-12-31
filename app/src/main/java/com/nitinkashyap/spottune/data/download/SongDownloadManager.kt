package com.nitinkashyap.spottune.data.download

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.nitinkashyap.spottune.data.local.SongEntity
import com.nitinkashyap.spottune.data.local.SpotTuneDao
import com.nitinkashyap.spottune.data.model.DownloadProgress
import com.nitinkashyap.spottune.data.model.DownloadStatus
import com.nitinkashyap.spottune.data.model.Track
import com.nitinkashyap.spottune.data.remote.OkHttpDownloader
import com.nitinkashyap.spottune.data.remote.YouTubeMusicService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

class SongDownloadManager(
    private val context: Context,
    private val dao: SpotTuneDao,
    private val youTubeService: YouTubeMusicService
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .followRedirects(true)
        .build()

    private val downloadsDir: File by lazy {
        File(context.filesDir, "downloads").apply { mkdirs() }
    }

    private val activeJobs = ConcurrentHashMap<String, Boolean>()

    private val _progressMap = MutableStateFlow<Map<String, DownloadProgress>>(emptyMap())
    val progressMap: StateFlow<Map<String, DownloadProgress>> = _progressMap.asStateFlow()

    fun enqueueDownload(track: Track) {
        if (track.isLocal || activeJobs.containsKey(track.id)) return
        activeJobs[track.id] = true

        updateProgress(
            DownloadProgress(
                trackId = track.id,
                progress = 0f,
                status = DownloadStatus.QUEUED
            )
        )

        scope.launch {
            try {
                dao.insertSongIgnore(SongEntity.fromTrack(track))

                updateProgress(
                    DownloadProgress(
                        trackId = track.id,
                        progress = 0.02f,
                        status = DownloadStatus.DOWNLOADING
                    )
                )

                val candidates = youTubeService.resolveAudioCandidates(track.id, forceRefresh = true)
                    .filter { !it.isHls }
                if (candidates.isEmpty()) {
                    throw IllegalStateException("No downloadable audio stream found")
                }

                var savedFile: File? = null
                var savedExt = "m4a"
                var savedMime = "audio/mp4"
                var lastError: Exception? = null

                for (resolved in candidates) {
                    val tempFile = File(downloadsDir, "${track.id}.part")
                    val finalFile = File(downloadsDir, "${track.id}.${resolved.formatExtension}")
                    try {
                        val request = Request.Builder()
                            .url(resolved.url)
                            .header("User-Agent", OkHttpDownloader.USER_AGENT)
                            .header("Origin", "https://www.youtube.com")
                            .header("Referer", "https://www.youtube.com/")
                            .build()

                        var totalBytes = 0L
                        var downloadedBytes = 0L

                        httpClient.newCall(request).execute().use { response ->
                            if (!response.isSuccessful) {
                                throw IllegalStateException("HTTP ${response.code}")
                            }
                            val body = response.body ?: throw IllegalStateException("Empty body")
                            totalBytes = body.contentLength().coerceAtLeast(0L)

                            body.byteStream().use { input ->
                                FileOutputStream(tempFile).use { output ->
                                    val buffer = ByteArray(16 * 1024)
                                    var bytesRead: Int
                                    var lastEmit = 0L
                                    while (input.read(buffer).also { bytesRead = it } != -1) {
                                        output.write(buffer, 0, bytesRead)
                                        downloadedBytes += bytesRead
                                        val now = System.currentTimeMillis()
                                        if (now - lastEmit > 120L) {
                                            lastEmit = now
                                            val fraction = if (totalBytes > 0L) {
                                                (downloadedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0.02f, 0.96f)
                                            } else {
                                                0.5f
                                            }
                                            updateProgress(
                                                DownloadProgress(
                                                    trackId = track.id,
                                                    progress = fraction,
                                                    status = DownloadStatus.DOWNLOADING,
                                                    downloadedBytes = downloadedBytes,
                                                    totalBytes = totalBytes
                                                )
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (finalFile.exists()) finalFile.delete()
                        if (!tempFile.renameTo(finalFile)) {
                            tempFile.copyTo(finalFile, overwrite = true)
                            tempFile.delete()
                        }

                        savedFile = finalFile
                        savedExt = resolved.formatExtension
                        savedMime = resolved.mimeType
                        break
                    } catch (e: Exception) {
                        tempFile.delete()
                        lastError = e
                    }
                }

                val finalFile = savedFile ?: throw (lastError ?: IllegalStateException("Download failed"))
                val publicUri = exportToMusicFolder(track, finalFile, savedExt, savedMime)

                dao.markDownloaded(
                    id = track.id,
                    localPath = finalFile.absolutePath,
                    publicUri = publicUri,
                    format = savedExt,
                    sizeBytes = finalFile.length(),
                    downloadedAt = System.currentTimeMillis()
                )

                updateProgress(
                    DownloadProgress(
                        trackId = track.id,
                        progress = 1f,
                        status = DownloadStatus.DOWNLOADED,
                        downloadedBytes = finalFile.length(),
                        totalBytes = finalFile.length()
                    )
                )
            } catch (e: Exception) {
                updateProgress(
                    DownloadProgress(
                        trackId = track.id,
                        progress = 0f,
                        status = DownloadStatus.FAILED,
                        error = e.message ?: "Download failed"
                    )
                )
            } finally {
                activeJobs.remove(track.id)
            }
        }
    }

    fun deleteDownload(trackId: String) {
        scope.launch {
            val entity = dao.getSongById(trackId)
            if (entity?.isLocal == true) return@launch
            entity?.localFilePath?.let { path ->
                runCatching { File(path).delete() }
            }
            entity?.publicUri?.let { uriStr ->
                runCatching {
                    context.contentResolver.delete(Uri.parse(uriStr), null, null)
                }
            }
            dao.clearDownload(trackId)
            _progressMap.update { it - trackId }
        }
    }

    private fun exportToMusicFolder(
        track: Track,
        sourceFile: File,
        ext: String,
        mimeType: String
    ): String? = runCatching {
        val safeName = buildSafeFileName("${track.artist} - ${track.title}", ext)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Audio.Media.DISPLAY_NAME, safeName)
                put(MediaStore.Audio.Media.TITLE, track.title)
                put(MediaStore.Audio.Media.ARTIST, track.artist)
                put(MediaStore.Audio.Media.MIME_TYPE, mimeType)
                put(MediaStore.Audio.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MUSIC}/TunePulse")
                put(MediaStore.Audio.Media.IS_MUSIC, 1)
                put(MediaStore.Audio.Media.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, values)
                ?: return@runCatching null
            resolver.openOutputStream(uri)?.use { output ->
                FileInputStream(sourceFile).use { input ->
                    input.copyTo(output)
                }
            }
            values.clear()
            values.put(MediaStore.Audio.Media.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
            uri.toString()
        } else {
            @Suppress("DEPRECATION")
            val dir = File(
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MUSIC),
                "TunePulse"
            ).apply { mkdirs() }
            val dest = File(dir, safeName)
            sourceFile.copyTo(dest, overwrite = true)
            Uri.fromFile(dest).toString()
        }
    }.getOrNull()

    private fun buildSafeFileName(raw: String, ext: String): String {
        val cleaned = raw
            .replace(Regex("[\\\\/:*?\"<>|]"), "_")
            .replace(Regex("\\s+"), " ")
            .trim()
            .take(80)
            .ifBlank { "TunePulse_Track" }
        return "$cleaned.$ext"
    }

    private fun updateProgress(progress: DownloadProgress) {
        _progressMap.update { it + (progress.trackId to progress) }
    }
}

