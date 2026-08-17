package farayan.farabank.contracts

import farayan.farabank.commons.SessionState
import kotlinx.coroutines.flow.StateFlow

interface SessionManagerContract {
    val state: StateFlow<SessionState>

    suspend fun status() : SessionState
    suspend fun refresh()
    suspend fun login()
    suspend fun logout()
}