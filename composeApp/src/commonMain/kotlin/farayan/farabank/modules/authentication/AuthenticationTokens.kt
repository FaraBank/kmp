package farayan.farabank.modules.authentication

import kotlinx.serialization.Serializable

@Serializable
data class AuthenticationTokens(val accessToken: String, val refreshToken: String, val idToken: String, val expires: Int)