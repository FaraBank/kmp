package no1.farabank.modules.auth

interface JsAuthenticationContract {
    suspend fun callback()
}
