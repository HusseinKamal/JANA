package com.hussein.jana.feature.home.tabs.live

import com.hussein.jana.feature.home.tabs.live.presentation.preview.FilePreviewEffect
import com.hussein.jana.feature.home.tabs.live.presentation.preview.FilePreviewIntent
import com.hussein.jana.feature.home.tabs.live.presentation.preview.FilePreviewViewModel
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
class FilePreviewViewModelTest {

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
    fun `loadDocument initializes pages for PDF`() = runTest(testDispatcher) {
        val vm = FilePreviewViewModel("Notes.pdf", "https://example.com/notes.pdf", "PDF")
        advanceUntilIdle()

        assertFalse(vm.state.value.isLoading)
        assertEquals(1, vm.state.value.currentPage)
        assertEquals(12, vm.state.value.totalPages)
    }

    @Test
    fun `NextPageClicked increments page number`() = runTest(testDispatcher) {
        val vm = FilePreviewViewModel("Notes.pdf", "https://example.com/notes.pdf", "PDF")
        advanceUntilIdle()

        vm.onIntent(FilePreviewIntent.NextPageClicked)

        assertEquals(2, vm.state.value.currentPage)
    }

    @Test
    fun `DownloadClicked emits DownloadFile effect`() = runTest(testDispatcher) {
        val vm = FilePreviewViewModel("Notes.pdf", "https://example.com/notes.pdf", "PDF")
        advanceUntilIdle()

        vm.onIntent(FilePreviewIntent.DownloadClicked)

        val effect = vm.effect.first()
        assertTrue(effect is FilePreviewEffect.DownloadFile)
        assertEquals("https://example.com/notes.pdf", (effect as FilePreviewEffect.DownloadFile).url)
    }
}
