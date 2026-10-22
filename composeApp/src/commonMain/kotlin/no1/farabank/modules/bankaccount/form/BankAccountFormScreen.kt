package no1.farabank.modules.bankaccount.form

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import no1.farabank.controls.CurrencyPicker
import no1.farabank.controls.IbanEntry
import no1.farabank.generated.resources.Res
import no1.farabank.generated.resources.label_iban
import no1.farabank.modules.bankenterprise.BankEnterprisePicker
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun BankAccountFormScreen() {
	val vm: BankAccountFormViewModel = koinViewModel()
	val bankEnterprises = vm.bankEnterprises.collectAsState()
	val currencies = vm.currencies.collectAsState()

	Column(verticalArrangement = Arrangement.spacedBy(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
		BankEnterprisePicker(
			selected = vm.bankEnterpriseValue.value,
			enterprises = bankEnterprises.value,
			loading = false,
			failed = false,
			onOpen = {},
			onSelect = vm::selectBankEnterprise,
		)
		IbanEntry(
			value = vm.ibanValue.value,
			onValueChange = vm::setIban,
			label = { Text(stringResource(Res.string.label_iban)) },
			error = vm.ibanError.value,
		)
		CurrencyPicker(
			currencies = currencies.value,
			selected = vm.currencyValue.value,
			onSelect = vm::selectCurrency,
			error = vm.currencyError.value,
		)
		Button(onClick = { vm.submit() }) {
			Text("Submit")
		}
	}
}
