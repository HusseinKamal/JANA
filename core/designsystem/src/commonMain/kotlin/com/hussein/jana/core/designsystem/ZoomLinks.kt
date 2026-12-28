package com.hussein.jana.core.designsystem

/** URL scheme of the Zoom app on this platform (`zoomus` on Android/iOS, `zoommtg` on desktop). */
internal expect val zoomScheme: String

/**
 * Raw (still percent-encoded) `pwd` query value of a Zoom join URL, or null when absent or blank.
 * It is copied into the deep link unchanged, so no decoding or re-encoding is needed.
 */
internal fun parseZoomPasscode(joinUrl: String): String? {
    val query = joinUrl.substringBefore('#').substringAfter('?', missingDelimiterValue = "")
    if (query.isEmpty()) return null
    return query.split('&')
        .firstOrNull { it.substringBefore('=') == "pwd" }
        ?.substringAfter('=', missingDelimiterValue = "")
        ?.takeIf { it.isNotBlank() }
}

internal fun zoomDeepLink(scheme: String, meetingNumber: Long, passcode: String?): String =
    "$scheme://zoom.us/join?confno=$meetingNumber" + (passcode?.let { "&pwd=$it" } ?: "")

/**
 * Opens the exact Zoom meeting in the Zoom app via its deep link. Falls back to the https
 * [joinUrl] (browser or Zoom universal link) when the app cannot handle the deep link.
 * Returns false when nothing could be opened.
 */
fun openZoomMeeting(meetingNumber: Long, joinUrl: String): Boolean =
    tryOpenUrl(zoomDeepLink(zoomScheme, meetingNumber, parseZoomPasscode(joinUrl))) ||
        (joinUrl.isNotBlank() && tryOpenUrl(joinUrl))
