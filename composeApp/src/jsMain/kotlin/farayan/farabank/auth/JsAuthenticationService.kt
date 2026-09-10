package farayan.farabank.auth

import farayan.farabank.EnvVals
import farayan.farabank.api.model.LoggedInUser
import farayan.farabank.commons.SessionState
import farayan.farabank.modules.authentication.AuthenticationContract
import farayan.farabank.modules.authentication.AuthenticationTokens
import kotlinx.browser.window
import org.w3c.dom.url.URLSearchParams
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

const val AUTH_STATE_KEY = "AUTH_STATE"
const val AUTH_DETAILS_KEY = "AUTH_DETAILS"
const val REQ_STATE_KEY = "REQ_STATE"

class JsAuthenticationService : AuthenticationContract {

    override suspend fun state(): SessionState {
        val tokens = loadTokens()
        val user = loadUser();
        return if (tokens != null && user != null) {
            SessionState.Authenticated(user, tokens.accessToken)
        } else {
            SessionState.Unauthenticated
        }
    }

    @OptIn(ExperimentalUuidApi::class)
    override suspend fun login(callback: (() -> Unit)?) {

        val state = Uuid.random().toString()
        saveState(state)

        val authorizationUrl =
            "${EnvVals.authUrl}/protocol/openid-connect/auth" +
                    "?client_id=${EnvVals.authClientId}" +
                    "&redirect_uri=${encodeURIComponent(EnvVals.authCallbackUrl)}" +
                    "&response_type=code" +
                    "&scope=openid" +
                    "&state=$state"

        window.location.href = authorizationUrl
    }

    override suspend fun loginEnd(
        response: Any?,
        exception: Throwable?,
        onEnd: (() -> Unit)?,
    ) {
        if (exception != null) {
            clearTokens()
            return
        }

        try {
            val parameters = URLSearchParams(window.location.search)

            val error = parameters.get("error")

            if (error != null) {
                clearTokens()
                return
            }

            val code = parameters.get("code") ?: return

            val returnedState = parameters.get("state")
            val savedState = loadState()

            if (returnedState != savedState) {
                clearTokens()
                return
            }

            val authenticationTokens = exchangeCodeForTokens(code)

            saveTokens(authenticationTokens)

            window.history.replaceState(
                null,
                "",
                window.location.pathname
            )

        } catch (e: Throwable) {
            clearTokens()
            throw e
        }
    }

    override suspend fun <T> authenticated(
        action: (authenticationTokens: AuthenticationTokens) -> T
    ): T {
        val authenticationTokens = loadTokens() ?: throw Exception()

        return action(authenticationTokens)
    }

    override fun logout() {
        TODO("Not yet implemented")
    }


    // ------------------------------------------------------------
    // Private methods
    // ------------------------------------------------------------

    private fun loadState(): String {
        return window.localStorage.getItem(REQ_STATE_KEY) ?: throw Exception("")
    }

    private fun saveState(state: String) {
        window.localStorage.setItem(REQ_STATE_KEY, state)
    }

    private fun saveTokens(state: AuthenticationTokens) {
        window.localStorage.setItem(
            AUTH_STATE_KEY,
            kotlinx.serialization.json.Json.encodeToString(state)
        )
    }

    private fun loadTokens(): AuthenticationTokens? {
        val json = window.sessionStorage.getItem(AUTH_STATE_KEY)
        if (json.isNullOrBlank()) {
            return null
        }
        val result = kotlinx.serialization.json.Json.decodeFromString<AuthenticationTokens>(json)
        return result
    }


    private fun clearTokens() {
        window.sessionStorage.setItem(AUTH_STATE_KEY , "")
    }

    private fun loadUser(): LoggedInUser? {
        val json = window.sessionStorage.getItem(AUTH_DETAILS_KEY)
        if (json.isNullOrBlank()) {
            return null
        }
        val result = kotlinx.serialization.json.Json.decodeFromString<LoggedInUser>(json)
        return result
    }

    private fun saveUser(user: LoggedInUser) {
        val json = kotlinx.serialization.json.Json.encodeToString(user)
        window.sessionStorage.setItem(AUTH_DETAILS_KEY, json)
    }

    private suspend fun exchangeCodeForTokens(
        code: String
    ): AuthenticationTokens {

        TODO(
            "Exchange authorization code with Keycloak token endpoint"
        )
    }


    private fun encodeURIComponent(value: String): String {
        return js(
            "encodeURIComponent(value)"
        ) as String
    }
}

