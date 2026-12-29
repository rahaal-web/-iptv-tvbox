package com.example.ui.login

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.model.AccountProfile
import com.example.data.model.ProviderType
import com.example.ui.components.AccountStatusPill
import com.example.ui.components.LanguageToggleChip
import com.example.ui.components.OnScreenKeyboardDialog
import com.example.ui.components.RahaalAtmosphereBackground
import com.example.ui.components.RahaalBrandLogo
import com.example.ui.components.asMessage
import com.example.ui.components.formatExpiryDate
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.CardSurface
import com.example.ui.theme.CardSurfaceHigh
import com.example.ui.theme.ElectricPurple
import com.example.ui.theme.ErrorCoral
import com.example.ui.theme.InputSurface
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.PurpleGlow
import com.example.ui.theme.SoftOrchid
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.remoteFocus

@Composable
fun LoginScreen(
    viewModel: LoginViewModel,
    languageCode: String,
    activeAccountId: Long,
    onLanguageChange: (String) -> Unit,
    onLoginSuccess: (Long) -> Unit,
    showCloseButton: Boolean = false,
    onClose: () -> Unit = {},
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val savedAccounts by viewModel.savedAccounts.collectAsStateWithLifecycle()

    RahaalAtmosphereBackground {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .imePadding()
        ) {
            val isWide = maxWidth >= 640.dp && savedAccounts.isNotEmpty()

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = if (isWide) 36.dp else 18.dp, vertical = 16.dp),
            ) {
                // Top bar with logo + language toggle + optional close
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RahaalBrandLogo(
                        iconSize = 40.dp,
                        compactHorizontal = true,
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        LanguageToggleChip(
                            currentLanguage = languageCode,
                            onToggle = onLanguageChange,
                        )
                        if (showCloseButton) {
                            var closeFocused by remember { mutableStateOf(false) }
                            IconButton(
                                onClick = onClose,
                                modifier = Modifier
                                    .onFocusChanged { closeFocused = it.isFocused }
                                    .remoteFocus(focused = closeFocused, shape = CircleShape)
                                    .testTag("login_close_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = stringResource(R.string.player_back),
                                    tint = TextPrimary,
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(if (isWide) 28.dp else 20.dp))

                if (isWide) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(24.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        LoginFormCard(
                            uiState = uiState,
                            viewModel = viewModel,
                            languageCode = languageCode,
                            onLoginSuccess = onLoginSuccess,
                            modifier = Modifier.weight(1.2f),
                        )
                        SavedAccountsPanel(
                            accounts = savedAccounts,
                            activeAccountId = activeAccountId,
                            isLoading = uiState.isLoading,
                            onSelect = { viewModel.switchToAccount(it, onLoginSuccess) },
                            onEdit = { viewModel.startEditAccount(it) },
                            onDelete = { viewModel.requestDeleteAccount(it) },
                            modifier = Modifier.weight(0.95f),
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 560.dp)
                            .align(Alignment.CenterHorizontally),
                        verticalArrangement = Arrangement.spacedBy(20.dp),
                    ) {
                        LoginFormCard(
                            uiState = uiState,
                            viewModel = viewModel,
                            languageCode = languageCode,
                            onLoginSuccess = onLoginSuccess,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        if (savedAccounts.isNotEmpty()) {
                            SavedAccountsPanel(
                                accounts = savedAccounts,
                                activeAccountId = activeAccountId,
                                isLoading = uiState.isLoading,
                                onSelect = { viewModel.switchToAccount(it, onLoginSuccess) },
                                onEdit = { viewModel.startEditAccount(it) },
                                onDelete = { viewModel.requestDeleteAccount(it) },
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }

    // Confirm Delete Account Dialog
    uiState.pendingDeleteAccount?.let { account ->
        AlertDialog(
            onDismissRequest = { viewModel.dismissDeleteDialog() },
            containerColor = CardSurfaceHigh,
            titleContentColor = TextPrimary,
            textContentColor = TextSecondary,
            title = { Text(stringResource(R.string.delete_account)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(account.profileName, fontWeight = FontWeight.Bold, color = TextPrimary)
                    Text(stringResource(R.string.delete_account_confirm))
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { viewModel.confirmDeleteAccount() },
                    modifier = Modifier.testTag("confirm_delete_account_button"),
                ) {
                    Text(stringResource(R.string.btn_delete), color = ErrorCoral, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.dismissDeleteDialog() }) {
                    Text(stringResource(R.string.btn_cancel), color = TextSecondary)
                }
            },
        )
    }
}

private enum class LoginOskField { PROFILE, SERVER_URL, USERNAME, PASSWORD, M3U_URL }

@Composable
private fun LoginFormCard(
    uiState: LoginUiState,
    viewModel: LoginViewModel,
    languageCode: String,
    onLoginSuccess: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    var passwordVisible by remember { mutableStateOf(false) }
    var activeOskField by remember { mutableStateOf<LoginOskField?>(null) }
    val context = androidx.compose.ui.platform.LocalContext.current
    val m3uFilePicker = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.importM3uFile(context, uri, onLoginSuccess)
        }
    }

    Surface(
        modifier = modifier
            .border(1.dp, BorderSubtle, RoundedCornerShape(24.dp)),
        color = CardSurface.copy(alpha = 0.94f),
        shape = RoundedCornerShape(24.dp),
    ) {
        Column(
            modifier = Modifier.padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = if (uiState.editingAccountId != null) {
                        stringResource(R.string.btn_edit) + " · " + uiState.profileName.ifBlank { stringResource(R.string.login_title) }
                    } else {
                        stringResource(R.string.login_title)
                    },
                    style = MaterialTheme.typography.headlineSmall,
                    color = TextPrimary,
                )
                Text(
                    text = stringResource(R.string.login_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                )
            }

            // Provider Type Segmented Toggle
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(InputSurface, RoundedCornerShape(14.dp))
                    .border(1.dp, BorderSubtle, RoundedCornerShape(14.dp))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                ProviderTabButton(
                    title = stringResource(R.string.tab_xtream),
                    icon = Icons.Rounded.Tv,
                    selected = uiState.providerType == ProviderType.XTREAM,
                    onClick = { viewModel.selectProvider(ProviderType.XTREAM) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("tab_xtream_button"),
                )
                ProviderTabButton(
                    title = stringResource(R.string.tab_m3u),
                    icon = Icons.Rounded.Link,
                    selected = uiState.providerType == ProviderType.M3U,
                    onClick = { viewModel.selectProvider(ProviderType.M3U) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("tab_m3u_button"),
                )
            }

            // Profile Name
            RahaalTextField(
                value = uiState.profileName,
                onValueChange = viewModel::updateProfileName,
                label = stringResource(R.string.label_profile_name),
                placeholder = stringResource(R.string.hint_profile_name),
                leadingIcon = Icons.Rounded.Badge,
                imeAction = ImeAction.Next,
                trailingIcon = {
                    OskTriggerIconButton(onClick = { activeOskField = LoginOskField.PROFILE })
                },
                modifier = Modifier.testTag("profile_name_input"),
            )

            if (uiState.providerType == ProviderType.XTREAM) {
                RahaalTextField(
                    value = uiState.serverUrl,
                    onValueChange = viewModel::updateServerUrl,
                    label = stringResource(R.string.label_server_url),
                    placeholder = stringResource(R.string.hint_server_url),
                    leadingIcon = Icons.Rounded.Dns,
                    keyboardType = KeyboardType.Uri,
                    imeAction = ImeAction.Next,
                    trailingIcon = {
                        OskTriggerIconButton(onClick = { activeOskField = LoginOskField.SERVER_URL })
                    },
                    modifier = Modifier.testTag("server_url_input"),
                )
                RahaalTextField(
                    value = uiState.username,
                    onValueChange = viewModel::updateUsername,
                    label = stringResource(R.string.label_username),
                    placeholder = stringResource(R.string.hint_username),
                    leadingIcon = Icons.Rounded.Person,
                    imeAction = ImeAction.Next,
                    trailingIcon = {
                        OskTriggerIconButton(onClick = { activeOskField = LoginOskField.USERNAME })
                    },
                    modifier = Modifier.testTag("username_input"),
                )
                RahaalTextField(
                    value = uiState.password,
                    onValueChange = viewModel::updatePassword,
                    label = stringResource(R.string.label_password),
                    placeholder = stringResource(R.string.hint_password),
                    leadingIcon = Icons.Rounded.Lock,
                    keyboardType = KeyboardType.Password,
                    imeAction = ImeAction.Done,
                    visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    onDone = { viewModel.submit(onLoginSuccess) },
                    trailingIcon = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            OskTriggerIconButton(onClick = { activeOskField = LoginOskField.PASSWORD })
                            IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                Icon(
                                    imageVector = if (passwordVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                    contentDescription = stringResource(R.string.label_password),
                                    tint = TextSecondary,
                                )
                            }
                        }
                    },
                    modifier = Modifier.testTag("password_input"),
                )
            } else {
                RahaalTextField(
                    value = uiState.m3uUrl,
                    onValueChange = viewModel::updateM3uUrl,
                    label = stringResource(R.string.label_m3u_url),
                    placeholder = stringResource(R.string.hint_m3u_url),
                    leadingIcon = Icons.Rounded.Link,
                    keyboardType = KeyboardType.Uri,
                    imeAction = ImeAction.Done,
                    onDone = { viewModel.submit(onLoginSuccess) },
                    trailingIcon = {
                        OskTriggerIconButton(onClick = { activeOskField = LoginOskField.M3U_URL })
                    },
                    modifier = Modifier.testTag("m3u_url_input"),
                )
                var fileBtnFocused by remember { mutableStateOf(false) }
                val fileShape = RoundedCornerShape(12.dp)
                androidx.compose.material3.OutlinedButton(
                    onClick = {
                        m3uFilePicker.launch(arrayOf("audio/x-mpegurl", "audio/mpegurl", "text/plain", "*/*"))
                    },
                    enabled = !uiState.isLoading,
                    shape = fileShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .onFocusChanged { fileBtnFocused = it.isFocused }
                        .remoteFocus(fileBtnFocused, fileShape)
                        .testTag("import_m3u_file_button"),
                ) {
                    Icon(
                        imageVector = androidx.compose.material.icons.Icons.Rounded.Link,
                        contentDescription = null,
                        tint = SoftOrchid,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.import_m3u_file),
                        color = TextPrimary,
                    )
                }
            }

            // Remember me & Auto login checkboxes
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { viewModel.updateRememberMe(!uiState.rememberMe) }
                        .padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Checkbox(
                        checked = uiState.rememberMe,
                        onCheckedChange = viewModel::updateRememberMe,
                        colors = CheckboxDefaults.colors(
                            checkedColor = ElectricPurple,
                            uncheckedColor = BorderSubtle,
                            checkmarkColor = TextPrimary,
                        ),
                        modifier = Modifier.testTag("remember_me_checkbox"),
                    )
                    Text(
                        text = stringResource(R.string.remember_me),
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextPrimary,
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { viewModel.updateAutoLogin(!uiState.autoLogin) }
                        .padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Checkbox(
                        checked = uiState.autoLogin,
                        onCheckedChange = viewModel::updateAutoLogin,
                        colors = CheckboxDefaults.colors(
                            checkedColor = ElectricPurple,
                            uncheckedColor = BorderSubtle,
                            checkmarkColor = TextPrimary,
                        ),
                        modifier = Modifier.testTag("auto_login_checkbox"),
                    )
                    Text(
                        text = stringResource(R.string.auto_login),
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextPrimary,
                    )
                }
            }

            // Clear Validation / API Error Banner
            uiState.error?.let { err ->
                Surface(
                    color = ErrorCoral.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, ErrorCoral.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                        .testTag("login_error_banner"),
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ErrorOutline,
                            contentDescription = null,
                            tint = ErrorCoral,
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            text = err.asMessage(),
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextPrimary,
                        )
                    }
                }
            }

            // Primary Submit Button
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (uiState.editingAccountId != null) {
                    TextButton(
                        onClick = { viewModel.cancelEdit() },
                        modifier = Modifier.height(52.dp),
                    ) {
                        Text(stringResource(R.string.btn_cancel), color = TextSecondary)
                    }
                }
                var submitFocused by remember { mutableStateOf(false) }
                val submitShape = RoundedCornerShape(16.dp)
                Button(
                    onClick = { viewModel.submit(onLoginSuccess) },
                    enabled = !uiState.isLoading,
                    shape = submitShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.Transparent,
                        contentColor = TextPrimary,
                        disabledContainerColor = CardSurfaceHigh,
                    ),
                    contentPadding = PaddingValues(0.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .onFocusChanged { submitFocused = it.isFocused }
                        .remoteFocus(focused = submitFocused, shape = submitShape)
                        .testTag("login_submit_button"),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                color = if (uiState.isLoading) CardSurfaceHigh else ElectricPurple,
                                shape = RoundedCornerShape(16.dp),
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (uiState.isLoading) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    color = SoftOrchid,
                                    strokeWidth = 2.4.dp,
                                )
                                Text(
                                    text = stringResource(R.string.btn_connecting),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = TextPrimary,
                                )
                            }
                        } else {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PlayArrow,
                                    contentDescription = null,
                                    tint = TextPrimary,
                                )
                                Text(
                                    text = stringResource(R.string.btn_connect),
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = TextPrimary,
                                )
                            }
                        }
                    }
                }
            }

            // Security note
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(top = 4.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Security,
                    contentDescription = null,
                    tint = PurpleGlow,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = stringResource(R.string.http_supported_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted,
                )
            }
        }
    }

    activeOskField?.let { field ->
        val (titleRes, initialVal, isUrl, isPass) = when (field) {
            LoginOskField.PROFILE -> Quad(R.string.label_profile_name, uiState.profileName, false, false)
            LoginOskField.SERVER_URL -> Quad(R.string.label_server_url, uiState.serverUrl, true, false)
            LoginOskField.USERNAME -> Quad(R.string.label_username, uiState.username, false, false)
            LoginOskField.PASSWORD -> Quad(R.string.label_password, uiState.password, false, true)
            LoginOskField.M3U_URL -> Quad(R.string.label_m3u_url, uiState.m3uUrl, true, false)
        }
        OnScreenKeyboardDialog(
            title = stringResource(titleRes),
            initialValue = initialVal,
            isUrlMode = isUrl,
            isPasswordMode = isPass,
            defaultArabic = languageCode == "ar",
            onConfirm = { newVal ->
                when (field) {
                    LoginOskField.PROFILE -> viewModel.updateProfileName(newVal)
                    LoginOskField.SERVER_URL -> viewModel.updateServerUrl(newVal)
                    LoginOskField.USERNAME -> viewModel.updateUsername(newVal)
                    LoginOskField.PASSWORD -> viewModel.updatePassword(newVal)
                    LoginOskField.M3U_URL -> viewModel.updateM3uUrl(newVal)
                }
            },
            onDismiss = { activeOskField = null },
        )
    }
}

