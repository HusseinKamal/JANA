package com.hussein.jana.feature.home

import androidx.lifecycle.viewModelScope
import com.hussein.jana.core.common.mvi.BaseMviViewModel
import com.hussein.jana.feature.home.activeteacher.domain.usecase.GetActiveTeacherUseCase
import com.hussein.jana.feature.home.credits.domain.usecase.GetStudentCreditsUseCase
import kotlinx.coroutines.launch

/**
 * Loads the teacher shown in the top bar. Until the call returns (or if it fails) the name and
 * subject stay empty and the title falls back to the plain app name. The backend has no gender
 * field, so [TeacherGender.UNKNOWN] is used and no honorific is shown.
 */
class HomeViewModel(
    private val getActiveTeacher: GetActiveTeacherUseCase,
    private val getStudentCredits: GetStudentCreditsUseCase,
) : BaseMviViewModel<HomeState, HomeIntent, HomeEffect>(HomeState()) {

    init {
        loadActiveTeacher()
        loadCredits()
    }

    override fun onIntent(intent: HomeIntent) {
        when (intent) {
            is HomeIntent.TabSelected -> setState { copy(selectedTab = intent.tab) }
        }
    }

    /** Shows the remaining credits of an ACTIVE subscription; otherwise the badge stays hidden. */
    private fun loadCredits() {
        viewModelScope.launch {
            getStudentCredits().onSuccess { credits ->
                setState { copy(credits = credits?.takeIf { it.isActive }?.remaining) }
            }
        }
    }

    private fun loadActiveTeacher() {
        viewModelScope.launch {
            getActiveTeacher().onSuccess { teacher ->
                setState {
                    copy(
                        teacherName = teacher.displayName,
                        teacherSubject = teacher.subject,
                        teacherGender = TeacherGender.UNKNOWN,
                    )
                }
            }
        }
    }
}
