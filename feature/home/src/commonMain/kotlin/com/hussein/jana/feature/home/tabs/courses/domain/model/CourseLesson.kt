package com.hussein.jana.feature.home.tabs.courses.domain.model

data class CourseLesson(
    val id: String,
    val title: String,
    val durationMinutes: Int,
    val isCompleted: Boolean = false,
    val hasExam: Boolean = false,
    val zoomMeetingId: String = "854-129-9031",
    val zoomPasscode: String = "JANA2024",
    val zoomUrl: String = "https://zoom.us/j/8541299031",
    val teacherName: String = "Dr. Ahmed Hassan",
    val subject: String = "Mathematics",
    val description: String = "Interactive Zoom meeting session covering core concepts, live problem solving, and Q&A.",
    val lastPositionSeconds: Long = 0L,
    val totalDurationSeconds: Long = 1800L,
)
