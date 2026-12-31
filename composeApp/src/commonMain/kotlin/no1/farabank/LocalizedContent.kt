package no1.farabank

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.key
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import no1.farabank.generated.resources.Res
import no1.farabank.generated.resources.layout_direction
import no1.farabank.settings.AppLanguage
import no1.farabank.settings.LocalAppLocale
import org.jetbrains.compose.resources.stringResource

/** Shows [content] in [language]. */
@Composable
fun LocalizedContent(language: AppLanguage, content: @Composable () -> Unit) {
    // Changing the language rebuilds the content, so every string and the layout direction are read again.
    key(language) {
        CompositionLocalProvider(LocalAppLocale provides language.tag) {
            DirectedContent(content)
        }
    }
}

@Composable
private fun DirectedContent(content: @Composable () -> Unit) {
    val layoutDirection = when (stringResource(Res.string.layout_direction)) {
        "rtl" -> LayoutDirection.Rtl
        else -> LayoutDirection.Ltr
    }
    CompositionLocalProvider(LocalLayoutDirection provides layoutDirection, content = content)
}
