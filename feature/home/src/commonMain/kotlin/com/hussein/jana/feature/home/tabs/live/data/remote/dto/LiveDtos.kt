package com.hussein.jana.feature.home.tabs.live.data.remote.dto

import kotlinx.serialization.Serializable

/*
 * Shapes mirror Swagger (/v3/api-docs). Enum-like fields stay Strings so a new backend value
 * never breaks parsing; mappers fall back to safe defaults. Unknown keys (pageable, sort...)
 * are ignored by the shared Json configuration.
 */

/** `PageBookingResponse` (`/students/me/lessons`, `/students/me/bookings`). */
@Serializable
data class BookingPageDto(
    val content: List<BookingDto> = emptyList(),
    val totalPages: Int = 0,
    val totalElements: Long = 0,
    val size: Int = 0,
    val number: Int = 0,
    val first: Boolean = true,
    val last: Boolean = true,
    val empty: Boolean = true,
    val numberOfElements: Int = 0,
)

/** `BookingResponse`. [status]: CONFIRMED | CANCELLED | ATTENDED. */
@Serializable
data class BookingDto(
    val id: String,
    val lessonId: String,
    val lessonTitle: String = "",
    val lessonStartAt: String,
    val lessonEndAt: String,
    val teacherName: String? = null,
    val subjectName: String = "",
    val studentId: String? = null,
    val status: String = "",
    val paymentStatus: String? = null,
    val bookedAt: String? = null,
    val cancelledAt: String? = null,
)

/** `LessonResponse`. [status]: DRAFT | SCHEDULED | LIVE | COMPLETED | CANCELLED. */
@Serializable
data class LessonResponseDto(
    val id: String,
    val teacherId: String? = null,
    val teacherName: String? = null,
    val subjectId: String? = null,
    val subjectName: String = "",
    val title: String = "",
    val description: String? = null,
    val startAt: String,
    val endAt: String,
    val timezone: String? = null,
    val status: String = "",
    val lessonType: String? = null,
    val zoomInfo: LessonZoomInfoDto? = null,
)

/** `LessonZoomInfo`. */
@Serializable
data class LessonZoomInfoDto(
    val meetingId: String? = null,
    val joinUrl: String? = null,
    val status: String? = null,
)

/** `StudentZoomCredentials` from `GET /lessons/{id}/zoom/join`. */
@Serializable
data class ZoomJoinDto(
    val meetingId: String = "",
    val meetingNumber: Long = 0,
    val joinUrl: String = "",
    val sdkSignature: String = "",
    val sdkKey: String = "",
)

/** `LessonFileDto` from `GET /lessons/{lessonId}/files`. */
@Serializable
data class LessonFileDto(
    val id: String,
    val recordedLessonId: String? = null,
    val storageKey: String? = null,
    val originalFilename: String = "",
    val contentType: String? = null,
    val sizeBytes: Long? = null,
    val downloadUrl: String = "",
    val createdAt: String? = null,
)

/** `ExamSummaryDto` from `GET /teachers/{teacherId}/exams`. */
@Serializable
data class ExamSummaryDto(
    val id: String,
    val teacherId: String? = null,
    val title: String = "",
    val examType: String = "",
    val durationMinutes: Int? = null,
    val deadlineAt: String? = null,
    val isPublished: Boolean = false,
    val passScore: Double? = null,
    val scopeType: String? = null,
    val scopeId: String? = null,
    val questionCount: Int = 0,
    val createdAt: String? = null,
)

