package no1.farabank.modules.authenticate


interface AndroidAuthenticationContract {
    suspend fun loginEnd(response: Any?, exception: Throwable?, onEnd: (() -> Unit)?)
}