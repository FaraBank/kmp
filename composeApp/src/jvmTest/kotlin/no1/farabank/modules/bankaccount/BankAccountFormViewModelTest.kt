package no1.farabank.modules.bankaccount

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import no1.farabank.api.model.BankEnterprisePublicPortable
import no1.farabank.api.model.CurrencyPublicPortable
import no1.farabank.modules.bankaccount.form.BankAccountFormViewModel
import no1.farabank.testing.FakeAuthentication
import no1.farabank.testing.FakeBankAccountContract
import no1.farabank.testing.FakeBankEnterpriseContract
import no1.farabank.testing.FakeCurrencyContract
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
        val viewModel = viewModel(enterprises = listOf(mellat, melli))

        assertEquals(listOf("Mellat", "Melli"), viewModel.bankEnterprises.first { it.isNotEmpty() }.map { it.name })
    }

    @Test
    fun selectBankEnterpriseKeepsTheChoice() {
        val mellat = BankEnterprisePublicPortable(globalID = "2", name = "Mellat")
        val viewModel = viewModel(enterprises = listOf(mellat))

        viewModel.selectBankEnterprise(mellat)

        assertEquals("2", viewModel.bankEnterpriseValue.value?.globalID)
        assertEquals("Mellat", viewModel.bankEnterpriseValue.value?.name)
    }

    @Test
    fun selectCurrencyKeepsTheChoice() {
        val euro = CurrencyPublicPortable(globalID = "eur", key = "EUR", name = "Euro")
        val viewModel = viewModel()

        viewModel.selectCurrency(euro)

        assertEquals("eur", viewModel.currencyValue.value?.globalID)
        assertEquals("EUR", viewModel.currencyValue.value?.key)
        assertEquals("", viewModel.currencyError.value)
    }

    @Test
    fun submitRequiresACurrency() {
        val rial = CurrencyPublicPortable(globalID = "irr", key = "IRR", name = "Iranian rial")
        val viewModel = viewModel()

        viewModel.submit()

        assertEquals("Please select a currency", viewModel.currencyError.value)

        viewModel.selectCurrency(rial)
        viewModel.submit()

        assertEquals("IRR", viewModel.currencyValue.value?.key)
        assertEquals("", viewModel.currencyError.value)
    }

    @Test
    fun optionalFieldsKeepWhatWasTyped() {
        val viewModel = viewModel()

        viewModel.setAccountName("Salary")
        viewModel.setCustomerId("C-1")
        viewModel.setComment("Rent")
        viewModel.submit()

        assertEquals("Salary", viewModel.accountNameValue.value)
        assertEquals("C-1", viewModel.customerIdValue.value)
        assertEquals("Rent", viewModel.commentValue.value)
    }

    @Test
    fun submitRequiresABalance() {
        val viewModel = viewModel()

        viewModel.submit()

        assertEquals("Please enter a balance", viewModel.balanceError.value)

        viewModel.setBalance("1,234.50")
        viewModel.submit()

        assertEquals("1,234.50", viewModel.balanceValue.value)
        assertEquals("", viewModel.balanceError.value)
    }

    private fun viewModel(
        enterprises: List<BankEnterprisePublicPortable> = emptyList(),
        currencies: List<CurrencyPublicPortable> = emptyList(),
    ): BankAccountFormViewModel {
        return BankAccountFormViewModel(
            FakeBankAccountContract(),
            FakeBankEnterpriseContract(enterprises),
            FakeCurrencyContract(currencies),
            FakeAuthentication(),
        )
    }
}
