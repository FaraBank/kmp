package no1.farabank.modules.bankaccount

import no1.farabank.api.model.BankAccountPublicPortable

interface BankAccountContract {
	suspend fun persist(account: BankAccountPublicPortable)

	suspend fun byIban(iban: String): BankAccountPublicPortable?
}