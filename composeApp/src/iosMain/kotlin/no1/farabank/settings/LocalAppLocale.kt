package no1.farabank.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ProvidedValue
import androidx.compose.runtime.staticCompositionLocalOf
import platform.Foundation.NSUserDefaults

actual object LocalAppLocale {
	private const val LANGUAGES_KEY = "AppleLanguages"
	private val localTag = staticCompositionLocalOf { "" }

	@Composable
	actual infix fun provides(tag: String): ProvidedValue<*> {
		// The override outlives the app, and would hide later changes of the device language.
		// So it is written only when the app would otherwise be shown in another language.
		if (AppLanguage.ofDevice().tag != tag) {
			NSUserDefaults.standardUserDefaults.setObject(listOf(tag), LANGUAGES_KEY)
		}
		return localTag provides tag
	}
}
