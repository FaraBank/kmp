package no1.farabank.modules.bankaccount.form

import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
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
import no1.farabank.generated.resources.Res
import no1.farabank.generated.resources.balance_error
import no1.farabank.generated.resources.bank_account_form_submit_exceptioned
import no1.farabank.generated.resources.bank_account_form_submit_failed
import no1.farabank.generated.resources.bank_account_form_submit_failed_without_known_reason
import no1.farabank.generated.resources.bank_enterprise_error
import no1.farabank.generated.resources.currency_error
import no1.farabank.generated.resources.iban_error
import no1.farabank.modules.authentication.AuthenticationContract
import no1.farabank.modules.bankaccount.BankAccountContract
import no1.farabank.modules.bankenterprise.BankEnterpriseContract
import no1.farabank.modules.currency.CurrencyContract
import no1.farabank.primitives.Iban
import no1.farabank.utility.isUseful
import org.jetbrains.compose.resources.getString

class BankAccountFormViewModel(
	private val bankAccountProvider: BankAccountContract,
	private val bankEnterpriseProvider: BankEnterpriseContract,
	private val currencyProvider: CurrencyContract,
	private val authenticationProvider: AuthenticationContract,
) : ViewModel() {

	val bankAccountValue = mutableStateOf<BankAccountPublicPortable?>(null)
	val submitEnabled = mutableStateOf(true)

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

	val submitError = mutableStateOf<String?>(null)
	val accountPersisted = mutableStateOf(false)

	fun selectBankEnterprise(enterprise: BankEnterprisePublicPortable) {
		bankEnterpriseValue.value = enterprise
		bankEnterpriseError.value = null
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
		try {
			submitEnabled.value = false
			submitInternal()
		} finally {
			submitEnabled.value = true
		}
	}

	fun submitInternal() {
		submitError.value = null
		var anyError = false;
		if (bankEnterpriseValue.value == null) {
			viewModelScope.launch { bankEnterpriseError.value = getString(Res.string.bank_enterprise_error) }
			anyError = true;
		} else {
			bankEnterpriseError.value = null
		}

		if (currencyValue.value == null) {
			viewModelScope.launch { currencyError.value = getString(Res.string.currency_error) }
			anyError = true;
		} else {
			currencyError.value = ""
		}

		theIban = Iban.tryParse(ibanValue.value)
		if (theIban == null) {
			viewModelScope.launch { ibanError.value = getString(Res.string.iban_error) }
			anyError = true;
		} else {
			ibanError.value = ""
		}

		theBalance = BalanceMask.parse(balanceValue.value)?.doubleValue(false)
		if (balanceValue.value.isUseful() && theBalance == null) {
			viewModelScope.launch { balanceError.value = getString(Res.string.balance_error) }
			anyError = true;
		} else {
			balanceError.value = ""
		}

		if (anyError) {
			return
		}

		viewModelScope.launch {
			try {
				authenticationProvider.runAuthenticated { configuration ->
					val api = BankAccountsPublicClient(configuration)
					when (val result = api.postV1PublicBankAccounts(
						BankAccountPublicInput(
							bankEnterpriseValue.value?.globalID,
							currencyValue.value?.key,
							customerIdValue.value,
							bankAccountValue.value?.globalID,
							theIban!!.value,
							accountNameValue.value
						)
					)) {
						is BankAccountsPublicClient.PostV1PublicBankAccountsResponseSuccess -> {
							bankAccountProvider.persist(result.body)
							bankAccountValue.value = result.body
							accountPersisted.value = true
						}

						is BankAccountsPublicClient.PostV1PublicBankAccountsResponseFailure -> {
							submitError.value = getString(Res.string.bank_account_form_submit_failed)
						}

						is BankAccountsPublicClient.PostV1PublicBankAccountsResponseUnknownFailure -> {
							submitError.value = getString(Res.string.bank_account_form_submit_failed_without_known_reason)
						}
					}
				}
			} catch (cancelled: CancellationException) {
				throw cancelled
			} catch (failure: Exception) {
				submitError.value = failure.message?.takeIf { it.isNotBlank() } ?: getString(Res.string.bank_account_form_submit_exceptioned)
			}
		}
	}
}
