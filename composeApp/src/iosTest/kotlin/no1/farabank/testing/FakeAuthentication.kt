package no1.farabank.testing

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import no1.farabank.api.client.ClientConfiguration
import no1.farabank.api.model.BankAccountPublicPortable
import no1.farabank.api.model.BankEnterprisePublicPortable
import no1.farabank.api.model.CurrencyPublicPortable
import no1.farabank.api.model.LoggedInUser
import no1.farabank.commons.SessionState
import no1.farabank.modules.authentication.AuthenticationContract
import no1.farabank.modules.bankaccount.BankAccountContract
import no1.farabank.modules.bankenterprise.BankEnterpriseContract
import no1.farabank.modules.currency.CurrencyContract

class FakeAuthentication(
    initialState: SessionState = SessionState.Unauthenticated,
    private val loggedInState: SessionState = authenticatedSession(),
    private val clientConfiguration: ClientConfiguration? = null,
    var loginFailure: Exception? = null,
) : AuthenticationContract {
    var session: SessionState = initialState

    override fun state(): SessionState = session

    override suspend fun login(callback: (() -> Unit)?) {
        loginFailure?.let { throw it }
        session = loggedInState
        callback?.invoke()
    }

    override suspend fun <T> runAuthenticated(
        action: suspend (client: ClientConfiguration) -> T,
    ): T {
        val configuration = clientConfiguration ?: error("runAuthenticated is not used in this test")
        return action(configuration)
    }

    override fun logout() {
        session = SessionState.Unauthenticated
    }
}

fun authenticatedSession(
    name: String = "Ada",
): SessionState.Authenticated = SessionState.Authenticated(
    user = LoggedInUser(globalID = "9e1a8891-9647-42f0-b66d-029be31b2c09", name = name),
)

class FakeBankAccountContract : BankAccountContract {
    override suspend fun persist(account: BankAccountPublicPortable) = Unit

    override suspend fun byIban(iban: String): BankAccountPublicPortable? = null
}

class FakeBankEnterpriseContract(private val failure: Exception? = null) : BankEnterpriseContract {
    override suspend fun databaseItems(): List<BankEnterprisePublicPortable> = emptyList()

    override suspend fun remoteItems(): List<BankEnterprisePublicPortable> = emptyList()

    override fun itemsFlow(): Flow<List<BankEnterprisePublicPortable>> = flowOf(emptyList())

    override fun refreshingItemsFlow(): Flow<List<BankEnterprisePublicPortable>> = flow {
        failure?.let { throw it }
        emit(emptyList())
    }
}

class FakeCurrencyContract(private val failure: Exception? = null) : CurrencyContract {
    override suspend fun databaseItems(): List<CurrencyPublicPortable> = emptyList()

    override suspend fun remoteItems(): List<CurrencyPublicPortable> = emptyList()

    override fun itemsFlow(): Flow<List<CurrencyPublicPortable>> = flowOf(emptyList())

    override fun refreshingItemsFlow(): Flow<List<CurrencyPublicPortable>> = flow {
        failure?.let { throw it }
        emit(emptyList())
    }
}
