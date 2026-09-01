package farayan.farabank

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.LaunchedEffect
import net.openid.appauth.AuthState
import net.openid.appauth.AuthorizationException
import net.openid.appauth.AuthorizationResponse
import net.openid.appauth.AuthorizationService
import androidx.core.content.edit
import net.openid.appauth.AppAuthConfiguration
import net.openid.appauth.connectivity.ConnectionBuilder
import java.net.HttpURLConnection
import java.net.URL


const val TAG = "ActivityBundle"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        handleIntent(intent, savedInstanceState)
        enableEdgeToEdge()
        setContent {
            LaunchedEffect(isSystemInDarkTheme()) {
                enableEdgeToEdge()
            }
            App()
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIntent(intent, null)
    }

    private fun handleIntent(intent: Intent, savedInstanceState: Bundle?) {
        Log.d(TAG, "intent = $intent")
        Log.d(TAG, "action = ${intent.action}")
        Log.d(TAG, "data = ${intent.data}")
        dumpBundle("intent extras", intent.extras)
        dumpBundle("savedInstanceState", savedInstanceState)

        val response = AuthorizationResponse.fromIntent(intent)
        val exception = AuthorizationException.fromIntent(intent)

        val connectionBuilder = ConnectionBuilder { uri -> (URL(uri.toString()).openConnection() as HttpURLConnection) }

        if (response != null) {
            Log.d(TAG, "Authorization response received")
            val authService = AuthorizationService(
                this,
                AppAuthConfiguration.Builder()
                    .setConnectionBuilder(connectionBuilder)
                    .setSkipIssuerHttpsCheck(true)
                    .build()
            )
            val sharedPreferences = getSharedPreferences("auth", Context.MODE_PRIVATE)
            val json = sharedPreferences.getString("auth_state", null)
            val authState = json?.let { AuthState.jsonDeserialize(it) } ?: AuthState()
            authService.performTokenRequest(response.createTokenExchangeRequest()) { tokenResponse, ex ->
                if (tokenResponse != null) {
                    Log.d(TAG, "Token response received")
                    authState.update(tokenResponse, ex)
                    sharedPreferences.edit {
                        putString("auth_state", authState.jsonSerializeString())
                    }
                } else {
                    Log.e(TAG, "Token request failed", ex)
                }
            }
        }
        if (exception != null) {
            Log.e(TAG, "Authorization exception received", exception)
        }
    }

    private fun dumpBundle(label: String, bundle: Bundle?) {
        if (bundle == null) {
            Log.d(TAG, "$label is null")
            return
        }

        Log.d(TAG, "Dumping $label:")
        for (key in bundle.keySet()) {
            Log.d(TAG, "$key = ${bundle.get(key)}")
        }
    }
}
