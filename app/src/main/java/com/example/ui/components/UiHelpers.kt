package com.example.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.example.R
import com.example.data.model.IptvError
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun IptvError.asMessage(): String = when (this) {
    IptvError.ProfileNameEmpty -> stringResource(R.string.err_profile_name_empty)
    IptvError.ServerUrlEmpty -> stringResource(R.string.err_server_url_empty)
    IptvError.ServerUrlInvalid -> stringResource(R.string.err_server_url_invalid)
    IptvError.UsernameEmpty -> stringResource(R.string.err_username_empty)
    IptvError.PasswordEmpty -> stringResource(R.string.err_password_empty)
    IptvError.M3uUrlEmpty -> stringResource(R.string.err_m3u_url_empty)
    IptvError.M3uUrlInvalid -> stringResource(R.string.err_m3u_url_invalid)
    IptvError.AuthFailed -> stringResource(R.string.err_auth_failed)
    IptvError.AccountExpired -> stringResource(R.string.err_account_expired)
    is IptvError.AccountInactive -> stringResource(R.string.err_account_inactive, status)
    IptvError.NetworkUnreachable -> stringResource(R.string.err_network_unreachable)
    IptvError.Timeout -> stringResource(R.string.err_timeout)
    IptvError.InvalidResponse -> stringResource(R.string.err_invalid_response)
    IptvError.M3uEmpty -> stringResource(R.string.err_m3u_empty)
    is IptvError.HttpError -> stringResource(R.string.err_http_code, code)
    is IptvError.Generic -> stringResource(R.string.err_generic, message)
}

fun formatExpiryDate(epochSeconds: Long?, unlimitedLabel: String): String {
    if (epochSeconds == null || epochSeconds <= 0L) return unlimitedLabel
    return try {
        val sdf = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
        sdf.format(Date(epochSeconds * 1000L))
    } catch (_: Exception) {
        unlimitedLabel
    }
}

fun formatRelativeTime(timestampMs: Long): String {
    if (timestampMs <= 0L) return "—"
    return try {
        val sdf = SimpleDateFormat("dd MMM, HH:mm", Locale.getDefault())
        sdf.format(Date(timestampMs))
    } catch (_: Exception) {
        "—"
    }
}
