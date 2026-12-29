package com.example.ui.player

import android.content.Context
import android.media.AudioManager
import android.os.Build
import android.view.KeyEvent
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.List
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ClosedCaption
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.material3.TextButton
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.Tracks
import androidx.media3.common.VideoSize
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.example.R
import com.example.core.player.SharedPlayerManager
import com.example.core.preferences.AspectRatioMode
import com.example.core.preferences.BufferPreset
import com.example.core.preferences.DecoderMode
import com.example.core.preferences.SubtitleSize
import com.example.data.local.MovieEntity
import com.example.data.local.SeriesEntity
import com.example.data.model.EpisodeItem
import com.example.data.repository.IptvRepository
import com.example.ui.detail.formatDurationMs
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.CardSurface
import com.example.ui.theme.CardSurfaceHigh
import com.example.ui.theme.ElectricPurple
import com.example.ui.theme.ErrorCoral
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.PureBlack
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SoftOrchid
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.findActivity
import com.example.ui.theme.remoteFocus
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

sealed interface VodPlaybackTarget {
    data class Movie(
        val movie: MovieEntity,
        val containerExt: String,
        val startPositionMs: Long,
    ) : VodPlaybackTarget

    data class Episode(
        val series: SeriesEntity,
        val episode: EpisodeItem,
        val episodeQueue: List<EpisodeItem>,
        val startPositionMs: Long,
    ) : VodPlaybackTarget

    data class Trailer(
        val title: String,
        val trailerUrl: String,
    ) : VodPlaybackTarget

    data class Catchup(
        val channelName: String,
        val programTitle: String,
        val catchupUrl: String,
    ) : VodPlaybackTarget
}

