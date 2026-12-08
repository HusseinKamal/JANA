package com.hussein.jana.feature.auth

import com.hussein.jana.feature.auth.domain.model.AuthError
import com.hussein.jana.feature.auth.domain.model.AuthResult
import com.hussein.jana.feature.auth.domain.usecase.GetLastTeacherIdUseCase
import com.hussein.jana.feature.auth.domain.usecase.LoginUseCase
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

/**
 * Unit tests for [AuthViewModel] — student login only.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class AuthViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @BeforeTest
    fun setup() {
        Dispatchers.setMain(testDispatcher)
    }

    @AfterTest
    fun teardown() {
        Dispatchers.resetMain()
    }

    private fun buildViewModel(fakeRepo: FakeAuthRepository = FakeAuthRepository()) = AuthViewModel(
        login = LoginUseCase(ValidateTeacherUseCase(fakeRepo), fakeRepo),
        getLastTeacherId = GetLastTeacherIdUseCase(fakeRepo),
    )

    private fun AuthViewModel.fillValidForm(password: String = "pass1234") {
        onIntent(LoginIntent.TeacherIdChanged(TEACHER_ID))
        onIntent(LoginIntent.EmailChanged("student@test.com"))
        onIntent(LoginIntent.PasswordChanged(password))
    }

    // ── Field changes ──────────────────────────────────────────────────────────

    @Test
    fun `EmailChanged updates email in state`() = runTest(testDispatcher) {
        val vm = buildViewModel()
        vm.onIntent(LoginIntent.EmailChanged("user@example.com"))
        assertEquals("user@example.com", vm.state.value.email)
    }

    @Test
    fun `PasswordChanged updates password in state`() = runTest(testDispatcher) {
        val vm = buildViewModel()
        vm.onIntent(LoginIntent.PasswordChanged("secret123"))
        assertEquals("secret123", vm.state.value.password)
    }

    @Test
    fun `TeacherIdChanged updates teacherId in state`() = runTest(testDispatcher) {
        val vm = buildViewModel()
        vm.onIntent(LoginIntent.TeacherIdChanged(TEACHER_ID))
        assertEquals(TEACHER_ID, vm.state.value.teacherId)
    }

    @Test
    fun `last teacher ID is prefilled on start`() = runTest(testDispatcher) {
        val vm = buildViewModel(FakeAuthRepository(storedLastTeacherId = TEACHER_ID))
        advanceUntilIdle()
        assertEquals(TEACHER_ID, vm.state.value.teacherId)
    }

    // ── Toggles ────────────────────────────────────────────────────────────────

    @Test
    fun `TogglePasswordVisibility flips isPasswordVisible`() = runTest(testDispatcher) {
        val vm = buildViewModel()
        assertEquals(false, vm.state.value.isPasswordVisible)
        vm.onIntent(LoginIntent.TogglePasswordVisibility)
        assertEquals(true, vm.state.value.isPasswordVisible)
        vm.onIntent(LoginIntent.TogglePasswordVisibility)
        assertEquals(false, vm.state.value.isPasswordVisible)
    }

    @Test
    fun `ToggleRememberDevice flips rememberDevice`() = runTest(testDispatcher) {
        val vm = buildViewModel()
        assertEquals(false, vm.state.value.rememberDevice)
        vm.onIntent(LoginIntent.ToggleRememberDevice)
        assertEquals(true, vm.state.value.rememberDevice)
    }

    // ── Sign-in validation ─────────────────────────────────────────────────────

    @Test
    fun `SignInClicked with blank teacherId sets teacher ID required error`() = runTest(testDispatcher) {
        val vm = buildViewModel()
        vm.onIntent(LoginIntent.EmailChanged("user@test.com"))
        vm.onIntent(LoginIntent.PasswordChanged("pass1234"))
        vm.onIntent(LoginIntent.SignInClicked)
        assertEquals(AuthUiError.TEACHER_ID_REQUIRED, vm.state.value.teacherIdError)
        assertEquals(false, vm.state.value.isLoading)
    }

    @Test
    fun `SignInClicked with blank email sets email required error`() = runTest(testDispatcher) {
        val vm = buildViewModel()
        vm.onIntent(LoginIntent.TeacherIdChanged(TEACHER_ID))
        vm.onIntent(LoginIntent.PasswordChanged("pass1234"))
        vm.onIntent(LoginIntent.SignInClicked)
        assertEquals(AuthUiError.EMAIL_REQUIRED, vm.state.value.emailError)
        assertEquals(false, vm.state.value.isLoading)
    }

    @Test
    fun `SignInClicked with blank password sets password required error`() = runTest(testDispatcher) {
        val vm = buildViewModel()
        vm.onIntent(LoginIntent.TeacherIdChanged(TEACHER_ID))
        vm.onIntent(LoginIntent.EmailChanged("user@test.com"))
        vm.onIntent(LoginIntent.SignInClicked)
        assertEquals(AuthUiError.PASSWORD_REQUIRED, vm.state.value.passwordError)
        assertEquals(false, vm.state.value.isLoading)
    }

    @Test
    fun `SignInClicked with malformed teacherId and email sets typed errors without network call`() =
        runTest(testDispatcher) {
            val repo = FakeAuthRepository()
            val vm = buildViewModel(repo)
            vm.onIntent(LoginIntent.TeacherIdChanged("ahmed_edu"))
            vm.onIntent(LoginIntent.EmailChanged("not-an-email"))
            vm.onIntent(LoginIntent.PasswordChanged("pass1234"))
            vm.onIntent(LoginIntent.SignInClicked)
            advanceUntilIdle()
            assertEquals(AuthUiError.TEACHER_ID_INVALID, vm.state.value.teacherIdError)
            assertEquals(AuthUiError.EMAIL_INVALID, vm.state.value.emailError)
            assertEquals(0, repo.brandingCalls)
        }

    @Test
    fun `SignInClicked with valid credentials emits NavigateToHome`() = runTest(testDispatcher) {
        val vm = buildViewModel()
        val effects = mutableListOf<LoginEffect>()
        val collector = launch { vm.effect.collect { effects.add(it) } }

        vm.fillValidForm()
        vm.onIntent(LoginIntent.SignInClicked)

        assertEquals(true, vm.state.value.isLoading)
        advanceUntilIdle()
        assertEquals(false, vm.state.value.isLoading)
        assertEquals(LoginEffect.NavigateToHome, effects.firstOrNull())
        collector.cancel()
    }

    @Test
    fun `SignInClicked clears previous error`() = runTest(testDispatcher) {
        val vm = buildViewModel()
        vm.onIntent(LoginIntent.SignInClicked)                   // sets teacher ID error
        assertEquals(AuthUiError.TEACHER_ID_REQUIRED, vm.state.value.teacherIdError)
        vm.fillValidForm(password = "p")
        vm.onIntent(LoginIntent.SignInClicked)
        assertNull(vm.state.value.teacherIdError)
        assertNull(vm.state.value.generalError)
    }

    // ── Backend failures ───────────────────────────────────────────────────────

    @Test
    fun `unknown teacher shows teacher not found on the teacher ID field`() = runTest(testDispatcher) {
        val repo = FakeAuthRepository(brandingResult = AuthResult.Failure(AuthError.TeacherNotFound))
        val vm = buildViewModel(repo)
        vm.fillValidForm()
        vm.onIntent(LoginIntent.SignInClicked)
        advanceUntilIdle()
        assertEquals(AuthUiError.TEACHER_NOT_FOUND, vm.state.value.teacherIdError)
        assertNull(repo.lastLoginEmail)
    }

    @Test
    fun `wrong credentials show invalid credentials banner`() = runTest(testDispatcher) {
        val repo = FakeAuthRepository(loginResult = AuthResult.Failure(AuthError.InvalidCredentials))
        val vm = buildViewModel(repo)
        vm.fillValidForm()
        vm.onIntent(LoginIntent.SignInClicked)
        advanceUntilIdle()
        assertEquals(AuthUiError.INVALID_CREDENTIALS, vm.state.value.generalError)
        assertEquals(false, vm.state.value.isLoading)
    }

    @Test
    fun `network failure shows cannot reach server`() = runTest(testDispatcher) {
        val repo = FakeAuthRepository(brandingResult = AuthResult.Failure(AuthError.Network))
        val vm = buildViewModel(repo)
        vm.fillValidForm()
        vm.onIntent(LoginIntent.SignInClicked)
        advanceUntilIdle()
        assertEquals(AuthUiError.CANNOT_REACH_SERVER, vm.state.value.generalError)
    }

    @Test
    fun `ShowSessionExpired shows session expired banner`() = runTest(testDispatcher) {
        val vm = buildViewModel()
        vm.onIntent(LoginIntent.ShowSessionExpired)
        assertEquals(AuthUiError.SESSION_EXPIRED, vm.state.value.generalError)
    }

    // ── Social / nav effects ───────────────────────────────────────────────────

    @Test
    fun `GoogleSignInClicked emits ShowMessage with coming-soon message`() =
        runTest(testDispatcher) {
            val vm = buildViewModel()
            val effects = mutableListOf<LoginEffect>()
            val collector = launch { vm.effect.collect { effects.add(it) } }

            vm.onIntent(LoginIntent.GoogleSignInClicked)
            advanceTimeBy(100)

            assertEquals(LoginEffect.ShowMessage(AuthUiMessage.GOOGLE_COMING_SOON), effects.firstOrNull())
            collector.cancel()
        }

    @Test
    fun `FacebookSignInClicked emits ShowMessage with coming-soon message`() =
        runTest(testDispatcher) {
            val vm = buildViewModel()
            val effects = mutableListOf<LoginEffect>()
            val collector = launch { vm.effect.collect { effects.add(it) } }

            vm.onIntent(LoginIntent.FacebookSignInClicked)
            advanceTimeBy(100)

            assertEquals(LoginEffect.ShowMessage(AuthUiMessage.FACEBOOK_COMING_SOON), effects.firstOrNull())
            collector.cancel()
        }

    @Test
    fun `ForgotPasswordClicked emits NavigateToForgotPassword`() = runTest(testDispatcher) {
        val vm = buildViewModel()
        val effects = mutableListOf<LoginEffect>()
        val collector = launch { vm.effect.collect { effects.add(it) } }

        vm.onIntent(LoginIntent.ForgotPasswordClicked)
        advanceTimeBy(100)

        assertEquals(LoginEffect.NavigateToForgotPassword, effects.firstOrNull())
        collector.cancel()
    }

    @Test
    fun `RegisterClicked emits NavigateToRegister`() = runTest(testDispatcher) {
        val vm = buildViewModel()
        val effects = mutableListOf<LoginEffect>()
        val collector = launch { vm.effect.collect { effects.add(it) } }

        vm.onIntent(LoginIntent.RegisterClicked)
        advanceTimeBy(100)

        assertEquals(LoginEffect.NavigateToRegister, effects.firstOrNull())
        collector.cancel()
    }

    private companion object {
        const val TEACHER_ID = "3f2b8c1e-1234-4abc-9def-0123456789ab"
    }
}
