package farayan.farabank.contracts

interface TokenStorageContract {
    suspend fun getRefreshToken(): String?
    suspend fun saveRefreshToken(token: String)
    suspend fun clearRefreshToken()
}