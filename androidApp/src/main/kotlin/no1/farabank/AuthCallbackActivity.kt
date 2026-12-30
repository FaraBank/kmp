package no1.farabank

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.Text
import androidx.compose.ui.res.stringResource
import no1.farabank.modules.authenticate.AndroidAuthenticationContract
import no1.farabank.settings.AppSettings
import kotlinx.coroutines.runBlocking
import net.openid.appauth.AuthorizationException
import net.openid.appauth.AuthorizationResponse
import org.koin.android.ext.android.inject

class AuthCallbackActivity : ComponentActivity() {
    private val authenticationContract by inject<AndroidAuthenticationContract>()
    private val settings by inject<AppSettings>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        handleIntent(intent)
        setContent {
            LocalizedContent(settings.currentLanguage()) {
                Text(text = stringResource(R.string.loading))
            }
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
            runBlocking {
                authenticationContract.finishLogin(response, exception) {
                    // Go back to the page that waits for the login instead of opening a second one.
                    startActivity(
                        Intent(this@AuthCallbackActivity, MainActivity::class.java)
                            .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                    )
                    finish()
                }
            }
        } else if (exception != null) {
            // Dismissed or failed: go back to the login page instead of loading forever.
            runBlocking { authenticationContract.finishLogin(null, exception, null) }
            finish()
        }
    }
}