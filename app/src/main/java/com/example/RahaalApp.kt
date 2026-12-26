package com.example

import android.app.Application
import android.content.ComponentCallbacks2
import android.content.Context
import android.graphics.Bitmap
import coil.Coil
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.annotation.ExperimentalCoilApi
import coil.disk.DiskCache
import coil.memory.MemoryCache
import coil.request.CachePolicy
import com.example.core.player.SharedPlayerManager
import com.example.core.preferences.AppPreferences
import com.example.data.local.RahaalDatabase
import com.example.data.network.IptvNetworkClient
import com.example.data.repository.IptvRepository
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

const val IMAGE_CACHE_DIR_NAME = "logo_cache"
private const val IMAGE_CACHE_MAX_BYTES = 120L * 1024L * 1024L // 120 MB persistent disk cache

class AppContainer(private val application: Application) {
    val database: RahaalDatabase = RahaalDatabase.getInstance(application)
    val preferences: AppPreferences = AppPreferences(application)
    val networkClient: IptvNetworkClient by lazy { IptvNetworkClient() }
    val repository: IptvRepository by lazy {
        IptvRepository(
            database = database,
            networkClient = networkClient,
            preferences = preferences,
        )
    }

    @Volatile
    private var playerManagerInstance: SharedPlayerManager? = null

    val playerManager: SharedPlayerManager
        get() = playerManagerInstance ?: synchronized(this) {
            playerManagerInstance ?: SharedPlayerManager(
                context = application,
                okHttpClient = networkClient.okHttpClient,
            ).also { playerManagerInstance = it }
        }

    fun releasePlayerIfInitialized(force: Boolean = false) {
        val pm = playerManagerInstance ?: return
        if (force) pm.forceRelease() else pm.releaseIfIdle()
    }
}

class RahaalApp : Application(), ImageLoaderFactory {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }

    override fun newImageLoader(): ImageLoader =
        ImageLoader.Builder(this)
            .okHttpClient(container.networkClient.okHttpClient)
            // Persist movie posters & channel logos on storage so they never re-download unnecessarily
            .respectCacheHeaders(false)
            .memoryCachePolicy(CachePolicy.ENABLED)
            .diskCachePolicy(CachePolicy.ENABLED)
            // Use RGB_565 (50% less RAM per logo/poster) and disable crossfade animations
            .bitmapConfig(Bitmap.Config.RGB_565)
            .allowHardware(false)
            .crossfade(false)
            .memoryCache {
                MemoryCache.Builder(this)
                    .maxSizePercent(0.12)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(cacheDir.resolve(IMAGE_CACHE_DIR_NAME))
                    .maxSizeBytes(IMAGE_CACHE_MAX_BYTES)
                    .build()
            }
            .build()

    @Suppress("DEPRECATION")
    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW) {
            Coil.imageLoader(this).memoryCache?.clear()
        }
        if (level >= ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN) {
            container.releasePlayerIfInitialized(force = false)
        }
    }
}

suspend fun computeImageCacheBytes(context: Context): Long = withContext(Dispatchers.IO) {
    val dir = File(context.cacheDir, IMAGE_CACHE_DIR_NAME)
    if (!dir.exists()) return@withContext 0L
    dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
}

/**
 * Clears ONLY cached images (memory + disk cache).
 * Never touches saved accounts, login state, playlists, favorites, or preferences.
 */
@OptIn(ExperimentalCoilApi::class)
suspend fun clearImageCacheOnly(context: Context) = withContext(Dispatchers.IO) {
    val loader = Coil.imageLoader(context)
    loader.memoryCache?.clear()
    loader.diskCache?.clear()
    val dir = File(context.cacheDir, IMAGE_CACHE_DIR_NAME)
    if (dir.exists()) {
        dir.listFiles()?.forEach { child ->
            runCatching { child.deleteRecursively() }
        }
    }
}
