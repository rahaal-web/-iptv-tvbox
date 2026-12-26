package com.example.core.util

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import com.example.R
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

sealed interface ResolvedTrailer {
    data class DirectVideo(val url: String) : ResolvedTrailer
    data class YouTubeVideo(val videoId: String, val watchUrl: String) : ResolvedTrailer
    data class YouTubeSearch(val query: String, val searchUrl: String) : ResolvedTrailer
}

object TrailerHelper {
    private val youtubeIdExactRegex = Regex("^[A-Za-z0-9_-]{11}$")
    private val youtubeUrlIdPatterns = listOf(
        Regex("""(?:youtube\.com|youtube-nocookie\.com)/(?:embed|shorts|live|v)/([A-Za-z0-9_-]{11})"""),
        Regex("""youtu\.be/([A-Za-z0-9_-]{11})"""),
        Regex("""[?&]v=([A-Za-z0-9_-]{11})"""),
    )
    private val directVideoExtRegex = Regex("""\.(mp4|m3u8|mpd|mkv|mov|webm|ts)(\?.*)?$""", RegexOption.IGNORE_CASE)

    /**
     * Resolves only a real, ready-to-play trailer (YouTube video ID/URL or direct video stream).
     * Returns null when the content does not provide a valid trailer.
     */
    fun resolveExact(rawTrailer: String?): ResolvedTrailer? {
        val cleaned = rawTrailer
            ?.trim()
            ?.removeSurrounding("\"")
            ?.replace("\\/", "/")
            .orEmpty()

        if (cleaned.isEmpty() || cleaned == "0" || cleaned.equals("null", ignoreCase = true) ||
            cleaned.equals("none", ignoreCase = true) || cleaned.equals("n/a", ignoreCase = true)
        ) {
            return null
        }

        if (youtubeIdExactRegex.matches(cleaned)) {
            return ResolvedTrailer.YouTubeVideo(
                videoId = cleaned,
                watchUrl = "https://www.youtube.com/watch?v=$cleaned",
            )
        }

        val lower = cleaned.lowercase()
        if (lower.contains("youtube") || lower.contains("youtu.be")) {
            for (pattern in youtubeUrlIdPatterns) {
                val match = pattern.find(cleaned)
                if (match != null) {
                    val id = match.groupValues[1]
                    return ResolvedTrailer.YouTubeVideo(
                        videoId = id,
                        watchUrl = "https://www.youtube.com/watch?v=$id",
                    )
                }
            }
            return null
        }

        val normalizedUrl = if (lower.startsWith("http://") || lower.startsWith("https://")) {
            cleaned
        } else {
            ""
        }
        if (normalizedUrl.isNotEmpty() &&
            normalizedUrl.toHttpUrlOrNull() != null &&
            directVideoExtRegex.containsMatchIn(normalizedUrl)
        ) {
            return ResolvedTrailer.DirectVideo(normalizedUrl)
        }
        return null
    }

    fun resolve(rawTrailer: String?, title: String, year: String = ""): ResolvedTrailer {
        resolveExact(rawTrailer)?.let { return it }

        val cleanYear = year.trim().take(4).takeIf { it.all(Char::isDigit) && it.length == 4 }.orEmpty()
        val query = listOf(title.trim(), cleanYear, "official trailer")
            .filter { it.isNotBlank() }
            .joinToString(" ")
        val encoded = Uri.encode(query)
        return ResolvedTrailer.YouTubeSearch(
            query = query,
            searchUrl = "https://www.youtube.com/results?search_query=$encoded",
        )
    }

    fun hasExactTrailer(resolved: ResolvedTrailer): Boolean =
        resolved !is ResolvedTrailer.YouTubeSearch

    fun openExternal(context: Context, trailer: ResolvedTrailer) {
        when (trailer) {
            is ResolvedTrailer.YouTubeVideo -> {
                val safeId = trailer.videoId.takeIf { youtubeIdExactRegex.matches(it) }
                val webIntent = Intent(Intent.ACTION_VIEW, Uri.parse(trailer.watchUrl))
                if (safeId != null) {
                    val appIntent = Intent(Intent.ACTION_VIEW, Uri.parse("vnd.youtube:$safeId"))
                    launchWithFallback(context, appIntent, webIntent)
                } else {
                    launchWithFallback(context, webIntent, null)
                }
            }
            is ResolvedTrailer.YouTubeSearch -> {
                val webIntent = Intent(Intent.ACTION_VIEW, Uri.parse(trailer.searchUrl))
                launchWithFallback(context, webIntent, null)
            }
            is ResolvedTrailer.DirectVideo -> {
                val parsed = trailer.url.toHttpUrlOrNull()
                if (parsed == null) {
                    Toast.makeText(context, context.getString(R.string.err_no_trailer_app), Toast.LENGTH_SHORT).show()
                    return
                }
                val webIntent = Intent(Intent.ACTION_VIEW, Uri.parse(parsed.toString()))
                launchWithFallback(context, webIntent, null)
            }
        }
    }

    private fun launchWithFallback(context: Context, primary: Intent, fallback: Intent?) {
        primary.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try {
            context.startActivity(primary)
            return
        } catch (_: ActivityNotFoundException) {
            // Fall through to fallback
        } catch (_: Exception) {
            // Fall through to fallback
        }
        if (fallback != null) {
            fallback.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            try {
                context.startActivity(fallback)
                return
            } catch (_: ActivityNotFoundException) {
                // Show toast below
            } catch (_: Exception) {
                // Show toast below
            }
        }
        Toast.makeText(context, context.getString(R.string.err_no_trailer_app), Toast.LENGTH_SHORT).show()
    }
}
