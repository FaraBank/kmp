package no1.farabank.vm

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import no1.farabank.commons.SessionState
import no1.farabank.testing.FakeAuthentication
import no1.farabank.testing.authenticatedSession
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

@OptIn(ExperimentalCoroutinesApi::class)
class AppViewModelTest {
    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun startsFromTheAuthenticationProviderState() {
        val authenticated = authenticatedSession()
        val viewModel = AppViewModel(FakeAuthentication(initialState = authenticated))

        assertEquals(authenticated, viewModel.sessionState.value)
    }

    @Test
    fun checkStateReadsTheLatestProviderState() {
        val auth = FakeAuthentication()
        val viewModel = AppViewModel(auth)
        val authenticated = authenticatedSession()

        auth.session = authenticated
        viewModel.checkState()

        assertEquals(authenticated, viewModel.sessionState.value)
    }

    @Test
    fun loginPublishesTheAuthenticatedSession() {
        val authenticated = authenticatedSession()
        val auth = FakeAuthentication(loggedInState = authenticated)
        val viewModel = AppViewModel(auth)

        viewModel.login()

        assertEquals(1, auth.loginCount)
        assertEquals(authenticated, viewModel.sessionState.value)
    }

    @Test
    fun logoutClearsTheSession() {
        val auth = FakeAuthentication(initialState = authenticatedSession())
        val viewModel = AppViewModel(auth)

        viewModel.logout()

        assertEquals(1, auth.logoutCount)
        assertIs<SessionState.Unauthenticated>(viewModel.sessionState.value)
    }
}
