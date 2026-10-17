package no1.farabank.modules.authentication

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import no1.farabank.vm.AppViewModel

@Composable
fun AuthenticateScreen(viewModel: AppViewModel) {
	Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
		Button(
			onClick = viewModel::login
		) {
			Text("Login or Register")
		}
	}
}