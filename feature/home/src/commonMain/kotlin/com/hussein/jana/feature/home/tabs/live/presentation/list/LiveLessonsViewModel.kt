package com.hussein.jana.feature.home.tabs.live.presentation.list

import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.cachedIn
import com.hussein.jana.core.common.mvi.BaseMviViewModel
import com.hussein.jana.feature.home.tabs.live.domain.model.LiveError
import com.hussein.jana.feature.home.tabs.live.domain.model.LiveLesson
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
) : BaseMviViewModel<LiveLessonsUiState, LiveLessonsIntent, LiveLessonsEffect>(
    LiveLessonsUiState(),
) {
    val upcomingPaging: Flow<PagingData<LiveLesson>> =
        getUpcomingLiveLessons().cachedIn(viewModelScope)

    val previousPaging: Flow<PagingData<LiveLesson>> =
        getPreviousLiveLessons().cachedIn(viewModelScope)

    override fun onIntent(intent: LiveLessonsIntent) = when (intent) {
        is LiveLessonsIntent.TabSelected -> setState { copy(selectedTab = intent.tab) }
        is LiveLessonsIntent.JoinZoom -> joinZoom(intent.lessonId)
        is LiveLessonsIntent.OpenLessonDetail ->
            sendEffect(LiveLessonsEffect.NavigateToDetail(intent.lessonId))
        is LiveLessonsIntent.CalendarLessonsLoaded ->
            setState { copy(calendarLessons = intent.lessons) }
        is LiveLessonsIntent.HeroShown -> loadHeroStatus(intent.lessonId)
        LiveLessonsIntent.SyncCalendarClicked -> handleSyncCalendar()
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
        viewModelScope.launch {
            val result = syncCalendar(lessons)
            if (result.isSuccess && result.getOrDefault(false)) {
                setState { copy(isCalendarSynced = true) }
                sendEffect(LiveLessonsEffect.SyncCalendarSuccess(lessons.size))
            } else {
                sendEffect(LiveLessonsEffect.ShowCalendarSyncFailed)
            }
        }
    }
}
