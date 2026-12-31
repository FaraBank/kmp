package no1.farabank.modules.bankaccount.form

import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import no1.farabank.Config.FLOW_SUB_TIMEOUT
import no1.farabank.api.ApiRejectedException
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
import no1.farabank.generated.resources.load_failed
import no1.farabank.generated.resources.load_rejected
import no1.farabank.modules.authentication.AuthenticationContract
import no1.farabank.modules.bankaccount.BankAccountContract
import no1.farabank.modules.bankenterprise.BankEnterpriseContract
import no1.farabank.modules.currency.CurrencyContract
import no1.farabank.primitives.Iban
import no1.farabank.utility.isUseful
import org.jetbrains.compose.resources.getString
import kotlin.uuid.Uuid
import no1.farabank.generated.resources.iban_already_exists
import kotlin.uuid.ExperimentalUuidApi

class BankAccountFormViewModel(
	private val bankAccountProvider: BankAccountContract,
	private val bankEnterpriseProvider: BankEnterpriseContract,
	private val currencyProvider: CurrencyContract,
	private val authenticationProvider: AuthenticationContract,
) : ViewModel() {

	val loadError = mutableStateOf<String?>(null)
	val bankAccountValue = mutableStateOf<BankAccountPublicPortable?>(null)
	val submitEnabled = mutableStateOf(true)

	val bankEnterpriseValue = mutableStateOf<BankEnterprisePublicPortable?>(null)
	val bankEnterpriseError = mutableStateOf<String?>(null)
	val bankEnterprises = bankEnterpriseProvider.refreshingItemsFlow().reportFailure().stateIn(
		scope = viewModelScope,
		started = SharingStarted.WhileSubscribed(FLOW_SUB_TIMEOUT),
		initialValue = emptyList(),
	)

	val currencyValue = mutableStateOf<CurrencyPublicPortable?>(null)
	val currencyError = mutableStateOf<String?>(null)
	val currencies = currencyProvider.refreshingItemsFlow().reportFailure().stateIn(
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

	val helperNameValue = mutableStateOf("")
	val holderNameValue = mutableStateOf("")
	val customerIdValue = mutableStateOf("")
	val commentValue = mutableStateOf("")

	val submitError = mutableStateOf<String?>(null)
	val accountPersisted = mutableStateOf(false)

	/** Keeps the stored items on screen and tells the user why they could not be refreshed. */
	private fun <T> Flow<T>.reportFailure(): Flow<T> = catch { failure ->
		if (failure is CancellationException) throw failure
		loadError.value = getString(
			if (failure is ApiRejectedException) Res.string.load_rejected else Res.string.load_failed,
		)
	}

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
		helperNameValue.value = value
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
		viewModelScope.launch {
			try {
				submitEnabled.value = false
				submitInternal()
			} finally {
				submitEnabled.value = true
			}
		}
	}

	@OptIn(ExperimentalUuidApi::class)
	suspend fun submitInternal() {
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

		var existing: BankAccountPublicPortable? = null
		theIban = Iban.tryParse(ibanValue.value)
		if (theIban == null) {
			viewModelScope.launch { ibanError.value = getString(Res.string.iban_error) }
			anyError = true;
		} else {
			existing = bankAccountProvider.byIban(theIban?.value!!)
			// An account that the server never saved can be submitted again.
			if (existing != null && existing.syncForced != true) {
				anyError = true
				ibanError.value = getString(Res.string.iban_already_exists)
			} else {
				ibanError.value = ""
			}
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

		val local = BankAccountPublicPortable(
			balanceAbsolute = theBalance?.let { if (it < 0) -it else it },
			balanceSigned = theBalance,
			comment = commentValue.value.takeIf { it.isNotBlank() },
			currency = currencyValue.value?.key,
			customerID = customerIdValue.value.takeIf { it.isNotBlank() },
			globalID = existing?.globalID ?: bankAccountValue.value?.globalID ?: Uuid.random().toString(),
			iban = theIban!!.value,
			helperName = helperNameValue.value.takeIf { it.isNotBlank() },
			holderName = holderNameValue.value.takeIf { it.isNotBlank() },
			syncForced = true,
			bankEnterpriseGlobalID = bankEnterpriseValue.value?.globalID
		)
		bankAccountProvider.persist(local)
		bankAccountValue.value = local
		try {
			authenticationProvider.runAuthenticated { configuration ->
				val api = BankAccountsPublicClient(configuration)
				when (val result = api.postV1PublicBankAccounts(
					BankAccountPublicInput(
						bankEnterpriseGlobalID = local.bankEnterpriseGlobalID,
						comment = local.comment,
						currency = local.currency,
						customerID = local.customerID,
						globalID = local.globalID,
						helperName = local.helperName,
						holderName = local.holderName,
						iban = theIban!!.value,
						number = null,
					)
				)) {
					is BankAccountsPublicClient.PostV1PublicBankAccountsResponseSuccess -> {
						val saved = result.body.withLocalFallback(local).copy(syncForced = false)
						bankAccountProvider.persist(saved)
						bankAccountValue.value = saved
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
			submitError.value = failure.message?.takeIf { it.isNotBlank() }
				?: getString(Res.string.bank_account_form_submit_exceptioned)
		}
	}
}

private fun BankAccountPublicPortable.withLocalFallback(local: BankAccountPublicPortable) = copy(
	balanceAbsolute = balanceAbsolute ?: local.balanceAbsolute,
	balanceLastUpdate = balanceLastUpdate ?: local.balanceLastUpdate,
	balanceSigned = balanceSigned ?: local.balanceSigned,
	comment = comment ?: local.comment,
	created = created ?: local.created,
	currency = currency ?: local.currency,
	customerID = customerID ?: local.customerID,
	globalID = globalID ?: local.globalID,
	iban = iban ?: local.iban,
	holderName = holderName ?: local.holderName,
	helperName =helperName ?: local.helperName,
	number = number ?: local.number,
)
