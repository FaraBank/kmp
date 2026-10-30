package no1.farabank.testing

import no1.farabank.api.model.BankAccountPublicPortable
import no1.farabank.modules.bankaccount.BankAccountContract

class FakeBankAccountContract : BankAccountContract {
    val persisted = mutableListOf<BankAccountPublicPortable>()

    override suspend fun persist(account: BankAccountPublicPortable, bankGlobalId: String?, holderName: String?) {
        persisted += account
    }

    override suspend fun byIban(iban: String): BankAccountPublicPortable? {
        return persisted.lastOrNull { it.iban == iban }
    }
}
