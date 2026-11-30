package com.hussein.jana.feature.home.tabs.live.presentation.preview

import com.hussein.jana.core.common.mvi.MviEffect
import com.hussein.jana.core.common.mvi.MviIntent
import com.hussein.jana.core.common.mvi.MviState

data class FilePreviewUiState(
    val title: String = "",
    val url: String = "",
    val fileType: String = "PDF",
    val currentPage: Int = 1,
    val totalPages: Int = 12,
    val zoomLevel: Float = 1.0f,
    val isLoading: Boolean = true,
    val error: String? = null,
) : MviState

sealed interface FilePreviewIntent : MviIntent {
    data class LoadDocument(val title: String, val url: String, val fileType: String) : FilePreviewIntent
    data object NextPageClicked : FilePreviewIntent
    data object PreviousPageClicked : FilePreviewIntent
    data object ZoomInClicked : FilePreviewIntent
    data object ZoomOutClicked : FilePreviewIntent
    data object DownloadClicked : FilePreviewIntent
    data object ShareClicked : FilePreviewIntent
    data object BackClicked : FilePreviewIntent
}

sealed interface FilePreviewEffect : MviEffect {
    data class DownloadFile(val url: String) : FilePreviewEffect
    data class ShareFile(val url: String) : FilePreviewEffect
    data object NavigateBack : FilePreviewEffect
    data class ShowSnackbar(val message: String) : FilePreviewEffect
}
