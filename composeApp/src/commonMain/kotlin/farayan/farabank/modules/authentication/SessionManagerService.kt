package farayan.farabank.modules.authentication

import farayan.farabank.api.models.LoggedInUser
import farayan.farabank.commons.SessionState

class SessionManagerService(
    private val keycloakAuth: KeycloakAuth,
    private val tokenStorageProvider: TokenStorageContract,
) : SessionManagerContract {

    override suspend fun status(): SessionState {
        val sessionState = keycloakAuth.state()
        val accessToken = tokenStorageProvider.getAccessToken()
        val refreshToken = tokenStorageProvider.getRefreshToken()
        if (accessToken.isNullOrBlank() && refreshToken.isNullOrBlank()) {
            return SessionState.AuthenticationNeeded
        }
        if (accessToken.isNullOrBlank() && refreshToken?.isNotBlank() == true) {
            return SessionState.RefreshNeeded
        }
        return SessionState.Authenticated(
            LoggedInUser("", "", "", "", null),
            accessToken = accessToken!!
        )
    }

    override suspend fun refresh() {
        TODO("Not yet implemented")
    }

    override suspend fun login() {
        keycloakAuth.loginStart();
    }

    override suspend fun logout() {
        TODO("Not yet implemented")
    }
}