package com.hussein.jana.feature.home.tabs.live.presentation.list

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.paging.LoadState
import com.hussein.jana.core.designsystem.JanaEmptyState
import com.hussein.jana.core.designsystem.JanaErrorState
import com.hussein.jana.core.designsystem.JanaConfirmDialog
import com.hussein.jana.core.designsystem.JanaInnerTabRow
import com.hussein.jana.core.designsystem.JanaLoadingState
import com.hussein.jana.core.designsystem.JanaSectionHeader
import com.hussein.jana.core.designsystem.Res
import com.hussein.jana.core.designsystem.btn_retry
import com.hussein.jana.core.designsystem.live_cancel_confirm_message
import com.hussein.jana.core.designsystem.live_cancel_confirm_no
import com.hussein.jana.core.designsystem.live_cancel_confirm_title
import com.hussein.jana.core.designsystem.live_cancel_confirm_yes
import com.hussein.jana.core.designsystem.live_cancel_success
import com.hussein.jana.core.designsystem.live_calendar_sync_failed
import com.hussein.jana.core.designsystem.live_next_sessions_title
import com.hussein.jana.core.designsystem.live_no_next
import com.hussein.jana.core.designsystem.live_no_previous
import com.hussein.jana.core.designsystem.live_no_upcoming
import com.hussein.jana.core.designsystem.live_previous_title
import com.hussein.jana.core.designsystem.live_sync_already_added
import com.hussein.jana.core.designsystem.live_sync_opened_in_calendar
import com.hussein.jana.core.designsystem.live_sync_permission_denied
import com.hussein.jana.core.designsystem.live_sync_saved_to_file
import com.hussein.jana.core.designsystem.live_sync_success
import com.hussein.jana.core.designsystem.live_sync_success_with_skipped
import com.hussein.jana.core.designsystem.live_sync_unavailable
import com.hussein.jana.core.designsystem.live_tab_next
import com.hussein.jana.core.designsystem.live_tab_previous
import com.hussein.jana.core.designsystem.live_tab_upcoming
import com.hussein.jana.core.designsystem.live_upcoming_title
import com.hussein.jana.core.designsystem.openZoomMeeting
import com.hussein.jana.core.designsystem.paging.LazyPagingItems
import com.hussein.jana.core.designsystem.paging.collectAsLazyPagingItems
import com.hussein.jana.core.designsystem.paging.janaPagingFooter
import com.hussein.jana.core.navigation.AppNavigator
import com.hussein.jana.core.navigation.HomeRoute
import com.hussein.jana.feature.home.tabs.live.domain.model.LessonStatus
import com.hussein.jana.feature.home.tabs.live.domain.model.LiveError
import com.hussein.jana.feature.home.tabs.live.domain.model.LiveLesson
import com.hussein.jana.feature.home.tabs.live.presentation.list.components.CalendarSyncCard
import com.hussein.jana.feature.home.tabs.live.presentation.list.components.NextLessonItem
import com.hussein.jana.feature.home.tabs.live.presentation.list.components.PreviousLessonItem
import com.hussein.jana.feature.home.tabs.live.presentation.list.components.UpcomingLessonCard
import com.hussein.jana.feature.home.tabs.live.presentation.liveErrorRes
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

// ── Entry (stateful) ─────────────────────────────────────────────────────────

@Composable
fun LiveLessonsScreen(
    viewModel: LiveLessonsViewModel = koinViewModel(),
    navigator: AppNavigator = koinInject(),
) {
    val state by viewModel.state.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val upcoming = viewModel.upcomingPaging.collectAsLazyPagingItems()
    val previous = viewModel.previousPaging.collectAsLazyPagingItems()

    // Calendar sync uses the lessons that are actually loaded (soonest first).
    LaunchedEffect(upcoming.itemCount) {
        viewModel.onIntent(
            LiveLessonsIntent.CalendarLessonsLoaded(upcoming.itemSnapshotList().items),
        )
    }

    LaunchedEffect(viewModel.effect) {
        viewModel.effect.collect { effect ->
            when (effect) {
                is LiveLessonsEffect.OpenZoomMeeting ->
                    if (!openZoomMeeting(effect.meetingNumber, effect.joinUrl)) {
                        snackbarHostState.showSnackbar(
                            getString(liveErrorRes(LiveError.NotFound, forZoomJoin = true)),
                        )
                    }
                is LiveLessonsEffect.NavigateToDetail ->
                    navigator.navigate(
                        HomeRoute.LessonDetail(effect.lessonId, effect.bookingId, effect.isCancelled),
                    )
                is LiveLessonsEffect.CalendarSynced -> snackbarHostState.showSnackbar(
                    when {
                        effect.savedPath != null ->
                            getString(Res.string.live_sync_saved_to_file, effect.savedPath)
                        effect.openedExternally -> getString(Res.string.live_sync_opened_in_calendar)
                        effect.added == 0 -> getString(Res.string.live_sync_already_added)
                        effect.skipped > 0 -> getString(
                            Res.string.live_sync_success_with_skipped,
                            effect.added,
                            effect.skipped,
                        )
                        else -> getString(Res.string.live_sync_success, effect.added)
                    },
                )
                LiveLessonsEffect.ShowCalendarPermissionDenied ->
                    snackbarHostState.showSnackbar(getString(Res.string.live_sync_permission_denied))
                LiveLessonsEffect.ShowCalendarUnavailable ->
                    snackbarHostState.showSnackbar(getString(Res.string.live_sync_unavailable))
                is LiveLessonsEffect.ShowZoomError ->
                    snackbarHostState.showSnackbar(
                        getString(liveErrorRes(effect.error, forZoomJoin = true)),
                    )
                LiveLessonsEffect.ShowCalendarSyncFailed ->
                    snackbarHostState.showSnackbar(getString(Res.string.live_calendar_sync_failed))
                LiveLessonsEffect.LessonCancelled -> {
                    snackbarHostState.showSnackbar(getString(Res.string.live_cancel_success))
                }
                LiveLessonsEffect.ReloadLists -> {
                    // A cancelled booking leaves Upcoming/Next and appears in Previous as Cancelled.
                    upcoming.refresh()
                    previous.refresh()
                }
                is LiveLessonsEffect.ShowCancelError ->
                    snackbarHostState.showSnackbar(
                        getString(liveErrorRes(effect.error, forCancel = true)),
                    )
            }
        }
    }

    LiveLessonsContent(
        state = state,
        upcoming = upcoming,
        previous = previous,
        snackbarHostState = snackbarHostState,
        onIntent = viewModel::onIntent,
    )
}

