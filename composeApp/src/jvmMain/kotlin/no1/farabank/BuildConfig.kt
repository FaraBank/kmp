package no1.farabank

actual object BuildConfig {
	actual val ENVIRONMENT: String = "dev"
	actual val PLATFORM: String = "jvm"
	actual val AUTH_REALM_URL: String = "http://localhost"
	actual val AUTH_CALLBACK_URL: String = "http://localhost/oauth/callback"
	actual val AUTH_CLIENT_ID: String = "JVM"
	actual val API_URL: String = "http://localhost"
	actual val API_CLIENT_ID: String = "JVM"
}
