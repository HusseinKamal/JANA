package com.hussein.jana.feature.home.tabs.profile

import com.hussein.jana.feature.home.tabs.profile.presentation.platforms.SavedPlatformsEffect
import com.hussein.jana.feature.home.tabs.profile.presentation.platforms.SavedPlatformsIntent
import com.hussein.jana.feature.home.tabs.profile.presentation.platforms.SavedPlatformsViewModel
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
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class SavedPlatformsViewModelTest {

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
    fun `initial state has 3 mock platforms`() = runTest(testDispatcher) {
        val vm = SavedPlatformsViewModel()
        assertEquals(3, vm.state.value.platforms.size)
        assertTrue(vm.state.value.platforms.first().isActive)
    }

    @Test
    fun `SwitchPlatformClicked updates active platform`() = runTest(testDispatcher) {
        val vm = SavedPlatformsViewModel()
        vm.onIntent(SavedPlatformsIntent.SwitchPlatformClicked("PHYS202"))

        val active = vm.state.value.platforms.first { it.isActive }
        assertEquals("PHYS202", active.code)
    }

    @Test
    fun `SubmitNewPlatformClicked adds new platform`() = runTest(testDispatcher) {
        val vm = SavedPlatformsViewModel()
        vm.onIntent(SavedPlatformsIntent.ShowAddDialogClicked)
        vm.onIntent(SavedPlatformsIntent.NewCodeChanged("BIO404"))
        vm.onIntent(SavedPlatformsIntent.SubmitNewPlatformClicked)

        advanceUntilIdle()

        assertFalse(vm.state.value.isLoading)
        assertEquals(4, vm.state.value.platforms.size)
        assertTrue(vm.state.value.platforms.any { it.code == "BIO404" })
    }
}
