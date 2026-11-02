package no1.farabank

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import no1.farabank.generated.resources.Res
import no1.farabank.generated.resources.layout_direction
import org.jetbrains.compose.resources.stringResource

@Composable
fun LocalizedContent(content: @Composable () -> Unit) {
    val layoutDirection = when (stringResource(Res.string.layout_direction)) {
        "rtl" -> LayoutDirection.Rtl
        else -> LayoutDirection.Ltr
    }
    CompositionLocalProvider(LocalLayoutDirection provides layoutDirection, content = content)
}
