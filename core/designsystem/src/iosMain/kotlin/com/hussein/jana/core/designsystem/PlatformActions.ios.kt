package com.hussein.jana.core.designsystem

import platform.Foundation.NSURL
import platform.UIKit.UIApplication

@Suppress("DEPRECATION")
actual fun openUrl(url: String) {
    NSURL.URLWithString(url)?.let {
        UIApplication.sharedApplication.openURL(it)
    }
}

internal actual val zoomScheme: String = "zoomus"

/**
 * UNVERIFIED on Windows (no Kotlin/Native build). `canOpenURL` needs the scheme listed in
 * `LSApplicationQueriesSchemes` (Info.plist); https URLs are always openable.
 */
actual fun tryOpenUrl(url: String): Boolean {
    val nsUrl = NSURL.URLWithString(url) ?: return false
    val app = UIApplication.sharedApplication
    if (!app.canOpenURL(nsUrl)) return false
    app.openURL(nsUrl, options = emptyMap<Any?, Any?>(), completionHandler = null)
    return true
}

/** iOS opens the native Calendar app via the calshow:// scheme. */
internal actual val nativeCalendarUrl: String = "calshow://"

// Temporary stub, replaced by the EventKit implementation.
actual suspend fun syncCalendarEvents(events: List<CalendarEvent>): CalendarSyncResult =
    CalendarSyncResult.Unavailable

/** Preview a file by opening its URL in the platform default handler. */
actual fun previewFile(url: String, mimeType: String) {
    openUrl(url)
}
