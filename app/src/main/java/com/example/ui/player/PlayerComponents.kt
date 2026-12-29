package com.example.ui.player

import android.app.Activity
import android.app.PictureInPictureParams
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.util.Rational
import android.util.TypedValue
import androidx.annotation.OptIn
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.BrightnessHigh
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ClosedCaption
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.media3.common.C
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import com.example.R
import com.example.core.preferences.SubtitleSize
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.CardSurface
import com.example.ui.theme.CardSurfaceHigh
import com.example.ui.theme.ElectricPurple
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.PureBlack
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SoftOrchid
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.remoteFocus
import java.util.Locale

data class PlayerTrackOption(
    val id: String,
    val label: String,
    val badge: String? = null,
    val group: Tracks.Group? = null,
    val trackIndex: Int = -1,
    val isSelected: Boolean = false,
)

enum class PlayerPanelTab {
    QUALITY, AUDIO, SUBTITLES, SPEED, SLEEP
}

enum class GestureHudType {
    BRIGHTNESS, VOLUME, SEEK_FORWARD, SEEK_BACKWARD
}

data class GestureHudState(
    val type: GestureHudType,
    val fraction: Float = 0f,
    val label: String = "",
)

val PLAYBACK_SPEEDS = listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f)
val SLEEP_TIMER_OPTIONS_MIN = listOf(0, 15, 30, 60, 90)

/**
 * Progressive seek step acceleration when holding Left/Right or FF/RW on a TV remote.
 */
fun acceleratedSeekStepMs(repeatCount: Int): Long = when {
    repeatCount >= 12 -> 120_000L
    repeatCount >= 7 -> 60_000L
    repeatCount >= 3 -> 30_000L
    else -> 10_000L
}

@OptIn(UnstableApi::class)
fun extractVideoQualityOptions(tracks: Tracks): List<PlayerTrackOption> {
    val result = mutableListOf<PlayerTrackOption>()
    val seenLabels = HashSet<String>()
    for (group in tracks.groups) {
        if (group.type != C.TRACK_TYPE_VIDEO) continue
        for (i in 0 until group.length) {
            if (!group.isTrackSupported(i)) continue
            val fmt = group.getTrackFormat(i)
            val height = fmt.height
            if (height <= 0) continue
            val badge = when {
                height >= 2160 -> "4K"
                height >= 1440 -> "2K"
                height >= 720 -> "HD"
                else -> "SD"
            }
            val label = if (height >= 2160) "2160p 4K" else "${height}p $badge"
            if (seenLabels.add(label)) {
                result.add(
                    PlayerTrackOption(
                        id = "${group.hashCode()}_$i",
                        label = label,
                        badge = badge,
                        group = group,
                        trackIndex = i,
                        isSelected = group.isTrackSelected(i),
                    )
                )
            }
        }
    }
    return result.sortedByDescending { option ->
        option.label.substringBefore("p").toIntOrNull() ?: 0
    }
}

@OptIn(UnstableApi::class)
fun extractSimpleTracks(tracks: Tracks, trackType: Int, fallbackPrefix: String): List<PlayerTrackOption> {
    val result = mutableListOf<PlayerTrackOption>()
    var idx = 1
    for (group in tracks.groups) {
        if (group.type != trackType) continue
        for (i in 0 until group.length) {
            if (!group.isTrackSupported(i)) continue
            val fmt = group.getTrackFormat(i)
            val lang = fmt.language?.let { code ->
                runCatching { Locale.forLanguageTag(code).displayLanguage }.getOrNull()
                    ?.takeIf { it.isNotBlank() && !it.equals("und", ignoreCase = true) }
            }
            val label = listOfNotNull(
                fmt.label?.takeIf { it.isNotBlank() },
                lang,
            ).distinct().joinToString(" · ").ifBlank { "$fallbackPrefix $idx" }
            val badge = if (trackType == C.TRACK_TYPE_AUDIO && fmt.channelCount > 0) {
                if (fmt.channelCount >= 6) "5.1" else "${fmt.channelCount}ch"
            } else null
            result.add(
                PlayerTrackOption(
                    id = "${trackType}_${group.hashCode()}_$i",
                    label = label,
                    badge = badge,
                    group = group,
                    trackIndex = i,
                    isSelected = group.isTrackSelected(i),
                )
            )
            idx++
        }
    }
    return result
}

