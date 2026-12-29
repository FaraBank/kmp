// Kotlin/Native rejects commas in names. They are kept to match the test names on the other platforms.
@file:Suppress("INVALID_CHARACTERS_NATIVE_ERROR")

package no1.farabank

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlin.time.TimeSource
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
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.mp.KoinPlatform
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test

@OptIn(ExperimentalTestApi::class, ExperimentalCoroutinesApi::class)
class AppUiTest {
    @BeforeTest
    fun setUp() {
        configureUiTestResources()
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
        if (KoinPlatform.getKoinOrNull() != null) {
            stopKoin()
        }
    }

    @Test
    fun `when the session is unauthenticated, then the login screen is shown`() = runAppUiTest {
        // Arrange
        startApp(FakeAuthentication())

        // Act
        showApp()
        waitForText("Login or Register")

        // Assert
        onNodeWithText("Login or Register").assertIsDisplayed()
    }

    @Test
    fun `when the session is authenticated, then the dashboard is shown`() = runAppUiTest {
        // Arrange
        startApp(FakeAuthentication(initialState = authenticatedSession()))

        // Act
        showApp()
        waitForText("Dashboard")
        waitForText("Add bank account")

        // Assert
        onAllNodesWithText("Dashboard").onFirst().assertIsDisplayed()
        onAllNodesWithText("Add bank account").onFirst().assertIsDisplayed()
        onNodeWithTag("open-drawer").assertIsDisplayed()
        onAllNodesWithText("Submit").assertCountEquals(0)
    }

    @Test
    fun `when login succeeds, then the dashboard is shown`() = runAppUiTest {
        // Arrange
        startApp(FakeAuthentication())
        showApp()
        waitForText("Login or Register")

        // Act
        onNodeWithText("Login or Register").performClick()
        waitForText("Dashboard")
        waitForText("Add bank account")

        // Assert
        onAllNodesWithText("Dashboard").onFirst().assertIsDisplayed()
        onAllNodesWithText("Add bank account").onFirst().assertIsDisplayed()
        onNodeWithTag("open-drawer").assertIsDisplayed()
    }

    @Test
    fun `when add bank account is pressed, then the form is shown`() = runAppUiTest {
        // Arrange
        startApp(FakeAuthentication(initialState = authenticatedSession()))
        showApp()
        waitForText("Add bank account")

        // Act
        onNodeWithTag("add-bank-account").performClick()
        waitForText("Creating...")

        // Assert
        onNodeWithText("Submit").assertIsDisplayed()
        onNodeWithTag("navigate-back").assertIsDisplayed()
        onNodeWithTag("scaffold-title").assertIsDisplayed()
    }

    @Test
    fun `when back is pressed on the form, then the dashboard is shown`() = runAppUiTest {
        // Arrange
        startApp(FakeAuthentication(initialState = authenticatedSession()))
        showApp()
        waitForText("Add bank account")
        onNodeWithTag("add-bank-account").performClick()
        waitForText("Creating...")

        // Act
        onNodeWithTag("navigate-back").performClick()
        waitForText("Add bank account")

        // Assert
        onNodeWithTag("add-bank-account").assertIsDisplayed()
        onAllNodesWithText("Submit").assertCountEquals(0)
    }

    private suspend fun ComposeUiTest.showApp() {
        setContent {
            WithTestOwners {
                App()
            }
        }
    }

    private suspend fun ComposeUiTest.waitForText(text: String) {
        val started = TimeSource.Monotonic.markNow()
        while (onAllNodes(hasText(text)).fetchSemanticsNodes(atLeastOneRootRequired = false).isEmpty()) {
            if (started.elapsedNow().inWholeMilliseconds > 5_000) {
                throw AssertionError("Timed out waiting for \"$text\"")
            }
            awaitIdle()
            delay(50)
        }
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
