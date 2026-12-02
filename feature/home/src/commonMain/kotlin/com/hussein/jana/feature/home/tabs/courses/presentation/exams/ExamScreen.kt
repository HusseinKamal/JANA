package com.hussein.jana.feature.home.tabs.courses.presentation.exams

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.OutlinedFlag
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.hussein.jana.core.designsystem.AmberDark
import com.hussein.jana.core.designsystem.AmberLight
import com.hussein.jana.core.designsystem.Error
import com.hussein.jana.core.designsystem.JanaStatusChip
import com.hussein.jana.core.designsystem.LiveRed
import com.hussein.jana.core.designsystem.Primary
import com.hussein.jana.core.designsystem.Res
import com.hussein.jana.core.designsystem.ScholarlyTeal
import com.hussein.jana.core.designsystem.SuccessGreen
import com.hussein.jana.core.designsystem.VellumCanvas
import com.hussein.jana.core.designsystem.btn_cancel
import com.hussein.jana.core.designsystem.exam_confirm_submit
import com.hussein.jana.core.designsystem.exam_correct_count
import com.hussein.jana.core.designsystem.exam_duration_mins
import com.hussein.jana.core.designsystem.exam_failed
import com.hussein.jana.core.designsystem.exam_flag_question
import com.hussein.jana.core.designsystem.exam_history_title
import com.hussein.jana.core.designsystem.exam_incorrect_count
import com.hussein.jana.core.designsystem.exam_instructions_title
import com.hussein.jana.core.designsystem.exam_next_question
import com.hussein.jana.core.designsystem.exam_passed
import com.hussein.jana.core.designsystem.exam_passing_score
import com.hussein.jana.core.designsystem.exam_prev_question
import com.hussein.jana.core.designsystem.exam_question_counter
import com.hussein.jana.core.designsystem.exam_retake_button
import com.hussein.jana.core.designsystem.exam_rules_header
import com.hussein.jana.core.designsystem.exam_score_label
import com.hussein.jana.core.designsystem.exam_start_button
import com.hussein.jana.core.designsystem.exam_submit_button
import com.hussein.jana.core.designsystem.exam_submit_confirm_msg
import com.hussein.jana.core.designsystem.exam_submit_confirm_title
import com.hussein.jana.core.designsystem.exam_time_remaining
import com.hussein.jana.core.designsystem.exam_total_questions
import com.hussein.jana.feature.home.tabs.courses.domain.model.ExamAttempt
import com.hussein.jana.feature.home.tabs.courses.domain.model.ExamDetail
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun ExamScreen(
    examId: String,
    onBack: () -> Unit,
    viewModel: ExamViewModel = koinViewModel { parametersOf(examId) },
) {
    val state by viewModel.state.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(viewModel.effect) {
        viewModel.effect.collect { effect ->
            when (effect) {
                ExamEffect.NavigateBack -> onBack()
                is ExamEffect.ShowSnackbar -> snackbarHostState.showSnackbar(effect.message)
            }
        }
    }

    ExamContent(
        state = state,
        snackbarHostState = snackbarHostState,
        onIntent = viewModel::onIntent,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExamContent(
    state: ExamUiState,
    snackbarHostState: SnackbarHostState,
    onIntent: (ExamIntent) -> Unit,
) {
    val exam = state.examDetail

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = exam?.title ?: stringResource(Res.string.exam_instructions_title),
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = { onIntent(ExamIntent.BackClicked) }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = null,
                        )
                    }
                },
                actions = {
                    if (state.step == ExamStep.INSTRUCTIONS || state.step == ExamStep.RESULTS) {
                        IconButton(onClick = { onIntent(ExamIntent.ViewHistoryClicked) }) {
                            Icon(imageVector = Icons.Default.History, contentDescription = null)
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background,
    ) { innerPadding ->
        if (state.isLoading || exam == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(color = ScholarlyTeal)
            }
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                when (state.step) {
                    ExamStep.INSTRUCTIONS -> ExamInstructionsView(
                        exam = exam,
                        onStartExam = { onIntent(ExamIntent.StartExamClicked) },
                    )
                    ExamStep.QUESTIONS -> ExamQuestionsView(
                        exam = exam,
                        state = state,
                        onIntent = onIntent,
                    )
                    ExamStep.RESULTS -> ExamResultsView(
                        attempt = state.latestAttempt,
                        onRetake = { onIntent(ExamIntent.RetakeExamClicked) },
                        onViewHistory = { onIntent(ExamIntent.ViewHistoryClicked) },
                    )
                    ExamStep.ATTEMPT_HISTORY -> ExamHistoryView(
                        history = state.attemptHistory,
                    )
                }
            }
        }
    }

    if (state.isSubmitConfirmVisible && exam != null) {
        val answeredCount = exam.questions.count { it.selectedAnswerId != null }
        val msgTemplate = stringResource(Res.string.exam_submit_confirm_msg)
        val msgText = msgTemplate.replace("%1\$d", answeredCount.toString()).replace("%2\$d", exam.questions.size.toString())

        AlertDialog(
            onDismissRequest = { onIntent(ExamIntent.DismissSubmitConfirmClicked) },
            title = { Text(text = stringResource(Res.string.exam_submit_confirm_title)) },
            text = { Text(text = msgText) },
            confirmButton = {
                Button(onClick = { onIntent(ExamIntent.ConfirmSubmitClicked) }) {
                    Text(text = stringResource(Res.string.exam_confirm_submit))
                }
            },
            dismissButton = {
                TextButton(onClick = { onIntent(ExamIntent.DismissSubmitConfirmClicked) }) {
                    Text(text = stringResource(Res.string.btn_cancel))
                }
            },
        )
    }
}

