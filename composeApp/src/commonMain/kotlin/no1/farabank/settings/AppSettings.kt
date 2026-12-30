package no1.farabank.settings

import androidx.compose.ui.text.intl.Locale
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class AppSettings(private val store: KeyValueStore) {
	private val _language = MutableStateFlow(AppLanguage.fromTag(store.getString(LANGUAGE_KEY)))
	private val _onboardingCompleted = MutableStateFlow(store.getString(ONBOARDING_KEY) == "true")

	/** Null until the user picks a language. The device language is used until then. */
	val language: StateFlow<AppLanguage?> = _language.asStateFlow()
	val onboardingCompleted: StateFlow<Boolean> = _onboardingCompleted.asStateFlow()

	/** The language the app is shown in: the chosen one, or the device language. */
	fun languageTag(): String = language.value?.tag ?: Locale.current.toLanguageTag()

	fun setLanguage(language: AppLanguage) {
		store.putString(LANGUAGE_KEY, language.tag)
		_language.value = language
	}

	fun completeOnboarding() {
		store.putString(ONBOARDING_KEY, "true")
		_onboardingCompleted.value = true
	}

	private companion object {
		const val LANGUAGE_KEY = "APP_LANGUAGE"
		const val ONBOARDING_KEY = "ONBOARDING_COMPLETED"
	}
}
