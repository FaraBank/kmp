package no1.farabank.data

import no1.farabank.database.BankAccountQueries

class BankAccountRepo(private val bankAccountQueries: BankAccountQueries) {
    fun count(): Int = bankAccountQueries.list().executeAsList().size
}