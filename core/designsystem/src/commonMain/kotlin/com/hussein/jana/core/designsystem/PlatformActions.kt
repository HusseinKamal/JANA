package com.hussein.jana.core.designsystem

/**
 * Opens a URL using the platform's default handler.
 * Works for tel:, https://wa.me/, mailto:, and regular HTTPS URLs.
 */
expect fun openUrl(url: String)

/**
 * Like [openUrl] but reports whether a handler accepted the URL (false when no app can open it,
 * e.g. an uninstalled app's custom scheme).
 */
expect fun tryOpenUrl(url: String): Boolean

/**
 * Opens the device's native calendar app.
 *  - Android  → content://com.android.calendar/time/ (native Calendar)
 *  - iOS      → calshow://  (iOS Calendar app)
 *  - Desktop  → https://calendar.google.com (web browser)
 */
fun openNativeCalendar() = openUrl(nativeCalendarUrl)
internal expect val nativeCalendarUrl: String

/**
 * Adds [events] to the device calendar.
 *  - Android: inserts directly (asks for calendar permission first); events already present
 *    are skipped. Without permission or a writable calendar the system editor opens for the
 *    soonest event and [CalendarSyncResult.PermissionDenied] / [CalendarSyncResult.Unavailable]
 *    is returned.
 *  - iOS: EventKit, same duplicate rule.
 *  - Desktop: writes an .ics file and opens it, or saves it to Downloads.
 */
expect suspend fun syncCalendarEvents(events: List<CalendarEvent>): CalendarSyncResult

/**
 * Previews a file at [url] with the given [mimeType] using the platform's
 * default viewer (browser, file viewer, etc.).
 */
expect fun previewFile(url: String, mimeType: String)

/** Convenience wrapper — opens a Zoom meeting URL via the platform URL handler. */
fun openZoomUrl(url: String) = openUrl(url)
