package com.hussein.jana.feature.splash

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.hussein.jana.feature.splash.components.SplashContent
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun SplashFlow(
    onNavigateToHome: () -> Unit,
    onNavigateToAuth: () -> Unit,       // Get Started → registration / onboarding
    onNavigateToSignIn: () -> Unit,     // Sign In → returning-user login
) {
    val viewModel: SplashViewModel = koinViewModel()

    LaunchedEffect(Unit) {
        viewModel.effect.collect { effect ->
            when (effect) {
                SplashEffect.NavigateToHome    -> onNavigateToHome()
                SplashEffect.NavigateToAuth    -> onNavigateToAuth()
                SplashEffect.NavigateToSignIn  -> onNavigateToSignIn()
            }
        }
    }

    val state by viewModel.state.collectAsState()
    SplashScreen(
        onGetStarted = { viewModel.onIntent(SplashIntent.GetStartedClicked) },
        onSignIn = { viewModel.onIntent(SplashIntent.SignInClicked) },
        showSignIn = !state.isLoggedIn,
    )
}

@Composable
fun SplashScreen(
    onGetStarted: () -> Unit,
    onSignIn: () -> Unit,
    showSignIn: Boolean = true,
) {
    SplashContent(onGetStarted = onGetStarted, onSignIn = onSignIn, showSignIn = showSignIn)
}
