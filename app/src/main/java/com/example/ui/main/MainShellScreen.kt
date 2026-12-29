package com.example.ui.main

import android.view.KeyEvent as AndroidKeyEvent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.core.preferences.ColorButtonAction
import com.example.data.local.LiveChannelEntity
import com.example.data.local.MovieEntity
import com.example.data.local.SeriesEntity
import com.example.ui.components.EpgGuideDialog
import com.example.ui.components.ExitConfirmDialog
import com.example.ui.components.FavoriteGroupDialog
import com.example.ui.components.QuickActionMenuDialog
import com.example.ui.components.QuickMenuTarget
import com.example.ui.components.RahaalAtmosphereBackground
import com.example.ui.components.RemoteGuideDialog
import com.example.ui.components.formatMessage
import com.example.ui.theme.findActivity
import kotlinx.coroutines.launch

@Composable
fun MainShellScreen(
    viewModel: MainViewModel,
    isTv: Boolean = false,
    onPlayChannel: (LiveChannelEntity, List<LiveChannelEntity>) -> Unit,
    onOpenMovie: (MovieEntity) -> Unit,
    onOpenSeries: (SeriesEntity) -> Unit,
    onManageAccounts: () -> Unit,
    onSignedOut: () -> Unit,
    onPlayCatchup: ((channelName: String, programTitle: String, url: String) -> Unit)? = null,
) {
    val prefs by viewModel.prefsState.collectAsStateWithLifecycle()
    val selectedDest by viewModel.selectedDestination.collectAsStateWithLifecycle()
    val account by viewModel.activeAccount.collectAsStateWithLifecycle()

    // Live TV paged state
    val liveCatPage by viewModel.liveCategoriesPage.collectAsStateWithLifecycle()
    val liveChanPage by viewModel.liveChannelsPage.collectAsStateWithLifecycle()
    val selectedCategoryId by viewModel.selectedCategoryId.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val channelCount by viewModel.channelCount.collectAsStateWithLifecycle()
    val favoriteCount by viewModel.favoriteCount.collectAsStateWithLifecycle()
    val favoriteChannels by viewModel.favoriteChannels.collectAsStateWithLifecycle()
    val recentChannels by viewModel.recentChannels.collectAsStateWithLifecycle()
    val lastFocusedChannelId by viewModel.lastFocusedChannelId.collectAsStateWithLifecycle()

    // Movies paged state
    val movieCatPage by viewModel.movieCategoriesPage.collectAsStateWithLifecycle()
    val moviesPage by viewModel.moviesPage.collectAsStateWithLifecycle()
    val selectedMovieCatId by viewModel.selectedMovieCategoryId.collectAsStateWithLifecycle()
    val movieSearchQuery by viewModel.movieSearchQuery.collectAsStateWithLifecycle()
    val movieCount by viewModel.movieCount.collectAsStateWithLifecycle()
    val recentMovies by viewModel.recentMovies.collectAsStateWithLifecycle()
    val continueMovies by viewModel.continueMovies.collectAsStateWithLifecycle()
    val lastFocusedMovieId by viewModel.lastFocusedMovieId.collectAsStateWithLifecycle()

    // Series paged state
    val seriesCatPage by viewModel.seriesCategoriesPage.collectAsStateWithLifecycle()
    val seriesPage by viewModel.seriesPage.collectAsStateWithLifecycle()
    val selectedSeriesCatId by viewModel.selectedSeriesCategoryId.collectAsStateWithLifecycle()
    val seriesSearchQuery by viewModel.seriesSearchQuery.collectAsStateWithLifecycle()
    val seriesCount by viewModel.seriesCount.collectAsStateWithLifecycle()
    val recentSeries by viewModel.recentSeries.collectAsStateWithLifecycle()
    val lastFocusedSeriesId by viewModel.lastFocusedSeriesId.collectAsStateWithLifecycle()

    val refreshState by viewModel.refreshState.collectAsStateWithLifecycle()
    val favoriteGroups by viewModel.favoriteGroups.collectAsStateWithLifecycle()
    val activeFavGroup by viewModel.activeFavGroup.collectAsStateWithLifecycle()
    val unifiedSearchQuery by viewModel.unifiedSearchQuery.collectAsStateWithLifecycle()
    val unifiedChannels by viewModel.unifiedChannels.collectAsStateWithLifecycle()
    val unifiedMovies by viewModel.unifiedMovies.collectAsStateWithLifecycle()
    val unifiedSeries by viewModel.unifiedSeries.collectAsStateWithLifecycle()
    val unifiedSearching by viewModel.unifiedSearching.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var quickMenuTarget by remember { mutableStateOf<QuickMenuTarget?>(null) }
    var epgDialogChannel by remember { mutableStateOf<LiveChannelEntity?>(null) }
    var favGroupDialogChannel by remember { mutableStateOf<LiveChannelEntity?>(null) }
    var showManageFavGroupsDialog by remember { mutableStateOf(false) }
    var showRemoteGuide by remember { mutableStateOf(false) }
    var showExitConfirm by remember { mutableStateOf(false) }
    var autoOpenLiveKeyboard by remember { mutableStateOf(false) }

    fun executeColorAction(action: ColorButtonAction) {
        when (action) {
            ColorButtonAction.NONE -> Unit
            ColorButtonAction.FAVORITES -> {
                viewModel.selectCategory(CAT_FAVORITES)
                viewModel.selectDestination(MainDestination.FAVORITES)
            }
            ColorButtonAction.SEARCH -> {
                viewModel.selectDestination(MainDestination.SEARCH)
            }
            ColorButtonAction.LAST_CHANNEL -> {
                scope.launch {
                    viewModel.getRecallChannel()?.let { onPlayChannel(it, emptyList()) }
                }
            }
            ColorButtonAction.LIVE_TV -> viewModel.selectDestination(MainDestination.LIVE_TV)
            ColorButtonAction.MOVIES -> viewModel.selectDestination(MainDestination.MOVIES)
            ColorButtonAction.SERIES -> viewModel.selectDestination(MainDestination.SERIES)
            ColorButtonAction.REFRESH -> viewModel.refreshPlaylist()
            ColorButtonAction.SETTINGS -> viewModel.selectDestination(MainDestination.SETTINGS)
            ColorButtonAction.REMOTE_GUIDE -> showRemoteGuide = true
        }
    }

    // Hierarchical Back: close overlays first, step up destinations, confirm exit on Home
    BackHandler {
        when {
            quickMenuTarget != null -> quickMenuTarget = null
            epgDialogChannel != null -> epgDialogChannel = null
            favGroupDialogChannel != null -> favGroupDialogChannel = null
            showManageFavGroupsDialog -> showManageFavGroupsDialog = false
            showRemoteGuide -> showRemoteGuide = false
            showExitConfirm -> showExitConfirm = false
            selectedDest == MainDestination.DIAGNOSTICS -> viewModel.selectDestination(MainDestination.SETTINGS)
            selectedDest == MainDestination.HOME -> showExitConfirm = true
            else -> viewModel.selectDestination(MainDestination.HOME)
        }
    }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is MainEvent.PlaylistRefreshed -> {
                    snackbarHostState.showSnackbar(
                        context.getString(R.string.playlist_synced, event.count)
                    )
                }
                is MainEvent.RefreshFailed -> {
                    snackbarHostState.showSnackbar(event.error.formatMessage(context))
                }
            }
        }
    }

    RahaalAtmosphereBackground {
        Scaffold(
            containerColor = Color.Transparent,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = WindowInsets.statusBars,
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .onPreviewKeyEvent { keyEvent ->
                        val native = keyEvent.nativeKeyEvent
                        if (native.action != AndroidKeyEvent.ACTION_DOWN) return@onPreviewKeyEvent false
                        val anyDialogOpen = quickMenuTarget != null ||
                            epgDialogChannel != null ||
                            favGroupDialogChannel != null ||
                            showManageFavGroupsDialog ||
                            showRemoteGuide ||
                            showExitConfirm
                        if (anyDialogOpen) return@onPreviewKeyEvent false
                        when (native.keyCode) {
                            AndroidKeyEvent.KEYCODE_MENU,
                            AndroidKeyEvent.KEYCODE_SETTINGS -> {
                                viewModel.selectDestination(MainDestination.SETTINGS)
                                true
                            }
                            AndroidKeyEvent.KEYCODE_INFO,
                            AndroidKeyEvent.KEYCODE_GUIDE -> {
                                showRemoteGuide = true
                                true
                            }
                            AndroidKeyEvent.KEYCODE_LAST_CHANNEL -> {
                                scope.launch {
                                    viewModel.getRecallChannel()?.let { onPlayChannel(it, emptyList()) }
                                }
                                true
                            }
                            AndroidKeyEvent.KEYCODE_CHANNEL_UP -> {
                                scope.launch {
                                    val ch = viewModel.getNextOrPrevChannel(next = true)
                                    if (ch != null) {
                                        viewModel.rememberFocusedChannel(ch.streamId)
                                        onPlayChannel(ch, emptyList())
                                    } else {
                                        viewModel.selectDestination(MainDestination.LIVE_TV)
                                    }
                                }
                                true
                            }
                            AndroidKeyEvent.KEYCODE_CHANNEL_DOWN -> {
                                scope.launch {
                                    val ch = viewModel.getNextOrPrevChannel(next = false)
                                    if (ch != null) {
                                        viewModel.rememberFocusedChannel(ch.streamId)
                                        onPlayChannel(ch, emptyList())
                                    } else {
                                        viewModel.selectDestination(MainDestination.LIVE_TV)
                                    }
                                }
                                true
                            }
                            AndroidKeyEvent.KEYCODE_PROG_RED -> {
                                executeColorAction(prefs.colorRedAction)
                                true
                            }
                            AndroidKeyEvent.KEYCODE_PROG_GREEN -> {
                                executeColorAction(prefs.colorGreenAction)
                                true
                            }
                            AndroidKeyEvent.KEYCODE_PROG_YELLOW -> {
                                executeColorAction(prefs.colorYellowAction)
                                true
                            }
                            AndroidKeyEvent.KEYCODE_PROG_BLUE -> {
                                executeColorAction(prefs.colorBlueAction)
                                true
                            }
                            else -> false
                        }
                    },
            ) {
                // Zero-animation instant screen switch for weak TV CPUs
                when (selectedDest) {
                    MainDestination.HOME -> HomeScreen(
                        account = account,
                        languageCode = prefs.languageCode,
                        channelCount = channelCount,
                        movieCount = movieCount,
                        seriesCount = seriesCount,
                        favoriteCount = favoriteCount,
                        recentChannels = recentChannels,
                        favoriteChannels = favoriteChannels,
                        continueMovies = continueMovies,
                        recentMovies = recentMovies,
                        recentSeries = recentSeries,
                        isRefreshing = refreshState.isRefreshing,
                        showLogos = prefs.showLogos,
                        initialScrollPosition = viewModel.homeScrollPos,
                        onSaveScrollPosition = { viewModel.homeScrollPos = it },
                        onLanguageChange = viewModel::setLanguage,
                        onRefresh = viewModel::refreshPlaylist,
                        onOpenSettings = { viewModel.selectDestination(MainDestination.SETTINGS) },
                        onNavigate = viewModel::selectDestination,
                        onPlayChannel = { ch ->
                            viewModel.rememberFocusedChannel(ch.streamId)
                            onPlayChannel(ch, emptyList())
                        },
                        onToggleFavorite = viewModel::toggleFavorite,
                        onOpenMovie = onOpenMovie,
                        onToggleMovieFavorite = viewModel::toggleMovieFavorite,
                        onOpenSeries = onOpenSeries,
                        onToggleSeriesFavorite = viewModel::toggleSeriesFavorite,
                        lastFocusedHomeDest = viewModel.lastFocusedHomeDest,
                        onSaveLastFocusedDest = { viewModel.lastFocusedHomeDest = it },
                        onOpenRemoteGuide = { showRemoteGuide = true },
                    )
                    MainDestination.LIVE_TV, MainDestination.FAVORITES -> LiveTvScreen(
                        categories = liveCatPage.items,
                        channels = liveChanPage.items,
                        totalChannelCount = liveChanPage.totalCount,
                        selectedCategoryId = if (selectedDest == MainDestination.FAVORITES) CAT_FAVORITES else selectedCategoryId,
                        searchQuery = searchQuery,
                        isRefreshing = refreshState.isRefreshing,
                        isLoadingMore = liveChanPage.isLoading,
                        hasMoreCategories = liveCatPage.hasMore,
                        hasMoreChannels = liveChanPage.hasMore,
                        showLogos = prefs.showLogos,
                        isTv = isTv,
                        lastFocusedChannelId = lastFocusedChannelId,
                        onLoadMoreCategories = viewModel::loadNextLiveCategoriesPage,
                        onLoadMoreChannels = viewModel::loadNextLiveChannelsPage,
                        onChannelFocused = viewModel::rememberFocusedChannel,
                        onBack = { viewModel.selectDestination(MainDestination.HOME) },
                        onSelectCategory = { catId ->
                            if (selectedDest == MainDestination.FAVORITES && catId != CAT_FAVORITES) {
                                viewModel.selectDestination(MainDestination.LIVE_TV)
                            }
                            viewModel.selectCategory(catId)
                        },
                        onSearchChange = viewModel::updateSearchQuery,
                        onRefresh = viewModel::refreshPlaylist,
                        onPlayChannel = { ch ->
                            viewModel.rememberFocusedChannel(ch.streamId)
                            onPlayChannel(ch, emptyList())
                        },
                        onToggleFavorite = viewModel::toggleFavorite,
                        onLongPressChannel = { ch ->
                            val prevId = viewModel.prefsState.value.previousLiveChannelId
                            val inFavorites = selectedDest == MainDestination.FAVORITES || selectedCategoryId == CAT_FAVORITES
                            quickMenuTarget = QuickMenuTarget(
                                title = ch.name,
                                subtitle = buildString {
                                    if (ch.num > 0) append("#${ch.num}")
                                    if (ch.favGroup.isNotBlank()) {
                                        if (isNotEmpty()) append(" · ")
                                        append(ch.favGroup)
                                    }
                                },
                                isFavorite = ch.isFavorite,
                                canRecallPrevious = prevId.isNotBlank() && prevId != ch.streamId,
                                onPlayOrOpen = {
                                    viewModel.rememberFocusedChannel(ch.streamId)
                                    onPlayChannel(ch, emptyList())
                                },
                                onToggleFavorite = { viewModel.toggleFavorite(ch) },
                                onRecallPrevious = {
                                    scope.launch {
                                        viewModel.getRecallChannel()?.let { onPlayChannel(it, emptyList()) }
                                    }
                                },
                                onOpenEpg = if (ch.directStreamUrl.isBlank()) ({ epgDialogChannel = ch }) else null,
                                onAssignFavGroup = { favGroupDialogChannel = ch },
                                onMoveUp = if (inFavorites && activeFavGroup.isBlank()) ({ viewModel.moveFavoriteChannel(ch, moveUp = true) }) else null,
                                onMoveDown = if (inFavorites && activeFavGroup.isBlank()) ({ viewModel.moveFavoriteChannel(ch, moveUp = false) }) else null,
                            )
                        },
                        languageCode = prefs.languageCode,
                        autoOpenKeyboard = autoOpenLiveKeyboard || viewModel.requestOpenSearchOnNextFrame,
                        onKeyboardAutoOpened = {
                            autoOpenLiveKeyboard = false
                            viewModel.requestOpenSearchOnNextFrame = false
                        },
                        favoriteGroups = favoriteGroups,
                        activeFavGroup = activeFavGroup,
                        onSelectFavGroup = viewModel::selectFavoriteGroup,
                        onOpenManageFavGroups = { showManageFavGroupsDialog = true },
                    )
                    MainDestination.SEARCH -> UnifiedSearchScreen(
                        query = unifiedSearchQuery,
                        searchHistory = prefs.searchHistory,
                        channels = unifiedChannels,
                        movies = unifiedMovies,
                        series = unifiedSeries,
                        isLoading = unifiedSearching,
                        showLogos = prefs.showLogos,
                        lowEndMode = prefs.lowEndMode,
                        languageCode = prefs.languageCode,
                        onQueryChange = viewModel::updateUnifiedSearchQuery,
                        onSubmitQuery = viewModel::submitUnifiedSearch,
                        onRemoveHistory = viewModel::removeSearchHistoryItem,
                        onClearHistory = viewModel::clearSearchHistory,
                        onPlayChannel = { ch ->
                            viewModel.rememberFocusedChannel(ch.streamId)
                            onPlayChannel(ch, emptyList())
                        },
                        onOpenMovie = onOpenMovie,
                        onOpenSeries = onOpenSeries,
                        onBack = { viewModel.selectDestination(MainDestination.HOME) },
                    )
                    MainDestination.MOVIES -> MoviesScreen(
                        categories = movieCatPage.items,
                        movies = moviesPage.items,
                        totalCount = moviesPage.totalCount,
                        selectedCategoryId = selectedMovieCatId,
                        searchQuery = movieSearchQuery,
                        isRefreshing = refreshState.isRefreshing || refreshState.isRefreshingMovies,
                        isLoadingMore = moviesPage.isLoading,
                        hasMoreCategories = movieCatPage.hasMore,
                        hasMoreMovies = moviesPage.hasMore,
                        showLogos = prefs.showLogos,
                        isTv = isTv,
                        lastFocusedId = lastFocusedMovieId,
                        onLoadMoreCategories = viewModel::loadNextMovieCategoriesPage,
                        onLoadMoreMovies = viewModel::loadNextMoviesPage,
                        onItemFocused = viewModel::rememberFocusedMovie,
                        onBack = { viewModel.selectDestination(MainDestination.HOME) },
                        onSelectCategory = viewModel::selectMovieCategory,
                        onSearchChange = viewModel::updateMovieSearchQuery,
                        onRefresh = viewModel::refreshMovies,
                        onOpenMovie = onOpenMovie,
                        onToggleFavorite = viewModel::toggleMovieFavorite,
                        onLongPressMovie = { movie ->
                            quickMenuTarget = QuickMenuTarget(
                                title = movie.name,
                                subtitle = movie.containerExtension.uppercase(),
                                isFavorite = movie.isFavorite,
                                onPlayOrOpen = { onOpenMovie(movie) },
                                onToggleFavorite = { viewModel.toggleMovieFavorite(movie) },
                            )
                        },
                        languageCode = prefs.languageCode,
                    )
                    MainDestination.SERIES -> SeriesScreen(
                        categories = seriesCatPage.items,
                        seriesList = seriesPage.items,
                        totalCount = seriesPage.totalCount,
                        selectedCategoryId = selectedSeriesCatId,
                        searchQuery = seriesSearchQuery,
                        isRefreshing = refreshState.isRefreshing || refreshState.isRefreshingSeries,
                        isLoadingMore = seriesPage.isLoading,
                        hasMoreCategories = seriesCatPage.hasMore,
                        hasMoreSeries = seriesPage.hasMore,
                        showLogos = prefs.showLogos,
                        isTv = isTv,
                        lastFocusedId = lastFocusedSeriesId,
                        onLoadMoreCategories = viewModel::loadNextSeriesCategoriesPage,
                        onLoadMoreSeries = viewModel::loadNextSeriesPage,
                        onItemFocused = viewModel::rememberFocusedSeries,
                        onBack = { viewModel.selectDestination(MainDestination.HOME) },
                        onSelectCategory = viewModel::selectSeriesCategory,
                        onSearchChange = viewModel::updateSeriesSearchQuery,
                        onRefresh = viewModel::refreshSeries,
                        onOpenSeries = onOpenSeries,
                        onToggleFavorite = viewModel::toggleSeriesFavorite,
                        onLongPressSeries = { series ->
                            quickMenuTarget = QuickMenuTarget(
                                title = series.name,
                                subtitle = series.releaseDate.take(4),
                                isFavorite = series.isFavorite,
                                onPlayOrOpen = { onOpenSeries(series) },
                                onToggleFavorite = { viewModel.toggleSeriesFavorite(series) },
                            )
                        },
                        languageCode = prefs.languageCode,
                    )
                    MainDestination.SETTINGS -> SettingsScreen(
                        account = account,
                        languageCode = prefs.languageCode,
                        streamFormat = prefs.streamFormat,
                        showLogos = prefs.showLogos,
                        lowEndMode = prefs.lowEndMode,
                        colorRedAction = prefs.colorRedAction,
                        colorGreenAction = prefs.colorGreenAction,
                        colorYellowAction = prefs.colorYellowAction,
                        colorBlueAction = prefs.colorBlueAction,
                        isRefreshing = refreshState.isRefreshing,
                        onBack = { viewModel.selectDestination(MainDestination.HOME) },
                        onLanguageChange = viewModel::setLanguage,
                        onStreamFormatChange = viewModel::setStreamFormat,
                        onShowLogosChange = viewModel::setShowLogos,
                        onLowEndModeChange = viewModel::setLowEndMode,
                        onColorButtonActionChange = viewModel::setColorButtonAction,
                        onOpenRemoteGuide = { showRemoteGuide = true },
                        onOpenDiagnostics = { viewModel.selectDestination(MainDestination.DIAGNOSTICS) },
                        onAutoLoginChange = viewModel::setAutoLogin,
                        onRefreshPlaylist = viewModel::refreshPlaylist,
                        onManageAccounts = onManageAccounts,
                        onSignOut = { viewModel.signOut(onSignedOut) },
                        bufferPreset = prefs.bufferPreset,
                        decoderMode = prefs.decoderMode,
                        subtitleSize = prefs.subtitleSize,
                        autoNextEpisode = prefs.autoNextEpisode,
                        skipIntroSeconds = prefs.skipIntroSeconds,
                        onBufferPresetChange = viewModel::setBufferPreset,
                        onDecoderModeChange = viewModel::setDecoderMode,
                        onSubtitleSizeChange = viewModel::setSubtitleSize,
                        onAutoNextEpisodeChange = viewModel::setAutoNextEpisode,
                        onSkipIntroSecondsChange = viewModel::setSkipIntroSeconds,
                    )
                    MainDestination.DIAGNOSTICS -> DiagnosticsScreen(
                        repository = viewModel.repository,
                        lowEndMode = prefs.lowEndMode,
                        isTv = isTv,
                        onBack = { viewModel.selectDestination(MainDestination.SETTINGS) },
                    )
                }

                quickMenuTarget?.let { target ->
                    QuickActionMenuDialog(
                        target = target,
                        onDismiss = { quickMenuTarget = null },
                    )
                }

                epgDialogChannel?.let { ch ->
                    EpgGuideDialog(
                        accountId = viewModel.activeAccountId.value,
                        channel = ch,
                        streamFormat = prefs.streamFormat,
                        repository = viewModel.repository,
                        onPlayCatchup = onPlayCatchup,
                        onDismiss = { epgDialogChannel = null },
                    )
                }

                favGroupDialogChannel?.let { ch ->
                    FavoriteGroupDialog(
                        channelName = ch.name,
                        currentGroup = ch.favGroup,
                        groups = favoriteGroups,
                        onSelectGroup = { grp -> viewModel.assignChannelToFavoriteGroup(ch, grp) },
                        onCreateGroup = viewModel::createFavoriteGroup,
                        onDeleteGroup = viewModel::deleteFavoriteGroup,
                        onDismiss = { favGroupDialogChannel = null },
                    )
                }

                if (showManageFavGroupsDialog) {
                    FavoriteGroupDialog(
                        channelName = "",
                        currentGroup = activeFavGroup,
                        groups = favoriteGroups,
                        onSelectGroup = { grp -> viewModel.selectFavoriteGroup(grp) },
                        onCreateGroup = viewModel::createFavoriteGroup,
                        onDeleteGroup = viewModel::deleteFavoriteGroup,
                        onDismiss = { showManageFavGroupsDialog = false },
                    )
                }

                if (showRemoteGuide) {
                    RemoteGuideDialog(
                        redAction = prefs.colorRedAction,
                        greenAction = prefs.colorGreenAction,
                        yellowAction = prefs.colorYellowAction,
                        blueAction = prefs.colorBlueAction,
                        onDismiss = { showRemoteGuide = false },
                    )
                }

                if (showExitConfirm) {
                    ExitConfirmDialog(
                        onConfirmExit = {
                            showExitConfirm = false
                            context.findActivity()?.finish()
                        },
                        onDismiss = { showExitConfirm = false },
                    )
                }
            }
        }
    }
}
