package no1.farabank.testing

import no1.farabank.settings.AppSettings
import no1.farabank.settings.KeyValueStore

/** Settings kept in memory. Onboarding is done unless a test asks for it. */
fun testSettings(onboardingCompleted: Boolean = true): AppSettings {
    val values = mutableMapOf<String, String>()
    val store = object : KeyValueStore {
        override fun getString(key: String): String? = values[key]
        override fun putString(key: String, value: String) {
            values[key] = value
        }
    }
    return AppSettings(store).apply { if (onboardingCompleted) completeOnboarding() }
}
