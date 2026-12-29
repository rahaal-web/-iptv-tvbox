package com.example.ui.detail

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.OndemandVideo
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import android.graphics.Bitmap
import androidx.compose.ui.platform.LocalContext
import coil.compose.AsyncImage
import coil.request.CachePolicy
import coil.request.ImageRequest
import coil.size.Precision
import com.example.R
import com.example.ui.theme.LocalLowEndMode
import com.example.core.util.ResolvedTrailer
import com.example.core.util.TrailerHelper
import com.example.data.local.MovieEntity
import com.example.data.local.SeriesEntity
import com.example.data.model.EpisodeItem
import com.example.data.model.IptvResult
import com.example.data.model.MovieDetailInfo
import com.example.data.model.SeriesDetailInfo
import com.example.data.repository.IptvRepository
import com.example.ui.theme.AmberGold
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.CardSurface
import com.example.ui.theme.CardSurfaceHigh
import com.example.ui.theme.ElectricPurple
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.PureBlack
import com.example.ui.theme.PureWhite
import com.example.ui.theme.PurpleGlow
import com.example.ui.theme.RoseLive
import com.example.ui.theme.SoftOrchid
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidBackground
import com.example.ui.theme.remoteFocus

@Composable
fun MovieDetailScreen(
    accountId: Long,
    movie: MovieEntity,
    repository: IptvRepository,
    onToggleFavorite: (MovieEntity) -> Unit,
    onPlay: (MovieEntity, String, Long) -> Unit,
    onPlayTrailer: (String, ResolvedTrailer) -> Unit,
    onBack: () -> Unit,
) {
    var detail by remember(movie.streamId) { mutableStateOf<MovieDetailInfo?>(null) }
    var isLoading by remember(movie.streamId) { mutableStateOf(true) }
    var currentMovie by remember(movie.streamId) { mutableStateOf(movie) }

    LaunchedEffect(movie.streamId, accountId) {
        isLoading = true
        repository.getMovie(accountId, movie.streamId)?.let { currentMovie = it }
        when (val res = repository.fetchMovieDetail(accountId, movie)) {
            is IptvResult.Success -> detail = res.data
            is IptvResult.Failure -> {}
        }
        isLoading = false
    }

    BackHandler(onBack = onBack)

    val title = detail?.name?.ifBlank { currentMovie.name } ?: currentMovie.name
    val backdrop = detail?.backdropUrl?.ifBlank { currentMovie.streamIcon } ?: currentMovie.streamIcon
    val poster = detail?.posterUrl?.ifBlank { currentMovie.streamIcon } ?: currentMovie.streamIcon
    val rating = detail?.rating?.ifBlank { currentMovie.rating } ?: currentMovie.rating
    val ext = detail?.containerExtension?.ifBlank { currentMovie.containerExtension } ?: currentMovie.containerExtension
    val releaseYear = detail?.releaseDate?.take(4).orEmpty()
    val exactTrailer = remember(detail?.trailer) {
        TrailerHelper.resolveExact(detail?.trailer)
    }
    val hasResume = currentMovie.resumePositionMs > 10_000L &&
        (currentMovie.durationMs == 0L || currentMovie.resumePositionMs < currentMovie.durationMs * 0.92f)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(VoidBackground),
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.navigationBars),
            contentPadding = PaddingValues(bottom = 28.dp),
        ) {
            item {
                DetailHeroHeader(
                    title = title,
                    backdropUrl = backdrop,
                    posterUrl = poster,
                    rating = rating,
                    year = releaseYear,
                    duration = detail?.duration.orEmpty(),
                    genre = detail?.genre.orEmpty(),
                    isFavorite = currentMovie.isFavorite,
                    onBack = onBack,
                    onToggleFavorite = {
                        onToggleFavorite(currentMovie)
                        currentMovie = currentMovie.copy(isFavorite = !currentMovie.isFavorite)
                    },
                )
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    var playFocused by remember { mutableStateOf(false) }
                    val playShape = RoundedCornerShape(14.dp)
                    Button(
                        onClick = { onPlay(currentMovie, ext, if (hasResume) currentMovie.resumePositionMs else 0L) },
                        shape = playShape,
                        colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                        contentPadding = PaddingValues(0.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .onFocusChanged { playFocused = it.isFocused }
                            .remoteFocus(focused = playFocused, shape = playShape)
                            .testTag("movie_play_button"),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(ElectricPurple, playShape)
                                .padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            Icon(Icons.Rounded.PlayArrow, null, tint = PureWhite)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (hasResume) {
                                    stringResource(R.string.btn_resume, formatDurationMs(currentMovie.resumePositionMs))
                                } else {
                                    stringResource(R.string.btn_watch_now)
                                },
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = PureWhite,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    if (hasResume) {
                        SecondaryActionButton(
                            icon = Icons.Rounded.Replay,
                            label = stringResource(R.string.btn_play_from_start),
                            onClick = { onPlay(currentMovie, ext, 0L) },
                            modifier = Modifier.testTag("movie_restart_button"),
                        )
                    }

                    if (!isLoading && exactTrailer != null) {
                        TrailerActionButton(
                            onClick = { onPlayTrailer(title, exactTrailer) },
                            modifier = Modifier.testTag("movie_trailer_button"),
                        )
                    }
                }
            }

            if (isLoading) {
                item {
                    Row(
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), color = NeonMagenta, strokeWidth = 2.dp)
                        Text(stringResource(R.string.loading_details), color = TextSecondary)
                    }
                }
            } else {
                detail?.let { info ->
                    if (info.plot.isNotBlank()) {
                        item { InfoBlock(stringResource(R.string.label_plot), info.plot) }
                    }
                    if (info.cast.isNotBlank()) {
                        item { InfoBlock(stringResource(R.string.label_cast), info.cast) }
                    }
                    if (info.director.isNotBlank()) {
                        item { InfoBlock(stringResource(R.string.label_director), info.director) }
                    }
                }
            }
        }
    }
}

