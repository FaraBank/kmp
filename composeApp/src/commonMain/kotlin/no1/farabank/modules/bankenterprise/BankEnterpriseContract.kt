package no1.farabank.modules.bankenterprise

import kotlinx.coroutines.flow.Flow
import no1.farabank.api.model.BankEnterprisePublicPortable

interface BankEnterpriseContract {
    suspend fun databaseItems(): List<BankEnterprisePublicPortable>
    suspend fun remoteItems(): List<BankEnterprisePublicPortable>
    fun itemsFlow(): Flow<List<BankEnterprisePublicPortable>>
    fun localRemoteItemsFlow(): Flow<List<BankEnterprisePublicPortable>>
}
