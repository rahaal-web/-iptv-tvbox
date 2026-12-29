package com.example.data.network

import android.util.Base64
import android.util.JsonReader
import android.util.JsonToken
import com.example.data.model.EpgProgram
import com.example.data.model.EpisodeItem
import com.example.data.model.IptvError
import com.example.data.model.IptvResult
import com.example.data.model.MovieDetailInfo
import com.example.data.model.ParsedCategory
import com.example.data.model.ParsedChannel
import com.example.data.model.ParsedMovie
import com.example.data.model.ParsedSeries
import com.example.data.model.SeriesDetailInfo
import com.example.data.model.XtreamAccountInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import org.json.JSONObject
import java.io.BufferedReader
import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit
import javax.net.ssl.SSLException

data class NetworkSpeedSample(
    val latencyMs: Long = 0L,
    val speedMbps: Double = 0.0,
    val bytesRead: Long = 0L,
    val retriesCount: Int = 0,
    val measuredAtMs: Long = 0L,
)

class IptvNetworkClient {

    @Volatile
    var lastSpeedSample: NetworkSpeedSample = NetworkSpeedSample()
        private set

    @Volatile
    var totalRetries: Int = 0
        private set

    val okHttpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .retryOnConnectionFailure(true)
        .addInterceptor { chain ->
            val request = chain.request().newBuilder()
                .header("User-Agent", "RahaalTv/1.0 (Android; IPTV)")
                .build()
            val maxRetries = 2
            var attempt = 0
            val startNs = System.nanoTime()
            var lastException: IOException? = null
            while (attempt <= maxRetries) {
                try {
                    val response: Response = chain.proceed(request)
                    val retryableHttp = response.code == 429 ||
                        response.code == 502 || response.code == 503 || response.code == 504
                    if (retryableHttp && attempt < maxRetries && !chain.call().isCanceled()) {
                        response.close()
                        attempt++
                        totalRetries++
                        try {
                            Thread.sleep(if (attempt == 1) 400L else 1000L)
                        } catch (_: InterruptedException) {
                            Thread.currentThread().interrupt()
                            throw IOException("Request interrupted")
                        }
                        continue
                    }
                    val latencyMs = (System.nanoTime() - startNs) / 1_000_000L
                    if (latencyMs in 1L..60_000L) {
                        lastSpeedSample = lastSpeedSample.copy(
                            latencyMs = latencyMs,
                            retriesCount = totalRetries,
                        )
                    }
                    return@addInterceptor response
                } catch (e: IOException) {
                    lastException = e
                    if (e is SSLException || chain.call().isCanceled() || attempt >= maxRetries) {
                        throw e
                    }
                    attempt++
                    totalRetries++
                    try {
                        Thread.sleep(if (attempt == 1) 400L else 1000L)
                    } catch (_: InterruptedException) {
                        Thread.currentThread().interrupt()
                        throw e
                    }
                }
            }
            throw lastException ?: IOException("Request failed after retries")
        }
        .build()

    fun normalizeBaseUrl(raw: String): String {
        var trimmed = raw.trim()
        while (trimmed.endsWith("/")) {
            trimmed = trimmed.dropLast(1)
        }
        return trimmed
    }

    private fun apiUrl(
        serverUrl: String,
        username: String,
        password: String,
        action: String? = null,
        extraParams: Map<String, String> = emptyMap(),
    ): String? {
        val base = normalizeBaseUrl(serverUrl).toHttpUrlOrNull() ?: return null
        return base.newBuilder().apply {
            addPathSegment("player_api.php")
            addQueryParameter("username", username.trim())
            addQueryParameter("password", password)
            if (!action.isNullOrBlank()) addQueryParameter("action", action)
            extraParams.forEach { (k, v) -> addQueryParameter(k, v) }
        }.build().toString()
    }

    suspend fun authenticateXtream(
        serverUrl: String,
        username: String,
        password: String,
    ): IptvResult<XtreamAccountInfo> = withContext(Dispatchers.IO) {
        val url = apiUrl(serverUrl, username, password)
            ?: return@withContext IptvResult.Failure(IptvError.ServerUrlInvalid)
        when (val res = executeString(url)) {
            is IptvResult.Failure -> res
            is IptvResult.Success -> parseXtreamAuthResponse(res.data)
        }
    }

