package com.hussein.jana.feature.home.topbar

import com.hussein.jana.core.designsystem.TopBarUser
import com.hussein.jana.core.session.SessionManager
import com.hussein.jana.core.session.model.SessionAccount
import com.hussein.jana.feature.home.credits.domain.usecase.GetStudentCreditsUseCase
import com.hussein.jana.feature.home.tabs.live.data.mapper.resolveUrl
import com.hussein.jana.feature.home.tabs.live.domain.LessonChanges
import com.hussein.jana.feature.home.topbar.domain.usecase.GetStudentIdentityUseCase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * The signed-in student's top-bar data (name/initials, photo, credits), shared by the whole app.
 *
 * - **Cache first:** the name and photo come from the active session, which is saved on the
 *   device at login. They show at once, also offline, and follow account switches and logout.
 * - **API refresh:** whenever the active account changes (and on [refresh]) the student's profile
 *   is loaded from `GET /students/me` and written back to the saved session, so the next start
 *   already shows the fresh name and photo. If that call fails, the cached values stay.
 * - **Credits** come from `GET /subscriptions/me`. Credits that belong to another account are
 *   never shown.
 */
class TopBarUserStore(
    private val sessionManager: SessionManager,
    private val getStudentCredits: GetStudentCreditsUseCase,
    private val getStudentIdentity: GetStudentIdentityUseCase,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    /** The account the credits belong to, and the credits (null = none / not loaded). */
    private val credits = MutableStateFlow<Pair<String, Int?>?>(null)

    val user: StateFlow<TopBarUser> = combine(sessionManager.activeSession, credits) { account, loaded ->
        account.toTopBarUser(creditsOf = loaded)
    }.stateIn(scope, SharingStarted.Eagerly, TopBarUser())

    init {
        // A cancelled booking refunds one credit on the backend: reload the credits badge.
        scope.launch {
            LessonChanges.changed.collect {
                sessionManager.activeSession.value?.accountId?.let { loadCredits(it) }
            }
        }
        scope.launch {
            sessionManager.activeSession
                .map { it?.accountId }
                .distinctUntilChanged()
                .collect { accountId -> if (accountId != null) loadAll(accountId) }
        }
    }

    /** Reloads the credits and the profile of the active account. */
    fun refresh() {
        val accountId = sessionManager.activeSession.value?.accountId ?: return
        loadAll(accountId)
    }

    private fun loadAll(accountId: String) {
        scope.launch { loadCredits(accountId) }
        scope.launch { refreshProfile(accountId) }
    }

    private suspend fun loadCredits(accountId: String) {
        getStudentCredits().onSuccess { loaded ->
            // Only an ACTIVE subscription shows a badge.
            val remaining = loaded?.takeIf { it.isActive }?.remaining
            if (sessionManager.activeSession.value?.accountId == accountId) {
                credits.value = accountId to remaining
            }
        }
    }

    /** Writes the API's name and photo into the saved session; failures keep the cached values. */
    private suspend fun refreshProfile(accountId: String) {
        getStudentIdentity().onSuccess { identity ->
            val session = sessionManager.activeSession.value ?: return@onSuccess
            if (session.accountId != accountId) return@onSuccess
            sessionManager.updateUser(
                session.user.copy(
                    fullName = identity.name ?: session.user.fullName,
                    // The server is the source of truth for the photo, including "no photo".
                    avatarUrl = identity.avatarUrl,
                ),
            )
        }
    }
}

private fun SessionAccount?.toTopBarUser(creditsOf: Pair<String, Int?>?): TopBarUser {
    if (this == null) return TopBarUser()
    val name = user.fullName?.takeIf { it.isNotBlank() } ?: user.email.substringBefore('@')
    return TopBarUser(
        displayName = name,
        avatarUrl = user.avatarUrl?.takeIf { it.isNotBlank() }?.let(::resolveUrl),
        credits = creditsOf?.takeIf { (accountId, _) -> accountId == this.accountId }?.second,
    )
}
