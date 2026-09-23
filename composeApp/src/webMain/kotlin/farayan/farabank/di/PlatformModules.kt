package farayan.farabank.di

import farayan.farabank.modules.auth.JsAuthenticationContract
import farayan.farabank.modules.auth.JsAuthenticationService
import farayan.farabank.modules.authentication.AuthenticationContract
import org.koin.core.module.Module
import org.koin.dsl.module

actual fun targetModule(): Module = module {
    single {
        DatabaseDriverFactory()
    }
    single<AuthenticationContract> { JsAuthenticationService() }
    single<JsAuthenticationContract> { JsAuthenticationService() }
}
