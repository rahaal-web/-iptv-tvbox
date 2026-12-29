package com.example.ui.main

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.preferences.AppPrefsState
import com.example.core.preferences.AspectRatioMode
import com.example.core.preferences.BufferPreset
import com.example.core.preferences.ColorButtonAction
import com.example.core.preferences.ColorButtonKey
import com.example.core.preferences.DecoderMode
import com.example.core.preferences.StreamFormat
import com.example.core.preferences.SubtitleSize
import com.example.data.local.EpisodeProgressEntity
import com.example.data.local.LiveCategoryEntity
import com.example.data.local.LiveChannelEntity
import com.example.data.local.MovieCategoryEntity
import com.example.data.local.MovieEntity
import com.example.data.local.SeriesCategoryEntity
import com.example.data.local.SeriesEntity
import com.example.data.model.AccountProfile
import com.example.data.model.IptvError
import com.example.data.model.IptvResult
import com.example.data.repository.IptvRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

const val CAT_ALL = "__ALL__"
const val CAT_FAVORITES = "__FAVORITES__"
const val CAT_RECENT = "__RECENT__"

const val PAGE_SIZE_CATEGORIES = 40
const val PAGE_SIZE_ITEMS = 40
const val PAGE_SIZE_ITEMS_LOW_END = 30
const val BACKGROUND_REFRESH_INTERVAL_MS = 6L * 60L * 60L * 1000L

enum class MainDestination {
    HOME, LIVE_TV, MOVIES, SERIES, FAVORITES, SEARCH, SETTINGS, DIAGNOSTICS
}

sealed interface MainEvent {
    data class PlaylistRefreshed(val count: Int) : MainEvent
    data class RefreshFailed(val error: IptvError) : MainEvent
}

data class RefreshUiState(
    val isRefreshing: Boolean = false,
    val isRefreshingMovies: Boolean = false,
    val isRefreshingSeries: Boolean = false,
    val error: IptvError? = null,
)