@OptIn(UnstableApi::class)
fun detectVideoQualityBadge(exoPlayer: ExoPlayer): String {
    val size = exoPlayer.videoSize
    return when {
        size.height >= 2160 -> "4K"
        size.height >= 1440 -> "1440p"
        size.height >= 1080 -> "1080p HD"
        size.height >= 720 -> "720p HD"
        size.height >= 480 -> "480p"
        size.height > 0 -> "${size.height}p"
        else -> ""
    }
}

@OptIn(UnstableApi::class)
fun applyVideoQuality(exoPlayer: ExoPlayer, option: PlayerTrackOption?) {
    val builder = exoPlayer.trackSelectionParameters.buildUpon()
    if (option == null || option.group == null) {
        builder.clearOverridesOfType(C.TRACK_TYPE_VIDEO)
    } else {
        builder.setOverrideForType(
            TrackSelectionOverride(option.group.mediaTrackGroup, listOf(option.trackIndex))
        )
    }
    exoPlayer.trackSelectionParameters = builder.build()
}

@OptIn(UnstableApi::class)
fun applyAudioTrack(exoPlayer: ExoPlayer, option: PlayerTrackOption) {
    val group = option.group ?: return
    val builder = exoPlayer.trackSelectionParameters.buildUpon()
        .setOverrideForType(TrackSelectionOverride(group.mediaTrackGroup, listOf(option.trackIndex)))
    exoPlayer.trackSelectionParameters = builder.build()
}

@OptIn(UnstableApi::class)
fun applySubtitleTrack(exoPlayer: ExoPlayer, option: PlayerTrackOption?) {
    val builder = exoPlayer.trackSelectionParameters.buildUpon()
    if (option == null || option.group == null) {
        builder.setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
        builder.clearOverridesOfType(C.TRACK_TYPE_TEXT)
    } else {
        builder.setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
        builder.setOverrideForType(
            TrackSelectionOverride(option.group.mediaTrackGroup, listOf(option.trackIndex))
        )
    }
    exoPlayer.trackSelectionParameters = builder.build()
}

fun enterPipIfSupported(activity: Activity?): Boolean {
    if (activity == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return false
    return try {
        val params = PictureInPictureParams.Builder()
            .setAspectRatio(Rational(16, 9))
            .build()
        activity.enterPictureInPictureMode(params)
    } catch (_: Exception) {
        false
    }
}

@OptIn(UnstableApi::class)
fun applyAudioOnlyMode(exoPlayer: ExoPlayer, audioOnly: Boolean) {
    exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters.buildUpon()
        .setTrackTypeDisabled(C.TRACK_TYPE_VIDEO, audioOnly)
        .build()
}

@OptIn(UnstableApi::class)
fun applySubtitleSize(playerView: PlayerView, size: SubtitleSize) {
    playerView.subtitleView?.setFixedTextSize(TypedValue.COMPLEX_UNIT_SP, size.textSizeSp)
}

fun openInExternalPlayer(context: Context, url: String, title: String): Boolean {
    return try {
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(Uri.parse(url), "video/*")
            putExtra("title", title)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val chooser = Intent.createChooser(intent, context.getString(R.string.player_open_external)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
        true
    } catch (_: Exception) {
        false
    }
}

@Composable
fun AudioOnlyOverlay(
    title: String,
    badge: String,
    isPlaying: Boolean,
    onExitAudioOnly: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = CardSurface,
        shape = RoundedCornerShape(18.dp),
        modifier = modifier
            .border(1.dp, BorderSubtle, RoundedCornerShape(18.dp))
            .padding(2.dp),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 32.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.Headphones,
                contentDescription = null,
                tint = SoftOrchid,
                modifier = Modifier.size(48.dp),
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = PureWhite,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                PlayerBadgePill(text = stringResource(R.string.player_audio_only), accent = true)
                if (badge.isNotBlank()) PlayerBadgePill(text = badge)
                PlayerBadgePill(
                    text = stringResource(if (isPlaying) R.string.player_playing_state else R.string.player_paused_state)
                )
            }
            PlayerControlChip(
                icon = Icons.Rounded.HighQuality,
                label = stringResource(R.string.player_show_video),
                highlighted = true,
                onClick = onExitAudioOnly,
                modifier = Modifier.testTag("player_exit_audio_only"),
            )
        }
    }
}

