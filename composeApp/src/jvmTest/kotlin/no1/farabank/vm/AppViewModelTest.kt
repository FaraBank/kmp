package no1.farabank.vm

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import no1.farabank.api.client.ClientConfiguration
import no1.farabank.commons.SessionState
import no1.farabank.modules.authentication.AuthenticationContract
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
    fun loginDisablesTheButtonUntilThePromptFinishes() {
        val auth = GateAuthentication()
        val viewModel = AppViewModel(auth)

        viewModel.login()

        assertEquals(true, viewModel.loginInProgress.value)
        viewModel.login()
        assertEquals(1, auth.loginCount)

        val authenticated = authenticatedSession()
        auth.release.complete(authenticated)

        assertEquals(true, viewModel.loginInProgress.value)
        assertEquals(authenticated, viewModel.sessionState.value)

        viewModel.logout()
        assertEquals(false, viewModel.loginInProgress.value)
    }

    @Test
    fun cancelledLoginEnablesTheButton() {
        val auth = GateAuthentication(failWith = IllegalStateException("cancelled"))
        val viewModel = AppViewModel(auth)

        viewModel.login()
        assertEquals(true, viewModel.loginInProgress.value)

        auth.release.complete(SessionState.Unauthenticated)

        assertEquals(false, viewModel.loginInProgress.value)
        assertIs<SessionState.Unauthenticated>(viewModel.sessionState.value)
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

private class GateAuthentication(
    private val failWith: Exception? = null,
) : AuthenticationContract {
    var loginCount: Int = 0
    val release = CompletableDeferred<SessionState>()
    var session: SessionState = SessionState.Unauthenticated

    override fun state(): SessionState = session

    override suspend fun login(callback: (() -> Unit)?) {
        loginCount += 1
        session = release.await()
        failWith?.let { throw it }
        callback?.invoke()
    }

    override suspend fun <T> runAuthenticated(
        action: suspend (client: ClientConfiguration) -> T,
    ): T = error("unused")

    override fun logout() {
        session = SessionState.Unauthenticated
    }
}
