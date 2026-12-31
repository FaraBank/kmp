package no1.farabank.vm

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import no1.farabank.api.client.ClientConfiguration
import no1.farabank.commons.SessionState
import no1.farabank.modules.authentication.AuthenticationContract
import no1.farabank.modules.authentication.AuthenticationProblem
import no1.farabank.modules.authentication.AuthenticationProblemException
import no1.farabank.testing.FakeAuthentication
import no1.farabank.testing.authenticatedSession
import no1.farabank.testing.testSettings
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
    fun `when the view model starts, then it uses the authentication provider state`() {
        // Arrange
        val authenticated = authenticatedSession()
        val viewModel = AppViewModel(FakeAuthentication(initialState = authenticated), testSettings())

        // Act
        val session = viewModel.sessionState.value

        // Assert
        assertEquals(authenticated, session)
    }

    @Test
    fun `when checkState runs, then it reads the latest provider state`() {
        // Arrange
        val auth = FakeAuthentication()
        val viewModel = AppViewModel(auth, testSettings())
        val authenticated = authenticatedSession()
        auth.session = authenticated

        // Act
        viewModel.checkState()

        // Assert
        assertEquals(authenticated, viewModel.sessionState.value)
    }

    @Test
    fun `when login succeeds, then the authenticated session is published`() {
        // Arrange
        val authenticated = authenticatedSession()
        val auth = FakeAuthentication(loggedInState = authenticated)
        val viewModel = AppViewModel(auth, testSettings())

        // Act
        viewModel.login()

        // Assert
        assertEquals(1, auth.loginCount)
        assertEquals(authenticated, viewModel.sessionState.value)
    }

    @Test
    fun `when login is in progress, then the button stays disabled until logout`() {
        // Arrange
        val auth = GateAuthentication()
        val viewModel = AppViewModel(auth, testSettings())

        // Act
        viewModel.login()

        // Assert
        assertEquals(true, viewModel.loginInProgress.value)
        // Act
        viewModel.login()

        // Assert
        assertEquals(1, auth.loginCount)

        // Arrange
        val authenticated = authenticatedSession()

        // Act
        auth.release.complete(authenticated)

        // Assert
        assertEquals(true, viewModel.loginInProgress.value)
        assertEquals(authenticated, viewModel.sessionState.value)

        // Act
        viewModel.logout()

        // Assert
        assertEquals(false, viewModel.loginInProgress.value)
    }

    @Test
    fun `when login is cancelled, then the button is enabled`() {
        // Arrange
        val auth = GateAuthentication(failWith = IllegalStateException("cancelled"))
        val viewModel = AppViewModel(auth, testSettings())

        // Act
        viewModel.login()

        // Assert
        assertEquals(true, viewModel.loginInProgress.value)

        // Act
        auth.release.complete(SessionState.Unauthenticated)

        // Assert
        assertEquals(false, viewModel.loginInProgress.value)
        assertIs<SessionState.Unauthenticated>(viewModel.sessionState.value)
    }

    @Test
    fun `when the server refuses a signed-in user, then the problem is published`() {
        // Arrange
        val failure = AuthenticationProblemException(AuthenticationProblem.ofProfileStatus(204), "refused")
        val viewModel = AppViewModel(FakeAuthentication(loginFailure = failure), testSettings())

        // Act
        viewModel.login()

        // Assert
        assertEquals(AuthenticationProblem.Rejected, viewModel.loginProblem.value)
        assertEquals(false, viewModel.loginInProgress.value)
    }

    @Test
    fun `when login fails for another reason, then it is reported as unavailable`() {
        // Arrange
        val viewModel = AppViewModel(FakeAuthentication(loginFailure = IllegalStateException("offline")), testSettings())

        // Act
        viewModel.login()

        // Assert
        assertEquals(AuthenticationProblem.Unavailable, viewModel.loginProblem.value)
    }

    @Test
    fun `when the user dismisses the login, then no problem is shown`() {
        // Arrange
        val viewModel = AppViewModel(FakeAuthentication(loginFailure = CancellationException("dismissed")), testSettings())

        // Act
        viewModel.login()

        // Assert
        assertEquals(null, viewModel.loginProblem.value)
        assertEquals(false, viewModel.loginInProgress.value)
    }

    @Test
    fun `when logout runs, then the session is cleared`() {
        // Arrange
        val auth = FakeAuthentication(initialState = authenticatedSession())
        val viewModel = AppViewModel(auth, testSettings())

        // Act
        viewModel.logout()

        // Assert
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
