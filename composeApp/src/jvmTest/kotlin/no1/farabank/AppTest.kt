package no1.farabank

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import no1.farabank.modules.bankaccount.form.BankAccountFormViewModel
import no1.farabank.modules.dashboard.DashboardViewModel
import no1.farabank.testing.FakeAuthentication
import no1.farabank.testing.FakeBankAccountContract
import no1.farabank.testing.FakeBankEnterpriseContract
import no1.farabank.testing.FakeCurrencyContract
import no1.farabank.testing.WithTestOwners
import no1.farabank.testing.authenticatedSession
import no1.farabank.vm.AppViewModel
import org.koin.core.context.GlobalContext
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test

@OptIn(ExperimentalTestApi::class, ExperimentalCoroutinesApi::class)
class AppTest {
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
    fun `when the session is unauthenticated, then the login screen is shown`() = runComposeUiTest {
        // Arrange
        startApp(FakeAuthentication())

        // Act
        setContent {
            WithTestOwners {
                App()
            }
        }
        waitForIdle()

        // Assert
        onNodeWithText("Login or Register").assertIsDisplayed()
    }

    @Test
    fun `when the session is authenticated, then the dashboard is shown`() = runComposeUiTest {
        // Arrange
        startApp(FakeAuthentication(initialState = authenticatedSession()))

        // Act
        setContent {
            WithTestOwners {
                App()
            }
        }
        waitForIdle()

        // Assert
        onAllNodesWithText("Dashboard").onFirst().assertIsDisplayed()
        onAllNodesWithText("Add bank account").onFirst().assertIsDisplayed()
        onNodeWithTag("open-drawer").assertIsDisplayed()
        onAllNodesWithText("Submit").assertCountEquals(0)
    }

    @Test
    fun `when login succeeds, then the dashboard is shown`() = runComposeUiTest {
        // Arrange
        startApp(FakeAuthentication())
        setContent {
            WithTestOwners {
                App()
            }
        }
        waitForIdle()

        // Act
        onNodeWithText("Login or Register").performClick()
        waitForIdle()

        // Assert
        onAllNodesWithText("Dashboard").onFirst().assertIsDisplayed()
        onAllNodesWithText("Add bank account").onFirst().assertIsDisplayed()
        onNodeWithTag("open-drawer").assertIsDisplayed()
    }

    @Test
    fun `when add bank account is pressed, then the form is shown`() = runComposeUiTest {
        // Arrange
        startApp(FakeAuthentication(initialState = authenticatedSession()))
        setContent {
            WithTestOwners {
                App()
            }
        }
        waitForIdle()

        // Act
        onNodeWithTag("add-bank-account").performClick()
        waitForIdle()

        // Assert
        onNodeWithText("Submit").assertIsDisplayed()
        onNodeWithTag("navigate-back").assertIsDisplayed()
        onNodeWithTag("scaffold-title").assertIsDisplayed()
    }

    @Test
    fun `when back is pressed on the form, then the dashboard is shown`() = runComposeUiTest {
        // Arrange
        startApp(FakeAuthentication(initialState = authenticatedSession()))
        setContent {
            WithTestOwners {
                App()
            }
        }
        waitForIdle()
        onNodeWithTag("add-bank-account").performClick()
        waitForIdle()

        // Act
        onNodeWithTag("navigate-back").performClick()
        waitForIdle()

        // Assert
        onNodeWithTag("add-bank-account").assertIsDisplayed()
        onAllNodesWithText("Submit").assertCountEquals(0)
    }

    private fun startApp(auth: FakeAuthentication) {
        startKoin {
            modules(
                module {
                    viewModel { AppViewModel(auth) }
                    viewModel { DashboardViewModel(auth) }
                    viewModel {
                        BankAccountFormViewModel(
                            FakeBankAccountContract(),
                            FakeBankEnterpriseContract(),
                            FakeCurrencyContract(),
                            auth,
                        )
                    }
                },
            )
        }
    }
}
