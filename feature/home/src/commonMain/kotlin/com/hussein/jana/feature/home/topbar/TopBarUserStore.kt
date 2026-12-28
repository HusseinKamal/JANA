package com.hussein.jana.feature.home.topbar

import com.hussein.jana.core.designsystem.TopBarUser
import com.hussein.jana.core.session.SessionManager
import com.hussein.jana.core.session.model.SessionAccount
import com.hussein.jana.feature.home.credits.domain.usecase.GetStudentCreditsUseCase
import com.hussein.jana.feature.home.tabs.live.data.mapper.resolveUrl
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
 * The signed-in student's top-bar data, shared by the whole app.
 *
 * - Name and photo come from the active session (the login response), so they are available at
 *   once and follow account switches and logout.
 * - Credits come from `GET /subscriptions/me`. They are reloaded whenever the active account
 *   changes, and on [refresh] (e.g. after a purchase). Credits that belong to another account are
 *   never shown.
 */
class TopBarUserStore(
    private val sessionManager: SessionManager,
    private val getStudentCredits: GetStudentCreditsUseCase,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    /** The account the credits belong to, and the credits (null = none / not loaded). */
    private val credits = MutableStateFlow<Pair<String, Int?>?>(null)

    val user: StateFlow<TopBarUser> = combine(sessionManager.activeSession, credits) { account, loaded ->
        account.toTopBarUser(creditsOf = loaded)
    }.stateIn(scope, SharingStarted.Eagerly, TopBarUser())

    init {
        scope.launch {
            sessionManager.activeSession
                .map { it?.accountId }
                .distinctUntilChanged()
                .collect { accountId -> if (accountId != null) loadCredits(accountId) }
        }
    }

    /** Reloads the credits of the active account. */
    fun refresh() {
        val accountId = sessionManager.activeSession.value?.accountId ?: return
        scope.launch { loadCredits(accountId) }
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
