package no1.farabank.testing

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import no1.farabank.api.model.CurrencyPublicPortable
import no1.farabank.modules.currency.CurrencyContract

class FakeCurrencyContract(
    private val currencies: List<CurrencyPublicPortable> = emptyList(),
    var failure: Throwable? = null,
) : CurrencyContract {
    override suspend fun databaseItems(): List<CurrencyPublicPortable> = items()

    override suspend fun remoteItems(): List<CurrencyPublicPortable> = items()

    override fun itemsFlow(): Flow<List<CurrencyPublicPortable>> = flowOf(currencies)

    override fun refreshingItemsFlow(): Flow<List<CurrencyPublicPortable>> = flow {
        emit(items())
    }

    private fun items(): List<CurrencyPublicPortable> {
        failure?.let { throw it }
        return currencies
    }
}
