package com.hussein.jana.feature.home.credits.data.repository

import com.hussein.jana.feature.home.credits.data.remote.CreditsApi
import com.hussein.jana.feature.home.credits.data.remote.dto.SubscriptionDto
import com.hussein.jana.feature.home.credits.domain.model.StudentCredits
import com.hussein.jana.feature.home.credits.domain.repository.CreditsRepository
import com.hussein.jana.feature.home.tabs.live.data.mapper.liveCatching

class CreditsRepositoryImpl(
    private val api: CreditsApi,
) : CreditsRepository {

    override suspend fun getCredits(): Result<StudentCredits?> = liveCatching {
        api.getMySubscription()?.toDomain()
    }
}

private fun SubscriptionDto.toDomain() = StudentCredits(
    remaining = remainingCredits.coerceAtLeast(0),
    total = totalCredits.coerceAtLeast(0),
    daysRemaining = daysRemaining,
    planName = planName,
    isActive = status.equals("ACTIVE", ignoreCase = true),
)
