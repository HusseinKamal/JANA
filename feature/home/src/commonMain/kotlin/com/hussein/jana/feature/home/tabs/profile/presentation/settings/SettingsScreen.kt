package com.hussein.jana.feature.home.tabs.profile.presentation.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Notifications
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.hussein.jana.core.designsystem.AppLanguage
import com.hussein.jana.core.designsystem.JanaSettingsRow
import com.hussein.jana.core.designsystem.JanaSettingsSection
import com.hussein.jana.core.designsystem.JanaSwitchRow
import com.hussein.jana.core.designsystem.Res
import com.hussein.jana.core.designsystem.VellumCanvas
import com.hussein.jana.core.designsystem.settings_dark_mode
import com.hussein.jana.core.designsystem.settings_language
import com.hussein.jana.core.designsystem.settings_notifications
import com.hussein.jana.core.designsystem.settings_title
import com.hussein.jana.feature.home.tabs.profile.presentation.common.label
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    viewModel: SettingsViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(viewModel.effect) {
        viewModel.effect.collect { effect ->
            when (effect) {
                SettingsEffect.NavigateBack -> onBack()
                is SettingsEffect.ShowSnackbar -> snackbarHostState.showSnackbar(effect.message)
            }
        }
    }

    SettingsContent(
        state = state,
        snackbarHostState = snackbarHostState,
        onIntent = viewModel::onIntent,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsContent(
    state: SettingsUiState,
    snackbarHostState: SnackbarHostState,
    onIntent: (SettingsIntent) -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(Res.string.settings_title),
                        style = MaterialTheme.typography.titleMedium,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = { onIntent(SettingsIntent.BackClicked) }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = null,
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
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
                JanaSettingsSection(title = null) {
                    JanaSettingsRow(
                        title = stringResource(Res.string.settings_language),
                        icon = Icons.Rounded.Language,
                        value = state.language.label(),
                        onClick = {
                            val nextLang = if (state.language == AppLanguage.ENGLISH) AppLanguage.ARABIC else AppLanguage.ENGLISH
                            onIntent(SettingsIntent.LanguageSelected(nextLang))
                        },
                        showDivider = true,
                    )

                    JanaSwitchRow(
                        title = stringResource(Res.string.settings_dark_mode),
                        icon = Icons.Rounded.DarkMode,
                        checked = state.isDarkMode,
                        onCheckedChange = { onIntent(SettingsIntent.DarkModeToggled(it)) },
                        showDivider = true,
                    )

                    JanaSwitchRow(
                        title = stringResource(Res.string.settings_notifications),
                        icon = Icons.Rounded.Notifications,
                        checked = state.isNotificationsEnabled,
                        onCheckedChange = { onIntent(SettingsIntent.NotificationsToggled(it)) },
                    )
                }
            }
        }
    }
}
