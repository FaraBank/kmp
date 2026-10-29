package no1.farabank.modules.bankaccount

import no1.farabank.api.model.BankAccountPublicPortable
import no1.farabank.database.BankAccountQueries
import kotlin.time.Clock

class BankAccountService(private val bankAccountQueries: BankAccountQueries) : BankAccountContract {
	override suspend fun persist(account: BankAccountPublicPortable, bankGlobalId: String?, holderName: String?) {
		bankAccountQueries.upsert(
			account.globalID,
			Clock.System.now(),
			account.currency!!,
			account.name,
			holderName,
			account.balanceSigned?.toLong(),
			account.balanceAbsolute?.toLong(),
			account.number,
			account.iban!!,
			account.customerID,
			account.comment,
			null,
			bankGlobalId,
			account.syncForced,
		)
	}
}