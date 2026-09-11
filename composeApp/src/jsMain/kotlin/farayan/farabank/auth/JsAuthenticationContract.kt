package farayan.farabank.auth

interface JsAuthenticationContract {
    suspend fun callback()
}