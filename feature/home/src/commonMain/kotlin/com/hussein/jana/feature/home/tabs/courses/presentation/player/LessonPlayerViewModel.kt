package com.hussein.jana.feature.home.tabs.courses.presentation.player

import androidx.lifecycle.viewModelScope
import com.hussein.jana.core.common.mvi.BaseMviViewModel
import com.hussein.jana.feature.home.tabs.courses.domain.model.CourseLesson
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class LessonPlayerViewModel(
    private val lessonId: String,
) : BaseMviViewModel<LessonPlayerUiState, LessonPlayerIntent, LessonPlayerEffect>(
    LessonPlayerUiState()
) {

    init {
        loadLesson()
    }

    override fun onIntent(intent: LessonPlayerIntent) = when (intent) {
        is LessonPlayerIntent.LoadLesson -> loadLesson()
        LessonPlayerIntent.JoinExternalZoomClicked -> handleJoinZoom()
        LessonPlayerIntent.ToggleAudioMute -> setState { copy(isAudioMuted = !isAudioMuted) }
        LessonPlayerIntent.ToggleVideo -> setState { copy(isVideoOn = !isVideoOn) }
        is LessonPlayerIntent.SeekTo -> setState { copy(currentProgressSeconds = intent.seconds) }
        LessonPlayerIntent.ToggleCompletion -> handleToggleCompletion()
        is LessonPlayerIntent.TabSelected -> setState { copy(selectedTab = intent.tab) }
        is LessonPlayerIntent.NotesChanged -> setState { copy(notesText = intent.value) }
        LessonPlayerIntent.StartExamClicked -> sendEffect(
            LessonPlayerEffect.NavigateToExam("exam_${currentState().lesson?.id ?: "1"}")
        )
        LessonPlayerIntent.BackClicked -> sendEffect(LessonPlayerEffect.NavigateBack)
    }

    private fun loadLesson() {
        setState { copy(isLoading = true, error = null) }
        viewModelScope.launch {
            delay(500)
            val mockLesson = CourseLesson(
                id = lessonId,
                title = "Lesson 1: Introduction to Calculus & Integration",
                durationMinutes = 30,
                isCompleted = false,
                hasExam = true,
                zoomMeetingId = "854-129-9031",
                zoomPasscode = "JANA2024",
                zoomUrl = "https://zoom.us/j/8541299031",
                teacherName = "Dr. Ahmed Hassan",
                subject = "Mathematics",
                description = "Live Zoom meeting session with Dr. Ahmed Hassan covering limits, derivatives, and definite integration with live problem solving.",
                lastPositionSeconds = 300L,
                totalDurationSeconds = 1800L,
            )
            setState {
                copy(
                    isLoading = false,
                    lesson = mockLesson,
                    currentProgressSeconds = mockLesson.lastPositionSeconds,
                    isCompleted = mockLesson.isCompleted,
                    notesText = "Remember to review integration by parts formula before exam.",
                )
            }
        }
    }

    private fun handleJoinZoom() {
        val zoomUrl = currentState().lesson?.zoomUrl ?: ""
        if (zoomUrl.isNotBlank()) {
            sendEffect(LessonPlayerEffect.OpenZoomUrl(zoomUrl))
        } else {
            sendEffect(LessonPlayerEffect.ShowSnackbar("Zoom link unavailable"))
        }
    }

    private fun handleToggleCompletion() {
        val newStatus = !currentState().isCompleted
        setState { copy(isCompleted = newStatus) }
        val msg = if (newStatus) "Lesson marked as completed!" else "Lesson marked as incomplete."
        sendEffect(LessonPlayerEffect.ShowSnackbar(msg))
    }
}
