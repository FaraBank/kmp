package no1.farabank.modules.bankaccount

import no1.farabank.api.model.BankAccountPublicPortable

interface BankAccountContract {
	fun persist(
		account: BankAccountPublicPortable,
		bankGlobalId: String? = null,
		holderName: String? = null,
	)
}