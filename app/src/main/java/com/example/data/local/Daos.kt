package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface AccountDao {
    @Query("SELECT * FROM accounts ORDER BY createdAt DESC")
    fun observeAccounts(): Flow<List<AccountEntity>>

    @Query("SELECT * FROM accounts WHERE id = :id LIMIT 1")
    suspend fun getAccountById(id: Long): AccountEntity?

    @Query("SELECT * FROM accounts WHERE id = :id LIMIT 1")
    fun observeAccountById(id: Long): Flow<AccountEntity?>

    @Query("SELECT * FROM accounts WHERE isAutoLogin = 1 ORDER BY lastSyncedAt DESC LIMIT 1")
    suspend fun getAutoLoginAccount(): AccountEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(account: AccountEntity): Long

    @Update
    suspend fun update(account: AccountEntity)

    @Query("UPDATE accounts SET isAutoLogin = 0 WHERE id != :activeId")
    suspend fun clearOtherAutoLogins(activeId: Long)

    @Query("UPDATE accounts SET isAutoLogin = :enabled WHERE id = :id")
    suspend fun setAutoLogin(id: Long, enabled: Boolean)

    @Query("UPDATE accounts SET status = :status, expDateEpochSeconds = :expDate, activeConnections = :activeConns, maxConnections = :maxConns, lastSyncedAt = :syncedAt WHERE id = :id")
    suspend fun updateAccountMeta(
        id: Long,
        status: String,
        expDate: Long?,
        activeConns: Int,
        maxConns: Int,
        syncedAt: Long,
    )

    @Query("DELETE FROM accounts WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface LiveDao {
    @Query("SELECT * FROM live_categories WHERE accountId = :accountId ORDER BY sortOrder ASC, name ASC")
    fun observeCategories(accountId: Long): Flow<List<LiveCategoryEntity>>

    @Query("SELECT * FROM live_categories WHERE accountId = :accountId ORDER BY sortOrder ASC, name ASC LIMIT :limit OFFSET :offset")
    suspend fun getCategoriesPage(accountId: Long, limit: Int, offset: Int): List<LiveCategoryEntity>

    @Query("SELECT name FROM live_categories WHERE accountId = :accountId AND categoryId = :categoryId LIMIT 1")
    suspend fun getCategoryName(accountId: Long, categoryId: String): String?

    @Query("SELECT * FROM live_channels WHERE accountId = :accountId ORDER BY num ASC, name ASC LIMIT :limit OFFSET :offset")
    suspend fun getChannelsPageAll(accountId: Long, limit: Int, offset: Int): List<LiveChannelEntity>

    @Query("SELECT * FROM live_channels WHERE accountId = :accountId AND categoryId = :categoryId ORDER BY num ASC, name ASC LIMIT :limit OFFSET :offset")
    suspend fun getChannelsPageByCategory(accountId: Long, categoryId: String, limit: Int, offset: Int): List<LiveChannelEntity>

    @Query("SELECT * FROM live_channels WHERE accountId = :accountId AND isFavorite = 1 ORDER BY favOrder ASC, num ASC, name ASC LIMIT :limit OFFSET :offset")
    suspend fun getChannelsPageFavorites(accountId: Long, limit: Int, offset: Int): List<LiveChannelEntity>

    @Query("SELECT * FROM live_channels WHERE accountId = :accountId AND isFavorite = 1 AND favGroup = :favGroup ORDER BY favOrder ASC, num ASC, name ASC LIMIT :limit OFFSET :offset")
    suspend fun getChannelsPageFavoritesByGroup(accountId: Long, favGroup: String, limit: Int, offset: Int): List<LiveChannelEntity>

    @Query("SELECT * FROM live_channels WHERE accountId = :accountId AND lastWatchedAt > 0 ORDER BY lastWatchedAt DESC LIMIT :limit OFFSET :offset")
    suspend fun getChannelsPageRecent(accountId: Long, limit: Int, offset: Int): List<LiveChannelEntity>

    @Query("SELECT * FROM live_channels WHERE accountId = :accountId AND (searchName LIKE '%' || :query || '%' OR name LIKE '%' || :rawQuery || '%') ORDER BY num ASC, name ASC LIMIT :limit OFFSET :offset")
    suspend fun getChannelsPageSearch(accountId: Long, query: String, rawQuery: String, limit: Int, offset: Int): List<LiveChannelEntity>

    @Query("SELECT COUNT(*) FROM live_channels WHERE accountId = :accountId AND categoryId = :categoryId")
    suspend fun countChannelsByCategory(accountId: Long, categoryId: String): Int

    @Query("SELECT COUNT(*) FROM live_channels WHERE accountId = :accountId AND isFavorite = 1 AND favGroup = :favGroup")
    suspend fun countFavoritesByGroup(accountId: Long, favGroup: String): Int

    @Query("SELECT COUNT(*) FROM live_channels WHERE accountId = :accountId AND lastWatchedAt > 0")
    suspend fun countRecentChannels(accountId: Long): Int

    @Query("SELECT COUNT(*) FROM live_channels WHERE accountId = :accountId AND (searchName LIKE '%' || :query || '%' OR name LIKE '%' || :rawQuery || '%')")
    suspend fun countSearchChannels(accountId: Long, query: String, rawQuery: String): Int

    @Query("SELECT * FROM live_channels WHERE accountId = :accountId AND isFavorite = 1 ORDER BY favOrder ASC, num ASC, name ASC LIMIT 24")
    fun observeFavoritesPreview(accountId: Long): Flow<List<LiveChannelEntity>>

    @Query("SELECT * FROM live_channels WHERE accountId = :accountId AND isFavorite = 1 ORDER BY favOrder ASC, num ASC, name ASC")
    suspend fun getAllFavoritesOrdered(accountId: Long): List<LiveChannelEntity>

    @Query("SELECT DISTINCT favGroup FROM live_channels WHERE accountId = :accountId AND isFavorite = 1 AND favGroup != '' ORDER BY favGroup ASC")
    suspend fun getDistinctFavoriteGroups(accountId: Long): List<String>

    @Query("SELECT * FROM live_channels WHERE accountId = :accountId AND lastWatchedAt > 0 ORDER BY lastWatchedAt DESC LIMIT 20")
    fun observeRecent(accountId: Long): Flow<List<LiveChannelEntity>>

    @Query("SELECT * FROM live_channels WHERE accountId = :accountId AND num = :num LIMIT 1")
    suspend fun getChannelByNumber(accountId: Long, num: Int): LiveChannelEntity?

    @Query("SELECT * FROM live_channels WHERE accountId = :accountId AND streamId = :streamId LIMIT 1")
    suspend fun getChannelById(accountId: Long, streamId: String): LiveChannelEntity?

    @Query("SELECT * FROM live_channels WHERE accountId = :accountId AND num > :currentNum ORDER BY num ASC LIMIT 1")
    suspend fun getNextChannelAll(accountId: Long, currentNum: Int): LiveChannelEntity?

    @Query("SELECT * FROM live_channels WHERE accountId = :accountId AND num < :currentNum ORDER BY num DESC LIMIT 1")
    suspend fun getPrevChannelAll(accountId: Long, currentNum: Int): LiveChannelEntity?

    @Query("SELECT * FROM live_channels WHERE accountId = :accountId ORDER BY num ASC LIMIT 1")
    suspend fun getFirstChannelAll(accountId: Long): LiveChannelEntity?

    @Query("SELECT * FROM live_channels WHERE accountId = :accountId ORDER BY num DESC LIMIT 1")
    suspend fun getLastChannelAll(accountId: Long): LiveChannelEntity?

    @Query("SELECT * FROM live_channels WHERE accountId = :accountId AND categoryId = :categoryId AND num > :currentNum ORDER BY num ASC LIMIT 1")
    suspend fun getNextChannelInCategory(accountId: Long, categoryId: String, currentNum: Int): LiveChannelEntity?

    @Query("SELECT * FROM live_channels WHERE accountId = :accountId AND categoryId = :categoryId AND num < :currentNum ORDER BY num DESC LIMIT 1")
    suspend fun getPrevChannelInCategory(accountId: Long, categoryId: String, currentNum: Int): LiveChannelEntity?

    @Query("SELECT * FROM live_channels WHERE accountId = :accountId AND categoryId = :categoryId ORDER BY num ASC LIMIT 1")
    suspend fun getFirstChannelInCategory(accountId: Long, categoryId: String): LiveChannelEntity?

    @Query("SELECT * FROM live_channels WHERE accountId = :accountId AND categoryId = :categoryId ORDER BY num DESC LIMIT 1")
    suspend fun getLastChannelInCategory(accountId: Long, categoryId: String): LiveChannelEntity?

    @Query("SELECT COUNT(*) FROM live_channels WHERE accountId = :accountId")
    fun observeChannelCount(accountId: Long): Flow<Int>

    @Query("SELECT COUNT(*) FROM live_categories WHERE accountId = :accountId")
    fun observeCategoryCount(accountId: Long): Flow<Int>

    @Query("SELECT COUNT(*) FROM live_channels WHERE accountId = :accountId AND isFavorite = 1")
    fun observeFavoriteCount(accountId: Long): Flow<Int>

    @Query("SELECT streamId, favGroup, favOrder FROM live_channels WHERE accountId = :accountId AND isFavorite = 1")
    suspend fun getFavoriteMeta(accountId: Long): List<FavoriteMetaEntry>

    @Query("SELECT streamId, lastWatchedAt FROM live_channels WHERE accountId = :accountId AND lastWatchedAt > 0")
    suspend fun getRecentEntries(accountId: Long): List<RecentEntry>

    @Query("UPDATE live_channels SET isFavorite = :favorite WHERE accountId = :accountId AND streamId = :streamId")
    suspend fun setFavorite(accountId: Long, streamId: String, favorite: Boolean)

    @Query("UPDATE live_channels SET isFavorite = :favorite, favOrder = :favOrder WHERE accountId = :accountId AND streamId = :streamId")
    suspend fun setFavoriteWithOrder(accountId: Long, streamId: String, favorite: Boolean, favOrder: Int)

    @Query("SELECT COALESCE(MAX(favOrder), 0) FROM live_channels WHERE accountId = :accountId AND isFavorite = 1")
    suspend fun getMaxFavoriteOrder(accountId: Long): Int

    @Query("UPDATE live_channels SET favGroup = :favGroup WHERE accountId = :accountId AND streamId = :streamId")
    suspend fun setFavoriteGroup(accountId: Long, streamId: String, favGroup: String)

    @Query("UPDATE live_channels SET favGroup = '' WHERE accountId = :accountId AND favGroup = :favGroup")
    suspend fun clearFavoriteGroup(accountId: Long, favGroup: String)

    @Query("UPDATE live_channels SET favOrder = :favOrder WHERE accountId = :accountId AND streamId = :streamId")
    suspend fun setFavoriteOrder(accountId: Long, streamId: String, favOrder: Int)

    @Query("UPDATE live_channels SET lastWatchedAt = :timestamp WHERE accountId = :accountId AND streamId = :streamId")
    suspend fun markWatched(accountId: Long, streamId: String, timestamp: Long)

    @Query("SELECT streamId, name FROM live_channels WHERE accountId = :accountId AND searchName = '' LIMIT :limit")
    suspend fun getChannelsMissingSearchName(accountId: Long, limit: Int): List<SearchNameBackfillEntry>

    @Query("UPDATE live_channels SET searchName = :searchName WHERE accountId = :accountId AND streamId = :streamId")
    suspend fun updateSearchName(accountId: Long, streamId: String, searchName: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCategories(categories: List<LiveCategoryEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChannels(channels: List<LiveChannelEntity>)

    @Query("DELETE FROM live_categories WHERE accountId = :accountId AND syncStamp != :syncStamp")
    suspend fun deleteStaleCategories(accountId: Long, syncStamp: Long)

    @Query("DELETE FROM live_channels WHERE accountId = :accountId AND syncStamp != :syncStamp")
    suspend fun deleteStaleChannels(accountId: Long, syncStamp: Long)

    @Query("DELETE FROM live_categories WHERE accountId = :accountId")
    suspend fun clearCategories(accountId: Long)

    @Query("DELETE FROM live_channels WHERE accountId = :accountId")
    suspend fun clearChannels(accountId: Long)
}

@Dao
interface MovieDao {
    @Query("SELECT * FROM movie_categories WHERE accountId = :accountId ORDER BY sortOrder ASC, name ASC LIMIT :limit OFFSET :offset")
    suspend fun getCategoriesPage(accountId: Long, limit: Int, offset: Int): List<MovieCategoryEntity>

    @Query("SELECT * FROM movies WHERE accountId = :accountId ORDER BY num ASC, addedAt DESC LIMIT :limit OFFSET :offset")
    suspend fun getMoviesPageAll(accountId: Long, limit: Int, offset: Int): List<MovieEntity>

    @Query("SELECT * FROM movies WHERE accountId = :accountId AND categoryId = :categoryId ORDER BY num ASC, addedAt DESC LIMIT :limit OFFSET :offset")
    suspend fun getMoviesPageByCategory(accountId: Long, categoryId: String, limit: Int, offset: Int): List<MovieEntity>

    @Query("SELECT * FROM movies WHERE accountId = :accountId AND isFavorite = 1 ORDER BY name ASC LIMIT :limit OFFSET :offset")
    suspend fun getMoviesPageFavorites(accountId: Long, limit: Int, offset: Int): List<MovieEntity>

    @Query("SELECT * FROM movies WHERE accountId = :accountId AND lastWatchedAt > 0 ORDER BY lastWatchedAt DESC LIMIT :limit OFFSET :offset")
    suspend fun getMoviesPageRecent(accountId: Long, limit: Int, offset: Int): List<MovieEntity>

    @Query("SELECT * FROM movies WHERE accountId = :accountId AND (searchName LIKE '%' || :query || '%' OR name LIKE '%' || :rawQuery || '%') ORDER BY num ASC, name ASC LIMIT :limit OFFSET :offset")
    suspend fun getMoviesPageSearch(accountId: Long, query: String, rawQuery: String, limit: Int, offset: Int): List<MovieEntity>

    @Query("SELECT COUNT(*) FROM movies WHERE accountId = :accountId AND categoryId = :categoryId")
    suspend fun countMoviesByCategory(accountId: Long, categoryId: String): Int

    @Query("SELECT COUNT(*) FROM movies WHERE accountId = :accountId AND isFavorite = 1")
    suspend fun countFavoriteMovies(accountId: Long): Int

    @Query("SELECT COUNT(*) FROM movies WHERE accountId = :accountId AND lastWatchedAt > 0")
    suspend fun countRecentMovies(accountId: Long): Int

    @Query("SELECT COUNT(*) FROM movies WHERE accountId = :accountId AND (searchName LIKE '%' || :query || '%' OR name LIKE '%' || :rawQuery || '%')")
    suspend fun countSearchMovies(accountId: Long, query: String, rawQuery: String): Int

    @Query("SELECT streamId, name FROM movies WHERE accountId = :accountId AND searchName = '' LIMIT :limit")
    suspend fun getMoviesMissingSearchName(accountId: Long, limit: Int): List<SearchNameBackfillEntry>

    @Query("UPDATE movies SET searchName = :searchName WHERE accountId = :accountId AND streamId = :streamId")
    suspend fun updateSearchName(accountId: Long, streamId: String, searchName: String)

    @Query("SELECT * FROM movies WHERE accountId = :accountId AND lastWatchedAt > 0 ORDER BY lastWatchedAt DESC LIMIT 16")
    fun observeContinueWatching(accountId: Long): Flow<List<MovieEntity>>

    @Query("SELECT * FROM movies WHERE accountId = :accountId ORDER BY addedAt DESC LIMIT 16")
    fun observeRecentAdded(accountId: Long): Flow<List<MovieEntity>>

    @Query("SELECT COUNT(*) FROM movies WHERE accountId = :accountId")
    fun observeMovieCount(accountId: Long): Flow<Int>

    @Query("SELECT COUNT(*) FROM movie_categories WHERE accountId = :accountId")
    fun observeCategoryCount(accountId: Long): Flow<Int>

    @Query("SELECT * FROM movies WHERE accountId = :accountId AND streamId = :streamId LIMIT 1")
    suspend fun getMovie(accountId: Long, streamId: String): MovieEntity?

    @Query("SELECT streamId FROM movies WHERE accountId = :accountId AND isFavorite = 1")
    suspend fun getFavoriteIds(accountId: Long): List<String>

    @Query("SELECT streamId, lastWatchedAt, resumePositionMs, durationMs FROM movies WHERE accountId = :accountId AND lastWatchedAt > 0")
    suspend fun getProgressEntries(accountId: Long): List<MovieProgressState>

    @Query("UPDATE movies SET isFavorite = :favorite WHERE accountId = :accountId AND streamId = :streamId")
    suspend fun setFavorite(accountId: Long, streamId: String, favorite: Boolean)

    @Query("UPDATE movies SET lastWatchedAt = :timestamp, resumePositionMs = :positionMs, durationMs = :durationMs WHERE accountId = :accountId AND streamId = :streamId")
    suspend fun updateProgress(accountId: Long, streamId: String, positionMs: Long, durationMs: Long, timestamp: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCategories(categories: List<MovieCategoryEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMovies(movies: List<MovieEntity>)

    @Query("DELETE FROM movie_categories WHERE accountId = :accountId AND syncStamp != :syncStamp")
    suspend fun deleteStaleCategories(accountId: Long, syncStamp: Long)

    @Query("DELETE FROM movies WHERE accountId = :accountId AND syncStamp != :syncStamp")
    suspend fun deleteStaleMovies(accountId: Long, syncStamp: Long)

    @Query("DELETE FROM movie_categories WHERE accountId = :accountId")
    suspend fun clearCategories(accountId: Long)

    @Query("DELETE FROM movies WHERE accountId = :accountId")
    suspend fun clearMovies(accountId: Long)
}

@Dao
interface SeriesDao {
    @Query("SELECT * FROM series_categories WHERE accountId = :accountId ORDER BY sortOrder ASC, name ASC LIMIT :limit OFFSET :offset")
    suspend fun getCategoriesPage(accountId: Long, limit: Int, offset: Int): List<SeriesCategoryEntity>

    @Query("SELECT * FROM series WHERE accountId = :accountId ORDER BY num ASC, lastModified DESC LIMIT :limit OFFSET :offset")
    suspend fun getSeriesPageAll(accountId: Long, limit: Int, offset: Int): List<SeriesEntity>

    @Query("SELECT * FROM series WHERE accountId = :accountId AND categoryId = :categoryId ORDER BY num ASC, lastModified DESC LIMIT :limit OFFSET :offset")
    suspend fun getSeriesPageByCategory(accountId: Long, categoryId: String, limit: Int, offset: Int): List<SeriesEntity>

    @Query("SELECT * FROM series WHERE accountId = :accountId AND isFavorite = 1 ORDER BY name ASC LIMIT :limit OFFSET :offset")
    suspend fun getSeriesPageFavorites(accountId: Long, limit: Int, offset: Int): List<SeriesEntity>

    @Query("SELECT * FROM series WHERE accountId = :accountId AND lastWatchedAt > 0 ORDER BY lastWatchedAt DESC LIMIT :limit OFFSET :offset")
    suspend fun getSeriesPageRecent(accountId: Long, limit: Int, offset: Int): List<SeriesEntity>

    @Query("SELECT * FROM series WHERE accountId = :accountId AND (searchName LIKE '%' || :query || '%' OR name LIKE '%' || :rawQuery || '%') ORDER BY num ASC, name ASC LIMIT :limit OFFSET :offset")
    suspend fun getSeriesPageSearch(accountId: Long, query: String, rawQuery: String, limit: Int, offset: Int): List<SeriesEntity>

    @Query("SELECT COUNT(*) FROM series WHERE accountId = :accountId AND categoryId = :categoryId")
    suspend fun countSeriesByCategory(accountId: Long, categoryId: String): Int

    @Query("SELECT COUNT(*) FROM series WHERE accountId = :accountId AND isFavorite = 1")
    suspend fun countFavoriteSeries(accountId: Long): Int

    @Query("SELECT COUNT(*) FROM series WHERE accountId = :accountId AND lastWatchedAt > 0")
    suspend fun countRecentSeries(accountId: Long): Int

    @Query("SELECT COUNT(*) FROM series WHERE accountId = :accountId AND (searchName LIKE '%' || :query || '%' OR name LIKE '%' || :rawQuery || '%')")
    suspend fun countSearchSeries(accountId: Long, query: String, rawQuery: String): Int

    @Query("SELECT seriesId AS streamId, name FROM series WHERE accountId = :accountId AND searchName = '' LIMIT :limit")
    suspend fun getSeriesMissingSearchName(accountId: Long, limit: Int): List<SearchNameBackfillEntry>

    @Query("UPDATE series SET searchName = :searchName WHERE accountId = :accountId AND seriesId = :seriesId")
    suspend fun updateSearchName(accountId: Long, seriesId: String, searchName: String)

    @Query("SELECT * FROM series WHERE accountId = :accountId ORDER BY lastModified DESC LIMIT 16")
    fun observeRecentAdded(accountId: Long): Flow<List<SeriesEntity>>

    @Query("SELECT COUNT(*) FROM series WHERE accountId = :accountId")
    fun observeSeriesCount(accountId: Long): Flow<Int>

    @Query("SELECT COUNT(*) FROM series_categories WHERE accountId = :accountId")
    fun observeCategoryCount(accountId: Long): Flow<Int>

    @Query("SELECT * FROM series WHERE accountId = :accountId AND seriesId = :seriesId LIMIT 1")
    suspend fun getSeries(accountId: Long, seriesId: String): SeriesEntity?

    @Query("SELECT seriesId FROM series WHERE accountId = :accountId AND isFavorite = 1")
    suspend fun getFavoriteIds(accountId: Long): List<String>

    @Query("SELECT seriesId, lastWatchedAt FROM series WHERE accountId = :accountId AND lastWatchedAt > 0")
    suspend fun getRecentEntries(accountId: Long): List<SeriesRecentEntry>

    @Query("UPDATE series SET isFavorite = :favorite WHERE accountId = :accountId AND seriesId = :seriesId")
    suspend fun setFavorite(accountId: Long, seriesId: String, favorite: Boolean)

    @Query("UPDATE series SET lastWatchedAt = :timestamp WHERE accountId = :accountId AND seriesId = :seriesId")
    suspend fun markWatched(accountId: Long, seriesId: String, timestamp: Long)

    @Query("SELECT * FROM episode_progress WHERE accountId = :accountId AND seriesId = :seriesId")
    suspend fun getEpisodeProgressForSeries(accountId: Long, seriesId: String): List<EpisodeProgressEntity>

    @Query("SELECT * FROM episode_progress WHERE accountId = :accountId ORDER BY lastWatchedAt DESC LIMIT 16")
    fun observeContinueEpisodes(accountId: Long): Flow<List<EpisodeProgressEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertEpisodeProgress(progress: EpisodeProgressEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCategories(categories: List<SeriesCategoryEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSeries(series: List<SeriesEntity>)

    @Query("DELETE FROM series_categories WHERE accountId = :accountId AND syncStamp != :syncStamp")
    suspend fun deleteStaleCategories(accountId: Long, syncStamp: Long)

    @Query("DELETE FROM series WHERE accountId = :accountId AND syncStamp != :syncStamp")
    suspend fun deleteStaleSeries(accountId: Long, syncStamp: Long)

    @Query("DELETE FROM series_categories WHERE accountId = :accountId")
    suspend fun clearCategories(accountId: Long)

    @Query("DELETE FROM series WHERE accountId = :accountId")
    suspend fun clearSeries(accountId: Long)

    @Query("DELETE FROM episode_progress WHERE accountId = :accountId")
    suspend fun clearEpisodeProgress(accountId: Long)
}

data class RecentEntry(
    val streamId: String,
    val lastWatchedAt: Long,
)

data class MovieProgressState(
    val streamId: String,
    val lastWatchedAt: Long,
    val resumePositionMs: Long,
    val durationMs: Long,
)

data class SeriesRecentEntry(
    val seriesId: String,
    val lastWatchedAt: Long,
)

data class FavoriteMetaEntry(
    val streamId: String,
    val favGroup: String,
    val favOrder: Int,
)

data class SearchNameBackfillEntry(
    val streamId: String,
    val name: String,
)

@Dao
interface ReminderDao {
    @Query("SELECT * FROM program_reminders WHERE accountId = :accountId AND endEpochSec > :nowEpochSec ORDER BY startEpochSec ASC")
    fun observeUpcomingReminders(accountId: Long, nowEpochSec: Long): Flow<List<ProgramReminderEntity>>

    @Query("SELECT * FROM program_reminders WHERE accountId = :accountId AND streamId = :streamId AND endEpochSec > :nowEpochSec ORDER BY startEpochSec ASC")
    suspend fun getRemindersForChannel(accountId: Long, streamId: String, nowEpochSec: Long): List<ProgramReminderEntity>

    @Query("SELECT * FROM program_reminders WHERE accountId = :accountId AND streamId = :streamId AND startEpochSec = :startEpochSec LIMIT 1")
    suspend fun findReminder(accountId: Long, streamId: String, startEpochSec: Long): ProgramReminderEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(reminder: ProgramReminderEntity): Long

    @Query("DELETE FROM program_reminders WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM program_reminders WHERE accountId = :accountId")
    suspend fun clearForAccount(accountId: Long)

    @Query("DELETE FROM program_reminders WHERE endEpochSec <= :nowEpochSec")
    suspend fun deleteExpired(nowEpochSec: Long)
}