@Composable
fun PlayerGlassIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = PureWhite,
    containerColor: Color = CardSurface.copy(alpha = 0.85f),
    sizeDp: Int = 48,
) {
    var focused by remember { mutableStateOf(false) }
    Surface(
        color = containerColor,
        shape = CircleShape,
        modifier = modifier
            .size(sizeDp.coerceAtLeast(48).dp)
            .onFocusChanged { focused = it.hasFocus }
            .remoteFocus(
                focused = focused,
                shape = CircleShape,
                unfocusedBorderWidth = 1.dp,
                unfocusedBorderColor = BorderSubtle,
            ),
    ) {
        IconButton(onClick = onClick) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = tint,
                modifier = Modifier.size((sizeDp * 0.46f).dp),
            )
        }
    }
}

@Composable
fun PlayerControlChip(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    highlighted: Boolean = false,
) {
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(10.dp)
    Surface(
        color = if (highlighted) ElectricPurple else CardSurface.copy(alpha = 0.90f),
        shape = shape,
        modifier = modifier
            .height(48.dp)
            .onFocusChanged { focused = it.hasFocus }
            .remoteFocus(
                focused = focused,
                shape = shape,
                unfocusedBorderWidth = 1.dp,
                unfocusedBorderColor = if (highlighted) NeonMagenta else BorderSubtle,
            )
            .clip(shape)
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (highlighted) PureWhite else SoftOrchid,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = PureWhite,
                maxLines = 1,
            )
        }
    }
}

@Composable
fun PlayerBadgePill(
    text: String,
    accent: Boolean = false,
) {
    Surface(
        color = if (accent) ElectricPurple else CardSurfaceHigh,
        shape = RoundedCornerShape(6.dp),
        modifier = Modifier.border(
            1.dp,
            if (accent) NeonMagenta else BorderSubtle,
            RoundedCornerShape(6.dp),
        ),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = PureWhite,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
        )
    }
}

@Composable
fun GestureHudOverlay(
    hud: GestureHudState?,
    modifier: Modifier = Modifier,
) {
    val state = hud ?: return
    Surface(
        color = CardSurface,
        shape = RoundedCornerShape(14.dp),
        modifier = modifier.border(1.dp, BorderSubtle, RoundedCornerShape(14.dp)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            val icon = when (state.type) {
                GestureHudType.BRIGHTNESS -> Icons.Rounded.BrightnessHigh
                GestureHudType.VOLUME -> if (state.fraction <= 0.01f) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp
                GestureHudType.SEEK_FORWARD -> Icons.Rounded.FastForward
                GestureHudType.SEEK_BACKWARD -> Icons.Rounded.FastRewind
            }
            Icon(icon, contentDescription = null, tint = ElectricPurple, modifier = Modifier.size(26.dp))
            if (state.type == GestureHudType.BRIGHTNESS || state.type == GestureHudType.VOLUME) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = state.label,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = PureWhite,
                    )
                    Box(
                        modifier = Modifier
                            .width(120.dp)
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(CardSurfaceHigh),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(state.fraction.coerceIn(0f, 1f))
                                .height(6.dp)
                                .background(ElectricPurple),
                        )
                    }
                }
            } else {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Text(
                        text = state.label,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum",
                        ),
                        color = PureWhite,
                    )
                }
            }
        }
    }
}

