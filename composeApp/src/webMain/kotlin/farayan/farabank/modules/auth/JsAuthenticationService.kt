package farayan.farabank.modules.auth

import farayan.farabank.EnvVals
import farayan.farabank.EnvVals.apiUrl
import farayan.farabank.api.client.ClientConfiguration
import farayan.farabank.api.client.CurrentPublicClient
import farayan.farabank.api.model.LoggedInUser
import farayan.farabank.commons.SessionState
import farayan.farabank.modules.authentication.AuthenticationContract
import farayan.farabank.modules.authentication.AuthenticationTokens
import io.ktor.client.engine.js.Js
import io.ktor.client.plugins.defaultRequest
import io.ktor.client.request.header
import kotlinx.browser.window
import kotlinx.coroutines.await
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.khronos.webgl.ArrayBuffer
import org.khronos.webgl.Uint8Array
import org.khronos.webgl.get
import org.w3c.dom.url.URLSearchParams
import org.w3c.fetch.Response
import kotlin.js.ExperimentalWasmJsInterop
import kotlin.js.JsAny
import kotlin.js.Promise
import kotlin.js.js
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

@OptIn(ExperimentalWasmJsInterop::class)
external class TextEncoder : JsAny {
    fun encode(s: String): Uint8Array
}

external fun encodeURIComponent(uri: String): String

private fun getRandomValues(array: Uint8Array): Unit = js("window.crypto.getRandomValues(array)")

private fun digestSha256(data: Uint8Array): Promise<ArrayBuffer> = js("window.crypto.subtle.digest('SHA-256', data)")

private fun btoa(binary: String): String = js("window.btoa(binary)")

private fun fetchToken(endpoint: String, body: String): Promise<Response> =
    js("window.fetch(endpoint, { method: 'POST', headers: { 'Content-Type': 'application/x-www-form-urlencoded' }, body: body })")

private fun createUrlSearchParams(search: String): URLSearchParams = js("new URLSearchParams(search)")

const val TOKENS_KEY = "TOKENS"
const val USER_KEY = "USER"
const val REQ_STATE_KEY = "oauth_state"
const val PKCE_VERIFIER_KEY = "oauth_code_verifier"

@Serializable
private data class OAuthTokenResponse(
    @SerialName("access_token") val accessToken: String,
    @SerialName("refresh_token") val refreshToken: String? = null,
    @SerialName("id_token") val idToken: String? = null,
    @SerialName("expires_in") val expiresIn: Int = 0
)

class JsAuthenticationService : AuthenticationContract, JsAuthenticationContract {

    override fun state(): SessionState {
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
        val codeVerifier = generateCodeVerifier()
        val codeChallenge = generateCodeChallenge(codeVerifier)

        saveRequestState(state)
        window.localStorage.setItem(PKCE_VERIFIER_KEY, codeVerifier)

        val authorizationUrl =
            "${EnvVals.authUrl}/protocol/openid-connect/auth" +
                    "?client_id=${EnvVals.authClientId}" +
                    "&redirect_uri=${encodeURIComponent(EnvVals.authCallbackUrl)}" +
                    "&response_type=code" +
                    "&scope=openid" +
                    "&state=$state" +
                    "&code_challenge=$codeChallenge" +
                    "&code_challenge_method=S256"

        window.location.href = authorizationUrl
    }

    override suspend fun <T> runAuthenticated(
        action: suspend (authenticationTokens: AuthenticationTokens) -> T
    ): T {
        val authenticationTokens = loadTokens() ?: throw IllegalStateException("loadTokens() returned null")

        return action(authenticationTokens)
    }

    override fun logout() {
        TODO("Not yet implemented")
    }


    // ------------------------------------------------------------
    // Private methods
    // ------------------------------------------------------------

    private fun loadRequestState(): String? {
        return window.localStorage.getItem(REQ_STATE_KEY)
    }

    private fun saveRequestState(state: String) {
        window.localStorage.setItem(REQ_STATE_KEY, state)
    }

    private fun saveTokens(state: AuthenticationTokens) {
        val json = Json.encodeToString(state)
        window.localStorage.setItem(TOKENS_KEY, json)
    }

    private fun loadTokens(): AuthenticationTokens? {
        val json = window.localStorage.getItem(TOKENS_KEY)
        if (json.isNullOrBlank()) {
            return null
        }
        val result = Json.decodeFromString<AuthenticationTokens>(json)
        return result
    }


    private fun clearTokens() {
        window.localStorage.setItem(TOKENS_KEY, "")
    }

