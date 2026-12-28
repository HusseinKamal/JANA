package com.hussein.jana.feature.home

import com.hussein.jana.feature.home.activeteacher.domain.model.ActiveTeacher
import com.hussein.jana.feature.home.activeteacher.domain.repository.ActiveTeacherRepository
import com.hussein.jana.feature.home.activeteacher.domain.usecase.GetActiveTeacherUseCase
import com.hussein.jana.feature.home.credits.domain.model.StudentCredits
import com.hussein.jana.feature.home.credits.domain.repository.CreditsRepository
import com.hussein.jana.feature.home.credits.domain.usecase.GetStudentCreditsUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Unit tests for [HomeViewModel] — tab selection intent handling.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @BeforeTest
    fun setup() {
        Dispatchers.setMain(testDispatcher)
    }

    @AfterTest
    fun teardown() {
        Dispatchers.resetMain()
    }

    private val fakeTeacherRepo = object : ActiveTeacherRepository {
        override suspend fun getActiveTeacherProfileId() = Result.success("p1")
        override suspend fun getActiveTeacher() =
            Result.success(ActiveTeacher(profileId = "p1", code = "QSBT", displayName = "Sarah", subject = "Math"))
    }

    private val fakeCreditsRepo = object : CreditsRepository {
        override suspend fun getCredits() = Result.success<StudentCredits?>(
            StudentCredits(remaining = 7, total = 10, daysRemaining = 20, planName = "Monthly", isActive = true),
        )
    }

    private fun buildViewModel() = HomeViewModel(
        GetActiveTeacherUseCase(fakeTeacherRepo),
        GetStudentCreditsUseCase(fakeCreditsRepo),
    )

    // ── Initial state ──────────────────────────────────────────────────────────

    @Test
    fun `initial state has LIVE_LESSONS tab selected`() = runTest(testDispatcher) {
        val vm = buildViewModel()
        assertEquals(HomeTab.LIVE_LESSONS, vm.state.value.selectedTab)
    }

    @Test
    fun `initial state has correct userName`() = runTest(testDispatcher) {
        val vm = buildViewModel()
        assertEquals("Hussein", vm.state.value.userName)
    }

    @Test
    fun `credits are hidden until loaded, then show the remaining credits`() = runTest(testDispatcher) {
        val vm = buildViewModel()
        assertEquals(null, vm.state.value.credits)
        advanceUntilIdle()
        assertEquals(7, vm.state.value.credits)
    }

    @Test
    fun `initial state is neutral and active teacher fills the top bar`() = runTest(testDispatcher) {
        val vm = buildViewModel()
        assertEquals("", vm.state.value.teacherName)
        assertEquals(TeacherGender.UNKNOWN, vm.state.value.teacherGender)
        advanceUntilIdle()
        assertEquals("Sarah", vm.state.value.teacherName)
        assertEquals("Math", vm.state.value.teacherSubject)
    }

    // ── Tab selection ──────────────────────────────────────────────────────────

    @Test
    fun `TabSelected MY_TEACHER_CHAT updates selectedTab`() = runTest(testDispatcher) {
        val vm = buildViewModel()
        vm.onIntent(HomeIntent.TabSelected(HomeTab.MY_TEACHER_CHAT))
        assertEquals(HomeTab.MY_TEACHER_CHAT, vm.state.value.selectedTab)
    }

    @Test
    fun `TabSelected JANA_AI updates selectedTab`() = runTest(testDispatcher) {
        val vm = buildViewModel()
        vm.onIntent(HomeIntent.TabSelected(HomeTab.JANA_AI))
        assertEquals(HomeTab.JANA_AI, vm.state.value.selectedTab)
    }

    @Test
    fun `TabSelected COURSES updates selectedTab`() = runTest(testDispatcher) {
        val vm = buildViewModel()
        vm.onIntent(HomeIntent.TabSelected(HomeTab.COURSES))
        assertEquals(HomeTab.COURSES, vm.state.value.selectedTab)
    }

    @Test
    fun `TabSelected PROFILE updates selectedTab`() = runTest(testDispatcher) {
        val vm = buildViewModel()
        vm.onIntent(HomeIntent.TabSelected(HomeTab.PROFILE))
        assertEquals(HomeTab.PROFILE, vm.state.value.selectedTab)
    }

    @Test
    fun `TabSelected LIVE_LESSONS returns to LIVE_LESSONS tab`() = runTest(testDispatcher) {
        val vm = buildViewModel()
        vm.onIntent(HomeIntent.TabSelected(HomeTab.MY_TEACHER_CHAT))
        vm.onIntent(HomeIntent.TabSelected(HomeTab.LIVE_LESSONS))
        assertEquals(HomeTab.LIVE_LESSONS, vm.state.value.selectedTab)
    }
}
