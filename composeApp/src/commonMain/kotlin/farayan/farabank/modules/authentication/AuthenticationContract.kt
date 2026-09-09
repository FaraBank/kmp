package farayan.farabank.modules.authentication

import farayan.farabank.commons.SessionState

interface AuthenticationContract {

    suspend fun state(): SessionState

    suspend fun login(callback: (() -> Unit)? = null)

    suspend fun loginEnd(response: Any?, exception: Throwable?, onEnd: (()-> Unit)? = null)

    suspend fun <T> authenticated(action: (authenticationTokens: AuthenticationTokens) -> T): T

    fun logout()
}