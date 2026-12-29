package com.hussein.jana.feature.home.tabs.live.presentation.detail

import com.hussein.jana.core.common.mvi.MviEffect
import com.hussein.jana.core.common.mvi.MviIntent
import com.hussein.jana.core.common.mvi.MviState
import com.hussein.jana.feature.home.tabs.live.domain.model.LessonExam
import com.hussein.jana.feature.home.tabs.live.domain.model.LessonFile
import com.hussein.jana.feature.home.tabs.live.domain.model.LiveError
import com.hussein.jana.feature.home.tabs.live.domain.model.LiveLesson

data class LessonDetailUiState(
    val isLoading: Boolean = true,
    val lesson: LiveLesson? = null,
    val files: List<LessonFile> = emptyList(),
    val exams: List<LessonExam> = emptyList(),
    val isCancelTarget: Boolean = false,
    val isCancelling: Boolean = false,
    /** Set when the lesson itself failed to load; files/exams failures use the flags below. */
    val error: LiveError? = null,
    val filesFailed: Boolean = false,
    val examsFailed: Boolean = false,
) : MviState

sealed interface LessonDetailIntent : MviIntent {
    data class LoadDetail(val lessonId: String) : LessonDetailIntent
    data class PreviewFileClicked(val file: LessonFile) : LessonDetailIntent
    data class DownloadFileClicked(val file: LessonFile) : LessonDetailIntent
    data class StartExamClicked(val exam: LessonExam) : LessonDetailIntent
    data object CancelLessonClicked : LessonDetailIntent
    data object CancelLessonConfirmed : LessonDetailIntent
    data object CancelLessonDismissed : LessonDetailIntent
}

sealed interface LessonDetailEffect : MviEffect {
    data class NavigateToFilePreview(val title: String, val url: String, val fileType: String) : LessonDetailEffect
    data class DownloadFile(val url: String) : LessonDetailEffect
    data class NavigateToExam(val examId: String) : LessonDetailEffect
    data class ShowError(val error: LiveError) : LessonDetailEffect
    data object LessonCancelled : LessonDetailEffect
    data class ShowCancelError(val error: LiveError) : LessonDetailEffect
}
