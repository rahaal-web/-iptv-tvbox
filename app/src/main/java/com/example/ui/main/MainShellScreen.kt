package com.example.ui.main

import android.widget.Toast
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
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.local.LiveChannelEntity
import com.example.data.local.MovieEntity
import com.example.data.local.SeriesEntity
import com.example.ui.components.RahaalAtmosphereBackground
import com.example.ui.theme.findActivity

@Composable
fun MainShellScreen(
    viewModel: MainViewModel,
    isTv: Boolean = false,
    onPlayChannel: (LiveChannelEntity, List<LiveChannelEntity>) -> Unit,
    onOpenMovie: (MovieEntity) -> Unit,
    onOpenSeries: (SeriesEntity) -> Unit,
    onManageAccounts: () -> Unit,
    onSignedOut: () -> Unit,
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

    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    var lastBackPressMs by remember { mutableLongStateOf(0L) }

    // Back returns to Home first; double-press Back within 2 seconds exits the app
    BackHandler {
        if (selectedDest != MainDestination.HOME) {
            viewModel.selectDestination(MainDestination.HOME)
        } else {
            val now = System.currentTimeMillis()
            if (now - lastBackPressMs <= 2_000L) {
                context.findActivity()?.finish()
            } else {
                lastBackPressMs = now
                Toast.makeText(
                    context,
                    context.getString(R.string.press_back_again_exit),
                    Toast.LENGTH_SHORT,
                ).show()
            }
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
                    snackbarHostState.showSnackbar(
                        context.getString(R.string.err_network_unreachable)
                    )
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
                    .windowInsetsPadding(WindowInsets.navigationBars),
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
                    )
                    MainDestination.SETTINGS -> SettingsScreen(
                        account = account,
                        languageCode = prefs.languageCode,
                        streamFormat = prefs.streamFormat,
                        showLogos = prefs.showLogos,
                        isRefreshing = refreshState.isRefreshing,
                        onBack = { viewModel.selectDestination(MainDestination.HOME) },
                        onLanguageChange = viewModel::setLanguage,
                        onStreamFormatChange = viewModel::setStreamFormat,
                        onShowLogosChange = viewModel::setShowLogos,
                        onAutoLoginChange = viewModel::setAutoLogin,
                        onRefreshPlaylist = viewModel::refreshPlaylist,
                        onManageAccounts = onManageAccounts,
                        onSignOut = { viewModel.signOut(onSignedOut) },
                    )
                }
            }
        }
    }
}
