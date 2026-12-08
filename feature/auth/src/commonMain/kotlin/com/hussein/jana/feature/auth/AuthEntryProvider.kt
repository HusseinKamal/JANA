package com.hussein.jana.feature.auth

import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import com.hussein.jana.core.navigation.AppNavigator
import com.hussein.jana.core.navigation.AuthRoute
import com.hussein.jana.core.navigation.FeatureEntryProvider
import com.hussein.jana.core.navigation.ForgotPasswordRoute
import com.hussein.jana.core.navigation.HomeRoute
import com.hussein.jana.core.navigation.OtpVerificationRoute
import com.hussein.jana.core.navigation.ResetPasswordRoute
import com.hussein.jana.feature.auth.forgotpassword.ForgotPasswordScreen
import com.hussein.jana.feature.auth.otp.OtpVerificationScreen
import com.hussein.jana.feature.auth.register.RegisterFlow
import com.hussein.jana.feature.auth.resetpassword.ResetPasswordScreen
import org.koin.compose.koinInject

class AuthEntryProvider : FeatureEntryProvider {
    override fun entryFor(key: NavKey): NavEntry<out NavKey>? = when (key) {
        is AuthRoute.Login -> NavEntry(key) {
            val navigator = koinInject<AppNavigator>()
            AuthFlow(
                showSessionExpired         = key.sessionExpired,
                onNavigateToHome           = { navigator.replaceAll(HomeRoute.Root()) },
                onNavigateToRegister       = { navigator.navigate(AuthRoute.Register) },
                onNavigateToForgotPassword = { navigator.navigate(ForgotPasswordRoute) },
                onNavigateBack             = { navigator.back() },
            )
        }
        is AuthRoute.Register -> NavEntry(key) {
            val navigator = koinInject<AppNavigator>()
            RegisterFlow(
                onNavigateToHome    = { navigator.replaceAll(HomeRoute.Root()) },
                onNavigateToSignIn  = { navigator.replaceAll(AuthRoute.Login()) },
                onNavigateBack      = { navigator.back() },
            )
        }
        is ForgotPasswordRoute -> NavEntry(key) {
            val navigator = koinInject<AppNavigator>()
            ForgotPasswordScreen(
                onNavigateToOtp = { contact -> navigator.navigate(OtpVerificationRoute(contact)) },
                onNavigateBack  = { navigator.back() },
            )
        }
        is OtpVerificationRoute -> NavEntry(key) {
            val navigator = koinInject<AppNavigator>()
            OtpVerificationScreen(
                contact                   = key.contact,
                onNavigateToResetPassword = { contact -> navigator.navigate(ResetPasswordRoute(contact)) },
                onNavigateBack            = { navigator.back() },
            )
        }
        is ResetPasswordRoute -> NavEntry(key) {
            val navigator = koinInject<AppNavigator>()
            ResetPasswordScreen(
                contact           = key.contact,
                onNavigateToLogin = { navigator.replaceAll(AuthRoute.Login()) },
                onNavigateBack    = { navigator.back() },
            )
        }
        else -> null
    }
}
