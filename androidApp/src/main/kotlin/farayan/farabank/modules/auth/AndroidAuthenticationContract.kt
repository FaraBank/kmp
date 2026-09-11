package farayan.farabank.modules.auth


interface AndroidAuthenticationContract {
    suspend fun loginEnd(response: Any?, exception: Throwable?, onEnd: (() -> Unit)?)
}