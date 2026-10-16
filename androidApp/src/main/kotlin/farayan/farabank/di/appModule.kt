package no1.farabank.di

import no1.farabank.modules.auth.AndroidAuthenticationContract
import no1.farabank.modules.auth.AndroidAuthenticationService
import no1.farabank.modules.authentication.AuthenticationContract
import org.koin.core.module.Module
import org.koin.dsl.module

fun appModule(): Module = module {
    single<AuthenticationContract> { AndroidAuthenticationService(get()) }
    single<AndroidAuthenticationContract> { AndroidAuthenticationService(get()) }
}