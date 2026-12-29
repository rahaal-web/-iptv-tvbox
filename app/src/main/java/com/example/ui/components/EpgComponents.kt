package com.example.ui.components

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EventNote
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import com.example.R
import com.example.core.preferences.StreamFormat
import com.example.core.util.ProgramReminderScheduler
import com.example.data.local.LiveChannelEntity
import com.example.data.local.ProgramReminderEntity
import com.example.data.model.EpgProgram
import com.example.data.model.IptvResult
import com.example.data.repository.IptvRepository
import com.example.ui.theme.AmberGold
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.CardSurface
import com.example.ui.theme.CardSurfaceHigh
import com.example.ui.theme.ElectricPurple
import com.example.ui.theme.EmeraldLive
import com.example.ui.theme.InputSurface
import com.example.ui.theme.PureWhite
import com.example.ui.theme.PurpleGlow
import com.example.ui.theme.RoseLive
import com.example.ui.theme.SoftOrchid
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.remoteFocus
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

fun formatEpgTime(epochSec: Long): String {
    if (epochSec <= 0L) return ""
    return SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(epochSec * 1000L))
}

fun formatEpgDayHeader(epochSec: Long): String {
    if (epochSec <= 0L) return ""
    return SimpleDateFormat("EEE dd/MM", Locale.getDefault()).format(Date(epochSec * 1000L))
}

/**
 * Launches zero-permission system speech recognizer (no RECORD_AUDIO needed).
 */
fun launchVoiceSearch(
    launcher: ActivityResultLauncher<Intent>,
    context: Context,
    languageCode: String,
) {
    val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
        putExtra(RecognizerIntent.EXTRA_LANGUAGE, if (languageCode == "ar") "ar-EG" else "en-US")
        putExtra(RecognizerIntent.EXTRA_PROMPT, context.getString(R.string.voice_search_prompt))
    }
    try {
        launcher.launch(intent)
    } catch (_: Exception) {
        Toast.makeText(context, context.getString(R.string.voice_search_unavailable), Toast.LENGTH_SHORT).show()
    }
}

