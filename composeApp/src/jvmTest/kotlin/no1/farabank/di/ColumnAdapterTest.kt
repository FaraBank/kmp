package no1.farabank.di

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import no1.farabank.commons.PayamakPatternLinePosition
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

class ColumnAdapterTest {
    @Test
    fun instantAdapterRoundTripsEpochMilliseconds() {
        // Arrange
        val instant = Instant.fromEpochMilliseconds(1_720_000_000_000)

        // Act
        val encoded = InstantColumnAdapter.encode(instant)
        val decoded = InstantColumnAdapter.decode(1_720_000_000_000)

        // Assert
        assertEquals(1_720_000_000_000, encoded)
        assertEquals(instant, decoded)
    }

    @Test
    fun bigDecimalAdapterRoundTripsDecimalText() {
        // Arrange
        val amount = BigDecimal.parseString("-12.50")

        // Act
        val decoded = BigDecimalColumnAdapter.decode(BigDecimalColumnAdapter.encode(amount))

        // Assert
        assertEquals(amount, decoded)
    }
}
