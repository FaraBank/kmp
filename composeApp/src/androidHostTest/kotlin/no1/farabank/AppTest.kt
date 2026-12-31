package no1.farabank

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import no1.farabank.modules.bankaccount.form.BankAccountFormViewModel
import no1.farabank.modules.dashboard.DashboardViewModel
import no1.farabank.settings.AppLanguage
import no1.farabank.settings.AppSettings
import no1.farabank.testing.FakeAuthentication
import no1.farabank.testing.FakeBankAccountContract
import no1.farabank.testing.FakeBankEnterpriseContract
import no1.farabank.testing.FakeCurrencyContract
import no1.farabank.testing.WithTestOwners
import no1.farabank.testing.authenticatedSession
import no1.farabank.testing.testSettings
import no1.farabank.vm.AppViewModel
import org.koin.core.context.GlobalContext
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module
import java.util.Locale
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@OptIn(ExperimentalTestApi::class, ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class AppTest {
    private val deviceLocale = Locale.getDefault()

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
        Locale.setDefault(deviceLocale)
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
        onAllNodesWithText("Creating bank account").assertCountEquals(1)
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

    @Test
    fun `when the app is opened for the first time, then onboarding comes before login`() = runComposeUiTest {
        // Arrange
        val settings = testSettings(onboardingCompleted = false)
        startApp(FakeAuthentication(), settings)
        setContent {
            WithTestOwners {
                App()
            }
        }
        waitForIdle()
        onNodeWithTag("onboarding").assertIsDisplayed()
        onAllNodesWithTag("scaffold-title").assertCountEquals(0)

        // Act
        onNodeWithTag("finish-onboarding").performClick()
        waitForIdle()

        // Assert
        onNodeWithText("Login or Register").assertIsDisplayed()
        assertTrue(settings.onboardingCompleted.value)
    }

    @Test
    fun `when Persian is chosen, then the app is translated and the drawer opens from the right`() = runComposeUiTest {
        // Arrange
        val settings = testSettings()
        startApp(FakeAuthentication(initialState = authenticatedSession()), settings)
        setContent {
            WithTestOwners {
                App()
            }
        }
        waitForIdle()
        onNodeWithTag("open-drawer").performClick()
        waitForIdle()
        val width = onRoot().getUnclippedBoundsInRoot().right
        val drawer = onNodeWithTag("drawer").getUnclippedBoundsInRoot()
        assertEquals(0.dp, drawer.left)
        val close = onNodeWithTag("close-drawer").getUnclippedBoundsInRoot()
        assertTrue(close.left > drawer.right / 2 && close.top < drawer.bottom / 2)
        for (tag in listOf("language-en-US", "language-fa-IR")) {
            val icon = onNodeWithTag(tag).getUnclippedBoundsInRoot()
            assertTrue(icon.right < drawer.right / 2 && icon.top > drawer.bottom / 2, tag)
        }
        val logout = onNodeWithTag("logout").getUnclippedBoundsInRoot()
        assertTrue(logout.left > drawer.right / 2 && logout.top > drawer.bottom / 2)

        // Act
        onNodeWithTag("language-fa-IR").performClick()
        waitForIdle()

        // Assert
        assertEquals(AppLanguage.Persian, settings.language.value)
        onNodeWithTag("scaffold-title").assertTextEquals("پیشخان")

        // Act
        onNodeWithTag("open-drawer").performClick()
        waitForIdle()

        // Assert
        assertEquals(width, onNodeWithTag("drawer").getUnclippedBoundsInRoot().right)

        // Act
        onNodeWithTag("close-drawer").performClick()
        waitForIdle()

        // Assert
        assertTrue(onNodeWithTag("drawer").getUnclippedBoundsInRoot().left >= width)
    }

    @Test
    fun `when log out is pressed in the drawer, then the login screen is shown`() = runComposeUiTest {
        // Arrange
        startApp(FakeAuthentication(initialState = authenticatedSession()))
        setContent {
            WithTestOwners {
                App()
            }
        }
        waitForIdle()
        onNodeWithTag("open-drawer").performClick()
        waitForIdle()

        // Act
        onNodeWithTag("logout").performClick()
        waitForIdle()

        // Assert
        onNodeWithText("Login or Register").assertIsDisplayed()
    }

    private fun startApp(auth: FakeAuthentication, settings: AppSettings = testSettings()) {
        startKoin {
            modules(
                module {
                    viewModel { AppViewModel(auth, settings) }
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
