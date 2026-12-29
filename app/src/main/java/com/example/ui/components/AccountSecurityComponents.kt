package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.view.KeyEvent as AndroidKeyEvent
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChildCare
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.ManageAccounts
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.core.preferences.DEFAULT_PROFILE_ID
import com.example.core.preferences.UserProfile
import com.example.core.util.AppUpdateInfo
import com.example.data.model.AccountProfile
import com.example.data.model.ProviderType
import com.example.ui.theme.AmberGold
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.CardSurface
import com.example.ui.theme.CardSurfaceHigh
import com.example.ui.theme.EmeraldLive
import com.example.ui.theme.ErrorCoral
import com.example.ui.theme.InputSurface
import com.example.ui.theme.PureBlack
import com.example.ui.theme.PureWhite
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.remoteFocus
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.delay

val PROFILE_AVATAR_COLORS = listOf(
    Color(0xFFE50914),
    Color(0xFF2563EB),
    Color(0xFF10B981),
    Color(0xFFD97706),
    Color(0xFF9333EA),
    Color(0xFF0891B2),
)

fun daysUntilExpiry(expDateEpochSeconds: Long?): Int? {
    val exp = expDateEpochSeconds ?: return null
    if (exp <= 0L) return null
    val nowSec = System.currentTimeMillis() / 1000L
    val diffSec = exp - nowSec
    return (diffSec / 86_400L).toInt()
}

@Composable
fun rememberLiveClockText(pattern: String = "HH:mm · EEE, d MMM"): String {
    var tick by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(20_000L)
            tick = System.currentTimeMillis()
        }
    }
    return remember(tick, pattern) {
        SimpleDateFormat(pattern, Locale.getDefault()).format(Date(tick))
    }
}

@Composable
fun OnScreenClockCornerBadge(modifier: Modifier = Modifier) {
    val clock = rememberLiveClockText(pattern = "HH:mm")
    Surface(
        color = PureBlack.copy(alpha = 0.72f),
        shape = RoundedCornerShape(10.dp),
        modifier = modifier.border(1.dp, BorderSubtle, RoundedCornerShape(10.dp)),
    ) {
        Text(
            text = clock,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = TextPrimary,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        )
    }
}

@Composable
fun SubscriptionExpiryBanner(
    account: AccountProfile,
    modifier: Modifier = Modifier,
) {
    val daysLeft = daysUntilExpiry(account.expDateEpochSeconds) ?: return
    if (daysLeft > 7) return
    val expired = daysLeft <= 0 || account.isExpired
    val color = if (expired) ErrorCoral else AmberGold
    val text = if (expired) {
        stringResource(R.string.expiry_banner_expired)
    } else {
        stringResource(R.string.expiry_banner_soon, daysLeft)
    }

    Surface(
        color = color.copy(alpha = 0.14f),
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, color.copy(alpha = 0.6f), RoundedCornerShape(12.dp)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = color, modifier = Modifier.size(20.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                color = TextPrimary,
            )
        }
    }
}

enum class PinDialogMode {
    VERIFY,
    SET_NEW,
}

