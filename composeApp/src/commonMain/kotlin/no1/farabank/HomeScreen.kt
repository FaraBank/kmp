package no1.farabank

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import no1.farabank.generated.resources.Res
import no1.farabank.modules.bankaccount.BankAccountFormScreen
import no1.farabank.vm.AppViewModel
import org.jetbrains.compose.resources.stringResource

@Composable
fun HomeScreen(viewModel: AppViewModel) {
	Column {
		BankAccountFormScreen()
	}
}