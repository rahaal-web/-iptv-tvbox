package com.example.ui.login

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.model.AccountProfile
import com.example.data.model.IptvError
import com.example.data.model.IptvResult
import com.example.data.model.ProviderType
import com.example.data.repository.IptvRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class LoginUiState(
    val providerType: ProviderType = ProviderType.XTREAM,
    val editingAccountId: Long? = null,
    val profileName: String = "",
    val serverUrl: String = "",
    val username: String = "",
    val password: String = "",
    val m3uUrl: String = "",
    val rememberMe: Boolean = true,
    val autoLogin: Boolean = true,
    val isLoading: Boolean = false,
    val error: IptvError? = null,
    val pendingDeleteAccount: AccountProfile? = null,
)

class LoginViewModel(
    private val repository: IptvRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(LoginUiState())
    val uiState: StateFlow<LoginUiState> = _uiState

    val savedAccounts: StateFlow<List<AccountProfile>> = repository.observeAccounts()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun selectProvider(type: ProviderType) {
        _uiState.update { it.copy(providerType = type, error = null) }
    }

    fun updateProfileName(value: String) = _uiState.update { it.copy(profileName = value, error = null) }
    fun updateServerUrl(value: String) = _uiState.update { it.copy(serverUrl = value, error = null) }
    fun updateUsername(value: String) = _uiState.update { it.copy(username = value, error = null) }
    fun updatePassword(value: String) = _uiState.update { it.copy(password = value, error = null) }
    fun updateM3uUrl(value: String) = _uiState.update { it.copy(m3uUrl = value, error = null) }
    fun updateRememberMe(value: Boolean) = _uiState.update {
        it.copy(rememberMe = value, autoLogin = if (!value) false else it.autoLogin)
    }
    fun updateAutoLogin(value: Boolean) = _uiState.update {
        it.copy(autoLogin = value, rememberMe = if (value) true else it.rememberMe)
    }

    fun clearError() = _uiState.update { it.copy(error = null) }

    fun submit(onSuccess: (Long) -> Unit) {
        val state = _uiState.value
        val validationError = validate(state)
        if (validationError != null) {
            _uiState.update { it.copy(error = validationError) }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            val result = when (state.providerType) {
                ProviderType.XTREAM -> repository.loginXtream(
                    profileName = state.profileName,
                    serverUrl = state.serverUrl,
                    username = state.username,
                    password = state.password,
                    rememberMe = state.rememberMe,
                    autoLogin = state.autoLogin,
                    existingAccountId = state.editingAccountId,
                )
                ProviderType.M3U -> repository.loginM3u(
                    profileName = state.profileName,
                    m3uUrl = state.m3uUrl,
                    rememberMe = state.rememberMe,
                    autoLogin = state.autoLogin,
                    existingAccountId = state.editingAccountId,
                )
            }

            when (result) {
                is IptvResult.Success -> {
                    _uiState.update {
                        LoginUiState(providerType = state.providerType)
                    }
                    onSuccess(result.data.id)
                }
                is IptvResult.Failure -> {
                    _uiState.update { it.copy(isLoading = false, error = result.error) }
                }
            }
        }
    }

    fun switchToAccount(account: AccountProfile, onSuccess: (Long) -> Unit) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            when (val res = repository.switchAccount(account.id)) {
                is IptvResult.Success -> {
                    _uiState.update { it.copy(isLoading = false) }
                    onSuccess(res.data.id)
                }
                is IptvResult.Failure -> {
                    _uiState.update { it.copy(isLoading = false, error = res.error) }
                }
            }
        }
    }

    fun importM3uFile(
        context: android.content.Context,
        sourceUri: android.net.Uri,
        onSuccess: (Long) -> Unit,
    ) {
        val state = _uiState.value
        val name = state.profileName.trim().ifBlank { "Local M3U" }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            when (val res = repository.loginM3uFromFile(
                context = context,
                profileName = name,
                sourceUri = sourceUri,
                rememberMe = state.rememberMe,
                autoLogin = state.autoLogin,
                existingAccountId = state.editingAccountId,
            )) {
                is IptvResult.Success -> {
                    _uiState.update { LoginUiState(providerType = ProviderType.M3U) }
                    onSuccess(res.data.id)
                }
                is IptvResult.Failure -> {
                    _uiState.update { it.copy(isLoading = false, error = res.error) }
                }
            }
        }
    }

    fun startEditAccount(account: AccountProfile) {
        viewModelScope.launch {
            val pair = repository.getDecryptedCredentialsForEdit(account.id) ?: return@launch
            val (profile, creds) = pair
            _uiState.update {
                LoginUiState(
                    providerType = profile.providerType,
                    editingAccountId = profile.id,
                    profileName = profile.profileName,
                    serverUrl = profile.serverUrl,
                    username = creds?.username.orEmpty(),
                    password = creds?.password.orEmpty(),
                    m3uUrl = creds?.m3uUrl.orEmpty(),
                    rememberMe = profile.isRemembered,
                    autoLogin = profile.isAutoLogin,
                )
            }
        }
    }

    fun cancelEdit() {
        _uiState.update { LoginUiState(providerType = it.providerType) }
    }

    fun requestDeleteAccount(account: AccountProfile) {
        _uiState.update { it.copy(pendingDeleteAccount = account) }
    }

    fun dismissDeleteDialog() {
        _uiState.update { it.copy(pendingDeleteAccount = null) }
    }

    fun confirmDeleteAccount() {
        val target = _uiState.value.pendingDeleteAccount ?: return
        viewModelScope.launch {
            repository.deleteAccount(target.id)
            _uiState.update { state ->
                val resetForm = state.editingAccountId == target.id
                if (resetForm) LoginUiState() else state.copy(pendingDeleteAccount = null)
            }
        }
    }

    private fun validate(state: LoginUiState): IptvError? {
        if (state.profileName.isBlank()) return IptvError.ProfileNameEmpty
        return when (state.providerType) {
            ProviderType.XTREAM -> {
                val url = state.serverUrl.trim()
                if (url.isBlank()) return IptvError.ServerUrlEmpty
                if (!url.startsWith("http://", true) && !url.startsWith("https://", true)) {
                    return IptvError.ServerUrlInvalid
                }
                if (state.username.isBlank()) return IptvError.UsernameEmpty
                if (state.password.isBlank()) return IptvError.PasswordEmpty
                null
            }
            ProviderType.M3U -> {
                val url = state.m3uUrl.trim()
                if (url.isBlank()) return IptvError.M3uUrlEmpty
                if (!url.startsWith("http://", true) && !url.startsWith("https://", true)) {
                    return IptvError.M3uUrlInvalid
                }
                null
            }
        }
    }

    class Factory(private val repository: IptvRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return LoginViewModel(repository) as T
        }
    }
}
