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
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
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
    fun `when selectBankEnterprise is called, then the choice is kept`() {
        // Arrange
        val mellat = BankEnterprisePublicPortable(globalID = "a1111111-1111-4111-8111-111111111111", name = "Mellat")
        val viewModel = viewModel(enterprises = listOf(mellat))

        // Act
        viewModel.selectBankEnterprise(mellat)

        // Assert
        assertEquals("a1111111-1111-4111-8111-111111111111", viewModel.bankEnterpriseValue.value?.globalID)
        assertEquals("Mellat", viewModel.bankEnterpriseValue.value?.name)
    }

    @Test
    fun `when selectCurrency is called, then the choice is kept`() {
        // Arrange
        val euro = CurrencyPublicPortable(globalID = "b2222222-2222-4222-8222-222222222222", key = "EUR", name = "Euro")
        val viewModel = viewModel()

        // Act
        viewModel.selectCurrency(euro)

        // Assert
        assertEquals("b2222222-2222-4222-8222-222222222222", viewModel.currencyValue.value?.globalID)
        assertEquals("EUR", viewModel.currencyValue.value?.key)
        assertEquals("", viewModel.currencyError.value)
    }

    @Test
    fun `when submit runs without a currency, then a currency is required`() {
        // Arrange
        val rial = CurrencyPublicPortable(globalID = "c3333333-3333-4333-8333-333333333333", key = "IRR", name = "Iranian rial")
        val viewModel = viewModel()

        // Act
        viewModel.submit()
        // The message is read from a file in the background.
        val deadline = System.nanoTime() + 5_000_000_000
        while (viewModel.currencyError.value == null && System.nanoTime() < deadline) {
            Thread.sleep(10)
        }

        // Assert
        assertEquals("Please select a currency", viewModel.currencyError.value)

        // Act
        viewModel.selectCurrency(rial)
        viewModel.submit()

        // Assert
        assertEquals("IRR", viewModel.currencyValue.value?.key)
        assertEquals("", viewModel.currencyError.value)
    }

    @Test
    fun `when optional fields are typed, then the values are kept`() {
        // Arrange
        val viewModel = viewModel()

        // Act
        viewModel.setAccountName("Salary")
        viewModel.setCustomerId("C-1")
        viewModel.setComment("Rent")
        viewModel.submit()

        // Assert
        assertEquals("Salary", viewModel.helperNameValue.value)
        assertEquals("C-1", viewModel.customerIdValue.value)
        assertEquals("Rent", viewModel.commentValue.value)
    }

    @Test
    fun `when submit succeeds, then persist runs locally and, then on the server`() = runTest {
        // Arrange
        useMainDispatcher()
        val accounts = FakeBankAccountContract()
        val returnedAccountId = "d4444444-4444-4444-8444-444444444444"
        val saved = BankAccountPublicPortable(
            globalID = returnedAccountId,
            currency = "IRR",
			helperName = "Salary",
            iban = "IR820540102680020817909002",
            customerID = "C-1",
        )
        var persistedBeforePost = false
        val engine = MockEngine {
            persistedBeforePost = accounts.persisted.isNotEmpty()
            respond(
                content = """
                    {
                      "globalID":"$returnedAccountId",
                      "currency":"IRR",
                      "name":"Salary",
                      "iban":"IR820540102680020817909002",
                      "customerID":"C-1",
                      "balanceLastUpdate":null,
                      "created":"2026-12-30T11:01:23.1234567Z",
                      "updated":"2026-12-30T11:01:23.1234567Z"
                    }
                """.trimIndent(),
                status = HttpStatusCode.OK,
                headers = headersOf(HttpHeaders.ContentType, "application/json"),
            )
        }
        val viewModel = filledViewModel(accounts, authentication(engine))

        // Act
        viewModel.submit()
        awaitSubmit(viewModel)

        // Assert
        assertTrue(persistedBeforePost)
        assertEquals("IRR", accounts.persisted.first().currency)
        assertEquals("Salary", accounts.persisted.first().helperName)
        assertEquals("IR820540102680020817909002", accounts.persisted.first().iban)
        assertEquals("C-1", accounts.persisted.first().customerID)
        assertEquals(true, accounts.persisted.first().syncForced)
        assertEquals(saved.globalID, accounts.persisted.last().globalID)
        assertEquals(false, accounts.persisted.last().syncForced)
        assertEquals(saved.globalID, viewModel.bankAccountValue.value?.globalID)
        assertTrue(viewModel.accountPersisted.value)
        assertNull(viewModel.submitError.value)
        engine.close()
    }

    @Test
    fun `when the post is rejected, then submit reports the rejection`() = runTest {
        // Arrange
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

        // Act
        viewModel.submit()
        awaitSubmit(viewModel)

        // Assert
        assertEquals("Bank account request was rejected", viewModel.submitError.value)
        assertEquals(false, viewModel.accountPersisted.value)
        assertEquals("IR820540102680020817909002", viewModel.ibanValue.value)
        assertEquals("IR820540102680020817909002", accounts.persisted.single().iban)
        engine.close()
    }

    @Test
    fun `when the post fails for an unknown reason, then submit reports it`() = runTest {
        // Arrange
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

        // Act
        viewModel.submit()
        awaitSubmit(viewModel)

        // Assert
        assertEquals("Bank account request was rejected with unknown reason", viewModel.submitError.value)
        assertEquals(false, viewModel.accountPersisted.value)
        assertEquals("IR820540102680020817909002", viewModel.ibanValue.value)
        assertEquals("IR820540102680020817909002", accounts.persisted.single().iban)
        engine.close()
    }

    @Test
    fun `when submit fails before the post, then the failure is reported`() = runTest {
        // Arrange
        val accounts = FakeBankAccountContract()
        val viewModel = filledViewModel(accounts, FakeAuthentication())

        // Act
        viewModel.submit()

        // Assert
        assertEquals("runAuthenticated is not used in this test", viewModel.submitError.value)
        assertEquals(false, viewModel.accountPersisted.value)
        assertEquals("IR820540102680020817909002", viewModel.ibanValue.value)
        assertEquals("IR820540102680020817909002", accounts.persisted.single().iban)
    }

    @Test
    fun `when a rejected form is submitted again, then the same account is sent and saved`() = runTest {
        // Arrange
        useMainDispatcher()
        val accounts = FakeBankAccountContract()
        var status = HttpStatusCode.Forbidden
        val engine = MockEngine {
            respond("{}", status, headersOf(HttpHeaders.ContentType, "application/json"))
        }
        val viewModel = filledViewModel(accounts, authentication(engine))
        viewModel.submit()
        awaitSubmit(viewModel)
        assertEquals(false, viewModel.accountPersisted.value)

        // Act
        status = HttpStatusCode.OK
        viewModel.submitInternal()

        // Assert
        assertTrue(viewModel.accountPersisted.value)
        assertNull(viewModel.submitError.value)
        assertEquals("", viewModel.ibanError.value)
        assertEquals(1, accounts.persisted.map { it.globalID }.distinct().size)
        assertEquals(false, accounts.persisted.last().syncForced)
        engine.close()
    }

    @Test
    fun `when a bank account with the same IBAN already exists, then submit does not create another`() = runTest {
        // Arrange
        useMainDispatcher()
        val accounts = FakeBankAccountContract()
        val iban = "IR820540102680020817909002"
        val existingId = "a7777777-7777-4777-8777-777777777777"
        accounts.persist(
            BankAccountPublicPortable(
                globalID = existingId,
                currency = "IRR",
                iban = iban,
				helperName = "Existing",
            ),
        )
        val viewModel = filledViewModel(accounts, FakeAuthentication())

        // Act
        viewModel.submitInternal()

        // Assert
        assertEquals("There is already a bank account with this IBAN", viewModel.ibanError.value)
        assertEquals(false, viewModel.accountPersisted.value)
        assertEquals(existingId, accounts.persisted.single().globalID)
        assertEquals("Existing", accounts.persisted.single().helperName)
        assertEquals(iban, accounts.persisted.single().iban)
    }

    private fun TestScope.useMainDispatcher() {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
    }

    private fun TestScope.awaitSubmit(viewModel: BankAccountFormViewModel) {
        val deadline = System.nanoTime() + 2_000_000_000L
        while (!viewModel.accountPersisted.value && viewModel.submitError.value == null && System.nanoTime() < deadline) {
            advanceUntilIdle()
            Thread.sleep(20)
        }
    }

    private fun filledViewModel(
        accounts: FakeBankAccountContract,
        authentication: AuthenticationContract,
    ): BankAccountFormViewModel {
        val mellat = BankEnterprisePublicPortable(globalID = "e5555555-5555-4555-8555-555555555555", name = "Mellat", bic = "BKMTIRTH")
        val rial = CurrencyPublicPortable(globalID = "f6666666-6666-4666-8666-666666666666", key = "IRR", name = "Iranian rial")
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
