package com.hussein.jana.feature.home.tabs.live.presentation.detail

import androidx.lifecycle.viewModelScope
import com.hussein.jana.core.common.mvi.BaseMviViewModel
import com.hussein.jana.feature.home.tabs.live.domain.model.LessonFile
import com.hussein.jana.feature.home.tabs.live.domain.model.LessonFileType
import com.hussein.jana.feature.home.tabs.live.domain.model.LiveError
import com.hussein.jana.feature.home.tabs.live.domain.usecase.GetLessonDetailsUseCase
import com.hussein.jana.feature.home.tabs.live.domain.usecase.GetLessonExamsUseCase
import com.hussein.jana.feature.home.tabs.live.domain.usecase.GetLessonFilesUseCase
import kotlinx.coroutines.async
import kotlinx.coroutines.launch

class LessonDetailViewModel(
    private val lessonId: String,
    private val getLessonDetails: GetLessonDetailsUseCase,
    private val getLessonFiles: GetLessonFilesUseCase,
    private val getLessonExams: GetLessonExamsUseCase,
) : BaseMviViewModel<LessonDetailUiState, LessonDetailIntent, LessonDetailEffect>(
    LessonDetailUiState()
) {

    init {
        loadDetail()
    }

    override fun onIntent(intent: LessonDetailIntent) = when (intent) {
        is LessonDetailIntent.LoadDetail -> loadDetail()
        is LessonDetailIntent.PreviewFileClicked -> handlePreviewFile(intent.file)
        is LessonDetailIntent.DownloadFileClicked -> sendEffect(LessonDetailEffect.DownloadFile(intent.file.downloadUrl))
        is LessonDetailIntent.StartExamClicked -> sendEffect(
            LessonDetailEffect.NavigateToExam(intent.exam.id)
        )
    }

    fun loadDetail() {
        setState { copy(isLoading = true, error = null, filesFailed = false, examsFailed = false) }
        viewModelScope.launch {
            val detailsDeferred = async { getLessonDetails(lessonId) }
            val filesDeferred = async { getLessonFiles(lessonId) }
            val examsDeferred = async { getLessonExams(lessonId) }

            val detailsResult = detailsDeferred.await()
            val filesResult = filesDeferred.await()
            val examsResult = examsDeferred.await()

            if (detailsResult.isSuccess) {
                setState {
                    copy(
                        isLoading = false,
                        lesson = detailsResult.getOrNull(),
                        files = filesResult.getOrDefault(emptyList()),
                        exams = examsResult.getOrDefault(emptyList()),
                        filesFailed = filesResult.isFailure,
                        examsFailed = examsResult.isFailure,
                        error = null,
                    )
                }
            } else {
                val error = detailsResult.exceptionOrNull() as? LiveError ?: LiveError.Unknown
                setState { copy(isLoading = false, error = error) }
            }
        }
    }

    private fun handlePreviewFile(file: LessonFile) {
        sendEffect(LessonDetailEffect.NavigateToFilePreview(file.title, file.downloadUrl, file.fileType.name))
    }
}
