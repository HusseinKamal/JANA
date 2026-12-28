package com.hussein.jana.feature.home.credits.di

import com.hussein.jana.feature.home.credits.data.remote.CreditsApi
import com.hussein.jana.feature.home.credits.data.repository.CreditsRepositoryImpl
import com.hussein.jana.feature.home.credits.domain.repository.CreditsRepository
import com.hussein.jana.feature.home.credits.domain.usecase.GetStudentCreditsUseCase
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.bind
import org.koin.dsl.module

val creditsModule = module {
    singleOf(::CreditsApi)
    singleOf(::CreditsRepositoryImpl) bind CreditsRepository::class
    factoryOf(::GetStudentCreditsUseCase)
}
