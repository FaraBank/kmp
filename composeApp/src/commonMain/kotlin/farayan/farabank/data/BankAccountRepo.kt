package farayan.farabank.data

import farayan.farabank.database.BankAccountQueries

class BankAccountRepo(private val bankAccountQueries: BankAccountQueries) {
    fun count(): Int = bankAccountQueries.list().executeAsList().size
}