package no1.farabank.modules.bankaccount

import no1.farabank.api.model.BankAccountPublicPortable
import no1.farabank.database.BankAccountEntity
import kotlin.time.Instant

fun BankAccountEntity.portable(): BankAccountPublicPortable {
	return BankAccountPublicPortable(
		this.BalanceAbsolute?.toDouble(),
		null,//this.BalanceLastUpdate?.let { Instant.fromEpochMilliseconds(it) },
		this.BalanceSigned?.toDouble(),
		BankGlobalID,
		Comment,
		null,
		this.Currency,
		this.CustomerId,
		this.GlobalID,
		this.HelperName,
		this.HolderName,
		this.Iban,
		syncForced = SyncForced,
		number = Number,//this.updated?.let { Instant.fromEpochMilliseconds(it) },
	)
}
