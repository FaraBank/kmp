package no1.farabank.modules.bankaccount.form

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import no1.farabank.Config.FLOW_SUB_TIMEOUT
import no1.farabank.api.client.BankAccountsPublicClient
import no1.farabank.api.model.BankAccountPublicInput
import no1.farabank.api.model.BankAccountPublicPortable
import no1.farabank.api.model.BankEnterprisePublicPortable
import no1.farabank.api.model.CurrencyPublicPortable
import no1.farabank.controls.BalanceMask
import no1.farabank.modules.authentication.AuthenticationContract
import no1.farabank.modules.bankaccount.BankAccountContract
import no1.farabank.modules.bankenterprise.BankEnterpriseContract
import no1.farabank.modules.currency.CurrencyContract
import no1.farabank.primitives.Iban
import no1.farabank.utility.isUseful

class BankAccountFormViewModel(
	private val bankAccountProvider: BankAccountContract,
	private val bankEnterpriseProvider: BankEnterpriseContract,
	private val currencyProvider: CurrencyContract,
	private val authenticationProvider: AuthenticationContract,
) : ViewModel() {

	val bankAccountValue = mutableStateOf<BankAccountPublicPortable?>(null)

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
	private var theIban: Iban? = null

	val balanceValue = mutableStateOf("")
	val balanceError = mutableStateOf("")
	private var theBalance: Double? = null

	val accountNameValue = mutableStateOf("")
	val holderNameValue = mutableStateOf("")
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

	fun setAccountName(value: String) {
		accountNameValue.value = value
	}

	fun setHolderName(value: String) {
		holderNameValue.value = value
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

		theIban = Iban.tryParse(ibanValue.value)
		if (theIban == null) {
			ibanError.value = "Please enter a valid IBAN"
			anyError = true;
		}

		theBalance = BalanceMask.parse(balanceValue.value)?.doubleValue(false)
		if (balanceValue.value.isUseful() && theBalance == null) {
			balanceError.value = "Please enter a valid balance (or leave it empty)"
			anyError = true;
		}

		if (anyError) {
			return
		}

		viewModelScope.launch {
			authenticationProvider.runAuthenticated {
				val api = BankAccountsPublicClient(it)
				val result = api.postV1PublicBankAccounts(
					BankAccountPublicInput(
						bankEnterpriseValue.value?.globalID,
						currencyValue.value?.key,
						customerIdValue.value,
						bankAccountValue.value?.globalID,
						theIban!!.value,
						accountNameValue.value
					)
				)

			}
		}
	}
}
