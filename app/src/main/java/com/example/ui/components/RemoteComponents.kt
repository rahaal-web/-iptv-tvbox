package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Done
import androidx.compose.material.icons.rounded.EventNote
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SettingsRemote
import androidx.compose.material.icons.rounded.SpaceBar
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.core.preferences.ColorButtonAction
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
import kotlinx.coroutines.delay

@Composable
fun colorButtonActionLabel(action: ColorButtonAction): String = stringResource(
    when (action) {
        ColorButtonAction.NONE -> R.string.color_action_none
        ColorButtonAction.FAVORITES -> R.string.color_action_favorites
        ColorButtonAction.SEARCH -> R.string.color_action_search
        ColorButtonAction.LAST_CHANNEL -> R.string.color_action_last_channel
        ColorButtonAction.LIVE_TV -> R.string.color_action_live_tv
        ColorButtonAction.MOVIES -> R.string.color_action_movies
        ColorButtonAction.SERIES -> R.string.color_action_series
        ColorButtonAction.REFRESH -> R.string.color_action_refresh
        ColorButtonAction.SETTINGS -> R.string.color_action_settings
        ColorButtonAction.REMOTE_GUIDE -> R.string.color_action_remote_guide
    }
)

data class QuickMenuTarget(
    val title: String,
    val subtitle: String,
    val isFavorite: Boolean,
    val canRecallPrevious: Boolean = false,
    val onPlayOrOpen: () -> Unit,
    val onToggleFavorite: () -> Unit,
    val onRecallPrevious: (() -> Unit)? = null,
    val onOpenEpg: (() -> Unit)? = null,
    val onAssignFavGroup: (() -> Unit)? = null,
    val onMoveUp: (() -> Unit)? = null,
    val onMoveDown: (() -> Unit)? = null,
)

@Composable
fun QuickActionMenuDialog(
    target: QuickMenuTarget,
    onDismiss: () -> Unit,
) {
    val firstFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        delay(40)
        runCatching { firstFocus.requestFocus() }
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            color = CardSurface,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 380.dp)
                .border(1.dp, BorderSubtle, RoundedCornerShape(16.dp)),
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = target.title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = TextPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (target.subtitle.isNotBlank()) {
                    Text(
                        text = target.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                HorizontalDivider(color = BorderSubtle)

                QuickMenuRow(
                    icon = Icons.Rounded.PlayArrow,
                    label = stringResource(R.string.quick_menu_play),
                    tint = ElectricPurple,
                    onClick = {
                        onDismiss()
                        target.onPlayOrOpen()
                    },
                    modifier = Modifier
                        .focusRequester(firstFocus)
                        .testTag("quick_menu_play"),
                )

                QuickMenuRow(
                    icon = if (target.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    label = stringResource(
                        if (target.isFavorite) R.string.quick_menu_remove_fav else R.string.quick_menu_add_fav
                    ),
                    tint = if (target.isFavorite) RoseLive else SoftOrchid,
                    onClick = {
                        target.onToggleFavorite()
                        onDismiss()
                    },
                    modifier = Modifier.testTag("quick_menu_favorite"),
                )

                if (target.onOpenEpg != null) {
                    QuickMenuRow(
                        icon = Icons.Rounded.EventNote,
                        label = stringResource(R.string.epg_guide_title),
                        tint = PurpleGlow,
                        onClick = {
                            onDismiss()
                            target.onOpenEpg.invoke()
                        },
                        modifier = Modifier.testTag("quick_menu_epg"),
                    )
                }

                if (target.isFavorite && target.onAssignFavGroup != null) {
                    QuickMenuRow(
                        icon = Icons.Rounded.Folder,
                        label = stringResource(R.string.fav_group_assign),
                        tint = AmberGold,
                        onClick = {
                            onDismiss()
                            target.onAssignFavGroup.invoke()
                        },
                        modifier = Modifier.testTag("quick_menu_fav_group"),
                    )
                }

                if (target.isFavorite && target.onMoveUp != null) {
                    QuickMenuRow(
                        icon = Icons.Rounded.ArrowUpward,
                        label = stringResource(R.string.fav_move_up),
                        tint = EmeraldLive,
                        onClick = {
                            onDismiss()
                            target.onMoveUp.invoke()
                        },
                        modifier = Modifier.testTag("quick_menu_move_up"),
                    )
                }

                if (target.isFavorite && target.onMoveDown != null) {
                    QuickMenuRow(
                        icon = Icons.Rounded.ArrowDownward,
                        label = stringResource(R.string.fav_move_down),
                        tint = EmeraldLive,
                        onClick = {
                            onDismiss()
                            target.onMoveDown.invoke()
                        },
                        modifier = Modifier.testTag("quick_menu_move_down"),
                    )
                }

                if (target.canRecallPrevious && target.onRecallPrevious != null) {
                    QuickMenuRow(
                        icon = Icons.Rounded.History,
                        label = stringResource(R.string.quick_menu_last_channel),
                        tint = AmberGold,
                        onClick = {
                            onDismiss()
                            target.onRecallPrevious.invoke()
                        },
                        modifier = Modifier.testTag("quick_menu_last_channel"),
                    )
                }

                QuickMenuRow(
                    icon = Icons.Rounded.Close,
                    label = stringResource(R.string.btn_cancel),
                    tint = TextSecondary,
                    onClick = onDismiss,
                    modifier = Modifier.testTag("quick_menu_cancel"),
                )
            }
        }
    }
}

