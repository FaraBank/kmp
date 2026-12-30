package no1.farabank.di

import no1.farabank.modules.authenticate.JvmAuthenticationService
import no1.farabank.modules.authentication.AuthenticationContract
import no1.farabank.settings.KeyValueStore
import no1.farabank.settings.PreferencesStore
import org.koin.core.module.Module
import org.koin.dsl.module

actual fun targetModule(): Module = module {
    single<KeyValueStore> { PreferencesStore() }
    single { DatabaseDriverFactory() }
    single<AuthenticationContract> { JvmAuthenticationService() }
}
