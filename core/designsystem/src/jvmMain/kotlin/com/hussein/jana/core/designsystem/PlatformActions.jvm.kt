package com.hussein.jana.core.designsystem

import java.awt.Desktop
import java.net.URI

actual fun openUrl(url: String) {
    try {
        if (Desktop.isDesktopSupported()) {
            Desktop.getDesktop().browse(URI(url))
        }
    } catch (_: Exception) { /* silent — desktop may not support browsing */ }
}

internal actual val zoomScheme: String = "zoommtg"

actual fun tryOpenUrl(url: String): Boolean = try {
    if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
        Desktop.getDesktop().browse(URI(url))
        true
    } else {
        false
    }
} catch (_: Exception) {
    false
}

/** Desktop opens Google Calendar in the system browser. */
internal actual val nativeCalendarUrl: String = "https://calendar.google.com"

// Temporary stub, replaced by the .ics implementation.
actual suspend fun syncCalendarEvents(events: List<CalendarEvent>): CalendarSyncResult =
    CalendarSyncResult.Unavailable

/** Preview a file by opening its URL in the system browser. */
actual fun previewFile(url: String, mimeType: String) {
    openUrl(url)
}
