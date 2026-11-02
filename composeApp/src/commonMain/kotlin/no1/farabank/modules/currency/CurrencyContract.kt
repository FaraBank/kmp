package no1.farabank.modules.currency

import kotlinx.coroutines.flow.Flow
import no1.farabank.api.model.CurrencyPublicPortable

interface CurrencyContract {
	suspend fun databaseItems(): List<CurrencyPublicPortable>
	suspend fun remoteItems(): List<CurrencyPublicPortable>
	fun itemsFlow(): Flow<List<CurrencyPublicPortable>>
	fun refreshingItemsFlow(): Flow<List<CurrencyPublicPortable>>
}