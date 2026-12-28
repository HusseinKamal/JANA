package com.hussein.jana.feature.home.tabs.teacher.presentation.common

import com.hussein.jana.feature.home.tabs.live.presentation.wallClock

// Uses the shared, crash-safe wall clock from the Live feature. The desktop JVM runtime resolves
// a newer kotlinx-datetime than this module compiles against, where kotlinx.datetime.Instant is
// gone; `wallClock` falls back to UTC instead of throwing NoClassDefFoundError.

/** "dd/MM/yyyy" in the device time zone. */
internal fun formatShortDate(epochMs: Long): String {
    val dt = wallClock(epochMs)
    return "${dt.day.pad()}/${dt.month.pad()}/${dt.year}"
}

/** "HH:mm" in the device time zone. */
internal fun formatTimeOfDay(epochMs: Long): String {
    val dt = wallClock(epochMs)
    return "${dt.hour.pad()}:${dt.minute.pad()}"
}

private fun Int.pad(): String = toString().padStart(2, '0')