// ── Stateless content ─────────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LiveLessonsContent(
    state: LiveLessonsUiState,
    upcoming: LazyPagingItems<LiveLesson>,
    previous: LazyPagingItems<LiveLesson>,
    snackbarHostState: SnackbarHostState,
    onIntent: (LiveLessonsIntent) -> Unit,
) {
    val tabLabels = listOf(
        stringResource(Res.string.live_tab_upcoming),
        stringResource(Res.string.live_tab_next),
        stringResource(Res.string.live_tab_previous),
    )
    val selectedIndex = state.selectedTab.ordinal
    val active = if (state.selectedTab == LiveTab.PREVIOUS) previous else upcoming
    val isRefreshing = active.loadState.refresh is LoadState.Loading && active.itemCount > 0

    state.cancelTarget?.let { lesson ->
        JanaConfirmDialog(
            title = stringResource(Res.string.live_cancel_confirm_title),
            message = stringResource(Res.string.live_cancel_confirm_message, lesson.title),
            confirmLabel = stringResource(Res.string.live_cancel_confirm_yes),
            dismissLabel = stringResource(Res.string.live_cancel_confirm_no),
            onConfirm = { onIntent(LiveLessonsIntent.CancelLessonConfirmed) },
            onDismiss = { onIntent(LiveLessonsIntent.CancelLessonDismissed) },
            isDestructive = true,
            isConfirmLoading = state.isCancelling,
        )
    }
    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        // Nested inside HomeScreen's Scaffold, which already handles system insets.
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            JanaInnerTabRow(
                tabs = tabLabels,
                selectedIndex = selectedIndex,
                onTabSelected = { idx ->
                    onIntent(LiveLessonsIntent.TabSelected(LiveTab.entries[idx]))
                },
            )
            PullToRefreshBox(
                isRefreshing = isRefreshing,
                onRefresh = { active.refresh() },
                modifier = Modifier.fillMaxSize(),
            ) {
                when (state.selectedTab) {
                    LiveTab.UPCOMING -> UpcomingTab(
                        items = upcoming,
                        isCalendarSynced = state.isCalendarSynced,
                        isJoining = state.isJoining,
                        heroLessonId = state.heroLessonId,
                        heroStatus = state.heroStatus,
                        onIntent = onIntent,
                    )
                    LiveTab.NEXT -> NextTab(items = upcoming, onIntent = onIntent)
                    LiveTab.PREVIOUS -> PreviousTab(items = previous, onIntent = onIntent)
                }
            }
        }
    }
}

/**
 * The "Cancel lesson" action for a lesson in the upcoming/next lists, or null when it cannot be
 * cancelled: it has no booking id, or it has already started (the backend cancels only a
 * CONFIRMED booking and the final decision stays with the server).
 */
private fun LiveLesson.cancelAction(onIntent: (LiveLessonsIntent) -> Unit): (() -> Unit)? =
    if (bookingId.isNotBlank() && status == LessonStatus.UPCOMING) {
        { onIntent(LiveLessonsIntent.CancelLessonClicked(this)) }
    } else {
        null
    }

private val ListPadding =PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp)

/**
 * Refresh-state rows shared by the three tabs. Returns true when the list has nothing to show
 * and a full-page state (loading / error / empty) was emitted instead.
 */
