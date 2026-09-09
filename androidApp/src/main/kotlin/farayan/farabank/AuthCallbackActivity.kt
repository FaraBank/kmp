package farayan.farabank

import android.content.Intent
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.Text
import farayan.farabank.modules.auth.AUTH_TAG
import farayan.farabank.modules.authentication.AuthenticationContract
import kotlinx.coroutines.runBlocking
import net.openid.appauth.AuthorizationException
import net.openid.appauth.AuthorizationResponse
import org.koin.android.ext.android.inject

class AuthCallbackActivity : ComponentActivity() {
    private val authenticationContract: AuthenticationContract by inject<AuthenticationContract>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        handleIntent(intent)
        setContent {
            Text(text = "Loading...")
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
            Log.d(AUTH_TAG, "Authorization response received")
            runBlocking {
                authenticationContract.loginEnd(response, exception) {
                    startActivity(Intent(this@AuthCallbackActivity, MainActivity::class.java))
                }
            }
        }
    }
}