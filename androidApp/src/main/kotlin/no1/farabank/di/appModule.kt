package no1.farabank.di

import no1.farabank.modules.authenticate.AndroidAuthenticationContract
import no1.farabank.modules.authenticate.AndroidAuthenticationService
import no1.farabank.modules.authentication.AuthenticationContract
import org.koin.core.module.Module
import org.koin.dsl.binds
import org.koin.dsl.module

fun appModule(): Module = module {
    // One instance, so a problem found by the login callback reaches the login page.
    single { AndroidAuthenticationService(get(), get()) } binds arrayOf(AuthenticationContract::class, AndroidAuthenticationContract::class)
}