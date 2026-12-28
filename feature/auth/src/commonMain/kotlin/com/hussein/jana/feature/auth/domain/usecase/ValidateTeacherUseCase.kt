package com.hussein.jana.feature.auth.domain.usecase

import com.hussein.jana.feature.auth.domain.model.AuthError
import com.hussein.jana.feature.auth.domain.model.AuthField
import com.hussein.jana.feature.auth.domain.model.AuthResult
import com.hussein.jana.feature.auth.domain.model.TeacherBranding
import com.hussein.jana.feature.auth.domain.repository.AuthRepository
import com.hussein.jana.feature.auth.domain.validation.AuthInputValidator

/**
 * Confirms a teacher code (4 characters) or teacher UUID points at a real teacher platform, and
 * resolves it to the teacher's UUID and branding. Malformed input is rejected locally.
 */
class ValidateTeacherUseCase(private val repository: AuthRepository) {
    suspend operator fun invoke(teacherCodeOrId: String): AuthResult<TeacherBranding> {
        val id = teacherCodeOrId.trim()
        if (!AuthInputValidator.isValidTeacherCode(id)) {
            return AuthResult.Failure(AuthError.Validation(AuthField.TEACHER_ID, null))
        }
        return repository.getTeacherBranding(id)
    }
}
