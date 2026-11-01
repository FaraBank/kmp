package no1.farabank.modules.authenticate


interface AndroidAuthenticationContract {
    suspend fun finishLogin(response: Any?, exception: Throwable?, onEnd: (() -> Unit)?)
}