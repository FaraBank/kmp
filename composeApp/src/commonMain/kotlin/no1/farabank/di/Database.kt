@file:Suppress("EXPECT_ACTUAL_CLASSIFIERS_ARE_IN_BETA_WARNING")

package no1.farabank.di

import app.cash.sqldelight.ColumnAdapter
import app.cash.sqldelight.EnumColumnAdapter
import app.cash.sqldelight.db.SqlDriver
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import no1.farabank.commons.Banks
import no1.farabank.commons.Currencies
import no1.farabank.commons.MergeObjectTypes
import no1.farabank.commons.PayamakPatternLinePosition
import no1.farabank.commons.RelationTypes
import no1.farabank.commons.TimePrecisions
import no1.farabank.commons.TransactionSourceTypes
import no1.farabank.commons.TransactionTypes
import no1.farabank.database.BankAccountEntity
import no1.farabank.database.BankCardEntity
import no1.farabank.database.Database
import no1.farabank.database.InvoiceEntity
import no1.farabank.database.InvoiceItemEntity
import no1.farabank.database.MergeEntity
import no1.farabank.database.PayamakPatternEntity
import no1.farabank.database.PersonEntity
import no1.farabank.database.PosEntity
import no1.farabank.database.RelationEntity
import no1.farabank.database.TransactionEntity
import kotlin.time.Instant

expect class DatabaseDriverFactory {
    fun createDriver(): SqlDriver
}

fun createDatabase(driverFactory: DatabaseDriverFactory): Database =
    createDatabase(driverFactory.createDriver())

fun createDatabase(driver: SqlDriver): Database {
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