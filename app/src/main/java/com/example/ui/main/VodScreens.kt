package com.example.ui.main

import android.app.Activity
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.recyclerview.widget.RecyclerView
import com.example.R
import com.example.data.local.MovieCategoryEntity
import com.example.data.local.MovieEntity
import com.example.data.local.SeriesCategoryEntity
import com.example.data.local.SeriesEntity
import com.example.ui.components.OnScreenKeyboardDialog
import com.example.ui.components.launchVoiceSearch
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.CardSurface
import com.example.ui.theme.ElectricPurple
import com.example.ui.theme.LocalLowEndMode
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.PurpleGlow
import com.example.ui.theme.SoftOrchid
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.remoteFocus

@Composable
fun MoviesScreen(
    categories: List<MovieCategoryEntity>,
    movies: List<MovieEntity>,
    totalCount: Int,
    selectedCategoryId: String,
    searchQuery: String,
    isRefreshing: Boolean,
    isLoadingMore: Boolean,
    hasMoreCategories: Boolean,
    hasMoreMovies: Boolean,
    showLogos: Boolean,
    isTv: Boolean,
    lastFocusedId: String,
    onLoadMoreCategories: () -> Unit,
    onLoadMoreMovies: () -> Unit,
    onItemFocused: (String) -> Unit,
    onBack: () -> Unit,
    onSelectCategory: (String) -> Unit,
    onSearchChange: (String) -> Unit,
    onRefresh: () -> Unit,
    onOpenMovie: (MovieEntity) -> Unit,
    onToggleFavorite: (MovieEntity) -> Unit,
    onLongPressMovie: (MovieEntity) -> Unit = onToggleFavorite,
    languageCode: String = "en",
    viewMode: com.example.core.preferences.CatalogViewMode = com.example.core.preferences.CatalogViewMode.GRID,
    onToggleViewMode: () -> Unit = {},
    kidsMode: Boolean = false,
) {
    val allLabel = stringResource(R.string.category_all_movies)
    val favLabel = stringResource(R.string.category_favorites)
    val recentLabel = stringResource(R.string.continue_watching)

    val combined = remember(categories, allLabel, favLabel, recentLabel) {
        buildList {
            add(TvCategoryItem(CAT_ALL, allLabel))
            add(TvCategoryItem(CAT_FAVORITES, favLabel))
            add(TvCategoryItem(CAT_RECENT, recentLabel))
            categories.forEach { add(TvCategoryItem(it.categoryId, it.name)) }
        }
    }

    val tiles = remember(movies) {
        movies.map { m ->
            val progress = if (m.durationMs > 0L && m.resumePositionMs > 0L) {
                (m.resumePositionMs.toFloat() / m.durationMs.toFloat()).coerceIn(0f, 1f)
            } else 0f
            TvVodTileItem(
                id = m.streamId,
                title = m.name,
                imageUrl = m.streamIcon,
                rating = m.rating,
                subtitle = m.containerExtension.uppercase(),
                isFavorite = m.isFavorite,
                progressFraction = progress,
            )
        }
    }

    val movieMap = remember(movies) { movies.associateBy { it.streamId } }

    VodBrowserLayout(
        title = stringResource(R.string.movies_title),
        icon = Icons.Rounded.Movie,
        countText = stringResource(R.string.movies_count, if (totalCount > 0) totalCount else movies.size),
        searchHint = stringResource(R.string.search_movies_hint),
        emptyTitle = stringResource(R.string.empty_movies_title),
        emptyDesc = stringResource(R.string.empty_movies_desc),
        categories = combined,
        tiles = tiles,
        selectedCategoryId = selectedCategoryId,
        searchQuery = searchQuery,
        isRefreshing = isRefreshing,
        isLoadingMore = isLoadingMore,
        hasMoreCategories = hasMoreCategories,
        hasMoreItems = hasMoreMovies,
        showLogos = showLogos,
        isTv = isTv,
        lastFocusedId = lastFocusedId,
        gridTag = "movies_grid",
        onLoadMoreCategories = onLoadMoreCategories,
        onLoadMoreItems = onLoadMoreMovies,
        onItemFocused = onItemFocused,
        onBack = onBack,
        onSelectCategory = onSelectCategory,
        onSearchChange = onSearchChange,
        onRefresh = onRefresh,
        onOpenItem = { tile -> movieMap[tile.id]?.let(onOpenMovie) },
        onToggleFavorite = { tile -> movieMap[tile.id]?.let(onToggleFavorite) },
        onLongPress = { tile -> movieMap[tile.id]?.let(onLongPressMovie) },
        languageCode = languageCode,
        viewMode = viewMode,
        onToggleViewMode = onToggleViewMode,
        kidsMode = kidsMode,
    )
}

