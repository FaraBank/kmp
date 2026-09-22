package farayan.farabank.modules.bankaccount

import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel

class BankAccountFormViewModel : ViewModel() {
	val name = mutableStateOf("")
}