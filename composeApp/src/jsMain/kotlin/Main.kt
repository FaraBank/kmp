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
import kotlinx.browser.window
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.launch
import org.koin.core.context.GlobalContext

@OptIn(ExperimentalComposeUiApi::class)
fun main() {
    initKoin()

    val isInitialized = mutableStateOf(false)

    MainScope().launch {
        println("Checking if authenticated")
        val authService = GlobalContext.get().get<JsAuthenticationContract>()
        authService.callback()
        isInitialized.value = true
        println("Authentication check is finished.")
    }

    ComposeViewport {
        if (isInitialized.value) {
            println("isInitialized is true")
            App()
        } else {
            println("Waiting for authentication...")
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Text("Authenticating... Please wait.")
            }
        }
    }
}