@Composable
fun SeriesScreen(
    categories: List<SeriesCategoryEntity>,
    seriesList: List<SeriesEntity>,
    totalCount: Int,
    selectedCategoryId: String,
    searchQuery: String,
    isRefreshing: Boolean,
    isLoadingMore: Boolean,
    hasMoreCategories: Boolean,
    hasMoreSeries: Boolean,
    showLogos: Boolean,
    isTv: Boolean,
    lastFocusedId: String,
    onLoadMoreCategories: () -> Unit,
    onLoadMoreSeries: () -> Unit,
    onItemFocused: (String) -> Unit,
    onBack: () -> Unit,
    onSelectCategory: (String) -> Unit,
    onSearchChange: (String) -> Unit,
    onRefresh: () -> Unit,
    onOpenSeries: (SeriesEntity) -> Unit,
    onToggleFavorite: (SeriesEntity) -> Unit,
    onLongPressSeries: (SeriesEntity) -> Unit = onToggleFavorite,
    languageCode: String = "en",
    viewMode: com.example.core.preferences.CatalogViewMode = com.example.core.preferences.CatalogViewMode.GRID,
    onToggleViewMode: () -> Unit = {},
    kidsMode: Boolean = false,
) {
    val allLabel = stringResource(R.string.category_all_series)
    val favLabel = stringResource(R.string.category_favorites)
    val recentLabel = stringResource(R.string.continue_watching)

    val combined = remember(categories, allLabel, favLabel, recentLabel) {
        buildList {
            add(TvCategoryItem(CAT_ALL, allLabel))
            add(TvCategoryItem(CAT_FAVORITES, favLabel))
            add(TvCategoryItem(CAT_RECENT, recentLabel))
            categories.forEach { add(TvCategoryItem(it.categoryId, it.name)) }
        }
    }

    val tiles = remember(seriesList) {
        seriesList.map { s ->
            TvVodTileItem(
                id = s.seriesId,
                title = s.name,
                imageUrl = s.cover,
                rating = s.rating,
                subtitle = s.releaseDate.takeIf { it.isNotBlank() }?.take(4) ?: "",
                isFavorite = s.isFavorite,
            )
        }
    }

    val seriesMap = remember(seriesList) { seriesList.associateBy { it.seriesId } }

    VodBrowserLayout(
        title = stringResource(R.string.series_title),
        icon = Icons.Rounded.VideoLibrary,
        countText = stringResource(R.string.series_count, if (totalCount > 0) totalCount else seriesList.size),
        searchHint = stringResource(R.string.search_series_hint),
        emptyTitle = stringResource(R.string.empty_series_title),
        emptyDesc = stringResource(R.string.empty_series_desc),
        categories = combined,
        tiles = tiles,
        selectedCategoryId = selectedCategoryId,
        searchQuery = searchQuery,
        isRefreshing = isRefreshing,
        isLoadingMore = isLoadingMore,
        hasMoreCategories = hasMoreCategories,
        hasMoreItems = hasMoreSeries,
        showLogos = showLogos,
        isTv = isTv,
        lastFocusedId = lastFocusedId,
        gridTag = "series_grid",
        onLoadMoreCategories = onLoadMoreCategories,
        onLoadMoreItems = onLoadMoreSeries,
        onItemFocused = onItemFocused,
        onBack = onBack,
        onSelectCategory = onSelectCategory,
        onSearchChange = onSearchChange,
        onRefresh = onRefresh,
        onOpenItem = { tile -> seriesMap[tile.id]?.let(onOpenSeries) },
        onToggleFavorite = { tile -> seriesMap[tile.id]?.let(onToggleFavorite) },
        onLongPress = { tile -> seriesMap[tile.id]?.let(onLongPressSeries) },
        languageCode = languageCode,
        viewMode = viewMode,
        onToggleViewMode = onToggleViewMode,
        kidsMode = kidsMode,
    )
}

