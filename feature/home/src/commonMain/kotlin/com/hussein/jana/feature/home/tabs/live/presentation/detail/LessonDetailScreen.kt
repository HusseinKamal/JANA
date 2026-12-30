package com.hussein.jana.feature.home.tabs.live.presentation.detail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.hussein.jana.core.designsystem.JanaConfirmDialog
import com.hussein.jana.core.designsystem.JanaErrorState
import com.hussein.jana.core.designsystem.JanaSectionHeader
import com.hussein.jana.core.designsystem.btn_retry
import com.hussein.jana.core.designsystem.Res
import com.hussein.jana.core.designsystem.ScholarlyTeal
import com.hussein.jana.core.designsystem.lesson_detail_title
import com.hussein.jana.core.designsystem.lesson_exams_load_failed
import com.hussein.jana.core.designsystem.lesson_files_load_failed
import com.hussein.jana.core.designsystem.lesson_exams_title
import com.hussein.jana.core.designsystem.lesson_files_title
import com.hussein.jana.core.designsystem.lesson_no_exams
import com.hussein.jana.core.designsystem.lesson_no_files
import com.hussein.jana.core.designsystem.live_cancel_confirm_message
import com.hussein.jana.core.designsystem.live_cancel_confirm_no
import com.hussein.jana.core.designsystem.live_cancel_confirm_title
import com.hussein.jana.core.designsystem.live_cancel_confirm_yes
import com.hussein.jana.core.designsystem.live_cancel_success
import com.hussein.jana.core.designsystem.openUrl
import com.hussein.jana.core.navigation.AppNavigator
import com.hussein.jana.core.navigation.HomeRoute
import com.hussein.jana.feature.home.tabs.live.domain.model.LessonStatus
import com.hussein.jana.feature.home.tabs.live.presentation.detail.components.LessonExamCard
import com.hussein.jana.feature.home.tabs.live.presentation.detail.components.LessonFileItem
import com.hussein.jana.feature.home.tabs.live.presentation.detail.components.LessonInfoHeader
import com.hussein.jana.feature.home.tabs.live.presentation.liveErrorRes
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun LessonDetailScreen(
    lessonId: String,
    onBack: () -> Unit,
    bookingId: String = "",
    isCancelled: Boolean = false,
    viewModel: LessonDetailViewModel = koinViewModel { parametersOf(lessonId, bookingId, isCancelled) },
    navigator: AppNavigator = koinInject(),
) {
    val state by viewModel.state.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(viewModel.effect) {
        viewModel.effect.collect { effect ->
            when (effect) {
                is LessonDetailEffect.NavigateToFilePreview -> {
                    navigator.navigate(HomeRoute.FilePreview(effect.title, effect.url, effect.fileType))
                }
                is LessonDetailEffect.DownloadFile -> {
                    openUrl(effect.url)
                }
                is LessonDetailEffect.NavigateToExam -> {
                    navigator.navigate(HomeRoute.ExamInstructions(effect.examId))
                }
                is LessonDetailEffect.ShowError -> {
                    snackbarHostState.showSnackbar(getString(liveErrorRes(effect.error)))
                }
                LessonDetailEffect.LessonCancelled -> {
                    snackbarHostState.showSnackbar(getString(Res.string.live_cancel_success))
                }
                is LessonDetailEffect.ShowCancelError -> {
                    snackbarHostState.showSnackbar(getString(liveErrorRes(effect.error, forCancel = true)))
                }
            }
        }
    }

    LessonDetailContent(
        lessonId = lessonId,
        state = state,
        snackbarHostState = snackbarHostState,
        onBack = onBack,
        onIntent = viewModel::onIntent,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LessonDetailContent(
    lessonId: String,
    state: LessonDetailUiState,
    snackbarHostState: SnackbarHostState,
    onBack: () -> Unit,
    onIntent: (LessonDetailIntent) -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = state.lesson?.title ?: stringResource(Res.string.lesson_detail_title),
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = null,
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background,
    ) { innerPadding ->
        if (state.isCancelTarget && state.lesson != null) {
            JanaConfirmDialog(
                title = stringResource(Res.string.live_cancel_confirm_title),
                message = stringResource(Res.string.live_cancel_confirm_message, state.lesson.title),
                confirmLabel = stringResource(Res.string.live_cancel_confirm_yes),
                dismissLabel = stringResource(Res.string.live_cancel_confirm_no),
                onConfirm = { onIntent(LessonDetailIntent.CancelLessonConfirmed) },
                onDismiss = { onIntent(LessonDetailIntent.CancelLessonDismissed) },
                isConfirmLoading = state.isCancelling,
            )
        }

        if (state.isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(color = ScholarlyTeal)
            }
        } else if (state.lesson == null) {
            JanaErrorState(
                message = stringResource(liveErrorRes(state.error)),
                retryLabel = stringResource(Res.string.btn_retry),
                onRetry = { onIntent(LessonDetailIntent.LoadDetail(lessonId)) },
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            )
        } else if (state.lesson != null) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                item {
                    // Only a lesson that has not started yet (current/next), never a previous or cancelled one.
                    val canCancel = state.lesson.status == LessonStatus.UPCOMING && state.lesson.bookingId.isNotBlank()
                    LessonInfoHeader(
                        lesson = state.lesson,
                        onCancelClick = if (canCancel) {
                            { onIntent(LessonDetailIntent.CancelLessonClicked) }
                        } else null,
                    )
                }

                item {
                    JanaSectionHeader(title = stringResource(Res.string.lesson_files_title))
                }

                if (state.filesFailed) {
                    item {
                        JanaErrorState(
                            message = stringResource(Res.string.lesson_files_load_failed),
                            retryLabel = stringResource(Res.string.btn_retry),
                            onRetry = { onIntent(LessonDetailIntent.LoadDetail(lessonId)) },
                        )
                    }
                } else if (state.files.isEmpty()) {
                    item {
                        Text(
                            text = stringResource(Res.string.lesson_no_files),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                } else {
                    items(state.files, key = { it.id }) { file ->
                        LessonFileItem(
                            file = file,
                            onPreviewClick = { onIntent(LessonDetailIntent.PreviewFileClicked(file)) },
                            onDownloadClick = { onIntent(LessonDetailIntent.DownloadFileClicked(file)) },
                        )
                    }
                }

                item {
                    JanaSectionHeader(title = stringResource(Res.string.lesson_exams_title))
                }

                if (state.examsFailed) {
                    item {
                        JanaErrorState(
                            message = stringResource(Res.string.lesson_exams_load_failed),
                            retryLabel = stringResource(Res.string.btn_retry),
                            onRetry = { onIntent(LessonDetailIntent.LoadDetail(lessonId)) },
                        )
                    }
                } else if (state.exams.isEmpty()) {
                    item {
                        Text(
                            text = stringResource(Res.string.lesson_no_exams),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                } else {
                    items(state.exams, key = { it.id }) { exam ->
                        LessonExamCard(
                            exam = exam,
                            onStartExamClick = { onIntent(LessonDetailIntent.StartExamClicked(exam)) },
                        )
                    }
                }
            }
        }
    }
}
