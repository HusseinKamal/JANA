package com.hussein.jana.feature.home.tabs.courses

import com.hussein.jana.feature.home.tabs.courses.presentation.exams.ExamIntent
import com.hussein.jana.feature.home.tabs.courses.presentation.exams.ExamStep
import com.hussein.jana.feature.home.tabs.courses.presentation.exams.ExamViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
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
class ExamViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @BeforeTest
    fun setup() {
        Dispatchers.setMain(testDispatcher)
    }

    @AfterTest
    fun teardown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `loadExam initializes instructions step and questions`() = runTest(testDispatcher) {
        val vm = ExamViewModel("exam_1")
        advanceUntilIdle()

        assertFalse(vm.state.value.isLoading)
        assertEquals(ExamStep.INSTRUCTIONS, vm.state.value.step)
        assertNotNull(vm.state.value.examDetail)
        assertEquals(5, vm.state.value.examDetail?.questions?.size)
    }

    @Test
    fun `StartExamClicked moves step to QUESTIONS`() = runTest(testDispatcher) {
        val vm = ExamViewModel("exam_1")
        advanceUntilIdle()

        vm.onIntent(ExamIntent.StartExamClicked)

        assertEquals(ExamStep.QUESTIONS, vm.state.value.step)
        assertEquals(0, vm.state.value.currentQuestionIndex)
    }

    @Test
    fun `ConfirmSubmitClicked submits answers and calculates results`() = runTest(testDispatcher) {
        val vm = ExamViewModel("exam_1")
        advanceUntilIdle()

        vm.onIntent(ExamIntent.StartExamClicked)
        val q1 = vm.state.value.examDetail?.questions?.first()
        if (q1 != null) {
            vm.onIntent(ExamIntent.SelectOption(q1.id, q1.correctAnswerId))
        }

        vm.onIntent(ExamIntent.ConfirmSubmitClicked)
        advanceUntilIdle()

        assertEquals(ExamStep.RESULTS, vm.state.value.step)
        assertNotNull(vm.state.value.latestAttempt)
        assertTrue((vm.state.value.latestAttempt?.scorePercentage ?: 0) > 0)
    }
}
