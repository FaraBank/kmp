package farayan.farabank.modules.auth

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.net.toUri
import farayan.farabank.MainActivity
import farayan.farabank.modules.authentication.KeycloakAuth
import kotlinx.coroutines.suspendCancellableCoroutine
import net.openid.appauth.AppAuthConfiguration
import net.openid.appauth.AuthState
import net.openid.appauth.AuthorizationRequest
import net.openid.appauth.AuthorizationService
import net.openid.appauth.AuthorizationServiceConfiguration
import net.openid.appauth.CodeVerifierUtil
import net.openid.appauth.ResponseTypeValues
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

    val connectionBuilder = ConnectionBuilder { uri -> (URL(uri.toString()).openConnection() as HttpURLConnection) }

    private val authService = AuthorizationService(
        context,
        AppAuthConfiguration.Builder()
            .setConnectionBuilder(connectionBuilder)
            .setSkipIssuerHttpsCheck(true)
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

    override suspend fun state() {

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