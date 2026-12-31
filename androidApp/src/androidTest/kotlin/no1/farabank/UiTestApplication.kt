package no1.farabank

import android.app.Application
import kotlinx.coroutines.CancellationException
import no1.farabank.api.model.LoggedInUser
import no1.farabank.commons.SessionState
import no1.farabank.modules.authenticate.AndroidAuthenticationContract
import no1.farabank.modules.authentication.AuthenticationContract
import no1.farabank.modules.authentication.AuthenticationProblem
import no1.farabank.modules.authentication.AuthenticationProblemException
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

internal enum class LoginOutcome { Success, Refused, Unavailable, Dismissed }

/** Makes the bank and currency requests fail. */
internal object UiTestLoading {
    var failure: Exception? = null

    fun <T> items() = kotlinx.coroutines.flow.flow<List<T>> {
        failure?.let { throw it }
        emit(emptyList())
    }
}

internal class FakeAuthentication(
    initialState: SessionState = SessionState.Unauthenticated,
) : AuthenticationContract {
    var session: SessionState = initialState
    var loginOutcome: LoginOutcome = LoginOutcome.Success

    override fun state(): SessionState = session

    override suspend fun login(callback: (() -> Unit)?) {
        when (loginOutcome) {
            LoginOutcome.Success -> {
                session = authenticatedSession()
                callback?.invoke()
            }
            LoginOutcome.Refused -> throw AuthenticationProblemException(AuthenticationProblem.Rejected, "refused")
            LoginOutcome.Unavailable -> throw IllegalStateException("offline")
            LoginOutcome.Dismissed -> throw CancellationException("dismissed")
        }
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
)

private val uiTestModule = module {
    single<AuthenticationContract> { UiTestAuthentication }
    single<AndroidAuthenticationContract> {
        object : AndroidAuthenticationContract {
            override suspend fun finishLogin(response: Any?, exception: Throwable?, onEnd: (() -> Unit)?) = Unit
        }
    }
    single<BankAccountContract> {
        object : BankAccountContract {
            override suspend fun persist(
                account: no1.farabank.api.model.BankAccountPublicPortable,
            ) = Unit

            override suspend fun byIban(iban: String): no1.farabank.api.model.BankAccountPublicPortable? = null
        }
    }
    single<BankEnterpriseContract> {
        object : BankEnterpriseContract {
            override suspend fun databaseItems() = emptyList<no1.farabank.api.model.BankEnterprisePublicPortable>()
            override suspend fun remoteItems() = emptyList<no1.farabank.api.model.BankEnterprisePublicPortable>()
            override fun itemsFlow() = kotlinx.coroutines.flow.flowOf(emptyList<no1.farabank.api.model.BankEnterprisePublicPortable>())
            override fun refreshingItemsFlow() = UiTestLoading.items<no1.farabank.api.model.BankEnterprisePublicPortable>()
        }
    }
    single<CurrencyContract> {
        object : CurrencyContract {
            override suspend fun databaseItems() = emptyList<no1.farabank.api.model.CurrencyPublicPortable>()
            override suspend fun remoteItems() = emptyList<no1.farabank.api.model.CurrencyPublicPortable>()
            override fun itemsFlow() = kotlinx.coroutines.flow.flowOf(emptyList<no1.farabank.api.model.CurrencyPublicPortable>())
            override fun refreshingItemsFlow() = UiTestLoading.items<no1.farabank.api.model.CurrencyPublicPortable>()
        }
    }
    single { testSettings() }
    viewModel { AppViewModel(get(), get()) }
    viewModel { DashboardViewModel(get()) }
    viewModel { BankAccountFormViewModel(get(), get(), get(), get()) }
}
