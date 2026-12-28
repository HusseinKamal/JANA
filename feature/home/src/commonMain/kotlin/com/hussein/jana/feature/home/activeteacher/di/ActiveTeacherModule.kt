package com.hussein.jana.feature.home.activeteacher.di

import com.hussein.jana.feature.home.activeteacher.data.remote.ActiveTeacherApi
import com.hussein.jana.feature.home.activeteacher.data.repository.ActiveTeacherRepositoryImpl
import com.hussein.jana.feature.home.activeteacher.domain.repository.ActiveTeacherRepository
import com.hussein.jana.feature.home.activeteacher.domain.usecase.GetActiveTeacherUseCase
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.bind
import org.koin.dsl.module

val activeTeacherModule = module {
    singleOf(::ActiveTeacherApi)
    singleOf(::ActiveTeacherRepositoryImpl) bind ActiveTeacherRepository::class
    factoryOf(::GetActiveTeacherUseCase)
}
