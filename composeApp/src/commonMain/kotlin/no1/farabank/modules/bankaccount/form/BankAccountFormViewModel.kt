package no1.farabank.modules.bankaccount.form

import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel

class BankAccountFormViewModel : ViewModel() {
	val name = mutableStateOf("")
}