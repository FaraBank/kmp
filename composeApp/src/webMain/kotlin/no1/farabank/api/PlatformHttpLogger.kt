package no1.farabank.api

import io.ktor.client.plugins.logging.Logger

internal actual val platformHttpLogger: Logger = object : Logger {
	override fun log(message: String) {
		println("HttpClient: $message")
	}
}
