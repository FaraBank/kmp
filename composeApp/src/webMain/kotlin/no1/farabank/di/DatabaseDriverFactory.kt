package no1.farabank.di

import app.cash.sqldelight.async.coroutines.awaitCreate
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.worker.createDefaultWebWorkerDriver
import no1.farabank.database.Database

actual class DatabaseDriverFactory {
    private val driver by lazy { createDefaultWebWorkerDriver() }

    actual fun createDriver(): SqlDriver = driver

    suspend fun createSchema() {
        Database.Schema.awaitCreate(driver)
    }
}
