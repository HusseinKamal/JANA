package com.hussein.jana.feature.home.tabs.profile.presentation.feedback

import com.hussein.jana.core.common.mvi.MviEffect
import com.hussein.jana.core.common.mvi.MviIntent
import com.hussein.jana.core.common.mvi.MviState

data class FeedbackItem(
    val id: String,
    val lessonTitle: String,
    val teacherName: String,
    val rating: Int,
    val comment: String,
    val dateText: String,
)

data class FeedbackUiState(
    val lessonId: String = "",
    val lessonTitle: String = "",
    val rating: Int = 5,
    val comment: String = "",
    val isSubmitting: Boolean = false,
    val history: List<FeedbackItem> = emptyList(),
    val isHistoryMode: Boolean = false,
) : MviState

sealed interface FeedbackIntent : MviIntent {
    data class RatingChanged(val rating: Int) : FeedbackIntent
    data class CommentChanged(val value: String) : FeedbackIntent
    data object SubmitClicked : FeedbackIntent
    data object ViewHistoryClicked : FeedbackIntent
    data object BackClicked : FeedbackIntent
}

sealed interface FeedbackEffect : MviEffect {
    data object NavigateBack : FeedbackEffect
    data class ShowSnackbar(val message: String) : FeedbackEffect
}
