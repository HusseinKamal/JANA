package com.hussein.jana.feature.home.tabs.live.di

import com.hussein.jana.feature.home.tabs.live.data.remote.LiveLessonApi
import com.hussein.jana.feature.home.tabs.live.data.repository.LiveLessonRepositoryImpl
import com.hussein.jana.feature.home.tabs.live.domain.repository.LiveLessonRepository
import com.hussein.jana.feature.home.tabs.live.domain.usecase.CancelBookingUseCase
import com.hussein.jana.feature.home.tabs.live.domain.usecase.GetLessonDetailsUseCase
import com.hussein.jana.feature.home.tabs.live.domain.usecase.GetLessonExamsUseCase
import com.hussein.jana.feature.home.tabs.live.domain.usecase.GetLessonFilesUseCase
import com.hussein.jana.feature.home.tabs.live.domain.usecase.GetPreviousLiveLessonsUseCase
import com.hussein.jana.feature.home.tabs.live.domain.usecase.GetPreviousLessonsSnapshotUseCase
import com.hussein.jana.feature.home.tabs.live.domain.usecase.GetUpcomingLiveLessonsUseCase
import com.hussein.jana.feature.home.tabs.live.domain.usecase.GetZoomJoinInfoUseCase
import com.hussein.jana.feature.home.tabs.live.domain.usecase.SyncCalendarUseCase
import com.hussein.jana.feature.home.tabs.live.presentation.detail.LessonDetailViewModel
import com.hussein.jana.feature.home.tabs.live.presentation.list.LiveLessonsViewModel
import com.hussein.jana.feature.home.tabs.live.presentation.preview.FilePreviewViewModel
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.singleOf
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.bind
import org.koin.dsl.module

val liveLessonsModule = module {
    singleOf(::LiveLessonApi)
    singleOf(::LiveLessonRepositoryImpl) bind LiveLessonRepository::class
    factoryOf(::GetUpcomingLiveLessonsUseCase)
    factoryOf(::GetPreviousLiveLessonsUseCase)
    factoryOf(::GetZoomJoinInfoUseCase)
    factoryOf(::GetPreviousLessonsSnapshotUseCase)
    factoryOf(::GetLessonDetailsUseCase)
    factoryOf(::GetLessonFilesUseCase)
    factoryOf(::GetLessonExamsUseCase)
    factoryOf(::SyncCalendarUseCase)
    factoryOf(::CancelBookingUseCase)
    viewModel { LiveLessonsViewModel(get(), get(), get(), get(), get(), get()) }
    viewModel { (lessonId: String, bookingId: String, isCancelled: Boolean) ->
        LessonDetailViewModel(lessonId, bookingId, isCancelled, get(), get(), get(), get())
    }
    viewModel { (title: String, url: String, fileType: String) ->
        FilePreviewViewModel(initialTitle = title, initialUrl = url, initialFileType = fileType)
    }
}
