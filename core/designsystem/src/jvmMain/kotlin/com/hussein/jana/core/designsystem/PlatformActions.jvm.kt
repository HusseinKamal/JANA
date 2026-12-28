package com.hussein.jana.core.designsystem

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.awt.Desktop
import java.io.File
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

private const val ICS_FILE_NAME = "jana-lessons.ics"

/**
 * Writes the events as an .ics file and opens it with the default calendar app. When the file
 * cannot be opened it is copied to the Downloads folder (or the home folder) and the path is
 * returned. Desktop cannot see existing calendar entries, so nothing is reported as skipped;
 * the stable UID makes calendar apps replace an event that is imported again.
 */
actual suspend fun syncCalendarEvents(events: List<CalendarEvent>): CalendarSyncResult {
    if (events.isEmpty()) return CalendarSyncResult.Success(added = 0, skipped = 0)
    return withContext(Dispatchers.IO) {
        try {
            val ics = buildIcs(events, nowEpochMs = System.currentTimeMillis())
            val file = File(System.getProperty("java.io.tmpdir"), ICS_FILE_NAME)
            file.writeBytes(ics.toByteArray(Charsets.UTF_8))
            val opened = try {
                Desktop.isDesktopSupported() &&
                    Desktop.getDesktop().isSupported(Desktop.Action.OPEN) &&
                    run { Desktop.getDesktop().open(file); true }
            } catch (_: Exception) {
                false
            }
            if (opened) {
                CalendarSyncResult.Success(added = events.size, skipped = 0, openedExternally = true)
            } else {
                val home = File(System.getProperty("user.home"))
                val dir = File(home, "Downloads").takeIf { it.isDirectory } ?: home
                val target = File(dir, ICS_FILE_NAME)
                file.copyTo(target, overwrite = true)
                CalendarSyncResult.Success(added = events.size, skipped = 0, savedPath = target.absolutePath)
            }
        } catch (e: Exception) {
            CalendarSyncResult.Failed(e.message)
        }
    }
}

/** Preview a file by opening its URL in the system browser. */
actual fun previewFile(url: String, mimeType: String) {
    openUrl(url)
}