private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

@Composable
private fun OskTriggerIconButton(onClick: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    IconButton(
        onClick = onClick,
        modifier = Modifier
            .onFocusChanged { focused = it.isFocused }
            .remoteFocus(focused, CircleShape),
    ) {
        Icon(
            imageVector = Icons.Rounded.Keyboard,
            contentDescription = stringResource(R.string.kb_open),
            tint = SoftOrchid,
            modifier = Modifier.size(20.dp),
        )
    }
}

@Composable
private fun ProviderTabButton(
    title: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var focused by remember { mutableStateOf(false) }
    val tabShape = RoundedCornerShape(10.dp)
    Box(
        modifier = modifier
            .height(48.dp)
            .onFocusChanged { focused = it.hasFocus }
            .remoteFocus(focused = focused, shape = tabShape)
            .clip(tabShape)
            .background(if (selected) ElectricPurple else Color.Transparent)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) TextPrimary else TextSecondary,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) TextPrimary else TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun RahaalTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    leadingIcon: ImageVector,
    modifier: Modifier = Modifier,
    keyboardType: KeyboardType = KeyboardType.Text,
    imeAction: ImeAction = ImeAction.Next,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    onDone: (() -> Unit)? = null,
    trailingIcon: @Composable (() -> Unit)? = null,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        placeholder = { Text(placeholder, color = TextMuted) },
        leadingIcon = {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                tint = PurpleGlow,
                modifier = Modifier.size(20.dp),
            )
        },
        trailingIcon = trailingIcon,
        singleLine = true,
        visualTransformation = visualTransformation,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType, imeAction = imeAction),
        keyboardActions = KeyboardActions(onDone = { onDone?.invoke() }),
        shape = RoundedCornerShape(14.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = PurpleGlow,
            unfocusedBorderColor = BorderSubtle,
            focusedContainerColor = InputSurface,
            unfocusedContainerColor = InputSurface,
            focusedTextColor = TextPrimary,
            unfocusedTextColor = TextPrimary,
            focusedLabelColor = SoftOrchid,
            unfocusedLabelColor = TextSecondary,
            cursorColor = NeonMagenta,
        ),
        modifier = modifier.fillMaxWidth(),
    )
}

