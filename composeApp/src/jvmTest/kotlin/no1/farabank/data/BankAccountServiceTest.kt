package no1.farabank.data

import app.cash.sqldelight.async.coroutines.awaitAsList
import app.cash.sqldelight.async.coroutines.synchronous
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import no1.farabank.api.model.BankAccountPublicPortable
import no1.farabank.database.Database
import no1.farabank.di.createDatabase
import no1.farabank.modules.bankaccount.BankAccountService
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

class BankAccountServiceTest {
    @Test
    fun `when persist is called, then the account is written`() = kotlinx.coroutines.test.runTest {
        // Arrange
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        Database.Schema.synchronous().create(driver)
        val queries = createDatabase(driver).bankAccountQueries
        val service = BankAccountService(queries)
        val accountId = "11111111-1111-4111-8111-111111111111"
        val bankId = "22222222-2222-4222-8222-222222222222"
        val account = BankAccountPublicPortable(
            balanceAbsolute = 20.0,
            balanceSigned = -20.0,
            comment = "Rent",
            currency = "IRR",
            customerID = "C-1",
            globalID = accountId,
            iban = "IR820540102680020817909002",
            name = "Salary",
            number = "12",
            syncForced = true,
        )

        // Act
        service.persist(account, bankGlobalId = bankId, holderName = "Ada")
        val row = queries.list().awaitAsList().single()

        // Assert
        assertEquals(accountId, row.GlobalID)
        assertEquals("IRR", row.Currency)
        assertEquals("Salary", row.AccountName)
        assertEquals("Ada", row.HolderName)
        assertEquals(-20L, row.BalanceSigned)
        assertEquals(20L, row.BalanceAbsolute)
        assertEquals("12", row.Number)
        assertEquals("IR820540102680020817909002", row.Iban)
        assertEquals("C-1", row.CustomerId)
        assertEquals("Rent", row.Comment)
        assertNull(row.BalanceLastUpdate)
        assertEquals(bankId, row.BankGlobalID)
        assertEquals(true, row.SyncForced)
    }

    @Test
    fun `when persist is called again with the same global id, then it replaces the previous row`() = kotlinx.coroutines.test.runTest {
        // Arrange
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        Database.Schema.synchronous().create(driver)
        val queries = createDatabase(driver).bankAccountQueries
        val service = BankAccountService(queries)
        val accountId = "11111111-1111-4111-8111-111111111111"
        val original = BankAccountPublicPortable(
            currency = "IRR",
            globalID = accountId,
            iban = "IR820540102680020817909002",
            name = "Salary",
        )
        val replacement = original.copy(name = "Household", syncForced = false)
        service.persist(original, bankGlobalId = null, holderName = null)

        // Act
        service.persist(replacement, bankGlobalId = null, holderName = null)
        val rows = queries.list().awaitAsList()

        // Assert
        assertEquals(1, rows.size)
        assertEquals("Household", rows.single().AccountName)
        assertEquals(false, rows.single().SyncForced)
        assertNull(rows.single().HolderName)
        assertNull(rows.single().BankGlobalID)
    }

    @Test
    fun `when persist is called for another account with the same IBAN, then it is rejected`() = kotlinx.coroutines.test.runTest {
        // Arrange
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        Database.Schema.synchronous().create(driver)
        val queries = createDatabase(driver).bankAccountQueries
        val service = BankAccountService(queries)
        val existingId = "11111111-1111-4111-8111-111111111111"
        val iban = "IR820540102680020817909002"
        service.persist(
            BankAccountPublicPortable(
                currency = "IRR",
                globalID = existingId,
                iban = iban,
                name = "Salary",
            ),
            bankGlobalId = null,
            holderName = null,
        )
        val duplicate = BankAccountPublicPortable(
            currency = "EUR",
            globalID = "33333333-3333-4333-8333-333333333333",
            iban = iban,
            name = "Savings",
        )

        // Act
        val failure = assertFailsWith<IllegalArgumentException> {
            service.persist(duplicate, bankGlobalId = null, holderName = null)
        }
        val rows = queries.list().awaitAsList()

        // Assert
        assertEquals("There is already a bank account with this IBAN", failure.message)
        assertEquals(1, rows.size)
        assertEquals(existingId, rows.single().GlobalID)
        assertEquals("Salary", rows.single().AccountName)
        assertEquals(iban, rows.single().Iban)
    }
}
