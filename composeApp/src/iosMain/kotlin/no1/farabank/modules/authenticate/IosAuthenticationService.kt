package no1.farabank.modules.authenticate

import cocoapods.AppAuth.OIDAuthState
import cocoapods.AppAuth.OIDErrorCodeOAuthTokenInvalidGrant
import cocoapods.AppAuth.OIDExternalUserAgentSessionProtocol
import cocoapods.AppAuth.OIDOAuthTokenErrorDomain
import cocoapods.AppAuth.OIDAuthorizationRequest
import cocoapods.AppAuth.OIDAuthorizationResponse
import cocoapods.AppAuth.OIDAuthorizationService
import cocoapods.AppAuth.OIDResponseTypeCode
import cocoapods.AppAuth.OIDScopeEmail
import cocoapods.AppAuth.OIDScopeOpenID
import cocoapods.AppAuth.OIDScopeProfile
import cocoapods.AppAuth.OIDServiceConfiguration
import cocoapods.AppAuth.authStateByPresentingAuthorizationRequest
import io.ktor.client.engine.darwin.Darwin
import io.ktor.client.plugins.defaultRequest
import io.ktor.client.request.header
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CancellableContinuation
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.serialization.json.Json
import no1.farabank.BuildConfig.API_CLIENT_ID
import no1.farabank.BuildConfig.API_URL
import no1.farabank.BuildConfig.AUTH_CALLBACK_URL
import no1.farabank.BuildConfig.AUTH_CLIENT_ID
import no1.farabank.BuildConfig.AUTH_REALM_URL
import no1.farabank.api.client.ClientConfiguration
import no1.farabank.api.client.CurrentPublicClient
import no1.farabank.api.model.LoggedInUser
import no1.farabank.commons.SessionState
import no1.farabank.modules.authentication.AuthenticationContract
import platform.Foundation.NSKeyedArchiver
import platform.Foundation.NSKeyedUnarchiver
import platform.Foundation.NSSelectorFromString
import platform.Foundation.NSURL
import platform.Foundation.NSUserDefaults
import platform.UIKit.UIViewController
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

const val AUTH_STATE_KEY: String = "AUTH_STATE"
const val USER_DETAILS_KEY: String = "USER_DETAILS"

// AppAuth keeps only a weak reference to the in-flight session. Without this,
// ASWebAuthenticationSession can dismiss after login and drop the callback.
@OptIn(ExperimentalForeignApi::class)
private var currentAuthorizationFlow: OIDExternalUserAgentSessionProtocol? = null

/**
 * iOS delivers farabank:// redirects here when they are not consumed by the
 * authentication session. Returns true when [url] belonged to the pending login.
 */
@OptIn(ExperimentalForeignApi::class)
fun resumeAuthorizationFlow(url: NSURL): Boolean {
	println("IOS_LOGIN: redirect ${url.absoluteString}")
	val flow = currentAuthorizationFlow ?: return false
	val resumed = flow.resumeExternalUserAgentFlowWithURL(url)
	if (resumed) {
		currentAuthorizationFlow = null
	}
	return resumed
}

