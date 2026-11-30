package com.hussein.jana.feature.home.tabs.courses

import com.hussein.jana.feature.home.tabs.courses.presentation.player.LessonPlayerEffect
import com.hussein.jana.feature.home.tabs.courses.presentation.player.LessonPlayerIntent
import com.hussein.jana.feature.home.tabs.courses.presentation.player.LessonPlayerViewModel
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
class LessonPlayerViewModelTest {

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
    fun `loadLesson success populates lesson data`() = runTest(testDispatcher) {
        val vm = LessonPlayerViewModel("lesson_1")
        advanceUntilIdle()

        assertFalse(vm.state.value.isLoading)
        assertNotNull(vm.state.value.lesson)
        assertEquals("lesson_1", vm.state.value.lesson?.id)
    }

    @Test
    fun `JoinExternalZoomClicked emits OpenZoomUrl effect`() = runTest(testDispatcher) {
        val vm = LessonPlayerViewModel("lesson_1")
        advanceUntilIdle()

        vm.onIntent(LessonPlayerIntent.JoinExternalZoomClicked)

        val effect = vm.effect.first()
        assertTrue(effect is LessonPlayerEffect.OpenZoomUrl)
        assertTrue((effect as LessonPlayerEffect.OpenZoomUrl).url.isNotBlank())
    }

    @Test
    fun `ToggleCompletion toggles isCompleted state`() = runTest(testDispatcher) {
        val vm = LessonPlayerViewModel("lesson_1")
        advanceUntilIdle()

        val initial = vm.state.value.isCompleted
        vm.onIntent(LessonPlayerIntent.ToggleCompletion)

        assertEquals(!initial, vm.state.value.isCompleted)
    }
}
