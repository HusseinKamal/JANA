package com.hussein.jana.feature.home.tabs.profile

import com.hussein.jana.feature.home.tabs.profile.presentation.subscriptions.SubscriptionsIntent
import com.hussein.jana.feature.home.tabs.profile.presentation.subscriptions.SubscriptionsViewModel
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
class SubscriptionsViewModelTest {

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
    fun `initial state has 2 active subscriptions`() = runTest(testDispatcher) {
        val vm = SubscriptionsViewModel()
        assertEquals(2, vm.state.value.activeSubscriptions.size)
    }

    @Test
    fun `ViewPaymentHistoryClicked toggles history mode`() = runTest(testDispatcher) {
        val vm = SubscriptionsViewModel()
        vm.onIntent(SubscriptionsIntent.ViewPaymentHistoryClicked)

        assertTrue(vm.state.value.isPaymentHistoryMode)
        assertEquals(2, vm.state.value.paymentHistory.size)
    }
}
