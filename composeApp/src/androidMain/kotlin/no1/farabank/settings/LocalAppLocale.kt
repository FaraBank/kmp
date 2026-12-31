package no1.farabank.settings

import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ProvidedValue
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import java.util.Locale

actual object LocalAppLocale {
	@Composable
	@Suppress("DEPRECATION")
	actual infix fun provides(tag: String): ProvidedValue<*> {
		val locale = Locale.forLanguageTag(tag)
		Locale.setDefault(locale)
		val configuration = Configuration(LocalConfiguration.current).apply { setLocale(locale) }
		val resources = LocalContext.current.resources
		resources.updateConfiguration(configuration, resources.displayMetrics)
		return LocalConfiguration provides configuration
	}
}
