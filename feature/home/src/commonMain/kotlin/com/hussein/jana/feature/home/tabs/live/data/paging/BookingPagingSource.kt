package com.hussein.jana.feature.home.tabs.live.data.paging

import androidx.paging.PagingSource
import androidx.paging.PagingState
import com.hussein.jana.feature.home.tabs.live.data.mapper.toLiveError
import com.hussein.jana.feature.home.tabs.live.data.remote.dto.BookingDto
import com.hussein.jana.feature.home.tabs.live.data.remote.dto.BookingPageDto
import com.hussein.jana.feature.home.tabs.live.domain.model.LiveLesson

/**
 * Page-number paging over a backend `PageBookingResponse` endpoint (0-based pages).
 *
 * Each backend page is filtered on the client with [keep]. If a whole page is filtered out and
 * more pages exist, the next backend page is requested in the same load, so the UI never shows
 * an empty list while matching items still exist further on. Pagination ends at `last`, or when
 * `page + 1 >= totalPages`.
 */
internal class BookingPagingSource(
    private val fetch: suspend (page: Int, size: Int) -> BookingPageDto,
    private val keep: (BookingDto, nowMs: Long) -> Boolean,
    private val toLesson: (BookingDto) -> LiveLesson,
    private val order: Comparator<LiveLesson>,
    private val nowMs: () -> Long,
) : PagingSource<Int, LiveLesson>() {

    override fun getRefreshKey(state: PagingState<Int, LiveLesson>): Int? = null

    override suspend fun load(params: LoadParams<Int>): LoadResult<Int, LiveLesson> {
        var page = params.key ?: FIRST_PAGE
        try {
            val now = nowMs()
            while (true) {
                val response = fetch(page, params.loadSize)
                val hasMore = !response.last && page + 1 < response.totalPages
                val items = response.content
                    .filter { keep(it, now) }
                    .map(toLesson)
                    .sortedWith(order)
                if (items.isNotEmpty() || !hasMore) {
                    return LoadResult.Page(
                        data = items,
                        prevKey = null,
                        nextKey = if (hasMore) page + 1 else null,
                    )
                }
                page++
            }
        } catch (t: Throwable) {
            return LoadResult.Error(t.toLiveError())
        }
    }

    companion object {
        const val FIRST_PAGE = 0
        const val PAGE_SIZE = 20
        const val PREFETCH_DISTANCE = 5
    }
}
