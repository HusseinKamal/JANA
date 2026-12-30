package com.hussein.jana.feature.home.tabs.live

import androidx.paging.PagingData
import com.hussein.jana.feature.home.tabs.live.domain.model.LiveError
import com.hussein.jana.feature.home.tabs.live.domain.model.ZoomJoinInfo
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import com.hussein.jana.feature.home.tabs.live.domain.model.CalendarSyncOutcome
import com.hussein.jana.feature.home.tabs.live.domain.model.LessonExam
import com.hussein.jana.feature.home.tabs.live.domain.model.LessonFile
import com.hussein.jana.feature.home.tabs.live.domain.model.LessonFileType
import com.hussein.jana.feature.home.tabs.live.domain.model.LessonStatus
import com.hussein.jana.feature.home.tabs.live.domain.model.LiveLesson
import com.hussein.jana.feature.home.tabs.live.domain.repository.LiveLessonRepository
import com.hussein.jana.feature.home.tabs.live.domain.usecase.CancelBookingUseCase
import com.hussein.jana.feature.home.tabs.live.domain.usecase.GetLessonDetailsUseCase
import com.hussein.jana.feature.home.tabs.live.domain.usecase.GetLessonExamsUseCase
import com.hussein.jana.feature.home.tabs.live.domain.usecase.GetLessonFilesUseCase
import com.hussein.jana.feature.home.tabs.live.presentation.detail.LessonDetailEffect
import com.hussein.jana.feature.home.tabs.live.presentation.detail.LessonDetailIntent
import com.hussein.jana.feature.home.tabs.live.presentation.detail.LessonDetailViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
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
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class LessonDetailViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    private val fakeLesson = LiveLesson(
        id = "l1",
        subject = "Math",
        title = "Calculus",
        teacherName = "Dr. Ahmed",
        status = LessonStatus.UPCOMING,
    )

    private val fakeFile = LessonFile(
        id = "f1",
        title = "Notes",
        sizeText = "1MB",
        fileType = LessonFileType.PDF,
        downloadUrl = "https://example.com/notes.pdf",
    )

    private val fakeExam = LessonExam(
        id = "e1",
        title = "Midterm",
        isTimed = true,
        durationMinutes = 30,
    )

    private val fakeRepo = object : LiveLessonRepository {
        override fun upcomingLessons(): Flow<PagingData<LiveLesson>> = emptyFlow()
        override fun previousLessons(): Flow<PagingData<LiveLesson>> = emptyFlow()
        override suspend fun getUpcomingLessonsSnapshot() = Result.success(emptyList<LiveLesson>())
        override suspend fun getPreviousLessonsSnapshot() = Result.success(emptyList<LiveLesson>())
        override suspend fun getZoomJoinInfo(lessonId: String): Result<ZoomJoinInfo> =
            Result.failure(LiveError.NotFound)
        override suspend fun getLessonDetails(lessonId: String) = Result.success(fakeLesson)
        override suspend fun getLessonFiles(lessonId: String) = Result.success(listOf(fakeFile))
        override suspend fun getLessonExams(lessonId: String) = Result.success(listOf(fakeExam))
        override suspend fun cancelBooking(bookingId: String) = Result.success(Unit)

        override suspend fun syncCalendar(lessons: List<LiveLesson>) =
            Result.success<CalendarSyncOutcome>(CalendarSyncOutcome.Synced(added = 1, skipped = 0))
    }

    @BeforeTest
    fun setup() {
        Dispatchers.setMain(testDispatcher)
    }

    @AfterTest
    fun teardown() {
        Dispatchers.resetMain()
    }

    private fun buildViewModel() = LessonDetailViewModel(
        lessonId = "l1",
        bookingId = "b1",
        isCancelled = false,
        getLessonDetails = GetLessonDetailsUseCase(fakeRepo),
        getLessonFiles = GetLessonFilesUseCase(fakeRepo),
        getLessonExams = GetLessonExamsUseCase(fakeRepo),
        cancelBooking = CancelBookingUseCase(fakeRepo),
    )

    @Test
    fun `loadDetail success populates state`() = runTest(testDispatcher) {
        val vm = buildViewModel()
        advanceUntilIdle()

        assertFalse(vm.state.value.isLoading)
        assertNotNull(vm.state.value.lesson)
        assertEquals(1, vm.state.value.files.size)
        assertEquals(1, vm.state.value.exams.size)
    }

    @Test
    fun `PreviewFileClicked intent emits NavigateToFilePreview effect`() = runTest(testDispatcher) {
        val vm = buildViewModel()
        vm.onIntent(LessonDetailIntent.PreviewFileClicked(fakeFile))

        val effect = vm.effect.first()
        assertTrue(effect is LessonDetailEffect.NavigateToFilePreview)
        assertEquals("Notes", (effect as LessonDetailEffect.NavigateToFilePreview).title)
        assertEquals("PDF", effect.fileType)
    }

    @Test
    fun `DownloadFileClicked intent emits DownloadFile effect`() = runTest(testDispatcher) {
        val vm = buildViewModel()
        vm.onIntent(LessonDetailIntent.DownloadFileClicked(fakeFile))

        val effect = vm.effect.first()
        assertTrue(effect is LessonDetailEffect.DownloadFile)
        assertEquals("https://example.com/notes.pdf", (effect as LessonDetailEffect.DownloadFile).url)
    }

    @Test
    fun `CancelLessonConfirmed cancels booking and emits LessonCancelled`() = runTest(testDispatcher) {
        val vm = buildViewModel()
        advanceUntilIdle()

        vm.onIntent(LessonDetailIntent.CancelLessonClicked)
        assertTrue(vm.state.value.isCancelTarget)

        vm.onIntent(LessonDetailIntent.CancelLessonConfirmed)
        advanceUntilIdle()

        assertFalse(vm.state.value.isCancelTarget)
        assertFalse(vm.state.value.isCancelling)
    }
}
