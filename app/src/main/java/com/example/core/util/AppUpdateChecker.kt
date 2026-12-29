package com.example.core.util

import com.example.BuildConfig
import com.example.data.model.IptvError
import com.example.data.model.IptvResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject

data class AppUpdateInfo(
    val latestVersion: String,
    val currentVersion: String,
    val hasUpdate: Boolean,
    val releaseNotes: String,
    val htmlUrl: String,
)

/**
 * Checks GitHub Releases API for a newer version using the existing OkHttpClient.
 * Never downloads or installs APKs inside the app (opens the verified GitHub page in browser).
 */
object AppUpdateChecker {
    private const val RELEASES_API_URL =
        "https://api.github.com/repos/rahaal-web/-iptv-tvbox/releases/latest"
    private const val FALLBACK_RELEASES_PAGE =
        "https://github.com/rahaal-web/-iptv-tvbox/releases"

    suspend fun checkLatestRelease(client: OkHttpClient): IptvResult<AppUpdateInfo> =
        withContext(Dispatchers.IO) {
            try {
                val request = Request.Builder()
                    .url(RELEASES_API_URL)
                    .header("Accept", "application/vnd.github+json")
                    .build()
                client.newCall(request).execute().use { response ->
                    if (response.code == 404) {
                        return@withContext IptvResult.Success(
                            AppUpdateInfo(
                                latestVersion = BuildConfig.VERSION_NAME,
                                currentVersion = BuildConfig.VERSION_NAME,
                                hasUpdate = false,
                                releaseNotes = "",
                                htmlUrl = FALLBACK_RELEASES_PAGE,
                            )
                        )
                    }
                    if (!response.isSuccessful) {
                        return@withContext IptvResult.Failure(IptvError.HttpError(response.code))
                    }
                    val body = response.body?.string().orEmpty()
                    val json = JSONObject(body)
                    val tag = json.optString("tag_name").trim()
                    val latestClean = tag.removePrefix("v").removePrefix("V").trim()
                    val rawUrl = json.optString("html_url").trim()
                    val safeUrl = if (rawUrl.startsWith("https://github.com/", ignoreCase = true)) {
                        rawUrl
                    } else {
                        FALLBACK_RELEASES_PAGE
                    }
                    val notes = json.optString("body").trim().take(600)
                    val hasUpdate = latestClean.isNotEmpty() &&
                        compareVersions(latestClean, BuildConfig.VERSION_NAME) > 0

                    IptvResult.Success(
                        AppUpdateInfo(
                            latestVersion = latestClean.ifEmpty { BuildConfig.VERSION_NAME },
                            currentVersion = BuildConfig.VERSION_NAME,
                            hasUpdate = hasUpdate,
                            releaseNotes = notes,
                            htmlUrl = safeUrl,
                        )
                    )
                }
            } catch (e: Exception) {
                IptvResult.Failure(IptvError.Generic(e.localizedMessage ?: "Update check failed"))
            }
        }

    internal fun compareVersions(a: String, b: String): Int {
        val partsA = a.split(".").map { it.takeWhile(Char::isDigit).toIntOrNull() ?: 0 }
        val partsB = b.split(".").map { it.takeWhile(Char::isDigit).toIntOrNull() ?: 0 }
        val maxLen = maxOf(partsA.size, partsB.size)
        for (i in 0 until maxLen) {
            val va = partsA.getOrElse(i) { 0 }
            val vb = partsB.getOrElse(i) { 0 }
            if (va != vb) return va.compareTo(vb)
        }
        return 0
    }
}
