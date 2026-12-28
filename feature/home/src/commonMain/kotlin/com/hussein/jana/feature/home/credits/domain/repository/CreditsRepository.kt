package com.hussein.jana.feature.home.credits.domain.repository

import com.hussein.jana.feature.home.credits.domain.model.StudentCredits

interface CreditsRepository {
    /**
     * The student's credits from their subscription, or `null` when they have no subscription
     * (the backend answers 200 with an empty body in that case).
     */
    suspend fun getCredits(): Result<StudentCredits?>
}
