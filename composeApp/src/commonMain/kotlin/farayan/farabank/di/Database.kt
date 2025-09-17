@file:Suppress("EXPECT_ACTUAL_CLASSIFIERS_ARE_IN_BETA_WARNING")

package farayan.farabank.di

import app.cash.sqldelight.ColumnAdapter
import app.cash.sqldelight.EnumColumnAdapter
import app.cash.sqldelight.db.SqlDriver
import farayan.farabank.commons.Banks
import farayan.farabank.commons.Currencies
import farayan.farabank.commons.PayamakPatternLinePosition
import farayan.farabank.database.BankAccountEntity
import farayan.farabank.database.Database
import farayan.farabank.database.PayamakPatternEntity

expect class DatabaseDriverFactory {
    fun createDriver(): SqlDriver
}

fun createDatabase(driverFactory: DatabaseDriverFactory): Database {
    val driver = driverFactory.createDriver()
    val database = Database(driver,
        BankAccountEntity.Adapter(EnumColumnAdapter<Currencies>()),
        PayamakPatternEntity.Adapter(
            EnumColumnAdapter<Banks>(),
            PayamakPatternLinePositionColumnAdapter(),
            PayamakPatternLinePositionColumnAdapter(),
            PayamakPatternLinePositionColumnAdapter(),
            PayamakPatternLinePositionColumnAdapter(),
            PayamakPatternLinePositionColumnAdapter(),
            PayamakPatternLinePositionColumnAdapter(),
            PayamakPatternLinePositionColumnAdapter(),
            PayamakPatternLinePositionColumnAdapter(),
            PayamakPatternLinePositionColumnAdapter(),
            PayamakPatternLinePositionColumnAdapter(),
            PayamakPatternLinePositionColumnAdapter(),
            PayamakPatternLinePositionColumnAdapter(),
        ),
    )

    return database
}

class PayamakPatternLinePositionColumnAdapter(): ColumnAdapter<PayamakPatternLinePosition, String>{
    override fun decode(databaseValue: String): PayamakPatternLinePosition {
        databaseValue.split(",").apply {
            return PayamakPatternLinePosition(this[0].toInt(), this[1].toInt())
        }
    }

    override fun encode(value: PayamakPatternLinePosition): String {
        return "${value.line},${value.position}"
    }
}