private fun <T : Any> LazyListScope.emptyOrFailedState(
    items: LazyPagingItems<T>,
    visibleCount: Int,
    emptyMessage: @Composable () -> String,
): Boolean {
    val refresh = items.loadState.refresh
    val append = items.loadState.append
    return when {
        visibleCount > 0 -> false
        refresh is LoadState.Loading -> {
            item(key = "state_loading") { JanaLoadingState() }
            true
        }
        refresh is LoadState.Error -> {
            item(key = "state_error") {
                JanaErrorState(
                    message = stringResource(liveErrorRes(refresh.error)),
                    retryLabel = stringResource(Res.string.btn_retry),
                    onRetry = { items.retry() },
                )
            }
            true
        }
        // Nothing visible but more pages may exist: the append footer covers it.
        append is LoadState.NotLoading && !append.endOfPaginationReached -> true
        append is LoadState.Loading || append is LoadState.Error -> false
        else -> {
            item(key = "state_empty") { JanaEmptyState(message = emptyMessage()) }
            true
        }
    }
}

// ── Upcoming tab ──────────────────────────────────────────────────────────────

@Composable
private fun UpcomingTab(
    items: LazyPagingItems<LiveLesson>,
    isCalendarSynced: Boolean,
    isJoining: Boolean,
    heroLessonId: String?,
    heroStatus: LessonStatus?,
    onIntent: (LiveLessonsIntent) -> Unit,
) {
    val heroId = if (items.itemCount > 0) items.peek(0)?.id else null
    LaunchedEffect(heroId) { heroId?.let { onIntent(LiveLessonsIntent.HeroShown(it)) } }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = ListPadding,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item(key = "header") {
            JanaSectionHeader(title = stringResource(Res.string.live_upcoming_title))
        }
        // Hero = first loaded item (the soonest lesson). Reading index 0 also tells paging
        // that the list is short, so the next page is requested when fewer than ~5 items exist.
        val loadedHero = if (items.itemCount > 0) items[0] else null
        val hero = if (loadedHero != null && heroLessonId == loadedHero.id && heroStatus != null) {
            loadedHero.copy(status = heroStatus)
        } else {
            loadedHero
        }
        val shown = emptyOrFailedState(items, visibleCount = if (hero != null) 1 else 0) {
            stringResource(Res.string.live_no_upcoming)
        }
        if (hero != null) {
            item(key = "hero_${hero.id}") {
                UpcomingLessonCard(
                    lesson = hero,
                    isJoining = isJoining,
                    onLessonClick = { onIntent(LiveLessonsIntent.OpenLessonDetail(hero.id, hero.bookingId, hero.status == LessonStatus.CANCELLED)) },
                    onJoinZoomClick = { onIntent(LiveLessonsIntent.JoinZoom(hero.id)) },
                    // Only a lesson that has not started can be cancelled.
                    onCancelClick = hero.cancelAction(onIntent),
                )
            }
        }
        if (!shown || hero != null) {
            item(key = "calendar_sync") {
                CalendarSyncCard(
                    isSynced = isCalendarSynced,
                    onSyncClick = { onIntent(LiveLessonsIntent.SyncCalendarClicked) },
                )
            }
        }
    }
}

// ── Next tab ──────────────────────────────────────────────────────────────────

/** Same flow as the hero; index 0 is the hero, so the list starts at index 1. */
@Composable
private fun NextTab(
    items: LazyPagingItems<LiveLesson>,
    onIntent: (LiveLessonsIntent) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = ListPadding,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "header") {
            JanaSectionHeader(title = stringResource(Res.string.live_next_sessions_title))
        }
        val count = (items.itemCount - 1).coerceAtLeast(0)
        emptyOrFailedState(items, visibleCount = count) { stringResource(Res.string.live_no_next) }
        items(
            count = count,
            key = { index -> items.peek(index + 1)?.id ?: "placeholder_$index" },
        ) { index ->
            items[index + 1]?.let { lesson ->
                NextLessonItem(
                    lesson = lesson,
                    onClick = { onIntent(LiveLessonsIntent.OpenLessonDetail(lesson.id, lesson.bookingId, lesson.status == LessonStatus.CANCELLED)) },
                    onCancelClick = lesson.cancelAction(onIntent),
                )
            }
        }
        janaPagingFooter(appendState = items.loadState.append, onRetry = { items.retry() })
    }
}

// ── Previous tab ──────────────────────────────────────────────────────────────

@Composable
private fun PreviousTab(
    items: LazyPagingItems<LiveLesson>,
    onIntent: (LiveLessonsIntent) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = ListPadding,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "header") {
            JanaSectionHeader(title = stringResource(Res.string.live_previous_title))
        }
        emptyOrFailedState(items, visibleCount = items.itemCount) {
            stringResource(Res.string.live_no_previous)
        }
        items(
            count = items.itemCount,
            key = { index -> items.peek(index)?.id ?: "placeholder_$index" },
        ) { index ->
            items[index]?.let { lesson ->
                PreviousLessonItem(
                    lesson = lesson,
                    onClick = { onIntent(LiveLessonsIntent.OpenLessonDetail(lesson.id, lesson.bookingId, lesson.status == LessonStatus.CANCELLED)) },
                )
            }
        }
        janaPagingFooter(appendState = items.loadState.append, onRetry = { items.retry() })
    }
}
