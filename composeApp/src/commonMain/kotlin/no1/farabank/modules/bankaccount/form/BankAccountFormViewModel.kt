package no1.farabank.modules.bankaccount.form

import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import no1.farabank.api.model.BankEnterprisePublicPortable
import no1.farabank.modules.bankenterprise.BankEnterpriseContract

class BankAccountFormViewModel(
	private val bankEnterpriseContract: BankEnterpriseContract,
) : ViewModel() {
	val selectedBankEnterprise = mutableStateOf<BankEnterprisePublicPortable?>(null)
	val bankEnterprises = bankEnterpriseContract.localRemoteItemsFlow().stateIn(
		scope = viewModelScope,
		started = SharingStarted.WhileSubscribed(5_000),
		initialValue = emptyList(),
	)

	fun selectBankEnterprise(enterprise: BankEnterprisePublicPortable) {
		selectedBankEnterprise.value = enterprise
	}
}
