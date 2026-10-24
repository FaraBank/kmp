package no1.farabank.di

import no1.farabank.modules.authenticate.JsAuthenticationContract
import no1.farabank.modules.authenticate.JsAuthenticationService
import no1.farabank.modules.authentication.AuthenticationContract
import org.koin.core.module.Module
import org.koin.dsl.module

actual fun targetModule(): Module = module {
    single {
        DatabaseDriverFactory()
    }
    single<AuthenticationContract> { JsAuthenticationService() }
    single<JsAuthenticationContract> { JsAuthenticationService() }
}
