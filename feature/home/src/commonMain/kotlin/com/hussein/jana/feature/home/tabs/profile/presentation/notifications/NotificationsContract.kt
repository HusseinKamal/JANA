package com.hussein.jana.feature.home.tabs.profile.presentation.notifications

import com.hussein.jana.core.common.mvi.MviEffect
import com.hussein.jana.core.common.mvi.MviIntent
import com.hussein.jana.core.common.mvi.MviState

data class NotificationItem(
    val id: String,
    val title: String,
    val body: String,
    val timeAgo: String,
    val isRead: Boolean = false,
)

data class NotificationsUiState(
    val notifications: List<NotificationItem> = emptyList(),
    val isLoading: Boolean = false,
) : MviState

sealed interface NotificationsIntent : MviIntent {
    data class NotificationClicked(val id: String) : NotificationsIntent
    data object MarkAllReadClicked : NotificationsIntent
    data object BackClicked : NotificationsIntent
}

sealed interface NotificationsEffect : MviEffect {
    data object NavigateBack : NotificationsEffect
    data class ShowSnackbar(val message: String) : NotificationsEffect
}
