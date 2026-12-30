package com.hussein.jana.feature.home.tabs.live.domain.model

enum class LessonStatus {
    UPCOMING, LIVE_NOW, ENDED, CANCELLED
}

data class LiveLesson(
    /** The lesson id. Detail, Zoom, files and exams all take this one. */
    val id: String,
    /**
     * The student's booking id, set for lessons that come from the bookings lists. Cancelling
     * needs it. Blank for a lesson loaded from `GET /lessons/{id}`, which has no booking.
     */
    val bookingId: String = "",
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
