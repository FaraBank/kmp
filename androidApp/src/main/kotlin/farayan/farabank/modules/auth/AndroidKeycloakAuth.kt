package farayan.farabank.modules.auth

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.net.toUri
import farayan.farabank.MainActivity
import farayan.farabank.modules.authentication.KeycloakAuth
import kotlinx.coroutines.suspendCancellableCoroutine
import net.openid.appauth.AuthState
import net.openid.appauth.AuthorizationRequest
import net.openid.appauth.AuthorizationService
import net.openid.appauth.AuthorizationServiceConfiguration
import net.openid.appauth.CodeVerifierUtil
import net.openid.appauth.ResponseTypeValues
import net.openid.appauth.TokenRequest
import net.openid.appauth.TokenResponse
import net.openid.appauth.connectivity.ConnectionBuilder
import java.net.HttpURLConnection
import java.net.URL
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException


class AndroidKeycloakAuth(
    private val context: Context
) : KeycloakAuth {
    private val issuer = "http://10.0.2.2:10011/realms/fb".toUri()

    private val clientId = "Android"

    private val redirectUri = "farabank://oauth/callback".toUri()

    private val authService = AuthorizationService(context)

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

        val authService = AuthorizationService(context)

        authService.performAuthorizationRequest(
            request,
            PendingIntent.getActivity(context, 0, Intent(context, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE),
            PendingIntent.getActivity(context, 0, Intent(context, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
        )
    }

    override suspend fun state() {

    }

    private suspend fun getConfig(): AuthorizationServiceConfiguration =
        suspendCancellableCoroutine { continuation ->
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

    private suspend fun exchangeCode(
        configuration: AuthorizationServiceConfiguration,
        authorizationResponse: AuthorizationResponseData
    ): TokenResponse =
        suspendCancellableCoroutine { continuation ->

            val tokenRequest = TokenRequest.Builder(
                configuration,
                clientId
            )
                .setGrantType("authorization_code")
                .setAuthorizationCode(authorizationResponse.code)
                .setRedirectUri(redirectUri)
                .setCodeVerifier(authorizationResponse.codeVerifier)
                .build()

            authService.performTokenRequest(tokenRequest) { response, ex ->

                if (response != null) {
                    continuation.resume(response)
                } else {
                    continuation.resumeWithException(
                        ex ?: Exception("Token exchange failed")
                    )
                }
            }
        }

    fun dispose() {
        authService.dispose()
    }

    companion object {
        const val AUTHORIZATION_REQUEST_CODE = 1001

        const val TAG = "AndroidKeycloakAuth";

        private var authorizationContinuation: kotlinx.coroutines.CancellableContinuation<AuthorizationResponseData>? = null

        fun handleActivityResult(
            requestCode: Int,
            resultCode: Int,
            data: Intent?
        ) {
            if (requestCode != AUTHORIZATION_REQUEST_CODE) {
                return
            }

            val continuation = authorizationContinuation
            authorizationContinuation = null

            if (data == null) {
                continuation?.resumeWithException(Exception("No authorization result"))
                return
            }

            val response = net.openid.appauth.AuthorizationResponse.fromIntent(data)

            val error = net.openid.appauth.AuthorizationException.fromIntent(data)

            if (response != null) {
                continuation?.resume(
                    AuthorizationResponseData(
                        code = response.authorizationCode ?: throw Exception("Authorization code missing"),
                        codeVerifier = response.request.codeVerifier ?: throw Exception("PKCE code verifier missing")
                    )
                )
            } else {
                continuation?.resumeWithException(error ?: Exception("Keycloak authorization failed"))
            }
        }
    }

    val connectionBuilder = ConnectionBuilder { uri -> (URL(uri.toString()).openConnection() as HttpURLConnection) }
}

data class AuthorizationResponseData(
    val code: String,
    val codeVerifier: String
)