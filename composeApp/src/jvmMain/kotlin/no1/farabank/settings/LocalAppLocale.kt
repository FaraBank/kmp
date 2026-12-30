package no1.farabank.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ProvidedValue
import androidx.compose.runtime.staticCompositionLocalOf
import java.util.Locale

actual object LocalAppLocale {
	private val localTag = staticCompositionLocalOf { "" }

	@Composable
	actual infix fun provides(tag: String): ProvidedValue<*> {
		Locale.setDefault(Locale.forLanguageTag(tag))
		return localTag provides tag
	}
}
