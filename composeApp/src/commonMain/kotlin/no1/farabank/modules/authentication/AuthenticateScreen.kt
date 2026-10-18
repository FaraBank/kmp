package no1.farabank.modules.authentication

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import no1.farabank.generated.resources.Res
import no1.farabank.generated.resources.login_or_register
import no1.farabank.vm.AppViewModel
import org.jetbrains.compose.resources.stringResource

@Composable
fun AuthenticateScreen(viewModel: AppViewModel) {
	Column(
		modifier = Modifier.fillMaxSize(),
		horizontalAlignment = Alignment.CenterHorizontally,
		verticalArrangement = Arrangement.Center
	) {
		Button(
			onClick = viewModel::login
		) {
			Text(stringResource(Res.string.login_or_register))
		}
	}
}