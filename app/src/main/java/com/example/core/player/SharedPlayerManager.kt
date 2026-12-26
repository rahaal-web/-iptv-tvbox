package com.example.core.player

import android.content.Context
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
import okhttp3.OkHttpClient

/**
 * Single shared ExoPlayer instance tuned for weak Android TV boxes:
 * - Prioritizes hardware MediaCodec decoding (software extensions OFF, fallback enabled)
 * - Fast channel zapping (500ms playback start buffer)
 * - Low RAM cap (12 MB target buffer, 15s max buffer, 0s back buffer)
 * - Released immediately when not in use.
 */
@OptIn(UnstableApi::class)
class SharedPlayerManager(
    private val context: Context,
    private val okHttpClient: OkHttpClient,
) {
    private var player: ExoPlayer? = null
    private var activeConsumers = 0

    @Synchronized
    fun acquire(): ExoPlayer {
        activeConsumers++
        player?.let { return it }

        val renderersFactory = DefaultRenderersFactory(context.applicationContext)
            .setExtensionRendererMode(DefaultRenderersFactory.EXTENSION_RENDERER_MODE_OFF)
            .setEnableDecoderFallback(true)

        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(
                /* minBufferMs = */ 2_500,
                /* maxBufferMs = */ 15_000,
                /* bufferForPlaybackMs = */ 500,
                /* bufferForPlaybackAfterRebufferMs = */ 1_500,
            )
            .setTargetBufferBytes(12 * 1024 * 1024)
            .setPrioritizeTimeOverSizeThresholds(false)
            .setBackBuffer(0, false)
            .build()

        val trackSelector = DefaultTrackSelector(context.applicationContext).apply {
            parameters = buildUponParameters()
                .setForceHighestSupportedBitrate(false)
                .setAllowVideoMixedMimeTypeAdaptiveness(true)
                .setAllowAudioMixedMimeTypeAdaptiveness(true)
                .build()
        }

        val dataSourceFactory = OkHttpDataSource.Factory(okHttpClient)
        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
            .build()

        return ExoPlayer.Builder(context.applicationContext, renderersFactory)
            .setMediaSourceFactory(DefaultMediaSourceFactory(dataSourceFactory))
            .setLoadControl(loadControl)
            .setTrackSelector(trackSelector)
            .setAudioAttributes(audioAttributes, true)
            .setHandleAudioBecomingNoisy(true)
            .build()
            .apply {
                playWhenReady = true
                player = this
            }
    }

    @Synchronized
    fun release() {
        activeConsumers = (activeConsumers - 1).coerceAtLeast(0)
        if (activeConsumers == 0) {
            forceRelease()
        }
    }

    @Synchronized
    fun releaseIfIdle() {
        if (activeConsumers == 0) {
            forceRelease()
        }
    }

    @Synchronized
    fun forceRelease() {
        player?.let {
            it.stop()
            it.clearMediaItems()
            it.release()
        }
        player = null
        activeConsumers = 0
    }
}
