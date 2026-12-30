package no1.farabank.testing

import no1.farabank.api.model.LoggedInUser
import no1.farabank.commons.SessionState
import no1.farabank.api.client.ClientConfiguration
import no1.farabank.modules.authentication.AuthenticationContract

class FakeAuthentication(
    initialState: SessionState = SessionState.Unauthenticated,
    private val loggedInState: SessionState = authenticatedSession(),
    private val clientConfiguration: ClientConfiguration? = null,
    private val loginFailure: Exception? = null,
) : AuthenticationContract {
    var session: SessionState = initialState
    var loginCount: Int = 0
    var logoutCount: Int = 0

    override fun state(): SessionState = session

    override suspend fun login(callback: (() -> Unit)?) {
        loginCount += 1
        loginFailure?.let { throw it }
        session = loggedInState
        callback?.invoke()
    }

    override suspend fun <T> runAuthenticated(
        action: suspend (client: ClientConfiguration) -> T,
    ): T {
        val configuration = clientConfiguration ?: error("runAuthenticated is not used in this test")
        return action(configuration)
    }

    override fun logout() {
        logoutCount += 1
        session = SessionState.Unauthenticated
    }
}

fun authenticatedSession(
    name: String = "Ada",
    accessToken: String = "access-token",
): SessionState.Authenticated = SessionState.Authenticated(
    user = LoggedInUser(globalID = "9e1a8891-9647-42f0-b66d-029be31b2c09", name = name),
)
