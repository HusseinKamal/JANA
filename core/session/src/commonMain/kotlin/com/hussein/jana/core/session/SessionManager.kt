package com.hussein.jana.core.session

import com.hussein.jana.core.datastore.AppPreferences
import com.hussein.jana.core.datastore.SecureStorage
import com.hussein.jana.core.datastore.TokenRepository
import com.hussein.jana.core.session.model.SessionAccount
import com.hussein.jana.core.session.model.SessionUser
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/**
 * Owns the signed-in session. Each account is stored as an encrypted record so several
 * teacher-platform accounts can coexist; one of them is active and mirrored into
 * [TokenRepository], which the HTTP client and splash read.
 */
interface SessionManager {
    val activeSession: StateFlow<SessionAccount?>

    /** Emits when the server rejects the refresh token and the user must sign in again. */
    val sessionExpired: SharedFlow<Unit>

    suspend fun restore()
    suspend fun saveSession(account: SessionAccount)
    suspend fun updateTokens(accessToken: String, refreshToken: String)

    /**
     * Replaces the cached user (name, photo) of the active account, for example after the profile
     * was refreshed from the API. Does nothing when no account is active or nothing changed.
     */
    suspend fun updateUser(user: SessionUser)
    suspend fun clearActiveSession()
    fun notifySessionExpired()
    suspend fun lastTeacherId(): String?
    suspend fun setLastTeacherId(teacherId: String)
}

private const val ACCOUNT_KEY_PREFIX = "account."
private const val ACCOUNTS_INDEX_KEY = "accounts.index"

class SessionManagerImpl(
    private val secureStorage: SecureStorage,
    private val tokenRepository: TokenRepository,
    private val preferences: AppPreferences,
    scope: CoroutineScope,
) : SessionManager {

    private val mutex = Mutex()
    private val json = Json { ignoreUnknownKeys = true }

    private val _activeSession = MutableStateFlow<SessionAccount?>(null)
    override val activeSession: StateFlow<SessionAccount?> = _activeSession.asStateFlow()

    private val _sessionExpired = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    override val sessionExpired: SharedFlow<Unit> = _sessionExpired.asSharedFlow()

    init {
        scope.launch { restore() }
    }

    override suspend fun restore() = mutex.withLock {
        val activeId = preferences.activeAccountId.first()
        val account = activeId?.let(::readAccount)
        if (activeId != null && account == null) {
            // Record missing or unreadable: drop the dangling pointer.
            preferences.setActiveAccountId(null)
        }
        account?.let(::mirrorToTokenRepository)
        _activeSession.value = account
    }

    override suspend fun saveSession(account: SessionAccount) = mutex.withLock {
        writeAccount(account)
        val index = readIndex()
        if (account.accountId !in index) writeIndex(index + account.accountId)
        preferences.setActiveAccountId(account.accountId)
        mirrorToTokenRepository(account)
        _activeSession.value = account
    }

    override suspend fun updateTokens(accessToken: String, refreshToken: String) = mutex.withLock {
        tokenRepository.saveTokens(accessToken, refreshToken)
        val updated = _activeSession.value
            ?.copy(accessToken = accessToken, refreshToken = refreshToken)
            ?: return@withLock
        writeAccount(updated)
        _activeSession.value = updated
    }

    override suspend fun updateUser(user: SessionUser) = mutex.withLock {
        val current = _activeSession.value ?: return@withLock
        if (current.user == user) return@withLock
        val updated = current.copy(user = user)
        writeAccount(updated)
        _activeSession.value = updated
    }

    override suspend fun clearActiveSession() = mutex.withLock {
        val activeId = _activeSession.value?.accountId ?: preferences.activeAccountId.first()
        if (activeId != null) {
            secureStorage.remove(accountKey(activeId))
            writeIndex(readIndex() - activeId)
        }
        preferences.setActiveAccountId(null)
        tokenRepository.clearSession()
        _activeSession.value = null
    }

    override fun notifySessionExpired() {
        _sessionExpired.tryEmit(Unit)
    }

    override suspend fun lastTeacherId(): String? = preferences.lastTeacherId.first()

    override suspend fun setLastTeacherId(teacherId: String) {
        preferences.setLastTeacherId(teacherId)
    }

    private fun mirrorToTokenRepository(account: SessionAccount) {
        tokenRepository.saveTokens(account.accessToken, account.refreshToken)
        tokenRepository.saveUserId(account.user.id)
    }

    private fun accountKey(accountId: String) = "$ACCOUNT_KEY_PREFIX$accountId"

    private fun readAccount(accountId: String): SessionAccount? =
        secureStorage.getString(accountKey(accountId))?.let { raw ->
            runCatching { json.decodeFromString<SessionAccount>(raw) }.getOrNull()
        }

    private fun writeAccount(account: SessionAccount) {
        secureStorage.putString(accountKey(account.accountId), json.encodeToString(account))
    }

    private fun readIndex(): List<String> =
        secureStorage.getString(ACCOUNTS_INDEX_KEY)?.let { raw ->
            runCatching { json.decodeFromString<List<String>>(raw) }.getOrNull()
        } ?: emptyList()

    private fun writeIndex(ids: List<String>) {
        secureStorage.putString(ACCOUNTS_INDEX_KEY, json.encodeToString(ids))
    }
}
