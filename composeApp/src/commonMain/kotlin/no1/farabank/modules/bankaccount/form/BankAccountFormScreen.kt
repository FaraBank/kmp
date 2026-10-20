package no1.farabank.modules.bankaccount.form

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import no1.farabank.generated.resources.Res
import no1.farabank.generated.resources.label_name
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun BankAccountFormScreen() {
	val vm: BankAccountFormViewModel = koinViewModel()
	val bankEnterprises = vm.bankEnterprises.collectAsState()

	Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
		BankEnterprisePicker(
			selected = vm.selectedBankEnterprise.value,
			enterprises = vm.bankEnterprises.value,
			loading = false,
			failed = false,
			onOpen = {},
			onSelect = vm::selectBankEnterprise,
		)
		Text(bankEnterprises.value.size.toString())
	}
}
