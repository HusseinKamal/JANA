package com.hussein.jana.feature.home.tabs.profile

import com.hussein.jana.core.designsystem.AppLanguage
import com.hussein.jana.feature.home.tabs.profile.presentation.settings.SettingsIntent
import com.hussein.jana.feature.home.tabs.profile.presentation.settings.SettingsViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {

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
    fun `DarkModeToggled updates state`() = runTest(testDispatcher) {
        val vm = SettingsViewModel()
        vm.onIntent(SettingsIntent.DarkModeToggled(true))

        assertTrue(vm.state.value.isDarkMode)
    }

    @Test
    fun `LanguageSelected updates selected language`() = runTest(testDispatcher) {
        val vm = SettingsViewModel()
        vm.onIntent(SettingsIntent.LanguageSelected(AppLanguage.ARABIC))

        assertEquals(AppLanguage.ARABIC, vm.state.value.language)
    }
}
