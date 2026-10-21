package no1.farabank.modules.bankaccount

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import no1.farabank.api.model.BankEnterprisePublicPortable
import no1.farabank.modules.bankaccount.form.BankAccountFormViewModel
import no1.farabank.testing.FakeBankEnterpriseContract
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
class BankAccountFormViewModelTest {
    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun bankEnterprisesPublishesContractItems() = runTest {
        val mellat = BankEnterprisePublicPortable(globalID = "2", name = "Mellat", bic = "BKMTIRTH")
        val melli = BankEnterprisePublicPortable(globalID = "1", name = "Melli", bic = "MELIIRTH")
        val viewModel = BankAccountFormViewModel(FakeBankEnterpriseContract(listOf(mellat, melli)))

        assertEquals(listOf("Mellat", "Melli"), viewModel.bankEnterprises.first { it.isNotEmpty() }.map { it.name })
    }

    @Test
    fun selectBankEnterpriseKeepsTheChoice() {
        val mellat = BankEnterprisePublicPortable(globalID = "2", name = "Mellat")
        val viewModel = BankAccountFormViewModel(FakeBankEnterpriseContract(listOf(mellat)))

        viewModel.selectBankEnterprise(mellat)

        assertEquals("2", viewModel.selectedBankEnterprise.value?.globalID)
        assertEquals("Mellat", viewModel.selectedBankEnterprise.value?.name)
    }
}
