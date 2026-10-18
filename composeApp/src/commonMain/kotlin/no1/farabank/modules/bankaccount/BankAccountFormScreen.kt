package no1.farabank.modules.bankaccount

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import no1.farabank.generated.resources.Res
import no1.farabank.generated.resources.label_name
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun BankAccountFormScreen() {
	val vm: BankAccountFormViewModel = koinViewModel()
	val name = mutableStateOf("")
	TextField(value = name.value, onValueChange = { name.value = it }, label = { Text(stringResource(Res.string.label_name)) }, modifier = Modifier.fillMaxWidth())
}