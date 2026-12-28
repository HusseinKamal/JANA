package com.hussein.jana.feature.home.tabs.live.presentation

import androidx.compose.runtime.Composable
import com.hussein.jana.core.designsystem.Res
import com.hussein.jana.core.designsystem.home_day_tomorrow
import com.hussein.jana.core.designsystem.home_today
import com.hussein.jana.feature.home.tabs.live.data.mapper.nowEpochMs
import com.hussein.jana.feature.home.tabs.live.domain.model.LiveLesson
import kotlinx.datetime.Instant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.stringResource
import kotlin.time.ExperimentalTime

/**
 * "Today • 16:00 - 17:30", "Tomorrow • ..." or "28.12.2026 • ..." in the device time zone.
 * The backend sends instants only, so the text is built here where it can be localized and
 * where "today" is the current day. Returns an empty string for a lesson without a valid start.
 */
@Composable
fun lessonScheduleText(lesson: LiveLesson): String {
    if (lesson.startEpochMs <= 0L) return ""
    val start = wallClock(lesson.startEpochMs)
    val today = wallClock(nowEpochMs()).epochDay
    val day = when (start.epochDay) {
        today -> stringResource(Res.string.home_today)
        today + 1 -> stringResource(Res.string.home_day_tomorrow)
        else -> "${start.day.pad2()}.${start.month.pad2()}.${start.year}"
    }
    val time = if (lesson.endEpochMs > lesson.startEpochMs) {
        val end = wallClock(lesson.endEpochMs)
        "${hhmm(start)} - ${hhmm(end)}"
    } else {
        hhmm(start)
    }
    return "$day • $time"
}

internal class WallClock(
    val epochDay: Long,
    val year: Int,
    val month: Int,
    val day: Int,
    val hour: Int,
    val minute: Int,
)

/**
 * Local date/time in the device time zone. The desktop JVM runtime resolves kotlinx-datetime
 * 0.7.1 (pulled by Compose Material3), where `kotlinx.datetime.Instant` no longer exists, while
 * this module compiles against 0.6.0. On that mismatch (NoClassDefFoundError) the time is shown in UTC instead of crashing.
 */
@OptIn(ExperimentalTime::class)
internal fun wallClock(epochMs: Long): WallClock = try {
    val local = Instant.fromEpochMilliseconds(epochMs).toLocalDateTime(TimeZone.currentSystemDefault())
    WallClock(
        epochDay = local.date.toEpochDays().toLong(),
        year = local.year,
        month = local.monthNumber,
        day = local.dayOfMonth,
        hour = local.hour,
        minute = local.minute,
    )
} catch (e: Error) {
    utcWallClock(epochMs)
}

/** Civil date from days since 1970-01-01 (Howard Hinnant's algorithm), UTC. */
private fun utcWallClock(epochMs: Long): WallClock {
    val msPerDay = 86_400_000L
    val epochDay = epochMs.floorDiv(msPerDay)
    val msOfDay = epochMs - epochDay * msPerDay
    val z = epochDay + 719_468
    val era = z.floorDiv(146_097L)
    val doe = z - era * 146_097
    val yoe = (doe - doe / 1460 + doe / 36_524 - doe / 146_096) / 365
    val doy = doe - (365 * yoe + yoe / 4 - yoe / 100)
    val mp = (5 * doy + 2) / 153
    val day = (doy - (153 * mp + 2) / 5 + 1).toInt()
    val month = (if (mp < 10) mp + 3 else mp - 9).toInt()
    val year = (yoe + era * 400 + if (month <= 2) 1 else 0).toInt()
    return WallClock(
        epochDay = epochDay,
        year = year,
        month = month,
        day = day,
        hour = (msOfDay / 3_600_000L).toInt(),
        minute = ((msOfDay / 60_000L) % 60).toInt(),
    )
}

private fun hhmm(t: WallClock) = "${t.hour.pad2()}:${t.minute.pad2()}"

private fun Int.pad2() = toString().padStart(2, '0')