@Composable
fun PlayerSettingsFloatingPanel(
    visible: Boolean,
    activeTab: PlayerPanelTab,
    availableTabs: List<PlayerPanelTab>,
    videoQualities: List<PlayerTrackOption>,
    selectedQualityId: String?,
    audioTracks: List<PlayerTrackOption>,
    selectedAudioId: String?,
    subtitleTracks: List<PlayerTrackOption>,
    selectedSubtitleId: String?,
    playbackSpeed: Float,
    sleepTimerMinutes: Int,
    onSelectTab: (PlayerPanelTab) -> Unit,
    onSelectQuality: (PlayerTrackOption?) -> Unit,
    onSelectAudio: (PlayerTrackOption) -> Unit,
    onSelectSubtitle: (PlayerTrackOption?) -> Unit,
    onSelectSpeed: (Float) -> Unit,
    onSelectSleepTimer: (Int) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    subtitleSize: SubtitleSize = SubtitleSize.NORMAL,
    onSelectSubtitleSize: (SubtitleSize) -> Unit = {},
) {
    if (!visible) return
    Surface(
        color = CardSurface,
        shape = RoundedCornerShape(16.dp),
        modifier = modifier
            .width(300.dp)
            .fillMaxHeight(0.88f)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(end = 14.dp)
            .border(1.dp, BorderSubtle, RoundedCornerShape(16.dp)),
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = stringResource(
                        when (activeTab) {
                            PlayerPanelTab.QUALITY -> R.string.player_quality
                            PlayerPanelTab.AUDIO -> R.string.player_audio
                            PlayerPanelTab.SUBTITLES -> R.string.player_subtitles
                            PlayerPanelTab.SPEED -> R.string.player_speed
                            PlayerPanelTab.SLEEP -> R.string.player_sleep_timer
                        }
                    ),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = TextPrimary,
                )
                var closeFocused by remember { mutableStateOf(false) }
                IconButton(
                    onClick = onClose,
                    modifier = Modifier
                        .onFocusChanged { closeFocused = it.hasFocus }
                        .remoteFocus(focused = closeFocused, shape = CircleShape)
                        .testTag("player_panel_close"),
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.player_back), tint = TextSecondary)
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                availableTabs.forEach { tab ->
                    val selected = tab == activeTab
                    var focused by remember { mutableStateOf(false) }
                    val tabIcon = when (tab) {
                        PlayerPanelTab.QUALITY -> Icons.Rounded.HighQuality
                        PlayerPanelTab.AUDIO -> Icons.Rounded.GraphicEq
                        PlayerPanelTab.SUBTITLES -> Icons.Rounded.ClosedCaption
                        PlayerPanelTab.SPEED -> Icons.Rounded.Speed
                        PlayerPanelTab.SLEEP -> Icons.Rounded.Timer
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .onFocusChanged { focused = it.hasFocus }
                            .remoteFocus(focused = focused, shape = RoundedCornerShape(10.dp))
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (selected) ElectricPurple else CardSurfaceHigh)
                            .clickable { onSelectTab(tab) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = tabIcon,
                            contentDescription = tab.name,
                            tint = if (selected) PureWhite else TextSecondary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }

            HorizontalDivider(color = BorderSubtle, modifier = Modifier.padding(bottom = 8.dp))

            LazyColumn(
                contentPadding = PaddingValues(vertical = 2.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                when (activeTab) {
                    PlayerPanelTab.QUALITY -> {
                        item {
                            PanelOptionRow(
                                label = stringResource(R.string.player_quality_auto),
                                badge = "AUTO",
                                selected = selectedQualityId == null,
                                onClick = { onSelectQuality(null) },
                            )
                        }
                        items(videoQualities, key = { it.id }) { q ->
                            PanelOptionRow(
                                label = q.label,
                                badge = q.badge,
                                selected = selectedQualityId == q.id,
                                onClick = { onSelectQuality(q) },
                            )
                        }
                    }
                    PlayerPanelTab.AUDIO -> {
                        if (audioTracks.isEmpty()) {
                            item { EmptyTracksText() }
                        } else {
                            items(audioTracks, key = { it.id }) { tr ->
                                PanelOptionRow(
                                    label = tr.label,
                                    badge = tr.badge,
                                    selected = if (selectedAudioId != null) tr.id == selectedAudioId else tr.isSelected,
                                    onClick = { onSelectAudio(tr) },
                                )
                            }
                        }
                    }
                    PlayerPanelTab.SUBTITLES -> {
                        item {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = stringResource(R.string.player_subtitle_size),
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = TextSecondary,
                                    modifier = Modifier.padding(horizontal = 4.dp),
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    SubtitleSize.entries.forEach { sz ->
                                        val isSel = sz == subtitleSize
                                        var szFocused by remember { mutableStateOf(false) }
                                        val szShape = RoundedCornerShape(8.dp)
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                                .onFocusChanged { szFocused = it.hasFocus }
                                                .remoteFocus(szFocused, szShape)
                                                .clip(szShape)
                                                .background(if (isSel) ElectricPurple else CardSurfaceHigh)
                                                .clickable { onSelectSubtitleSize(sz) },
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Text(
                                                text = when (sz) {
                                                    SubtitleSize.SMALL -> "S"
                                                    SubtitleSize.NORMAL -> "M"
                                                    SubtitleSize.LARGE -> "L"
                                                    SubtitleSize.XLARGE -> "XL"
                                                },
                                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                                color = if (isSel) PureWhite else TextSecondary,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        item {
                            PanelOptionRow(
                                label = stringResource(R.string.player_off),
                                selected = selectedSubtitleId == null,
                                onClick = { onSelectSubtitle(null) },
                            )
                        }
                        if (subtitleTracks.isEmpty()) {
                            item { EmptyTracksText() }
                        } else {
                            items(subtitleTracks, key = { it.id }) { tr ->
                                PanelOptionRow(
                                    label = tr.label,
                                    badge = tr.badge,
                                    selected = tr.id == selectedSubtitleId,
                                    onClick = { onSelectSubtitle(tr) },
                                )
                            }
                        }
                    }
                    PlayerPanelTab.SPEED -> {
                        items(PLAYBACK_SPEEDS, key = { it }) { spd ->
                            val label = if (spd == 1.0f) "1.0x" else "${spd}x"
                            PanelOptionRow(
                                label = label,
                                selected = playbackSpeed == spd,
                                onClick = { onSelectSpeed(spd) },
                            )
                        }
                    }
                    PlayerPanelTab.SLEEP -> {
                        items(SLEEP_TIMER_OPTIONS_MIN, key = { it }) { mins ->
                            PanelOptionRow(
                                label = if (mins == 0) stringResource(R.string.player_off)
                                else stringResource(R.string.player_sleep_minutes, mins),
                                selected = sleepTimerMinutes == mins,
                                onClick = { onSelectSleepTimer(mins) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PanelOptionRow(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    badge: String? = null,
) {
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(10.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .onFocusChanged { focused = it.hasFocus }
            .remoteFocus(
                focused = focused,
                shape = shape,
                unfocusedBorderWidth = if (selected) 1.dp else 0.dp,
                unfocusedBorderColor = NeonMagenta,
            )
            .clip(shape)
            .background(if (selected) ElectricPurple else CardSurfaceHigh)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            ),
            color = if (selected) PureWhite else TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (!badge.isNullOrBlank()) {
            Surface(
                color = if (selected) PureBlack.copy(alpha = 0.3f) else CardSurface,
                shape = RoundedCornerShape(6.dp),
            ) {
                Text(
                    text = badge,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = PureWhite,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                )
            }
        }
        if (selected) {
            Icon(Icons.Rounded.Check, contentDescription = null, tint = PureWhite, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun EmptyTracksText() {
    Text(
        text = stringResource(R.string.player_no_tracks),
        style = MaterialTheme.typography.bodySmall,
        color = TextMuted,
        modifier = Modifier.padding(horizontal = 8.dp, vertical = 12.dp),
    )
}

/**
 * Always-LTR flat media seekbar (no gradients or glow) so Arabic RTL never reverses scrubbing direction.
 */
@Composable
fun VideoSeekBar(
    progressFraction: Float,
    bufferedFraction: Float,
    enabled: Boolean,
    onSeekPreview: (Float) -> Unit,
    onSeekCommit: (Float) -> Unit,
    onStepSeek: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    var focused by remember { mutableStateOf(false) }
    var isDragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(progressFraction.coerceIn(0f, 1f)) }
    var widthPx by remember { mutableIntStateOf(0) }

    val latestEnabled by rememberUpdatedState(enabled)
    val latestOnPreview by rememberUpdatedState(onSeekPreview)
    val latestOnCommit by rememberUpdatedState(onSeekCommit)

    val displayedProgress = (if (isDragging) dragFraction else progressFraction).coerceIn(0f, 1f)
    val displayedBuffered = bufferedFraction.coerceIn(0f, 1f)

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Box(
            modifier = modifier
                .height(48.dp)
                .onSizeChanged { widthPx = it.width }
                .onFocusChanged { focused = it.isFocused }
                .focusable(enabled = enabled)
                .onPreviewKeyEvent { event ->
                    if (!enabled || event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                    val repeat = event.nativeKeyEvent.repeatCount
                    val step = acceleratedSeekStepMs(repeat)
                    when (event.key) {
                        Key.DirectionLeft -> {
                            onStepSeek(-step)
                            true
                        }
                        Key.DirectionRight -> {
                            onStepSeek(step)
                            true
                        }
                        else -> false
                    }
                }
                .remoteFocus(
                    focused = focused,
                    shape = RoundedCornerShape(10.dp),
                    scaleWhenFocused = 1.0f,
                )
                .pointerInput(Unit) {
                    detectTapGestures { offset ->
                        if (!latestEnabled || widthPx <= 0) return@detectTapGestures
                        val padPx = 10.dp.toPx()
                        val usable = (widthPx - padPx * 2f).coerceAtLeast(1f)
                        val fraction = ((offset.x - padPx) / usable).coerceIn(0f, 1f)
                        dragFraction = fraction
                        latestOnPreview(fraction)
                        latestOnCommit(fraction)
                    }
                }
                .pointerInput(Unit) {
                    detectHorizontalDragGestures(
                        onDragStart = { offset ->
                            if (!latestEnabled || widthPx <= 0) return@detectHorizontalDragGestures
                            isDragging = true
                            val padPx = 10.dp.toPx()
                            val usable = (widthPx - padPx * 2f).coerceAtLeast(1f)
                            val fraction = ((offset.x - padPx) / usable).coerceIn(0f, 1f)
                            dragFraction = fraction
                            latestOnPreview(fraction)
                        },
                        onHorizontalDrag = { change, _ ->
                            if (!latestEnabled || !isDragging || widthPx <= 0) return@detectHorizontalDragGestures
                            change.consume()
                            val padPx = 10.dp.toPx()
                            val usable = (widthPx - padPx * 2f).coerceAtLeast(1f)
                            val fraction = ((change.position.x - padPx) / usable).coerceIn(0f, 1f)
                            dragFraction = fraction
                            latestOnPreview(fraction)
                        },
                        onDragEnd = {
                            if (isDragging) {
                                latestOnCommit(dragFraction)
                                isDragging = false
                            }
                        },
                        onDragCancel = {
                            isDragging = false
                        },
                    )
                },
            contentAlignment = Alignment.Center,
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(28.dp),
            ) {
                val padPx = 10.dp.toPx()
                val trackWidth = (size.width - padPx * 2f).coerceAtLeast(1f)
                val trackHeight = if (isDragging || focused) 7.dp.toPx() else 5.dp.toPx()
                val centerY = size.height / 2f
                val trackTop = centerY - trackHeight / 2f
                val corner = CornerRadius(trackHeight / 2f, trackHeight / 2f)

                drawRoundRect(
                    color = PureWhite.copy(alpha = 0.25f),
                    topLeft = Offset(padPx, trackTop),
                    size = Size(trackWidth, trackHeight),
                    cornerRadius = corner,
                )

                if (displayedBuffered > 0f) {
                    drawRoundRect(
                        color = PureWhite.copy(alpha = 0.45f),
                        topLeft = Offset(padPx, trackTop),
                        size = Size(trackWidth * displayedBuffered, trackHeight),
                        cornerRadius = corner,
                    )
                }

                val activeW = trackWidth * displayedProgress
                if (activeW > 0f) {
                    drawRoundRect(
                        color = ElectricPurple,
                        topLeft = Offset(padPx, trackTop),
                        size = Size(activeW, trackHeight),
                        cornerRadius = corner,
                    )
                }

                val thumbX = padPx + activeW
                val thumbRadius = if (isDragging || focused) 9.dp.toPx() else 7.dp.toPx()
                drawCircle(
                    color = if (enabled) PureWhite else PureWhite.copy(alpha = 0.5f),
                    radius = thumbRadius,
                    center = Offset(thumbX, centerY),
                )
            }
        }
    }
}
