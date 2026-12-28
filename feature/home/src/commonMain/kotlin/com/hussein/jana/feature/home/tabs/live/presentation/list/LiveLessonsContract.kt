package com.hussein.jana.feature.home.tabs.live.presentation.list

import com.hussein.jana.core.common.mvi.MviEffect
import com.hussein.jana.core.common.mvi.MviIntent
import com.hussein.jana.core.common.mvi.MviState
import com.hussein.jana.feature.home.tabs.live.domain.model.LiveError
import com.hussein.jana.feature.home.tabs.live.domain.model.LiveLesson

/** Inner tab selection for the Live Lessons screen. */
enum class LiveTab { UPCOMING, NEXT, PREVIOUS }

/** The lesson lists themselves are paged flows owned by the ViewModel, not part of this state. */
data class LiveLessonsUiState(
    val selectedTab: LiveTab = LiveTab.UPCOMING,
    val isCalendarSynced: Boolean = false,
    /** True while the Zoom join credentials are being requested. */
    val isJoining: Boolean = false,
    /** Future lessons currently loaded in the list; the Screen reports them for calendar sync. */
    val calendarLessons: List<LiveLesson> = emptyList(),
) : MviState

sealed interface LiveLessonsIntent : MviIntent {
    data class TabSelected(val tab: LiveTab) : LiveLessonsIntent
    data class JoinZoom(val lessonId: String) : LiveLessonsIntent
    data class OpenLessonDetail(val lessonId: String) : LiveLessonsIntent
    data class CalendarLessonsLoaded(val lessons: List<LiveLesson>) : LiveLessonsIntent
    data object SyncCalendarClicked : LiveLessonsIntent
}

sealed interface LiveLessonsEffect : MviEffect {
    data class OpenZoomUrl(val url: String) : LiveLessonsEffect
    data class NavigateToDetail(val lessonId: String) : LiveLessonsEffect
    data class SyncCalendarSuccess(val count: Int) : LiveLessonsEffect
    /** The Screen maps the typed error to a string resource. */
    data class ShowZoomError(val error: LiveError) : LiveLessonsEffect
    /** Emitted when the calendar sync operation fails. */
    data object ShowCalendarSyncFailed : LiveLessonsEffect
}
