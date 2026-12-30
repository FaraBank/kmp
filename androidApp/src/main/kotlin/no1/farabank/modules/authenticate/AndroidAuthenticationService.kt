package no1.farabank.modules.authenticate

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.core.content.edit
import androidx.core.net.toUri
import no1.farabank.AuthCallbackActivity
import no1.farabank.BuildConfig.API_CLIENT_ID
import no1.farabank.BuildConfig.API_URL
import no1.farabank.BuildConfig.AUTH_POST_LOGIN_URL
import no1.farabank.BuildConfig.AUTH_CLIENT_ID
import no1.farabank.BuildConfig.AUTH_REALM_URL
import no1.farabank.api.apiClientConfiguration
import no1.farabank.api.client.ClientConfiguration
import no1.farabank.api.client.CurrentPublicClient
import no1.farabank.api.model.LoggedInUser
import no1.farabank.commons.SessionState
import no1.farabank.modules.authentication.AuthenticationContract
import no1.farabank.modules.authentication.AuthenticationProblem
import no1.farabank.modules.authentication.AuthenticationProblemException
import no1.farabank.settings.AppSettings
import io.ktor.client.plugins.defaultRequest
import io.ktor.client.request.header
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import org.json.JSONObject
import net.openid.appauth.AppAuthConfiguration
import net.openid.appauth.AuthState
import net.openid.appauth.AuthState.AuthStateAction
import net.openid.appauth.AuthorizationException
import net.openid.appauth.AuthorizationRequest
import net.openid.appauth.AuthorizationResponse
import net.openid.appauth.AuthorizationService
import net.openid.appauth.AuthorizationServiceConfiguration
import net.openid.appauth.CodeVerifierUtil
import net.openid.appauth.ResponseTypeValues
import net.openid.appauth.TokenResponse
import net.openid.appauth.connectivity.ConnectionBuilder
import java.net.HttpURLConnection
import java.net.URL
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

private const val PREFERENCES_NAME = "AUTH"
private const val AUTH_STATE_KEY = "AUTH_STATE"
private const val USER_DETAILS_KEY = "USER_DETAILS"
private const val AUTH_TAG = "Auth"

