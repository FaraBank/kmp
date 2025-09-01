@file:Suppress("EXPECT_ACTUAL_CLASSIFIERS_ARE_IN_BETA_WARNING")

package farayan.farabank.di

import app.cash.sqldelight.EnumColumnAdapter
import app.cash.sqldelight.db.SqlDriver
import farayan.farabank.commons.Currencies
import farayan.farabank.database.BankAccountEntity
import farayan.farabank.database.Database

expect class DatabaseDriverFactory {
    fun createDriver(): SqlDriver
}

fun createDatabase(driverFactory: DatabaseDriverFactory): Database {
    val driver = driverFactory.createDriver()
    val database = Database(driver, BankAccountEntity.Adapter(EnumColumnAdapter<Currencies>()))

    return database
}