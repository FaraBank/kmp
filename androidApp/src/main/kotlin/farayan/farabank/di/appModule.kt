package farayan.farabank.di

import farayan.farabank.modules.auth.AndroidKeycloakAuth
import farayan.farabank.modules.authentication.KeycloakAuth
import org.koin.android.ext.android.get
import org.koin.core.module.Module
import org.koin.dsl.module

fun appModule(): Module = module {
    single<KeycloakAuth> { AndroidKeycloakAuth(get()) }
}