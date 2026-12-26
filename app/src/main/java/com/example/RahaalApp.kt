package com.example

import android.app.Application
import android.content.ComponentCallbacks2
import android.graphics.Bitmap
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import coil.memory.MemoryCache
import com.example.core.player.SharedPlayerManager
import com.example.core.preferences.AppPreferences
import com.example.data.local.RahaalDatabase
import com.example.data.network.IptvNetworkClient
import com.example.data.repository.IptvRepository

class AppContainer(application: Application) {
    val database: RahaalDatabase = RahaalDatabase.getInstance(application)
    val preferences: AppPreferences = AppPreferences(application)
    val networkClient: IptvNetworkClient = IptvNetworkClient()
    val repository: IptvRepository = IptvRepository(
        database = database,
        networkClient = networkClient,
        preferences = preferences,
    )
    val playerManager: SharedPlayerManager = SharedPlayerManager(
        context = application,
        okHttpClient = networkClient.okHttpClient,
    )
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
                    .directory(cacheDir.resolve("logo_cache"))
                    .maxSizeBytes(24L * 1024L * 1024L)
                    .build()
            }
            .build()

    @Suppress("DEPRECATION")
    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW) {
            coil.Coil.imageLoader(this).memoryCache?.clear()
        }
        if (level >= ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN) {
            container.playerManager.releaseIfIdle()
        }
    }
}
