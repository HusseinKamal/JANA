package com.hussein.jana.core.designsystem

import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

private const val CRLF = "\r\n"
private const val MAX_LINE_OCTETS = 75
private val utcStamp: DateTimeFormatter =
    DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss'Z'").withZone(ZoneOffset.UTC)

/** RFC 5545 calendar for [events]; every line (including the last) ends with CRLF. */
internal fun buildIcs(events: List<CalendarEvent>, nowEpochMs: Long): String {
    val stamp = utcStamp.format(Instant.ofEpochMilli(nowEpochMs))
    val lines = mutableListOf(
        "BEGIN:VCALENDAR",
        "VERSION:2.0",
        "PRODID:-//JANA//Live Lessons//EN",
        "CALSCALE:GREGORIAN",
        "METHOD:PUBLISH",
    )
    for (event in events) {
        lines += "BEGIN:VEVENT"
        lines += "UID:${event.id}@jana.app"
        lines += "DTSTAMP:$stamp"
        lines += "DTSTART:${utcStamp.format(Instant.ofEpochMilli(event.startEpochMs))}"
        lines += "DTEND:${utcStamp.format(Instant.ofEpochMilli(event.endEpochMs))}"
        lines += "SUMMARY:${escapeIcsText(event.title)}"
        event.description?.takeIf { it.isNotEmpty() }?.let { lines += "DESCRIPTION:${escapeIcsText(it)}" }
        event.location?.takeIf { it.isNotEmpty() }?.let {
            lines += "LOCATION:${escapeIcsText(it)}"
            if (it.startsWith("http")) lines += "URL:$it"
        }
        lines += "BEGIN:VALARM"
        lines += "TRIGGER:-PT15M"
        lines += "ACTION:DISPLAY"
        lines += "DESCRIPTION:${escapeIcsText(event.title)}"
        lines += "END:VALARM"
        lines += "END:VEVENT"
    }
    lines += "END:VCALENDAR"
    return lines.joinToString(separator = "") { foldIcsLine(it) + CRLF }
}

/** Escapes backslash first, then `;`, `,` and line breaks (RFC 5545 section 3.3.11). */
internal fun escapeIcsText(text: String): String = buildString {
    var i = 0
    while (i < text.length) {
        when (val ch = text[i]) {
            '\\' -> append("\\\\")
            ';' -> append("\\;")
            ',' -> append("\\,")
            '\r' -> {
                append("\\n")
                if (i + 1 < text.length && text[i + 1] == '\n') i++
            }
            '\n' -> append("\\n")
            else -> append(ch)
        }
        i++
    }
}

/**
 * Folds [line] so no physical line exceeds 75 octets of UTF-8; continuation lines start with one
 * space. Never splits a multi-byte character. The result joins the parts with CRLF and no
 * trailing CRLF.
 */
internal fun foldIcsLine(line: String): String {
    val out = StringBuilder()
    var octets = 0
    var i = 0
    while (i < line.length) {
        val codePoint = line.codePointAt(i)
        val chars = Character.charCount(codePoint)
        val size = String(Character.toChars(codePoint)).toByteArray(Charsets.UTF_8).size
        if (octets + size > MAX_LINE_OCTETS) {
            out.append(CRLF).append(' ')
            octets = 1
        }
        out.appendCodePoint(codePoint)
        octets += size
        i += chars
    }
    return out.toString()
}
