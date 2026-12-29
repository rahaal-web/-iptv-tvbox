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
import androidx.compose.foundation.lazy.rememberLazyListState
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
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ClosedCaption
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.EventNote
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import com.example.core.preferences.StreamFormat
import com.example.core.preferences.SubtitleSize
import com.example.data.local.LiveCategoryEntity
import com.example.data.local.LiveChannelEntity
import com.example.data.model.EpgProgram
import com.example.data.repository.IptvRepository
import com.example.ui.components.EpgGuideDialog
import com.example.ui.components.LiveBadge
import com.example.ui.components.formatEpgTime
import com.example.ui.main.CAT_ALL
import com.example.ui.main.CAT_FAVORITES
import com.example.ui.main.CAT_RECENT
import com.example.ui.theme.BorderFocused
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.CardSurface
import com.example.ui.theme.CardSurfaceHigh
import com.example.ui.theme.ElectricPurple
import com.example.ui.theme.ErrorCoral
import com.example.ui.theme.PureBlack
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoseLive
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.findActivity
import com.example.ui.theme.remoteFocus
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

private const val DRAWER_PAGE_SIZE = 40

@OptIn(UnstableApi::class)
@Composable
fun LivePlayerScreen(
    accountId: Long,
    initialChannel: LiveChannelEntity,
    initialCategoryId: String,
    streamFormat: StreamFormat,
    aspectRatioMode: AspectRatioMode,
    playerManager: SharedPlayerManager,
    repository: IptvRepository,
    onAspectRatioChange: (AspectRatioMode) -> Unit,
    onToggleFavorite: (LiveChannelEntity) -> Unit,
    onBack: () -> Unit,
    bufferPreset: BufferPreset = BufferPreset.FAST,
    decoderMode: DecoderMode = DecoderMode.AUTO,
    subtitleSize: SubtitleSize = SubtitleSize.NORMAL,
    onSubtitleSizeChange: (SubtitleSize) -> Unit = {},
    onPlayCatchup: ((channelName: String, programTitle: String, url: String) -> Unit)? = null,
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

    var currentChannel by remember(initialChannel.streamId) { mutableStateOf(initialChannel) }
    var previousChannelId by remember { mutableStateOf("") }
    var activeCategoryId by remember { mutableStateOf(initialCategoryId.ifBlank { CAT_ALL }) }
    var categoryName by remember { mutableStateOf("") }
    var activeFormat by remember(streamFormat) { mutableStateOf(streamFormat) }
    var triedFallbackFormat by remember { mutableStateOf(false) }
    var streamUrl by remember { mutableStateOf<String?>(null) }
    var isBuffering by remember { mutableStateOf(true) }
    var isPlaying by remember { mutableStateOf(true) }
    var isMuted by remember { mutableStateOf(false) }
    var isAudioOnly by remember { mutableStateOf(false) }
    var isLocked by remember { mutableStateOf(false) }
    var showControls by remember { mutableStateOf(true) }
    var hasOverlayFocus by remember { mutableStateOf(false) }
    var showChannelDrawer by remember { mutableStateOf(false) }
    var showCategoriesDrawer by remember { mutableStateOf(false) }
    var showSettingsPanel by remember { mutableStateOf(false) }
    var showEpgDialog by remember { mutableStateOf(false) }
    var shortEpg by remember { mutableStateOf<List<EpgProgram>>(emptyList()) }
    var isRootFocused by remember { mutableStateOf(true) }
    var activePanelTab by remember { mutableStateOf(PlayerPanelTab.QUALITY) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var reconnectAttempt by remember { mutableIntStateOf(0) }
    val maxReconnectAttempts = 3

    // Remote numeric jump buffer (0-9 keys)
    var digitBuffer by remember { mutableStateOf("") }

    // Lazy paged drawer state (never holds all channels in RAM)
    var drawerChannels by remember { mutableStateOf<List<LiveChannelEntity>>(emptyList()) }
    var drawerChannelsLoading by remember { mutableStateOf(false) }
    var drawerChannelsHasMore by remember { mutableStateOf(false) }
    var drawerCategories by remember { mutableStateOf<List<LiveCategoryEntity>>(emptyList()) }
    var drawerCategoriesLoading by remember { mutableStateOf(false) }
    var drawerCategoriesHasMore by remember { mutableStateOf(false) }

    // Advanced player state
    var qualityBadge by remember { mutableStateOf("") }
    var videoQualities by remember { mutableStateOf<List<PlayerTrackOption>>(emptyList()) }
    var selectedQualityId by remember { mutableStateOf<String?>(null) }
    var audioTracks by remember { mutableStateOf<List<PlayerTrackOption>>(emptyList()) }
    var selectedAudioId by remember { mutableStateOf<String?>(null) }
    var subtitleTracks by remember { mutableStateOf<List<PlayerTrackOption>>(emptyList()) }
    var selectedSubtitleId by remember { mutableStateOf<String?>(null) }
    var sleepTimerMinutes by remember { mutableIntStateOf(0) }
    var sleepRemainingMin by remember { mutableIntStateOf(0) }
    var gestureHud by remember { mutableStateOf<GestureHudState?>(null) }
    var currentBrightness by remember {
        val initial = activity?.window?.attributes?.screenBrightness ?: -1f
        mutableFloatStateOf(if (initial in 0f..1f) initial else 0.55f)
    }

    val rootFocusRequester = remember { FocusRequester() }
    val channelDrawerFocus = remember { FocusRequester() }
    val categoryDrawerFocus = remember { FocusRequester() }
    val channelListState = rememberLazyListState()
    val categoryListState = rememberLazyListState()

    PlayerLandscapeFullscreenEffect(activity)

    // Acquire single shared ExoPlayer instance tuned to user's buffer & decoder settings
    val exoPlayer = remember(playerManager, bufferPreset, decoderMode) {
        playerManager.acquire(bufferPreset, decoderMode)
    }

    LaunchedEffect(Unit) {
        runCatching { rootFocusRequester.requestFocus() }
        val savedPrev = repository.preferences.state.first().previousLiveChannelId
        if (savedPrev.isNotBlank() && savedPrev != currentChannel.streamId) {
            previousChannelId = savedPrev
        }
    }

    // Fetch short Now/Next EPG lazily on IO; hidden automatically if server provides none
    LaunchedEffect(accountId, currentChannel.streamId) {
        shortEpg = emptyList()
        if (currentChannel.directStreamUrl.isBlank()) {
            shortEpg = repository.fetchShortEpg(accountId, currentChannel.streamId)
        }
    }

    // Load lazy channel drawer pages
    fun loadDrawerChannels(reset: Boolean) {
        if (drawerChannelsLoading) return
        if (!reset && !drawerChannelsHasMore) return
        val offset = if (reset) 0 else drawerChannels.size
        drawerChannelsLoading = true
        scope.launch {
            val page = repository.getLiveChannelsPage(accountId, activeCategoryId, "", DRAWER_PAGE_SIZE, offset)
            drawerChannels = if (reset) page else drawerChannels + page
            drawerChannelsHasMore = page.size == DRAWER_PAGE_SIZE
            drawerChannelsLoading = false
        }
    }

    fun loadDrawerCategories(reset: Boolean) {
        if (drawerCategoriesLoading) return
        if (!reset && !drawerCategoriesHasMore) return
        val offset = if (reset) 0 else drawerCategories.size
        drawerCategoriesLoading = true
        scope.launch {
            val page = repository.getLiveCategoriesPage(accountId, DRAWER_PAGE_SIZE, offset)
            drawerCategories = if (reset) page else drawerCategories + page
            drawerCategoriesHasMore = page.size == DRAWER_PAGE_SIZE
            drawerCategoriesLoading = false
        }
    }

    LaunchedEffect(showChannelDrawer, activeCategoryId) {
        if (showChannelDrawer) {
            loadDrawerChannels(reset = true)
            delay(50)
            runCatching { channelDrawerFocus.requestFocus() }
        }
    }

    LaunchedEffect(showCategoriesDrawer) {
        if (showCategoriesDrawer) {
            if (drawerCategories.isEmpty()) loadDrawerCategories(reset = true)
            delay(50)
            runCatching { categoryDrawerFocus.requestFocus() }
        }
    }

    // Infinite scroll pagination triggers for drawers
    val shouldLoadMoreChannels by remember {
        derivedStateOf {
            val lastVisible = channelListState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            drawerChannelsHasMore && !drawerChannelsLoading && lastVisible >= (drawerChannels.size - 8).coerceAtLeast(0)
        }
    }
    LaunchedEffect(shouldLoadMoreChannels) {
        if (shouldLoadMoreChannels) loadDrawerChannels(reset = false)
    }

    val shouldLoadMoreCategories by remember {
        derivedStateOf {
            val lastVisible = categoryListState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            drawerCategoriesHasMore && !drawerCategoriesLoading && lastVisible >= (drawerCategories.size - 8).coerceAtLeast(0)
        }
    }
    LaunchedEffect(shouldLoadMoreCategories) {
        if (shouldLoadMoreCategories) loadDrawerCategories(reset = false)
    }

    fun jumpToChannelNumber(rawDigits: String) {
        val num = rawDigits.toIntOrNull() ?: return
        digitBuffer = ""
        scope.launch {
            val found = repository.getChannelByNumber(accountId, num)
            if (found != null) {
                if (found.streamId != currentChannel.streamId) {
                    previousChannelId = currentChannel.streamId
                    repository.preferences.setPreviousLiveChannel(currentChannel.streamId)
                }
                currentChannel = found
                showControls = true
            } else {
                Toast.makeText(
                    context,
                    context.getString(R.string.player_channel_not_found, num),
                    Toast.LENGTH_SHORT,
                ).show()
            }
        }
    }

    // Debounce remote number-key entry (1.2s)
    LaunchedEffect(digitBuffer) {
        if (digitBuffer.isNotEmpty()) {
            delay(1200)
            jumpToChannelNumber(digitBuffer)
        }
    }

    LaunchedEffect(showControls) {
        if (!showControls) {
            hasOverlayFocus = false
            runCatching { rootFocusRequester.requestFocus() }
        }
    }

    // Auto-hide controls while playing unless the user is actively focusing a control button
    LaunchedEffect(showControls, isPlaying, showChannelDrawer, showCategoriesDrawer, showSettingsPanel, errorMessage, isLocked, hasOverlayFocus) {
        if (showControls && isPlaying && !showChannelDrawer && !showCategoriesDrawer && !showSettingsPanel && errorMessage == null && !isLocked && !hasOverlayFocus) {
            delay(4200)
            showControls = false
            runCatching { rootFocusRequester.requestFocus() }
        }
    }

    // Auto-hide gesture HUD
    LaunchedEffect(gestureHud) {
        if (gestureHud != null) {
            delay(950)
            gestureHud = null
        }
    }

    // Sleep timer countdown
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

    // Fetch category label for Channel Info Bar
    LaunchedEffect(currentChannel.categoryId, accountId) {
        categoryName = repository.getLiveCategoryName(accountId, currentChannel.categoryId).orEmpty()
    }

    // Load stream URL & persist last/previous channel for remote recall
    LaunchedEffect(currentChannel.streamId, activeFormat, accountId) {
        errorMessage = null
        isBuffering = true
        reconnectAttempt = 0
        selectedQualityId = null
        selectedAudioId = null
        selectedSubtitleId = null
        qualityBadge = ""
        repository.markChannelWatched(accountId, currentChannel.streamId)
        val prevStored = previousChannelId
        if (prevStored.isNotBlank() && prevStored != currentChannel.streamId) {
            repository.preferences.setPreviousLiveChannel(prevStored)
        }
        repository.preferences.setLastLiveChannel(currentChannel.streamId)
        val resolved = repository.buildPlaybackUrl(accountId, currentChannel, activeFormat)
        streamUrl = resolved
        if (resolved.isNullOrBlank()) {
            isBuffering = false
            errorMessage = "Could not build stream URL. Please sign in again."
        } else {
            exoPlayer.setMediaItem(MediaItem.fromUri(resolved))
            exoPlayer.prepare()
            exoPlayer.playWhenReady = true
            applyAudioOnlyMode(exoPlayer, isAudioOnly)
        }
    }

    // Reset format fallback state only when switching to a different channel
    LaunchedEffect(currentChannel.streamId) {
        triedFallbackFormat = false
        activeFormat = streamFormat
    }

    // Stall watchdog: auto-reconnect if buffering hangs > 14s
    LaunchedEffect(isBuffering, errorMessage, streamUrl, currentChannel.streamId) {
        if (isBuffering && errorMessage == null && !streamUrl.isNullOrBlank()) {
            delay(14_000L)
            if (isBuffering && errorMessage == null && exoPlayer.playWhenReady) {
                if (reconnectAttempt < maxReconnectAttempts) {
                    reconnectAttempt++
                    streamUrl?.let { url ->
                        exoPlayer.setMediaItem(MediaItem.fromUri(url))
                        exoPlayer.prepare()
                        exoPlayer.playWhenReady = true
                    }
                } else if (!triedFallbackFormat && currentChannel.directStreamUrl.isBlank()) {
                    triedFallbackFormat = true
                    val alt = if (activeFormat == StreamFormat.M3U8) StreamFormat.TS else StreamFormat.M3U8
                    Toast.makeText(
                        context,
                        context.getString(R.string.player_switching_format, alt.ext.uppercase()),
                        Toast.LENGTH_SHORT,
                    ).show()
                    activeFormat = alt
                }
            }
        }
    }

    // Attach listener & release shared player ref on dispose
    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                isBuffering = playbackState == Player.STATE_BUFFERING
                if (playbackState == Player.STATE_READY) {
                    reconnectAttempt = 0
                    errorMessage = null
                    qualityBadge = detectVideoQualityBadge(exoPlayer)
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
                    scope.launch {
                        delay(1500L * reconnectAttempt)
                        streamUrl?.let { url ->
                            exoPlayer.setMediaItem(MediaItem.fromUri(url))
                            exoPlayer.prepare()
                            exoPlayer.playWhenReady = true
                        }
                    }
                } else if (!triedFallbackFormat && currentChannel.directStreamUrl.isBlank()) {
                    // Auto-switch between HLS (.m3u8) and MPEG-TS (.ts) on live stream failure
                    triedFallbackFormat = true
                    val alt = if (activeFormat == StreamFormat.M3U8) StreamFormat.TS else StreamFormat.M3U8
                    Toast.makeText(
                        context,
                        context.getString(R.string.player_switching_format, alt.ext.uppercase()),
                        Toast.LENGTH_SHORT,
                    ).show()
                    activeFormat = alt
                } else {
                    isBuffering = false
                    errorMessage = error.localizedMessage ?: "Stream interrupted"
                }
            }
        }
        exoPlayer.addListener(listener)
        onDispose {
            exoPlayer.removeListener(listener)
            applyAudioOnlyMode(exoPlayer, false)
            exoPlayer.stop()
            exoPlayer.clearMediaItems()
            playerManager.release()
        }
    }

    fun switchToChannel(target: LiveChannelEntity) {
        if (target.streamId == currentChannel.streamId) return
        previousChannelId = currentChannel.streamId
        scope.launch {
            repository.preferences.setPreviousLiveChannel(currentChannel.streamId)
        }
        currentChannel = target
        showControls = true
    }

    fun switchToPreviousChannel() {
        val prevId = previousChannelId
        if (prevId.isBlank() || prevId == currentChannel.streamId) return
        scope.launch {
            val found = repository.getChannelById(accountId, prevId)
            if (found != null) {
                switchToChannel(found)
            }
        }
    }

    fun switchRelative(next: Boolean) {
        scope.launch {
            val target = repository.getAdjacentChannel(
                accountId = accountId,
                categoryId = activeCategoryId,
                currentNum = currentChannel.num,
                next = next,
            )
            if (target != null) {
                switchToChannel(target)
            }
        }
    }

    fun manualRetry() {
        val url = streamUrl ?: return
        reconnectAttempt = 0
        errorMessage = null
        isBuffering = true
        exoPlayer.setMediaItem(MediaItem.fromUri(url))
        exoPlayer.prepare()
        exoPlayer.playWhenReady = true
    }

    fun closeOpenPanels(): Boolean {
        return when {
            showSettingsPanel -> {
                showSettingsPanel = false
                runCatching { rootFocusRequester.requestFocus() }
                true
            }
            showChannelDrawer -> {
                showChannelDrawer = false
                runCatching { rootFocusRequester.requestFocus() }
                true
            }
            showCategoriesDrawer -> {
                showCategoriesDrawer = false
                runCatching { rootFocusRequester.requestFocus() }
                true
            }
            else -> false
        }
    }

    BackHandler {
        when {
            closeOpenPanels() -> Unit
            isLocked -> showControls = true
            showControls -> {
                showControls = false
                hasOverlayFocus = false
                runCatching { rootFocusRequester.requestFocus() }
            }
            else -> onBack()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(PureBlack)
            .focusRequester(rootFocusRequester)
            .onFocusChanged { isRootFocused = it.isFocused }
            .focusable()
            .onPreviewKeyEvent { ev ->
                val native = ev.nativeKeyEvent
                if (native.action != KeyEvent.ACTION_DOWN) return@onPreviewKeyEvent false
                val code = native.keyCode

                // Number keys 0-9 jump to channel number anywhere in player
                if (code in KeyEvent.KEYCODE_0..KeyEvent.KEYCODE_9 || code in KeyEvent.KEYCODE_NUMPAD_0..KeyEvent.KEYCODE_NUMPAD_9) {
                    val digit = if (code >= KeyEvent.KEYCODE_NUMPAD_0) {
                        code - KeyEvent.KEYCODE_NUMPAD_0
                    } else {
                        code - KeyEvent.KEYCODE_0
                    }
                    if (digitBuffer.length < 5) {
                        digitBuffer += digit.toString()
                    }
                    return@onPreviewKeyEvent true
                }

                // Channel Up/Down always switch channel immediately
                if (code == KeyEvent.KEYCODE_CHANNEL_UP || code == KeyEvent.KEYCODE_PAGE_UP || code == KeyEvent.KEYCODE_MEDIA_NEXT) {
                    switchRelative(next = true)
                    return@onPreviewKeyEvent true
                }
                if (code == KeyEvent.KEYCODE_CHANNEL_DOWN || code == KeyEvent.KEYCODE_PAGE_DOWN || code == KeyEvent.KEYCODE_MEDIA_PREVIOUS) {
                    switchRelative(next = false)
                    return@onPreviewKeyEvent true
                }
                if (code == KeyEvent.KEYCODE_LAST_CHANNEL) {
                    switchToPreviousChannel()
                    return@onPreviewKeyEvent true
                }
                if (code == KeyEvent.KEYCODE_MEDIA_PLAY) {
                    exoPlayer.play()
                    showControls = true
                    return@onPreviewKeyEvent true
                }
                if (code == KeyEvent.KEYCODE_MEDIA_PAUSE) {
                    exoPlayer.pause()
                    showControls = true
                    return@onPreviewKeyEvent true
                }
                if (code == KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE) {
                    if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
                    showControls = true
                    return@onPreviewKeyEvent true
                }
                if (code == KeyEvent.KEYCODE_MEDIA_STOP) {
                    exoPlayer.pause()
                    showControls = true
                    return@onPreviewKeyEvent true
                }

                // If any drawer/panel is open, let Compose focus navigation handle D-pad normally
                val panelOpen = showChannelDrawer || showCategoriesDrawer || showSettingsPanel
                if (panelOpen || isLocked) {
                    return@onPreviewKeyEvent false
                }

                // Numeric confirm with OK
                if ((code == KeyEvent.KEYCODE_DPAD_CENTER || code == KeyEvent.KEYCODE_ENTER) && digitBuffer.isNotEmpty()) {
                    jumpToChannelNumber(digitBuffer)
                    return@onPreviewKeyEvent true
                }

                if (code == KeyEvent.KEYCODE_MENU || code == KeyEvent.KEYCODE_SETTINGS) {
                    showSettingsPanel = true
                    return@onPreviewKeyEvent true
                }
                if (code == KeyEvent.KEYCODE_INFO || code == KeyEvent.KEYCODE_GUIDE) {
                    showControls = !showControls
                    return@onPreviewKeyEvent true
                }

                // When controls are hidden or root container holds focus (no button selected),
                // bind direct TV remote shortcuts:
                // UP/DOWN: switch channel | OK: open channel list | LEFT: open categories | RIGHT: show controls
                if (!showControls || isRootFocused) {
                    when (code) {
                        KeyEvent.KEYCODE_DPAD_UP -> {
                            switchRelative(next = false)
                            true
                        }
                        KeyEvent.KEYCODE_DPAD_DOWN -> {
                            switchRelative(next = true)
                            true
                        }
                        KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER -> {
                            showChannelDrawer = true
                            true
                        }
                        KeyEvent.KEYCODE_DPAD_LEFT -> {
                            showCategoriesDrawer = true
                            true
                        }
                        KeyEvent.KEYCODE_DPAD_RIGHT -> {
                            if (!showControls) {
                                showControls = true
                                true
                            } else {
                                false
                            }
                        }
                        else -> false
                    }
                } else {
                    false
                }
            }
            .pointerInput(isLocked, showChannelDrawer, showCategoriesDrawer, showSettingsPanel) {
                detectTapGestures(
                    onTap = {
                        if (!closeOpenPanels()) {
                            showControls = !showControls
                        }
                    }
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
            },
    ) {
        // Video Surface (SurfaceView default = lowest RAM & direct hardware overlay)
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
                    title = "#${currentChannel.num}  ${currentChannel.name}",
                    badge = activeFormat.ext.uppercase(),
                    isPlaying = isPlaying,
                    onExitAudioOnly = {
                        isAudioOnly = false
                        applyAudioOnlyMode(exoPlayer, false)
                    },
                )
            }
        }

        // Numeric Jump OSD (0-9 remote entry)
        if (digitBuffer.isNotEmpty()) {
            Surface(
                color = CardSurface,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(20.dp)
                    .border(2.dp, BorderFocused, RoundedCornerShape(12.dp)),
            ) {
                Text(
                    text = "CH ${digitBuffer}_",
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum",
                        fontSize = 30.sp,
                    ),
                    color = PureWhite,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
                )
            }
        }

        // Gesture HUD
        GestureHudOverlay(
            hud = gestureHud,
            modifier = Modifier
                .align(Alignment.Center)
                .padding(bottom = 110.dp),
        )

        // Buffering / Reconnecting Overlay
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
                Text(
                    text = if (reconnectAttempt > 0) {
                        stringResource(R.string.player_reconnecting, reconnectAttempt, maxReconnectAttempts)
                    } else {
                        stringResource(R.string.player_loading)
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = PureWhite,
                )
            }
        }

        // Error Overlay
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
                    var retryFocused by remember { mutableStateOf(false) }
                    Button(
                        onClick = { manualRetry() },
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricPurple),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .onFocusChanged { retryFocused = it.isFocused }
                            .remoteFocus(retryFocused, RoundedCornerShape(12.dp))
                            .testTag("player_retry_button"),
                    ) {
                        Icon(Icons.Rounded.Refresh, null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.err_playback_retry))
                    }
                }
            }
        }

        // Screen Locked Overlay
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
                    modifier = Modifier.testTag("player_unlock_button"),
                )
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
                        onClick = onBack,
                        modifier = Modifier.testTag("player_back_button"),
                    )
                    Column(modifier = Modifier.weight(1f).padding(horizontal = 4.dp)) {
                        Text(
                            text = "#${currentChannel.num}  ${currentChannel.name}",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = PureWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            LiveBadge()
                            if (categoryName.isNotBlank()) {
                                Text(
                                    text = categoryName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            if (qualityBadge.isNotBlank()) {
                                PlayerBadgePill(text = qualityBadge, accent = true)
                            }
                            PlayerBadgePill(text = activeFormat.ext.uppercase())
                            PlayerBadgePill(
                                text = when (decoderMode) {
                                    DecoderMode.AUTO -> "AUTO"
                                    DecoderMode.HARDWARE -> "HW"
                                    DecoderMode.SOFTWARE -> "SW"
                                }
                            )
                            if (sleepRemainingMin > 0) {
                                PlayerBadgePill(text = stringResource(R.string.player_sleep_left, sleepRemainingMin))
                            }
                        }
                        if (shortEpg.isNotEmpty()) {
                            val nowProg = shortEpg.firstOrNull()
                            val nextProg = shortEpg.getOrNull(1)
                            if (nowProg != null) {
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = "${stringResource(R.string.epg_now)}: ${nowProg.title} (${formatEpgTime(nowProg.startEpochSec)}–${formatEpgTime(nowProg.endEpochSec)})",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = PureWhite,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(0.7f)
                                        .height(2.5.dp)
                                        .background(PureWhite.copy(alpha = 0.22f)),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(nowProg.progressFraction())
                                            .height(2.5.dp)
                                            .background(ElectricPurple),
                                    )
                                }
                            }
                            if (nextProg != null) {
                                Text(
                                    text = "${stringResource(R.string.epg_next)}: ${nextProg.title} (${formatEpgTime(nextProg.startEpochSec)})",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                    PlayerGlassIconButton(
                        icon = if (currentChannel.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = stringResource(R.string.toggle_favorite),
                        tint = if (currentChannel.isFavorite) RoseLive else PureWhite,
                        onClick = {
                            val toggled = currentChannel.copy(isFavorite = !currentChannel.isFavorite)
                            onToggleFavorite(currentChannel)
                            currentChannel = toggled
                            Toast.makeText(
                                context,
                                context.getString(
                                    if (toggled.isFavorite) R.string.added_to_favorites else R.string.removed_from_favorites
                                ),
                                Toast.LENGTH_SHORT,
                            ).show()
                        },
                        modifier = Modifier.testTag("player_favorite_button"),
                    )
                    PlayerGlassIconButton(
                        icon = Icons.Rounded.Category,
                        contentDescription = stringResource(R.string.player_categories_drawer),
                        onClick = {
                            showSettingsPanel = false
                            showChannelDrawer = false
                            showCategoriesDrawer = true
                        },
                        modifier = Modifier.testTag("player_categories_button"),
                    )
                    if (previousChannelId.isNotBlank() && previousChannelId != currentChannel.streamId) {
                        PlayerGlassIconButton(
                            icon = Icons.Rounded.History,
                            contentDescription = stringResource(R.string.player_recall_channel),
                            onClick = { switchToPreviousChannel() },
                            modifier = Modifier.testTag("player_recall_button"),
                        )
                    }
                    PlayerGlassIconButton(
                        icon = Icons.AutoMirrored.Rounded.List,
                        contentDescription = stringResource(R.string.player_channels_drawer),
                        onClick = {
                            showSettingsPanel = false
                            showCategoriesDrawer = false
                            showChannelDrawer = true
                        },
                        modifier = Modifier.testTag("player_channels_button"),
                    )
                    PlayerGlassIconButton(
                        icon = Icons.Rounded.Lock,
                        contentDescription = stringResource(R.string.player_lock),
                        onClick = {
                            isLocked = true
                            showChannelDrawer = false
                            showCategoriesDrawer = false
                            showSettingsPanel = false
                        },
                        modifier = Modifier.testTag("player_lock_button"),
                    )
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        PlayerGlassIconButton(
                            icon = Icons.Rounded.PictureInPictureAlt,
                            contentDescription = stringResource(R.string.player_pip),
                            onClick = { enterPipIfSupported(activity) },
                            modifier = Modifier.testTag("player_pip_button"),
                        )
                    }
                }

                // Center Play/Pause + Prev/Next Channel
                Row(
                    modifier = Modifier.align(Alignment.Center),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(26.dp),
                ) {
                    PlayerGlassIconButton(
                        icon = Icons.Rounded.SkipPrevious,
                        contentDescription = stringResource(R.string.player_prev_channel),
                        onClick = { switchRelative(next = false) },
                        sizeDp = 52,
                        modifier = Modifier.testTag("player_prev_button"),
                    )

                    var playFocused by remember { mutableStateOf(false) }
                    Surface(
                        color = ElectricPurple,
                        shape = CircleShape,
                        modifier = Modifier
                            .size(68.dp)
                            .onFocusChanged { playFocused = it.hasFocus }
                            .remoteFocus(focused = playFocused, shape = CircleShape)
                            .testTag("player_play_pause_button"),
                    ) {
                        IconButton(
                            onClick = { if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play() },
                            modifier = Modifier.fillMaxSize(),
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
                        icon = Icons.Rounded.SkipNext,
                        contentDescription = stringResource(R.string.player_next_channel),
                        onClick = { switchRelative(next = true) },
                        sizeDp = 52,
                        modifier = Modifier.testTag("player_next_button"),
                    )
                }

                // Bottom Bar
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .background(PureBlack.copy(alpha = 0.82f))
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(3.dp)
                            .background(ElectricPurple)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            PlayerGlassIconButton(
                                icon = if (isMuted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                                contentDescription = stringResource(if (isMuted) R.string.player_unmute else R.string.player_mute),
                                onClick = {
                                    isMuted = !isMuted
                                    exoPlayer.volume = if (isMuted) 0f else 1f
                                },
                                modifier = Modifier.testTag("player_mute_button"),
                            )
                            Text(
                                text = stringResource(R.string.player_remote_hint),
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.width(260.dp),
                            )
                        }

                        Row(
                            modifier = Modifier
                                .weight(1f, fill = false)
                                .horizontalScroll(rememberScrollState()),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            if (currentChannel.directStreamUrl.isBlank()) {
                                PlayerControlChip(
                                    icon = Icons.Rounded.EventNote,
                                    label = stringResource(R.string.epg_short_label),
                                    onClick = {
                                        showChannelDrawer = false
                                        showCategoriesDrawer = false
                                        showSettingsPanel = false
                                        showEpgDialog = true
                                    },
                                    modifier = Modifier.testTag("player_epg_button"),
                                )
                                PlayerControlChip(
                                    icon = Icons.Rounded.Refresh,
                                    label = activeFormat.ext.uppercase(),
                                    onClick = {
                                        triedFallbackFormat = false
                                        val alt = if (activeFormat == StreamFormat.M3U8) StreamFormat.TS else StreamFormat.M3U8
                                        Toast.makeText(
                                            context,
                                            context.getString(R.string.player_switching_format, alt.ext.uppercase()),
                                            Toast.LENGTH_SHORT,
                                        ).show()
                                        activeFormat = alt
                                    },
                                    modifier = Modifier.testTag("player_format_toggle"),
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
                                modifier = Modifier.testTag("player_audio_only_button"),
                            )
                            PlayerControlChip(
                                icon = Icons.Rounded.ClosedCaption,
                                label = stringResource(R.string.player_subtitles),
                                highlighted = selectedSubtitleId != null,
                                onClick = {
                                    showChannelDrawer = false
                                    showCategoriesDrawer = false
                                    activePanelTab = PlayerPanelTab.SUBTITLES
                                    showSettingsPanel = true
                                },
                                modifier = Modifier.testTag("player_cc_button"),
                            )
                            PlayerControlChip(
                                icon = Icons.Rounded.Timer,
                                label = if (sleepRemainingMin > 0) stringResource(R.string.player_sleep_minutes, sleepRemainingMin)
                                else stringResource(R.string.player_sleep_timer),
                                highlighted = sleepRemainingMin > 0,
                                onClick = {
                                    showChannelDrawer = false
                                    showCategoriesDrawer = false
                                    activePanelTab = PlayerPanelTab.SLEEP
                                    showSettingsPanel = true
                                },
                                modifier = Modifier.testTag("player_sleep_button"),
                            )
                            PlayerControlChip(
                                icon = Icons.Rounded.Settings,
                                label = qualityBadge.ifBlank { stringResource(R.string.player_settings) },
                                highlighted = showSettingsPanel,
                                onClick = {
                                    showChannelDrawer = false
                                    showCategoriesDrawer = false
                                    activePanelTab = PlayerPanelTab.QUALITY
                                    showSettingsPanel = true
                                },
                                modifier = Modifier.testTag("player_settings_button"),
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
                                modifier = Modifier.testTag("player_aspect_button"),
                            )
                            PlayerControlChip(
                                icon = Icons.AutoMirrored.Rounded.OpenInNew,
                                label = stringResource(R.string.player_external_short),
                                onClick = {
                                    val url = streamUrl
                                    if (!url.isNullOrBlank()) {
                                        exoPlayer.pause()
                                        if (!openInExternalPlayer(context, url, currentChannel.name)) {
                                            Toast.makeText(
                                                context,
                                                context.getString(R.string.err_no_external_player),
                                                Toast.LENGTH_SHORT,
                                            ).show()
                                        }
                                    }
                                },
                                modifier = Modifier.testTag("player_external_button"),
                            )
                        }
                    }
                }
            }
        }

        // Settings Panel (Quality / Audio / Subtitles / Sleep Timer)
        PlayerSettingsFloatingPanel(
            visible = showSettingsPanel && !isLocked,
            activeTab = activePanelTab,
            availableTabs = listOf(
                PlayerPanelTab.QUALITY,
                PlayerPanelTab.AUDIO,
                PlayerPanelTab.SUBTITLES,
                PlayerPanelTab.SLEEP,
            ),
            videoQualities = videoQualities,
            selectedQualityId = selectedQualityId,
            audioTracks = audioTracks,
            selectedAudioId = selectedAudioId,
            subtitleTracks = subtitleTracks,
            selectedSubtitleId = selectedSubtitleId,
            playbackSpeed = 1.0f,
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
            onSelectSpeed = {},
            onSelectSleepTimer = { mins -> sleepTimerMinutes = mins },
            onClose = {
                showSettingsPanel = false
                runCatching { rootFocusRequester.requestFocus() }
            },
            subtitleSize = subtitleSize,
            onSelectSubtitleSize = onSubtitleSizeChange,
            modifier = Modifier.align(Alignment.CenterEnd),
        )

        // Left Categories Drawer (opened via Left D-pad key)
        if (showCategoriesDrawer && !isLocked) {
            Surface(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .width(290.dp)
                    .fillMaxHeight()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .border(1.dp, BorderSubtle, RoundedCornerShape(topEnd = 16.dp, bottomEnd = 16.dp)),
                color = CardSurface,
                shape = RoundedCornerShape(topEnd = 16.dp, bottomEnd = 16.dp),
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
                            text = stringResource(R.string.player_categories_drawer),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = TextPrimary,
                        )
                        var catCloseFocused by remember { mutableStateOf(false) }
                        IconButton(
                            onClick = {
                                showCategoriesDrawer = false
                                runCatching { rootFocusRequester.requestFocus() }
                            },
                            modifier = Modifier
                                .onFocusChanged { catCloseFocused = it.isFocused }
                                .remoteFocus(focused = catCloseFocused, shape = CircleShape),
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.player_back), tint = TextSecondary)
                        }
                    }
                    LazyColumn(
                        state = categoryListState,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        val builtins = listOf(
                            CAT_ALL to R.string.category_all,
                            CAT_FAVORITES to R.string.category_favorites,
                            CAT_RECENT to R.string.category_recent,
                        )
                        items(builtins.size) { index ->
                            val (catId, labelRes) = builtins[index]
                            DrawerCategoryRow(
                                label = stringResource(labelRes),
                                selected = activeCategoryId == catId,
                                modifier = if (index == 0) Modifier.focusRequester(categoryDrawerFocus) else Modifier,
                                onClick = {
                                    activeCategoryId = catId
                                    scope.launch { repository.preferences.setLastLiveCategory(catId) }
                                    showCategoriesDrawer = false
                                    showChannelDrawer = true
                                },
                            )
                        }
                        items(drawerCategories, key = { it.categoryId }) { cat ->
                            DrawerCategoryRow(
                                label = cat.name,
                                selected = activeCategoryId == cat.categoryId,
                                onClick = {
                                    activeCategoryId = cat.categoryId
                                    scope.launch { repository.preferences.setLastLiveCategory(cat.categoryId) }
                                    showCategoriesDrawer = false
                                    showChannelDrawer = true
                                },
                            )
                        }
                        if (drawerCategoriesLoading) {
                            item {
                                Box(
                                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    CircularProgressIndicator(color = ElectricPurple, modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Right Lazy-Paged Channels Drawer (opened via OK key)
        if (showChannelDrawer && !isLocked) {
            Surface(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .width(310.dp)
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
                            text = stringResource(R.string.player_channels_drawer),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = TextPrimary,
                        )
                        Row {
                            var chCatFocused by remember { mutableStateOf(false) }
                            IconButton(
                                onClick = {
                                    showChannelDrawer = false
                                    showCategoriesDrawer = true
                                },
                                modifier = Modifier
                                    .onFocusChanged { chCatFocused = it.isFocused }
                                    .remoteFocus(focused = chCatFocused, shape = CircleShape),
                            ) {
                                Icon(Icons.Rounded.Category, contentDescription = stringResource(R.string.player_categories_drawer), tint = TextSecondary)
                            }
                            var chCloseFocused by remember { mutableStateOf(false) }
                            IconButton(
                                onClick = {
                                    showChannelDrawer = false
                                    runCatching { rootFocusRequester.requestFocus() }
                                },
                                modifier = Modifier
                                    .onFocusChanged { chCloseFocused = it.isFocused }
                                    .remoteFocus(focused = chCloseFocused, shape = CircleShape),
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.player_back), tint = TextSecondary)
                            }
                        }
                    }
                    LazyColumn(
                        state = channelListState,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        if (drawerChannels.isEmpty() && !drawerChannelsLoading) {
                            item {
                                Text(
                                    text = stringResource(R.string.empty_channels_title),
                                    color = TextMuted,
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.padding(16.dp),
                                )
                            }
                        }
                        items(drawerChannels.size, key = { drawerChannels[it].streamId }) { idx ->
                            val ch = drawerChannels[idx]
                            val selected = ch.streamId == currentChannel.streamId
                            var focused by remember { mutableStateOf(false) }
                            val itemShape = RoundedCornerShape(10.dp)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .then(if (idx == 0) Modifier.focusRequester(channelDrawerFocus) else Modifier)
                                    .onFocusChanged { focused = it.hasFocus }
                                    .remoteFocus(focused = focused, shape = itemShape)
                                    .clip(itemShape)
                                    .background(if (selected) ElectricPurple else CardSurfaceHigh)
                                    .clickable {
                                        switchToChannel(ch)
                                        showChannelDrawer = false
                                        runCatching { rootFocusRequester.requestFocus() }
                                    }
                                    .padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = "#${ch.num}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) PureWhite else TextSecondary,
                                )
                                Text(
                                    text = ch.name,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                                    ),
                                    color = if (selected) PureWhite else TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                if (ch.isFavorite) {
                                    Icon(
                                        imageVector = Icons.Rounded.Favorite,
                                        contentDescription = null,
                                        tint = if (selected) PureWhite else RoseLive,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }
                        }
                        if (drawerChannelsLoading) {
                            item {
                                Box(
                                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    CircularProgressIndicator(color = ElectricPurple, modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                                }
                            }
                        }
                    }
                }
            }
        }
        if (showEpgDialog) {
            EpgGuideDialog(
                accountId = accountId,
                channel = currentChannel,
                streamFormat = activeFormat,
                repository = repository,
                onPlayCatchup = onPlayCatchup,
                onDismiss = { showEpgDialog = false },
            )
        }
    }
}

@Composable
private fun DrawerCategoryRow(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(10.dp)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
            .onFocusChanged { focused = it.hasFocus }
            .remoteFocus(focused = focused, shape = shape)
            .clip(shape)
            .background(if (selected) ElectricPurple else CardSurfaceHigh)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            ),
            color = if (selected) PureWhite else TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
