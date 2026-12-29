package com.example.ui.main

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SettingsRemote
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.LiveChannelEntity
import com.example.data.local.MovieEntity
import com.example.data.local.SeriesEntity
import com.example.data.model.AccountProfile
import com.example.ui.components.LanguageToggleChip
import com.example.ui.components.RahaalBrandLogo
import com.example.ui.theme.ElectricPurple
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.SectionFavEnd
import com.example.ui.theme.SectionMoviesStart
import com.example.ui.theme.SectionSeriesStart
import com.example.ui.theme.SoftOrchid
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.remoteFocus
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.rounded.ChildCare
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.ManageAccounts
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Surface
import androidx.compose.ui.text.font.FontWeight
import com.example.core.preferences.UserProfile
import com.example.data.model.ProviderType
import com.example.ui.components.PROFILE_AVATAR_COLORS
import com.example.ui.components.SubscriptionExpiryBanner
import com.example.ui.components.formatExpiryDate
import com.example.ui.components.rememberLiveClockText
import com.example.ui.theme.EmeraldLive
import kotlinx.coroutines.delay

@Composable
fun HomeScreen(
    account: AccountProfile?,
    languageCode: String,
    channelCount: Int,
    movieCount: Int,
    seriesCount: Int,
    favoriteCount: Int,
    recentChannels: List<LiveChannelEntity>,
    favoriteChannels: List<LiveChannelEntity>,
    continueMovies: List<MovieEntity>,
    recentMovies: List<MovieEntity>,
    recentSeries: List<SeriesEntity>,
    isRefreshing: Boolean,
    showLogos: Boolean,
    initialScrollPosition: SavedScrollPosition,
    onSaveScrollPosition: (SavedScrollPosition) -> Unit,
    onLanguageChange: (String) -> Unit,
    onRefresh: () -> Unit,
    onOpenSettings: () -> Unit,
    onNavigate: (MainDestination) -> Unit,
    onPlayChannel: (LiveChannelEntity) -> Unit,
    onToggleFavorite: (LiveChannelEntity) -> Unit,
    onOpenMovie: (MovieEntity) -> Unit,
    onToggleMovieFavorite: (MovieEntity) -> Unit,
    onOpenSeries: (SeriesEntity) -> Unit,
    onToggleSeriesFavorite: (SeriesEntity) -> Unit,
    lastFocusedHomeDest: MainDestination = MainDestination.LIVE_TV,
    onSaveLastFocusedDest: (MainDestination) -> Unit = {},
    onOpenRemoteGuide: () -> Unit = {},
    simpleHomeMode: Boolean = false,
    kidsMode: Boolean = false,
    activeProfile: UserProfile? = null,
    lockedDestinations: Set<MainDestination> = emptySet(),
    onOpenProfiles: () -> Unit = {},
    onOpenAccountSwitcher: () -> Unit = {},
) {
    val clockText = rememberLiveClockText()
    val unlimited = stringResource(R.string.expiry_unlimited)
    val accentPrimary = MaterialTheme.colorScheme.primary
    val listState = rememberPersistentLazyListState(
        initial = initialScrollPosition,
        itemCount = 20,
        onSave = onSaveScrollPosition,
    )
    val liveSectionFocus = remember { FocusRequester() }
    val moviesSectionFocus = remember { FocusRequester() }
    val seriesSectionFocus = remember { FocusRequester() }
    val favSectionFocus = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        delay(40)
        val target = when (lastFocusedHomeDest) {
            MainDestination.MOVIES -> moviesSectionFocus
            MainDestination.SERIES -> seriesSectionFocus
            MainDestination.FAVORITES -> favSectionFocus
            else -> liveSectionFocus
        }
        runCatching { target.requestFocus() }
    }

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(if (simpleHomeMode) 18.dp else 20.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    RahaalBrandLogo(
                        iconSize = 36.dp,
                        showWordmark = true,
                        compactHorizontal = true,
                    )
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = account?.profileName ?: stringResource(R.string.app_name),
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                            )
                            if (kidsMode) {
                                Surface(
                                    color = EmeraldLive.copy(alpha = 0.2f),
                                    shape = RoundedCornerShape(8.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                                    ) {
                                        Icon(Icons.Rounded.ChildCare, null, tint = EmeraldLive, modifier = Modifier.size(13.dp))
                                        Text(
                                            text = stringResource(R.string.kids_mode_label),
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = EmeraldLive,
                                        )
                                    }
                                }
                            }
                        }
                        Text(
                            text = buildString {
                                append(clockText)
                                if (account != null) {
                                    val expText = formatExpiryDate(account.expDateEpochSeconds, unlimited)
                                    if (account.providerType == ProviderType.XTREAM && account.expDateEpochSeconds != null && account.expDateEpochSeconds > 0L) {
                                        append("  ·  ")
                                        append(expText)
                                    }
                                    if (account.providerType == ProviderType.XTREAM && account.maxConnections > 0) {
                                        append("  ·  ")
                                        append("${account.activeConnections}/${account.maxConnections}")
                                    }
                                }
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    var profileFocused by remember { mutableStateOf(false) }
                    IconButton(
                        onClick = onOpenProfiles,
                        modifier = Modifier
                            .onFocusChanged { profileFocused = it.isFocused }
                            .remoteFocus(focused = profileFocused, shape = CircleShape)
                            .testTag("home_profiles_button"),
                    ) {
                        val avatarColor = PROFILE_AVATAR_COLORS.getOrElse(activeProfile?.colorIndex ?: 0) { accentPrimary }
                        Surface(
                            color = avatarColor,
                            shape = CircleShape,
                            modifier = Modifier.size(28.dp),
                        ) {
                            androidx.compose.foundation.layout.Box(contentAlignment = Alignment.Center) {
                                if (activeProfile?.isKids == true) {
                                    Icon(Icons.Rounded.ChildCare, stringResource(R.string.profiles_title), tint = TextPrimary, modifier = Modifier.size(16.dp))
                                } else {
                                    Icon(Icons.Rounded.Person, stringResource(R.string.profiles_title), tint = TextPrimary, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                    var accountsFocused by remember { mutableStateOf(false) }
                    IconButton(
                        onClick = onOpenAccountSwitcher,
                        modifier = Modifier
                            .onFocusChanged { accountsFocused = it.isFocused }
                            .remoteFocus(focused = accountsFocused, shape = RoundedCornerShape(12.dp))
                            .testTag("home_switch_account_button"),
                    ) {
                        Icon(Icons.Rounded.ManageAccounts, stringResource(R.string.quick_switch_account), tint = TextPrimary)
                    }
                    var searchFocused by remember { mutableStateOf(false) }
                    IconButton(
                        onClick = { onNavigate(MainDestination.SEARCH) },
                        modifier = Modifier
                            .onFocusChanged { searchFocused = it.isFocused }
                            .remoteFocus(focused = searchFocused, shape = RoundedCornerShape(12.dp))
                            .testTag("home_search_button"),
                    ) {
                        Icon(Icons.Rounded.Search, stringResource(R.string.unified_search_title), tint = TextPrimary)
                    }
                    var refreshFocused by remember { mutableStateOf(false) }
                    IconButton(
                        onClick = onRefresh,
                        enabled = !isRefreshing,
                        modifier = Modifier
                            .onFocusChanged { refreshFocused = it.isFocused }
                            .remoteFocus(focused = refreshFocused, shape = RoundedCornerShape(12.dp))
                            .testTag("home_refresh_button"),
                    ) {
                        if (isRefreshing) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), color = SoftOrchid, strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Rounded.Refresh, stringResource(R.string.refresh_playlist), tint = TextPrimary)
                        }
                    }
                    var guideFocused by remember { mutableStateOf(false) }
                    IconButton(
                        onClick = onOpenRemoteGuide,
                        modifier = Modifier
                            .onFocusChanged { guideFocused = it.isFocused }
                            .remoteFocus(focused = guideFocused, shape = RoundedCornerShape(12.dp))
                            .testTag("home_remote_guide_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SettingsRemote,
                            contentDescription = stringResource(R.string.remote_guide_title),
                            tint = TextPrimary,
                        )
                    }
                    LanguageToggleChip(currentLanguage = languageCode, onToggle = onLanguageChange)
                    var settingsFocused by remember { mutableStateOf(false) }
                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier
                            .onFocusChanged { settingsFocused = it.isFocused }
                            .remoteFocus(focused = settingsFocused, shape = RoundedCornerShape(12.dp))
                            .testTag("home_settings_button"),
                    ) {
                        Icon(
                            imageVector = if (MainDestination.SETTINGS in lockedDestinations) Icons.Rounded.Lock else Icons.Rounded.Settings,
                            contentDescription = stringResource(R.string.nav_settings),
                            tint = TextPrimary,
                        )
                    }
                }
            }
        }

        if (account != null) {
            item {
                SubscriptionExpiryBanner(account = account)
            }
        }

        item {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.Star, null, tint = accentPrimary, modifier = Modifier.size(20.dp))
                Text(stringResource(R.string.featured_sections), style = MaterialTheme.typography.titleLarge, color = TextPrimary)
            }
        }

        if (simpleHomeMode) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        FeaturedSectionCard(
                            title = stringResource(R.string.nav_live_tv),
                            subtitle = stringResource(R.string.section_live_tv_sub),
                            icon = if (MainDestination.LIVE_TV in lockedDestinations) Icons.Rounded.Lock else Icons.Rounded.LiveTv,
                            backgroundColor = accentPrimary,
                            badgeText = "$channelCount",
                            onClick = {
                                onSaveLastFocusedDest(MainDestination.LIVE_TV)
                                onNavigate(MainDestination.LIVE_TV)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(152.dp)
                                .focusRequester(liveSectionFocus)
                                .onFocusChanged { if (it.isFocused) onSaveLastFocusedDest(MainDestination.LIVE_TV) }
                                .testTag("section_card_live_tv"),
                        )
                        FeaturedSectionCard(
                            title = stringResource(R.string.nav_movies),
                            subtitle = stringResource(R.string.section_movies_sub),
                            icon = if (MainDestination.MOVIES in lockedDestinations) Icons.Rounded.Lock else Icons.Rounded.Movie,
                            backgroundColor = SectionMoviesStart,
                            badgeText = "$movieCount",
                            onClick = {
                                onSaveLastFocusedDest(MainDestination.MOVIES)
                                onNavigate(MainDestination.MOVIES)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(152.dp)
                                .focusRequester(moviesSectionFocus)
                                .onFocusChanged { if (it.isFocused) onSaveLastFocusedDest(MainDestination.MOVIES) }
                                .testTag("section_card_movies"),
                        )
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        FeaturedSectionCard(
                            title = stringResource(R.string.nav_series),
                            subtitle = stringResource(R.string.section_series_sub),
                            icon = if (MainDestination.SERIES in lockedDestinations) Icons.Rounded.Lock else Icons.Rounded.VideoLibrary,
                            backgroundColor = SectionSeriesStart,
                            badgeText = "$seriesCount",
                            onClick = {
                                onSaveLastFocusedDest(MainDestination.SERIES)
                                onNavigate(MainDestination.SERIES)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(152.dp)
                                .focusRequester(seriesSectionFocus)
                                .onFocusChanged { if (it.isFocused) onSaveLastFocusedDest(MainDestination.SERIES) }
                                .testTag("section_card_series"),
                        )
                        FeaturedSectionCard(
                            title = stringResource(R.string.nav_favorites),
                            subtitle = stringResource(R.string.section_favorites_sub),
                            icon = if (MainDestination.FAVORITES in lockedDestinations) Icons.Rounded.Lock else Icons.Rounded.Favorite,
                            backgroundColor = SectionFavEnd,
                            badgeText = "$favoriteCount",
                            onClick = {
                                onSaveLastFocusedDest(MainDestination.FAVORITES)
                                onNavigate(MainDestination.FAVORITES)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(152.dp)
                                .focusRequester(favSectionFocus)
                                .onFocusChanged { if (it.isFocused) onSaveLastFocusedDest(MainDestination.FAVORITES) }
                                .testTag("section_card_favorites"),
                        )
                    }
                }
            }
        } else {
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    FeaturedSectionCard(
                        title = stringResource(R.string.nav_live_tv),
                        subtitle = stringResource(R.string.section_live_tv_sub),
                        icon = if (MainDestination.LIVE_TV in lockedDestinations) Icons.Rounded.Lock else Icons.Rounded.LiveTv,
                        backgroundColor = accentPrimary,
                        badgeText = "$channelCount",
                        onClick = {
                            onSaveLastFocusedDest(MainDestination.LIVE_TV)
                            onNavigate(MainDestination.LIVE_TV)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .focusRequester(liveSectionFocus)
                            .onFocusChanged { if (it.isFocused) onSaveLastFocusedDest(MainDestination.LIVE_TV) }
                            .testTag("section_card_live_tv"),
                    )
                    FeaturedSectionCard(
                        title = stringResource(R.string.nav_movies),
                        subtitle = stringResource(R.string.section_movies_sub),
                        icon = if (MainDestination.MOVIES in lockedDestinations) Icons.Rounded.Lock else Icons.Rounded.Movie,
                        backgroundColor = SectionMoviesStart,
                        badgeText = "$movieCount",
                        onClick = {
                            onSaveLastFocusedDest(MainDestination.MOVIES)
                            onNavigate(MainDestination.MOVIES)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .focusRequester(moviesSectionFocus)
                            .onFocusChanged { if (it.isFocused) onSaveLastFocusedDest(MainDestination.MOVIES) }
                            .testTag("section_card_movies"),
                    )
                    FeaturedSectionCard(
                        title = stringResource(R.string.nav_series),
                        subtitle = stringResource(R.string.section_series_sub),
                        icon = if (MainDestination.SERIES in lockedDestinations) Icons.Rounded.Lock else Icons.Rounded.VideoLibrary,
                        backgroundColor = SectionSeriesStart,
                        badgeText = "$seriesCount",
                        onClick = {
                            onSaveLastFocusedDest(MainDestination.SERIES)
                            onNavigate(MainDestination.SERIES)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .focusRequester(seriesSectionFocus)
                            .onFocusChanged { if (it.isFocused) onSaveLastFocusedDest(MainDestination.SERIES) }
                            .testTag("section_card_series"),
                    )
                    FeaturedSectionCard(
                        title = stringResource(R.string.nav_favorites),
                        subtitle = stringResource(R.string.section_favorites_sub),
                        icon = if (MainDestination.FAVORITES in lockedDestinations) Icons.Rounded.Lock else Icons.Rounded.Favorite,
                        backgroundColor = SectionFavEnd,
                        badgeText = "$favoriteCount",
                        onClick = {
                            onSaveLastFocusedDest(MainDestination.FAVORITES)
                            onNavigate(MainDestination.FAVORITES)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .focusRequester(favSectionFocus)
                            .onFocusChanged { if (it.isFocused) onSaveLastFocusedDest(MainDestination.FAVORITES) }
                            .testTag("section_card_favorites"),
                    )
                }
            }
        }

        if (continueMovies.isNotEmpty()) {
            item {
                SectionRowHeader(stringResource(R.string.continue_watching)) {
                    onNavigate(MainDestination.MOVIES)
                }
            }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(continueMovies, key = { it.streamId }) { movie ->
                        val prog = if (movie.durationMs > 0L && movie.resumePositionMs > 0L) {
                            (movie.resumePositionMs.toFloat() / movie.durationMs.toFloat()).coerceIn(0f, 1f)
                        } else null
                        PosterCard(
                            title = movie.name,
                            posterUrl = movie.streamIcon,
                            rating = movie.rating,
                            isFavorite = movie.isFavorite,
                            tag = "continue_movie_${movie.streamId}",
                            progressFraction = prog,
                            showLogos = showLogos,
                            onClick = { onOpenMovie(movie) },
                            onToggleFavorite = { onToggleMovieFavorite(movie) },
                            modifier = Modifier.width(126.dp),
                        )
                    }
                }
            }
        }

        if (recentMovies.isNotEmpty()) {
            item {
                SectionRowHeader(stringResource(R.string.recent_movies)) {
                    onNavigate(MainDestination.MOVIES)
                }
            }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(recentMovies, key = { it.streamId }) { movie ->
                        PosterCard(
                            title = movie.name,
                            posterUrl = movie.streamIcon,
                            rating = movie.rating,
                            isFavorite = movie.isFavorite,
                            tag = "home_movie_${movie.streamId}",
                            showLogos = showLogos,
                            onClick = { onOpenMovie(movie) },
                            onToggleFavorite = { onToggleMovieFavorite(movie) },
                            modifier = Modifier.width(126.dp),
                        )
                    }
                }
            }
        }

        if (recentSeries.isNotEmpty()) {
            item {
                SectionRowHeader(stringResource(R.string.recent_series)) {
                    onNavigate(MainDestination.SERIES)
                }
            }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(recentSeries, key = { it.seriesId }) { series ->
                        PosterCard(
                            title = series.name,
                            posterUrl = series.cover,
                            rating = series.rating,
                            isFavorite = series.isFavorite,
                            subtitle = series.releaseDate.takeIf { it.isNotBlank() }?.take(4),
                            tag = "home_series_${series.seriesId}",
                            showLogos = showLogos,
                            onClick = { onOpenSeries(series) },
                            onToggleFavorite = { onToggleSeriesFavorite(series) },
                            modifier = Modifier.width(126.dp),
                        )
                    }
                }
            }
        }

        val quickList = (recentChannels + favoriteChannels).distinctBy { it.streamId }.take(12)
        if (quickList.isNotEmpty()) {
            item {
                SectionRowHeader(stringResource(R.string.recent_channels)) {
                    onNavigate(MainDestination.LIVE_TV)
                }
            }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(quickList, key = { it.streamId }) { channel ->
                        ChannelCard(
                            channel = channel,
                            showLogos = showLogos,
                            onClick = { onPlayChannel(channel) },
                            onToggleFavorite = { onToggleFavorite(channel) },
                            modifier = Modifier.width(180.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionRowHeader(title: String, onSeeAll: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = title, style = MaterialTheme.typography.titleLarge, color = TextPrimary)
        TextButton(
            onClick = onSeeAll,
            modifier = Modifier
                .onFocusChanged { focused = it.isFocused }
                .remoteFocus(focused = focused, shape = RoundedCornerShape(10.dp)),
        ) {
            Text(stringResource(R.string.category_all), color = SoftOrchid)
        }
    }
}
