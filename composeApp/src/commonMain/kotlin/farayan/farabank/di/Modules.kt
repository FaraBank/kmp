package farayan.farabank.di

import farayan.farabank.modules.authentication.SessionManagerContract
import farayan.farabank.data.BankAccountRepo
import farayan.farabank.data.InMemoryMuseumStorage
import farayan.farabank.data.KtorMuseumApi
import farayan.farabank.data.MuseumApi
import farayan.farabank.data.MuseumRepository
import farayan.farabank.data.MuseumStorage
import farayan.farabank.database.Database
import farayan.farabank.modules.authentication.SessionManagerService
import farayan.farabank.screens.detail.DetailViewModel
import farayan.farabank.screens.list.ListViewModel
import farayan.farabank.vm.AppViewModel
import io.ktor.client.HttpClient
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.http.ContentType
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json
import org.koin.core.context.startKoin
import org.koin.core.module.Module
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val commonModule: Module = module {
    single {
        val json = Json { ignoreUnknownKeys = true }
        HttpClient {
            install(ContentNegotiation) {
                // TODO Fix API so it serves application/json
                json(json, contentType = ContentType.Any)
            }
        }
    }

    single<MuseumApi> { KtorMuseumApi(get()) }
    single<MuseumStorage> { InMemoryMuseumStorage() }
    single {
        MuseumRepository(get(), get()).apply {
            initialize()
        }
    }
    factoryOf(::ListViewModel)
    factoryOf(::DetailViewModel)

    single<Database> { createDatabase(get<DatabaseDriverFactory>()) }
    single { get<Database>().bankAccountQueries }
    single { BankAccountRepo(get()) }
    single<SessionManagerContract> { SessionManagerService(get(), get()) }
    viewModel {
        AppViewModel(get())
    }
}

expect fun targetModule(): Module

@Suppress("unused")
fun initKoin() {
    startKoin {
        modules(
            commonModule,
            targetModule(),
        )
    }
}