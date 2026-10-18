package no1.farabank.data

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import no1.farabank.database.Database
import no1.farabank.di.createDatabase
import kotlin.test.Test
import kotlin.test.assertEquals

class BankAccountRepoTest {
    @Test
    fun countReflectsStoredAccounts() {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        try {
            Database.Schema.create(driver).value
            val repo = BankAccountRepo(createDatabase(driver).bankAccountQueries)

            assertEquals(0, repo.count())

            driver.execute(
                identifier = null,
                sql = """
                    INSERT INTO bankAccountEntity (
                        id, created, currency, balanceSigned, balanceAbsolute,
                        displayableNumber, number, iban
                    ) VALUES (1, 1720000000000, 'IRR', 1500, 1500, '12-34', '1234', 'IR1234')
                """.trimIndent(),
                parameters = 0,
            ).value

            assertEquals(1, repo.count())
        } finally {
            driver.close()
        }
    }
}
