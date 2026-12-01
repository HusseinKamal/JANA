package com.hussein.jana.feature.home.tabs.profile.presentation.subscriptions

import com.hussein.jana.core.common.mvi.MviEffect
import com.hussein.jana.core.common.mvi.MviIntent
import com.hussein.jana.core.common.mvi.MviState

data class SubscriptionPlanItem(
    val id: String,
    val title: String,
    val typeLabel: String,
    val priceText: String,
    val renewalDate: String,
    val isActive: Boolean = true,
)

data class PaymentTransactionItem(
    val id: String,
    val title: String,
    val amountText: String,
    val dateText: String,
    val paymentMethod: String,
    val status: String,
)

data class SubscriptionsUiState(
    val activeSubscriptions: List<SubscriptionPlanItem> = emptyList(),
    val paymentHistory: List<PaymentTransactionItem> = emptyList(),
    val isPaymentHistoryMode: Boolean = false,
    val isLoading: Boolean = false,
) : MviState

sealed interface SubscriptionsIntent : MviIntent {
    data object ViewPaymentHistoryClicked : SubscriptionsIntent
    data object BackClicked : SubscriptionsIntent
}

sealed interface SubscriptionsEffect : MviEffect {
    data object NavigateBack : SubscriptionsEffect
    data class ShowSnackbar(val message: String) : SubscriptionsEffect
}
