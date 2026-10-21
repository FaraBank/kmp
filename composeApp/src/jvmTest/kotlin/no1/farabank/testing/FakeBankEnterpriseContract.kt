package no1.farabank.testing

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import no1.farabank.api.model.BankEnterprisePublicPortable
import no1.farabank.modules.bankenterprise.BankEnterpriseContract

class FakeBankEnterpriseContract(
    private val enterprises: List<BankEnterprisePublicPortable> = emptyList(),
    var failure: Throwable? = null,
) : BankEnterpriseContract {
    override suspend fun databaseItems(): List<BankEnterprisePublicPortable> = items()

    override suspend fun remoteItems(): List<BankEnterprisePublicPortable> = items()

    override fun itemsFlow(): Flow<List<BankEnterprisePublicPortable>> = flowOf(enterprises)

    override fun refreshingItemsFlow(): Flow<List<BankEnterprisePublicPortable>> = flow {
        emit(items())
    }

    private fun items(): List<BankEnterprisePublicPortable> {
        failure?.let { throw it }
        return enterprises
    }
}
