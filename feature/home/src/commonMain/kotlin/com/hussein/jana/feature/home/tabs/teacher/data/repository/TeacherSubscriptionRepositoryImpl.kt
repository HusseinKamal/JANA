@file:OptIn(ExperimentalTime::class)

package com.hussein.jana.feature.home.tabs.teacher.data.repository

import com.hussein.jana.feature.home.activeteacher.domain.repository.ActiveTeacherRepository
import com.hussein.jana.feature.home.tabs.courses.domain.model.CheckoutSession
import com.hussein.jana.feature.home.tabs.courses.domain.model.Money
import com.hussein.jana.feature.home.tabs.courses.domain.model.PaymentMethod
import com.hussein.jana.feature.home.tabs.courses.domain.model.PaymentStatus
import com.hussein.jana.feature.home.tabs.courses.domain.model.PaymentVerification
import com.hussein.jana.feature.home.tabs.teacher.data.remote.TeacherTabApi
import com.hussein.jana.feature.home.tabs.teacher.domain.model.SubscriptionStatus
import com.hussein.jana.feature.home.tabs.teacher.domain.model.TeacherSubscription
import com.hussein.jana.feature.home.tabs.teacher.domain.repository.TeacherSubscriptionRepository
import kotlin.time.ExperimentalTime
import kotlin.time.Instant

class TeacherSubscriptionRepositoryImpl(
    private val api: TeacherTabApi,
    private val activeTeacherRepository: ActiveTeacherRepository,
) : TeacherSubscriptionRepository {

    private var activePlanId: String = "live_monthly"

    override suspend fun getLiveLessonsSubscription(): Result<TeacherSubscription> = runCatching {
        val teacherId = activeTeacherRepository.getActiveTeacherProfileId().getOrThrow()
        val plans = api.getSubscriptionPlans(teacherId)
        val plan = plans.firstOrNull()
        activePlanId = plan?.id ?: "live_monthly"

        val subDto = api.getMySubscription()
        val statusStr = subDto?.status?.uppercase() ?: "NOT_SUBSCRIBED"
        val status = when {
            statusStr.contains("ACTIVE") -> SubscriptionStatus.ACTIVE
            statusStr.contains("EXPIRED") -> SubscriptionStatus.EXPIRED
            else -> SubscriptionStatus.NOT_SUBSCRIBED
        }

        val expiresAtMs = subDto?.endAt?.let {
            runCatching { Instant.parse(it).toEpochMilliseconds() }.getOrNull()
        }

        val price = if (plan?.price != null) {
            Money(plan.price, plan.currency ?: "EGP")
        } else {
            Money(200.0, "EGP")
        }

        TeacherSubscription(
            planId = subDto?.planId ?: activePlanId,
            planName = subDto?.planName ?: plan?.name ?: "Live Lessons Subscription",
            status = status,
            expiresAtMs = expiresAtMs,
            price = price,
            remainingCredits = subDto?.remainingCredits,
            lessonCredits = plan?.lessonCredits,
        )
    }

    override suspend fun createLiveSubscriptionCheckout(
        planId: String,
        method: PaymentMethod,
    ): Result<CheckoutSession> = runCatching {
        val response = api.createSubscription(planId)
        CheckoutSession(
            id = response.id,
            itemId = planId,
            amount = response.amount ?: 200.0,
            currencyCode = response.currencyCode ?: "EGP",
            checkoutUrl = response.checkoutUrl,
        )
    }

    override suspend fun verifyLiveSubscriptionPayment(checkoutId: String): Result<PaymentVerification> = runCatching {
        val subDto = api.getMySubscription()
        val statusStr = subDto?.status?.uppercase() ?: ""
        val isSubscribed = statusStr.contains("ACTIVE")
        val status = if (isSubscribed) PaymentStatus.SUCCESS else PaymentStatus.FAILED
        PaymentVerification(
            checkoutId = checkoutId,
            status = status,
            isSubscribed = isSubscribed,
        )
    }
}
