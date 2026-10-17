package no1.farabank.modules.auth

import cocoapods.AppAuth.OIDAuthState
import cocoapods.AppAuth.OIDAuthorizationRequest
import cocoapods.AppAuth.OIDAuthorizationService
import cocoapods.AppAuth.OIDResponseTypeCode
import cocoapods.AppAuth.OIDScopeEmail
import cocoapods.AppAuth.OIDScopeOpenID
import cocoapods.AppAuth.OIDScopeProfile
import cocoapods.AppAuth.OIDServiceConfiguration
import cocoapods.AppAuth.authStateByPresentingAuthorizationRequest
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
import no1.farabank.modules.authentication.AuthenticationTokens
import io.ktor.client.engine.darwin.Darwin
import io.ktor.client.plugins.defaultRequest
import io.ktor.client.request.header
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.serialization.json.Json
import platform.Foundation.NSKeyedArchiver
import platform.Foundation.NSKeyedUnarchiver
import platform.Foundation.NSURL
import platform.Foundation.NSUserDefaults
import platform.UIKit.UIViewController
import kotlin.coroutines.Continuation
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

const val AUTH_STATE_KEY: String = "AUTH_STATE"
const val USER_DETAILS_KEY: String = "USER_DETAILS"

@OptIn(ExperimentalForeignApi::class)
class IosAuthenticationService(
    private val viewController: UIViewController,
) : AuthenticationContract {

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
        suspendCancellableCoroutine { continuation ->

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

                if (configuration == null) {
                    continuation.resumeWithException(
                        Exception("Keycloak discovery failed: $error"))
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
        continuation: Continuation<Unit>,
        callback: (() -> Unit)?
    ) {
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

        OIDAuthState.authStateByPresentingAuthorizationRequest(
            request,
            presentingViewController = viewController,
        ) { state, error ->

            if (state == null) {
                continuation.resumeWithException(Exception("Keycloak authorization failed: $error"))
                return@authStateByPresentingAuthorizationRequest
            }

            saveAuthState(state, callback)
        }
    }

    override suspend fun <T> runAuthenticated(action: suspend (authenticationTokens: AuthenticationTokens) -> T): T {
        val state = loadAuthState() ?: throw IllegalStateException("Authentication required")

        return suspendCancellableCoroutine { continuation ->

            state.performActionWithFreshTokens { accessToken, idToken, error ->

                if (error != null) {
                    continuation.resumeWithException(
                        Exception("Token refresh failed?")
                    )
                    return@performActionWithFreshTokens
                }

                if (accessToken == null) {
                    continuation.resumeWithException(
                        IllegalStateException("Access token is null")
                    )
                    return@performActionWithFreshTokens
                }

                val tokens = AuthenticationTokens(
                    accessToken = accessToken,
                    refreshToken = "",
                    idToken = idToken!!,
                    0
                )

                try {
                    val result = runBlocking {
                        action(tokens)
                    }
                    continuation.resume(result)
                } catch (e: Throwable) {
                    continuation.resumeWithException(e)
                }
            }
        }
    }

    override fun logout() {
        NSUserDefaults.standardUserDefaults.removeObjectForKey(AUTH_STATE_KEY)
        NSUserDefaults.standardUserDefaults.removeObjectForKey(USER_DETAILS_KEY)
    }

    private fun saveAuthState(
        state: OIDAuthState,
        callback: (() -> Unit)?,
    ) {
        val data = NSKeyedArchiver.archivedDataWithRootObject(rootObject = state)
        NSUserDefaults.standardUserDefaults.setObject(value = data, forKey = AUTH_STATE_KEY)

        state.performActionWithFreshTokens { accessToken, idToken, error ->
            val config = ClientConfiguration(
                baseUrl = API_URL,
                // CIO cannot open TLS sessions on Kotlin/Native.
                engine = Darwin,
                httpClientAuthorization = {
                    defaultRequest {
                        header("Authorization", "Bearer $accessToken")
                    }
                }
            )

            val api = CurrentPublicClient(config)
            runBlocking {
                when (val user = api.getV1PublicCurrentProfile(API_CLIENT_ID)) {
                    is CurrentPublicClient.GetV1PublicCurrentProfileResponseSuccess -> persistUser(user.body, callback)
                    is CurrentPublicClient.GetV1PublicCurrentProfileResponseUnknownFailure -> throw Exception("Unable to get user details. ${user.statusCode}")
                }
            }
        }
    }

    private fun loadAuthState(): OIDAuthState? {
        val data = NSUserDefaults.standardUserDefaults.objectForKey(AUTH_STATE_KEY) ?: return null
        return NSKeyedUnarchiver.unarchiveObjectWithData(data as platform.Foundation.NSData) as? OIDAuthState
    }


    private fun persistUser(user: LoggedInUser, callback: (() -> Unit)?) {
        val json = Json.encodeToString(user)
        NSUserDefaults.standardUserDefaults.setObject(value = json, forKey = USER_DETAILS_KEY)

        println("callback is $callback")
        callback?.invoke()
    }

    private fun getUser(): LoggedInUser? {
        val json = NSUserDefaults.standardUserDefaults.stringForKey(USER_DETAILS_KEY) ?: return null
        return Json.decodeFromString<LoggedInUser>(json) as? LoggedInUser
    }
}
