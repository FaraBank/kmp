package no1.farabank.di

import no1.farabank.settings.KeyValueStore
import no1.farabank.settings.SharedPreferencesStore
import org.koin.core.module.Module
import org.koin.dsl.module

actual fun targetModule(): Module = module {
    single<KeyValueStore> { SharedPreferencesStore(get()) }
    single {
        DatabaseDriverFactory(get())
    }
}