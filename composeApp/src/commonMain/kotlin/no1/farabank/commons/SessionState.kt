package no1.farabank.commons

import no1.farabank.api.model.LoggedInUser
import kotlinx.serialization.Serializable

@Serializable
sealed class SessionState {
    data class Authenticated(val user: LoggedInUser, val accessToken: String) : SessionState()
    object Unauthenticated : SessionState()
}
