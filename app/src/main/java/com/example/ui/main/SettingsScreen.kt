package com.example.ui.main

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.ClosedCaption
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.ManageAccounts
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SettingsRemote
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VpnKey
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.clearImageCacheOnly
import com.example.computeImageCacheBytes
import com.example.core.preferences.BufferPreset
import com.example.core.preferences.ColorButtonAction
import com.example.core.preferences.ColorButtonKey
import com.example.core.preferences.DecoderMode
import com.example.core.preferences.SKIP_INTRO_OPTIONS_SEC
import com.example.core.preferences.StreamFormat
import com.example.core.preferences.SubtitleSize
import com.example.getImageCacheLimitBytes
import kotlinx.coroutines.launch
import com.example.data.model.AccountProfile
import com.example.ui.components.AccountStatusPill
import com.example.ui.components.RahaalBrandLogo
import com.example.ui.components.colorButtonActionLabel
import com.example.ui.components.formatExpiryDate
import com.example.ui.components.formatRelativeTime
import com.example.ui.theme.AmberGold
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.CardSurface
import com.example.ui.theme.CardSurfaceHigh
import com.example.ui.theme.ElectricPurple
import com.example.ui.theme.EmeraldLive
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.PureWhite
import com.example.ui.theme.PurpleGlow
import com.example.ui.theme.RoseLive
import com.example.ui.theme.SoftOrchid
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.ChildCare
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.FormatSize
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NetworkCheck
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Pin
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.ui.graphics.Color
import com.example.BuildConfig
import com.example.core.preferences.AccentColorPreset
import com.example.core.preferences.AppPreferences
import com.example.core.preferences.AppPrefsState
import com.example.core.preferences.CatalogViewMode
import com.example.core.preferences.FontScalePreset
import com.example.core.preferences.LOCK_KEY_FAVORITES
import com.example.core.preferences.LOCK_KEY_LIVE_TV
import com.example.core.preferences.LOCK_KEY_MOVIES
import com.example.core.preferences.LOCK_KEY_SEARCH
import com.example.core.preferences.LOCK_KEY_SERIES
import com.example.core.preferences.SettingsBackupManager
import com.example.core.preferences.ThemeMode
import com.example.core.util.AppUpdateChecker
import com.example.core.util.AppUpdateInfo
import com.example.data.model.IptvResult
import com.example.data.model.ProviderType
import com.example.ui.components.AppUpdateResultDialog
import com.example.ui.components.ParentalPinDialog
import com.example.ui.components.PinDialogMode
import com.example.ui.components.SubscriptionExpiryBanner
import okhttp3.OkHttpClient
import com.example.ui.theme.remoteFocus

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    account: AccountProfile?,
    languageCode: String,
    streamFormat: StreamFormat,
    showLogos: Boolean,
    lowEndMode: Boolean,
    colorRedAction: ColorButtonAction,
    colorGreenAction: ColorButtonAction,
    colorYellowAction: ColorButtonAction,
    colorBlueAction: ColorButtonAction,
    isRefreshing: Boolean,
    onBack: () -> Unit,
    onLanguageChange: (String) -> Unit,
    onStreamFormatChange: (StreamFormat) -> Unit,
    onShowLogosChange: (Boolean) -> Unit,
    onLowEndModeChange: (Boolean) -> Unit,
    onColorButtonActionChange: (ColorButtonKey, ColorButtonAction) -> Unit,
    onOpenRemoteGuide: () -> Unit,
    onOpenDiagnostics: () -> Unit,
    onAutoLoginChange: (Boolean) -> Unit,
    onRefreshPlaylist: () -> Unit,
    onManageAccounts: () -> Unit,
    onSignOut: () -> Unit,
    bufferPreset: BufferPreset = BufferPreset.FAST,
    decoderMode: DecoderMode = DecoderMode.AUTO,
    subtitleSize: SubtitleSize = SubtitleSize.NORMAL,
    autoNextEpisode: Boolean = true,
    skipIntroSeconds: Int = 85,
    onBufferPresetChange: (BufferPreset) -> Unit = {},
    onDecoderModeChange: (DecoderMode) -> Unit = {},
    onSubtitleSizeChange: (SubtitleSize) -> Unit = {},
    onAutoNextEpisodeChange: (Boolean) -> Unit = {},
    onSkipIntroSecondsChange: (Int) -> Unit = {},
    prefsState: AppPrefsState = AppPrefsState(),
    okHttpClient: OkHttpClient? = null,
    onThemeModeChange: (ThemeMode) -> Unit = {},
    onAccentColorChange: (AccentColorPreset) -> Unit = {},
    onFontScaleChange: (FontScalePreset) -> Unit = {},
    onCatalogViewModeChange: (CatalogViewMode) -> Unit = {},
    onSimpleHomeModeChange: (Boolean) -> Unit = {},
    onShowClockOverlayChange: (Boolean) -> Unit = {},
    onOpenLastChannelChange: (Boolean) -> Unit = {},
    onKidsModeChange: (Boolean) -> Unit = {},
    onLockSettingsChange: (Boolean) -> Unit = {},
    onToggleLockedSection: (String) -> Unit = {},
    onSetParentalPin: (String) -> Boolean = { false },
    onClearParentalPin: () -> Unit = {},
    onVerifyParentalPin: (String) -> Boolean = { false },
    onOpenProfiles: () -> Unit = {},
    onRestoreBackup: suspend (AppPreferences.RestoredSafePrefs) -> Unit = {},
) {
    val unlimited = stringResource(R.string.expiry_unlimited)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val accentPrimary = MaterialTheme.colorScheme.primary
    var cacheBytes by remember { mutableLongStateOf(0L) }
    var isClearingCache by remember { mutableStateOf(false) }
    var isCheckingUpdate by remember { mutableStateOf(false) }
    var updateResult by remember { mutableStateOf<AppUpdateInfo?>(null) }
    var pinDialogMode by remember { mutableStateOf<PinDialogMode?>(null) }
    var pinDialogTitle by remember { mutableStateOf("") }
    var pinDialogAction by remember { mutableStateOf<(() -> Unit)?>(null) }

    val exportBackupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val res = SettingsBackupManager.exportToUri(context, uri, prefsState)
                val msg = if (res.isSuccess) {
                    context.getString(R.string.backup_export_success)
                } else {
                    context.getString(R.string.backup_export_failed)
                }
                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            }
        }
    }

    val importBackupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val res = SettingsBackupManager.importFromUri(context, uri)
                val restored = res.getOrNull()
                if (restored != null) {
                    onRestoreBackup(restored)
                    Toast.makeText(context, context.getString(R.string.backup_import_success), Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(context, context.getString(R.string.backup_import_failed), Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        cacheBytes = computeImageCacheBytes(context)
    }

    val cacheSizeMbText = stringResource(R.string.settings_cache_size_mb, cacheBytes / (1024.0 * 1024.0))

    BoxWithConstraints(
        modifier = Modifier
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
    ) {
        val isWide = maxWidth >= 520.dp

        val brandPanel = @Composable { modifier: Modifier ->
            Surface(
                modifier = modifier.border(1.dp, BorderSubtle, RoundedCornerShape(18.dp)),
                color = CardSurface,
                shape = RoundedCornerShape(18.dp),
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    RahaalBrandLogo(iconSize = 62.dp, showWordmark = true, compactHorizontal = false)
                    Text(
                        text = "v${BuildConfig.VERSION_NAME}",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted,
                    )
                    account?.let {
                        Spacer(modifier = Modifier.height(4.dp))
                        AccountStatusPill(status = it.status, isExpired = it.isExpired)
                        Text(
                            text = it.profileName,
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                        )
                        Text(
                            text = stringResource(
                                R.string.expiry_label,
                                formatExpiryDate(it.expDateEpochSeconds, unlimited),
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                        )
                        if (it.providerType == ProviderType.XTREAM && it.maxConnections > 0) {
                            Text(
                                text = stringResource(
                                    R.string.max_connections,
                                    it.activeConnections.toString(),
                                    it.maxConnections.toString(),
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                            )
                        }
                        SubscriptionExpiryBanner(account = it)
                        Text(
                            text = stringResource(
                                R.string.last_synced,
                                formatRelativeTime(it.lastSyncedAt),
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted,
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    var switchFocused by remember { mutableStateOf(false) }
                    OutlinedButton(
                        onClick = onManageAccounts,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .onFocusChanged { switchFocused = it.isFocused }
                            .remoteFocus(switchFocused, RoundedCornerShape(12.dp))
                            .testTag("settings_switch_account_button"),
                    ) {
                        Icon(Icons.Rounded.ManageAccounts, null, tint = SoftOrchid)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(R.string.switch_account), color = TextPrimary)
                    }
                    var logoutFocused by remember { mutableStateOf(false) }
                    val logoutShape = RoundedCornerShape(12.dp)
                    Button(
                        onClick = onSignOut,
                        shape = logoutShape,
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricPurple),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .onFocusChanged { logoutFocused = it.isFocused }
                            .remoteFocus(focused = logoutFocused, shape = logoutShape)
                            .testTag("settings_logout_button"),
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Logout, null, tint = PureWhite)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.nav_logout),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = PureWhite,
                        )
                    }
                }
            }
        }

        val optionsPanel = @Composable { modifier: Modifier ->
            Column(
                modifier = modifier,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    var backFocused by remember { mutableStateOf(false) }
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .onFocusChanged { backFocused = it.isFocused }
                            .remoteFocus(focused = backFocused, shape = RoundedCornerShape(12.dp))
                            .testTag("settings_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.player_back),
                            tint = TextPrimary,
                        )
                    }
                    Icon(Icons.Rounded.Settings, null, tint = PurpleGlow)
                    Text(
                        text = stringResource(R.string.settings_title),
                        style = MaterialTheme.typography.headlineSmall,
                        color = TextPrimary,
                    )
                }

                SettingsRowCard(
                    icon = Icons.Rounded.Language,
                    title = stringResource(R.string.settings_language),
                    value = if (languageCode == "ar") stringResource(R.string.lang_arabic) else stringResource(R.string.lang_english),
                    trailing = {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            MiniSegmentChip(
                                label = "EN",
                                selected = languageCode == "en",
                                onClick = { onLanguageChange("en") },
                            )
                            MiniSegmentChip(
                                label = "عربي",
                                selected = languageCode == "ar",
                                onClick = { onLanguageChange("ar") },
                            )
                        }
                    },
                )

                // Batch 5: Appearance & Display
                SettingsSectionHeader(text = stringResource(R.string.settings_section_appearance))

                SettingsRowCard(
                    icon = Icons.Rounded.DarkMode,
                    title = stringResource(R.string.settings_theme_mode),
                    value = if (prefsState.themeMode == ThemeMode.AMOLED) stringResource(R.string.theme_amoled) else stringResource(R.string.theme_dark),
                    trailing = {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            MiniSegmentChip(
                                label = stringResource(R.string.theme_dark),
                                selected = prefsState.themeMode == ThemeMode.DARK,
                                onClick = { onThemeModeChange(ThemeMode.DARK) },
                            )
                            MiniSegmentChip(
                                label = stringResource(R.string.theme_amoled),
                                selected = prefsState.themeMode == ThemeMode.AMOLED,
                                onClick = { onThemeModeChange(ThemeMode.AMOLED) },
                            )
                        }
                    },
                )

                SettingsRowCard(
                    icon = Icons.Rounded.ColorLens,
                    title = stringResource(R.string.settings_accent_color),
                    value = stringResource(R.string.settings_accent_color_desc),
                    trailing = {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            AccentColorPreset.entries.forEach { preset ->
                                val selected = prefsState.accentColor == preset
                                var dotFocused by remember { mutableStateOf(false) }
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .onFocusChanged { dotFocused = it.isFocused }
                                        .clip(CircleShape)
                                        .clickable { onAccentColorChange(preset) },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .background(Color(preset.primaryHex), CircleShape)
                                            .border(
                                                width = if (dotFocused || selected) 2.5.dp else 1.dp,
                                                color = if (dotFocused || selected) PureWhite else BorderSubtle,
                                                shape = CircleShape,
                                            ),
                                    )
                                }
                            }
                        }
                    },
                )

                SettingsRowCard(
                    icon = Icons.Rounded.FormatSize,
                    title = stringResource(R.string.settings_font_size),
                    value = stringResource(R.string.settings_font_size_desc),
                    trailing = {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            FontScalePreset.entries.forEach { preset ->
                                MiniSegmentChip(
                                    label = when (preset) {
                                        FontScalePreset.SMALL -> "S"
                                        FontScalePreset.NORMAL -> "M"
                                        FontScalePreset.LARGE -> "L"
                                        FontScalePreset.XLARGE -> "XL"
                                    },
                                    selected = prefsState.fontScalePreset == preset,
                                    onClick = { onFontScaleChange(preset) },
                                )
                            }
                        }
                    },
                )

                SettingsRowCard(
                    icon = Icons.Rounded.GridView,
                    title = stringResource(R.string.settings_view_mode),
                    value = if (prefsState.catalogViewMode == CatalogViewMode.GRID) stringResource(R.string.view_mode_grid) else stringResource(R.string.view_mode_list),
                    trailing = {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            MiniSegmentChip(
                                label = stringResource(R.string.view_mode_grid),
                                selected = prefsState.catalogViewMode == CatalogViewMode.GRID,
                                onClick = { onCatalogViewModeChange(CatalogViewMode.GRID) },
                            )
                            MiniSegmentChip(
                                label = stringResource(R.string.view_mode_list),
                                selected = prefsState.catalogViewMode == CatalogViewMode.LIST,
                                onClick = { onCatalogViewModeChange(CatalogViewMode.LIST) },
                            )
                        }
                    },
                )

                SettingsRowCard(
                    icon = Icons.Rounded.Home,
                    title = stringResource(R.string.settings_simple_home),
                    value = stringResource(R.string.settings_simple_home_desc),
                    onClick = { onSimpleHomeModeChange(!prefsState.simpleHomeMode) },
                    trailing = {
                        Switch(
                            checked = prefsState.simpleHomeMode,
                            onCheckedChange = onSimpleHomeModeChange,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = PureWhite,
                                checkedTrackColor = accentPrimary,
                            ),
                        )
                    },
                )

                SettingsRowCard(
                    icon = Icons.Rounded.Schedule,
                    title = stringResource(R.string.settings_show_clock),
                    value = stringResource(R.string.settings_show_clock_desc),
                    onClick = { onShowClockOverlayChange(!prefsState.showClockOverlay) },
                    trailing = {
                        Switch(
                            checked = prefsState.showClockOverlay,
                            onCheckedChange = onShowClockOverlayChange,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = PureWhite,
                                checkedTrackColor = accentPrimary,
                            ),
                        )
                    },
                )

                SettingsRowCard(
                    icon = Icons.Rounded.PlayCircle,
                    title = stringResource(R.string.settings_open_last_channel),
                    value = stringResource(R.string.settings_open_last_channel_desc),
                    onClick = { onOpenLastChannelChange(!prefsState.openLastChannelOnLaunch) },
                    trailing = {
                        Switch(
                            checked = prefsState.openLastChannelOnLaunch,
                            onCheckedChange = onOpenLastChannelChange,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = PureWhite,
                                checkedTrackColor = accentPrimary,
                            ),
                        )
                    },
                )

                // Batch 5: Family & Security
                SettingsSectionHeader(text = stringResource(R.string.settings_section_family_security))

                SettingsRowCard(
                    icon = Icons.Rounded.Person,
                    title = stringResource(R.string.profiles_title),
                    value = prefsState.activeProfile.name,
                    onClick = onOpenProfiles,
                    trailing = {
                        Icon(Icons.Rounded.Person, contentDescription = null, tint = accentPrimary)
                    },
                )

                SettingsRowCard(
                    icon = Icons.Rounded.ChildCare,
                    title = stringResource(R.string.kids_mode_label),
                    value = stringResource(R.string.settings_kids_mode_desc),
                    onClick = {
                        if (prefsState.kidsMode && prefsState.hasParentalPin) {
                            pinDialogMode = PinDialogMode.VERIFY
                            pinDialogTitle = context.getString(R.string.pin_enter_to_unlock)
                            pinDialogAction = { onKidsModeChange(false) }
                        } else {
                            onKidsModeChange(!prefsState.kidsMode)
                        }
                    },
                    trailing = {
                        Switch(
                            checked = prefsState.kidsMode,
                            onCheckedChange = { enable ->
                                if (!enable && prefsState.hasParentalPin) {
                                    pinDialogMode = PinDialogMode.VERIFY
                                    pinDialogTitle = context.getString(R.string.pin_enter_to_unlock)
                                    pinDialogAction = { onKidsModeChange(false) }
                                } else {
                                    onKidsModeChange(enable)
                                }
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = PureWhite,
                                checkedTrackColor = accentPrimary,
                            ),
                        )
                    },
                )

                SettingsRowCard(
                    icon = Icons.Rounded.Pin,
                    title = stringResource(R.string.settings_parental_pin),
                    value = stringResource(if (prefsState.hasParentalPin) R.string.pin_status_set else R.string.pin_status_unset),
                    onClick = {
                        if (prefsState.hasParentalPin) {
                            pinDialogMode = PinDialogMode.VERIFY
                            pinDialogTitle = context.getString(R.string.pin_verify_current)
                            pinDialogAction = {
                                pinDialogMode = PinDialogMode.SET_NEW
                                pinDialogTitle = context.getString(R.string.pin_set_new_title)
                                pinDialogAction = null
                            }
                        } else {
                            pinDialogMode = PinDialogMode.SET_NEW
                            pinDialogTitle = context.getString(R.string.pin_set_new_title)
                            pinDialogAction = null
                        }
                    },
                    trailing = {
                        if (prefsState.hasParentalPin) {
                            MiniSegmentChip(
                                label = stringResource(R.string.pin_remove),
                                selected = false,
                                onClick = {
                                    pinDialogMode = PinDialogMode.VERIFY
                                    pinDialogTitle = context.getString(R.string.pin_verify_remove)
                                    pinDialogAction = { onClearParentalPin() }
                                },
                            )
                        } else {
                            Text(
                                text = stringResource(R.string.pin_setup),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = accentPrimary,
                            )
                        }
                    },
                )

                SettingsRowCard(
                    icon = Icons.Rounded.Lock,
                    title = stringResource(R.string.settings_lock_settings),
                    value = stringResource(R.string.settings_lock_settings_desc),
                    onClick = {
                        if (!prefsState.hasParentalPin) {
                            pinDialogMode = PinDialogMode.SET_NEW
                            pinDialogTitle = context.getString(R.string.pin_set_first)
                            pinDialogAction = { onLockSettingsChange(true) }
                        } else if (prefsState.lockSettings) {
                            pinDialogMode = PinDialogMode.VERIFY
                            pinDialogTitle = context.getString(R.string.pin_enter_to_unlock)
                            pinDialogAction = { onLockSettingsChange(false) }
                        } else {
                            onLockSettingsChange(true)
                        }
                    },
                    trailing = {
                        Switch(
                            checked = prefsState.lockSettings && prefsState.hasParentalPin,
                            onCheckedChange = { wantLock ->
                                if (!prefsState.hasParentalPin) {
                                    pinDialogMode = PinDialogMode.SET_NEW
                                    pinDialogTitle = context.getString(R.string.pin_set_first)
                                    pinDialogAction = { onLockSettingsChange(true) }
                                } else if (!wantLock) {
                                    pinDialogMode = PinDialogMode.VERIFY
                                    pinDialogTitle = context.getString(R.string.pin_enter_to_unlock)
                                    pinDialogAction = { onLockSettingsChange(false) }
                                } else {
                                    onLockSettingsChange(true)
                                }
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = PureWhite,
                                checkedTrackColor = accentPrimary,
                            ),
                        )
                    },
                )

                Surface(
                    color = CardSurface,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, BorderSubtle, RoundedCornerShape(14.dp)),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.settings_lock_sections),
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary,
                        )
                        Text(
                            text = stringResource(R.string.settings_lock_sections_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                        )
                        val sectionEntries = listOf(
                            LOCK_KEY_LIVE_TV to R.string.nav_live_tv,
                            LOCK_KEY_MOVIES to R.string.nav_movies,
                            LOCK_KEY_SERIES to R.string.nav_series,
                            LOCK_KEY_FAVORITES to R.string.nav_favorites,
                            LOCK_KEY_SEARCH to R.string.unified_search_title,
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            sectionEntries.forEach { (key, labelRes) ->
                                val isLocked = key in prefsState.lockedSections && prefsState.hasParentalPin
                                MiniSegmentChip(
                                    label = stringResource(labelRes),
                                    selected = isLocked,
                                    onClick = {
                                        if (!prefsState.hasParentalPin) {
                                            pinDialogMode = PinDialogMode.SET_NEW
                                            pinDialogTitle = context.getString(R.string.pin_set_first)
                                            pinDialogAction = { onToggleLockedSection(key) }
                                        } else {
                                            onToggleLockedSection(key)
                                        }
                                    },
                                )
                            }
                        }
                    }
                }

                // Batch 5: Speed Test, Backup & Updates
                SettingsSectionHeader(text = stringResource(R.string.settings_section_tools))

                SettingsRowCard(
                    icon = Icons.Rounded.NetworkCheck,
                    title = stringResource(R.string.settings_speed_test),
                    value = stringResource(R.string.settings_speed_test_desc),
                    onClick = onOpenDiagnostics,
                    trailing = {
                        Icon(Icons.Rounded.NetworkCheck, contentDescription = null, tint = accentPrimary)
                    },
                )

                SettingsRowCard(
                    icon = Icons.Rounded.Backup,
                    title = stringResource(R.string.settings_backup_export),
                    value = stringResource(R.string.settings_backup_desc),
                    onClick = { exportBackupLauncher.launch("rahaal_tv_settings_backup.json") },
                    trailing = {
                        Icon(Icons.Rounded.Backup, contentDescription = null, tint = accentPrimary)
                    },
                )

                SettingsRowCard(
                    icon = Icons.Rounded.Restore,
                    title = stringResource(R.string.settings_backup_import),
                    value = stringResource(R.string.settings_backup_import_desc),
                    onClick = { importBackupLauncher.launch(arrayOf("application/json", "text/plain")) },
                    trailing = {
                        Icon(Icons.Rounded.Restore, contentDescription = null, tint = accentPrimary)
                    },
                )

                if (okHttpClient != null) {
                    SettingsRowCard(
                        icon = Icons.Rounded.SystemUpdate,
                        title = stringResource(R.string.settings_check_update),
                        value = stringResource(R.string.settings_check_update_desc, BuildConfig.VERSION_NAME),
                        onClick = if (!isCheckingUpdate) {
                            {
                                isCheckingUpdate = true
                                scope.launch {
                                    when (val res = AppUpdateChecker.checkLatestRelease(okHttpClient)) {
                                        is IptvResult.Success -> updateResult = res.data
                                        is IptvResult.Failure -> Toast.makeText(
                                            context,
                                            context.getString(R.string.update_check_failed),
                                            Toast.LENGTH_SHORT,
                                        ).show()
                                    }
                                    isCheckingUpdate = false
                                }
                            }
                        } else null,
                        trailing = {
                            if (isCheckingUpdate) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    color = accentPrimary,
                                    strokeWidth = 2.dp,
                                )
                            } else {
                                Icon(Icons.Rounded.SystemUpdate, contentDescription = null, tint = accentPrimary)
                            }
                        },
                    )
                }

                SettingsRowCard(
                    icon = Icons.Rounded.Image,
                    title = stringResource(R.string.settings_show_logos),
                    value = stringResource(R.string.settings_show_logos_desc),
                    trailing = {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            MiniSegmentChip(
                                label = stringResource(R.string.logos_on),
                                selected = showLogos,
                                onClick = { onShowLogosChange(true) },
                            )
                            MiniSegmentChip(
                                label = stringResource(R.string.logos_off),
                                selected = !showLogos,
                                onClick = { onShowLogosChange(false) },
                            )
                        }
                    },
                )

                val cacheLimitMb = (getImageCacheLimitBytes(lowEndMode) / (1024L * 1024L)).toInt()
                SettingsRowCard(
                    icon = Icons.Rounded.Memory,
                    title = stringResource(R.string.settings_low_end_mode),
                    value = stringResource(R.string.settings_low_end_mode_desc, cacheLimitMb),
                    onClick = { onLowEndModeChange(!lowEndMode) },
                    trailing = {
                        Switch(
                            checked = lowEndMode,
                            onCheckedChange = onLowEndModeChange,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = PureWhite,
                                checkedTrackColor = ElectricPurple,
                            ),
                        )
                    },
                )

                SettingsRowCard(
                    icon = Icons.Rounded.Speed,
                    title = stringResource(R.string.settings_diagnostics),
                    value = stringResource(R.string.settings_diagnostics_desc),
                    onClick = onOpenDiagnostics,
                    trailing = {
                        Icon(Icons.Rounded.Speed, contentDescription = null, tint = PurpleGlow)
                    },
                )

                SettingsRowCard(
                    icon = Icons.Rounded.SettingsRemote,
                    title = stringResource(R.string.settings_remote_guide),
                    value = stringResource(R.string.settings_remote_guide_desc),
                    onClick = onOpenRemoteGuide,
                    trailing = {
                        Icon(Icons.Rounded.SettingsRemote, contentDescription = null, tint = PurpleGlow)
                    },
                )

                // Customizable Color Buttons (Red, Green, Yellow, Blue)
                SettingsRowCard(
                    icon = Icons.Rounded.SettingsRemote,
                    title = stringResource(R.string.settings_color_buttons),
                    value = stringResource(R.string.settings_color_buttons_desc),
                )
                ColorButtonRow(
                    dotColor = RoseLive,
                    buttonName = stringResource(R.string.color_btn_red),
                    action = colorRedAction,
                    onCycle = { onColorButtonActionChange(ColorButtonKey.RED, colorRedAction.next()) },
                )
                ColorButtonRow(
                    dotColor = EmeraldLive,
                    buttonName = stringResource(R.string.color_btn_green),
                    action = colorGreenAction,
                    onCycle = { onColorButtonActionChange(ColorButtonKey.GREEN, colorGreenAction.next()) },
                )
                ColorButtonRow(
                    dotColor = AmberGold,
                    buttonName = stringResource(R.string.color_btn_yellow),
                    action = colorYellowAction,
                    onCycle = { onColorButtonActionChange(ColorButtonKey.YELLOW, colorYellowAction.next()) },
                )
                ColorButtonRow(
                    dotColor = androidx.compose.ui.graphics.Color(0xFF3B82F6),
                    buttonName = stringResource(R.string.color_btn_blue),
                    action = colorBlueAction,
                    onCycle = { onColorButtonActionChange(ColorButtonKey.BLUE, colorBlueAction.next()) },
                )

                SettingsRowCard(
                    icon = Icons.Rounded.Tune,
                    title = stringResource(R.string.settings_stream_format),
                    value = if (streamFormat == StreamFormat.M3U8) stringResource(R.string.format_m3u8) else stringResource(R.string.format_ts),
                    trailing = {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            MiniSegmentChip(
                                label = "HLS",
                                selected = streamFormat == StreamFormat.M3U8,
                                onClick = { onStreamFormatChange(StreamFormat.M3U8) },
                            )
                            MiniSegmentChip(
                                label = "TS",
                                selected = streamFormat == StreamFormat.TS,
                                onClick = { onStreamFormatChange(StreamFormat.TS) },
                            )
                        }
                    },
                )

                SettingsRowCard(
                    icon = Icons.Rounded.Speed,
                    title = stringResource(R.string.settings_buffer_preset),
                    value = stringResource(
                        when (bufferPreset) {
                            BufferPreset.FAST -> R.string.buffer_fast_desc
                            BufferPreset.BALANCED -> R.string.buffer_balanced_desc
                            BufferPreset.STABLE -> R.string.buffer_stable_desc
                        }
                    ),
                    trailing = {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            MiniSegmentChip(
                                label = stringResource(R.string.buffer_fast),
                                selected = bufferPreset == BufferPreset.FAST,
                                onClick = { onBufferPresetChange(BufferPreset.FAST) },
                            )
                            MiniSegmentChip(
                                label = stringResource(R.string.buffer_balanced),
                                selected = bufferPreset == BufferPreset.BALANCED,
                                onClick = { onBufferPresetChange(BufferPreset.BALANCED) },
                            )
                            MiniSegmentChip(
                                label = stringResource(R.string.buffer_stable),
                                selected = bufferPreset == BufferPreset.STABLE,
                                onClick = { onBufferPresetChange(BufferPreset.STABLE) },
                            )
                        }
                    },
                )

                SettingsRowCard(
                    icon = Icons.Rounded.Memory,
                    title = stringResource(R.string.settings_decoder_mode),
                    value = stringResource(
                        when (decoderMode) {
                            DecoderMode.AUTO -> R.string.decoder_auto_desc
                            DecoderMode.HARDWARE -> R.string.decoder_hw_desc
                            DecoderMode.SOFTWARE -> R.string.decoder_sw_desc
                        }
                    ),
                    trailing = {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            MiniSegmentChip(
                                label = stringResource(R.string.decoder_auto),
                                selected = decoderMode == DecoderMode.AUTO,
                                onClick = { onDecoderModeChange(DecoderMode.AUTO) },
                            )
                            MiniSegmentChip(
                                label = stringResource(R.string.decoder_hw),
                                selected = decoderMode == DecoderMode.HARDWARE,
                                onClick = { onDecoderModeChange(DecoderMode.HARDWARE) },
                            )
                            MiniSegmentChip(
                                label = stringResource(R.string.decoder_sw),
                                selected = decoderMode == DecoderMode.SOFTWARE,
                                onClick = { onDecoderModeChange(DecoderMode.SOFTWARE) },
                            )
                        }
                    },
                )

                SettingsRowCard(
                    icon = Icons.Rounded.ClosedCaption,
                    title = stringResource(R.string.settings_subtitle_size),
                    value = stringResource(R.string.settings_subtitle_size_desc),
                    trailing = {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            SubtitleSize.entries.forEach { sz ->
                                MiniSegmentChip(
                                    label = when (sz) {
                                        SubtitleSize.SMALL -> "S"
                                        SubtitleSize.NORMAL -> "M"
                                        SubtitleSize.LARGE -> "L"
                                        SubtitleSize.XLARGE -> "XL"
                                    },
                                    selected = subtitleSize == sz,
                                    onClick = { onSubtitleSizeChange(sz) },
                                )
                            }
                        }
                    },
                )

                SettingsRowCard(
                    icon = Icons.Rounded.SkipNext,
                    title = stringResource(R.string.settings_auto_next_ep),
                    value = stringResource(R.string.settings_auto_next_ep_desc),
                    onClick = { onAutoNextEpisodeChange(!autoNextEpisode) },
                    trailing = {
                        Switch(
                            checked = autoNextEpisode,
                            onCheckedChange = onAutoNextEpisodeChange,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = PureWhite,
                                checkedTrackColor = ElectricPurple,
                            ),
                        )
                    },
                )

                SettingsRowCard(
                    icon = Icons.Rounded.FastForward,
                    title = stringResource(R.string.settings_skip_intro_sec),
                    value = stringResource(R.string.settings_skip_intro_sec_desc, skipIntroSeconds),
                    onClick = {
                        val idx = SKIP_INTRO_OPTIONS_SEC.indexOf(skipIntroSeconds)
                        val nextSec = SKIP_INTRO_OPTIONS_SEC[(idx + 1) % SKIP_INTRO_OPTIONS_SEC.size]
                        onSkipIntroSecondsChange(nextSec)
                    },
                    trailing = {
                        Text(
                            text = "${skipIntroSeconds}s",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = SoftOrchid,
                        )
                    },
                )

                if (account != null) {
                    SettingsRowCard(
                        icon = Icons.Rounded.VpnKey,
                        title = stringResource(R.string.settings_auto_login),
                        value = stringResource(R.string.settings_auto_login_desc),
                        trailing = {
                            Switch(
                                checked = account.isAutoLogin,
                                onCheckedChange = onAutoLoginChange,
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = PureWhite,
                                    checkedTrackColor = ElectricPurple,
                                ),
                            )
                        },
                    )
                }

                SettingsRowCard(
                    icon = Icons.Rounded.Refresh,
                    title = stringResource(R.string.settings_refresh_playlist),
                    value = account?.let {
                        stringResource(R.string.last_synced, formatRelativeTime(it.lastSyncedAt))
                    } ?: "",
                    onClick = if (!isRefreshing) onRefreshPlaylist else null,
                    trailing = {
                        if (isRefreshing) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = SoftOrchid,
                                strokeWidth = 2.dp,
                            )
                        } else {
                            Icon(Icons.Rounded.Refresh, null, tint = PurpleGlow)
                        }
                    },
                )

                SettingsRowCard(
                    icon = Icons.Rounded.DeleteSweep,
                    title = stringResource(R.string.settings_image_cache),
                    value = stringResource(R.string.settings_image_cache_desc, cacheSizeMbText),
                    onClick = if (!isClearingCache) {
                        {
                            isClearingCache = true
                            scope.launch {
                                clearImageCacheOnly(context)
                                cacheBytes = computeImageCacheBytes(context)
                                isClearingCache = false
                                Toast.makeText(
                                    context,
                                    context.getString(R.string.settings_cache_cleared),
                                    Toast.LENGTH_SHORT,
                                ).show()
                            }
                        }
                    } else null,
                    trailing = {
                        if (isClearingCache) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = SoftOrchid,
                                strokeWidth = 2.dp,
                            )
                        } else {
                            Text(
                                text = stringResource(R.string.settings_clear_cache),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = SoftOrchid,
                            )
                        }
                    },
                )

                SettingsRowCard(
                    icon = Icons.Rounded.PlayCircle,
                    title = stringResource(R.string.settings_player_engine),
                    value = stringResource(R.string.settings_player_engine_val_tv),
                )

                SettingsRowCard(
                    icon = Icons.Rounded.Security,
                    title = stringResource(R.string.settings_security),
                    value = stringResource(R.string.settings_security_val),
                )
            }
        }

        if (isWide) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(20.dp),
                verticalAlignment = Alignment.Top,
            ) {
                brandPanel(Modifier.weight(0.85f))
                optionsPanel(Modifier.weight(1.3f))
            }
        } else {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                optionsPanel(Modifier.fillMaxWidth())
                brandPanel(Modifier.fillMaxWidth())
            }
        }
    }

    pinDialogMode?.let { mode ->
        ParentalPinDialog(
            mode = mode,
            title = pinDialogTitle,
            onSubmit = { entered ->
                if (mode == PinDialogMode.VERIFY) {
                    val ok = onVerifyParentalPin(entered)
                    if (ok) {
                        val next = pinDialogAction
                        pinDialogMode = null
                        pinDialogAction = null
                        next?.invoke()
                    }
                    ok
                } else {
                    val saved = onSetParentalPin(entered)
                    if (saved) {
                        val next = pinDialogAction
                        pinDialogMode = null
                        pinDialogAction = null
                        next?.invoke()
                    }
                    saved
                }
            },
            onDismiss = {
                pinDialogMode = null
                pinDialogAction = null
            },
        )
    }

    updateResult?.let { info ->
        AppUpdateResultDialog(
            info = info,
            context = context,
            onDismiss = { updateResult = null },
        )
    }
}

