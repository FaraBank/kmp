package no1.farabank

expect object BuildConfig {
	val ENVIRONMENT: String
	val PLATFORM: String
	val AUTH_REALM_URL: String
	val AUTH_CALLBACK_URL: String
	val AUTH_CLIENT_ID: String
	val API_URL: String
	val API_CLIENT_ID: String
}
