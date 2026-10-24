package no1.farabank.di

import no1.farabank.modules.authenticate.JvmAuthenticationService
import no1.farabank.modules.authentication.AuthenticationContract
import org.koin.core.module.Module
import org.koin.dsl.module

actual fun targetModule(): Module = module {
    single { DatabaseDriverFactory() }
    single<AuthenticationContract> { JvmAuthenticationService() }
}