@Composable
private fun SettingsSectionHeader(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(top = 8.dp, start = 4.dp),
    )
}

@Composable
private fun SettingsRowCard(
    icon: ImageVector,
    title: String,
    value: String,
    onClick: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(14.dp)
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (onClick != null) {
                    Modifier
                        .onFocusChanged { focused = it.hasFocus }
                        .remoteFocus(focused, shape, 1.dp, BorderSubtle)
                        .clip(shape)
                        .clickable(onClick = onClick)
                } else {
                    Modifier.border(1.dp, BorderSubtle, shape)
                }
            ),
        color = CardSurface,
        shape = shape,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(CardSurfaceHigh, RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = PurpleGlow, modifier = Modifier.size(22.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary,
                )
                if (value.isNotBlank()) {
                    Text(
                        text = value,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                }
            }
            trailing?.invoke()
        }
    }
}

@Composable
private fun MiniSegmentChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    var focused by remember { mutableStateOf(false) }
    val chipShape = RoundedCornerShape(10.dp)
    Surface(
        modifier = Modifier
            .height(48.dp)
            .onFocusChanged { focused = it.hasFocus }
            .remoteFocus(
                focused = focused,
                shape = chipShape,
                unfocusedBorderWidth = 1.dp,
                unfocusedBorderColor = if (selected) NeonMagenta else BorderSubtle,
            )
            .clip(chipShape)
            .clickable(onClick = onClick),
        color = if (selected) ElectricPurple else CardSurfaceHigh,
        shape = chipShape,
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 14.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = if (selected) PureWhite else TextSecondary,
            )
        }
    }
}

@Composable
private fun ColorButtonRow(
    dotColor: androidx.compose.ui.graphics.Color,
    buttonName: String,
    action: ColorButtonAction,
    onCycle: () -> Unit,
) {
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(12.dp)
    Surface(
        color = CardSurface,
        shape = shape,
        modifier = Modifier
            .fillMaxWidth()
            .height(50.dp)
            .onFocusChanged { focused = it.isFocused }
            .remoteFocus(focused, shape, 1.dp, BorderSubtle)
            .clip(shape)
            .clickable(onClick = onCycle),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(16.dp)
                    .background(dotColor, androidx.compose.foundation.shape.CircleShape)
            )
            Text(
                text = buttonName,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = TextPrimary,
                modifier = Modifier.weight(1f),
            )
            Surface(
                color = CardSurfaceHigh,
                shape = RoundedCornerShape(8.dp),
            ) {
                Text(
                    text = colorButtonActionLabel(action),
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = SoftOrchid,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                )
            }
        }
    }
}