@OptIn(ExperimentalForeignApi::class)
class IosAuthenticationService(
	private val viewController: UIViewController,
) : AuthenticationContract {
	private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

	private val sessionState = MutableStateFlow<SessionState>(SessionState.Unauthenticated)

	init {
		publishSession()
	}

	override fun sessionFlow(): Flow<SessionState> = sessionState.asStateFlow()

	override fun state(): SessionState {
		val state = loadAuthState() ?: return SessionState.Unauthenticated
		val user = getUser() ?: return SessionState.Unauthenticated

		return if (state.isAuthorized) {
			SessionState.Authenticated(user, "")
		} else {
			SessionState.Unauthenticated
		}
	}

	override suspend fun login(callback: (() -> Unit)?) {
		println("IOS_LOGIN: 01")
		suspendCancellableCoroutine { continuation ->
			println("IOS_LOGIN: 02")
			val issuer = NSURL.URLWithString(AUTH_REALM_URL) ?: run {
				continuation.resumeWithException(IllegalArgumentException("Invalid Keycloak issuer"))
				return@suspendCancellableCoroutine
			}

			val redirectUri = NSURL.URLWithString(AUTH_CALLBACK_URL) ?: run {
				continuation.resumeWithException(IllegalArgumentException("Invalid redirect URI"))
				return@suspendCancellableCoroutine
			}

			OIDAuthorizationService.discoverServiceConfigurationForIssuer(
				issuer
			) { configuration, error ->

				println("IOS_LOGIN: 03")
				if (configuration == null) {
					continuation.resumeWithException(Exception("Keycloak discovery failed: $error"))
					return@discoverServiceConfigurationForIssuer
				}

				startAuthorization(
					configuration = configuration,
					redirectUri = redirectUri,
					continuation = continuation,
					callback
				)
			}
		}
	}

	private fun startAuthorization(
		configuration: OIDServiceConfiguration,
		redirectUri: NSURL,
		continuation: CancellableContinuation<Unit>,
		callback: (() -> Unit)?
	) {
		println("IOS_LOGIN: 04")
		val request = OIDAuthorizationRequest(
			configuration = configuration,
			clientId = AUTH_CLIENT_ID,
			clientSecret = null,
			scopes = listOf(
				OIDScopeOpenID,
				OIDScopeProfile,
				OIDScopeEmail,
			),
			redirectURL = redirectUri,
			responseType = OIDResponseTypeCode ?: throw Exception("OIDResponseTypeCode is empty."),
			additionalParameters = null,
		)

		var completed = false
		continuation.invokeOnCancellation {
			scope.launch {
				if (completed) return@launch
				val pending = currentAuthorizationFlow
				currentAuthorizationFlow = null
				pending?.cancel()
			}
		}

		val flow = OIDAuthState.authStateByPresentingAuthorizationRequest(
			request,
			presentingViewController = viewController,
		) { state, error ->
			completed = true
			currentAuthorizationFlow = null
			println("IOS_LOGIN: 05")
			if (!continuation.isActive) {
				return@authStateByPresentingAuthorizationRequest
			}
			if (state == null) {
				continuation.resumeWithException(Exception("Keycloak authorization failed: $error"))
				return@authStateByPresentingAuthorizationRequest
			}

			println("IOS_LOGIN: 06")
			finishLogin(state, callback, continuation)
		}
		if (!completed) {
			currentAuthorizationFlow = flow
		}
	}

	override suspend fun <T> runAuthenticated(action: suspend (clientConfiguration: ClientConfiguration) -> T): T {
		try {
			val state = authStateWithConfiguration()
			val accessToken = awaitFreshAccessToken(state)
			return action(authorizedClient(accessToken))
		} catch (rejected: RefreshRejectedException) {
			println("Refresh token rejected (code ${rejected.code}). Returning to login.")
			logout()
			throw CancellationException("Session is not active")
		}
	}

	override fun logout() {
		NSUserDefaults.standardUserDefaults.removeObjectForKey(AUTH_STATE_KEY)
		NSUserDefaults.standardUserDefaults.removeObjectForKey(USER_DETAILS_KEY)
		publishSession()
	}

	private fun publishSession() {
		sessionState.value = state()
	}

	private fun persistAuthState(state: OIDAuthState) {
		println("IOS_LOGIN: 15")
		val data = NSKeyedArchiver.archivedDataWithRootObject(rootObject = state)
		NSUserDefaults.standardUserDefaults.setObject(value = data, forKey = AUTH_STATE_KEY)
	}

	/**
	 * Sessions saved before the authorization response was persisted can still refresh,
	 * once the issuer configuration is attached without dropping the existing tokens.
	 */
	private suspend fun authStateWithConfiguration(): OIDAuthState {
		val current = loadAuthState() ?: throw IllegalStateException("Authentication required")
		if (!current.isAuthorized) {
			throw IllegalStateException("Authentication required")
		}
		if (current.lastAuthorizationResponse != null) {
			return current
		}

		val configuration = discoverConfiguration()
		val redirectUri = NSURL.URLWithString(AUTH_CALLBACK_URL)
			?: throw IllegalArgumentException("Invalid redirect URI")
		val request = OIDAuthorizationRequest(
			configuration = configuration,
			clientId = AUTH_CLIENT_ID,
			clientSecret = null,
			scopes = listOf(
				OIDScopeOpenID,
				OIDScopeProfile,
				OIDScopeEmail,
			),
			redirectURL = redirectUri,
			responseType = OIDResponseTypeCode ?: throw Exception("OIDResponseTypeCode is empty."),
			additionalParameters = null,
		)
		val authorizationResponse = OIDAuthorizationResponse(
			request = request,
			parameters = emptyMap<Any?, Any>(),
		)
		val refreshToken = current.refreshToken
		val restored = OIDAuthState(
			authorizationResponse = authorizationResponse,
			tokenResponse = current.lastTokenResponse,
		)
		// Attaching an authorization response clears a refresh token that is stored only on the state.
		if (refreshToken != null && restored.refreshToken == null) {
			restored.performSelector(
				aSelector = NSSelectorFromString("setValue:forKey:"),
				withObject = refreshToken,
				_withObject = "refreshToken",
			)
		}
		persistAuthState(restored)
		return restored
	}

	private suspend fun discoverConfiguration(): OIDServiceConfiguration =
		suspendCancellableCoroutine { continuation ->
			val issuer = NSURL.URLWithString(AUTH_REALM_URL) ?: run {
				continuation.resumeWithException(IllegalArgumentException("Invalid Keycloak issuer"))
				return@suspendCancellableCoroutine
			}
			OIDAuthorizationService.discoverServiceConfigurationForIssuer(issuer) { configuration, error ->
				if (!continuation.isActive) {
					return@discoverServiceConfigurationForIssuer
				}
				if (configuration != null) {
					continuation.resume(configuration)
				} else {
					continuation.resumeWithException(
						Exception("Keycloak discovery failed: $error")
					)
				}
			}
		}

	private fun finishLogin(
		state: OIDAuthState,
		callback: (() -> Unit)?,
		continuation: CancellableContinuation<Unit>,
	) {
		println("IOS_LOGIN: 07")
		persistAuthState(state)
		scope.launch {
			try {
				println("IOS_LOGIN: 08")
				val accessToken = awaitFreshAccessToken(state)
				when (val user = CurrentPublicClient(authorizedClient(accessToken)).getV1PublicCurrentProfile(API_CLIENT_ID)) {
					is CurrentPublicClient.GetV1PublicCurrentProfileResponseSuccess -> {
						persistUser(user.body)
						callback?.invoke()
						if (continuation.isActive) {
							continuation.resume(Unit)
						}
					}
					is CurrentPublicClient.GetV1PublicCurrentProfileResponseUnknownFailure -> {
						if (continuation.isActive) {
							continuation.resumeWithException(
								IllegalStateException("Unable to get user details. ${user.statusCode}")
							)
						}
					}
				}
			} catch (cancelled: CancellationException) {
				throw cancelled
			} catch (error: Exception) {
				if (continuation.isActive) {
					continuation.resumeWithException(error)
				}
			}
		}
	}

	private suspend fun awaitFreshAccessToken(state: OIDAuthState): String =
		suspendCancellableCoroutine { continuation ->
			try {
				println("IOS_LOGIN: 08")
				state.performActionWithFreshTokens { accessToken, _, error ->
					println("IOS_LOGIN: 09")
					if (error != null) {
						val description = error.localizedDescription ?: "Token refresh failed"
						if (continuation.isActive) {
							val failure = if (error.invalidGrant()) {
								RefreshRejectedException(error.code)
							} else {
								println("Token refresh failed: $description")
								IllegalStateException(description)
							}
							continuation.resumeWithException(failure)
						}
						println("IOS_LOGIN: 10")
						return@performActionWithFreshTokens
					}
					println("IOS_LOGIN: 11")
					if (accessToken == null) {
						println("IOS_LOGIN: 12")
						println("Token refresh failed: Access token is null")
						if (continuation.isActive) {
							println("IOS_LOGIN: 13")
							continuation.resumeWithException(IllegalStateException("Access token is null"))
						}
						return@performActionWithFreshTokens
					}
					// Persist before checking cancellation. Keycloak rotates refresh tokens, and dropping
					// the replacement makes the next refresh reuse the old one ("Session not active").
					println("IOS_LOGIN: 14")
					persistAuthState(state)
					if (continuation.isActive) {
						continuation.resume(accessToken)
					}
				}
			} catch (ex: Exception) {
				if (continuation.isActive) {
					continuation.resumeWithException(ex)
				}
			}
		}

	private fun authorizedClient(accessToken: String): ClientConfiguration = ClientConfiguration(
		baseUrl = API_URL,
		// CIO cannot open TLS sessions on Kotlin/Native.
		engine = Darwin,
		httpClientAuthorization = {
			defaultRequest {
				header("Authorization", "Bearer $accessToken")
			}
		}
	)

	private fun loadAuthState(): OIDAuthState? {
		val data = NSUserDefaults.standardUserDefaults.objectForKey(AUTH_STATE_KEY) ?: return null
		return NSKeyedUnarchiver.unarchiveObjectWithData(data as platform.Foundation.NSData) as? OIDAuthState
	}


	private fun persistUser(user: LoggedInUser) {
		val json = Json.encodeToString(user)
		NSUserDefaults.standardUserDefaults.setObject(value = json, forKey = USER_DETAILS_KEY)
		publishSession()
	}

	private fun platform.Foundation.NSError.invalidGrant(): Boolean {
		return domain == OIDOAuthTokenErrorDomain && code == OIDErrorCodeOAuthTokenInvalidGrant
	}

	private fun getUser(): LoggedInUser? {
		val json = NSUserDefaults.standardUserDefaults.stringForKey(USER_DETAILS_KEY) ?: return null
		return Json.decodeFromString<LoggedInUser>(json) as? LoggedInUser
	}
}

private class RefreshRejectedException(val code: Long) : Exception("Refresh rejected")
