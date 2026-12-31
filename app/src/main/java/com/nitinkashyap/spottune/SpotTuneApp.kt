package com.nitinkashyap.spottune

import android.app.Application
import com.nitinkashyap.spottune.data.download.SongDownloadManager
import com.nitinkashyap.spottune.data.local.LocalMusicRepository
import com.nitinkashyap.spottune.data.local.SpotTuneDatabase
import com.nitinkashyap.spottune.data.remote.LyricsService
import com.nitinkashyap.spottune.data.remote.OkHttpDownloader
import com.nitinkashyap.spottune.data.remote.YouTubeMusicService
import com.nitinkashyap.spottune.data.repository.MusicRepository
import com.nitinkashyap.spottune.data.update.AppUpdateManager
import com.nitinkashyap.spottune.player.PlayerController
import org.schabi.newpipe.extractor.NewPipe
import org.schabi.newpipe.extractor.localization.ContentCountry
import org.schabi.newpipe.extractor.localization.Localization
import java.util.Locale

class SpotTuneApp : Application() {

    lateinit var database: SpotTuneDatabase
        private set
    lateinit var youTubeService: YouTubeMusicService
        private set
    lateinit var lyricsService: LyricsService
        private set
    lateinit var downloadManager: SongDownloadManager
        private set
    lateinit var localMusicRepository: LocalMusicRepository
        private set
    lateinit var repository: MusicRepository
        private set
    lateinit var playerController: PlayerController
        private set
    lateinit var updateManager: AppUpdateManager
        private set

    override fun onCreate() {
        super.onCreate()

        val locale = Locale.getDefault()
        val language = locale.language.ifBlank { "en" }
        val country = locale.country.ifBlank { "US" }
        NewPipe.init(
            OkHttpDownloader(),
            Localization(language, country),
            ContentCountry(country)
        )

        database = SpotTuneDatabase.getInstance(this)
        youTubeService = YouTubeMusicService()
        lyricsService = LyricsService()
        downloadManager = SongDownloadManager(this, database.dao(), youTubeService)
        localMusicRepository = LocalMusicRepository(this)
        repository = MusicRepository(
            dao = database.dao(),
            youTubeService = youTubeService,
            lyricsService = lyricsService,
            downloadManager = downloadManager,
            localMusicRepository = localMusicRepository
        )
        playerController = PlayerController(this, repository)
        updateManager = AppUpdateManager(this)
    }

    override fun onTerminate() {
        playerController.release()
        super.onTerminate()
    }
}

