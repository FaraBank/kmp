package no1.farabank.data

import app.cash.sqldelight.async.coroutines.synchronous
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.toList
import no1.farabank.BuildConfig
import no1.farabank.api.model.CurrencyPublicPortable
import no1.farabank.database.CurrencyQueries
import no1.farabank.database.Database
import no1.farabank.di.createDatabase
import no1.farabank.modules.authentication.AuthenticationContract
import no1.farabank.modules.currency.CurrencyService
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class CurrencyServiceTest {
    @Test
    fun `when remoteItems succeeds, then the response is decoded`() = kotlinx.coroutines.test.runTest {
        // Arrange
        val rialId = "33333333-3333-4333-8333-333333333333"
        val engine = MockEngine { request ->
            assertEquals("https://api.test/v1/Public/Currencies", request.url.toString())
            assertEquals(BuildConfig.API_CLIENT_ID, request.headers["X-FB-CLIENT"])
            assertEquals("Bearer access-token", request.headers[HttpHeaders.Authorization])
            respond(
                content = """
                    [
                      {"globalID":"$rialId","key":"IRR","name":"Iranian rial","symbol":"Rl","flag":"IR","orderIndex":3}
                    ]
                """.trimIndent(),
                status = HttpStatusCode.OK,
                headers = headersOf(HttpHeaders.ContentType, "application/json"),
            )
        }
        val service = service(engine)

        // Act
        val currencies = service.remoteItems()

        // Assert
        assertEquals(
            listOf(
                CurrencyPublicPortable(
                    flag = "IR",
                    globalID = rialId,
                    key = "IRR",
                    name = "Iranian rial",
                    orderIndex = 3,
                    symbol = "Rl",
                ),
            ),
            currencies,
        )
        engine.close()
    }

    @Test
    fun `when remoteItems is rejected, then loading fails`() = kotlinx.coroutines.test.runTest {
        // Arrange
        val engine = MockEngine {
            respond(
                content = "",
                status = HttpStatusCode.Unauthorized,
                headers = headersOf(HttpHeaders.ContentType, "application/json"),
            )
        }
        val service = service(engine)

        // Act
        val failure = assertFailsWith<IllegalStateException> {
            service.remoteItems()
        }

        // Assert
        assertEquals("Currencies request was rejected", failure.message)
        engine.close()
    }

    @Test
    fun `when remoteItems returns an unknown status, then loading fails`() = kotlinx.coroutines.test.runTest {
        // Arrange
        val engine = MockEngine {
            respond(
                content = "",
                status = HttpStatusCode.InternalServerError,
                headers = headersOf(HttpHeaders.ContentType, "application/json"),
            )
        }
        val service = service(engine)

        // Act
        val failure = assertFailsWith<IllegalStateException> {
            service.remoteItems()
        }

        // Assert
        assertEquals("Currencies request failed (500)", failure.message)
        engine.close()
    }

    @Test
    fun `when currencies are stored, then databaseItems returns them`() = kotlinx.coroutines.test.runTest {
        // Arrange
        val rialId = "33333333-3333-4333-8333-333333333333"
        val service = service {
            upsertItem(
                globalID = rialId,
                orderIndex = 2,
                flag = "IR",
                name = "Iranian rial",
                key = "IRR",
                symbol = "Rl",
                updated = 1,
            )
        }

        // Act
        val currencies = service.databaseItems()

        // Assert
        assertEquals(
            listOf(
                CurrencyPublicPortable(
                    flag = "IR",
                    globalID = rialId,
                    key = "IRR",
                    name = "Iranian rial",
                    orderIndex = 2,
                    symbol = "Rl",
                ),
            ),
            currencies,
        )
    }

    @Test
    fun `when currencies are stored, then itemsFlow emits them`() = kotlinx.coroutines.test.runTest {
        // Arrange
        val rialId = "33333333-3333-4333-8333-333333333333"
        val service = service {
            upsertItem(
                globalID = rialId,
                orderIndex = 2,
                flag = "IR",
                name = "Iranian rial",
                key = "IRR",
                symbol = "Rl",
                updated = 1,
            )
        }

        // Act
        val currencies = service.itemsFlow().first()

        // Assert
        assertEquals(service.databaseItems(), currencies)
    }

    @Test
    fun `when refreshingItemsFlow runs, then the response is stored`() = kotlinx.coroutines.test.runTest {
        // Arrange
        val rialId = "33333333-3333-4333-8333-333333333333"
        val engine = MockEngine {
            respond(
                content = """
                    [
                      {"globalID":"$rialId","key":"IRR","name":"Iranian rial","symbol":"Rl","flag":"IR","orderIndex":3}
                    ]
                """.trimIndent(),
                status = HttpStatusCode.OK,
                headers = headersOf(HttpHeaders.ContentType, "application/json"),
            )
        }
        val service = service(engine)
        val returned = CurrencyPublicPortable(
            flag = "IR",
            globalID = rialId,
            key = "IRR",
            name = "Iranian rial",
            orderIndex = 3,
            symbol = "Rl",
        )

        // Act
        val emissions = service.refreshingItemsFlow().toList()
        val stored = service.databaseItems()

        // Assert
        assertEquals(emptyList(), emissions[0])
        assertEquals(listOf(returned), emissions[1])
        assertEquals(listOf(returned.copy(orderIndex = 0)), stored)
        engine.close()
    }

    @Test
    fun `when refreshingItemsFlow fails, then the stored currencies remain`() = kotlinx.coroutines.test.runTest {
        // Arrange
        val rialId = "33333333-3333-4333-8333-333333333333"
        val engine = MockEngine {
            respond(
                content = "",
                status = HttpStatusCode.InternalServerError,
                headers = headersOf(HttpHeaders.ContentType, "application/json"),
            )
        }
        val service = service(engine) {
            upsertItem(
                globalID = rialId,
                orderIndex = 2,
                flag = "IR",
                name = "Iranian rial",
                key = "IRR",
                symbol = "Rl",
                updated = 1,
            )
        }

        // Act
        val failure = assertFailsWith<IllegalStateException> {
            service.refreshingItemsFlow().toList()
        }
        val stored = service.databaseItems()

        // Assert
        assertEquals("Currencies request failed (500)", failure.message)
        assertEquals(1, stored.size)
        assertEquals(rialId, stored.single().globalID)
        engine.close()
    }

    @Test
    fun `when refreshingItemsFlow is cancelled, then the cancellation is rethrown`() = kotlinx.coroutines.test.runTest {
        // Arrange
        val service = service(authentication = CancellingAuthentication())

        // Act
        val failure = assertFailsWith<CancellationException> {
            service.refreshingItemsFlow().toList()
        }

        // Assert
        assertEquals("stopped", failure.message)
    }

    private suspend fun service(
        engine: MockEngine? = null,
        authentication: AuthenticationContract? = null,
        prepare: suspend CurrencyQueries.() -> Unit = {},
    ): CurrencyService {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        Database.Schema.synchronous().create(driver)
        val queries = createDatabase(driver).currencyQueries
        queries.prepare()
        return CurrencyService(
            currencyQueries = queries,
            authentication = authentication ?: ImmediateAuthentication(
                engine ?: MockEngine { error("remote request is not used in this test") },
            ),
        )
    }
}
