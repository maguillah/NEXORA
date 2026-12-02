package com.example

import android.app.Application
import com.example.core.ads.NexoraAdManager
import com.example.core.datastore.SessionPreferences
import com.example.core.media.NexoraPlayerManager
import com.example.core.network.SupabaseClientFactory
import com.example.data.repository.AuthRepository
import com.example.data.repository.SeriesRepository
import com.example.data.repository.SocialRepository
import com.example.data.repository.VideoRepository

class AppContainer(application: Application) {
    val sessionPreferences = SessionPreferences(application)
    val clientFactory = SupabaseClientFactory(sessionPreferences)
    val playerManager = NexoraPlayerManager(application)
    val adManager = NexoraAdManager(application)

    val authRepository = AuthRepository(clientFactory, sessionPreferences)
    val videoRepository = VideoRepository(clientFactory, sessionPreferences)
    val seriesRepository = SeriesRepository(clientFactory, sessionPreferences)
    val socialRepository = SocialRepository(clientFactory, sessionPreferences)
}

class NexoraApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        container.adManager.initialize()
    }
}
