package no1.farabank.api

import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.HttpClientEngineFactory
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockEngineConfig
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import no1.farabank.api.client.CurrenciesPublicClient
import no1.farabank.settings.AppLanguage
import no1.farabank.testing.testSettings
import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertEquals

class ApiClientConfigurationTest {
    @Test
    fun `when a language is chosen, then every request asks for it once`() = runTest {
        // Arrange
        val settings = testSettings()
        val engine = RecordingEngine()

        // Act
        for (language in listOf(AppLanguage.Persian, AppLanguage.English)) {
            settings.setLanguage(language)
            val configuration = apiClientConfiguration("https://api.test", settings.languageTag(), engine)
            CurrenciesPublicClient(configuration).getV1PublicCurrencies("client")
        }

        // Assert
        assertEquals(listOf<List<String>?>(listOf("fa"), listOf("en")), engine.languages)
    }

    @Test
    fun `when no language is chosen, then the device language is used`() {
        // Arrange
        val previous = Locale.getDefault()
        try {
            Locale.setDefault(Locale.forLanguageTag("fa-IR"))

            // Act
            val tag = testSettings().languageTag()

            // Assert
            assertEquals("fa-IR", tag)
        } finally {
            Locale.setDefault(previous)
        }
    }
}

private class RecordingEngine : HttpClientEngineFactory<MockEngineConfig> {
    val languages = mutableListOf<List<String>?>()

    override fun create(block: MockEngineConfig.() -> Unit): HttpClientEngine = MockEngine { request ->
        languages += request.headers.getAll(HttpHeaders.AcceptLanguage)
        respond("[]", headers = headersOf(HttpHeaders.ContentType, "application/json"))
    }
}
