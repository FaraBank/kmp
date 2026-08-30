package farayan.farabank.modules.authentication

import kotlinx.browser.localStorage

class JsTokenStorage : TokenStorageContract {
    override suspend fun getAccessToken(): String? {
        return localStorage.getItem("access_token")
    }

    override suspend fun getRefreshToken(): String? {
        return localStorage.getItem("refresh_token")
    }

    override suspend fun saveRefreshToken(token: String) {
        localStorage.setItem("refresh_token", token)
    }

    override suspend fun clearRefreshToken() {
        localStorage.removeItem("refresh_token")
    }
}