@Composable
fun SeriesDetailScreen(
    accountId: Long,
    series: SeriesEntity,
    repository: IptvRepository,
    onToggleFavorite: (SeriesEntity) -> Unit,
    onPlayEpisode: (SeriesEntity, EpisodeItem, List<EpisodeItem>, Long) -> Unit,
    onPlayTrailer: (String, ResolvedTrailer) -> Unit,
    onBack: () -> Unit,
) {
    var detail by remember(series.seriesId) { mutableStateOf<SeriesDetailInfo?>(null) }
    var isLoading by remember(series.seriesId) { mutableStateOf(true) }
    var selectedSeason by remember(series.seriesId) { mutableIntStateOf(-1) }
    var currentSeries by remember(series.seriesId) { mutableStateOf(series) }

    LaunchedEffect(series.seriesId, accountId) {
        isLoading = true
        repository.getSeries(accountId, series.seriesId)?.let { currentSeries = it }
        when (val res = repository.fetchSeriesDetail(accountId, series)) {
            is IptvResult.Success -> {
                detail = res.data
                selectedSeason = res.data.seasons.firstOrNull() ?: -1
            }
            is IptvResult.Failure -> {}
        }
        isLoading = false
    }

    BackHandler(onBack = onBack)

    val title = detail?.name?.ifBlank { currentSeries.name } ?: currentSeries.name
    val backdrop = detail?.backdropUrl?.ifBlank { currentSeries.cover } ?: currentSeries.cover
    val poster = detail?.coverUrl?.ifBlank { currentSeries.cover } ?: currentSeries.cover
    val plot = detail?.plot?.ifBlank { currentSeries.plot } ?: currentSeries.plot
    val cast = detail?.cast?.ifBlank { currentSeries.cast } ?: currentSeries.cast
    val genre = detail?.genre?.ifBlank { currentSeries.genre } ?: currentSeries.genre
    val release = detail?.releaseDate?.ifBlank { currentSeries.releaseDate } ?: currentSeries.releaseDate
    val rating = detail?.rating?.ifBlank { currentSeries.rating } ?: currentSeries.rating
    val exactTrailer = remember(detail?.trailer) {
        TrailerHelper.resolveExact(detail?.trailer)
    }

    val episodes = detail?.episodesBySeason?.get(selectedSeason).orEmpty()
    val allEpisodesInOrder = remember(detail) {
        detail?.seasons?.flatMap { detail?.episodesBySeason?.get(it).orEmpty() }.orEmpty()
    }
    val firstEpisode = allEpisodesInOrder.firstOrNull()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(VoidBackground),
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.navigationBars),
            contentPadding = PaddingValues(bottom = 28.dp),
        ) {
            item {
                DetailHeroHeader(
                    title = title,
                    backdropUrl = backdrop,
                    posterUrl = poster,
                    rating = rating,
                    year = release.take(4),
                    duration = "",
                    genre = genre,
                    isFavorite = currentSeries.isFavorite,
                    onBack = onBack,
                    onToggleFavorite = {
                        onToggleFavorite(currentSeries)
                        currentSeries = currentSeries.copy(isFavorite = !currentSeries.isFavorite)
                    },
                )
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (firstEpisode != null) {
                        var playFocused by remember { mutableStateOf(false) }
                        val playShape = RoundedCornerShape(14.dp)
                        Button(
                            onClick = {
                                val resume = allEpisodesInOrder.maxByOrNull { if (it.resumePositionMs > 10_000L) it.resumePositionMs else 0L }
                                val targetEp = if (resume != null && resume.resumePositionMs > 10_000L &&
                                    (resume.durationMs == 0L || resume.resumePositionMs < resume.durationMs * 0.92f)
                                ) resume else firstEpisode
                                val startPos = if (targetEp.resumePositionMs > 10_000L &&
                                    (targetEp.durationMs == 0L || targetEp.resumePositionMs < targetEp.durationMs * 0.92f)
                                ) targetEp.resumePositionMs else 0L
                                onPlayEpisode(currentSeries, targetEp, allEpisodesInOrder, startPos)
                            },
                            shape = playShape,
                            colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                            contentPadding = PaddingValues(0.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .onFocusChanged { playFocused = it.isFocused }
                                .remoteFocus(focused = playFocused, shape = playShape)
                                .testTag("series_play_button"),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(ElectricPurple, playShape)
                                    .padding(horizontal = 16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                            ) {
                                Icon(Icons.Rounded.PlayArrow, null, tint = PureWhite)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.btn_watch_now),
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = PureWhite,
                                    maxLines = 1,
                                )
                            }
                        }
                    }

                    if (!isLoading && exactTrailer != null) {
                        TrailerActionButton(
                            onClick = { onPlayTrailer(title, exactTrailer) },
                            modifier = Modifier
                                .then(if (firstEpisode == null) Modifier.fillMaxWidth() else Modifier)
                                .testTag("series_trailer_button"),
                        )
                    }
                }
            }

            if (plot.isNotBlank()) {
                item { InfoBlock(stringResource(R.string.label_plot), plot) }
            }
            if (cast.isNotBlank()) {
                item { InfoBlock(stringResource(R.string.label_cast), cast) }
            }

            if (isLoading) {
                item {
                    Row(
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), color = NeonMagenta, strokeWidth = 2.dp)
                        Text(stringResource(R.string.loading_details), color = TextSecondary)
                    }
                }
            } else {
                val seasons = detail?.seasons.orEmpty()
                if (seasons.isNotEmpty()) {
                    item {
                        Text(
                            text = stringResource(R.string.label_seasons),
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary,
                            modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 8.dp),
                        )
                    }
                    item {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 20.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            items(seasons, key = { it }) { season ->
                                val selected = season == selectedSeason
                                var chipFocused by remember { mutableStateOf(false) }
                                val chipShape = RoundedCornerShape(24.dp)
                                Surface(
                                    modifier = Modifier
                                        .height(48.dp)
                                        .onFocusChanged { chipFocused = it.hasFocus }
                                        .remoteFocus(
                                            focused = chipFocused,
                                            shape = chipShape,
                                            unfocusedBorderWidth = 1.dp,
                                            unfocusedBorderColor = if (selected) NeonMagenta else BorderSubtle,
                                        )
                                        .clip(chipShape)
                                        .clickable { selectedSeason = season }
                                        .testTag("season_chip_$season"),
                                    color = if (selected) ElectricPurple else CardSurfaceHigh,
                                    shape = chipShape,
                                ) {
                                    Box(
                                        modifier = Modifier.padding(horizontal = 18.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = stringResource(R.string.label_season_num, season),
                                            style = MaterialTheme.typography.labelLarge.copy(
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                            ),
                                            color = if (selected) PureWhite else TextSecondary,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Text(
                            text = stringResource(R.string.label_episodes),
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary,
                            modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 8.dp),
                        )
                    }

                    items(episodes, key = { it.episodeId }) { ep ->
                        EpisodeRowCard(
                            episode = ep,
                            onClick = {
                                val startPos = if (ep.resumePositionMs > 10_000L &&
                                    (ep.durationMs == 0L || ep.resumePositionMs < ep.durationMs * 0.92f)
                                ) ep.resumePositionMs else 0L
                                onPlayEpisode(currentSeries, ep, allEpisodesInOrder, startPos)
                            },
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 5.dp),
                        )
                    }
                } else {
                    item {
                        Text(
                            text = stringResource(R.string.label_no_episodes),
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary,
                            modifier = Modifier.padding(20.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DetailHeroHeader(
    title: String,
    backdropUrl: String,
    posterUrl: String,
    rating: String,
    year: String,
    duration: String,
    genre: String,
    isFavorite: Boolean,
    onBack: () -> Unit,
    onToggleFavorite: () -> Unit,
) {
    val context = LocalContext.current
    val lowEndMode = LocalLowEndMode.current
    val backdropReq = remember(backdropUrl, lowEndMode) {
        if (!lowEndMode && backdropUrl.isNotBlank()) {
            ImageRequest.Builder(context)
                .data(backdropUrl)
                .size(640, 260)
                .precision(Precision.INEXACT)
                .bitmapConfig(Bitmap.Config.RGB_565)
                .allowHardware(false)
                .crossfade(false)
                .memoryCachePolicy(CachePolicy.ENABLED)
                .diskCachePolicy(CachePolicy.ENABLED)
                .build()
        } else null
    }
    val posterReq = remember(posterUrl, lowEndMode) {
        if (posterUrl.isNotBlank()) {
            ImageRequest.Builder(context)
                .data(posterUrl)
                .size(if (lowEndMode) 140 else 210, if (lowEndMode) 200 else 300)
                .precision(Precision.INEXACT)
                .bitmapConfig(Bitmap.Config.RGB_565)
                .allowHardware(false)
                .crossfade(false)
                .memoryCachePolicy(CachePolicy.ENABLED)
                .diskCachePolicy(CachePolicy.ENABLED)
                .build()
        } else null
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(225.dp),
    ) {
        if (backdropReq != null) {
            AsyncImage(
                model = backdropReq,
                contentDescription = title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(VoidBackground.copy(alpha = 0.72f))
        )

        // Top Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            var backFocused by remember { mutableStateOf(false) }
            Surface(
                color = PureBlack.copy(alpha = 0.50f),
                shape = CircleShape,
                modifier = Modifier
                    .onFocusChanged { backFocused = it.hasFocus }
                    .remoteFocus(focused = backFocused, shape = CircleShape),
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("detail_back_button")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.player_back), tint = PureWhite)
                }
            }
            var favFocused by remember { mutableStateOf(false) }
            Surface(
                color = PureBlack.copy(alpha = 0.50f),
                shape = CircleShape,
                modifier = Modifier
                    .onFocusChanged { favFocused = it.hasFocus }
                    .remoteFocus(focused = favFocused, shape = CircleShape),
            ) {
                IconButton(onClick = onToggleFavorite, modifier = Modifier.testTag("detail_fav_button")) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = stringResource(R.string.toggle_favorite),
                        tint = if (isFavorite) RoseLive else PureWhite,
                    )
                }
            }
        }

        // Poster + Title Meta
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomStart)
                .padding(horizontal = 20.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            Surface(
                modifier = Modifier
                    .width(96.dp)
                    .aspectRatio(0.68f)
                    .border(1.5.dp, BorderSubtle, RoundedCornerShape(14.dp)),
                color = CardSurface,
                shape = RoundedCornerShape(14.dp),
            ) {
                if (posterReq != null) {
                    AsyncImage(
                        model = posterReq,
                        contentDescription = title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Movie, null, tint = TextMuted, modifier = Modifier.size(32.dp))
                    }
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmall,
                    color = TextPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    val cleanRating = rating.trim()
                    if (cleanRating.isNotEmpty() && cleanRating != "0" && cleanRating != "0.0") {
                        Surface(color = AmberGold.copy(alpha = 0.2f), shape = RoundedCornerShape(8.dp)) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(Icons.Rounded.Star, null, tint = AmberGold, modifier = Modifier.size(13.dp))
                                Text(cleanRating.take(4), style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = AmberGold)
                            }
                        }
                    }
                    if (year.isNotBlank()) {
                        Text(year, style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                    }
                    if (duration.isNotBlank()) {
                        Text("· $duration", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                    }
                }
                if (genre.isNotBlank()) {
                    Text(
                        text = genre,
                        style = MaterialTheme.typography.bodySmall,
                        color = SoftOrchid,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun SecondaryActionButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(14.dp)
    Surface(
        modifier = modifier
            .height(50.dp)
            .onFocusChanged { focused = it.hasFocus }
            .remoteFocus(
                focused = focused,
                shape = shape,
                unfocusedBorderWidth = 1.dp,
                unfocusedBorderColor = BorderSubtle,
            )
            .clip(shape)
            .clickable(onClick = onClick),
        color = CardSurface,
        shape = shape,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(icon, contentDescription = null, tint = SoftOrchid, modifier = Modifier.size(19.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = TextPrimary,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun TrailerActionButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(14.dp)
    Surface(
        modifier = modifier
            .height(50.dp)
            .onFocusChanged { focused = it.hasFocus }
            .remoteFocus(
                focused = focused,
                shape = shape,
                unfocusedBorderWidth = 1.dp,
                unfocusedBorderColor = ElectricPurple.copy(alpha = 0.65f),
            )
            .clip(shape)
            .clickable(onClick = onClick),
        color = CardSurfaceHigh,
        shape = shape,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.OndemandVideo,
                contentDescription = null,
                tint = ElectricPurple,
                modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.btn_watch_trailer),
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun InfoBlock(label: String, text: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = PurpleGlow,
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
        )
    }
}

@Composable
private fun EpisodeRowCard(
    episode: EpisodeItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val progress = if (episode.durationMs > 0L && episode.resumePositionMs > 0L) {
        (episode.resumePositionMs.toFloat() / episode.durationMs.toFloat()).coerceIn(0f, 1f)
    } else null
    var focused by remember { mutableStateOf(false) }
    val cardShape = RoundedCornerShape(16.dp)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .onFocusChanged { focused = it.hasFocus }
            .remoteFocus(
                focused = focused,
                shape = cardShape,
                unfocusedBorderWidth = 1.dp,
                unfocusedBorderColor = BorderSubtle,
            )
            .clip(cardShape)
            .clickable(onClick = onClick)
            .testTag("episode_card_${episode.episodeId}"),
        color = CardSurface,
        shape = cardShape,
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .width(96.dp)
                        .height(58.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(CardSurfaceHigh),
                    contentAlignment = Alignment.Center,
                ) {
                    val epCtx = LocalContext.current
                    val epLowEnd = LocalLowEndMode.current
                    val epReq = remember(episode.coverUrl, epLowEnd) {
                        if (episode.coverUrl.isNotBlank()) {
                            ImageRequest.Builder(epCtx)
                                .data(episode.coverUrl)
                                .size(if (epLowEnd) 128 else 192, if (epLowEnd) 78 else 116)
                                .precision(Precision.INEXACT)
                                .bitmapConfig(Bitmap.Config.RGB_565)
                                .allowHardware(false)
                                .crossfade(false)
                                .memoryCachePolicy(CachePolicy.ENABLED)
                                .diskCachePolicy(CachePolicy.ENABLED)
                                .build()
                        } else null
                    }
                    if (epReq != null) {
                        AsyncImage(
                            model = epReq,
                            contentDescription = episode.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .background(ElectricPurple.copy(alpha = 0.85f), CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Rounded.PlayArrow, null, tint = PureWhite, modifier = Modifier.size(20.dp))
                    }
                }

                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.label_episode_short, episode.episodeNumber),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = SoftOrchid,
                        )
                        if (episode.duration.isNotBlank()) {
                            Text(
                                text = "· ${episode.duration}",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted,
                            )
                        }
                    }
                    Text(
                        text = episode.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (episode.plot.isNotBlank()) {
                        Text(
                            text = episode.plot,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
            if (progress != null && progress > 0.01f) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .background(PureWhite.copy(alpha = 0.12f)),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(progress)
                            .height(3.dp)
                            .background(ElectricPurple)
                    )
                }
            }
        }
    }
}

fun formatDurationMs(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val h = totalSec / 3600L
    val m = (totalSec % 3600L) / 60L
    val s = totalSec % 60L
    return if (h > 0) String.format("%d:%02d:%02d", h, m, s) else String.format("%02d:%02d", m, s)
}