@Composable
fun EpgGuideDialog(
    accountId: Long,
    channel: LiveChannelEntity,
    streamFormat: StreamFormat,
    repository: IptvRepository,
    onPlayCatchup: ((channelName: String, programTitle: String, url: String) -> Unit)?,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var isLoading by remember(channel.streamId) { mutableStateOf(true) }
    var programs by remember(channel.streamId) { mutableStateOf<List<EpgProgram>>(emptyList()) }
    var loadFailed by remember(channel.streamId) { mutableStateOf(false) }
    val reminderMap = remember(channel.streamId) { mutableStateMapOf<Long, ProgramReminderEntity>() }
    var pendingReminderProgram by remember { mutableStateOf<EpgProgram?>(null) }

    val notifPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        val prog = pendingReminderProgram
        pendingReminderProgram = null
        if (granted && prog != null) {
            scope.launch {
                val saved = repository.addProgramReminder(accountId, channel, prog)
                reminderMap[prog.startEpochSec] = saved
                ProgramReminderScheduler.scheduleReminder(
                    context = context,
                    reminderId = saved.id,
                    streamId = channel.streamId,
                    channelName = channel.name,
                    programTitle = prog.title,
                    startEpochSec = prog.startEpochSec,
                )
                Toast.makeText(
                    context,
                    context.getString(R.string.reminder_set_toast, prog.title),
                    Toast.LENGTH_SHORT,
                ).show()
            }
        } else if (!granted) {
            Toast.makeText(
                context,
                context.getString(R.string.reminder_permission_denied),
                Toast.LENGTH_SHORT,
            ).show()
        }
    }

    LaunchedEffect(accountId, channel.streamId) {
        isLoading = true
        loadFailed = false
        val existingReminders = repository.getRemindersForChannel(accountId, channel.streamId)
        reminderMap.clear()
        existingReminders.forEach { reminderMap[it.startEpochSec] = it }
        when (val res = repository.fetchFullDayEpg(accountId, channel.streamId)) {
            is IptvResult.Success -> programs = res.data
            is IptvResult.Failure -> {
                programs = emptyList()
                loadFailed = true
            }
        }
        isLoading = false
    }

    val listState = rememberLazyListState()
    LaunchedEffect(programs) {
        val nowIdx = programs.indexOfFirst { it.isNow() }
        if (nowIdx > 1) {
            listState.scrollToItem(nowIdx - 1)
        }
    }

    val toggleReminder: (EpgProgram) -> Unit = { prog ->
        val existing = reminderMap[prog.startEpochSec]
        if (existing != null) {
            scope.launch {
                ProgramReminderScheduler.cancelReminder(context, existing.id)
                repository.removeProgramReminder(existing.id)
                reminderMap.remove(prog.startEpochSec)
                Toast.makeText(
                    context,
                    context.getString(R.string.reminder_removed_toast),
                    Toast.LENGTH_SHORT,
                ).show()
            }
        } else {
            val needsPerm = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS,
                ) != PackageManager.PERMISSION_GRANTED
            if (needsPerm) {
                pendingReminderProgram = prog
                notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                scope.launch {
                    val saved = repository.addProgramReminder(accountId, channel, prog)
                    reminderMap[prog.startEpochSec] = saved
                    ProgramReminderScheduler.scheduleReminder(
                        context = context,
                        reminderId = saved.id,
                        streamId = channel.streamId,
                        channelName = channel.name,
                        programTitle = prog.title,
                        startEpochSec = prog.startEpochSec,
                    )
                    Toast.makeText(
                        context,
                        context.getString(R.string.reminder_set_toast, prog.title),
                        Toast.LENGTH_SHORT,
                    ).show()
                }
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            color = CardSurface,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .widthIn(max = 640.dp)
                .fillMaxHeight(0.84f)
                .border(1.dp, BorderSubtle, RoundedCornerShape(16.dp)),
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(Icons.Rounded.EventNote, contentDescription = null, tint = PurpleGlow)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.epg_guide_title),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = TextPrimary,
                        )
                        Text(
                            text = channel.name,
                            style = MaterialTheme.typography.bodySmall,
                            color = SoftOrchid,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (channel.tvArchive) {
                        Surface(
                            color = EmeraldLive.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(8.dp),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    Icons.Rounded.History,
                                    contentDescription = null,
                                    tint = EmeraldLive,
                                    modifier = Modifier.size(14.dp),
                                )
                                Text(
                                    text = stringResource(R.string.epg_catchup_badge),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = EmeraldLive,
                                )
                            }
                        }
                    }
                    var closeFocused by remember { mutableStateOf(false) }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .onFocusChanged { closeFocused = it.isFocused }
                            .remoteFocus(closeFocused, CircleShape)
                            .testTag("epg_close_button"),
                    ) {
                        Icon(
                            Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.btn_cancel),
                            tint = TextPrimary,
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider(color = BorderSubtle)
                Spacer(modifier = Modifier.height(10.dp))

                when {
                    isLoading -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator(color = ElectricPurple)
                        }
                    }

                    programs.isEmpty() -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            contentAlignment = Alignment.Center,
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    Icons.Rounded.EventNote,
                                    contentDescription = null,
                                    tint = TextMuted,
                                    modifier = Modifier.size(40.dp),
                                )
                                Text(
                                    text = stringResource(
                                        if (loadFailed) R.string.epg_load_failed else R.string.epg_empty
                                    ),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary,
                                )
                            }
                        }
                    }

                    else -> {
                        val nowSec = System.currentTimeMillis() / 1000L
                        LazyColumn(
                            state = listState,
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            items(
                                items = programs,
                                key = { "${it.startEpochSec}_${it.title}" },
                            ) { prog ->
                                val isNow = prog.isNow(nowSec)
                                val isUpcoming = prog.isUpcoming(nowSec)
                                val canCatchup = onPlayCatchup != null &&
                                    prog.canCatchup(channel.tvArchive, channel.tvArchiveDuration, nowSec)
                                val hasReminder = reminderMap.containsKey(prog.startEpochSec)

                                EpgProgramRow(
                                    program = prog,
                                    isNow = isNow,
                                    isUpcoming = isUpcoming,
                                    canCatchup = canCatchup,
                                    hasReminder = hasReminder,
                                    onToggleReminder = { toggleReminder(prog) },
                                    onPlayCatchup = {
                                        scope.launch {
                                            val url = repository.buildCatchupUrl(
                                                accountId = accountId,
                                                channel = channel,
                                                program = prog,
                                                format = streamFormat,
                                            )
                                            if (!url.isNullOrBlank()) {
                                                onDismiss()
                                                onPlayCatchup?.invoke(channel.name, prog.title, url)
                                            }
                                        }
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EpgProgramRow(
    program: EpgProgram,
    isNow: Boolean,
    isUpcoming: Boolean,
    canCatchup: Boolean,
    hasReminder: Boolean,
    onToggleReminder: () -> Unit,
    onPlayCatchup: () -> Unit,
) {
    val shape = RoundedCornerShape(12.dp)
    var focused by remember { mutableStateOf(false) }
    val bgColor = when {
        isNow -> ElectricPurple.copy(alpha = 0.16f)
        focused -> CardSurfaceHigh
        else -> InputSurface
    }
    Surface(
        color = bgColor,
        shape = shape,
        modifier = Modifier
            .fillMaxWidth()
            .onFocusChanged { focused = it.isFocused }
            .remoteFocus(
                focused = focused,
                shape = shape,
                unfocusedBorderWidth = if (isNow) 1.5.dp else 1.dp,
                unfocusedBorderColor = if (isNow) PurpleGlow else BorderSubtle,
            )
            .clip(shape),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "${formatEpgTime(program.startEpochSec)} – ${formatEpgTime(program.endEpochSec)}",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = if (isNow) SoftOrchid else TextSecondary,
                )
                Text(
                    text = formatEpgDayHeader(program.startEpochSec),
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted,
                )
                Spacer(modifier = Modifier.weight(1f))
                if (isNow) {
                    Surface(color = RoseLive, shape = RoundedCornerShape(6.dp)) {
                        Text(
                            text = stringResource(R.string.epg_now),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp,
                            ),
                            color = PureWhite,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                } else if (canCatchup) {
                    Surface(
                        color = EmeraldLive,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onPlayCatchup)
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                            .testTag("epg_catchup_button"),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Icon(
                                Icons.Rounded.PlayArrow,
                                contentDescription = stringResource(R.string.epg_play_catchup),
                                tint = PureWhite,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = stringResource(R.string.epg_play_catchup),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = PureWhite,
                            )
                        }
                    }
                } else if (isUpcoming) {
                    IconButton(
                        onClick = onToggleReminder,
                        modifier = Modifier.testTag("epg_reminder_button"),
                    ) {
                        Icon(
                            imageVector = if (hasReminder) Icons.Rounded.NotificationsActive else Icons.Rounded.NotificationsNone,
                            contentDescription = stringResource(
                                if (hasReminder) R.string.reminder_remove else R.string.reminder_add
                            ),
                            tint = if (hasReminder) AmberGold else TextSecondary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }

            Text(
                text = program.title,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = TextPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )

            if (program.description.isNotBlank()) {
                Text(
                    text = program.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            if (isNow) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(BorderSubtle),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(program.progressFraction())
                            .height(3.dp)
                            .background(PurpleGlow),
                    )
                }
            }
        }
    }
}

@Composable
fun FavoriteGroupDialog(
    channelName: String,
    currentGroup: String,
    groups: List<String>,
    onSelectGroup: (String) -> Unit,
    onCreateGroup: (String) -> Unit,
    onDeleteGroup: ((String) -> Unit)? = null,
    onDismiss: () -> Unit,
) {
    var newGroupText by remember { mutableStateOf("") }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            color = CardSurface,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 420.dp)
                .border(1.dp, BorderSubtle, RoundedCornerShape(16.dp)),
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Rounded.Folder, contentDescription = null, tint = AmberGold)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.fav_group_dialog_title),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = TextPrimary,
                        )
                        if (channelName.isNotBlank()) {
                            Text(
                                text = channelName,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.btn_cancel), tint = TextPrimary)
                    }
                }

                HorizontalDivider(color = BorderSubtle)

                // Add new group input
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = newGroupText,
                        onValueChange = { if (it.length <= 28) newGroupText = it },
                        placeholder = { Text(stringResource(R.string.fav_group_new_hint), color = TextMuted) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = PurpleGlow,
                            unfocusedBorderColor = BorderSubtle,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary,
                            focusedContainerColor = InputSurface,
                            unfocusedContainerColor = InputSurface,
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("fav_group_input"),
                    )
                    Button(
                        onClick = {
                            val name = newGroupText.trim()
                            if (name.isNotEmpty()) {
                                onCreateGroup(name)
                                onSelectGroup(name)
                                newGroupText = ""
                                onDismiss()
                            }
                        },
                        enabled = newGroupText.trim().isNotEmpty(),
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricPurple),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("fav_group_add_button"),
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = stringResource(R.string.fav_group_add), tint = PureWhite)
                    }
                }

                // Clear / ungrouped option
                if (channelName.isNotBlank()) {
                    FavGroupRow(
                        label = stringResource(R.string.fav_group_none),
                        selected = currentGroup.isBlank(),
                        onClick = {
                            onSelectGroup("")
                            onDismiss()
                        },
                    )
                }

                // Existing groups
                groups.forEach { group ->
                    FavGroupRow(
                        label = group,
                        selected = currentGroup == group,
                        onDelete = if (onDeleteGroup != null) ({ onDeleteGroup(group) }) else null,
                        onClick = {
                            onSelectGroup(group)
                            onDismiss()
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun FavGroupRow(
    label: String,
    selected: Boolean,
    onDelete: (() -> Unit)? = null,
    onClick: () -> Unit,
) {
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(10.dp)
    Surface(
        color = when {
            selected -> ElectricPurple.copy(alpha = 0.25f)
            focused -> CardSurfaceHigh
            else -> InputSurface
        },
        shape = shape,
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .onFocusChanged { focused = it.isFocused }
            .remoteFocus(focused, shape, 1.dp, if (selected) PurpleGlow else BorderSubtle)
            .clip(shape)
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                Icons.Rounded.Folder,
                contentDescription = null,
                tint = if (selected) SoftOrchid else AmberGold,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (onDelete != null) {
                IconButton(onClick = onDelete) {
                    Icon(
                        Icons.Rounded.DeleteOutline,
                        contentDescription = stringResource(R.string.fav_group_delete),
                        tint = RoseLive,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}
