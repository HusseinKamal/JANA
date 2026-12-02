package com.hussein.jana.feature.home.tabs.courses.presentation.player

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.VideocamOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.hussein.jana.core.designsystem.JanaStatusChip
import com.hussein.jana.core.designsystem.JanaSubTabRow
import com.hussein.jana.core.designsystem.LiveRed
import com.hussein.jana.core.designsystem.Primary
import com.hussein.jana.core.designsystem.Res
import com.hussein.jana.core.designsystem.ScholarlyTeal
import com.hussein.jana.core.designsystem.SuccessGreen
import com.hussein.jana.core.designsystem.VellumCanvas
import com.hussein.jana.core.designsystem.lesson_exam_start
import com.hussein.jana.core.designsystem.lesson_player_completed
import com.hussein.jana.core.designsystem.lesson_player_join_zoom
import com.hussein.jana.core.designsystem.lesson_player_mark_completed
import com.hussein.jana.core.designsystem.lesson_player_meeting_id
import com.hussein.jana.core.designsystem.lesson_player_notes_hint
import com.hussein.jana.core.designsystem.lesson_player_passcode
import com.hussein.jana.core.designsystem.lesson_player_progress_text
import com.hussein.jana.core.designsystem.lesson_player_tab_exam
import com.hussein.jana.core.designsystem.lesson_player_tab_notes
import com.hussein.jana.core.designsystem.lesson_player_tab_session
import com.hussein.jana.core.designsystem.lesson_player_title
import com.hussein.jana.core.designsystem.lesson_player_zoom_badge
import com.hussein.jana.core.designsystem.openZoomUrl
import com.hussein.jana.core.navigation.AppNavigator
import com.hussein.jana.core.navigation.HomeRoute
import com.hussein.jana.feature.home.tabs.courses.domain.model.CourseLesson
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun LessonPlayerScreen(
    lessonId: String,
    onBack: () -> Unit,
    viewModel: LessonPlayerViewModel = koinViewModel { parametersOf(lessonId) },
    navigator: AppNavigator = koinInject(),
) {
    val state by viewModel.state.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(viewModel.effect) {
        viewModel.effect.collect { effect ->
            when (effect) {
                is LessonPlayerEffect.OpenZoomUrl -> openZoomUrl(effect.url)
                is LessonPlayerEffect.NavigateToExam -> navigator.navigate(HomeRoute.ExamInstructions(effect.examId))
                LessonPlayerEffect.NavigateBack -> onBack()
                is LessonPlayerEffect.ShowSnackbar -> snackbarHostState.showSnackbar(effect.message)
            }
        }
    }

    LessonPlayerContent(
        state = state,
        snackbarHostState = snackbarHostState,
        onIntent = viewModel::onIntent,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LessonPlayerContent(
    state: LessonPlayerUiState,
    snackbarHostState: SnackbarHostState,
    onIntent: (LessonPlayerIntent) -> Unit,
) {
    val lesson = state.lesson

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = lesson?.title ?: stringResource(Res.string.lesson_player_title),
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = { onIntent(LessonPlayerIntent.BackClicked) }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = null,
                        )
                    }
                },
                actions = {
                    if (lesson != null) {
                        IconButton(onClick = { onIntent(LessonPlayerIntent.ToggleCompletion) }) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = if (state.isCompleted) SuccessGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background,
    ) { innerPadding ->
        if (state.isLoading || lesson == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(color = ScholarlyTeal)
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                ZoomPlayerFrame(
                    lesson = lesson,
                    state = state,
                    onIntent = onIntent,
                )

                Spacer(modifier = Modifier.height(12.dp))

                val tabs = listOf(
                    stringResource(Res.string.lesson_player_tab_session),
                    stringResource(Res.string.lesson_player_tab_notes),
                    stringResource(Res.string.lesson_player_tab_exam),
                )

                Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                    JanaSubTabRow(
                        tabs = tabs,
                        selectedIndex = state.selectedTab.ordinal,
                        onTabSelected = { index -> onIntent(LessonPlayerIntent.TabSelected(PlayerTab.entries[index])) },
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                when (state.selectedTab) {
                    PlayerTab.ZOOM_SESSION -> ZoomSessionInfoContent(
                        lesson = lesson,
                        state = state,
                        onIntent = onIntent,
                    )
                    PlayerTab.NOTES -> LessonNotesContent(
                        notesText = state.notesText,
                        onNotesChanged = { onIntent(LessonPlayerIntent.NotesChanged(it)) },
                    )
                    PlayerTab.EXAM -> LessonExamTabContent(
                        lesson = lesson,
                        onIntent = onIntent,
                    )
                }
            }
        }
    }
}

