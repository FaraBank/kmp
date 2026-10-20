package no1.farabank.testing

import no1.farabank.api.model.BankEnterprisePublicPortable
import no1.farabank.modules.bankenterprise.BankEnterpriseContract

class FakeBankEnterpriseContract(
    private val enterprises: List<BankEnterprisePublicPortable> = emptyList(),
    var failure: Throwable? = null,
) : BankEnterpriseContract {
    var loadCount: Int = 0

    override suspend fun list(): List<BankEnterprisePublicPortable> {
        loadCount += 1
        failure?.let { throw it }
        return enterprises
    }
}
