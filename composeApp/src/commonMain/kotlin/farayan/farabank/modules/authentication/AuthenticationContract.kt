package farayan.farabank.modules.authentication

import farayan.farabank.commons.SessionState

interface AuthenticationContract {

    fun state(): SessionState

    suspend fun login(callback: (() -> Unit)? = null)

    suspend fun <T> runAuthenticated(action: suspend (authenticationTokens: AuthenticationTokens) -> T): T

    fun logout()
}