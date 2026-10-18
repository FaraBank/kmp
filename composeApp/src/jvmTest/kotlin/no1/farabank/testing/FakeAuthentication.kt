package no1.farabank.testing

import no1.farabank.api.model.LoggedInUser
import no1.farabank.commons.SessionState
import no1.farabank.modules.authentication.AuthenticationContract
import no1.farabank.modules.authentication.AuthenticationTokens

class FakeAuthentication(
    initialState: SessionState = SessionState.Unauthenticated,
    private val loggedInState: SessionState = authenticatedSession(),
) : AuthenticationContract {
    var session: SessionState = initialState
    var loginCount: Int = 0
    var logoutCount: Int = 0

    override fun state(): SessionState = session

    override suspend fun login(callback: (() -> Unit)?) {
        loginCount += 1
        session = loggedInState
        callback?.invoke()
    }

    override suspend fun <T> runAuthenticated(
        action: suspend (authenticationTokens: AuthenticationTokens) -> T,
    ): T = error("runAuthenticated is not used in this test")

    override fun logout() {
        logoutCount += 1
        session = SessionState.Unauthenticated
    }
}

fun authenticatedSession(
    name: String = "Ada",
    accessToken: String = "access-token",
): SessionState.Authenticated = SessionState.Authenticated(
    user = LoggedInUser(globalID = "user-1", name = name),
    accessToken = accessToken,
)
