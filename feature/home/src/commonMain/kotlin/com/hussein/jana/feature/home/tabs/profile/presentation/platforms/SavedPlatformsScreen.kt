package com.hussein.jana.feature.home.tabs.profile.presentation.platforms

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.unit.dp
import com.hussein.jana.core.designsystem.JanaStatusChip
import com.hussein.jana.core.designsystem.Primary
import com.hussein.jana.core.designsystem.Res
import com.hussein.jana.core.designsystem.ScholarlyTeal
import com.hussein.jana.core.designsystem.SuccessGreen
import com.hussein.jana.core.designsystem.VellumCanvas
import com.hussein.jana.core.designsystem.btn_cancel
import com.hussein.jana.core.designsystem.saved_platforms_active
import com.hussein.jana.core.designsystem.saved_platforms_add
import com.hussein.jana.core.designsystem.saved_platforms_code_hint
import com.hussein.jana.core.designsystem.saved_platforms_remove
import com.hussein.jana.core.designsystem.saved_platforms_subtitle
import com.hussein.jana.core.designsystem.saved_platforms_switch
import com.hussein.jana.core.designsystem.saved_platforms_title
import com.hussein.jana.feature.home.common.teacherTitleWithSubject
import com.hussein.jana.feature.home.tabs.profile.domain.model.SavedPlatform
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun SavedPlatformsScreen(
    onNavigateBack: () -> Unit,
    viewModel: SavedPlatformsViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(viewModel.effect) {
        viewModel.effect.collect { effect ->
            when (effect) {
                SavedPlatformsEffect.NavigateBack -> onNavigateBack()
                is SavedPlatformsEffect.ShowSnackbar -> snackbarHostState.showSnackbar(effect.message)
            }
        }
    }

    SavedPlatformsContent(
        state = state,
        snackbarHostState = snackbarHostState,
        onIntent = viewModel::onIntent,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SavedPlatformsContent(
    state: SavedPlatformsUiState,
    snackbarHostState: SnackbarHostState,
    onIntent: (SavedPlatformsIntent) -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(Res.string.saved_platforms_title),
                        style = MaterialTheme.typography.titleMedium,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = { onIntent(SavedPlatformsIntent.BackClicked) }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = null,
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { onIntent(SavedPlatformsIntent.ShowAddDialogClicked) },
                containerColor = Primary,
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = stringResource(Res.string.saved_platforms_add),
                    tint = MaterialTheme.colorScheme.onPrimary,
                )
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background,
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item {
                Text(
                    text = stringResource(Res.string.saved_platforms_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            items(state.platforms, key = { it.code }) { platform ->
                SavedPlatformCard(
                    platform = platform,
                    onSwitchClick = { onIntent(SavedPlatformsIntent.SwitchPlatformClicked(platform.code)) },
                    onRemoveClick = { onIntent(SavedPlatformsIntent.RemovePlatformClicked(platform.code)) },
                )
            }
        }
    }

    if (state.isAddDialogVisible) {
        AlertDialog(
            onDismissRequest = { onIntent(SavedPlatformsIntent.DismissAddDialogClicked) },
            title = { Text(text = stringResource(Res.string.saved_platforms_add)) },
            text = {
                Column {
                    OutlinedTextField(
                        value = state.newCode,
                        onValueChange = { onIntent(SavedPlatformsIntent.NewCodeChanged(it)) },
                        label = { Text(text = stringResource(Res.string.saved_platforms_code_hint)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        isError = state.dialogError != null,
                    )
                    if (state.dialogError != null) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = state.dialogError,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = { onIntent(SavedPlatformsIntent.SubmitNewPlatformClicked) },
                    enabled = !state.isLoading && state.newCode.isNotBlank(),
                ) {
                    if (state.isLoading) {
                        CircularProgressIndicator(
                            color = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.padding(2.dp),
                        )
                    } else {
                        Text(text = stringResource(Res.string.saved_platforms_add))
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { onIntent(SavedPlatformsIntent.DismissAddDialogClicked) }) {
                    Text(text = stringResource(Res.string.btn_cancel))
                }
            },
        )
    }
}

@Composable
private fun SavedPlatformCard(
    platform: SavedPlatform,
    onSwitchClick: () -> Unit,
    onRemoveClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Default.School,
                    contentDescription = null,
                    tint = ScholarlyTeal,
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = teacherTitleWithSubject(platform.teacherName, platform.teacherGender, platform.subject),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
                if (platform.isActive) {
                    JanaStatusChip(
                        status = stringResource(Res.string.saved_platforms_active),
                        containerColor = SuccessGreen.copy(alpha = 0.15f),
                        textColor = SuccessGreen,
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = "Code: ${platform.code}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onRemoveClick) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = stringResource(Res.string.saved_platforms_remove),
                        tint = MaterialTheme.colorScheme.error,
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                if (platform.isActive) {
                    Button(
                        onClick = { },
                        enabled = false,
                        shape = RoundedCornerShape(10.dp),
                    ) {
                        Icon(imageVector = Icons.Default.Check, contentDescription = null)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(text = stringResource(Res.string.saved_platforms_active))
                    }
                } else {
                    OutlinedButton(
                        onClick = onSwitchClick,
                        shape = RoundedCornerShape(10.dp),
                    ) {
                        Text(text = stringResource(Res.string.saved_platforms_switch))
                    }
                }
            }
        }
    }
}
