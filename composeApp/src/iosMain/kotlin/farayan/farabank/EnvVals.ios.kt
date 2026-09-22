package farayan.farabank

actual object EnvVals {
    actual val authUrl: String = "http://localhost:10011/realms/fb"
    actual val authCallbackUrl: String = "farabank://oauth/callback"
    actual val apiUrl: String = "http://localhost:10010"
    actual val authClientId: String = $$"KMP$IOS"
    actual val apiClientId: String = "$authClientId#1"
}