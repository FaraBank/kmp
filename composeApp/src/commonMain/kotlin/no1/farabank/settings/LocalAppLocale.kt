package no1.farabank.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ProvidedValue

/**
 * Overrides the locale that string resources are read with.
 * Content must be keyed on the tag, because the platform locale is not observable.
 */
expect object LocalAppLocale {
	@Composable
	infix fun provides(tag: String): ProvidedValue<*>
}
