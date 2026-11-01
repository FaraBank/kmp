package no1.farabank.modules.bankenterprise

import no1.farabank.api.model.BankEnterprisePublicPortable
import no1.farabank.database.BankEnterpriseEntity

fun BankEnterpriseEntity.portable(): BankEnterprisePublicPortable {
	return BankEnterprisePublicPortable(this.Bic, this.GlobalID, this.Logo, this.Name, this.OrderIndex.toInt())
}
