package no1.farabank.modules.currency

import androidx.compose.runtime.key
import no1.farabank.api.model.CurrencyPublicPortable
import no1.farabank.database.CurrencyEntity

fun CurrencyEntity.portable(): CurrencyPublicPortable {
	return CurrencyPublicPortable(Flag, GlobalID, Key, Name, OrderIndex.toInt(), Symbol)
}