package no1.farabank.settings

import android.content.Context
import androidx.core.content.edit

class SharedPreferencesStore(context: Context) : KeyValueStore {
	private val preferences = context.getSharedPreferences("app_settings", Context.MODE_PRIVATE)

	override fun getString(key: String): String? = preferences.getString(key, null)

	override fun putString(key: String, value: String) = preferences.edit { putString(key, value) }
}
