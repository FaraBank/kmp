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
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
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
        assertEquals(listOf<List<String>?>(listOf("fa-IR"), listOf("en-US")), engine.languages)
    }

    @Test
    fun `when no language is chosen, then a supported device language is used and others become English`() {
        // Arrange
        val previous = Locale.getDefault()
        try {
            // Act
            val tags = listOf("fa-IR", "fa", "fa-AF", "en-GB", "de-DE").map { device ->
                Locale.setDefault(Locale.forLanguageTag(device))
                testSettings().languageTag()
            }

            // Assert
            assertEquals(listOf("fa-IR", "fa-IR", "fa-IR", "en-US", "en-US"), tags)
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