@Composable
private fun ExamInstructionsView(
    exam: ExamDetail,
    onStartExam: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text(
                    text = exam.title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    val durationText = stringResource(Res.string.exam_duration_mins).replace("%1\$d", exam.durationMinutes.toString())
                    JanaStatusChip(status = durationText, containerColor = AmberLight, textColor = AmberDark)

                    val questionsText = stringResource(Res.string.exam_total_questions).replace("%1\$d", exam.totalQuestions.toString())
                    JanaStatusChip(status = questionsText, containerColor = MaterialTheme.colorScheme.surfaceVariant, textColor = MaterialTheme.colorScheme.onSurfaceVariant)

                    val passingText = stringResource(Res.string.exam_passing_score).replace("%1\$d", exam.passingScorePercent.toString())
                    JanaStatusChip(status = passingText, containerColor = SuccessGreen.copy(alpha = 0.15f), textColor = SuccessGreen)
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = stringResource(Res.string.exam_rules_header),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
        )

        Spacer(modifier = Modifier.height(8.dp))

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(exam.instructions) { rule ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top,
                ) {
                    Text(text = "• ", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                    Text(text = rule, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Button(
            onClick = onStartExam,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Primary),
            shape = RoundedCornerShape(12.dp),
        ) {
            Text(
                text = stringResource(Res.string.exam_start_button),
                style = MaterialTheme.typography.titleMedium,
            )
        }
    }
}

@Composable
private fun ExamQuestionsView(
    exam: ExamDetail,
    state: ExamUiState,
    onIntent: (ExamIntent) -> Unit,
) {
    val question = exam.questions.getOrNull(state.currentQuestionIndex) ?: return
    val mins = state.remainingSeconds / 60
    val secs = state.remainingSeconds % 60

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(imageVector = Icons.Default.Timer, contentDescription = null, tint = LiveRed)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(Res.string.exam_time_remaining).replace("%1\$02d", mins.toString()).replace("%2\$02d", secs.toString()),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = LiveRed,
                    )
                }

                val counterText = stringResource(Res.string.exam_question_counter)
                    .replace("%1\$d", (state.currentQuestionIndex + 1).toString())
                    .replace("%2\$d", exam.questions.size.toString())
                Text(
                    text = counterText,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Q${state.currentQuestionIndex + 1}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = ScholarlyTeal,
                    )

                    IconButton(onClick = { onIntent(ExamIntent.ToggleFlag(question.id)) }) {
                        Icon(
                            imageVector = if (question.isFlagged) Icons.Default.Flag else Icons.Default.OutlinedFlag,
                            contentDescription = stringResource(Res.string.exam_flag_question),
                            tint = if (question.isFlagged) LiveRed else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = question.questionText,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )

                Spacer(modifier = Modifier.height(16.dp))

                question.options.forEach { option ->
                    val isSelected = question.selectedAnswerId == option.id
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onIntent(ExamIntent.SelectOption(question.id, option.id)) },
                        colors = CardDefaults.cardColors(
                            containerColor = if (isSelected) ScholarlyTeal.copy(alpha = 0.1f) else MaterialTheme.colorScheme.surfaceContainerLow,
                        ),
                        shape = RoundedCornerShape(10.dp),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(
                                selected = isSelected,
                                onClick = { onIntent(ExamIntent.SelectOption(question.id, option.id)) },
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = option.text,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            OutlinedButton(
                onClick = { onIntent(ExamIntent.PreviousQuestionClicked) },
                enabled = state.currentQuestionIndex > 0,
            ) {
                Text(text = stringResource(Res.string.exam_prev_question))
            }

            if (state.currentQuestionIndex == exam.questions.size - 1) {
                Button(
                    onClick = { onIntent(ExamIntent.ShowSubmitConfirmClicked) },
                    colors = ButtonDefaults.buttonColors(containerColor = Primary),
                ) {
                    Text(text = stringResource(Res.string.exam_submit_button))
                }
            } else {
                Button(
                    onClick = { onIntent(ExamIntent.NextQuestionClicked) },
                    colors = ButtonDefaults.buttonColors(containerColor = ScholarlyTeal),
                ) {
                    Text(text = stringResource(Res.string.exam_next_question))
                }
            }
        }
    }
}

