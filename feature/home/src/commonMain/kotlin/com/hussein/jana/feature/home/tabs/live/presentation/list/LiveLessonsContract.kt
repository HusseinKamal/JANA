package com.hussein.jana.feature.home.tabs.live.presentation.list

import com.hussein.jana.core.common.mvi.MviEffect
import com.hussein.jana.core.common.mvi.MviIntent
import com.hussein.jana.core.common.mvi.MviState
import com.hussein.jana.feature.home.tabs.live.domain.model.LessonStatus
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
    /**
     * Backend status of the hero lesson (GET /lessons/{id}), keyed by [heroLessonId]. A booking
     * has no lesson status, so the list derives it from the clock; this replaces it for the hero
     * so LIVE_NOW is shown only when the backend says the lesson is LIVE.
     */
    val heroLessonId: String? = null,
    val heroStatus: LessonStatus? = null,
    /** The lesson the student asked to cancel; while set, the confirmation dialog is shown. */
    val cancelTarget: LiveLesson? = null,
    /** True while the cancel request is running (the dialog shows a spinner and stays open). */
    val isCancelling: Boolean = false,
) : MviState

sealed interface LiveLessonsIntent : MviIntent {
    data class TabSelected(val tab: LiveTab) : LiveLessonsIntent
    data class JoinZoom(val lessonId: String) : LiveLessonsIntent
    /** [bookingId] and [isCancelled] let the detail screen offer or hide Cancel without another call. */
    data class OpenLessonDetail(
        val lessonId: String,
        val bookingId: String = "",
        val isCancelled: Boolean = false,
    ) : LiveLessonsIntent
    data class CalendarLessonsLoaded(val lessons: List<LiveLesson>) : LiveLessonsIntent
    /** The Screen reports the hero lesson so its backend status can be fetched once. */
    data class HeroShown(val lessonId: String) : LiveLessonsIntent
    data object SyncCalendarClicked : LiveLessonsIntent

    /** The student tapped "Cancel lesson": ask for confirmation first. */
    data class CancelLessonClicked(val lesson: LiveLesson) : LiveLessonsIntent
    data object CancelLessonConfirmed : LiveLessonsIntent
    data object CancelLessonDismissed : LiveLessonsIntent}

sealed interface LiveLessonsEffect : MviEffect {
    data class OpenZoomMeeting(val meetingNumber: Long, val joinUrl: String) : LiveLessonsEffect
    data class NavigateToDetail(
        val lessonId: String,
        val bookingId: String = "",
        val isCancelled: Boolean = false,
    ) : LiveLessonsEffect
    data class CalendarSynced(
        val added: Int,
        val skipped: Int,
        val savedPath: String?,
        val openedExternally: Boolean,
    ) : LiveLessonsEffect
    data object ShowCalendarPermissionDenied : LiveLessonsEffect
    data object ShowCalendarUnavailable : LiveLessonsEffect
    /** The Screen maps the typed error to a string resource. */
    data class ShowZoomError(val error: LiveError) : LiveLessonsEffect
    /** The booking was cancelled; the Screen shows a message. */
    data object LessonCancelled : LiveLessonsEffect

    /** A booking changed (here or on another screen); the Screen reloads both lists. */
    data object ReloadLists : LiveLessonsEffect

    /** Cancelling failed; the Screen maps the typed error to a string resource. */
    data class ShowCancelError(val error: LiveError) : LiveLessonsEffect

    /** Emitted when the calendar sync operation fails. */
    data object ShowCalendarSyncFailed : LiveLessonsEffect
}