    private fun loadUser(): LoggedInUser? {
        val json = window.localStorage.getItem(USER_KEY)
        if (json.isNullOrBlank()) {
            return null
        }
        val result = Json.decodeFromString<LoggedInUser>(json)
        return result
    }

    private fun saveUser(user: LoggedInUser) {
        val json = Json.encodeToString(user)
        window.localStorage.setItem(USER_KEY, json)
    }

    private fun generateCodeVerifier(): String {
        val charset = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz012343041289-._~"
        val array = Uint8Array(64)
        getRandomValues(array)
        var result = ""
        for (i in 0 until array.length) {
            val byte = array[i].toInt()
            result += charset[byte % charset.length]
        }
        return result
    }

    @OptIn(ExperimentalWasmJsInterop::class)
    private suspend fun generateCodeChallenge(codeVerifier: String): String {
        val data = TextEncoder().encode(codeVerifier)
        val hashPromise = digestSha256(data)
        val hash = hashPromise.await()
        val uint8Array = Uint8Array(hash)

        var binary = ""
        for (i in 0 until uint8Array.length) {
            binary += uint8Array[i].toInt().toChar()
        }

        val base64 = btoa(binary)
        return base64
            .replace("+", "-")
            .replace("/", "_")
            .replace("=", "")
    }

    override suspend fun callback() {
        println("[callback] Started.")
        val currentPath = window.location.pathname
        val params = createUrlSearchParams(window.location.search)
        val code = params.get("code")
        val state = params.get("state")
        val error = params.get("error")

        if (!currentPath.contains("/oauth/callback") && code == null) {
            println("[callback] Finished because of unrelated path: $currentPath")
            return
        }

        if (error != null) {
            println("OAuth error: $error")
            return
        }

        if (code != null) {
            val stateParam = params.get("state")

            val tokenEndpoint = "${EnvVals.authUrl}/protocol/openid-connect/token"

            // The code_verifier must be the one generated during loginStart()
            val codeVerifier = window.localStorage.getItem(PKCE_VERIFIER_KEY)

            requireNotNull(codeVerifier) { "OAuth code_verifier not found" }

            // Optional: validate state against the value saved during loginStart()
            val savedState = loadRequestState() ?: throw Exception()

            if (stateParam != savedState) {
                error("OAuth state mismatch")
            }

            // Exchange authorization code for tokens
            val body = buildString {
                append("grant_type=authorization_code")
                append("&client_id=")
                append(encodeURIComponent(EnvVals.authClientId))
                append("&code=")
                append(encodeURIComponent(code))
                append("&redirect_uri=")
                append(encodeURIComponent(EnvVals.authCallbackUrl))
                append("&code_verifier=")
                append(encodeURIComponent(codeVerifier))
            }

            val response = fetchToken(tokenEndpoint, body).await()

            if (!response.ok) {
                val errorBody = response.text().await().toString()
                error("OAuth token request failed: $errorBody")
            }

            val responseText = response.text().await().toString()
            val tokenResponse = Json.decodeFromString<OAuthTokenResponse>(responseText)
            val authTokens = AuthenticationTokens(
                tokenResponse.accessToken,
                tokenResponse.refreshToken ?: "",
                tokenResponse.idToken ?: "",
                tokenResponse.expiresIn
            )
            saveTokens(authTokens)

            // PKCE/state values are single-use
            window.localStorage.removeItem(PKCE_VERIFIER_KEY)
            window.localStorage.removeItem(REQ_STATE_KEY)

            // Remove ?code=...&state=... from the browser URL
            window.history.replaceState(
                null,
                "",
                window.location.origin + window.location.pathname
            )

            try {
                runAuthenticated { tokens ->
                    val config = ClientConfiguration(
                        baseUrl = apiUrl,
                        engine = Js,
                        httpClientAuthorization = {
                            defaultRequest {
                                header(
                                    "Authorization",
                                    "Bearer ${tokens.accessToken}"
                                )
                            }
                        }
                    )
                    when (val user = CurrentPublicClient(config).getV1PublicCurrentProfile(EnvVals.apiClientId)) {
                        is CurrentPublicClient.GetV1PublicCurrentProfileResponseSuccess -> {
                            saveUser(user.body)
                        }

                        else -> {
                            println("runAuthenticated FAILED: ${user::class.simpleName}")
                        }
                    }
                }
            } catch (e: Throwable) {
                println("runAuthenticated FAILED: ${e::class.simpleName}")
                println("message: ${e.message}")
                e.printStackTrace()
            }
        }
    }
}
