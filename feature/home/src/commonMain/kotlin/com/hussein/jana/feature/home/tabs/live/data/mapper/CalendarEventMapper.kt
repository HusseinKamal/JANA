package com.hussein.jana.feature.home.tabs.live.data.mapper

import com.hussein.jana.core.designsystem.CalendarEvent
import com.hussein.jana.core.designsystem.CalendarSyncResult
import com.hussein.jana.core.designsystem.calendarMarker
import com.hussein.jana.feature.home.tabs.live.domain.model.CalendarSyncOutcome
import com.hussein.jana.feature.home.tabs.live.domain.model.LiveLesson

private const val MINUTE_MS = 60_000L
private const val FALLBACK_DURATION_MINUTES = 60

/**
 * The "Join:" prefix and the lesson-id marker are calendar data, not UI text: the marker is
 * what later syncs search for to avoid duplicates.
 */
fun LiveLesson.toCalendarEvent(): CalendarEvent {
    val eventTitle = if (subject.isNotBlank() && !title.contains(subject, ignoreCase = true)) {
        "$title - $subject"
    } else {
        title
    }
    val end = when {
        durationMinutes > 0 -> startEpochMs + durationMinutes * MINUTE_MS
        endEpochMs > startEpochMs -> endEpochMs
        else -> startEpochMs + FALLBACK_DURATION_MINUTES * MINUTE_MS
    }
    val body = listOfNotNull(
        description.takeIf { it.isNotBlank() },
        zoomUrl.takeIf { it.isNotBlank() }?.let { "Join: $it" },
        calendarMarker(id),
    ).joinToString("\n")
    return CalendarEvent(
        id = id,
        title = eventTitle,
        startEpochMs = startEpochMs,
        endEpochMs = end,
        description = body,
        location = zoomUrl.takeIf { it.isNotBlank() },
    )
}

fun CalendarSyncResult.toOutcome(): CalendarSyncOutcome = when (this) {
    is CalendarSyncResult.Success ->
        CalendarSyncOutcome.Synced(added, skipped, savedPath, openedExternally)
    CalendarSyncResult.PermissionDenied -> CalendarSyncOutcome.PermissionDenied
    CalendarSyncResult.Unavailable -> CalendarSyncOutcome.Unavailable
    is CalendarSyncResult.Failed -> CalendarSyncOutcome.Failed(reason)
}