package farayan.farabank

import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import farayan.farabank.vm.AppViewModel

@Composable
fun HomeScreen(viewModel: AppViewModel) {
    Button(onClick = {viewModel.logout()}){
        Text("Logout")
    }
}