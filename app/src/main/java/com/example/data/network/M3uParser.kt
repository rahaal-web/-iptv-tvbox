package com.example.data.network

import com.example.data.model.ParsedCategory
import com.example.data.model.ParsedChannel
import com.example.data.model.ParsedMovie
import com.example.data.model.ParsedSeries
import java.io.BufferedReader
import java.io.Reader
import java.security.MessageDigest

/**
 * True zero-full-load streaming M3U/M3U8 parser designed for weak Android TV boxes.
 * Reads line-by-line with an 8KB buffer and flushes items in small batches directly to Room.
 */
object M3uParser {
    private val attrRegex = Regex("""([a-zA-Z0-9\-]+)\s*=\s*"([^"]*)"""")
    private const val GENERAL_CAT_ID = "cat_general"
    private const val GENERAL_MOVIE_CAT_ID = "mcat_general"
    private const val GENERAL_SERIES_CAT_ID = "scat_general"

    data class StreamStats(
        val liveCount: Int,
        val movieCount: Int,
        val seriesCount: Int,
    ) {
        val totalCount: Int get() = liveCount + movieCount + seriesCount
    }

    suspend fun parseStreaming(
        reader: Reader,
        batchSize: Int = 250,
        onLiveCategories: suspend (List<ParsedCategory>) -> Unit,
        onLiveChannels: suspend (List<ParsedChannel>) -> Unit,
        onMovieCategories: suspend (List<ParsedCategory>) -> Unit,
        onMovies: suspend (List<ParsedMovie>) -> Unit,
        onSeriesCategories: suspend (List<ParsedCategory>) -> Unit,
        onSeries: suspend (List<ParsedSeries>) -> Unit,
    ): StreamStats {
        val buffered = if (reader is BufferedReader) reader else BufferedReader(reader, 8 * 1024)

        val seenLiveCatIds = HashSet<String>()
        val seenMovieCatIds = HashSet<String>()
        val seenSeriesCatIds = HashSet<String>()

        val liveCatBatch = ArrayList<ParsedCategory>(64)
        val liveBatch = ArrayList<ParsedChannel>(batchSize)
        val movieCatBatch = ArrayList<ParsedCategory>(32)
        val movieBatch = ArrayList<ParsedMovie>(batchSize)
        val seriesCatBatch = ArrayList<ParsedCategory>(32)
        val seriesBatch = ArrayList<ParsedSeries>(batchSize)

        var pendingName = ""
        var pendingLogo = ""
        var pendingEpgId = ""
        var pendingGroup = ""
        var liveIdx = 0
        var movieIdx = 0
        var seriesIdx = 0

        while (true) {
            val rawLine = buffered.readLine() ?: break
            val line = rawLine.trim()
            if (line.isEmpty()) continue

            when {
                line.startsWith("#EXTINF:", ignoreCase = true) -> {
                    val attrs = parseAttributes(line)
                    pendingLogo = attrs["tvg-logo"].orEmpty().trim()
                    pendingEpgId = attrs["tvg-id"].orEmpty().trim()
                    pendingGroup = attrs["group-title"].orEmpty().trim()
                    val commaIdx = findTitleComma(line)
                    pendingName = if (commaIdx >= 0 && commaIdx + 1 < line.length) {
                        line.substring(commaIdx + 1).trim()
                    } else {
                        attrs["tvg-name"].orEmpty().trim()
                    }
                }
                line.startsWith("#EXTGRP:", ignoreCase = true) -> {
                    if (pendingGroup.isEmpty()) {
                        pendingGroup = line.substringAfter(':').trim()
                    }
                }
                !line.startsWith("#") -> {
                    val isPlayable = line.startsWith("http://", ignoreCase = true) ||
                        line.startsWith("https://", ignoreCase = true) ||
                        line.startsWith("rtsp://", ignoreCase = true) ||
                        line.startsWith("rtmp://", ignoreCase = true)
                    if (isPlayable) {
                        val lowerUrl = line.lowercase()
                        val lowerGroup = pendingGroup.lowercase()
                        val isMovie = lowerUrl.contains("/movie/") ||
                            lowerUrl.endsWith(".mp4") || lowerUrl.endsWith(".mkv") || lowerUrl.endsWith(".avi") ||
                            lowerGroup.contains("movie") || lowerGroup.contains("film") ||
                            lowerGroup.contains("vod") || lowerGroup.contains("افلام") || lowerGroup.contains("أفلام")
                        val isSeries = lowerUrl.contains("/series/") ||
                            lowerGroup.contains("series") || lowerGroup.contains("مسلسل")

                        // Include sequential index only on URL hash collision? Keep stable deterministic hash
                        val itemId = stableId(line)

                        when {
                            isSeries -> {
                                seriesIdx++
                                val groupName = pendingGroup.ifBlank { "Series" }
                                val catId = if (pendingGroup.isBlank()) GENERAL_SERIES_CAT_ID else stableId("scat_$groupName")
                                if (seenSeriesCatIds.add(catId)) {
                                    seriesCatBatch.add(ParsedCategory(catId, groupName, seenSeriesCatIds.size - 1))
                                    if (seriesCatBatch.size >= 64) {
                                        onSeriesCategories(seriesCatBatch.toList())
                                        seriesCatBatch.clear()
                                    }
                                }
                                seriesBatch.add(
                                    ParsedSeries(
                                        seriesId = itemId,
                                        num = seriesIdx,
                                        name = pendingName.ifBlank { "Series $seriesIdx" },
                                        cover = pendingLogo,
                                        plot = "",
                                        cast = "",
                                        director = "",
                                        genre = groupName,
                                        releaseDate = "",
                                        rating = "",
                                        categoryId = catId,
                                        lastModified = 0L,
                                    )
                                )
                                if (seriesBatch.size >= batchSize) {
                                    onSeries(seriesBatch.toList())
                                    seriesBatch.clear()
                                }
                            }
                            isMovie -> {
                                movieIdx++
                                val groupName = pendingGroup.ifBlank { "Movies" }
                                val catId = if (pendingGroup.isBlank()) GENERAL_MOVIE_CAT_ID else stableId("mcat_$groupName")
                                if (seenMovieCatIds.add(catId)) {
                                    movieCatBatch.add(ParsedCategory(catId, groupName, seenMovieCatIds.size - 1))
                                    if (movieCatBatch.size >= 64) {
                                        onMovieCategories(movieCatBatch.toList())
                                        movieCatBatch.clear()
                                    }
                                }
                                val ext = lowerUrl.substringAfterLast('.', "mp4")
                                    .substringBefore('?').takeIf { it.length in 2..4 } ?: "mp4"
                                movieBatch.add(
                                    ParsedMovie(
                                        streamId = itemId,
                                        num = movieIdx,
                                        name = pendingName.ifBlank { "Movie $movieIdx" },
                                        streamIcon = pendingLogo,
                                        categoryId = catId,
                                        containerExtension = ext,
                                        rating = "",
                                        addedAt = 0L,
                                        directStreamUrl = line,
                                    )
                                )
                                if (movieBatch.size >= batchSize) {
                                    onMovies(movieBatch.toList())
                                    movieBatch.clear()
                                }
                            }
                            else -> {
                                liveIdx++
                                val groupName = pendingGroup.ifBlank { "General" }
                                val catId = if (pendingGroup.isBlank()) GENERAL_CAT_ID else stableId("cat_$groupName")
                                if (seenLiveCatIds.add(catId)) {
                                    liveCatBatch.add(ParsedCategory(catId, groupName, seenLiveCatIds.size - 1))
                                    if (liveCatBatch.size >= 64) {
                                        onLiveCategories(liveCatBatch.toList())
                                        liveCatBatch.clear()
                                    }
                                }
                                liveBatch.add(
                                    ParsedChannel(
                                        streamId = itemId,
                                        num = liveIdx,
                                        name = pendingName.ifBlank { "Channel $liveIdx" },
                                        streamIcon = pendingLogo,
                                        epgChannelId = pendingEpgId,
                                        categoryId = catId,
                                        directStreamUrl = line,
                                        tvArchive = false,
                                    )
                                )
                                if (liveBatch.size >= batchSize) {
                                    onLiveChannels(liveBatch.toList())
                                    liveBatch.clear()
                                }
                            }
                        }
                    }
                    pendingName = ""
                    pendingLogo = ""
                    pendingEpgId = ""
                    pendingGroup = ""
                }
            }
        }

        if (liveCatBatch.isNotEmpty()) onLiveCategories(liveCatBatch)
        if (liveBatch.isNotEmpty()) onLiveChannels(liveBatch)
        if (movieCatBatch.isNotEmpty()) onMovieCategories(movieCatBatch)
        if (movieBatch.isNotEmpty()) onMovies(movieBatch)
        if (seriesCatBatch.isNotEmpty()) onSeriesCategories(seriesCatBatch)
        if (seriesBatch.isNotEmpty()) onSeries(seriesBatch)

        return StreamStats(liveCount = liveIdx, movieCount = movieIdx, seriesCount = seriesIdx)
    }

    private fun parseAttributes(extInfLine: String): Map<String, String> {
        val result = HashMap<String, String>(6)
        val header = extInfLine.substringBeforeLast(',', extInfLine)
        attrRegex.findAll(header).forEach { match ->
            result[match.groupValues[1].lowercase()] = match.groupValues[2]
        }
        return result
    }

    private fun findTitleComma(line: String): Int {
        var inQuotes = false
        for (i in line.length - 1 downTo 0) {
            val ch = line[i]
            if (ch == '"') inQuotes = !inQuotes
            if (ch == ',' && !inQuotes) return i
        }
        return line.lastIndexOf(',')
    }

    private fun stableId(input: String): String {
        val digest = MessageDigest.getInstance("SHA-1").digest(input.toByteArray(Charsets.UTF_8))
        val chars = CharArray(16)
        val hex = "0123456789abcdef"
        for (i in 0 until 8) {
            val v = digest[i].toInt() and 0xFF
            chars[i * 2] = hex[v ushr 4]
            chars[i * 2 + 1] = hex[v and 0x0F]
        }
        return String(chars)
    }
}
