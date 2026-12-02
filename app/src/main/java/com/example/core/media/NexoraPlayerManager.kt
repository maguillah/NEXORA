package com.example.core.media

import android.content.Context
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.database.StandaloneDatabaseProvider
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.cache.LeastRecentlyUsedCacheEvictor
import androidx.media3.datasource.cache.SimpleCache
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File

data class PlayerPlaybackState(
    val currentUrl: String? = null,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val isMuted: Boolean = false,
    val errorMessage: String? = null
)

@OptIn(UnstableApi::class)
class NexoraPlayerManager(private val context: Context) {

    private val appContext = context.applicationContext
    private var cache: SimpleCache? = null
    private var databaseProvider: StandaloneDatabaseProvider? = null
    private var currentCacheLimitMb: Int = 150
    private var currentDataSaver: Boolean = false

    private var exoPlayer: ExoPlayer? = null
    private var activeMediaUrl: String? = null

    private val _playbackState = MutableStateFlow(PlayerPlaybackState())
    val playbackState: StateFlow<PlayerPlaybackState> = _playbackState.asStateFlow()

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            _playbackState.value = _playbackState.value.copy(isPlaying = isPlaying)
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            _playbackState.value = _playbackState.value.copy(
                isBuffering = playbackState == Player.STATE_BUFFERING,
                errorMessage = if (playbackState == Player.STATE_READY) null else _playbackState.value.errorMessage
            )
        }

        override fun onPlayerError(error: PlaybackException) {
            _playbackState.value = _playbackState.value.copy(
                isBuffering = false,
                isPlaying = false,
                errorMessage = when (error.errorCode) {
                    PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED,
                    PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT ->
                        "Falha de conexão ao carregar o vídeo."
                    else -> "Não foi possível reproduzir este vídeo."
                }
            )
        }
    }

    @Synchronized
    private fun getOrCreateCache(cacheLimitMb: Int): SimpleCache {
        if (cache == null) {
            currentCacheLimitMb = cacheLimitMb.coerceIn(50, 500)
            val cacheDir = File(appContext.cacheDir, "nexora_video_cache")
            if (!cacheDir.exists()) cacheDir.mkdirs()
            val dbProvider = StandaloneDatabaseProvider(appContext)
            databaseProvider = dbProvider
            cache = SimpleCache(
                cacheDir,
                LeastRecentlyUsedCacheEvictor(currentCacheLimitMb.toLong() * 1024L * 1024L),
                dbProvider
            )
        }
        return cache!!
    }

    @Synchronized
    fun configureSettings(cacheLimitMb: Int, dataSaverMode: Boolean) {
        val normalizedMb = cacheLimitMb.coerceIn(50, 500)
        if (normalizedMb != currentCacheLimitMb && exoPlayer == null) {
            releaseCache()
            currentCacheLimitMb = normalizedMb
        }
        if (dataSaverMode != currentDataSaver) {
            currentDataSaver = dataSaverMode
            // Recreate player on next play if data-saver changed
            releasePlayer()
        }
    }

    @Synchronized
    fun acquirePlayer(): ExoPlayer {
        exoPlayer?.let { return it }

        val activeCache = getOrCreateCache(currentCacheLimitMb)
        val httpFactory = DefaultHttpDataSource.Factory()
            .setConnectTimeoutMs(12_000)
            .setReadTimeoutMs(15_000)
            .setAllowCrossProtocolRedirects(false)

        val cacheDataSourceFactory = CacheDataSource.Factory()
            .setCache(activeCache)
            .setUpstreamDataSourceFactory(httpFactory)
            .setFlags(CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR)

        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(
                if (currentDataSaver) 1500 else 2500,
                if (currentDataSaver) 8000 else 18000,
                1000,
                2000
            )
            .setPrioritizeTimeOverSizeThresholds(true)
            .build()

        val player = ExoPlayer.Builder(appContext)
            .setMediaSourceFactory(DefaultMediaSourceFactory(cacheDataSourceFactory))
            .setLoadControl(loadControl)
            .build()
            .apply {
                repeatMode = Player.REPEAT_MODE_ONE
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(C.USAGE_MEDIA)
                        .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
                        .build(),
                    true
                )
                volume = if (_playbackState.value.isMuted) 0f else 1f
                addListener(playerListener)
            }

        exoPlayer = player
        return player
    }

    fun playVideo(
        url: String,
        autoPlay: Boolean = true,
        repeatOne: Boolean = true,
        startPositionMs: Long = 0L
    ): ExoPlayer {
        val player = acquirePlayer()
        player.repeatMode = if (repeatOne) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF

        if (activeMediaUrl != url || player.playbackState == Player.STATE_IDLE) {
            activeMediaUrl = url
            _playbackState.value = _playbackState.value.copy(
                currentUrl = url,
                isBuffering = true,
                errorMessage = null
            )
            player.setMediaItem(MediaItem.fromUri(url))
            if (startPositionMs > 0L) {
                player.seekTo(startPositionMs)
            }
            player.prepare()
        }
        player.playWhenReady = autoPlay
        return player
    }

    fun retryCurrent() {
        val url = activeMediaUrl ?: return
        val player = acquirePlayer()
        _playbackState.value = _playbackState.value.copy(isBuffering = true, errorMessage = null)
        player.setMediaItem(MediaItem.fromUri(url))
        player.prepare()
        player.playWhenReady = true
    }

    fun togglePlayPause() {
        val player = exoPlayer ?: return
        if (player.isPlaying) {
            player.pause()
        } else {
            player.play()
        }
    }

    fun setMuted(muted: Boolean) {
        _playbackState.value = _playbackState.value.copy(isMuted = muted)
        exoPlayer?.volume = if (muted) 0f else 1f
    }

    fun pause() {
        exoPlayer?.pause()
    }

    fun currentPositionMs(): Long = exoPlayer?.currentPosition ?: 0L

    fun durationMs(): Long = exoPlayer?.duration?.coerceAtLeast(0L) ?: 0L

    @Synchronized
    fun releasePlayer() {
        exoPlayer?.let { player ->
            player.removeListener(playerListener)
            player.stop()
            player.release()
        }
        exoPlayer = null
        activeMediaUrl = null
        _playbackState.value = _playbackState.value.copy(
            currentUrl = null,
            isPlaying = false,
            isBuffering = false
        )
    }

    fun getCacheUsageMb(): Float {
        val cacheDir = File(appContext.cacheDir, "nexora_video_cache")
        if (!cacheDir.exists()) return 0f
        val totalBytes = cacheDir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
        return totalBytes / (1024f * 1024f)
    }

    @Synchronized
    fun clearCache() {
        releasePlayer()
        releaseCache()
        val cacheDir = File(appContext.cacheDir, "nexora_video_cache")
        if (cacheDir.exists()) {
            cacheDir.deleteRecursively()
        }
    }

    private fun releaseCache() {
        runCatching { cache?.release() }
        cache = null
        runCatching { databaseProvider?.close() }
        databaseProvider = null
    }
}
