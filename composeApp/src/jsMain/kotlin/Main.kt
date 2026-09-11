import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.window.ComposeViewport
import farayan.farabank.App
import farayan.farabank.auth.JsAuthenticationContract
import farayan.farabank.di.initKoin
import org.koin.core.context.GlobalContext

@OptIn(ExperimentalComposeUiApi::class)
fun main() {
    initKoin()
    GlobalContext.get().get<JsAuthenticationContract>().callback()
    ComposeViewport {
        App()
    }
}