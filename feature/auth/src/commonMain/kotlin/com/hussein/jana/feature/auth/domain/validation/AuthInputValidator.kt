package com.hussein.jana.feature.auth.domain.validation

/** Client-side checks that mirror the backend rules, so obvious mistakes never hit the network. */
object AuthInputValidator {
    /** Backend minimum password length. */
    const val MIN_PASSWORD_LENGTH = 8

    private val uuidRegex =
        Regex("^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$")
    private val emailRegex = Regex("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")

    /** A teacher code is exactly 4 characters with no whitespace (backend: "4-character teacher code"). */
    private val teacherCodeRegex = Regex("^\\S{4}$")

    fun isValidUuid(value: String): Boolean = uuidRegex.matches(value)

    /** The backend accepts a teacher UUID or the teacher's 4-character code. */
    fun isValidTeacherCode(value: String): Boolean =
        teacherCodeRegex.matches(value) || isValidUuid(value)

    fun isValidEmail(value: String): Boolean = emailRegex.matches(value)
}
