package com.hussein.jana.feature.home.di

import com.hussein.jana.core.navigation.FeatureEntryProvider
import com.hussein.jana.feature.home.HomeEntryProvider
import com.hussein.jana.feature.home.HomeViewModel
import com.hussein.jana.feature.home.activeteacher.di.activeTeacherModule
import com.hussein.jana.feature.home.credits.di.creditsModule
import com.hussein.jana.feature.home.tabs.courses.di.coursesModule
import com.hussein.jana.feature.home.tabs.janaai.AiChatViewModel
import com.hussein.jana.feature.home.tabs.live.di.liveLessonsModule
import com.hussein.jana.feature.home.tabs.profile.di.profileModule
import com.hussein.jana.feature.home.tabs.teacher.di.teacherModule
import org.koin.core.module.dsl.viewModel
import org.koin.core.qualifier.named
import org.koin.dsl.module

val homeModule = module {
    includes(activeTeacherModule, creditsModule, liveLessonsModule, coursesModule, teacherModule, profileModule)
    viewModel { HomeViewModel(get(), get()) }
    viewModel { AiChatViewModel() }
    single<FeatureEntryProvider>(named("HomeEntryProvider")) { HomeEntryProvider() }
}
