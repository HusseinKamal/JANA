package com.hussein.jana.core.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

@Serializable
data object SplashRoute : NavKey

sealed interface AuthRoute : NavKey {
    /** [sessionExpired] is true when the server ended the session; Login then explains why. */
    @Serializable data class Login(
        val initialTab: String = "STUDENT",
        val sessionExpired: Boolean = false,
    ) : AuthRoute
    @Serializable data object Register : AuthRoute
}

@Serializable
data object ForgotPasswordRoute : NavKey

@Serializable
data class OtpVerificationRoute(val contact: String) : NavKey

@Serializable
data class ResetPasswordRoute(val contact: String) : NavKey

sealed interface HomeRoute : NavKey {
    @Serializable data class Root(val initialTab: String = "HOME") : HomeRoute
    /** [bookingId] enables Cancel (blank when unknown); [isCancelled] marks an already cancelled booking. */
    @Serializable data class LessonDetail(
        val lessonId: String,
        val bookingId: String = "",
        val isCancelled: Boolean = false,
    ) : HomeRoute
    /** [openCheckout] opens the subscribe & pay sheet once the course loads (if still locked). */
    @Serializable data class CourseDetail(val courseId: String, val openCheckout: Boolean = false) : HomeRoute
    /** Chat with the active teacher. The teacher comes from the session, so the route carries no id. */
    @Serializable data object TeacherChat : HomeRoute
    /** Edit the signed-in student's name, email and phone. */
    @Serializable data object EditProfile : HomeRoute
    /** Units and lessons of the student's subscribed courses. */
    @Serializable data object Syllabus : HomeRoute
    /** Detailed learning progress of the student. */
    @Serializable data object Progress : HomeRoute
    /** Saved teacher platforms and platform code switching. */
    @Serializable data object SavedPlatforms : HomeRoute
    /** Zoom meeting lesson player with progress tracking. */
    @Serializable data class LessonPlayer(val lessonId: String, val courseId: String = "") : HomeRoute
    /** In-app document viewer for PDF, Word, and PowerPoint files. */
    @Serializable data class FilePreview(val title: String, val url: String, val fileType: String = "PDF") : HomeRoute
    /** Exam instructions overview screen before starting the test. */
    @Serializable data class ExamInstructions(val examId: String) : HomeRoute
    /** Active exam questions screen with countdown timer. */
    @Serializable data class ExamQuestions(val examId: String) : HomeRoute
    /** Exam results summary screen with score breakdown. */
    @Serializable data class ExamResults(val attemptId: String) : HomeRoute
    /** List of past exam attempts for a lesson or course. */
    @Serializable data class ExamAttemptHistory(val examId: String) : HomeRoute
    /** Submit feedback for a lesson/teacher. */
    @Serializable data class LessonFeedback(val lessonId: String, val lessonTitle: String = "") : HomeRoute
    /** History of submitted lesson feedback. */
    @Serializable data object FeedbackHistory : HomeRoute
    /** Notifications list screen. */
    @Serializable data object NotificationsList : HomeRoute
    /** Active/past subscriptions and subscription plans. */
    @Serializable data object SubscriptionsAndPayments : HomeRoute
    /** Detailed transaction payment history. */
    @Serializable data object PaymentHistory : HomeRoute
    /** Dedicated app settings screen. */
    @Serializable data object Settings : HomeRoute
}
