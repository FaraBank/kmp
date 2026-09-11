package farayan.farabank.di

import farayan.farabank.modules.auth.AndroidAuthenticationContract
import farayan.farabank.modules.auth.AndroidAuthenticationService
import farayan.farabank.modules.authentication.AuthenticationContract
import org.koin.core.module.Module
import org.koin.dsl.module

fun appModule(): Module = module {
    single<AuthenticationContract> { AndroidAuthenticationService(get()) }
    single<AndroidAuthenticationContract> { AndroidAuthenticationService(get()) }
}