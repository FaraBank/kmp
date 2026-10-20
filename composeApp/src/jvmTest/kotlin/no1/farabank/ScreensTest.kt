package no1.farabank

import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.v2.runComposeUiTest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import no1.farabank.api.model.BankEnterprisePublicPortable
import no1.farabank.modules.authentication.AuthenticateScreen
import no1.farabank.modules.authentication.LoadingScreen
import no1.farabank.modules.bankaccount.form.BankAccountFormScreen
import no1.farabank.modules.bankaccount.form.BankAccountFormViewModel
import no1.farabank.testing.FakeAuthentication
import no1.farabank.testing.FakeBankEnterpriseContract
import no1.farabank.testing.WithTestOwners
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
    fun loadingScreenShowsTheSessionCheckMessage() = runComposeUiTest {
        setContent {
            LoadingScreen()
        }

        onNodeWithText("Checking if you are logged in or not...").assertIsDisplayed()
    }

    @Test
    fun loginButtonStartsAuthentication() = runComposeUiTest {
        val auth = FakeAuthentication()
        val viewModel = AppViewModel(auth)
        setContent {
            AuthenticateScreen(viewModel)
        }

        onNodeWithText("Login or Register").performClick()

        assertEquals(1, auth.loginCount)
    }

    @Test
    fun bankAccountFormEditsTheAccountName() = runComposeUiTest {
        startKoin {
            modules(module { viewModel { bankAccountFormViewModel() } })
        }
        setContent {
            WithTestOwners {
                BankAccountFormScreen()
            }
        }

        onNodeWithText("Name").assertIsDisplayed()
        onNodeWithTag("account-name").performTextInput("Household")
        onNodeWithTag("account-name").assertTextContains("Household")
    }

    @Test
    fun bankEnterprisePickerSearchesAndSelectsABank() = runComposeUiTest {
        startKoin {
            modules(module { viewModel { bankAccountFormViewModel() } })
        }
        setContent {
            WithTestOwners {
                BankAccountFormScreen()
            }
        }

        onNodeWithTag("bank-enterprise").performClick()
        waitForIdle()
        onNodeWithText("Mellat").assertIsDisplayed()
        onNodeWithText("Melli").assertIsDisplayed()

        onNodeWithTag("bank-search").performTextInput("BKMT")
        onNodeWithText("Mellat").assertIsDisplayed()
        onAllNodesWithText("Melli").assertCountEquals(0)

        onNodeWithText("Mellat").performClick()
        waitForIdle()

        onAllNodesWithText("Choose a bank").assertCountEquals(0)
        onNodeWithText("Mellat").assertIsDisplayed()
        onAllNodesWithText("Melli").assertCountEquals(0)
    }

    @Test
    fun localizedContentFollowsTheConfiguredLayoutDirection() = runComposeUiTest {
        setContent {
            LocalizedContent {
                Text(
                    text = LocalLayoutDirection.current.toString(),
                    modifier = Modifier.testTag("direction"),
                )
            }
        }

        onNodeWithTag("direction").assertTextEquals("Ltr")
    }

    private fun bankAccountFormViewModel(): BankAccountFormViewModel {
        return BankAccountFormViewModel(
            FakeBankEnterpriseContract(
                listOf(
                    BankEnterprisePublicPortable(globalID = "2", name = "Melli", bic = "MELIIRTH"),
                    BankEnterprisePublicPortable(globalID = "1", name = "Mellat", bic = "BKMTIRTH"),
                ),
            ),
        )
    }
}
