package com.hussein.jana.feature.home.tabs.live.data.repository

import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import androidx.paging.PagingSource
import com.hussein.jana.core.designsystem.syncCalendarEvents
import com.hussein.jana.feature.home.activeteacher.domain.repository.ActiveTeacherRepository
import com.hussein.jana.feature.home.tabs.live.data.mapper.BOOKING_ATTENDED
import com.hussein.jana.feature.home.tabs.live.data.mapper.BOOKING_CANCELLED
import com.hussein.jana.feature.home.tabs.live.data.mapper.liveCatching
import com.hussein.jana.feature.home.tabs.live.data.mapper.nowEpochMs
import com.hussein.jana.feature.home.tabs.live.data.mapper.toCalendarEvent
import com.hussein.jana.feature.home.tabs.live.data.mapper.toDomain
import com.hussein.jana.feature.home.tabs.live.data.mapper.toLessonExams
import com.hussein.jana.feature.home.tabs.live.data.mapper.toOutcome
import com.hussein.jana.feature.home.tabs.live.data.paging.BookingPagingSource
import com.hussein.jana.feature.home.tabs.live.data.remote.LiveLessonApi
import com.hussein.jana.feature.home.tabs.live.domain.model.CalendarSyncOutcome
import com.hussein.jana.feature.home.tabs.live.domain.model.LessonExam
import com.hussein.jana.feature.home.tabs.live.domain.model.LessonFile
import com.hussein.jana.feature.home.tabs.live.domain.model.LessonStatus
import com.hussein.jana.feature.home.tabs.live.domain.model.LiveError
import com.hussein.jana.feature.home.tabs.live.domain.model.LiveLesson
import com.hussein.jana.feature.home.tabs.live.domain.model.ZoomJoinInfo
import com.hussein.jana.feature.home.tabs.live.domain.repository.LiveLessonRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow

class LiveLessonRepositoryImpl(
    private val api: LiveLessonApi,
    private val activeTeacherRepository: ActiveTeacherRepository,
) : LiveLessonRepository {

    private val config = PagingConfig(
        pageSize = BookingPagingSource.PAGE_SIZE,
        prefetchDistance = BookingPagingSource.PREFETCH_DISTANCE,
        initialLoadSize = BookingPagingSource.PAGE_SIZE,
        enablePlaceholders = false,
    )

    /**
     * `GET /students/me/lessons`. Cancelled bookings and lessons that already ended are dropped
     * (they belong to Previous), and each page is sorted soonest first.
     */
    override fun upcomingLessons(): Flow<PagingData<LiveLesson>> =
        Pager(config) { upcomingSource() }.flow

    /**
     * `GET /students/me/bookings`. Previous = ATTENDED, or the lesson end is in the past,
     * newest first. CANCELLED bookings are excluded: the list has no "cancelled" chip.
     */
    override fun previousLessons(): Flow<PagingData<LiveLesson>> =
        Pager(config) { previousSource() }.flow

    override suspend fun getUpcomingLessonsSnapshot(): Result<List<LiveLesson>> =
        firstPage(upcomingSource())

    override suspend fun getPreviousLessonsSnapshot(): Result<List<LiveLesson>> =
        firstPage(previousSource())

    /**
     * `GET /students/me/lessons`. Cancelled bookings and lessons that already ended are dropped
     * (they belong to Previous), and each page is sorted soonest first.
     */
    private fun upcomingSource() = BookingPagingSource(
        fetch = api::getMyLessons,
        keep = { booking, now ->
            booking.status != BOOKING_CANCELLED && booking.toDomain(now).status != LessonStatus.ENDED
        },
        toLesson = { it.toDomain() },
        order = compareBy { it.startEpochMs },
        nowMs = ::nowEpochMs,
    )

    /**
     * `GET /students/me/bookings`. Previous = ATTENDED, or the lesson end is in the past,
     * newest first. CANCELLED bookings are excluded: the list has no "cancelled" chip.
     */
    private fun previousSource() = BookingPagingSource(
        fetch = api::getMyBookings,
        keep = { booking, now ->
            booking.status != BOOKING_CANCELLED && booking.toDomain(now).status == LessonStatus.ENDED
        },
        toLesson = { it.toDomain() },
        order = compareByDescending { it.startEpochMs },
        nowMs = ::nowEpochMs,
    )

    private suspend fun firstPage(source: BookingPagingSource): Result<List<LiveLesson>> =
        when (val result = source.load(
            PagingSource.LoadParams.Refresh(
                key = null,
                loadSize = BookingPagingSource.PAGE_SIZE,
                placeholdersEnabled = false,
            ),
        )) {
            is PagingSource.LoadResult.Page -> Result.success(result.data)
            is PagingSource.LoadResult.Error -> Result.failure(result.throwable)
            is PagingSource.LoadResult.Invalid -> Result.failure(LiveError.Unknown)
        }

    override suspend fun getLessonDetails(lessonId: String): Result<LiveLesson> =
        liveCatching { api.getLesson(lessonId).toDomain() }

    override suspend fun getZoomJoinInfo(lessonId: String): Result<ZoomJoinInfo> =
        liveCatching { api.getZoomJoin(lessonId).toDomain() }

    /** `/lessons/{id}/files`. `/materials` is a different (teacher uploads) resource, see notes. */
    override suspend fun cancelBooking(bookingId: String): Result<Unit> =
        liveCatching { api.cancelBooking(bookingId) }

    override suspend fun getLessonFiles(lessonId: String): Result<List<LessonFile>> =
        liveCatching { api.getLessonFiles(lessonId).map { it.toDomain() } }

    override suspend fun getLessonExams(lessonId: String): Result<List<LessonExam>> {
        val teacherId = activeTeacherRepository.getActiveTeacherProfileId()
            .getOrElse { return Result.failure(it) }
        return liveCatching { api.getTeacherExams(teacherId).toLessonExams(lessonId) }
    }

    override suspend fun syncCalendar(lessons: List<LiveLesson>): Result<CalendarSyncOutcome> =
        try {
            Result.success(syncCalendarEvents(lessons.map { it.toCalendarEvent() }).toOutcome())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }

}
