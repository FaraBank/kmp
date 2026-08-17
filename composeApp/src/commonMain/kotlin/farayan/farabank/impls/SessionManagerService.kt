package farayan.farabank.impls

import farayan.farabank.commons.SessionState
import farayan.farabank.contracts.SessionManagerContract
import farayan.farabank.contracts.TokenStorageContract
import kotlinx.coroutines.flow.StateFlow

class SessionManagerService(tokenStorageProvider: TokenStorageContract, override val state: StateFlow<SessionState>) : SessionManagerContract {
    override suspend fun status(): SessionState {
        TODO("Not yet implemented")
    }

    override suspend fun refresh() {
        TODO("Not yet implemented")
    }

    override suspend fun login() {
        TODO("Not yet implemented")
    }

    override suspend fun logout() {
        TODO("Not yet implemented")
    }
}