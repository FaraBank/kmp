package farayan.farabank.commons

import farayan.farabank.api.model.LoggedInUser
import kotlinx.serialization.Serializable

@Serializable
sealed class SessionState {
    data class Authenticated(val user: LoggedInUser, val accessToken: String) : SessionState()
    object Unauthenticated : SessionState()
}
