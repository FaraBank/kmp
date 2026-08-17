package farayan.farabank.commons

sealed class SessionState {
    object Loading : SessionState()
    data class Authenticated(val userId: farabank., val accessToken: String) : SessionState()
    object RefreshNeeded : SessionState()
    object AuthenticationNeeded : SessionState()
}