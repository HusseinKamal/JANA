package com.hussein.jana.feature.home.credits.di

import com.hussein.jana.feature.home.credits.data.remote.CreditsApi
import com.hussein.jana.feature.home.credits.data.repository.CreditsRepositoryImpl
import com.hussein.jana.feature.home.credits.domain.repository.CreditsRepository
import com.hussein.jana.feature.home.credits.domain.usecase.GetStudentCreditsUseCase
import com.hussein.jana.feature.home.topbar.TopBarUserStore
import com.hussein.jana.feature.home.topbar.data.remote.StudentProfileApi
import com.hussein.jana.feature.home.topbar.data.repository.StudentIdentityRepositoryImpl
import com.hussein.jana.feature.home.topbar.domain.repository.StudentIdentityRepository
import com.hussein.jana.feature.home.topbar.domain.usecase.GetStudentIdentityUseCase
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.bind
import org.koin.dsl.module

val creditsModule = module {
    singleOf(::CreditsApi)
    singleOf(::StudentProfileApi)
    singleOf(::StudentIdentityRepositoryImpl) bind StudentIdentityRepository::class
    factoryOf(::GetStudentIdentityUseCase)
    single { TopBarUserStore(get(), get(), get()) }
    singleOf(::CreditsRepositoryImpl) bind CreditsRepository::class
    factoryOf(::GetStudentCreditsUseCase)
}
