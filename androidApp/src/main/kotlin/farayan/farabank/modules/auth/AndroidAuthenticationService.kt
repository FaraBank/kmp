package farayan.farabank.modules.auth

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.core.content.edit
import androidx.core.net.toUri
import farayan.farabank.MainActivity
import farayan.farabank.TAG
import farayan.farabank.api.models.LoggedInUser
import farayan.farabank.commons.SessionState
import farayan.farabank.modules.authentication.AuthenticationContract
import farayan.farabank.modules.authentication.AuthenticationTokens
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

class AndroidAuthenticationService(
    private val context: Context
) : AuthenticationContract {
    private val authConfig = AuthConfig()

    private val issuer = "http://10.0.2.2:10011/realms/fb".toUri()

    private val clientId = "Android"

    private val redirectUri = "farabank://oauth/callback".toUri()

    val connectionBuilder = ConnectionBuilder { uri -> (URL(uri.toString()).openConnection() as HttpURLConnection) }

    private val authService = AuthorizationService(
        context,
        AppAuthConfiguration.Builder()
            .setConnectionBuilder(connectionBuilder)
            .setSkipIssuerHttpsCheck(!authConfig.tlsNeeded)
            .build()
    )

    override suspend fun loginStart() {
        // 1. Get Keycloak OIDC configuration
        val configuration = getConfig()

        val authState: AuthState = AuthState(configuration)

        // 2. Generate PKCE verifier
        val codeVerifier = CodeVerifierUtil.generateRandomCodeVerifier()

        // 3. Create authorization request
        val request = AuthorizationRequest.Builder(
            configuration,
            clientId,
            ResponseTypeValues.CODE,
            redirectUri
        )
            .setCodeVerifier(codeVerifier)
            .setScopes("openid", "profile", "email")
            .setLoginHint("email")
            .build()

        authService.performAuthorizationRequest(
            request,
            PendingIntent.getActivity(context, 1001, Intent(context, MainActivity::class.java), PendingIntent.FLAG_MUTABLE),
            PendingIntent.getActivity(context, 1002, Intent(context, MainActivity::class.java), PendingIntent.FLAG_MUTABLE)
        )
    }

    override suspend fun state(): SessionState {
        val authState = getAuthState()
        val user = getLoggedInUser();
        return if (authState.isAuthorized) {
            SessionState.Authenticated(user!!, authState.accessToken!!);
        } else {
            SessionState.Unauthenticated
        }
    }

    private fun getLoggedInUser(): LoggedInUser? {
        val sharedPreferences = context.getSharedPreferences("auth", Context.MODE_PRIVATE)
        val json = sharedPreferences.getString("user", null)
        return json?.let { Json.decodeFromString<LoggedInUser>(json) }
    }

    override suspend fun loginFinish(response: Any?, exception: Throwable?) {
        val authState = getAuthState()
        if (response is AuthorizationResponse) {
            authService.performTokenRequest(response.createTokenExchangeRequest()) { tokenResponse, ex ->
                if (tokenResponse != null) {
                    Log.d(TAG, "Token response received")
                    persistState(authState, tokenResponse, ex)
                } else {
                    Log.e(TAG, "Token request failed", ex)
                }
            }
        }
    }

    override suspend fun <T> authenticated(action: (authenticationTokens: AuthenticationTokens) -> T) {
        val authState = getAuthState()
        authState.performActionWithFreshTokens(authService, object : AuthStateAction {
            override fun execute(
                accessToken: String?,
                idToken: String?,
                ex: AuthorizationException?
            ) {
                if (ex != null) {
                    return
                }

                action(AuthenticationTokens(accessToken!!))
            }
        })
    }

    private fun persistState(authState: AuthState, tokenResponse: TokenResponse, ex: AuthorizationException?) {
        authState.update(tokenResponse, ex)
        val sharedPreferences = context.getSharedPreferences("auth", Context.MODE_PRIVATE)
        sharedPreferences.edit {
            putString("auth_state", authState.jsonSerializeString())
        }
    }

    private fun getAuthState(): AuthState {
        val sharedPreferences = context.getSharedPreferences("auth", Context.MODE_PRIVATE)
        val json = sharedPreferences.getString("auth_state", null)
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