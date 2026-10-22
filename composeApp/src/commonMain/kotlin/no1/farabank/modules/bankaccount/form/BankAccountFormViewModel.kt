package no1.farabank.modules.bankaccount.form

import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import no1.farabank.api.model.BankEnterprisePublicPortable
import no1.farabank.modules.bankenterprise.BankEnterpriseContract
import no1.farabank.primitives.Iban

class BankAccountFormViewModel(
	private val bankEnterpriseContract: BankEnterpriseContract,
) : ViewModel() {
	val bankEnterpriseValue = mutableStateOf<BankEnterprisePublicPortable?>(null)
	val bankEnterpriseError = mutableStateOf<String?>(null)
	val bankEnterprises = bankEnterpriseContract.refreshingItemsFlow().stateIn(
		scope = viewModelScope,
		started = SharingStarted.WhileSubscribed(500_000),
		initialValue = emptyList(),
	)

	val ibanValue = mutableStateOf("")
	val ibanError = mutableStateOf("")

	fun selectBankEnterprise(enterprise: BankEnterprisePublicPortable) {
		bankEnterpriseValue.value = enterprise
	}

	fun setIban(value: String) {
		ibanValue.value = value
	}

	fun submit() {
		var anyError = false;
		if (bankEnterpriseValue.value == null) {
			bankEnterpriseError.value = "Please select a bank enterprise"
			anyError = true;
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
