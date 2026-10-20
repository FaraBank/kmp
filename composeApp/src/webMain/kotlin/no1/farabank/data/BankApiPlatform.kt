package no1.farabank.data

import io.ktor.client.engine.HttpClientEngineFactory
import io.ktor.client.engine.js.Js
import no1.farabank.BuildConfig

internal actual fun bankApiBaseUrl(): String = BuildConfig.API_URL

internal actual fun bankApiClientId(): String = BuildConfig.API_CLIENT_ID

internal actual fun bankApiEngine(): HttpClientEngineFactory<*> = Js
