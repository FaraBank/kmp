package no1.farabank.di

import no1.farabank.modules.bankenterprise.BankEnterpriseService
import no1.farabank.data.BankAccountRepo
import no1.farabank.modules.bankenterprise.BankEnterpriseContract
import no1.farabank.data.InMemoryMuseumStorage
import no1.farabank.data.KtorMuseumApi
import no1.farabank.data.MuseumApi
import no1.farabank.data.MuseumRepository
import no1.farabank.data.MuseumStorage
import no1.farabank.database.Database
import no1.farabank.modules.bankaccount.form.BankAccountFormViewModel
import no1.farabank.vm.AppViewModel
import io.ktor.client.HttpClient
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.http.ContentType
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json
import no1.farabank.modules.currency.CurrencyContract
import no1.farabank.modules.currency.CurrencyService
import org.koin.core.context.startKoin
import org.koin.core.module.Module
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

	single<Database> { createDatabase(get<DatabaseDriverFactory>()) }
	single { get<Database>().bankAccountQueries }
	single { get<Database>().bankEnterpriseQueries }
	single { get<Database>().currencyQueries }
	single { BankAccountRepo(get()) }
	single<BankEnterpriseContract> { BankEnterpriseService(get(), get()) }
	single<CurrencyContract> { CurrencyService(get(), get()) }
	viewModel { AppViewModel(get()) }
	viewModel { BankAccountFormViewModel(get(), get(), get(), get()) }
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