package farayan.farabank.modules.auth

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.core.content.edit
import androidx.core.net.toUri
import farayan.farabank.AuthCallbackActivity
import farayan.farabank.EnvVals.apiClientId
import farayan.farabank.EnvVals.apiUrl
import farayan.farabank.EnvVals.authCallbackUrl
import farayan.farabank.EnvVals.authClientId
import farayan.farabank.EnvVals.authUrl
import farayan.farabank.api.client.ClientConfiguration
import farayan.farabank.api.client.CurrentPublicClient
import farayan.farabank.api.model.LoggedInUser
import farayan.farabank.commons.SessionState
import farayan.farabank.modules.authentication.AuthenticationContract
import farayan.farabank.modules.authentication.AuthenticationTokens
import io.ktor.client.plugins.defaultRequest
import io.ktor.client.request.header
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.serialization.json.Json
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
) : AuthenticationContract, AndroidAuthenticationContract {

    private val authConfig = AuthConfig()

    private val issuer = authUrl.toUri()

    private val redirectUri = authCallbackUrl.toUri()

    val connectionBuilder = ConnectionBuilder { uri -> (URL(uri.toString()).openConnection() as HttpURLConnection) }

    private val authService = AuthorizationService(
        context,
        AppAuthConfiguration.Builder()
            .setConnectionBuilder(connectionBuilder)
            .setSkipIssuerHttpsCheck(!authConfig.tlsNeeded)
            .build()
    )

    override suspend fun login(callback: (() -> Unit)?) {
        // 1. Get Keycloak OIDC configuration
        val configuration = getConfig()

        // 2. Generate PKCE verifier
        val codeVerifier = CodeVerifierUtil.generateRandomCodeVerifier()

        // 3. Create authorization request
        val request = AuthorizationRequest.Builder(
            configuration,
            authClientId,
            ResponseTypeValues.CODE,
            redirectUri
        )
            .setCodeVerifier(codeVerifier)
            .setScopes("openid", "profile", "email")
            .build()

        authService.performAuthorizationRequest(
            request,
            PendingIntent.getActivity(context, 1001, Intent(context, AuthCallbackActivity::class.java), PendingIntent.FLAG_MUTABLE),
            PendingIntent.getActivity(context, 1002, Intent(context, AuthCallbackActivity::class.java), PendingIntent.FLAG_MUTABLE)
        )
    }

    override fun state(): SessionState {
        val authState = getAuthState()
        val user = getLoggedInUser()
        Log.i(AUTH_TAG, "authState: ${authState.isAuthorized} && user: ${user?.globalID}")
        return if (authState.isAuthorized && user != null) {
            SessionState.Authenticated(user, authState.accessToken!!)
        } else {
            SessionState.Unauthenticated
        }
    }

    private fun getLoggedInUser(): LoggedInUser? {
        val sharedPreferences = context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)
        val json = sharedPreferences.getString(USER_DETAILS_KEY, null)
        return json?.let { Json.decodeFromString<LoggedInUser>(json) }
    }

    override suspend fun loginEnd(response: Any?, exception: Throwable?, onEnd: (() -> Unit)?) {
        val authState = getAuthState()
        Log.i(AUTH_TAG, "login finish starts")
        if (response !is AuthorizationResponse) {
            return
        }
        authService.performTokenRequest(response.createTokenExchangeRequest()) { tokenResponse, ex ->
            if (tokenResponse == null) {
                Log.e(AUTH_TAG, "Token request failed", ex)
            }
            Log.d(AUTH_TAG, "Token response received")
            persistState(authState, tokenResponse!!, ex)
            runBlocking {
                val config = ClientConfiguration(
                    baseUrl = apiUrl,
                    httpClientAuthorization = {
                        defaultRequest {
                            header("Authorization", "Bearer ${tokenResponse.accessToken}")
                        }
                    }
                )

                val api = CurrentPublicClient(config)
                when (val user = api.getV1PublicCurrentProfile(apiClientId)) {
                    is CurrentPublicClient.GetV1PublicCurrentProfileResponseSuccess -> persistUser(user.body, onEnd)
                    is CurrentPublicClient.GetV1PublicCurrentProfileResponseUnknownFailure -> throw Exception("Unable to get user details. ${user.statusCode}")
                }
            }
        }
    }

    private fun persistUser(user: LoggedInUser, onEnd: (() -> Unit)?) {
        Log.i(AUTH_TAG, "persistUser")
        val sharedPreferences = context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)
        sharedPreferences.edit {
            putString(USER_DETAILS_KEY, Json.encodeToString(user))
        }
        onEnd?.invoke()
    }

    override suspend fun <T> runAuthenticated(action: suspend (authenticationTokens: AuthenticationTokens) -> T): T {
        val authState = getAuthState()
        var result: T? = null
        authState.performActionWithFreshTokens(authService, object : AuthStateAction {
            override fun execute(
                accessToken: String?,
                idToken: String?,
                ex: AuthorizationException?
            ) {
                if (ex != null) {
                    return
                }

                result = runBlocking {
                    action(AuthenticationTokens(accessToken!!, "", idToken!!, 0))
                }
            }
        })

        return result ?: throw Exception("")
    }

    override fun logout() {
        clearAuthState()
        clearUserDetails()
    }

    private fun clearUserDetails() {
        val sharedPreferences = context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)
        sharedPreferences.edit {
            remove(USER_DETAILS_KEY)
        }
    }

    private fun clearAuthState() {
        val sharedPreferences = context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)
        sharedPreferences.edit {
            remove(AUTH_STATE_KEY)
        }
    }

    private fun persistState(authState: AuthState, tokenResponse: TokenResponse, ex: AuthorizationException?) {
        authState.update(tokenResponse, ex)
        val sharedPreferences = context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)
        sharedPreferences.edit {
            putString(AUTH_STATE_KEY, authState.jsonSerializeString())
        }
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
}