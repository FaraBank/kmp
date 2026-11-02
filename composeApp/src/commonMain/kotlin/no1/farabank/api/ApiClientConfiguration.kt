package no1.farabank.api

import io.ktor.client.HttpClientConfig
import io.ktor.client.engine.HttpClientEngineFactory
import io.ktor.client.engine.cio.CIO
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.client.plugins.logging.LogLevel
import io.ktor.client.plugins.logging.Logger
import io.ktor.client.plugins.logging.Logging
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json
import no1.farabank.api.client.ClientConfiguration

internal expect val platformHttpLogger: Logger

fun apiClientConfiguration(
	baseUrl: String,
	engine: HttpClientEngineFactory<*> = CIO,
	httpClientAuthorization: HttpClientConfig<*>.() -> Unit = {},
): ClientConfiguration {
	val json = Json { ignoreUnknownKeys = true }
	return ClientConfiguration(
		baseUrl = baseUrl,
		engine = engine,
		json = json,
		logLevel = LogLevel.ALL,
		httpClientAuthorization = httpClientAuthorization,
		httpClientConfig = {
			install(Logging) {
				logger = platformHttpLogger
				level = LogLevel.ALL
			}
			install(ContentNegotiation) {
				json(json)
			}
			defaultRequest {
				url(baseUrl)
			}
			httpClientAuthorization()
		},
	)
}
