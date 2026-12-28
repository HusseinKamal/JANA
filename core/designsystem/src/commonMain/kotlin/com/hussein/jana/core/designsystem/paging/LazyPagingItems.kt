package com.hussein.jana.core.designsystem.paging

import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.paging.CombinedLoadStates
import androidx.paging.ItemSnapshotList
import androidx.paging.LoadState
import androidx.paging.LoadStates
import androidx.paging.PagingData
import androidx.paging.PagingDataEvent
import androidx.paging.PagingDataPresenter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collectLatest

private val IdleLoadStates = LoadStates(
    refresh = LoadState.NotLoading(endOfPaginationReached = false),
    prepend = LoadState.NotLoading(endOfPaginationReached = false),
    append = LoadState.NotLoading(endOfPaginationReached = false),
)

/**
 * Compose adapter for a `Flow<PagingData<T>>`, the multiplatform counterpart of
 * `androidx.paging.compose.LazyPagingItems` (that artifact is Android-only, so it cannot be
 * used from commonMain). Built on the public [PagingDataPresenter] from `paging-common`.
 *
 * Reading an item through [get] tells the paging engine which index is visible, which triggers
 * the next page once the index is within the configured prefetch distance of the end.
 */
class LazyPagingItems<T : Any> internal constructor(
    private val flow: Flow<PagingData<T>>,
) {
    private val presenter: PagingDataPresenter<T> = object : PagingDataPresenter<T>(Dispatchers.Main) {
        override suspend fun presentPagingDataEvent(event: PagingDataEvent<T>) {
            updateSnapshot()
        }
    }

    private var snapshot: ItemSnapshotList<T> by mutableStateOf(presenter.snapshot())

    private fun updateSnapshot() {
        snapshot = presenter.snapshot()
    }

    /** Number of items loaded so far. */
    val itemCount: Int get() = snapshot.size

    /** Combined refresh/prepend/append load state; [CombinedLoadStates.source] is the paging source. */
    var loadState: CombinedLoadStates by mutableStateOf(
        presenter.loadStateFlow.value ?: CombinedLoadStates(
            refresh = IdleLoadStates.refresh,
            prepend = IdleLoadStates.prepend,
            append = IdleLoadStates.append,
            source = IdleLoadStates,
        ),
    )
        private set

    /** Returns the item at [index] and notifies paging that it is being displayed. */
    operator fun get(index: Int): T? {
        // Reading the snapshot first subscribes the caller to updates.
        snapshot
        return presenter[index]
    }

    /** Returns the item at [index] without triggering a load. */
    fun peek(index: Int): T? = snapshot[index]

    /** Items loaded so far, without triggering loads. */
    fun itemSnapshotList(): ItemSnapshotList<T> = snapshot

    /** Reloads only the load that failed. */
    fun retry() = presenter.retry()

    /** Reloads the list from the first page. */
    fun refresh() = presenter.refresh()

    internal suspend fun collectPagingData() {
        flow.collectLatest { presenter.collectFrom(it) }
    }

    internal suspend fun collectLoadState() {
        presenter.loadStateFlow.collect { state ->
            if (state != null) loadState = state
        }
    }
}

/** Collects this paging flow into a [LazyPagingItems] for use in a lazy list. */
@Composable
fun <T : Any> Flow<PagingData<T>>.collectAsLazyPagingItems(): LazyPagingItems<T> {
    val items = remember(this) { LazyPagingItems(this) }
    LaunchedEffect(items) { items.collectPagingData() }
    LaunchedEffect(items) { items.collectLoadState() }
    return items
}

/** Adds the loaded items to a lazy list; each visible index is reported to paging for prefetch. */
fun <T : Any> LazyListScope.pagingItems(
    items: LazyPagingItems<T>,
    key: ((item: T) -> Any)? = null,
    itemContent: @Composable LazyItemScope.(item: T) -> Unit,
) {
    items(
        count = items.itemCount,
        key = if (key == null) null else { index ->
            val item = items.peek(index)
            if (item == null) "placeholder_$index" else key(item)
        },
    ) { index ->
        items[index]?.let { itemContent(it) }
    }
}
