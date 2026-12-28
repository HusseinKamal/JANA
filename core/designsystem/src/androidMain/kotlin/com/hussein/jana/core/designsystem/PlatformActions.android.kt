package com.hussein.jana.core.designsystem

import android.content.ActivityNotFoundException
import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.CalendarContract
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.TimeZone

actual fun openUrl(url: String) {
    _appContext?.startActivity(
        Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    )
}

internal actual val zoomScheme: String = "zoomus"

actual fun tryOpenUrl(url: String): Boolean {
    val ctx = _appContext ?: return false
    return try {
        ctx.startActivity(
            Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        )
        true
    } catch (_: ActivityNotFoundException) {
        false
    } catch (_: SecurityException) {
        false
    }
}

internal actual val nativeCalendarUrl: String = "content://com.android.calendar/time/"

actual suspend fun syncCalendarEvents(events: List<CalendarEvent>): CalendarSyncResult {
    val ctx = _appContext ?: return CalendarSyncResult.Failed("no context")
    if (events.isEmpty()) return CalendarSyncResult.Success(added = 0, skipped = 0)
    val soonest = events.minBy { it.startEpochMs }
    if (!CalendarPermissionRequester.ensureCalendarPermission()) {
        launchCalendarEditor(ctx, soonest)
        return CalendarSyncResult.PermissionDenied
    }
    return withContext(Dispatchers.IO) {
        try {
            val calendarId = findWritableCalendarId(ctx)
            if (calendarId == null) {
                launchCalendarEditor(ctx, soonest)
                CalendarSyncResult.Unavailable
            } else {
                var added = 0
                var skipped = 0
                events.forEach { event ->
                    if (eventExists(ctx, calendarId, event)) {
                        skipped++
                    } else {
                        insertEvent(ctx, calendarId, event)
                        added++
                    }
                }
                CalendarSyncResult.Success(added = added, skipped = skipped)
            }
        } catch (_: SecurityException) {
            CalendarSyncResult.PermissionDenied
        } catch (e: Exception) {
            CalendarSyncResult.Failed(e.message)
        }
    }
}

private const val REMINDER_MINUTES = 15
private const val IS_PRIMARY_COLUMN = "isPrimary"

/**
 * Visible, writable calendar. Preference: the Google account's own calendar, then a calendar
 * flagged primary, then the first one.
 */
private fun findWritableCalendarId(ctx: Context): Long? {
    val projection = arrayOf(
        CalendarContract.Calendars._ID,
        CalendarContract.Calendars.ACCOUNT_NAME,
        CalendarContract.Calendars.ACCOUNT_TYPE,
        CalendarContract.Calendars.OWNER_ACCOUNT,
        IS_PRIMARY_COLUMN,
    )
    val selection = "${CalendarContract.Calendars.VISIBLE} = 1 AND " +
        "${CalendarContract.Calendars.CALENDAR_ACCESS_LEVEL} >= ?"
    val args = arrayOf(CalendarContract.Calendars.CAL_ACCESS_CONTRIBUTOR.toString())
    var first: Long? = null
    var primary: Long? = null
    var google: Long? = null
    ctx.contentResolver.query(CalendarContract.Calendars.CONTENT_URI, projection, selection, args, null)
        ?.use { c ->
            while (c.moveToNext()) {
                val id = c.getLong(0)
                if (first == null) first = id
                if (primary == null && c.getInt(4) == 1) primary = id
                if (google == null && c.getString(2) == "com.google" && c.getString(1) == c.getString(3)) {
                    google = id
                }
            }
        }
    return google ?: primary ?: first
}

private fun eventExists(ctx: Context, calendarId: Long, event: CalendarEvent): Boolean {
    val selection = "${CalendarContract.Events.CALENDAR_ID} = ? AND " +
        "${CalendarContract.Events.DTSTART} = ? AND ${CalendarContract.Events.DELETED} = 0 AND " +
        "${CalendarContract.Events.DESCRIPTION} LIKE ?"
    val args = arrayOf(calendarId.toString(), event.startEpochMs.toString(), "%${calendarMarker(event.id)}%")
    return ctx.contentResolver.query(
        CalendarContract.Events.CONTENT_URI,
        arrayOf(CalendarContract.Events._ID),
        selection,
        args,
        null,
    )?.use { it.moveToFirst() } ?: false
}

private fun insertEvent(ctx: Context, calendarId: Long, event: CalendarEvent) {
    val values = ContentValues().apply {
        put(CalendarContract.Events.CALENDAR_ID, calendarId)
        put(CalendarContract.Events.TITLE, event.title)
        put(CalendarContract.Events.DTSTART, event.startEpochMs)
        put(CalendarContract.Events.DTEND, event.endEpochMs)
        put(CalendarContract.Events.DESCRIPTION, event.description)
        put(CalendarContract.Events.EVENT_LOCATION, event.location)
        put(CalendarContract.Events.EVENT_TIMEZONE, TimeZone.getDefault().id)
        put(CalendarContract.Events.HAS_ALARM, 1)
    }
    val uri = ctx.contentResolver.insert(CalendarContract.Events.CONTENT_URI, values)
        ?: error("Calendar provider rejected the event")
    val reminder = ContentValues().apply {
        put(CalendarContract.Reminders.EVENT_ID, ContentUris.parseId(uri))
        put(CalendarContract.Reminders.MINUTES, REMINDER_MINUTES)
        put(CalendarContract.Reminders.METHOD, CalendarContract.Reminders.METHOD_ALERT)
    }
    ctx.contentResolver.insert(CalendarContract.Reminders.CONTENT_URI, reminder)
}

/** Opens the system "new event" editor, used when events cannot be inserted directly. */
private fun launchCalendarEditor(ctx: Context, event: CalendarEvent) {
    try {
        ctx.startActivity(
            Intent(Intent.ACTION_INSERT, CalendarContract.Events.CONTENT_URI).apply {
                putExtra(CalendarContract.Events.TITLE, event.title)
                putExtra(CalendarContract.Events.DESCRIPTION, event.description)
                putExtra(CalendarContract.Events.EVENT_LOCATION, event.location)
                putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, event.startEpochMs)
                putExtra(CalendarContract.EXTRA_EVENT_END_TIME, event.endEpochMs)
                putExtra(CalendarContract.Events.EVENT_TIMEZONE, TimeZone.getDefault().id)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            },
        )
    } catch (_: ActivityNotFoundException) { /* no calendar app installed */ }
}
actual fun previewFile(url: String, mimeType: String) {
    val ctx = _appContext ?: return
    try {
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(Uri.parse(url), mimeType)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        ctx.startActivity(intent)
    } catch (_: Exception) { /* silent — no suitable viewer installed */ }
}
