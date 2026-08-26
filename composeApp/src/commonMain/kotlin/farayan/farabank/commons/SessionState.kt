package farayan.farabank.commons

import kotlinx.serialization.Serializable

@Serializable
sealed class SessionState {
    object Loading : SessionState()
    data class Authenticated(val user: farayan.farabank.api.models.LoggedInUser, val accessToken: String) : SessionState()
    object RefreshNeeded : SessionState()
    object AuthenticationNeeded : SessionState()
}