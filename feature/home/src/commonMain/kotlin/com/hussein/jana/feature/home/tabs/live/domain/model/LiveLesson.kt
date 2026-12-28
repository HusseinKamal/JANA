package com.hussein.jana.feature.home.tabs.live.domain.model

enum class LessonStatus {
    UPCOMING, LIVE_NOW, ENDED
}

data class LiveLesson(
    val id: String,
    val subject: String,
    val title: String,
    val teacherName: String = "",
    val startEpochMs: Long = 0L,
    val endEpochMs: Long = 0L,
    val durationMinutes: Int = 0,
    val status: LessonStatus = LessonStatus.UPCOMING,
    val zoomUrl: String = "",
    val description: String = "",
)