@Composable
fun ParentalPinDialog(
    mode: PinDialogMode,
    title: String,
    subtitle: String = "",
    errorText: String? = null,
    onSubmit: (String) -> Boolean,
    onDismiss: () -> Unit,
) {
    var digits by remember { mutableStateOf("") }
    var localError by remember { mutableStateOf<String?>(null) }
    val wrongPinMsg = stringResource(R.string.pin_wrong)
    val shortPinMsg = stringResource(R.string.pin_min_length)
    val accent = MaterialTheme.colorScheme.primary

    fun submitCurrent() {
        if (digits.length < 4) {
            localError = shortPinMsg
            return
        }
        val ok = onSubmit(digits)
        if (!ok) {
            localError = if (mode == PinDialogMode.VERIFY) wrongPinMsg else shortPinMsg
            digits = ""
        }
    }

    fun appendDigit(d: String) {
        if (digits.length < 6) {
            digits += d
            localError = null
        }
        if (mode == PinDialogMode.VERIFY && digits.length == 4) {
            val ok = onSubmit(digits)
            if (!ok) {
                localError = wrongPinMsg
                digits = ""
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            color = CardSurface,
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier
                .fillMaxWidth(0.9f)
                .padding(16.dp)
                .border(1.dp, BorderSubtle, RoundedCornerShape(20.dp))
                .onPreviewKeyEvent { ev ->
                    if (ev.nativeKeyEvent.action != AndroidKeyEvent.ACTION_DOWN) return@onPreviewKeyEvent false
                    val code = ev.nativeKeyEvent.keyCode
                    when {
                        code in AndroidKeyEvent.KEYCODE_0..AndroidKeyEvent.KEYCODE_9 -> {
                            appendDigit((code - AndroidKeyEvent.KEYCODE_0).toString())
                            true
                        }
                        code in AndroidKeyEvent.KEYCODE_NUMPAD_0..AndroidKeyEvent.KEYCODE_NUMPAD_9 -> {
                            appendDigit((code - AndroidKeyEvent.KEYCODE_NUMPAD_0).toString())
                            true
                        }
                        code == AndroidKeyEvent.KEYCODE_DEL -> {
                            if (digits.isNotEmpty()) digits = digits.dropLast(1)
                            true
                        }
                        else -> false
                    }
                },
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Rounded.Lock, contentDescription = null, tint = accent)
                        Text(title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = TextPrimary)
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.btn_cancel), tint = TextSecondary)
                    }
                }

                if (subtitle.isNotBlank()) {
                    Text(subtitle, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                }

                // Masked PIN dots
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    val slotCount = maxOf(4, digits.length)
                    for (i in 0 until slotCount) {
                        val filled = i < digits.length
                        Box(
                            modifier = Modifier
                                .size(18.dp)
                                .background(if (filled) accent else InputSurface, CircleShape)
                                .border(1.5.dp, if (filled) accent else BorderSubtle, CircleShape),
                        )
                    }
                }

                val shownError = localError ?: errorText
                if (!shownError.isNullOrBlank()) {
                    Text(shownError, style = MaterialTheme.typography.bodySmall, color = ErrorCoral)
                }

                val rows = listOf(
                    listOf("1", "2", "3"),
                    listOf("4", "5", "6"),
                    listOf("7", "8", "9"),
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    rows.forEach { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            row.forEach { d ->
                                PinDigitKey(label = d, onClick = { appendDigit(d) })
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        var backFocused by remember { mutableStateOf(false) }
                        Surface(
                            color = CardSurfaceHigh,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .size(width = 72.dp, height = 50.dp)
                                .onFocusChanged { backFocused = it.isFocused }
                                .remoteFocus(backFocused, RoundedCornerShape(12.dp), 1.dp, BorderSubtle)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { if (digits.isNotEmpty()) digits = digits.dropLast(1) },
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.AutoMirrored.Rounded.Backspace, contentDescription = null, tint = TextSecondary)
                            }
                        }
                        PinDigitKey(label = "0", onClick = { appendDigit("0") })
                        var okFocused by remember { mutableStateOf(false) }
                        Surface(
                            color = accent,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .size(width = 72.dp, height = 50.dp)
                                .onFocusChanged { okFocused = it.isFocused }
                                .remoteFocus(okFocused, RoundedCornerShape(12.dp))
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(onClick = ::submitCurrent)
                                .testTag("pin_confirm_button"),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = stringResource(R.string.kb_done),
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = PureWhite,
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
private fun PinDigitKey(label: String, onClick: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(12.dp)
    Surface(
        color = CardSurfaceHigh,
        shape = shape,
        modifier = Modifier
            .size(width = 72.dp, height = 50.dp)
            .onFocusChanged { focused = it.isFocused }
            .remoteFocus(focused, shape, 1.dp, BorderSubtle)
            .clip(shape)
            .clickable(onClick = onClick)
            .testTag("pin_key_$label"),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = TextPrimary,
            )
        }
    }
}

