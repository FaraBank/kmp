package farayan.farabank.contracts

interface TokenStorageContract {
    suspend fun getAccessToken(): String?
    suspend fun getRefreshToken(): String?
    suspend fun saveRefreshToken(token: String)
    suspend fun clearRefreshToken()
}