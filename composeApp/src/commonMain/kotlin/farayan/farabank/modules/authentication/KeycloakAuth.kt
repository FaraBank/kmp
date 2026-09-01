package farayan.farabank.modules.authentication

interface KeycloakAuth {
    suspend fun loginStart()
    suspend fun state()
}