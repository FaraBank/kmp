package farayan.farabank.auth

import farayan.farabank.EnvVals
import farayan.farabank.api.model.LoggedInUser
import farayan.farabank.commons.SessionState
import farayan.farabank.modules.authentication.AuthenticationContract
import farayan.farabank.modules.authentication.AuthenticationTokens
import kotlinx.browser.window
import kotlinx.coroutines.await
import kotlinx.serialization.json.Json
import org.w3c.dom.url.URLSearchParams
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

const val AUTH_STATE_KEY = "AUTH_STATE"
const val AUTH_DETAILS_KEY = "AUTH_DETAILS"
const val REQ_STATE_KEY = "REQ_STATE"

class JsAuthenticationService : AuthenticationContract, JsAuthenticationContract {

    override suspend fun state(): SessionState {
        val tokens = loadTokens()
        val user = loadUser()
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
            Json.encodeToString(state)
        )
    }

    private fun loadTokens(): AuthenticationTokens? {
        val json = window.sessionStorage.getItem(AUTH_STATE_KEY)
        if (json.isNullOrBlank()) {
            return null
        }
        val result = Json.decodeFromString<AuthenticationTokens>(json)
        return result
    }


    private fun clearTokens() {
        window.sessionStorage.setItem(AUTH_STATE_KEY, "")
    }

    private fun loadUser(): LoggedInUser? {
        val json = window.sessionStorage.getItem(AUTH_DETAILS_KEY)
        if (json.isNullOrBlank()) {
            return null
        }
        val result = Json.decodeFromString<LoggedInUser>(json)
        return result
    }

    private fun saveUser(user: LoggedInUser) {
        val json = Json.encodeToString(user)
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

    override suspend fun callback() {
        if (window.location.pathname != "/oauth/callback") {
            return
        }

        val params = URLSearchParams(window.location.search)

        val code = params.get("code")
        val state = params.get("state")
        val error = params.get("error")

        if (error != null) {
            // Process OAuth failure
            println("OAuth error: $error")
            return
        }

        if (code != null) {
            val stateParam = params.get("state")

            val tokenEndpoint = "${EnvVals.authUrl}/protocol/openid-connect/token"

            // The code_verifier must be the one generated during loginStart()
            val codeVerifier = window.localStorage.getItem("oauth_code_verifier")

            requireNotNull(codeVerifier) { "OAuth code_verifier not found" }

            // Optional: validate state against the value saved during loginStart()
            val savedState = window.localStorage.getItem("oauth_state")

            if (savedState != null && stateParam != savedState) {
                error("OAuth state mismatch")
            }

            // Exchange authorization code for tokens
            val body = buildString {
                append("grant_type=authorization_code")
                append("&client_id=")
                append(js("encodeURIComponent(clientId)") as String)
                append("&code=")
                append(js("encodeURIComponent(code)") as String)
                append("&redirect_uri=")
                append(js("encodeURIComponent(redirectUri)") as String)
                append("&code_verifier=")
                append(js("encodeURIComponent(codeVerifier)") as String)
            }

            val response = window.fetch(
                tokenEndpoint,
                js(
                    """
            {
                method: "POST",
                headers: {
                    "Content-Type": "application/x-www-form-urlencoded"
                },
                body: body
            }
            """
                )
            ).await()

            if (!response.ok) {
                val errorBody = response.text().await()
                error("OAuth token request failed: $errorBody")
            }

            val tokens = response.json().await()

            val accessToken = tokens.access_token as String
            val refreshToken = tokens.refresh_token as? String
            val idToken = tokens.id_token as? String
            val expiresIn = tokens.expires_in as? Number

            // Persist authentication result
            window.localStorage.setItem(
                "access_token",
                accessToken
            )

            refreshToken?.let {
                window.localStorage.setItem(
                    "refresh_token",
                    it
                )
            }

            idToken?.let {
                window.localStorage.setItem(
                    "id_token",
                    it
                )
            }

            expiresIn?.let {
                window.localStorage.setItem(
                    "expires_in",
                    it.toString()
                )
            }

            // PKCE/state values are single-use
            window.localStorage.removeItem("oauth_code_verifier")
            window.localStorage.removeItem("oauth_state")

            // Remove ?code=...&state=... from the browser URL
            window.history.replaceState(
                null,
                "",
                window.location.origin + window.location.pathname
            )
        }
    }
}

