package no1.farabank

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import no1.farabank.api.model.BankEnterprisePublicPortable
import no1.farabank.controls.countryFlag
import no1.farabank.api.model.CurrencyPublicPortable
import no1.farabank.controls.BalanceEntry
import no1.farabank.controls.IbanEntry
import no1.farabank.controls.IbanMask
import no1.farabank.api.ApiRejectedException
import no1.farabank.modules.authentication.AuthenticateScreen
import no1.farabank.modules.authentication.AuthenticationProblem
import no1.farabank.modules.authentication.AuthenticationProblemException
import no1.farabank.modules.bankaccount.form.BankAccountFormScreen
import no1.farabank.modules.bankaccount.form.BankAccountFormViewModel
import no1.farabank.modules.splash.SplashScreen
import no1.farabank.testing.FakeAuthentication
import no1.farabank.testing.FakeBankAccountContract
import no1.farabank.testing.FakeBankEnterpriseContract
import no1.farabank.testing.FakeCurrencyContract
import no1.farabank.testing.WithTestOwners
import no1.farabank.testing.testSettings
import no1.farabank.vm.AppViewModel
import org.koin.core.context.GlobalContext
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class, ExperimentalCoroutinesApi::class)
class ScreensTest {
    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
        if (GlobalContext.getOrNull() != null) {
            stopKoin()
        }
    }

    @Test
    fun `when the session is being checked, then the splash is shown`() = runComposeUiTest {
        // Arrange
        // Act
        setContent {
            SplashScreen()
        }

        // Assert
        onNodeWithTag("splash").assertIsDisplayed()
    }

    @Test
    fun `when the login button is pressed, then authentication starts`() = runComposeUiTest {
        // Arrange
        val auth = FakeAuthentication()
        val viewModel = AppViewModel(auth, testSettings())
        setContent {
            AuthenticateScreen(viewModel)
        }

        // Act
        onNodeWithText("Login or Register").performClick()

        // Assert
        assertEquals(1, auth.loginCount)
    }

    @Test
    fun `when the server refuses a signed-in user, then the login page says so`() = runComposeUiTest {
        // Arrange
        val failure = AuthenticationProblemException(AuthenticationProblem.Rejected, "refused")
        val viewModel = AppViewModel(FakeAuthentication(loginFailure = failure), testSettings())
        setContent {
            AuthenticateScreen(viewModel)
        }

        // Act
        onNodeWithText("Login or Register").performClick()
        waitForIdle()

        // Assert
        onNodeWithTag("login-problem").assertTextEquals("You are signed in, but the server refused your access. Please try again later.")
        onNodeWithText("Retry").assertIsDisplayed()
    }

    @Test
    fun `when banks and currencies are refused, then the form says so`() = runComposeUiTest {
        // Arrange
        val refused = ApiRejectedException("refused")
        startKoin {
            modules(
                module {
                    viewModel {
                        BankAccountFormViewModel(
                            FakeBankAccountContract(),
                            FakeBankEnterpriseContract(failure = refused),
                            FakeCurrencyContract(failure = refused),
                            FakeAuthentication(),
                        )
                    }
                },
            )
        }

        // Act
        setContent {
            WithTestOwners {
                BankAccountFormScreen()
            }
        }
        waitForIdle()

        // Assert
        onNodeWithTag("load-error").assertTextEquals("You are signed in, but the server refused to load banks and currencies. Please try again later.")
        onNodeWithText("Submit").assertIsDisplayed()
    }

    @Test
    fun `when the bank account form opens, then the bank field is shown`() = runComposeUiTest {
        // Arrange
        startKoin {
            modules(module { viewModel { bankAccountFormViewModel() } })
        }
        setContent {
            WithTestOwners {
                BankAccountFormScreen()
            }
        }

        // Assert
        onNodeWithText("Bank *").assertIsDisplayed()
        onNodeWithText("Currency *").assertIsDisplayed()
        onNodeWithText("IBAN *").assertIsDisplayed()
        onNodeWithText("Optional details").assertIsDisplayed()
        onAllNodesWithText("Name").assertCountEquals(0)

        // Act
        onNodeWithText("Submit").performClick()

        // Assert
        onNodeWithText("Please select a bank enterprise").assertIsDisplayed()

        // Act
        onNodeWithTag("bank-enterprise").performClick()
        waitForIdle()
        onNodeWithText("Mellat").performClick()
        waitForIdle()

        // Assert
        onAllNodesWithText("Please select a bank enterprise").assertCountEquals(0)
        onNodeWithText("Mellat").assertIsDisplayed()
    }

    @Test
    fun `when optional details are requested, then they open`() = runComposeUiTest {
        // Arrange
        startKoin {
            modules(module { viewModel { bankAccountFormViewModel() } })
        }
        setContent {
            WithTestOwners {
                BankAccountFormScreen()
            }
        }

        // Act
        onNodeWithTag("optional-details").performClick()
        waitForIdle()

        // Assert
        onNodeWithText("Account Name").assertIsDisplayed()
        onNodeWithText("Holder Name").assertIsDisplayed()
        onNodeWithText("Customer ID").assertIsDisplayed()
        onNodeWithText("Comment").assertIsDisplayed()
        onNodeWithText("Balance").assertIsDisplayed()

        // Act
        onNodeWithTag("account-name").performTextInput("Salary")
        onNodeWithTag("holder-name").performTextInput("Ada")
        onNodeWithTag("customer-id").performTextInput("C-1")
        onNodeWithTag("comment").performTextInput("Rent")

        // Assert
        onNodeWithTag("account-name").assertTextEquals("Account Name", "Salary")
        onNodeWithTag("holder-name").assertTextEquals("Holder Name", "Ada")
        onNodeWithTag("customer-id").assertTextEquals("Customer ID", "C-1")
        onNodeWithTag("comment").assertTextEquals("Comment", "Rent")
    }

    @Test
    fun `when the app is right to left, then the customer number stays left to right`() = runComposeUiTest {
        // Arrange
        startKoin {
            modules(module { viewModel { bankAccountFormViewModel() } })
        }
        setContent {
            WithTestOwners {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    BankAccountFormScreen()
                }
            }
        }

        // Act
        onNodeWithTag("optional-details").performClick()
        waitForIdle()

        // Assert
        assertEquals(LayoutDirection.Ltr, onNodeWithTag("customer-id").fetchSemanticsNode().layoutInfo.layoutDirection)
        assertEquals(LayoutDirection.Rtl, onNodeWithTag("holder-name").fetchSemanticsNode().layoutInfo.layoutDirection)
    }

    @Test
    fun `when the page is right to left, then labels and errors of left to right inputs follow the page`() = runComposeUiTest {
        // Arrange
        setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Column(Modifier.width(400.dp)) {
                    IbanEntry(value = "", onValueChange = {}, label = { Text("iban label") }, error = "iban error")
                    BalanceEntry(value = "", onValueChange = {}, label = { Text("balance label") }, error = "balance error")
                }
            }
        }

        for (name in listOf("iban", "balance")) {
            // Act
            val input = onNodeWithTag(name)

            // Assert
            assertEquals(LayoutDirection.Ltr, input.fetchSemanticsNode().layoutInfo.layoutDirection)
            for (text in listOf("$name label", "$name error")) {
                val node = onNodeWithText(text, useUnmergedTree = true)
                assertEquals(LayoutDirection.Rtl, node.fetchSemanticsNode().layoutInfo.layoutDirection)
                assertTrue(node.getUnclippedBoundsInRoot().left > input.getUnclippedBoundsInRoot().right / 2, text)
            }
        }
    }

    @Test
    fun `when submitting fails, then the form stays open and says why`() = runComposeUiTest {
        // Arrange
        var left = false
        val form = bankAccountFormViewModel().apply {
            selectBankEnterprise(BankEnterprisePublicPortable(globalID = "e5555555-5555-4555-8555-555555555555", name = "Mellat"))
            selectCurrency(CurrencyPublicPortable(globalID = "f6666666-6666-4666-8666-666666666666", key = "IRR", name = "Iranian rial", flag = "IR", symbol = "Rl", orderIndex = 0))
            setIban("IR820540102680020817909002")
        }
        startKoin {
            modules(module { viewModel { form } })
        }
        setContent {
            WithTestOwners {
                BankAccountFormScreen(onAccountPersisted = { left = true })
            }
        }

        // Act
        onNodeWithText("Submit").performClick()
        waitForIdle()

        // Assert
        onNodeWithTag("submit-error").assertIsDisplayed()
        onNodeWithTag("iban").assertTextContains("IR82", substring = true)
        assertEquals(false, left)
    }

    @Test
    fun `when the form does not fit, then it scrolls and shows a scrollbar`() = runComposeUiTest {
        // Arrange
        startKoin {
            modules(module { viewModel { bankAccountFormViewModel() } })
        }
        setContent {
            WithTestOwners {
                Box(Modifier.height(500.dp)) {
                    BankAccountFormScreen()
                }
            }
        }
        onAllNodesWithTag("scrollbar").assertCountEquals(0)

        // Act
        onNodeWithTag("optional-details").performClick()
        waitForIdle()

        // Assert
        onNodeWithTag("scrollbar").assertIsDisplayed()
        onNodeWithText("Submit").assertIsNotDisplayed()

        // Act
        onNodeWithText("Submit").performScrollTo()

        // Assert
        onNodeWithText("Submit").assertIsDisplayed()
    }

    @Test
    fun `when a balance is typed, then digits are grouped and non-English numbers are converted`() = runComposeUiTest {
        // Arrange
        startKoin {
            modules(module { viewModel { bankAccountFormViewModel() } })
        }
        setContent {
            WithTestOwners {
                BankAccountFormScreen()
            }
        }

        // Act
        onNodeWithTag("optional-details").performClick()
        waitForIdle()
        onNodeWithTag("balance").performTextInput("۱۲۳۴٫۵")

        // Assert
        onNodeWithTag("balance").assertTextEquals("Balance", "1,234.5")
    }

    @Test
    fun `when a currency is searched, then it can be selected`() = runComposeUiTest {
        // Arrange
        startKoin {
            modules(module { viewModel { bankAccountFormViewModel() } })
        }
        setContent {
            WithTestOwners {
                BankAccountFormScreen()
            }
        }

        // Act
        onNodeWithText("Submit").performClick()

        // Assert
        onNodeWithText("Please select a currency").assertIsDisplayed()

        // Act
        onNodeWithTag("currency").performClick()
        waitForIdle()

        // Assert
        onNodeWithText(rial.listLabel()).assertIsDisplayed()
        onNodeWithText(dollar.listLabel()).assertIsDisplayed()
        onNodeWithText(euro.listLabel()).assertIsDisplayed()
        onNodeWithText(pound.listLabel()).assertIsDisplayed()

        // Act
        onNodeWithTag("currency-search").performTextInput("GBP")

        // Assert
        onNodeWithText(pound.listLabel()).assertIsDisplayed()
        onAllNodesWithText(euro.listLabel()).assertCountEquals(0)

        // Act
        onNodeWithText(pound.listLabel()).performClick()
        waitForIdle()

        // Assert
        onAllNodesWithText("Choose a currency").assertCountEquals(0)
        onAllNodesWithText("Please select a currency").assertCountEquals(0)
        onNodeWithText(pound.fieldLabel()).assertIsDisplayed()
        onAllNodesWithText(euro.listLabel()).assertCountEquals(0)
        onNodeWithTag("currency-flag").assertTextEquals("GB")

        // Act
        onNodeWithTag("optional-details").performClick()
        waitForIdle()

        // Assert
        onNodeWithTag("balance-symbol").assertTextEquals("P")
    }

    @Test
    fun `when an IBAN is typed, then the text is formatted`() = runComposeUiTest {
        // Arrange
        startKoin {
            modules(module { viewModel { bankAccountFormViewModel() } })
        }
        setContent {
            WithTestOwners {
                BankAccountFormScreen()
            }
        }

        // Act
        onNodeWithTag("iban").performTextInput("ir8205")

        // Assert
        onNodeWithTag("iban").assertTextEquals("IBAN *", "IR8205-0000-0000-0000-0000-0000")
        onNodeWithTag("iban-flag").assertTextEquals(countryFlag("IR")!!)
    }

    @Test
    fun `when focus leaves the IBAN field, then the value is checked`() = runComposeUiTest {
        // Arrange
        setContent {
            WithTestOwners {
                var text by remember { mutableStateOf("") }
                Column {
                    IbanEntry(
                        value = text,
                        onValueChange = { text = it },
                        label = { Text("IBAN *") },
                    )
                    TextField(
                        value = "",
                        onValueChange = {},
                        modifier = Modifier.testTag("away"),
                        label = { Text("Away") },
                    )
                }
            }
        }

        // Act
        onNodeWithTag("iban").performClick()
        onNodeWithTag("away").performClick()

        // Assert
        onNodeWithText("IBAN needed").assertIsDisplayed()

        // Act
        onNodeWithTag("iban").performTextInput("IR")
        onNodeWithTag("away").performClick()

        // Assert
        onNodeWithText(IbanMask.PATTERN).assertIsDisplayed()

        // Act
        onNodeWithTag("iban").performTextReplacement("ir820540102680020817909002")
        onNodeWithTag("away").performClick()

        // Assert
        onAllNodesWithText("IBAN needed").assertCountEquals(0)
        onAllNodesWithText(IbanMask.PATTERN).assertCountEquals(0)
    }

    @Test
    fun `when submit fails, then the IBAN error is shown`() = runComposeUiTest {
        // Arrange
        // Act
        setContent {
            WithTestOwners {
                IbanEntry(
                    value = "",
                    onValueChange = {},
                    label = { Text("IBAN *") },
                    error = "Enter a supported IBAN.",
                )
            }
        }

        // Assert
        onNodeWithText("Enter a supported IBAN.").assertIsDisplayed()
        onAllNodesWithText("IBAN needed").assertCountEquals(0)
    }

    @Test
    fun `when a bank is searched, then it can be selected`() = runComposeUiTest {
        // Arrange
        startKoin {
            modules(module { viewModel { bankAccountFormViewModel() } })
        }
        setContent {
            WithTestOwners {
                BankAccountFormScreen()
            }
        }

        // Act
        onNodeWithTag("bank-enterprise").performClick()
        waitForIdle()

        // Assert
        onNodeWithText("Mellat").assertIsDisplayed()
        onNodeWithText("Melli").assertIsDisplayed()

        // Act
        onNodeWithTag("bank-search").performTextInput("BKMT")

        // Assert
        onNodeWithText("Mellat").assertIsDisplayed()
        onAllNodesWithText("Melli").assertCountEquals(0)

        // Act
        onNodeWithText("Mellat").performClick()
        waitForIdle()

        // Assert
        onAllNodesWithText("Choose a bank").assertCountEquals(0)
        onNodeWithText("Mellat").assertIsDisplayed()
        onAllNodesWithText("Melli").assertCountEquals(0)
    }

    @Test
    fun `when content is localized, then it follows the configured layout direction`() = runComposeUiTest {
        // Arrange
        // Act
        setContent {
            LocalizedContent {
                Text(
                    text = LocalLayoutDirection.current.toString(),
                    modifier = Modifier.testTag("direction"),
                )
            }
        }

        // Assert
        onNodeWithTag("direction").assertTextEquals("Ltr")
    }

    private fun bankAccountFormViewModel(): BankAccountFormViewModel {
        return BankAccountFormViewModel(
            FakeBankAccountContract(),
            FakeBankEnterpriseContract(
                listOf(
                    BankEnterprisePublicPortable(globalID = "11111111-1111-4111-8111-111111111111", name = "Melli", bic = "MELIIRTH"),
                    BankEnterprisePublicPortable(globalID = "22222222-2222-4222-8222-222222222222", name = "Mellat", bic = "BKMTIRTH"),
                ),
            ),
            FakeCurrencyContract(listOf(rial, dollar, euro, pound)),
            FakeAuthentication(),
        )
    }

    private fun CurrencyPublicPortable.listLabel(): String = "$symbol $flag $key $name"

    private fun CurrencyPublicPortable.fieldLabel(): String = "$symbol $key $name"

    private companion object {
        val rial = CurrencyPublicPortable(globalID = "33333333-3333-4333-8333-333333333333", symbol = "Rl", flag = "IR", key = "IRR", name = "Iranian rial", orderIndex = 0)
        val dollar = CurrencyPublicPortable(globalID = "44444444-4444-4444-8444-444444444444", symbol = "$", flag = "US", key = "USD", name = "US dollar", orderIndex = 1)
        val euro = CurrencyPublicPortable(globalID = "55555555-5555-4555-8555-555555555555", symbol = "E", flag = "EU", key = "EUR", name = "Euro", orderIndex = 2)
        val pound = CurrencyPublicPortable(globalID = "66666666-6666-4666-8666-666666666666", symbol = "P", flag = "GB", key = "GBP", name = "Pound sterling", orderIndex = 3)
    }
}
