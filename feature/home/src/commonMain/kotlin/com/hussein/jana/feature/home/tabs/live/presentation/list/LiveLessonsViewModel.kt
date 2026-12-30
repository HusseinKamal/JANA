package com.hussein.jana.feature.home.tabs.live.presentation.list

import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.cachedIn
import com.hussein.jana.core.common.mvi.BaseMviViewModel
import com.hussein.jana.feature.home.tabs.live.domain.LessonChanges
import com.hussein.jana.feature.home.tabs.live.domain.model.CalendarSyncOutcome
import com.hussein.jana.feature.home.tabs.live.domain.model.LiveError
import com.hussein.jana.feature.home.tabs.live.domain.model.LiveLesson
import com.hussein.jana.feature.home.tabs.live.domain.usecase.CancelBookingUseCase
import com.hussein.jana.feature.home.tabs.live.domain.usecase.GetLessonDetailsUseCase
import com.hussein.jana.feature.home.tabs.live.domain.usecase.GetPreviousLiveLessonsUseCase
import com.hussein.jana.feature.home.tabs.live.domain.usecase.GetUpcomingLiveLessonsUseCase
import com.hussein.jana.feature.home.tabs.live.domain.usecase.GetZoomJoinInfoUseCase
import com.hussein.jana.feature.home.tabs.live.domain.usecase.SyncCalendarUseCase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

/**
 * Both paged flows are created once and cached in [viewModelScope], so switching inner tabs (or
 * recomposing) never refetches; only an explicit refresh reloads page 0.
 *
 * Hero + Next share ONE flow ([upcomingPaging], `GET /students/me/lessons`): the Upcoming tab
 * shows its first item (the soonest lesson) as the hero card and the Next tab shows the same
 * list without that first item. Both tabs therefore always agree and cost a single request.
 */
class LiveLessonsViewModel(
    getUpcomingLiveLessons: GetUpcomingLiveLessonsUseCase,
    getPreviousLiveLessons: GetPreviousLiveLessonsUseCase,
    private val getZoomJoinInfo: GetZoomJoinInfoUseCase,
    private val syncCalendar: SyncCalendarUseCase,
    private val getLessonDetails: GetLessonDetailsUseCase,
    private val cancelBooking: CancelBookingUseCase,
) : BaseMviViewModel<LiveLessonsUiState, LiveLessonsIntent, LiveLessonsEffect>(
    LiveLessonsUiState(),
) {
    val upcomingPaging: Flow<PagingData<LiveLesson>> =
        getUpcomingLiveLessons().cachedIn(viewModelScope)

    val previousPaging: Flow<PagingData<LiveLesson>> =
        getPreviousLiveLessons().cachedIn(viewModelScope)

    init {
        viewModelScope.launch { LessonChanges.changed.collect { sendEffect(LiveLessonsEffect.ReloadLists) } }
    }

    /** Ignores taps on Sync while a sync (including a permission prompt) is running. */
    private var syncing = false

    override fun onIntent(intent: LiveLessonsIntent) = when (intent) {
        is LiveLessonsIntent.TabSelected -> setState { copy(selectedTab = intent.tab) }
        is LiveLessonsIntent.JoinZoom -> joinZoom(intent.lessonId)
        is LiveLessonsIntent.OpenLessonDetail ->
            sendEffect(LiveLessonsEffect.NavigateToDetail(intent.lessonId, intent.bookingId, intent.isCancelled))
        is LiveLessonsIntent.CalendarLessonsLoaded ->
            setState { copy(calendarLessons = intent.lessons) }
        is LiveLessonsIntent.HeroShown -> loadHeroStatus(intent.lessonId)
        LiveLessonsIntent.SyncCalendarClicked -> handleSyncCalendar()
        is LiveLessonsIntent.CancelLessonClicked -> requestCancel(intent.lesson)
        LiveLessonsIntent.CancelLessonConfirmed -> confirmCancel()
        LiveLessonsIntent.CancelLessonDismissed -> dismissCancel()
    }

    /** Opens the confirmation dialog. A lesson without a booking id cannot be cancelled. */
    private fun requestCancel(lesson: LiveLesson) {
        if (lesson.bookingId.isBlank() || currentState().isCancelling) return
        setState { copy(cancelTarget = lesson) }
    }

    /** The dialog cannot be closed while the request runs. */
    private fun dismissCancel() {
        if (currentState().isCancelling) return
        setState { copy(cancelTarget = null) }
    }

    private fun confirmCancel() {
        val target = currentState().cancelTarget ?: return
        if (currentState().isCancelling) return
        setState { copy(isCancelling = true) }
        viewModelScope.launch {
            cancelBooking(target.bookingId)
                .onSuccess { sendEffect(LiveLessonsEffect.LessonCancelled) }
                .onFailure { sendEffect(LiveLessonsEffect.ShowCancelError(it as? LiveError ?: LiveError.Unknown)) }
            setState { copy(cancelTarget = null, isCancelling = false) }
        }
    }

    private fun loadHeroStatus(lessonId: String) {
        if (currentState().heroLessonId == lessonId) return
        setState { copy(heroLessonId = lessonId, heroStatus = null) }
        viewModelScope.launch {
            getLessonDetails(lessonId).onSuccess { lesson ->
                if (currentState().heroLessonId == lessonId) setState { copy(heroStatus = lesson.status) }
            }
        }
    }

    /**
     * A blank join URL (or a meeting number <= 0) means the backend has not prepared the meeting
     * yet. It is reported as "link isn't available yet" instead of opening a deep link without
     * the passcode, which could land the student in a meeting they cannot enter.
     */
    private fun joinZoom(lessonId: String) {
        if (currentState().isJoining) return
        setState { copy(isJoining = true) }
        viewModelScope.launch {
            getZoomJoinInfo(lessonId)
                .onSuccess { info ->
                    if (info.joinUrl.isNotBlank() && info.meetingNumber > 0) {
                        sendEffect(LiveLessonsEffect.OpenZoomMeeting(info.meetingNumber, info.joinUrl))
                    } else {
                        sendEffect(LiveLessonsEffect.ShowZoomError(LiveError.NotFound))
                    }
                }
                .onFailure {
                    sendEffect(LiveLessonsEffect.ShowZoomError(it as? LiveError ?: LiveError.Unknown))
                }
            setState { copy(isJoining = false) }
        }
    }

    private fun handleSyncCalendar() {
        val lessons = currentState().calendarLessons
        if (lessons.isEmpty()) return
        if (syncing) return
        syncing = true
        viewModelScope.launch {
            val outcome = syncCalendar(lessons).getOrNull()
            when (outcome) {
                is CalendarSyncOutcome.Synced -> {
                    setState { copy(isCalendarSynced = true) }
                    sendEffect(
                        LiveLessonsEffect.CalendarSynced(
                            added = outcome.added,
                            skipped = outcome.skipped,
                            savedPath = outcome.savedPath,
                            openedExternally = outcome.openedExternally,
                        ),
                    )
                }
                CalendarSyncOutcome.PermissionDenied ->
                    sendEffect(LiveLessonsEffect.ShowCalendarPermissionDenied)
                CalendarSyncOutcome.Unavailable ->
                    sendEffect(LiveLessonsEffect.ShowCalendarUnavailable)
                is CalendarSyncOutcome.Failed, null ->
                    sendEffect(LiveLessonsEffect.ShowCalendarSyncFailed)
            }
            syncing = false
        }
    }
}
