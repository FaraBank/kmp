package no1.farabank.settings

import java.util.prefs.Preferences

class PreferencesStore : KeyValueStore {
	private val preferences = Preferences.userRoot().node("no1/farabank")

	override fun getString(key: String): String? = preferences.get(key, null)

	override fun putString(key: String, value: String) = preferences.put(key, value)
}
