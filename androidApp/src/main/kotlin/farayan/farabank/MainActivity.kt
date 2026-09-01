package farayan.farabank

import android.app.Activity
import android.content.Context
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

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        dumpBundle(savedInstanceState)
        val response = AuthorizationResponse.fromIntent(intent)
        val exception = AuthorizationException.fromIntent(intent)

        if (response != null) {
            val authService = AuthorizationService(this)
            val sharedPreferences = getSharedPreferences("auth", Context.MODE_PRIVATE)
            val json = sharedPreferences.getString("auth_state", null)
            val authState = json?.let { AuthState.jsonDeserialize(it) } ?: AuthState()
            authService.performTokenRequest(response.createTokenExchangeRequest()) { tokenResponse, ex ->
                if (tokenResponse != null) {
                    authState.update(tokenResponse, ex)
                }
            }
        }
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            LaunchedEffect(isSystemInDarkTheme()) {
                enableEdgeToEdge()
            }
            App()
        }
    }

    fun Activity.dumpBundle(bundle: Bundle?) {
        if (bundle == null) {
            Log.d("ActivityBundle", "Bundle is null")
            return
        }

        for (key in bundle.keySet()) {
            Log.d("ActivityBundle", "$key = ${bundle.get(key)}")
        }
    }
}
