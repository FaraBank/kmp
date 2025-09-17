@file:Suppress("EXPECT_ACTUAL_CLASSIFIERS_ARE_IN_BETA_WARNING")

package farayan.farabank.di

import app.cash.sqldelight.ColumnAdapter
import app.cash.sqldelight.EnumColumnAdapter
import app.cash.sqldelight.db.SqlDriver
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import farayan.farabank.commons.Banks
import farayan.farabank.commons.Currencies
import farayan.farabank.commons.MergeObjectTypes
import farayan.farabank.commons.PayamakPatternLinePosition
import farayan.farabank.commons.RelationTypes
import farayan.farabank.commons.TimePrecisions
import farayan.farabank.commons.TransactionSourceTypes
import farayan.farabank.commons.TransactionTypes
import farayan.farabank.database.BankAccountEntity
import farayan.farabank.database.BankCardEntity
import farayan.farabank.database.Database
import farayan.farabank.database.InvoiceEntity
import farayan.farabank.database.InvoiceItemEntity
import farayan.farabank.database.MergeEntity
import farayan.farabank.database.PayamakPatternEntity
import farayan.farabank.database.PersonEntity
import farayan.farabank.database.PosEntity
import farayan.farabank.database.RelationEntity
import farayan.farabank.database.TransactionEntity
import kotlin.time.ExperimentalTime
import kotlin.time.Instant

expect class DatabaseDriverFactory {
    fun createDriver(): SqlDriver
}

fun createDatabase(driverFactory: DatabaseDriverFactory): Database {
    val driver = driverFactory.createDriver()
    val database = Database(
        driver,
        BankAccountEntity.Adapter(
            InstantColumnAdapter,
            InstantColumnAdapter,
            InstantColumnAdapter,
            EnumColumnAdapter<Currencies>()
        ),
        BankCardEntity.Adapter(
            InstantColumnAdapter,
            InstantColumnAdapter,
            InstantColumnAdapter,
        ),
        InvoiceEntity.Adapter(
            InstantColumnAdapter,
            InstantColumnAdapter,
            InstantColumnAdapter,
            EnumColumnAdapter<Currencies>(),
        ),
        InvoiceItemEntity.Adapter(
            InstantColumnAdapter,
            InstantColumnAdapter,
            InstantColumnAdapter,
        ),
        MergeEntity.Adapter(
            InstantColumnAdapter,
            InstantColumnAdapter,
            InstantColumnAdapter,
            EnumColumnAdapter<MergeObjectTypes>()
        ),
        PayamakPatternEntity.Adapter(
            InstantColumnAdapter,
            InstantColumnAdapter,
            InstantColumnAdapter,
            EnumColumnAdapter<Banks>(),
            PayamakPatternLinePositionColumnAdapter,
            PayamakPatternLinePositionColumnAdapter,
            PayamakPatternLinePositionColumnAdapter,
            PayamakPatternLinePositionColumnAdapter,
            PayamakPatternLinePositionColumnAdapter,
            PayamakPatternLinePositionColumnAdapter,
            PayamakPatternLinePositionColumnAdapter,
            PayamakPatternLinePositionColumnAdapter,
            PayamakPatternLinePositionColumnAdapter,
            PayamakPatternLinePositionColumnAdapter,
            PayamakPatternLinePositionColumnAdapter,
            PayamakPatternLinePositionColumnAdapter,
        ),
        PersonEntity.Adapter(
            InstantColumnAdapter,
            InstantColumnAdapter,
            InstantColumnAdapter,
        ),
        PosEntity.Adapter(
            InstantColumnAdapter,
            InstantColumnAdapter,
            InstantColumnAdapter,
        ),
        RelationEntity.Adapter(
            InstantColumnAdapter,
            InstantColumnAdapter,
            InstantColumnAdapter,
            EnumColumnAdapter<RelationTypes>(),
            BigDecimalColumnAdapter
        ),
        TransactionEntity.Adapter(
            InstantColumnAdapter,
            InstantColumnAdapter,
            InstantColumnAdapter,
            BigDecimalColumnAdapter,
            BigDecimalColumnAdapter,
            BigDecimalColumnAdapter,
            InstantColumnAdapter,
            EnumColumnAdapter<TimePrecisions>(),
            BigDecimalColumnAdapter,
            InstantColumnAdapter,
            EnumColumnAdapter<TransactionTypes>(),
            EnumColumnAdapter<TransactionSourceTypes>(),
        )

    )

    return database
}

object PayamakPatternLinePositionColumnAdapter : ColumnAdapter<PayamakPatternLinePosition, String> {
    override fun decode(databaseValue: String): PayamakPatternLinePosition {
        databaseValue.split(",").apply {
            return PayamakPatternLinePosition(this[0].toInt(), this[1].toInt())
        }
    }

    override fun encode(value: PayamakPatternLinePosition): String {
        return "${value.line},${value.position}"
    }
}

@OptIn(ExperimentalTime::class)
object InstantColumnAdapter : ColumnAdapter<Instant, Long> {
    override fun decode(databaseValue: Long): Instant {
        return Instant.fromEpochMilliseconds(databaseValue)
    }

    override fun encode(value: Instant): Long {
        return value.toEpochMilliseconds()
    }
}


object BigDecimalColumnAdapter : ColumnAdapter<BigDecimal, String> {
    override fun decode(databaseValue: String): BigDecimal {
        return BigDecimal.parseString(databaseValue)
    }

    override fun encode(value: BigDecimal): String {
        return value.toString()
    }

}