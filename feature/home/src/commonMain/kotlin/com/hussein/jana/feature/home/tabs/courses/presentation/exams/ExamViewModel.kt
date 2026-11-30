package com.hussein.jana.feature.home.tabs.courses.presentation.exams

import androidx.lifecycle.viewModelScope
import com.hussein.jana.core.common.mvi.BaseMviViewModel
import com.hussein.jana.feature.home.tabs.courses.domain.model.ExamAttempt
import com.hussein.jana.feature.home.tabs.courses.domain.model.ExamDetail
import com.hussein.jana.feature.home.tabs.courses.domain.model.ExamQuestion
import com.hussein.jana.feature.home.tabs.courses.domain.model.ExamQuestionOption
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class ExamViewModel(
    private val examId: String,
) : BaseMviViewModel<ExamUiState, ExamIntent, ExamEffect>(ExamUiState()) {

    init {
        loadExam()
    }

    override fun onIntent(intent: ExamIntent) = when (intent) {
        is ExamIntent.LoadExam -> loadExam()
        ExamIntent.StartExamClicked -> handleStartExam()
        is ExamIntent.SelectOption -> handleSelectOption(intent.questionId, intent.optionId)
        is ExamIntent.ToggleFlag -> handleToggleFlag(intent.questionId)
        ExamIntent.NextQuestionClicked -> handleNextQuestion()
        ExamIntent.PreviousQuestionClicked -> handlePreviousQuestion()
        ExamIntent.ShowSubmitConfirmClicked -> setState { copy(isSubmitConfirmVisible = true) }
        ExamIntent.DismissSubmitConfirmClicked -> setState { copy(isSubmitConfirmVisible = false) }
        ExamIntent.ConfirmSubmitClicked -> handleConfirmSubmit()
        ExamIntent.ViewHistoryClicked -> setState { copy(step = ExamStep.ATTEMPT_HISTORY) }
        ExamIntent.RetakeExamClicked -> handleStartExam()
        ExamIntent.BackClicked -> sendEffect(ExamEffect.NavigateBack)
    }

    private fun loadExam() {
        setState { copy(isLoading = true, error = null) }
        viewModelScope.launch {
            delay(500)
            val mockExam = ExamDetail(
                id = examId,
                title = "Calculus Integration Mid-Term Quiz",
                subject = "Mathematics",
                durationMinutes = 15,
                passingScorePercent = 70,
                totalQuestions = 5,
                questions = listOf(
                    ExamQuestion(
                        id = "q1",
                        questionText = "What is the integral of f(x) = 2x with respect to x?",
                        options = listOf(
                            ExamQuestionOption("o1", "x² + C"),
                            ExamQuestionOption("o2", "2x² + C"),
                            ExamQuestionOption("o3", "x + C"),
                            ExamQuestionOption("o4", "2 + C"),
                        ),
                        correctAnswerId = "o1",
                    ),
                    ExamQuestion(
                        id = "q2",
                        questionText = "Which integration technique is used for integrating the product of two functions u(x) and v'(x)?",
                        options = listOf(
                            ExamQuestionOption("o1", "Integration by Parts"),
                            ExamQuestionOption("o2", "Partial Fraction Decomposition"),
                            ExamQuestionOption("o3", "U-Substitution"),
                            ExamQuestionOption("o4", "Trigonometric Substitution"),
                        ),
                        correctAnswerId = "o1",
                    ),
                    ExamQuestion(
                        id = "q3",
                        questionText = "Evaluate the definite integral of 1 dx from x = 0 to x = 5.",
                        options = listOf(
                            ExamQuestionOption("o1", "0"),
                            ExamQuestionOption("o2", "1"),
                            ExamQuestionOption("o3", "5"),
                            ExamQuestionOption("o4", "10"),
                        ),
                        correctAnswerId = "o3",
                    ),
                    ExamQuestion(
                        id = "q4",
                        questionText = "What is the derivative of g(x) = sin(x)?",
                        options = listOf(
                            ExamQuestionOption("o1", "cos(x)"),
                            ExamQuestionOption("o2", "-cos(x)"),
                            ExamQuestionOption("o3", "tan(x)"),
                            ExamQuestionOption("o4", "-sin(x)"),
                        ),
                        correctAnswerId = "o1",
                    ),
                    ExamQuestion(
                        id = "q5",
                        questionText = "If F'(x) = f(x), then F(x) is called the ____ of f(x).",
                        options = listOf(
                            ExamQuestionOption("o1", "Antiderivative"),
                            ExamQuestionOption("o2", "Derivative"),
                            ExamQuestionOption("o3", "Limit"),
                            ExamQuestionOption("o4", "Asymptote"),
                        ),
                        correctAnswerId = "o1",
                    ),
                ),
            )

            val mockHistory = listOf(
                ExamAttempt(
                    attemptId = "att_1",
                    examId = examId,
                    examTitle = mockExam.title,
                    dateText = "Yesterday, 3:30 PM",
                    scorePercentage = 80,
                    isPassed = true,
                    correctCount = 4,
                    totalCount = 5,
                    timeTakenText = "8 mins 20 secs",
                )
            )

            setState {
                copy(
                    isLoading = false,
                    examDetail = mockExam,
                    attemptHistory = mockHistory,
                    step = ExamStep.INSTRUCTIONS,
                )
            }
        }
    }

    private fun handleStartExam() {
        val exam = currentState().examDetail ?: return
        val resetQuestions = exam.questions.map { it.copy(selectedAnswerId = null, isFlagged = false) }
        setState {
            copy(
                step = ExamStep.QUESTIONS,
                examDetail = exam.copy(questions = resetQuestions),
                currentQuestionIndex = 0,
                remainingSeconds = exam.durationMinutes * 60,
                isSubmitConfirmVisible = false,
            )
        }
        startTimer()
    }

    private fun startTimer() {
        viewModelScope.launch {
            while (currentState().step == ExamStep.QUESTIONS && currentState().remainingSeconds > 0) {
                delay(1000)
                setState { copy(remainingSeconds = remainingSeconds - 1) }
            }
            if (currentState().step == ExamStep.QUESTIONS && currentState().remainingSeconds == 0) {
                handleConfirmSubmit()
            }
        }
    }

    private fun handleSelectOption(questionId: String, optionId: String) {
        val exam = currentState().examDetail ?: return
        val updatedQuestions = exam.questions.map { q ->
            if (q.id == questionId) q.copy(selectedAnswerId = optionId) else q
        }
        setState { copy(examDetail = exam.copy(questions = updatedQuestions)) }
    }

    private fun handleToggleFlag(questionId: String) {
        val exam = currentState().examDetail ?: return
        val updatedQuestions = exam.questions.map { q ->
            if (q.id == questionId) q.copy(isFlagged = !q.isFlagged) else q
        }
        setState { copy(examDetail = exam.copy(questions = updatedQuestions)) }
    }

    private fun handleNextQuestion() {
        val maxIndex = (currentState().examDetail?.questions?.size ?: 1) - 1
        val current = currentState().currentQuestionIndex
        if (current < maxIndex) {
            setState { copy(currentQuestionIndex = current + 1) }
        }
    }

    private fun handlePreviousQuestion() {
        val current = currentState().currentQuestionIndex
        if (current > 0) {
            setState { copy(currentQuestionIndex = current - 1) }
        }
    }

    private fun handleConfirmSubmit() {
        val exam = currentState().examDetail ?: return
        setState { copy(isSubmitting = true, isSubmitConfirmVisible = false) }

        viewModelScope.launch {
            delay(800)
            var correct = 0
            exam.questions.forEach { q ->
                if (q.selectedAnswerId == q.correctAnswerId) correct++
            }
            val total = exam.questions.size
            val scorePercent = if (total > 0) ((correct.toFloat() / total.toFloat()) * 100).toInt() else 0
            val isPassed = scorePercent >= exam.passingScorePercent

            val attempt = ExamAttempt(
                attemptId = "att_${(1000..9999).random()}",
                examId = exam.id,
                examTitle = exam.title,
                dateText = "Just now",
                scorePercentage = scorePercent,
                isPassed = isPassed,
                correctCount = correct,
                totalCount = total,
                timeTakenText = "7 mins 45 secs",
            )

            setState {
                copy(
                    isSubmitting = false,
                    step = ExamStep.RESULTS,
                    latestAttempt = attempt,
                    attemptHistory = listOf(attempt) + attemptHistory,
                )
            }
        }
    }
}
