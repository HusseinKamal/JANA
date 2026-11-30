package com.hussein.jana.feature.home.tabs.courses.domain.model

data class ExamQuestionOption(
    val id: String,
    val text: String,
)

data class ExamQuestion(
    val id: String,
    val questionText: String,
    val options: List<ExamQuestionOption>,
    val correctAnswerId: String,
    val selectedAnswerId: String? = null,
    val isFlagged: Boolean = false,
)

data class ExamAttempt(
    val attemptId: String,
    val examId: String,
    val examTitle: String,
    val dateText: String,
    val scorePercentage: Int,
    val isPassed: Boolean,
    val correctCount: Int,
    val totalCount: Int,
    val timeTakenText: String,
)

data class ExamDetail(
    val id: String,
    val title: String,
    val subject: String,
    val durationMinutes: Int = 15,
    val passingScorePercent: Int = 70,
    val totalQuestions: Int = 5,
    val instructions: List<String> = listOf(
        "Ensure you have a stable internet connection before starting.",
        "The timer will start automatically once you click Start Exam.",
        "You can flag questions to review them before final submission.",
        "Results will be displayed immediately upon submission.",
    ),
    val questions: List<ExamQuestion> = emptyList(),
)
