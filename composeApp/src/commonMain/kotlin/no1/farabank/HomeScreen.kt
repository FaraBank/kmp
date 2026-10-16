package no1.farabank

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import no1.farabank.modules.bankaccount.BankAccountFormScreen
import no1.farabank.vm.AppViewModel

@Composable
fun HomeScreen(viewModel: AppViewModel) {
	Column {
		Button(onClick = { viewModel.logout() }) {
			Text("Logout")
		}
		BankAccountFormScreen()
	}
}