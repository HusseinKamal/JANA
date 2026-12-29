package com.hussein.jana.core.di

import com.hussein.jana.core.datastore.AppPreferences
import com.hussein.jana.core.datastore.SecureStorage
import com.hussein.jana.core.datastore.TokenRepository
import com.hussein.jana.core.datastore.createDataStore
import com.hussein.jana.core.database.createDatabase
import com.hussein.jana.core.navigation.AppNavigator
import com.hussein.jana.core.network.BearerTokenStore
import com.hussein.jana.core.network.TokenRefresher
import com.hussein.jana.core.network.createHttpClient
import com.hussein.jana.core.session.SessionManager
import com.hussein.jana.core.session.SessionManagerImpl
import com.hussein.jana.core.session.SessionTokenStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import org.koin.dsl.module

val coreModule = module {
    single { TokenRefresher(get()) }
    single { createHttpClient(get(), get()) }
    single { AppNavigator() }
    single { createDatabase() }
    single { createDataStore() }
    single { AppPreferences(get()) }
    single { SecureStorage() }
    single { TokenRepository(get()) }
    single<SessionManager> {
        SessionManagerImpl(get(), get(), get(), CoroutineScope(SupervisorJob() + Dispatchers.Default))
    }
    single<BearerTokenStore> { SessionTokenStore(get(), get()) }
}
