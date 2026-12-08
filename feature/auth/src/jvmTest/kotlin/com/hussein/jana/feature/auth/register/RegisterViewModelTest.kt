package com.hussein.jana.feature.auth.register

import com.hussein.jana.feature.auth.AuthUiError
import com.hussein.jana.feature.auth.FakeAuthRepository
import com.hussein.jana.feature.auth.domain.model.AuthError
import com.hussein.jana.feature.auth.domain.model.AuthField
import com.hussein.jana.feature.auth.domain.model.AuthResult
import com.hussein.jana.feature.auth.domain.usecase.GetLastTeacherIdUseCase
import com.hussein.jana.feature.auth.domain.usecase.RegisterStudentUseCase
import com.hussein.jana.feature.auth.domain.usecase.ValidateTeacherUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Unit tests for [RegisterViewModel] — validation, password strength, toggles, effects.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class RegisterViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @BeforeTest
    fun setup() {
        Dispatchers.setMain(testDispatcher)
    }

    @AfterTest
    fun teardown() {
        Dispatchers.resetMain()
    }

    private fun buildViewModel(fakeRepo: FakeAuthRepository = FakeAuthRepository()) = RegisterViewModel(
        registerStudent = RegisterStudentUseCase(ValidateTeacherUseCase(fakeRepo), fakeRepo),
        getLastTeacherId = GetLastTeacherIdUseCase(fakeRepo),
    )

    /** Fills every field with valid input; each override blanks or changes one of them. */
    private fun RegisterViewModel.fillForm(
        teacherId: String = TEACHER_ID,
        email: String = "hussein@example.com",
        fullName: String = "Hussein",
        password: String = "AbcDefGh1!",
        confirmPassword: String = password,
        acceptTerms: Boolean = true,
    ) {
        if (teacherId.isNotEmpty()) onIntent(RegisterIntent.TeacherIdChanged(teacherId))
        if (email.isNotEmpty()) onIntent(RegisterIntent.EmailChanged(email))
        if (fullName.isNotEmpty()) onIntent(RegisterIntent.FullNameChanged(fullName))
        onIntent(RegisterIntent.PasswordChanged(password))
        onIntent(RegisterIntent.ConfirmPasswordChanged(confirmPassword))
        if (acceptTerms) onIntent(RegisterIntent.ToggleTerms)
    }

    // ── Field change intents ───────────────────────────────────────────────────

    @Test
    fun `TeacherIdChanged updates teacherId and clears error`() = runTest(testDispatcher) {
        val vm = buildViewModel()
        vm.onIntent(RegisterIntent.TeacherIdChanged(TEACHER_ID))
        assertEquals(TEACHER_ID, vm.state.value.teacherId)
        assertNull(vm.state.value.teacherIdError)
    }

    @Test
    fun `EmailChanged updates email and clears error`() = runTest(testDispatcher) {
        val vm = buildViewModel()
        vm.onIntent(RegisterIntent.EmailChanged("hussein@example.com"))
        assertEquals("hussein@example.com", vm.state.value.email)
        assertNull(vm.state.value.emailError)
    }

    @Test
    fun `FullNameChanged updates fullName and clears error`() = runTest(testDispatcher) {
        val vm = buildViewModel()
        vm.onIntent(RegisterIntent.FullNameChanged("Hussein"))
        assertEquals("Hussein", vm.state.value.fullName)
        assertNull(vm.state.value.fullNameError)
    }

    @Test
    fun `ConfirmPasswordChanged updates confirmPassword and clears error`() = runTest(testDispatcher) {
        val vm = buildViewModel()
        vm.onIntent(RegisterIntent.ConfirmPasswordChanged("SomePass1!"))
        assertEquals("SomePass1!", vm.state.value.confirmPassword)
        assertNull(vm.state.value.confirmPasswordError)
    }

    // ── Toggles ────────────────────────────────────────────────────────────────

    @Test
    fun `TogglePasswordVisibility flips isPasswordVisible`() = runTest(testDispatcher) {
        val vm = buildViewModel()
        assertEquals(false, vm.state.value.isPasswordVisible)
        vm.onIntent(RegisterIntent.TogglePasswordVisibility)
        assertEquals(true, vm.state.value.isPasswordVisible)
        vm.onIntent(RegisterIntent.TogglePasswordVisibility)
        assertEquals(false, vm.state.value.isPasswordVisible)
    }

    @Test
    fun `ToggleConfirmPasswordVisibility flips isConfirmPasswordVisible`() = runTest(testDispatcher) {
        val vm = buildViewModel()
        assertEquals(false, vm.state.value.isConfirmPasswordVisible)
        vm.onIntent(RegisterIntent.ToggleConfirmPasswordVisibility)
        assertEquals(true, vm.state.value.isConfirmPasswordVisible)
    }

    @Test
    fun `ToggleTerms flips acceptedTerms and clears termsError`() = runTest(testDispatcher) {
        val vm = buildViewModel()
        assertEquals(false, vm.state.value.acceptedTerms)
        vm.onIntent(RegisterIntent.ToggleTerms)
        assertEquals(true, vm.state.value.acceptedTerms)
        assertNull(vm.state.value.termsError)
        vm.onIntent(RegisterIntent.ToggleTerms)
        assertEquals(false, vm.state.value.acceptedTerms)
    }

    // ── Password strength transitions ──────────────────────────────────────────

    @Test
    fun `empty password gives NONE strength`() = runTest(testDispatcher) {
        val vm = buildViewModel()
        vm.onIntent(RegisterIntent.PasswordChanged(""))
        assertEquals(PasswordStrength.NONE, vm.state.value.passwordStrength)
    }

    @Test
    fun `password with only 1 criterion gives WEAK`() = runTest(testDispatcher) {
        val vm = buildViewModel()
        // Only hasSymbol (digit) is true: single digit
        vm.onIntent(RegisterIntent.PasswordChanged("1"))
        assertEquals(PasswordStrength.WEAK, vm.state.value.passwordStrength)
    }

    @Test
    fun `password with 2 criteria gives MEDIUM`() = runTest(testDispatcher) {
        val vm = buildViewModel()
        // hasMinLength (8+ chars) + hasSymbol (digit) — no uppercase
        vm.onIntent(RegisterIntent.PasswordChanged("abcdefghi1"))
        assertEquals(PasswordStrength.MEDIUM, vm.state.value.passwordStrength)
    }

    @Test
    fun `password with all 3 criteria gives STRONG`() = runTest(testDispatcher) {
        val vm = buildViewModel()
        // 8+ chars, uppercase, digit/symbol
        vm.onIntent(RegisterIntent.PasswordChanged("AbcDefGh1!"))
        assertEquals(PasswordStrength.STRONG, vm.state.value.passwordStrength)
    }

    @Test
    fun `PasswordChanged sets individual flags correctly`() = runTest(testDispatcher) {
        val vm = buildViewModel()
        vm.onIntent(RegisterIntent.PasswordChanged("AbcDefGh1!"))
        val s = vm.state.value
        assertTrue(s.passwordHasMinLength)
        assertTrue(s.passwordHasUpperCase)
        assertTrue(s.passwordHasSymbol)
    }

    // ── RegisterClicked validation ─────────────────────────────────────────────

    @Test
    fun `RegisterClicked with blank teacherId sets teacher ID required error`() = runTest(testDispatcher) {
        val vm = buildViewModel()
        vm.fillForm(teacherId = "")
        vm.onIntent(RegisterIntent.RegisterClicked)
        assertEquals(AuthUiError.TEACHER_ID_REQUIRED, vm.state.value.teacherIdError)
    }

    @Test
    fun `RegisterClicked with non-UUID teacherId sets teacher ID invalid error`() = runTest(testDispatcher) {
        val vm = buildViewModel()
        vm.fillForm(teacherId = "ahmed_edu")
        vm.onIntent(RegisterIntent.RegisterClicked)
        assertEquals(AuthUiError.TEACHER_ID_INVALID, vm.state.value.teacherIdError)
    }

    @Test
    fun `RegisterClicked with blank email sets email required error`() = runTest(testDispatcher) {
        val vm = buildViewModel()
        vm.fillForm(email = "")
        vm.onIntent(RegisterIntent.RegisterClicked)
        assertEquals(AuthUiError.EMAIL_REQUIRED, vm.state.value.emailError)
    }

    @Test
    fun `RegisterClicked with blank name sets name required error`() = runTest(testDispatcher) {
        val vm = buildViewModel()
        vm.fillForm(fullName = "")
        vm.onIntent(RegisterIntent.RegisterClicked)
        assertEquals(AuthUiError.NAME_REQUIRED, vm.state.value.fullNameError)
    }

    @Test
    fun `RegisterClicked with single-char name sets name too short error`() = runTest(testDispatcher) {
        val vm = buildViewModel()
        vm.fillForm(fullName = "A")
        vm.onIntent(RegisterIntent.RegisterClicked)
        assertEquals(AuthUiError.NAME_TOO_SHORT, vm.state.value.fullNameError)
    }

    @Test
    fun `RegisterClicked with short password sets password too short error`() = runTest(testDispatcher) {
        val vm = buildViewModel()
        vm.fillForm(password = "Ab1!")
        vm.onIntent(RegisterIntent.RegisterClicked)
        assertEquals(AuthUiError.PASSWORD_TOO_SHORT, vm.state.value.passwordError)
    }

    @Test
    fun `RegisterClicked accepts an 8-char password without uppercase or symbol`() = runTest(testDispatcher) {
        val vm = buildViewModel()
        vm.fillForm(password = "abcdefgh")
        vm.onIntent(RegisterIntent.RegisterClicked)
        assertNull(vm.state.value.passwordError)
        assertEquals(true, vm.state.value.isLoading)
    }

    @Test
    fun `RegisterClicked with mismatched passwords sets mismatch error`() = runTest(testDispatcher) {
        val vm = buildViewModel()
        vm.fillForm(confirmPassword = "Different1!")
        vm.onIntent(RegisterIntent.RegisterClicked)
        assertEquals(AuthUiError.PASSWORDS_MISMATCH, vm.state.value.confirmPasswordError)
    }

    @Test
    fun `RegisterClicked without accepting terms sets terms required error`() = runTest(testDispatcher) {
        val vm = buildViewModel()
        vm.fillForm(acceptTerms = false)
        vm.onIntent(RegisterIntent.RegisterClicked)
        assertEquals(AuthUiError.TERMS_REQUIRED, vm.state.value.termsError)
    }

    @Test
    fun `RegisterClicked with all valid inputs emits NavigateToHome`() = runTest(testDispatcher) {
        val repo = FakeAuthRepository()
        val vm = buildViewModel(repo)
        val effects = mutableListOf<RegisterEffect>()
        val collector = launch { vm.effect.collect { effects.add(it) } }

        vm.fillForm(fullName = "  Hussein Al-Sayed ")
        vm.onIntent(RegisterIntent.RegisterClicked)

        assertEquals(true, vm.state.value.isLoading)
        advanceUntilIdle()
        assertEquals(false, vm.state.value.isLoading)
        assertEquals(RegisterEffect.NavigateToHome, effects.firstOrNull())
        assertEquals("Hussein Al-Sayed", repo.lastRegisterFullName)
        collector.cancel()
    }

    // ── Backend failures ───────────────────────────────────────────────────────

    @Test
    fun `unknown teacher shows teacher not found on the teacher ID field`() = runTest(testDispatcher) {
        val vm = buildViewModel(FakeAuthRepository(brandingResult = AuthResult.Failure(AuthError.TeacherNotFound)))
        vm.fillForm()
        vm.onIntent(RegisterIntent.RegisterClicked)
        advanceUntilIdle()
        assertEquals(AuthUiError.TEACHER_NOT_FOUND, vm.state.value.teacherIdError)
    }

    @Test
    fun `backend password validation maps to password too short`() = runTest(testDispatcher) {
        val repo = FakeAuthRepository(
            registerResult = AuthResult.Failure(AuthError.Validation(AuthField.PASSWORD, "password: too short")),
        )
        val vm = buildViewModel(repo)
        vm.fillForm()
        vm.onIntent(RegisterIntent.RegisterClicked)
        advanceUntilIdle()
        assertEquals(AuthUiError.PASSWORD_TOO_SHORT, vm.state.value.passwordError)
    }

    @Test
    fun `duplicate email shows email already used banner`() = runTest(testDispatcher) {
        val vm = buildViewModel(FakeAuthRepository(registerResult = AuthResult.Failure(AuthError.EmailAlreadyUsed)))
        vm.fillForm()
        vm.onIntent(RegisterIntent.RegisterClicked)
        advanceUntilIdle()
        assertEquals(AuthUiError.EMAIL_ALREADY_USED, vm.state.value.generalError)
    }

    // ── SignInClicked effect ───────────────────────────────────────────────────

    @Test
    fun `SignInClicked emits NavigateToSignIn`() = runTest(testDispatcher) {
        val vm = buildViewModel()
        val effects = mutableListOf<RegisterEffect>()
        val collector = launch { vm.effect.collect { effects.add(it) } }

        vm.onIntent(RegisterIntent.SignInClicked)
        advanceTimeBy(100)

        assertEquals(RegisterEffect.NavigateToSignIn, effects.firstOrNull())
        collector.cancel()
    }

    private companion object {
        const val TEACHER_ID = "3f2b8c1e-1234-4abc-9def-0123456789ab"
    }
}
