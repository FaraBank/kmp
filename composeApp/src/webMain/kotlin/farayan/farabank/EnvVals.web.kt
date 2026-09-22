package farayan.farabank

@Suppress("EXPECT_ACTUAL_CLASSIFIERS_ARE_IN_BETA_WARNING")
actual object EnvVals {
    actual val authUrl: String = "http://localhost:10011/realms/fb"
    actual val authCallbackUrl: String = "http://localhost:8080/oauth/callback"
    actual val apiUrl: String = "http://localhost:10010"
    actual val authClientId: String = $$"KMP$WEB"
	actual val apiClientId: String = "$authClientId#1"
}