@Composable
private fun ZoomPlayerFrame(
    lesson: CourseLesson,
    state: LessonPlayerUiState,
    onIntent: (LessonPlayerIntent) -> Unit,
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .aspectRatio(16f / 9f),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF111827)),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(ScholarlyTeal),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = lesson.teacherName.take(1),
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.White,
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = lesson.teacherName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                )

                Text(
                    text = stringResource(Res.string.lesson_player_zoom_badge),
                    style = MaterialTheme.typography.labelSmall,
                    color = LiveRed,
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                JanaStatusChip(
                    status = "LIVE",
                    containerColor = LiveRed.copy(alpha = 0.2f),
                    textColor = LiveRed,
                )

                Text(
                    text = lesson.subject,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.8f),
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .background(Color.Black.copy(alpha = 0.6f))
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { onIntent(LessonPlayerIntent.ToggleAudioMute) },
                        modifier = Modifier.size(32.dp),
                    ) {
                        Icon(
                            imageVector = if (state.isAudioMuted) Icons.Default.MicOff else Icons.Default.Mic,
                            contentDescription = null,
                            tint = Color.White,
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    IconButton(
                        onClick = { onIntent(LessonPlayerIntent.ToggleVideo) },
                        modifier = Modifier.size(32.dp),
                    ) {
                        Icon(
                            imageVector = if (state.isVideoOn) Icons.Default.Videocam else Icons.Default.VideocamOff,
                            contentDescription = null,
                            tint = Color.White,
                        )
                    }
                }

                IconButton(
                    onClick = { onIntent(LessonPlayerIntent.JoinExternalZoomClicked) },
                    modifier = Modifier.size(32.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.OpenInNew,
                        contentDescription = stringResource(Res.string.lesson_player_join_zoom),
                        tint = Color.White,
                    )
                }
            }
        }
    }
}

@Composable
private fun ZoomSessionInfoContent(
    lesson: CourseLesson,
    state: LessonPlayerUiState,
    onIntent: (LessonPlayerIntent) -> Unit,
) {
    val progressPercent = if (lesson.totalDurationSeconds > 0) {
        ((state.currentProgressSeconds.toFloat() / lesson.totalDurationSeconds.toFloat()) * 100).toInt()
    } else 0

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        val meetingIdText = stringResource(Res.string.lesson_player_meeting_id).replace("%1\$s", lesson.zoomMeetingId)
                        Text(
                            text = meetingIdText,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        val passcodeText = stringResource(Res.string.lesson_player_passcode).replace("%1\$s", lesson.zoomPasscode)
                        Text(
                            text = passcodeText,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    val progressText = stringResource(Res.string.lesson_player_progress_text).replace("%1\$d", progressPercent.toString())
                    Text(
                        text = progressText,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    LinearProgressIndicator(
                        progress = { progressPercent / 100f },
                        modifier = Modifier.fillMaxWidth(),
                        color = ScholarlyTeal,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    )
                }
            }
        }

        item {
            Text(
                text = lesson.description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Button(
                    onClick = { onIntent(LessonPlayerIntent.JoinExternalZoomClicked) },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Icon(imageVector = Icons.Default.OpenInNew, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(Res.string.lesson_player_join_zoom),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                if (state.isCompleted) {
                    OutlinedButton(
                        onClick = { onIntent(LessonPlayerIntent.ToggleCompletion) },
                        modifier = Modifier.height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Icon(imageVector = Icons.Default.Check, contentDescription = null, tint = SuccessGreen)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(text = stringResource(Res.string.lesson_player_completed))
                    }
                } else {
                    OutlinedButton(
                        onClick = { onIntent(LessonPlayerIntent.ToggleCompletion) },
                        modifier = Modifier.height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Text(text = stringResource(Res.string.lesson_player_mark_completed))
                    }
                }
            }
        }
    }
}

@Composable
private fun LessonNotesContent(
    notesText: String,
    onNotesChanged: (String) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
    ) {
        OutlinedTextField(
            value = notesText,
            onValueChange = onNotesChanged,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            placeholder = { Text(text = stringResource(Res.string.lesson_player_notes_hint)) },
            shape = RoundedCornerShape(12.dp),
        )
    }
}

@Composable
private fun LessonExamTabContent(
    lesson: CourseLesson,
    onIntent: (LessonPlayerIntent) -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        contentAlignment = Alignment.TopCenter,
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .clickable { onIntent(LessonPlayerIntent.StartExamClicked) },
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Default.Assignment,
                        contentDescription = null,
                        tint = ScholarlyTeal,
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Lesson Assessment Quiz",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "5 Questions • 15 Minutes",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Button(
                    onClick = { onIntent(LessonPlayerIntent.StartExamClicked) },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                    shape = RoundedCornerShape(10.dp),
                ) {
                    Text(
                        text = stringResource(Res.string.lesson_exam_start),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
        }
    }
}
