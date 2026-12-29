package com.hussein.jana.feature.home.tabs.live.domain.repository

import androidx.paging.PagingData
import com.hussein.jana.feature.home.tabs.live.domain.model.CalendarSyncOutcome
import com.hussein.jana.feature.home.tabs.live.domain.model.LessonExam
import com.hussein.jana.feature.home.tabs.live.domain.model.LessonFile
import com.hussein.jana.feature.home.tabs.live.domain.model.LiveLesson
import com.hussein.jana.feature.home.tabs.live.domain.model.ZoomJoinInfo
import kotlinx.coroutines.flow.Flow

interface LiveLessonRepository {
    /** Booked lessons that have not ended, soonest first. Failures arrive as [com.hussein.jana.feature.home.tabs.live.domain.model.LiveError] load errors. */
    fun upcomingLessons(): Flow<PagingData<LiveLesson>>

    /** Lessons that already ended or were attended, newest first. */
    fun previousLessons(): Flow<PagingData<LiveLesson>>

    /** First page only (up to 20), for summaries outside the paged Live tab (Teacher, Profile). */
    suspend fun getUpcomingLessonsSnapshot(): Result<List<LiveLesson>>

    /** First page only (up to 20) of previous lessons. */
    suspend fun getPreviousLessonsSnapshot(): Result<List<LiveLesson>>

    suspend fun getLessonDetails(lessonId: String): Result<LiveLesson>
    suspend fun getZoomJoinInfo(lessonId: String): Result<ZoomJoinInfo>
    suspend fun getLessonFiles(lessonId: String): Result<List<LessonFile>>
    suspend fun getLessonExams(lessonId: String): Result<List<LessonExam>>
    suspend fun syncCalendar(lessons: List<LiveLesson>): Result<CalendarSyncOutcome>

    /** Cancels the student's own booking (`POST /bookings/{id}/cancel`). */
    suspend fun cancelBooking(bookingId: String): Result<Unit>
}
