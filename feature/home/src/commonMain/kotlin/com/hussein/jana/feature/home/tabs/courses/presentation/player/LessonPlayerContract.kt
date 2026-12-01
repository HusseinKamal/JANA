package com.hussein.jana.feature.home.tabs.courses.presentation.player

import com.hussein.jana.core.common.mvi.MviEffect
import com.hussein.jana.core.common.mvi.MviIntent
import com.hussein.jana.core.common.mvi.MviState
import com.hussein.jana.feature.home.tabs.courses.domain.model.CourseLesson

enum class PlayerTab { ZOOM_SESSION, NOTES, EXAM }

data class LessonPlayerUiState(
    val isLoading: Boolean = true,
    val lesson: CourseLesson? = null,
    val currentProgressSeconds: Long = 0L,
    val isCompleted: Boolean = false,
    val isZoomConnected: Boolean = true,
    val isAudioMuted: Boolean = true,
    val isVideoOn: Boolean = true,
    val selectedTab: PlayerTab = PlayerTab.ZOOM_SESSION,
    val notesText: String = "",
    val error: String? = null,
) : MviState

sealed interface LessonPlayerIntent : MviIntent {
    data class LoadLesson(val lessonId: String) : LessonPlayerIntent
    data object JoinExternalZoomClicked : LessonPlayerIntent
    data object ToggleAudioMute : LessonPlayerIntent
    data object ToggleVideo : LessonPlayerIntent
    data class SeekTo(val seconds: Long) : LessonPlayerIntent
    data object ToggleCompletion : LessonPlayerIntent
    data class TabSelected(val tab: PlayerTab) : LessonPlayerIntent
    data class NotesChanged(val value: String) : LessonPlayerIntent
    data object StartExamClicked : LessonPlayerIntent
    data object BackClicked : LessonPlayerIntent
}

sealed interface LessonPlayerEffect : MviEffect {
    data class OpenZoomUrl(val url: String) : LessonPlayerEffect
    data class NavigateToExam(val examId: String) : LessonPlayerEffect
    data object NavigateBack : LessonPlayerEffect
    data class ShowSnackbar(val message: String) : LessonPlayerEffect
}
