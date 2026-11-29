package com.hussein.jana.feature.auth.forgotpassword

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
class ForgotPasswordViewModelTest {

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
    fun `SendCodeClicked with empty contact sets error`() = runTest(testDispatcher) {
        val vm = ForgotPasswordViewModel()
        vm.onIntent(ForgotPasswordIntent.SendCodeClicked)

        assertNotNull(vm.state.value.error)
    }

    @Test
    fun `SendCodeClicked with valid contact emits NavigateToOtp`() = runTest(testDispatcher) {
        val vm = ForgotPasswordViewModel()
        vm.onIntent(ForgotPasswordIntent.ContactChanged("student@example.com"))
        vm.onIntent(ForgotPasswordIntent.SendCodeClicked)

        advanceUntilIdle()

        assertFalse(vm.state.value.isLoading)
        val effect = vm.effect.first()
        assertTrue(effect is ForgotPasswordEffect.NavigateToOtp)
        assertEquals("student@example.com", effect.contact)
    }
}