@Composable
fun ProfileManagerDialog(
    profiles: List<UserProfile>,
    activeProfileId: String,
    onSelectProfile: (UserProfile) -> Unit,
    onAddProfile: (name: String, colorIndex: Int, isKids: Boolean) -> Unit,
    onDeleteProfile: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var newName by remember { mutableStateOf("") }
    var newIsKids by remember { mutableStateOf(false) }
    var newColorIdx by remember { mutableIntStateOf(profiles.size % PROFILE_AVATAR_COLORS.size) }
    val accent = MaterialTheme.colorScheme.primary

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            color = CardSurface,
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .border(1.dp, BorderSubtle, RoundedCornerShape(20.dp)),
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Person, contentDescription = null, tint = accent)
                        Text(
                            text = stringResource(R.string.profiles_title),
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = TextPrimary,
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.btn_cancel), tint = TextSecondary)
                    }
                }

                LazyColumn(
                    modifier = Modifier.fillMaxWidth().height(210.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(profiles, key = { it.id }) { prof ->
                        val isActive = prof.id == activeProfileId
                        var focused by remember { mutableStateOf(false) }
                        val shape = RoundedCornerShape(14.dp)
                        Surface(
                            color = if (isActive) accent.copy(alpha = 0.16f) else CardSurfaceHigh,
                            shape = shape,
                            modifier = Modifier
                                .fillMaxWidth()
                                .onFocusChanged { focused = it.hasFocus }
                                .remoteFocus(focused, shape, 1.dp, if (isActive) accent else BorderSubtle)
                                .clip(shape)
                                .clickable {
                                    onSelectProfile(prof)
                                    onDismiss()
                                },
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .background(PROFILE_AVATAR_COLORS[prof.colorIndex % PROFILE_AVATAR_COLORS.size], CircleShape),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (prof.isKids) {
                                        Icon(Icons.Rounded.ChildCare, contentDescription = null, tint = PureWhite, modifier = Modifier.size(20.dp))
                                    } else {
                                        Text(
                                            text = prof.name.take(1).uppercase(),
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                            color = PureWhite,
                                        )
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(prof.name, style = MaterialTheme.typography.titleSmall, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    if (prof.isKids) {
                                        Text(stringResource(R.string.kids_mode_label), style = MaterialTheme.typography.labelSmall, color = EmeraldLive)
                                    }
                                }
                                if (isActive) {
                                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
                                }
                                if (prof.id != DEFAULT_PROFILE_ID) {
                                    IconButton(onClick = { onDeleteProfile(prof.id) }) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = stringResource(R.string.btn_delete), tint = ErrorCoral, modifier = Modifier.size(20.dp))
                                    }
                                }
                            }
                        }
                    }
                }

                // Add new profile row
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it.take(24) },
                    placeholder = { Text(stringResource(R.string.profile_name_hint), color = TextMuted) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = accent,
                        unfocusedBorderColor = BorderSubtle,
                        focusedContainerColor = InputSurface,
                        unfocusedContainerColor = InputSurface,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        PROFILE_AVATAR_COLORS.forEachIndexed { idx, col ->
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .background(col)
                                    .border(if (newColorIdx == idx) 2.dp else 0.dp, PureWhite, CircleShape)
                                    .clickable { newColorIdx = idx },
                            )
                        }
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.clickable { newIsKids = !newIsKids },
                    ) {
                        Checkbox(
                            checked = newIsKids,
                            onCheckedChange = { newIsKids = it },
                            colors = CheckboxDefaults.colors(checkedColor = accent),
                        )
                        Text(stringResource(R.string.profile_is_kids), style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                    }
                }

                Button(
                    onClick = {
                        if (newName.trim().isNotEmpty()) {
                            onAddProfile(newName.trim(), newColorIdx, newIsKids)
                            newName = ""
                            newIsKids = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = accent),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, tint = PureWhite)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.profile_add), color = PureWhite, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun QuickAccountSwitcherDialog(
    accounts: List<AccountProfile>,
    activeAccountId: Long,
    onSwitchAccount: (AccountProfile) -> Unit,
    onManageAccounts: () -> Unit,
    onDismiss: () -> Unit,
) {
    val unlimited = stringResource(R.string.expiry_unlimited)
    val accent = MaterialTheme.colorScheme.primary

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            color = CardSurface,
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .border(1.dp, BorderSubtle, RoundedCornerShape(20.dp)),
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.ManageAccounts, contentDescription = null, tint = accent)
                        Text(
                            text = stringResource(R.string.quick_switch_account),
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = TextPrimary,
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.btn_cancel), tint = TextSecondary)
                    }
                }

                LazyColumn(
                    modifier = Modifier.fillMaxWidth().height(230.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(accounts, key = { it.id }) { acc ->
                        val isActive = acc.id == activeAccountId
                        var focused by remember { mutableStateOf(false) }
                        val shape = RoundedCornerShape(14.dp)
                        Surface(
                            color = if (isActive) accent.copy(alpha = 0.16f) else CardSurfaceHigh,
                            shape = shape,
                            modifier = Modifier
                                .fillMaxWidth()
                                .onFocusChanged { focused = it.hasFocus }
                                .remoteFocus(focused, shape, 1.dp, if (isActive) accent else BorderSubtle)
                                .clip(shape)
                                .clickable {
                                    onSwitchAccount(acc)
                                    onDismiss()
                                },
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(acc.profileName, style = MaterialTheme.typography.titleSmall, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    AccountStatusPill(status = acc.status, isExpired = acc.isExpired)
                                }
                                Text(
                                    text = stringResource(R.string.expiry_label, formatExpiryDate(acc.expDateEpochSeconds, unlimited)),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary,
                                )
                                if (acc.providerType == ProviderType.XTREAM && acc.maxConnections > 0) {
                                    Text(
                                        text = stringResource(R.string.max_connections, acc.activeConnections.toString(), acc.maxConnections.toString()),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextMuted,
                                    )
                                }
                            }
                        }
                    }
                }

                OutlinedButton(
                    onClick = {
                        onDismiss()
                        onManageAccounts()
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, tint = accent)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.manage_or_add_account), color = TextPrimary)
                }
            }
        }
    }
}

