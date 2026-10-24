package no1.farabank.modules.authenticate

interface JsAuthenticationContract {
    suspend fun callback()
}
