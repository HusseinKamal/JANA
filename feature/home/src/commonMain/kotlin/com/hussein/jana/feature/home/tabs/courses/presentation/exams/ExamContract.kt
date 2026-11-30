package com.hussein.jana.feature.home.tabs.courses.presentation.exams

import com.hussein.jana.core.common.mvi.MviEffect
import com.hussein.jana.core.common.mvi.MviIntent
import com.hussein.jana.core.common.mvi.MviState
import com.hussein.jana.feature.home.tabs.courses.domain.model.ExamAttempt
import com.hussein.jana.feature.home.tabs.courses.domain.model.ExamDetail

enum class ExamStep { INSTRUCTIONS, QUESTIONS, RESULTS, ATTEMPT_HISTORY }

data class ExamUiState(
    val step: ExamStep = ExamStep.INSTRUCTIONS,
    val examDetail: ExamDetail? = null,
    val currentQuestionIndex: Int = 0,
    val remainingSeconds: Int = 900,
    val isSubmitConfirmVisible: Boolean = false,
    val isSubmitting: Boolean = false,
    val latestAttempt: ExamAttempt? = null,
    val attemptHistory: List<ExamAttempt> = emptyList(),
    val isLoading: Boolean = true,
    val error: String? = null,
) : MviState

sealed interface ExamIntent : MviIntent {
    data class LoadExam(val examId: String) : ExamIntent
    data object StartExamClicked : ExamIntent
    data class SelectOption(val questionId: String, val optionId: String) : ExamIntent
    data class ToggleFlag(val questionId: String) : ExamIntent
    data object NextQuestionClicked : ExamIntent
    data object PreviousQuestionClicked : ExamIntent
    data object ShowSubmitConfirmClicked : ExamIntent
    data object DismissSubmitConfirmClicked : ExamIntent
    data object ConfirmSubmitClicked : ExamIntent
    data object ViewHistoryClicked : ExamIntent
    data object RetakeExamClicked : ExamIntent
    data object BackClicked : ExamIntent
}

sealed interface ExamEffect : MviEffect {
    data object NavigateBack : ExamEffect
    data class ShowSnackbar(val message: String) : ExamEffect
}