@Composable
private fun QuickMenuRow(
    icon: ImageVector,
    label: String,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(12.dp)
    Surface(
        color = if (focused) CardSurfaceHigh else InputSurface,
        shape = shape,
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
            .onFocusChanged { focused = it.isFocused }
            .remoteFocus(focused, shape, 1.dp, BorderSubtle)
            .clip(shape)
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun ExitConfirmDialog(
    onConfirmExit: () -> Unit,
    onDismiss: () -> Unit,
) {
    val cancelFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        delay(40)
        runCatching { cancelFocus.requestFocus() }
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            color = CardSurface,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 360.dp)
                .border(1.dp, BorderSubtle, RoundedCornerShape(16.dp)),
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Text(
                    text = stringResource(R.string.exit_dialog_title),
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = TextPrimary,
                )
                Text(
                    text = stringResource(R.string.exit_dialog_message),
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    var cancelFocused by remember { mutableStateOf(false) }
                    val shape = RoundedCornerShape(12.dp)
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = shape,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .focusRequester(cancelFocus)
                            .onFocusChanged { cancelFocused = it.isFocused }
                            .remoteFocus(cancelFocused, shape)
                            .testTag("exit_cancel_button"),
                    ) {
                        Text(stringResource(R.string.btn_cancel), color = TextPrimary)
                    }

                    var exitFocused by remember { mutableStateOf(false) }
                    Button(
                        onClick = onConfirmExit,
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricPurple),
                        shape = shape,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .onFocusChanged { exitFocused = it.isFocused }
                            .remoteFocus(exitFocused, shape)
                            .testTag("exit_confirm_button"),
                    ) {
                        Text(stringResource(R.string.exit_confirm), color = PureWhite, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun RemoteGuideDialog(
    redAction: ColorButtonAction,
    greenAction: ColorButtonAction,
    yellowAction: ColorButtonAction,
    blueAction: ColorButtonAction,
    onDismiss: () -> Unit,
) {
    val closeFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        delay(40)
        runCatching { closeFocus.requestFocus() }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            color = CardSurface,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .widthIn(max = 560.dp)
                .border(1.dp, BorderSubtle, RoundedCornerShape(16.dp)),
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(Icons.Rounded.SettingsRemote, contentDescription = null, tint = PurpleGlow)
                    Text(
                        text = stringResource(R.string.remote_guide_title),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = TextPrimary,
                        modifier = Modifier.weight(1f),
                    )
                    var closeFocused by remember { mutableStateOf(false) }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .focusRequester(closeFocus)
                            .onFocusChanged { closeFocused = it.isFocused }
                            .remoteFocus(closeFocused, CircleShape)
                            .testTag("remote_guide_close"),
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.player_back), tint = TextPrimary)
                    }
                }
                HorizontalDivider(color = BorderSubtle)

                GuideKeyRow("OK", stringResource(R.string.guide_ok))
                GuideKeyRow("OK (Hold)", stringResource(R.string.guide_hold_ok))
                GuideKeyRow("CH+ / CH−", stringResource(R.string.guide_ch_up_down))
                GuideKeyRow("0 – 9", stringResource(R.string.guide_digits))
                GuideKeyRow("LAST / ↺", stringResource(R.string.guide_last_channel))
                GuideKeyRow("◀ / ▶ (Hold)", stringResource(R.string.guide_seek_hold))
                GuideKeyRow("▲ / ▼ (Hold)", stringResource(R.string.guide_fast_scroll))
                GuideKeyRow("PLAY / PAUSE / FF / RW", stringResource(R.string.guide_media_keys))
                GuideKeyRow("MENU", stringResource(R.string.guide_menu))
                GuideKeyRow("BACK", stringResource(R.string.guide_back))

                HorizontalDivider(color = BorderSubtle)
                Text(
                    text = stringResource(R.string.guide_color_buttons_title),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = SoftOrchid,
                )
                ColorGuideRow(RoseLive, stringResource(R.string.color_btn_red), colorButtonActionLabel(redAction))
                ColorGuideRow(EmeraldLive, stringResource(R.string.color_btn_green), colorButtonActionLabel(greenAction))
                ColorGuideRow(AmberGold, stringResource(R.string.color_btn_yellow), colorButtonActionLabel(yellowAction))
                ColorGuideRow(Color(0xFF3B82F6), stringResource(R.string.color_btn_blue), colorButtonActionLabel(blueAction))
            }
        }
    }
}

