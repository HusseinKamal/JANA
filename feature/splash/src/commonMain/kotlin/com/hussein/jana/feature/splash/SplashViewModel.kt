package com.hussein.jana.feature.splash

import androidx.lifecycle.viewModelScope
import com.hussein.jana.core.common.mvi.BaseMviViewModel
import com.hussein.jana.core.datastore.TokenRepository
import com.hussein.jana.core.network.SessionFreshness
import com.hussein.jana.core.network.TokenRefresher
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

class SplashViewModel(
    private val tokenRepository: TokenRepository,
    private val tokenRefresher: TokenRefresher,
) : BaseMviViewModel<SplashUiState, SplashIntent, SplashEffect>(SplashUiState()) {

    /**
     * Guards against double-navigation: once any navigation effect is sent
     * (auto-redirect OR a user tap), all subsequent attempts are ignored.
     * This prevents a race where a logged-in user taps "Get Started" just
     * before the 2 s timer fires, which would otherwise emit two effects.
     */
    private var navigated = false

    init {
        // Known right away (no waiting for the timer), so the Sign In link never flashes for a
        // returning student.
        setState { copy(isLoggedIn = tokenRepository.isLoggedIn()) }
        viewModelScope.launch {
            // Refresh an expired access token while the splash is shown, so the first screen's
            // calls start with a valid token. Offline or a server error keeps the saved session.
            val freshness = async {
                withTimeoutOrNull(REFRESH_TIMEOUT) { tokenRefresher.ensureFresh() }
            }
            delay(2_000.milliseconds)
            if (freshness.await() == SessionFreshness.EXPIRED) {
                // The server rejected the refresh token. The app root has already been told the
                // session expired and is opening Login with the "session expired" message.
                setState { copy(isCheckingSession = false) }
                return@launch
            }
            val isLoggedIn = tokenRepository.isLoggedIn()
            setState { copy(isCheckingSession = false) }
            if (isLoggedIn) {
                navigateOnce(SplashEffect.NavigateToHome)
            } else {
                navigateOnce(SplashEffect.NavigateToSignIn)
            }
        }
    }

    override fun onIntent(intent: SplashIntent) {
        when (intent) {
            SplashIntent.GetStartedClicked -> navigateOnce(SplashEffect.NavigateToAuth)
            SplashIntent.SignInClicked     -> navigateOnce(SplashEffect.NavigateToSignIn)
        }
    }

    private fun navigateOnce(effect: SplashEffect) {
        if (navigated) return
        navigated = true
        sendEffect(effect)
    }
}

/** Longest the splash waits for the launch-time token refresh before showing the app. */
private val REFRESH_TIMEOUT = 6.seconds
