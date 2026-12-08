package com.hussein.jana.feature.auth.domain.usecase

import com.hussein.jana.feature.auth.domain.model.AuthResult
import com.hussein.jana.feature.auth.domain.model.AuthSession
import com.hussein.jana.feature.auth.domain.repository.AuthRepository

/** Validates the teacher ID, then creates a student account linked to that teacher. */
class RegisterStudentUseCase(
    private val validateTeacher: ValidateTeacherUseCase,
    private val repository: AuthRepository,
) {
    suspend operator fun invoke(
        teacherId: String,
        fullName: String,
        email: String,
        password: String,
    ): AuthResult<AuthSession> =
        when (val teacher = validateTeacher(teacherId)) {
            is AuthResult.Failure -> teacher
            is AuthResult.Success -> repository.register(fullName, email, password, teacher.data)
        }
}
