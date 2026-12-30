package no1.farabank.modules.currency

import app.cash.sqldelight.async.coroutines.awaitAsList
import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import no1.farabank.api.ApiRejectedException
import no1.farabank.BuildConfig
import no1.farabank.IoDispatcher
import no1.farabank.api.client.CurrenciesPublicClient
import no1.farabank.api.model.CurrencyPublicPortable
import no1.farabank.database.CurrencyQueries
import no1.farabank.modules.authentication.AuthenticationContract
import kotlin.time.Clock

class CurrencyService(private val currencyQueries: CurrencyQueries, private val authentication: AuthenticationContract) : CurrencyContract {
	override suspend fun databaseItems(): List<CurrencyPublicPortable> {
		return currencyQueries.list().awaitAsList().map { it.portable() }
	}

	override suspend fun remoteItems(): List<CurrencyPublicPortable> {
		return authentication.runAuthenticated { client ->
			when (val response = CurrenciesPublicClient(client).getV1PublicCurrencies(BuildConfig.API_CLIENT_ID)) {
				is CurrenciesPublicClient.GetV1PublicCurrenciesResponseSuccess -> response.body
				is CurrenciesPublicClient.GetV1PublicCurrenciesResponseFailure -> throw ApiRejectedException("Currencies request was rejected")
				is CurrenciesPublicClient.GetV1PublicCurrenciesResponseUnknownFailure -> error("Currencies request failed (${response.statusCode})")
			}
		}
	}

	override fun itemsFlow(): Flow<List<CurrencyPublicPortable>> {
		return currencyQueries.list().asFlow().mapToList(IoDispatcher).map { e -> e.map { it.portable() } }
	}

	override fun refreshingItemsFlow(): Flow<List<CurrencyPublicPortable>>  = flow{
		val databaseItems = databaseItems()
		emit(databaseItems)
		val remoteItems = try {
			remoteItems()
		} catch (cancelled: CancellationException) {
			throw cancelled
		} catch (error: Exception) {
			error.printStackTrace()
			throw error
		}
		emit(remoteItems)
		sync(remoteItems)
	}

	private suspend fun sync(remoteItems: List<CurrencyPublicPortable>) {
		val now = Clock.System.now().toEpochMilliseconds()
		for ((flag, globalID, key, name, orderIndex, symbol) in remoteItems) {
			currencyQueries.upsertItem(
				globalID = globalID!!,
				orderIndex = 0,
				name = name!!,
				flag = flag!!,
				key = key!!,
				symbol = symbol!!,
				updated = now
			)
		}
		currencyQueries.deleteRemoved(now)
	}
}