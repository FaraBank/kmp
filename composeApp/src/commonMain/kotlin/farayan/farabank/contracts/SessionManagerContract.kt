package farayan.farabank.contracts

import farayan.farabank.commons.SessionState

interface SessionManagerContract {
    suspend fun status() : SessionState
    suspend fun refresh()
    suspend fun login()
    suspend fun logout()
}