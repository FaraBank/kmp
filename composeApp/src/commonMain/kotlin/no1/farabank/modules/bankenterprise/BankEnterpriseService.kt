package no1.farabank.modules.bankenterprise

import androidx.compose.ui.util.fastFirstOrNull
import app.cash.sqldelight.async.coroutines.awaitAsList
import io.ktor.client.engine.HttpClientEngineFactory
import io.ktor.client.plugins.defaultRequest
import io.ktor.client.request.header
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import no1.farabank.api.ApiRejectedException
import no1.farabank.BuildConfig
import no1.farabank.IoDispatcher
import no1.farabank.api.client.BankEnterprisePublicClient
import no1.farabank.api.client.ClientConfiguration
import no1.farabank.api.model.BankEnterprisePublicPortable
import no1.farabank.database.BankAccountQueries
import no1.farabank.database.BankEnterpriseQueries
import no1.farabank.database.BankEnterpriseEntity
import no1.farabank.modules.authentication.AuthenticationContract
import kotlin.time.Clock
import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.map

class BankEnterpriseService(
	private val authentication: AuthenticationContract,
	private val bankEnterpriseQueries: BankEnterpriseQueries
) : BankEnterpriseContract {
	override suspend fun databaseItems(): List<BankEnterprisePublicPortable> {
		return bankEnterpriseQueries.list().awaitAsList().map { it.portable() }
	}

	override suspend fun remoteItems(): List<BankEnterprisePublicPortable> {
		return authentication.runAuthenticated { client ->
			when (val response = BankEnterprisePublicClient(client).getV1PublicBankEnterprises(BuildConfig.API_CLIENT_ID)) {
				is BankEnterprisePublicClient.GetV1PublicBankEnterprisesResponseSuccess -> response.body
				is BankEnterprisePublicClient.GetV1PublicBankEnterprisesResponseFailure -> throw ApiRejectedException("Bank enterprises request was rejected")
				is BankEnterprisePublicClient.GetV1PublicBankEnterprisesResponseUnknownFailure -> error("Bank enterprises request failed (${response.statusCode})")
			}
		}
	}

	override fun itemsFlow(): Flow<List<BankEnterprisePublicPortable>> {
		return bankEnterpriseQueries.list().asFlow().mapToList(IoDispatcher).map { e -> e.map { it.portable() } }
	}

	override fun refreshingItemsFlow(): Flow<List<BankEnterprisePublicPortable>> = flow {
		val databaseItems = databaseItems()
		emit(databaseItems)
		val remoteItems = try {
			remoteItems()
		} catch (cancelled: CancellationException) {
			throw cancelled
		} catch (error: Exception) {
			error.printStackTrace()
			throw error
		}
		emit(remoteItems)
		sync(remoteItems)
	}

	private suspend fun sync(
		remoteItems: List<BankEnterprisePublicPortable>
	) {
		val now = Clock.System.now().toEpochMilliseconds()
		for ((bic, globalID, logo, name, orderIndex) in remoteItems) {
			bankEnterpriseQueries.upsertItem(
				globalID = globalID!!,
				orderIndex = orderIndex!!.toLong(),
				name = name!!,
				bic = bic!!,
				logo = logo,
				updated = now
			)
		}
		bankEnterpriseQueries.deleteRemoved(now)
	}
}
