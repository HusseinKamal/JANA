package com.hussein.jana.feature.home.tabs.profile

import com.hussein.jana.feature.home.tabs.profile.presentation.feedback.FeedbackIntent
import com.hussein.jana.feature.home.tabs.profile.presentation.feedback.FeedbackViewModel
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
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class FeedbackViewModelTest {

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
    fun `SubmitClicked adds new feedback to history`() = runTest(testDispatcher) {
        val vm = FeedbackViewModel("l1", "Calculus Integration")
        vm.onIntent(FeedbackIntent.RatingChanged(5))
        vm.onIntent(FeedbackIntent.CommentChanged("Great lesson!"))
        vm.onIntent(FeedbackIntent.SubmitClicked)

        advanceUntilIdle()

        assertTrue(vm.state.value.isHistoryMode)
        assertEquals(3, vm.state.value.history.size)
    }
}
