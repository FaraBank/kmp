package no1.farabank.settings

import platform.Foundation.NSUserDefaults

class UserDefaultsStore : KeyValueStore {
	override fun getString(key: String): String? = NSUserDefaults.standardUserDefaults.stringForKey(key)

	override fun putString(key: String, value: String) {
		NSUserDefaults.standardUserDefaults.setObject(value, key)
	}
}
