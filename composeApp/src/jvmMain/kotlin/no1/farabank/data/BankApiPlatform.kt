package no1.farabank.data

import io.ktor.client.engine.HttpClientEngineFactory
import io.ktor.client.engine.cio.CIO

internal actual fun bankApiBaseUrl(): String = "http://localhost"

internal actual fun bankApiClientId(): String = "JVM"

internal actual fun bankApiEngine(): HttpClientEngineFactory<*> = CIO
