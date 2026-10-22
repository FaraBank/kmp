package no1.farabank

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import no1.farabank.modules.bankaccount.form.BankAccountFormViewModel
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
    fun unauthenticatedSessionShowsTheLoginScreen() = runComposeUiTest {
        startApp(FakeAuthentication())
        setContent {
            WithTestOwners {
                App()
            }
        }
        waitForIdle()

        onNodeWithText("Login or Register").assertIsDisplayed()
    }

    @Test
    fun authenticatedSessionShowsTheHomeScreen() = runComposeUiTest {
        startApp(FakeAuthentication(initialState = authenticatedSession()))
        setContent {
            WithTestOwners {
                App()
            }
        }
        waitForIdle()

        onNodeWithText("Bank").assertIsDisplayed()
    }

    @Test
    fun loginNavigatesToTheHomeScreen() = runComposeUiTest {
        startApp(FakeAuthentication())
        setContent {
            WithTestOwners {
                App()
            }
        }
        waitForIdle()

        onNodeWithText("Login or Register").performClick()
        waitForIdle()

        onNodeWithText("Bank").assertIsDisplayed()
    }

    private fun startApp(auth: FakeAuthentication) {
        startKoin {
            modules(
                module {
                    viewModel { AppViewModel(auth) }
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
