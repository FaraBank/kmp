package no1.farabank.data

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class KtorMuseumApiTest {
    @Test
    fun getDataDecodesASuccessfulResponse() = kotlinx.coroutines.test.runTest {
        val payload = """
            [{
              "objectID": 7,
              "title": "Portrait",
              "artistDisplayName": "Painter",
              "medium": "Oil",
              "dimensions": "1 x 1",
              "objectURL": "https://example.test/7",
              "objectDate": "1910",
              "primaryImage": "",
              "primaryImageSmall": "",
              "repository": "Test",
              "department": "Paintings",
              "creditLine": "Gift"
            }]
        """.trimIndent()
        val client = client(
            MockEngine { request ->
                assertEquals(
                    "https://raw.githubusercontent.com/Kotlin/KMP-App-Template/main/list.json",
                    request.url.toString(),
                )
                respond(
                    content = payload,
                    status = HttpStatusCode.OK,
                    headers = headersOf(HttpHeaders.ContentType, "application/json"),
                )
            },
        )

        val objects = KtorMuseumApi(client).getData()

        assertEquals(1, objects.size)
        assertEquals(7, objects.single().objectID)
        assertEquals("Portrait", objects.single().title)
        client.close()
    }

    @Test
    fun getDataReturnsAnEmptyListWhenTheRequestFails() = kotlinx.coroutines.test.runTest {
        val client = client(MockEngine { throw IllegalStateException("offline") })

        val objects = KtorMuseumApi(client).getData()

        assertTrue(objects.isEmpty())
        client.close()
    }

    @Test
    fun getDataRethrowsCancellation() = kotlinx.coroutines.test.runTest {
        val client = client(MockEngine { throw CancellationException("cancelled") })

        assertFailsWith<CancellationException> {
            KtorMuseumApi(client).getData()
        }
        client.close()
    }

    private fun client(engine: MockEngine): HttpClient = HttpClient(engine) {
        install(ContentNegotiation) {
            json(Json { ignoreUnknownKeys = true })
        }
    }
}
