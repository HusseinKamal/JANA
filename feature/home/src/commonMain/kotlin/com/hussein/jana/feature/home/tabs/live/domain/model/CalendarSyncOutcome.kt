package com.hussein.jana.feature.home.tabs.live.domain.model

/** Result of adding lessons to the device calendar, independent of the platform API. */
sealed interface CalendarSyncOutcome {
    /** [added] lessons were created, [skipped] were already in the calendar. */
    data class Synced(
        val added: Int,
        val skipped: Int,
        val savedPath: String? = null,
        val openedExternally: Boolean = false,
    ) : CalendarSyncOutcome

    data object PermissionDenied : CalendarSyncOutcome
    data object Unavailable : CalendarSyncOutcome
    data class Failed(val reason: String? = null) : CalendarSyncOutcome
}