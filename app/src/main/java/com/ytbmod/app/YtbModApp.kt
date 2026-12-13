package com.ytbmod.app

import android.app.Application
import com.ytbmod.app.data.LocalLibraryRepository
import com.ytbmod.app.data.OfflineDownloadManager
import com.ytbmod.app.data.SponsorBlockRepository
import com.ytbmod.app.data.YouTubeRepository

class YtbModApp : Application() {

    lateinit var youTubeRepository: YouTubeRepository
        private set

    lateinit var localLibraryRepository: LocalLibraryRepository
        private set

    lateinit var sponsorBlockRepository: SponsorBlockRepository
        private set

    lateinit var offlineDownloadManager: OfflineDownloadManager
        private set

    override fun onCreate() {
        super.onCreate()
        instance = this
        youTubeRepository = YouTubeRepository()
        localLibraryRepository = LocalLibraryRepository(this)
        sponsorBlockRepository = SponsorBlockRepository()
        offlineDownloadManager = OfflineDownloadManager(this, localLibraryRepository)
    }

    companion object {
        lateinit var instance: YtbModApp
            private set
    }
}
