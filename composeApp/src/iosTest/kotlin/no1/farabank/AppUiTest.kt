// Kotlin/Native rejects commas in names. They are kept to match the test names on the other platforms.
@file:Suppress("INVALID_CHARACTERS_NATIVE_ERROR")

package no1.farabank

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlin.time.TimeSource
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import no1.farabank.api.ApiRejectedException
import no1.farabank.modules.authentication.AuthenticationProblem
import no1.farabank.modules.authentication.AuthenticationProblemException
import no1.farabank.modules.bankaccount.form.BankAccountFormViewModel
import no1.farabank.modules.dashboard.DashboardViewModel
import no1.farabank.testing.FakeAuthentication
import no1.farabank.testing.FakeBankAccountContract
import no1.farabank.testing.FakeBankEnterpriseContract
import no1.farabank.testing.FakeCurrencyContract
import no1.farabank.testing.WithTestOwners
import no1.farabank.testing.authenticatedSession
import no1.farabank.testing.testSettings
import no1.farabank.vm.AppViewModel
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.mp.KoinPlatform
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module
import platform.Foundation.NSUserDefaults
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
        NSUserDefaults.standardUserDefaults.removeObjectForKey("AppleLanguages")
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
        waitForText("Creating bank account")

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
        waitForText("Creating bank account")

        // Act
        onNodeWithTag("navigate-back").performClick()
        waitForText("Add bank account")

        // Assert
        onNodeWithTag("add-bank-account").assertIsDisplayed()
        onAllNodesWithText("Submit").assertCountEquals(0)
    }

    @Test
    fun `when the server refuses a signed-in user, then the problem is shown until a retry succeeds`() = runAppUiTest {
        // Arrange
        val auth = FakeAuthentication(
            loginFailure = AuthenticationProblemException(AuthenticationProblem.Rejected, "refused"),
        )
        startApp(auth)
        showApp()
        waitForText("Login or Register")

        // Act
        onNodeWithText("Login or Register").performClick()
        waitForText("Retry")

        // Assert
        onNodeWithTag("login-problem").assertIsDisplayed()
        onNodeWithTag("login-problem").assertTextEquals("You are signed in, but the server refused your access. Please try again later.")
        onAllNodesWithText("Add bank account").assertCountEquals(0)

        // Act
        auth.loginFailure = null
        onNodeWithText("Retry").performClick()
        waitForText("Add bank account")

        // Assert
        onNodeWithTag("add-bank-account").assertIsDisplayed()
        onAllNodesWithTag("login-problem").assertCountEquals(0)
    }

    @Test
    fun `when login fails without an answer, then a connection problem is shown`() = runAppUiTest {
        // Arrange
        startApp(FakeAuthentication(loginFailure = IllegalStateException("offline")))
        showApp()
        waitForText("Login or Register")

        // Act
        onNodeWithText("Login or Register").performClick()
        waitForText("Retry")

        // Assert
        onNodeWithTag("login-problem").assertTextEquals("Could not complete the login because of a connection or server problem. Please try again.")
    }

    @Test
    fun `when the user dismisses the login, then no problem is shown`() = runAppUiTest {
        // Arrange
        startApp(FakeAuthentication(loginFailure = CancellationException("dismissed")))
        showApp()
        waitForText("Login or Register")

        // Act
        onNodeWithText("Login or Register").performClick()
        awaitIdle()

        // Assert
        onNodeWithText("Login or Register").assertIsEnabled()
        onAllNodesWithTag("login-problem").assertCountEquals(0)
    }

    @Test
    fun `when banks and currencies are refused, then the form says so`() = runAppUiTest {
        // Arrange
        startApp(
            FakeAuthentication(initialState = authenticatedSession()),
            loadFailure = ApiRejectedException("refused"),
        )
        showApp()
        waitForText("Add bank account")

        // Act
        onNodeWithTag("add-bank-account").performClick()
        waitForText("You are signed in, but the server refused to load banks and currencies. Please try again later.")

        // Assert
        onNodeWithTag("load-error").assertIsDisplayed()
        onNodeWithTag("navigate-back").assertIsDisplayed()
        onAllNodesWithText("Login or Register").assertCountEquals(0)
    }

    @Test
    fun `when Persian is chosen, then the app is translated`() = runAppUiTest {
        // Arrange
        startApp(FakeAuthentication(initialState = authenticatedSession()))
        showApp()
        waitForText("Dashboard")
        onNodeWithTag("open-drawer").performClick()
        awaitIdle()

        // Act
        onNodeWithTag("language-fa-IR").performClick()
        waitForText("پیشخان")

        // Assert
        onNodeWithTag("scaffold-title").assertTextEquals("پیشخان")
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

    private fun startApp(auth: FakeAuthentication, loadFailure: Exception? = null) {
        startKoin {
            modules(
                module {
                    viewModel { AppViewModel(auth, testSettings()) }
                    viewModel { DashboardViewModel(auth) }
                    viewModel {
                        BankAccountFormViewModel(
                            FakeBankAccountContract(),
                            FakeBankEnterpriseContract(loadFailure),
                            FakeCurrencyContract(loadFailure),
                            auth,
                        )
                    }
                },
            )
        }
    }
}
