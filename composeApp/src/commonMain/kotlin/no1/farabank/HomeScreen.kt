package no1.farabank

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import no1.farabank.modules.bankaccount.form.BankAccountFormScreen
import no1.farabank.vm.AppViewModel

@Composable
fun HomeScreen(viewModel: AppViewModel) {
	Column {
		BankAccountFormScreen()
	}
}