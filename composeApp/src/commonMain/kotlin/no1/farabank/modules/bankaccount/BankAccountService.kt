package no1.farabank.modules.bankaccount

import app.cash.sqldelight.async.coroutines.awaitAsOneOrNull
import no1.farabank.api.model.BankAccountPublicPortable
import no1.farabank.database.BankAccountQueries
import no1.farabank.utility.isUseless
import kotlin.time.Clock

class BankAccountService(private val bankAccountQueries: BankAccountQueries) : BankAccountContract {
	override suspend fun persist(account: BankAccountPublicPortable, bankGlobalId: String?, holderName: String?) {
		if (account.iban.isUseless()) {
			throw IllegalArgumentException("Iban cannot be empty")
		}
		val existing = byIban(account.iban!!)
		if (existing != null && existing.globalID != account.globalID) {
			throw IllegalArgumentException("There is already a bank account with this IBAN")
		}
		bankAccountQueries.upsert(
			account.globalID,
			Clock.System.now(),
			account.currency!!,
			account.name,
			holderName,
			account.balanceSigned?.toLong(),
			account.balanceAbsolute?.toLong(),
			account.number,
			account.iban,
			account.customerID,
			account.comment,
			null,
			bankGlobalId,
			account.syncForced,
		)
	}

	override suspend fun byIban(iban: String): BankAccountPublicPortable? {
		return bankAccountQueries.byIban(iban).awaitAsOneOrNull()?.portable()
	}
}