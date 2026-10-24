package no1.farabank.modules.authenticate

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import no1.farabank.api.client.ClientConfiguration
import no1.farabank.commons.SessionState
import no1.farabank.modules.authentication.AuthenticationContract

class JvmAuthenticationService : AuthenticationContract {
    private val sessionState = MutableStateFlow<SessionState>(SessionState.Unauthenticated)

    override fun sessionFlow(): Flow<SessionState> = sessionState.asStateFlow()

    override fun state(): SessionState = sessionState.value

    override suspend fun login(callback: (() -> Unit)?) {
        error("Desktop sign-in is not implemented")
    }

    override suspend fun <T> runAuthenticated(action: suspend (client: ClientConfiguration) -> T): T {
        error("Desktop sign-in is not implemented")
    }

    override fun logout() {
        sessionState.value = SessionState.Unauthenticated
    }
}
