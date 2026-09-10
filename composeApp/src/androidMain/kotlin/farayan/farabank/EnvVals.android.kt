package farayan.farabank

actual object EnvVals {
    actual val authUrl: String = "http://10.0.2.2:10011/realms/fb"
    actual val authCallbackUrl: String = "farabank://oauth/callback"
    actual val apiUrl: String = "http://10.0.2.2:10010"
    actual val authClientId: String = "Android"
    actual val apiClientId: String = "SWAGGER#1"
}