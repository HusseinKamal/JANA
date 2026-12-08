package com.hussein.jana.feature.auth.domain.usecase

import com.hussein.jana.feature.auth.domain.model.AuthResult
import com.hussein.jana.feature.auth.domain.repository.AuthRepository

class RefreshSessionUseCase(private val repository: AuthRepository) {
    suspend operator fun invoke(): AuthResult<Unit> = repository.refreshSession()
}
