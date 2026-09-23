package farayan.farabank.modules.auth

interface JsAuthenticationContract {
    suspend fun callback()
}
