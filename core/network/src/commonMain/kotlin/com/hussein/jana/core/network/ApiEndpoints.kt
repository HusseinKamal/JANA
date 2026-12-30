package com.hussein.jana.core.network

/**
 * Authenticated (bearer) backend paths, exactly as published in Swagger (`/v3/api-docs`).
 * Absolute from the server root and including `/api/v1`, like [AuthEndpoints]. None of these
 * are public, so [AuthEndpoints.isPublicPath] must keep returning false for them.
 */
object ApiEndpoints {
    private const val API = "/api/v1"

    /** `GET` paged [BookingResponse]: lessons the student is booked on. Query: `page`, `size`. */
    const val MY_LESSONS = "$API/students/me/lessons"

    /** `GET` paged bookings of the student, including past ones. Query: `page`, `size`. */
    const val MY_BOOKINGS = "$API/students/me/bookings"

    /** `GET` teachers the student is enrolled with. */
    const val ENROLLED_TEACHERS = "$API/enrollment/teachers"

    /**
     * `GET` the student's active subscription: `remainingCredits`, `totalCredits`,
     * `daysRemaining`, `planName`, `status`. Answers 200 with an EMPTY body when the student
     * has no subscription.
     */
    const val MY_SUBSCRIPTION = "$API/subscriptions/me"

    /**
     * GET the student's profile (ullName, vatarUrl, profileImage, ...). NOTE: the backend
     * currently answers 500 for this call; callers must keep working with cached data.
     */
    const val MY_STUDENT_PROFILE = "$API/students/me"

    /** `POST` cancels the student's own CONFIRMED booking (student only). The id is the booking id. */
    fun bookingCancel(bookingId: String) = "$API/bookings/$bookingId/cancel"

    fun lesson(id: String) = "$API/lessons/$id"
    fun lessonZoomJoin(id: String) = "$API/lessons/$id/zoom/join"
    fun lessonFiles(id: String) = "$API/lessons/$id/files"
    fun lessonMaterials(id: String) = "$API/lessons/$id/materials"
    fun teacher(teacherProfileId: String) = "$API/teachers/$teacherProfileId"
    fun teacherExams(teacherProfileId: String) = "$API/teachers/$teacherProfileId/exams"
    fun teacherCourses(teacherId: String) = "$API/teachers/$teacherId/courses"

    const val SUBSCRIPTION_PLANS = "$API/subscription-plans"
    const val SUBSCRIPTIONS = "$API/subscriptions"

    const val CONVERSATIONS = "$API/conversations"
    fun conversationMessages(conversationId: String) = "$API/conversations/$conversationId/messages"
    fun conversationRead(conversationId: String) = "$API/conversations/$conversationId/read"
}
