package com.hussein.jana.core.designsystem

/** A lesson to add to the device calendar. Times are UTC epoch milliseconds. */
data class CalendarEvent(
    /** Stable lesson id; used to detect events that were already added. */
    val id: String,
    val title: String,
    val startEpochMs: Long,
    val endEpochMs: Long,
    val description: String? = null,
    val location: String? = null,
)

sealed interface CalendarSyncResult {
    /**
     * [added] events were created and [skipped] were already present.
     * [savedPath] is set when the platform could only write a calendar file (Desktop) and
     * [openedExternally] when the events were handed to the system calendar app (Desktop .ics).
     */
    data class Success(
        val added: Int,
        val skipped: Int,
        val savedPath: String? = null,
        val openedExternally: Boolean = false,
    ) : CalendarSyncResult

    /** The user denied calendar access. */
    data object PermissionDenied : CalendarSyncResult

    /** The device has no calendar that can store the events. */
    data object Unavailable : CalendarSyncResult

    /** Writing failed for another reason. */
    data class Failed(val reason: String? = null) : CalendarSyncResult
}

internal const val LESSON_MARKER_PREFIX = "Jana lesson id: "

/** Line stored in an event's description so a later sync can recognize it. */
fun calendarMarker(id: String): String = LESSON_MARKER_PREFIX + id
