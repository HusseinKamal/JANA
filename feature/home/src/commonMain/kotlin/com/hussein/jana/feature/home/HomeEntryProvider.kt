package com.hussein.jana.feature.home

import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import com.hussein.jana.core.navigation.AppNavigator
import com.hussein.jana.core.navigation.FeatureEntryProvider
import com.hussein.jana.core.navigation.HomeRoute
import com.hussein.jana.feature.home.tabs.courses.presentation.detail.CourseDetailScreen
import com.hussein.jana.feature.home.tabs.courses.presentation.exams.ExamScreen
import com.hussein.jana.feature.home.tabs.courses.presentation.player.LessonPlayerScreen
import com.hussein.jana.feature.home.tabs.live.presentation.detail.LessonDetailScreen
import com.hussein.jana.feature.home.tabs.live.presentation.preview.FilePreviewScreen
import com.hussein.jana.feature.home.tabs.profile.presentation.edit.EditProfileScreen
import com.hussein.jana.feature.home.tabs.profile.presentation.feedback.LessonFeedbackScreen
import com.hussein.jana.feature.home.tabs.profile.presentation.notifications.NotificationsScreen
import com.hussein.jana.feature.home.tabs.profile.presentation.platforms.SavedPlatformsScreen
import com.hussein.jana.feature.home.tabs.profile.presentation.progress.ProgressScreen
import com.hussein.jana.feature.home.tabs.profile.presentation.settings.SettingsScreen
import com.hussein.jana.feature.home.tabs.profile.presentation.subscriptions.SubscriptionsScreen
import com.hussein.jana.feature.home.tabs.profile.presentation.syllabus.SyllabusScreen
import com.hussein.jana.feature.home.tabs.teacher.presentation.chat.TeacherChatScreen
import org.koin.compose.koinInject

class HomeEntryProvider : FeatureEntryProvider {
    override fun entryFor(key: NavKey): NavEntry<out NavKey>? = when (key) {
        is HomeRoute.Root -> NavEntry(key) { HomeFlow() }
        is HomeRoute.LessonDetail -> NavEntry(key) {
            val navigator: AppNavigator = koinInject()
            LessonDetailScreen(
                lessonId = key.lessonId,
                bookingId = key.bookingId,
                isCancelled = key.isCancelled,
                onBack = { navigator.back() },
            )
        }
        is HomeRoute.CourseDetail -> NavEntry(key) {
            val navigator: AppNavigator = koinInject()
            CourseDetailScreen(
                courseId = key.courseId,
                openCheckout = key.openCheckout,
                onBack = { navigator.back() },
            )
        }
        is HomeRoute.TeacherChat -> NavEntry(key) {
            val navigator: AppNavigator = koinInject()
            TeacherChatScreen(onBack = { navigator.back() })
        }
        is HomeRoute.EditProfile -> NavEntry(key) {
            val navigator: AppNavigator = koinInject()
            EditProfileScreen(onBack = { navigator.back() })
        }
        is HomeRoute.Syllabus -> NavEntry(key) {
            val navigator: AppNavigator = koinInject()
            SyllabusScreen(onBack = { navigator.back() })
        }
        is HomeRoute.Progress -> NavEntry(key) {
            val navigator: AppNavigator = koinInject()
            ProgressScreen(onBack = { navigator.back() })
        }
        is HomeRoute.SavedPlatforms -> NavEntry(key) {
            val navigator: AppNavigator = koinInject()
            SavedPlatformsScreen(onNavigateBack = { navigator.back() })
        }
        is HomeRoute.LessonPlayer -> NavEntry(key) {
            val navigator: AppNavigator = koinInject()
            LessonPlayerScreen(
                lessonId = key.lessonId,
                onBack = { navigator.back() },
            )
        }
        is HomeRoute.FilePreview -> NavEntry(key) {
            val navigator: AppNavigator = koinInject()
            FilePreviewScreen(
                title = key.title,
                url = key.url,
                fileType = key.fileType,
                onBack = { navigator.back() },
            )
        }
        is HomeRoute.ExamInstructions,
        is HomeRoute.ExamQuestions,
        is HomeRoute.ExamResults,
        is HomeRoute.ExamAttemptHistory -> NavEntry(key) {
            val navigator: AppNavigator = koinInject()
            val examId = when (key) {
                is HomeRoute.ExamInstructions -> key.examId
                is HomeRoute.ExamQuestions -> key.examId
                is HomeRoute.ExamResults -> key.attemptId
                is HomeRoute.ExamAttemptHistory -> key.examId
                else -> ""
            }
            ExamScreen(
                examId = examId,
                onBack = { navigator.back() },
            )
        }
        is HomeRoute.LessonFeedback -> NavEntry(key) {
            val navigator: AppNavigator = koinInject()
            LessonFeedbackScreen(
                lessonId = key.lessonId,
                lessonTitle = key.lessonTitle,
                onBack = { navigator.back() },
            )
        }
        is HomeRoute.FeedbackHistory -> NavEntry(key) {
            val navigator: AppNavigator = koinInject()
            LessonFeedbackScreen(
                lessonId = "",
                lessonTitle = "",
                onBack = { navigator.back() },
            )
        }
        is HomeRoute.NotificationsList -> NavEntry(key) {
            val navigator: AppNavigator = koinInject()
            NotificationsScreen(onBack = { navigator.back() })
        }
        is HomeRoute.SubscriptionsAndPayments,
        is HomeRoute.PaymentHistory -> NavEntry(key) {
            val navigator: AppNavigator = koinInject()
            SubscriptionsScreen(onBack = { navigator.back() })
        }
        is HomeRoute.Settings -> NavEntry(key) {
            val navigator: AppNavigator = koinInject()
            SettingsScreen(onBack = { navigator.back() })
        }
        else -> null
    }
}
