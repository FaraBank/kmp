package no1.farabank.settings

import androidx.compose.ui.text.intl.Locale

/** The languages the app supports. [label] is written in the language itself, so it is never translated. */
enum class AppLanguage(val tag: String, val label: String) {
	English("en-US", "English"),
	Persian("fa-IR", "فارسی");

	companion object {
		val Default = English

		/** The language decides, not the region, so "fa" and "fa-AF" are both Persian. */
		fun fromTag(tag: String?): AppLanguage? = entries.firstOrNull { it.tag.language() == tag?.language() }

		/** The device language, or [Default] when the app does not support it. */
		fun ofDevice(): AppLanguage = fromTag(Locale.current.toLanguageTag()) ?: Default

		private fun String.language(): String = substringBefore('-').lowercase()
	}
}
