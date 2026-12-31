package com.nitinkashyap.spottune.data.update

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.google.gson.JsonParser
import com.nitinkashyap.spottune.BuildConfig
import com.nitinkashyap.spottune.MainActivity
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
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit

data class AppUpdateInfo(
    val versionTag: String,
    val versionName: String,
    val releaseNotes: String,
    val apkDownloadUrl: String,
    val apkSizeBytes: Long
)

data class UpdateUiState(
    val isChecking: Boolean = false,
    val availableUpdate: AppUpdateInfo? = null,
    val showDialog: Boolean = false,
    val isDownloading: Boolean = false,
    val downloadProgress: Float = 0f,
    val downloadedApkPath: String? = null,
    val statusMessage: String? = null,
    val errorMessage: String? = null,
    val needsInstallPermission: Boolean = false
)

class AppUpdateManager(private val context: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    private val _state = MutableStateFlow(UpdateUiState())
    val state: StateFlow<UpdateUiState> = _state.asStateFlow()

    init {
        createNotificationChannel()
    }

    fun checkForUpdates(manual: Boolean = false) {
        if (_state.value.isChecking || _state.value.isDownloading) return
        _state.update {
            it.copy(
                isChecking = true,
                errorMessage = null,
                statusMessage = if (manual) "Checking for updates..." else null
            )
        }

        scope.launch {
            try {
                val request = Request.Builder()
                    .url(LATEST_RELEASE_API)
                    .header("Accept", "application/vnd.github+json")
                    .header("User-Agent", "TunePulse/${BuildConfig.VERSION_NAME}")
                    .build()

                val info = httpClient.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        throw IllegalStateException("HTTP ${response.code}")
                    }
                    val body = response.body?.string() ?: return@use null
                    val obj = JsonParser.parseString(body).asJsonObject
                    val tag = obj.get("tag_name")?.takeIf { !it.isJsonNull }?.asString ?: return@use null
                    val notes = obj.get("body")?.takeIf { !it.isJsonNull }?.asString.orEmpty()
                    val assets = obj.getAsJsonArray("assets") ?: return@use null

                    var apkUrl: String? = null
                    var apkSize = 0L
                    for (el in assets) {
                        val asset = el.asJsonObject
                        val name = asset.get("name")?.asString.orEmpty()
                        if (name.endsWith(".apk", ignoreCase = true)) {
                            apkUrl = asset.get("browser_download_url")?.asString
                            apkSize = asset.get("size")?.asLong ?: 0L
                            break
                        }
                    }
                    if (apkUrl.isNullOrBlank()) return@use null

                    val cleanRemote = tag.removePrefix("v").removePrefix("V").trim()
                    AppUpdateInfo(
                        versionTag = tag,
                        versionName = cleanRemote,
                        releaseNotes = notes.trim(),
                        apkDownloadUrl = apkUrl,
                        apkSizeBytes = apkSize
                    )
                }

                if (info != null && isNewerVersion(info.versionName, BuildConfig.VERSION_NAME)) {
                    _state.update {
                        it.copy(
                            isChecking = false,
                            availableUpdate = info,
                            showDialog = true,
                            statusMessage = null
                        )
                    }
                    postUpdateAvailableNotification(info)
                } else {
                    _state.update {
                        it.copy(
                            isChecking = false,
                            availableUpdate = null,
                            statusMessage = if (manual) "You're on the latest version (v${BuildConfig.VERSION_NAME})" else null
                        )
                    }
                }
            } catch (e: Exception) {
                _state.update {
                    it.copy(
                        isChecking = false,
                        statusMessage = null,
                        errorMessage = if (manual) "Couldn't check for updates. Try again later." else null
                    )
                }
            }
        }
    }

    fun downloadAndInstallUpdate() {
        val update = _state.value.availableUpdate ?: return
        if (_state.value.isDownloading) return

        _state.value.downloadedApkPath?.let { path ->
            val file = File(path)
            if (file.exists() && file.length() > 100_000L) {
                launchInstaller(file)
                return
            }
        }

        _state.update {
            it.copy(
                isDownloading = true,
                downloadProgress = 0.02f,
                errorMessage = null,
                needsInstallPermission = false
            )
        }

        scope.launch {
            try {
                val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }

                updatesDir.listFiles()?.forEach { runCatching { it.delete() } }

                val tempFile = File(updatesDir, "TunePulse.part")
                val apkFile = File(updatesDir, "TunePulse.apk")

                val request = Request.Builder()
                    .url(update.apkDownloadUrl)
                    .header("User-Agent", "TunePulse/${BuildConfig.VERSION_NAME}")
                    .build()

                httpClient.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        throw IllegalStateException("Download failed (HTTP ${response.code})")
                    }
                    val body = response.body ?: throw IllegalStateException("Empty download")
                    val total = body.contentLength().coerceAtLeast(update.apkSizeBytes).coerceAtLeast(0L)
                    var readTotal = 0L
                    var lastNotifyMs = 0L

                    body.byteStream().use { input ->
                        FileOutputStream(tempFile).use { output ->
                            val buf = ByteArray(16 * 1024)
                            var n: Int
                            while (input.read(buf).also { n = it } != -1) {
                                output.write(buf, 0, n)
                                readTotal += n
                                val now = System.currentTimeMillis()
                                if (now - lastNotifyMs > 150L) {
                                    lastNotifyMs = now
                                    val fraction = if (total > 0L) {
                                        (readTotal.toFloat() / total.toFloat()).coerceIn(0.02f, 0.99f)
                                    } else {
                                        0.5f
                                    }
                                    _state.update { it.copy(downloadProgress = fraction) }
                                    postDownloadProgressNotification(update.versionTag, (fraction * 100).toInt())
                                }
                            }
                        }
                    }
                }

                if (apkFile.exists()) apkFile.delete()
                if (!tempFile.renameTo(apkFile)) {
                    tempFile.copyTo(apkFile, overwrite = true)
                    tempFile.delete()
                }

                _state.update {
                    it.copy(
                        isDownloading = false,
                        downloadProgress = 1f,
                        downloadedApkPath = apkFile.absolutePath
                    )
                }
                cancelUpdateNotification()
                launchInstaller(apkFile)
            } catch (e: Exception) {
                cancelUpdateNotification()
                _state.update {
                    it.copy(
                        isDownloading = false,
                        downloadProgress = 0f,
                        errorMessage = "Update download failed: ${e.message ?: "Network error"}"
                    )
                }
            }
        }
    }

    fun launchInstaller(apkFile: File) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !context.packageManager.canRequestPackageInstalls()) {
            _state.update { it.copy(needsInstallPermission = true) }
            val settingsIntent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}")
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            runCatching { context.startActivity(settingsIntent) }
            return
        }

        _state.update { it.copy(needsInstallPermission = false) }
        val apkUri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apkFile
        )
        val installIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(apkUri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(installIntent) }
            .onFailure { err ->
                _state.update {
                    it.copy(errorMessage = "Unable to launch installer: ${err.message}")
                }
            }
    }

    fun openUpdateDialog() {
        if (_state.value.availableUpdate != null) {
            _state.update { it.copy(showDialog = true) }
        }
    }

    fun dismissDialog() {
        _state.update { it.copy(showDialog = false) }
    }

    fun clearStatusMessage() {
        _state.update { it.copy(statusMessage = null, errorMessage = null) }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "App Updates",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Notifies when a new version of TunePulse is ready to install"
            }
            val manager = context.getSystemService(NotificationManager::class.java)
            manager?.createNotificationChannel(channel)
        }
    }

    private fun canPostNotifications(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    private fun postUpdateAvailableNotification(info: AppUpdateInfo) {
        if (!canPostNotifications()) return
        val tapIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_UPDATE, true)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            UPDATE_NOTIFICATION_ID,
            tapIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_sys_download_done)
            .setContentTitle("TunePulse ${info.versionTag} is available!")
            .setContentText("Tap to download and install the latest update.")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(UPDATE_NOTIFICATION_ID, notification)
        }
    }

    private fun postDownloadProgressNotification(versionTag: String, percent: Int) {
        if (!canPostNotifications()) return
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_sys_download)
            .setContentTitle("Downloading TunePulse $versionTag")
            .setContentText("$percent% complete")
            .setProgress(100, percent.coerceIn(0, 100), false)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(UPDATE_NOTIFICATION_ID, notification)
        }
    }

    private fun cancelUpdateNotification() {
        runCatching {
            NotificationManagerCompat.from(context).cancel(UPDATE_NOTIFICATION_ID)
        }
    }

    companion object {
        const val CHANNEL_ID = "tunepulse_updates"
        const val UPDATE_NOTIFICATION_ID = 4401
        const val EXTRA_OPEN_UPDATE = "extra_open_update"
        private const val LATEST_RELEASE_API =
            "https://api.github.com/repos/nitinkashyap123/TunePulse/releases/latest"

        fun isNewerVersion(remote: String, local: String): Boolean {
            val rParts = remote.split(".").map { it.filter(Char::isDigit).toIntOrNull() ?: 0 }
            val lParts = local.split(".").map { it.filter(Char::isDigit).toIntOrNull() ?: 0 }
            val max = maxOf(rParts.size, lParts.size)
            for (i in 0 until max) {
                val r = rParts.getOrElse(i) { 0 }
                val l = lParts.getOrElse(i) { 0 }
                if (r > l) return true
                if (r < l) return false
            }
            return false
        }
    }
}

