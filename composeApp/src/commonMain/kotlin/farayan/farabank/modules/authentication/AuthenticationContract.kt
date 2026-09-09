package farayan.farabank.modules.authentication

import farayan.farabank.commons.SessionState

interface AuthenticationContract {

    suspend fun state() : SessionState

    suspend fun loginStart()

    suspend fun loginFinish(response: Any?, exception: Throwable?)

    suspend fun <T>authenticated(action: (authenticationTokens: AuthenticationTokens)-> T) : T
}