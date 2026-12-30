package no1.farabank.modules.authentication

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import no1.farabank.api.client.ClientConfiguration
import no1.farabank.commons.SessionState

interface AuthenticationContract {

    fun state(): SessionState

    /**
     * Emits the current session and later changes, including a server session that can no longer be refreshed.
     * Platforms that only read [state] on demand emit the current value once.
     */
    fun sessionFlow(): Flow<SessionState> = flowOf(state())

    /** The reason the last login did not end in a session, for platforms that finish it outside of [login]. */
    fun loginProblemFlow(): Flow<AuthenticationProblem?> = flowOf(null)

    /** Throws [AuthenticationProblemException] when the login fails, and a cancellation when the user dismisses it. */
    suspend fun login(callback: (() -> Unit)? = null)

    suspend fun <T> runAuthenticated(action: suspend (client: ClientConfiguration) -> T): T

    fun logout()

    /**
     * True when a token endpoint rejected the refresh token with OAuth error `invalid_grant`.
     */
    fun isInvalidGrant(error: String?): Boolean = error == "invalid_grant"

}