package farayan.farabank.commons

import kotlinx.serialization.Serializable

@Serializable
sealed class SessionState {
    data class Authenticated(val user: farayan.farabank.api.models.LoggedInUser, val accessToken: String) : SessionState()
    object Unauthenticated : SessionState()
}