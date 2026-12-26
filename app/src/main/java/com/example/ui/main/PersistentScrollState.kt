package com.example.ui.main

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow

/**
 * Pure Kotlin holder for LazyList / LazyGrid scroll position stored in a ViewModel
 * so scroll offset survives leaving composition (e.g. opening detail or player screens).
 */
data class SavedScrollPosition(
    val index: Int = 0,
    val offset: Int = 0,
)

@Composable
fun rememberPersistentLazyGridState(
    initial: SavedScrollPosition,
    itemCount: Int,
    resetKey: Any,
    onSave: (SavedScrollPosition) -> Unit,
): LazyGridState {
    val startPos = remember { initial }
    val gridState = rememberLazyGridState(
        initialFirstVisibleItemIndex = startPos.index,
        initialFirstVisibleItemScrollOffset = startPos.offset,
    )
    val latestOnSave by rememberUpdatedState(onSave)
    var hasRestored by remember { mutableStateOf(itemCount > 0) }
    var lastResetKey by remember { mutableStateOf(resetKey) }

    LaunchedEffect(itemCount) {
        if (!hasRestored && itemCount > 0) {
            if (startPos.index > 0 || startPos.offset > 0) {
                gridState.scrollToItem(
                    index = startPos.index.coerceIn(0, itemCount - 1),
                    scrollOffset = startPos.offset,
                )
            }
            hasRestored = true
        }
    }

    LaunchedEffect(resetKey) {
        if (resetKey != lastResetKey) {
            lastResetKey = resetKey
            hasRestored = true
            gridState.scrollToItem(0, 0)
            latestOnSave(SavedScrollPosition(0, 0))
        }
    }

    LaunchedEffect(gridState) {
        snapshotFlow {
            gridState.firstVisibleItemIndex to gridState.firstVisibleItemScrollOffset
        }.collect { (idx, off) ->
            if (hasRestored && gridState.layoutInfo.totalItemsCount > 0) {
                latestOnSave(SavedScrollPosition(idx, off))
            }
        }
    }

    DisposableEffect(gridState) {
        onDispose {
            if (hasRestored && gridState.layoutInfo.totalItemsCount > 0) {
                latestOnSave(
                    SavedScrollPosition(
                        index = gridState.firstVisibleItemIndex,
                        offset = gridState.firstVisibleItemScrollOffset,
                    )
                )
            }
        }
    }

    return gridState
}

@Composable
fun rememberPersistentLazyListState(
    initial: SavedScrollPosition,
    itemCount: Int,
    onSave: (SavedScrollPosition) -> Unit,
): LazyListState {
    val startPos = remember { initial }
    val listState = rememberLazyListState(
        initialFirstVisibleItemIndex = startPos.index,
        initialFirstVisibleItemScrollOffset = startPos.offset,
    )
    val latestOnSave by rememberUpdatedState(onSave)
    var hasRestored by remember { mutableStateOf(itemCount > 0) }

    LaunchedEffect(itemCount) {
        if (!hasRestored && itemCount > 0) {
            if (startPos.index > 0 || startPos.offset > 0) {
                listState.scrollToItem(
                    index = startPos.index.coerceIn(0, itemCount - 1),
                    scrollOffset = startPos.offset,
                )
            }
            hasRestored = true
        }
    }

    LaunchedEffect(listState) {
        snapshotFlow {
            listState.firstVisibleItemIndex to listState.firstVisibleItemScrollOffset
        }.collect { (idx, off) ->
            if (hasRestored && listState.layoutInfo.totalItemsCount > 0) {
                latestOnSave(SavedScrollPosition(idx, off))
            }
        }
    }

    DisposableEffect(listState) {
        onDispose {
            if (hasRestored && listState.layoutInfo.totalItemsCount > 0) {
                latestOnSave(
                    SavedScrollPosition(
                        index = listState.firstVisibleItemIndex,
                        offset = listState.firstVisibleItemScrollOffset,
                    )
                )
            }
        }
    }

    return listState
}