class AndroidAuthenticationService(
	private val context: Context,
	private val settings: AppSettings,
) : AuthenticationContract, AndroidAuthenticationContract {

	private val issuer = AUTH_REALM_URL.toUri()

	private val redirectUri = AUTH_POST_LOGIN_URL.toUri()

	val connectionBuilder = ConnectionBuilder { uri -> (URL(uri.toString()).openConnection() as HttpURLConnection) }

	private val authService = AuthorizationService(
		context,
		AppAuthConfiguration.Builder()
			.setConnectionBuilder(connectionBuilder)
			.build()
	)

	private val tokenMutex = Mutex()

	private val sessionState = MutableStateFlow<SessionState>(SessionState.Unauthenticated)

	/** The login that waits for [finishLogin], which [AuthCallbackActivity] calls when the browser is done. */
	private var pendingLogin: CompletableDeferred<Unit>? = null

	init {
		publishSession()
	}

	override fun sessionFlow(): Flow<SessionState> = sessionState.asStateFlow()

	override suspend fun login(callback: (() -> Unit)?) {
		// 1. Get Keycloak OIDC configuration
		val configuration = getConfig()

		// 2. Generate PKCE verifier
		val codeVerifier = CodeVerifierUtil.generateRandomCodeVerifier()

		// 3. Create authorization request
		val request = AuthorizationRequest.Builder(
			configuration,
			AUTH_CLIENT_ID,
			ResponseTypeValues.CODE,
			redirectUri
		)
			.setCodeVerifier(codeVerifier)
			.setScopes("openid", "profile", "email")
			.build()

		val login = CompletableDeferred<Unit>()
		pendingLogin?.cancel()
		pendingLogin = login
		authService.performAuthorizationRequest(
			request,
			PendingIntent.getActivity(context, 1001, Intent(context, AuthCallbackActivity::class.java), PendingIntent.FLAG_MUTABLE),
			PendingIntent.getActivity(context, 1002, Intent(context, AuthCallbackActivity::class.java), PendingIntent.FLAG_MUTABLE)
		)

		// 4. Wait until finishLogin reports the result
		login.await()
	}

	override fun state(): SessionState {
		val authState = getAuthState()
		val user = getLoggedInUser()
		return if (authState.isAuthorized && user != null) {
			SessionState.Authenticated(user)
		} else {
			SessionState.Unauthenticated
		}
	}

	private fun getLoggedInUser(): LoggedInUser? {
		val sharedPreferences = context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)
		val json = sharedPreferences.getString(USER_DETAILS_KEY, null)
		return json?.let { Json.decodeFromString<LoggedInUser>(json) }
	}

	override suspend fun finishLogin(response: Any?, exception: Throwable?, onEnd: (() -> Unit)?) {
		Log.i(AUTH_TAG, "login finish starts")
		if (response !is AuthorizationResponse) {
			when {
				exception == null -> Unit
				isDismissed(exception) -> pendingLogin?.cancel(CancellationException("Login was dismissed"))
				else -> pendingLogin?.completeExceptionally(exception)
			}
			return
		}
		// The authorization response carries the issuer configuration and client id.
		// Token refresh cannot be built without it.
		val authState = AuthState(response, null)
		authService.performTokenRequest(response.createTokenExchangeRequest()) { tokenResponse, ex ->
			if (tokenResponse == null) {
				Log.e(AUTH_TAG, "Token request failed", ex)
				pendingLogin?.completeExceptionally(ex ?: IllegalStateException("Token request failed"))
				onEnd?.invoke()
				return@performTokenRequest
			}
			Log.d(AUTH_TAG, "Token response received")
			persistState(authState, tokenResponse)
			runBlocking {
				val config = apiClientConfiguration(
					baseUrl = API_URL,
					languageTag = settings.languageTag(),
					httpClientAuthorization = {
						defaultRequest {
							header("Authorization", "Bearer ${tokenResponse.accessToken}")
						}
					}
				)

				val api = CurrentPublicClient(config)
				when (val user = api.getV1PublicCurrentProfile(API_CLIENT_ID)) {
					is CurrentPublicClient.GetV1PublicCurrentProfileResponseSuccess -> persistUser(user.body, onEnd)
					is CurrentPublicClient.GetV1PublicCurrentProfileResponseUnknownFailure -> {
						Log.e(AUTH_TAG, "Unable to get user details. ${user.statusCode}")
						pendingLogin?.completeExceptionally(
							AuthenticationProblemException(
								AuthenticationProblem.ofProfileStatus(user.statusCode),
								"Unable to get user details. ${user.statusCode}",
							)
						)
						onEnd?.invoke()
					}
				}
			}
		}
	}

	private fun persistUser(user: LoggedInUser, onEnd: (() -> Unit)?) {
		Log.i(AUTH_TAG, "persistUser")
		val sharedPreferences = context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)
		sharedPreferences.edit(commit = true) {
			putString(USER_DETAILS_KEY, Json.encodeToString(user))
		}
		publishSession()
		pendingLogin?.complete(Unit)
		onEnd?.invoke()
	}

	override suspend fun <T> runAuthenticated(action: suspend (clientConfiguration: ClientConfiguration) -> T): T {
		// Refresh is not cancelled with the caller. Keycloak rotates refresh tokens, and abandoning
		// an in-flight refresh (or starting a second one) reuses the old token and ends the session.
		val accessToken = try {
			withContext(NonCancellable) {
				tokenMutex.withLock { freshAccessToken() }
			}
		} catch (rejected: RefreshRejectedException) {
			Log.e(AUTH_TAG, "Refresh token rejected (code ${rejected.code}). Returning to login.", rejected.cause)
			logout()
			throw CancellationException("Session is not active")
		}

		val clientConfiguration = apiClientConfiguration(baseUrl = API_URL, languageTag = settings.languageTag(), httpClientAuthorization = {
			defaultRequest {
				header("Authorization", "Bearer $accessToken")
			}
		})
		return action(clientConfiguration)
	}

	private suspend fun freshAccessToken(): String {
		val authState = authStateWithConfiguration()
		return suspendCancellableCoroutine { continuation ->
			try {
				authState.performActionWithFreshTokens(authService, object : AuthStateAction {
					override fun execute(
						accessToken: String?,
						idToken: String?,
						ex: AuthorizationException?
					) {
						if (ex != null) {
							if (continuation.isActive) {
								val failure = if (isInvalidGrant(ex)) {
									RefreshRejectedException(ex.code, ex)
								} else {
									Log.e(AUTH_TAG, "Token refresh failed", ex)
									ex
								}
								continuation.resumeWithException(failure)
							}
							return
						}
						if (accessToken == null) {
							val failure = IllegalStateException("Access token is null")
							Log.e(AUTH_TAG, "Token refresh failed", failure)
							if (continuation.isActive) {
								continuation.resumeWithException(failure)
							}
							return
						}
						saveAuthState(authState)
						if (continuation.isActive) {
							continuation.resume(accessToken)
						}
					}
				})
			} catch (ex: Exception) {
				Log.e(AUTH_TAG, "Token refresh failed", ex)
				if (continuation.isActive) {
					continuation.resumeWithException(ex)
				}
			}
		}
	}

	override fun logout() {
		clearAuthState()
		clearUserDetails()
		publishSession()
	}

	private fun publishSession() {
		sessionState.value = state()
	}

	private fun clearUserDetails() {
		val sharedPreferences = context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)
		sharedPreferences.edit(commit = true) {
			remove(USER_DETAILS_KEY)
		}
	}

	private fun clearAuthState() {
		val sharedPreferences = context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)
		sharedPreferences.edit(commit = true) {
			remove(AUTH_STATE_KEY)
		}
	}

	private fun persistState(authState: AuthState, tokenResponse: TokenResponse) {
		authState.update(tokenResponse, null)
		saveAuthState(authState)
	}

	private fun saveAuthState(authState: AuthState) {
		val serialized = authState.jsonSerializeString()
		val sharedPreferences = context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)
		if (sharedPreferences.getString(AUTH_STATE_KEY, null) == serialized) {
			return
		}
		// A rotated refresh token is useless unless it reaches disk before the process dies.
		sharedPreferences.edit(commit = true) {
			putString(AUTH_STATE_KEY, serialized)
		}
	}

	/**
	 * Sessions saved before the authorization response was persisted can still refresh,
	 * once the issuer configuration is attached without dropping the existing tokens.
	 */
	private suspend fun authStateWithConfiguration(): AuthState {
		val current = getAuthState()
		if (!current.isAuthorized) {
			throw IllegalStateException("Authentication required")
		}
		if (current.lastAuthorizationResponse != null) {
			return current
		}

		val configuration = getConfig()
		val request = AuthorizationRequest.Builder(
			configuration,
			AUTH_CLIENT_ID,
			ResponseTypeValues.CODE,
			redirectUri
		)
			.setScopes("openid", "profile", "email")
			.build()
		val authorizationResponse = AuthorizationResponse.Builder(request).build()
		val json = JSONObject(current.jsonSerializeString())
		json.put("lastAuthorizationResponse", authorizationResponse.jsonSerialize())
		val restored = AuthState.jsonDeserialize(json.toString())
		saveAuthState(restored)
		return restored
	}

	private fun getAuthState(): AuthState {
		val sharedPreferences = context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)
		val json = sharedPreferences.getString(AUTH_STATE_KEY, null)
		val authState = json?.let { AuthState.jsonDeserialize(it) } ?: AuthState()
		return authState
	}

	private suspend fun getConfig(): AuthorizationServiceConfiguration = suspendCancellableCoroutine { continuation ->
		AuthorizationServiceConfiguration.fetchFromIssuer(
			issuer,
			{ configuration, ex ->
				if (configuration != null) {
					continuation.resume(configuration)
				} else {
					continuation.resumeWithException(ex ?: Exception("Unable to obtain Keycloak configuration"))
				}
			},
			connectionBuilder
		)
	}

	private fun isDismissed(exception: Throwable): Boolean =
		exception == AuthorizationException.GeneralErrors.USER_CANCELED_AUTH_FLOW ||
			exception == AuthorizationException.GeneralErrors.PROGRAM_CANCELED_AUTH_FLOW

	private fun isInvalidGrant(exception: AuthorizationException): Boolean {
		return exception.type == AuthorizationException.TYPE_OAUTH_TOKEN_ERROR &&
			exception.code == AuthorizationException.TokenRequestErrors.INVALID_GRANT.code
	}
}

private class RefreshRejectedException(
	val code: Int,
	cause: Throwable,
) : Exception(cause)