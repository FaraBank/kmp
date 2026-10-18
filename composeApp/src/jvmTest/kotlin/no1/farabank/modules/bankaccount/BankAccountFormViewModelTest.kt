package no1.farabank.modules.bankaccount

import kotlin.test.Test
import kotlin.test.assertEquals

class BankAccountFormViewModelTest {
    @Test
    fun nameStartsEmptyAndKeepsEdits() {
        val viewModel = BankAccountFormViewModel()

        assertEquals("", viewModel.name.value)
        viewModel.name.value = "Household"

        assertEquals("Household", viewModel.name.value)
    }
}
