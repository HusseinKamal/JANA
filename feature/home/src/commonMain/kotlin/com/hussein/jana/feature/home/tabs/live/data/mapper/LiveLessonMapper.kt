@file:OptIn(ExperimentalTime::class)

package com.hussein.jana.feature.home.tabs.live.data.mapper

import com.hussein.jana.core.network.ApiConfig
import com.hussein.jana.feature.home.tabs.live.data.remote.dto.BookingDto
import com.hussein.jana.feature.home.tabs.live.data.remote.dto.ExamSummaryDto
import com.hussein.jana.feature.home.tabs.live.data.remote.dto.LessonFileDto
import com.hussein.jana.feature.home.tabs.live.data.remote.dto.LessonResponseDto
import com.hussein.jana.feature.home.tabs.live.data.remote.dto.ZoomJoinDto
import com.hussein.jana.feature.home.tabs.live.domain.model.LessonExam
import com.hussein.jana.feature.home.tabs.live.domain.model.LessonFile
import com.hussein.jana.feature.home.tabs.live.domain.model.LessonFileType
import com.hussein.jana.feature.home.tabs.live.domain.model.LessonStatus
import com.hussein.jana.feature.home.tabs.live.domain.model.LiveLesson
import com.hussein.jana.feature.home.tabs.live.domain.model.ZoomJoinInfo
import kotlin.time.Clock
import kotlin.time.ExperimentalTime
import kotlin.time.Instant

internal fun nowEpochMs(): Long = Clock.System.now().toEpochMilliseconds()

private const val MS_PER_MINUTE = 60_000L

/**
 * Parses an ISO-8601 instant; an unexpected value yields 0 instead of throwing. Uses the stdlib
 * [Instant]: the JVM runtime resolves kotlinx-datetime 0.7.1 (via Compose Material3), which no
 * longer has kotlinx.datetime.Instant, while Android/iOS compile and run against 0.6.0.
 */
internal fun parseEpochMs(value: String?): Long =
    value?.let { runCatching { Instant.parse(it).toEpochMilliseconds() }.getOrNull() } ?: 0L

internal fun durationMinutesOf(startMs: Long, endMs: Long): Int =
    if (endMs > startMs) ((endMs - startMs) / MS_PER_MINUTE).toInt() else 0

/**
 * A booking carries no lesson status, so it is derived from the booking status and the client
 * clock: ATTENDED or past the end -> ENDED, inside the time window -> LIVE_NOW, else UPCOMING.
 * The detail call ([LessonResponseDto.toDomain]) returns the authoritative backend status.
 */
internal fun BookingDto.toDomain(nowMs: Long = nowEpochMs()): LiveLesson {
    val start = parseEpochMs(lessonStartAt)
    val end = parseEpochMs(lessonEndAt)
    val status = when {
        this.status == BOOKING_CANCELLED -> LessonStatus.CANCELLED
        this.status == BOOKING_ATTENDED -> LessonStatus.ENDED
        end in 1 until nowMs -> LessonStatus.ENDED
        start in 1..nowMs -> LessonStatus.LIVE_NOW
        else -> LessonStatus.UPCOMING
    }
    return LiveLesson(
        // Detail, Zoom, files and exams take the lesson id; cancelling takes the booking id.
        id = lessonId,
        bookingId = id,
        subject = subjectName,
        title = lessonTitle,
        teacherName = teacherName.orEmpty(),
        startEpochMs = start,
        endEpochMs = end,
        durationMinutes = durationMinutesOf(start, end),
        status = status,
    )
}

internal const val BOOKING_ATTENDED = "ATTENDED"
internal const val BOOKING_CANCELLED = "CANCELLED"

internal fun LessonResponseDto.toDomain(): LiveLesson {
    val start = parseEpochMs(startAt)
    val end = parseEpochMs(endAt)
    return LiveLesson(
        id = id,
        subject = subjectName,
        title = title,
        teacherName = teacherName.orEmpty(),
        startEpochMs = start,
        endEpochMs = end,
        durationMinutes = durationMinutesOf(start, end),
        status = when (status) {
            "LIVE" -> LessonStatus.LIVE_NOW
            "COMPLETED" -> LessonStatus.ENDED
            "CANCELLED" -> LessonStatus.CANCELLED
            else -> LessonStatus.UPCOMING // SCHEDULED, DRAFT, unknown
        },
        zoomUrl = zoomInfo?.joinUrl.orEmpty(),
        description = description.orEmpty(),
    )
}

internal fun ZoomJoinDto.toDomain(): ZoomJoinInfo = ZoomJoinInfo(
    meetingId = meetingId,
    meetingNumber = meetingNumber,
    joinUrl = joinUrl,
    sdkSignature = sdkSignature,
    sdkKey = sdkKey,
)

internal fun LessonFileDto.toDomain(): LessonFile = LessonFile(
    id = id,
    title = originalFilename,
    sizeText = sizeBytes?.let(::formatFileSize).orEmpty(),
    fileType = fileTypeOf(contentType, originalFilename),
    downloadUrl = resolveUrl(downloadUrl),
)

/** Only published exams reach students; [lessonId] scopes them to one lesson. */
internal fun List<ExamSummaryDto>.toLessonExams(lessonId: String): List<LessonExam> =
    filter { it.isPublished && it.scopeType == "LESSON" && it.scopeId == lessonId }
        .map {
            LessonExam(
                id = it.id,
                title = it.title,
                isTimed = it.examType == "TIMED",
                durationMinutes = it.durationMinutes ?: 0,
            )
        }

internal fun fileTypeOf(contentType: String?, filename: String): LessonFileType {
    val type = contentType.orEmpty().lowercase()
    val ext = filename.substringAfterLast('.', "").lowercase()
    return when {
        "pdf" in type || ext == "pdf" -> LessonFileType.PDF
        "wordprocessingml" in type || type == "application/msword" || ext == "docx" || ext == "doc" ->
            LessonFileType.DOCX
        "presentationml" in type || type == "application/vnd.ms-powerpoint" || ext == "pptx" || ext == "ppt" ->
            LessonFileType.PPTX
        else -> LessonFileType.OTHER
    }
}

/** "512 B", "1.5 KB", "2.3 MB": the unit symbols read the same in English and Arabic UIs. */
internal fun formatFileSize(bytes: Long): String {
    if (bytes < 1024) return "$bytes B"
    val kb = bytes / 1024.0
    if (kb < 1024) return "${oneDecimal(kb)} KB"
    return "${oneDecimal(kb / 1024.0)} MB"
}

private fun oneDecimal(value: Double): String {
    val tenths = (value * 10).toLong()
    return "${tenths / 10}.${tenths % 10}"
}

/** Relative backend URLs (e.g. `/files/x.pdf`) resolve against the server root. */
internal fun resolveUrl(url: String): String = when {
    url.isBlank() -> ""
    url.startsWith("http://") || url.startsWith("https://") -> url
    else -> ApiConfig.BASE_URL.trimEnd('/') + "/" + url.trimStart('/')
}
