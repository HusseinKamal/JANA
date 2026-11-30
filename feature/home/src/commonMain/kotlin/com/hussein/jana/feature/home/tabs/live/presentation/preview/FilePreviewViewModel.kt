package com.hussein.jana.feature.home.tabs.live.presentation.preview

import androidx.lifecycle.viewModelScope
import com.hussein.jana.core.common.mvi.BaseMviViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class FilePreviewViewModel(
    private val initialTitle: String,
    private val initialUrl: String,
    private val initialFileType: String,
) : BaseMviViewModel<FilePreviewUiState, FilePreviewIntent, FilePreviewEffect>(
    FilePreviewUiState(
        title = initialTitle,
        url = initialUrl,
        fileType = initialFileType,
    )
) {

    init {
        loadDocument()
    }

    override fun onIntent(intent: FilePreviewIntent) = when (intent) {
        is FilePreviewIntent.LoadDocument -> loadDocument()
        FilePreviewIntent.NextPageClicked -> handleNextPage()
        FilePreviewIntent.PreviousPageClicked -> handlePreviousPage()
        FilePreviewIntent.ZoomInClicked -> setState { copy(zoomLevel = (zoomLevel + 0.25f).coerceAtMost(2.5f)) }
        FilePreviewIntent.ZoomOutClicked -> setState { copy(zoomLevel = (zoomLevel - 0.25f).coerceAtLeast(0.5f)) }
        FilePreviewIntent.DownloadClicked -> sendEffect(FilePreviewEffect.DownloadFile(currentState().url))
        FilePreviewIntent.ShareClicked -> sendEffect(FilePreviewEffect.ShareFile(currentState().url))
        FilePreviewIntent.BackClicked -> sendEffect(FilePreviewEffect.NavigateBack)
    }

    private fun loadDocument() {
        setState { copy(isLoading = true, error = null) }
        viewModelScope.launch {
            delay(600)
            val pages = when (currentState().fileType.uppercase()) {
                "PPTX", "PPT" -> 8
                "DOCX", "DOC" -> 5
                else -> 12
            }
            setState {
                copy(
                    isLoading = false,
                    totalPages = pages,
                    currentPage = 1,
                )
            }
        }
    }

    private fun handleNextPage() {
        val current = currentState().currentPage
        val max = currentState().totalPages
        if (current < max) {
            setState { copy(currentPage = current + 1) }
        }
    }

    private fun handlePreviousPage() {
        val current = currentState().currentPage
        if (current > 1) {
            setState { copy(currentPage = current - 1) }
        }
    }
}
