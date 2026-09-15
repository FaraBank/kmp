import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.window.ComposeViewport
import farayan.farabank.App
import farayan.farabank.auth.JsAuthenticationContract
import farayan.farabank.di.initKoin
import farayan.farabank.modules.authentication.AuthenticationContract
import kotlinx.browser.window
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.launch
import org.koin.core.context.GlobalContext

@OptIn(ExperimentalComposeUiApi::class)
fun main() {
    initKoin()

    val isInitialized = mutableStateOf(false)

    MainScope().launch {
        GlobalContext.get().get<JsAuthenticationContract>().callback()
        isInitialized.value = true
    }

    ComposeViewport {
        if (isInitialized.value) {
            App()
        } else {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Text("Authenticating... Please wait.")
            }
        }
    }
}