@Composable
fun AppUpdateResultDialog(
    info: AppUpdateInfo,
    context: Context,
    onDismiss: () -> Unit,
) {
    val accent = MaterialTheme.colorScheme.primary
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            color = CardSurface,
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.border(1.dp, BorderSubtle, RoundedCornerShape(20.dp)),
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(
                        imageVector = if (info.hasUpdate) Icons.Rounded.SystemUpdate else Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = if (info.hasUpdate) accent else EmeraldLive,
                    )
                    Text(
                        text = stringResource(if (info.hasUpdate) R.string.update_available_title else R.string.update_up_to_date_title),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = TextPrimary,
                    )
                }
                Text(
                    text = if (info.hasUpdate) {
                        stringResource(R.string.update_available_msg, info.latestVersion, info.currentVersion)
                    } else {
                        stringResource(R.string.update_up_to_date_msg, info.currentVersion)
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                )
                if (info.hasUpdate && info.releaseNotes.isNotBlank()) {
                    Surface(color = CardSurfaceHigh, shape = RoundedCornerShape(10.dp)) {
                        Text(
                            text = info.releaseNotes,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                            modifier = Modifier.padding(10.dp),
                        )
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) {
                        Text(stringResource(R.string.btn_close), color = TextSecondary)
                    }
                    if (info.hasUpdate) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = {
                                val safe = info.htmlUrl.takeIf { it.startsWith("https://github.com/", ignoreCase = true) }
                                if (safe != null) {
                                    runCatching {
                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(safe)))
                                    }
                                }
                                onDismiss()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = accent),
                        ) {
                            Icon(Icons.Rounded.OpenInBrowser, contentDescription = null, tint = PureWhite)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.update_open_page), color = PureWhite)
                        }
                    }
                }
            }
        }
    }
}
