package com.example.ui.main

import android.app.Activity
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.TvOff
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.recyclerview.widget.RecyclerView
import com.example.R
import com.example.data.local.LiveCategoryEntity
import com.example.data.local.LiveChannelEntity
import com.example.ui.components.OnScreenKeyboardDialog
import com.example.ui.components.launchVoiceSearch
import com.example.ui.theme.AmberGold
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.CardSurface
import com.example.ui.theme.CardSurfaceHigh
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
fun LiveTvScreen(
    categories: List<LiveCategoryEntity>,
    channels: List<LiveChannelEntity>,
    totalChannelCount: Int,
    selectedCategoryId: String,
    searchQuery: String,
    isRefreshing: Boolean,
    isLoadingMore: Boolean,
    hasMoreCategories: Boolean,
    hasMoreChannels: Boolean,
    showLogos: Boolean,
    isTv: Boolean,
    lastFocusedChannelId: String,
    onLoadMoreCategories: () -> Unit,
    onLoadMoreChannels: () -> Unit,
    onChannelFocused: (String) -> Unit,
    onBack: () -> Unit,
    onSelectCategory: (String) -> Unit,
    onSearchChange: (String) -> Unit,
    onRefresh: () -> Unit,
    onPlayChannel: (LiveChannelEntity) -> Unit,
    onToggleFavorite: (LiveChannelEntity) -> Unit,
    onLongPressChannel: (LiveChannelEntity) -> Unit = onToggleFavorite,
    languageCode: String = "en",
    autoOpenKeyboard: Boolean = false,
    onKeyboardAutoOpened: () -> Unit = {},
    favoriteGroups: List<String> = emptyList(),
    activeFavGroup: String = "",
    onSelectFavGroup: (String) -> Unit = {},
    onOpenManageFavGroups: () -> Unit = {},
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

    LaunchedEffect(autoOpenKeyboard) {
        if (autoOpenKeyboard) {
            showSearchKeyboard = true
            onKeyboardAutoOpened()
        }
    }
    val allLabel = stringResource(R.string.category_all)
    val favLabel = stringResource(R.string.category_favorites)
    val recentLabel = stringResource(R.string.category_recent)

    val combinedCategories = remember(categories, allLabel, favLabel, recentLabel) {
        buildList {
            add(TvCategoryItem(CAT_ALL, allLabel))
            add(TvCategoryItem(CAT_FAVORITES, favLabel))
            add(TvCategoryItem(CAT_RECENT, recentLabel))
            categories.forEach { add(TvCategoryItem(it.categoryId, it.name)) }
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
                label = "live_sidebar_width",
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
        val visibleChannels = remember(channels, kidsMode) {
            if (kidsMode) channels.filterNot { com.example.core.util.KidsContentFilter.isAdultText(it.name) } else channels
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
                        .testTag("live_back_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.player_back),
                        tint = TextPrimary,
                    )
                }
                Icon(Icons.Rounded.LiveTv, contentDescription = null, tint = PurpleGlow)
                Text(
                    text = stringResource(R.string.live_tv_title),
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
                                stringResource(R.string.search_channels_hint),
                                color = TextMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = PurpleGlow) },
                        trailingIcon = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                var voiceFocused by remember { mutableStateOf(false) }
                                IconButton(
                                    onClick = { launchVoiceSearch(voiceLauncher, context, languageCode) },
                                    modifier = Modifier
                                        .onFocusChanged { voiceFocused = it.isFocused }
                                        .remoteFocus(voiceFocused, RoundedCornerShape(10.dp))
                                        .testTag("live_voice_search_button"),
                                ) {
                                    Icon(
                                        Icons.Rounded.Mic,
                                        contentDescription = stringResource(R.string.voice_search_desc),
                                        tint = PurpleGlow,
                                    )
                                }
                                var kbFocused by remember { mutableStateOf(false) }
                                IconButton(
                                    onClick = { showSearchKeyboard = true },
                                    modifier = Modifier
                                        .onFocusChanged { kbFocused = it.isFocused }
                                        .remoteFocus(kbFocused, RoundedCornerShape(10.dp))
                                        .testTag("live_search_kb_button"),
                                ) {
                                    Icon(
                                        Icons.Rounded.Keyboard,
                                        contentDescription = stringResource(R.string.kb_open),
                                        tint = PurpleGlow,
                                    )
                                }
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(onClick = { onSearchChange("") }) {
                                        Icon(
                                            Icons.Rounded.Close,
                                            contentDescription = stringResource(R.string.clear_search),
                                            tint = TextSecondary,
                                        )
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
                            .testTag("live_search_input"),
                    )
                } else {
                    Spacer(modifier = Modifier.weight(1f))
                }

                if (!isRefreshing) {
                    Text(
                        text = stringResource(R.string.channels_count, if (totalChannelCount > 0) totalChannelCount else visibleChannels.size),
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
                        .testTag("live_view_mode_button"),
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
                        .testTag("live_refresh_button"),
                ) {
                    if (isRefreshing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = SoftOrchid,
                            strokeWidth = 2.dp,
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = stringResource(R.string.refresh_playlist),
                            tint = TextPrimary,
                        )
                    }
                }
            }

            if (!inlineSearch) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchChange,
                    placeholder = { Text(stringResource(R.string.search_channels_hint), color = TextMuted) },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = PurpleGlow) },
                    trailingIcon = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            var voiceFocused by remember { mutableStateOf(false) }
                            IconButton(
                                onClick = { launchVoiceSearch(voiceLauncher, context, languageCode) },
                                modifier = Modifier
                                    .onFocusChanged { voiceFocused = it.isFocused }
                                    .remoteFocus(voiceFocused, RoundedCornerShape(10.dp))
                                    .testTag("live_voice_search_button"),
                            ) {
                                Icon(
                                    Icons.Rounded.Mic,
                                    contentDescription = stringResource(R.string.voice_search_desc),
                                    tint = PurpleGlow,
                                )
                            }
                            var kbFocused by remember { mutableStateOf(false) }
                            IconButton(
                                onClick = { showSearchKeyboard = true },
                                modifier = Modifier
                                    .onFocusChanged { kbFocused = it.isFocused }
                                    .remoteFocus(kbFocused, RoundedCornerShape(10.dp))
                                    .testTag("live_search_kb_button"),
                            ) {
                                Icon(
                                    Icons.Rounded.Keyboard,
                                    contentDescription = stringResource(R.string.kb_open),
                                    tint = PurpleGlow,
                                )
                            }
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { onSearchChange("") }) {
                                    Icon(
                                        Icons.Rounded.Close,
                                        contentDescription = stringResource(R.string.clear_search),
                                        tint = TextSecondary,
                                    )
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
                        .testTag("live_search_input"),
                )
            }

            if (selectedCategoryId == CAT_FAVORITES && searchQuery.isEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FavGroupFilterChip(
                        label = stringResource(R.string.fav_group_all),
                        selected = activeFavGroup.isBlank(),
                        onClick = { onSelectFavGroup("") },
                    )
                    favoriteGroups.forEach { grp ->
                        FavGroupFilterChip(
                            label = grp,
                            selected = activeFavGroup == grp,
                            onClick = { onSelectFavGroup(grp) },
                        )
                    }
                    Surface(
                        color = CardSurfaceHigh,
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier
                            .height(40.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .border(1.dp, BorderSubtle, RoundedCornerShape(20.dp))
                            .clickable(onClick = onOpenManageFavGroups)
                            .testTag("fav_manage_groups_chip"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, tint = AmberGold, modifier = Modifier.size(16.dp))
                            Text(
                                text = stringResource(R.string.fav_group_manage),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = TextPrimary,
                            )
                        }
                    }
                }
            }

            val gridBlock: @Composable (Modifier) -> Unit = { mod ->
                when {
                    (isRefreshing || isLoadingMore) && channels.isEmpty() -> {
                        Box(modifier = mod, contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = ElectricPurple)
                        }
                    }
                    channels.isEmpty() -> {
                        Box(modifier = mod, contentAlignment = Alignment.Center) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.padding(24.dp),
                            ) {
                                Icon(Icons.Rounded.TvOff, null, tint = TextMuted, modifier = Modifier.size(48.dp))
                                Text(
                                    text = stringResource(R.string.empty_channels_title),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = TextPrimary,
                                )
                                Text(
                                    text = stringResource(R.string.empty_channels_desc),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary,
                                )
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
                                        .testTag("empty_refresh_button"),
                                ) {
                                    Icon(Icons.Rounded.Refresh, contentDescription = null)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(stringResource(R.string.refresh_playlist))
                                }
                            }
                        }
                    }
                    else -> {
                        TvChannelGridRecyclerView(
                            channels = visibleChannels,
                            spanCount = gridColumns,
                            isTv = isTv,
                            showLogos = showLogos,
                            selectedCategoryId = selectedCategoryId,
                            lastFocusedId = lastFocusedChannelId,
                            hasMore = hasMoreChannels,
                            onLoadMore = onLoadMoreChannels,
                            onFocused = onChannelFocused,
                            onPlay = onPlayChannel,
                            onToggleFavorite = onToggleFavorite,
                            onLongPress = onLongPressChannel,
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
                            modifier = mod.testTag("live_channels_grid"),
                        )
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
                            items = combinedCategories,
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

                    gridBlock(Modifier.weight(1f).fillMaxHeight())
                }
            } else {
                TvCategoryRecyclerView(
                    items = combinedCategories,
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
                gridBlock(Modifier.fillMaxWidth().weight(1f))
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
                title = stringResource(R.string.search_channels_hint),
                initialValue = searchQuery,
                defaultArabic = languageCode == "ar",
                onConfirm = onSearchChange,
                onDismiss = { showSearchKeyboard = false },
            )
        }
    }
}

@Composable
private fun FavGroupFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(20.dp)
    Surface(
        color = if (selected) ElectricPurple else CardSurface,
        shape = shape,
        modifier = Modifier
            .height(40.dp)
            .onFocusChanged { focused = it.isFocused }
            .remoteFocus(focused, shape, 1.dp, if (selected) PurpleGlow else BorderSubtle)
            .clip(shape)
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Icon(
                Icons.Rounded.Folder,
                contentDescription = null,
                tint = if (selected) TextPrimary else AmberGold,
                modifier = Modifier.size(14.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                ),
                color = TextPrimary,
                maxLines = 1,
            )
        }
    }
}

