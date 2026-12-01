package com.hussein.jana.feature.home.tabs.profile

import com.hussein.jana.feature.home.tabs.profile.presentation.notifications.NotificationsIntent
import com.hussein.jana.feature.home.tabs.profile.presentation.notifications.NotificationsViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class NotificationsViewModelTest {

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
    fun `MarkAllReadClicked marks all items as read`() = runTest(testDispatcher) {
        val vm = NotificationsViewModel()
        vm.onIntent(NotificationsIntent.MarkAllReadClicked)

        assertTrue(vm.state.value.notifications.all { it.isRead })
    }
}