@OptIn(UnstableApi::class)
@Composable
fun VodPlayerScreen(
    accountId: Long,
    initialTarget: VodPlaybackTarget,
    aspectRatioMode: AspectRatioMode,
    playerManager: SharedPlayerManager,
    repository: IptvRepository,
    onAspectRatioChange: (AspectRatioMode) -> Unit,
    onBack: () -> Unit,
    bufferPreset: BufferPreset = BufferPreset.FAST,
    decoderMode: DecoderMode = DecoderMode.AUTO,
    subtitleSize: SubtitleSize = SubtitleSize.NORMAL,
    autoNextEpisode: Boolean = true,
    skipIntroSeconds: Int = 85,
    onSubtitleSizeChange: (SubtitleSize) -> Unit = {},
) {
    val context = LocalContext.current
    val activity = context.findActivity()
    val scope = rememberCoroutineScope()
    val audioManager = remember(context) { context.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    val maxVolume = remember(audioManager) { audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1) }
    val defaultTrackPrefix = stringResource(R.string.player_default_track, 1).substringBefore("1").trim()
    val brightnessLabel = stringResource(R.string.player_brightness)
    val volumeLabel = stringResource(R.string.player_volume)
    val sleepTriggeredMsg = stringResource(R.string.player_sleep_triggered)

    var target by remember { mutableStateOf(initialTarget) }
    var streamUrl by remember { mutableStateOf<String?>(null) }
    var isBuffering by remember { mutableStateOf(true) }
    var isPlaying by remember { mutableStateOf(true) }
    var isMuted by remember { mutableStateOf(false) }
    var isAudioOnly by remember { mutableStateOf(false) }
    var isLocked by remember { mutableStateOf(false) }
    var showControls by remember { mutableStateOf(true) }
    var hasOverlayFocus by remember { mutableStateOf(false) }
    var showSettingsPanel by remember { mutableStateOf(false) }
    var showEpisodesDrawer by remember { mutableStateOf(false) }
    var activePanelTab by remember { mutableStateOf(PlayerPanelTab.QUALITY) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var reconnectAttempt by remember { mutableIntStateOf(0) }
    val maxReconnectAttempts = 3
    var positionMs by remember { mutableLongStateOf(0L) }
    var bufferedPositionMs by remember { mutableLongStateOf(0L) }
    var durationMs by remember { mutableLongStateOf(0L) }
    var isSeeking by remember { mutableStateOf(false) }
    var autoNextCountdown by remember { mutableIntStateOf(-1) }

    var qualityBadge by remember { mutableStateOf("") }
    var videoQualities by remember { mutableStateOf<List<PlayerTrackOption>>(emptyList()) }
    var selectedQualityId by remember { mutableStateOf<String?>(null) }
    var audioTracks by remember { mutableStateOf<List<PlayerTrackOption>>(emptyList()) }
    var selectedAudioId by remember { mutableStateOf<String?>(null) }
    var subtitleTracks by remember { mutableStateOf<List<PlayerTrackOption>>(emptyList()) }
    var selectedSubtitleId by remember { mutableStateOf<String?>(null) }
    var playbackSpeed by remember { mutableFloatStateOf(1.0f) }
    var sleepTimerMinutes by remember { mutableIntStateOf(0) }
    var sleepRemainingMin by remember { mutableIntStateOf(0) }
    var gestureHud by remember { mutableStateOf<GestureHudState?>(null) }
    var currentBrightness by remember {
        val initial = activity?.window?.attributes?.screenBrightness ?: -1f
        mutableFloatStateOf(if (initial in 0f..1f) initial else 0.55f)
    }

    val episodeTarget = target as? VodPlaybackTarget.Episode
    val nextEpisode: EpisodeItem? = remember(target) {
        val epTarget = target as? VodPlaybackTarget.Episode ?: return@remember null
        val idx = epTarget.episodeQueue.indexOfFirst { it.episodeId == epTarget.episode.episodeId }
        if (idx >= 0 && idx + 1 < epTarget.episodeQueue.size) epTarget.episodeQueue[idx + 1] else null
    }

    val rootFocusRequester = remember { FocusRequester() }
    val playPauseFocusRequester = remember { FocusRequester() }
    PlayerLandscapeFullscreenEffect(activity)

    // Acquire single shared ExoPlayer instance tuned to user's buffer & decoder settings
    val exoPlayer = remember(playerManager, bufferPreset, decoderMode) {
        playerManager.acquire(bufferPreset, decoderMode)
    }

    LaunchedEffect(Unit) {
        runCatching { rootFocusRequester.requestFocus() }
    }

    fun persistProgress(pos: Long = exoPlayer.currentPosition, dur: Long = exoPlayer.duration.coerceAtLeast(0L)) {
        if (pos <= 1000L) return
        scope.launch {
            when (val t = target) {
                is VodPlaybackTarget.Movie -> {
                    repository.updateMovieProgress(accountId, t.movie.streamId, pos, dur)
                }
                is VodPlaybackTarget.Episode -> {
                    repository.updateEpisodeProgress(
                        accountId = accountId,
                        seriesId = t.series.seriesId,
                        seriesName = t.series.name,
                        seriesCover = t.series.cover,
                        episode = t.episode,
                        positionMs = pos,
                        durationMs = dur,
                    )
                }
                is VodPlaybackTarget.Trailer,
                is VodPlaybackTarget.Catchup -> Unit
            }
        }
    }

    fun playNextEpisode() {
        val epTarget = target as? VodPlaybackTarget.Episode ?: return
        val next = nextEpisode ?: return
        autoNextCountdown = -1
        target = epTarget.copy(episode = next, startPositionMs = 0L)
    }

    fun seekBy(deltaMs: Long) {
        val base = exoPlayer.currentPosition.coerceAtLeast(0L)
        val raw = (base + deltaMs).coerceAtLeast(0L)
        val clamped = if (durationMs > 0L) raw.coerceAtMost(durationMs) else raw
        exoPlayer.seekTo(clamped)
        positionMs = clamped
        gestureHud = GestureHudState(
            type = if (deltaMs >= 0L) GestureHudType.SEEK_FORWARD else GestureHudType.SEEK_BACKWARD,
            label = if (deltaMs >= 0L) "+${deltaMs / 1000}s · ${formatDurationMs(clamped)}"
            else "${deltaMs / 1000}s · ${formatDurationMs(clamped)}",
        )
    }

    LaunchedEffect(target) {
        errorMessage = null
        isBuffering = true
        reconnectAttempt = 0
        autoNextCountdown = -1
        selectedQualityId = null
        selectedAudioId = null
        selectedSubtitleId = null
        qualityBadge = ""
        val resolved = when (val t = target) {
            is VodPlaybackTarget.Movie -> repository.buildMoviePlaybackUrl(accountId, t.movie, t.containerExt)
            is VodPlaybackTarget.Episode -> repository.buildEpisodePlaybackUrl(accountId, t.episode.episodeId, t.episode.containerExtension)
            is VodPlaybackTarget.Trailer -> t.trailerUrl
            is VodPlaybackTarget.Catchup -> t.catchupUrl
        }
        streamUrl = resolved
        if (resolved.isNullOrBlank()) {
            isBuffering = false
            errorMessage = "Could not build stream URL."
        } else {
            val startPos = when (val t = target) {
                is VodPlaybackTarget.Movie -> t.startPositionMs
                is VodPlaybackTarget.Episode -> t.startPositionMs
                is VodPlaybackTarget.Trailer,
                is VodPlaybackTarget.Catchup -> 0L
            }
            exoPlayer.setMediaItem(MediaItem.fromUri(resolved))
            exoPlayer.prepare()
            exoPlayer.setPlaybackSpeed(playbackSpeed)
            if (startPos > 0L) exoPlayer.seekTo(startPos)
            exoPlayer.playWhenReady = true
            applyAudioOnlyMode(exoPlayer, isAudioOnly)
        }
    }

    // Stall watchdog: auto-reconnect preserving current playback position
    LaunchedEffect(isBuffering, errorMessage, streamUrl) {
        if (isBuffering && errorMessage == null && !streamUrl.isNullOrBlank()) {
            delay(16_000L)
            if (isBuffering && errorMessage == null && exoPlayer.playWhenReady && reconnectAttempt < maxReconnectAttempts) {
                reconnectAttempt++
                val resumePos = exoPlayer.currentPosition.coerceAtLeast(0L)
                streamUrl?.let { url ->
                    exoPlayer.setMediaItem(MediaItem.fromUri(url))
                    exoPlayer.prepare()
                    if (resumePos > 0L) exoPlayer.seekTo(resumePos)
                    exoPlayer.playWhenReady = true
                }
            }
        }
    }

    LaunchedEffect(exoPlayer, target) {
        var tick = 0
        while (true) {
            delay(500)
            if (!isSeeking) {
                positionMs = exoPlayer.currentPosition.coerceAtLeast(0L)
                bufferedPositionMs = exoPlayer.bufferedPosition.coerceAtLeast(0L)
                durationMs = exoPlayer.duration.coerceAtLeast(0L)
            }
            tick++
            if (tick % 10 == 0 && exoPlayer.isPlaying) {
                persistProgress()
            }
        }
    }

    LaunchedEffect(sleepTimerMinutes) {
        if (sleepTimerMinutes <= 0) {
            sleepRemainingMin = 0
            return@LaunchedEffect
        }
        sleepRemainingMin = sleepTimerMinutes
        while (sleepRemainingMin > 0) {
            delay(60_000L)
            sleepRemainingMin -= 1
        }
        exoPlayer.pause()
        sleepTimerMinutes = 0
        showControls = true
        Toast.makeText(context, sleepTriggeredMsg, Toast.LENGTH_LONG).show()
    }

    LaunchedEffect(autoNextCountdown) {
        if (autoNextCountdown > 0) {
            delay(1000)
            autoNextCountdown -= 1
        } else if (autoNextCountdown == 0) {
            playNextEpisode()
        }
    }

    LaunchedEffect(showControls) {
        if (!showControls) {
            hasOverlayFocus = false
            runCatching { rootFocusRequester.requestFocus() }
        }
    }

    LaunchedEffect(showControls, isPlaying, isSeeking, showSettingsPanel, showEpisodesDrawer, errorMessage, autoNextCountdown, isLocked, hasOverlayFocus) {
        // Keep controls visible and preserve exact remote focus whenever a control button is focused
        if (showControls && isPlaying && !isSeeking && !showSettingsPanel && !showEpisodesDrawer && errorMessage == null && autoNextCountdown < 0 && !isLocked && !hasOverlayFocus) {
            delay(4200)
            showControls = false
            runCatching { rootFocusRequester.requestFocus() }
        }
    }

    LaunchedEffect(gestureHud) {
        if (gestureHud != null && !isSeeking) {
            delay(950)
            gestureHud = null
        }
    }

    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                isBuffering = playbackState == Player.STATE_BUFFERING
                if (playbackState == Player.STATE_READY) {
                    reconnectAttempt = 0
                    errorMessage = null
                    qualityBadge = detectVideoQualityBadge(exoPlayer)
                }
                if (playbackState == Player.STATE_ENDED) {
                    persistProgress()
                    if (autoNextEpisode && nextEpisode != null) {
                        autoNextCountdown = 5
                    }
                }
            }

            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }

            override fun onVideoSizeChanged(videoSize: VideoSize) {
                qualityBadge = detectVideoQualityBadge(exoPlayer)
            }

            override fun onTracksChanged(tracks: Tracks) {
                videoQualities = extractVideoQualityOptions(tracks)
                audioTracks = extractSimpleTracks(tracks, C.TRACK_TYPE_AUDIO, defaultTrackPrefix)
                subtitleTracks = extractSimpleTracks(tracks, C.TRACK_TYPE_TEXT, defaultTrackPrefix)
            }

            override fun onPlayerError(error: PlaybackException) {
                if (reconnectAttempt < maxReconnectAttempts && !streamUrl.isNullOrBlank()) {
                    reconnectAttempt++
                    isBuffering = true
                    val resumePos = positionMs.coerceAtLeast(0L)
                    scope.launch {
                        delay(1500L * reconnectAttempt)
                        streamUrl?.let { url ->
                            exoPlayer.setMediaItem(MediaItem.fromUri(url))
                            exoPlayer.prepare()
                            if (resumePos > 0L) exoPlayer.seekTo(resumePos)
                            exoPlayer.playWhenReady = true
                        }
                    }
                } else {
                    isBuffering = false
                    errorMessage = error.localizedMessage ?: "Playback failed"
                }
            }
        }
        exoPlayer.addListener(listener)
        onDispose {
            persistProgress()
            exoPlayer.removeListener(listener)
            applyAudioOnlyMode(exoPlayer, false)
            exoPlayer.setPlaybackSpeed(1.0f)
            exoPlayer.stop()
            exoPlayer.clearMediaItems()
            playerManager.release()
        }
    }

    BackHandler {
        when {
            showSettingsPanel -> {
                showSettingsPanel = false
                runCatching { rootFocusRequester.requestFocus() }
            }
            showEpisodesDrawer -> {
                showEpisodesDrawer = false
                runCatching { rootFocusRequester.requestFocus() }
            }
            isLocked -> showControls = true
            showControls -> {
                // First Back press hides the overlay controls instead of exiting the movie
                showControls = false
                hasOverlayFocus = false
                runCatching { rootFocusRequester.requestFocus() }
            }
            else -> {
                persistProgress()
                onBack()
            }
        }
    }

    val title = when (val t = target) {
        is VodPlaybackTarget.Movie -> t.movie.name
        is VodPlaybackTarget.Episode -> "${t.series.name} · S${t.episode.seasonNumber} E${t.episode.episodeNumber}"
        is VodPlaybackTarget.Trailer -> t.title
        is VodPlaybackTarget.Catchup -> t.programTitle
    }
    val subtitle = when (val t = target) {
        is VodPlaybackTarget.Movie -> t.containerExt.uppercase()
        is VodPlaybackTarget.Episode -> t.episode.title
        is VodPlaybackTarget.Trailer -> stringResource(R.string.label_trailer)
        is VodPlaybackTarget.Catchup -> "${t.channelName} · ${stringResource(R.string.epg_catchup_badge)}"
    }

    val bufferedFraction = if (durationMs > 0L) {
        (bufferedPositionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
    } else 0f
    val progressFraction = if (durationMs > 0L) {
        (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
    } else 0f

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(PureBlack)
            .focusRequester(rootFocusRequester)
            .focusable()
            .onPreviewKeyEvent { ev ->
                val native = ev.nativeKeyEvent
                if (native.action != KeyEvent.ACTION_DOWN) return@onPreviewKeyEvent false
                val code = native.keyCode
                if (isLocked) return@onPreviewKeyEvent false

                // Menu / Settings key toggles player settings panel
                if (code == KeyEvent.KEYCODE_MENU || code == KeyEvent.KEYCODE_SETTINGS) {
                    showEpisodesDrawer = false
                    showSettingsPanel = !showSettingsPanel
                    showControls = true
                    return@onPreviewKeyEvent true
                }

                if (showSettingsPanel || showEpisodesDrawer) return@onPreviewKeyEvent false

                val seekStep = acceleratedSeekStepMs(native.repeatCount)
                when (code) {
                    KeyEvent.KEYCODE_MEDIA_FAST_FORWARD -> {
                        seekBy(seekStep)
                        return@onPreviewKeyEvent true
                    }
                    KeyEvent.KEYCODE_MEDIA_REWIND -> {
                        seekBy(-seekStep)
                        return@onPreviewKeyEvent true
                    }
                    KeyEvent.KEYCODE_MEDIA_PLAY -> {
                        exoPlayer.play()
                        showControls = true
                        return@onPreviewKeyEvent true
                    }
                    KeyEvent.KEYCODE_MEDIA_PAUSE -> {
                        exoPlayer.pause()
                        showControls = true
                        return@onPreviewKeyEvent true
                    }
                    KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE -> {
                        if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
                        showControls = true
                        return@onPreviewKeyEvent true
                    }
                    KeyEvent.KEYCODE_MEDIA_STOP -> {
                        exoPlayer.pause()
                        persistProgress()
                        showControls = true
                        return@onPreviewKeyEvent true
                    }
                    KeyEvent.KEYCODE_MEDIA_NEXT -> {
                        if (nextEpisode != null) {
                            playNextEpisode()
                            return@onPreviewKeyEvent true
                        }
                    }
                }

                if (!showControls) {
                    when (code) {
                        KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER -> {
                            if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
                            showControls = true
                            scope.launch {
                                delay(40)
                                runCatching { playPauseFocusRequester.requestFocus() }
                            }
                            true
                        }
                        KeyEvent.KEYCODE_DPAD_LEFT -> {
                            seekBy(-seekStep)
                            true
                        }
                        KeyEvent.KEYCODE_DPAD_RIGHT -> {
                            seekBy(seekStep)
                            true
                        }
                        KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_DPAD_DOWN -> {
                            showControls = true
                            scope.launch {
                                delay(40)
                                runCatching { playPauseFocusRequester.requestFocus() }
                            }
                            true
                        }
                        else -> false
                    }
                } else {
                    false
                }
            }
            .pointerInput(isLocked, showSettingsPanel, showEpisodesDrawer, durationMs) {
                detectTapGestures(
                    onTap = {
                        when {
                            showSettingsPanel -> showSettingsPanel = false
                            showEpisodesDrawer -> showEpisodesDrawer = false
                            else -> showControls = !showControls
                        }
                    },
                    onDoubleTap = { offset ->
                        if (isLocked || showSettingsPanel || showEpisodesDrawer) return@detectTapGestures
                        if (offset.x < size.width / 2f) seekBy(-10_000L) else seekBy(10_000L)
                    },
                )
            }
            .pointerInput(isLocked, maxVolume) {
                if (isLocked) return@pointerInput
                var volumeFloat = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() / maxVolume.toFloat()
                detectVerticalDragGestures(
                    onDragStart = {
                        volumeFloat = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() / maxVolume.toFloat()
                    },
                    onVerticalDrag = { change, dragAmount ->
                        change.consume()
                        val delta = -dragAmount / (size.height.coerceAtLeast(1) * 0.85f)
                        if (change.position.x < size.width / 2f) {
                            currentBrightness = (currentBrightness + delta).coerceIn(0.02f, 1f)
                            activity?.window?.let { win ->
                                win.attributes = win.attributes.apply {
                                    screenBrightness = currentBrightness
                                }
                            }
                            gestureHud = GestureHudState(
                                type = GestureHudType.BRIGHTNESS,
                                fraction = currentBrightness,
                                label = "$brightnessLabel ${(currentBrightness * 100).toInt()}%",
                            )
                        } else {
                            volumeFloat = (volumeFloat + delta).coerceIn(0f, 1f)
                            val targetVol = (volumeFloat * maxVolume).toInt().coerceIn(0, maxVolume)
                            audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, targetVol, 0)
                            isMuted = targetVol == 0
                            gestureHud = GestureHudState(
                                type = GestureHudType.VOLUME,
                                fraction = volumeFloat,
                                label = "$volumeLabel ${(volumeFloat * 100).toInt()}%",
                            )
                        }
                    },
                )
            }
            .pointerInput(isLocked, durationMs) {
                if (isLocked || durationMs <= 0L) return@pointerInput
                var dragStartPos = 0L
                var dragAccumX = 0f
                detectHorizontalDragGestures(
                    onDragStart = {
                        isSeeking = true
                        dragStartPos = exoPlayer.currentPosition.coerceAtLeast(0L)
                        dragAccumX = 0f
                    },
                    onHorizontalDrag = { change, dragAmount ->
                        change.consume()
                        dragAccumX += dragAmount
                        val msPerPx = (durationMs.coerceAtMost(900_000L)).toFloat() / size.width.coerceAtLeast(1)
                        val deltaMs = (dragAccumX * msPerPx * 0.35f).toLong()
                        val targetPos = (dragStartPos + deltaMs).coerceIn(0L, durationMs)
                        positionMs = targetPos
                        gestureHud = GestureHudState(
                            type = if (deltaMs >= 0L) GestureHudType.SEEK_FORWARD else GestureHudType.SEEK_BACKWARD,
                            label = "${formatDurationMs(targetPos)} / ${formatDurationMs(durationMs)}",
                        )
                    },
                    onDragEnd = {
                        exoPlayer.seekTo(positionMs)
                        isSeeking = false
                        gestureHud = null
                    },
                    onDragCancel = {
                        isSeeking = false
                        gestureHud = null
                    },
                )
            },
    ) {
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    player = exoPlayer
                    useController = false
                    isFocusable = false
                    isFocusableInTouchMode = false
                    setKeepContentOnPlayerReset(true)
                    layoutParams = FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT,
                    )
                }
            },
            update = { view ->
                if (view.player !== exoPlayer) {
                    view.player = exoPlayer
                }
                view.resizeMode = when (aspectRatioMode) {
                    AspectRatioMode.FIT -> AspectRatioFrameLayout.RESIZE_MODE_FIT
                    AspectRatioMode.FILL -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                    AspectRatioMode.STRETCH -> AspectRatioFrameLayout.RESIZE_MODE_FILL
                }
                applySubtitleSize(view, subtitleSize)
            },
            modifier = Modifier.fillMaxSize(),
        )

        if (isAudioOnly) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(PureBlack),
                contentAlignment = Alignment.Center,
            ) {
                AudioOnlyOverlay(
                    title = title,
                    badge = subtitle,
                    isPlaying = isPlaying,
                    onExitAudioOnly = {
                        isAudioOnly = false
                        applyAudioOnlyMode(exoPlayer, false)
                    },
                )
            }
        }

        GestureHudOverlay(
            hud = gestureHud,
            modifier = Modifier
                .align(Alignment.Center)
                .padding(bottom = 116.dp),
        )

        if (isBuffering && errorMessage == null) {
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .background(PureBlack.copy(alpha = 0.65f), RoundedCornerShape(12.dp))
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                CircularProgressIndicator(
                    color = ElectricPurple,
                    strokeWidth = 3.5.dp,
                    modifier = Modifier.size(42.dp),
                )
                if (reconnectAttempt > 0) {
                    Text(
                        text = stringResource(R.string.player_reconnecting, reconnectAttempt, maxReconnectAttempts),
                        style = MaterialTheme.typography.bodyMedium,
                        color = PureWhite,
                    )
                }
            }
        }

        errorMessage?.let { msg ->
            Surface(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(24.dp)
                    .border(2.dp, ErrorCoral, RoundedCornerShape(16.dp)),
                color = CardSurface,
                shape = RoundedCornerShape(16.dp),
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(Icons.Rounded.ErrorOutline, null, tint = ErrorCoral, modifier = Modifier.size(42.dp))
                    Text(stringResource(R.string.err_playback_title), style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                    Text(msg, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                    Button(
                        onClick = {
                            errorMessage = null
                            isBuffering = true
                            streamUrl?.let {
                                exoPlayer.setMediaItem(MediaItem.fromUri(it))
                                exoPlayer.prepare()
                                exoPlayer.playWhenReady = true
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricPurple),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.height(48.dp),
                    ) {
                        Icon(Icons.Rounded.Refresh, null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.err_playback_retry))
                    }
                }
            }
        }

        if (isLocked && showControls) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(start = 20.dp),
            ) {
                PlayerControlChip(
                    icon = Icons.Rounded.LockOpen,
                    label = stringResource(R.string.player_unlock),
                    highlighted = true,
                    onClick = {
                        isLocked = false
                        showControls = true
                    },
                    modifier = Modifier.testTag("vod_player_unlock_button"),
                )
            }
        }

        if (autoNextCountdown >= 0 && nextEpisode != null) {
            Surface(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(24.dp)
                    .border(2.dp, NeonMagenta, RoundedCornerShape(16.dp)),
                color = CardSurface,
                shape = RoundedCornerShape(16.dp),
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = stringResource(R.string.auto_next_title, autoNextCountdown.coerceAtLeast(0)),
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                    )
                    Text(
                        text = nextEpisode.title,
                        style = MaterialTheme.typography.bodySmall,
                        color = SoftOrchid,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { autoNextCountdown = -1 }, modifier = Modifier.height(48.dp)) {
                            Text(stringResource(R.string.btn_cancel), color = TextSecondary)
                        }
                        Button(
                            onClick = { playNextEpisode() },
                            colors = ButtonDefaults.buttonColors(containerColor = ElectricPurple),
                            modifier = Modifier.height(48.dp),
                        ) {
                            Icon(Icons.Rounded.SkipNext, null)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(stringResource(R.string.btn_play_next_now))
                        }
                    }
                }
            }
        }

        // Flat Solid Controls Overlay (zero gradients / zero animation)
        if (showControls && !isLocked) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .onFocusChanged { hasOverlayFocus = it.hasFocus }
                    .windowInsetsPadding(WindowInsets.safeDrawing),
            ) {
                // Top Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                        .background(PureBlack.copy(alpha = 0.78f))
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    PlayerGlassIconButton(
                        icon = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.player_back),
                        onClick = {
                            persistProgress()
                            onBack()
                        },
                        modifier = Modifier.testTag("vod_player_back_button"),
                    )
                    Column(modifier = Modifier.weight(1f).padding(horizontal = 4.dp)) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = PureWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            if (subtitle.isNotBlank()) {
                                Text(
                                    text = subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SoftOrchid,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            if (qualityBadge.isNotBlank()) {
                                PlayerBadgePill(text = qualityBadge, accent = true)
                            }
                            if (sleepRemainingMin > 0) {
                                PlayerBadgePill(text = stringResource(R.string.player_sleep_left, sleepRemainingMin))
                            }
                        }
                    }
                    if (episodeTarget != null && episodeTarget.episodeQueue.size > 1) {
                        PlayerGlassIconButton(
                            icon = Icons.AutoMirrored.Rounded.List,
                            contentDescription = stringResource(R.string.player_episodes_drawer),
                            onClick = {
                                showSettingsPanel = false
                                showEpisodesDrawer = true
                            },
                            modifier = Modifier.testTag("vod_player_episodes_button"),
                        )
                    }
                    if (nextEpisode != null) {
                        PlayerGlassIconButton(
                            icon = Icons.Rounded.SkipNext,
                            contentDescription = stringResource(R.string.btn_play_next_now),
                            onClick = { playNextEpisode() },
                            modifier = Modifier.testTag("vod_player_next_button"),
                        )
                    }
                    PlayerGlassIconButton(
                        icon = Icons.Rounded.Lock,
                        contentDescription = stringResource(R.string.player_lock),
                        onClick = {
                            isLocked = true
                            showSettingsPanel = false
                            showEpisodesDrawer = false
                        },
                        modifier = Modifier.testTag("vod_player_lock_button"),
                    )
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        PlayerGlassIconButton(
                            icon = Icons.Rounded.PictureInPictureAlt,
                            contentDescription = stringResource(R.string.player_pip),
                            onClick = { enterPipIfSupported(activity) },
                            modifier = Modifier.testTag("vod_player_pip_button"),
                        )
                    }
                }

                // Center Play / Rewind 10s / Forward 10s (always LTR)
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Row(
                        modifier = Modifier.align(Alignment.Center),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(26.dp),
                    ) {
                        PlayerGlassIconButton(
                            icon = Icons.Rounded.Replay10,
                            contentDescription = stringResource(R.string.rewind_10),
                            onClick = { seekBy(-10_000L) },
                            sizeDp = 52,
                            modifier = Modifier.testTag("vod_player_rewind"),
                        )

                        var playFocused by remember { mutableStateOf(false) }
                        Surface(
                            color = ElectricPurple,
                            shape = CircleShape,
                            modifier = Modifier
                                .size(68.dp)
                                .onFocusChanged { playFocused = it.hasFocus }
                                .remoteFocus(focused = playFocused, shape = CircleShape)
                                .testTag("vod_player_play_pause"),
                        ) {
                            IconButton(
                                onClick = { if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play() },
                                modifier = Modifier
                                    .fillMaxSize()
                                    .focusRequester(playPauseFocusRequester),
                            ) {
                                Icon(
                                    imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = stringResource(if (isPlaying) R.string.player_pause else R.string.player_play),
                                    tint = PureWhite,
                                    modifier = Modifier.size(38.dp),
                                )
                            }
                        }

                        PlayerGlassIconButton(
                            icon = Icons.Rounded.Forward10,
                            contentDescription = stringResource(R.string.forward_10),
                            onClick = { seekBy(10_000L) },
                            sizeDp = 52,
                            modifier = Modifier.testTag("vod_player_forward"),
                        )
                    }
                }

                // Bottom Bar + Seekbar
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .background(PureBlack.copy(alpha = 0.84f))
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = formatDurationMs(positionMs),
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    fontFeatureSettings = "tnum",
                                ),
                                color = PureWhite,
                            )
                            VideoSeekBar(
                                progressFraction = progressFraction,
                                bufferedFraction = bufferedFraction,
                                enabled = durationMs > 0L,
                                onSeekPreview = { fraction ->
                                    isSeeking = true
                                    val previewPos = (fraction * durationMs).toLong().coerceIn(0L, durationMs)
                                    positionMs = previewPos
                                    gestureHud = GestureHudState(
                                        type = if (previewPos >= exoPlayer.currentPosition) GestureHudType.SEEK_FORWARD else GestureHudType.SEEK_BACKWARD,
                                        label = "${formatDurationMs(previewPos)} / ${formatDurationMs(durationMs)}",
                                    )
                                },
                                onSeekCommit = { fraction ->
                                    val commitPos = (fraction * durationMs).toLong().coerceIn(0L, durationMs)
                                    positionMs = commitPos
                                    exoPlayer.seekTo(commitPos)
                                    isSeeking = false
                                    gestureHud = null
                                },
                                onStepSeek = { delta -> seekBy(delta) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("vod_player_seekbar"),
                            )
                            Text(
                                text = formatDurationMs(durationMs),
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    fontFeatureSettings = "tnum",
                                ),
                                color = PureWhite.copy(alpha = 0.85f),
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            PlayerGlassIconButton(
                                icon = if (isMuted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                                contentDescription = stringResource(if (isMuted) R.string.player_unmute else R.string.player_mute),
                                onClick = {
                                    isMuted = !isMuted
                                    exoPlayer.volume = if (isMuted) 0f else 1f
                                },
                                modifier = Modifier.testTag("vod_player_mute_button"),
                            )
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Text(
                                    text = "${formatDurationMs(positionMs)} / ${formatDurationMs(durationMs)}",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = FontWeight.Medium,
                                        fontFeatureSettings = "tnum",
                                    ),
                                    color = TextSecondary,
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Row(
                            modifier = Modifier
                                .weight(1f, fill = false)
                                .horizontalScroll(rememberScrollState()),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            if (target is VodPlaybackTarget.Movie || target is VodPlaybackTarget.Episode) {
                                PlayerControlChip(
                                    icon = Icons.Rounded.SkipNext,
                                    label = stringResource(R.string.player_skip_intro, skipIntroSeconds),
                                    onClick = { seekBy(skipIntroSeconds * 1000L) },
                                    modifier = Modifier.testTag("vod_player_skip_intro"),
                                )
                            }
                            PlayerControlChip(
                                icon = Icons.Rounded.Headphones,
                                label = stringResource(R.string.player_audio_only),
                                highlighted = isAudioOnly,
                                onClick = {
                                    isAudioOnly = !isAudioOnly
                                    applyAudioOnlyMode(exoPlayer, isAudioOnly)
                                },
                                modifier = Modifier.testTag("vod_player_audio_only_button"),
                            )
                            PlayerControlChip(
                                icon = Icons.Rounded.Speed,
                                label = if (playbackSpeed == 1.0f) "1.0x" else "${playbackSpeed}x",
                                highlighted = playbackSpeed != 1.0f,
                                onClick = {
                                    showEpisodesDrawer = false
                                    activePanelTab = PlayerPanelTab.SPEED
                                    showSettingsPanel = true
                                },
                                modifier = Modifier.testTag("vod_player_speed_button"),
                            )
                            PlayerControlChip(
                                icon = Icons.Rounded.ClosedCaption,
                                label = stringResource(R.string.player_subtitles),
                                highlighted = selectedSubtitleId != null,
                                onClick = {
                                    showEpisodesDrawer = false
                                    activePanelTab = PlayerPanelTab.SUBTITLES
                                    showSettingsPanel = true
                                },
                                modifier = Modifier.testTag("vod_player_cc_button"),
                            )
                            PlayerControlChip(
                                icon = Icons.Rounded.Settings,
                                label = qualityBadge.ifBlank { stringResource(R.string.player_settings) },
                                highlighted = showSettingsPanel,
                                onClick = {
                                    showEpisodesDrawer = false
                                    activePanelTab = PlayerPanelTab.QUALITY
                                    showSettingsPanel = true
                                },
                                modifier = Modifier.testTag("vod_player_settings_button"),
                            )
                            PlayerControlChip(
                                icon = Icons.Rounded.AspectRatio,
                                label = stringResource(
                                    when (aspectRatioMode) {
                                        AspectRatioMode.FIT -> R.string.aspect_fit
                                        AspectRatioMode.FILL -> R.string.aspect_fill
                                        AspectRatioMode.STRETCH -> R.string.aspect_stretch
                                    }
                                ),
                                onClick = { onAspectRatioChange(aspectRatioMode.next()) },
                                modifier = Modifier.testTag("vod_player_aspect_button"),
                            )
                            PlayerControlChip(
                                icon = Icons.AutoMirrored.Rounded.OpenInNew,
                                label = stringResource(R.string.player_external_short),
                                onClick = {
                                    val url = streamUrl
                                    if (!url.isNullOrBlank()) {
                                        exoPlayer.pause()
                                        persistProgress()
                                        if (!openInExternalPlayer(context, url, title)) {
                                            Toast.makeText(
                                                context,
                                                context.getString(R.string.err_no_external_player),
                                                Toast.LENGTH_SHORT,
                                            ).show()
                                        }
                                    }
                                },
                                modifier = Modifier.testTag("vod_player_external_button"),
                            )
                        }
                    }
                }
            }
        }

        PlayerSettingsFloatingPanel(
            visible = showSettingsPanel && !isLocked,
            activeTab = activePanelTab,
            availableTabs = listOf(
                PlayerPanelTab.QUALITY,
                PlayerPanelTab.AUDIO,
                PlayerPanelTab.SUBTITLES,
                PlayerPanelTab.SPEED,
                PlayerPanelTab.SLEEP,
            ),
            videoQualities = videoQualities,
            selectedQualityId = selectedQualityId,
            audioTracks = audioTracks,
            selectedAudioId = selectedAudioId,
            subtitleTracks = subtitleTracks,
            selectedSubtitleId = selectedSubtitleId,
            playbackSpeed = playbackSpeed,
            sleepTimerMinutes = sleepTimerMinutes,
            onSelectTab = { activePanelTab = it },
            onSelectQuality = { option ->
                selectedQualityId = option?.id
                applyVideoQuality(exoPlayer, option)
            },
            onSelectAudio = { option ->
                selectedAudioId = option.id
                applyAudioTrack(exoPlayer, option)
            },
            onSelectSubtitle = { option ->
                selectedSubtitleId = option?.id
                applySubtitleTrack(exoPlayer, option)
            },
            onSelectSpeed = { spd ->
                playbackSpeed = spd
                exoPlayer.setPlaybackSpeed(spd)
            },
            onSelectSleepTimer = { mins -> sleepTimerMinutes = mins },
            onClose = {
                showSettingsPanel = false
                runCatching { rootFocusRequester.requestFocus() }
            },
            subtitleSize = subtitleSize,
            onSelectSubtitleSize = onSubtitleSizeChange,
            modifier = Modifier.align(Alignment.CenterEnd),
        )

        // Episodes Drawer (Series only, no animation)
        if (showEpisodesDrawer && !isLocked && episodeTarget != null) {
            Surface(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .width(300.dp)
                    .fillMaxHeight()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .border(1.dp, BorderSubtle, RoundedCornerShape(topStart = 16.dp, bottomStart = 16.dp)),
                color = CardSurface,
                shape = RoundedCornerShape(topStart = 16.dp, bottomStart = 16.dp),
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = stringResource(R.string.player_episodes_drawer),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = TextPrimary,
                        )
                        var epCloseFocused by remember { mutableStateOf(false) }
                        IconButton(
                            onClick = { showEpisodesDrawer = false },
                            modifier = Modifier
                                .onFocusChanged { epCloseFocused = it.isFocused }
                                .remoteFocus(focused = epCloseFocused, shape = CircleShape),
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.player_back), tint = TextSecondary)
                        }
                    }
                    LazyColumn(
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        items(episodeTarget.episodeQueue, key = { it.episodeId }) { ep ->
                            val selected = ep.episodeId == episodeTarget.episode.episodeId
                            var focused by remember { mutableStateOf(false) }
                            val itemShape = RoundedCornerShape(10.dp)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .onFocusChanged { focused = it.hasFocus }
                                    .remoteFocus(focused = focused, shape = itemShape)
                                    .clip(itemShape)
                                    .background(if (selected) ElectricPurple else CardSurfaceHigh)
                                    .clickable {
                                        persistProgress()
                                        target = episodeTarget.copy(episode = ep, startPositionMs = 0L)
                                        showEpisodesDrawer = false
                                    }
                                    .padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = "S${ep.seasonNumber}·E${ep.episodeNumber}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (selected) PureWhite else SoftOrchid,
                                )
                                Text(
                                    text = ep.title,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                                    ),
                                    color = if (selected) PureWhite else TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
