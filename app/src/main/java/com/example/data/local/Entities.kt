package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "accounts")
data class AccountEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val profileName: String,
    val providerType: String, // "XTREAM" or "M3U"
    val serverUrl: String,
    val usernameEncrypted: String,
    val passwordEncrypted: String,
    val m3uUrlEncrypted: String,
    val status: String,
    val expDateEpochSeconds: Long?,
    val activeConnections: Int,
    val maxConnections: Int,
    val isRemembered: Boolean,
    val isAutoLogin: Boolean,
    val lastSyncedAt: Long,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "live_categories",
    primaryKeys = ["accountId", "categoryId"],
    indices = [
        Index(value = ["accountId", "sortOrder", "name"]),
    ]
)
data class LiveCategoryEntity(
    val accountId: Long,
    val categoryId: String,
    val name: String,
    val sortOrder: Int,
    val syncStamp: Long = 0L,
)

@Entity(
    tableName = "live_channels",
    primaryKeys = ["accountId", "streamId"],
    indices = [
        Index(value = ["accountId", "categoryId"]),
        Index(value = ["accountId", "isFavorite"]),
        Index(value = ["accountId", "lastWatchedAt"]),
        Index(value = ["accountId", "num"]),
        Index(value = ["accountId", "name"]),
        Index(value = ["accountId", "categoryId", "num"]),
    ]
)
data class LiveChannelEntity(
    val accountId: Long,
    val streamId: String,
    val num: Int,
    val name: String,
    val streamIcon: String,
    val epgChannelId: String,
    val categoryId: String,
    val directStreamUrl: String,
    val isFavorite: Boolean = false,
    val lastWatchedAt: Long = 0L,
    val tvArchive: Boolean = false,
    val syncStamp: Long = 0L,
)

@Entity(
    tableName = "movie_categories",
    primaryKeys = ["accountId", "categoryId"],
    indices = [
        Index(value = ["accountId", "sortOrder", "name"]),
    ]
)
data class MovieCategoryEntity(
    val accountId: Long,
    val categoryId: String,
    val name: String,
    val sortOrder: Int,
    val syncStamp: Long = 0L,
)

@Entity(
    tableName = "movies",
    primaryKeys = ["accountId", "streamId"],
    indices = [
        Index(value = ["accountId", "categoryId"]),
        Index(value = ["accountId", "isFavorite"]),
        Index(value = ["accountId", "lastWatchedAt"]),
        Index(value = ["accountId", "name"]),
        Index(value = ["accountId", "num"]),
        Index(value = ["accountId", "addedAt"]),
    ]
)
data class MovieEntity(
    val accountId: Long,
    val streamId: String,
    val num: Int,
    val name: String,
    val streamIcon: String,
    val categoryId: String,
    val containerExtension: String,
    val rating: String,
    val addedAt: Long = 0L,
    val directStreamUrl: String = "",
    val isFavorite: Boolean = false,
    val lastWatchedAt: Long = 0L,
    val resumePositionMs: Long = 0L,
    val durationMs: Long = 0L,
    val syncStamp: Long = 0L,
)

@Entity(
    tableName = "series_categories",
    primaryKeys = ["accountId", "categoryId"],
    indices = [
        Index(value = ["accountId", "sortOrder", "name"]),
    ]
)
data class SeriesCategoryEntity(
    val accountId: Long,
    val categoryId: String,
    val name: String,
    val sortOrder: Int,
    val syncStamp: Long = 0L,
)

@Entity(
    tableName = "series",
    primaryKeys = ["accountId", "seriesId"],
    indices = [
        Index(value = ["accountId", "categoryId"]),
        Index(value = ["accountId", "isFavorite"]),
        Index(value = ["accountId", "lastWatchedAt"]),
        Index(value = ["accountId", "name"]),
        Index(value = ["accountId", "num"]),
        Index(value = ["accountId", "lastModified"]),
    ]
)
data class SeriesEntity(
    val accountId: Long,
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
    val lastModified: Long = 0L,
    val isFavorite: Boolean = false,
    val lastWatchedAt: Long = 0L,
    val syncStamp: Long = 0L,
)

@Entity(
    tableName = "episode_progress",
    primaryKeys = ["accountId", "episodeId"],
    indices = [
        Index(value = ["accountId", "seriesId"]),
        Index(value = ["accountId", "lastWatchedAt"]),
    ]
)
data class EpisodeProgressEntity(
    val accountId: Long,
    val seriesId: String,
    val seriesName: String,
    val seriesCover: String,
    val episodeId: String,
    val seasonNumber: Int,
    val episodeNumber: Int,
    val episodeTitle: String,
    val containerExtension: String,
    val resumePositionMs: Long,
    val durationMs: Long,
    val lastWatchedAt: Long,
)
