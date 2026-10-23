package no1.farabank.modules.bankaccount

import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.HttpClientEngineConfig
import io.ktor.client.engine.HttpClientEngineFactory
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import no1.farabank.api.client.ClientConfiguration
import no1.farabank.api.model.BankAccountPublicPortable
import no1.farabank.api.model.BankEnterprisePublicPortable
import no1.farabank.api.model.CurrencyPublicPortable
import no1.farabank.modules.authentication.AuthenticationContract
import no1.farabank.modules.bankaccount.form.BankAccountFormViewModel
import no1.farabank.testing.FakeAuthentication
import no1.farabank.testing.FakeBankAccountContract
import no1.farabank.testing.FakeBankEnterpriseContract
import no1.farabank.testing.FakeCurrencyContract
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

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
    fun submitPersistsTheAccountAfterASuccessfulPost() = runTest {
        useMainDispatcher()
        val accounts = FakeBankAccountContract()
        val saved = BankAccountPublicPortable(
            globalID = "account-1",
            currency = "IRR",
            name = "Salary",
            iban = "IR820540102680020817909002",
            customerID = "C-1",
        )
        var persistedBeforePost = false
        val engine = MockEngine {
            persistedBeforePost = accounts.persisted.isNotEmpty()
            respond(
                content = """
                    {
                      "globalID":"account-1",
                      "currency":"IRR",
                      "name":"Salary",
                      "iban":"IR820540102680020817909002",
                      "customerID":"C-1"
                    }
                """.trimIndent(),
                status = HttpStatusCode.OK,
                headers = headersOf(HttpHeaders.ContentType, "application/json"),
            )
        }
        val viewModel = filledViewModel(accounts, authentication(engine))

        viewModel.submit()
        awaitSubmit(viewModel)

        assertTrue(persistedBeforePost)
        assertEquals("IRR", accounts.persisted.first().currency)
        assertEquals("Salary", accounts.persisted.first().name)
        assertEquals("IR820540102680020817909002", accounts.persisted.first().iban)
        assertEquals("C-1", accounts.persisted.first().customerID)
        assertEquals(true, accounts.persisted.first().syncForced)
        assertEquals(saved.globalID, accounts.persisted.last().globalID)
        assertEquals(false, accounts.persisted.last().syncForced)
        assertEquals(saved.globalID, viewModel.bankAccountValue.value?.globalID)
        assertTrue(viewModel.accountPersisted.value)
        assertNull(viewModel.toastMessage.value)
        assertNull(viewModel.submitError.value)
        engine.close()
    }

    @Test
    fun submitReportsARejectedPost() = runTest {
        useMainDispatcher()
        val accounts = FakeBankAccountContract()
        val engine = MockEngine {
            respond(
                content = "",
                status = HttpStatusCode.Forbidden,
                headers = headersOf(HttpHeaders.ContentType, "application/json"),
            )
        }
        val viewModel = filledViewModel(accounts, authentication(engine))

        viewModel.submit()
        awaitSubmit(viewModel)

        assertEquals("Bank account request was rejected", viewModel.toastMessage.value)
        assertTrue(viewModel.accountPersisted.value)
        assertEquals("IR820540102680020817909002", accounts.persisted.single().iban)
        engine.close()
    }

    @Test
    fun submitReportsAnUnknownPostFailure() = runTest {
        useMainDispatcher()
        val accounts = FakeBankAccountContract()
        val engine = MockEngine {
            respond(
                content = "",
                status = HttpStatusCode.InternalServerError,
                headers = headersOf(HttpHeaders.ContentType, "application/json"),
            )
        }
        val viewModel = filledViewModel(accounts, authentication(engine))

        viewModel.submit()
        awaitSubmit(viewModel)

        assertEquals("Bank account request was rejected with unknown reason", viewModel.toastMessage.value)
        assertTrue(viewModel.accountPersisted.value)
        assertEquals("IR820540102680020817909002", accounts.persisted.single().iban)
        engine.close()
    }

    @Test
    fun submitReportsAFailureBeforeThePost() = runTest {
        val accounts = FakeBankAccountContract()
        val viewModel = filledViewModel(accounts, FakeAuthentication())

        viewModel.submit()

        assertEquals("runAuthenticated is not used in this test", viewModel.toastMessage.value)
        assertTrue(viewModel.accountPersisted.value)
        assertEquals("IR820540102680020817909002", accounts.persisted.single().iban)
    }

    private fun TestScope.useMainDispatcher() {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
    }

    private fun TestScope.awaitSubmit(viewModel: BankAccountFormViewModel) {
        val deadline = System.nanoTime() + 2_000_000_000L
        while (!viewModel.accountPersisted.value && System.nanoTime() < deadline) {
            advanceUntilIdle()
            Thread.sleep(20)
        }
    }

    private fun filledViewModel(
        accounts: FakeBankAccountContract,
        authentication: AuthenticationContract,
    ): BankAccountFormViewModel {
        val mellat = BankEnterprisePublicPortable(globalID = "2", name = "Mellat", bic = "BKMTIRTH")
        val rial = CurrencyPublicPortable(globalID = "irr", key = "IRR", name = "Iranian rial")
        return viewModel(
            enterprises = listOf(mellat),
            currencies = listOf(rial),
            accounts = accounts,
            authentication = authentication,
        ).apply {
            selectBankEnterprise(mellat)
            selectCurrency(rial)
            setIban("IR820540102680020817909002")
            setBalance("1,234.50")
            setAccountName("Salary")
            setCustomerId("C-1")
        }
    }

    private fun authentication(engine: MockEngine): FakeAuthentication {
        return FakeAuthentication(
            clientConfiguration = ClientConfiguration(
                baseUrl = "https://api.test/",
                engine = FixedHttpEngine(engine),
            ),
        )
    }

    private fun viewModel(
        enterprises: List<BankEnterprisePublicPortable> = emptyList(),
        currencies: List<CurrencyPublicPortable> = emptyList(),
        accounts: BankAccountContract = FakeBankAccountContract(),
        authentication: AuthenticationContract = FakeAuthentication(),
    ): BankAccountFormViewModel {
        return BankAccountFormViewModel(
            accounts,
            FakeBankEnterpriseContract(enterprises),
            FakeCurrencyContract(currencies),
            authentication,
        )
    }
}

private class FixedHttpEngine(
    private val engine: HttpClientEngine,
) : HttpClientEngineFactory<HttpClientEngineConfig> {
    override fun create(block: HttpClientEngineConfig.() -> Unit): HttpClientEngine = engine
}
