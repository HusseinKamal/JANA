package com.hussein.jana.feature.auth.domain.usecase

import com.hussein.jana.feature.auth.domain.model.AuthError
import com.hussein.jana.feature.auth.domain.model.AuthField
import com.hussein.jana.feature.auth.domain.model.AuthResult
import com.hussein.jana.feature.auth.domain.model.TeacherBranding
import com.hussein.jana.feature.auth.domain.repository.AuthRepository
import com.hussein.jana.feature.auth.domain.validation.AuthInputValidator

/**
 * Confirms a teacher ID points at a real teacher platform. Non-UUID input is rejected locally
 * because the backend answers it with a 500.
 */
class ValidateTeacherUseCase(private val repository: AuthRepository) {
    suspend operator fun invoke(teacherId: String): AuthResult<TeacherBranding> {
        val id = teacherId.trim()
        if (!AuthInputValidator.isValidUuid(id)) {
            return AuthResult.Failure(AuthError.Validation(AuthField.TEACHER_ID, null))
        }
        return repository.getTeacherBranding(id)
    }
}
