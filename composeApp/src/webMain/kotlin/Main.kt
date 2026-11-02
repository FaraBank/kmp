import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.intl.Locale
import androidx.compose.ui.window.ComposeViewport
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.launch
import no1.farabank.App
import no1.farabank.LocalizedContent
import no1.farabank.di.DatabaseDriverFactory
import no1.farabank.di.initKoin
import no1.farabank.generated.resources.Res
import no1.farabank.generated.resources.app_name
import no1.farabank.generated.resources.authenticating
import no1.farabank.generated.resources.layout_direction
import no1.farabank.modules.authenticate.JsAuthenticationContract
import org.jetbrains.compose.resources.configureWebResources
import org.jetbrains.compose.resources.stringResource
import org.koin.mp.KoinPlatform.getKoin
import kotlin.js.ExperimentalWasmJsInterop
import kotlin.js.js

@OptIn(ExperimentalComposeUiApi::class)
fun main() {
    // Default resource URLs are relative to the page path. /oauth/callback would
    // request /oauth/composeResources/... and the dev server returns 404.
    configureWebResources {
        resourcePathMapping { path -> "/$path" }
    }
    initKoin()

    val isInitialized = mutableStateOf(false)

    MainScope().launch {
        getKoin().get<DatabaseDriverFactory>().createSchema()
        getKoin().get<JsAuthenticationContract>().callback()
        isInitialized.value = true
    }

    ComposeViewport {
        LocalizedContent {
            ApplyDocumentLocale()
            if (isInitialized.value) {
                App()
            } else {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(stringResource(Res.string.authenticating))
                }
            }
        }
    }
}

@Composable
private fun ApplyDocumentLocale() {
    val title = stringResource(Res.string.app_name)
    val language = Locale.current.language
    val direction = stringResource(Res.string.layout_direction)
    LaunchedEffect(title, language, direction) {
        applyDocumentLocale(title, language, direction)
    }
}

@OptIn(ExperimentalWasmJsInterop::class)
private fun applyDocumentLocale(title: String, language: String, direction: String): Unit =
    js("{ document.title = title; document.documentElement.lang = language; document.documentElement.dir = direction }")
