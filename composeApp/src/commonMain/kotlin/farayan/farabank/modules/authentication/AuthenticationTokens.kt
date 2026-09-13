package farayan.farabank.modules.authentication

data class AuthenticationTokens(val accessToken: String, val refreshToken: String, val idToken: String, val expires: Int)