    /**
     * Streams Xtream live categories and live channels directly from the network via JsonReader
     * without loading the full JSON response into memory.
     */
    suspend fun streamXtreamLivePlaylist(
        serverUrl: String,
        username: String,
        password: String,
        batchSize: Int = 250,
        onCategories: suspend (List<ParsedCategory>) -> Unit,
        onChannels: suspend (List<ParsedChannel>) -> Unit,
    ): IptvResult<Int> = withContext(Dispatchers.IO) {
        val catUrl = apiUrl(serverUrl, username, password, "get_live_categories")
            ?: return@withContext IptvResult.Failure(IptvError.ServerUrlInvalid)
        val streamsUrl = apiUrl(serverUrl, username, password, "get_live_streams")
            ?: return@withContext IptvResult.Failure(IptvError.ServerUrlInvalid)

        val knownCategoryIds = HashSet<String>()
        when (val catRes = streamCategories(catUrl, batchSize, knownCategoryIds, onCategories)) {
            is IptvResult.Failure -> return@withContext catRes
            is IptvResult.Success -> {}
        }

        var missingGeneralAdded = false
        var totalChannels = 0
        try {
            val request = Request.Builder().url(streamsUrl).build()
            okHttpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    return@withContext IptvResult.Failure(mapHttpCode(response.code))
                }
                val body = response.body ?: return@withContext IptvResult.Failure(IptvError.InvalidResponse)
                val reader = JsonReader(BufferedReader(body.charStream(), 16 * 1024))
                reader.use { jr ->
                    if (jr.peek() != JsonToken.BEGIN_ARRAY) {
                        return@withContext IptvResult.Failure(IptvError.InvalidResponse)
                    }
                    val batch = ArrayList<ParsedChannel>(batchSize)
                    jr.beginArray()
                    while (jr.hasNext()) {
                        if (jr.peek() != JsonToken.BEGIN_OBJECT) {
                            jr.skipValue()
                            continue
                        }
                        var streamId = ""
                        var num = totalChannels + 1
                        var name = ""
                        var icon = ""
                        var epgId = ""
                        var categoryId = "0"
                        var tvArchive = false
                        var tvArchiveDuration = 0

                        jr.beginObject()
                        while (jr.hasNext()) {
                            when (jr.nextName()) {
                                "stream_id" -> streamId = jr.nextStringOrEmpty().trim()
                                "num" -> num = jr.nextStringOrEmpty().toIntOrNull() ?: (totalChannels + 1)
                                "name" -> name = jr.nextStringOrEmpty().trim()
                                "stream_icon" -> icon = cleanNull(jr.nextStringOrEmpty())
                                "epg_channel_id" -> epgId = cleanNull(jr.nextStringOrEmpty())
                                "category_id" -> categoryId = cleanNull(jr.nextStringOrEmpty()).ifBlank { "0" }
                                "tv_archive" -> tvArchive = jr.nextStringOrEmpty() == "1"
                                "tv_archive_duration" -> tvArchiveDuration = jr.nextStringOrEmpty().toIntOrNull() ?: 0
                                else -> jr.skipValue()
                            }
                        }
                        jr.endObject()

                        if (streamId.isNotEmpty()) {
                            totalChannels++
                            if (!missingGeneralAdded && !knownCategoryIds.contains(categoryId)) {
                                missingGeneralAdded = true
                                knownCategoryIds.add("0")
                                onCategories(listOf(ParsedCategory("0", "General", knownCategoryIds.size)))
                            }
                            batch.add(
                                ParsedChannel(
                                    streamId = streamId,
                                    num = num,
                                    name = name.ifBlank { "Channel $totalChannels" },
                                    streamIcon = icon,
                                    epgChannelId = epgId,
                                    categoryId = categoryId,
                                    directStreamUrl = "",
                                    tvArchive = tvArchive,
                                    tvArchiveDuration = tvArchiveDuration,
                                )
                            )
                            if (batch.size >= batchSize) {
                                onChannels(batch.toList())
                                batch.clear()
                            }
                        }
                    }
                    jr.endArray()
                    if (batch.isNotEmpty()) {
                        onChannels(batch)
                    }
                }
            }
            IptvResult.Success(totalChannels)
        } catch (e: Exception) {
            IptvResult.Failure(mapException(e))
        }
    }

    suspend fun streamXtreamMovies(
        serverUrl: String,
        username: String,
        password: String,
        batchSize: Int = 250,
        onCategories: suspend (List<ParsedCategory>) -> Unit,
        onMovies: suspend (List<ParsedMovie>) -> Unit,
    ): IptvResult<Int> = withContext(Dispatchers.IO) {
        val catUrl = apiUrl(serverUrl, username, password, "get_vod_categories")
            ?: return@withContext IptvResult.Failure(IptvError.ServerUrlInvalid)
        val streamsUrl = apiUrl(serverUrl, username, password, "get_vod_streams")
            ?: return@withContext IptvResult.Failure(IptvError.ServerUrlInvalid)

        val knownCategoryIds = HashSet<String>()
        streamCategories(catUrl, batchSize, knownCategoryIds, onCategories)

        var missingGeneralAdded = false
        var totalMovies = 0
        try {
            val request = Request.Builder().url(streamsUrl).build()
            okHttpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    return@withContext IptvResult.Failure(mapHttpCode(response.code))
                }
                val body = response.body ?: return@withContext IptvResult.Failure(IptvError.InvalidResponse)
                JsonReader(BufferedReader(body.charStream(), 16 * 1024)).use { jr ->
                    if (jr.peek() != JsonToken.BEGIN_ARRAY) {
                        return@withContext IptvResult.Failure(IptvError.InvalidResponse)
                    }
                    val batch = ArrayList<ParsedMovie>(batchSize)
                    jr.beginArray()
                    while (jr.hasNext()) {
                        if (jr.peek() != JsonToken.BEGIN_OBJECT) {
                            jr.skipValue()
                            continue
                        }
                        var streamId = ""
                        var num = totalMovies + 1
                        var name = ""
                        var icon = ""
                        var categoryId = "0"
                        var ext = "mp4"
                        var rating = ""
                        var rating5 = ""
                        var added = 0L

                        jr.beginObject()
                        while (jr.hasNext()) {
                            when (jr.nextName()) {
                                "stream_id" -> streamId = jr.nextStringOrEmpty().trim()
                                "num" -> num = jr.nextStringOrEmpty().toIntOrNull() ?: (totalMovies + 1)
                                "name" -> name = jr.nextStringOrEmpty().trim()
                                "stream_icon" -> icon = cleanNull(jr.nextStringOrEmpty())
                                "category_id" -> categoryId = cleanNull(jr.nextStringOrEmpty()).ifBlank { "0" }
                                "container_extension" -> ext = cleanNull(jr.nextStringOrEmpty()).ifBlank { "mp4" }
                                "rating" -> rating = cleanNull(jr.nextStringOrEmpty())
                                "rating_5based" -> rating5 = cleanNull(jr.nextStringOrEmpty())
                                "added" -> added = jr.nextStringOrEmpty().toLongOrNull() ?: 0L
                                else -> jr.skipValue()
                            }
                        }
                        jr.endObject()

                        if (streamId.isNotEmpty()) {
                            totalMovies++
                            if (!missingGeneralAdded && !knownCategoryIds.contains(categoryId)) {
                                missingGeneralAdded = true
                                knownCategoryIds.add("0")
                                onCategories(listOf(ParsedCategory("0", "General", knownCategoryIds.size)))
                            }
                            batch.add(
                                ParsedMovie(
                                    streamId = streamId,
                                    num = num,
                                    name = name.ifBlank { "Movie $totalMovies" },
                                    streamIcon = icon,
                                    categoryId = categoryId,
                                    containerExtension = ext,
                                    rating = rating.ifBlank { rating5 },
                                    addedAt = added,
                                    directStreamUrl = "",
                                )
                            )
                            if (batch.size >= batchSize) {
                                onMovies(batch.toList())
                                batch.clear()
                            }
                        }
                    }
                    jr.endArray()
                    if (batch.isNotEmpty()) onMovies(batch)
                }
            }
            IptvResult.Success(totalMovies)
        } catch (e: Exception) {
            IptvResult.Failure(mapException(e))
        }
    }

    suspend fun streamXtreamSeries(
        serverUrl: String,
        username: String,
        password: String,
        batchSize: Int = 250,
        onCategories: suspend (List<ParsedCategory>) -> Unit,
        onSeries: suspend (List<ParsedSeries>) -> Unit,
    ): IptvResult<Int> = withContext(Dispatchers.IO) {
        val catUrl = apiUrl(serverUrl, username, password, "get_series_categories")
            ?: return@withContext IptvResult.Failure(IptvError.ServerUrlInvalid)
        val seriesUrl = apiUrl(serverUrl, username, password, "get_series")
            ?: return@withContext IptvResult.Failure(IptvError.ServerUrlInvalid)

        val knownCategoryIds = HashSet<String>()
        streamCategories(catUrl, batchSize, knownCategoryIds, onCategories)

        var missingGeneralAdded = false
        var totalSeries = 0
        try {
            val request = Request.Builder().url(seriesUrl).build()
            okHttpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    return@withContext IptvResult.Failure(mapHttpCode(response.code))
                }
                val body = response.body ?: return@withContext IptvResult.Failure(IptvError.InvalidResponse)
                JsonReader(BufferedReader(body.charStream(), 16 * 1024)).use { jr ->
                    if (jr.peek() != JsonToken.BEGIN_ARRAY) {
                        return@withContext IptvResult.Failure(IptvError.InvalidResponse)
                    }
                    val batch = ArrayList<ParsedSeries>(batchSize)
                    jr.beginArray()
                    while (jr.hasNext()) {
                        if (jr.peek() != JsonToken.BEGIN_OBJECT) {
                            jr.skipValue()
                            continue
                        }
                        var seriesId = ""
                        var num = totalSeries + 1
                        var name = ""
                        var cover = ""
                        var plot = ""
                        var cast = ""
                        var director = ""
                        var genre = ""
                        var releaseDate = ""
                        var rating = ""
                        var categoryId = "0"
                        var lastMod = 0L

                        jr.beginObject()
                        while (jr.hasNext()) {
                            when (jr.nextName()) {
                                "series_id" -> seriesId = jr.nextStringOrEmpty().trim()
                                "num" -> num = jr.nextStringOrEmpty().toIntOrNull() ?: (totalSeries + 1)
                                "name" -> name = jr.nextStringOrEmpty().trim()
                                "cover" -> cover = cleanNull(jr.nextStringOrEmpty())
                                "plot" -> plot = cleanNull(jr.nextStringOrEmpty())
                                "cast" -> cast = cleanNull(jr.nextStringOrEmpty())
                                "director" -> director = cleanNull(jr.nextStringOrEmpty())
                                "genre" -> genre = cleanNull(jr.nextStringOrEmpty())
                                "releaseDate", "release_date" -> {
                                    val v = cleanNull(jr.nextStringOrEmpty())
                                    if (v.isNotBlank()) releaseDate = v
                                }
                                "rating" -> rating = cleanNull(jr.nextStringOrEmpty())
                                "category_id" -> categoryId = cleanNull(jr.nextStringOrEmpty()).ifBlank { "0" }
                                "last_modified" -> lastMod = jr.nextStringOrEmpty().toLongOrNull() ?: 0L
                                else -> jr.skipValue()
                            }
                        }
                        jr.endObject()

                        if (seriesId.isNotEmpty()) {
                            totalSeries++
                            if (!missingGeneralAdded && !knownCategoryIds.contains(categoryId)) {
                                missingGeneralAdded = true
                                knownCategoryIds.add("0")
                                onCategories(listOf(ParsedCategory("0", "General", knownCategoryIds.size)))
                            }
                            batch.add(
                                ParsedSeries(
                                    seriesId = seriesId,
                                    num = num,
                                    name = name.ifBlank { "Series $totalSeries" },
                                    cover = cover,
                                    plot = plot,
                                    cast = cast,
                                    director = director,
                                    genre = genre,
                                    releaseDate = releaseDate,
                                    rating = rating,
                                    categoryId = categoryId,
                                    lastModified = lastMod,
                                )
                            )
                            if (batch.size >= batchSize) {
                                onSeries(batch.toList())
                                batch.clear()
                            }
                        }
                    }
                    jr.endArray()
                    if (batch.isNotEmpty()) onSeries(batch)
                }
            }
            IptvResult.Success(totalSeries)
        } catch (e: Exception) {
            IptvResult.Failure(mapException(e))
        }
    }

    private suspend fun streamCategories(
        catUrl: String,
        batchSize: Int,
        knownIds: MutableSet<String>,
        onCategories: suspend (List<ParsedCategory>) -> Unit,
    ): IptvResult<Unit> {
        return try {
            val request = Request.Builder().url(catUrl).build()
            okHttpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    return IptvResult.Failure(mapHttpCode(response.code))
                }
                val body = response.body ?: return IptvResult.Success(Unit)
                JsonReader(BufferedReader(body.charStream(), 8 * 1024)).use { jr ->
                    if (jr.peek() != JsonToken.BEGIN_ARRAY) return IptvResult.Success(Unit)
                    val batch = ArrayList<ParsedCategory>(64)
                    var order = 0
                    jr.beginArray()
                    while (jr.hasNext()) {
                        if (jr.peek() != JsonToken.BEGIN_OBJECT) {
                            jr.skipValue()
                            continue
                        }
                        var id = ""
                        var name = ""
                        jr.beginObject()
                        while (jr.hasNext()) {
                            when (jr.nextName()) {
                                "category_id" -> id = jr.nextStringOrEmpty().trim()
                                "category_name" -> name = jr.nextStringOrEmpty().trim()
                                else -> jr.skipValue()
                            }
                        }
                        jr.endObject()
                        if (id.isNotEmpty() && name.isNotEmpty()) {
                            knownIds.add(id)
                            batch.add(ParsedCategory(id, name, order++))
                            if (batch.size >= batchSize) {
                                onCategories(batch.toList())
                                batch.clear()
                            }
                        }
                    }
                    jr.endArray()
                    if (batch.isNotEmpty()) onCategories(batch)
                }
            }
            IptvResult.Success(Unit)
        } catch (e: Exception) {
            IptvResult.Failure(mapException(e))
        }
    }

    suspend fun streamM3uPlaylist(
        m3uUrl: String,
        batchSize: Int = 250,
        onLiveCategories: suspend (List<ParsedCategory>) -> Unit,
        onLiveChannels: suspend (List<ParsedChannel>) -> Unit,
        onMovieCategories: suspend (List<ParsedCategory>) -> Unit,
        onMovies: suspend (List<ParsedMovie>) -> Unit,
        onSeriesCategories: suspend (List<ParsedCategory>) -> Unit,
        onSeries: suspend (List<ParsedSeries>) -> Unit,
    ): IptvResult<M3uParser.StreamStats> = withContext(Dispatchers.IO) {
        val cleaned = m3uUrl.trim()
        if (cleaned.toHttpUrlOrNull() == null) {
            return@withContext IptvResult.Failure(IptvError.M3uUrlInvalid)
        }
        try {
            val request = Request.Builder().url(cleaned).build()
            okHttpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    return@withContext IptvResult.Failure(mapHttpCode(response.code))
                }
                val body = response.body ?: return@withContext IptvResult.Failure(IptvError.InvalidResponse)
                val stats = body.charStream().use { reader ->
                    M3uParser.parseStreaming(
                        reader = reader,
                        batchSize = batchSize,
                        onLiveCategories = onLiveCategories,
                        onLiveChannels = onLiveChannels,
                        onMovieCategories = onMovieCategories,
                        onMovies = onMovies,
                        onSeriesCategories = onSeriesCategories,
                        onSeries = onSeries,
                    )
                }
                if (stats.totalCount == 0) {
                    return@withContext IptvResult.Failure(IptvError.M3uEmpty)
                }
                IptvResult.Success(stats)
            }
        } catch (e: Exception) {
            IptvResult.Failure(mapException(e))
        }
    }

    suspend fun streamM3uFromReader(
        reader: java.io.Reader,
        batchSize: Int = 250,
        onLiveCategories: suspend (List<ParsedCategory>) -> Unit,
        onLiveChannels: suspend (List<ParsedChannel>) -> Unit,
        onMovieCategories: suspend (List<ParsedCategory>) -> Unit,
        onMovies: suspend (List<ParsedMovie>) -> Unit,
        onSeriesCategories: suspend (List<ParsedCategory>) -> Unit,
        onSeries: suspend (List<ParsedSeries>) -> Unit,
    ): IptvResult<M3uParser.StreamStats> = withContext(Dispatchers.IO) {
        try {
            val stats = reader.use {
                M3uParser.parseStreaming(
                    reader = it,
                    batchSize = batchSize,
                    onLiveCategories = onLiveCategories,
                    onLiveChannels = onLiveChannels,
                    onMovieCategories = onMovieCategories,
                    onMovies = onMovies,
                    onSeriesCategories = onSeriesCategories,
                    onSeries = onSeries,
                )
            }
            if (stats.totalCount == 0) {
                IptvResult.Failure(IptvError.M3uEmpty)
            } else {
                IptvResult.Success(stats)
            }
        } catch (e: Exception) {
            IptvResult.Failure(mapException(e))
        }
    }

    suspend fun fetchMovieDetail(
        serverUrl: String,
        username: String,
        password: String,
        streamId: String,
        fallbackName: String,
        fallbackPoster: String,
        fallbackExt: String,
        fallbackRating: String,
    ): IptvResult<MovieDetailInfo> = withContext(Dispatchers.IO) {
        val url = apiUrl(serverUrl, username, password, "get_vod_info", mapOf("vod_id" to streamId))
            ?: return@withContext IptvResult.Failure(IptvError.ServerUrlInvalid)
        when (val res = executeString(url)) {
            is IptvResult.Failure -> res
            is IptvResult.Success -> parseMovieDetail(
                res.data, streamId, fallbackName, fallbackPoster, fallbackExt, fallbackRating
            )
        }
    }

    suspend fun fetchSeriesDetail(
        serverUrl: String,
        username: String,
        password: String,
        seriesId: String,
        fallbackName: String,
        fallbackCover: String,
        fallbackPlot: String,
        fallbackCast: String,
        fallbackDirector: String,
        fallbackGenre: String,
        fallbackRelease: String,
        fallbackRating: String,
    ): IptvResult<SeriesDetailInfo> = withContext(Dispatchers.IO) {
        val url = apiUrl(serverUrl, username, password, "get_series_info", mapOf("series_id" to seriesId))
            ?: return@withContext IptvResult.Failure(IptvError.ServerUrlInvalid)
        when (val res = executeString(url)) {
            is IptvResult.Failure -> res
            is IptvResult.Success -> parseSeriesDetail(
                res.data, seriesId, fallbackName, fallbackCover, fallbackPlot,
                fallbackCast, fallbackDirector, fallbackGenre, fallbackRelease, fallbackRating
            )
        }
    }

    fun buildXtreamLiveUrl(
        serverUrl: String,
        username: String,
        password: String,
        streamId: String,
        formatExt: String,
    ): String = buildSegmentUrl(serverUrl, "live", username, password, streamId, formatExt)

    fun buildXtreamMovieUrl(
        serverUrl: String,
        username: String,
        password: String,
        streamId: String,
        containerExt: String,
    ): String = buildSegmentUrl(
        serverUrl, "movie", username, password, streamId, containerExt.ifBlank { "mp4" }
    )

    fun buildXtreamSeriesUrl(
        serverUrl: String,
        username: String,
        password: String,
        episodeId: String,
        containerExt: String,
    ): String = buildSegmentUrl(
        serverUrl, "series", username, password, episodeId, containerExt.ifBlank { "mp4" }
    )

    fun buildXtreamCatchupUrl(
        serverUrl: String,
        username: String,
        password: String,
        streamId: String,
        startEpochSec: Long,
        durationMinutes: Int,
        ext: String = "ts",
    ): String {
        val base = normalizeBaseUrl(serverUrl)
        val safeDuration = durationMinutes.coerceIn(1, 360)
        val formatter = SimpleDateFormat("yyyy-MM-dd:HH-mm", Locale.US)
        val startFormatted = formatter.format(Date(startEpochSec * 1000L))
        val safeExt = ext.ifBlank { "ts" }
        val built = base.toHttpUrlOrNull()
            ?.newBuilder()
            ?.addPathSegment("timeshift")
            ?.addPathSegment(username.trim())
            ?.addPathSegment(password)
            ?.addPathSegment(safeDuration.toString())
            ?.addPathSegment(startFormatted)
            ?.addPathSegment("$streamId.$safeExt")
            ?.build()
        return built?.toString()
            ?: "$base/timeshift/$username/$password/$safeDuration/$startFormatted/$streamId.$safeExt"
    }

    suspend fun fetchShortEpg(
        serverUrl: String,
        username: String,
        password: String,
        streamId: String,
        limit: Int = 4,
    ): IptvResult<List<EpgProgram>> = withContext(Dispatchers.IO) {
        val url = apiUrl(
            serverUrl = serverUrl,
            username = username,
            password = password,
            action = "get_short_epg",
            extraParams = mapOf("stream_id" to streamId, "limit" to limit.toString()),
        ) ?: return@withContext IptvResult.Failure(IptvError.ServerUrlInvalid)
        when (val res = executeString(url)) {
            is IptvResult.Failure -> res
            is IptvResult.Success -> IptvResult.Success(parseEpgListings(res.data, onlyShort = true))
        }
    }

    suspend fun fetchFullDayEpg(
        serverUrl: String,
        username: String,
        password: String,
        streamId: String,
    ): IptvResult<List<EpgProgram>> = withContext(Dispatchers.IO) {
        val url = apiUrl(
            serverUrl = serverUrl,
            username = username,
            password = password,
            action = "get_simple_data_table",
            extraParams = mapOf("stream_id" to streamId),
        ) ?: return@withContext IptvResult.Failure(IptvError.ServerUrlInvalid)
        when (val res = executeString(url)) {
            is IptvResult.Failure -> res
            is IptvResult.Success -> IptvResult.Success(parseEpgListings(res.data, onlyShort = false))
        }
    }

    private fun parseEpgListings(raw: String, onlyShort: Boolean): List<EpgProgram> {
        return try {
            val root = JSONObject(raw)
            val arr = root.optJSONArray("epg_listings") ?: return emptyList()
            val nowSec = System.currentTimeMillis() / 1000L
            val minStart = nowSec - 3L * 86_400L
            val maxStart = nowSec + 2L * 86_400L
            val result = ArrayList<EpgProgram>(arr.length().coerceAtMost(80))
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val title = decodeEpgText(obj.optString("title", "")).trim()
                if (title.isBlank()) continue
                val desc = decodeEpgText(obj.optString("description", "")).trim()
                val startSec = obj.optString("start_timestamp", "").toLongOrNull()
                    ?: parseEpgDate(obj.optString("start", ""))
                val endSec = obj.optString("stop_timestamp", "").toLongOrNull()
                    ?: parseEpgDate(obj.optString("end", ""))
                if (startSec <= 0L || endSec <= startSec) continue
                if (!onlyShort && (endSec < minStart || startSec > maxStart)) continue
                val hasArchive = obj.optString("has_archive", "0") == "1"
                result.add(
                    EpgProgram(
                        title = title,
                        description = desc,
                        startEpochSec = startSec,
                        endEpochSec = endSec,
                        hasArchive = hasArchive,
                    )
                )
            }
            result.sortedBy { it.startEpochSec }.let { list ->
                if (onlyShort) list.filter { it.endEpochSec > nowSec }.take(4)
                else list.take(80)
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun decodeEpgText(raw: String): String {
        val cleaned = cleanNull(raw)
        if (cleaned.isBlank()) return ""
        return try {
            val bytes = Base64.decode(cleaned, Base64.DEFAULT)
            val decoded = String(bytes, Charsets.UTF_8)
            // Keep decoded only if it looks like valid readable text (no excessive replacement chars)
            if (decoded.isNotBlank() && decoded.count { it == '\uFFFD' } * 4 < decoded.length) {
                decoded
            } else {
                cleaned
            }
        } catch (_: Exception) {
            cleaned
        }
    }

    private fun parseEpgDate(raw: String): Long {
        val cleaned = cleanNull(raw)
        if (cleaned.isBlank()) return 0L
        return try {
            val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).apply {
                timeZone = TimeZone.getDefault()
            }
            (sdf.parse(cleaned)?.time ?: 0L) / 1000L
        } catch (_: Exception) {
            0L
        }
    }

    private fun buildSegmentUrl(
        serverUrl: String,
        kind: String,
        username: String,
        password: String,
        id: String,
        ext: String,
    ): String {
        val base = normalizeBaseUrl(serverUrl)
        val built = base.toHttpUrlOrNull()
            ?.newBuilder()
            ?.addPathSegment(kind)
            ?.addPathSegment(username.trim())
            ?.addPathSegment(password)
            ?.addPathSegment("$id.$ext")
            ?.build()
        return built?.toString() ?: "$base/$kind/$username/$password/$id.$ext"
    }

    private fun executeString(url: String): IptvResult<String> {
        return try {
            val request = Request.Builder().url(url).build()
            okHttpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    return IptvResult.Failure(mapHttpCode(response.code))
                }
                val text = response.body?.string().orEmpty()
                if (text.isBlank()) {
                    IptvResult.Failure(IptvError.InvalidResponse)
                } else {
                    IptvResult.Success(text)
                }
            }
        } catch (e: Exception) {
            IptvResult.Failure(mapException(e))
        }
    }

    private fun JsonReader.nextStringOrEmpty(): String = when (peek()) {
        JsonToken.STRING -> nextString()
        JsonToken.NUMBER -> nextString()
        JsonToken.BOOLEAN -> nextBoolean().toString()
        JsonToken.NULL -> {
            nextNull()
            ""
        }
        else -> {
            skipValue()
            ""
        }
    }

    private fun parseXtreamAuthResponse(raw: String): IptvResult<XtreamAccountInfo> {
        return try {
            val json = JSONObject(raw)
            val userInfo = json.optJSONObject("user_info")
                ?: return IptvResult.Failure(IptvError.InvalidResponse)

            val authValue = userInfo.optString("auth", "0")
            if (authValue != "1" && !authValue.equals("true", ignoreCase = true)) {
                return IptvResult.Failure(IptvError.AuthFailed)
            }

            val status = userInfo.optString("status", "Active").ifBlank { "Active" }
            val expRaw = userInfo.optString("exp_date", "")
            val expEpoch = if (expRaw.isBlank() || expRaw.equals("null", ignoreCase = true) || expRaw == "0") {
                null
            } else {
                expRaw.toLongOrNull()
            }

            val isExpired = expEpoch != null && (System.currentTimeMillis() / 1000L) > expEpoch
            if (status.equals("Expired", ignoreCase = true) || isExpired) {
                return IptvResult.Failure(IptvError.AccountExpired)
            }
            if (!status.equals("Active", ignoreCase = true)) {
                return IptvResult.Failure(IptvError.AccountInactive(status))
            }

            val activeConns = userInfo.optString("active_cons", "0").toIntOrNull() ?: 0
            val maxConns = userInfo.optString("max_connections", "1").toIntOrNull() ?: 1
            val serverInfo = json.optJSONObject("server_info")
            val protocol = serverInfo?.optString("server_protocol", "http").orEmpty().ifBlank { "http" }
            val formats = mutableListOf<String>()
            val formatsArr = userInfo.optJSONArray("allowed_output_formats")
            if (formatsArr != null) {
                for (i in 0 until formatsArr.length()) {
                    formatsArr.optString(i).takeIf { it.isNotBlank() }?.let(formats::add)
                }
            }

            IptvResult.Success(
                XtreamAccountInfo(
                    status = status,
                    expDateEpochSeconds = expEpoch,
                    activeConnections = activeConns,
                    maxConnections = maxConns,
                    serverProtocol = protocol,
                    allowedOutputFormats = formats,
                )
            )
        } catch (_: Exception) {
            IptvResult.Failure(IptvError.InvalidResponse)
        }
    }

    private fun parseMovieDetail(
        raw: String,
        streamId: String,
        fallbackName: String,
        fallbackPoster: String,
        fallbackExt: String,
        fallbackRating: String,
    ): IptvResult<MovieDetailInfo> {
        return try {
            val root = JSONObject(raw)
            val info = root.optJSONObject("info")
            val movieData = root.optJSONObject("movie_data")
            val backdrop = extractFirstBackdrop(info)
            IptvResult.Success(
                MovieDetailInfo(
                    streamId = streamId,
                    name = cleanNull(movieData?.optString("name", "")).ifBlank {
                        cleanNull(info?.optString("name", "")).ifBlank { fallbackName }
                    },
                    plot = cleanNull(info?.optString("plot", "")).ifBlank {
                        cleanNull(info?.optString("description", ""))
                    },
                    cast = cleanNull(info?.optString("cast", "")).ifBlank {
                        cleanNull(info?.optString("actors", ""))
                    },
                    director = cleanNull(info?.optString("director", "")),
                    genre = cleanNull(info?.optString("genre", "")),
                    releaseDate = cleanNull(info?.optString("releasedate", "")).ifBlank {
                        cleanNull(info?.optString("release_date", ""))
                    },
                    duration = cleanNull(info?.optString("duration", "")),
                    rating = cleanNull(info?.optString("rating", "")).ifBlank { fallbackRating },
                    posterUrl = cleanNull(info?.optString("movie_image", "")).ifBlank {
                        cleanNull(info?.optString("cover_big", "")).ifBlank { fallbackPoster }
                    },
                    backdropUrl = backdrop.ifBlank { fallbackPoster },
                    containerExtension = cleanNull(movieData?.optString("container_extension", "")).ifBlank { fallbackExt },
                    country = cleanNull(info?.optString("country", "")),
                    trailer = extractTrailer(info, movieData),
                )
            )
        } catch (_: Exception) {
            IptvResult.Failure(IptvError.InvalidResponse)
        }
    }

    private fun parseSeriesDetail(
        raw: String,
        seriesId: String,
        fallbackName: String,
        fallbackCover: String,
        fallbackPlot: String,
        fallbackCast: String,
        fallbackDirector: String,
        fallbackGenre: String,
        fallbackRelease: String,
        fallbackRating: String,
    ): IptvResult<SeriesDetailInfo> {
        return try {
            val root = JSONObject(raw)
            val info = root.optJSONObject("info")
            val episodesObj = root.optJSONObject("episodes")
            val episodesMap = LinkedHashMap<Int, List<EpisodeItem>>()

            if (episodesObj != null) {
                val keys = episodesObj.keys().asSequence().toList()
                    .sortedBy { it.toIntOrNull() ?: Int.MAX_VALUE }
                for (seasonKey in keys) {
                    val seasonNum = seasonKey.toIntOrNull() ?: continue
                    val epArr = episodesObj.optJSONArray(seasonKey) ?: continue
                    val epList = ArrayList<EpisodeItem>(epArr.length())
                    for (i in 0 until epArr.length()) {
                        val epObj = epArr.optJSONObject(i) ?: continue
                        val epId = cleanNull(epObj.optString("id", ""))
                        if (epId.isBlank()) continue
                        val epNum = epObj.optString("episode_num", "${i + 1}").toIntOrNull() ?: (i + 1)
                        val epInfo = epObj.optJSONObject("info")
                        val title = cleanNull(epObj.optString("title", "")).ifBlank { "Episode $epNum" }
                        val ext = cleanNull(epObj.optString("container_extension", "mp4")).ifBlank { "mp4" }
                        val plot = cleanNull(epInfo?.optString("plot", ""))
                        val duration = cleanNull(epInfo?.optString("duration", ""))
                        val cover = cleanNull(epInfo?.optString("movie_image", "")).ifBlank { fallbackCover }
                        epList.add(
                            EpisodeItem(
                                episodeId = epId,
                                seasonNumber = seasonNum,
                                episodeNumber = epNum,
                                title = title,
                                plot = plot,
                                duration = duration,
                                coverUrl = cover,
                                containerExtension = ext,
                            )
                        )
                    }
                    if (epList.isNotEmpty()) {
                        episodesMap[seasonNum] = epList.sortedBy { it.episodeNumber }
                    }
                }
            }

            val coverUrl = cleanNull(info?.optString("cover", "")).ifBlank { fallbackCover }
            val backdrop = extractFirstBackdrop(info).ifBlank { coverUrl }

            IptvResult.Success(
                SeriesDetailInfo(
                    seriesId = seriesId,
                    name = cleanNull(info?.optString("name", "")).ifBlank { fallbackName },
                    plot = cleanNull(info?.optString("plot", "")).ifBlank { fallbackPlot },
                    cast = cleanNull(info?.optString("cast", "")).ifBlank { fallbackCast },
                    director = cleanNull(info?.optString("director", "")).ifBlank { fallbackDirector },
                    genre = cleanNull(info?.optString("genre", "")).ifBlank { fallbackGenre },
                    releaseDate = cleanNull(info?.optString("releaseDate", "")).ifBlank {
                        cleanNull(info?.optString("release_date", "")).ifBlank { fallbackRelease }
                    },
                    rating = cleanNull(info?.optString("rating", "")).ifBlank { fallbackRating },
                    coverUrl = coverUrl,
                    backdropUrl = backdrop,
                    seasons = episodesMap.keys.sorted(),
                    episodesBySeason = episodesMap,
                    trailer = extractTrailer(info, root),
                )
            )
        } catch (_: Exception) {
            IptvResult.Failure(IptvError.InvalidResponse)
        }
    }

    private fun extractFirstBackdrop(info: JSONObject?): String {
        if (info == null) return ""
        val arr = info.optJSONArray("backdrop_path")
        if (arr != null && arr.length() > 0) {
            val first = cleanNull(arr.optString(0, ""))
            if (first.isNotBlank()) return first
        }
        return cleanNull(info.optString("backdrop_path", ""))
    }

    private fun extractTrailer(primary: JSONObject?, secondary: JSONObject? = null): String {
        val keys = listOf(
            "youtube_trailer",
            "trailer",
            "trailer_url",
            "trailer_link",
            "trailer_youtube",
            "yt_trailer",
            "yt_id",
            "youtube",
            "trailers",
        )
        for (obj in listOfNotNull(primary, secondary)) {
            for (key in keys) {
                val arr = obj.optJSONArray(key)
                if (arr != null && arr.length() > 0) {
                    for (i in 0 until arr.length()) {
                        val value = cleanNull(arr.optString(i, ""))
                        if (value.isNotBlank() && value != "0" &&
                            !value.equals("n/a", ignoreCase = true) &&
                            !value.equals("none", ignoreCase = true)
                        ) {
                            return value
                        }
                    }
                    continue
                }
                val value = cleanNull(obj.optString(key, ""))
                if (value.isNotBlank() && value != "0" &&
                    !value.equals("n/a", ignoreCase = true) &&
                    !value.equals("none", ignoreCase = true)
                ) {
                    return value
                }
            }
        }
        return ""
    }

    private fun cleanNull(raw: String?): String {
        val v = raw?.trim().orEmpty()
        return if (v.equals("null", ignoreCase = true) || v.equals("false", ignoreCase = true)) "" else v
    }

    suspend fun measureDownloadSpeed(targetUrl: String? = null): IptvResult<NetworkSpeedSample> =
        withContext(Dispatchers.IO) {
            val probeUrl = targetUrl?.trim()?.takeIf { it.toHttpUrlOrNull() != null }
                ?: "https://speed.cloudflare.com/__down?bytes=524288"
            try {
                val t0 = System.nanoTime()
                val req = Request.Builder().url(probeUrl).build()
                okHttpClient.newCall(req).execute().use { response ->
                    val latencyMs = ((System.nanoTime() - t0) / 1_000_000L).coerceAtLeast(1L)
                    if (!response.isSuccessful) {
                        return@withContext IptvResult.Failure(mapHttpCode(response.code))
                    }
                    val stream = response.body?.byteStream()
                        ?: return@withContext IptvResult.Failure(IptvError.InvalidResponse)
                    val buffer = ByteArray(16 * 1024)
                    var totalRead = 0L
                    val maxBytes = 512L * 1024L
                    val downloadStart = System.nanoTime()
                    while (totalRead < maxBytes) {
                        val read = stream.read(buffer)
                        if (read <= 0) break
                        totalRead += read
                    }
                    val elapsedSec = ((System.nanoTime() - downloadStart) / 1_000_000_000.0)
                        .coerceAtLeast(0.001)
                    val mbps = (totalRead * 8.0 / 1_000_000.0) / elapsedSec
                    val sample = NetworkSpeedSample(
                        latencyMs = latencyMs,
                        speedMbps = mbps,
                        bytesRead = totalRead,
                        retriesCount = totalRetries,
                        measuredAtMs = System.currentTimeMillis(),
                    )
                    lastSpeedSample = sample
                    IptvResult.Success(sample)
                }
            } catch (e: Exception) {
                IptvResult.Failure(mapException(e))
            }
        }

    private fun mapHttpCode(code: Int): IptvError = when (code) {
        401, 403 -> IptvError.AuthFailed
        404 -> IptvError.NotFound
        429 -> IptvError.TooManyRequests
        in 500..599 -> IptvError.ServerError(code)
        else -> IptvError.HttpError(code)
    }

    private fun mapException(e: Exception): IptvError = when (e) {
        is SocketTimeoutException -> IptvError.Timeout
        is SSLException -> IptvError.SslError
        is UnknownHostException -> IptvError.NoInternet
        is ConnectException -> IptvError.NetworkUnreachable
        is IOException -> IptvError.NetworkUnreachable
        else -> IptvError.Generic(e.localizedMessage ?: "Unknown error")
    }
}
