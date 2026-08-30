package farayan.farabank.di

import farayan.farabank.modules.authentication.TokenStorageContract
import farayan.farabank.impls.AndroidTokenStorage
import farayan.farabank.modules.authentication.KeycloakAuth
import org.koin.core.module.Module
import org.koin.dsl.module

actual fun targetModule(): Module = module {
    single {
        DatabaseDriverFactory(get())
    }
    single<TokenStorageContract> {
        AndroidTokenStorage(get())
    }
}