@Composable
private fun VodBrowserLayout(
    title: String,
    icon: ImageVector,
    countText: String,
    searchHint: String,
    emptyTitle: String,
    emptyDesc: String,
    categories: List<TvCategoryItem>,
    tiles: List<TvVodTileItem>,
    selectedCategoryId: String,
    searchQuery: String,
    isRefreshing: Boolean,
    isLoadingMore: Boolean,
    hasMoreCategories: Boolean,
    hasMoreItems: Boolean,
    showLogos: Boolean,
    isTv: Boolean,
    lastFocusedId: String,
    gridTag: String,
    onLoadMoreCategories: () -> Unit,
    onLoadMoreItems: () -> Unit,
    onItemFocused: (String) -> Unit,
    onBack: () -> Unit,
    onSelectCategory: (String) -> Unit,
    onSearchChange: (String) -> Unit,
    onRefresh: () -> Unit,
    onOpenItem: (TvVodTileItem) -> Unit,
    onToggleFavorite: (TvVodTileItem) -> Unit,
    onLongPress: (TvVodTileItem) -> Unit = onToggleFavorite,
    languageCode: String = "en",
    viewMode: com.example.core.preferences.CatalogViewMode = com.example.core.preferences.CatalogViewMode.GRID,
    onToggleViewMode: () -> Unit = {},
    kidsMode: Boolean = false,
) {
    val context = LocalContext.current
    var showSearchKeyboard by remember { mutableStateOf(false) }

    val voiceLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
                ?.trim()
                .orEmpty()
            if (spoken.isNotEmpty()) {
                onSearchChange(spoken)
            }
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isSplitLayout = maxWidth >= 560.dp || isTv
        var isSidebarExpanded by remember { mutableStateOf(true) }
        var sidebarRv by remember { mutableStateOf<RecyclerView?>(null) }
        var gridRv by remember { mutableStateOf<RecyclerView?>(null) }
        val lowEndMode = LocalLowEndMode.current
        val expandedSidebarWidth = if (isTv) 232.dp else if (maxWidth >= 720.dp) 204.dp else 164.dp
        val collapsedRailWidth = if (isTv) 62.dp else 54.dp
        val targetSidebarWidth = if (isSidebarExpanded) expandedSidebarWidth else collapsedRailWidth
        val animatedSidebarWidth = if (lowEndMode) {
            targetSidebarWidth
        } else {
            animateDpAsState(
                targetValue = targetSidebarWidth,
                animationSpec = tween(durationMillis = 80, easing = FastOutLinearInEasing),
                label = "vod_sidebar_width",
            ).value
        }
        val baseColumns = when {
            maxWidth >= 900.dp -> 4
            maxWidth >= 600.dp -> 3
            else -> 2
        }
        val gridColumns = if (viewMode == com.example.core.preferences.CatalogViewMode.LIST) {
            1
        } else if (isSplitLayout && !isSidebarExpanded) {
            baseColumns + 1
        } else {
            baseColumns
        }
        val visibleTiles = remember(tiles, kidsMode) {
            if (kidsMode) tiles.filterNot { com.example.core.util.KidsContentFilter.isAdultText(it.title) } else tiles
        }
        val inlineSearch = maxWidth >= 520.dp

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                var backFocused by remember { mutableStateOf(false) }
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .onFocusChanged { backFocused = it.isFocused }
                        .remoteFocus(focused = backFocused, shape = RoundedCornerShape(12.dp))
                        .testTag("vod_back_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.player_back),
                        tint = TextPrimary,
                    )
                }
                Icon(icon, contentDescription = null, tint = PurpleGlow)
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary,
                    maxLines = 1,
                )
                if (inlineSearch) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = onSearchChange,
                        placeholder = {
                            Text(
                                searchHint,
                                color = TextMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                        leadingIcon = { Icon(Icons.Rounded.Search, null, tint = PurpleGlow) },
                        trailingIcon = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                var voiceFocused by remember { mutableStateOf(false) }
                                IconButton(
                                    onClick = { launchVoiceSearch(voiceLauncher, context, languageCode) },
                                    modifier = Modifier
                                        .onFocusChanged { voiceFocused = it.isFocused }
                                        .remoteFocus(voiceFocused, RoundedCornerShape(10.dp))
                                        .testTag("vod_voice_search_button"),
                                ) {
                                    Icon(Icons.Rounded.Mic, stringResource(R.string.voice_search_desc), tint = PurpleGlow)
                                }
                                var kbFocused by remember { mutableStateOf(false) }
                                IconButton(
                                    onClick = { showSearchKeyboard = true },
                                    modifier = Modifier
                                        .onFocusChanged { kbFocused = it.isFocused }
                                        .remoteFocus(kbFocused, RoundedCornerShape(10.dp))
                                        .testTag("vod_search_kb_button"),
                                ) {
                                    Icon(Icons.Rounded.Keyboard, stringResource(R.string.kb_open), tint = PurpleGlow)
                                }
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(onClick = { onSearchChange("") }) {
                                        Icon(Icons.Rounded.Close, stringResource(R.string.clear_search), tint = TextSecondary)
                                    }
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = PurpleGlow,
                            unfocusedBorderColor = BorderSubtle,
                            focusedContainerColor = CardSurface,
                            unfocusedContainerColor = CardSurface,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary,
                            cursorColor = NeonMagenta,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("vod_search_input"),
                    )
                } else {
                    Spacer(modifier = Modifier.weight(1f))
                }
                if (!isRefreshing) {
                    Text(
                        text = countText,
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary,
                        maxLines = 1,
                    )
                }
                var viewFocused by remember { mutableStateOf(false) }
                IconButton(
                    onClick = onToggleViewMode,
                    modifier = Modifier
                        .onFocusChanged { viewFocused = it.isFocused }
                        .remoteFocus(focused = viewFocused, shape = RoundedCornerShape(12.dp))
                        .testTag("vod_view_mode_button"),
                ) {
                    Icon(
                        imageVector = if (viewMode == com.example.core.preferences.CatalogViewMode.GRID) {
                            Icons.AutoMirrored.Rounded.ViewList
                        } else {
                            Icons.Rounded.GridView
                        },
                        contentDescription = stringResource(R.string.settings_view_mode),
                        tint = TextPrimary,
                    )
                }
                var refreshFocused by remember { mutableStateOf(false) }
                IconButton(
                    onClick = onRefresh,
                    enabled = !isRefreshing,
                    modifier = Modifier
                        .onFocusChanged { refreshFocused = it.isFocused }
                        .remoteFocus(focused = refreshFocused, shape = RoundedCornerShape(12.dp))
                        .testTag("vod_refresh_button"),
                ) {
                    if (isRefreshing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = SoftOrchid,
                            strokeWidth = 2.dp,
                        )
                    } else {
                        Icon(Icons.Rounded.Refresh, stringResource(R.string.refresh_playlist), tint = TextPrimary)
                    }
                }
            }

            if (!inlineSearch) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchChange,
                    placeholder = { Text(searchHint, color = TextMuted) },
                    leadingIcon = { Icon(Icons.Rounded.Search, null, tint = PurpleGlow) },
                    trailingIcon = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            var voiceFocused by remember { mutableStateOf(false) }
                            IconButton(
                                onClick = { launchVoiceSearch(voiceLauncher, context, languageCode) },
                                modifier = Modifier
                                    .onFocusChanged { voiceFocused = it.isFocused }
                                    .remoteFocus(voiceFocused, RoundedCornerShape(10.dp))
                                    .testTag("vod_voice_search_button"),
                            ) {
                                Icon(Icons.Rounded.Mic, stringResource(R.string.voice_search_desc), tint = PurpleGlow)
                            }
                            var kbFocused by remember { mutableStateOf(false) }
                            IconButton(
                                onClick = { showSearchKeyboard = true },
                                modifier = Modifier
                                    .onFocusChanged { kbFocused = it.isFocused }
                                    .remoteFocus(kbFocused, RoundedCornerShape(10.dp))
                                    .testTag("vod_search_kb_button"),
                            ) {
                                Icon(Icons.Rounded.Keyboard, stringResource(R.string.kb_open), tint = PurpleGlow)
                            }
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { onSearchChange("") }) {
                                    Icon(Icons.Rounded.Close, stringResource(R.string.clear_search), tint = TextSecondary)
                                }
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = PurpleGlow,
                        unfocusedBorderColor = BorderSubtle,
                        focusedContainerColor = CardSurface,
                        unfocusedContainerColor = CardSurface,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        cursorColor = NeonMagenta,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("vod_search_input"),
                )
            }

            val contentArea: @Composable (Modifier) -> Unit = { mod ->
                Box(modifier = mod) {
                    when {
                        (isRefreshing || isLoadingMore) && tiles.isEmpty() -> {
                            CircularProgressIndicator(
                                color = ElectricPurple,
                                modifier = Modifier.align(Alignment.Center),
                            )
                        }
                        tiles.isEmpty() -> {
                            Column(
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(icon, contentDescription = null, tint = TextMuted, modifier = Modifier.size(48.dp))
                                Text(emptyTitle, style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                                Text(emptyDesc, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                                Spacer(modifier = Modifier.height(4.dp))
                                var emptyRetryFocused by remember { mutableStateOf(false) }
                                Button(
                                    onClick = onRefresh,
                                    colors = ButtonDefaults.buttonColors(containerColor = ElectricPurple),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .onFocusChanged { emptyRetryFocused = it.isFocused }
                                        .remoteFocus(emptyRetryFocused, RoundedCornerShape(12.dp))
                                        .testTag("vod_empty_refresh_button"),
                                ) {
                                    Icon(Icons.Rounded.Refresh, contentDescription = null)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(stringResource(R.string.refresh_playlist))
                                }
                            }
                        }
                        else -> {
                            TvVodGridRecyclerView(
                                items = visibleTiles,
                                spanCount = gridColumns,
                                isTv = isTv,
                                showLogos = showLogos,
                                selectedCategoryId = selectedCategoryId,
                                lastFocusedId = lastFocusedId,
                                hasMore = hasMoreItems,
                                onLoadMore = onLoadMoreItems,
                                onFocused = onItemFocused,
                                onClick = onOpenItem,
                                onToggleFavorite = onToggleFavorite,
                                onLongPress = onLongPress,
                                lowEndMode = lowEndMode,
                                onFocusInsideChanged = { gridHasFocus ->
                                    if (gridHasFocus && isSplitLayout) {
                                        isSidebarExpanded = false
                                    }
                                },
                                onRequestSidebarFocus = if (isSplitLayout) {
                                    {
                                        isSidebarExpanded = true
                                        focusCategoryItem(sidebarRv, selectedCategoryId)
                                    }
                                } else null,
                                onViewReady = { gridRv = it },
                                modifier = Modifier
                                    .fillMaxSize()
                                    .testTag(gridTag),
                            )
                        }
                    }
                }
            }

            if (isSplitLayout) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Surface(
                        modifier = Modifier
                            .width(animatedSidebarWidth)
                            .fillMaxHeight()
                            .border(1.dp, BorderSubtle, RoundedCornerShape(14.dp)),
                        color = CardSurface,
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        TvCategoryRecyclerView(
                            items = categories,
                            selectedId = if (searchQuery.isEmpty()) selectedCategoryId else "",
                            isTv = isTv,
                            isHorizontal = false,
                            hasMore = hasMoreCategories,
                            collapsed = !isSidebarExpanded,
                            lowEndMode = lowEndMode,
                            onLoadMore = onLoadMoreCategories,
                            onSelect = { catId ->
                                if (catId == selectedCategoryId && searchQuery.isEmpty()) {
                                    focusGridFirstItem(gridRv)
                                } else {
                                    onSelectCategory(catId)
                                }
                            },
                            onFocusInsideChanged = { sidebarHasFocus ->
                                if (sidebarHasFocus) {
                                    isSidebarExpanded = true
                                }
                            },
                            onRequestGridFocus = { focusGridFirstItem(gridRv) },
                            onViewReady = { sidebarRv = it },
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                    contentArea(Modifier.weight(1f).fillMaxHeight())
                }
            } else {
                TvCategoryRecyclerView(
                    items = categories,
                    selectedId = if (searchQuery.isEmpty()) selectedCategoryId else "",
                    isTv = false,
                    isHorizontal = true,
                    hasMore = hasMoreCategories,
                    lowEndMode = lowEndMode,
                    onLoadMore = onLoadMoreCategories,
                    onSelect = onSelectCategory,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(58.dp),
                )
                contentArea(Modifier.fillMaxWidth().weight(1f))
            }

            if (isTv) {
                Text(
                    text = stringResource(R.string.remote_list_hint),
                    style = MaterialTheme.typography.labelMedium,
                    color = TextSecondary,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
            }
        }

        if (showSearchKeyboard) {
            OnScreenKeyboardDialog(
                title = searchHint,
                initialValue = searchQuery,
                defaultArabic = languageCode == "ar",
                onConfirm = onSearchChange,
                onDismiss = { showSearchKeyboard = false },
            )
        }
    }
}
