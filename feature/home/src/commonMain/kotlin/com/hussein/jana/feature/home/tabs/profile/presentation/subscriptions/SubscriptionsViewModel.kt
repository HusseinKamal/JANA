package com.hussein.jana.feature.home.tabs.profile.presentation.subscriptions

import com.hussein.jana.core.common.mvi.BaseMviViewModel

class SubscriptionsViewModel : BaseMviViewModel<SubscriptionsUiState, SubscriptionsIntent, SubscriptionsEffect>(
    SubscriptionsUiState(
        activeSubscriptions = listOf(
            SubscriptionPlanItem(
                id = "sub_1",
                title = "High School Senior Calculus & Physics Package",
                typeLabel = "Live Sessions & Courses",
                priceText = "EGP 450/mo",
                renewalDate = "Dec 15, 2023",
                isActive = true,
            ),
            SubscriptionPlanItem(
                id = "sub_2",
                title = "Dr. Ahmed Hassan Mathematics Cohort",
                typeLabel = "Live Cohort",
                priceText = "EGP 250/mo",
                renewalDate = "Jan 01, 2024",
                isActive = true,
            ),
        ),
        paymentHistory = listOf(
            PaymentTransactionItem(
                id = "pay_101",
                title = "Calculus & Physics Monthly Subscription",
                amountText = "EGP 450",
                dateText = "Nov 15, 2023",
                paymentMethod = "Credit Card (Visa ****4242)",
                status = "COMPLETED",
            ),
            PaymentTransactionItem(
                id = "pay_102",
                title = "Mathematics Live Cohort Subscription",
                amountText = "EGP 250",
                dateText = "Dec 01, 2023",
                paymentMethod = "Vodafone Cash",
                status = "COMPLETED",
            ),
        )
    )
) {

    override fun onIntent(intent: SubscriptionsIntent) = when (intent) {
        SubscriptionsIntent.ViewPaymentHistoryClicked -> setState { copy(isPaymentHistoryMode = !isPaymentHistoryMode) }
        SubscriptionsIntent.BackClicked -> sendEffect(SubscriptionsEffect.NavigateBack)
    }
}
