package com.ytbmod.app.player

import android.content.Context
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.database.StandaloneDatabaseProvider
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.cache.LeastRecentlyUsedCacheEvictor
import androidx.media3.datasource.cache.SimpleCache
import androidx.media3.datasource.okhttp.OkHttpDataSource
import com.ytbmod.app.data.OkHttpDownloader
import java.io.File

@OptIn(UnstableApi::class)
object MediaCacheManager {

    private const val MAX_CACHE_BYTES: Long = 300L * 1024L * 1024L // 300 MB Disk Cache

    @Volatile
    private var simpleCache: SimpleCache? = null

    private fun cacheDir(context: Context): File = File(context.cacheDir, "anhytb_media_cache")

    fun getCache(context: Context): SimpleCache {
        return simpleCache ?: synchronized(this) {
            simpleCache ?: run {
                val dir = cacheDir(context.applicationContext)
                if (!dir.exists()) dir.mkdirs()
                val evictor = LeastRecentlyUsedCacheEvictor(MAX_CACHE_BYTES)
                val dbProvider = StandaloneDatabaseProvider(context.applicationContext)
                SimpleCache(dir, evictor, dbProvider).also { simpleCache = it }
            }
        }
    }

    fun buildCacheDataSourceFactory(context: Context): CacheDataSource.Factory {
        val rawOkHttpFactory = OkHttpDataSource.Factory(OkHttpDownloader.streamOkHttpClient)
            .setUserAgent(OkHttpDownloader.USER_AGENT)

        // Chia mảnh 2 MB cho googlevideo.com để phá giới hạn bóp băng thông YouTube CDN!
        val chunkedUpstreamFactory = YoutubeChunkedDataSource.Factory(
            upstreamFactory = rawOkHttpFactory,
            chunkSizeBytes = YoutubeChunkedDataSource.DEFAULT_CHUNK_SIZE_BYTES
        )

        return CacheDataSource.Factory()
            .setCache(getCache(context))
            .setUpstreamDataSourceFactory(chunkedUpstreamFactory)
            .setFlags(CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR)
    }

    fun getCacheSizeBytes(context: Context): Long {
        return runCatching {
            simpleCache?.cacheSpace ?: directorySize(cacheDir(context.applicationContext))
        }.getOrDefault(0L)
    }

    fun clearAllCache(context: Context) {
        runCatching {
            val cache = getCache(context)
            cache.keys.toList().forEach { key ->
                runCatching { cache.removeResource(key) }
            }
        }
    }

    private fun directorySize(dir: File): Long {
        if (!dir.exists()) return 0L
        return dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
    }
}
