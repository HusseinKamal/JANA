package com.hussein.jana.feature.home.tabs.live.presentation

import androidx.compose.runtime.Composable
import com.hussein.jana.core.designsystem.Res
import com.hussein.jana.core.designsystem.home_day_tomorrow
import com.hussein.jana.core.designsystem.home_today
import com.hussein.jana.feature.home.tabs.live.data.mapper.nowEpochMs
import com.hussein.jana.feature.home.tabs.live.domain.model.LiveLesson
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.stringResource
import kotlin.time.ExperimentalTime

/**
 * "Today • 16:00 - 17:30", "Tomorrow • ..." or "28.12.2026 • ..." in the device time zone.
 * The backend sends instants only, so the text is built here where it can be localized and
 * where "today" is the current day. Returns an empty string for a lesson without a valid start.
 */
@OptIn(ExperimentalTime::class)
@Composable
fun lessonScheduleText(lesson: LiveLesson): String {
    if (lesson.startEpochMs <= 0L) return ""
    val zone = TimeZone.currentSystemDefault()
    val start = Instant.fromEpochMilliseconds(lesson.startEpochMs).toLocalDateTime(zone)
    val today = Instant.fromEpochMilliseconds(nowEpochMs()).toLocalDateTime(zone).date
    val day = when (start.date) {
        today -> stringResource(Res.string.home_today)
        today.plus(DatePeriod(days = 1)) -> stringResource(Res.string.home_day_tomorrow)
        else -> formatDate(start.date)
    }
    val time = if (lesson.endEpochMs > lesson.startEpochMs) {
        val end = Instant.fromEpochMilliseconds(lesson.endEpochMs).toLocalDateTime(zone)
        "${hhmm(start.hour, start.minute)} - ${hhmm(end.hour, end.minute)}"
    } else {
        hhmm(start.hour, start.minute)
    }
    return "$day • $time"
}

private fun formatDate(date: LocalDate): String =
    "${date.dayOfMonth.pad2()}.${date.monthNumber.pad2()}.${date.year}"

private fun hhmm(hour: Int, minute: Int) = "${hour.pad2()}:${minute.pad2()}"

private fun Int.pad2() = toString().padStart(2, '0')
