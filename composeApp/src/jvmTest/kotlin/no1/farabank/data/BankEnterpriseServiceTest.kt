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
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import no1.farabank.BuildConfig
import no1.farabank.api.client.ClientConfiguration
import no1.farabank.api.model.BankEnterprisePublicPortable
import no1.farabank.commons.SessionState
import no1.farabank.database.Database
import no1.farabank.di.createDatabase
import no1.farabank.modules.authentication.AuthenticationContract
import no1.farabank.modules.bankenterprise.BankEnterpriseService
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class BankEnterpriseServiceTest {
    @Test
    fun listDecodesASuccessfulResponse() = kotlinx.coroutines.test.runTest {
        val engine = MockEngine { request ->
            assertEquals("https://api.test/v1/Public/BankEnterprises", request.url.toString())
            assertEquals(BuildConfig.API_CLIENT_ID, request.headers["X-FB-CLIENT"])
            assertEquals("Bearer access-token", request.headers[HttpHeaders.Authorization])
            respond(
                content = """
                    [
                      {"globalID":"bank-1","name":"Mellat","bic":"BKMTIRTH","logo":null},
                      {"globalID":"bank-2","name":"Melli","bic":"MELIIRTH"}
                    ]
                """.trimIndent(),
                status = HttpStatusCode.OK,
                headers = headersOf(HttpHeaders.ContentType, "application/json"),
            )
        }
        val repository = repository(engine)

        val banks = repository.remoteItems()

        assertEquals(
            listOf(
                BankEnterprisePublicPortable(globalID = "bank-1", name = "Mellat", bic = "BKMTIRTH"),
                BankEnterprisePublicPortable(globalID = "bank-2", name = "Melli", bic = "MELIIRTH"),
            ),
            banks,
        )
        engine.close()
    }

    @Test
    fun listFailsWhenTheRequestIsRejected() = kotlinx.coroutines.test.runTest {
        val engine = MockEngine {
            respond(
                content = "",
                status = HttpStatusCode.Unauthorized,
                headers = headersOf(HttpHeaders.ContentType, "application/json"),
            )
        }
        val repository = repository(engine)

        assertFailsWith<IllegalStateException> {
            repository.remoteItems()
        }
        engine.close()
    }

    private fun repository(engine: MockEngine): BankEnterpriseService {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        Database.Schema.create(driver).value
        return BankEnterpriseService(
            authentication = ImmediateAuthentication(engine),
            bankEnterpriseQueries = createDatabase(driver).bankEnterpriseQueries,
        )
    }
}

private class FixedHttpEngine(
    private val engine: HttpClientEngine,
) : HttpClientEngineFactory<HttpClientEngineConfig> {
    override fun create(block: HttpClientEngineConfig.() -> Unit): HttpClientEngine = engine
}

private class ImmediateAuthentication(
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
