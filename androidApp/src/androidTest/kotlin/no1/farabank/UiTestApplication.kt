package no1.farabank

import android.app.Application
import no1.farabank.api.model.LoggedInUser
import no1.farabank.commons.SessionState
import no1.farabank.modules.authenticate.AndroidAuthenticationContract
import no1.farabank.modules.authentication.AuthenticationContract
import no1.farabank.modules.bankaccount.BankAccountContract
import no1.farabank.modules.bankaccount.form.BankAccountFormViewModel
import no1.farabank.modules.bankenterprise.BankEnterpriseContract
import no1.farabank.modules.currency.CurrencyContract
import no1.farabank.modules.dashboard.DashboardViewModel
import no1.farabank.vm.AppViewModel
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

class UiTestApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        startKoin {
            androidContext(this@UiTestApplication)
            modules(uiTestModule)
        }
    }
}

internal object UiTestAuthentication : AuthenticationContract {
    lateinit var delegate: FakeAuthentication

    override fun state(): SessionState = delegate.state()

    override fun sessionFlow() = delegate.sessionFlow()

    override suspend fun login(callback: (() -> Unit)?) = delegate.login(callback)

    override suspend fun <T> runAuthenticated(
        action: suspend (client: no1.farabank.api.client.ClientConfiguration) -> T,
    ): T = delegate.runAuthenticated(action)

    override fun logout() = delegate.logout()
}

internal class FakeAuthentication(
    initialState: SessionState = SessionState.Unauthenticated,
) : AuthenticationContract {
    var session: SessionState = initialState

    override fun state(): SessionState = session

    override suspend fun login(callback: (() -> Unit)?) {
        session = authenticatedSession()
        callback?.invoke()
    }

    override suspend fun <T> runAuthenticated(
        action: suspend (client: no1.farabank.api.client.ClientConfiguration) -> T,
    ): T = error("runAuthenticated is not used in this test")

    override fun logout() {
        session = SessionState.Unauthenticated
    }
}

internal fun authenticatedSession(): SessionState.Authenticated = SessionState.Authenticated(
    user = LoggedInUser(globalID = "9e1a8891-9647-42f0-b66d-029be31b2c09", name = "Ada"),
    accessToken = "access-token",
)

private val uiTestModule = module {
    single<AuthenticationContract> { UiTestAuthentication }
    single<AndroidAuthenticationContract> {
        object : AndroidAuthenticationContract {
            override suspend fun loginEnd(response: Any?, exception: Throwable?, onEnd: (() -> Unit)?) = Unit
        }
    }
    single<BankAccountContract> {
        object : BankAccountContract {
            override suspend fun persist(
                account: no1.farabank.api.model.BankAccountPublicPortable,
                bankGlobalId: String?,
                holderName: String?,
            ) = Unit

            override suspend fun byIban(iban: String): no1.farabank.api.model.BankAccountPublicPortable? = null
        }
    }
    single<BankEnterpriseContract> {
        object : BankEnterpriseContract {
            override suspend fun databaseItems() = emptyList<no1.farabank.api.model.BankEnterprisePublicPortable>()
            override suspend fun remoteItems() = emptyList<no1.farabank.api.model.BankEnterprisePublicPortable>()
            override fun itemsFlow() = kotlinx.coroutines.flow.flowOf(emptyList<no1.farabank.api.model.BankEnterprisePublicPortable>())
            override fun refreshingItemsFlow() = kotlinx.coroutines.flow.flowOf(emptyList<no1.farabank.api.model.BankEnterprisePublicPortable>())
        }
    }
    single<CurrencyContract> {
        object : CurrencyContract {
            override suspend fun databaseItems() = emptyList<no1.farabank.api.model.CurrencyPublicPortable>()
            override suspend fun remoteItems() = emptyList<no1.farabank.api.model.CurrencyPublicPortable>()
            override fun itemsFlow() = kotlinx.coroutines.flow.flowOf(emptyList<no1.farabank.api.model.CurrencyPublicPortable>())
            override fun refreshingItemsFlow() = kotlinx.coroutines.flow.flowOf(emptyList<no1.farabank.api.model.CurrencyPublicPortable>())
        }
    }
    viewModel { AppViewModel(get()) }
    viewModel { DashboardViewModel(get()) }
    viewModel { BankAccountFormViewModel(get(), get(), get(), get()) }
}
