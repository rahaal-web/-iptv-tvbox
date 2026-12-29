package com.example.data.repository

import androidx.room.withTransaction
import com.example.core.preferences.AppPreferences
import com.example.core.preferences.StreamFormat
import com.example.core.security.CredentialCrypto
import com.example.core.util.normalizeArabicSearch
import com.example.data.local.AccountEntity
import com.example.data.local.EpisodeProgressEntity
import com.example.data.local.LiveCategoryEntity
import com.example.data.local.LiveChannelEntity
import com.example.data.local.MovieCategoryEntity
import com.example.data.local.MovieEntity
import com.example.data.local.ProgramReminderEntity
import com.example.data.local.RahaalDatabase
import com.example.data.local.SeriesCategoryEntity
import com.example.data.local.SeriesEntity
import com.example.data.model.AccountProfile
import com.example.data.model.DecryptedCredentials
import com.example.data.model.EpgProgram
import com.example.data.model.EpisodeItem
import com.example.data.model.IptvError
import com.example.data.model.IptvResult
import com.example.data.model.MovieDetailInfo
import com.example.data.model.ProviderType
import com.example.data.model.SeriesDetailInfo
import com.example.data.network.IptvNetworkClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap

class IptvRepository(
    private val database: RahaalDatabase,
    private val networkClient: IptvNetworkClient,
    val preferences: AppPreferences,
) {
    private val accountDao = database.accountDao()
    private val liveDao = database.liveDao()
    private val movieDao = database.movieDao()
    private val seriesDao = database.seriesDao()
    private val reminderDao = database.reminderDao()

    private val sessionCredentials = ConcurrentHashMap<Long, DecryptedCredentials>()

    val okHttpClient get() = networkClient.okHttpClient
    val lastSpeedSample get() = networkClient.lastSpeedSample
    val totalNetworkRetries get() = networkClient.totalRetries

    suspend fun measureDownloadSpeed(targetUrl: String? = null) =
        networkClient.measureDownloadSpeed(targetUrl)

    // Accounts
    fun observeAccounts(): Flow<List<AccountProfile>> =
        accountDao.observeAccounts().map { list -> list.map { it.toProfile() } }

    fun observeAccount(accountId: Long): Flow<AccountProfile?> =
        accountDao.observeAccountById(accountId).map { it?.toProfile() }

    // Counts & Home Previews (bounded small LIMITs — never loads full lists)
    fun observeChannelCount(accountId: Long): Flow<Int> = liveDao.observeChannelCount(accountId)
    fun observeCategoryCount(accountId: Long): Flow<Int> = liveDao.observeCategoryCount(accountId)
    fun observeFavoriteCount(accountId: Long): Flow<Int> = liveDao.observeFavoriteCount(accountId)
    fun observeFavoriteChannelsPreview(accountId: Long): Flow<List<LiveChannelEntity>> = liveDao.observeFavoritesPreview(accountId)
    fun observeRecent(accountId: Long): Flow<List<LiveChannelEntity>> = liveDao.observeRecent(accountId)

    fun observeMovieCount(accountId: Long): Flow<Int> = movieDao.observeMovieCount(accountId)
    fun observeMovieCategoryCount(accountId: Long): Flow<Int> = movieDao.observeCategoryCount(accountId)
    fun observeContinueMovies(accountId: Long): Flow<List<MovieEntity>> = movieDao.observeContinueWatching(accountId)
    fun observeRecentAddedMovies(accountId: Long): Flow<List<MovieEntity>> = movieDao.observeRecentAdded(accountId)

    fun observeSeriesCount(accountId: Long): Flow<Int> = seriesDao.observeSeriesCount(accountId)
    fun observeSeriesCategoryCount(accountId: Long): Flow<Int> = seriesDao.observeCategoryCount(accountId)
    fun observeRecentAddedSeries(accountId: Long): Flow<List<SeriesEntity>> = seriesDao.observeRecentAdded(accountId)
    fun observeContinueEpisodes(accountId: Long): Flow<List<EpisodeProgressEntity>> =
        seriesDao.observeContinueEpisodes(accountId)

    // Lazy Paged Queries (SQLite LIMIT / OFFSET)
    suspend fun getLiveCategoriesPage(accountId: Long, limit: Int, offset: Int): List<LiveCategoryEntity> =
        withContext(Dispatchers.IO) { liveDao.getCategoriesPage(accountId, limit, offset) }

    suspend fun getLiveChannelsPage(
        accountId: Long,
        categoryId: String,
        query: String,
        limit: Int,
        offset: Int,
        favGroup: String = "",
    ): List<LiveChannelEntity> = withContext(Dispatchers.IO) {
        val q = query.trim()
        val norm = normalizeArabicSearch(q)
        when {
            q.isNotEmpty() -> liveDao.getChannelsPageSearch(accountId, norm.ifEmpty { q }, q, limit, offset)
            categoryId == "__ALL__" -> liveDao.getChannelsPageAll(accountId, limit, offset)
            categoryId == "__FAVORITES__" && favGroup.isNotBlank() ->
                liveDao.getChannelsPageFavoritesByGroup(accountId, favGroup, limit, offset)
            categoryId == "__FAVORITES__" -> liveDao.getChannelsPageFavorites(accountId, limit, offset)
            categoryId == "__RECENT__" -> liveDao.getChannelsPageRecent(accountId, limit, offset)
            else -> liveDao.getChannelsPageByCategory(accountId, categoryId, limit, offset)
        }
    }

    suspend fun getLiveChannelCountForFilter(
        accountId: Long,
        categoryId: String,
        query: String,
        favGroup: String = "",
    ): Int = withContext(Dispatchers.IO) {
        val q = query.trim()
        val norm = normalizeArabicSearch(q)
        when {
            q.isNotEmpty() -> liveDao.countSearchChannels(accountId, norm.ifEmpty { q }, q)
            categoryId == "__ALL__" -> liveDao.observeChannelCount(accountId).first()
            categoryId == "__FAVORITES__" && favGroup.isNotBlank() ->
                liveDao.countFavoritesByGroup(accountId, favGroup)
            categoryId == "__FAVORITES__" -> liveDao.observeFavoriteCount(accountId).first()
            categoryId == "__RECENT__" -> liveDao.countRecentChannels(accountId)
            else -> liveDao.countChannelsByCategory(accountId, categoryId)
        }
    }

    suspend fun getMovieCategoriesPage(accountId: Long, limit: Int, offset: Int): List<MovieCategoryEntity> =
        withContext(Dispatchers.IO) { movieDao.getCategoriesPage(accountId, limit, offset) }

    suspend fun getMoviesPage(
        accountId: Long,
        categoryId: String,
        query: String,
        limit: Int,
        offset: Int,
    ): List<MovieEntity> = withContext(Dispatchers.IO) {
        val q = query.trim()
        val norm = normalizeArabicSearch(q)
        when {
            q.isNotEmpty() -> movieDao.getMoviesPageSearch(accountId, norm.ifEmpty { q }, q, limit, offset)
            categoryId == "__ALL__" -> movieDao.getMoviesPageAll(accountId, limit, offset)
            categoryId == "__FAVORITES__" -> movieDao.getMoviesPageFavorites(accountId, limit, offset)
            categoryId == "__RECENT__" -> movieDao.getMoviesPageRecent(accountId, limit, offset)
            else -> movieDao.getMoviesPageByCategory(accountId, categoryId, limit, offset)
        }
    }

    suspend fun getMovieCountForFilter(accountId: Long, categoryId: String, query: String): Int =
        withContext(Dispatchers.IO) {
            val q = query.trim()
            val norm = normalizeArabicSearch(q)
            when {
                q.isNotEmpty() -> movieDao.countSearchMovies(accountId, norm.ifEmpty { q }, q)
                categoryId == "__ALL__" -> movieDao.observeMovieCount(accountId).first()
                categoryId == "__FAVORITES__" -> movieDao.countFavoriteMovies(accountId)
                categoryId == "__RECENT__" -> movieDao.countRecentMovies(accountId)
                else -> movieDao.countMoviesByCategory(accountId, categoryId)
            }
        }

    suspend fun getSeriesCategoriesPage(accountId: Long, limit: Int, offset: Int): List<SeriesCategoryEntity> =
        withContext(Dispatchers.IO) { seriesDao.getCategoriesPage(accountId, limit, offset) }

    suspend fun getSeriesPage(
        accountId: Long,
        categoryId: String,
        query: String,
        limit: Int,
        offset: Int,
    ): List<SeriesEntity> = withContext(Dispatchers.IO) {
        val q = query.trim()
        val norm = normalizeArabicSearch(q)
        when {
            q.isNotEmpty() -> seriesDao.getSeriesPageSearch(accountId, norm.ifEmpty { q }, q, limit, offset)
            categoryId == "__ALL__" -> seriesDao.getSeriesPageAll(accountId, limit, offset)
            categoryId == "__FAVORITES__" -> seriesDao.getSeriesPageFavorites(accountId, limit, offset)
            categoryId == "__RECENT__" -> seriesDao.getSeriesPageRecent(accountId, limit, offset)
            else -> seriesDao.getSeriesPageByCategory(accountId, categoryId, limit, offset)
        }
    }

    suspend fun getSeriesCountForFilter(accountId: Long, categoryId: String, query: String): Int =
        withContext(Dispatchers.IO) {
            val q = query.trim()
            val norm = normalizeArabicSearch(q)
            when {
                q.isNotEmpty() -> seriesDao.countSearchSeries(accountId, norm.ifEmpty { q }, q)
                categoryId == "__ALL__" -> seriesDao.observeSeriesCount(accountId).first()
                categoryId == "__FAVORITES__" -> seriesDao.countFavoriteSeries(accountId)
                categoryId == "__RECENT__" -> seriesDao.countRecentSeries(accountId)
                else -> seriesDao.countSeriesByCategory(accountId, categoryId)
            }
        }

    // Fast player & remote-control lookup queries (O(log N) via Room indices)
    suspend fun getChannelById(accountId: Long, streamId: String): LiveChannelEntity? =
        withContext(Dispatchers.IO) { liveDao.getChannelById(accountId, streamId) }

    suspend fun getChannelByNumber(accountId: Long, num: Int): LiveChannelEntity? =
        withContext(Dispatchers.IO) { liveDao.getChannelByNumber(accountId, num) }

    suspend fun getAdjacentChannel(
        accountId: Long,
        categoryId: String,
        currentNum: Int,
        next: Boolean,
    ): LiveChannelEntity? = withContext(Dispatchers.IO) {
        val scoped = categoryId.isNotBlank() &&
            categoryId != "__ALL__" &&
            categoryId != "__FAVORITES__" &&
            categoryId != "__RECENT__"
        if (scoped) {
            if (next) {
                liveDao.getNextChannelInCategory(accountId, categoryId, currentNum)
                    ?: liveDao.getFirstChannelInCategory(accountId, categoryId)
            } else {
                liveDao.getPrevChannelInCategory(accountId, categoryId, currentNum)
                    ?: liveDao.getLastChannelInCategory(accountId, categoryId)
            }
        } else {
            if (next) {
                liveDao.getNextChannelAll(accountId, currentNum)
                    ?: liveDao.getFirstChannelAll(accountId)
            } else {
                liveDao.getPrevChannelAll(accountId, currentNum)
                    ?: liveDao.getLastChannelAll(accountId)
            }
        }
    }

    suspend fun getAutoLoginAccount(): AccountProfile? = withContext(Dispatchers.IO) {
        val prefs = preferences.state.first()
        if (prefs.activeAccountId > 0L) {
            val active = accountDao.getAccountById(prefs.activeAccountId)
            if (active != null && active.isAutoLogin && active.isRemembered) {
                return@withContext active.toProfile()
            }
        }
        val fallback = accountDao.getAutoLoginAccount()?.takeIf { it.isRemembered }
        if (fallback != null && prefs.activeAccountId != fallback.id) {
            preferences.setActiveAccountId(fallback.id)
        }
        fallback?.toProfile()
    }

    suspend fun loginXtream(
        profileName: String,
        serverUrl: String,
        username: String,
        password: String,
        rememberMe: Boolean,
        autoLogin: Boolean,
        existingAccountId: Long? = null,
    ): IptvResult<AccountProfile> = withContext(Dispatchers.IO) {
        val normalizedUrl = networkClient.normalizeBaseUrl(serverUrl)
        val authRes = networkClient.authenticateXtream(normalizedUrl, username, password)
        val accountInfo = when (authRes) {
            is IptvResult.Success -> authRes.data
            is IptvResult.Failure -> return@withContext authRes
        }

        val encUser = if (rememberMe) safeEncrypt(username.trim()) else ""
        val encPass = if (rememberMe) safeEncrypt(password) else ""
        val now = System.currentTimeMillis()

        val entity = AccountEntity(
            id = existingAccountId ?: 0L,
            profileName = profileName.trim(),
            providerType = ProviderType.XTREAM.name,
            serverUrl = normalizedUrl,
            usernameEncrypted = encUser,
            passwordEncrypted = encPass,
            m3uUrlEncrypted = "",
            status = accountInfo.status,
            expDateEpochSeconds = accountInfo.expDateEpochSeconds,
            activeConnections = accountInfo.activeConnections,
            maxConnections = accountInfo.maxConnections,
            isRemembered = rememberMe,
            isAutoLogin = autoLogin && rememberMe,
            lastSyncedAt = now,
            createdAt = now,
        )

        val accountId = database.withTransaction {
            val id = if (entity.id > 0L) {
                accountDao.update(entity)
                entity.id
            } else {
                accountDao.insert(entity)
            }
            if (entity.isAutoLogin) accountDao.clearOtherAutoLogins(id)
            id
        }

        sessionCredentials[accountId] = DecryptedCredentials(username.trim(), password, "")
        val streamRes = streamXtreamLiveToRoom(accountId, normalizedUrl, username.trim(), password, now)
        if (streamRes is IptvResult.Failure) {
            // If this was a brand new failed account with no cached channels, clean up
            if (existingAccountId == null) {
                accountDao.deleteById(accountId)
                sessionCredentials.remove(accountId)
            }
            return@withContext streamRes
        }

        preferences.setActiveAccountId(accountId)
        syncXtreamVodSilently(accountId, normalizedUrl, username.trim(), password)

        val saved = accountDao.getAccountById(accountId) ?: entity.copy(id = accountId)
        IptvResult.Success(saved.toProfile())
    }

    suspend fun loginM3u(
        profileName: String,
        m3uUrl: String,
        rememberMe: Boolean,
        autoLogin: Boolean,
        existingAccountId: Long? = null,
    ): IptvResult<AccountProfile> = withContext(Dispatchers.IO) {
        val cleanedUrl = m3uUrl.trim()
        val encM3u = if (rememberMe) safeEncrypt(cleanedUrl) else ""
        val now = System.currentTimeMillis()

        val entity = AccountEntity(
            id = existingAccountId ?: 0L,
            profileName = profileName.trim(),
            providerType = ProviderType.M3U.name,
            serverUrl = "",
            usernameEncrypted = "",
            passwordEncrypted = "",
            m3uUrlEncrypted = encM3u,
            status = "Active",
            expDateEpochSeconds = null,
            activeConnections = 0,
            maxConnections = 0,
            isRemembered = rememberMe,
            isAutoLogin = autoLogin && rememberMe,
            lastSyncedAt = now,
            createdAt = now,
        )

        val accountId = database.withTransaction {
            val id = if (entity.id > 0L) {
                accountDao.update(entity)
                entity.id
            } else {
                accountDao.insert(entity)
            }
            if (entity.isAutoLogin) accountDao.clearOtherAutoLogins(id)
            id
        }

        val streamRes = streamM3uToRoom(accountId, cleanedUrl, now)
        if (streamRes is IptvResult.Failure) {
            if (existingAccountId == null) {
                accountDao.deleteById(accountId)
            }
            return@withContext streamRes
        }

        sessionCredentials[accountId] = DecryptedCredentials("", "", cleanedUrl)
        preferences.setActiveAccountId(accountId)

        val saved = accountDao.getAccountById(accountId) ?: entity.copy(id = accountId)
        IptvResult.Success(saved.toProfile())
    }

    /**
     * Imports a user-selected M3U file via Android SAF into app-private storage (bounded size,
     * canonical path verified inside filesDir/m3u_imports) and parses it without requiring storage permissions.
     */
    suspend fun loginM3uFromFile(
        context: android.content.Context,
        profileName: String,
        sourceUri: android.net.Uri,
        rememberMe: Boolean,
        autoLogin: Boolean,
        existingAccountId: Long? = null,
    ): IptvResult<AccountProfile> = withContext(Dispatchers.IO) {
        val maxBytes = 25L * 1024L * 1024L // 25 MB safety cap
        val importsDir = java.io.File(context.filesDir, "m3u_imports").apply { mkdirs() }
        val tempFile = java.io.File(importsDir, "tmp_${System.currentTimeMillis()}.m3u")
        val copyResult = runCatching {
            val input = context.contentResolver.openInputStream(sourceUri)
                ?: error("Unable to open selected file")
            input.use { ins ->
                java.io.FileOutputStream(tempFile).use { out ->
                    val buf = ByteArray(16 * 1024)
                    var total = 0L
                    while (true) {
                        val read = ins.read(buf)
                        if (read <= 0) break
                        total += read
                        if (total > maxBytes) error("M3U file exceeds 25 MB limit")
                        out.write(buf, 0, read)
                    }
                }
            }
        }
        if (copyResult.isFailure) {
            tempFile.delete()
            return@withContext IptvResult.Failure(
                IptvError.Generic(copyResult.exceptionOrNull()?.localizedMessage ?: "Failed to read file")
            )
        }

        val now = System.currentTimeMillis()
        val entity = AccountEntity(
            id = existingAccountId ?: 0L,
            profileName = profileName.trim(),
            providerType = ProviderType.M3U.name,
            serverUrl = "",
            usernameEncrypted = "",
            passwordEncrypted = "",
            m3uUrlEncrypted = "",
            status = "Active",
            expDateEpochSeconds = null,
            activeConnections = 0,
            maxConnections = 0,
            isRemembered = rememberMe,
            isAutoLogin = autoLogin && rememberMe,
            lastSyncedAt = now,
            createdAt = now,
        )

        val accountId = database.withTransaction {
            val id = if (entity.id > 0L) {
                accountDao.update(entity)
                entity.id
            } else {
                accountDao.insert(entity)
            }
            if (entity.isAutoLogin) accountDao.clearOtherAutoLogins(id)
            id
        }

        val destFile = resolveSafeM3uFile(importsDir, "imported_$accountId.m3u")
        if (destFile == null) {
            tempFile.delete()
            if (existingAccountId == null) accountDao.deleteById(accountId)
            return@withContext IptvResult.Failure(IptvError.Generic("Invalid import path"))
        }
        if (destFile.exists()) destFile.delete()
        if (!tempFile.renameTo(destFile)) {
            tempFile.copyTo(destFile, overwrite = true)
            tempFile.delete()
        }

        val localMarker = "local://${destFile.absolutePath}"
        val streamRes = streamM3uToRoom(accountId, localMarker, now)
        if (streamRes is IptvResult.Failure) {
            destFile.delete()
            if (existingAccountId == null) {
                accountDao.deleteById(accountId)
            }
            return@withContext streamRes
        }

        if (rememberMe) {
            val updated = entity.copy(id = accountId, m3uUrlEncrypted = safeEncrypt(localMarker))
            accountDao.update(updated)
        }
        sessionCredentials[accountId] = DecryptedCredentials("", "", localMarker)
        preferences.setActiveAccountId(accountId)

        val saved = accountDao.getAccountById(accountId) ?: entity.copy(id = accountId)
        IptvResult.Success(saved.toProfile())
    }

    private fun resolveSafeM3uFile(baseDir: java.io.File, fileName: String): java.io.File? {
        val baseCanonical = runCatching { baseDir.canonicalPath }.getOrNull() ?: return null
        val target = java.io.File(baseDir, fileName)
        val targetCanonical = runCatching { target.canonicalPath }.getOrNull() ?: return null
        return if (targetCanonical.startsWith(baseCanonical + java.io.File.separator)) target else null
    }

    suspend fun switchAccount(accountId: Long): IptvResult<AccountProfile> = withContext(Dispatchers.IO) {
        val entity = accountDao.getAccountById(accountId)
            ?: return@withContext IptvResult.Failure(IptvError.Generic("Account not found"))
        preferences.setActiveAccountId(accountId)
        IptvResult.Success(entity.toProfile())
    }

    suspend fun refreshPlaylist(accountId: Long): IptvResult<Int> = withContext(Dispatchers.IO) {
        val entity = accountDao.getAccountById(accountId)
            ?: return@withContext IptvResult.Failure(IptvError.Generic("Account not found"))
        val creds = getCredentials(entity)
            ?: return@withContext IptvResult.Failure(IptvError.AuthFailed)

        val now = System.currentTimeMillis()
        when (ProviderType.fromString(entity.providerType)) {
            ProviderType.XTREAM -> {
                val auth = networkClient.authenticateXtream(entity.serverUrl, creds.username, creds.password)
                if (auth is IptvResult.Success) {
                    val info = auth.data
                    accountDao.updateAccountMeta(
                        id = entity.id,
                        status = info.status,
                        expDate = info.expDateEpochSeconds,
                        activeConns = info.activeConnections,
                        maxConns = info.maxConnections,
                        syncedAt = now,
                    )
                } else if (auth is IptvResult.Failure) {
                    return@withContext auth
                }

                val liveRes = streamXtreamLiveToRoom(entity.id, entity.serverUrl, creds.username, creds.password, now)
                if (liveRes is IptvResult.Failure) return@withContext liveRes
                syncXtreamVodSilently(entity.id, entity.serverUrl, creds.username, creds.password)
                liveRes
            }
            ProviderType.M3U -> {
                val m3uRes = streamM3uToRoom(entity.id, creds.m3uUrl, now)
                if (m3uRes is IptvResult.Success) {
                    accountDao.updateAccountMeta(entity.id, "Active", null, 0, 0, now)
                }
                m3uRes
            }
        }
    }

    suspend fun refreshMovies(accountId: Long): IptvResult<Int> = withContext(Dispatchers.IO) {
        val entity = accountDao.getAccountById(accountId)
            ?: return@withContext IptvResult.Failure(IptvError.Generic("Account not found"))
        val creds = getCredentials(entity)
            ?: return@withContext IptvResult.Failure(IptvError.AuthFailed)
        when (ProviderType.fromString(entity.providerType)) {
            ProviderType.XTREAM -> streamXtreamMoviesToRoom(entity.id, entity.serverUrl, creds.username, creds.password, System.currentTimeMillis())
            ProviderType.M3U -> refreshPlaylist(accountId)
        }
    }

    suspend fun refreshSeries(accountId: Long): IptvResult<Int> = withContext(Dispatchers.IO) {
        val entity = accountDao.getAccountById(accountId)
            ?: return@withContext IptvResult.Failure(IptvError.Generic("Account not found"))
        val creds = getCredentials(entity)
            ?: return@withContext IptvResult.Failure(IptvError.AuthFailed)
        when (ProviderType.fromString(entity.providerType)) {
            ProviderType.XTREAM -> streamXtreamSeriesToRoom(entity.id, entity.serverUrl, creds.username, creds.password, System.currentTimeMillis())
            ProviderType.M3U -> refreshPlaylist(accountId)
        }
    }

    private suspend fun streamXtreamLiveToRoom(
        accountId: Long,
        serverUrl: String,
        username: String,
        password: String,
        syncStamp: Long,
    ): IptvResult<Int> {
        val favMap = liveDao.getFavoriteMeta(accountId).associateBy { it.streamId }
        val recentMap = liveDao.getRecentEntries(accountId).associate { it.streamId to it.lastWatchedAt }

        val res = networkClient.streamXtreamLivePlaylist(
            serverUrl = serverUrl,
            username = username,
            password = password,
            batchSize = 250,
            onCategories = { cats ->
                liveDao.insertCategories(
                    cats.map { LiveCategoryEntity(accountId, it.categoryId, it.name, it.sortOrder, syncStamp) }
                )
            },
            onChannels = { chs ->
                liveDao.insertChannels(
                    chs.map {
                        val fav = favMap[it.streamId]
                        LiveChannelEntity(
                            accountId = accountId,
                            streamId = it.streamId,
                            num = it.num,
                            name = it.name,
                            streamIcon = it.streamIcon,
                            epgChannelId = it.epgChannelId,
                            categoryId = it.categoryId,
                            directStreamUrl = it.directStreamUrl,
                            isFavorite = fav != null,
                            lastWatchedAt = recentMap[it.streamId] ?: 0L,
                            tvArchive = it.tvArchive,
                            syncStamp = syncStamp,
                            tvArchiveDuration = it.tvArchiveDuration,
                            favGroup = fav?.favGroup.orEmpty(),
                            favOrder = fav?.favOrder ?: 0,
                            searchName = normalizeArabicSearch(it.name),
                        )
                    }
                )
            },
        )
        if (res is IptvResult.Success && res.data > 0) {
            database.withTransaction {
                liveDao.deleteStaleCategories(accountId, syncStamp)
                liveDao.deleteStaleChannels(accountId, syncStamp)
            }
        }
        return res
    }

    private suspend fun streamXtreamMoviesToRoom(
        accountId: Long,
        serverUrl: String,
        username: String,
        password: String,
        syncStamp: Long,
    ): IptvResult<Int> {
        val favIds = movieDao.getFavoriteIds(accountId).toHashSet()
        val progMap = movieDao.getProgressEntries(accountId).associateBy { it.streamId }

        val res = networkClient.streamXtreamMovies(
            serverUrl = serverUrl,
            username = username,
            password = password,
            batchSize = 250,
            onCategories = { cats ->
                movieDao.insertCategories(
                    cats.map { MovieCategoryEntity(accountId, it.categoryId, it.name, it.sortOrder, syncStamp) }
                )
            },
            onMovies = { movies ->
                movieDao.insertMovies(
                    movies.map {
                        val p = progMap[it.streamId]
                        MovieEntity(
                            accountId = accountId,
                            streamId = it.streamId,
                            num = it.num,
                            name = it.name,
                            streamIcon = it.streamIcon,
                            categoryId = it.categoryId,
                            containerExtension = it.containerExtension,
                            rating = it.rating,
                            addedAt = it.addedAt,
                            directStreamUrl = it.directStreamUrl,
                            isFavorite = favIds.contains(it.streamId),
                            lastWatchedAt = p?.lastWatchedAt ?: 0L,
                            resumePositionMs = p?.resumePositionMs ?: 0L,
                            durationMs = p?.durationMs ?: 0L,
                            syncStamp = syncStamp,
                            searchName = normalizeArabicSearch(it.name),
                        )
                    }
                )
            },
        )
        if (res is IptvResult.Success && res.data > 0) {
            database.withTransaction {
                movieDao.deleteStaleCategories(accountId, syncStamp)
                movieDao.deleteStaleMovies(accountId, syncStamp)
            }
        }
        return res
    }

    private suspend fun streamXtreamSeriesToRoom(
        accountId: Long,
        serverUrl: String,
        username: String,
        password: String,
        syncStamp: Long,
    ): IptvResult<Int> {
        val favIds = seriesDao.getFavoriteIds(accountId).toHashSet()
        val recentMap = seriesDao.getRecentEntries(accountId).associate { it.seriesId to it.lastWatchedAt }

        val res = networkClient.streamXtreamSeries(
            serverUrl = serverUrl,
            username = username,
            password = password,
            batchSize = 250,
            onCategories = { cats ->
                seriesDao.insertCategories(
                    cats.map { SeriesCategoryEntity(accountId, it.categoryId, it.name, it.sortOrder, syncStamp) }
                )
            },
            onSeries = { list ->
                seriesDao.insertSeries(
                    list.map {
                        SeriesEntity(
                            accountId = accountId,
                            seriesId = it.seriesId,
                            num = it.num,
                            name = it.name,
                            cover = it.cover,
                            plot = it.plot,
                            cast = it.cast,
                            director = it.director,
                            genre = it.genre,
                            releaseDate = it.releaseDate,
                            rating = it.rating,
                            categoryId = it.categoryId,
                            lastModified = it.lastModified,
                            isFavorite = favIds.contains(it.seriesId),
                            lastWatchedAt = recentMap[it.seriesId] ?: 0L,
                            syncStamp = syncStamp,
                            searchName = normalizeArabicSearch(it.name),
                        )
                    }
                )
            },
        )
        if (res is IptvResult.Success && res.data > 0) {
            database.withTransaction {
                seriesDao.deleteStaleCategories(accountId, syncStamp)
                seriesDao.deleteStaleSeries(accountId, syncStamp)
            }
        }
        return res
    }

    private suspend fun streamM3uToRoom(
        accountId: Long,
        m3uUrl: String,
        syncStamp: Long,
    ): IptvResult<Int> {
        val liveFavMap = liveDao.getFavoriteMeta(accountId).associateBy { it.streamId }
        val liveRecent = liveDao.getRecentEntries(accountId).associate { it.streamId to it.lastWatchedAt }
        val movieFavIds = movieDao.getFavoriteIds(accountId).toHashSet()
        val movieProg = movieDao.getProgressEntries(accountId).associateBy { it.streamId }
        val seriesFavIds = seriesDao.getFavoriteIds(accountId).toHashSet()
        val seriesRecent = seriesDao.getRecentEntries(accountId).associate { it.seriesId to it.lastWatchedAt }

        val onLiveCats: suspend (List<com.example.data.model.ParsedCategory>) -> Unit = { cats ->
            liveDao.insertCategories(
                cats.map { LiveCategoryEntity(accountId, it.categoryId, it.name, it.sortOrder, syncStamp) }
            )
        }
        val onLiveChs: suspend (List<com.example.data.model.ParsedChannel>) -> Unit = { chs ->
            liveDao.insertChannels(
                chs.map {
                    val fav = liveFavMap[it.streamId]
                    LiveChannelEntity(
                        accountId = accountId,
                        streamId = it.streamId,
                        num = it.num,
                        name = it.name,
                        streamIcon = it.streamIcon,
                        epgChannelId = it.epgChannelId,
                        categoryId = it.categoryId,
                        directStreamUrl = it.directStreamUrl,
                        isFavorite = fav != null,
                        lastWatchedAt = liveRecent[it.streamId] ?: 0L,
                        tvArchive = it.tvArchive,
                        syncStamp = syncStamp,
                        tvArchiveDuration = it.tvArchiveDuration,
                        favGroup = fav?.favGroup.orEmpty(),
                        favOrder = fav?.favOrder ?: 0,
                        searchName = normalizeArabicSearch(it.name),
                    )
                }
            )
        }
        val onMovCats: suspend (List<com.example.data.model.ParsedCategory>) -> Unit = { cats ->
            movieDao.insertCategories(
                cats.map { MovieCategoryEntity(accountId, it.categoryId, it.name, it.sortOrder, syncStamp) }
            )
        }
        val onMovs: suspend (List<com.example.data.model.ParsedMovie>) -> Unit = { movies ->
            movieDao.insertMovies(
                movies.map {
                    val p = movieProg[it.streamId]
                    MovieEntity(
                        accountId = accountId,
                        streamId = it.streamId,
                        num = it.num,
                        name = it.name,
                        streamIcon = it.streamIcon,
                        categoryId = it.categoryId,
                        containerExtension = it.containerExtension,
                        rating = it.rating,
                        addedAt = it.addedAt,
                        directStreamUrl = it.directStreamUrl,
                        isFavorite = movieFavIds.contains(it.streamId),
                        lastWatchedAt = p?.lastWatchedAt ?: 0L,
                        resumePositionMs = p?.resumePositionMs ?: 0L,
                        durationMs = p?.durationMs ?: 0L,
                        syncStamp = syncStamp,
                        searchName = normalizeArabicSearch(it.name),
                    )
                }
            )
        }
        val onSerCats: suspend (List<com.example.data.model.ParsedCategory>) -> Unit = { cats ->
            seriesDao.insertCategories(
                cats.map { SeriesCategoryEntity(accountId, it.categoryId, it.name, it.sortOrder, syncStamp) }
            )
        }
        val onSer: suspend (List<com.example.data.model.ParsedSeries>) -> Unit = { list ->
            seriesDao.insertSeries(
                list.map {
                    SeriesEntity(
                        accountId = accountId,
                        seriesId = it.seriesId,
                        num = it.num,
                        name = it.name,
                        cover = it.cover,
                        plot = it.plot,
                        cast = it.cast,
                        director = it.director,
                        genre = it.genre,
                        releaseDate = it.releaseDate,
                        rating = it.rating,
                        categoryId = it.categoryId,
                        lastModified = it.lastModified,
                        isFavorite = seriesFavIds.contains(it.seriesId),
                        lastWatchedAt = seriesRecent[it.seriesId] ?: 0L,
                        syncStamp = syncStamp,
                        searchName = normalizeArabicSearch(it.name),
                    )
                }
            )
        }

        val res = if (m3uUrl.startsWith("local://")) {
            val filePath = m3uUrl.removePrefix("local://")
            val file = java.io.File(filePath)
            if (!file.exists() || !file.canRead()) {
                IptvResult.Failure(IptvError.M3uEmpty)
            } else {
                networkClient.streamM3uFromReader(
                    reader = file.bufferedReader(Charsets.UTF_8, 16 * 1024),
                    batchSize = 250,
                    onLiveCategories = onLiveCats,
                    onLiveChannels = onLiveChs,
                    onMovieCategories = onMovCats,
                    onMovies = onMovs,
                    onSeriesCategories = onSerCats,
                    onSeries = onSer,
                )
            }
        } else {
            networkClient.streamM3uPlaylist(
                m3uUrl = m3uUrl,
                batchSize = 250,
                onLiveCategories = onLiveCats,
                onLiveChannels = onLiveChs,
                onMovieCategories = onMovCats,
                onMovies = onMovs,
                onSeriesCategories = onSerCats,
                onSeries = onSer,
            )
        }

        return when (res) {
            is IptvResult.Success -> {
                val stats = res.data
                database.withTransaction {
                    if (stats.liveCount > 0) {
                        liveDao.deleteStaleCategories(accountId, syncStamp)
                        liveDao.deleteStaleChannels(accountId, syncStamp)
                    }
                    if (stats.movieCount > 0) {
                        movieDao.deleteStaleCategories(accountId, syncStamp)
                        movieDao.deleteStaleMovies(accountId, syncStamp)
                    }
                    if (stats.seriesCount > 0) {
                        seriesDao.deleteStaleCategories(accountId, syncStamp)
                        seriesDao.deleteStaleSeries(accountId, syncStamp)
                    }
                }
                IptvResult.Success(stats.totalCount)
            }
            is IptvResult.Failure -> res
        }
    }

    suspend fun fetchMovieDetail(accountId: Long, movie: MovieEntity): IptvResult<MovieDetailInfo> =
        withContext(Dispatchers.IO) {
            if (movie.directStreamUrl.isNotBlank()) {
                return@withContext IptvResult.Success(
                    MovieDetailInfo(
                        streamId = movie.streamId,
                        name = movie.name,
                        plot = "",
                        cast = "",
                        director = "",
                        genre = "",
                        releaseDate = "",
                        duration = "",
                        rating = movie.rating,
                        posterUrl = movie.streamIcon,
                        backdropUrl = movie.streamIcon,
                        containerExtension = movie.containerExtension,
                    )
                )
            }
            val entity = accountDao.getAccountById(accountId)
                ?: return@withContext IptvResult.Failure(IptvError.Generic("Account not found"))
            val creds = getCredentials(entity)
                ?: return@withContext IptvResult.Failure(IptvError.AuthFailed)
            networkClient.fetchMovieDetail(
                serverUrl = entity.serverUrl,
                username = creds.username,
                password = creds.password,
                streamId = movie.streamId,
                fallbackName = movie.name,
                fallbackPoster = movie.streamIcon,
                fallbackExt = movie.containerExtension,
                fallbackRating = movie.rating,
            )
        }

    suspend fun fetchSeriesDetail(accountId: Long, series: SeriesEntity): IptvResult<SeriesDetailInfo> =
        withContext(Dispatchers.IO) {
            val entity = accountDao.getAccountById(accountId)
                ?: return@withContext IptvResult.Failure(IptvError.Generic("Account not found"))
            val creds = getCredentials(entity)
                ?: return@withContext IptvResult.Failure(IptvError.AuthFailed)
            if (ProviderType.fromString(entity.providerType) == ProviderType.M3U) {
                return@withContext IptvResult.Success(
                    SeriesDetailInfo(
                        seriesId = series.seriesId,
                        name = series.name,
                        plot = series.plot,
                        cast = series.cast,
                        director = series.director,
                        genre = series.genre,
                        releaseDate = series.releaseDate,
                        rating = series.rating,
                        coverUrl = series.cover,
                        backdropUrl = series.cover,
                        seasons = emptyList(),
                        episodesBySeason = emptyMap(),
                    )
                )
            }
            val res = networkClient.fetchSeriesDetail(
                serverUrl = entity.serverUrl,
                username = creds.username,
                password = creds.password,
                seriesId = series.seriesId,
                fallbackName = series.name,
                fallbackCover = series.cover,
                fallbackPlot = series.plot,
                fallbackCast = series.cast,
                fallbackDirector = series.director,
                fallbackGenre = series.genre,
                fallbackRelease = series.releaseDate,
                fallbackRating = series.rating,
            )
            if (res is IptvResult.Success) {
                val progressMap = seriesDao.getEpisodeProgressForSeries(accountId, series.seriesId)
                    .associateBy { it.episodeId }
                val mergedMap = res.data.episodesBySeason.mapValues { (_, list) ->
                    list.map { ep ->
                        val p = progressMap[ep.episodeId]
                        if (p != null) {
                            ep.copy(resumePositionMs = p.resumePositionMs, durationMs = p.durationMs)
                        } else ep
                    }
                }
                IptvResult.Success(res.data.copy(episodesBySeason = mergedMap))
            } else {
                res
            }
        }

    private suspend fun syncXtreamVodSilently(
        accountId: Long,
        serverUrl: String,
        username: String,
        password: String,
    ) {
        val stamp = System.currentTimeMillis()
        streamXtreamMoviesToRoom(accountId, serverUrl, username, password, stamp)
        streamXtreamSeriesToRoom(accountId, serverUrl, username, password, stamp)
    }

    // Favorites & Progress
    suspend fun toggleFavorite(accountId: Long, streamId: String, currentFavorite: Boolean) =
        withContext(Dispatchers.IO) {
            if (!currentFavorite) {
                val nextOrder = liveDao.getMaxFavoriteOrder(accountId) + 1
                liveDao.setFavoriteWithOrder(accountId, streamId, true, nextOrder)
            } else {
                liveDao.setFavorite(accountId, streamId, false)
            }
        }

    suspend fun setFavoriteGroup(accountId: Long, streamId: String, groupName: String) =
        withContext(Dispatchers.IO) {
            val cleaned = groupName.trim()
            if (cleaned.isNotEmpty()) {
                preferences.addFavoriteGroup(cleaned)
            }
            liveDao.setFavoriteGroup(accountId, streamId, cleaned)
        }

    suspend fun deleteFavoriteGroup(accountId: Long, groupName: String) =
        withContext(Dispatchers.IO) {
            liveDao.clearFavoriteGroup(accountId, groupName)
            preferences.removeFavoriteGroup(groupName)
        }

    suspend fun getDistinctFavoriteGroups(accountId: Long): List<String> =
        withContext(Dispatchers.IO) {
            val saved = preferences.state.first().favoriteGroups
            val inDb = liveDao.getDistinctFavoriteGroups(accountId)
            (saved + inDb).distinct()
        }

    /**
     * Moves a favorite channel one step up or down in the user's manual order.
     * Re-indexes all favorites sequentially so order stays gap-free and deterministic.
     */
    suspend fun moveFavoriteChannel(accountId: Long, streamId: String, moveUp: Boolean): Boolean =
        withContext(Dispatchers.IO) {
            val ordered = liveDao.getAllFavoritesOrdered(accountId).toMutableList()
            val idx = ordered.indexOfFirst { it.streamId == streamId }
            if (idx < 0) return@withContext false
            val targetIdx = if (moveUp) idx - 1 else idx + 1
            if (targetIdx !in ordered.indices) return@withContext false
            val item = ordered.removeAt(idx)
            ordered.add(targetIdx, item)
            database.withTransaction {
                ordered.forEachIndexed { index, ch ->
                    val newOrder = index + 1
                    if (ch.favOrder != newOrder) {
                        liveDao.setFavoriteOrder(accountId, ch.streamId, newOrder)
                    }
                }
            }
            true
        }

    /**
     * Lightweight one-time background backfill for databases upgraded from v4 -> v5
     * so Arabic-normalized search works immediately without forcing playlist re-sync.
     */
    suspend fun ensureSearchNamesBackfilled(accountId: Long) = withContext(Dispatchers.IO) {
        val batchSize = 400
        while (true) {
            val rows = liveDao.getChannelsMissingSearchName(accountId, batchSize)
            if (rows.isEmpty()) break
            database.withTransaction {
                rows.forEach { r ->
                    liveDao.updateSearchName(accountId, r.streamId, normalizeArabicSearch(r.name).ifEmpty { r.name.lowercase() })
                }
            }
            if (rows.size < batchSize) break
        }
        while (true) {
            val rows = movieDao.getMoviesMissingSearchName(accountId, batchSize)
            if (rows.isEmpty()) break
            database.withTransaction {
                rows.forEach { r ->
                    movieDao.updateSearchName(accountId, r.streamId, normalizeArabicSearch(r.name).ifEmpty { r.name.lowercase() })
                }
            }
            if (rows.size < batchSize) break
        }
        while (true) {
            val rows = seriesDao.getSeriesMissingSearchName(accountId, batchSize)
            if (rows.isEmpty()) break
            database.withTransaction {
                rows.forEach { r ->
                    seriesDao.updateSearchName(accountId, r.streamId, normalizeArabicSearch(r.name).ifEmpty { r.name.lowercase() })
                }
            }
            if (rows.size < batchSize) break
        }
    }

    // EPG, Catch-up & Reminders
    suspend fun fetchShortEpg(accountId: Long, streamId: String): List<EpgProgram> =
        withContext(Dispatchers.IO) {
            val entity = accountDao.getAccountById(accountId) ?: return@withContext emptyList()
            if (ProviderType.fromString(entity.providerType) != ProviderType.XTREAM) return@withContext emptyList()
            val creds = getCredentials(entity) ?: return@withContext emptyList()
            when (val res = networkClient.fetchShortEpg(entity.serverUrl, creds.username, creds.password, streamId, limit = 4)) {
                is IptvResult.Success -> res.data
                is IptvResult.Failure -> emptyList()
            }
        }

    suspend fun fetchFullDayEpg(accountId: Long, streamId: String): IptvResult<List<EpgProgram>> =
        withContext(Dispatchers.IO) {
            val entity = accountDao.getAccountById(accountId)
                ?: return@withContext IptvResult.Failure(IptvError.Generic("Account not found"))
            if (ProviderType.fromString(entity.providerType) != ProviderType.XTREAM) {
                return@withContext IptvResult.Success(emptyList())
            }
            val creds = getCredentials(entity)
                ?: return@withContext IptvResult.Failure(IptvError.AuthFailed)
            networkClient.fetchFullDayEpg(entity.serverUrl, creds.username, creds.password, streamId)
        }

    suspend fun buildCatchupUrl(
        accountId: Long,
        channel: LiveChannelEntity,
        program: EpgProgram,
        format: StreamFormat,
    ): String? = withContext(Dispatchers.IO) {
        if (!channel.tvArchive) return@withContext null
        val entity = accountDao.getAccountById(accountId) ?: return@withContext null
        if (ProviderType.fromString(entity.providerType) != ProviderType.XTREAM) return@withContext null
        val creds = getCredentials(entity) ?: return@withContext null
        networkClient.buildXtreamCatchupUrl(
            serverUrl = entity.serverUrl,
            username = creds.username,
            password = creds.password,
            streamId = channel.streamId,
            startEpochSec = program.startEpochSec,
            durationMinutes = program.durationMinutes,
            ext = format.ext,
        )
    }

    fun observeUpcomingReminders(accountId: Long): Flow<List<ProgramReminderEntity>> =
        reminderDao.observeUpcomingReminders(accountId, System.currentTimeMillis() / 1000L)

    suspend fun getRemindersForChannel(accountId: Long, streamId: String): List<ProgramReminderEntity> =
        withContext(Dispatchers.IO) {
            val now = System.currentTimeMillis() / 1000L
            reminderDao.deleteExpired(now)
            reminderDao.getRemindersForChannel(accountId, streamId, now)
        }

    suspend fun addProgramReminder(
        accountId: Long,
        channel: LiveChannelEntity,
        program: EpgProgram,
    ): ProgramReminderEntity = withContext(Dispatchers.IO) {
        val existing = reminderDao.findReminder(accountId, channel.streamId, program.startEpochSec)
        if (existing != null) return@withContext existing
        val entity = ProgramReminderEntity(
            accountId = accountId,
            streamId = channel.streamId,
            channelName = channel.name,
            title = program.title,
            startEpochSec = program.startEpochSec,
            endEpochSec = program.endEpochSec,
        )
        val newId = reminderDao.insert(entity)
        entity.copy(id = newId)
    }

    suspend fun removeProgramReminder(reminderId: Long) = withContext(Dispatchers.IO) {
        reminderDao.deleteById(reminderId)
    }

    suspend fun toggleMovieFavorite(accountId: Long, streamId: String, currentFavorite: Boolean) =
        movieDao.setFavorite(accountId, streamId, !currentFavorite)

    suspend fun toggleSeriesFavorite(accountId: Long, seriesId: String, currentFavorite: Boolean) =
        seriesDao.setFavorite(accountId, seriesId, !currentFavorite)

    suspend fun markChannelWatched(accountId: Long, streamId: String) =
        liveDao.markWatched(accountId, streamId, System.currentTimeMillis())

    suspend fun updateMovieProgress(accountId: Long, streamId: String, positionMs: Long, durationMs: Long) =
        movieDao.updateProgress(accountId, streamId, positionMs, durationMs, System.currentTimeMillis())

    suspend fun updateEpisodeProgress(
        accountId: Long,
        seriesId: String,
        seriesName: String,
        seriesCover: String,
        episode: EpisodeItem,
        positionMs: Long,
        durationMs: Long,
    ) {
        val now = System.currentTimeMillis()
        seriesDao.markWatched(accountId, seriesId, now)
        seriesDao.upsertEpisodeProgress(
            EpisodeProgressEntity(
                accountId = accountId,
                seriesId = seriesId,
                seriesName = seriesName,
                seriesCover = seriesCover,
                episodeId = episode.episodeId,
                seasonNumber = episode.seasonNumber,
                episodeNumber = episode.episodeNumber,
                episodeTitle = episode.title,
                containerExtension = episode.containerExtension,
                resumePositionMs = positionMs,
                durationMs = durationMs,
                lastWatchedAt = now,
            )
        )
    }

    suspend fun getMovie(accountId: Long, streamId: String): MovieEntity? =
        movieDao.getMovie(accountId, streamId)

    suspend fun getSeries(accountId: Long, seriesId: String): SeriesEntity? =
        seriesDao.getSeries(accountId, seriesId)

    suspend fun setAutoLogin(accountId: Long, enabled: Boolean) = withContext(Dispatchers.IO) {
        if (enabled) accountDao.clearOtherAutoLogins(accountId)
        accountDao.setAutoLogin(accountId, enabled)
    }

    suspend fun deleteAccount(accountId: Long) = withContext(Dispatchers.IO) {
        database.withTransaction {
            liveDao.clearChannels(accountId)
            liveDao.clearCategories(accountId)
            movieDao.clearMovies(accountId)
            movieDao.clearCategories(accountId)
            seriesDao.clearSeries(accountId)
            seriesDao.clearCategories(accountId)
            seriesDao.clearEpisodeProgress(accountId)
            reminderDao.clearForAccount(accountId)
            accountDao.deleteById(accountId)
        }
        val oldCreds = sessionCredentials.remove(accountId)
        val localPath = oldCreds?.m3uUrl?.takeIf { it.startsWith("local://") }?.removePrefix("local://")
        if (!localPath.isNullOrBlank()) {
            runCatching { java.io.File(localPath).delete() }
        }
        val prefs = preferences.state.first()
        if (prefs.activeAccountId == accountId) {
            preferences.setActiveAccountId(-1L)
        }
    }

    suspend fun signOutCurrent() = withContext(Dispatchers.IO) {
        val prefs = preferences.state.first()
        if (prefs.activeAccountId > 0L) {
            accountDao.setAutoLogin(prefs.activeAccountId, false)
            sessionCredentials.remove(prefs.activeAccountId)
        }
        preferences.setActiveAccountId(-1L)
    }

    suspend fun getDecryptedCredentialsForEdit(accountId: Long): Pair<AccountProfile, DecryptedCredentials?>? =
        withContext(Dispatchers.IO) {
            val entity = accountDao.getAccountById(accountId) ?: return@withContext null
            entity.toProfile() to getCredentials(entity)
        }

    suspend fun buildPlaybackUrl(accountId: Long, channel: LiveChannelEntity, format: StreamFormat): String? =
        withContext(Dispatchers.IO) {
            if (channel.directStreamUrl.isNotBlank()) return@withContext channel.directStreamUrl
            val entity = accountDao.getAccountById(accountId) ?: return@withContext null
            val creds = getCredentials(entity) ?: return@withContext null
            networkClient.buildXtreamLiveUrl(entity.serverUrl, creds.username, creds.password, channel.streamId, format.ext)
        }

    suspend fun getLiveCategoryName(accountId: Long, categoryId: String): String? =
        withContext(Dispatchers.IO) {
            if (categoryId.isBlank()) return@withContext null
            liveDao.getCategoryName(accountId, categoryId)
        }

    suspend fun buildMoviePlaybackUrl(accountId: Long, movie: MovieEntity, overrideExt: String? = null): String? =
        withContext(Dispatchers.IO) {
            if (movie.directStreamUrl.isNotBlank()) return@withContext movie.directStreamUrl
            val entity = accountDao.getAccountById(accountId) ?: return@withContext null
            val creds = getCredentials(entity) ?: return@withContext null
            val ext = overrideExt?.ifBlank { movie.containerExtension } ?: movie.containerExtension
            networkClient.buildXtreamMovieUrl(entity.serverUrl, creds.username, creds.password, movie.streamId, ext)
        }

    suspend fun buildEpisodePlaybackUrl(accountId: Long, episodeId: String, containerExt: String): String? =
        withContext(Dispatchers.IO) {
            val entity = accountDao.getAccountById(accountId) ?: return@withContext null
            val creds = getCredentials(entity) ?: return@withContext null
            networkClient.buildXtreamSeriesUrl(entity.serverUrl, creds.username, creds.password, episodeId, containerExt)
        }

    private fun getCredentials(entity: AccountEntity): DecryptedCredentials? {
        sessionCredentials[entity.id]?.let { return it }
        if (!entity.isRemembered) return null
        val creds = DecryptedCredentials(
            username = CredentialCrypto.decrypt(entity.usernameEncrypted),
            password = CredentialCrypto.decrypt(entity.passwordEncrypted),
            m3uUrl = CredentialCrypto.decrypt(entity.m3uUrlEncrypted),
        )
        val hasCreds = creds.m3uUrl.isNotBlank() || (creds.username.isNotBlank() && creds.password.isNotBlank())
        return if (hasCreds) {
            sessionCredentials[entity.id] = creds
            creds
        } else {
            null
        }
    }

    private fun safeEncrypt(value: String): String =
        if (value.isEmpty()) "" else CredentialCrypto.encrypt(value)

    private fun AccountEntity.toProfile(): AccountProfile = AccountProfile(
        id = id,
        profileName = profileName,
        providerType = ProviderType.fromString(providerType),
        serverUrl = serverUrl,
        status = status,
        expDateEpochSeconds = expDateEpochSeconds,
        activeConnections = activeConnections,
        maxConnections = maxConnections,
        isRemembered = isRemembered,
        isAutoLogin = isAutoLogin,
        lastSyncedAt = lastSyncedAt,
        createdAt = createdAt,
    )
}
