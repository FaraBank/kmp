package no1.farabank.modules.bankaccount.form

import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import no1.farabank.Config.FLOW_SUB_TIMEOUT
import no1.farabank.api.model.BankEnterprisePublicPortable
import no1.farabank.api.model.CurrencyPublicPortable
import no1.farabank.controls.BalanceMask
import no1.farabank.modules.bankenterprise.BankEnterpriseContract
import no1.farabank.modules.currency.CurrencyContract
import no1.farabank.primitives.Iban

class BankAccountFormViewModel(
	private val bankEnterpriseProvider: BankEnterpriseContract,
	private val currencyProvider: CurrencyContract,
) : ViewModel() {
	val bankEnterpriseValue = mutableStateOf<BankEnterprisePublicPortable?>(null)
	val bankEnterpriseError = mutableStateOf<String?>(null)
	val bankEnterprises = bankEnterpriseProvider.refreshingItemsFlow().stateIn(
		scope = viewModelScope,
		started = SharingStarted.WhileSubscribed(FLOW_SUB_TIMEOUT),
		initialValue = emptyList(),
	)

	val currencyValue = mutableStateOf<CurrencyPublicPortable?>(null)
	val currencyError = mutableStateOf<String?>(null)
	val currencies = currencyProvider.refreshingItemsFlow().stateIn(
		scope = viewModelScope,
		started = SharingStarted.WhileSubscribed(FLOW_SUB_TIMEOUT),
		initialValue = emptyList(),
	)

	val ibanValue = mutableStateOf("")
	val ibanError = mutableStateOf("")

	val balanceValue = mutableStateOf("")
	val balanceError = mutableStateOf("")

	val nameValue = mutableStateOf("")
	val customerIdValue = mutableStateOf("")
	val commentValue = mutableStateOf("")

	fun selectBankEnterprise(enterprise: BankEnterprisePublicPortable) {
		bankEnterpriseValue.value = enterprise
	}

	fun selectCurrency(currency: CurrencyPublicPortable) {
		currencyValue.value = currency
		currencyError.value = ""
	}

	fun setIban(value: String) {
		ibanValue.value = value
	}

	fun setBalance(value: String) {
		balanceValue.value = value
		if (BalanceMask.parse(value) != null) {
			balanceError.value = ""
		}
	}

	fun setName(value: String) {
		nameValue.value = value
	}

	fun setCustomerId(value: String) {
		customerIdValue.value = value
	}

	fun setComment(value: String) {
		commentValue.value = value
	}

	fun submit() {
		var anyError = false;
		if (bankEnterpriseValue.value == null) {
			bankEnterpriseError.value = "Please select a bank enterprise"
			anyError = true;
		}

		if (currencyValue.value == null) {
			currencyError.value = "Please select a currency"
			anyError = true;
		} else {
			currencyError.value = ""
		}

		if (BalanceMask.parse(balanceValue.value) == null) {
			balanceError.value = "Please enter a balance"
			anyError = true;
		} else {
			balanceError.value = ""
		}

		val iban = Iban.tryParse(ibanValue.value)
		if (iban == null) {
			ibanError.value = "Please enter a valid IBAN"
			anyError = true;
		}

		if (anyError) {
			return
		}
	}
}
