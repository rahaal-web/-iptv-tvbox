package com.example.data.model

enum class ProviderType {
    XTREAM, M3U;

    companion object {
        fun fromString(value: String): ProviderType =
            if (value.equals("M3U", ignoreCase = true)) M3U else XTREAM
    }
}

sealed interface IptvError {
    data object ProfileNameEmpty : IptvError
    data object ServerUrlEmpty : IptvError
    data object ServerUrlInvalid : IptvError
    data object UsernameEmpty : IptvError
    data object PasswordEmpty : IptvError
    data object M3uUrlEmpty : IptvError
    data object M3uUrlInvalid : IptvError
    data object AuthFailed : IptvError
    data object AccountExpired : IptvError
    data class AccountInactive(val status: String) : IptvError
    data object NoInternet : IptvError
    data object NetworkUnreachable : IptvError
    data object Timeout : IptvError
    data object SslError : IptvError
    data object InvalidResponse : IptvError
    data object M3uEmpty : IptvError
    data object NotFound : IptvError
    data object TooManyRequests : IptvError
    data class ServerError(val code: Int) : IptvError
    data class HttpError(val code: Int) : IptvError
    data class Generic(val message: String) : IptvError
}

sealed interface IptvResult<out T> {
    data class Success<T>(val data: T) : IptvResult<T>
    data class Failure(val error: IptvError) : IptvResult<Nothing>
}

data class XtreamAccountInfo(
    val status: String,
    val expDateEpochSeconds: Long?,
    val activeConnections: Int,
    val maxConnections: Int,
    val serverProtocol: String,
    val allowedOutputFormats: List<String>,
)

data class ParsedCategory(
    val categoryId: String,
    val name: String,
    val sortOrder: Int,
)

data class ParsedChannel(
    val streamId: String,
    val num: Int,
    val name: String,
    val streamIcon: String,
    val epgChannelId: String,
    val categoryId: String,
    val directStreamUrl: String,
    val tvArchive: Boolean,
    val tvArchiveDuration: Int = 0,
)

data class ParsedMovie(
    val streamId: String,
    val num: Int,
    val name: String,
    val streamIcon: String,
    val categoryId: String,
    val containerExtension: String,
    val rating: String,
    val addedAt: Long,
    val directStreamUrl: String,
)

data class ParsedSeries(
    val seriesId: String,
    val num: Int,
    val name: String,
    val cover: String,
    val plot: String,
    val cast: String,
    val director: String,
    val genre: String,
    val releaseDate: String,
    val rating: String,
    val categoryId: String,
    val lastModified: Long,
)

data class ParsedPlaylist(
    val categories: List<ParsedCategory>,
    val channels: List<ParsedChannel>,
    val movieCategories: List<ParsedCategory> = emptyList(),
    val movies: List<ParsedMovie> = emptyList(),
    val seriesCategories: List<ParsedCategory> = emptyList(),
    val series: List<ParsedSeries> = emptyList(),
)

data class MovieDetailInfo(
    val streamId: String,
    val name: String,
    val plot: String,
    val cast: String,
    val director: String,
    val genre: String,
    val releaseDate: String,
    val duration: String,
    val rating: String,
    val posterUrl: String,
    val backdropUrl: String,
    val containerExtension: String,
    val country: String = "",
    val trailer: String = "",
)

data class EpisodeItem(
    val episodeId: String,
    val seasonNumber: Int,
    val episodeNumber: Int,
    val title: String,
    val plot: String,
    val duration: String,
    val coverUrl: String,
    val containerExtension: String,
    val resumePositionMs: Long = 0L,
    val durationMs: Long = 0L,
)

data class SeriesDetailInfo(
    val seriesId: String,
    val name: String,
    val plot: String,
    val cast: String,
    val director: String,
    val genre: String,
    val releaseDate: String,
    val rating: String,
    val coverUrl: String,
    val backdropUrl: String,
    val seasons: List<Int>,
    val episodesBySeason: Map<Int, List<EpisodeItem>>,
    val trailer: String = "",
)

data class AccountProfile(
    val id: Long,
    val profileName: String,
    val providerType: ProviderType,
    val serverUrl: String,
    val status: String,
    val expDateEpochSeconds: Long?,
    val activeConnections: Int,
    val maxConnections: Int,
    val isRemembered: Boolean,
    val isAutoLogin: Boolean,
    val lastSyncedAt: Long,
    val createdAt: Long,
) {
    val isExpired: Boolean
        get() {
            val exp = expDateEpochSeconds ?: return false
            if (exp <= 0L) return false
            return (System.currentTimeMillis() / 1000L) > exp
        }
}

data class DecryptedCredentials(
    val username: String,
    val password: String,
    val m3uUrl: String,
)

data class EpgProgram(
    val title: String,
    val description: String,
    val startEpochSec: Long,
    val endEpochSec: Long,
    val hasArchive: Boolean = false,
) {
    val durationMinutes: Int
        get() = (((endEpochSec - startEpochSec) / 60L).toInt()).coerceAtLeast(1)

    fun isNow(nowEpochSec: Long = System.currentTimeMillis() / 1000L): Boolean =
        nowEpochSec in startEpochSec until endEpochSec

    fun isPast(nowEpochSec: Long = System.currentTimeMillis() / 1000L): Boolean =
        endEpochSec in 1L..nowEpochSec

    fun isUpcoming(nowEpochSec: Long = System.currentTimeMillis() / 1000L): Boolean =
        startEpochSec > nowEpochSec

    fun progressFraction(nowEpochSec: Long = System.currentTimeMillis() / 1000L): Float {
        val span = (endEpochSec - startEpochSec).coerceAtLeast(1L)
        return ((nowEpochSec - startEpochSec).toFloat() / span.toFloat()).coerceIn(0f, 1f)
    }

    fun canCatchup(
        archiveSupported: Boolean,
        archiveDurationDays: Int,
        nowEpochSec: Long = System.currentTimeMillis() / 1000L,
    ): Boolean {
        if (!archiveSupported) return false
        if (!isPast(nowEpochSec)) return false
        if (startEpochSec <= 0L) return false
        if (archiveDurationDays > 0) {
            val cutoff = nowEpochSec - archiveDurationDays.toLong() * 86_400L
            if (startEpochSec < cutoff) return false
        }
        return true
    }
}

