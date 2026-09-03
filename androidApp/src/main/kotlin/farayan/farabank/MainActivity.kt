package farayan.farabank

import android.content.Intent
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.LaunchedEffect
import net.openid.appauth.AuthorizationException
import net.openid.appauth.AuthorizationResponse
import farayan.farabank.modules.authentication.AuthenticationContract
import kotlinx.coroutines.runBlocking
import org.koin.android.ext.android.inject


const val TAG = "ActivityBundle"

class MainActivity : ComponentActivity() {

    private val authenticationContract: AuthenticationContract by inject<AuthenticationContract>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        handleIntent(intent)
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
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent) {
        val response = AuthorizationResponse.fromIntent(intent)
        val exception = AuthorizationException.fromIntent(intent)

        if (response != null) {
            Log.d(TAG, "Authorization response received")
            runBlocking {
                authenticationContract.loginFinish(response, exception)
            }
        }
    }
}
