package no1.farabank.testing

import no1.farabank.api.model.BankAccountPublicPortable
import no1.farabank.modules.bankaccount.BankAccountContract

class FakeBankAccountContract : BankAccountContract {
    val persisted = mutableListOf<BankAccountPublicPortable>()

    override fun persist(account: BankAccountPublicPortable) {
        persisted += account
    }
}
