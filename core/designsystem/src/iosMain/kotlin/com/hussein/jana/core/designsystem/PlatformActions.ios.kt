package com.hussein.jana.core.designsystem

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.ObjCObjectVar
import kotlinx.cinterop.alloc
import kotlinx.cinterop.cValue
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.value
import kotlinx.coroutines.suspendCancellableCoroutine
import platform.EventKit.EKAlarm
import platform.EventKit.EKEntityTypeEvent
import platform.EventKit.EKEvent
import platform.EventKit.EKEventStore
import platform.EventKit.EKSpanThisEvent
import platform.Foundation.NSDate
import platform.Foundation.NSError
import platform.Foundation.NSOperatingSystemVersion
import platform.Foundation.NSProcessInfo
import platform.Foundation.NSURL
import platform.UIKit.UIApplication
import kotlin.coroutines.resume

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

/**
 * Adds the events through EventKit. Events whose notes already contain the lesson marker in the
 * same time window are skipped.
 *
 * UNVERIFIED: written on Windows without a Kotlin/Native build. Binding names
 * (`requestFullAccessToEventsWithCompletion`, `requestAccessToEntityType:completion:`,
 * `saveEvent:span:commit:error:`) must be checked when this is first compiled on a Mac.
 */
@OptIn(ExperimentalForeignApi::class)
actual suspend fun syncCalendarEvents(events: List<CalendarEvent>): CalendarSyncResult {
    if (events.isEmpty()) return CalendarSyncResult.Success(added = 0, skipped = 0)
    val store = EKEventStore()
    if (!requestCalendarAccess(store)) return CalendarSyncResult.PermissionDenied
    val defaultCalendar = store.defaultCalendarForNewEvents ?: return CalendarSyncResult.Unavailable

    var added = 0
    var skipped = 0
    for (event in events) {
        val start = NSDate.dateWithTimeIntervalSince1970(event.startEpochMs / 1000.0)
        val end = NSDate.dateWithTimeIntervalSince1970(event.endEpochMs / 1000.0)
        val marker = calendarMarker(event.id)
        val predicate = store.predicateForEventsWithStartDate(start, endDate = end, calendars = null)
        val exists = store.eventsMatchingPredicate(predicate).any { (it as? EKEvent)?.notes?.contains(marker) == true }
        if (exists) {
            skipped++
            continue
        }
        val ekEvent = EKEvent.eventWithEventStore(store).apply {
            title = event.title
            startDate = start
            endDate = end
            notes = event.description
            location = event.location
            event.location?.takeIf { it.isNotBlank() }?.let { NSURL.URLWithString(it) }?.let { URL = it }
            calendar = defaultCalendar
            addAlarm(EKAlarm.alarmWithRelativeOffset(-15.0 * 60.0))
        }
        val failure = memScoped {
            val error = alloc<ObjCObjectVar<NSError?>>()
            val saved = store.saveEvent(ekEvent, span = EKSpanThisEvent, commit = true, error = error.ptr)
            if (saved) null else (error.value?.localizedDescription ?: "Could not save the event")
        }
        if (failure != null) return CalendarSyncResult.Failed(failure)
        added++
    }
    return CalendarSyncResult.Success(added = added, skipped = skipped)
}

/** iOS 17 replaced requestAccessToEntityType with requestFullAccessToEvents. */
@OptIn(ExperimentalForeignApi::class)
@Suppress("DEPRECATION")
private suspend fun requestCalendarAccess(store: EKEventStore): Boolean =
    suspendCancellableCoroutine { continuation ->
        val completion: (Boolean, NSError?) -> Unit = { granted, _ -> continuation.resume(granted) }
        val ios17 = NSProcessInfo.processInfo.isOperatingSystemAtLeastVersion(
            cValue<NSOperatingSystemVersion> {
                majorVersion = 17
                minorVersion = 0
                patchVersion = 0
            },
        )
        if (ios17) {
            store.requestFullAccessToEventsWithCompletion(completion)
        } else {
            store.requestAccessToEntityType(EKEntityTypeEvent, completion)
        }
    }
/** Preview a file by opening its URL in the platform default handler. */
actual fun previewFile(url: String, mimeType: String) {
    openUrl(url)
}