@Composable
fun SavedAccountsPanel(
    accounts: List<AccountProfile>,
    activeAccountId: Long,
    isLoading: Boolean,
    onSelect: (AccountProfile) -> Unit,
    onEdit: (AccountProfile) -> Unit,
    onDelete: (AccountProfile) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.border(1.dp, BorderSubtle, RoundedCornerShape(24.dp)),
        color = CardSurface.copy(alpha = 0.90f),
        shape = RoundedCornerShape(24.dp),
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(R.string.saved_accounts),
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary,
            )

            if (accounts.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 28.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Tv,
                            contentDescription = null,
                            tint = TextMuted,
                            modifier = Modifier.size(36.dp),
                        )
                        Text(
                            text = stringResource(R.string.no_saved_accounts),
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary,
                        )
                    }
                }
            } else {
                accounts.forEach { account ->
                    SavedAccountCard(
                        account = account,
                        isActive = account.id == activeAccountId,
                        enabled = !isLoading,
                        onSelect = { onSelect(account) },
                        onEdit = { onEdit(account) },
                        onDelete = { onDelete(account) },
                    )
                }
            }
        }
    }
}

@Composable
private fun SavedAccountCard(
    account: AccountProfile,
    isActive: Boolean,
    enabled: Boolean,
    onSelect: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    var focused by remember { mutableStateOf(false) }
    val unlimited = stringResource(R.string.expiry_unlimited)

    val cardShape = RoundedCornerShape(16.dp)
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("saved_account_card_${account.id}")
            .onFocusChanged { focused = it.hasFocus }
            .remoteFocus(
                focused = focused,
                shape = cardShape,
                unfocusedBorderWidth = if (isActive) 1.5.dp else 1.dp,
                unfocusedBorderColor = if (isActive) ElectricPurple else BorderSubtle,
            )
            .clip(cardShape)
            .clickable(enabled = enabled, onClick = onSelect),
        color = if (isActive) ElectricPurple.copy(alpha = 0.14f) else CardSurfaceHigh,
        shape = cardShape,
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .background(
                                color = ElectricPurple,
                                shape = CircleShape,
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = account.profileName.take(1).uppercase(),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = TextPrimary,
                        )
                    }
                    Column {
                        Text(
                            text = account.profileName,
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = if (account.providerType == ProviderType.M3U) {
                                stringResource(R.string.m3u_playlist_label)
                            } else {
                                account.serverUrl
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                AccountStatusPill(status = account.status, isExpired = account.isExpired)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = stringResource(
                            R.string.expiry_label,
                            formatExpiryDate(account.expDateEpochSeconds, unlimited),
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                    if (account.providerType == ProviderType.XTREAM && account.maxConnections > 0) {
                        Text(
                            text = stringResource(
                                R.string.max_connections,
                                account.activeConnections.toString(),
                                account.maxConnections.toString(),
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted,
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    var editFocused by remember { mutableStateOf(false) }
                    IconButton(
                        onClick = onEdit,
                        modifier = Modifier
                            .onFocusChanged { editFocused = it.isFocused }
                            .remoteFocus(focused = editFocused, shape = CircleShape)
                            .testTag("edit_account_${account.id}"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = stringResource(R.string.btn_edit),
                            tint = TextSecondary,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                    var deleteFocused by remember { mutableStateOf(false) }
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier
                            .onFocusChanged { deleteFocused = it.isFocused }
                            .remoteFocus(focused = deleteFocused, shape = CircleShape)
                            .testTag("delete_account_${account.id}"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = stringResource(R.string.btn_delete),
                            tint = ErrorCoral,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                }
            }
        }
    }
}
