package farayan.farabank.modules.authentication

import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import farayan.farabank.vm.AppViewModel

@Composable
fun AuthenticateScreen(viewModel: AppViewModel) {
    Button(
        onClick = viewModel::login
    ) {
        Text("Login with Keycloak")
    }
}