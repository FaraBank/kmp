@file:OptIn(ExperimentalWasmJsInterop::class)

package no1.farabank.modules.authenticate

import no1.farabank.BuildConfig
import no1.farabank.BuildConfig.API_URL
import no1.farabank.api.client.ClientConfiguration
import no1.farabank.api.client.CurrentPublicClient
import no1.farabank.api.model.LoggedInUser
import no1.farabank.commons.SessionState
import no1.farabank.modules.authentication.AuthenticationContract
import no1.farabank.modules.authentication.AuthenticationTokens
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

private fun digestSha256(data: Uint8Array): Promise<ArrayBuffer> = js("window.crypto.subtle.digest('SHA-256', data)")

// 32 random bytes, base64url without padding: 43 characters, the PKCE minimum.
private fun randomCodeVerifier(): String = js(
	"(function(){var bytes=new Uint8Array(32);crypto.getRandomValues(bytes);var binary='';for(var i=0;i<bytes.length;i++)binary+=String.fromCharCode(bytes[i]);return btoa(binary).replace(/\\+/g,'-').replace(/\\//g,'_').replace(/=+\$/g,'');})()"
)

private fun bytesToBase64Url(bytes: Uint8Array): String = js(
	"(function(bytes){var binary='';for(var i=0;i<bytes.length;i++)binary+=String.fromCharCode(bytes[i]);return btoa(binary).replace(/\\+/g,'-').replace(/\\//g,'_').replace(/=+\$/g,'');})(bytes)"
)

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
	@SerialName("refresh_expires_in") val refreshTokenExpiresIn: Int? = null,
	@SerialName("id_token") val idToken: String? = null,
	@SerialName("expires_in") val expiresIn: Int = 0,
	@SerialName("token_type") val tokenType: String = "",
	@SerialName("not-before-policy") val notBeforePolicy: Int = 0,
	@SerialName("session_state") val sessionState: String = "",
	@SerialName("scope") val scope: String = "",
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
		val codeVerifier = randomCodeVerifier()
		val codeChallenge = generateCodeChallenge(codeVerifier)

		saveRequestState(state)
		window.localStorage.setItem(PKCE_VERIFIER_KEY, codeVerifier)

		val authorizationUrl =
			"${BuildConfig.AUTH_REALM_URL}/protocol/openid-connect/auth" +
				"?client_id=${BuildConfig.AUTH_CLIENT_ID}" +
				"&redirect_uri=${encodeURIComponent(BuildConfig.AUTH_POST_LOGIN_URL)}" +
				"&response_type=code" +
				"&scope=openid" +
				"&state=$state" +
				"&code_challenge=${encodeURIComponent(codeChallenge)}" +
				"&code_challenge_method=S256"

		window.location.href = authorizationUrl
	}

	override suspend fun <T> runAuthenticated(
		action: suspend (client: ClientConfiguration) -> T
	): T {
		val tokens = loadTokens() ?: error("Authentication required")
		return action(authorizedClient(tokens.accessToken))
	}

	override fun logout() {
		clearTokens()
		clearUser()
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


	private fun clearUser() {
		window.localStorage.setItem(USER_KEY, "")
	}

	private fun authorizedClient(accessToken: String): ClientConfiguration = ClientConfiguration(
		baseUrl = API_URL,
		engine = Js,
		httpClientAuthorization = {
			defaultRequest {
				header("Authorization", "Bearer $accessToken")
			}
		}
	)

	@OptIn(ExperimentalWasmJsInterop::class)
	private suspend fun generateCodeChallenge(codeVerifier: String): String {
		val data = TextEncoder().encode(codeVerifier)
		val hash = digestSha256(data).await()
		return bytesToBase64Url(Uint8Array(hash))
	}

	@OptIn(ExperimentalWasmJsInterop::class)
	override suspend fun callback() {
		println("[callback] Started.")
		val currentPath = window.location.pathname
		val params = createUrlSearchParams(window.location.search)
		val code = params.get("code")
		val state = params.get("state")
		val error = params.get("error")

		if (!currentPath.contains("/oauth/callback") && code == null) {
			return
		}

		if (error != null) {
			println("OAuth error: $error")
			return
		}

		if (code != null) {
			val stateParam = params.get("state")

			val tokenEndpoint = "${BuildConfig.AUTH_REALM_URL.trimEnd('/')}/protocol/openid-connect/token"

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
				append(encodeURIComponent(BuildConfig.AUTH_CLIENT_ID))
				append("&code=")
				append(encodeURIComponent(code))
				append("&redirect_uri=")
				append(encodeURIComponent(BuildConfig.AUTH_POST_LOGIN_URL))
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
				runAuthenticated { config ->
					when (val user = CurrentPublicClient(config).getV1PublicCurrentProfile(BuildConfig.API_CLIENT_ID)) {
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
