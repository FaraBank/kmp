package no1.farabank.modules.bankaccount.form

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.unit.dp
import no1.farabank.modules.bankenterprise.BankEnterprisePicker
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun BankAccountFormScreen() {
	val vm: BankAccountFormViewModel = koinViewModel()
	val bankEnterprises = vm.bankEnterprises.collectAsState()

	Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
		BankEnterprisePicker(
			selected = vm.selectedBankEnterprise.value,
			enterprises = bankEnterprises.value,
			loading = false,
			failed = false,
			onOpen = {},
			onSelect = vm::selectBankEnterprise,
		)
	}
}