@Composable
private fun ExamResultsView(
    attempt: ExamAttempt?,
    onRetake: () -> Unit,
    onViewHistory: () -> Unit,
) {
    if (attempt == null) return

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        val statusColor = if (attempt.isPassed) SuccessGreen else Error
        val statusTextRes = if (attempt.isPassed) Res.string.exam_passed else Res.string.exam_failed

        JanaStatusChip(
            status = stringResource(statusTextRes),
            containerColor = statusColor.copy(alpha = 0.15f),
            textColor = statusColor,
        )

        Spacer(modifier = Modifier.height(16.dp))

        val scoreText = stringResource(Res.string.exam_score_label).replace("%1\$d", attempt.scorePercentage.toString())
        Text(
            text = scoreText,
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
        )

        Spacer(modifier = Modifier.height(24.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                val correctText = stringResource(Res.string.exam_correct_count).replace("%1\$d", attempt.correctCount.toString())
                Text(text = correctText, style = MaterialTheme.typography.bodyMedium, color = SuccessGreen)

                Spacer(modifier = Modifier.height(8.dp))

                val incorrectText = stringResource(Res.string.exam_incorrect_count).replace("%1\$d", (attempt.totalCount - attempt.correctCount).toString())
                Text(text = incorrectText, style = MaterialTheme.typography.bodyMedium, color = Error)

                Spacer(modifier = Modifier.height(8.dp))

                Text(text = "Time taken: ${attempt.timeTakenText}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        Spacer(modifier = Modifier.height(32.dp))

        Button(
            onClick = onRetake,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Primary),
            shape = RoundedCornerShape(12.dp),
        ) {
            Text(text = stringResource(Res.string.exam_retake_button))
        }

        Spacer(modifier = Modifier.height(12.dp))

        OutlinedButton(
            onClick = onViewHistory,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            shape = RoundedCornerShape(12.dp),
        ) {
            Text(text = stringResource(Res.string.exam_history_title))
        }
    }
}

@Composable
private fun ExamHistoryView(
    history: List<ExamAttempt>,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Text(
                text = stringResource(Res.string.exam_history_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
        }

        items(history, key = { it.attemptId }) { attempt ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(
                            text = attempt.dateText,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "${attempt.correctCount}/${attempt.totalCount} correct • ${attempt.timeTakenText}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    val statusColor = if (attempt.isPassed) SuccessGreen else Error
                    JanaStatusChip(
                        status = "${attempt.scorePercentage}%",
                        containerColor = statusColor.copy(alpha = 0.15f),
                        textColor = statusColor,
                    )
                }
            }
        }
    }
}
