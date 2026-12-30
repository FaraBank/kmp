package no1.farabank.settings

/** [label] is written in the language itself, so it is never translated. */
enum class AppLanguage(val tag: String, val label: String) {
	English("en", "English"),
	Persian("fa", "فارسی");

	companion object {
		fun fromTag(tag: String?): AppLanguage? = entries.firstOrNull { it.tag == tag }
	}
}
