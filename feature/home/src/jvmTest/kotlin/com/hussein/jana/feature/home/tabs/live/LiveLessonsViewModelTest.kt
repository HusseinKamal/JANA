package com.hussein.jana.feature.home.tabs.live

import androidx.paging.PagingData
import com.hussein.jana.feature.home.tabs.live.domain.model.CalendarSyncOutcome
import com.hussein.jana.feature.home.tabs.live.domain.model.LessonExam
import com.hussein.jana.feature.home.tabs.live.domain.model.LessonFile
import com.hussein.jana.feature.home.tabs.live.domain.model.LessonStatus
import com.hussein.jana.feature.home.tabs.live.domain.model.LiveError
import com.hussein.jana.feature.home.tabs.live.domain.model.LiveLesson
import com.hussein.jana.feature.home.tabs.live.domain.model.ZoomJoinInfo
import com.hussein.jana.feature.home.tabs.live.domain.repository.LiveLessonRepository
import com.hussein.jana.feature.home.tabs.live.domain.usecase.CancelBookingUseCase
import com.hussein.jana.feature.home.tabs.live.domain.usecase.GetLessonDetailsUseCase
import com.hussein.jana.feature.home.tabs.live.domain.usecase.GetPreviousLiveLessonsUseCase
import com.hussein.jana.feature.home.tabs.live.domain.usecase.GetUpcomingLiveLessonsUseCase
import com.hussein.jana.feature.home.tabs.live.domain.usecase.GetZoomJoinInfoUseCase
import com.hussein.jana.feature.home.tabs.live.domain.usecase.SyncCalendarUseCase
import com.hussein.jana.feature.home.tabs.live.presentation.list.LiveLessonsEffect
import com.hussein.jana.feature.home.tabs.live.presentation.list.LiveLessonsIntent
import com.hussein.jana.feature.home.tabs.live.presentation.list.LiveLessonsViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class LiveLessonsViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    private val fakeLesson = LiveLesson(
        id = "l1",
        subject = "Math",
        title = "Calculus",
        teacherName = "Dr. Ahmed",
        status = LessonStatus.UPCOMING,
        startEpochMs = 1_700_000_000_000L,
    )

    private var zoomResult: Result<ZoomJoinInfo> = Result.success(
        ZoomJoinInfo(
            meetingId = "m1",
            meetingNumber = 123L,
            joinUrl = "https://zoom.us/test",
            sdkSignature = "sig",
            sdkKey = "key",
        ),
    )

    // The paged lists are exercised by the paging source / UI; the ViewModel only caches them.
    private val fakeRepo = object : LiveLessonRepository {
        override fun upcomingLessons(): Flow<PagingData<LiveLesson>> = emptyFlow()
        override fun previousLessons(): Flow<PagingData<LiveLesson>> = emptyFlow()
        override suspend fun getUpcomingLessonsSnapshot() = Result.success(listOf(fakeLesson))
        override suspend fun getPreviousLessonsSnapshot() = Result.success(emptyList<LiveLesson>())
        override suspend fun getLessonDetails(lessonId: String): Result<LiveLesson> =
            Result.success(fakeLesson)
        override suspend fun getZoomJoinInfo(lessonId: String): Result<ZoomJoinInfo> = zoomResult
        override suspend fun getLessonFiles(lessonId: String): Result<List<LessonFile>> =
            Result.success(emptyList())
        override suspend fun getLessonExams(lessonId: String): Result<List<LessonExam>> =
            Result.success(emptyList())
        override suspend fun cancelBooking(bookingId: String): Result<Unit> = Result.success(Unit)

        override suspend fun syncCalendar(lessons: List<LiveLesson>): Result<CalendarSyncOutcome> =
            Result.success(CalendarSyncOutcome.Synced(added = 1, skipped = 0))
    }

    @BeforeTest
    fun setup() {
        Dispatchers.setMain(testDispatcher)
    }

    @AfterTest
    fun teardown() {
        Dispatchers.resetMain()
    }

    private fun buildViewModel() = LiveLessonsViewModel(
        getUpcomingLiveLessons = GetUpcomingLiveLessonsUseCase(fakeRepo),
        getPreviousLiveLessons = GetPreviousLiveLessonsUseCase(fakeRepo),
        getZoomJoinInfo = GetZoomJoinInfoUseCase(fakeRepo),
        syncCalendar = SyncCalendarUseCase(fakeRepo),
        getLessonDetails = GetLessonDetailsUseCase(fakeRepo),
        cancelBooking = CancelBookingUseCase(fakeRepo),
    )

    @Test
    fun `JoinZoom success opens the join url from the backend`() = runTest(testDispatcher) {
        val vm = buildViewModel()
        vm.onIntent(LiveLessonsIntent.JoinZoom("l1"))
        advanceUntilIdle()
        val effect = vm.effect.first()
        assertTrue(effect is LiveLessonsEffect.OpenZoomMeeting)
        assertEquals(123L, effect.meetingNumber)
        assertEquals("https://zoom.us/test", effect.joinUrl)
        assertFalse(vm.state.value.isJoining)
    }

    @Test
    fun `JoinZoom failure emits ShowZoomError with the typed error`() = runTest(testDispatcher) {
        zoomResult = Result.failure(LiveError.Forbidden)
        val vm = buildViewModel()
        vm.onIntent(LiveLessonsIntent.JoinZoom("l1"))
        advanceUntilIdle()
        val effect = vm.effect.first()
        assertTrue(effect is LiveLessonsEffect.ShowZoomError)
        assertEquals(LiveError.Forbidden, effect.error)
    }

    @Test
    fun `OpenLessonDetail intent emits NavigateToDetail effect`() = runTest(testDispatcher) {
        val vm = buildViewModel()
        vm.onIntent(LiveLessonsIntent.OpenLessonDetail("l1"))
        val effect = vm.effect.first()
        assertTrue(effect is LiveLessonsEffect.NavigateToDetail)
        assertEquals("l1", effect.lessonId)
    }

    @Test
    fun `SyncCalendarClicked syncs the loaded lessons and updates state`() = runTest(testDispatcher) {
        val vm = buildViewModel()
        vm.onIntent(LiveLessonsIntent.CalendarLessonsLoaded(listOf(fakeLesson)))
        vm.onIntent(LiveLessonsIntent.SyncCalendarClicked)
        advanceUntilIdle()
        assertTrue(vm.state.value.isCalendarSynced)
    }
}
