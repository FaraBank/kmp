package no1.farabank.settings

/** Small device-local store for app preferences. Not meant for secrets. */
interface KeyValueStore {
	fun getString(key: String): String?
	fun putString(key: String, value: String)
}
