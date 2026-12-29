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
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

const val IMAGE_CACHE_DIR_NAME = "logo_cache"
const val IMAGE_CACHE_MAX_BYTES_NORMAL = 80L * 1024L * 1024L   // 80 MB cap
const val IMAGE_CACHE_MAX_BYTES_LOW_END = 40L * 1024L * 1024L  // 40 MB cap in low-end mode
private const val DB_FILE_NAME = "rahaal_tv.db"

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

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        // Auto-trim oversized image cache after startup without slowing first frame
        appScope.launch {
            delay(4_000L)
            val lowEnd = runCatching { container.preferences.state.first().lowEndMode }.getOrDefault(false)
            enforceImageCacheLimit(this@RahaalApp, lowEnd)
        }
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
                    .maxSizePercent(0.10)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(cacheDir.resolve(IMAGE_CACHE_DIR_NAME))
                    .maxSizeBytes(IMAGE_CACHE_MAX_BYTES_NORMAL)
                    .build()
            }
            .build()

    @Suppress("DEPRECATION")
    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW) {
            Coil.imageLoader(this).memoryCache?.clear()
        }
        if (level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_CRITICAL ||
            level >= ComponentCallbacks2.TRIM_MEMORY_BACKGROUND
        ) {
            appScope.launch {
                val lowEnd = runCatching { container.preferences.state.first().lowEndMode }.getOrDefault(false)
                enforceImageCacheLimit(this@RahaalApp, lowEnd)
            }
        }
        if (level >= ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN) {
            container.releasePlayerIfInitialized(force = false)
        }
    }

    override fun onLowMemory() {
        super.onLowMemory()
        Coil.imageLoader(this).memoryCache?.clear()
        appScope.launch {
            enforceImageCacheLimit(this@RahaalApp, lowEndMode = true)
        }
    }
}

fun getImageCacheLimitBytes(lowEndMode: Boolean): Long =
    if (lowEndMode) IMAGE_CACHE_MAX_BYTES_LOW_END else IMAGE_CACHE_MAX_BYTES_NORMAL

suspend fun computeImageCacheBytes(context: Context): Long = withContext(Dispatchers.IO) {
    val dir = File(context.cacheDir, IMAGE_CACHE_DIR_NAME)
    if (!dir.exists()) return@withContext 0L
    dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
}

suspend fun computeDatabaseBytes(context: Context): Long = withContext(Dispatchers.IO) {
    val base = context.getDatabasePath(DB_FILE_NAME)
    listOf(
        base,
        File("${base.path}-wal"),
        File("${base.path}-shm"),
    ).filter { it.exists() }.sumOf { it.length() }
}

/**
 * Automatically trims oldest cached images when disk cache exceeds its limit.
 * Never touches saved accounts, playlists, favorites, progress, or preferences.
 */
suspend fun enforceImageCacheLimit(context: Context, lowEndMode: Boolean): Boolean = withContext(Dispatchers.IO) {
    val dir = File(context.cacheDir, IMAGE_CACHE_DIR_NAME)
    if (!dir.exists()) return@withContext false
    val maxBytes = getImageCacheLimitBytes(lowEndMode)
    val files = dir.walkTopDown()
        .filter { it.isFile }
        .toList()
    var total = files.sumOf { it.length() }
    if (total <= maxBytes) return@withContext false

    val target = (maxBytes * 0.75).toLong()
    val sorted = files.sortedBy { it.lastModified() }
    for (file in sorted) {
        if (total <= target) break
        val len = file.length()
        if (runCatching { file.delete() }.getOrDefault(false)) {
            total -= len
        }
    }
    true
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