data class PagedListState<T>(
    val items: List<T> = emptyList(),
    val totalCount: Int = 0,
    val isLoading: Boolean = false,
    val hasMore: Boolean = false,
)

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModel(
    val repository: IptvRepository,
) : ViewModel() {

    val prefsState: StateFlow<AppPrefsState> = repository.preferences.state
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppPrefsState())

    private val _selectedDestination = MutableStateFlow(MainDestination.HOME)
    val selectedDestination: StateFlow<MainDestination> = _selectedDestination

    // Live TV filters
    private val _selectedCategoryId = MutableStateFlow(CAT_ALL)
    val selectedCategoryId: StateFlow<String> = _selectedCategoryId
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery

    // Movies filters
    private val _selectedMovieCategoryId = MutableStateFlow(CAT_ALL)
    val selectedMovieCategoryId: StateFlow<String> = _selectedMovieCategoryId
    private val _movieSearchQuery = MutableStateFlow("")
    val movieSearchQuery: StateFlow<String> = _movieSearchQuery

    // Series filters
    private val _selectedSeriesCategoryId = MutableStateFlow(CAT_ALL)
    val selectedSeriesCategoryId: StateFlow<String> = _selectedSeriesCategoryId
    private val _seriesSearchQuery = MutableStateFlow("")
    val seriesSearchQuery: StateFlow<String> = _seriesSearchQuery

    // Favorites custom group filter
    private val _activeFavGroup = MutableStateFlow("")
    val activeFavGroup: StateFlow<String> = _activeFavGroup
    private val _favoriteGroups = MutableStateFlow<List<String>>(emptyList())
    val favoriteGroups: StateFlow<List<String>> = _favoriteGroups

    // Unified cross-catalog search
    private val _unifiedSearchQuery = MutableStateFlow("")
    val unifiedSearchQuery: StateFlow<String> = _unifiedSearchQuery
    private val _unifiedChannels = MutableStateFlow<List<LiveChannelEntity>>(emptyList())
    val unifiedChannels: StateFlow<List<LiveChannelEntity>> = _unifiedChannels
    private val _unifiedMovies = MutableStateFlow<List<MovieEntity>>(emptyList())
    val unifiedMovies: StateFlow<List<MovieEntity>> = _unifiedMovies
    private val _unifiedSeries = MutableStateFlow<List<SeriesEntity>>(emptyList())
    val unifiedSeries: StateFlow<List<SeriesEntity>> = _unifiedSeries
    private val _unifiedSearching = MutableStateFlow(false)
    val unifiedSearching: StateFlow<Boolean> = _unifiedSearching
    private var unifiedSearchJob: Job? = null

    private val _refreshState = MutableStateFlow(RefreshUiState())
    val refreshState: StateFlow<RefreshUiState> = _refreshState

    // Paged list states (never loads full tables into RAM)
    private val _liveCategoriesPage = MutableStateFlow(PagedListState<LiveCategoryEntity>())
    val liveCategoriesPage: StateFlow<PagedListState<LiveCategoryEntity>> = _liveCategoriesPage

    private val _liveChannelsPage = MutableStateFlow(PagedListState<LiveChannelEntity>())
    val liveChannelsPage: StateFlow<PagedListState<LiveChannelEntity>> = _liveChannelsPage

    private val _movieCategoriesPage = MutableStateFlow(PagedListState<MovieCategoryEntity>())
    val movieCategoriesPage: StateFlow<PagedListState<MovieCategoryEntity>> = _movieCategoriesPage

    private val _moviesPage = MutableStateFlow(PagedListState<MovieEntity>())
    val moviesPage: StateFlow<PagedListState<MovieEntity>> = _moviesPage

    private val _seriesCategoriesPage = MutableStateFlow(PagedListState<SeriesCategoryEntity>())
    val seriesCategoriesPage: StateFlow<PagedListState<SeriesCategoryEntity>> = _seriesCategoriesPage

    private val _seriesPage = MutableStateFlow(PagedListState<SeriesEntity>())
    val seriesPage: StateFlow<PagedListState<SeriesEntity>> = _seriesPage

    // Last focused item IDs for reliable D-pad restoration
    private val _lastFocusedChannelId = MutableStateFlow("")
    val lastFocusedChannelId: StateFlow<String> = _lastFocusedChannelId

    private val _lastFocusedMovieId = MutableStateFlow("")
    val lastFocusedMovieId: StateFlow<String> = _lastFocusedMovieId

    private val _lastFocusedSeriesId = MutableStateFlow("")
    val lastFocusedSeriesId: StateFlow<String> = _lastFocusedSeriesId

    // Persisted scroll positions across detail/player navigation
    var homeScrollPos: SavedScrollPosition = SavedScrollPosition()
    var liveGridScrollPos: SavedScrollPosition = SavedScrollPosition()
    var liveCategoriesScrollPos: SavedScrollPosition = SavedScrollPosition()
    var moviesGridScrollPos: SavedScrollPosition = SavedScrollPosition()
    var movieCategoriesScrollPos: SavedScrollPosition = SavedScrollPosition()
    var seriesGridScrollPos: SavedScrollPosition = SavedScrollPosition()
    var seriesCategoriesScrollPos: SavedScrollPosition = SavedScrollPosition()
    var lastFocusedHomeDest: MainDestination = MainDestination.LIVE_TV
    var requestOpenSearchOnNextFrame: Boolean = false

    private val _events = MutableSharedFlow<MainEvent>()
    val events: SharedFlow<MainEvent> = _events

    private var autoSyncedMoviesForAccount: Long = -1L
    private var autoSyncedSeriesForAccount: Long = -1L
    private var bgRefreshedForAccount: Long = -1L
    private var restoredPrefsForAccount: Long = -1L

    private fun currentPageSize(): Int =
        if (prefsState.value.lowEndMode) PAGE_SIZE_ITEMS_LOW_END else PAGE_SIZE_ITEMS

    private var liveCatJob: Job? = null
    private var liveChanJob: Job? = null
    private var movieCatJob: Job? = null
    private var movieJob: Job? = null
    private var seriesCatJob: Job? = null
    private var seriesJob: Job? = null

    private var liveCatGen = 0
    private var liveChanGen = 0
    private var movieCatGen = 0
    private var movieGen = 0
    private var seriesCatGen = 0
    private var seriesGen = 0

    val activeAccountId: StateFlow<Long> = prefsState
        .map { it.activeAccountId }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), -1L)

    val activeAccount: StateFlow<AccountProfile?> = activeAccountId
        .flatMapLatest { id -> if (id > 0L) repository.observeAccount(id) else flowOf(null) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val allAccounts: StateFlow<List<AccountProfile>> = repository.observeAccounts()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Bounded counts & Home preview flows
    val channelCount: StateFlow<Int> = activeAccountId
        .flatMapLatest { id -> if (id > 0L) repository.observeChannelCount(id) else flowOf(0) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val categoryCount: StateFlow<Int> = activeAccountId
        .flatMapLatest { id -> if (id > 0L) repository.observeCategoryCount(id) else flowOf(0) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val favoriteCount: StateFlow<Int> = activeAccountId
        .flatMapLatest { id -> if (id > 0L) repository.observeFavoriteCount(id) else flowOf(0) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val favoriteChannels: StateFlow<List<LiveChannelEntity>> = activeAccountId
        .flatMapLatest { id -> if (id > 0L) repository.observeFavoriteChannelsPreview(id) else flowOf(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recentChannels: StateFlow<List<LiveChannelEntity>> = activeAccountId
        .flatMapLatest { id -> if (id > 0L) repository.observeRecent(id) else flowOf(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val movieCount: StateFlow<Int> = activeAccountId
        .flatMapLatest { id -> if (id > 0L) repository.observeMovieCount(id) else flowOf(0) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val movieCategoryCount: StateFlow<Int> = activeAccountId
        .flatMapLatest { id -> if (id > 0L) repository.observeMovieCategoryCount(id) else flowOf(0) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val recentMovies: StateFlow<List<MovieEntity>> = activeAccountId
        .flatMapLatest { id -> if (id > 0L) repository.observeRecentAddedMovies(id) else flowOf(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val continueMovies: StateFlow<List<MovieEntity>> = activeAccountId
        .flatMapLatest { id -> if (id > 0L) repository.observeContinueMovies(id) else flowOf(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val seriesCount: StateFlow<Int> = activeAccountId
        .flatMapLatest { id -> if (id > 0L) repository.observeSeriesCount(id) else flowOf(0) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val seriesCategoryCount: StateFlow<Int> = activeAccountId
        .flatMapLatest { id -> if (id > 0L) repository.observeSeriesCategoryCount(id) else flowOf(0) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val recentSeries: StateFlow<List<SeriesEntity>> = activeAccountId
        .flatMapLatest { id -> if (id > 0L) repository.observeRecentAddedSeries(id) else flowOf(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val continueEpisodes: StateFlow<List<EpisodeProgressEntity>> = activeAccountId
        .flatMapLatest { id -> if (id > 0L) repository.observeContinueEpisodes(id) else flowOf(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Convenience list projections for screens consuming paged slices
    val categories: StateFlow<List<LiveCategoryEntity>> = _liveCategoriesPage
        .map { it.items }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val displayedChannels: StateFlow<List<LiveChannelEntity>> = _liveChannelsPage
        .map { it.items }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val movieCategories: StateFlow<List<MovieCategoryEntity>> = _movieCategoriesPage
        .map { it.items }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val displayedMovies: StateFlow<List<MovieEntity>> = _moviesPage
        .map { it.items }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val seriesCategories: StateFlow<List<SeriesCategoryEntity>> = _seriesCategoriesPage
        .map { it.items }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val displayedSeries: StateFlow<List<SeriesEntity>> = _seriesPage
        .map { it.items }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        viewModelScope.launch {
            activeAccountId.collect { id ->
                if (id > 0L) {
                    if (restoredPrefsForAccount != id) {
                        restoredPrefsForAccount = id
                        val prefs = repository.preferences.state.first()
                        _selectedCategoryId.value = prefs.lastLiveCategoryId.ifBlank { CAT_ALL }
                        _lastFocusedChannelId.value = prefs.lastLiveChannelId
                        _selectedMovieCategoryId.value = prefs.lastMovieCategoryId.ifBlank { CAT_ALL }
                        _selectedSeriesCategoryId.value = prefs.lastSeriesCategoryId.ifBlank { CAT_ALL }
                    }
                    if (_selectedDestination.value == MainDestination.LIVE_TV ||
                        _selectedDestination.value == MainDestination.FAVORITES
                    ) {
                        resetAndLoadLiveCategories(id)
                        resetAndLoadLiveChannels(id, debounceMs = 0L)
                    }
                    // Non-blocking background refresh if cached playlist is older than 6 hours
                    if (bgRefreshedForAccount != id) {
                        bgRefreshedForAccount = id
                        launchBackgroundRefreshIfStale(id)
                        viewModelScope.launch {
                            repository.ensureSearchNamesBackfilled(id)
                            refreshFavoriteGroups(id)
                        }
                    }
                } else {
                    restoredPrefsForAccount = -1L
                    bgRefreshedForAccount = -1L
                    clearAllPagedStates()
                }
            }
        }
    }

    private fun clearAllPagedStates() {
        liveCatJob?.cancel()
        liveChanJob?.cancel()
        movieCatJob?.cancel()
        movieJob?.cancel()
        seriesCatJob?.cancel()
        seriesJob?.cancel()
        _liveCategoriesPage.value = PagedListState()
        _liveChannelsPage.value = PagedListState()
        _movieCategoriesPage.value = PagedListState()
        _moviesPage.value = PagedListState()
        _seriesCategoriesPage.value = PagedListState()
        _seriesPage.value = PagedListState()
    }

    // --- Live TV Paging ---

    fun resetAndLoadLiveCategories(accountId: Long = activeAccountId.value) {
        if (accountId <= 0L) return
        liveCatJob?.cancel()
        val gen = ++liveCatGen
        _liveCategoriesPage.value = PagedListState(isLoading = true)
        liveCatJob = viewModelScope.launch {
            val total = repository.observeCategoryCount(accountId).first()
            val page = repository.getLiveCategoriesPage(accountId, PAGE_SIZE_CATEGORIES, 0)
            if (gen == liveCatGen) {
                _liveCategoriesPage.value = PagedListState(
                    items = page,
                    totalCount = total,
                    isLoading = false,
                    hasMore = page.size < total && page.size == PAGE_SIZE_CATEGORIES,
                )
            }
        }
    }

    fun loadNextLiveCategoriesPage() {
        val accountId = activeAccountId.value
        val cur = _liveCategoriesPage.value
        if (accountId <= 0L || cur.isLoading || !cur.hasMore) return
        val gen = liveCatGen
        _liveCategoriesPage.update { it.copy(isLoading = true) }
        liveCatJob = viewModelScope.launch {
            val next = repository.getLiveCategoriesPage(accountId, PAGE_SIZE_CATEGORIES, cur.items.size)
            if (gen == liveCatGen) {
                val merged = cur.items + next
                _liveCategoriesPage.value = PagedListState(
                    items = merged,
                    totalCount = cur.totalCount,
                    isLoading = false,
                    hasMore = next.size == PAGE_SIZE_CATEGORIES && merged.size < cur.totalCount,
                )
            }
        }
    }

    fun resetAndLoadLiveChannels(
        accountId: Long = activeAccountId.value,
        categoryId: String = _selectedCategoryId.value,
        query: String = _searchQuery.value,
        debounceMs: Long = 0L,
    ) {
        if (accountId <= 0L) return
        liveChanJob?.cancel()
        val gen = ++liveChanGen
        liveChanJob = viewModelScope.launch {
            if (debounceMs > 0L) delay(debounceMs)
            _liveChannelsPage.update { it.copy(isLoading = true, items = if (debounceMs > 0L) it.items else emptyList()) }
            val pageSize = currentPageSize()
            val total = repository.getLiveChannelCountForFilter(accountId, categoryId, query, _activeFavGroup.value)
            val page = repository.getLiveChannelsPage(accountId, categoryId, query, pageSize, 0, _activeFavGroup.value)
            if (gen == liveChanGen) {
                _liveChannelsPage.value = PagedListState(
                    items = page,
                    totalCount = total,
                    isLoading = false,
                    hasMore = page.size < total && page.size == pageSize,
                )
            }
        }
    }

    fun loadNextLiveChannelsPage() {
        val accountId = activeAccountId.value
        val cur = _liveChannelsPage.value
        if (accountId <= 0L || cur.isLoading || !cur.hasMore) return
        val categoryId = _selectedCategoryId.value
        val query = _searchQuery.value
        val gen = liveChanGen
        val pageSize = currentPageSize()
        _liveChannelsPage.update { it.copy(isLoading = true) }
        liveChanJob = viewModelScope.launch {
            val next = repository.getLiveChannelsPage(accountId, categoryId, query, pageSize, cur.items.size, _activeFavGroup.value)
            if (gen == liveChanGen) {
                val merged = cur.items + next
                _liveChannelsPage.value = PagedListState(
                    items = merged,
                    totalCount = cur.totalCount,
                    isLoading = false,
                    hasMore = next.size == pageSize && merged.size < cur.totalCount,
                )
            }
        }
    }

    // --- Movies Paging ---

    fun resetAndLoadMovieCategories(accountId: Long = activeAccountId.value) {
        if (accountId <= 0L) return
        movieCatJob?.cancel()
        val gen = ++movieCatGen
        _movieCategoriesPage.value = PagedListState(isLoading = true)
        movieCatJob = viewModelScope.launch {
            val total = repository.observeMovieCategoryCount(accountId).first()
            val page = repository.getMovieCategoriesPage(accountId, PAGE_SIZE_CATEGORIES, 0)
            if (gen == movieCatGen) {
                _movieCategoriesPage.value = PagedListState(
                    items = page,
                    totalCount = total,
                    isLoading = false,
                    hasMore = page.size < total && page.size == PAGE_SIZE_CATEGORIES,
                )
            }
        }
    }

    fun loadNextMovieCategoriesPage() {
        val accountId = activeAccountId.value
        val cur = _movieCategoriesPage.value
        if (accountId <= 0L || cur.isLoading || !cur.hasMore) return
        val gen = movieCatGen
        _movieCategoriesPage.update { it.copy(isLoading = true) }
        movieCatJob = viewModelScope.launch {
            val next = repository.getMovieCategoriesPage(accountId, PAGE_SIZE_CATEGORIES, cur.items.size)
            if (gen == movieCatGen) {
                val merged = cur.items + next
                _movieCategoriesPage.value = PagedListState(
                    items = merged,
                    totalCount = cur.totalCount,
                    isLoading = false,
                    hasMore = next.size == PAGE_SIZE_CATEGORIES && merged.size < cur.totalCount,
                )
            }
        }
    }

    fun resetAndLoadMovies(
        accountId: Long = activeAccountId.value,
        categoryId: String = _selectedMovieCategoryId.value,
        query: String = _movieSearchQuery.value,
        debounceMs: Long = 0L,
    ) {
        if (accountId <= 0L) return
        movieJob?.cancel()
        val gen = ++movieGen
        movieJob = viewModelScope.launch {
            if (debounceMs > 0L) delay(debounceMs)
            _moviesPage.update { it.copy(isLoading = true, items = if (debounceMs > 0L) it.items else emptyList()) }
            val pageSize = currentPageSize()
            val total = repository.getMovieCountForFilter(accountId, categoryId, query)
            val page = repository.getMoviesPage(accountId, categoryId, query, pageSize, 0)
            if (gen == movieGen) {
                _moviesPage.value = PagedListState(
                    items = page,
                    totalCount = total,
                    isLoading = false,
                    hasMore = page.size < total && page.size == pageSize,
                )
            }
        }
    }

    fun loadNextMoviesPage() {
        val accountId = activeAccountId.value
        val cur = _moviesPage.value
        if (accountId <= 0L || cur.isLoading || !cur.hasMore) return
        val categoryId = _selectedMovieCategoryId.value
        val query = _movieSearchQuery.value
        val gen = movieGen
        val pageSize = currentPageSize()
        _moviesPage.update { it.copy(isLoading = true) }
        movieJob = viewModelScope.launch {
            val next = repository.getMoviesPage(accountId, categoryId, query, pageSize, cur.items.size)
            if (gen == movieGen) {
                val merged = cur.items + next
                _moviesPage.value = PagedListState(
                    items = merged,
                    totalCount = cur.totalCount,
                    isLoading = false,
                    hasMore = next.size == pageSize && merged.size < cur.totalCount,
                )
            }
        }
    }

    // --- Series Paging ---

    fun resetAndLoadSeriesCategories(accountId: Long = activeAccountId.value) {
        if (accountId <= 0L) return
        seriesCatJob?.cancel()
        val gen = ++seriesCatGen
        _seriesCategoriesPage.value = PagedListState(isLoading = true)
        seriesCatJob = viewModelScope.launch {
            val total = repository.observeSeriesCategoryCount(accountId).first()
            val page = repository.getSeriesCategoriesPage(accountId, PAGE_SIZE_CATEGORIES, 0)
            if (gen == seriesCatGen) {
                _seriesCategoriesPage.value = PagedListState(
                    items = page,
                    totalCount = total,
                    isLoading = false,
                    hasMore = page.size < total && page.size == PAGE_SIZE_CATEGORIES,
                )
            }
        }
    }

    fun loadNextSeriesCategoriesPage() {
        val accountId = activeAccountId.value
        val cur = _seriesCategoriesPage.value
        if (accountId <= 0L || cur.isLoading || !cur.hasMore) return
        val gen = seriesCatGen
        _seriesCategoriesPage.update { it.copy(isLoading = true) }
        seriesCatJob = viewModelScope.launch {
            val next = repository.getSeriesCategoriesPage(accountId, PAGE_SIZE_CATEGORIES, cur.items.size)
            if (gen == seriesCatGen) {
                val merged = cur.items + next
                _seriesCategoriesPage.value = PagedListState(
                    items = merged,
                    totalCount = cur.totalCount,
                    isLoading = false,
                    hasMore = next.size == PAGE_SIZE_CATEGORIES && merged.size < cur.totalCount,
                )
            }
        }
    }

    fun resetAndLoadSeries(
        accountId: Long = activeAccountId.value,
        categoryId: String = _selectedSeriesCategoryId.value,
        query: String = _seriesSearchQuery.value,
        debounceMs: Long = 0L,
    ) {
        if (accountId <= 0L) return
        seriesJob?.cancel()
        val gen = ++seriesGen
        seriesJob = viewModelScope.launch {
            if (debounceMs > 0L) delay(debounceMs)
            _seriesPage.update { it.copy(isLoading = true, items = if (debounceMs > 0L) it.items else emptyList()) }
            val pageSize = currentPageSize()
            val total = repository.getSeriesCountForFilter(accountId, categoryId, query)
            val page = repository.getSeriesPage(accountId, categoryId, query, pageSize, 0)
            if (gen == seriesGen) {
                _seriesPage.value = PagedListState(
                    items = page,
                    totalCount = total,
                    isLoading = false,
                    hasMore = page.size < total && page.size == pageSize,
                )
            }
        }
    }

    fun loadNextSeriesPage() {
        val accountId = activeAccountId.value
        val cur = _seriesPage.value
        if (accountId <= 0L || cur.isLoading || !cur.hasMore) return
        val categoryId = _selectedSeriesCategoryId.value
        val query = _seriesSearchQuery.value
        val gen = seriesGen
        val pageSize = currentPageSize()
        _seriesPage.update { it.copy(isLoading = true) }
        seriesJob = viewModelScope.launch {
            val next = repository.getSeriesPage(accountId, categoryId, query, pageSize, cur.items.size)
            if (gen == seriesGen) {
                val merged = cur.items + next
                _seriesPage.value = PagedListState(
                    items = merged,
                    totalCount = cur.totalCount,
                    isLoading = false,
                    hasMore = next.size == pageSize && merged.size < cur.totalCount,
                )
            }
        }
    }

    // --- Navigation & Filters ---

    fun selectDestination(dest: MainDestination) {
        val prev = _selectedDestination.value
        _selectedDestination.value = dest
        val id = activeAccountId.value
        if (id <= 0L) return

        when (dest) {
            MainDestination.LIVE_TV -> {
                if (_liveCategoriesPage.value.items.isEmpty()) resetAndLoadLiveCategories(id)
                if (prev == MainDestination.FAVORITES) {
                    val savedCat = prefsState.value.lastLiveCategoryId.ifBlank { CAT_ALL }
                    _selectedCategoryId.value = savedCat
                    resetAndLoadLiveChannels(id, savedCat, _searchQuery.value)
                } else if (_liveChannelsPage.value.items.isEmpty()) {
                    resetAndLoadLiveChannels(id)
                }
            }
            MainDestination.FAVORITES -> {
                _selectedCategoryId.value = CAT_FAVORITES
                _searchQuery.value = ""
                if (_liveCategoriesPage.value.items.isEmpty()) resetAndLoadLiveCategories(id)
                refreshFavoriteGroups(id)
                resetAndLoadLiveChannels(id, CAT_FAVORITES, "")
            }
            MainDestination.MOVIES -> {
                if (_movieCategoriesPage.value.items.isEmpty()) resetAndLoadMovieCategories(id)
                if (_moviesPage.value.items.isEmpty()) resetAndLoadMovies(id)
                if (movieCount.value == 0 && autoSyncedMoviesForAccount != id) {
                    autoSyncedMoviesForAccount = id
                    refreshMovies()
                }
            }
            MainDestination.SERIES -> {
                if (_seriesCategoriesPage.value.items.isEmpty()) resetAndLoadSeriesCategories(id)
                if (_seriesPage.value.items.isEmpty()) resetAndLoadSeries(id)
                if (seriesCount.value == 0 && autoSyncedSeriesForAccount != id) {
                    autoSyncedSeriesForAccount = id
                    refreshSeries()
                }
            }
            MainDestination.SEARCH -> {
                if (_unifiedSearchQuery.value.isNotBlank()) {
                    runUnifiedSearch(_unifiedSearchQuery.value, debounceMs = 0L)
                }
            }
            MainDestination.HOME, MainDestination.SETTINGS, MainDestination.DIAGNOSTICS -> Unit
        }
    }

    fun selectCategory(categoryId: String) {
        val changed = _selectedCategoryId.value != categoryId || _searchQuery.value.isNotEmpty()
        if (changed) {
            liveGridScrollPos = SavedScrollPosition()
            _lastFocusedChannelId.value = ""
        }
        _selectedCategoryId.value = categoryId
        _searchQuery.value = ""
        if (categoryId != CAT_FAVORITES) {
            viewModelScope.launch { repository.preferences.setLastLiveCategory(categoryId) }
        }
        resetAndLoadLiveChannels(categoryId = categoryId, query = "")
    }

    fun updateSearchQuery(query: String) {
        if (_searchQuery.value != query) {
            liveGridScrollPos = SavedScrollPosition()
            _searchQuery.value = query
            resetAndLoadLiveChannels(categoryId = _selectedCategoryId.value, query = query, debounceMs = 180L)
        }
    }

    fun rememberFocusedChannel(streamId: String) {
        if (streamId.isNotBlank() && _lastFocusedChannelId.value != streamId) {
            _lastFocusedChannelId.value = streamId
            viewModelScope.launch { repository.preferences.setLastLiveChannel(streamId) }
        }
    }

    fun selectMovieCategory(categoryId: String) {
        if (_selectedMovieCategoryId.value != categoryId || _movieSearchQuery.value.isNotEmpty()) {
            moviesGridScrollPos = SavedScrollPosition()
            _lastFocusedMovieId.value = ""
        }
        _selectedMovieCategoryId.value = categoryId
        _movieSearchQuery.value = ""
        viewModelScope.launch { repository.preferences.setLastMovieCategory(categoryId) }
        resetAndLoadMovies(categoryId = categoryId, query = "")
    }

    fun updateMovieSearchQuery(query: String) {
        if (_movieSearchQuery.value != query) {
            moviesGridScrollPos = SavedScrollPosition()
            _movieSearchQuery.value = query
            resetAndLoadMovies(categoryId = _selectedMovieCategoryId.value, query = query, debounceMs = 180L)
        }
    }

    fun rememberFocusedMovie(streamId: String) {
        if (streamId.isNotBlank()) _lastFocusedMovieId.value = streamId
    }

    fun selectSeriesCategory(categoryId: String) {
        if (_selectedSeriesCategoryId.value != categoryId || _seriesSearchQuery.value.isNotEmpty()) {
            seriesGridScrollPos = SavedScrollPosition()
            _lastFocusedSeriesId.value = ""
        }
        _selectedSeriesCategoryId.value = categoryId
        _seriesSearchQuery.value = ""
        viewModelScope.launch { repository.preferences.setLastSeriesCategory(categoryId) }
        resetAndLoadSeries(categoryId = categoryId, query = "")
    }

    fun updateSeriesSearchQuery(query: String) {
        if (_seriesSearchQuery.value != query) {
            seriesGridScrollPos = SavedScrollPosition()
            _seriesSearchQuery.value = query
            resetAndLoadSeries(categoryId = _selectedSeriesCategoryId.value, query = query, debounceMs = 180L)
        }
    }

    fun rememberFocusedSeries(seriesId: String) {
        if (seriesId.isNotBlank()) _lastFocusedSeriesId.value = seriesId
    }

    // --- Preferences ---

    fun setLanguage(code: String) { viewModelScope.launch { repository.preferences.setLanguage(code) } }
    fun setStreamFormat(format: StreamFormat) { viewModelScope.launch { repository.preferences.setStreamFormat(format) } }
    fun setAspectRatio(mode: AspectRatioMode) { viewModelScope.launch { repository.preferences.setAspectRatio(mode) } }
    fun setShowLogos(enabled: Boolean) { viewModelScope.launch { repository.preferences.setShowLogos(enabled) } }
    fun setLowEndMode(enabled: Boolean) { viewModelScope.launch { repository.preferences.setLowEndMode(enabled) } }
    fun setBufferPreset(preset: BufferPreset) { viewModelScope.launch { repository.preferences.setBufferPreset(preset) } }
    fun setDecoderMode(mode: DecoderMode) { viewModelScope.launch { repository.preferences.setDecoderMode(mode) } }
    fun setSubtitleSize(size: SubtitleSize) { viewModelScope.launch { repository.preferences.setSubtitleSize(size) } }
    fun setAutoNextEpisode(enabled: Boolean) { viewModelScope.launch { repository.preferences.setAutoNextEpisode(enabled) } }
    fun setSkipIntroSeconds(seconds: Int) { viewModelScope.launch { repository.preferences.setSkipIntroSeconds(seconds) } }
    fun setThemeMode(mode: com.example.core.preferences.ThemeMode) { viewModelScope.launch { repository.preferences.setThemeMode(mode) } }
    fun setAccentColor(preset: com.example.core.preferences.AccentColorPreset) { viewModelScope.launch { repository.preferences.setAccentColor(preset) } }
    fun setFontScalePreset(preset: com.example.core.preferences.FontScalePreset) { viewModelScope.launch { repository.preferences.setFontScalePreset(preset) } }
    fun setCatalogViewMode(mode: com.example.core.preferences.CatalogViewMode) { viewModelScope.launch { repository.preferences.setCatalogViewMode(mode) } }
    fun toggleCatalogViewMode() {
        val next = if (prefsState.value.catalogViewMode == com.example.core.preferences.CatalogViewMode.GRID) {
            com.example.core.preferences.CatalogViewMode.LIST
        } else {
            com.example.core.preferences.CatalogViewMode.GRID
        }
        setCatalogViewMode(next)
    }
    fun setSimpleHomeMode(enabled: Boolean) { viewModelScope.launch { repository.preferences.setSimpleHomeMode(enabled) } }
    fun setShowClockOverlay(enabled: Boolean) { viewModelScope.launch { repository.preferences.setShowClockOverlay(enabled) } }
    fun setOpenLastChannelOnLaunch(enabled: Boolean) { viewModelScope.launch { repository.preferences.setOpenLastChannelOnLaunch(enabled) } }
    fun setKidsMode(enabled: Boolean) { viewModelScope.launch { repository.preferences.setKidsMode(enabled) } }
    fun setLockSettings(locked: Boolean) { viewModelScope.launch { repository.preferences.setLockSettings(locked) } }
    fun toggleLockedSection(sectionKey: String) { viewModelScope.launch { repository.preferences.toggleLockedSection(sectionKey) } }

    fun setParentalPin(rawPin: String): Boolean {
        if (!com.example.core.security.ParentalPinCrypto.isValidPinFormat(rawPin)) return false
        val hash = com.example.core.security.ParentalPinCrypto.hashPin(rawPin)
        viewModelScope.launch { repository.preferences.setParentalPinHash(hash) }
        return true
    }

    fun clearParentalPin() {
        viewModelScope.launch { repository.preferences.setParentalPinHash("") }
    }

    fun verifyParentalPin(rawPin: String): Boolean =
        com.example.core.security.ParentalPinCrypto.verifyPin(rawPin, prefsState.value.parentalPinHash)

    fun isSectionLocked(dest: MainDestination): Boolean {
        val prefs = prefsState.value
        if (!prefs.hasParentalPin) return false
        return when (dest) {
            MainDestination.SETTINGS, MainDestination.DIAGNOSTICS -> prefs.lockSettings
            MainDestination.LIVE_TV -> com.example.core.preferences.LOCK_KEY_LIVE_TV in prefs.lockedSections
            MainDestination.MOVIES -> com.example.core.preferences.LOCK_KEY_MOVIES in prefs.lockedSections
            MainDestination.SERIES -> com.example.core.preferences.LOCK_KEY_SERIES in prefs.lockedSections
            MainDestination.FAVORITES -> com.example.core.preferences.LOCK_KEY_FAVORITES in prefs.lockedSections
            MainDestination.SEARCH -> com.example.core.preferences.LOCK_KEY_SEARCH in prefs.lockedSections
            MainDestination.HOME -> false
        }
    }

    fun addUserProfile(name: String, colorIndex: Int, isKids: Boolean) {
        viewModelScope.launch { repository.preferences.addProfile(name, colorIndex, isKids) }
    }

    fun deleteUserProfile(profileId: String) {
        viewModelScope.launch { repository.preferences.deleteProfile(profileId) }
    }

    fun selectUserProfile(profileId: String) {
        viewModelScope.launch { repository.preferences.setActiveProfile(profileId) }
    }

    fun switchToAccountQuick(accountId: Long) {
        if (accountId == activeAccountId.value) return
        viewModelScope.launch {
            clearAllPagedStates()
            repository.switchAccount(accountId)
            _selectedDestination.value = MainDestination.HOME
        }
    }

    suspend fun applyBackupPrefs(restored: com.example.core.preferences.AppPreferences.RestoredSafePrefs) {
        repository.preferences.applyRestoredSafePrefs(restored)
    }

    fun setColorButtonAction(key: ColorButtonKey, action: ColorButtonAction) {
        viewModelScope.launch { repository.preferences.setColorButtonAction(key, action) }
    }

    fun setPreviousLiveChannel(streamId: String) {
        if (streamId.isNotBlank()) {
            viewModelScope.launch { repository.preferences.setPreviousLiveChannel(streamId) }
        }
    }

    suspend fun getRecallChannel(): LiveChannelEntity? {
        val accountId = activeAccountId.value
        if (accountId <= 0L) return null
        val prefs = prefsState.value
        val targetId = prefs.previousLiveChannelId.ifBlank { prefs.lastLiveChannelId }
        if (targetId.isBlank()) return null
        return repository.getChannelById(accountId, targetId)
    }

    suspend fun getNextOrPrevChannel(next: Boolean): LiveChannelEntity? {
        val accountId = activeAccountId.value
        if (accountId <= 0L) return null
        val prefs = prefsState.value
        val currentId = _lastFocusedChannelId.value.ifBlank { prefs.lastLiveChannelId }
        val current = if (currentId.isNotBlank()) repository.getChannelById(accountId, currentId) else null
        return repository.getAdjacentChannel(
            accountId = accountId,
            categoryId = _selectedCategoryId.value,
            currentNum = current?.num ?: if (next) 0 else Int.MAX_VALUE,
            next = next,
        )
    }

    fun setAutoLogin(enabled: Boolean) {
        val id = activeAccount.value?.id ?: return
        viewModelScope.launch { repository.setAutoLogin(id, enabled) }
    }

    // --- Favorites (optimistic in-memory update for instant RecyclerView response) ---

    fun toggleFavorite(channel: LiveChannelEntity) {
        val newFav = !channel.isFavorite
        _liveChannelsPage.update { state ->
            state.copy(
                items = state.items.map {
                    if (it.streamId == channel.streamId && it.accountId == channel.accountId) {
                        it.copy(isFavorite = newFav)
                    } else it
                }
            )
        }
        viewModelScope.launch {
            repository.toggleFavorite(channel.accountId, channel.streamId, channel.isFavorite)
        }
    }

    fun toggleMovieFavorite(movie: MovieEntity) {
        val newFav = !movie.isFavorite
        _moviesPage.update { state ->
            state.copy(
                items = state.items.map {
                    if (it.streamId == movie.streamId && it.accountId == movie.accountId) {
                        it.copy(isFavorite = newFav)
                    } else it
                }
            )
        }
        viewModelScope.launch {
            repository.toggleMovieFavorite(movie.accountId, movie.streamId, movie.isFavorite)
        }
    }

    fun toggleSeriesFavorite(series: SeriesEntity) {
        val newFav = !series.isFavorite
        _seriesPage.update { state ->
            state.copy(
                items = state.items.map {
                    if (it.seriesId == series.seriesId && it.accountId == series.accountId) {
                        it.copy(isFavorite = newFav)
                    } else it
                }
            )
        }
        viewModelScope.launch {
            repository.toggleSeriesFavorite(series.accountId, series.seriesId, series.isFavorite)
        }
    }

    // --- Favorite Groups & Manual Sorting ---

    fun refreshFavoriteGroups(accountId: Long = activeAccountId.value) {
        if (accountId <= 0L) return
        viewModelScope.launch {
            _favoriteGroups.value = repository.getDistinctFavoriteGroups(accountId)
        }
    }

    fun selectFavoriteGroup(groupName: String) {
        _activeFavGroup.value = groupName
        liveGridScrollPos = SavedScrollPosition()
        resetAndLoadLiveChannels(categoryId = CAT_FAVORITES, query = "")
    }

    fun createFavoriteGroup(groupName: String) {
        val cleaned = groupName.trim()
        if (cleaned.isEmpty()) return
        viewModelScope.launch {
            repository.preferences.addFavoriteGroup(cleaned)
            refreshFavoriteGroups()
        }
    }

    fun deleteFavoriteGroup(groupName: String) {
        val id = activeAccountId.value
        if (id <= 0L) return
        viewModelScope.launch {
            repository.deleteFavoriteGroup(id, groupName)
            if (_activeFavGroup.value == groupName) {
                _activeFavGroup.value = ""
            }
            refreshFavoriteGroups(id)
            if (_selectedCategoryId.value == CAT_FAVORITES) {
                resetAndLoadLiveChannels(id, CAT_FAVORITES, "")
            }
        }
    }

    fun assignChannelToFavoriteGroup(channel: LiveChannelEntity, groupName: String) {
        val cleaned = groupName.trim()
        _liveChannelsPage.update { state ->
            state.copy(
                items = state.items.map {
                    if (it.streamId == channel.streamId && it.accountId == channel.accountId) {
                        it.copy(favGroup = cleaned)
                    } else it
                }
            )
        }
        viewModelScope.launch {
            repository.setFavoriteGroup(channel.accountId, channel.streamId, cleaned)
            refreshFavoriteGroups(channel.accountId)
            if (_selectedCategoryId.value == CAT_FAVORITES && _activeFavGroup.value.isNotEmpty() && _activeFavGroup.value != cleaned) {
                resetAndLoadLiveChannels(channel.accountId, CAT_FAVORITES, "")
            }
        }
    }

    fun moveFavoriteChannel(channel: LiveChannelEntity, moveUp: Boolean) {
        viewModelScope.launch {
            val moved = repository.moveFavoriteChannel(channel.accountId, channel.streamId, moveUp)
            if (moved && _selectedCategoryId.value == CAT_FAVORITES) {
                resetAndLoadLiveChannels(channel.accountId, CAT_FAVORITES, "")
            }
        }
    }

    // --- Unified Search & History ---

    fun updateUnifiedSearchQuery(query: String) {
        _unifiedSearchQuery.value = query
        runUnifiedSearch(query, debounceMs = 200L)
    }

    fun submitUnifiedSearch(query: String) {
        val cleaned = query.trim()
        if (cleaned.length >= 2) {
            viewModelScope.launch { repository.preferences.addSearchHistory(cleaned) }
        }
        runUnifiedSearch(cleaned, debounceMs = 0L)
    }

    fun removeSearchHistoryItem(query: String) {
        viewModelScope.launch { repository.preferences.removeSearchHistoryItem(query) }
    }

    fun clearSearchHistory() {
        viewModelScope.launch { repository.preferences.clearSearchHistory() }
    }

    private fun runUnifiedSearch(query: String, debounceMs: Long) {
        val id = activeAccountId.value
        unifiedSearchJob?.cancel()
        val trimmed = query.trim()
        if (id <= 0L || trimmed.isEmpty()) {
            _unifiedChannels.value = emptyList()
            _unifiedMovies.value = emptyList()
            _unifiedSeries.value = emptyList()
            _unifiedSearching.value = false
            return
        }
        unifiedSearchJob = viewModelScope.launch {
            if (debounceMs > 0L) delay(debounceMs)
            _unifiedSearching.value = true
            val limit = 24
            val ch = repository.getLiveChannelsPage(id, CAT_ALL, trimmed, limit, 0)
            val mv = repository.getMoviesPage(id, CAT_ALL, trimmed, limit, 0)
            val sr = repository.getSeriesPage(id, CAT_ALL, trimmed, limit, 0)
            _unifiedChannels.value = ch
            _unifiedMovies.value = mv
            _unifiedSeries.value = sr
            _unifiedSearching.value = false
        }
    }

    // --- Refresh / Sync (streaming into Room on IO thread) ---

    private fun launchBackgroundRefreshIfStale(accountId: Long) {
        viewModelScope.launch {
            val account = repository.observeAccount(accountId).first() ?: return@launch
            val cachedCount = repository.observeChannelCount(accountId).first()
            val ageMs = System.currentTimeMillis() - account.lastSyncedAt
            // Keep cached data visible; only refresh silently in background when stale & already cached
            if (cachedCount > 0 && ageMs > BACKGROUND_REFRESH_INTERVAL_MS && !_refreshState.value.isRefreshing) {
                _refreshState.update { it.copy(isRefreshing = true, error = null) }
                when (val res = repository.refreshPlaylist(accountId)) {
                    is IptvResult.Success -> {
                        _refreshState.update { it.copy(isRefreshing = false) }
                        if (_selectedDestination.value == MainDestination.LIVE_TV ||
                            _selectedDestination.value == MainDestination.FAVORITES
                        ) {
                            resetAndLoadLiveCategories(accountId)
                            resetAndLoadLiveChannels(accountId, debounceMs = 150L)
                        }
                    }
                    is IptvResult.Failure -> {
                        _refreshState.update { it.copy(isRefreshing = false) }
                    }
                }
            }
        }
    }

    fun refreshPlaylist() {
        val id = activeAccountId.value
        if (id <= 0L || _refreshState.value.isRefreshing) return
        viewModelScope.launch {
            _refreshState.update { it.copy(isRefreshing = true, error = null) }
            when (val res = repository.refreshPlaylist(id)) {
                is IptvResult.Success -> {
                    _refreshState.update { it.copy(isRefreshing = false) }
                    resetAndLoadLiveCategories(id)
                    resetAndLoadLiveChannels(id)
                    if (_selectedDestination.value == MainDestination.MOVIES) {
                        resetAndLoadMovieCategories(id)
                        resetAndLoadMovies(id)
                    }
                    if (_selectedDestination.value == MainDestination.SERIES) {
                        resetAndLoadSeriesCategories(id)
                        resetAndLoadSeries(id)
                    }
                    _events.emit(MainEvent.PlaylistRefreshed(res.data))
                }
                is IptvResult.Failure -> {
                    _refreshState.update { it.copy(isRefreshing = false, error = res.error) }
                    _events.emit(MainEvent.RefreshFailed(res.error))
                }
            }
        }
    }

    fun refreshMovies() {
        val id = activeAccountId.value
        if (id <= 0L || _refreshState.value.isRefreshingMovies) return
        viewModelScope.launch {
            _refreshState.update { it.copy(isRefreshingMovies = true) }
            when (val res = repository.refreshMovies(id)) {
                is IptvResult.Success -> {
                    _refreshState.update { it.copy(isRefreshingMovies = false) }
                    resetAndLoadMovieCategories(id)
                    resetAndLoadMovies(id)
                    _events.emit(MainEvent.PlaylistRefreshed(res.data))
                }
                is IptvResult.Failure -> {
                    _refreshState.update { it.copy(isRefreshingMovies = false, error = res.error) }
                    _events.emit(MainEvent.RefreshFailed(res.error))
                }
            }
        }
    }

    fun refreshSeries() {
        val id = activeAccountId.value
        if (id <= 0L || _refreshState.value.isRefreshingSeries) return
        viewModelScope.launch {
            _refreshState.update { it.copy(isRefreshingSeries = true) }
            when (val res = repository.refreshSeries(id)) {
                is IptvResult.Success -> {
                    _refreshState.update { it.copy(isRefreshingSeries = false) }
                    resetAndLoadSeriesCategories(id)
                    resetAndLoadSeries(id)
                    _events.emit(MainEvent.PlaylistRefreshed(res.data))
                }
                is IptvResult.Failure -> {
                    _refreshState.update { it.copy(isRefreshingSeries = false, error = res.error) }
                    _events.emit(MainEvent.RefreshFailed(res.error))
                }
            }
        }
    }

    fun signOut(onSignedOut: () -> Unit) {
        viewModelScope.launch {
            repository.signOutCurrent()
            _selectedDestination.value = MainDestination.HOME
            _selectedCategoryId.value = CAT_ALL
            _selectedMovieCategoryId.value = CAT_ALL
            _selectedSeriesCategoryId.value = CAT_ALL
            _searchQuery.value = ""
            _movieSearchQuery.value = ""
            _seriesSearchQuery.value = ""
            _lastFocusedChannelId.value = ""
            _lastFocusedMovieId.value = ""
            _lastFocusedSeriesId.value = ""
            homeScrollPos = SavedScrollPosition()
            liveGridScrollPos = SavedScrollPosition()
            liveCategoriesScrollPos = SavedScrollPosition()
            moviesGridScrollPos = SavedScrollPosition()
            movieCategoriesScrollPos = SavedScrollPosition()
            seriesGridScrollPos = SavedScrollPosition()
            seriesCategoriesScrollPos = SavedScrollPosition()
            autoSyncedMoviesForAccount = -1L
            autoSyncedSeriesForAccount = -1L
            restoredPrefsForAccount = -1L
            clearAllPagedStates()
            onSignedOut()
        }
    }

    class Factory(private val repository: IptvRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MainViewModel(repository) as T
        }
    }
}