@Composable
private fun GuideKeyRow(keyLabel: String, desc: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Surface(
            color = CardSurfaceHigh,
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier
                .widthIn(min = 96.dp)
                .border(1.dp, BorderSubtle, RoundedCornerShape(8.dp)),
        ) {
            Text(
                text = keyLabel,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = PureWhite,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            )
        }
        Text(
            text = desc,
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun ColorGuideRow(dotColor: Color, name: String, actionLabel: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            modifier = Modifier
                .size(14.dp)
                .background(dotColor, CircleShape)
        )
        Text(
            text = name,
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
            color = TextPrimary,
            modifier = Modifier.width(68.dp),
        )
        Text(
            text = actionLabel,
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary,
            modifier = Modifier.weight(1f),
        )
    }
}

private val KB_EN_LOWER = listOf(
    listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0"),
    listOf("q", "w", "e", "r", "t", "y", "u", "i", "o", "p"),
    listOf("a", "s", "d", "f", "g", "h", "j", "k", "l", "-"),
    listOf("z", "x", "c", "v", "b", "n", "m", ".", "_", "/"),
)

private val KB_EN_UPPER = listOf(
    listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0"),
    listOf("Q", "W", "E", "R", "T", "Y", "U", "I", "O", "P"),
    listOf("A", "S", "D", "F", "G", "H", "J", "K", "L", ":"),
    listOf("Z", "X", "C", "V", "B", "N", "M", ".", "?", "="),
)

private val KB_AR = listOf(
    listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0"),
    listOf("ض", "ص", "ث", "ق", "ف", "غ", "ع", "ه", "خ", "ح", "ج"),
    listOf("ش", "س", "ي", "ب", "ل", "ا", "ت", "ن", "م", "ك", "ط"),
    listOf("ئ", "ء", "ؤ", "ر", "لا", "ى", "ة", "و", "ز", "ظ", "د"),
)

private val KB_URL_SNIPPETS = listOf("http://", "https://", ".com", ":8080", ".m3u8", "&", "?", ":")

