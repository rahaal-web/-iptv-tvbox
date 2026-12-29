package com.example.ui.main

import android.app.Activity
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.data.local.LiveChannelEntity
import com.example.data.local.MovieEntity
import com.example.data.local.SeriesEntity
import com.example.ui.components.OnScreenKeyboardDialog
import com.example.ui.components.launchVoiceSearch
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.CardSurface
import com.example.ui.theme.CardSurfaceHigh
import com.example.ui.theme.ElectricPurple
import com.example.ui.theme.InputSurface
import com.example.ui.theme.PureWhite
import com.example.ui.theme.PurpleGlow
import com.example.ui.theme.SoftOrchid
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.remoteFocus

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun UnifiedSearchScreen(
    query: String,
    searchHistory: List<String>,
    channels: List<LiveChannelEntity>,
    movies: List<MovieEntity>,
    series: List<SeriesEntity>,
    isLoading: Boolean,
    showLogos: Boolean,
    lowEndMode: Boolean,
    languageCode: String,
    onQueryChange: (String) -> Unit,
    onSubmitQuery: (String) -> Unit,
    onRemoveHistory: (String) -> Unit,
    onClearHistory: () -> Unit,
    onPlayChannel: (LiveChannelEntity) -> Unit,
    onOpenMovie: (MovieEntity) -> Unit,
    onOpenSeries: (SeriesEntity) -> Unit,
    onBack: () -> Unit,
    kidsMode: Boolean = false,
) {
    val visibleChannels = remember(channels, kidsMode) {
        if (kidsMode) channels.filterNot { com.example.core.util.KidsContentFilter.isAdultText(it.name) } else channels
    }
    val visibleMovies = remember(movies, kidsMode) {
        if (kidsMode) movies.filterNot { com.example.core.util.KidsContentFilter.isAdultText(it.name) } else movies
    }
    val visibleSeries = remember(series, kidsMode) {
        if (kidsMode) series.filterNot { com.example.core.util.KidsContentFilter.isAdultText(it.name) } else series
    }
    val context = LocalContext.current
    var showOsk by remember { mutableStateOf(false) }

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
                onQueryChange(spoken)
                onSubmitQuery(spoken)
            }
        }
    }

    LaunchedEffect(Unit) {
        // Keep query as-is when returning from detail/player
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Search bar row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = onQueryChange,
                placeholder = {
                    Text(
                        stringResource(R.string.unified_search_hint),
                        color = TextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                leadingIcon = {
                    Icon(Icons.Rounded.Search, contentDescription = null, tint = SoftOrchid)
                },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { onQueryChange("") }) {
                            Icon(
                                Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.kb_clear),
                                tint = TextSecondary,
                            )
                        }
                    }
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { onSubmitQuery(query) }),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = PurpleGlow,
                    unfocusedBorderColor = BorderSubtle,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary,
                    focusedContainerColor = InputSurface,
                    unfocusedContainerColor = InputSurface,
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("unified_search_input"),
            )

            // Voice search button (zero-permission RecognizerIntent)
            var voiceFocused by remember { mutableStateOf(false) }
            Surface(
                color = if (voiceFocused) ElectricPurple else CardSurfaceHigh,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .size(48.dp)
                    .onFocusChanged { voiceFocused = it.isFocused }
                    .remoteFocus(voiceFocused, RoundedCornerShape(12.dp), 1.dp, BorderSubtle)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { launchVoiceSearch(voiceLauncher, context, languageCode) }
                    .testTag("unified_voice_search_button"),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.Rounded.Mic,
                        contentDescription = stringResource(R.string.voice_search_desc),
                        tint = PureWhite,
                    )
                }
            }

            // On-screen keyboard button (for TV remotes)
            var kbFocused by remember { mutableStateOf(false) }
            Surface(
                color = if (kbFocused) ElectricPurple else CardSurfaceHigh,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .size(48.dp)
                    .onFocusChanged { kbFocused = it.isFocused }
                    .remoteFocus(kbFocused, RoundedCornerShape(12.dp), 1.dp, BorderSubtle)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { showOsk = true }
                    .testTag("unified_osk_button"),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.Rounded.Keyboard,
                        contentDescription = stringResource(R.string.kb_open),
                        tint = PureWhite,
                    )
                }
            }
        }

        // Arabic-normalized helper note + history
        if (query.isBlank()) {
            if (searchHistory.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            Icons.Rounded.History,
                            contentDescription = null,
                            tint = SoftOrchid,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = stringResource(R.string.search_history_title),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = TextPrimary,
                        )
                    }
                    TextButton(
                        onClick = onClearHistory,
                        modifier = Modifier.testTag("clear_search_history_button"),
                    ) {
                        Icon(
                            Icons.Rounded.DeleteSweep,
                            contentDescription = null,
                            tint = TextSecondary,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = stringResource(R.string.search_history_clear),
                            color = TextSecondary,
                        )
                    }
                }

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    searchHistory.forEach { item ->
                        SearchHistoryChip(
                            label = item,
                            onClick = {
                                onQueryChange(item)
                                onSubmitQuery(item)
                            },
                            onRemove = { onRemoveHistory(item) },
                        )
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            Icons.Rounded.Search,
                            contentDescription = null,
                            tint = TextMuted,
                            modifier = Modifier.size(44.dp),
                        )
                        Text(
                            text = stringResource(R.string.unified_search_empty_prompt),
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary,
                        )
                        Text(
                            text = stringResource(R.string.unified_search_arabic_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted,
                        )
                    }
                }
            }
        } else if (isLoading && visibleChannels.isEmpty() && visibleMovies.isEmpty() && visibleSeries.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(color = ElectricPurple)
            }
        } else if (visibleChannels.isEmpty() && visibleMovies.isEmpty() && visibleSeries.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(R.string.unified_search_no_results, query),
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                contentPadding = PaddingValues(bottom = 24.dp),
            ) {
                if (visibleChannels.isNotEmpty()) {
                    item(key = "header_channels") {
                        SearchSectionHeader(
                            icon = Icons.Rounded.LiveTv,
                            title = stringResource(R.string.nav_live_tv),
                            count = visibleChannels.size,
                        )
                    }
                    item(key = "row_channels") {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(visibleChannels, key = { "ch_${it.streamId}" }) { ch ->
                                SearchResultCard(
                                    title = ch.name,
                                    subtitle = "#${ch.num}",
                                    imageUrl = if (showLogos && !lowEndMode) ch.streamIcon else "",
                                    fallbackIcon = Icons.Rounded.LiveTv,
                                    onClick = {
                                        onSubmitQuery(query)
                                        onPlayChannel(ch)
                                    },
                                )
                            }
                        }
                    }
                }

                if (visibleMovies.isNotEmpty()) {
                    item(key = "header_movies") {
                        SearchSectionHeader(
                            icon = Icons.Rounded.Movie,
                            title = stringResource(R.string.nav_movies),
                            count = visibleMovies.size,
                        )
                    }
                    item(key = "row_movies") {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(visibleMovies, key = { "mv_${it.streamId}" }) { mv ->
                                SearchResultCard(
                                    title = mv.name,
                                    subtitle = mv.rating.takeIf { it.isNotBlank() && it != "0" }.orEmpty(),
                                    imageUrl = if (showLogos && !lowEndMode) mv.streamIcon else "",
                                    fallbackIcon = Icons.Rounded.Movie,
                                    onClick = {
                                        onSubmitQuery(query)
                                        onOpenMovie(mv)
                                    },
                                )
                            }
                        }
                    }
                }

                if (visibleSeries.isNotEmpty()) {
                    item(key = "header_series") {
                        SearchSectionHeader(
                            icon = Icons.Rounded.Tv,
                            title = stringResource(R.string.nav_series),
                            count = visibleSeries.size,
                        )
                    }
                    item(key = "row_series") {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(visibleSeries, key = { "sr_${it.seriesId}" }) { sr ->
                                SearchResultCard(
                                    title = sr.name,
                                    subtitle = sr.rating.takeIf { it.isNotBlank() && it != "0" }.orEmpty(),
                                    imageUrl = if (showLogos && !lowEndMode) sr.cover else "",
                                    fallbackIcon = Icons.Rounded.Tv,
                                    onClick = {
                                        onSubmitQuery(query)
                                        onOpenSeries(sr)
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showOsk) {
        OnScreenKeyboardDialog(
            title = stringResource(R.string.unified_search_title),
            initialValue = query,
            defaultArabic = languageCode == "ar",
            onConfirm = { value ->
                onQueryChange(value)
                onSubmitQuery(value)
            },
            onDismiss = { showOsk = false },
        )
    }
}

@Composable
private fun SearchHistoryChip(
    label: String,
    onClick: () -> Unit,
    onRemove: () -> Unit,
) {
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(20.dp)
    Surface(
        color = if (focused) ElectricPurple.copy(alpha = 0.28f) else CardSurface,
        shape = shape,
        modifier = Modifier
            .height(48.dp)
            .onFocusChanged { focused = it.isFocused }
            .remoteFocus(focused, shape, 1.dp, BorderSubtle)
            .clip(shape)
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(start = 12.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(Icons.Rounded.History, contentDescription = null, tint = SoftOrchid, modifier = Modifier.size(16.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            IconButton(onClick = onRemove) {
                Icon(
                    Icons.Rounded.Close,
                    contentDescription = stringResource(R.string.search_history_remove),
                    tint = TextMuted,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}

@Composable
private fun SearchSectionHeader(
    icon: ImageVector,
    title: String,
    count: Int,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(icon, contentDescription = null, tint = PurpleGlow, modifier = Modifier.size(20.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = TextPrimary,
        )
        Surface(color = CardSurfaceHigh, shape = CircleShape) {
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = SoftOrchid,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
            )
        }
    }
}

@Composable
private fun SearchResultCard(
    title: String,
    subtitle: String,
    imageUrl: String,
    fallbackIcon: ImageVector,
    onClick: () -> Unit,
) {
    val context = LocalContext.current
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(12.dp)
    Surface(
        color = if (focused) CardSurfaceHigh else CardSurface,
        shape = shape,
        modifier = Modifier
            .width(156.dp)
            .onFocusChanged { focused = it.isFocused }
            .remoteFocus(focused, shape, 1.dp, BorderSubtle)
            .clip(shape)
            .clickable(onClick = onClick),
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(82.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(InputSurface),
                contentAlignment = Alignment.Center,
            ) {
                if (imageUrl.isNotBlank()) {
                    AsyncImage(
                        model = ImageRequest.Builder(context)
                            .data(imageUrl)
                            .size(240, 160)
                            .crossfade(false)
                            .build(),
                        contentDescription = title,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Icon(
                        fallbackIcon,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.4f),
                        modifier = Modifier.size(30.dp),
                    )
                }
            }
            Text(
                text = title,
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                color = TextPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (subtitle.isNotBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                    maxLines = 1,
                )
            }
        }
    }
}
