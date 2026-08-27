package farayan.farabank.di

import farayan.farabank.modules.authentication.TokenStorageContract
import farayan.farabank.modules.authentication.JsTokenStorage
import org.koin.core.module.Module
import org.koin.dsl.module

actual fun targetModule(): Module = module {
    single {
        DatabaseDriverFactory()
    }
    single<TokenStorageContract> {
        JsTokenStorage()
    }
}