@Composable
fun OnScreenKeyboardDialog(
    title: String,
    initialValue: String,
    isUrlMode: Boolean = false,
    isPasswordMode: Boolean = false,
    defaultArabic: Boolean = false,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var text by remember(initialValue) { mutableStateOf(initialValue) }
    // 0 = EN lower, 1 = EN upper, 2 = AR
    var kbMode by remember(defaultArabic, isUrlMode) {
        mutableIntStateOf(if (defaultArabic && !isUrlMode && !isPasswordMode) 2 else 0)
    }
    val rows = when (kbMode) {
        1 -> KB_EN_UPPER
        2 -> KB_AR
        else -> KB_EN_LOWER
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Surface(
                color = CardSurface,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth(0.95f)
                    .widthIn(max = 680.dp)
                    .border(1.dp, BorderSubtle, RoundedCornerShape(16.dp)),
            ) {
                Column(
                    modifier = Modifier
                        .padding(14.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    // Header + preview field
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Rounded.Keyboard, contentDescription = null, tint = PurpleGlow)
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = TextPrimary,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        KbIconKey(
                            icon = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.btn_cancel),
                            onClick = onDismiss,
                        )
                    }

                    Surface(
                        color = InputSurface,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, PurpleGlow, RoundedCornerShape(10.dp)),
                    ) {
                        Text(
                            text = if (isPasswordMode) "•".repeat(text.length) else text.ifEmpty { " " },
                            style = MaterialTheme.typography.titleMedium.copy(fontSize = 18.sp),
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        )
                    }

                    if (isUrlMode) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            KB_URL_SNIPPETS.forEach { snippet ->
                                KbKey(
                                    label = snippet,
                                    onClick = { text += snippet },
                                    modifier = Modifier.weight(if (snippet.length > 4) 1.5f else 1f),
                                )
                            }
                        }
                    }

                    // Key rows (always lightweight fixed cells, 48.dp height for touch + remote)
                    rows.forEach { row ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            row.forEach { ch ->
                                KbKey(
                                    label = ch,
                                    onClick = { text += ch },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }

                    // Action row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        KbKey(
                            label = when (kbMode) {
                                0 -> "ABC"
                                1 -> "عربي"
                                else -> "abc"
                            },
                            icon = Icons.Rounded.Language,
                            onClick = { kbMode = (kbMode + 1) % 3 },
                            modifier = Modifier.weight(1.2f),
                        )
                        KbKey(
                            label = stringResource(R.string.kb_space),
                            icon = Icons.Rounded.SpaceBar,
                            onClick = { text += " " },
                            modifier = Modifier.weight(1.7f),
                        )
                        KbKey(
                            label = stringResource(R.string.kb_backspace),
                            icon = Icons.AutoMirrored.Rounded.Backspace,
                            onClick = { if (text.isNotEmpty()) text = text.dropLast(1) },
                            modifier = Modifier.weight(1.2f),
                        )
                        KbKey(
                            label = stringResource(R.string.kb_clear),
                            icon = Icons.Rounded.DeleteSweep,
                            onClick = { text = "" },
                            modifier = Modifier.weight(1.1f),
                        )
                        KbKey(
                            label = stringResource(R.string.kb_done),
                            icon = Icons.Rounded.Done,
                            highlighted = true,
                            onClick = {
                                onConfirm(text)
                                onDismiss()
                            },
                            modifier = Modifier
                                .weight(1.4f)
                                .testTag("osk_done_button"),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun KbKey(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    highlighted: Boolean = false,
) {
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(8.dp)
    Surface(
        color = when {
            highlighted -> ElectricPurple
            focused -> CardSurfaceHigh
            else -> InputSurface
        },
        shape = shape,
        modifier = modifier
            .height(48.dp)
            .onFocusChanged { focused = it.isFocused }
            .remoteFocus(focused, shape, 1.dp, BorderSubtle)
            .clip(shape)
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            if (icon != null) {
                Icon(icon, contentDescription = label, tint = PureWhite, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(3.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = if (highlighted || icon != null) FontWeight.Bold else FontWeight.Medium,
                    fontSize = if (label.length <= 2) 15.sp else 11.sp,
                ),
                color = PureWhite,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun KbIconKey(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
) {
    var focused by remember { mutableStateOf(false) }
    IconButton(
        onClick = onClick,
        modifier = Modifier
            .onFocusChanged { focused = it.isFocused }
            .remoteFocus(focused, CircleShape),
    ) {
        Icon(icon, contentDescription = contentDescription, tint = TextPrimary)
    }
}
