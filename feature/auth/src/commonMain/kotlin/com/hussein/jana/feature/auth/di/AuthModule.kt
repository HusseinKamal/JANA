package com.hussein.jana.feature.auth.di

import com.hussein.jana.core.navigation.FeatureEntryProvider
import com.hussein.jana.feature.auth.AuthEntryProvider
import com.hussein.jana.feature.auth.AuthViewModel
import com.hussein.jana.feature.auth.data.repository.AuthRepositoryImpl
import com.hussein.jana.feature.auth.domain.repository.AuthRepository
import com.hussein.jana.feature.auth.forgotpassword.ForgotPasswordViewModel
import com.hussein.jana.feature.auth.otp.OtpVerificationViewModel
import com.hussein.jana.feature.auth.register.RegisterViewModel
import com.hussein.jana.feature.auth.resetpassword.ResetPasswordViewModel
import org.koin.core.module.dsl.singleOf
import org.koin.core.module.dsl.viewModel
import org.koin.core.qualifier.named
import org.koin.dsl.bind
import org.koin.dsl.module

val authModule = module {
    singleOf(::AuthRepositoryImpl) bind AuthRepository::class
    viewModel { AuthViewModel(authRepository = get()) }
    viewModel { RegisterViewModel(authRepository = get()) }
    viewModel { ForgotPasswordViewModel() }
    viewModel { (contact: String) -> OtpVerificationViewModel(contact = contact) }
    viewModel { (contact: String) -> ResetPasswordViewModel(contact = contact) }
    single<FeatureEntryProvider>(named("AuthEntryProvider")) { AuthEntryProvider() }
}
