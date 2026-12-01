package com.hussein.jana.feature.home.tabs.profile.presentation.notifications

import com.hussein.jana.core.common.mvi.BaseMviViewModel

class NotificationsViewModel : BaseMviViewModel<NotificationsUiState, NotificationsIntent, NotificationsEffect>(
    NotificationsUiState(
        notifications = listOf(
            NotificationItem(
                id = "n1",
                title = "Live Lesson Reminder",
                body = "Dr. Ahmed Hassan's calculus live lesson starts in 15 minutes.",
                timeAgo = "15m ago",
                isRead = false,
            ),
            NotificationItem(
                id = "n2",
                title = "Exam Graded",
                body = "Your Calculus Integration Mid-Term Quiz results are ready: 80% (PASSED).",
                timeAgo = "2h ago",
                isRead = false,
            ),
            NotificationItem(
                id = "n3",
                title = "Teacher Feedback",
                body = "Dr. Ahmed Hassan responded to your lesson feedback: 'Great job!'",
                timeAgo = "1d ago",
                isRead = true,
            ),
            NotificationItem(
                id = "n4",
                title = "New Lesson Material",
                body = "Practice problems PDF file added to Unit 2.",
                timeAgo = "2d ago",
                isRead = true,
            ),
        )
    )
) {

    override fun onIntent(intent: NotificationsIntent) = when (intent) {
        is NotificationsIntent.NotificationClicked -> handleMarkRead(intent.id)
        NotificationsIntent.MarkAllReadClicked -> handleMarkAllRead()
        NotificationsIntent.BackClicked -> sendEffect(NotificationsEffect.NavigateBack)
    }

    private fun handleMarkRead(id: String) {
        val updated = currentState().notifications.map {
            if (it.id == id) it.copy(isRead = true) else it
        }
        setState { copy(notifications = updated) }
    }

    private fun handleMarkAllRead() {
        val updated = currentState().notifications.map { it.copy(isRead = true) }
        setState { copy(notifications = updated) }
        sendEffect(NotificationsEffect.ShowSnackbar("All notifications marked as read"))
    }
}
