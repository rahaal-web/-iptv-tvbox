package com.example.core.player

import android.content.Context
import android.os.Build
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.mediacodec.MediaCodecInfo
import androidx.media3.exoplayer.mediacodec.MediaCodecSelector
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
import com.example.core.preferences.BufferPreset
import com.example.core.preferences.DecoderMode
import okhttp3.OkHttpClient

/**
 * Single shared ExoPlayer instance tuned for weak Android TV boxes:
 * - Configurable BufferPreset (FAST / BALANCED / STABLE)
 * - Configurable DecoderMode (AUTO / HARDWARE / SOFTWARE) with safe codec fallback
 * - Released immediately when not in use.
 */
@OptIn(UnstableApi::class)
class SharedPlayerManager(
    private val context: Context,
    private val okHttpClient: OkHttpClient,
) {
    private var player: ExoPlayer? = null
    private var activeConsumers = 0
    private var currentBufferPreset: BufferPreset = BufferPreset.FAST
    private var currentDecoderMode: DecoderMode = DecoderMode.AUTO

    private fun isSoftwareCodec(info: MediaCodecInfo): Boolean {
        val name = info.name.lowercase()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            // In Media3, hardwareAccelerated is exposed directly
            if (!info.hardwareAccelerated) return true
        }
        return name.startsWith("omx.google.") ||
            name.startsWith("c2.android.") ||
            name.contains(".sw.") ||
            name.contains("software")
    }

    private fun buildCodecSelector(mode: DecoderMode): MediaCodecSelector = when (mode) {
        DecoderMode.AUTO -> MediaCodecSelector.DEFAULT
        DecoderMode.HARDWARE -> MediaCodecSelector { mimeType, requiresSecureDecoder, requiresTunnelingDecoder ->
            val all = MediaCodecSelector.DEFAULT.getDecoderInfos(
                mimeType,
                requiresSecureDecoder,
                requiresTunnelingDecoder,
            )
            if (mimeType.startsWith("video/")) {
                val hw = all.filterNot { isSoftwareCodec(it) }
                hw.ifEmpty { all }
            } else {
                all
            }
        }
        DecoderMode.SOFTWARE -> MediaCodecSelector { mimeType, requiresSecureDecoder, requiresTunnelingDecoder ->
            val all = MediaCodecSelector.DEFAULT.getDecoderInfos(
                mimeType,
                requiresSecureDecoder,
                requiresTunnelingDecoder,
            )
            if (mimeType.startsWith("video/")) {
                val sw = all.filter { isSoftwareCodec(it) }
                sw.ifEmpty { all }
            } else {
                all
            }
        }
    }

    @Synchronized
    fun acquire(
        bufferPreset: BufferPreset = BufferPreset.FAST,
        decoderMode: DecoderMode = DecoderMode.AUTO,
    ): ExoPlayer {
        val configChanged = player != null &&
            (currentBufferPreset != bufferPreset || currentDecoderMode != decoderMode)
        if (configChanged && activeConsumers == 0) {
            forceRelease()
        }

        activeConsumers++
        player?.let { return it }

        currentBufferPreset = bufferPreset
        currentDecoderMode = decoderMode

        val renderersFactory = DefaultRenderersFactory(context.applicationContext)
            .setExtensionRendererMode(DefaultRenderersFactory.EXTENSION_RENDERER_MODE_OFF)
            .setEnableDecoderFallback(true)
            .setMediaCodecSelector(buildCodecSelector(decoderMode))

        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(
                /* minBufferMs = */ bufferPreset.minBufferMs,
                /* maxBufferMs = */ bufferPreset.maxBufferMs,
                /* bufferForPlaybackMs = */ bufferPreset.bufferForPlaybackMs,
                /* bufferForPlaybackAfterRebufferMs = */ bufferPreset.bufferForPlaybackAfterRebufferMs,
            )
            .setTargetBufferBytes(bufferPreset.targetBufferBytes)
            .setPrioritizeTimeOverSizeThresholds(bufferPreset == BufferPreset.STABLE)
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
