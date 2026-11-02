package no1.farabank.data

import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.HttpClientEngineConfig
import io.ktor.client.engine.HttpClientEngineFactory
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.defaultRequest
import io.ktor.client.request.header
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.toList
import app.cash.sqldelight.async.coroutines.synchronous
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import no1.farabank.BuildConfig
import no1.farabank.api.client.ClientConfiguration
import no1.farabank.api.model.BankEnterprisePublicPortable
import no1.farabank.commons.SessionState
import no1.farabank.database.BankEnterpriseQueries
import no1.farabank.database.Database
import no1.farabank.di.createDatabase
import no1.farabank.modules.authentication.AuthenticationContract
import no1.farabank.modules.bankenterprise.BankEnterpriseService
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class BankEnterpriseServiceTest {
    @Test
    fun `when remoteItems succeeds, then the response is decoded`() = kotlinx.coroutines.test.runTest {
		// Arrange
        val engine = MockEngine { request ->
            assertEquals("https://api.test/v1/Public/BankEnterprises", request.url.toString())
            assertEquals(BuildConfig.API_CLIENT_ID, request.headers["X-FB-CLIENT"])
            assertEquals("Bearer access-token", request.headers[HttpHeaders.Authorization])
            respond(
                content = """
                    [
                      {"globalID":"7c9e6679-7425-40de-944b-e07fc1f90ae7","name":"Mellat","bic":"BKMTIRTH","logo":null},
                      {"globalID":"8d0f7780-8536-41ef-a55c-f18ad20a1bf8","name":"Melli","bic":"MELIIRTH"}
                    ]
                """.trimIndent(),
                status = HttpStatusCode.OK,
                headers = headersOf(HttpHeaders.ContentType, "application/json"),
            )
        }
        val repository = repository(engine)

		// Act
        val banks = repository.remoteItems()

		// Assert
        assertEquals(
            listOf(
                BankEnterprisePublicPortable(globalID = "7c9e6679-7425-40de-944b-e07fc1f90ae7", name = "Mellat", bic = "BKMTIRTH"),
                BankEnterprisePublicPortable(globalID = "8d0f7780-8536-41ef-a55c-f18ad20a1bf8", name = "Melli", bic = "MELIIRTH"),
            ),
            banks,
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
        val repository = repository(engine)

        // Act
        // Assert
        assertFailsWith<IllegalStateException> {
            repository.remoteItems()
        }
        engine.close()
    }

    @Test
    fun `when banks are stored, then databaseItems returns them in order`() = kotlinx.coroutines.test.runTest {
        // Arrange
        val mellatId = "7c9e6679-7425-40de-944b-e07fc1f90ae7"
        val melliId = "8d0f7780-8536-41ef-a55c-f18ad20a1bf8"
        val service = repository {
            upsertItem(globalID = melliId, orderIndex = 2, name = "Melli", bic = "MELIIRTH", logo = null, updated = 2)
            upsertItem(globalID = mellatId, orderIndex = 1, name = "Mellat", bic = "BKMTIRTH", logo = null, updated = 1)
        }

        // Act
        val banks = service.databaseItems()

        // Assert
        assertEquals(
            listOf(
                BankEnterprisePublicPortable(bic = "BKMTIRTH", globalID = mellatId, name = "Mellat", orderIndex = 1),
                BankEnterprisePublicPortable(bic = "MELIIRTH", globalID = melliId, name = "Melli", orderIndex = 2),
            ),
            banks,
        )
    }

    @Test
    fun `when banks are stored, then itemsFlow emits them`() = kotlinx.coroutines.test.runTest {
        // Arrange
        val mellatId = "7c9e6679-7425-40de-944b-e07fc1f90ae7"
        val service = repository {
            upsertItem(globalID = mellatId, orderIndex = 0, name = "Mellat", bic = "BKMTIRTH", logo = null, updated = 1)
        }

        // Act
        val banks = service.itemsFlow().first()

        // Assert
        assertEquals(
            listOf(BankEnterprisePublicPortable(bic = "BKMTIRTH", globalID = mellatId, name = "Mellat", orderIndex = 0)),
            banks,
        )
    }

    @Test
    fun `when refreshingItemsFlow runs, then the response replaces the stored banks`() = kotlinx.coroutines.test.runTest {
        // Arrange
        val oldId = "aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa"
        val mellatId = "7c9e6679-7425-40de-944b-e07fc1f90ae7"
        val engine = MockEngine {
            respond(
                content = """[{"globalID":"$mellatId","name":"Mellat","bic":"BKMTIRTH","logo":null, "orderIndex":0}]""",
                status = HttpStatusCode.OK,
                headers = headersOf(HttpHeaders.ContentType, "application/json"),
            )
        }
        val service = repository(engine) {
            upsertItem(globalID = oldId, orderIndex = 1, name = "Old", bic = "OLDNIRTH", logo = null, updated = 1)
        }
        val returned = BankEnterprisePublicPortable(bic = "BKMTIRTH", globalID = mellatId, name = "Mellat", orderIndex = 0)

        // Act
        val emissions = service.refreshingItemsFlow().toList()
        val stored = service.databaseItems()

        // Assert
        assertEquals(
            listOf(BankEnterprisePublicPortable(bic = "OLDNIRTH", globalID = oldId, name = "Old", orderIndex = 1)),
            emissions[0],
        )
        assertEquals(listOf(returned), emissions[1])
        assertEquals(listOf(returned), stored)
        engine.close()
    }

    @Test
    fun `when refreshingItemsFlow fails, then the stored banks remain`() = kotlinx.coroutines.test.runTest {
        // Arrange
        val oldId = "aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa"
        val engine = MockEngine {
            respond(
                content = "",
                status = HttpStatusCode.InternalServerError,
                headers = headersOf(HttpHeaders.ContentType, "application/json"),
            )
        }
        val service = repository(engine) {
            upsertItem(globalID = oldId, orderIndex = 1, name = "Old", bic = "OLDNIRTH", logo = null, updated = 1)
        }

        // Act
        val failure = assertFailsWith<IllegalStateException> {
            service.refreshingItemsFlow().toList()
        }
        val stored = service.databaseItems()

        // Assert
        assertEquals("Bank enterprises request failed (500)", failure.message)
        assertEquals(
            listOf(BankEnterprisePublicPortable(bic = "OLDNIRTH", globalID = oldId, name = "Old", orderIndex = 1)),
            stored,
        )
        engine.close()
    }

    @Test
    fun `when refreshingItemsFlow is cancelled, then the cancellation is rethrown`() = kotlinx.coroutines.test.runTest {
        // Arrange
        val service = repository(authentication = CancellingAuthentication())

        // Act
        val failure = assertFailsWith<CancellationException> {
            service.refreshingItemsFlow().toList()
        }

        // Assert
        assertEquals("stopped", failure.message)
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
        val service = repository(engine)

        // Act
        val failure = assertFailsWith<IllegalStateException> {
            service.remoteItems()
        }

        // Assert
        assertEquals("Bank enterprises request failed (500)", failure.message)
        engine.close()
    }

    private suspend fun repository(
        engine: MockEngine? = null,
        authentication: AuthenticationContract? = null,
        prepare: suspend BankEnterpriseQueries.() -> Unit = {},
    ): BankEnterpriseService {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        Database.Schema.synchronous().create(driver)
        val queries = createDatabase(driver).bankEnterpriseQueries
        queries.prepare()
        return BankEnterpriseService(
            authentication = authentication ?: ImmediateAuthentication(
                engine ?: MockEngine { error("remote request is not used in this test") },
            ),
            bankEnterpriseQueries = queries,
        )
    }
}

internal class FixedHttpEngine(
    private val engine: HttpClientEngine,
) : HttpClientEngineFactory<HttpClientEngineConfig> {
    override fun create(block: HttpClientEngineConfig.() -> Unit): HttpClientEngine = engine
}

internal class ImmediateAuthentication(
    private val engine: MockEngine,
) : AuthenticationContract {
    override fun state(): SessionState = SessionState.Unauthenticated

    override suspend fun login(callback: (() -> Unit)?) = Unit

    override suspend fun <T> runAuthenticated(
        action: suspend (client: ClientConfiguration) -> T,
    ): T = action(
        ClientConfiguration(
            baseUrl = "https://api.test/",
            engine = FixedHttpEngine(engine),
            httpClientAuthorization = {
                defaultRequest {
                    header(HttpHeaders.Authorization, "Bearer access-token")
                }
            },
        )
    )

    override fun logout() = Unit
}

internal class CancellingAuthentication : AuthenticationContract {
    override fun state(): SessionState = SessionState.Unauthenticated

    override suspend fun login(callback: (() -> Unit)?) = Unit

    override suspend fun <T> runAuthenticated(
        action: suspend (client: ClientConfiguration) -> T,
    ): T {
        throw CancellationException("stopped")
    }

    override fun logout() = Unit
}
