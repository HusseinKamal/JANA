package com.hussein.jana.feature.home.tabs.profile.presentation.feedback

import androidx.lifecycle.viewModelScope
import com.hussein.jana.core.common.mvi.BaseMviViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class FeedbackViewModel(
    private val lessonId: String,
    private val initialLessonTitle: String,
) : BaseMviViewModel<FeedbackUiState, FeedbackIntent, FeedbackEffect>(
    FeedbackUiState(
        lessonId = lessonId,
        lessonTitle = initialLessonTitle.ifBlank { "Advanced Calculus & Integration" },
        history = listOf(
            FeedbackItem(
                id = "fb_1",
                lessonTitle = "Differential Equations – Session 3",
                teacherName = "Dr. Ahmed Hassan",
                rating = 5,
                comment = "Excellent session! The step-by-step calculus examples were very helpful.",
                dateText = "Nov 11, 2023",
            ),
            FeedbackItem(
                id = "fb_2",
                lessonTitle = "Optics & Light Refraction",
                teacherName = "Prof. Mona El-Sayed",
                rating = 4,
                comment = "Great explanation of Snell's Law.",
                dateText = "Nov 9, 2023",
            ),
        ),
    )
) {

    override fun onIntent(intent: FeedbackIntent) = when (intent) {
        is FeedbackIntent.RatingChanged -> setState { copy(rating = intent.rating) }
        is FeedbackIntent.CommentChanged -> setState { copy(comment = intent.value) }
        FeedbackIntent.SubmitClicked -> handleSubmit()
        FeedbackIntent.ViewHistoryClicked -> setState { copy(isHistoryMode = !isHistoryMode) }
        FeedbackIntent.BackClicked -> sendEffect(FeedbackEffect.NavigateBack)
    }

    private fun handleSubmit() {
        if (currentState().comment.isBlank()) {
            sendEffect(FeedbackEffect.ShowSnackbar("Please write a short feedback comment"))
            return
        }

        setState { copy(isSubmitting = true) }
        viewModelScope.launch {
            delay(800)
            val newEntry = FeedbackItem(
                id = "fb_${(1000..9999).random()}",
                lessonTitle = currentState().lessonTitle,
                teacherName = "Dr. Ahmed Hassan",
                rating = currentState().rating,
                comment = currentState().comment,
                dateText = "Just now",
            )
            setState {
                copy(
                    isSubmitting = false,
                    history = listOf(newEntry) + history,
                    isHistoryMode = true,
                )
            }
            sendEffect(FeedbackEffect.ShowSnackbar("Thank you for your feedback!"))
        }
    }
}
