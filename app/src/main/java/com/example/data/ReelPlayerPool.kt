package com.example.data

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.database.StandaloneDatabaseProvider
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.cache.LeastRecentlyUsedCacheEvictor
import androidx.media3.datasource.cache.SimpleCache
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import java.io.File

/**
 * Bounded Media3 ExoPlayer pool (active + up to 1 preloaded player) backed by a
 * shared 100 MB LRU disk cache for progressive MP4 and HLS Reels playback.
 */
@OptIn(UnstableApi::class)
class ReelPlayerPool(context: Context) {

    private val appContext = context.applicationContext
    private val players = LinkedHashMap<String, ExoPlayer>(3, 0.75f, true)
    private var activeUrl: String? = null
    private val maxPoolSize = 2

    private val cacheDataSourceFactory: CacheDataSource.Factory by lazy {
        val cache = getOrCreateCache(appContext)
        val httpFactory = DefaultHttpDataSource.Factory()
            .setAllowCrossProtocolRedirects(true)
            .setConnectTimeoutMs(10_000)
            .setReadTimeoutMs(15_000)
        val upstreamFactory = DefaultDataSource.Factory(appContext, httpFactory)
        CacheDataSource.Factory()
            .setCache(cache)
            .setUpstreamDataSourceFactory(upstreamFactory)
            .setFlags(CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR)
    }

    fun getOrCreatePlayer(url: String): ExoPlayer {
        val existing = players[url]
        if (existing != null) {
            return existing
        }
        while (players.size >= maxPoolSize) {
            val lruEntry = players.entries.firstOrNull { it.key != activeUrl } ?: players.entries.firstOrNull()
            if (lruEntry != null) {
                runCatching {
                    lruEntry.value.stop()
                    lruEntry.value.release()
                }
                players.remove(lruEntry.key)
            } else {
                break
            }
        }
        val mediaSourceFactory = DefaultMediaSourceFactory(appContext)
            .setDataSourceFactory(cacheDataSourceFactory)
        val player = ExoPlayer.Builder(appContext)
            .setMediaSourceFactory(mediaSourceFactory)
            .build()
            .apply {
                repeatMode = Player.REPEAT_MODE_ONE
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(C.USAGE_MEDIA)
                        .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
                        .build(),
                    false
                )
                setMediaItem(MediaItem.fromUri(Uri.parse(url)))
                prepare()
                playWhenReady = false
            }
        players[url] = player
        return player
    }

    fun activate(url: String, muted: Boolean, autoPlay: Boolean): ExoPlayer {
        activeUrl = url
        players.forEach { (key, p) ->
            if (key != url && p.isPlaying) {
                p.pause()
                p.playWhenReady = false
            }
        }
        val active = getOrCreatePlayer(url)
        active.volume = if (muted) 0f else 1f
        if (active.playbackState == Player.STATE_IDLE) {
            active.prepare()
        }
        active.playWhenReady = autoPlay
        return active
    }

    fun preload(url: String?) {
        if (url.isNullOrBlank() || url == activeUrl || players.containsKey(url)) return
        if (!url.startsWith("https://")) return
        runCatching {
            val preloaded = getOrCreatePlayer(url)
            preloaded.volume = 0f
            preloaded.playWhenReady = false
        }.onFailure {
            Log.d(TAG, "Preload skipped: ${it.message}")
        }
    }

    fun setMuted(muted: Boolean) {
        activeUrl?.let { url ->
            players[url]?.volume = if (muted) 0f else 1f
        }
    }

    fun retry(url: String) {
        players[url]?.let { player ->
            player.prepare()
            player.playWhenReady = true
        }
    }

    fun pauseAll() {
        players.values.forEach { p ->
            runCatching {
                p.playWhenReady = false
                p.pause()
            }
        }
    }

    fun resumeActive() {
        activeUrl?.let { url ->
            players[url]?.let { p ->
                if (p.playbackState == Player.STATE_IDLE) p.prepare()
                p.playWhenReady = true
            }
        }
    }

    fun releaseAll() {
        players.values.forEach { p ->
            runCatching {
                p.stop()
                p.release()
            }
        }
        players.clear()
        activeUrl = null
    }

    companion object {
        private const val TAG = "ReelPlayerPool"
        private const val MAX_CACHE_BYTES = 100L * 1024L * 1024L

        @Volatile
        private var sharedCache: SimpleCache? = null

        private fun getOrCreateCache(context: Context): SimpleCache {
            return sharedCache ?: synchronized(this) {
                sharedCache ?: run {
                    val dir = File(context.cacheDir, "reels_cache")
                    val evictor = LeastRecentlyUsedCacheEvictor(MAX_CACHE_BYTES)
                    val dbProvider = StandaloneDatabaseProvider(context)
                    SimpleCache(dir, evictor, dbProvider).also { sharedCache = it }
                }
            }
        }

        fun readableError(error: PlaybackException): String = when (error.errorCode) {
            PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED,
            PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT -> "Network error while loading video."
            PlaybackException.ERROR_CODE_IO_FILE_NOT_FOUND,
            PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS -> "Video source unavailable."
            else -> "Couldn't play this video. Tap to retry."
        }
    }
}
